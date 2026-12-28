package cm.naxa.naxa360

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

// A fixed vocabulary, no parser or dynamic code from a remote catalogue.
internal enum class KpiMeasure(val fr:String,val en:String,val formula:String,val kind:Char) {
    OUTPUT("Réalisé","Actual","Σ x",'u'),
    GOAL("Objectif","Target","Σ t",'u'),
    DAILY("Moyenne journalière","Daily average","Σ x / n",'a'),
    DAILY_TARGET("Cible moyenne","Average target","Σ t / n",'a'),
    RATE("Taux global","Aggregate rate","100 × Σ x / Σ t",'%'),
    AVERAGE_RATE("Moyenne des taux","Average of rates","100 × Σ (x / t) / n",'%'),
    GAP("Écart favorable","Favourable gap","s × (Σ x − Σ t)",'u'),
    LEFT("Effort restant","Remaining gap","max(0, −écart)",'u'),
    DAYS_OK("Jours conformes","Days meeting goal","Σ [s × (x − t) ≥ 0]",'d'),
    SUCCESS("Fréquence de réussite","Hit rate","100 × jours conformes / n",'%'),
    LOW("Minimum","Lowest","min x",'u'),
    HIGH("Maximum","Highest","max x",'u')
}
internal data class KpiFact(val day:LocalDate,val revision:Int,val id:String,val value:PersonalValues)
internal data class KpiSeries(val unit:String,val caption:String,val horizon:Int,val rows:List<KpiFact>,val ignored:Int){
    init {
        require(horizon in setOf(1,7,14,28) && rows.size+ignored==horizon && ignored>=0)
        require(rows.map{it.id}.distinct().size==rows.size && rows.zipWithNext().all{(a,b)->a.day<b.day})
        require(rows.all{it.revision>0 && it.id.isNotBlank() && it.value.unit==unit && it.value.label==caption && it.value.actual!=null})
    }
    // Days with an unknown measurement are never substituted with zero.
    fun result(key:KpiMeasure,minimise:Boolean):BigDecimal?{
        if(rows.isEmpty())return null
        fun Long.bd()=BigDecimal.valueOf(this)
        fun ratio(a:BigDecimal,b:BigDecimal)=a.divide(b,24,RoundingMode.HALF_UP)
        val n=rows.size.toLong().bd()
        val actual=rows.map{requireNotNull(it.value.actual)}
        val x=actual.sum().bd()
        val t=rows.sumOf{it.value.target}.bd()
        val sign=if(minimise)-1L else 1L
        val gap=(x-t)*sign.bd()
        val wins=rows.count{(requireNotNull(it.value.actual)-it.value.target)*sign>=0}.toLong().bd()
        val factor=100L.bd()
        return when(key){
            KpiMeasure.OUTPUT -> x
            KpiMeasure.GOAL -> t
            KpiMeasure.DAILY -> ratio(x,n)
            KpiMeasure.DAILY_TARGET -> ratio(t,n)
            KpiMeasure.RATE -> ratio(x*factor,t)
            KpiMeasure.AVERAGE_RATE -> ratio(rows.fold(BigDecimal.ZERO){a,r->
                a+ratio(requireNotNull(r.value.actual).bd()*factor,r.value.target.bd())
            },n)
            KpiMeasure.GAP -> gap
            KpiMeasure.LEFT -> (-gap).max(BigDecimal.ZERO)
            KpiMeasure.DAYS_OK -> wins
            KpiMeasure.SUCCESS -> ratio(wins*factor,n)
            KpiMeasure.LOW -> actual.minOrNull()!!.bd()
            KpiMeasure.HIGH -> actual.maxOrNull()!!.bd()
        }.setScale(4,RoundingMode.HALF_UP).stripTrailingZeros()
    }
}
internal fun readKpiSeries(anchor:PersonalDay,horizon:Int,read:(LocalDate)->PersonalDay):KpiSeries{
    require(horizon in setOf(1,7,14,28) && anchor.day<=anchor.today && anchor.day.minusDays(horizon.toLong()).year>=1)
    val goal=requireNotNull(anchor.latest).values
    val days=List(horizon){anchor.day.minusDays((horizon-it).toLong())}
    fun latest(day:LocalDate):PersonalRecord? {
        val src=read(day)
        if(src.day!=day || src.today!=anchor.today)throw PersonalConflict()
        return src.latest
    }
    val snapshot=days.map(::latest)
    days.forEachIndexed{i,d->if(snapshot[i]!=latest(d))throw PersonalConflict()}
    if(latest(anchor.day)!=anchor.latest)throw PersonalConflict()
    val rows=days.mapIndexedNotNull{i,day->
        snapshot[i]?.takeIf{it.values.unit==goal.unit && it.values.label==goal.label && it.values.actual!=null}
            ?.let{KpiFact(day,it.revision,it.id,it.values)}
    }
    return KpiSeries(goal.unit,goal.label,horizon,rows,horizon-rows.size)
}
