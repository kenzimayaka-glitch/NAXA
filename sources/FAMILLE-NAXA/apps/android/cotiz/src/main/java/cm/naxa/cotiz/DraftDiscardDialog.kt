package cm.naxa.cotiz

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics

@Composable internal fun DraftDiscardDialog(english:Boolean,onKeep:()->Unit,onDiscard:()->Unit) {
    AlertDialog(
        onDismissRequest=onKeep,
        title={Text(if(english) "Discard this draft?" else "Abandonner ce brouillon ?")},
        text={Text(if(english) "The draft will be removed from this device." else "Le brouillon sera retiré de cet appareil.")},
        confirmButton={TextButton(onClick=onDiscard,modifier=Modifier.testTag("draft-discard-confirm")){Text(if(english) "Discard draft" else "Abandonner le brouillon")}},
        dismissButton={TextButton(onClick=onKeep,modifier=Modifier.testTag("draft-discard-keep")){Text(if(english) "Keep draft" else "Conserver le brouillon")}}
    )
}

/** Scope: banner for a local draft result; no persistence or request is initiated here. */
@Composable internal fun DraftQueueNotice(message:String) {
    if(message.isNotBlank()) Text(
        message,
        modifier=Modifier.testTag("cotiz-draft-status").semantics { liveRegion=LiveRegionMode.Polite }
    )
}
