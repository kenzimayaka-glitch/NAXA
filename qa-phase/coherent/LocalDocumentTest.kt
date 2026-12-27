package cm.naxa.naxaservices

import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.Test
import java.io.File
import java.time.Instant
import androidx.room.Room
import cm.naxa.naxaservices.data.*
import kotlinx.coroutines.runBlocking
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
 
 @Test fun cycles()=runBlocking<Unit>{
  val context=InstrumentationRegistry.getInstrumentation().targetContext
  val name="qa-profile-parity.db"
  context.deleteDatabase(name)
  val db=Room.databaseBuilder(context,NsServicesDatabase::class.java,name).build()
  val repo=NaxaServicesLocalRepository(db)
  val dao=db.naxaServicesDao()
  val expected=JSONObject("""{"fields":{"coiffure":{"style":"coupe","technique":"Recette"},"couture":{"garment":"Vêtement recette","measurements":"Mesures recette"},"beaute":{"treatment":"soin_visage","protocol":"Recette"},"parfumerie":{"product":"Parfum recette","format":"30ml"},"reparation":{"device":"Appareil recette","fault":"Panne recette"},"menuiserie":{"piece":"Meuble recette","dimensions":"Mesures recette"},"garage":{"vehicle":"Véhicule recette","fault":"Panne recette"},"nettoyage":{"site":"Site recette","tasks":"Tâches recette"},"domicile":{"address":"Adresse recette","service":"Prestation recette"},"impression":{"format":"A6","quantity":"1"},"photo_evenementiel":{"event":"Événement recette","date":"2028-02-29","deliverables":"Livrables recette"},"autre":{"service":"Service recette","specifications":"Recette"},"pressing":{"garments":"Veste","care":"Nettoyage","promised_at":"2028-02-29"}},"stages":{"coiffure":["received","approved","in_progress","quality_check","ready","delivered","closed"],"beaute":["received","approved","in_progress","quality_check","ready","delivered","closed"],"couture":["received","measurement","fitting","ready","delivered","closed"],"parfumerie":["received","quote_pending","approved","in_progress","quality_check","ready","delivered","closed"],"reparation":["received","diagnostic","quote_pending","approved","in_progress","quality_check","ready","delivered","closed"],"garage":["received","diagnostic","quote_pending","approved","in_progress","quality_check","ready","delivered","closed"],"menuiserie":["received","diagnostic","quote_pending","approved","fabrication","quality_check","ready","delivered","closed"],"nettoyage":["received","approved","planning","on_site","in_progress","quality_check","ready","delivered","closed"],"domicile":["received","approved","planning","on_site","in_progress","quality_check","ready","delivered","closed"],"impression":["received","proof_ready","production","quality_check","ready","delivered","closed"],"photo_evenementiel":["received","planning","shooting","post_production","quality_check","ready","delivered","closed"],"autre":["received","approved","in_progress","quality_check","ready","delivered","closed"],"pressing":["received","in_progress","ready","picked_up"]}}""")
  val roles=listOf("promoter","network_manager","site_manager","receptionist","workstation_manager","cashier","hair_stylist","pressing_operator","stock_manager","accountant")
  val checks=StringBuilder()
  val records=StringBuilder()
  var denied=0
  var permitted=0
  try{
   for(profile in expected.getJSONObject("stages").keys().asSequence().toList().sorted()){
    val steps=expected.getJSONObject("stages").getJSONArray(profile)
    val path=(0 until steps.length()).map{steps.getString(it)}
    val fields=expected.getJSONObject("fields").getJSONObject(profile)
    val values=fields.keys().asSequence().toList().associateWith{fields.getString(it)}
    val flow=ActivityWorkflows.get(profile)
    check(flow.profile==profile)
    check(ActivityWorkflows.validate(profile,values).isEmpty()){profile+" invalid "+ActivityWorkflows.validate(profile,values)}
    check(ActivityWorkflows.validate(profile,emptyMap()).isNotEmpty())
    val laundry=profile=="pressing"
    val route=if(laundry)AppRoute.PRESSING else AppRoute.WORK_ORDERS
    for(mode in listOf("solo","single_site_multi_workstation","multi_site_network")){
     val org="$profile-$mode"
     val sites=if(mode=="multi_site_network")2 else 1
     val posts=if(mode=="solo")1 else 2
     for(siteIndex in 1..sites)for(postIndex in 1..posts){
      val site="$org-$siteIndex"
      val post=if(mode=="solo")null else "$site-$postIndex"
      if(post!=null)dao.insertWorkstation(LocalWorkstation(post,org,site,post,post,"cashier",1,createdAtMillis=1L))
      for(role in roles){
       val allowed=role in listOf("promoter","network_manager","site_manager","receptionist")||laundry&&role=="pressing_operator"
       check(canAccessConfiguredRoute(route,role,profile)==allowed){"route $profile $role"}
       checks.append("$profile/$mode/$siteIndex/$postIndex/$role:").append(if(allowed)path.joinToString(",") else "DENIED").append("\n")
       if(!allowed){denied++;continue}
       permitted++
       val id:String
       if(laundry){
        var row=repo.createPressingOrder(org,site,post,"Client","699000001","Veste",5000,0,System.currentTimeMillis()+86400000L,role)
        id=row.id
        check(row.status==path.first())
        for(stage in path.drop(1)){
         val stale=row
         repo.advancePressingOrder(row,role,"Avancement")
         row=checkNotNull(dao.findPressingOrder(id,org,site))
         check(row.status==stage&&row.workstationId==post)
         check(runCatching{repo.advancePressingOrder(stale,role,"Doublon")}.isFailure)
        }
        check(dao.findPressingOrder(id,org,"other")==null)
       }else{
        val kind=if(flow.recordType=="retail")"work_order" else flow.recordType
        val meta=JSONObject().put("activity",profile).put("activity_profile",profile).put("fields",fields)
          .put("journey",flow.journey).put("workflow_version",2).put("workflowVersion",2)
        val created=repo.createManagementRecord(org,site,kind,"WORK-$permitted","Essai","Client",5000,0,null,"received",meta.toString(),role,post)
        id=created.id
        check(created.status==path.first())
        for(stage in path.drop(1)){
         val after=repo.transitionManagementRecord(org,site,id,stage,"Avancement",role)
         check(after.status==stage&&after.workstationId==post)
         check(runCatching{repo.transitionManagementRecord(org,site,id,stage,"Doublon",role)}.isFailure)
        }
        check(dao.findManagementRecord(org,"other",id)==null)
       }
       records.append(listOf(org,site,post?:"-",id,path.last()).joinToString("|")).append("\n")
      }
     }
    }
   }
   check(permitted==371&&denied==539)
   file("cycles.txt").writeText(checks.toString())
   file("rows.txt").writeText(records.toString())
  }finally{db.close()}
 }
 @Test fun reopen()=runBlocking<Unit>{
  val context=InstrumentationRegistry.getInstrumentation().targetContext
  val db=Room.databaseBuilder(context,NsServicesDatabase::class.java,"qa-profile-parity.db").build()
  try{
   val d=db.naxaServicesDao()
   val rows=file("rows.txt").readLines()
   check(rows.size==371)
   for(line in rows){
    val (org,site,post,id,last)=line.split("|")
    if(last=="picked_up"){
     val r=checkNotNull(d.findPressingOrder(id,org,site))
     check(r.status==last&&(r.workstationId?:"-")==post&&r.totalXaf==5000L)
    }else{
     val r=checkNotNull(d.findManagementRecord(org,site,id))
     check(r.status==last&&(r.workstationId?:"-")==post&&r.amountXaf==5000L)
    }
   }
  }finally{db.close()}
 }
}