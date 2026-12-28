package cm.naxa.naxaservices
import cm.naxa.naxaservices.data.ServiceCard as Card
import org.junit.Assert.*
import org.junit.Test
import cm.naxa.naxaservices.data.*
import cm.naxa.naxaservices.auth.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[26,35],application=android.app.Application::class)
class ServicesRetentionTest {
    private val id = "312aee41-04f1-47e2-b24d-19ec2084be46"

    private fun frame(value:String):android.graphics.Bitmap{
        val code=com.google.zxing.qrcode.QRCodeWriter().encode(value,com.google.zxing.BarcodeFormat.QR_CODE,192,192)
        return android.graphics.Bitmap.createBitmap(IntArray(192*192){ if(code[it%192,it/192])android.graphics.Color.BLACK else android.graphics.Color.WHITE },192,192,android.graphics.Bitmap.Config.ARGB_8888)
    }

    @Test fun differentCodes(){
        assertNull(cardFrame(frame("NSJ1:"+id)))
        assertNull(cardFrame(frame("NSC1:"+id),id))
        assertNull(cardFrame(frame("NSJ1:"+id),UUID.randomUUID().toString()))
        assertEquals(id,cardFrame(frame("NSJ1:"+id),id))
    }
    @Test fun cadence(){
        val t=java.time.Instant.parse("2026-12-29T10:00:00Z").toEpochMilli()
        val day=ReturnSignals.DAY
        assertNull(ReturnSignals.cadence(listOf(t,t+100)))
        assertTrue(ReturnSignals.due(listOf(t-20*day,t-10*day),t))
        assertFalse(ReturnSignals.due(listOf(t-20*day,t-10*day),t-1))
        assertFalse(ReturnSignals.canSimulate(t,t-100))
        assertFalse(ReturnSignals.canSimulate(t+12*3600000,null))
    }
    @Test fun retentionCycle() {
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

                repo.ensureDefaultLoyaltyPrograms(org,"pressing")
                val p=requireNotNull(repo.dao.findLoyaltyProgram(org,"pressing","points"))
                assertTrue(runCatching{repo.enrollCard(session,site,p,false)}.isFailure)
                val who=repo.enrollCard(session,site,p,true)
                assertFalse(who.contactConsent)
                val t=java.time.Instant.parse("2027-12-29T10:00:00Z").toEpochMilli()
                suspend fun record(k:String,v:String,ch:String="card")=repo.retention(session,site,p,who.id,k,v,ch,t)
                suspend fun rows()=repo.dao.retentionJournal(org,site,p.id,who.id)
                assertEquals(1,rows().size)
                assertTrue(runCatching {repo.retention(session,uuid(),p,who.id,"member","yes")}.isFailure)
                assertTrue(runCatching {repo.retention(session.copy(account=account.copy(roleCode="employee")),site,p,who.id,"member","yes")}.isFailure)
                assertTrue(runCatching {record("draft",id)}.isFailure)
                val credits=(1..2).map { n->
                    val sale=LocalSale(uuid(),org,site,uuid(),"S0"+n,"Test",1000,"cash","confirmed",actor,1L)
                    repo.dao.insertSale(sale)
                    val event=repo.recordLoyaltyActivity(p,site,who.id,"sale:"+sale.id,session,true).first()
                    repo.dao.upsertRemoteLoyaltyEvent(event.copy(createdAtMillis=t-(3-n)*7*ReturnSignals.DAY))
                    val q=repo.dao.loadRetryableOutboxEvents(org).single{it.aggregateId==event.id}
                    assertEquals(n-1,repo.dao.validVisits(org,site,p.id,who.id).size)
                    repo.dao.markOutboxEventSynced(q.eventId,org,uuid())
                    event.id
                }
                val last=credits.last()
                record("reminder","verbal")
                record("reminder","verbal")
                assertEquals(1,rows().count{it.kind=="reminder"})
                assertTrue(runCatching{record("draft",last,"sms")}.isFailure)
                record("draft",last)
                record("reminder","no")
                assertTrue(runCatching{record("simulation",last)}.isFailure)
                record("reminder","explicit")
                assertTrue(runCatching{record("simulation",last)}.isFailure)
                record("draft",last)
                val attempts=(1..2).map{async(Dispatchers.IO){runCatching{record("simulation",last)}.isSuccess}}.awaitAll()
                assertEquals(1,attempts.count{it})
                assertEquals(1,rows().count{it.kind=="simulation"})
                record("feedback","low")
                record("member","no")
                assertTrue(runCatching{record("reminder","verbal")}.isFailure)
                assertTrue(repo.dao.retentionJournal(org,uuid(),p.id,who.id).isEmpty())
            }
        }finally{db.close()}
    }

    @Test fun appointments(){
        fun row(start:Long,end:Long,point:String="s",staff:String="a",status:String="confirmed")=
            LocalAppointment(UUID.randomUUID().toString(),"o",point,"post","Test","Test",staff,start,end,0,status,"a",1)
        val pair=listOf(row(100,200),row(400,500))
        assertEquals(200L to 400L,RetentionStats.gap(pair,"o","s",1))
        assertNull(RetentionStats.gap(pair,"o","other",1))
        assertNull(RetentionStats.gap(pair+row(280,350,staff="b",status="booked"),"o","s",1))
        assertNull(RetentionStats.gap(pair,"o","s",200))
    }
    @Test fun cohorts(){
        fun visit(id:String,who:String,day:Long)=LocalLoyaltyEvent(id,"o","s","p",who,"activity",1000,1,null,null,null,"Test","a",day*ReturnSignals.DAY)
        val v=listOf(visit("1","a",1),visit("1","a",1),visit("2","a",21),visit("3","b",11),visit("4","c",49))
        assertEquals(1 to 2,RetentionStats.cohort(v,30,50*ReturnSignals.DAY))
        assertNull(RetentionStats.cohort(v,60,50*ReturnSignals.DAY))
    }

    @Test fun migrationReopen(){
        val app=org.robolectric.RuntimeEnvironment.getApplication()
        val file="services-synthetic-"+UUID.randomUUID().toString()
        fun open()=androidx.room.Room.databaseBuilder(app,NsServicesDatabase::class.java,file).allowMainThreadQueries().addMigrations(NS_SERVICES_MIGRATION_17_18).build()
        try{
            val org="org"
            val site="site"
            val first=open()
            val who=try{runBlocking{
                NaxaServicesLocalRepository(first).createLocalCustomer(org,site,"Synthetic","","",false)
            }}finally{first.close()}
            android.database.sqlite.SQLiteDatabase.openDatabase(app.getDatabasePath(file).path,null,android.database.sqlite.SQLiteDatabase.OPEN_READWRITE).use{
                it.execSQL("DROP TABLE ns_retention_local")
                it.version=17
            }
            val second=open()
            try{runBlocking {
                val dao=second.naxaServicesDao()
                assertEquals(who,dao.findCustomer(who.id,org,site))
                assertTrue(dao.retentionJournal(org,site,"p",who.id).isEmpty())
                dao.appendRetention(RetentionEntry(org=org,site=site,program="p",holder=who.id,kind="member",channel="card",value="no",actor="a",version=1,atMs=1))
            }}finally{second.close()}
            val third=open()
            try{runBlocking{
                assertEquals("no",third.naxaServicesDao().retentionJournal(org,site,"p",who.id).single().value)
            }}finally{third.close()}
        }finally{app.deleteDatabase(file)}
    }
}
