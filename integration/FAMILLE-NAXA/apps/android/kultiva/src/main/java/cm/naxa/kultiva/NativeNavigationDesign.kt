package cm.naxa.kultiva

import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

data class AgrOption(val route:String,val title:String,val subtitle:String,val icon:ImageVector,val tint:Color)
private val green=Color(0xFF24784C)
private val teal=Color(0xFF137E79)
private val blue=Color(0xFF285CB6)
private val purple=Color(0xFF7655A9)
private val gold=Color(0xFFA66A15)
private fun option(route:String,title:String,subtitle:String,icon:ImageVector,tint:Color=green)=AgrOption(route,title,subtitle,icon,tint)
object AgrNavigation {
    val spaces=listOf(
        option("hub:farm","Exploitation","Cultures et production",Icons.Default.Home),
        option("hub:doctor","Doctor IA","Santé agricole",Icons.Default.Favorite,teal),
        option("hub:coach","Coach IA","Mon accompagnement",Icons.Default.Star,blue),
        option("hub:twin","Farm Twin","Mon exploitation 360°",Icons.Default.Info,purple),
        option("hub:academy","Academy","Apprendre et progresser",Icons.Default.Edit,gold),
        option("hub:lab","Laboratoire","Essais et simulations",Icons.Default.Build,teal),
        option("hub:experts","Experts","Assistance spécialisée",Icons.Default.Person,blue),
        option("hub:library","Bibliothèque","Savoirs scientifiques",Icons.Default.List))
    val market=listOf(
        option("market:lots","Vendre","Lots disponibles",Icons.Default.ShoppingCart),
        option("market:offers","Mes offres","Gérer les publications locales",Icons.Default.List,teal),
        option("market:orders","Commandes","Réservation et livraison",Icons.Default.DateRange,blue),
        option("market:exchange","Échanges","Achats et échanges locaux",Icons.Default.Star,gold),
        option("market:recall","Traçabilité","Rappels et sécurité",Icons.Default.Info,purple))
    val farm=listOf(
        option("farm:cycles","Parcelles & cultures","Exploitation, cycles et journal",Icons.Default.Home),
        option("farm:production","Production","Opérations et suivi",Icons.Default.DateRange),
        option("studio:sectors","Élevage & pisciculture","Filières et cheptels",Icons.Default.List,teal),
        option("studio:nursery","Pépinières","Plants et mouvements",Icons.Default.Star),
        option("studio:irrigation","Irrigation","Relevés et cycles",Icons.Default.Place,blue),
        option("farm:inputs","Stocks & intrants","Lots et inventaire",Icons.Default.List,gold),
        option("farm:procurement","Achats","Approvisionnement",Icons.Default.ShoppingCart,teal),
        option("farm:ledger","Finances","Journal financier",Icons.Default.Edit,blue),
        option("farm:costs","Coûts de production","Rentabilité par cycle",Icons.Default.Info,purple))
    val groups=mapOf(
        "hub:farm" to farm,
        "hub:market" to market,
        "hub:doctor" to listOf(option("studio:doctor","Observations","Nouveau dossier sanitaire",Icons.Default.Edit,teal),option("studio:care","Suivi & prévention","Historique et actions",Icons.Default.Favorite),option("studio:doctorEvidence","Preuves scientifiques","Documentation sanitaire",Icons.Default.Search,blue)),
        "hub:coach" to listOf(option("studio:coach","Mon projet","Objectifs et étapes",Icons.Default.Star,blue),option("studio:learning","Suivi du projet","Formation et installation",Icons.Default.DateRange),option("studio:coachEvidence","Recherche scientifique","Documentation du projet",Icons.Default.Search,teal)),
        "hub:twin" to listOf(option("Farm Twin","Vue 360°","Indicateurs de l'exploitation",Icons.Default.Info,purple),option("studio:twinEvidence","Hypothèses","Recherche scientifique",Icons.Default.Search,teal)),
        "hub:academy" to listOf(option("studio:quiz","Quiz","Tester mes connaissances",Icons.Default.Edit,gold),option("studio:learning","Mes formations","Plans et suivi",Icons.Default.DateRange),option("studio:academyEvidence","Apprendre","Recherche documentaire",Icons.Default.Search,blue)),
        "hub:lab" to listOf(option("studio:germination","Simulation","Germination hypothétique",Icons.Default.Build,teal),option("studio:protocol","Expériences","Protocoles et mesures",Icons.Default.Edit),option("studio:labEvidence","Publications","Recherche pour mes essais",Icons.Default.Search,blue)),
        "hub:experts" to listOf(option("studio:care","Dossiers & suivi","Préparer un avis spécialisé",Icons.Default.Person,blue),option("studio:expertsEvidence","Dossier scientifique","Preuves à examiner",Icons.Default.Search,teal)),
        "hub:library" to listOf(option("studio:libraryEvidence","Publications","Recherche scientifique FR/EN",Icons.Default.Search),option("studio:guides","Fiches pratiques","Guides hors connexion",Icons.Default.List,teal)),
        "hub:assistant" to spaces.filter{it.route!="hub:farm"}
    )
    val titles=(spaces+option("hub:market","Marché","Commerce",Icons.Default.ShoppingCart)+option("hub:assistant","Assistant","Services agricoles",Icons.Default.Info)+groups.values.flatten()).associate{it.route to it.title}
    fun title(route:String)=titles[route]?:route
}
@Composable fun AgrMenuGrid(options:List<AgrOption>,open:(String)->Unit,english:Boolean=false){
    BoxWithConstraints(Modifier.fillMaxWidth()){
        val columns=if(maxWidth<300.dp || androidx.compose.ui.platform.LocalDensity.current.fontScale>=1.5f) 1 else if(maxWidth>=600.dp) 3 else 2
        Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
            options.chunked(columns).forEach{line->
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                    line.forEach{o->
                        Card(onClick={open(o.route)},modifier=Modifier.weight(1f).heightIn(min=126.dp).semantics{contentDescription=(if(english) "Open " else "Ouvrir ")+o.title.agricolteLabel(english)},shape=RoundedCornerShape(22.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface),border=androidx.compose.foundation.BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant)){
                            Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                                val tint=if(isSystemInDarkTheme())lerp(o.tint,Color.White,.55f) else o.tint
                                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Box(Modifier.size(44.dp).background(tint.copy(alpha=.15f),RoundedCornerShape(14.dp)),contentAlignment=Alignment.Center){Icon(o.icon,null,tint=tint,modifier=Modifier.size(24.dp))};Icon(Icons.Default.KeyboardArrowRight,null,tint=MaterialTheme.colorScheme.onSurfaceVariant)}
                                Text(o.title.agricolteLabel(english),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold)
                                Text(o.subtitle.agricolteLabel(english),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    repeat(columns-line.size){Spacer(Modifier.weight(1f))}
                }
            }
        }
    }
}
@Composable fun AgrHub(title:String,subtitle:String,options:List<AgrOption>,open:(String)->Unit,english:Boolean=false){
    LazyColumn(contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
        item{Text(title.agricolteLabel(english),style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold);Text(subtitle.agricolteLabel(english),color=MaterialTheme.colorScheme.onSurfaceVariant)}
        item{AgrMenuGrid(options,open,english)}
    }
}
@Composable fun AgrHero(english:Boolean=false){
    val context=LocalContext.current
    val photo=produceState<ImageBitmap?>(null,context){
        value=withContext(Dispatchers.IO){
            try{context.assets.open("agricolte_hero.jpg").use{input->BitmapFactory.decodeStream(input,null,BitmapFactory.Options().apply{inSampleSize=2})?.asImageBitmap()}}
            catch(_:java.io.IOException){null}
        }
    }
    Box(Modifier.fillMaxWidth().heightIn(min=204.dp).clip(RoundedCornerShape(28.dp)).background(Brush.linearGradient(listOf(Color(0xFF123D2B),Color(0xFF28764C),Color(0xFF74A85D))))){
        photo.value?.let{Image(bitmap=it,contentDescription=if(english) "Farm photo" else "Photo agricole",contentScale=ContentScale.Crop,modifier=Modifier.matchParentSize())}
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color(0x99102E20),Color(0xE6102E20)))))
        Column(Modifier.fillMaxWidth().padding(22.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text("AGRICOLTE",style=MaterialTheme.typography.labelLarge,color=Color(0xFFCCEDCB))
            Text(if(english) "My farm, my future." else "Mon agriculture,\nmon avenir.",style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold,color=Color.White)
            Text(if(english) "Manage your farm." else "Pilotez votre activité agricole.",color=Color(0xFFE8F3E4),style=MaterialTheme.typography.bodyMedium)
        }
    }
}
@Composable fun AgrQuickActions(add:()->Unit,open:(String)->Unit,english:Boolean=false){
    val actions=listOf(option("studio:doctor","Observer","",Icons.Default.Edit),option("hub:doctor","Consulter","",Icons.Default.Favorite,teal),option("task","Tâche","",Icons.Default.Add,blue),option("market:lots","Vendre","",Icons.Default.ShoppingCart,purple))
    BoxWithConstraints(Modifier.fillMaxWidth()){
        val count=if(maxWidth<300.dp||androidx.compose.ui.platform.LocalDensity.current.fontScale>=1.5f)2 else 4
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)){actions.chunked(count).forEach{line->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(4.dp)){
            line.forEach{o->TextButton(onClick={if(o.route=="task")add() else open(o.route)},modifier=Modifier.weight(1f),contentPadding=PaddingValues(4.dp)){
                Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(6.dp)){
                    Box(Modifier.size(48.dp).background(o.tint.copy(alpha=.13f),RoundedCornerShape(16.dp)),contentAlignment=Alignment.Center){Icon(o.icon,null,tint=o.tint)}
                    Text(o.title.agricolteLabel(english),style=MaterialTheme.typography.labelMedium)
                }
            }}
        }}}
    }
}

private val englishNavigation = mapOf(
    "Exploitation" to "Farm",
    "Cultures et production" to "Crops and production",
    "Doctor IA" to "AI Doctor",
    "Santé agricole" to "Farm health",
    "Coach IA" to "AI Coach",
    "Mon accompagnement" to "My guidance",
    "Farm Twin" to "Farm Twin",
    "Mon exploitation 360°" to "My farm at a glance",
    "Academy" to "Academy",
    "Apprendre et progresser" to "Learn and improve",
    "Laboratoire" to "Lab",
    "Essais et simulations" to "Trials and simulations",
    "Experts" to "Experts",
    "Assistance spécialisée" to "Specialist support",
    "Bibliothèque" to "Library",
    "Savoirs scientifiques" to "Scientific knowledge",
    "Vendre" to "Sell",
    "Lots disponibles" to "Available lots",
    "Mes offres" to "My offers",
    "Gérer les publications locales" to "Manage local listings",
    "Commandes" to "Orders",
    "Réservation et livraison" to "Booking and delivery",
    "Échanges" to "Exchange",
    "Achats et échanges locaux" to "Local purchases and swaps",
    "Traçabilité" to "Traceability",
    "Rappels et sécurité" to "Recalls and safety",
    "Parcelles & cultures" to "Plots and crops",
    "Exploitation, cycles et journal" to "Farm, cycles and log",
    "Production" to "Production",
    "Opérations et suivi" to "Operations and tracking",
    "Élevage & pisciculture" to "Livestock and fish farming",
    "Filières et cheptels" to "Sectors and herds",
    "Pépinières" to "Nurseries",
    "Plants et mouvements" to "Plants and transfers",
    "Irrigation" to "Irrigation",
    "Relevés et cycles" to "Readings and cycles",
    "Stocks & intrants" to "Stock and inputs",
    "Lots et inventaire" to "Lots and inventory",
    "Achats" to "Purchases",
    "Approvisionnement" to "Procurement",
    "Finances" to "Finance",
    "Journal financier" to "Financial journal",
    "Coûts de production" to "Production costs",
    "Rentabilité par cycle" to "Profitability by cycle",
    "Observations" to "Observations",
    "Nouveau dossier sanitaire" to "New health record",
    "Suivi & prévention" to "Follow-up and prevention",
    "Historique et actions" to "History and actions",
    "Preuves scientifiques" to "Scientific evidence",
    "Documentation sanitaire" to "Health documentation",
    "Mon projet" to "My project",
    "Objectifs et étapes" to "Goals and steps",
    "Suivi du projet" to "Project progress",
    "Formation et installation" to "Training and setup",
    "Recherche scientifique" to "Scientific research",
    "Documentation du projet" to "Project documents",
    "Vue 360°" to "360° view",
    "Indicateurs de l'exploitation" to "Farm indicators",
    "Hypothèses" to "Assumptions",
    "Quiz" to "Quiz",
    "Tester mes connaissances" to "Test my knowledge",
    "Mes formations" to "My courses",
    "Plans et suivi" to "Plans and progress",
    "Apprendre" to "Learn",
    "Recherche documentaire" to "Literature search",
    "Simulation" to "Simulation",
    "Germination hypothétique" to "Germination model",
    "Expériences" to "Experiments",
    "Protocoles et mesures" to "Protocols and measurements",
    "Publications" to "Publications",
    "Recherche pour mes essais" to "Research for my trials",
    "Dossiers & suivi" to "Records and follow-up",
    "Préparer un avis spécialisé" to "Request specialist advice",
    "Dossier scientifique" to "Research file",
    "Preuves à examiner" to "Evidence to review",
    "Recherche scientifique FR/EN" to "Research in English and French",
    "Fiches pratiques" to "Field guides",
    "Guides hors connexion" to "Offline guides",
    "Marché" to "Market",
    "Commerce" to "Trade",
    "Assistant" to "Assistant",
    "Services agricoles" to "Farm services",
    "Observer" to "Observe",
    "Consulter" to "Consult",
    "Tâche" to "Task",
    "Mon exploitation" to "My farm",
    "Choisissez une activité" to "Choose an activity",
    "Marché agricole" to "Farm market",
    "Vendre et gérer vos échanges" to "Manage sales and exchanges",
    "Assistant agricole" to "Farm assistant",
    "Vos services et outils intelligents" to "Your services and tools",
    "Choisissez une option" to "Choose an option"
)
internal fun String.agricolteLabel(english: Boolean) = if (english) englishNavigation[this] ?: this else this
