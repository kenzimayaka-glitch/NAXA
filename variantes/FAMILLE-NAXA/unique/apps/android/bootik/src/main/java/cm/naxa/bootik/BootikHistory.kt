package cm.naxa.bootik

import androidx.compose.runtime.*

internal class BootikHistory(private val role:String, functionCode:String?){
 val tabs=BootikWorkspacePolicy.primary(role,functionCode).map{it.id}
 var tab by mutableStateOf("overview")
  private set
 private val stacks=mutableStateMapOf<String,List<String>>()
 val stack get()=stacks[tab]?:listOf(tab)
 fun select(id:String){
  if(BootikWorkspacePolicy.safe(role,id)!=id)return
  if(id in tabs){tab=id;return}
  val old=stack
  val index=old.indexOf(id)
  stacks[tab]=if(index<0)old+id else old.take(index+1)
 }
 fun enter(id:String):Boolean{
  if(id !in BootikWorkspacePolicy.routes(role).map{it.id})return false
  if(id in tabs)stacks.remove(id)
  select(id)
  return true
 }
 fun back(){
  if(stack.size>1) stacks[tab]=stack.dropLast(1)
  else tab="overview"
 }
 fun snapshot()=listOf(tab)+tabs.map{stacks[it]?.joinToString(",")?:it}
 fun restore(saved:List<String>){
  if(saved.firstOrNull() !in tabs || saved.size!=tabs.size+1)return
  for((i,t) in tabs.withIndex()){
   val path=saved[i+1].split(",")
   if(path.first()==t && path.distinct()==path && path.drop(1).all{it !in tabs && BootikWorkspacePolicy.safe(role,it)==it}) stacks[t]=path
  }
  tab=saved.first()
 }
}

internal fun resumeBootikPath(history:BootikHistory,scope:String,record:List<String>){
 if(scope.isNotBlank() && record.firstOrNull()==scope)history.restore(record.drop(1))
}
