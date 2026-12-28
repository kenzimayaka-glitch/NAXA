package cm.naxa.naxa360

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

internal enum class StudioGrant { PROFILE, IMPORT, LIMITS }
internal data class StudioCatalog(val grants:Set<StudioGrant>,val mandatory:Boolean) {
    fun allows(g:StudioGrant)=g in grants
    init {require(StudioGrant.IMPORT !in grants || StudioGrant.PROFILE in grants)}
}

internal fun RuleLimits.wire()=listOf("L1",escalation.amount,escalation.unit,channel,quota.amount,cap.amount,
    PolicyRight.entries.filter { it in delegations }.joinToString(","){it.name},
    bands.joinToString(","){it.from.amount.toString()+":"+it.rate.amount}).joinToString("|")

internal fun readLimits(value:String,tenant:String,version:Int,profile:PolicyProfile):RuleLimits {
    require(value.length<=1500)
    val f=value.split('|')
    require(f.size==8 && f[0]=="L1")
    fun minor(v:String)=PolicyTerm(v.toLong(),PolicyUnit.MINOR)
    val spec=RuleLimits(tenant,version,profile.currency,PolicyTerm(f[1].toLong(),PolicyUnit.valueOf(f[2])),
        AutoChannel.valueOf(f[3]),PolicyTerm(f[4].toLong(),PolicyUnit.COUNT),f[6].split(',').map { PolicyRight.valueOf(it) }.toSet(),
        f[7].split(',').map { row->
            val pair=row.split(':')
            CommissionBand(minor(pair[0]),PolicyTerm(pair[1].toLong(),PolicyUnit.BPS))
        },minor(f[5]))
    require(spec.wire()==value && spec.bands.first().rate==profile.commission)
    return spec
}

@Composable private fun limitOption(code:String):String=when(code) {
    "DAYS"->journeyText("Jours","Days","أيام")
    "WORKDAYS"->journeyText("Jours ouvrés","Working days","أيام عمل")
    "HOURS"->journeyText("Heures","Hours","ساعات")
    "IN_APP"->journeyText("Dans l’application","In app","داخل التطبيق")
    "PUSH"->journeyText("Notification","Push notification","إشعار")
    "EMAIL"->journeyText("Courriel","Email","بريد إلكتروني")
    "WHATSAPP"->"WhatsApp"
    "READ"->journeyText("Lecture","Read","قراءة")
    "READ,EDIT"->journeyText("Lecture et édition","Read and edit","قراءة وتعديل")
    "READ,EDIT,IMPORT"->journeyText("Lecture, édition et import","Read, edit and import","قراءة وتعديل واستيراد")
    else->code.ifBlank { "—" }
}

@Composable internal fun LimitSummary(encoded:String,tag:String) {
    val p=encoded.split('|')
    val deadline=p[1]+" "+limitOption(p[2])
    val quota=limitOption(p[3])+" · "+journeyText("Quota","Quota","الحصة")+" "+p[4]
    val cap=journeyText("Plafond en unités mineures","Cap in minor units","الحد بالوحدات الصغرى")+" "+p[5]
    val tiers=p[7].split(',').joinToString("\n") { it.replace(":"," → ") }
    Text(listOf(deadline,quota,cap,limitOption(p[6]),
        journeyText("Seuil → taux (pb)","Threshold → rate (bps)","الحد والنسبة بنقاط الأساس"),tiers)
        .joinToString("\n"),Modifier.testTag(tag))
}

@Composable internal fun LimitEditor(parts:List<String>,change:(List<String>)->Unit) {
    fun update(index:Int,value:String) {change(parts.toMutableList().also { it[index]=value })}
    Text(journeyText("Délais et plafonds","Deadlines and caps","المهل والحدود"),style=MaterialTheme.typography.titleMedium)
    val labels=listOf("",
        journeyText("Délai d’escalade","Escalation interval","مهلة التصعيد"),
        journeyText("Unité","Unit","الوحدة"),
        journeyText("Canal","Channel","القناة"),
        journeyText("Quota partagé","Shared quota","الحصة المشتركة"),
        journeyText("Plafond en unités mineures","Cap in minor units","الحد بالوحدات الصغرى"),
        journeyText("Délégation","Delegation","التفويض"),
        journeyText("Paliers en unités mineures et taux en pb","Minor unit bands and rates in bps","الشرائح والنسب بنقاط الأساس"))
    val options=mapOf(2 to listOf("DAYS","WORKDAYS","HOURS"),3 to AutoChannel.entries.map { it.name },
        6 to listOf("READ","READ,EDIT","READ,EDIT,IMPORT"))
    for(i in 1..7)key(i) {
        val choices=options[i]
        if(choices==null) {
            OutlinedTextField(parts[i],{ raw->
                val value=raw.map { if(it.isDigit())it.digitToInt().digitToChar() else it }.joinToString("")
                if(value.length<=(if(i==7)1300 else 13) && value.all { it.isDigit() || (i==7 && it in ",:") })update(i,value)
            },Modifier.fillMaxWidth().testTag("limit-"+i),label={Text(labels[i])},singleLine=i!=7)
        } else {
            var menu by remember { mutableStateOf(false) }
            Box {
                OutlinedButton({menu=true},Modifier.fillMaxWidth().testTag("limit-"+i)) {
                    Text(labels[i]+" · "+limitOption(parts[i]))
                }
                DropdownMenu(menu,{menu=false}) {
                    choices.forEach { option ->
                        DropdownMenuItem({Text(limitOption(option))},{update(i,option);menu=false},Modifier.testTag("choice-"+option))
                    }
                }
            }
        }
    }
    Text(journeyText("Saisissez les seuils et taux par paires, par exemple 0:100,500:120.",
        "Use threshold:rate pairs separated by commas, starting at 0.",
        "افصل الشرائح بفواصل وابدأ من الصفر."),style=MaterialTheme.typography.bodySmall)
}
