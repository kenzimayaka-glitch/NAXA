package cm.naxa.finance

data class Operation(val title:String,val names:List<String>)
val catalogue=listOf(
Operation("Devis",listOf("Référence devis","Client","Montant HT XAF","Taxe XAF","Version du barème","Validité AAAA-MM-JJ")),
Operation("Facture",listOf("Référence facture","Date AAAA-MM-JJ","Échéance AAAA-MM-JJ")),
Operation("Avoir",listOf("Référence avoir","Montant XAF","Justification")),
Operation("Règlement",listOf("Référence externe","Montant XAF","Date AAAA-MM-JJ")),
Operation("Litige",listOf("Motif","Responsable"))
)
const val serviceTitle="Ventes et échéances"
const val notice="Simulation commerciale. Ni émission fiscale ni écriture comptable automatique."
typealias Line=List<String>
typealias Journal=List<Line>
fun natural(s:String):Long{
 require(s.matches(Regex("[0-9]{1,12}"))){"Entier positif ou nul requis"}
 return s.toLong()
}
fun positive(s:String)=natural(s).also{require(it>0){"Valeur supérieure à zéro requise"}}
fun date(s:String){require(dateOk(s)){"Date invalide · AAAA-MM-JJ"}}
fun caption(r:Line)=r[3]+" · "+r[4]

fun options(op:Int,i:Int):List<String> = emptyList()
fun propose(all:Journal,id:String,op:Int,v:Line):Line{
 require(v.size==catalogue[op].names.size && v.none{it.isBlank()||it.length>100}){"Complétez les champs"}
 val h=all.filter{it[1]==id}
 require((op==0)==h.isEmpty()){"Dossier non disponible"}
 val root=h.firstOrNull()?:emptyList()
 require(h.none{it[0]==op.toString()&&it.drop(3)==v}){"Opération déjà enregistrée"}
 val invoice=h.firstOrNull{it[0]=="1"}
 if(op<4){
  require(v[0].none{it.isISOControl()}){"Référence invalide"}
  require(all.none{it[0]!="4" && it[3].trim().equals(v[0].trim(),true)}){"Référence déjà utilisée"}
 }
 when(op){
 0->{positive(v[2]);natural(v[3]);date(v[5])}
 1->{require(invoice==null){"Facture déjà préparée"};date(v[1]);date(v[2])
 require(v[1]<=root[8] && v[2]>=v[1]){"Devis expiré à cette date ou échéance invalide"}}
 2,3->{require(invoice!=null){"Préparer la facture avant cette opération"}
 val due=root[5].toLong()+root[6].toLong()-h.filter{it[0] in listOf("2","3")}.sumOf{it[4].toLong()}
 require(positive(v[1])<=due){"Montant supérieur au solde simulé"}
 if(op==3){date(v[2]);require(v[2]>=invoice[4]){"Date antérieure à la facture"}}}
 4->require(invoice!=null && h.none{it[0]=="4"}){"Facture absente ou déjà contestée"}
 }
 return listOf(op.toString(),id,java.time.OffsetDateTime.now().withNano(0).toString())+v
}
fun balanceText(h:Journal):String{
 val r=h.first()
 val last=h.last()
 val invoice=h.firstOrNull{it[0]=="1"}
 val total=r[5].toLong()+r[6].toLong()
 val due=total-h.filter{it[0] in listOf("2","3")}.sumOf{it[4].toLong()}
 return if(invoice==null)"Devis · $total XAF TTC"+(if(r[8]<java.time.LocalDate.now().toString())" · Expiré" else "") else "Solde simulé · $due XAF"+(if(h.any{it[0]=="4"})" · Litige, relance suspendue" else if(due>0 && invoice[5]<java.time.LocalDate.now().toString())" · En retard" else "")
}

data class Attention(val flags:List<Boolean>,val note:String)
val views=listOf("Tous","En retard","En litige","Devis expirés")
fun attention(h:Journal,now:java.time.LocalDateTime=java.time.LocalDateTime.now()):Attention{
 val r=h.first()
 val today=now.toLocalDate().toString()
 val invoice=h.firstOrNull{it[0]=="1"}
 val due=r[5].toLong()+r[6].toLong()-h.filter{it[0] in listOf("2","3")}.sumOf{it[4].toLong()}
 val dispute=h.any{it[0]=="4"}
 val late=invoice!=null && due>0 && invoice[5]<today
 val expired=invoice==null && r[8]<today
 return Attention(listOf(late,dispute,expired),when{
 dispute->"Relance suspendue · litige"
 late->"Retard · "+java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.parse(invoice!![5]),java.time.LocalDate.parse(today))+" j"
 expired->"Devis à renouveler"
 invoice==null->"Validité · "+r[8]
 due==0L->"Solde simulé nul · vérifier les preuves"
 else->"Échéance · "+invoice[5]})
}


fun decisionSummary(h:Journal):String{
 val quote=h.first()
 val invoice=h.firstOrNull{it[0]=="1"}
 val total=quote[5].toLong()+quote[6].toLong()
 val paid=h.filter{it[0]=="3"}.sumOf{it[4].toLong()}
 val credit=h.filter{it[0]=="2"}.sumOf{it[4].toLong()}
 return buildString {
  append("HT "+quote[5]+" XAF · Taxe "+quote[6]+" XAF · Barème "+quote[7]+"\n")
  append(total.toString()+" XAF TTC")
  if(invoice!=null){
   append("\nFacture "+invoice[3]+" · échéance "+invoice[5])
   append("\nAvoirs "+credit+" XAF · Règlements déclarés "+paid+" XAF")
   append("\nReste simulé · "+(total-credit-paid)+" XAF")
   if(h.any{it[0]=="4"})append("\nLitige en cours · relance suspendue")
  }
  append("\nSimulation sans incidence comptable")
 }
}


// Only one editable reference on the last rejected event of a document.
// Identifiers, other fields, ledger order and all accepted rows are preserved.
internal fun correctionField(line:Line):Int?=when(line[0].toInt()){
 0,1,2,3->0
 else->null
}
internal fun correctedDraft(log:Journal,id:String,value:String):Journal{
 val position=log.indexOfLast{it[1]==id}
 require(position>=0){"Dossier absent"}
 val before=log[position]
 val index=requireNotNull(correctionField(before)){"Revue du dossier requise"}
 val text=value.trim()
 require(!text.equals(before[index+3].trim(),true)){"La valeur est inchangée"}
 val fields=before.drop(3).toMutableList().apply{set(index,text)}
 val other=log.toMutableList().apply{removeAt(position)}
 val after=propose(other,id,before[0].toInt(),fields)
 return log.toMutableList().apply{set(position,after)}
}
