package cm.naxa.naxaservices

import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.Test
import java.io.File
import java.time.Instant
import java.time.LocalDate

class LocalDocumentTest {
 private val dir=InstrumentationRegistry.getInstrumentation().targetContext.filesDir
 private fun file(n:String)=File(dir,"check-"+n)
 @Test fun prepare(){
  check(!BuildConfig.MEETINGS_ENABLED&&!BuildConfig.BILLING_SETTLEMENT_ENABLED)
  val fixture=JSONObject(file("input").readText())
  val end=LocalDate.parse("2026-12-27")
  val meeting=fixture.getJSONObject("meeting")
  for(cancelled in listOf(false,true)){
   val c=meetingCalendarFile(meeting.getString("id"),meeting.getString("title"),Instant.parse(meeting.getString("start")),30,
    if(cancelled)4 else 3,cancelled,Instant.parse("2026-12-27T09:00:00Z"))
   check(c.split("\r\n").all{it.toByteArray().size<=75}&&c.contains("CLASS:PRIVATE"))
   check(c.contains(if(cancelled)"STATUS:CANCELLED" else "STATUS:CONFIRMED"))
   file(if(cancelled)"cancel.ics" else "event.ics").writeText(c)
  }
  fun rows(name:String)=listOf(0,1).map{fixture.getJSONArray(name).getJSONObject(it)}
  val site=rows("days")
  val individual=rows("reduced")
  val totals=nativeBriefingPeriod(site,end,2)
  check(totals["revenue"]==9000L&&totals["sales"]==5L&&totals["completed"]==4L)
  val restricted=nativeBriefingPeriod(individual,end,2)
  check(restricted["revenue"]==null)
  val languages=listOf("fr","en","ff-CM","es","it","zh-CN")
  val labels=listOf("Rendez-vous","Appointments","Kawrital","Citas","Appuntamenti","预约")
  for((i,lang)in languages.withIndex()){
   val detail=briefingText(site[0],lang,true);val summary=briefingText(site[0],lang,false)
   val own=briefingText(individual[0],lang,true)
   check(!detail.contains("null")&&!own.contains("null"))
   for(n in 5000..5029){
    check(detail.contains(n.toString()))
    if(n>5004)check(!own.contains(n.toString()))
   }
   check(detail.length>summary.length)
   val dict=mapOf("appointments" to labels[i],"revenue" to "XAF")
   check(nativeBriefingQuestion(labels[i]+"?",dict,totals)==labels[i]+": 12")
   check(nativeBriefingQuestion("XAF?",dict,restricted)==null)
   check(nativeBriefingQuestion("?",dict,totals)==null)
  }
  check(runCatching{nativeBriefingPeriod(listOf(site[0],individual[1]),end,2)}.isFailure)
  val bad=JSONObject(individual[0].toString())
  bad.getJSONObject("details").put("network_sales",7)
  check(runCatching{nativeBriefingDetails(bad)}.isFailure)
  file("site.csv").writeText(nsDailyPeriodCsv(site,end))
  file("personal.csv").writeText(nsDailyPeriodCsv(individual,end))
  val line="85000000-0000-4000-8000-000000000247"
  val appt="82000000-0000-4000-8000-000000000247"
  val a="60000000-0000-4000-8000-000000000241"
  val b="60000000-0000-4000-8000-000000000242"
  val one=nativeCommissionAllocation("$line $appt $a:4000 $b:6000")
  check(one.toString()==nativeCommissionAllocation("$line $appt $b:6000 $a:4000").toString())
  check(runCatching{nativeCommissionAllocation("$line $appt $a:4000 $b:6001")}.isFailure)
  check(runCatching{nativeCommissionRefund("$a 1200 50\n$a 1200 50")}.isFailure)
  file("split.json").writeText(one.toString())
  file("refund.json").writeText(nativeCommissionRefund("$a 1200 50").toString())
 }
 @Test fun restore(){
  val s=file("site.csv").readText()
  check(s.contains("2026-12-26,6,2,3,3000,2,1")&&s.contains("2026-12-27,6,2,3,6000,3,1"))
  check(!file("personal.csv").readText().contains("revenue"))
  check(file("event.ics").readText().contains("SEQUENCE:3"))
  check(file("cancel.ics").readText().contains("SEQUENCE:4"))
  check(file("split.json").readText().contains("4000"))
  check(file("refund.json").readText().contains("1200"))
 }
}