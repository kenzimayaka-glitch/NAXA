package cm.naxa.logistics
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import org.junit.Assert.*
class RecoveryTest{
 @Test fun encryptedRecovery(){
  val ctx=InstrumentationRegistry.getInstrumentation().targetContext
  val v=listOf("Douala","Yaoundé","Matin","Fret","10","Quai 2","Dépôt 3","Textile")
  val vault=Vault(ctx)
  vault.save(listOf(v.take(5)))
  val old=Vault(ctx).read()
  assertEquals(v.take(5),old.single().take(5))
  val rows=revision(old,v,old.single()[labels.size],"T1")
  vault.save(rows)
  ActivityScenario.launch(MainActivity::class.java).use{it.recreate()}
  assertEquals(rows,Vault(ctx).read())
 }

 @Test fun linkedRecovery(){
  val ctx=InstrumentationRegistry.getInstrumentation().targetContext
  val rows=revision(emptyList(),listOf("Douala","Yaoundé","Matin","Fret","10","Quai 2","Dépôt 3","Textile"),null,"T1")
  val first=attach(rows,rows.first(),listOf("Centre","Grille V2","1000","50","200","0","2099-01-02"),emptyList())
  Vault(ctx).save(rows)
  Vault(ctx).related().save(first)
  ActivityScenario.launch(MainActivity::class.java).use{it.recreate()}
  assertEquals(first,Vault(ctx).related().read())
  assertEquals(rows,Vault(ctx).read())
 }
}