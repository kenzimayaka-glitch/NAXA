package cm.naxa.collect

import java.time.LocalDateTime

const val actionTitle="Reprogrammer la visite"
const val actionHint="Uniquement après une absence ou un refus. Indiquez un créneau futur."
val prompts=listOf("Prochaine date AAAA-MM-JJ","Heure HH:mm","Responsable","Motif du report")
private fun decimal(s:String)=s.replace(',','.').takeIf{it.matches(Regex("[0-9]{1,12}([.][0-9]{1,3})?"))}?.toBigDecimalOrNull()
fun preview(source:List<String>,v:List<String>,now:LocalDateTime=LocalDateTime.now()):String?{
 if(v.size!=prompts.size || v.any{it.isBlank() || it.length>100} || review(source.take(labels.size))==null)return null
 if(source[5] !in listOf("Absent","Refus"))return null
 val slot=runCatching{java.time.LocalDateTime.parse(v[0]+"T"+v[1])}.getOrNull()?:return null
 if(v[1].length!=5 || !slot.isAfter(now))return null
 return "${v[0]} à ${v[1]} · ${v[2]} · affectation à confirmer"
}
fun linkKey(row:List<String>)=row.subList(labels.size,labels.size+2)
fun attach(rows:List<List<String>>,source:List<String>,v:List<String>,saved:List<List<String>>,now:LocalDateTime=LocalDateTime.now()):List<List<String>>{
 require(source in current(rows))
 val result=requireNotNull(preview(source,v,now))
 val key=linkKey(source)
 val versions=saved.filter{it.take(2)==key}
 require(versions.firstOrNull()?.drop(5)!=v)
 return listOf(key+listOf((versions.size+1).toString(),now.withNano(0).toString(),result)+v)+saved
}