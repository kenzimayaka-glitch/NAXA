package cm.naxa.naxa360

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.math.RoundingMode
import java.text.NumberFormat

@Composable
internal fun GoalComparison(actual:Long?, target:Long, unit:String) = key(actual,target,unit) {
    val locale=LocalConfiguration.current.locales[0]
    fun t(fr:String,en:String,ar:String)=when(locale.language) { "ar"->ar; "en"->en; else->fr }
    var show by remember { mutableStateOf(false) }
    var next by remember { mutableStateOf("") }
    val formatter=remember(locale) { NumberFormat.getPercentInstance(locale).apply { maximumFractionDigits=2 } }
    val ratio=remember { PolicyTree("facts goal ratio") }
    fun result(goal:Long):String {
        val bps=ratio.evaluate(mapOf("facts" to PolicyAtom(PolicyUnit.COUNT,actual?.toBigDecimal()),
            "goal" to PolicyAtom(PolicyUnit.COUNT,goal.toBigDecimal())),RoundingMode.HALF_UP)
        return if(bps==null) t("Indisponible","Unavailable","غير متاح") else formatter.format(bps.movePointLeft(4))
    }
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text(t("Comparer deux cibles","Compare targets","مقارنة هدفين"),Modifier.semantics { heading() },
                style=MaterialTheme.typography.titleMedium)
            if(actual==null) Text(t("Ajoutez une réalisation au journal pour comparer les cibles.",
                "Record an actual in the journal to compare targets.","أضف النتيجة الفعلية في السجل لمقارنة الهدفين."),Modifier.testTag("goal-missing"))
            else {
                Text("$actual / $target $unit · "+result(target),Modifier.testTag("goal-current"))
                if(show) {
                    val candidate=next.toLongOrNull()?.takeIf { it>0 }
                    OutlinedTextField(next,{ value -> if(value.length<=12 && value.all { it.isDigit() }) next=value },
                        Modifier.fillMaxWidth().testTag("goal-input"),singleLine=true,isError=next.isNotEmpty() && candidate==null,
                        label={ Text(t("Autre cible","Alternative target","هدف بديل")+" · "+unit) },
                        keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
                    Text(if(candidate==null) t("Saisissez un entier positif.","Enter a positive whole number.","أدخل عددًا صحيحًا موجبًا.")
                        else "$actual / $candidate $unit · "+result(candidate),
                        Modifier.testTag("goal-preview").semantics { liveRegion=LiveRegionMode.Polite },
                        color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.titleLarge)
                    Text(t("Simulation locale. Le journal reste inchangé.","Local preview. Your journal stays unchanged.",
                        "محاكاة محلية لا تغيّر السجل."),style=MaterialTheme.typography.bodySmall)
                }
                TextButton({show=!show;next=""},Modifier.testTag("goal-compare")) {
                    Text(if(show) t("Fermer","Close","إغلاق") else t("Simuler","Preview","محاكاة"))
                }
            }
        }
    }
}
