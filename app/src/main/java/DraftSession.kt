package cm.naxa.logistics

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

class RemoteFailure(val status:Int):Exception("HTTP $status")
class DraftSession private constructor(private val endpoint:String,private val key:String,private val token:String,val actor:String,val site:String){
 internal fun snapshot()=listOf(endpoint,key,token,actor,site)
 companion object{
  internal fun resume(v:List<String>):DraftSession{
   require(BuildConfig.DEBUG && v.size==5 && v[0]=="http://127.0.0.1:54321")
   return DraftSession(v[0],v[1],v[2],v[3],v[4])
  }
  private fun request(endpoint:String,key:String,token:String?,path:String,data:JSONObject?):String{
   val c=URL(endpoint+path).openConnection() as HttpURLConnection
   try{
    c.instanceFollowRedirects=false
    c.connectTimeout=10000
    c.readTimeout=15000
    c.setRequestProperty("apikey",key)
    if(token!=null)c.setRequestProperty("Authorization","Bearer $token")
    if(data!=null){
     c.doOutput=true
     c.requestMethod="POST"
     c.setRequestProperty("Content-Type","application/json")
     c.outputStream.use{it.write(data.toString().toByteArray())}
    }
    if(c.responseCode !in 200..299)throw RemoteFailure(c.responseCode)
    return c.inputStream.bufferedReader().use{it.readText()}
   }finally{c.disconnect()}
  }
  fun signIn(endpoint:String,key:String,email:String,password:String,site:String):DraftSession{
   require(endpoint=="http://127.0.0.1:54321" && BuildConfig.DEBUG)
   require(UUID.fromString(site).toString()==site)
   val body=JSONObject().put("email",email).put("password",password)
   val auth=JSONObject(request(endpoint,key,null,"/auth/v1/token?grant_type=password",body))
   return DraftSession(endpoint,key,auth.getString("access_token"),auth.getJSONObject("user").getString("id"),site)
  }
 }
 fun verifyAccess(){
  val answer=request(endpoint,key,token,"/rest/v1/rpc/logistics_access_check",JSONObject().put("s",site))
  if(answer.trim()!="true")throw RemoteFailure(403)
 }
 fun signOut(){request(endpoint,key,token,"/auth/v1/logout?scope=local",JSONObject())}
 fun syncBook(log:Journal):Int{
  var total=0
  for((id,history) in log.groupBy{it[1]}){
   require(UUID.fromString(id).toString()==id)
   history.forEachIndexed{index,line->
    val body=JSONObject().put("s",site).put("d",id).put("n",index+1).put("b",JSONArray(line))
    val ack=retryTransient{JSONObject(request(endpoint,key,token,"/rest/v1/rpc/logistics_record",body))}
    check(ack.getString("actor")==actor && ack.getString("site")==site && ack.getString("doc")==id && ack.getInt("seq")==index+1)
    check(ack.getJSONArray("body").toString()==JSONArray(line).toString())
   }
   val saved=retryTransient{JSONArray(request(endpoint,key,token,"/rest/v1/logistics_book?site=eq.$site&doc=eq.$id&select=body&order=seq.asc",null))}
   check(saved.length()==history.size)
   history.forEachIndexed{i,row->check(saved.getJSONObject(i).getJSONArray("body").toString()==JSONArray(row).toString())}
   total+=history.size
  }
  return total
 }
 internal fun seats(id:String):SeatState{
  val response=JSONObject(request(endpoint,key,token,"/rest/v1/rpc/logistics_seats",JSONObject().put("s",site).put("d",id)))
  val entries=response.getJSONArray("busy")
  val zone=java.time.ZoneId.of("Africa/Douala")
  fun time(raw:String)=java.time.OffsetDateTime.parse(raw).atZoneSameInstant(zone).toLocalTime().withNano(0).toString()
  val busy=mutableSetOf<String>()
  val own=mutableListOf<String>()
  for(k in 0 until entries.length()){
   val entry=entries.getJSONObject(k)
   val seat=entry.getInt("seat").toString()
   busy.add(seat)
   if(entry.getBoolean("own"))own.add(seat+" → "+time(entry.getString("expires")))
  }
  return SeatState(time(response.getString("as_of")),busy,own)
 }
 internal fun saveCorrection(store:Vault,rows:Journal,id:String,value:String):Journal{
  require(UUID.fromString(id).toString()==id)
  val draft=correctedDraft(rows,id,value)
  val history=rows.filter{it[1]==id}
  verifyAccess()
  val saved=retryTransient{JSONArray(request(endpoint,key,token,"/rest/v1/logistics_book?site=eq.$site&doc=eq.$id&select=seq,body&order=seq.asc",null))}
  // A concurrent acceptance, an earlier rejection or a divergent version
  // stops correction before any write. Remote events are append-only.
  check(saved.length()==history.size-1)
  history.dropLast(1).forEachIndexed{i,row->
   val server=saved.getJSONObject(i)
   check(server.getInt("seq")==i+1 && server.getJSONArray("body").toString()==JSONArray(row).toString())
  }
  verifyAccess()
  check(store.read()==rows)
  val rejected=store.rejected()
  val record=history.last()+listOf(draft.last{it[1]==id}[2],value.trim())
  val archive=rejected.read()
  if(record !in archive)rejected.save(archive+listOf(record))
  check(record in rejected.read())
  store.save(draft)
  return store.read().also{check(it==draft)}
 }
 fun submit(item:Pending):Ack{
  require(item.ready && review(item.row.take(labels.size))!=null)
  val data=JSONObject().put("s",site).put("e",item.id).put("d",item.doc).put("v",item.revision).put("b",JSONArray(item.row.take(labels.size)))
  val json=JSONObject(request(endpoint,key,token,"/rest/v1/rpc/logistics_submit",data))
  val ack=Ack(json.getString("actor"),json.getString("site"),json.getString("doc"),json.getString("event_id"),json.getInt("revision"),json.getString("received_at"))
  check(item.accepts(ack,actor,site))
  val result=JSONArray(request(endpoint,key,token,"/rest/v1/logistics_events?site=eq.$site&event_id=eq.${item.id}&actor=eq.$actor",null))
  check(result.length()==1)
  val stored=result.getJSONObject(0)
  check(stored.getString("doc")==item.doc && stored.getInt("revision")==item.revision)
  val body=stored.getJSONArray("body")
  check(body.length()==labels.size && labels.indices.all{body.getString(it)==item.row[it]})
  return ack
 }
 fun flush(source:Pending,links:List<Pair<String,List<String>>>):Int{
  require(links.all{it.second.take(2)==listOf(source.doc,source.revision.toString())})
  deliverVerified(source,links)
  return links.size
 }
 fun deliverVerified(source:Pending,links:List<Pair<String,List<String>>>):Ack{
  require(links.all{it.second.take(2)==listOf(source.doc,source.revision.toString())})
  val ack=retryTransient{submit(source)}
  for((kind,row) in links.sortedBy{it.second[2].toInt()}){
   val seq=row[2].toInt()
   val values=row.drop(5)
   val data=JSONObject().put("s",site).put("d",source.doc).put("v",source.revision).put("k",kind).put("n",seq).put("b",JSONArray(values))
   retryTransient{
    val result=JSONObject(request(endpoint,key,token,"/rest/v1/rpc/logistics_link",data))
    check(result.getString("actor")==actor && result.getString("site")==site && result.getString("doc")==source.doc)
    check(result.getInt("parent_rev")==source.revision && result.getInt("seq")==seq && result.getString("kind")==kind)
    val stored=result.getJSONArray("payload")
    check(stored.length()==values.size && values.indices.all{stored.getString(it)==values[it]})
   }
  }
  return ack
 }
}
internal fun <T> retryTransient(pause:(Long)->Unit={Thread.sleep(it)},send:()->T):T{
 for(attempt in 0..2){
  try{return send()}catch(e:Exception){
   if(attempt==2 || !(e is java.io.IOException || e is RemoteFailure && e.status in listOf(502,503,504)))throw e
   pause(300L shl attempt)
  }
 }
 error("unreachable")
}

internal data class BookReport(val confirmed:Int,val conflicts:Set<String>)

// Keep each document in order. An explicit business conflict may not
// prevent independent documents from reaching the server.
internal fun syncIndependentBooks(rows:Journal,send:(Journal)->Int):BookReport{
 var confirmed=0
 val conflicts=mutableSetOf<String>()
 for((id,history) in rows.groupBy{it[1]}){
  try{confirmed+=send(history)}
  catch(e:RemoteFailure){
   if(e.status!=409)throw e
   conflicts.add(id)
  }
 }
 return BookReport(confirmed,conflicts)
}
internal fun DraftSession.syncIndependent(rows:Journal)=syncIndependentBooks(rows){syncBook(it)}

internal data class SeatState(val at:String,val busy:Set<String>,val own:List<String>)
