package cm.naxa.logistics

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

class RemoteFailure(val status:Int):Exception("HTTP $status")
class DraftSession private constructor(private val endpoint:String,private val key:String,private val token:String,val actor:String,val site:String){
 companion object{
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
}