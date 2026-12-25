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
 if(op<4)require(all.none{it[3].equals(v[0],true)}){"Référence déjà utilisée"}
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
