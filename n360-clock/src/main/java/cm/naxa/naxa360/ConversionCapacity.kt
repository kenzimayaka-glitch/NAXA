package cm.naxa.naxa360

import java.math.RoundingMode
import java.time.LocalDate
import java.util.Locale
import kotlin.math.sqrt

// The actor/site pair is checked by PersonalConnection on each call. Compare
// the immutable revisions, not the changing index of the 60 most recent dates.
internal fun performanceWeek(anchor:PersonalDay,includeAnchor:Boolean,read:(LocalDate)->PersonalDay):List<PersonalDay>{
    require(anchor.day>=LocalDate.of(1,1,8))
    fun checked(date:LocalDate):PersonalDay {
        val item=read(date)
        if(item.day!=date || item.today!=anchor.today)throw PersonalConflict()
        return item
    }
    val days=List(7){checked(anchor.day.minusDays((if(includeAnchor)6L else 7L)-it))}
    if(includeAnchor && days.last().rows!=anchor.rows)throw PersonalConflict()
    for(item in days)if(checked(item.day).rows!=item.rows)throw PersonalConflict()
    if(!includeAnchor && checked(anchor.day).rows!=anchor.rows)throw PersonalConflict()
    return days
}
private fun shortCode(raw:String):String {
    val code=raw.trim()
    require(code.matches(Regex("[a-zA-Z0-9][a-zA-Z0-9_-]{0,11}")))
    return code.uppercase(Locale.ROOT)
}
private fun members(raw:String):List<String>{
    val ids=raw.split(',').map(::shortCode)
    require(ids.size==ids.distinct().size)
    return ids
}

// CV7 reserves a tagged personal goal for the entrants of one day. Both lists
// are in the versioned label so a same-count correction changes the revision.
internal data class Intake(val name:String,val entrants:List<String>,val won:List<String>?) {
    fun edit(reason:String)=PersonalEdit(
        "CV7:"+name+":"+entrants.joinToString(",")+":"+(won?.joinToString(",")?.ifEmpty{"-"}?:"?"),
        "prospects",entrants.size.toString(),won?.size?.toString().orEmpty(),reason.trim()
    )
}
internal fun intake(day:LocalDate,today:LocalDate,group:String,all:String,wins:String):Intake {
    require(day<=today)
    val entrants=members(all)
    val won=when(wins.trim()){
        "?"->null
        "-"->emptyList()
        else->members(wins)
    }
    if(won!=null)require(day.plusDays(7)<=today && entrants.containsAll(won))
    return Intake(shortCode(group),entrants,won).also{require(it.edit("").label.length<=60)}
}
internal fun PersonalDay.intakeOrNull():Intake? {
    val v=latest?.values?:return null
    if(!v.label.startsWith("CV7:") || v.unit!="prospects")return null
    val fields=v.label.split(':')
    require(fields.size==4)
    val parsed=intake(day,today,fields[1],fields[2],fields[3])
    val edit=parsed.edit("")
    require(edit.label==v.label && edit.unit==v.unit && v.target==parsed.entrants.size.toLong() && v.actual==parsed.won?.size?.toLong())
    return parsed
}
internal data class ConversionStudy(val name:String,val days:List<PersonalDay>){
    val matches=days.mapNotNull{day->day.intakeOrNull()?.takeIf{it.name==name}?.let{day to it}}
    init{
        require(matches.isNotEmpty())
        val ids=matches.flatMap{it.second.entrants}
        require(ids.size==ids.distinct().size)
    }
    val known=matches.filter{it.second.won!=null}
    val leads=known.sumOf{it.second.entrants.size}
    val conversions=known.sumOf{requireNotNull(it.second.won).size}
    val percent=if(leads==0)null else (conversions*100).toBigDecimal().divide(leads.toBigDecimal(),2,RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
    // Wilson 95% for a binomial proportion. This quantifies sampling variation,
    // not the accuracy of a self-reported source or the missing intake dates.
    val interval=if(leads==0)null else {
        val z=1.959963984540054
        val n=leads.toDouble()
        val p=conversions/n
        val center=p+z*z/(2*n)
        val radius=z*sqrt((p*(1-p)+z*z/(4*n))/n)
        val scale=1+z*z/n
        maxOf(0.0,(center-radius)/scale)*100 to minOf(1.0,(center+radius)/scale)*100
    }
}
internal fun conversions(anchor:PersonalDay,read:(LocalDate)->PersonalDay):ConversionStudy {
    val cohort=requireNotNull(anchor.intakeOrNull())
    return ConversionStudy(cohort.name,performanceWeek(anchor,true,read))
}

internal data class StaffSegment(val person:String,val team:String,val first:Int,val last:Int,
    val minutes:Int,val away:Int,val potential:Int){
    init {
        require(shortCode(person)==person && shortCode(team)==team)
        require(first in 1..7 && last in first..7 && minutes in 0..1440 && potential in 0..300)
        require(away in 0..minutes*(last-first+1))
    }
    val available=minutes*(last-first+1)-away
    val weight=available.toLong()*potential
}
internal fun staffSegment(fields:List<String>):StaffSegment{
    require(fields.size==7)
    fun n(i:Int)=fields[i].also{require(it.matches(Regex("[0-9]{1,5}")))}.toInt()
    return StaffSegment(shortCode(fields[0]),shortCode(fields[1]),n(2),n(3),n(4),n(5),n(6))
}
internal fun validateRoster(segments:List<StaffSegment>,complete:Boolean){
    require(segments.size in 1..70)
    for(person in segments.groupBy{it.person}.values){
        val days=person.flatMap{(it.first..it.last).toList()}
        require(days.size==days.distinct().size && (!complete || days.size==7))
    }
}
internal data class Allocation(val parts:Map<StaffSegment,Long>,val days:List<PersonalDay>){
    val total=parts.values.sum()
    val people=parts.entries.groupBy{it.key.person}.mapValues{it.value.sumOf{entry->entry.value}}
    val teams=parts.entries.groupBy{it.key.team}.mapValues{it.value.sumOf{entry->entry.value}}
}
// Hamilton allocation in canonical order. Zero-weight subgroups can only
// receive zero. Multiplication may exceed Long even for a valid 12-digit goal.
private fun divideCapacity(total:Long,weights:List<Long>):List<Long>{
    if(total==0L)return List(weights.size){0L}
    val denominator=weights.sum().also{require(it>0)}.toBigInteger()
    val qr=weights.map{(total.toBigInteger()*it.toBigInteger()).divideAndRemainder(denominator)}
    val amounts=qr.map{it[0].toLong()}.toMutableList()
    val remaining=(total-amounts.sum()).toInt()
    check(remaining in 0 until weights.size)
    val rank=weights.indices.sortedWith(compareByDescending<Int>{qr[it][1]}.thenBy{it})
    for(i in rank.take(remaining))amounts[i]=amounts[i]+1L
    return amounts
}

internal fun capacityPlan(anchor:PersonalDay,segments:List<StaffSegment>,read:(LocalDate)->PersonalDay):Allocation {
    validateRoster(segments,true)
    val base=requireNotNull(anchor.latest).values
    require(anchor.intakeOrNull()==null)
    require(segments.any{it.weight>0})
    val days=performanceWeek(anchor,false,read)
    val total=days.sumOf{day->
        val value=requireNotNull(day.latest).values
        require(value.label==base.label && value.unit==base.unit)
        value.target
    }
    // Allocate once per person and team so editing a segment boundary cannot
    // take a remainder from someone else. Only then divide each fixed share
    // across its dates, including a transfer back to a previous team.
    val groups=segments.sortedWith(compareBy<StaffSegment>{it.person}.thenBy{it.first}.thenBy{it.team})
        .groupBy{it.person to it.team}.values.toList()
    val budgets=divideCapacity(total,groups.map{group->group.sumOf{it.weight}})
    val values=mutableMapOf<StaffSegment,Long>()
    groups.forEachIndexed{i,group->
        val amounts=divideCapacity(budgets[i],group.map{it.weight})
        check(amounts.sum()==budgets[i])
        group.forEachIndexed{j,segment->values[segment]=amounts[j]}
    }
    val shares=segments.associateWith{values.getValue(it)}
    return Allocation(shares,days).also{
        check(it.total==total && it.people.values.sum()==total && it.teams.values.sum()==total)
    }
}
