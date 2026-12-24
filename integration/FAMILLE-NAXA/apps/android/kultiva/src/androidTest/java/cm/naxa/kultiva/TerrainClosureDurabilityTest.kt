package cm.naxa.kultiva

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TerrainClosureDurabilityTest {
 @Test fun cycleClosureSurvivesReopenAndRejectsStaleObservationWithoutAffectingAnotherFarm()=runBlocking {
  val ctx=InstrumentationRegistry.getInstrumentation().targetContext
  val name="kultiva-cycle-"+java.util.UUID.randomUUID()
  var db=Room.databaseBuilder(ctx,KultivaRoom::class.java,name).build()
  try {
   var repo=RoomFarmRepository(db,"terrain")
   var snap=repo.loadOrImport{FarmState()}
   suspend fun store(cmd:FarmCommand) {
    val next=checkNotNull(Agriculture.apply(snap.state,cmd).state)
    assertTrue(repo.save(snap.revision,next))
    snap=repo.loadOrImport{error("unexpected import")}
   }
   for (farm in listOf("a","b")) {
    store(FarmCommand("farm-"+farm,"farm.create",farm,farm,name="Site "+farm,structure="individual"))
    store(FarmCommand("plot-"+farm,"plot.create",farm,"p-"+farm,name="Parcelle "+farm,areaM2=100))
    store(FarmCommand("start-"+farm,"cycle.create",farm,"c-"+farm,plotId="p-"+farm,crop="Maïs",date="2026-12-01"))
   }
   val note=FarmCommand("note-a","event.record","a","note-a",cycleId="c-a",type="observation",date="2026-12-02",name="Observation")
   val before=snap
   val competing=checkNotNull(Agriculture.apply(before.state,note).state)
   store(FarmCommand("close-a","cycle.close","a","c-a",date="2026-12-02",expectedVersion=1))
   assertFalse(repo.save(before.revision,competing))
   db.close()
   db=Room.databaseBuilder(ctx,KultivaRoom::class.java,name).build()
   repo=RoomFarmRepository(db,"terrain")
   assertEquals(snap,repo.loadOrImport{error("must not reimport")})
   assertNull(Agriculture.apply(snap.state,note).state)
   assertNull(Agriculture.apply(snap.state,note.copy(farmId="b")).state)
   assertEquals("2026-12-02",snap.state.cycles.single{it.id=="c-a"}.end)
   assertNull(snap.state.cycles.single{it.id=="c-b"}.end)
   store(note.copy(id="note-b",entityId="note-b",farmId="b",cycleId="c-b"))
   assertEquals(1,snap.state.events.size)
  } finally { db.close();ctx.deleteDatabase(name) }
 }
}
