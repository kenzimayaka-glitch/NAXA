package cm.naxa.app

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private data class PharmacistFeed(
    val queue:List<JSONObject>,val notes:Map<String,JSONObject>,
    val internalRx:List<JSONObject>,val audit:List<JSONObject>
)

private suspend fun NativeOperations.checkPharmacist():String {
    val id=scopeId()
    fun valid(p:NaxaProfile)=p.userId==profile.userId && p.ageVerified &&
        p.effectiveRole=="pharmacien" && p.activeWorkspace=="pharmacy" && p.activePharmacyId==id
    check(valid(profile) && valid(requireNotNull(auth.restoreSession())))
    check(send("naxa_business_function",JSONObject()).trim().trim('"')=="pharmacien")
    check(send("naxa_active_role_pharmacy",JSONObject()).trim().trim('"')==id)
    val site=lookup("pharmacies","id,actif","id" to "eq.$id").single()
    check(site.getString("id")==id && site.getBoolean("actif"))
    return id
}

private suspend fun NativeOperations.pharmacistFeed(tab:Int):PharmacistFeed {
    val id=checkPharmacist()
    val site="pharmacie_id" to "eq.$id"
    val queue=if(tab==0) emptyList() else lookup("prescriptions",
        "id,pharmacie_id,source,statut,created_at",site,"source" to "eq.client",
        "statut" to "eq.en_attente","order" to "created_at.asc","limit" to "100")
    check(queue.all{it.getString("pharmacie_id")==id && it.getString("source")=="client" &&
        it.getString("statut")=="en_attente" && isNaxaUuid(it.getString("id"))})
    val notes=if(tab==0) emptyList() else lookup("prescription_preparations",
        "pharmacie_id,prescription_id,statut,notes_preparation,motif_complement,updated_at",site,
        "order" to "updated_at.desc","limit" to "100")
    check(notes.all{it.getString("pharmacie_id")==id && isNaxaUuid(it.getString("prescription_id"))})
    val mine=if(tab==1) emptyList() else JSONArray(send("pharmacien_prescriptions_recentes",
        JSONObject().put("p_pharmacie",id).put("p_limite",30))).marketRecords()
    check(mine.size<=30 && mine.all{isNaxaUuid(it.getString("id"))})
    val audit=if(tab<2) emptyList() else lookup("pharmacien_audit_events",
        "id,pharmacie_id,entity_type,entity_id,action,old_status,new_status,occurred_at",site,
        "order" to "occurred_at.desc","limit" to "200")
    check(audit.all{it.getString("pharmacie_id")==id})
    check(checkPharmacist()==id)
    return PharmacistFeed(queue,notes.associateBy{it.getString("prescription_id")},mine,audit)
}

private fun JSONObject.rxText(field:String)=if(isNull(field)) "" else optString(field)
private fun JSONObject.rxDate()=Instant.parse(rxText("occurred_at").ifBlank{getString("created_at")})
    .atZone(ZoneId.systemDefault()).toLocalDate()

private fun rxCsv(rows:List<JSONObject>):String {
    fun cell(value:String):String {
        val flat=value.replace(Regex("[\\p{Cntrl}]")," ").trim()
        val safe=if(flat.isNotEmpty() && flat.first() in listOf('=','+','-','@')) "'"+flat else flat
        return "\"" + safe.replace("\"","\"\"") + "\""
    }
    return "\uFEFFdate;type;action;reference;old_status;new_status\r\n"+rows.joinToString("\r\n"){r->
        listOf(r.rxText("occurred_at"),r.rxText("entity_type"),r.rxText("action"),
            r.rxText("entity_id").take(8),r.rxText("old_status"),r.rxText("new_status"))
            .joinToString(";"){cell(it)}
    }
}

@Composable
internal fun NativePharmacistSections(ops:NativeOperations,back:()->Unit) {
    key(ops){ ActivePharmacistContent(ops,back) }
}

@Composable
private fun ActivePharmacistContent(ops:NativeOperations,back:()->Unit) {
    val en=LocalWorkspaceEnglish.current || StoreLocale.current=="en"
    fun t(fr:String,english:String)=if(en)english else fr
    val tabs=listOf(t("Prescription","Prescription"),t("Préparations","Preparations"),
        t("Historique","History"),t("Rapports","Reports"))
    val p=ops.profile
    if(!p.ageVerified || p.effectiveRole!="pharmacien" || p.activeWorkspace!="pharmacy" ||
        !isNaxaUuid(p.activePharmacyId.orEmpty())) {
        TextButton(back){Text(t("Poste Pharmacien requis · Retour","Pharmacist access required · Back"))}
        return
    }
    val scope=rememberCoroutineScope()
    val lifecycle=LocalLifecycleOwner.current.lifecycle
    val resolver=LocalContext.current.contentResolver
    var tab by remember {mutableIntStateOf(0)}
    var revision by remember {mutableIntStateOf(0)}
    var busy by remember {mutableStateOf(false)}
    var notice by remember {mutableStateOf("")}
    var feed by remember {mutableStateOf<PharmacistFeed?>(null)}
    var failed by remember {mutableStateOf(false)}
    var period by remember {mutableStateOf("jour")}
    val periods=mapOf("jour" to t("Aujourd’hui","Today"),"7jours" to t("7 jours","7 days"),
        "30jours" to t("30 jours","30 days"),"tout" to t("Tout","All"))
    val fields=remember {mutableStateMapOf<String,String>()}
    var confirm by remember {mutableStateOf(false)}
    var uncertain by remember {mutableStateOf(false)}
    BackHandler(busy) {}
    LaunchedEffect(tab,revision,lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            feed=null
            failed=false
            try {
                feed=ops.pharmacistFeed(tab)
                awaitCancellation()
            } catch(e:CancellationException){throw e}
            catch(_:Exception){failed=true}
            finally{feed=null;confirm=false}
        }
    }
    fun dispatch(success:String,write:suspend (String)->Unit) {
        if(busy)return
        busy=true
        notice=""
        scope.launch {
            try {
                val site=ops.checkPharmacist()
                write(site)
                notice=success
                fields.clear()
                uncertain=false
            } catch(e:CancellationException){throw e}
            catch(_:Exception){
                uncertain=true
                notice=t("Action non confirmée. Vérifiez le journal avant de recommencer.",
                    "Action not confirmed. Check the history before trying again.")
            } finally { busy=false;feed=null;revision++ }
        }
    }
    val since=when(period){
        "jour"->LocalDate.now()
        "7jours"->LocalDate.now().minusDays(6)
        "30jours"->LocalDate.now().minusDays(29)
        else->LocalDate.MIN
    }
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")){uri->
        if(uri!=null)dispatch(t("Export enregistré","Export saved")){site->
            val latest=ops.pharmacistFeed(3).audit.filter{!it.rxDate().isBefore(since)}
            val receipt=ops.send("pharmacien_journaliser_export",JSONObject()
                .put("p_period",period).put("p_row_count",latest.size)).trim().trim('"')
            check(isNaxaUuid(receipt) && ops.checkPharmacist()==site)
            withContext(Dispatchers.IO) {
                requireNotNull(resolver.openOutputStream(uri,"wt")).use{it.write(rxCsv(latest).toByteArray())}
            }
        }
    }
    Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(horizontal=16.dp)) {
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
            TextButton(back,enabled=!busy){Text(t("Retour","Back"))}
            TextButton({feed=null;revision++;notice="";uncertain=false},enabled=!busy){Text(t("Actualiser","Refresh"))}
        }
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            tabs.forEachIndexed{i,title->FilterChip(selected=tab==i,onClick={
                if(tab!=i){feed=null;tab=i;notice="";confirm=false}
            },enabled=!busy,label={Text(title)})}
        }
        if(notice.isNotEmpty())Text(notice)
        val data=feed
        if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
        if(failed) Text(t("Accès ou données indisponibles. Vérifiez le poste actif.","Access or data unavailable. Check the active role."))
        else if(data==null)Text(t("Vérification du poste…","Checking access…"))
        else key(tab,revision) {
            val patient=fields["patient_nom"].orEmpty().trim()
            val product=fields["designation"].orEmpty().trim()
            val quantity=fields["quantite"]?.toIntOrNull() ?: 0
            val ids=listOf("client_id","consultation_id")
            val valid=patient.isNotEmpty() && product.isNotEmpty() && quantity>0 &&
                ids.all{fields[it].isNullOrBlank() || isNaxaUuid(fields[it].orEmpty().trim())}
            if(confirm && valid && tab==0)AlertDialog(
                onDismissRequest={confirm=false},title={Text(t("Confirmer la prescription","Confirm prescription"))},
                text={Text("$patient\n$product × $quantity\n"+fields["posologie"].orEmpty())},
                dismissButton={TextButton({confirm=false}){Text(t("Annuler","Cancel"))}},
                confirmButton={Button({
                    confirm=false
                    val payload=JSONObject().put("p_patient_nom",patient).put("p_designation",product).put("p_quantite",quantity)
                    for(k in ids+listOf("posologie","duree","instructions","commentaire"))
                        payload.put("p_"+k,fields[k]?.trim()?.takeIf{it.isNotEmpty()} ?: JSONObject.NULL)
                    dispatch(t("Prescription enregistrée","Prescription saved")){site->
                        val result=ops.send("pharmacien_creer_prescription",payload.put("p_pharmacie",site))
                        check(isNaxaUuid(result.trim().trim('"')))
                    }
                },enabled=!busy && !uncertain){Text(t("Confirmer","Confirm"))}})
            var query by remember{mutableStateOf("")}
            var kind by remember{mutableStateOf("")}
            var start by remember{mutableStateOf("")}
            var end by remember{mutableStateOf("")}
            LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(10.dp),
                    contentPadding=PaddingValues(bottom=40.dp)) {
                if(tab==0){
                    item{Text(t("Émettre une prescription","Issue a prescription"),style=MaterialTheme.typography.titleLarge)}
                    val inputs=linkedMapOf("patient_nom" to t("Nom du patient","Patient name"),
                        "client_id" to t("ID client facultatif","Optional client ID"),
                        "consultation_id" to t("ID consultation facultatif","Optional consultation ID"),
                        "designation" to t("Désignation","Product"),"quantite" to t("Quantité entière","Whole quantity"),
                        "posologie" to t("Posologie","Dosage"),"duree" to t("Durée","Duration"),
                        "instructions" to t("Instructions","Instructions"),"commentaire" to t("Commentaire interne","Internal note"))
                    items(inputs.keys.toList(),key={it}){k->
                        OutlinedTextField(fields[k].orEmpty(),{v->if(k!="quantite" || v.all{it.isDigit()})fields[k]=v},
                            Modifier.fillMaxWidth(),enabled=!busy,label={Text(inputs.getValue(k))})
                    }
                    item{Button({confirm=true},enabled=valid && !busy && !uncertain){Text(t("Vérifier la prescription","Review prescription"))}}
                    item{Text(t("Prescriptions récentes","Recent prescriptions"))}
                    items(data.internalRx){r->Text(r.getString("id").take(8)+" · "+r.rxDate()+" · "+r.rxText("statut"))}
                }else if(tab==1){
                    item{Text(t("La préparation ne vaut pas validation.","Preparation does not approve a prescription."))}
                    if(data.queue.isEmpty())item{Text(t("Aucune ordonnance en attente.","No pending orders."))}
                    items(data.queue,key={it.getString("id")}){r->
                        val id=r.getString("id")
                        val previous=data.notes[id]
                        var note by remember{mutableStateOf(previous?.rxText("notes_preparation").orEmpty())}
                        Text(id.take(8)+" · "+r.rxDate()+" · "+previous?.rxText("statut").orEmpty())
                        OutlinedTextField(note,{note=it},Modifier.fillMaxWidth(),enabled=!busy,
                            label={Text(t("Notes de préparation","Preparation notes"))})
                        Button({dispatch(t("Préparation enregistrée","Preparation saved")){site->
                            val current=ops.lookup("prescriptions","id,pharmacie_id,source,statut","pharmacie_id" to "eq.$site","id" to "eq.$id").single()
                            check(current.getString("pharmacie_id")==site && current.getString("id")==id &&
                                current.getString("source")=="client" && current.getString("statut")=="en_attente")
                            ops.send("pharmacien_soumettre_preparation",JSONObject().put("p_prescription",id).put("p_notes",note.trim()))
                            val saved=ops.lookup("prescription_preparations","prescription_id,pharmacie_id,statut,notes_preparation",
                                "pharmacie_id" to "eq.$site","prescription_id" to "eq.$id").single()
                            check(saved.getString("prescription_id")==id && saved.getString("pharmacie_id")==site &&
                                saved.getString("statut")=="soumise" && saved.rxText("notes_preparation")==note.trim())
                        }},enabled=!busy && !uncertain && note.isNotBlank()){Text(t("Enregistrer la préparation","Save preparation"))}
                    }
                }else if(tab==2){
                    val kinds=mapOf("" to t("Tous","All"),"incoming" to t("Reçues","Incoming"),
                        "internal" to t("Internes","Internal"),"consultation" to t("Consultations","Consultations"),
                        "prescription" to t("Décisions","Decisions"),"preparation" to t("Préparations","Preparations"),
                        "report" to t("Exports","Exports"))
                    val from=runCatching{LocalDate.parse(start)}.getOrNull()
                    val to=runCatching{LocalDate.parse(end)}.getOrNull()
                    val dates=(start.isBlank() || from!=null) && (end.isBlank() || to!=null) && (from==null || to==null || from<=to)
                    item{OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),label={Text(t("Référence, état ou action","Reference, status or action"))})}
                    item{Row(Modifier.horizontalScroll(rememberScrollState())){kinds.forEach{(k,label)->
                        FilterChip(selected=k==kind,onClick={kind=k},label={Text(label)})
                    }}}
                    item{Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                        OutlinedTextField(start,{start=it},Modifier.weight(1f),label={Text(t("Du · AAAA-MM-JJ","From · YYYY-MM-DD"))})
                        OutlinedTextField(end,{end=it},Modifier.weight(1f),label={Text(t("Au · AAAA-MM-JJ","To · YYYY-MM-DD"))})
                    }}
                    val records=(data.audit.map{it.rxText("entity_type") to it}+data.queue.map{"incoming" to it}+
                        data.internalRx.map{"internal" to it}).filter{(k,r)->
                        dates && (kind.isBlank() || kind==k) && (from==null || r.rxDate()>=from) &&
                            (to==null || r.rxDate()<=to) && listOf("id","entity_id","action","statut","new_status").any{
                                r.rxText(it).contains(query.trim(),ignoreCase=true)}
                    }.sortedByDescending{it.second.rxDate()}
                    item{Text(if(!dates)t("Dates invalides","Invalid dates") else t("Opérations visibles","Visible operations")+" · "+records.size)}
                    items(records){(k,r)->
                        Text(listOf(r.rxDate().toString(),kinds[k]?:k,r.rxText("entity_id").ifBlank{r.rxText("id")}.take(8),
                            r.rxText("action"),r.rxText("old_status"),r.rxText("new_status"),r.rxText("statut"))
                            .filter{it.isNotBlank()}.joinToString(" · "))
                        HorizontalDivider()
                    }
                }else{
                    val events=data.audit.filter{it.rxDate()>=since}
                    val pending=data.queue.filter{it.rxDate()>=since}
                    item{Text(t("Indicateurs sur les dossiers chargés","Metrics for loaded records"),style=MaterialTheme.typography.titleMedium)}
                    item{Row(Modifier.horizontalScroll(rememberScrollState())){periods.forEach{(k,label)->
                        FilterChip(selected=k==period,onClick={period=k},label={Text(label)})
                    }}}
                    val counts=listOf(
                        t("En attente","Pending") to pending.size,
                        t("Émises","Issued") to data.internalRx.count{it.rxDate()>=since},
                        t("Préparations chargées","Loaded preparations") to data.notes.size,
                        t("Compléments","Additional information") to pending.count{!data.notes[it.getString("id")]?.rxText("motif_complement").isNullOrBlank()},
                        t("Consultations créées","Consultations created") to events.count{it.rxText("entity_type")=="consultation" && it.rxText("action")=="created"},
                        t("Événements prescription","Prescription events") to events.count{it.rxText("entity_type")=="prescription"},
                        t("Événements préparation","Preparation events") to events.count{it.rxText("entity_type")=="preparation"},
                        t("Exports journalisés","Logged exports") to events.count{it.rxText("entity_type")=="report" && it.rxText("action")=="exported"})
                    items(counts){(label,count)->Text("$label · $count")}
                    item{Button({export.launch("NAXA-report-$period-"+LocalDate.now()+".csv")},enabled=!busy && !uncertain){
                        Text(t("Exporter le journal CSV","Export CSV log"))
                    }}
                }
            }
        }
    }
}
