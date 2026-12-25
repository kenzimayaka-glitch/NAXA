package cm.naxa.grillad

import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.FilterQuality
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.semantics.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

private fun commercialToday()=LocalDate.now(ZoneId.of("Africa/Douala"))
private fun commercialMoney(s:String)=s.toLongOrNull()?.takeIf{it in 0L..1000000000L}
private fun commercialAmount(j:JSONObject,k:String)=if(j.isNull(k))"—" else j.optString(k)+" F"
private fun commercialTeam(data:JSONObject)=rows(data.optJSONObject("pilotage")?.optJSONArray("team")).filter{it.optString("role") in listOf("seller","manager")&&it.optString("id").isNotBlank()}.distinctBy{it.optString("id")}
private fun commercialEmployeeLabel(e:JSONObject)=e.optString("name").ifBlank{e.optString("role")+" · "+e.optString("id").take(8)}
@Composable private fun CommercialNumber(value:String,set:(String)->Unit,label:String,enabled:Boolean=true){
 OutlinedTextField(value,set,label={Text(label)},singleLine=true,modifier=Modifier.fillMaxWidth(),enabled=enabled,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
}
@Composable private fun CommercialError(message:String){if(message.isNotBlank())GrilladStatusBanner(message,warning=true)}

internal fun offerReference(v:JSONObject)="GRILLAD:OFFRE:1:"+v.optString("offer")+":"+v.optInt("revision")

internal fun offerQrPixels(reference:String):IntArray{
 val bits=QRCodeWriter().encode(reference,BarcodeFormat.QR_CODE,512,512)
 return IntArray(bits.width*bits.height){i->if(bits[i%bits.width,i/bits.width])android.graphics.Color.BLACK else android.graphics.Color.WHITE}
}

@Composable private fun OfferQr(v:JSONObject){
 val reference=offerReference(v)
 var show by remember(reference){mutableStateOf(false)}
 TextButton({show=!show}){Text(if(show)"Masquer le QR" else "Afficher le QR de l’offre")}
 if(!show)return
 val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null,reference){
  value=withContext(Dispatchers.Default){
   val pixels=offerQrPixels(reference)
   android.graphics.Bitmap.createBitmap(pixels,512,512,android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()
  }
 }
 bitmap?.let{Image(it,"QR de l’offre "+v.optString("label"),modifier=Modifier.size(232.dp),filterQuality=FilterQuality.None)}
 Text("Ce code identifie la version de l’offre. Il ne valide aucun paiement.")
}

@Composable internal fun GrilladOffersPanel(items:List<JSONObject>,owner:Boolean,enabled:Boolean,canSell:Boolean,confirmedEvent:String?,request:suspend(JSONObject)->JSONObject,submit:(String,JSONObject)->Unit){
 var expanded by remember{mutableStateOf(false)}
 GrilladActionPanel("Formules, gratuités et remises",expanded,{expanded=!expanded},enabled=enabled){
  val scope=rememberCoroutineScope();val latest by rememberUpdatedState(request)
  var busy by remember{mutableStateOf(false)};var error by remember{mutableStateOf("")};var offers by remember{mutableStateOf<List<JSONObject>>(emptyList())}
  var loaded by remember{mutableStateOf(false)}
  var chosen by remember{mutableStateOf<String?>(null)};var edit by remember{mutableStateOf(false)}
  var offerId by remember{mutableStateOf(UUID.randomUUID().toString())};var revision by remember{mutableIntStateOf(0)}
  var name by remember{mutableStateOf("")};var kind by remember{mutableStateOf("formula")}
  var selected by remember{mutableStateOf<Map<String,Pair<String,String>>>(emptyMap())}
  var received by remember{mutableStateOf("")};var method by remember{mutableStateOf("cash")}
  var pendingId by remember{mutableStateOf<String?>(null)}
  fun call(body:JSONObject){busy=true;error="";scope.launch{try{offers=rows(latest(body).optJSONArray("offers"));loaded=true;edit=false}catch(e:CancellationException){throw e}catch(_:Exception){error="Opération non confirmée. Actualisez les offres."}finally{busy=false}}}
  fun open(v:JSONObject?){offerId=v?.optString("offer")?:UUID.randomUUID().toString();revision=v?.optInt("revision")?:0;name=v?.optString("label").orEmpty();kind=v?.optString("kind")?:"formula";selected=rows(v?.optJSONArray("lines")).associate{it.optString("item") to (it.optString("qty") to it.optString("net_price"))};edit=true}
  LaunchedEffect(confirmedEvent){if(confirmedEvent!=null&&confirmedEvent==pendingId){pendingId=null;received="";chosen=null}}
  OutlinedButton({call(obj("action" to "offers"))},enabled=enabled&&!busy&&pendingId==null){Text("Actualiser les offres")}
  CommercialError(error)
  if(loaded){
   var lookup by remember{mutableStateOf("")}
   if(canSell)OutlinedTextField(lookup,{lookup=it.take(128).trim()},label={Text("Coller le code QR de l’offre")},singleLine=true,enabled=enabled&&!busy&&pendingId==null)
   val visible=if(!canSell||lookup.isBlank())offers else offers.filter{it.optBoolean("active")&&offerReference(it)==lookup}
   if(canSell&&lookup.isNotBlank()&&visible.isEmpty())CommercialError("Offre inconnue, désactivée ou modifiée. Actualisez les offres.")
   if(owner)TextButton({open(null)},enabled=enabled&&!busy){Text("Créer une offre")}
   visible.forEach{v->
    val id=v.optString("offer");val active=v.optBoolean("active")
    key(id,v.optInt("revision")){
     GrilladRecord{
      Text(v.optString("label")+" · "+when(v.optString("kind")){"gift"->"Gratuité";"discount"->"Remise";else->"Formule"},style=MaterialTheme.typography.titleMedium)
      Text("Catalogue : "+commercialAmount(v,"gross_total")+" · Net : "+commercialAmount(v,"net_total"))
      rows(v.optJSONArray("lines")).forEach{l->Text((items.firstOrNull{it.optString("id")==l.optString("item")}?.optString("name")?:l.optString("item").take(8))+" × "+l.optString("qty")+" · "+commercialAmount(l,"net_price")+"/unité")}
      if(!active)Text("Désactivée") else if(owner&&v.optInt("revision")>0)OfferQr(v)
      if(owner){
       TextButton({open(v)},enabled=enabled&&!busy){Text("Modifier")}
       if(active)TextButton({call(obj("action" to "offers","offer" to id,"revision" to v.optInt("revision"),"rule" to obj("label" to v.optString("label"),"kind" to v.optString("kind"),"active" to false,"lines" to v.optJSONArray("lines"))))},enabled=enabled&&!busy){Text("Désactiver")}
      }
      if(active&&canSell)TextButton({chosen=offerReference(v);received=""},enabled=enabled&&!busy&&pendingId==null){Text("Encaisser cette offre")}
      if(active&&chosen==offerReference(v)&&canSell){
       CommercialNumber(received,{received=it},"Net reçu (FCFA)",enabled&&pendingId==null)
       GrilladTenderChoice(method,enabled&&pendingId==null){method=it}
       Button({val event=pendingId?:UUID.randomUUID().toString();pendingId=event;submit(event,obj("offer" to id,"revision" to v.optInt("revision"),"received" to received.toLong(),"method" to method))},enabled=enabled&&!busy&&received.toLongOrNull()==v.optLong("net_total")&&v.optLong("net_total")>0,modifier=Modifier.testTag("grillad.offer.sell")){Text(if(pendingId==null)"Confirmer la vente" else "Réessayer la même vente")}
      }
     }
    }
   }
   if(owner&&edit){
    GrilladRecord{
     OutlinedTextField(name,{name=it},label={Text("Nom commercial")},modifier=Modifier.fillMaxWidth())
     Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf("formula" to "Formule","gift" to "Gratuité","discount" to "Remise").forEach{(k,l)->FilterChip(kind==k,{kind=k},label={Text(l)})}}
     Text("Sélectionnez les articles et leur prix net unitaire. Zéro = offert dans une vente payante.")
     items.forEach{x->val id=x.optString("id");val line=selected[id];key(id){
      Row(Modifier.fillMaxWidth().heightIn(min=48.dp).toggleable(value=line!=null, enabled=enabled&&!busy, role=Role.Checkbox){checked->selected=if(checked)selected+(id to ("1" to x.optString("price"))) else selected-id}){Checkbox(line!=null,null,enabled=enabled&&!busy);Text(x.optString("name")+" · "+x.optString("price")+" F",modifier=Modifier.padding(top=12.dp))}
      if(line!=null){CommercialNumber(line.first,{selected=selected+(id to (it to line.second))},"Quantité");CommercialNumber(line.second,{selected=selected+(id to (line.first to it))},"Prix net unitaire (FCFA)")}
     }}
     val valid=selected.size in 1..20&&selected.all{(id,l)->l.first.toIntOrNull()?.let{it in 1..1000}==true&&commercialMoney(l.second)?.let{it<=(items.firstOrNull{v->v.optString("id")==id}?.optLong("price")?:-1L)}==true}
     val net=if(valid)selected.values.sumOf{it.first.toLong()*it.second.toLong()} else 0L
     val gross=if(valid)selected.entries.sumOf{(id,l)->l.first.toLong()*(items.first{it.optString("id")==id}.optLong("price"))} else 0L
     Text("Total catalogue : "+gross+" F · Total net : "+net+" F")
     Button({val lines=JSONArray(selected.map{(id,l)->obj("item" to id,"qty" to l.first.toLong(),"catalog_price" to items.first{it.optString("id")==id}.optLong("price"),"net_price" to l.second.toLong())});call(obj("action" to "offers","offer" to offerId,"revision" to revision,"rule" to obj("label" to name.trim(),"kind" to kind,"active" to true,"lines" to lines)))},enabled=enabled&&!busy&&valid&&net in 1L..1000000000L&&name.trim().length in 1..120&&when(kind){"formula"->selected.size>=2;"gift"->selected.values.any{it.second.toLongOrNull()==0L};else->net<gross&&selected.values.none{it.second.toLongOrNull()==0L}},modifier=Modifier.fillMaxWidth()){Text("Enregistrer l’offre")}
     TextButton({edit=false}){Text("Annuler")}
    }
   }
  }
 }
}

@Composable internal fun GrilladRosterPanel(role:String,user:String,data:JSONObject,enabled:Boolean,request:suspend(JSONObject)->JSONObject){
 var expanded by remember{mutableStateOf(false)}
 GrilladActionPanel("Planning de présence",expanded,{expanded=!expanded},enabled=enabled){
  val staff=if(role=="owner"||role=="manager")commercialTeam(data) else listOf(obj("id" to user,"name" to "Mon planning"))
  if(staff.isEmpty()){Text("Aucun collaborateur autorisé.");return@GrilladActionPanel}
  var employee by remember{mutableStateOf(staff.first().optString("id"))}
  var month by remember{mutableStateOf(YearMonth.from(commercialToday()))}
  Row(Modifier.horizontalScroll(rememberScrollState())){staff.forEach{e->FilterChip(employee==e.optString("id"),{employee=e.optString("id")},label={Text(commercialEmployeeLabel(e))})}}
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){TextButton({month=month.minusMonths(1)}){Text("‹",Modifier.clearAndSetSemantics{contentDescription="Mois précédent"})};Text(month.toString());TextButton({month=month.plusMonths(1)}){Text("›",Modifier.clearAndSetSemantics{contentDescription="Mois suivant"})}}
  key(employee,month){
   val scope=rememberCoroutineScope();val latest by rememberUpdatedState(request)
   var busy by remember{mutableStateOf(false)};var err by remember{mutableStateOf("")};var report by remember{mutableStateOf<JSONObject?>(null)}
   var states by remember{mutableStateOf<Map<String,String>>(emptyMap())};var times by remember{mutableStateOf<Map<String,Pair<Int,Int>>>(emptyMap())}
   var start by remember{mutableStateOf("10:00")};var end by remember{mutableStateOf("22:00")}
   fun minute(x:String):Int?=runCatching{java.time.LocalTime.parse(x).let{it.hour*60+it.minute}}.getOrNull()
   fun receive(v:JSONObject){report=v;val entries=rows(v.optJSONArray("days"));states=entries.associate{it.optString("day") to it.optString("state")};times=entries.filter{it.optString("state")=="work"}.associate{it.optString("day") to (it.optInt("start_minute") to it.optInt("end_minute"))}}
   fun invoke(body:JSONObject){busy=true;err="";scope.launch{try{receive(latest(body))}catch(e:CancellationException){throw e}catch(_:Exception){report=null;err="Planning non confirmé. Actualisez."}finally{busy=false}}}
   fun base()=obj("action" to "roster","employee" to employee,"month" to month.atDay(1).toString())
   Button({invoke(base())},enabled=enabled&&!busy){Text("Charger le planning")}
   CommercialError(err)
   report?.let{v->
    if(v.optBoolean("goal_synchronized"))Text("Objectif mensuel synchronisé pour les jours à venir.")
    if(role=="owner"){
     OutlinedTextField(start,{start=it},label={Text("Début HH:mm")},singleLine=true);OutlinedTextField(end,{end=it},label={Text("Fin HH:mm (lendemain si nécessaire)")},singleLine=true)
    }
    val observed=rows(v.optJSONArray("days")).associateBy{it.optString("day")}
    for(i in 1..month.lengthOfMonth()){
     val d=month.atDay(i);val id=d.toString();val st=states[id]?:if(d<commercialToday())"unplanned" else "rest"
     val canEdit=role=="owner"&&d>=commercialToday()&&enabled&&!busy
     key(id){Text(id+" · "+when(observed[id]?.optString("observed")){"worked"->"Présence confirmée";"pending"->"À venir";"incomplete"->"Pointage incomplet";"absence_to_review"->"Absence à vérifier";"excused"->"Absence autorisée";"rest"->"Repos";else->"Non planifié"})
      if(canEdit){
       Row(Modifier.horizontalScroll(rememberScrollState())){listOf("work" to "Travail","rest" to "Repos","excused" to "Absence autorisée").forEach{(k,label)->FilterChip(st==k,{
        val a=minute(start);val b=minute(end);if(k!="work"||(a!=null&&b!=null&&a!=b)){states=states+(id to k);times=if(k=="work"&&a!=null&&b!=null)times+(id to (a to (if(b<a)b+1440 else b))) else times-id}
       },label={Text(label)})}}
      }
      if(st=="work")times[id]?.let{(a,b)->Text(String.format(java.util.Locale.ROOT,"%02d:%02d – %02d:%02d%s",a/60,a%60,(b%1440)/60,b%60,if(b>=1440)" +1j" else ""))}
     }
    }
    if(role=="owner")Button({
     val days=JSONArray((1..month.lengthOfMonth()).map{i->val d=month.atDay(i);val id=d.toString();val st=states[id]?:if(d<commercialToday())"unplanned" else "rest";val t=if(st=="work")times[id] else null;obj("day" to id,"state" to st,"start_minute" to t?.first,"end_minute" to t?.second)})
     invoke(base().put("revision",v.optInt("revision")).put("days",days))
    },enabled=enabled&&!busy&&month.atEndOfMonth()>=commercialToday()&&states.any{it.value=="work"||it.value=="excused"},modifier=Modifier.fillMaxWidth()){Text("Enregistrer et synchroniser")}
   }
  }
 }
}

@Composable internal fun GrilladEnvelopesPanel(enabled:Boolean,request:suspend(JSONObject)->JSONObject){
 val scope=rememberCoroutineScope();val latest by rememberUpdatedState(request)
 var available by remember{mutableStateOf("")};var personnel by remember{mutableStateOf("")};var busy by remember{mutableStateOf(false)};var result by remember{mutableStateOf<JSONObject?>(null)};var error by remember{mutableStateOf("")}
 GrilladRecord{
  Text("Enveloppes financières",style=MaterialTheme.typography.titleMedium)
  Text("Saisissez les fonds réellement disponibles et la provision personnel à réserver. Aucun transfert d'argent.")
  CommercialNumber(available,{available=it;result=null},"Fonds disponibles vérifiés (FCFA)",enabled&&!busy)
  CommercialNumber(personnel,{personnel=it;result=null},"Provision personnel (FCFA)",enabled&&!busy)
  Button({busy=true;error="";scope.launch{try{result=latest(obj("action" to "envelopes","available" to available.toLong(),"personnel" to personnel.toLong()))}catch(e:CancellationException){throw e}catch(_:Exception){error="Projection indisponible."}finally{busy=false}}},enabled=enabled&&!busy&&commercialMoney(available)!=null&&commercialMoney(personnel)!=null){Text("Calculer les enveloppes")}
  CommercialError(error)
  result?.let{v->if(!v.optBoolean("configured"))Text("Configurez d’abord une politique financière effective.")else{
   GrilladAdaptiveMetrics(listOf("capital" to "Capital d’exploitation","bills" to "Factures","personnel" to "Personnel","owner_draw" to "Promoteur","reinvestment" to "Réinvestissement","reserve" to "Réserve","tax" to "Fiscalité","retained" to "Solde conservé").map{(k,l)->l to commercialAmount(v,k)})
   Text("Besoins non couverts : capital "+commercialAmount(v,"unfunded_capital")+" · factures "+commercialAmount(v,"unfunded_bills")+" · personnel "+commercialAmount(v,"unfunded_personnel"))
  }}
 }
}

@Composable internal fun GrilladPayrollPanel(role:String,user:String,data:JSONObject,enabled:Boolean,request:suspend(JSONObject)->JSONObject){
 key(role,user){
  PayrollForMember(role,user,data,enabled,request)
 }
}

@Composable private fun PayrollForMember(role:String,user:String,data:JSONObject,enabled:Boolean,request:suspend(JSONObject)->JSONObject){
 var expanded by remember{mutableStateOf(false)}
 GrilladActionPanel("Fixe et primes d’objectifs",expanded,{expanded=!expanded},enabled=enabled){
  val owner=role=="owner";val staff=if(owner)commercialTeam(data)else listOf(obj("id" to user,"name" to "Mes rémunérations"))
  if(staff.isEmpty()){Text("Aucun collaborateur autorisé.");return@GrilladActionPanel}
  val scope=rememberCoroutineScope();val latest by rememberUpdatedState(request)
  var busy by remember{mutableStateOf(false)};var error by remember{mutableStateOf("")}
  var employee by remember{mutableStateOf(staff.first().optString("id"))};var kind by remember{mutableStateOf("fixed")}
  var from by remember{mutableStateOf(commercialToday().minusDays(1).toString())};var to by remember{mutableStateOf(from)}
  var result by remember{mutableStateOf<JSONObject?>(null)};var event by remember{mutableStateOf<String?>(null)}
  var month by remember{mutableStateOf(YearMonth.from(commercialToday()).atDay(1).toString())}
  var pool by remember{mutableStateOf("")};var team by remember{mutableStateOf<Set<String>>(emptySet())};var rev by remember{mutableStateOf<Int?>(null)}
  fun execute(body:JSONObject,receive:(JSONObject)->Unit){busy=true;error="";scope.launch{try{receive(latest(body))}catch(e:CancellationException){throw e}catch(_:Exception){error="Opération non confirmée. Actualisez avant de réessayer."}finally{busy=false}}}
  fun payrollBody()=obj("action" to "payroll_award","employee" to employee,"kind" to kind,"from" to from,"to" to to)
  fun clear(){result=null;event=null}
  if(owner){
   GrilladRecord{
    Text("Prime collective du point",style=MaterialTheme.typography.titleMedium)
    OutlinedTextField(month,{month=it;rev=null;team=emptySet();pool=""},label={Text("Mois AAAA-MM-01")},enabled=!busy)
    val validMonth=validBonusMonth(month)
    val staffIds=staff.map{it.getString("id")}.toSet()
    if(!validMonth)Text("Indiquez le premier jour du mois au format AAAA-MM-01.")
    Button({
     val requested=month
     rev=null;team=emptySet();pool=""
     execute(obj("action" to "team_bonus","month" to requested)){v->
      val rule=readBonus(v,requested)
      check(month==requested)
      pool=rule.amount?.toString().orEmpty();team=rule.employees;rev=rule.revision
     }
    },enabled=enabled&&!busy&&validMonth){Text("Charger la règle")}
    rev?.let{r->
     CommercialNumber(pool,{pool=it},"Prime globale (FCFA)",enabled&&!busy)
     staff.forEach{e->val id=e.optString("id");Row(Modifier.fillMaxWidth().heightIn(min=48.dp).toggleable(value=id in team, enabled=enabled&&!busy, role=Role.Checkbox){checked->team=if(checked)team+id else team-id}){Checkbox(id in team,null,enabled=enabled&&!busy);Text(commercialEmployeeLabel(e),Modifier.padding(top=12.dp))}}
     Text("Répartition égale entre les collaborateurs désignés. Solde d’arrondi réparti de façon déterministe.")
     val removed=team-staffIds
     if(removed.isNotEmpty()){
      Text("Des bénéficiaires ne figurent plus dans l’équipe du point. Vérifiez la liste avant de continuer.")
      TextButton({team=team-removed},enabled=enabled&&!busy){Text("Retirer les bénéficiaires absents")}
     }
     val current=validMonth&&month>=YearMonth.from(commercialToday()).atDay(1).toString()
     if(!current)Text("Mois passé. Consultation uniquement.")
     val amount=commercialMoney(pool)
     val validTeam=team.size in 1..100&&removed.isEmpty()
     Button({
      val requested=month;val submitted=team.toSet();val total=requireNotNull(amount)
      rev=null;clear()
      execute(obj("action" to "team_bonus","month" to requested,"revision" to r,"pool" to total,"employees" to JSONArray(submitted.sorted()))){v->
       val confirmed=readBonus(v,requested)
       check(month==requested&&confirmed==BonusRule(r+1,total,submitted))
       rev=confirmed.revision
      }
     },enabled=enabled&&!busy&&current&&r<Int.MAX_VALUE&&amount!=null&&validTeam){Text("Enregistrer la prime collective")}
    }
   }
  }
  GrilladRecord{
   Row(Modifier.horizontalScroll(rememberScrollState())){staff.forEach{e->FilterChip(employee==e.optString("id"),{employee=e.optString("id");clear()},label={Text(commercialEmployeeLabel(e))},enabled=!busy)}}
   Row(Modifier.horizontalScroll(rememberScrollState())){listOf("fixed" to "Fixe","individual_bonus" to "Prime individuelle","collective_bonus" to "Prime collective").forEach{(k,l)->FilterChip(kind==k,{kind=k;clear()},label={Text(l)},enabled=!busy)}}
   OutlinedTextField(from,{from=it;clear()},label={Text("Début de période AAAA-MM-JJ")},enabled=!busy);OutlinedTextField(to,{to=it;clear()},label={Text("Fin de période AAAA-MM-JJ")},enabled=!busy)
   Text("Fixe : jour, semaine lundi–dimanche ou mois selon le contrat. Primes : mois complet. Les absences non régularisées restent à vérifier.")
   Button({clear();execute(payrollBody()){result=it}},enabled=enabled&&!busy){Text("Calculer le montant dû")}
   result?.let{v->
    val state=v.optString("state");Text(when(state){"ready"->"Prêt pour approbation";"approved"->"Montant dû approuvé";"period_open"->"Période non clôturée";"rule_missing"->"Règle manquante";"goal_missing"->"Objectif absent";"services_unconfirmed"->"Services non confirmés";"not_eligible"->"Non éligible";else->"Vérification requise"})
    GrilladOperationAmount("Montant dû",commercialAmount(v,"amount"))
    Text("Aucun paiement automatique ni débit de caisse.")
    val expected=grilladAwardAmount(v.opt("amount"))
    if(owner&&state=="ready"&&expected!=null)Button({
     val id=event?:UUID.randomUUID().toString().also{event=it}
     execute(payrollBody().put("event",id).put("expected",expected)){response->
      check(matchesGrilladAward(id,expected,response.opt("event"),response.opt("amount"),response.opt("state")))
      result=response
     }
    },enabled=enabled&&!busy){Text("Approuver le montant dû")}
   }
   CommercialError(error)
  }
 }
}

internal data class BonusRule(val revision:Int,val amount:Long?,val employees:Set<String>)

internal fun validBonusMonth(value:String):Boolean=runCatching{
 val d=LocalDate.parse(value)
 d.toString()==value&&d.dayOfMonth==1&&value>="2020-01-01"&&value<="2100-01-01"
}.getOrDefault(false)

internal fun checkedBonus(requested:String,month:String,revision:Any?,amount:Any?,members:List<String>?):BonusRule {
 require(validBonusMonth(requested)&&month==requested)
 require(revision is Int&&revision>=0)
 if(revision==0){
  require(amount==null&&members==null)
  return BonusRule(0,null,emptySet())
 }
 require(amount is Long||amount is Int)
 val total=(amount as Number).toLong()
 require(total in 0L..1000000000L&&members!=null&&members.size in 1..100)
 require(members.toSet().size==members.size&&members.all{UUID.fromString(it).toString()==it})
 return BonusRule(revision,total,members.toSet())
}

private fun readBonus(reply:JSONObject,requested:String):BonusRule {
 require(reply.getString("allocation")=="equal_split_uuid_order_remainder")
 val amount=reply.get("pool").takeUnless{it===JSONObject.NULL}
 val members=reply.get("employees").takeUnless{it===JSONObject.NULL}?.let{value->
  require(value is JSONArray)
  (0 until value.length()).map{value.get(it) as String}
 }
 return checkedBonus(requested,reply.getString("month"),reply.get("revision"),amount,members)
}

internal fun grilladAwardAmount(value:Any?):Long?=when(value){
 is Int -> value.toLong()
 is Long -> value
 else -> null
}?.takeIf{it>=0}

internal fun matchesGrilladAward(id:String,amount:Long,event:Any?,reported:Any?,state:Any?):Boolean=
 state=="approved"&&id==event&&amount==grilladAwardAmount(reported)
