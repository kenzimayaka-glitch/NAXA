package cm.naxa.app

import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.time.Instant

private val images = OkHttpClient.Builder().followRedirects(false).build()

@Composable
internal fun storePhoto(address:String?,medicine:Boolean=false):androidx.compose.ui.graphics.ImageBitmap? {
    val photo by produceState<android.graphics.Bitmap?>(null, address) {
        value = null
        val url = address?.toHttpUrlOrNull() ?: return@produceState
        val storage=url.host==BuildConfig.SUPABASE_URL.toHttpUrlOrNull()?.host && url.encodedPath.startsWith("/storage/v1/object/public/")
        val device=url.host==BuildConfig.NAXA_BASE_URL.toHttpUrlOrNull()?.host && url.encodedPath.startsWith("/images/suivi-dispositifs/")
        if (!url.isHttps || (!storage && !device) ||
            (medicine && (!storage || !url.encodedPath.startsWith("/storage/v1/object/public/medicaments/")))) return@produceState
        value = withContext(Dispatchers.IO) {
            runCatching {
                images.newCall(Request.Builder().url(url).build()).execute().use { response ->
                    val body = response.body ?: return@use null
                    if (!response.isSuccessful || body.contentLength()>5000000L) return@use null
                    val bytes=response.peekBody(5000001).bytes()
                    if(bytes.size !in 1..5000000) return@use null
                    val options = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds=true }
                    android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.size,options)
                    options.inJustDecodeBounds=false
                    while(maxOf(options.outWidth,options.outHeight)/options.inSampleSize > 720) options.inSampleSize*=2
                    android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.size,options)
                }
            }.getOrNull()
        }
    }
    return photo?.asImageBitmap()
}

@Composable
internal fun MedicinePhoto(medicine: NativeMedicine) {
    storePhoto(medicine.imageUrl,true)?.let { Image(it,medicine.name,Modifier.fillMaxWidth().height(160.dp)) }
        ?: medicineExample(medicine.name)?.let { example ->
            Image(editorialPhoto(example.resource),null,Modifier.fillMaxWidth().height(160.dp))
            Text(ui("Exemple photographique · la présentation vendue peut différer."),style=MaterialTheme.typography.bodySmall)
            val uri=androidx.compose.ui.platform.LocalUriHandler.current
            TextButton({ uri.openUri(example.source) }) { Text("Wikimedia Commons · "+example.author) }
            TextButton({ uri.openUri(example.link) }) { Text(example.license) }
        } ?: Text(ui("Photo vérifiée non disponible"),color=NaxaMuted,style=MaterialTheme.typography.labelMedium)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MedicineRail(repo: CatalogueRepository, detail: @Composable (NativeMedicine)->Unit) {
    var reload by remember { mutableIntStateOf(0) }
    var feed by remember(reload) { mutableStateOf<Pair<Boolean,List<NativeMedicine>>?>(null) }
    var failed by remember(reload) { mutableStateOf(false) }
    LaunchedEffect(reload) {
        try { feed=repo.popular() } catch(e:CancellationException){ throw e } catch(_:Exception){ failed=true }
    }
    if(failed) RecoveryNotice(ui("Catalogue indisponible")) { reload++ }
    val rows = feed?.second?.takeIf { it.isNotEmpty() } ?: return
    var selected by remember { mutableStateOf<NativeMedicine?>(null) }
    val scope = rememberCoroutineScope()

    val access = LocalContext.current.getSystemService(android.view.accessibility.AccessibilityManager::class.java)
    val loop = rows.size>1 && android.animation.ValueAnimator.areAnimatorsEnabled() && !access.isTouchExplorationEnabled
    val state = rememberLazyListState(if(loop) rows.size*10000 else 0)
    val dragged by state.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(loop,selected,dragged) {
        if(!loop || selected!=null || dragged) return@LaunchedEffect
        delay(1500)
        var last = withFrameNanos { it }
        while(isActive) {
            val now = withFrameNanos { it }
            if(!state.isScrollInProgress) state.scrollBy(-((now-last).coerceAtMost(50000000L)/1e9f)*65f)
            last=now
        }
    }
    Row(Modifier.fillMaxWidth(),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
        Text(ui(if(feed?.first==true) "Médicaments les plus recherchés" else "Catalogue de médicaments"),
            Modifier.weight(1f),style=MaterialTheme.typography.titleLarge)

    }
    val direction=androidx.compose.ui.platform.LocalLayoutDirection.current
    CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
    LazyRow(state=state,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        items(if(loop) Int.MAX_VALUE else rows.size) { index ->
            val item=rows[index%rows.size]
            CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides direction) {
            Card(onClick={
                selected=item
                item.localProductId?.let { id -> scope.launch { runCatching { repo.record(id) } } }
            },modifier=Modifier.width(200.dp)) {
                Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                    val cover=storePhoto(item.imageUrl,true)
                    if(cover!=null) Image(cover,item.name,Modifier.fillMaxWidth().height(96.dp))
                    else if (medicineExample(item.name)!=null) {
                        val sample=requireNotNull(medicineExample(item.name))
                        Image(editorialPhoto(sample.resource),null,Modifier.fillMaxWidth().height(96.dp))
                        Text(ui("Exemple")+" · "+sample.author+" · "+sample.license,style=MaterialTheme.typography.labelSmall)
                    } else {
                        Image(editorialPhoto(if(index%rows.size%2==0) R.drawable.photo_13 else R.drawable.photo_16),null,
                            Modifier.fillMaxWidth().height(96.dp),contentScale=androidx.compose.ui.layout.ContentScale.Crop)
                        Text(ui("Illustration"),style=MaterialTheme.typography.labelSmall)
                    }
                    Text(item.name,style=MaterialTheme.typography.titleMedium)
                    Text(listOfNotNull(item.dosage,item.form).joinToString(" · "),color=NaxaMuted)
                    Text(ui(if(item.availability=="disponible") "En stock" else "Voir la fiche"),color=NaxaGreen)
                }
            }
        }
    }
    } }
    selected?.let { item ->
        ModalBottomSheet(onDismissRequest={selected=null}) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) { detail(item) }
        }
    }
}

internal fun currentDuty(row:JSONObject,now:Instant):Boolean = runCatching {
    val verified=Instant.parse(row.getString("gardeVerifieeLe"))
    row.valueOfField("source").isNotBlank() && !verified.isAfter(now) && verified.isAfter(now.minusSeconds(86400)) &&
        !Instant.parse(row.getString("start")).isAfter(now) && Instant.parse(row.getString("end")).isAfter(now)
}.getOrDefault(false)

@Composable
internal fun DutyDirectory(repo:CatalogueRepository) {
    var rows by remember { mutableStateOf<List<JSONObject>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    var expanded by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(reload) {
        while(isActive) {
            failed=false
            try { rows=repo.duty().filter { currentDuty(it,Instant.now()) } }
            catch(e:CancellationException){ throw e }
            catch(_:Exception){ rows=null; failed=true }
            delay(60000)
        }
    }
    Text(ui("Pharmacies de garde"),style=MaterialTheme.typography.titleLarge)
    when {
        failed -> RecoveryNotice(ui("Planning de garde indisponible")) { reload++ }
        rows==null -> Text(ui("Vérification des gardes…"))
        rows.isNullOrEmpty() -> Text(ui("Aucune garde vérifiée en cours."),color=NaxaMuted)
        else -> {
            LocalSearch(ui("Ville, quartier ou pharmacie"),query) { query=it; expanded=false }
            val visible=rows.orEmpty().filter { row ->
                listOf("nom","ville","quartier","region").joinToString(" ") { row.valueOfField(it) }.matchesNaxaQuery(query)
            }
            if(visible.isEmpty()) Text(ui("Aucune garde pour cette recherche."))
            visible.take(if(expanded) visible.size else 3).forEach { row ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Text(row.valueOfField("nom"),style=MaterialTheme.typography.titleMedium)
                        Text(listOf("ville","quartier").map { row.valueOfField(it) }.distinct().joinToString(" · "))
                        Text(row.valueOfField("periode"),style=MaterialTheme.typography.bodySmall)

                        Text(ui("Appelez avant de vous déplacer."),style=MaterialTheme.typography.bodySmall)
                        DutyPhone(row)
                    }
                }
            }
            if(visible.size>3) TextButton({expanded=!expanded}) { Text(ui(if(expanded) "Réduire" else "Voir tout")) }
        }
    }
}
internal val deviceTypes = listOf(
        "capteur_cardiaque_bluetooth" to "Fréquence cardiaque",
        "tensiometre" to "Tensiomètre",
        "thermometre" to "Thermomètre",
        "oxymetre" to "Oxymètre",
        "glucometre" to "Glucomètre",
        "balance" to "Balance connectée",
        "balance_impedance" to "Balance impédancemètre",
        "montre_connectee" to "Montre connectée",
        "bracelet_activite" to "Bracelet d’activité",
        "podometre" to "Podomètre"
    )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DeviceBrowser(back:()->Unit, select:(String)->Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest=back) {
        Column(Modifier.padding(horizontal=18.dp)) {
            Text(ui("Dispositifs connectés"),style=MaterialTheme.typography.titleLarge)
            Text(ui("Choisissez un type d’appareil pour l’associer en Bluetooth."))
            LocalSearch(ui("Rechercher un appareil"),query) { query=it }
            val lang=StoreLocale.current
            val filtered=deviceTypes.filter { (it.second+" "+storeText(it.second,lang)).matchesNaxaQuery(query) }
            if(filtered.isEmpty()) Text(ui("Aucun appareil compatible trouvé."))
            LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)) {
                items(filtered.chunked(2)) { pair ->
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                        pair.forEach { (key,name) ->
                            Card(onClick={select(key)},modifier=Modifier.weight(1f)) {
                                val src=BuildConfig.NAXA_BASE_URL.trimEnd('/')+"/images/suivi-dispositifs/"+key+"/01.jpg"
                                val image=storePhoto(src)
                                if(image!=null) Image(image,null,Modifier.fillMaxWidth().height(120.dp))
                                else Icon(androidx.compose.material.icons.Icons.Rounded.MonitorHeart,null,Modifier.padding(18.dp).size(44.dp))
                                Text(ui(name),Modifier.padding(10.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DutyPhone(row: JSONObject) {
    val tel=row.valueOfField("telephone").removePrefix("+237")
    val ctx=LocalContext.current
    if(tel.matches(Regex("[26][0-9]{8}"))) TextButton({
        runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_DIAL,android.net.Uri.parse("tel:+237"+tel))) }
    }) { Text("+237 "+tel) }
}
