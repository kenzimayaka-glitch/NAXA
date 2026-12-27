package cm.naxa.btp

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import java.time.ZoneId
import java.util.Currency
import java.util.Locale

internal fun checkProjectIdentity(records:SiteBookRows) {
    val seen = mutableSetOf<String>()
    records.forEachIndexed { index,r ->
        require(r.size==11 && r[0]=="profile" && r[1]==(index+1).toString())
        require(r.all { it.trim()==it && it.isNotBlank() && it.length<=175 && it.none(Char::isISOControl) })
        require(r[2].length>=2 && r[3].length>=3 && r[4] in Locale.getISOCountries())
        require(Currency.getInstance(r[5]).defaultFractionDigits>=0)
        require(r[6] in ZoneId.getAvailableZoneIds())
        require(r[7].length>=2 && r[8].length>=5 && r[9].length>=3 && r[10].length>=5)
        require(seen.add(r[9].uppercase(Locale.ROOT)))
        if(index>0) {
            val previous = records[index-1]
            require(listOf(3,4,5,6,7).all { previous[it]==r[it] })
            require(previous[2]!=r[2] || previous[8]!=r[8])
        }
    }
}

@Composable
internal fun IdentityDesk(english:Boolean, history:SiteBookRows, append:(List<String>)->Unit) {
    fun t(fr:String,en:String) = if(english) en else fr
    if(runCatching { checkProjectIdentity(history) }.isFailure) {
        Text(t("Fiche incohérente, saisie suspendue.","Inconsistent profile. Editing paused."))
        return
    }
    val labels=listOf(t("Raison sociale","Legal name"),t("Identifiant de l’entreprise","Company ID"),
        t("Pays · code ISO à deux lettres","Country · two-letter ISO code"),
        t("Devise · code ISO à trois lettres","Currency · three-letter ISO code"),
        t("Fuseau · ex. Africa/Douala","Time zone · e.g. Africa/Douala"),
        t("Référence du site","Site reference"),t("Adresse du site","Site address"),
        t("Référence du justificatif","Document reference"),t("Motif du rattachement ou de la correction","Link or correction reason"))
    val prev=history.lastOrNull()
    var expanded by remember(history.size) { mutableStateOf(prev==null) }
    var values by remember(history.size) { mutableStateOf(List(labels.size){ if(it < 7) prev?.get(it+2).orEmpty() else "" }) }
    var warn by remember(history.size) { mutableStateOf(false) }
    Text(t("Rattachement documentaire à ce dossier. Aucun accès au site accordé.",
        "Project reference only. This does not grant site access."))
    history.asReversed().forEach { r ->
        HorizontalDivider()
        Text("V"+r[1]+" · "+r[2]+" · "+r[3],style=MaterialTheme.typography.titleMedium)
        Text(r[4]+" · "+r[5]+" · "+r[6])
        Text(r[7]+" · "+r[8])
        Text(r[9]+" · "+r[10])
    }
    if(!expanded) {
        TextButton(onClick={expanded=true}) {Text(t("Corriger le nom ou l’adresse","Correct name or address"))}
        return
    }
    labels.forEachIndexed { i,label ->
        OutlinedTextField(values[i],{ s ->
            if(s.length<=175) values=values.toMutableList().apply { this[i]=s }
            warn=false
        }, readOnly=prev!=null && i in 1..5,singleLine=true,label={Text(label)},
            modifier=Modifier.fillMaxWidth().testTag("profile$i"))
    }
    if(warn) Text(t("Vérifiez les codes, le fuseau, l’adresse, le motif et la nouvelle pièce.",
        "Check codes, time zone, address, reason and new document."),color=MaterialTheme.colorScheme.error)
    Button(onClick={
        val row=listOf("profile",(history.size+1).toString())+values.mapIndexed { i,s ->
            if(i in listOf(1,2,3,5)) s.trim().uppercase(Locale.ROOT) else s.trim()
        }
        warn=runCatching { checkProjectIdentity(history+listOf(row)) }.isFailure
        if(!warn) append(row)
    },enabled=values.all { it.isNotBlank() },modifier=Modifier.testTag("profileSave")) {
        Text(t("Conserver cette version","Save revision"))
    }
}
