package cm.naxa.naxa360

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import java.time.Instant
import kotlinx.coroutines.delay

// These panels accept only session-specific services from the host. No saved
// instance state, URIs, secret material or cross-session caches.
@Composable internal fun <T:Any> supportRead(revision:Int,read:()->T):T? {
    val current by rememberUpdatedState(read)
    var view by remember(revision) { mutableStateOf(runCatching { read() }.getOrNull()) }
    LaunchedEffect(revision) {
        while(view!=null) {
            delay(1000)
            view=runCatching { current() }.getOrNull()
        }
    }
    return view
}

@Composable internal fun SupportColumn(content:@Composable ColumnScope.()->Unit) {
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement=Arrangement.spacedBy(12.dp),content=content)
}

@Composable internal fun SupportNotice(tag:String,text:String) {
    Text(text,Modifier.testTag(tag).semantics { liveRegion=LiveRegionMode.Polite },
        style=MaterialTheme.typography.bodyMedium)
}

@Composable private fun helpLabel(stage:HelpStage)=when(stage) {
    HelpStage.OPEN -> journeyText("Ouvert","Open","مفتوح")
    HelpStage.ESCALATED -> journeyText("Transmis au support","Escalated","تم التصعيد")
    HelpStage.RESOLVED -> journeyText("Résolu","Resolved","تم الحل")
    HelpStage.REOPENED -> journeyText("Rouvert","Reopened","أعيد فتحه")
}

@Composable internal fun HelpJourneyPanel(
    case:HelpCase,lease:AccessLease,attachment:()->Pair<AttachmentTicket,Instant>?={null},
    consent:(AccountSpace)->Boolean={false}
) {
    key(case,lease) {
        var revision by remember { mutableStateOf(0) }
        var error by remember { mutableStateOf(false) }
        var meeting by remember { mutableStateOf<Boolean?>(null) }
        var link by remember { mutableStateOf<Pair<Int,AttachmentTicket>?>(null) }
        var verified by remember { mutableStateOf<Boolean?>(null) }
        var erase by remember { mutableStateOf<Int?>(null) }
        val status=supportRead(revision) { case.snapshot(lease) }
        val perform:(()->Unit)->Unit={ action ->
            error=runCatching { action() }.isFailure
            revision++
        }
        if(status==null) JourneyDenied() else SupportColumn {
            JourneyHeading(journeyText("Dossier d’assistance","Support case","ملف الدعم"))
            SupportNotice("help-"+status.stage.name,helpLabel(status.stage))
            if(error) SupportNotice("help-denied",journeyText("Action refusée. Vérifiez les droits et la conservation.",
                "Action denied. Check access and retention.","رُفض الإجراء. تحقق من الصلاحيات ومدة الاحتفاظ."))
            if(status.stage==HelpStage.OPEN || status.stage==HelpStage.REOPENED)
                JourneyAction("help-escalate",journeyText("Transmettre au support","Escalate","تصعيد")) {
                    perform { case.move(lease,HelpStage.ESCALATED) }
                }
            if(!status.mine && status.stage!=HelpStage.RESOLVED)
                JourneyAction("help-resolve",journeyText("Marquer résolu","Mark resolved","تحديد كمحلول")) {
                    perform { case.move(lease,HelpStage.RESOLVED) }
                }
            if(status.mine && status.stage==HelpStage.RESOLVED) {
                if(status.rated) SupportNotice("help-rated",journeyText("Réponse enregistrée","Rating saved","تم حفظ التقييم"))
                else {
                    var score by remember { mutableStateOf(0) }
                    Text(journeyText("Satisfaction sur 5","Satisfaction out of 5","الرضا من 5"))
                    Row(Modifier.fillMaxWidth()) {
                        for(n in 1..5) FilterChip(score==n,{score=n},{Text(n.toString())},
                            Modifier.weight(1f).testTag("help-rate-"+n))
                    }
                    JourneyAction("help-survey",journeyText("Valider la note","Save rating","حفظ التقييم"),score>0) {
                        perform { case.rate(lease,score) }
                    }
                }
                JourneyAction("help-reopen",journeyText("Rouvrir","Reopen","إعادة الفتح")) {
                    perform { case.move(lease,HelpStage.REOPENED) }
                }
            }
            JourneyAction("help-meet",journeyText("Vérifier l’accord de réunion","Check meeting consent","التحقق من موافقة الاجتماع")) {
                meeting=runCatching { case.canMeet(lease,consent) }.getOrDefault(false)
            }
            if(meeting==false) SupportNotice("help-no-meeting",journeyText("Réunion refusée sans accord.","No meeting without consent.","لا اجتماع دون موافقة."))
            if(meeting==true) Text(journeyText("Accord vérifié. Aucune réunion créée.","Consent checked. No meeting created.","تم التحقق من الموافقة دون إنشاء اجتماع."))
            if(status.mine) {
                HorizontalDivider()
                JourneyHeading(journeyText("Pièces privées","Private documents","المستندات الخاصة"))
                JourneyAction("help-attach",journeyText("Ajouter la version fournie","Add provided version","إضافة النسخة المتاحة")) {
                    perform {
                        val (ticket,end)=requireNotNull(attachment())
                        case.attach(lease,ticket,end)
                    }
                }
                for(file in status.files) {
                    Text("V"+file.number+" · "+journeyText("Conserver jusqu’au","Retain until","الاحتفاظ حتى")+" "+file.keepUntil,
                        Modifier.testTag("help-file-"+file.number))
                    JourneyAction("help-link-"+file.number,journeyText("Créer un accès temporaire","Create temporary access","إنشاء وصول مؤقت")) {
                        perform { verified=null; link=file.number to case.open(lease,file.number) }
                    }
                    val token=link
                    if(token!=null && token.first==file.number) {
                        JourneyAction("help-verify",journeyText("Contrôler le lien","Check link","فحص الرابط")) {
                            verified=runCatching { case.verify(lease,file.number,token.second) }.isSuccess
                        }
                        if(verified==false) SupportNotice("help-expired",journeyText("Lien expiré ou retiré.","Link expired or withdrawn.","انتهت صلاحية الرابط أو سُحب."))
                        if(verified==true) SupportNotice("help-valid",journeyText("Accès vérifié.","Access verified.","تم التحقق من الوصول."))
                    }
                    JourneyAction("help-remove-"+file.number,journeyText("Supprimer cette version","Delete this version","حذف هذه النسخة")) {
                        erase=file.number
                    }
                }
            }
            val selected=erase
            if(selected!=null) AlertDialog(onDismissRequest={erase=null},
                text={ Text(journeyText("Confirmer la suppression","Confirm deletion","تأكيد الحذف")+" · V"+selected) },
                dismissButton={TextButton({erase=null}) { Text(journeyText("Annuler","Cancel","إلغاء")) }},
                confirmButton={ TextButton({
                    erase=null
                    perform { case.remove(lease,selected);link=null;verified=null }
                },Modifier.testTag("help-confirm")) { Text(journeyText("Confirmer","Confirm","تأكيد")) } })
        }
    }
}

@Composable internal fun RightsJourneyPanel(
    desk:RightsDesk,lease:AccessLease,proof:(RightsRecord)->SourceConfirmation?={null}
) {
    key(desk,lease) {
        var revision by remember { mutableStateOf(0) }
        var failed by remember { mutableStateOf(false) }
        var erase by remember { mutableStateOf(false) }
        val records=supportRead(revision) { desk.records(lease) }
        val act:(()->Unit)->Unit={ operation ->
            failed=runCatching { operation() }.isFailure
            revision++
        }
        if(records==null) JourneyDenied() else SupportColumn {
            JourneyHeading(journeyText("Mes données","My data","بياناتي"))
            Text(journeyText("Traitement local. La confirmation de la source est distincte.",
                "Local processing. Source confirmation is separate.","معالجة محلية. تأكيد المصدر منفصل."))
            JourneyAction("rights-access",journeyText("Demander l’accès","Request access","طلب الوصول")) {
                act { desk.processLocal(lease,desk.submit(lease,RightsKind.ACCESS).request) }
            }
            JourneyAction("rights-erase",journeyText("Demander l’effacement","Request erasure","طلب المحو")) { erase=true }
            if(erase) AlertDialog(onDismissRequest={erase=false},
                text={ Text(journeyText("Effacer les données locales hors conservation obligatoire ?",
                    "Erase local data except records under retention?","هل تريد محو البيانات المحلية غير الخاضعة للاحتفاظ؟")) },
                dismissButton={ TextButton({erase=false}) { Text(journeyText("Annuler","Cancel","إلغاء")) } },
                confirmButton={ TextButton({
                    erase=false
                    act { desk.processLocal(lease,desk.submit(lease,RightsKind.ERASE).request) }
                },Modifier.testTag("rights-confirm")) { Text(journeyText("Confirmer","Confirm","تأكيد")) } })
            if(failed) SupportNotice("rights-failure",journeyText("Traitement non confirmé.","Processing not confirmed.","لم يتم تأكيد المعالجة."))
            records.forEachIndexed { index,item ->
                key(item.request) {
                    HorizontalDivider()
                    Text(if(item.kind==RightsKind.ACCESS) journeyText("Accès","Access","الوصول")
                        else journeyText("Effacement","Erasure","المحو"),style=MaterialTheme.typography.titleMedium)
                    Text(item.request,style=MaterialTheme.typography.bodySmall)
                    Text(journeyText("Champs concernés","Affected fields","الحقول المعنية")+" · "+item.affected)
                    if(item.kind==RightsKind.ACCESS && item.state!=RightsState.SUBMITTED) {
                        var reveal by remember { mutableStateOf(false) }
                        JourneyAction("rights-show-"+index,if(reveal) journeyText("Masquer","Hide","إخفاء")
                            else journeyText("Voir les données","View data","عرض البيانات")) { reveal=!reveal }
                        if(reveal) {
                            val values=supportRead(revision) { desk.access(lease,item.request) }
                            values?.forEach { (field,value) -> Text(field+" · "+value) }
                        }
                    }
                    for((field,hold) in item.retained) {
                        Text(journeyText("Conservation","Retention","الاحتفاظ")+" · "+field+" · "+hold.basis+" · "+hold.until,
                            Modifier.testTag("rights-hold-"+index))
                    }
                    val receipt=item.sourceReceipt
                    if(receipt==null) JourneyAction("rights-proof-"+index,journeyText("Vérifier l’accusé","Check receipt","التحقق من الإيصال")) {
                        act {
                            val signed=requireNotNull(proof(item))
                            require(signed.request==item.request)
                            desk.confirm(lease,signed)
                        }
                    } else SupportNotice("rights-ack-"+index,journeyText("Accusé de traitement","Processing receipt","إيصال المعالجة")+" · "+receipt)
                }
            }
        }
    }
}

@Composable internal fun LeaseJourneyPanel(boundary:SessionBoundary,evidence:()->AccessEvidence?) {
    key(boundary) {
        var lease by remember { mutableStateOf<AccessLease?>(null) }
        var failed by remember { mutableStateOf(false) }
        val old=lease
        DisposableEffect(boundary) { onDispose { lease?.let { boundary.revoke(it) } } }
        SupportColumn {
            JourneyHeading(journeyText("Accès sécurisé","Secure access","وصول آمن"))
            if(old!=null) key(old) {
                val valid=supportRead(0) { boundary.owner(old) }
                if(valid==null) JourneyDenied() else SupportNotice("lease-active",journeyText("Session vérifiée","Session verified","الجلسة موثقة"))
            }
            if(failed) SupportNotice("lease-failed",journeyText("Preuve d’identité ou second facteur requis.",
                "Identity proof or second factor required.","مطلوب إثبات الهوية أو عامل ثانٍ."))
            JourneyAction("lease-authorize",if(old==null) journeyText("Vérifier la preuve","Check proof","التحقق من الإثبات")
                else journeyText("Renouveler la session","Rotate session","تجديد الجلسة")) {
                failed=runCatching {
                    val next=requireNotNull(evidence())
                    lease=if(old==null) boundary.start(next) else boundary.rotate(old,next)
                }.isFailure
            }
            if(old!=null) JourneyAction("lease-close",journeyText("Révoquer","Revoke","إلغاء الجلسة")) {
                boundary.revoke(old);lease=null;failed=false
            }
        }
    }
}
