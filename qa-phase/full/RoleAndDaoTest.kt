package cm.naxa.naxaservices

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import cm.naxa.naxaservices.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoleAndDaoTest {
 @Test fun checkRoutesAndSeparateLocalData()=runBlocking<Unit>(Dispatchers.IO){
  val c=ApplicationProvider.getApplicationContext<Context>()
  val roles=mapOf(
    "promoter" to "CASH STOCK SERVICES REPORTS CUSTOMERS AGENDA WORKSTATIONS CHARGES SUBSCRIPTIONS PRESSING BILLING",
    "network_manager" to "CASH STOCK SERVICES REPORTS CUSTOMERS AGENDA WORKSTATIONS PRESSING BILLING",
    "site_manager" to "CASH STOCK SERVICES REPORTS CUSTOMERS AGENDA WORKSTATIONS PRESSING BILLING",
    "workstation_manager" to "",
    "cashier" to "CASH REPORTS CUSTOMERS BILLING",
    "receptionist" to "CUSTOMERS AGENDA PRESSING",
    "hair_stylist" to "SERVICES CUSTOMERS AGENDA",
    "pressing_operator" to "PRESSING CUSTOMERS",
    "stock_manager" to "STOCK",
    "accountant" to "REPORTS BILLING"
  )
  val db=Room.inMemoryDatabaseBuilder(c,NsServicesDatabase::class.java).build()
  try{
    val dao=db.naxaServicesDao()
    var seq=0L
    for(org in listOf("A","B"))for((role,allowed)in roles){
     for(route in roles.getValue("promoter").split(" ")){
      check(canAccessConfiguredRoute(AppRoute.valueOf(route),role,"pressing")==allowed.split(" ").contains(route))
     }
     check(canAccessConfiguredRoute(AppRoute.HELP,role,"pressing"))
     check(!canAccessConfiguredRoute(AppRoute.PRESSING,role,"coiffure"))
     for(site in 1..2)for(post in 1..2){
      val id="$org/$site/$post/$role"
      dao.insertAppointment(LocalAppointment(id,org,site.toString(),post.toString(),"private","service",role,10L,20L,0L,actorMemberId=role,createdAtMillis=1L))
      dao.insertPressingOrder(LocalPressingOrder(id,org,site.toString(),post.toString(),id,"private","private","private",500L,0L,42L,
         actorMemberId=role,createdAtMillis=1L,updatedAtMillis=1L))
     }
     for(device in 1..2)dao.insertOutboxEvent(LocalOutboxEvent(eventId="$org/$role/$device",orgId=org,
      aggregateType="customer",aggregateId="customer",actionCode="customer.created",payloadJson="{}",deviceSequence=seq.also { seq+=1 }+1L,
      createdAtEpochMs=1L,ownerMemberId=role,ownerDeviceId=device.toString()))
    }
    for(org in listOf("A","B"))for(role in roles.keys){
     for(site in 1..2)for(post in 1..2){
      val tickets=dao.observeWorkstationPressingTickets(org,site.toString(),post.toString()).first()
      check(tickets.size==10&&tickets.map{it.id}.toSet()==roles.keys.map{"$org/$site/$post/$it"}.toSet())
      check(!tickets.toString().contains("private"))
      val a=dao.observeAssignedWorkstationAppointments(org,site.toString(),post.toString(),role).first()
      check(a.map{it.id}==listOf("$org/$site/$post/$role"))
      check(!a.toString().contains("private"))
     }
     for(device in 1..2){
      check(dao.loadOwnedRetryableOutboxEvents(org,role,device.toString()).map{it.eventId}==listOf("$org/$role/$device"))
      check(dao.observeOwnedPendingOutboxCount(org,role,device.toString()).first().toLong()==1L)
     }
    }
  }finally{db.close()}
 }
}
