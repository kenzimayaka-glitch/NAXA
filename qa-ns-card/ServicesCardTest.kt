package cm.naxa.naxaservices
import cm.naxa.naxaservices.data.ServiceCard as Card
import org.junit.Assert.*
import org.junit.Test
import cm.naxa.naxaservices.data.*
import cm.naxa.naxaservices.auth.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[26,35],application=android.app.Application::class)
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
        assertTrue(Card.eligible("picked_up",100,100,"confirmed"))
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

    @Test fun databaseCycle() {
        val db=androidx.room.Room.inMemoryDatabaseBuilder(org.robolectric.RuntimeEnvironment.getApplication(),NsServicesDatabase::class.java).allowMainThreadQueries().build()
        try {
            runBlocking {
                fun uuid()=UUID.randomUUID().toString()
                val org=uuid()
                val site=uuid()
                val actor=uuid()
                val repo=NaxaServicesLocalRepository(db,LocalQueueOwner(org,actor,uuid()))
                val account=AuthAccount(actor,"Test","promoter",org,"Test","solo","fr",listOf(site),emptyList(),"pressing")
                val session=AuthSession("","",0,false,account)
                val who=repo.createLocalCustomer(org,site,"NS-"+uuid().take(12),"","",false)
                assertFalse(who.contactConsent)
                assertEquals("",who.phoneContact)
                repo.ensureDefaultLoyaltyPrograms(org,"pressing")
                val program=requireNotNull(repo.dao.findLoyaltyProgram(org,"pressing","points"))
                val sale=LocalSale(uuid(),org,site,uuid(),"S01","Test",program.unitAmountXaf*program.targetValue,"cash","pending",actor,1L)
                repo.dao.insertSale(sale)
                suspend fun earn(s:AuthSession=session,ok:Boolean=true)=repo.recordLoyaltyActivity(program,site,who.id,"sale:"+sale.id,s,ok)
                assertTrue(runCatching{earn()}.isFailure)
                repo.dao.updateSale(sale.copy(status="confirmed"))
                assertTrue(runCatching{earn(ok=false)}.isFailure)
                assertTrue(runCatching{earn(session.copy(account=account.copy(roleCode="employee")))}.isFailure)
                assertTrue(runCatching{earn(session.copy(account=account.copy(activeSiteIds=emptyList())))}.isFailure)
                val total=repo.dao.cardTotal(org,site,program.id,who.id,0L)
                assertEquals(0L,total.first())
                val events=earn()
                assertEquals(2,events.size)
                assertTrue(runCatching{earn()}.isFailure)
                assertEquals(program.targetValue,total.first())
                assertEquals(0L,repo.dao.cardTotal(org,uuid(),program.id,who.id,0L).first())
                val reward=events.last()
                assertTrue(runCatching{repo.redeemLoyaltyReward(reward,actor)}.isFailure)
                val queued=repo.dao.loadRetryableOutboxEvents(org).single{it.actionCode=="loyalty_activity.recorded"}
                assertEquals(events.first().id,queued.aggregateId)
                repo.dao.markOutboxEventSynced(queued.eventId,org,uuid())
                assertTrue(repo.redeemLoyaltyReward(reward,actor))
                assertTrue(runCatching{repo.redeemLoyaltyReward(reward,actor)}.isFailure)
                assertEquals(1,repo.dao.loadRetryableOutboxEvents(org).count{it.actionCode=="loyalty_reward.redeemed"})
            }
        } finally {db.close()}
    }
}
