package cm.naxa.bootik

import kotlinx.coroutines.CancellationException
import org.json.JSONObject

// A confirmed checkout is not a new payment, even if the UI still shows
// the basket it held before the connection dropped. Never invent a receipt.
internal class BootikCheckoutAcknowledged(val checkoutId:String):IllegalStateException("CASH_ALREADY_ACKNOWLEDGED")

// Persist before sending. The scoped outbox can replay the identical server id.
internal object BootikCashRecovery {
 private fun prior(events:List<BootikScopedEvent>,candidate:BootikScopedEvent):BootikScopedEvent? {
  val event=events.firstOrNull{it.eventId==candidate.eventId}?:return null
  require(event.organizationId==candidate.organizationId&&event.memberId==candidate.memberId&&event.siteId==candidate.siteId)
  require(BootikBusinessDraft.fingerprint(event)==BootikBusinessDraft.fingerprint(candidate))
  if(event.state=="acknowledged")throw BootikCheckoutAcknowledged(event.eventId)
  require(event.state=="queued")
  return event
 }

 suspend fun saveOffline(dao:BootikScopedDao,candidate:BootikScopedEvent)=BootikSync.exclusiveOutbox {
  val events=dao.events(candidate.organizationId,candidate.memberId,candidate.siteId)
  if(prior(events,candidate)==null)dao.enqueueBusiness(candidate)
 }

 suspend fun submit(dao:BootikScopedDao,session:BootikSession,site:String,payload:JSONObject,
                    send:suspend (JSONObject)->JSONObject):JSONObject = BootikSync.exclusiveOutbox {
  require(session.permits(site)&&session.scopeStamp.matches(Regex("[0-9a-f]{32}")))
  val action="cash-action"
  val policy=checkNotNull(BootikBusinessDraft.policy(action,payload))
  val draft=JSONObject().put("_bootik_action",action).put("payload",JSONObject(payload.toString())).put("scopeStamp",session.scopeStamp)
  val candidate=BootikScopedEvent(policy.id,session.organization,session.member,site,System.currentTimeMillis(),draft.toString())
  val events=dao.events(session.organization,session.member,site)
  val existing=prior(events,candidate)
  if(events.any{it.eventId!=policy.id&&it.state=="queued"&&JSONObject(it.payload).optString("_bootik_action")==action})
   error("CASH_RECOVERY_PENDING")
  val event=existing?:candidate.also{dao.enqueue(it)}
  try{
   require(session.permits(site))
   val reply=send(JSONObject(event.payload).getJSONObject("payload"))
   val state=BootikBusinessDraft.receipt(event,session,site,reply)
   check(dao.acknowledge(event.eventId,session.organization,session.member,site,state)==1)
   reply.getJSONObject("result")
  }catch(e:CancellationException){throw e}catch(e:Exception){throw IllegalStateException("CASH_RECOVERY_PENDING",e)}
 }
}
