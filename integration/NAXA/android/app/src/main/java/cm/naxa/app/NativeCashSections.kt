package cm.naxa.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

private enum class CashView { Clients, Credits, Sales, Requests, Reports, Sessions }
private data class CashData(val pharmacy:String, val rows:List<JSONObject>,
    val identities:Map<String,String> = emptyMap(), val requests:Set<String> = emptySet(),
    val sessions:List<JSONObject> = emptyList())
private val cashZone = ZoneId.of("Africa/Douala")
private fun JSONObject.cashText(k:String) = if (isNull(k)) "" else getString(k).trim()
private fun JSONObject.cashDate() = Instant.parse(cashText("paid_at").ifBlank {getString("created_at")}).atZone(cashZone).toLocalDate()
private fun JSONObject.cashMoney(k:String) = get(k).toString().toBigDecimal().longValueExact()
private fun cashStamp(raw:String) = if(raw.isBlank()) "—" else runCatching {
    Instant.parse(raw).atZone(cashZone).format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))
}.getOrDefault("—")

internal fun cashSectionAccess(p:NaxaProfile) = p.ageVerified && p.activeWorkspace=="pharmacy" &&
    p.effectiveRole=="caisse" && isNaxaUuid(p.userId) && p.activePharmacyId?.let { isNaxaUuid(it) }==true

internal fun cashRefundKey(uid:String,pharmacy:String,id:String,balance:Long,version:String):String {
    require(isNaxaUuid(uid) && isNaxaUuid(pharmacy) && isNaxaUuid(id) && balance>0 && version.isNotBlank())
    // Retries against the same credit revision must keep the same server operation key.
    return UUID.nameUUIDFromBytes("cash-repayment|$uid|$pharmacy|$id|$balance|$version".toByteArray()).toString()
}

private class CashReader(private val ops:NativeOperations) {
    private val uid=ops.profile.userId
    private val office=ops.scopeId()
    private val scope="pharmacie_id" to "eq.$office"
    private val owner="created_by" to "eq.$uid"
    private val author="demandee_par" to "eq.$uid"
    private suspend fun validateSession(){
        val live=requireNotNull(ops.auth.restoreSession())
        check(cashSectionAccess(live) && live.userId==uid && live.activePharmacyId==office)
    }
    private suspend fun authorize():String {
        require(cashSectionAccess(ops.profile))
        validateSession()
        check(ops.send("naxa_business_function",JSONObject()).trim().trim('"')=="caisse")
        check(ops.send("naxa_active_role_pharmacy",JSONObject()).trim().trim('"')==office)
        val p=ops.lookup("pharmacies","id,nom,actif,visible_recherche","id" to "eq.$office").single()
        check(p.getString("id")==office && p.getBoolean("actif") && p.getBoolean("visible_recherche"))
        return p.getString("nom")
    }
    private suspend fun records(table:String,fields:String,vararg filters:Pair<String,String>):List<JSONObject> {
        val rows=ops.lookup(table,"id,pharmacie_id,$fields",scope,*filters)
        check(rows.map{it.getString("id")}.distinct().size==rows.size)
        for(r in rows){
            check(isNaxaUuid(r.getString("id")) && r.getString("pharmacie_id")==office)
            for((k,v) in filters) if(v.startsWith("eq."))check(r.getString(k)==v.removePrefix("eq."))
        }
        return rows
    }
    private suspend fun sessions():List<JSONObject>{
        val rows=ops.lookup("caisses_sessions",
            "id,caisse_id,ouvert_par,ouvert_at,cloture_at,statut,fond_initial,total_theorique,total_compte,ecart,caisses!inner(pharmacie_id)",
            "ouvert_par" to "eq.$uid","caisses.pharmacie_id" to "eq.$office","order" to "ouvert_at.desc","limit" to "100")
        check(rows.all{it.getString("ouvert_par")==uid && it.getJSONObject("caisses").getString("pharmacie_id")==office &&
            isNaxaUuid(it.getString("id")) && isNaxaUuid(it.getString("caisse_id"))})
        return rows
    }
    private suspend fun requests()=records("vente_annulation_demandes","vente_id,motif,statut,created_at,demandee_par,decidee_at",
        author,"order" to "created_at.desc","limit" to "200")
    private val creditFields="client_id,solde,plafond,updated_at,actif"
    suspend fun load(view:CashView):CashData {
        val name=authorize()
        val data=when(view){
            CashView.Clients,CashView.Credits -> {
                val rows=if(view==CashView.Clients)
                    records("client_fiches","client_id,reference_client,actif,created_at","order" to "created_at.desc","limit" to "200")
                else records("client_credits",creditFields,"order" to "updated_at.desc","limit" to "200")
                    .filter{it.getBoolean("actif") && it.cashMoney("solde")>0}
                check(rows.all{isNaxaUuid(it.getString("client_id"))})
                val identities=mutableMapOf<String,String>()
                for(ids in rows.map{it.getString("client_id")}.distinct().chunked(35)){
                    for(p in ops.lookup("profiles","id,first_name,last_name,phone,username","id" to "in.("+ids.joinToString(",")+")")){
                        val id=p.getString("id")
                        require(id in ids)
                        identities[id]=listOf("first_name","last_name","username","phone").map{p.cashText(it)}.filter{it.isNotBlank()}.joinToString(" ")
                    }
                }
                CashData(name,rows,identities)
            }
            CashView.Sales,CashView.Reports -> {
                val rows=records("ventes","created_by,numero_vente,total_net,statut,mode_paiement,created_at,paid_at",
                    owner,"order" to "created_at.desc","limit" to "500")
                rows.forEach { it.cashDate(); require(it.cashMoney("total_net")>=0) }
                if(view==CashView.Sales) CashData(name,rows,requests=requests().filter{
                    it.cashText("decidee_at").isBlank()
                }.map{it.getString("vente_id")}.toSet())
                else CashData(name,rows,sessions=sessions())
            }
            CashView.Requests->CashData(name,requests())
            CashView.Sessions->CashData(name,sessions())
        }
        validateSession()
        return data
    }
    suspend fun cancel(row:JSONObject,reason:String):String {
        val id=row.getString("id")
        require(isNaxaUuid(id) && reason.trim().length in 3..300)
        authorize()
        val sale=records("ventes","created_by,statut,total_net",owner,"id" to "eq.$id").single()
        require(sale.getString("statut")=="payee" && sale.cashMoney("total_net")==row.cashMoney("total_net"))
        validateSession()
        val key=ops.send("vente_annulation_demander",JSONObject().put("p_vente",id).put("p_motif",reason.trim())).trim().trim('"')
        require(isNaxaUuid(key))
        val request=records("vente_annulation_demandes","demandee_par,vente_id,motif",author,"id" to "eq.$key","vente_id" to "eq.$id").single()
        check(request.getString("motif").trim()==reason.trim())
        validateSession()
        return key
    }
    suspend fun collect(row:JSONObject,amount:Int,reference:String,note:String):Pair<String,Long>{
        authorize()
        val id=row.getString("id")
        val client=row.getString("client_id")
        val balance=row.cashMoney("solde")
        val version=row.getString("updated_at")
        require(amount>0 && amount<=balance && reference.length<=120 && note.length<=300 && isNaxaUuid(client))
        val key=cashRefundKey(uid,office,id,balance,version)
        suspend fun current()=records("client_credits",creditFields,"id" to "eq.$id","client_id" to "eq.$client").single()
        val now=current()
        require(now.getBoolean("actif") && now.getString("updated_at")==version && now.cashMoney("solde")==balance)
        validateSession()
        val result=ops.send("client_credit_rembourser",JSONObject().put("p_credit",id).put("p_montant",amount)
            .put("p_mode","especes").put("p_reference",reference.trim().ifBlank{null} ?: JSONObject.NULL)
            .put("p_motif",note.trim().ifBlank{null} ?: JSONObject.NULL).put("p_idempotency_key",key)
            .put("p_verification_beneficiaire",false).put("p_verification_montant",false).put("p_confirmation_client_vue",false)).trim().trim('"')
        require(isNaxaUuid(result))
        val after=current().cashMoney("solde")
        check(after==balance-amount)
        validateSession()
        return result to after
    }
}
private fun cashStatus(s:String,en:Boolean):String=when(s){
    "payee" -> if(en)"Paid" else "Payée"
    "annulee" -> if(en)"Cancelled" else "Annulée"
    "brouillon" -> if(en)"Draft" else "Brouillon"
    "en_attente" -> if(en)"Pending" else "En attente"
    "acceptee","approuvee" -> if(en)"Approved" else "Approuvée"
    "refusee","rejetee" -> if(en)"Declined" else "Refusée"
    "ouverte" -> if(en)"Open" else "Ouverte"
    "cloturee","fermee" -> if(en)"Closed" else "Clôturée"
    else -> s.replace('_',' ')
}

@Composable
internal fun NativeCashSections(ops:NativeOperations,back:()->Unit) {
    key(ops) { CashSectionsBody(ops,back) }
}

@Composable
private fun CashSectionsBody(ops:NativeOperations,back:()->Unit) {
    val en=LocalWorkspaceEnglish.current || StoreLocale.current=="en"
    fun t(fr:String,eng:String)=if(en)eng else fr
    val labels=listOf(t("Clients","Customers"),t("Crédits","Credit"),t("Mes ventes","My sales"),
        t("Annulations","Cancellations"),t("Rapports","Reports"),t("Service","Shifts"))
    if(!cashSectionAccess(ops.profile)){
        Column(Modifier.padding(16.dp)){
            Text(t("Sélectionnez un poste de caisse actif dans votre pharmacie.","Select an active cashier role at your pharmacy."))
            TextButton(onClick=back){Text(t("Retour","Back"))}
        }
        return
    }
    val reader=remember(ops){CashReader(ops)}
    var tab by remember{mutableStateOf(CashView.Clients)}
    var data by remember{mutableStateOf<CashData?>(null)}
    var busy by remember{mutableStateOf(true)}
    var revision by remember{mutableIntStateOf(0)}
    var error by remember{mutableStateOf(false)}
    var feedback by remember{mutableStateOf("")}
    var query by remember(tab){mutableStateOf("")}
    var filter by remember(tab){mutableStateOf("")}
    var days by remember{mutableIntStateOf(30)}
    var selected by remember{mutableStateOf<JSONObject?>(null)}
    var ticket by remember{mutableStateOf<String?>(null)}
    val scope=rememberCoroutineScope()
    var posting by remember{mutableStateOf(false)}
    fun load(which:CashView) {
        if(posting)return
        data=null
        tab=which
        busy=true
        error=false
        revision++
    }
    BackHandler {
        if(!posting) when{
            selected!=null -> selected=null
            ticket!=null -> ticket=null
            else -> back()
        }
    }
    LaunchedEffect(tab,revision){
        try{data=reader.load(tab)}
        catch(e:CancellationException){throw e}
        catch(_:Exception){data=null;error=true}
        finally{busy=false}
    }
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
            TextButton(onClick=back,enabled=!posting){Text(t("Retour","Back"))}
            TextButton(onClick={feedback="";load(tab)},enabled=!posting&&!busy){Text(t("Actualiser","Refresh"))}
        }
        Text(data?.pharmacy ?: t("Caisse","Checkout"),style=MaterialTheme.typography.titleLarge)
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            CashView.values().forEach{view->
                FilterChip(selected=tab==view,onClick={if(tab!=view){feedback="";load(view)}},enabled=!posting,label={Text(labels[view.ordinal])})
            }
        }
        if(posting||busy)LinearProgressIndicator(Modifier.fillMaxWidth())
        if(error)Text(t("Données indisponibles. Vérifiez votre poste et la connexion, puis actualisez.","Data unavailable. Check your role and connection, then refresh."),color=MaterialTheme.colorScheme.error)
        val snapshot=data
        key(tab,revision) {
            LazyColumn(Modifier.fillMaxWidth().weight(1f),verticalArrangement=Arrangement.spacedBy(10.dp),contentPadding=PaddingValues(bottom=24.dp)){
                if(feedback.isNotEmpty()) item { Text(feedback) }
                if(snapshot==null)return@LazyColumn
                if(tab==CashView.Reports){
                    val today=LocalDate.now(cashZone)
                    val rows=snapshot.rows.filter{days==0||it.cashDate() in today.minusDays(days-1L)..today}
                    val paid=rows.filter{it.cashText("statut")=="payee"}
                    item {
                        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
                            listOf(1,7,30,0).forEach{n->
                                FilterChip(selected=n==days,onClick={days=n},label={
                                    Text(when(n){0->t("Tout","All");1->t("Aujourd’hui","Today");else->"$n "+t("jours","days")})
                                })
                            }
                        }
                        Text(t("Mes 500 dernières ventes au maximum · heure de Douala","Up to my 500 most recent sales · Douala time"))
                        FinanceTotals(t("Total payé","Paid total"),paid.sumOf{it.cashMoney("total_net")}.toString()+" FCFA",
                            paid.size.toString()+" / "+rows.size+" "+t("ventes payées","sales paid"))
                        Text(t("Mes sessions récentes","My recent shifts")+" · "+snapshot.sessions.size)
                    }
                }else{
                    if(tab!=CashView.Sessions)item{
                        OutlinedTextField(value=query,onValueChange={query=it.take(90)},singleLine=true,
                            modifier=Modifier.fillMaxWidth(),label={Text(t("Rechercher","Search"))})
                        if(tab==CashView.Sales)Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                            listOf("","payee","brouillon","annulee").forEach{s->
                                FilterChip(selected=filter==s,onClick={filter=s},label={Text(if(s.isBlank())t("Tout","All") else cashStatus(s,en))})
                            }
                        }
                    }
                }
                val list=if(tab==CashView.Reports)snapshot.sessions else snapshot.rows.filter{row->
                    val id=row.cashText("client_id")
                    val text=listOf(row.cashText("id"),row.cashText("reference_client"),id,snapshot.identities[id].orEmpty(),
                        row.cashText("numero_vente"),row.cashText("vente_id"),row.cashText("motif"),row.cashText("mode_paiement"),
                        cashStatus(row.cashText("statut"),en),row.cashText("created_at")).joinToString(" ")
                    (filter.isEmpty()||row.cashText("statut")==filter)&&text.contains(query.trim(),ignoreCase=true)
                }
                if(list.isEmpty())item{Text(t("Aucun résultat.","No results."))}
                items(list,key={it.getString("id")}){r->
                    val id=r.getString("id")
                    val status=cashStatus(r.cashText("statut"),en)
                    Card(Modifier.fillMaxWidth()){
                        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
                            when(tab){
                                CashView.Clients,CashView.Credits -> {
                                    val client=r.getString("client_id")
                                    Text(snapshot.identities[client].orEmpty().ifBlank{client},style=MaterialTheme.typography.titleMedium)
                                    if(tab==CashView.Clients){
                                        Text(r.cashText("reference_client").ifBlank{client})
                                        Text(if(r.getBoolean("actif"))t("Actif","Active") else t("Inactif","Inactive"))
                                    }else{
                                        Text(t("À rembourser","Balance due")+" · "+r.cashMoney("solde")+" FCFA")
                                        Text(t("Plafond","Limit")+" · "+r.cashMoney("plafond")+" FCFA")
                                        OutlinedButton(onClick={selected=r},enabled=!posting){Text(t("Encaisser en espèces","Collect cash"))}
                                    }
                                }
                                CashView.Sales -> {
                                    Text(r.cashText("numero_vente").ifBlank{id},style=MaterialTheme.typography.titleMedium)
                                    Text(status+" · "+r.cashMoney("total_net")+" FCFA")
                                    Text(cashStamp(r.cashText("paid_at").ifBlank{r.cashText("created_at")})+" · "+r.cashText("mode_paiement"))
                                    if(r.cashText("statut")=="payee"){
                                        OutlinedButton(onClick={ticket=id},enabled=!posting){Text(t("Revoir le ticket","View receipt"))}
                                        if(id in snapshot.requests)Text(t("Demande en attente","Request pending"))
                                        else TextButton(onClick={selected=r},enabled=!posting){Text(t("Demander l’annulation","Request cancellation"))}
                                    }
                                }
                                CashView.Requests -> {
                                    Text(r.getString("vente_id"))
                                    Text(status+" · "+r.getString("motif"))
                                    Text(cashStamp(r.cashText("created_at"))+" → "+cashStamp(r.cashText("decidee_at")))
                                }
                                CashView.Reports,CashView.Sessions -> {
                                    Text(t("Caisse","Till")+" "+r.getString("caisse_id").take(8)+" · "+status)
                                    Text(cashStamp(r.cashText("ouvert_at"))+" → "+cashStamp(r.cashText("cloture_at")))
                                    listOf("fond_initial" to t("Fond initial","Opening float"),"total_theorique" to t("Théorique","Expected"),
                                        "total_compte" to t("Compté","Counted"),"ecart" to t("Écart","Difference")).forEach{(field,label)->
                                        Text(label+" · "+if(r.isNull(field))"—" else r.get(field).toString()+" FCFA")
                                    }
                                }
                            }
                        }
                    }
                }
                if(tab==CashView.Sessions)item{
                    OutlinedButton(onClick=back){Text(t("Revenir au poste de caisse","Return to checkout"))}
                }
            }
        }
    }
    ticket?.let { ExpressPaidReceipt(ops,it){ticket=null} }
    selected?.let { row ->
        val credit=tab==CashView.Credits
        var amount by remember(row){mutableStateOf("")}
        var reference by remember(row){mutableStateOf("")}
        var note by remember(row){mutableStateOf("")}
        var ready by remember(row){mutableStateOf(false)}
        val n=amount.toIntOrNull() ?: 0
        val valid=if(credit)n>0&&n<=row.cashMoney("solde") else note.trim().length>=3
        AlertDialog(onDismissRequest={if(!posting)selected=null},title={Text(
            if(credit)t("Remboursement en espèces","Cash repayment") else t("Demande d’annulation","Cancellation request"))},
            text={
                Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
                    Text(data?.pharmacy.orEmpty())
                    if(credit){
                        val client=row.getString("client_id")
                        Text(data?.identities?.get(client).orEmpty().ifBlank{client})
                        Text(t("Solde","Balance")+" · "+row.cashMoney("solde")+" FCFA")
                        OutlinedTextField(amount,{if(it.length<=10&&it.all{c->c in '0'..'9'}){amount=it;ready=false}},
                            enabled=!posting,label={Text(t("Montant en FCFA","Amount in FCFA"))},singleLine=true,
                            keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
                        OutlinedTextField(reference,{reference=it.take(120);ready=false},enabled=!posting,singleLine=true,
                            label={Text(t("Référence facultative","Optional reference"))})
                    }else{
                        Text(row.cashText("numero_vente").ifBlank{row.getString("id")}+" · "+row.cashMoney("total_net")+" FCFA")
                        Text(t("La vente reste inchangée jusqu’à la décision du responsable.","The sale remains unchanged until a supervisor makes a decision."))
                    }
                    OutlinedTextField(note,{note=it.take(300);ready=false},enabled=!posting,singleLine=true,
                        label={Text(if(credit)t("Motif facultatif","Optional note") else t("Motif · 3 caractères minimum","Reason · 3 characters minimum"))})
                    if(credit&&valid)Text(t("Solde prévu","Expected balance")+" · "+(row.cashMoney("solde")-n)+" FCFA")
                    if(posting)LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            },
            confirmButton={TextButton(enabled=valid&&!posting,onClick={
                if(!ready)ready=true
                else if(!posting){
                    posting=true
                    scope.launch{
                        try{
                            feedback=if(credit){
                                val (op,remaining)=reader.collect(row,n,reference,note)
                                t("Reçu espèces","Cash receipt")+" · "+op+"\n"+n+" FCFA · "+t("Solde","Balance")+" "+remaining+" FCFA"
                            }else t("Demande transmise","Request sent")+" · "+reader.cancel(row,note)
                        }catch(e:CancellationException){throw e}
                        catch(_:Exception){feedback=t("Opération non confirmée. Vérifiez l’historique avec le responsable avant toute nouvelle saisie.",
                            "Operation unconfirmed. Check the history with your supervisor before trying again.")}
                        finally{posting=false;selected=null}
                        load(tab)
                    }
                }
            }){Text(if(!ready)t("Vérifier","Review")else if(credit)t("Confirmer les espèces reçues","Confirm cash received")else t("Envoyer la demande","Send request"))}},
            dismissButton={TextButton(onClick={selected=null},enabled=!posting){Text(t("Annuler","Cancel"))}}
        )
    }
}
