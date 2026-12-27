package cm.naxa.naxaservices
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
fun ActivitySelectionScreen(locale:String,initialSelection:String?,canChoose:Boolean,busy:Boolean,error:String?,onLogout:()->Unit,onSelect:(String)->Unit) {
 var expanded by remember { mutableStateOf(false) }
 var selected by rememberSaveable(initialSelection) { mutableStateOf(initialSelection.orEmpty()) }
 val profile=NaxaActivityCatalog.profiles.firstOrNull { it.key==selected }; val fr=locale!="en"
 Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState()).padding(22.dp),verticalArrangement=Arrangement.Center) {
  Text("NAXA SERVICES",style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Black)
  Spacer(Modifier.height(16.dp))
  Text(if(canChoose) { when (locale) { "en" -> "Choose your business activity"; "ff-CM" -> "Suɓo golle maa"; else -> "Choisir votre activité" } } else { when (locale) { "en" -> "Organization setup"; "ff-CM" -> "Teelte fedde maa"; else -> "Configuration de votre organisation" } },style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold)
  Text(if(canChoose) { when (locale) { "en" -> "Choose your business to personalize your workspace."; "ff-CM" -> "Suɓo golle maa ngam teeltude nokkuure golle maa."; else -> "Choisissez votre métier pour personnaliser votre espace de travail." } }
   else { when (locale) { "en" -> "The organization owner has not selected the main activity yet. Sign out and ask them to finish setup."; "ff-CM" -> "Jom golle suɓaaki golle arande tawo. Yaltu, ɗaɓɓu mo o timmin teelte."; else -> "L’activité principale n’a pas encore été définie par le Promoteur. Déconnectez-vous et demandez-lui de terminer la configuration." } },color=MaterialTheme.colorScheme.onSurfaceVariant)
  Spacer(Modifier.height(20.dp))
  if(canChoose) {
   Box {
    OutlinedButton(onClick={expanded=true},enabled=!busy,modifier=Modifier.fillMaxWidth().heightIn(min=58.dp)) {
     Text((if(fr) profile?.titleFr else profile?.titleEn) ?: if(fr) "Sélectionner un métier" else "Select a business")
    }
    DropdownMenu(expanded=expanded,onDismissRequest={expanded=false}) {
     NaxaActivityCatalog.profiles.forEach { item ->
      DropdownMenuItem(text={Text(if(fr) item.titleFr else item.titleEn)},onClick={selected=item.key;expanded=false})
     }
    }
   }
  } else {
   Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface),shape=RoundedCornerShape(20.dp)) {
    Column(Modifier.fillMaxWidth().padding(18.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
     Text(when (locale) { "en" -> "Waiting for the organization owner"; "ff-CM" -> "Nana fadi jom golle"; else -> "En attente du Promoteur" },style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
     Text(when (locale) { "en" -> "The business profile has not been set yet. Your organization owner must finish setup. You cannot select an activity on their behalf."; "ff-CM" -> "Golle fedde suɓaaka tawo. Jom golle maa foti timminde teelte ɗee. A waawaa suɓude golle e nokkuure mum."; else -> "Le profil métier n’a pas encore été défini. Le Promoteur de votre organisation doit terminer cette configuration. Vous ne pouvez pas choisir une activité à sa place." },color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
   }
  }
  Spacer(Modifier.height(12.dp))
  if(canChoose && profile!=null) {
   Column(Modifier.fillMaxWidth().padding(vertical=8.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
    BusinessPhotoBackdrop(activity=selected,modifier=Modifier.fillMaxWidth().height(150.dp).clip(MaterialTheme.shapes.medium))
    Text(if(fr) profile.descriptionFr else profile.descriptionEn,color=MaterialTheme.colorScheme.onSurfaceVariant)
   }
  }
  if(!error.isNullOrBlank()) Text(error,color=MaterialTheme.colorScheme.error,modifier=Modifier.padding(top=12.dp))
  Spacer(Modifier.height(18.dp))
  if(canChoose) {
   Button(onClick={onSelect(selected)},enabled=!busy && profile!=null,modifier=Modifier.fillMaxWidth().heightIn(min=54.dp)) {
    Text(if(busy) (when (locale) { "en" -> "Saving…"; "ff-CM" -> "Nana dannda…"; else -> "Enregistrement…" }) else when (locale) { "en" -> "Confirm activity"; "ff-CM" -> "Tabbitin golle am"; else -> "Confirmer mon activité" })
   }
  } else {
   OutlinedButton(onClick=onLogout,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)) {
    Text(when (locale) { "en" -> "Sign out"; "ff-CM" -> "Yaltu"; else -> "Se déconnecter" })
   }
  }
  Text(if(canChoose) { when (locale) { "en" -> "Your choice applies to your business."; "ff-CM" -> "Cuɓol maa huutortee e nokkuure golle maa."; else -> "Votre choix s’applique à votre établissement." } }
   else { when (locale) { "en" -> "The business profile selected by the owner will automatically configure your workspace."; "ff-CM" -> "Cuɓol jom golle maa teeltu nokkuure golle maa."; else -> "Le choix du Promoteur configurera automatiquement votre espace de travail." } },color=MaterialTheme.colorScheme.onSurfaceVariant,style=MaterialTheme.typography.bodySmall,modifier=Modifier.padding(top=12.dp))
 }
}

@Composable
fun LegalAcceptanceScreen(
 locale:String,
 initialTermsAccepted:Boolean,
 initialPrivacyAccepted:Boolean,
 onAccept:(Boolean,Boolean)->Unit,
 busy:Boolean,
 error:String?
) {
 val context=LocalContext.current
 val fr=locale!="en"
 var terms by rememberSaveable { mutableStateOf(initialTermsAccepted) }
 var privacy by rememberSaveable { mutableStateOf(initialPrivacyAccepted) }
 var termsViewed by rememberSaveable { mutableStateOf(initialTermsAccepted) }
 var privacyViewed by rememberSaveable { mutableStateOf(initialPrivacyAccepted) }
 var showTerms by rememberSaveable { mutableStateOf(false) }
 var showPrivacy by rememberSaveable { mutableStateOf(false) }
 val termsAsset=if(fr)"legal/TERMS_OF_USE_2026-11-v1.md" else "legal/TERMS_OF_USE_2026-11-v1_EN.md"
 val privacyAsset=if(fr)"legal/PRIVACY_POLICY_2026-11-v1.md" else "legal/PRIVACY_POLICY_2026-11-v1_EN.md"
 val termsBody=remember(termsAsset) { readableLegalDocument { context.assets.open(termsAsset).bufferedReader(Charsets.UTF_8).use { it.readText() } } }
 val termsText=termsBody ?: when (locale) { "en" -> "Terms are unavailable. Contact support."; "ff-CM" -> "Laabi huutorgol alaa jooni. Ɗaɓɓu ballal."; else -> "Conditions générales indisponibles. Contactez l’assistance." }
 val privacyBody=remember(privacyAsset) { readableLegalDocument { context.assets.open(privacyAsset).bufferedReader(Charsets.UTF_8).use { it.readText() } } }
 val privacyText=privacyBody ?: when (locale) { "en" -> "Privacy policy is unavailable. Contact support."; "ff-CM" -> "Laabi kisal humpito alaa jooni. Ɗaɓɓu ballal."; else -> "Politique de confidentialité indisponible. Contactez l’assistance." }
 LazyColumn(Modifier.fillMaxSize().padding(22.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
  item {
   if(locale=="ff-CM") Text("Kayite ɗee ko e Farayse. • Documents en français • FR")
   Text(when (locale) { "en" -> "Before you start"; "ff-CM" -> "Hade fuɗɗaade"; else -> "Avant de commencer" },style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold)
   Text(when (locale) { "en" -> "Read both complete documents. You must open them before separately confirming each acceptance."; "ff-CM" -> "Tar kayite ɗiɗi ɗin fof. Uddit kala hade tabbitinde jaɓugol mum."; else -> "Lisez les deux documents complets. Vous devez les ouvrir avant de confirmer séparément chaque acceptation." },color=MaterialTheme.colorScheme.onSurfaceVariant)
  }
  item {
   Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)) {
    Column(Modifier.padding(16.dp)) {
     Text(when (locale) { "en" -> "Terms of use"; "ff-CM" -> "Laabi huutorgol"; else -> "Conditions générales d’utilisation" },fontWeight=FontWeight.Bold)
     Text(if(termsViewed)(when (locale) { "en" -> "Document viewed"; "ff-CM" -> "Kayit taraama"; else -> "Document consulté" }) else (when (locale) { "en" -> "Reading required"; "ff-CM" -> "Tarugol waajib"; else -> "Lecture obligatoire" }),color=MaterialTheme.colorScheme.onSurfaceVariant)
     TextButton(onClick={showTerms=true}){Text(when (locale) { "en" -> "Read full terms"; "ff-CM" -> "Tar laabi fof"; else -> "Lire les conditions complètes" })}
     Row(verticalAlignment=Alignment.CenterVertically) {
      Checkbox(checked=terms,onCheckedChange={terms=it},enabled=termsViewed && termsBody != null)
      Text(when (locale) { "en" -> "I accept the Terms of use"; "ff-CM" -> "Mi jaɓii laabi huutorgol"; else -> "J’accepte les Conditions générales" })
     }
    }
   }
  }
  item {
   Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)) {
    Column(Modifier.padding(16.dp)) {
     Text(when (locale) { "en" -> "Privacy policy"; "ff-CM" -> "Laabi kisal humpito"; else -> "Politique de confidentialité" },fontWeight=FontWeight.Bold)
     Text(if(privacyViewed)(when (locale) { "en" -> "Document viewed"; "ff-CM" -> "Kayit taraama"; else -> "Document consulté" }) else (when (locale) { "en" -> "Reading required"; "ff-CM" -> "Tarugol waajib"; else -> "Lecture obligatoire" }),color=MaterialTheme.colorScheme.onSurfaceVariant)
     TextButton(onClick={showPrivacy=true}){Text(when (locale) { "en" -> "Read full privacy policy"; "ff-CM" -> "Tar laabi kisal fof"; else -> "Lire la politique complète" })}
     Row(verticalAlignment=Alignment.CenterVertically) {
      Checkbox(checked=privacy,onCheckedChange={privacy=it},enabled=privacyViewed && privacyBody != null)
      Text(when (locale) { "en" -> "I accept the Privacy policy"; "ff-CM" -> "Mi jaɓii laabi kisal humpito"; else -> "J’accepte la Politique de confidentialité" })
     }
    }
   }
  }
  if(!error.isNullOrBlank()) item { Text(error,color=MaterialTheme.colorScheme.error) }
  item {
   Button(onClick={onAccept(terms,privacy)},enabled=terms && privacy && termsViewed && privacyViewed && termsBody != null && privacyBody != null && !busy,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)) {
    Text(if(busy)(when (locale) { "en" -> "Saving…"; "ff-CM" -> "Nana dannda…"; else -> "Enregistrement…" }) else when (locale) { "en" -> "Continue"; "ff-CM" -> "Jokku"; else -> "Continuer" })
   }
  }
 }
 if(showTerms) androidx.compose.material3.AlertDialog(
  onDismissRequest={showTerms=false},
  title={Text(when (locale) { "en" -> "Terms of use — version 2026-11-v1"; "ff-CM" -> "Laabi huutorgol — 2026-11-v1"; else -> "Conditions générales — version 2026-11-v1" })},
  text={
   Text(legalPlainText(termsText),modifier=Modifier.heightIn(max=480.dp).verticalScroll(rememberScrollState()),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
  },
  confirmButton={TextButton(enabled=termsBody != null,onClick={termsViewed=true;showTerms=false}){Text(when (locale) { "en" -> "I have read the terms"; "ff-CM" -> "Mi tari laabi ɗii"; else -> "J’ai lu les conditions" })}},
  dismissButton={TextButton(onClick={showTerms=false}){Text(when (locale) { "en" -> "Close"; "ff-CM" -> "Uddu"; else -> "Fermer" })}}
 )
 if(showPrivacy) androidx.compose.material3.AlertDialog(
  onDismissRequest={showPrivacy=false},
  title={Text(when (locale) { "en" -> "Privacy policy — version 2026-11-v1"; "ff-CM" -> "Laabi kisal humpito — 2026-11-v1"; else -> "Politique de confidentialité — version 2026-11-v1" })},
  text={
   Text(legalPlainText(privacyText),modifier=Modifier.heightIn(max=480.dp).verticalScroll(rememberScrollState()),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
  },
  confirmButton={TextButton(enabled=privacyBody != null,onClick={privacyViewed=true;showPrivacy=false}){Text(when (locale) { "en" -> "I have read the policy"; "ff-CM" -> "Mi tari laabi kisal"; else -> "J’ai lu la politique" })}},
  dismissButton={TextButton(onClick={showPrivacy=false}){Text(when (locale) { "en" -> "Close"; "ff-CM" -> "Uddu"; else -> "Fermer" })}}
 )
}

private fun legalPlainText(raw:String):String = raw
 .lineSequence()
 .map { line ->
  var clean=line.trim()
  while(clean.startsWith("#")) clean=clean.drop(1)
  clean.trim().replace("**","").replace(96.toChar().toString(),"")
 }
 .filterNot { it.startsWith("> ") || it.startsWith("---") }
 .joinToString("\n")

private data class DiscoveryCard(val icon:String,val titleFr:String,val titleEn:String,val bodyFr:String,val bodyEn:String)
@Composable
fun DiscoveryScreen(locale:String,onComplete:()->Unit) {
 val fr=locale!="en"
 val cards=remember { listOf(
  DiscoveryCard("🧭","Votre espace de travail","Your workspace","Ouvrez le menu pour retrouver les tâches accessibles à votre poste.","Open the menu to find the tasks available for your role."),
  DiscoveryCard("📦","Opérations et stocks","Operations and inventory","Suivez les commandes, prestations, achats, consommations et coûts.","Track jobs, services, purchases, consumption and costs."),
  DiscoveryCard("📊","Pilotage au quotidien","Daily management","Comparez objectifs, ventes, caisse, marges et alertes.","Compare targets, sales, cash, margins and alerts."),
  DiscoveryCard("🛡️","Vérifier le site actif","Check the active location","Avant de valider une opération, vérifiez le site et le poste affichés.","Check the location and workstation before confirming a transaction.")
 ) }
 var page by rememberSaveable { mutableIntStateOf(0) }


 val progress = if(fr) "Étape ${page+1} sur ${cards.size}" else "Step ${page+1} of ${cards.size}"
 androidx.activity.compose.BackHandler(enabled=page>0) { page-- }
 Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal=22.dp,vertical=14.dp)) {
  Row(Modifier.fillMaxWidth().semantics { stateDescription=progress },horizontalArrangement=Arrangement.spacedBy(6.dp)) {
   cards.indices.forEach { idx ->
    Box(Modifier.weight(1f).height(4.dp).background(when {
     idx<page -> MaterialTheme.colorScheme.primary
     idx==page -> MaterialTheme.colorScheme.secondary
     else -> MaterialTheme.colorScheme.outlineVariant
    },RoundedCornerShape(4.dp)))
   }
  }
  androidx.compose.animation.Crossfade(targetState=page,modifier=Modifier.weight(1f),label="discovery") { index ->
   val card=cards[index]
   Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical=16.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
    val photo=listOf("impression","menuiserie","bureau","domicile")[index]
    val height=(androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp*.31f).coerceIn(112f,280f)
    BusinessPhotoBackdrop(activity=photo,modifier=Modifier.fillMaxWidth().height(height.dp).clip(MaterialTheme.shapes.large))
    Text(if(fr)card.titleFr else card.titleEn,style=MaterialTheme.typography.headlineMedium)
    Text(if(fr)card.bodyFr else card.bodyEn,color=MaterialTheme.colorScheme.onSurfaceVariant,style=MaterialTheme.typography.bodyLarge)
   }
  }
  val skipLabel=when (locale) { "en" -> "Skip"; "ff-CM" -> "Waɗtu"; else -> "Passer" }
  val backLabel=when (locale) { "en" -> "Back"; "ff-CM" -> "Rutto"; else -> "Précédent" }
  val nextLabel=if(page==cards.lastIndex){when (locale) { "en" -> "Start"; "ff-CM" -> "Fuɗɗo"; else -> "Commencer" }}else{when (locale) { "en" -> "Next"; "ff-CM" -> "Aroowo"; else -> "Suivant" }}
  val advance={ if(page==cards.lastIndex)onComplete() else { page++ }; Unit }
  BoxWithConstraints(Modifier.fillMaxWidth()) {
   if (androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.25f || maxWidth < 330.dp) {
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(4.dp)) {
     Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
      TextButton(onClick=onComplete){Text(skipLabel)}
      if(page>0)OutlinedButton(onClick={page--}){Text(backLabel)}
     }
     Button(onClick=advance,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(nextLabel)}
    }
   } else {
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
     TextButton(onClick=onComplete){Text(skipLabel)}
     Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
      if(page>0)OutlinedButton(onClick={page--}){Text(backLabel)}
      Button(onClick=advance){Text(nextLabel)}
     }
    }
   }
  }
 }
}

@Composable
fun FirstUseTourContent(locale:String,step:Int,onNext:()->Unit,onSkip:()->Unit) {
 val fr=locale!="en"
 val items=listOf(
  Triple("📊","Tableau de bord","Votre activité, vos objectifs, vos alertes et les chiffres du jour."),
  Triple("🧾","Première opération","Créez un ticket, un rendez-vous, un ordre de travail ou une vente selon votre activité."),
  Triple("📦","Stock et coûts","Suivez les quantités, les prix d’achat, les consommations et les marges."),
  Triple("🛡️","Sécurité et abonnement","Contrôlez les rôles, les appareils, les droits et l’échéance de votre organisation."),
  Triple("💬","Assistance","Consultez la FAQ et contactez l’assistance depuis votre espace.")
 )
 val item=items[step.coerceIn(0,items.lastIndex)]
 Box(Modifier.fillMaxSize().background(Color(0xAA000000)).padding(18.dp),contentAlignment=Alignment.BottomCenter) {
  Card(shape=RoundedCornerShape(24.dp),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)) {
   Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
    Text((step+1).toString()+" / 5",color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold)
    Text(if(fr)item.second else listOf("Dashboard","First transaction","Inventory and costs","Access and subscription","Support")[step],style=MaterialTheme.typography.bodyMedium)
    Text(if(fr)item.third else listOf("Your activity, goals, alerts and key daily figures.","Create a ticket, appointment, work order or sale for your business.","Track quantities, purchase prices, consumption and margins.","Control roles, devices, access rights and subscription expiry.","Browse the FAQ and contact support from your workspace.")[step],style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
     TextButton(onClick=onSkip){Text(when (locale) { "en" -> "Skip tutorial"; "ff-CM" -> "Waɗtu hollirgol"; else -> "Passer le tutoriel" })}
     Button(onClick=onNext){Text(if(step==4){when (locale) { "en" -> "Done"; "ff-CM" -> "Timmin"; else -> "Terminer" }}else{when (locale) { "en" -> "Got it"; "ff-CM" -> "Mi faamii"; else -> "J’ai compris" }})}
    }
   }
  }
 }
}

@Composable
fun AppearanceSettingsContent(locale:String,preferences:NaxaServicesPreferences,onChanged:(Boolean)->Unit,onLocale:(String)->Unit) {
 val fr=locale!="en"
 var mode by rememberSaveable { mutableStateOf(preferences.themeMode()) }
 var start by rememberSaveable { mutableStateOf(formatMinute(preferences.nightStart())) }
 var end by rememberSaveable { mutableStateOf(formatMinute(preferences.nightEnd())) }
 var torch by rememberSaveable { mutableStateOf(preferences.flashlightEnabled()) }
 var error by remember { mutableStateOf<String?>(null) }
 LazyColumn(Modifier.fillMaxSize().padding(horizontal=18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
  item{
   Spacer(Modifier.height(12.dp)); Text(when (locale) { "en" -> "Appearance and night mode"; "ff-CM" -> "No hollirtee e jemma"; else -> "Apparence et mode nuit" },style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold)
   Text(when (locale) { "en" -> "Choose your preferred display, day or night."; "ff-CM" -> "Suɓo no a yiɗi yiyde ñalawma e jemma."; else -> "Choisissez votre confort visuel, de jour comme de nuit." },color=MaterialTheme.colorScheme.onSurfaceVariant)
  }
  item{
   Card(colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)){
    Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
     Text(when (locale) { "en" -> "Application language"; "ff-CM" -> "Ɗemngal aplikasiyoŋ"; else -> "Langue de l’application" },fontWeight=FontWeight.Bold)
     Column(Modifier.fillMaxWidth().selectableGroup()) {
      listOf("fr" to "Français","en" to "English","ff-CM" to "Fulfulde").forEach { (code,label) ->
       Row(Modifier.fillMaxWidth().heightIn(min=48.dp).selectable(
        selected=locale==code,role=androidx.compose.ui.semantics.Role.RadioButton,
        onClick={if(locale!=code)onLocale(code)}
       ),verticalAlignment=Alignment.CenterVertically) {
        RadioButton(selected=locale==code,onClick=null)
        Spacer(Modifier.width(12.dp))
        Text(label)
       }
      }
     }
     if(locale=="ff-CM") Text("Won e hellooji keddii e Français.", color=MaterialTheme.colorScheme.onSurfaceVariant, style=MaterialTheme.typography.bodySmall)
     Text(when (locale) { "en" -> "Display mode"; "ff-CM" -> "No hollirtee"; else -> "Mode d’affichage" },fontWeight=FontWeight.Bold)
     listOf("dark","light","scheduled").forEach{value->
      Row(Modifier.fillMaxWidth().heightIn(min=48.dp).selectable(
       selected=mode==value,role=androidx.compose.ui.semantics.Role.RadioButton,onClick={mode=value}
      ),verticalAlignment=Alignment.CenterVertically){
       RadioButton(selected=mode==value,onClick=null)
       Spacer(Modifier.width(12.dp))
       Text(when(value){"dark"->when (locale) { "en" -> "Always dark"; "ff-CM" -> "Jemma sahaa fof"; else -> "Nuit permanente" };"light"->when (locale) { "en" -> "Always light"; "ff-CM" -> "Jayngol sahaa fof"; else -> "Clair permanent" };else->when (locale) { "en" -> "Scheduled automatically"; "ff-CM" -> "Wayla sahaa kala"; else -> "Automatique selon les heures" }})
      }
     }
     OutlinedTextField(start,{start=it;error=null},modifier=Modifier.fillMaxWidth(),label={Text(when (locale) { "en" -> "Night mode starts (HH:mm)"; "ff-CM" -> "Fuɗɗagol jemma (HH:mm)"; else -> "Activation du mode nuit (HH:mm)" })},singleLine=true)
     OutlinedTextField(end,{end=it;error=null},modifier=Modifier.fillMaxWidth(),label={Text(when (locale) { "en" -> "Night mode ends (HH:mm)"; "ff-CM" -> "Timmugol jemma (HH:mm)"; else -> "Désactivation du mode nuit (HH:mm)" })},singleLine=true)
     Row(verticalAlignment=Alignment.CenterVertically){
      Switch(checked=torch,onCheckedChange={torch=it})
      Spacer(Modifier.size(8.dp))
      Column { Text(when (locale) { "en" -> "Mini flashlight"; "ff-CM" -> "Fitila pamarela"; else -> "Mini-lampe torche" },fontWeight=FontWeight.SemiBold); Text(when (locale) { "en" -> "Soft visual light around touched controls."; "ff-CM" -> "Jayngol seeɗa e nokkuure nde a memi."; else -> "Effet graphique doux autour des zones touchées." },style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant) }
     }
     if(error!=null)Text(error!!,color=MaterialTheme.colorScheme.error)
     Button(onClick={
      val s=parseMinute(start);val e=parseMinute(end)
      if(s==null||e==null)error=when (locale) { "en" -> "Enter two valid times as HH:mm."; "ff-CM" -> "Winndu sahaaaji ɗiɗi feewɗi e HH:mm."; else -> "Saisis deux heures valides au format HH:mm." }
      else{preferences.saveTheme(mode,s,e,torch);onChanged(preferences.isLightNow());error=null}
     },modifier=Modifier.fillMaxWidth()){Text(when (locale) { "en" -> "Save preferences"; "ff-CM" -> "Danndu cuɓe"; else -> "Enregistrer les préférences" })}
    }
   }
  }
  item{
   Text(when (locale) { "en" -> "The flashlight is a UI animation. It never activates the phone LED flash and requires no camera permission."; "ff-CM" -> "Fitila ngol ko natal dirtungal tan. Udditataa fitila telefon walla ɗaɓɓude yamiroore kamera."; else -> "La lampe est une animation d’interface. Elle n’active jamais le flash LED du téléphone et ne demande aucune permission caméra." },style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
  }
 }
}
private fun parseMinute(v:String):Int? {
 val m=Regex("^([01][0-9]|2[0-3]):([0-5][0-9])$").matchEntire(v.trim())?:return null
 return m.groupValues[1].toInt()*60+m.groupValues[2].toInt()
}
private fun formatMinute(v:Int):String="%02d:%02d".format(v/60,v%60)

internal fun readableLegalDocument(read: () -> String): String? =
    try { read().takeIf { legalPlainText(it).isNotBlank() } } catch (_: java.io.IOException) { null }
