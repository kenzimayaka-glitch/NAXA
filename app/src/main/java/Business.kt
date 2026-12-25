package cm.naxa.collect

data class Operation(val title:String,val names:List<String>)
val catalogue=listOf(
Operation("Entretien",listOf("Code client","Date AAAA-MM-JJ","Issue de la visite","Canal autorisé","Prochain rendez-vous AAAA-MM-JJ")),
Operation("Promesse",listOf("Montant XAF","Échéance AAAA-MM-JJ","Rappel souhaité")),
Operation("Difficulté",listOf("Motif non sensible","Option proposée","Responsable de revue")),
Operation("Report",listOf("Nouvelle date AAAA-MM-JJ","Motif"))
)
const val serviceTitle="Suivi amiable"
const val notice="Aucun message envoyé. Une promesse ne vaut pas paiement."
typealias Line=List<String>
typealias Journal=List<Line>
fun natural(s:String):Long{
 require(s.matches(Regex("[0-9]{1,12}"))){"Entier positif ou nul requis"}
 return s.toLong()
}
fun positive(s:String)=natural(s).also{require(it>0){"Valeur supérieure à zéro requise"}}
fun date(s:String){require(dateOk(s)){"Date invalide · AAAA-MM-JJ"}}
fun caption(r:Line)=r[3]+" · "+r[5]

fun options(op:Int,i:Int):List<String> = when{op==0 && i==3->listOf("Aucun","Téléphone","SMS");op==1 && i==2->listOf("Oui","Non");else->emptyList()}
fun propose(all:Journal,id:String,op:Int,v:Line):Line{
 require(v.size==catalogue[op].names.size && v.none{it.isBlank()||it.length>100}){"Complétez les champs"}
 val h=all.filter{it[1]==id}
 require((op==0)==h.isEmpty()){"Dossier non disponible"}
 val root=h.firstOrNull()?:emptyList()
 require(h.none{it[0]==op.toString()&&it.drop(3)==v}){"Opération déjà enregistrée"}
 when(op){
 0->{require(v[3] in options(0,3) && v[0].none{it.isISOControl()}){"Code ou canal invalide"};date(v[1]);date(v[4]);require(v[4]>=v[1]){"Rendez-vous antérieur à la visite"}
 require(all.none{it[0]=="0" && it[3].trim().equals(v[0].trim(),true) && it[4]==v[1]}){"Entretien déjà saisi ce jour"}}
 1->{require(v[2] in options(1,2)){"Choisir une option de rappel"};positive(v[0]);date(v[1]);require(v[1]>=root[4]){"Échéance antérieure à la visite"}
 require(v[2]=="Non" || root[6]!="Aucun"){"Aucun canal autorisé"}
 require(h.none{it[0]=="1"}){"Promesse déjà enregistrée"}}
 2->require(h.none{it[0]=="2"}){"Revue déjà demandée localement"}
 3->{date(v[0]);require(v[0]>(h.lastOrNull{it[0]=="3"}?.get(3)?:root[7])){"Le report doit être postérieur au rendez-vous"}}
 }
 return listOf(op.toString(),id,java.time.OffsetDateTime.now().withNano(0).toString())+v
}
fun balanceText(h:Journal):String{
 val r=h.first()
 val last=h.last()
 val promise=h.lastOrNull{it[0]=="1"}
 val next=h.lastOrNull{it[0]=="3"}?.get(3)?:r[7]
 return "RDV $next"+(promise?.let{" · ${it[3]} XAF promis, non encaissés"}?:"")+(if(h.any{it[0]=="2"})" · Revue humaine requise" else "")
}

data class Attention(val flags:List<Boolean>,val note:String)
val views=listOf("Tous","RDV à traiter","Promesses","Revue humaine")
fun attention(h:Journal,now:java.time.LocalDateTime=java.time.LocalDateTime.now()):Attention{
 val r=h.first()
 val today=now.toLocalDate().toString()
 val next=h.lastOrNull{it[0]=="3"}?.get(3)?:r[7]
 val promise=h.firstOrNull{it[0]=="1"}
 val human=h.any{it[0]=="2"}
 return Attention(listOf(next<=today,promise!=null,human),when{
 human->"Revue prioritaire · "+h.first{it[0]=="2"}[5]
 promise!=null && promise[4]<=today->"Échéance atteinte · vérifier le règlement"
 next<=today->"Rendez-vous à traiter · canal déclaré "+r[6]
 else->"Prochain rendez-vous · "+next})
}


fun decisionSummary(h:Journal):String{
 val visit=h.first()
 val meeting=h.lastOrNull{it[0]=="3"}?.get(3) ?: visit[7]
 val promise=h.firstOrNull{it[0]=="1"}
 val channel=visit[6]
 return buildString {
  append("Client "+visit[3]+" · Visite du "+visit[4]+"\n")
  append("Prochain rendez-vous · "+meeting)
  if(promise!=null){
   append("\n"+promise[3]+" XAF promis pour le "+promise[4]+" · Aucun encaissement")
   append(if(promise[5]=="Oui" && channel!="Aucun")"\nRappel demandé par "+channel+" · non envoyé" else "\nAucun rappel autorisé")
  }
  h.firstOrNull{it[0]=="2"}?.let{append("\nRevue à transmettre à "+it[5])}
 }
}


// Only one editable reference on the last rejected event of a document.
// Identifiers, other fields, ledger order and all accepted rows are preserved.
internal fun correctionField(line:Line):Int?=when(line[0].toInt()){
 0->0
 else->null
}
internal fun correctedDraft(log:Journal,id:String,value:String,blocked:Set<String> = emptySet()):Journal{
 val position=log.indexOfLast{it[1]==id}
 require(position>=0){"Dossier absent"}
 val before=log[position]
 val index=requireNotNull(correctionField(before)){"Revue du dossier requise"}
 val text=value.trim()
 require(!text.equals(before[index+3].trim(),true)){"La valeur est inchangée"}
 val fields=before.drop(3).toMutableList().apply{set(index,text)}
 val other=log.toMutableList().apply{removeAt(position)}
 // Correcting an identifier cannot silently reinstate a contact channel.
 if(before[6]!="Aucun")require(customer(before[3]) !in blocked){"Contact retiré · revue nécessaire"}
 val after=checkedEvent(other,id,before[0].toInt(),fields,blocked)
 return log.toMutableList().apply{set(position,after)}
}
