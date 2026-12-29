package cm.naxa.kiosko

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.semantics.error
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp

/** Convert only digits from the two supported Arabic keypad families.
 * Reject malformed values where they are validated. Never repair them by taking a prefix. */
internal object FormDigits {
    private const val keycaps = "٠١٢٣٤٥٦٧٨٩۰۱۲۳۴۵۶۷۸۹"
    fun read(value:String):String {
        if (value.none { it in keycaps }) return value
        return value.toCharArray().apply {
            for (index in indices) {
                val position=keycaps.indexOf(this[index])
                if(position>=0)this[index]='0'+(position%10)
            }
        }.concatToString()
    }
    fun isPhone(value:String):Boolean = value.length in 9..16 && value.startsWith('+') &&
        value[1] in '1'..'9' && value.drop(2).all { it in '0'..'9' }
    private val pattern=Regex("[A-Za-z0-9][A-Za-z0-9_-]{6,63}")
    fun isReference(value:String):Boolean = pattern.matches(value.trim())
    fun isolate(value:String) = "\u2066"+value+"\u2069"
}

/** Error text gets its own line even if system font scaling is 200%. */
@Composable internal fun ContactInput(
    value:String, change:(String)->Unit, enabled:Boolean, phone:Boolean, label:String,
    invalidHint:String, tag:String
) {
    val valid=value.isEmpty() || (if(phone)FormDigits.isPhone(value) else FormDigits.isReference(value))
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Text(label,Modifier.clearAndSetSemantics {},style=MaterialTheme.typography.labelLarge)
        OutlinedTextField(
            value=value,onValueChange={ change(FormDigits.read(it)) },
            modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag(tag).semantics {
                contentDescription=label
                if(!valid)error(invalidHint)
            },
            enabled=enabled,singleLine=true,isError=!valid,
            textStyle=LocalTextStyle.current.copy(textDirection=TextDirection.Ltr),
            keyboardOptions=KeyboardOptions(
                keyboardType=if(phone)KeyboardType.Phone else KeyboardType.Ascii,
                autoCorrectEnabled=false)
        )
        if(!valid)Text(invalidHint,Modifier.testTag("$tag-hint").semantics { liveRegion=LiveRegionMode.Polite },
            style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.error)
    }
}

/** Use a shared state for the system back action and the visible exit button. */
@Composable internal fun EditorExit(
    ready:Boolean, caption:String, blockedHint:String, onExit:()->Unit
) {
    var requested by remember(ready) { mutableStateOf(false) }
    BackHandler { if(ready)onExit() else requested=true }
    OutlinedButton(enabled=ready,onClick={ if(ready)onExit() },
        modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).testTag("editor-return")) {
        Text(caption)
    }
    if(requested && !ready)Text(blockedHint,Modifier.testTag("editor-return-reason")
        .semantics { liveRegion=LiveRegionMode.Polite },style=MaterialTheme.typography.bodyMedium)
}
