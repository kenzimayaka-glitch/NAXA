package cm.naxa.naxa360

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*

@Composable private fun TerritoryMap(slice:ProducerSlice,selected:String?) {
    val colors=MaterialTheme.colorScheme
    val description=journeyText("Carte indicative du Cameroun","Cameroon schematic map","خريطة تخطيطية للكاميرون")
    val outline=remember {listOf(8.6 to 4.5,9.0 to 5.8,10.0 to 7.0,11.1 to 6.6,11.8 to 7.4,
        12.8 to 8.8,13.5 to 10.3,14.6 to 11.5,14.2 to 12.5,14.9 to 12.8,15.1 to 11.8,
        14.9 to 10.1,15.7 to 9.9,14.3 to 9.1,15.3 to 7.8,14.6 to 6.0,16.1 to 3.0,
        16.0 to 2.0,13.2 to 2.2,9.9 to 2.2,9.6 to 3.8)}
    Canvas(Modifier.fillMaxWidth().height(258.dp).testTag("territory-map").semantics { contentDescription=description }) {
        val unit=minOf(size.width/9f,size.height/12f)
        fun project(lon:Double,lat:Double)=Offset(center.x+(lon-12.3).toFloat()*unit,center.y-(lat-7.4).toFloat()*unit)
        val path=Path()
        outline.forEachIndexed { i,(lon,lat)->val p=project(lon,lat);if(i==0)path.moveTo(p.x,p.y) else path.lineTo(p.x,p.y) }
        path.close()
        drawPath(path,colors.primaryContainer)
        drawPath(path,colors.primary,style=Stroke(1.5.dp.toPx()))
        slice.points.forEach {
            val p=project(it.longitude,it.latitude)
            if(it.id==selected)drawCircle(colors.tertiary,13.dp.toPx(),p,style=Stroke(2.dp.toPx()))
            drawCircle(colors.surface,8.dp.toPx(),p)
            drawCircle(if(it.id==selected)colors.tertiary else colors.primary,5.dp.toPx(),p)
        }
    }
    Text(description,style=MaterialTheme.typography.labelMedium)
}

@Composable internal fun ProducerAtlas(reader:MandateReader,epoch:Long,maxAgeMs:Long) {
    val locale=LocalConfiguration.current.locales[0]
    key(reader,epoch,maxAgeMs) {
        var lens by remember {mutableStateOf(PerfLens.GEOGRAPHY)}
        var content by remember {mutableStateOf<ProducerSlice?>(null)}
        var denied by remember {mutableStateOf(false)}
        var selected by remember {mutableStateOf<String?>(null)}
        var menu by remember {mutableStateOf(false)}
        LaunchedEffect(lens) {
            content=null
            selected=null
            try {
                val result=withContext(Dispatchers.IO){reader.read(lens,maxAgeMs)}
                if(isActive)content=result
                while(isActive) {
                    delay(1000)
                    if(!withContext(Dispatchers.IO){reader.checkRemote()}) {
                        content=null;denied=true;break
                    }
                }
            } catch(e:CancellationException){throw e}
            catch(_:Exception){content=null;denied=true}
        }
        if(denied) JourneyDenied()
        else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement=Arrangement.spacedBy(10.dp)) {
            JourneyHeading(journeyText("Origine des indicateurs","Indicator sources","مصادر المؤشرات"))
            Box {
                OutlinedButton({menu=true},Modifier.fillMaxWidth().testTag("sources-list")){Text(locale.lensTitle(lens))}
                DropdownMenu(menu,{menu=false}) {
                    PerfLens.entries.forEach { item ->
                        DropdownMenuItem({Text(locale.lensTitle(item))},{content=if(item==lens)content else null;lens=item;menu=false},
                            Modifier.testTag("atlas-"+item.name))
                    }
                }
            }
            val slice=content
            if(slice==null)LinearProgressIndicator(Modifier.fillMaxWidth())
            else {
                Text(slice.source+" · "+slice.asOf.toString(),Modifier.testTag("atlas-source"))
                Text(slice.total.toString(),Modifier.testTag("atlas-total"),style=MaterialTheme.typography.headlineMedium)
                if(slice.lens==PerfLens.GEOGRAPHY)TerritoryMap(slice,selected)
                slice.points.forEachIndexed { i,row->
                    OutlinedButton({ selected=if(selected==row.id)null else row.id },
                        Modifier.fillMaxWidth().testTag("point-"+i)) {
                        Text(row.id+"  ·  "+row.value)
                    }
                    if(selected==row.id)Text(slice.source+" · "+row.latitude+"°, "+row.longitude+"°",
                        Modifier.testTag("point-source"),style=MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
