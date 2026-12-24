package cm.naxa.tv
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import org.junit.Assert.*
import android.util.Base64
class VaultDeviceTest {
 @Test fun processReopenAndLogout(){
  val ctx=InstrumentationRegistry.getInstrumentation().targetContext
  val v=Vault(ctx)
  val payload="""{"exp":${System.currentTimeMillis()/1000+180}}"""
  val token="test."+Base64.encodeToString(payload.toByteArray(),Base64.URL_SAFE or Base64.NO_WRAP)+".fixture"
  val p=Programme("Fixture","replay","https://example.invalid",System.currentTimeMillis()+60000,"00000000-0000-4000-8000-000000000001",false,3,"a".repeat(64))
  try{
   v.start(token);v.store(listOf(p));v.dir.mkdirs();v.file(p).writeText("abc")
   val next=Vault(ctx)
   assertEquals(token,next.restore())
   assertEquals(listOf(p),next.local())
   next.store(listOf(p.copy(until=1)))
   assertTrue(next.local().isEmpty())
  }finally{v.clear()}
  assertFalse(v.file(p).exists())
  assertEquals("",Vault(ctx).restore())
 }
}