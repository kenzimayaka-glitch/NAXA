package cm.naxa.naxa360

import java.math.BigDecimal
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.util.Locale
import kotlin.math.abs

internal data class WeekObservation(val day:LocalDate,val revision:Int?,val value:Long?)
internal data class RollingCheck(val day:LocalDate,val estimate:Long,val observed:Long,val inputs:List<WeekObservation>) {
    val error=abs(estimate-observed)
}
internal data class SeasonalBand(val estimate:Long,val low:Long,val high:Long,val checks:List<RollingCheck>){
    val meanError=BigDecimal.valueOf(checks.sumOf{it.error}).divide(BigDecimal.valueOf(checks.size.toLong()))
}
internal data class WeekdayForecast(
    val date:LocalDate,val goal:PersonalValues,val samples:List<WeekObservation>,
    val vintages:List<List<WeekObservation>>?
){
    init {
        require(samples.size==8 && samples.last().day<date)
        require(samples.indices.all{i->samples[i].day==samples.last().day.minusWeeks(7L-i)})
        require(samples.all{it.day.dayOfWeek==date.dayOfWeek})
    }
    val observed=samples.count{it.value!=null}
    val band:SeasonalBand?=if(observed!=8)null else {
        fun median(inputs:List<WeekObservation>)=inputs.map{requireNotNull(it.value)}.sorted()[1]
        val checks=(3..7).map{i->
            val inputs=vintages?.get(i-3)?:samples.subList(i-3,i)
            RollingCheck(samples[i].day,median(inputs),requireNotNull(samples[i].value),inputs)
        }
        val center=median(samples.takeLast(3))
        val radius=checks.maxOf{it.error}
        SeasonalBand(center,maxOf(0L,center-radius),center+radius,checks)
    }
}

internal fun weekdayForecast(anchor:PersonalDay,read:(LocalDate)->PersonalDay):WeekdayForecast {
    val goal=requireNotNull(anchor.latest).values
    require(anchor.day>=LocalDate.of(1,3,12) && anchor.day<=anchor.today.plusDays(7))
    var last=anchor.day.minusWeeks(1)
    if(last>=anchor.today)last=last.minusWeeks(1)
    fun load(date:LocalDate):List<PersonalRecord> {
        val value=read(date)
        if(value.day!=date || value.today!=anchor.today)throw PersonalConflict()
        return value.rows.toList()
    }
    val dates=List(8){last.minusWeeks(7L-it)}
    val records=dates.map(::load)
    // Validate all inputs after reading, including formerly missing days.
    for(i in dates.indices)if(load(dates[i])!=records[i])throw PersonalConflict()
    if(load(anchor.day)!=anchor.rows)throw PersonalConflict()
    val zone=ZoneId.of("Africa/Douala")
    fun observed(i:Int,before:LocalDate?):WeekObservation{
        // Use the highest revision known before local midnight, never the
        // preceding comparable revision if a correction removed the result.
        val cutoff=before?.atStartOfDay(zone)?.toInstant()
        val source=records[i].firstOrNull{cutoff==null || OffsetDateTime.parse(it.at).toInstant()<cutoff}
        val comparable=source?.values?.takeIf{it.label==goal.label && it.unit==goal.unit}
        return WeekObservation(dates[i],source?.revision,comparable?.actual)
    }
    // Evaluate outcomes as known before the selected day. For each historical
    // origin reconstruct its own three inputs, without later corrections.
    val known=dates.indices.map{observed(it,anchor.day)}
    val vintages=(3..7).map{i->(i-3 until i).map{observed(it,dates[i])}}
    val complete=known.all{it.value!=null} && vintages.all{window->window.all{it.value!=null}}
    // A late import or truncated history can support a clearly labelled
    // simulation only. Never mix retroactive and as-of windows.
    return if(complete) WeekdayForecast(anchor.day,goal,known,vintages)
        else WeekdayForecast(anchor.day,goal,dates.indices.map{observed(it,null)},null)
}

// One pending opportunity per normalized reference. The actor supplies
// the probabilities. Values are represented in hundredths without floats.
internal data class Opportunity(
    val reference:String,val date:LocalDate,val unit:String,val amount:Long,val probability:Int
) {
    init {
        require(reference.matches(Regex("[A-Za-z0-9][A-Za-z0-9_.-]{0,39}")))
        require(unit.isNotBlank() && unit==unit.trim() && unit.none(Char::isISOControl))
        require(amount in 1L..999999999999L && probability in 0..100)
    }
    val weight=amount*probability
}
internal data class PipelineProjection(val committed:Long?,val expected:Long,val possible:Long,val gap:Long?){
    // Endpoints assume none or all of the outstanding opportunities convert.
    // All three totals are in hundredths of the same unit.
    val scenarios=committed?.let{listOf(it*100L,it*100L+expected,(it+possible)*100L)}
}
internal fun WeekdayForecast.project(rows:List<Opportunity>):PipelineProjection {
    require(rows.size in 1..20)
    require(rows.map{it.reference.uppercase(Locale.ROOT)}.toSet().size==rows.size)
    require(rows.all{it.date==date && it.unit==goal.unit})
    val weighted=rows.sumOf{it.weight}
    val unweighted=rows.sumOf{it.amount}
    // Keep the historical estimate separate. Adding it to the weighted
    // pipeline would count the same potential sales twice.
    val gap=goal.actual?.let{maxOf(0L,(goal.target-it)*100L-weighted)}
    return PipelineProjection(goal.actual,weighted,unweighted,gap)
}
internal fun weightedUnits(hundredths:Long,english:Boolean):String {
    val digits=BigDecimal.valueOf(hundredths,2).stripTrailingZeros().toPlainString()
    return if(english)digits else digits.replace('.',',')
}
