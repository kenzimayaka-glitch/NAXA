package cm.naxa.kiosko

import org.junit.Assert.*
import org.junit.Test

class NativeStockReadbackTest {
 private val event="11111111-1111-4111-8111-111111111111"
 private val product="22222222-2222-4222-8222-222222222222"
 private val supplier="33333333-3333-4333-8333-333333333333"
 private val scope=TreasuryScope("org","app","site","actor")
 private val receive=NativeStockCommand(event,product,"receive",supplier,10,1200,0,0)
 private val receipt=mapOf("org_id" to "org","app_id" to "app","site_id" to "site","actor" to "actor",
  "event_id" to event,"product_id" to product,"kind" to "receive","supplier_id" to supplier,
  "quantity" to 10,"unit_amount" to 1200,"total" to 12000,"expected_version" to 0,"result_version" to 1,"stock_after" to 10)

 @Test fun exactReceiptAndExactProductVersionAreRequired(){
  assertTrue(NativeStockPolicy.accepts(scope,receive,receipt))
  for(key in listOf("org_id","app_id","site_id","actor","event_id","product_id","supplier_id","total","result_version","stock_after")){
   assertFalse(key,NativeStockPolicy.accepts(scope,receive,receipt+(key to "changed")))
  }
  assertTrue(NativeStockPolicy.rereadConfirmed(receive,NativeStockReadback(product,10,1)))
  assertFalse(NativeStockPolicy.rereadConfirmed(receive,NativeStockReadback(product,10,0)))
  assertFalse(NativeStockPolicy.rereadConfirmed(receive,NativeStockReadback(product,10,2)))
  assertFalse(NativeStockPolicy.rereadConfirmed(receive,NativeStockReadback(product,9,1)))
  assertFalse(NativeStockPolicy.rereadConfirmed(receive,NativeStockReadback(supplier,10,1)))
 }

 @Test fun saleRejectsOversellingAndRequiresExplicitNullSupplier(){
  val sale=receive.copy(kind="sale",supplierId=null,quantity=3,unit=2000,expectedVersion=1,priorStock=10)
  val sold=receipt+mapOf("kind" to "sale","supplier_id" to null,"quantity" to 3,"unit_amount" to 2000,
   "total" to 6000,"expected_version" to 1,"result_version" to 2,"stock_after" to 7)
  assertTrue(NativeStockPolicy.accepts(scope,sale,sold))
  assertFalse(NativeStockPolicy.accepts(scope,sale,sold-"supplier_id"))
  assertFalse(sale.copy(quantity=11).valid())
  assertFalse(sale.copy(unit=9007199254740991L).valid())
  assertTrue(NativeStockPolicy.rereadConfirmed(sale,NativeStockReadback(product,7,2)))
 }
}
