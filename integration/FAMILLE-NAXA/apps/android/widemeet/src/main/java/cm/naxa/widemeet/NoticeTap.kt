package cm.naxa.widemeet

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import cm.naxa.widemeet.auth.Session
import cm.naxa.widemeet.auth.activeWorkspace
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext
import org.json.JSONObject

internal fun canonicalNoticeId(id:String) =
 id.matches(Regex("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$"))

/** Private activity alias, distinct immutable PendingIntent for each notice. Never pass a room or a session. */
internal fun noticeTapIntent(context:Context,id:String):Intent {
 require(canonicalNoticeId(id))
 return Intent("cm.naxa.widemeet.OPEN_NOTICE")
  .setClassName(context,context.packageName+".NoticeEntry")
  .setData(Uri.parse("widemeet-notice://inbox/"+id))
  .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
}

internal fun noticeFromTap(context:Context,intent:Intent?):String? {
 val id=intent?.data?.lastPathSegment ?: return null
 if(!canonicalNoticeId(id))return null
 return id.takeIf { noticeTapIntent(context,id).filterEquals(intent) }
}

/** No acknowledgement, room membership or change of role is inferred from a notification. */
internal suspend fun resolveTappedMeeting(
 id:String,actor:Session,request:suspend (String,JSONObject,Session)->Any,permitted:()->Boolean
):String? {
 if(!canonicalNoticeId(id))return null
 suspend fun checkAccess() {
  coroutineContext.ensureActive()
  check(permitted() && !actor.requirePasswordChange &&
    activeWorkspace(actor,System.currentTimeMillis(),SystemClock.elapsedRealtime())!=null)
 }
 suspend fun fetch():Pair<String,String>? {
  checkAccess()
  val rows=(request("notices",JSONObject(),actor) as JSONObject).getJSONArray("items")
  checkAccess()
  val hit=(0 until rows.length()).map{rows.getJSONObject(it)}.singleOrNull{it.optString("k")==id} ?: return null
  val kind=hit.optString("kind")
  val ref=hit.optString("ref")
  if(kind!="meeting_reminder" && kind!="invitation")return null
  return if(canonicalNoticeId(ref))kind to ref else null
 }
 return try {
  val initial=fetch() ?: return null
  val latest=fetch() ?: return null
  if(initial==latest)latest.second else null
 }catch(e:CancellationException){throw e}catch(_:Exception){null}
}
