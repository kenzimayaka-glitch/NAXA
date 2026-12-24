package cm.naxa.tv
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import org.junit.Assert.*
import android.util.Base64
import java.io.File
class UpdateDeviceTest {
 private val ctx get()=InstrumentationRegistry.getInstrumentation().targetContext
 @Test fun beforeUpdate(){
  val file=File(ctx.filesDir,"next.apk")
  validateApk(ctx,file,2)
  assertTrue(runCatching{validateApk(ctx,file,3)}.isFailure)
  val payload="""{"exp":${System.currentTimeMillis()/1000+600}}"""
  val token="local-ci."+Base64.encodeToString(payload.toByteArray(),Base64.URL_SAFE or Base64.NO_WRAP)+".fixture"
  val v=Vault(ctx)
  val media=Programme("Reprise","replay","https://example.invalid",System.currentTimeMillis()+600000,"00000000-0000-4000-8000-000000000006",false,3,"ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad")
  v.start(token)
  v.store(listOf(media))
  v.dir.mkdirs()
  v.file(media).writeText("abc")
  ctx.getSharedPreferences("display",0).edit().putInt("lang",1).commit()
 }
 @Test fun afterUpdate(){
  val v=Vault(ctx)
  try{
   assertEquals(2,ctx.packageManager.getPackageInfo(ctx.packageName,0).versionCode)
   assertEquals(1,ctx.getSharedPreferences("display",0).getInt("lang",-1))
   assertTrue(v.restore().startsWith("local-ci."))
   val item=v.local().single()
   assertEquals("abc",v.file(item).readText())
   assertTrue(runCatching{validateApk(ctx,File(ctx.filesDir,"next.apk"),2)}.isFailure)
  }finally{v.clear();File(ctx.filesDir,"next.apk").delete()}
 }
}