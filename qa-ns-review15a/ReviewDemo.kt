package cm.naxa.naxaservices

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import cm.naxa.naxaservices.auth.AuthSession
import cm.naxa.naxaservices.auth.AuthApi
import kotlinx.coroutines.*

internal val servicesSignals=listOf("booking_review","stock_review","margin_review","objectives_review","briefing_review")

@Composable
internal fun ReviewDemo(session:AuthSession) {
    val a=session.account
    if(a.roleCode!="promoter" || a.activeSiteIds.isEmpty() || session.requirePasswordChange) return
    key(a.organizationId,a.memberId,session.deviceId,session.accessToken,a.activeSiteIds) {
        val context=LocalContext.current
        val api=remember(context){AuthApi(context)}
        val scope=rememberCoroutineScope()
        var ask by remember { mutableStateOf(false) }
        var busy by remember { mutableStateOf(false) }
        var tried by remember { mutableStateOf(false) }
        var ranked by remember { mutableStateOf<List<String>?>(null) }
        val labels=listOf(
            localizedArabic("راجع المواعيد","Vérifier les rendez-vous","Review bookings","Ƴeew mbooɗaaji"),
            localizedArabic("تحقق من المخزون","Contrôler les stocks","Check inventory","Ƴeew jawdi"),
            localizedArabic("راجع الهوامش","Examiner les marges","Review margins","Ƴeew riiba"),
            localizedArabic("قارن الأهداف","Comparer les objectifs","Compare targets","Ƴeew faandaare"),
            localizedArabic("حضّر ملخص الفريق","Préparer le point d’équipe","Prepare team briefing","Heblin tonngol"))
        val title=localizedArabic("مثال تجريبي · بيانات وهمية","Exemple de synthèse · Données fictives","Sample briefing · Fictional data","Misal · Bayaanuuji ƴeewndam")
        val button=localizedArabic("جرّب ترتيب الأولويات","Essayer le classement IA","Try AI sorting","Ƴeew doggol IA")
        val note=localizedArabic("للمهنيين البالغين. تُرسل خمسة رموز تجريبية فقط لمرة واحدة. القرار لك.",
            "Réservé aux professionnels adultes. Seuls cinq codes fictifs sont transmis au moteur pour cet essai. Vous gardez la décision.",
            "Adult professionals only. Only five fictional codes go to the model for this trial. You decide.",
            "Ngam mawɓe gollotooɓe. Kode joy tan ngam ƴeewndam. Aan waɗata kuugal.")
        Card(Modifier.fillMaxWidth().testTag("pilot-panel")){
            Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                Text(title,Modifier.semantics{heading()},style=MaterialTheme.typography.titleMedium)
                val state=when{
                    busy->localizedArabic("جارٍ الترتيب","Classement en cours","Sorting","Ina feewne")
                    ranked!=null->localizedArabic("اقتراح تجريبي للمراجعة","Suggestion IA à vérifier","AI suggestion for review","Wasiyanke IA ngam ƴeewtagol")
                    tried->localizedArabic("غير متاح · ترتيب محلي","Pilote indisponible · Ordre local","Pilot unavailable · Local order","IA heɓaaka · Doggol nokkuure")
                    else->localizedArabic("ترتيب محلي","Ordre local","Local order","Doggol nokkuure")
                }
                Text(state,Modifier.testTag("pilot-status").semantics{liveRegion=LiveRegionMode.Polite})
                (ranked?:servicesSignals).forEach { code-> Text("• "+labels[servicesSignals.indexOf(code)]) }
                OutlinedButton(onClick={ask=true},enabled=!busy,modifier=Modifier.heightIn(min=48.dp).testTag("pilot-open")){Text(button)}
                if(ranked!=null)TextButton(onClick={ranked=null;tried=false},modifier=Modifier.heightIn(min=48.dp).testTag("pilot-local")){
                    Text(localizedArabic("العودة إلى الترتيب المحلي","Revenir à l’ordre local","Restore local order","Rutto e doggol nokkuure"))
                }
            }
        }
        if(ask)AlertDialog(onDismissRequest={ask=false},title={Text(title)},text={Text(note)},
            dismissButton={TextButton({ask=false},Modifier.testTag("pilot-cancel")){Text(localizedArabic("إلغاء","Annuler","Cancel","Haaytu"))}},
            confirmButton={TextButton({
                ask=false
                if(!busy){
                    busy=true;ranked=null
                    scope.launch{
                        try{ranked=withTimeoutOrNull(5000){api.sampleReview(session)}}
                        catch(e:CancellationException){throw e}
                        catch(_:Exception){ranked=null}
                        finally{busy=false;tried=true}
                    }
                }
            },Modifier.testTag("pilot-agree")){Text(localizedArabic("أوافق لهذه المرة","Autoriser cet essai","Allow this trial","Jaɓ ƴeewndam"))}})
    }
}
