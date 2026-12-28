package cm.naxa.naxa360

import java.math.RoundingMode
import java.time.LocalDate

internal data class TrendPoint(val day:LocalDate,val record:PersonalRecord?)
internal data class WeeklyEstimate(val median:Long,val low:Long,val high:Long,val lastError:Long)
internal data class PersonalTrend(
    val day:LocalDate,val goal:PersonalValues,val history:List<TrendPoint>
) {
    init {
        require(history.size==7 && history.indices.all { history[it].day==day.minusDays(7L-it) })
    }
    fun comparable(record:PersonalRecord?):Boolean =
        record!=null && record.values.let { it.label==goal.label && it.unit==goal.unit }
    private val comparableDays=history.mapNotNull { point ->
        point.record?.takeIf { comparable(it) && it.values.actual!=null }?.values
    }
    val count=comparableDays.size
    val amount=comparableDays.sumOf { requireNotNull(it.actual) }
    val target=comparableDays.sumOf { it.target }
    // The rate is weighted by the actual targets, not by number of days.
    val metrics:PersonalMetrics?=if(count==0)null else PersonalMetrics(
        amount>=target,maxOf(0L,target-amount),maxOf(0L,amount-target),
        amount.toBigDecimal().movePointRight(4).divide(target.toBigDecimal(),0,RoundingMode.HALF_UP).longValueExact(),
        amount>0L
    )
    // A transparent baseline for the selected day. Its own measurement
    // never enters the estimate. Back-test yesterday using the preceding five.
    val estimate:WeeklyEstimate?=if(count!=7)null else {
        val actuals=comparableDays.map { requireNotNull(it.actual) }
        val ordered=actuals.sorted()
        val priorMedian=actuals.subList(1,6).sorted()[2]
        WeeklyEstimate(ordered[3],ordered.first(),ordered.last(),kotlin.math.abs(actuals.last()-priorMedian))
    }
}

/** Independent authenticated reads, never a cross-account cache. Abort on
 * a lost grant, midnight change, inconsistent anchor or unavailable service. */
internal fun personalTrend(current:PersonalDay,read:(LocalDate)->PersonalDay):PersonalTrend {
    val goal=requireNotNull(current.latest).values
    require(current.day<=current.today && current.day>=LocalDate.of(1,1,8))
    val history=List(7){ index->
        val date=current.day.minusDays(7L-index)
        val prior=read(date)
        if(prior.day!=date || prior.today!=current.today)throw PersonalConflict()
        TrendPoint(date,prior.latest)
    }
    val check=read(current.day)
    if(check.day!=current.day || check.today!=current.today || check.latest!=current.latest)throw PersonalConflict()
    return PersonalTrend(current.day,goal,history)
}

// One scale per seven-day window. No interpolation across gaps or incompatible units.
internal fun PersonalTrend.plotMaximum(): Long? = history.mapNotNull { point ->
    val values = point.record?.takeIf { comparable(it) }?.values ?: return@mapNotNull null
    val observed = values.actual ?: return@mapNotNull null
    maxOf(observed, values.target)
}.maxOrNull()?.takeIf { it > 0L }
