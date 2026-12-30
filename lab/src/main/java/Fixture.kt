package cm.naxa.mynaxa
import org.json.JSONObject
class MainActivity: android.app.Activity()
internal class StaffApi {
    val expiresAt = 0L
    fun notice(body: JSONObject) = JSONObject()
}
object StaffLanguage { val arabic=false }
fun Boolean.copyIn(fr:String,en:String,ar:String):String = if(this) en else fr
internal enum class DeskPage { ACCESS,SCOPE,ACCOUNTS,METRICS,REPORTS,TICKETS,SUBS,PORTFOLIO,MATCH }
internal fun staffPages(role:String) = if(role=="support") listOf(DeskPage.TICKETS) else listOf(DeskPage.MATCH)
