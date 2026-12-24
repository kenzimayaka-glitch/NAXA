package cm.naxa.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import org.json.JSONObject

internal fun shelves(market:Market) = when(market) {
    Market.PARA -> listOf("Soins de la peau" to R.drawable.photo_5,"Hygiène" to R.drawable.photo_6)
    Market.BABY -> listOf("Bébé" to R.drawable.photo_8,"Maternité" to R.drawable.photo_7)
    Market.EXAMS -> listOf("Analyses" to R.drawable.photo_1,"Bilans" to R.drawable.photo_2)
    Market.HOME -> listOf("Soins" to R.drawable.photo_9,"Consultation" to R.drawable.photo_3)
    else -> emptyList()
}

@Composable
internal fun StoreGallery(market:Market,rows:List<JSONObject>,choose:(String)->Unit) {
    val covers=shelves(market)
    if(covers.isEmpty()) return
    val listings=rows.filter { it.valueOfField("name").isNotBlank() }
    val tiles = if(listings.isEmpty()) covers.map { Triple(it.first,it.second,"") }
        else listings.take(8).mapIndexed { i,p -> Triple(p.valueOfField("name"),covers[i%2].second,p.valueOfField("photo_url")) }
    Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
        tiles.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                pair.forEach { (name,cover,url) ->
                    Card(onClick={choose(name)},modifier=Modifier.weight(1f)) {
                        val photo = storePhoto(url)
                        if(photo!=null) Image(photo,null,Modifier.fillMaxWidth().height(124.dp),contentScale=ContentScale.Fit)
                        else {
                            Image(editorialPhoto(cover),null,Modifier.fillMaxWidth().height(124.dp),contentScale=ContentScale.Crop)
                            Text(ui("Illustration"),Modifier.padding(horizontal=10.dp),style=MaterialTheme.typography.labelSmall)
                        }
                        Text(if(listings.isEmpty()) ui(name) else name,Modifier.padding(10.dp),style=MaterialTheme.typography.titleMedium)
                    }
                }
                if(pair.size==1) Spacer(Modifier.weight(1f))
            }
        }
    }
}
