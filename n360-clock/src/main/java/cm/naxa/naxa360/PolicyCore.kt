package cm.naxa.naxa360

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.*
import java.util.Currency

internal enum class PolicyUnit { COUNT, MINOR, BPS, DAYS, MONTHS, HOURS, WORKDAYS, FLAG }
internal data class PolicyTerm(val amount: Long, val unit: PolicyUnit) {
    init { require(amount in 0L..1_000_000_000_000L) }
}

internal data class PolicyScope(
    val tenant:String, val organization:String?=null, val team:String?=null,
    val assignment:String?=null, val product:String?=null, val territory:String?=null,
    val segment:String?=null, val role:String?=null
) {
    val fields get() = listOf(tenant,organization,team,assignment,product,territory,segment,role)
    init {
        fields.filterNotNull().forEach { require(policyCode(it)) }
        require(team==null || organization!=null)
        require(assignment==null || team!=null)
    }
    val level get()=when {
        assignment!=null -> 3
        team!=null -> 2
        organization!=null -> 1
        else -> 0
    }
    fun covers(other:PolicyScope)=fields.zip(other.fields).all { (a,b)-> a==null || a==b }
    fun intersects(other:PolicyScope)=fields.zip(other.fields).all { (a,b)->a==null || b==null || a==b }
}

internal fun policyCode(value:String)=value.matches(Regex("[A-Za-z0-9][A-Za-z0-9_.-]{0,79}"))

internal data class PolicyProfile(
    val sector:String, val currency:String, val target:PolicyTerm, val dormant:PolicyTerm,
    val firstWeight:PolicyTerm, val secondWeight:PolicyTerm, val commission:PolicyTerm,
    val weekdays:Int, val zone:String, val rounding:RoundingMode,
    val ratio:String, val payout:String, val threshold:PolicyTerm,
    val schemaVersion:Int=1
) {
    init {
        require(schemaVersion==1 && policyCode(sector))
        require(Currency.getInstance(currency).defaultFractionDigits>=0)
        require(target.unit==PolicyUnit.COUNT)
        require(dormant.unit in setOf(PolicyUnit.DAYS,PolicyUnit.MONTHS,PolicyUnit.HOURS,PolicyUnit.WORKDAYS))
        require(dormant.amount in 1L..36500L && (dormant.unit!=PolicyUnit.MONTHS || dormant.amount<=1200))
        require(listOf(firstWeight,secondWeight,commission,threshold).all { it.unit==PolicyUnit.BPS && it.amount<=10000 })
        require(firstWeight.amount+secondWeight.amount==10000L)
        require(weekdays in 1..127)
        ZoneId.of(zone)
        require(rounding in setOf(RoundingMode.HALF_UP,RoundingMode.HALF_EVEN,RoundingMode.DOWN))
        require(PolicyTree(ratio).unit==PolicyUnit.BPS)
        require(PolicyTree(payout).unit==PolicyUnit.MINOR)
        require(payout.split(' ').all { it in setOf("sales","rate","commission","min","max","sum") })
        require("commission" in payout.split(' ') && "ratio" in ratio.split(' '))
    }
    fun working(day:LocalDate)=weekdays and (1 shl (day.dayOfWeek.value-1)) != 0
    fun deadline(last:Instant):Instant {
        val start=last.atZone(ZoneId.of(zone))
        val n=dormant.amount
        return when(dormant.unit) {
            PolicyUnit.DAYS -> start.plusDays(n)
            PolicyUnit.MONTHS -> start.plusMonths(n)
            PolicyUnit.HOURS -> start.plusHours(n)
            PolicyUnit.WORKDAYS -> {
                var d=start
                var left=n
                while(left>0) {
                    d=d.plusDays(1)
                    if(working(d.toLocalDate()))left--
                }
                d
            }
            else -> error("unit")
        }.toInstant()
    }

    // Versioned, closed grammar. Imported data never carries authority or publication rights.
    fun export():String = listOf(schemaVersion,sector,currency,target.amount,target.unit,dormant.amount,dormant.unit,
        firstWeight.amount,secondWeight.amount,commission.amount,weekdays,zone,rounding,ratio,payout,threshold.amount)
        .joinToString("|")
    companion object {
        fun parse(text:String):PolicyProfile {
            require(text.length in 1..1024 && !text.contains('\n'))
            val v=text.split('|')
            require(v.size==16)
            fun bps(i:Int)=PolicyTerm(v[i].toLong(),PolicyUnit.BPS)
            return PolicyProfile(v[1],v[2],PolicyTerm(v[3].toLong(),PolicyUnit.valueOf(v[4])),
                PolicyTerm(v[5].toLong(),PolicyUnit.valueOf(v[6])),bps(7),bps(8),bps(9),v[10].toInt(),
                v[11],RoundingMode.valueOf(v[12]),v[13],v[14],bps(15),v[0].toInt())
                .also { require(it.export()==text) }
        }
    }
}

internal data class PolicyAtom(val unit:PolicyUnit,val number:BigDecimal?)

// Postfix expressions are parsed into a bounded tree. Only the declared typed fields are readable.
internal class PolicyTree(expression:String) {
    private data class Node(val op:String,val unit:PolicyUnit,val args:List<Node>,val depth:Int)
    private val root:Node
    val unit get()=root.unit
    init {
        val fields=mapOf("facts" to PolicyUnit.COUNT,"goal" to PolicyUnit.COUNT,
            "sales" to PolicyUnit.MINOR,"rate" to PolicyUnit.BPS,"quality" to PolicyUnit.BPS,
            "weight1" to PolicyUnit.BPS,"weight2" to PolicyUnit.BPS,"limit" to PolicyUnit.BPS)
        require(expression.length in 1..256)
        val tokens=expression.split(' ')
        require(tokens.size<=32)
        val stack=mutableListOf<Node>()
        for(op in tokens) {
            val input=fields[op]
            if(input!=null) {
                stack.add(Node(op,input,emptyList(),1))
                continue
            }
            val arity=if(op=="weighted")4 else 2
            require(stack.size>=arity)
            val args=stack.takeLast(arity)
            repeat(arity) { stack.removeAt(stack.lastIndex) }
            val a=args[0].unit
            val b=args[1].unit
            val type=when(op) {
                "sum","min","max" -> {require(a==b);a}
                "gte" -> {require(a==b);PolicyUnit.FLAG}
                "ratio" -> {require(a==b && a in setOf(PolicyUnit.COUNT,PolicyUnit.MINOR));PolicyUnit.BPS}
                "commission" -> {require(a==PolicyUnit.MINOR && b==PolicyUnit.BPS);PolicyUnit.MINOR}
                "weighted" -> {
                    require(a==b && args[2].op=="weight1" && args[3].op=="weight2")
                    a
                }
                else -> throw IllegalArgumentException("Unsupported operation")
            }
            val depth=args.maxOf { it.depth }+1
            require(depth<=8)
            stack.add(Node(op,type,args,depth))
        }
        root=stack.single()
    }
    fun evaluate(fields:Map<String,PolicyAtom>,round:RoundingMode):BigDecimal? {
        fun run(n:Node):BigDecimal? {
            if(n.args.isEmpty()) {
                val v=fields[n.op] ?: throw IllegalArgumentException("Missing dependency")
                require(v.unit==n.unit)
                return v.number
            }
            val v=n.args.map { run(it) ?: return null }
            val a=v[0]
            val b=v[1]
            val scale=BigDecimal.valueOf(10000)
            return when(n.op) {
                "sum" -> a+b
                "min" -> minOf(a,b)
                "max" -> maxOf(a,b)
                "gte" -> if(a>=b) BigDecimal.ONE else BigDecimal.ZERO
                "ratio" -> if(b.signum()==0) null else a.multiply(scale).divide(b,12,round)
                "commission" -> (a*b).divide(scale,12,round)
                "weighted" -> (a*v[2]+b*v[3]).divide(scale,12,round)
                else -> error("operator")
            }
        }
        return run(root)?.setScale(0,round)
    }
}

internal data class PolicyFact(val tenant:String,val id:String,val source:String,val at:Instant,
    val minor:Long,val currency:String) {
    init {
        require(policyCode(tenant) && policyCode(id) && policyCode(source))
        require(minor in 0..1_000_000_000_000L)
    }
}
internal data class PolicyScore(val facts:Long,val goal:Long,val ratioBps:Long?,val payoutMinor:Long?,
    val weightedBps:Long?,val passed:Boolean?,val dormant:Boolean?,val working:Boolean)

internal fun PolicyProfile.calculate(tenant:String, facts:List<PolicyFact>, asOf:Instant,
    lastActivity:Instant?, qualityBps:Long?,complete:Boolean):PolicyScore {
    require(qualityBps==null || qualityBps in 0..10000)
    require(lastActivity==null || lastActivity<=asOf)
    require(facts.size<=100000 && facts.all { it.tenant==tenant && it.at<=asOf })
    val distinct=facts.associateBy { it.id }
    require(facts.all { distinct[it.id]==it })
    val n=distinct.size.toLong()
    val sum=if(complete && distinct.values.all { it.currency==currency })
        distinct.values.sumOf { it.minor } else null
    fun field(unit:PolicyUnit,num:Long?)=PolicyAtom(unit,num?.let { BigDecimal.valueOf(it) })
    val data=mapOf("facts" to field(PolicyUnit.COUNT,n.takeIf{complete}),
        "goal" to field(target.unit,target.amount),"sales" to field(PolicyUnit.MINOR,sum),
        "rate" to field(commission.unit,commission.amount),"weight1" to field(firstWeight.unit,firstWeight.amount),
        "weight2" to field(secondWeight.unit,secondWeight.amount),"quality" to field(PolicyUnit.BPS,qualityBps),
        "limit" to field(threshold.unit,threshold.amount))
    fun result(expr:String)=PolicyTree(expr).evaluate(data,rounding)?.longValueExact()
    val value=result(ratio)
    val weighted=if(value==null || qualityBps==null) null else (BigDecimal.valueOf(value)*BigDecimal.valueOf(firstWeight.amount)+
        BigDecimal.valueOf(qualityBps)*BigDecimal.valueOf(secondWeight.amount)).divide(BigDecimal.valueOf(10000),0,rounding).longValueExact()
    return PolicyScore(n,target.amount,value,result(payout),weighted,value?.let {it>=threshold.amount},
        lastActivity?.let {asOf>=deadline(it)},working(asOf.atZone(ZoneId.of(zone)).toLocalDate()))
}

internal fun PolicyProfile.commissionFor(netMinor:Long):Long? {
    require(netMinor>=0)
    return PolicyTree(payout).evaluate(mapOf("sales" to PolicyAtom(PolicyUnit.MINOR,netMinor.toBigDecimal()),
        "rate" to PolicyAtom(PolicyUnit.BPS,commission.amount.toBigDecimal())),rounding)?.longValueExact()
}
