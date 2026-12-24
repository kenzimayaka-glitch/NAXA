package cm.naxa.tv
import android.content.*
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.*
import androidx.compose.material3.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File
import kotlinx.coroutines.*
import org.json.JSONArray

data class Release(val code:Int,val name:String,val url:String,val size:Long,val digest:String,val notes:List<String>)
fun latest(token:String,lang:String):Release? {
 val releases=JSONArray(Api.request("/rest/v1/tv_releases?version_code=gt."+BuildConfig.VERSION_CODE+"&order=version_code.desc&limit=1",token=token))
 val r=releases.optJSONObject(0)?:return null
 val notes=r.getJSONObject("notes").getJSONObject(lang)
 return Release(r.getInt("version_code"),r.getString("version_name"),r.getString("apk_url"),r.getLong("apk_bytes"),r.getString("sha256"),listOf("new","improved","fixed").map{notes.getString(it)})
}
@Suppress("DEPRECATION")
fun validateApk(ctx:Context,file:File,code:Int){
 val pm=ctx.packageManager
 val own=pm.getPackageInfo(ctx.packageName,PackageManager.GET_SIGNATURES)
 val apk=requireNotNull(pm.getPackageArchiveInfo(file.path,PackageManager.GET_SIGNATURES))
 require(apk.packageName==ctx.packageName && apk.versionCode==code && code>own.versionCode)
 val signatures=own.signatures.orEmpty()
 require(signatures.isNotEmpty() && signatures.toSet()==apk.signatures.orEmpty().toSet())
}
@Composable fun Updates(token:String,t:(String,String,String)->String){
 val ctx=LocalContext.current
 val lang=t("fr","en","ar")
 val scope=rememberCoroutineScope()
 var release by remember(lang){mutableStateOf<Release?>(null)}
 var busy by remember{mutableStateOf(false)}
 var error by remember{mutableStateOf(false)}
 var ready by remember{mutableStateOf(false)}
 var checked by remember{mutableStateOf(false)}
 var check by remember{mutableIntStateOf(0)}
 LaunchedEffect(lang,check){
  checked=false;error=false;ready=false
  withContext(Dispatchers.IO){runCatching{latest(token,lang)}}.onSuccess{release=it;checked=true}.onFailure{error=true}
 }
 if(error) Text(t("Mise à jour indisponible","Update unavailable","التحديث غير متاح"))
 if(release==null){
  if(checked)Text(t("Version à jour","Up to date","أحدث إصدار"))
  TextButton(onClick={check++}){Text(t("Vérifier les mises à jour","Check for updates","ابحث عن تحديثات"))}
  return
 }
 val r=release?:return
 val file=File(ctx.cacheDir,"updates/"+r.code+".apk")
 Text("NAXA TV "+r.name+" · "+r.size+t(" octets"," bytes"," بايت"))
 val titles=listOf(t("Nouveautés","New","جديد"),t("Améliorations","Improvements","تحسينات"),t("Corrections","Fixes","إصلاحات"))
 r.notes.forEachIndexed{i,s->Text(titles[i]+" · "+s)}
 Button(enabled=!busy,onClick={
  busy=true;error=false
  scope.launch{
   try{
    val install=ready
    withContext(Dispatchers.IO){
     check(latest(token,lang)==r)
     if(!install)download(r.url,r.size,r.digest,file)
     validateApk(ctx,file,r.code)
    }
    if(install){
     if(!ctx.packageManager.canRequestPackageInstalls()){
      ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+ctx.packageName)))
     }else{
      val uri=FileProvider.getUriForFile(ctx,ctx.packageName+".files",file)
      ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
     }
    }else ready=true
   }catch(e:Exception){error=true;ready=false;file.delete()}finally{busy=false}
  }
 }){Text(if(ready)t("Installer","Install","تثبيت") else t("Télécharger","Download","تنزيل"))}
 if(busy) LinearProgressIndicator()
 TextButton(enabled=!busy,onClick={release=null;checked=false}){Text(t("Plus tard","Later","لاحقاً"))}
}