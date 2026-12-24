package cm.naxa.bootik

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp

internal fun receiptRatio(received:String,ordered:String):Float? {
    val r=received.toDoubleOrNull() ?: return null
    val q=ordered.toDoubleOrNull() ?: return null
    if(!r.isFinite() || !q.isFinite() || q<=0 || r<0 || r>q)return null
    return (r/q).toFloat()
}

@Composable internal fun ReceiptProgress(received:String,ordered:String){
    val ratio=receiptRatio(received,ordered)
    if(ratio==null){
        Text(if(LocalBootikEnglish.current)"Check quantities · $received of $ordered" else "Quantités à vérifier · $received sur $ordered",color=MaterialTheme.colorScheme.error)
        return
    }
    val shown by animateFloatAsState(ratio,tween(360),label="receipt")
    Text(if(LocalBootikEnglish.current)"Received · $received of $ordered" else "Quantité reçue · $received sur $ordered",style=MaterialTheme.typography.titleSmall)
    LinearProgressIndicator(progress={shown},modifier=Modifier.fillMaxWidth().height(6.dp).clearAndSetSemantics{},
        color=MaterialTheme.colorScheme.primary,trackColor=MaterialTheme.colorScheme.surfaceVariant)
}

@Composable internal fun GoalBar(value:String){
    val pct=value.toDoubleOrNull()?.takeIf{it.isFinite() && it>=0} ?: return
    val shown by animateFloatAsState((pct/100.0).coerceAtMost(1.0).toFloat(),tween(400),label="goal")
    val colors=MaterialTheme.colorScheme
    if(pct>=100)Text(if(LocalBootikEnglish.current)"Target reached" else "Objectif atteint",color=colors.tertiary)
    LinearProgressIndicator(progress={shown},modifier=Modifier.fillMaxWidth().height(8.dp).clearAndSetSemantics{},
        color=if(pct>=100)colors.tertiary else colors.primary,trackColor=colors.surfaceVariant)
}

@Composable internal fun BootikWarning()=if(MaterialTheme.colorScheme.surface.luminance()<0.4f)Color(0xFFFFC588) else Color(0xFF8A5100)

@Composable internal fun TourProofs(proofs:List<Boolean>){
 if(proofs.isEmpty())return
 val done=proofs.count{it}
 val colors=MaterialTheme.colorScheme
 val english=LocalBootikEnglish.current
 Text(if(english)"Proofs recorded · $done of ${proofs.size}" else "Preuves enregistrées · $done sur ${proofs.size}")
 if(proofs.size>24){
  val fraction by animateFloatAsState(done.toFloat()/proofs.size,tween(260),label="delivery")
  LinearProgressIndicator(progress={fraction},color=colors.tertiary,modifier=Modifier.fillMaxWidth().clearAndSetSemantics{})
 }else{
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(3.dp)){
   proofs.forEach{recorded->
    val color by androidx.compose.animation.animateColorAsState(if(recorded)colors.tertiary else colors.outlineVariant,tween(220),label="stop")
    Surface(Modifier.weight(1f).height(6.dp),color=color){}
   }
  }
 }
}
