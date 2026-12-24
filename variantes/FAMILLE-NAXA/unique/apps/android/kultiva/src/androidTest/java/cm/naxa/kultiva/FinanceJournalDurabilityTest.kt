package cm.naxa.kultiva

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FinanceJournalDurabilityTest {
 @Test fun declaredFinancePersistsAcrossReopenWithoutCrossingFarmOrAccount()=runBlocking {
   val ctx=InstrumentationRegistry.getInstrumentation().targetContext
   val name="kultiva-finance-"+java.util.UUID.randomUUID()
   var db=Room.databaseBuilder(ctx,KultivaRoom::class.java,name).build()
   try {
     var repo=RoomFarmRepository(db,"finance-one")
     var stored=repo.loadOrImport{FarmState()}
     suspend fun apply(command:FarmCommand) {
       val state=checkNotNull(Agriculture.apply(stored.state,command).state)
       assertTrue(repo.save(stored.revision,state))
       stored=repo.loadOrImport{error("unexpected import")}
     }
     apply(FarmCommand("farm-a","farm.create","a","a",name="Ferme A",structure="individual"))
     apply(FarmCommand("farm-b","farm.create","b","b",name="Ferme B",structure="individual"))
     val record=FarmCommand("invoice","sector.finance.record","a","line",date="2026-12-01",type="income",reference="Facture témoin",studioValue=1800)
     val before=stored
     apply(record)
     assertFalse(repo.save(before.revision,before.state))
     apply(FarmCommand("close","sector.finance.lock","a","line",date="2026-12-02",reference="Clôture témoin",expectedVersion=1))
     db.close()
     db=Room.databaseBuilder(ctx,KultivaRoom::class.java,name).build()
     repo=RoomFarmRepository(db,"finance-one")
     assertEquals(stored,repo.loadOrImport{error("unexpected import")})
     assertTrue(Agriculture.apply(stored.state,record).duplicate)
     assertEquals("1800",NativeSectors.financeTotals(stored.state,"a")["income"])
     assertEquals("0",NativeSectors.financeTotals(stored.state,"b")["income"])
     val entry=stored.state.nativeFinance.single()
     assertTrue(entry.locked)
     assertEquals(2,entry.version)
     assertTrue(RoomFarmRepository(db,"finance-two").loadOrImport{FarmState()}.state.nativeFinance.isEmpty())
   } finally {
     db.close()
     ctx.deleteDatabase(name)
   }
 }
}
