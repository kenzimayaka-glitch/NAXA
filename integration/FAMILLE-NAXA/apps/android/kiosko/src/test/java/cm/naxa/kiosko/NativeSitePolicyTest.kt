package cm.naxa.kiosko
import org.junit.Test
import org.junit.Assert.*
class NativeSitePolicyTest {
 private fun u(n:Int)="11111111-1111-4111-8111-"+n.toString().padStart(12,'0')
 @Test fun onlyReadableAndExactActor(){
  val s=TreasuryScope(u(1),u(2),u(3),u(4))
  val a=AuthorizedSite(s,"Site",true,true)
  assertEquals(listOf(a),NativeSitePolicy.authorized(u(2),u(4),listOf(a,AuthorizedSite(s.copy(siteId=u(5)),"Write only",false,true))))
  try{NativeSitePolicy.authorized(u(2),u(4),listOf(a.copy(scope=s.copy(userId=u(9)))));fail("foreign actor")}catch(e:IllegalArgumentException){}
  try{NativeSitePolicy.authorized(u(2),u(4),listOf(a,a));fail("duplicate")}catch(e:IllegalArgumentException){}
 }
 @Test fun changedGrantsNeverRetainFormerSiteOrElevateReadOnly(){
  val s=TreasuryScope(u(1),u(2),u(3),u(4))
  val former=AuthorizedSite(s,"Former",true,true)
  val now=AuthorizedSite(s.copy(siteId=u(5)),"Current",true,false)
  assertEquals(listOf(former),NativeSitePolicy.authorized(u(2),u(4),listOf(former)))
  assertEquals(listOf(now),NativeSitePolicy.authorized(u(2),u(4),listOf(now)))
  assertFalse(NativeSitePolicy.authorized(u(2),u(4),listOf(now)).single().canWrite)
  assertTrue(NativeSitePolicy.authorized(u(2),u(4),emptyList()).isEmpty())
  try{NativeSitePolicy.authorized(u(2),u(4),listOf(now.copy(scope=now.scope.copy(appId=u(6)))));fail("foreign product")}catch(e:IllegalArgumentException){}
 }
}
