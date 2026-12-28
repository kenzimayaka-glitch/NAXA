package cm.naxa.naxa360

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp

// Only this isolated login contract is versioned here. Opening the sheet has no side effects.
internal const val TERMS_EDITION = "naxa360-lab-20261225.1"

@Composable
internal fun TermsNotice(login: Boolean = true, organization: Boolean = false, personal:Boolean = false) {
    var visible by remember { mutableStateOf(false) }
    val english = LocalConfiguration.current.locales[0].language == "en"
    val arabic = LocalConfiguration.current.locales[0].language == "ar"
    val title = if (arabic) "الشروط العامة للاستخدام" else if (english) "Terms of Use" else "Conditions Générales d'Utilisations"
    val style = TextLinkStyles(SpanStyle(
        color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline
    ))
    val notice = buildAnnotatedString {
        if (login) append(if (arabic) "بالمتابعة، أوافق على " else if (english) "By continuing, I agree to the " else "En continuant, j'accepte les ")
        withLink(LinkAnnotation.Clickable("terms", style) { visible = true }) { append(title) }
        if (login) append(".")
    }
    Text(notice, Modifier.testTag("termsNotice"), style = MaterialTheme.typography.bodyMedium)
    if (visible) TermsSheet(english, title, organization,personal) { visible = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TermsSheet(english: Boolean, title: String, organization: Boolean = false, personal:Boolean = false, dismiss: () -> Unit) {
    val arabic = LocalConfiguration.current.locales[0].language == "ar"
    val articles = if (arabic && personal) listOf(
        "مساحتك الشخصية" to "تطلب مساحة خاصة مرتبطة بحسابك المؤكد. لا يمنحك ذلك صلاحيات في مواقع المؤسسة أو فرق العمل أو الرواتب.",
        "سجلك" to "سجّل أهدافك ونتائجك اليومية فقط. تجنّب المعرّفات الشخصية وبيانات العملاء وكلمات المرور والمعلومات الحساسة في العناوين والتفسيرات.",
        "التصحيحات" to "تحتفظ الخدمة بكل نسخة وتاريخها وسببها وإيصال الموافقة. يؤدي تسجيل الخروج إلى إنهاء الجلسة على هذا الجهاز دون حذف السجل. تواصل مع الدعم لطلب الوصول أو الحذف.",
        "النطاق" to "تستند النتائج إلى بياناتك المصرّح بها وحدها. ولا تجيز دفع مبالغ أو صرف رواتب أو تقييمًا من صاحب العمل."
    ) else if (arabic) listOf(
        "القبول" to (if (organization) "مرحبًا بك في مساحة مؤسستك في NAXA 360." else "مرحبًا بك في مساحة اختبار NAXA 360.") +
            " تابع فقط إذا سمحت لك مؤسستك ووافقت على هذا الإصدار. إن لم توافق فأغلق نموذج الدخول.",
        "ترخيص الاستخدام" to "يقتصر الترخيص على موقعك ودورك المصرح بهما دون نقل الملكية. " +
            (if (organization) "اطّلع فقط على البيانات التي تسمح بها مهامك." else "استخدم بيانات وهمية فقط.") +
            "\n• حافظ على سرية بيانات الدخول والسجلات.\n• يُحظر دون إذن نسخ البرنامج أو تعديله أو عرضه أو توزيعه أو نقله أو استنساخه أو تفكيكه أو إجراء هندسة عكسية له أو إزالة إشعارات الملكية.",
        "نطاق الخدمة" to "تُعرض المعلومات كما هي دون ضمان دقتها. راجع الأرقام مع المصدر المعتمد. العرض لا يجيز صرف رواتب أو مدفوعات.",
        "البيانات والحدود" to "يحكم القانون والعقد المسؤولية عن فقدان البيانات أو الأرباح أو انقطاع الخدمة. عند وجود اختلاف أوقف العملية وأبلغ مسؤولك. تظل الحقوق والضمانات التعاقدية سارية.",
        "التعديلات" to "يحدد المرجع أدناه الإصدار المعروض عليك. راجع الشروط المحدثة قبل المتابعة عند تغييرها. فتح هذه الوثيقة أو إغلاقها لا يسجّل موافقتك."
    ) else if(personal && english)listOf(
        "Your workspace" to "You request a private space tied to your confirmed account. No company site, team roles or payroll rights are granted.",
        "Your journal" to "Record only your own daily goals and results. Keep personal identifiers, customer information, passwords and sensitive information out of labels and explanations.",
        "Corrections" to "The service stores each revision, time, reason and consent receipt. Signing out clears the session on this device. It does not delete the journal. Contact support about access or deletion.",
        "Scope" to "Results use your declarations alone. They do not authorise a payment, payroll or an employer assessment."
    ) else if(personal) listOf(
        "Espace personnel" to "Vous demandez un espace privé lié à votre compte confirmé. Cette demande ne confère aucun accès aux sites de l’entreprise, aux équipes ou à la paie.",
        "Votre journal" to "Consignez uniquement vos objectifs et réalisations du jour. Évitez les identifiants personnels, les informations clients, mots de passe ou données sensibles dans les libellés et motifs.",
        "Corrections" to "Le service conserve chaque version, sa date, son motif et le reçu d’acceptation. La déconnexion ferme la session sur cet appareil. Elle n’efface pas le journal. Contactez l’assistance pour toute demande d’accès ou de suppression.",
        "Portée" to "Les indicateurs reposent sur vos déclarations. Ils ne valident ni paiement, ni paie, ni évaluation par l’employeur."
    ) else if (english) listOf(
        "Acceptance" to "Welcome to NAXA 360. These terms govern this test space. Continue only if you are authorised by your organisation and agree to this edition. Otherwise, close the sign-in form.",
        "Use of the app" to "Your organisation grants limited use for your authorised site and role, without transfer of ownership. Use fictional data only.\n• Keep credentials and records confidential.\n• No unauthorised copying, distribution, modification, display, transfer, mirroring, decompiling, reverse engineering or removal of ownership notices.",
        "Service scope" to "Information is provided as is, without a guarantee of accuracy. Check figures against the authorised source. This read-only preview cannot authorise pay or payment.",
        "Data and limitations" to "Liability for lost data, lost profits or interruptions is governed by law and your contract. If a discrepancy appears, stop the operation and notify your supervisor. Applicable rights and contractual safeguards remain in effect.",
        "Changes" to "The edition below identifies the terms presented to you. If they change, review the updated terms before continuing. Viewing or closing this document does not record acceptance."
    ) else listOf(
        "Acceptation" to "Bienvenue dans NAXA 360. Ces conditions régissent cet espace de recette. Continuez uniquement si votre organisation vous y autorise et si vous acceptez cette version. En cas de désaccord, fermez le formulaire de connexion.",
        "Licence d’utilisation" to "Votre licence est limitée à votre site et rôle autorisés, sans transfert de propriété. Utilisez des données fictives.\n• Protégez vos identifiants et les dossiers confidentiels.\n• Sans autorisation, ne copiez, modifiez, présentez, diffusez, transférez ou répliquez pas le logiciel, ne le décompilez pas, ne faites pas de rétroconception et ne retirez pas les mentions de propriété.",
        "Portée du service" to "Les informations sont fournies telles quelles, sans garantie d’exactitude. Vérifiez les données auprès de la source autorisée. Cette consultation ne valide ni paie ni paiement.",
        "Données et limites" to "Les responsabilités en cas de pertes de données, de bénéfices ou d’interruptions restent soumises au droit et au contrat applicables. En cas d’écart, suspendez l’opération et prévenez votre responsable. Les droits applicables et les garanties contractuelles sont préservés.",
        "Révisions" to "La référence ci-dessous identifie la version présentée. Si elle change, consultez les nouvelles conditions avant de continuer. Ouvrir ou fermer ce document ne vaut pas acceptation."
    )
    ModalBottomSheet(
        onDismissRequest = dismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(.90f).navigationBarsPadding().padding(horizontal = 20.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold)
                IconButton(onClick = dismiss, modifier = Modifier.testTag("closeTerms").semantics {
                    contentDescription = if (arabic) "إغلاق الشروط" else if (english) "Close terms" else "Fermer les conditions"
                }) { Text("×", style = MaterialTheme.typography.headlineSmall) }
            }
            HorizontalDivider()
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                articles.forEachIndexed { i, (name, body) ->
                    Text("${i + 1}. $name", Modifier.semantics { heading() }, fontWeight = FontWeight.Bold)
                    val clause = if (!organization) body else body
                        .replace("cet espace de recette", "l’espace professionnel de votre organisation")
                        .replace("Utilisez des données fictives.", "Consultez seulement les données permises par vos fonctions.")
                        .replace("this test space", "your organisation’s workspace")
                        .replace("Use fictional data only.", "Only consult records permitted for your role.")
                    Text(clause)
                }
                Text(if(personal) PERSONAL_EDITION else if (organization) ORG_EDITION else TERMS_EDITION, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}
