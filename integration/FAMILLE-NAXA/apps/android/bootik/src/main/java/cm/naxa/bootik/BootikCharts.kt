package cm.naxa.bootik

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import java.math.BigDecimal
import java.math.MathContext

internal fun revenueShare(value:BigDecimal,scale:BigDecimal):Float{
 if(scale.signum()<=0)return 0f
 return value.divide(scale,MathContext.DECIMAL64).toFloat().coerceIn(-1f,1f)
}

@Composable internal fun SiteRevenueBars(list:List<Pair<BootikSite,JSONObject?>>,days:Int,universe:String){
 val values=list.mapNotNull{(site,row)->
  if(row==null || row.optInt("activity_count")<1)return@mapNotNull null
  val value=row.optString("revenue_fcfa").toBigDecimalOrNull()?:return@mapNotNull null
  site to value
 }
 if(values.size<2)return
 val scale=values.maxOf{it.second.abs()}
 val signed=values.any{it.second.signum()<0}
 val english=LocalBootikEnglish.current
 val colors=MaterialTheme.colorScheme
 val secondary=if(colors.surface.luminance()<0.4f)Color(0xFFFFB783) else Color(0xFFAD4700)
 val active=LocalActivePage.current
 var seen by remember{mutableStateOf(false)}
 Column(Modifier.fillMaxWidth().onGloballyPositioned{
  if(!seen&&active&&it.boundsInWindow().height>0f)seen=true
 },verticalArrangement=Arrangement.spacedBy(8.dp)){
  Text(if(english)"Recorded sales · $days days · FCFA" else "Ventes enregistrées · $days jours · FCFA",style=MaterialTheme.typography.titleMedium)
  Text(if(universe=="retailer"){if(english)"Retail" else "Détaillants"}else{if(english)"Distribution" else "Distributeurs"})
  values.forEach{(site,value)->key(site.id){
   val fraction by animateFloatAsState(if(seen)revenueShare(value,scale) else 0f,tween(350),label="site-revenue")
   Text(site.name+" · "+value.toPlainString()+" FCFA",style=MaterialTheme.typography.bodyMedium)
   val ink=if(list.indexOfFirst{it.first.id==site.id}==1)secondary else colors.primary
   Canvas(Modifier.fillMaxWidth().height(12.dp).clearAndSetSemantics{}){
    val origin=if(signed)size.width/2 else 0f
    val span=fraction*(size.width-origin)
    drawRect(colors.surfaceVariant)
    drawRect(ink,Offset(origin+minOf(0f,span),0f),Size(kotlin.math.abs(span),size.height))
    if(signed)drawLine(colors.onSurface,Offset(origin,0f),Offset(origin,size.height),1.dp.toPx())
   }
  }}
 }
}

@Composable internal fun BootikPeriod(days:Int,enabled:Boolean,options:List<Int>,select:(Int)->Unit){
 val english=LocalBootikEnglish.current
 SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()){
  options.forEachIndexed{index,d->
   SegmentedButton(
    selected=days==d,
    shape=SegmentedButtonDefaults.itemShape(index,options.size),
    enabled=enabled,
    onClick={if(days!=d)select(d)},
    modifier=Modifier.heightIn(min=48.dp).testTag("bootik-period-"+d)
   ){
    val spoken=if(english)if(d==1)"1 day" else "$d days" else if(d==1)"1 jour" else "$d jours"
    Text(if(english)"$d d" else "$d j",Modifier.clearAndSetSemantics { contentDescription=spoken })
   }
  }
 }
}
