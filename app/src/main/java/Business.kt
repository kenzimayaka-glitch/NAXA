package cm.naxa.logistics

data class Operation(val title:String,val names:List<String>)
val catalogue=listOf(
Operation("Départ",listOf("Origine","Destination","Date AAAA-MM-JJ","Heure HH:mm","Véhicule","Places","Tarif XAF")),
Operation("Places",listOf("Sièges","Référence groupe","Nombre de voyageurs")),
Operation("Libérer",listOf("Référence groupe","Motif")),
Operation("Annuler",listOf("Motif du retrait"))
)
const val serviceTitle="Départs routiers"
const val notice="Les choix locaux restent provisoires. En ligne, blocage temporaire jusqu’à 10 min après accord serveur. Aucune émission de billet."
typealias Line=List<String>
typealias Journal=List<Line>
fun natural(s:String):Long{
 require(s.matches(Regex("[0-9]{1,12}"))){"Entier positif ou nul requis"}
 return s.toLong()
}
fun positive(s:String)=natural(s).also{require(it>0){"Valeur supérieure à zéro requise"}}
fun date(s:String){require(dateOk(s)){"Date invalide · AAAA-MM-JJ"}}
fun caption(r:Line)=r[3]+" → "+r[4]
fun activeGroups(h:Journal)=h.filter{it[0]=="1" && h.none{a->a[0]=="2"&&a[3]==it[4]}}
fun occupied(h:Journal)=activeGroups(h).flatMap{it[3].split(",").map{n->n.toLong().toString()}}.toSet()
fun options(op:Int,i:Int):List<String> = emptyList()
fun propose(all:Journal,id:String,op:Int,v:Line):Line{
 require(v.size==catalogue[op].names.size && v.none{it.isBlank()||it.length>100}){"Complétez les champs"}
 val h=all.filter{it[1]==id}
 require((op==0)==h.isEmpty()){"Dossier non disponible"}
 val root=h.firstOrNull()?:emptyList()
 require(h.none{it[0]==op.toString()&&it.drop(3)==v}){"Opération déjà enregistrée"}
 when(op){
 0->{date(v[2]);require(!v[0].trim().equals(v[1].trim(),true)){"Choisir deux villes distinctes"}
 require(v[4].none{it.isISOControl()}){"Véhicule invalide"}
 val time=runCatching{java.time.LocalDateTime.parse(v[2]+"T"+v[3])}.getOrNull()
 require(v[3].length==5 && time!=null && time.isAfter(java.time.LocalDateTime.now(java.time.ZoneId.of("Africa/Douala")))){"Départ futur requis"}
 require(positive(v[5])<=80){"Maximum 80 places"};positive(v[6])
 require(all.none{it[0]=="0"&&it[7].trim().equals(v[4].trim(),true)&&it[5]==v[2]&&it[6]==v[3]&&all.none{a->a[1]==it[1]&&a[0]=="3"}}){"Véhicule déjà prévu à cette heure"}}
 1->{require(java.time.LocalDateTime.parse(root[5]+"T"+root[6]).isAfter(java.time.LocalDateTime.now(java.time.ZoneId.of("Africa/Douala")))){"Départ déjà passé"}
 val seats=v[0].split(",").map{positive(it)}
 require(v[2].length<=2 && seats.distinct().size==seats.size && seats.size.toLong()==positive(v[2])){"Un siège distinct par voyageur"}
 require(seats.all{it<=root[8].toLong() && it.toString() !in occupied(h)}){"Siège indisponible"}
 require(h.none{it[0]=="1"&&it[4]==v[1]}){"Groupe déjà saisi"}}
 2->require(activeGroups(h).any{it[4]==v[0]}){"Groupe absent ou déjà libéré"}
 }
 require(h.none{it[0]=="3"}){"Départ retiré"}
 return listOf(op.toString(),id,java.time.OffsetDateTime.now().withNano(0).toString())+v
}
fun balanceText(h:Journal):String{
 val r=h.first()
 val last=h.last()
 val used=occupied(h).size
 return if(last[0]=="3")"Départ retiré" else "${r[5]} · ${r[6]} · ${r[8].toInt()-used} places locales non sélectionnées · ${used*r[9].toLong()} XAF simulés"
}

data class Attention(val flags:List<Boolean>,val note:String)
val views=listOf("Tous","Disponibles","Complets","Retirés")
fun attention(h:Journal,now:java.time.LocalDateTime=java.time.LocalDateTime.now(java.time.ZoneId.of("Africa/Douala"))):Attention{
 val r=h.first()
 val today=now.toLocalDate().toString()
 val remaining=r[8].toInt()-occupied(h).size
 val withdrawn=h.last()[0]=="3"
 val upcoming=java.time.LocalDateTime.parse(r[5]+"T"+r[6]).isAfter(now)
 return Attention(listOf(upcoming && !withdrawn && remaining>0,upcoming && !withdrawn && remaining==0,withdrawn),when{
 withdrawn->"Départ retiré"
 !upcoming->"Horaire dépassé"
 remaining==0->"Complet"
 else->"Tarif · "+r[9]+" XAF par place"})
}


fun decisionSummary(h:Journal):String{
 val trip=h.first()
 val seats=occupied(h).map{it.toInt()}.sorted()
 return buildString{
  append(caption(trip)+" · "+trip[5]+" à "+trip[6]+" (Douala)\n")
  append("Véhicule "+trip[7]+" · "+trip[8]+" places")
  if(h.any{it[0]=="3"})append("\nDépart retiré") else{
   append("\nSélection locale · "+seats.size+" × "+trip[9]+" XAF")
   if(seats.isNotEmpty())append("\nSièges · "+seats.joinToString())
   append("\n"+(seats.size*trip[9].toLong())+" XAF simulés")
   append("\nVérifier les blocages en ligne avant tout engagement")
  }
 }
}


// Only one editable reference on the last rejected event of a document.
// Identifiers, other fields, ledger order and all accepted rows are preserved.
internal fun correctionField(line:Line):Int?=when(line[0].toInt()){
 0->4;1->0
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
 if(before[0]=="1"){
  fun seats(line:Line)=line[3].split(",").map{positive(it)}.toSet()
  require(seats(after)!=seats(before)){"Sélection inchangée · choisissez d’autres sièges"}
 }
 return log.toMutableList().apply{set(position,after)}
}
