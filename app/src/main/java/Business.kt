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

private fun identity(v:String)=v.trim().lowercase()
data class Delivery(val destination:String,val article:String,val unit:String,val amount:Long,val transfer:String,val at:String){
 fun matches(site:String,item:String)=identity(destination)==identity(site)&&identity(article)==identity(item)
}
data class Inventory(val history:Map<String,Journal>,val unassigned:List<Delivery>)

// Derive each receipt from one arrival. Never persist or transmit this
// presentation row as a second physical delivery.
fun inventory(rows:Journal):Inventory{
 val roots=rows.filter{it[0]=="0"}.associateBy{it[1]}
 val bySite=roots.values.groupBy{identity(it[3]) to identity(it[4])}
 val outgoing=rows.filter{it[0]=="2"}.associateBy{it[1] to it[5]}
 val seen=mutableSetOf<Pair<String,String>>()
 val pending=mutableListOf<Delivery>()
 val history=roots.mapValues{mutableListOf(it.value)}
 for(line in rows){
  if(line[0]!="0")history.getValue(line[1]).add(line)
  if(line[0]!="4")continue
  val ref=line[1] to line[3]
  if(!seen.add(ref))continue
  val sent=outgoing.getValue(ref)
  val source=roots.getValue(line[1])
  val target=bySite[identity(sent[4]) to identity(source[4])]?.singleOrNull()
  if(target!=null && identity(source[5])==identity(target[5])){
   history.getValue(target[1]).add(listOf("5",target[1],line[2],sent[3],"Transfert · "+line[3]))
  }else{
   pending.add(Delivery(sent[4],source[4],source[5],sent[3].toLong(),line[3],line[2]))
  }
 }
 return Inventory(history,pending)
}

fun options(op:Int,i:Int):List<String> = emptyList()
fun propose(all:Journal,id:String,op:Int,v:Line):Line{
 require(v.size==catalogue[op].names.size && v.none{it.isBlank()||it.length>100}){"Complétez les champs"}
 val h=all.filter{it[1]==id}
 require((op==0)==h.isEmpty()){"Dossier non disponible"}
 val root=h.firstOrNull()?:emptyList()
 require(h.none{it[0]==op.toString()&&it.drop(3)==v}){"Opération déjà enregistrée"}
 val projection=inventory(all)
 val balance=projection.history[id].orEmpty().sumOf{when(it[0]){ "0"->it[6].toLong(); "5"->it[3].toLong(); "1","2"-> -it[3].toLong();else->0L}}
 fun unused(ref:String)=all.none{when(it[0]){"0"->it[7];"1","3","5"->it[4];"2"->it[5];else->""}.trim().equals(ref.trim(),true)}
 when(op){
  0->{
   require(all.none{it[0]=="0" && identity(it[3])==identity(v[0])&&identity(it[4])==identity(v[1])}){"Stock existant · ajouter une réception"}
   val credits=projection.unassigned.filter{it.matches(v[0],v[1])}
   require(credits.all{identity(it.unit)==identity(v[2])}){"Unité différente des transferts reçus"}
   require(natural(v[3])>0 || credits.isNotEmpty()){"Quantité initiale requise"}
   natural(v[5]);require(unused(v[4])){"Bon déjà utilisé"}}
  1,2->{require(positive(v[0])<=balance){"Stock insuffisant"};require(unused(v[if(op==1)1 else 2])){"Bon déjà utilisé"}
   if(op==2)require(identity(v[1])!=identity(root[3])){"Choisir un autre site"}}
  3->{natural(v[0]);require(unused(v[1])){"Inventaire déjà saisi"}}
  5->{positive(v[0]);require(unused(v[1])){"Bon déjà utilisé"}}
  4->{
   val sent=h.singleOrNull{it[0]=="2" && it[5]==v[0]}
   require(sent!=null && h.none{it[0]=="4" && it[3]==v[0]}){"Transfert absent ou déjà reçu"}
   val destinations=all.filter{it[0]=="0"&&identity(it[3])==identity(sent[4])&&identity(it[4])==identity(root[4])}
   require(destinations.size<=1 && destinations.all{identity(it[5])==identity(root[5])}
     && projection.unassigned.none{it.matches(sent[4],root[4])&&identity(it.unit)!=identity(root[5])}){"Vérifiez l’unité ou les stocks en double du destinataire"}
  }
 }

 return listOf(op.toString(),id,java.time.OffsetDateTime.now().withNano(0).toString())+v
}
// A subsequent issue or receipt must not erase an unexplained variance.
internal fun lastVariance(h:Journal):Long?{
 var expected=h.first()[6].toLong()
 var difference:Long?=null
 for(event in h.drop(1)){
  when(event[0]){
   "5" -> expected+=event[3].toLong()
   "1","2" -> expected-=event[3].toLong()
   "3" -> difference=event[3].toLong()-expected
  }
 }
 return difference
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
 val diff=lastVariance(h)?:0L
 return Attention(listOf(qty<=threshold,moving.isNotEmpty(),diff!=0L),when{
 diff!=0L->"Contrôler l’écart de $diff ${r[5]}"
 moving.isNotEmpty()->"Réceptions attendues · "+moving.joinToString{it[5]}
 qty<=threshold->"Pour repasser au-dessus du seuil · ${threshold-qty+1} ${r[5]}"
 else->"Marge au-dessus du seuil · ${qty-threshold} ${r[5]}"})
}


fun decisionSummary(h:Journal):String{
 val stock=h.first()
 val unit=stock[5]
 val received=stock[6].toLong()+h.filter{it[0]=="5"}.sumOf{it[3].toLong()}
 val used=h.filter{it[0]=="1"}.sumOf{it[3].toLong()}
 val arrivals=h.filter{it[0]=="4"}.map{it[3]}.toSet()
 val transfers=h.filter{it[0]=="2"}
 val moving=transfers.filter{it[5] !in arrivals}.sumOf{it[3].toLong()}
 val sent=transfers.sumOf{it[3].toLong()}
 return buildString {
  append(stock[3]+" · "+stock[4]+"\n")
  append("Entrées "+received+" "+unit+" · Consommation "+used+" "+unit)
  append("\n"+moving+" "+unit+" en transit · "+(sent-moving)+" "+unit+" livrés")
  append("\nDisponible · "+(received-used-sent)+" "+unit)
  val last=h.last()
  if(last[0]=="2")append("\nVers "+last[4]+" · "+last[5])
  lastVariance(h)?.let{append("\nÉcart observé · "+it+" "+unit)}
 }
}


// Only one editable reference on the last rejected event of a document.
// Identifiers, other fields, ledger order and all accepted rows are preserved.
internal fun correctionField(line:Line):Int?=when(line[0].toInt()){
 0->4;1,3,5->1;2->2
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
