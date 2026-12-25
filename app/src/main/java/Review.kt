package cm.naxa.collect

import java.time.Instant

// This register belongs to the same encrypted account/site partition as
// the business book. A declaration in the journal remains historical.
internal fun customer(value:String)=value.trim().lowercase()
internal fun withdrawnClients(log:Journal):Set<String> = log.map{line->
 require(line.size==3 && line[0]=="1" && line[1].isNotBlank())
 Instant.parse(line[2])
 customer(line[1])
}.toSet()

internal fun withdraw(log:Journal,visit:Line):Journal{
 require(visit[0]=="0" && visit[3].isNotBlank())
 val code=customer(visit[3])
 if(code in withdrawnClients(log))return log
 return log+listOf(listOf("1",code,Instant.now().toString()))
}

internal fun contactView(h:Journal,blocked:Set<String>):Journal{
 if(h.isEmpty() || customer(h.first()[3]) !in blocked)return h
 return h.map{entry->when(entry[0]){
  "0"->entry.toMutableList().apply{set(6,"Aucun")}
  "1"->entry.toMutableList().apply{set(5,"Non")}
  else->entry
 }}
}

internal fun checkedEvent(log:Journal,id:String,op:Int,v:Line,blocked:Set<String>):Line{
 val event=propose(log,id,op,v)
 if(op==0)require(customer(event[3]) !in blocked || event[6]=="Aucun"){"Retrait local · sélectionnez Aucun"}
 if(op==1 && event[5]=="Oui"){
  val root=log.first{it[1]==id && it[0]=="0"}
  require(customer(root[3]) !in blocked){"Retrait local · choisissez Non pour le rappel"}
 }
 return event
}
