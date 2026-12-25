package cm.naxa.tv

import kotlinx.coroutines.*
import org.json.JSONObject
import java.util.UUID

interface StagePeer {
 suspend fun offer(withVideo:Boolean):String
 suspend fun answer(sdp:String)
 fun transmit()
 fun healthy():Boolean
 fun stop()
}
data class StageReply(val ticket:String,val sdp:String?=null)
interface StageRemote {
 suspend fun current():StageEntry?
 suspend fun publish(data:String):String
 suspend fun poll():StageReply
 suspend fun leave(ticket:String)
}
class StudioSignal(private val token:String,roomId:String):StageRemote {
 private val room=UUID.fromString(roomId).toString()
 private var guest:String?=null
 override suspend fun current()=withContext(Dispatchers.IO){Api.queue(token)[room]}
 private fun action(name:String)=JSONObject().put("p_room",room).put("p_guest",checkNotNull(guest)).put("p_action",name)
 private fun signal(body:JSONObject)=Api.request("/rest/v1/rpc/tv_signal",body,token)
 override suspend fun publish(data:String):String=withContext(Dispatchers.IO){
  val user=JSONObject(Api.request("/auth/v1/user",token=token))
  guest=UUID.fromString(user.getString("id")).toString()
  JSONObject(signal(action("offer").put("p_data",data))).getString("ticket")
 }
 override suspend fun poll():StageReply=withContext(Dispatchers.IO){
  val value=JSONObject(signal(action("response")))
  StageReply(value.getString("ticket"),value.optString("sdp").takeUnless{value.isNull("sdp")||it.isBlank()})
 }
 override suspend fun leave(ticket:String){
  withContext(Dispatchers.IO){signal(action("leave").put("p_ticket",ticket))}
 }
}
fun StageEntry?.allows(video:Boolean)=this!=null&&state=="live"&&accepted&&!muted&&this.video==video

/** All transitions run on the UI dispatcher. Closing is synchronous even during a pending HTTP read. */
class StageConnection(private val remote:StageRemote,private val peer:StagePeer,private val video:Boolean){
 private var stopped=false
 private var started=false
 fun close(){if(!stopped){stopped=true;peer.stop()}}
 private suspend fun confirm(){
  currentCoroutineContext().ensureActive()
  check(!stopped&&peer.healthy()&&remote.current().allows(video))
  currentCoroutineContext().ensureActive()
  check(!stopped&&peer.healthy())
 }
 suspend fun run(pollMs:Long=1200,onAir:()->Unit){
  check(!started&&!stopped)
  started=true
  var ticket:String?=null
  try{
   confirm()
   val offer=peer.offer(video)
   confirm()
   // Preserve a late offer receipt solely to retire that ticket, never to resume capture.
   withContext(NonCancellable){ticket=remote.publish(offer)}
   val expected=checkNotNull(ticket).also{check(it.isNotBlank()&&it!="null")}
   for(i in 1..25){
    delay(pollMs)
    confirm()
    val reply=remote.poll()
    check(reply.ticket==expected)
    val sdp=reply.sdp?:continue
    check(sdp.isNotBlank())
    confirm()
    peer.answer(sdp)
    confirm()
    peer.transmit()
    onAir()
    while(!stopped){
     delay(pollMs)
     confirm()
    }
    return
   }
   error("STUDIO_TIMEOUT")
  }finally{
   close()
   ticket?.takeIf{it.isNotBlank()&&it!="null"}?.let{receipt->
    withContext(NonCancellable){runCatching{remote.leave(receipt)}}
   }
  }
 }
}
