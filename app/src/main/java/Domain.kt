package cm.naxa.collect

val product="NAXA Collect"
val operation="Préparer une collecte"
val tabs=listOf("Accueil","Tournées","Collecter","Clients","Plus")
val labels=listOf("Tournée","Code client","Compte","Référence visite","Montant XAF") + listOf("Issue de visite","Motif")
val hint="Tous les champs sont requis. Montant entier positif."
fun summary(v:List<String>):String?{
 if(v.size!=5 || v.any{it.isBlank()})return null
 val amount=v[4].toLongOrNull() ?: return null; if(amount<=0) return null; return "$amount XAF · non encaissé"
}

val extraHint="Sélectionnez une issue et précisez le motif. Aucun GPS ni encaissement."
val outcomes=listOf("Présent","Absent","Refus")
fun dateOk(value:String)=runCatching{java.time.LocalDate.parse(value).toString()==value}.getOrDefault(false)
fun review(v:List<String>):String?{
 if(v.size!=labels.size || v.any{it.isBlank() || it.length>100})return null
 if(!(v[5] in outcomes && (if(v[5]=="Présent") summary(v.take(5))!=null else v[4]=="0")))return null
 return display(v)
}
fun display(v:List<String>):String{
 if(v[5] in listOf("Absent","Refus"))return v[5]+" · aucune collecte"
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