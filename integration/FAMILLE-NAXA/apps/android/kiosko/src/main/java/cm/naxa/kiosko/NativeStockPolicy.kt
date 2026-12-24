package cm.naxa.kiosko

private const val MaxStockNumber=9007199254740991L
private val stockUuid=Regex("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$")

/** Command from a scoped, freshly read product. Keep eventId on any explicit retry. */
data class NativeStockCommand(
 val eventId:String,val productId:String,val kind:String,val supplierId:String?,
 val quantity:Long,val unit:Long,val expectedVersion:Long,val priorStock:Long
){
 internal fun valid():Boolean=stockUuid.matches(eventId)&&stockUuid.matches(productId)&&
  ((kind=="receive"&&supplierId?.let(stockUuid::matches)==true)||(kind=="sale"&&supplierId==null))&&
  quantity in 1L..1000000L&&unit in 0L..MaxStockNumber&&unit<=MaxStockNumber/quantity&&
  expectedVersion in 0L until MaxStockNumber&&priorStock in 0L..MaxStockNumber&&
  (if(kind=="receive")priorStock<=MaxStockNumber-quantity else priorStock>=quantity)
 internal fun expectedStock()=if(kind=="receive")priorStock+quantity else priorStock-quantity
}
data class NativeStockReadback(val productId:String,val stock:Long,val version:Long)
internal object NativeStockPolicy {
 private fun number(v:Any?):Long?=when(v){is Int->v.toLong();is Long->v;else->null}
 fun accepts(s:TreasuryScope,c:NativeStockCommand,row:Map<String,Any?>):Boolean=
  c.valid()&&row["org_id"]==s.orgId&&row["app_id"]==s.appId&&row["site_id"]==s.siteId&&
  row["actor"]==s.userId&&row["event_id"]==c.eventId&&row["product_id"]==c.productId&&row["kind"]==c.kind&&
  row.containsKey("supplier_id")&&row["supplier_id"]==c.supplierId&&
  number(row["quantity"])==c.quantity&&number(row["unit_amount"])==c.unit&&number(row["total"])==c.quantity*c.unit&&
  number(row["expected_version"])==c.expectedVersion&&number(row["result_version"])==c.expectedVersion+1&&
  number(row["stock_after"])==c.expectedStock()
 fun rereadConfirmed(c:NativeStockCommand,p:NativeStockReadback)=
  c.valid()&&p.productId==c.productId&&p.stock==c.expectedStock()&&p.version==c.expectedVersion+1
}
