package cm.naxa.logistics

import java.time.LocalDateTime

const val nextTitle="Préparer un enlèvement"
const val nextHint="Heure locale de l’appareil. La disponibilité du transporteur reste à confirmer."
val nextPrompts=listOf("Date AAAA-MM-JJ","Début HH:mm","Fin HH:mm","Repère précis","Consigne")
private fun decimal(s:String)=s.replace(',','.').takeIf{it.matches(Regex("[0-9]{1,12}([.][0-9]{1,3})?"))}?.toBigDecimalOrNull()
fun nextPreview(source:List<String>,v:List<String>,now:LocalDateTime=LocalDateTime.now()):String?{
 if(v.size!=nextPrompts.size || v.any{it.isBlank() || it.length>100} || review(source.take(labels.size))==null)return null
 if(!dateOk(v[0]) || v[1].length!=5 || v[2].length!=5)return null
 val start=runCatching{LocalDateTime.parse(v[0]+"T"+v[1])}.getOrNull()?:return null
 val end=runCatching{LocalDateTime.parse(v[0]+"T"+v[2])}.getOrNull()?:return null
 if(!start.isAfter(now) || !end.isAfter(start))return null
 return "${source[5]} · ${v[0]} de ${v[1]} à ${v[2]} · créneau non confirmé"
}
fun nextAttach(rows:List<List<String>>,source:List<String>,v:List<String>,saved:List<List<String>>,now:LocalDateTime=LocalDateTime.now()):List<List<String>>{
 require(source in current(rows))
 val result=requireNotNull(nextPreview(source,v,now))
 val key=linkKey(source)
 val versions=saved.filter{it.take(2)==key}
 require(versions.firstOrNull()?.drop(5)!=v)
 return listOf(key+listOf((versions.size+1).toString(),now.withNano(0).toString(),result)+v)+saved
}