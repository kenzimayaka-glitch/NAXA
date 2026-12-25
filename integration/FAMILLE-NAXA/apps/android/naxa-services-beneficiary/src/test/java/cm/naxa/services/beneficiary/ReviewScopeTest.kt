package cm.naxa.services.beneficiary
import org.junit.Assert.*
import org.junit.Test
class ReviewScopeTest {
 private val a=ReviewScope("u","d","mtn_momo")
 @Test fun scopedPendingReviewOnly(){
  assertTrue(a.mayReject(a.copy(),"review","test",2,2))
  for(s in listOf("matched","pending","rejected",null)) assertFalse(a.mayReject(a,s,"test",2,2))
  assertFalse(a.mayReject(a,"review","",2,2))
 }
 @Test fun accountOrDeviceChangeDropsReview(){
  for(b in listOf(null,a.copy(account="b"),a.copy(device="x"),a.copy(channel="orange_money"))) assertFalse(a.mayReject(b,"review","test",2,2))
 }
 @Test fun staleDialogCannotRepeatRejection(){assertFalse(a.mayReject(a,"review","test",2,3))}
}
