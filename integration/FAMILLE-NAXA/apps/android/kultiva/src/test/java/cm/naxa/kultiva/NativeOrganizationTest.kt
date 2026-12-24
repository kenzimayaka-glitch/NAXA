package cm.naxa.kultiva
import org.junit.Test
import org.junit.Assert.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
class NativeOrganizationTest {
 private fun seed()=FarmState(farms=listOf(FarmRecord("f","F","cooperative"),FarmRecord("g","G","individual")))
 private fun step(s:FarmState,c:FarmCommand)=Agriculture.apply(s,c).state!!
 @Test fun membershipAndPledge(){
  var s=step(seed(),FarmCommand("a","org.group.create","f","c",name="Coop",studioValue=1))
  val m=FarmCommand("b","org.member.add","f","m",plotId="c",name="A",reference="R")
  s=step(s,m);assertTrue(Agriculture.apply(s,m).duplicate)
  s=step(s,FarmCommand("p","org.pledge.create","f","p",plotId="m",name="Semences",date="2026-12-10",studioValue=2000))
  s=step(s,FarmCommand("s","org.member.suspend","f","m",date="2026-12-09",reference="R",expectedVersion=1))
  s=step(s,m.copy(id="b2",entityId="m2",name="B"))
  assertNull(Agriculture.apply(s,FarmCommand("r","org.member.restore","f","m",date="2026-12-10",reference="R",expectedVersion=2)).state)
  s=step(s,FarmCommand("pc","org.pledge.cancel","f","p",reference="R",expectedVersion=1))
  assertEquals("0",NativeOrganization.pledged(s,"f","c"))
  assertEquals(s,Json.decodeFromString<FarmState>(Json.encodeToString(s)))
 }
 @Test fun bookingOverlapAndMaintenance(){
  var s=step(seed(),FarmCommand("e","org.equipment.create","f","e",name="Tracteur",reference="R"))
  val r=FarmCommand("b","org.equipment.reserve","f","b",plotId="e",name="A",date="2026-12-09",crop="2026-12-10")
  s=step(s,r);assertNull(Agriculture.apply(s,r.copy(id="x",entityId="x")).state)
  assertNull(Agriculture.apply(s,r.copy(id="y",entityId="y",farmId="g")).state)
  val hold=FarmCommand("h","org.equipment.hold","f","e",reference="R",expectedVersion=1)
  assertNull(Agriculture.apply(s,hold).state)
  s=step(s,FarmCommand("ret","org.equipment.complete","f","b",reference="R",expectedVersion=1))
  s=step(s,hold);assertTrue(s.nativeEquipment.single().maintenance);assertNull(Agriculture.apply(s,r.copy(id="z",entityId="z")).state)
 }
 @Test fun membershipChangeIsLimitedToSelectedSiteAndCurrentVersion(){
  var s=step(seed(),FarmCommand("scope-1","org.group.create","f","first",name="Premier site",studioValue=2))
  s=step(s,FarmCommand("scope-2","org.group.create","g","second",name="Second site",studioValue=2))
  s=step(s,FarmCommand("scope-3","org.member.add","f","person-f",plotId="first",name="A",reference="REF"))
  s=step(s,FarmCommand("scope-4","org.member.add","g","person-g",plotId="second",name="B",reference="REF"))
  val suspension=FarmCommand("scope-5","org.member.suspend","f","person-f",date="2026-12-09",reference="REF",expectedVersion=1)
  assertNull(Agriculture.apply(s,suspension.copy(id="foreign",farmId="g")).state)
  s=step(s,suspension)
  assertFalse(s.nativeMembers.single{it.id=="person-f"}.active)
  assertTrue(s.nativeMembers.single{it.id=="person-g"}.active)
  val restore=suspension.copy(id="scope-6",kind="org.member.restore")
  assertNull(Agriculture.apply(s,restore).state)
  val restored=step(s,restore.copy(id="scope-7",expectedVersion=2))
  assertTrue(restored.nativeMembers.single{it.id=="person-f"}.active)
 }
}
