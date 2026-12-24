package cm.naxa.bootik

import org.junit.Assert.*
import org.junit.Test

class BootikHistoryTest {
 @Test fun incomingPathsAreReadOnlyAndScoped(){
  val history=BootikHistory("staff","cashier")
  assertFalse(history.enter("finance"))
  assertFalse(history.enter("cash?pay=true"))
  assertTrue(history.enter("cash"))
  history.select("security")
  val saved=listOf("org,A")+history.snapshot()
  val next=BootikHistory("staff","cashier")
  resumeBootikPath(next,"org,B",saved)
  assertEquals("overview",next.tab)
  resumeBootikPath(next,"org,A",saved)
  assertEquals("security",next.stack.last())
  assertTrue(next.enter("cash"))
  assertEquals(listOf("cash"),next.stack)
 }
 @Test fun chartValuesStaySignedAndZeroIsNotMissing(){
  assertEquals(-0.5f,revenueShare((-50).toBigDecimal(),100.toBigDecimal()),0f)
  assertEquals(0f,revenueShare(0.toBigDecimal(),0.toBigDecimal()),0f)
  assertEquals(1f,revenueShare(100.toBigDecimal(),100.toBigDecimal()),0f)
 }
 @Test fun tabsRetainSecondaryPathsAndRejectEscalation(){
  val h=BootikHistory("staff","cashier")
  h.select("cash");h.select("security");h.select("billing")
  h.select("stock");h.select("assistance")
  h.select("cash");h.select("finance")
  assertEquals(listOf("cash","security","billing"),h.stack)
  h.select("billing");assertEquals(3,h.stack.size)
  val restored=BootikHistory("staff","cashier")
  restored.restore(h.snapshot())
  assertEquals(h.stack,restored.stack)
  restored.back();assertEquals("security",restored.stack.last())
  restored.select("stock");assertEquals("assistance",restored.stack.last())
  restored.back();assertEquals("stock",restored.tab)
  restored.back();assertEquals("overview",restored.tab)
 }
 @Test fun restorationCannotInsertRoutesAfterLossOfRights(){
  for(role in listOf("manager","staff","promoteur")){
   val h=BootikHistory(role,null)
   h.restore(listOf(h.tabs.first())+h.tabs.map{it+",unknown"})
   assertEquals(listOf("overview"),h.stack)
  }
 }
 @Test fun allProfilesHaveIndependentValidStacks(){
  for(role in listOf("manager","staff","promoteur"))for(f in BootikAccountCatalog.nativeFunctions.map{it.first}+listOf(null)){
   val h=BootikHistory(role,f)
   for(tab in h.tabs){
    h.select(tab)
    for(item in BootikWorkspacePolicy.secondary(role,f))h.select(item.id)
    assertEquals(tab,h.stack.first())
    assertEquals(h.stack.distinct(),h.stack)
    assertTrue(h.stack.all{BootikWorkspacePolicy.safe(role,it)==it})
   }
  }
 }
}
