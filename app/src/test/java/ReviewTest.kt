package cm.naxa.collect

import org.junit.Test
import org.junit.Assert.*

class ReviewTest{
 val root=listOf("0","a","t","C1","2026-01-01","Vu","SMS","2026-01-20")
 val promise=listOf("1","a","t","1800","2026-01-31","Oui")
 val blocked=withdrawnClients(withdraw(emptyList(),root))
 @Test fun hideExistingReminderButKeepOriginal(){
  val h=listOf(root,promise)
  assertTrue(decisionSummary(contactView(h,blocked)).contains("Aucun rappel autorisé"))
  assertTrue(decisionSummary(h).contains("Rappel demandé par SMS"))
 }
 @Test fun idempotentAcrossVisits(){
  val first=withdraw(emptyList(),root)
  val other=root.toMutableList().apply{set(1,"b");set(3," c1 ")}
  assertEquals(first,withdraw(first,other))
  assertEquals("Aucun",contactView(listOf(other),blocked).first()[6])
 }
 @Test fun noCrossCustomerEffect(){
  val other=root.toMutableList().apply{set(3,"C12")}
  assertEquals(listOf(other),contactView(listOf(other),blocked))
 }
 @Test fun denyNewReminderButKeepPromise(){
  fun entry(option:String)=checkedEvent(listOf(root),"a",1,listOf("1200","2027-01-02",option),blocked)
  assertTrue(runCatching{entry("Oui")}.isFailure)
  assertEquals("Non",entry("Non")[5])
 }
 @Test fun noSilentReactivation(){
  assertTrue(runCatching{checkedEvent(emptyList(),"b",0,root.drop(3),blocked)}.isFailure)
  assertTrue(runCatching{withdrawnClients(listOf(listOf("1","C1","?")))}.isFailure)
 }
}
