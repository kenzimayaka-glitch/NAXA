package cm.naxa.btp

data class Operation(val title:String,val names:List<String>)
val catalogue=listOf(
Operation("Entrée",listOf("Site","Article","Unité","Quantité","Bon de réception","Seuil de réapprovisionnement")),
Operation("Sortie",listOf("Quantité","Bon de sortie","Tâche ou zone")),
Operation("Transfert",listOf("Quantité","Site destinataire","Bon de transfert")),
Operation("Comptage",listOf("Quantité comptée","Référence inventaire")),
Operation("Arrivée",listOf("Bon de transfert","Preuve de réception")),
Operation("Réception",listOf("Quantité","Bon de réception"))
)
const val serviceTitle="Stock chantier"
const val notice="Un dossier par site et par article. Le comptage signale un écart sans modifier le stock."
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
 val balance=h.sumOf{when(it[0]){ "0"->it[6].toLong(); "5"->it[3].toLong(); "1","2"-> -it[3].toLong();else->0L}}
 fun unused(ref:String)=all.none{when(it[0]){"0"->it[7];"1","3","5"->it[4];"2"->it[5];else->""}.equals(ref,true)}
 when(op){
  0->{require(all.none{it[0]=="0" && it[3].equals(v[0],true)&&it[4].equals(v[1],true)&&!it[5].equals(v[2],true)}){"Unité différente pour cet article"}
   positive(v[3]);natural(v[5]);require(unused(v[4])){"Bon déjà utilisé"}}
  1,2->{require(positive(v[0])<=balance){"Stock insuffisant"};require(unused(v[if(op==1)1 else 2])){"Bon déjà utilisé"}
   if(op==2)require(!v[1].equals(root[3],true)){"Choisir un autre site"}}
  3->{natural(v[0]);require(unused(v[1])){"Inventaire déjà saisi"}}
  5->{positive(v[0]);require(unused(v[1])){"Bon déjà utilisé"}}
  4->require(h.any{it[0]=="2" && it[5]==v[0]} && h.none{it[0]=="4" && it[3]==v[0]}){"Transfert absent ou déjà reçu"}
 }

 return listOf(op.toString(),id,java.time.OffsetDateTime.now().withNano(0).toString())+v
}
fun balanceText(h:Journal):String{
 val r=h.first()
 val last=h.last()
 val qty=h.sumOf{when(it[0]){"0"->it[6].toLong();"5"->it[3].toLong();"1","2"-> -it[3].toLong();else->0L}}
 val transit=h.filter{it[0]=="2"}.count{t->h.none{it[0]=="4" && it[3]==t[5]}}
 return "$qty ${r[5]} · $transit en transit"+(if(qty<=r[8].toLong())" · Seuil atteint" else "")+(if(last[0]=="3")" · Écart ${last[3].toLong()-qty}" else "")
}

data class Attention(val flags:List<Boolean>,val note:String)
val views=listOf("Tous","Seuil atteint","En transit","Écart à vérifier")
fun attention(h:Journal,now:java.time.LocalDateTime=java.time.LocalDateTime.now()):Attention{
 val r=h.first()
 val today=now.toLocalDate().toString()
 val qty=h.sumOf{when(it[0]){"0"->it[6].toLong();"5"->it[3].toLong();"1","2"-> -it[3].toLong();else->0L}}
 val threshold=r[8].toLong()
 val moving=h.filter{it[0]=="2"}.filter{t->h.none{it[0]=="4" && it[3]==t[5]}}
 val diff=if(h.last()[0]=="3")h.last()[3].toLong()-qty else 0L
 return Attention(listOf(qty<=threshold,moving.isNotEmpty(),diff!=0L),when{
 diff!=0L->"Contrôler l’écart de $diff ${r[5]}"
 moving.isNotEmpty()->"Réceptions attendues · "+moving.joinToString{it[5]}
 qty<=threshold->"Pour repasser au-dessus du seuil · ${threshold-qty+1} ${r[5]}"
 else->"Marge au-dessus du seuil · ${qty-threshold} ${r[5]}"})
}
