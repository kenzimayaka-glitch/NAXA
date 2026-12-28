package cm.naxa.naxa360

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.OffsetDateTime
import org.json.JSONObject

internal const val PERSONAL_EDITION="naxa360-personal-20261225.1"
internal fun calendarDay(text:String):LocalDate {
    require(text.matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}")))
    return LocalDate.parse(text).also { require(it.year>=1) }
}
private fun amount(raw:String):Long {
    require(raw.matches(Regex("0|[1-9][0-9]{0,11}")))
    return raw.toLong()
}
internal data class PersonalValues(val label:String,val unit:String,val target:Long,val actual:Long?) {
    init {
        require(label.isNotBlank() && label.length<=60 && unit.isNotBlank() && unit.length<=20)
        require(listOf(label,unit).all{it==it.trim() && it.none(Char::isISOControl)})
        require(target in 1..999999999999L && (actual==null || actual in 0..999999999999L))
    }
    fun indicators():PersonalMetrics?=actual?.let {
        val bps=it.toBigDecimal().movePointRight(4).divide(target.toBigDecimal(),0,RoundingMode.HALF_UP).longValueExact()
        PersonalMetrics(it>=target,maxOf(0L,target-it),maxOf(0L,it-target),bps,it>0L)
    }
}
internal data class PersonalMetrics(val attained:Boolean,val remaining:Long,val excess:Long,val bps:Long,val positiveActual:Boolean) {
    fun percent(english:Boolean):String{
        val exact=BigDecimal.valueOf(bps,2).stripTrailingZeros().toPlainString()
        val display=when{
            bps==0L && remaining>0L && positiveActual -> "< 0.01"
            !attained && bps==10000L -> "< 100"
            attained && excess>0L && bps==10000L -> "> 100"
            else -> exact
        }
        return if(english)display+"%" else display.replace('.',',')+" %"
    }
}
internal data class PersonalEdit(val label:String="",val unit:String="",val target:String="",val actual:String="",val reason:String=""){
    fun values(day:LocalDate,today:LocalDate,previous:PersonalValues?):PersonalValues {
        require(reason.trim()==reason && reason.length<=120 && reason.none(Char::isISOControl))
        require(previous==null || reason.isNotBlank())
        val result=PersonalValues(label,unit,amount(target),actual.takeUnless{it.isEmpty()}?.let(::amount))
        require(result!=previous && (day<=today || result.actual==null))
        return result
    }
    fun encoded(base:Int,id:String)=JSONObject().put("base",base).put("event",id).put("label",label)
        .put("unit",unit).put("target",target).put("actual",if(actual.isEmpty())JSONObject.NULL else actual).put("reason",reason)
}
internal data class PersonalRecord(val revision:Int,val id:String,val at:String,val values:PersonalValues,val reason:String) {
    fun edit()=PersonalEdit(values.label,values.unit,values.target.toString(),values.actual?.toString().orEmpty())
}
internal data class PersonalDay(val day:LocalDate,val today:LocalDate,val rows:List<PersonalRecord>,val days:List<LocalDate>){
    val latest get()=rows.firstOrNull()
    val revision get()=latest?.revision?:0
    companion object {
        fun decode(body:JSONObject,actor:String,site:String,date:LocalDate):PersonalDay{
            check(body.get("actor")==actor && body.get("site")==site && body.get("day")==date.toString())
            val today=calendarDay(body.getString("today"))
            val rev=body.getInt("revision")
            val list=body.getJSONArray("history")
            check(rev>=0 && list.length()==minOf(rev,30))
            val rows=List(list.length()){index->
                val item=list.getJSONObject(index)
                val version=item.getInt("revision")
                check(version==rev-index && validSite(item.getString("event")))
                val at=item.getString("at")
                OffsetDateTime.parse(at)
                val values=PersonalValues(item.get("label") as String,item.get("unit") as String,
                    amount(item.get("target") as String),item.get("actual").let{if(it===JSONObject.NULL)null else amount(it as String)})
                val reason=item.get("reason") as String
                check((version==1 || reason.isNotBlank()) && reason.length<=120 && reason.none(Char::isISOControl))
                check(date<=today || values.actual==null)
                PersonalRecord(version,item.getString("event"),at,values,reason)
            }
            check(rows.map{it.id}.distinct().size==rows.size)
            val expected=rows.firstOrNull()?.values?.indicators()
            if(expected==null)check(body.get("metrics")===JSONObject.NULL)
            else {
                val m=body.getJSONObject("metrics")
                check(m.get("attained")==expected.attained && m.get("remaining")==expected.remaining.toString() &&
                    m.get("excess")==expected.excess.toString() && m.get("bps")==expected.bps.toString())
            }
            val dates=body.getJSONArray("days")
            val days=List(dates.length()){calendarDay(dates.getString(it))}
            check(days.size<=60 && days==days.distinct().sortedDescending() && (rev>0 || date !in days))
            return PersonalDay(date,today,rows,days)
        }
    }
}

internal class PersonalAccess private constructor(val actor:String,val site:String,val token:String,val expiry:Long,val today:LocalDate,val bookSync:Boolean,val time:ServerTime?){
    companion object{
        fun from(body:JSONObject,actor:String,token:String,expires:Long,now:Long,time:ServerTime?=null):PersonalAccess{
            check(body.get("actor")==actor && validSite(actor) && body.get("edition")==PERSONAL_EDITION &&
                body.get("role")=="personal-owner" && validSite(body.getString("site")))
            val accepted=OffsetDateTime.parse(body.getString("acceptedAt")).toInstant().toEpochMilli()
            val until=body.getLong("expiresAt")
            time?.checkIssued(accepted)
            check(accepted>0 && accepted<=now && until>accepted && until>now && until<=accepted+900001L && expires>now)
            return PersonalAccess(actor,body.getString("site"),token,minOf(expires,until),calendarDay(body.getString("today")),body.opt("bookSync")==true,time)
        }
    }
}

internal class PersonalRefused:Exception()
internal class PersonalConflict:Exception()

internal class PersonalConnection(val access:PersonalAccess,val session:ReadSession){
    fun load(day:LocalDate,previous:PersonalDay?=null,edit:PersonalEdit?=null,id:String=""):PersonalDay {
        val params=JSONObject().put("actor",access.actor).put("site",access.site).put("day",day.toString())
        fun call():PersonalDay{
            val (code,body)=session.post("/rest/v1/rpc/naxa360_personal_day",JSONObject().put("p",params))
            if(code==401 || code==403 || session.remaining()==0L)throw PersonalRefused()
            if(code==409)throw PersonalConflict()
            check(code==200 && body!=null)
            return PersonalDay.decode(body,access.actor,access.site,day)
        }
        if(edit==null)return call()
        require(previous!=null && previous.day==day && validSite(id))
        val values=edit.values(day,previous.today,previous.latest?.values)
        params.put("entry",edit.encoded(previous.revision,id))
        val ack=call()
        val record=checkNotNull(ack.latest)
        if(record.id!=id || record.revision!=previous.revision+1 || values!=record.values || edit.reason!=record.reason)
            throw PersonalConflict()
        params.remove("entry")
        return call().also{if(it.latest!=record)throw PersonalConflict()}
    }
}
