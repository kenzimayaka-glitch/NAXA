package cm.naxa.tv
import java.net.*
import org.json.*
import java.time.Instant

class AccessDenied:Exception()
object Api {
 fun request(path:String, body:JSONObject?=null, token:String?=null,delete:Boolean=false):String {
    require(BuildConfig.TV_URL.startsWith("https://") && BuildConfig.TV_PUBLIC_KEY.isNotBlank())
    val c=URL(BuildConfig.TV_URL.trimEnd('/')+path).openConnection() as HttpURLConnection
    try {
        c.instanceFollowRedirects=false
        if(delete)c.requestMethod="DELETE"
        c.connectTimeout=10000
        c.readTimeout=15000
        c.setRequestProperty("apikey",BuildConfig.TV_PUBLIC_KEY)
        token?.let { c.setRequestProperty("Authorization","Bearer $it") }
        body?.let {
            c.doOutput=true
            c.setRequestProperty("Content-Type","application/json")
            c.outputStream.use { out->out.write(it.toString().toByteArray()) }
        }
        if(c.responseCode==401||c.responseCode==403)throw AccessDenied()
        check(c.responseCode in 200..299)
        return c.inputStream.bufferedReader().use { it.readText() }
    } finally { c.disconnect() }
 }
 fun login(email:String,password:String,mode:Int):String {
    val data=JSONObject().put("email",email.trim())
    if(mode!=2)data.put("password",password)
    val response=request("/auth/v1/"+listOf("token?grant_type=password","signup","recover")[mode],data)
    return if(mode==2) "" else JSONObject(response).optString("access_token")
 }
 fun load(token:String):List<Programme> {
    val rows=JSONArray(request("/rest/v1/tv_catalog?select=id,name,kind,url,valid_until,stage_open,offline_bytes,offline_sha256&order=name",token=token))
    return List(rows.length()){ i->with(rows.getJSONObject(i)){
        Programme(getString("name"),getString("kind"),getString("url"),Instant.parse(getString("valid_until")).toEpochMilli(),getString("id"),getBoolean("stage_open"),optLong("offline_bytes",0),optString("offline_sha256",""))
    }}
 }

 fun ids(token:String,stage:Boolean):Set<String>{
    val column=if(stage)"room" else "programme"
    val table=if(stage)"tv_stage" else "tv_favorites"
    val data=JSONArray(request("/rest/v1/$table?select=$column",token=token))
    return List(data.length()){data.getJSONObject(it).getString(column)}.toSet()
 }
 fun schedule(token:String):Map<String,List<Slot>>{
  val data=JSONArray(request("/rest/v1/tv_schedule?select=id,channel,title,starts_at,ends_at,recordable&order=starts_at",token=token))
  return (0 until data.length()).map{data.getJSONObject(it)}.groupBy({it.getString("channel")},{
   Slot(it.getString("id"),it.getString("title"),Instant.parse(it.getString("starts_at")).toEpochMilli(),Instant.parse(it.getString("ends_at")).toEpochMilli(),it.getBoolean("recordable"))
  })
 }
 fun queue(token:String):Map<String,StageEntry>{
    val data=JSONArray(request("/rest/v1/tv_stage?select=room,state,invited,confirmed,video,muted",token=token))
    return buildMap {
       for(index in 0 until data.length())with(data.getJSONObject(index)){
          val room=getString("room")
          check(!containsKey(room))
          put(room,StageEntry(getString("state"),getBoolean("invited"),getBoolean("confirmed"),getBoolean("video"),getBoolean("muted")))
       }
    }
 }
 fun confirm(token:String,id:String,video:Boolean=false){
    request("/rest/v1/rpc/tv_confirm",JSONObject().put("p_room",id).put("p_video",video),token)
 }
 fun change(token:String,id:String,stage:Boolean,remove:Boolean){
    val column=if(stage)"room" else "programme"
    val table=if(stage)"tv_stage" else "tv_favorites"
    val uuid=java.util.UUID.fromString(id)
    if(remove)request("/rest/v1/$table?$column=eq.$uuid",token=token,delete=true)
    else request("/rest/v1/$table",JSONObject().put(column,id),token)
 }
}