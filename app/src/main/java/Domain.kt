package cm.naxa.logistics

val product="NAXA Logistics"
val operation="Demande de transport"
val tabs=listOf("Accueil","Expéditions","Missions","Flotte","Espace")
val labels=listOf("Origine","Destination","Créneau","Service","Poids en kg") + listOf("Adresse de départ","Adresse de livraison","Nature du chargement")
val hint="Deux lieux distincts et un poids positif sont requis."
fun summary(v:List<String>):String?{
 if(v.size!=5 || v.any{it.isBlank()})return null
 val kg=v[4].replace(",",".").toBigDecimalOrNull() ?: return null; if(!v[4].matches(Regex("[0-9]{1,9}([.,][0-9]{1,3})?")) || kg.signum()<=0 || v[0].equals(v[1],true)) return null; return "${v[0]} → ${v[1]} · $kg kg"
}

val extraHint="Adresses distinctes. Un poids inconnu reste à vérifier."
val outcomes=listOf("Présent","Absent","Refus")
fun dateOk(value:String)=runCatching{java.time.LocalDate.parse(value).toString()==value}.getOrDefault(false)
fun review(v:List<String>):String?{
 if(v.size!=labels.size || v.any{it.isBlank() || it.length>100})return null
 if(!(!v[5].equals(v[6],true) && (v[4]=="Inconnu" || summary(v.take(5))!=null)))return null
 return display(v)
}
fun display(v:List<String>):String{
 if(v[4]=="Inconnu")return "Poids à vérifier · transport non planifié"
 return summary(v.take(5)) ?: "À vérifier"
}
fun current(rows:List<List<String>>)=rows.distinctBy{it[labels.size]}
fun migrate(row:List<String>,index:Int):List<String>{
 if(row.size==labels.size+3)return row
 require(row.size==5)
 return row+List(labels.size-5){""}+listOf("ancien-$index","1","Date inconnue")
}
fun revision(rows:List<List<String>>,v:List<String>,id:String?,now:String):List<List<String>>{
 require(review(v)!=null)
 val active=current(rows)
 require(active.none{it.take(labels.size)==v}){"Brouillon identique"}
 val key=id?:java.util.UUID.randomUUID().toString()
 val previous=active.find{it[labels.size]==key}
 require(id==null || previous!=null)
 val version=(previous?.get(labels.size+1)?.toInt()?:0)+1
 return listOf(v+listOf(key,version.toString(),now))+rows
}