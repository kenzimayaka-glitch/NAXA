package cm.naxa.finance

import java.time.LocalDateTime

const val actionTitle="Simuler une contrepassation"
const val actionHint="La date doit suivre ou égaler celle de la pièce. Aucun mouvement comptable."
val prompts=listOf("Motif de correction","Date proposée AAAA-MM-JJ")
private fun decimal(s:String)=s.replace(',','.').takeIf{it.matches(Regex("[0-9]{1,12}([.][0-9]{1,3})?"))}?.toBigDecimalOrNull()
fun preview(source:List<String>,v:List<String>,now:LocalDateTime=LocalDateTime.now()):String?{
 if(v.size!=prompts.size || v.any{it.isBlank() || it.length>100} || review(source.take(labels.size))==null)return null
 if(!dateOk(v[1]) || v[1]<source[5] || summary(source.take(5))==null)return null
 return "Débit ${source[2]} · Crédit ${source[1]} · ${source[3]} XAF · simulation sans effet comptable"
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