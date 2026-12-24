package cm.naxa.btp

import java.time.LocalDateTime

const val nextTitle="Demande d’achat"
const val nextHint="Aucun engagement de dépense. Un dépassement exige un arbitrage."
val nextPrompts=listOf("Article","Unité","Quantité","Prix unitaire XAF","Budget disponible XAF","Motif")
private fun decimal(s:String)=s.replace(',','.').takeIf{it.matches(Regex("[0-9]{1,12}([.][0-9]{1,3})?"))}?.toBigDecimalOrNull()
fun nextPreview(source:List<String>,v:List<String>,now:LocalDateTime=LocalDateTime.now()):String?{
 if(v.size!=nextPrompts.size || v.any{it.isBlank() || it.length>100} || review(source.take(labels.size))==null)return null
 val q=decimal(v[2])?:return null
 if(q.signum()<=0 || !v.slice(3..4).all{it.matches(Regex("[0-9]{1,15}"))})return null
 val total=q*v[3].toBigDecimal()
 if(total.signum()<=0 || total.stripTrailingZeros().scale()>0)return null
 val balance=v[4].toBigDecimal()-total
 return "Site ${source[0]} · ${total.toBigIntegerExact()} XAF · "+if(balance.signum()<0)"Dépassement de ${balance.abs().toBigIntegerExact()} XAF · arbitrage requis" else "Solde prévisionnel ${balance.toBigIntegerExact()} XAF"
}
fun nextAttach(rows:List<List<String>>,source:List<String>,v:List<String>,saved:List<List<String>>,now:LocalDateTime=LocalDateTime.now()):List<List<String>>{
 require(source in current(rows))
 val result=requireNotNull(nextPreview(source,v,now))
 val key=linkKey(source)
 val versions=saved.filter{it.take(2)==key}
 require(versions.firstOrNull()?.drop(5)!=v)
 return listOf(key+listOf((versions.size+1).toString(),now.withNano(0).toString(),result)+v)+saved
}