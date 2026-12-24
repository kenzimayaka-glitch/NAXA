package cm.naxa.loyable

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp

/** Local consultation only. The server owns versioned consent and eligibility. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun EntryTerms(locale:String) {
 val english=locale=="en"
 val title=if(english)"Terms of Use" else "Conditions Générales d'Utilisations"
 val prefix=if(english)"By continuing, I accept the " else "En continuant, j'accepte les "
 var open by remember(locale){mutableStateOf(false)}
 val ink=MaterialTheme.colorScheme.primary
 Text(buildAnnotatedString {
  append(prefix)
  withLink(LinkAnnotation.Clickable("terms",TextLinkStyles(style=SpanStyle(color=ink,fontWeight=FontWeight.SemiBold,textDecoration=TextDecoration.Underline))){open=true}){append(title)}
  append(".")
 },style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.fillMaxWidth().padding(vertical=6.dp).testTag("entry-terms"))
 if(!open)return
 val assets=LocalContext.current.assets
 val language=if(english)"en" else "fr"
 val articles=remember(language){
  assets.open("loyable-terms/2026-11-v1.$language.txt").bufferedReader().use{it.readLines()}.drop(1).filter{it.isNotBlank()}
 }
 ModalBottomSheet(onDismissRequest={open=false},sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true)){
  Column(Modifier.fillMaxWidth().fillMaxHeight(.9f).padding(horizontal=20.dp)){
   Row(Modifier.fillMaxWidth(),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){
    Text(title,style=MaterialTheme.typography.titleLarge,modifier=Modifier.weight(1f).semantics{heading()})
    IconButton(onClick={open=false},modifier=Modifier.size(48.dp).semantics{contentDescription=if(english)"Close" else "Fermer"}){Text("×",style=MaterialTheme.typography.headlineMedium)}
   }
   Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
    articles.forEach{line->
     if(line.first().isDigit()&&line.substringBefore('.').toIntOrNull()!=null)Text(line,style=MaterialTheme.typography.titleMedium,modifier=Modifier.semantics{heading()})
     else Text(line,style=MaterialTheme.typography.bodyMedium)
    }
   }
  }
 }
}
