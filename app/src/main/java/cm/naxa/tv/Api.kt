package cm.naxa.tv
import java.net.*
import org.json.*
import java.time.Instant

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
    val rows=JSONArray(request("/rest/v1/tv_catalog?select=id,name,kind,url,valid_until&order=name",token=token))
    return List(rows.length()){ i->with(rows.getJSONObject(i)){
        Programme(getString("name"),getString("kind"),getString("url"),Instant.parse(getString("valid_until")).toEpochMilli(),getString("id"))
    }}
 }

 fun ids(token:String,stage:Boolean):Set<String>{
    val column=if(stage)"room" else "programme"
    val table=if(stage)"tv_stage" else "tv_favorites"
    val data=JSONArray(request("/rest/v1/$table?select=$column",token=token))
    return List(data.length()){data.getJSONObject(it).getString(column)}.toSet()
 }
 fun change(token:String,id:String,stage:Boolean,remove:Boolean){
    val column=if(stage)"room" else "programme"
    val table=if(stage)"tv_stage" else "tv_favorites"
    val uuid=java.util.UUID.fromString(id)
    if(remove)request("/rest/v1/$table?$column=eq.$uuid",token=token,delete=true)
    else request("/rest/v1/$table",JSONObject().put(column,id),token)
 }
}