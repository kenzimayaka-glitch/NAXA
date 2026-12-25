package cm.naxa.paymentcompanion

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptureDestinationTest {
    private fun make(u:String="u",r:String="partenaire",p:String?="A",d:String="D",t:String="T",b:String="https://example.invalid")=
        CaptureDestination(u,r,p,d,t,b)
    @Test fun partnerChangesDiscardQueuedEvidence(){
        val target=make()
        assertTrue(target.accepts(make(),true))
        for(other in listOf(null,make("U"),make(p="B"),make(d="X"),make(t="Y"),make(r="pharmacie",p=null),make(b="https://other.invalid")))
            assertFalse(target.accepts(other,true))
    }
    @Test fun withdrawBeforePosting(){
        for(role in listOf("admin","pharmacie","partenaire")){
            val a=make(r=role,p=if(role=="partenaire")"A" else null)
            assertTrue(a.accepts(a,true))
            assertFalse(a.accepts(a,false))
        }
    }
    @Test fun ambiguousOrMissingEnrollmentCannotReceive(){
        for(a in listOf(make(p=null),make(d=""),make(t=""),make(u=""),make(r="client",p=null),make(r="admin"),make(b="http://example.invalid")))
            assertFalse(a.accepts(a,true))
    }
}
