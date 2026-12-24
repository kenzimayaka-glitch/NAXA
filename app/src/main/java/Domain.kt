package cm.naxa.finance

val product="NAXA Finance"
val operation="Écriture simple"
val tabs=listOf("Accueil","Pièces","Saisir","Trésorerie","Rapports")
val labels=listOf("Référence pièce","Compte débit","Compte crédit","Débit XAF","Crédit XAF") + listOf("Date comptable AAAA-MM-JJ","Axe analytique","Libellé")
val hint="Deux comptes distincts et montants entiers positifs égaux."
fun summary(v:List<String>):String?{
 if(v.size!=5 || v.any{it.isBlank()})return null
 val d=v[3].toLongOrNull() ?: return null; if(d<=0 || d!=v[4].toLongOrNull() || v[1]==v[2] || !v.slice(1..2).all{it.matches(Regex("[1-9][0-9]{1,11}"))}) return null; return "$d XAF · équilibré, non comptabilisé"
}

val extraHint="Date valide, axe et libellé requis."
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