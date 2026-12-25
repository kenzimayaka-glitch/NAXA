package cm.naxa.bootik

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import cm.naxa.bootik.data.BootikLocalDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

@RunWith(AndroidJUnit4::class)
class CashInterruptionTest {
 private fun id()=UUID.randomUUID().toString()
 private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
 private val dbName="bootik-retry-"+id()+".db"
 private fun open()=Room.databaseBuilder(context,BootikLocalDatabase::class.java,dbName).build()
 private val site=id()
 private val other=id()
 private val cashier=BootikSession("fixture",id(),id(),"staff",
  listOf(BootikSite(site,"A"),BootikSite(other,"B")),Long.MAX_VALUE,scopeStamp="a".repeat(32))
 private val activity=id()
 private val till=id()
 private val item=id()
 private val checkout=id()
 private fun sale(quantity:Int=2)=JSONObject()
  .put("activity_id",activity).put("session_id",till).put("kind","checkout")
  .put("request_id",checkout).put("tender_fcfa",2000).put("customer_id",JSONObject.NULL)
  .put("lines",JSONArray().put(JSONObject().put("item_id",item).put("unit_code","piece")
   .put("quantity",quantity).put("unit_price_fcfa",800)))
 private fun reply(body:JSONObject,result:JSONObject)=JSONObject()
  .put("app_id","BOOTIK").put("organization_id",cashier.organization).put("member_id",cashier.member)
  .put("site_id",site).put("action",body.getString("action")).put("state","acknowledged").put("result",result)
 private fun confirmed(body:JSONObject)=reply(body,JSONObject().put("checkout_id",checkout).put("change_fcfa",400))

 @Test fun reopenRecoverAndRereadWithoutResubmittingConfirmedSale()=runBlocking {
  var db=open()
  try{
   var online=true
   val writes=mutableListOf<String>()
   val ledger=mutableSetOf<String>()
   val reads=mutableListOf<String>()
   val query=JSONObject().put("activity_id",activity)
   fun api()=BootikApi("https://fixture.invalid",offlineDao=db.scoped(),networkAvailable={online},
    fixtureRequest={path,body,token->
     assertTrue(online)
     assertEquals("operation",path)
     assertEquals(cashier.token,token)
     assertEquals(site,body.getString("site_id"))
     when(val action=body.getString("action")){
      "cash-state"->{
       reads.add(action)
       val session=JSONObject().put("id",till).put("theoretical_fcfa",5000+ledger.size*1600)
       reply(body,JSONObject().put("sessions",JSONArray().put(session)).put("registers",JSONArray()))
      }
      "stock-health"->{
       reads.add(action)
       val alert=JSONObject().put("item_id",item).put("state","open").put("available",3-ledger.size*2)
       reply(body,JSONObject().put("items",JSONArray().put(alert)))
      }
      "cash-action"->{
       val payload=body.getJSONObject("payload")
       assertEquals(sale().toString(),payload.toString())
       val key=payload.getString("request_id")
       writes.add(key)
       ledger.add(key)
       when(writes.size){
        1->throw IOException("Reply lost after fixture commit")
        2->confirmed(body).put("site_id",other)
        3->confirmed(body)
        else->error("Unexpected network replay")
       }
      }
      else->error("Unexpected operation")
     }
    })
   var client=api()
   suspend fun balance()=client.operation(cashier,site,"cash-state",query)
    .getJSONArray("sessions").getJSONObject(0).getInt("theoretical_fcfa")
   suspend fun alert()=client.operation(cashier,site,"stock-health",JSONObject())
    .getJSONArray("items").getJSONObject(0)
   suspend fun state()=db.scoped().events(cashier.organization,cashier.member,site).single().state
   assertEquals(5000,balance())
   assertEquals(3,alert().getInt("available"))
   val lost=runCatching{client.operation(cashier,site,"cash-action",sale())}.exceptionOrNull()
   assertEquals("CASH_RECOVERY_PENDING",lost?.message)
   assertEquals("queued",state())
   db.close()
   online=false
   db=open()
   client=api()
   assertEquals("queued",state())
   assertEquals(5000,balance())
   val saved=alert()
   assertEquals(item,saved.getString("item_id"))
   assertEquals("open",saved.getString("state"))
   assertEquals(3,saved.getInt("available"))
   assertTrue(runCatching{client.operation(cashier,other,"cash-state",query)}.isFailure)
   assertTrue(runCatching{client.operation(cashier.copy(scopeStamp="b".repeat(32)),site,"stock-health",JSONObject())}.isFailure)
   assertEquals(listOf("cash-state","stock-health"),reads)
   online=true
   val scope=BootikSyncScope(client,db.scoped(),cashier,site)
   BootikSync.activate(scope)
   try{
    assertTrue(runCatching{BootikSync.flush(scope)}.exceptionOrNull() is IllegalArgumentException)
    assertEquals("queued",state())
    assertEquals(1,BootikSync.flush(scope))
    assertEquals(0,BootikSync.flush(scope))
   }finally{BootikSync.deactivate(scope)}
   assertEquals("acknowledged",state())
   assertEquals(6600,balance())
   assertEquals(1,alert().getInt("available"))
   assertEquals(setOf(checkout),ledger)
   for(connected in listOf(true,false)){
    online=connected
    val duplicate=runCatching{client.operation(cashier,site,"cash-action",sale())}.exceptionOrNull()
    assertEquals(checkout,(duplicate as? BootikCheckoutAcknowledged)?.checkoutId)
    val tampered=runCatching{client.operation(cashier,site,"cash-action",sale(1))}.exceptionOrNull()
    assertTrue(tampered is IllegalArgumentException)
    val changedScope=runCatching{client.operation(cashier.copy(scopeStamp="b".repeat(32)),site,"cash-action",sale())}.exceptionOrNull()
    assertTrue(changedScope is IllegalArgumentException)
   }
   assertEquals(listOf(checkout,checkout,checkout),writes)
   assertEquals("acknowledged",state())
   assertTrue(db.scoped().events(cashier.organization,cashier.member,other).isEmpty())
  }finally{db.close();context.deleteDatabase(dbName)}
 }

 @Test fun simultaneousCheckoutRequestsProduceOneNetworkCall()=runBlocking {
  val db=open()
  try{
   val calls=AtomicInteger()
   val client=BootikApi("https://fixture.invalid",offlineDao=db.scoped(),fixtureRequest={_,body,_->
    calls.incrementAndGet()
    confirmed(body)
   })
   val outcomes=List(2){async(Dispatchers.Default){
    runCatching{client.operation(cashier,site,"cash-action",sale())}
   }}.awaitAll()
   assertEquals(1,calls.get())
   assertEquals(checkout,outcomes.single{it.isSuccess}.getOrThrow().getString("checkout_id"))
   assertEquals(checkout,(outcomes.single{it.isFailure}.exceptionOrNull() as? BootikCheckoutAcknowledged)?.checkoutId)
   assertEquals("acknowledged",db.scoped().events(cashier.organization,cashier.member,site).single().state)
  }finally{db.close();context.deleteDatabase(dbName)}
 }
}
