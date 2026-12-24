package cm.naxa.btp

val product="NAXA BTP"
val operation="Journal de chantier"
val tabs=listOf("Accueil","Chantiers","Terrain","Ressources","Espace")
val labels=listOf("Chantier","Lot","Travaux réalisés","Effectif","Heures par personne") + listOf("Date du journal AAAA-MM-JJ","Météo déclarée","Zone")
val hint="Indiquez un effectif positif et 1 à 24 heures."
fun summary(v:List<String>):String?{
 if(v.size!=5 || v.any{it.isBlank()})return null
 val n=v[3].toLongOrNull() ?: return null; val h=v[4].toLongOrNull() ?: return null; if(n !in 1L..100000L || h !in 1L..24L) return null; return "${n*h} h-personnes"
}

val extraHint="Date valide, météo, zone et effectif requis."
val outcomes=listOf("Présent","Absent","Refus")
fun dateOk(value:String)=runCatching{java.time.LocalDate.parse(value).toString()==value}.getOrDefault(false)
fun review(v:List<String>):String?{
 if(v.size!=labels.size || v.any{it.isBlank() || it.length>100})return null
 if(!(dateOk(v[5]) && summary(v.take(5))!=null))return null
 return display(v)
}
fun display(v:List<String>):String{
 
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