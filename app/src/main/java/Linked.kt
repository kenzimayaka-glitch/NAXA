package cm.naxa.logistics

import java.time.LocalDateTime

const val actionTitle="Préparer un devis"
const val actionHint="Poids connu, prix et taxe explicites, total entier en XAF et date valide requis."
val prompts=listOf("Zone","Source et version du tarif","Forfait XAF","Tarif par kg XAF","Services XAF","Taxe XAF","Valable jusqu’au AAAA-MM-JJ")
private fun decimal(s:String)=s.replace(',','.').takeIf{it.matches(Regex("[0-9]{1,12}([.][0-9]{1,3})?"))}?.toBigDecimalOrNull()
fun preview(source:List<String>,v:List<String>,now:LocalDateTime=LocalDateTime.now()):String?{
 if(v.size!=prompts.size || v.any{it.isBlank() || it.length>100} || review(source.take(labels.size))==null)return null
 if(!dateOk(v[6]) || java.time.LocalDate.parse(v[6])<now.toLocalDate())return null
 val prices=v.subList(2,6).map{if(!it.matches(Regex("[0-9]{1,12}")))return null else it.toBigDecimal()}
 val weight=decimal(source[4])?:return null
 val total=prices[0]+weight*prices[1]+prices[2]+prices[3]
 if(total.signum()<=0 || total.stripTrailingZeros().scale()>0)return null
 return "${total.toBigIntegerExact()} XAF · devis non émis"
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