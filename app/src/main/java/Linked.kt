package cm.naxa.btp

import java.time.LocalDateTime

const val actionTitle="Mesurer l’avancement"
const val actionHint="Cumul entre zéro et le prévu. Justificatif photo à joindre avant validation."
val prompts=listOf("Ligne DQE","Unité DQE","Quantité prévue","Cumul réalisé")
private fun decimal(s:String)=s.replace(',','.').takeIf{it.matches(Regex("[0-9]{1,12}([.][0-9]{1,3})?"))}?.toBigDecimalOrNull()
fun preview(source:List<String>,v:List<String>,now:LocalDateTime=LocalDateTime.now()):String?{
 if(v.size!=prompts.size || v.any{it.isBlank() || it.length>100} || review(source.take(labels.size))==null)return null
 val planned=decimal(v[2])?:return null
 val done=decimal(v[3])?:return null
 if(planned.signum()==0 || done>planned)return null
 val rate=done.movePointRight(2).divide(planned,2,java.math.RoundingMode.HALF_UP)
 return "$rate % · reste ${(planned-done).stripTrailingZeros().toPlainString()} ${v[1]} · non validé"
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