package cm.naxa.finance
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import org.junit.Assert.*
class RecoveryTest{
 @Test fun encryptedRecovery(){
  val ctx=InstrumentationRegistry.getInstrumentation().targetContext
  val v=listOf("FAC1","601","401","500","500","2026-12-24","Siège","Fournitures")
  val vault=Vault(ctx)
  vault.save(listOf(v.take(5)))
  val old=Vault(ctx).read()
  assertEquals(v.take(5),old.single().take(5))
  val rows=revision(old,v,old.single()[labels.size],"T1")
  vault.save(rows)
  ActivityScenario.launch(MainActivity::class.java).use{it.recreate()}
  assertEquals(rows,Vault(ctx).read())
 }
}