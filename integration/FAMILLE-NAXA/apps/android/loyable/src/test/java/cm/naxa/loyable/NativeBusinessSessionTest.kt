package cm.naxa.loyable

import org.junit.Assert.*
import org.junit.Test

class NativeBusinessSessionTest {
 private val now=1000L
 private val base=NativeSession("member","org","owner",2000L,"synthetic",null,"device",false,true)
 @Test fun qrCannotRemainVisibleAfterRoleOrSessionExpiry(){
  assertTrue(landlordSessionAllowed(base,now))
  assertFalse(landlordSessionAllowed(base,base.expiresAt))
  for(s in listOf(base.copy(role="tenant"),base.copy(legalAccepted=false),base.copy(access=""),
    base.copy(mustChange=true),base.copy(org=""),base.copy(member=""))) assertFalse(landlordSessionAllowed(s,now))
 }
 @Test fun qrIsBoundToFundingAndAddress(){
  val id="12345678-1234-1234-1234-123456789abc"
  val valid=LandlordQrStatus(id,"owner","Immeuble")
  assertNotEquals(valid,LandlordQrStatus(null,"unconfirmed",null))
  assertNotEquals(valid,LandlordQrStatus(id,"naxa",null))
  assertTrue(runCatching{valid.copy(code=id+"?other=1")}.isFailure)
  assertTrue(runCatching{valid.copy(name=" ")}.isFailure)
  assertTrue(runCatching{valid.copy(mode="naxa")}.isFailure)
 }
 @Test fun expiryAndMandatoryActivationFailClosed(){
  assertTrue(nativeBusinessSessionValid(base,now))
  assertFalse(nativeBusinessSessionValid(base.copy(expiresAt=now),now))
  assertFalse(nativeBusinessSessionValid(base.copy(expiresAt=now-1),now))
  assertFalse(nativeBusinessSessionValid(base.copy(mustChange=true),now))
 }
 @Test fun nonOwnerMustCompleteBothOnboardingSteps(){
  for(role in listOf("tenant","support","manager")){
   val s=base.copy(role=role)
   assertFalse(nativeBusinessSessionValid(s,now))
   assertFalse(nativeBusinessSessionValid(s.copy(discoveryCompleted=true),now))
   assertFalse(nativeBusinessSessionValid(s.copy(tourCompleted=true),now))
   assertTrue(nativeBusinessSessionValid(s.copy(discoveryCompleted=true,tourCompleted=true),now))
  }
 }
}
