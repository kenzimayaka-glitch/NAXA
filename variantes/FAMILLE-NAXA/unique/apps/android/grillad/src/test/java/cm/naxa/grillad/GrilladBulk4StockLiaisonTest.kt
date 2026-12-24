package cm.naxa.grillad

import org.junit.Assert.*
import org.junit.Test

class GrilladBulk4StockLiaisonTest {
 @Test fun latestCatalogRechecksPriceAndAvailabilityWithoutMutatingBasket(){
  val draft=GrilladBasketDraftState()
  draft.qty["fish"]="2"
  draft.qty["plantain"]="1"
  fun summary(price:Long, stock:Long)=grilladBasketSummary(listOf(
   GrilladBasketDraftLine("fish",price,stock,draft.qty["fish"].orEmpty()),
   GrilladBasketDraftLine("plantain",200,4,draft.qty["plantain"].orEmpty())))
  assertEquals(7200L,summary(3500,2).total)
  assertTrue(summary(3500,2).valid)
  assertFalse(summary(3500,0).valid)
  assertFalse(summary(3500,1).valid)
  assertNull(summary(0,2).total)
  assertEquals(7800L,summary(3800,2).total)
  assertEquals(mapOf("fish" to "2","plantain" to "1"),draft.qty.toMap())
 }
 @Test fun replayedOrForeignAllocationCannotBecomeLocalPreparation(){
  val local=listOf(GrilladPreparationAllocation("fish",1),GrilladPreparationAllocation("plantain",2))
  val allocation=GrilladPreparationGroup("fish",1,2,listOf(GrilladPreparationAllocation("plantain",2)))
  assertEquals(listOf(allocation),grilladPreparationGroups(local,listOf(allocation)))
  assertNull(grilladPreparationGroups(local,listOf(allocation,allocation)))
  assertNull(grilladPreparationGroups(local,listOf(allocation.copy(sides=listOf(GrilladPreparationAllocation("other-catalogue",2))))))
  assertEquals(listOf(allocation),grilladPreparationGroups(local,listOf(allocation)))
 }
}