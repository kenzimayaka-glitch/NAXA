package cm.naxa.naxaservices
import cm.naxa.naxaservices.data.ServiceCard as Card
import org.junit.Assert.*
import org.junit.Test

class ServicesCardTest {
    private val id = "312aee41-04f1-47e2-b24d-19ec2084be46"
    @Test fun identity() {
        assertEquals(id,Card.read(id))
        assertEquals(id,Card.read("NSC1:$id"))
        for (s in listOf("NSC2:$id","https://example.invalid/$id","1-2-3-4-5",id+"x","")) assertNull(Card.read(s))
    }
    @Test fun scope() {
        fun allowed(role:String, site:String="s", ok:Boolean=true)=Card.allowed(role,"o",listOf("s"),site,ok)
        assertTrue(allowed("promoter"))
        for (role in listOf("manager","cashier","employee","")) assertFalse(allowed(role))
        assertFalse(allowed("promoter","other"))
        assertFalse(allowed("promoter","s",false))
    }
    @Test fun completion() {
        assertTrue(Card.eligible("delivered",100,100,"confirmed"))
        for (status in listOf("ready","cancelled","draft","refunded")) assertFalse(Card.eligible(status,100,100,"confirmed"))
        assertFalse(Card.eligible("closed",100,50,"confirmed"))
        assertFalse(Card.eligible("closed",100,100,"pending"))
    }
    @Test fun replay() {
        fun key(org:String="o",site:String="s",p:String="p",type:String="sale")=Card.credit(org,site,p,type+":"+id)
        assertEquals(key(),key())
        for (other in listOf(key("q"),key(site="t"),key(p="r"),key(type="order"))) assertNotEquals(key(),other)
        assertTrue(runCatching { key(type="manual") }.isFailure)
    }
    @Test fun metrics() {
        assertEquals(1L,Card.delta("points",1000,990,10))
        assertEquals(0L,Card.delta("points",1000,990,9))
        assertEquals(1L,Card.delta("visits",1,0,600))
        assertEquals(600L,Card.delta("spend",1,0,600))
        assertTrue(runCatching { Card.delta("points",1,Long.MAX_VALUE,1) }.isFailure)
        assertTrue(runCatching { Card.delta("visits",1,0,0) }.isFailure)
    }
}
