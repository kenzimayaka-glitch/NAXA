package cm.naxa.session

import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Terms(en: Boolean) {
    var open by remember { mutableStateOf(false) }
    val label = if (en) "Terms of Use" else "Conditions Générales d'Utilisations"
    val linkStyle = TextLinkStyles(SpanStyle(color = MaterialTheme.colorScheme.primary,
        textDecoration = TextDecoration.Underline))
    Text(buildAnnotatedString {
        append(if (en) "By continuing, I accept the " else "En continuant, j'accepte les ")
        withLink(LinkAnnotation.Clickable("terms", linkStyle) { open = true }) { append(label) }
        append(".")
    }, style = MaterialTheme.typography.bodyMedium)
    if (open) ModalBottomSheet(onDismissRequest = { open = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxHeight(.88f).navigationBarsPadding().padding(horizontal = 20.dp)) {
            Row(Modifier.fillMaxWidth()) {
                Text(label, Modifier.weight(1f).semantics { heading() }, fontWeight = FontWeight.Bold)
                TextButton(onClick = { open = false }) { Text(if (en) "× Close" else "× Fermer") }
            }
            val articles = if (en) listOf(
                "Acceptance" to "Welcome to our Terms of Service. They govern your use of the services. Use only your own authorized account within your organization’s permissions. If you disagree, do not use the service.",
                "Licence" to "You may use the software for authorized professional activities. Ownership is retained. Unauthorized copying, modification, presentation, distribution, reverse engineering, removal of notices, transfer and mirroring are prohibited.",
                "Service" to "Resources are provided as is, subject to applicable commitments and rights. Verify the accuracy of information before acting. Keep credentials confidential.",
                "Limitations" to "Applicable law and your contract govern liability for interruption, damage, loss of data or profits. Mandatory rights and professional obligations remain in force.",
                "Revisions" to "You will be informed of changes and asked to accept updated terms when required. Your specific contract and separate consents still apply."
            ) else listOf(
                "Acceptation des conditions" to "Bienvenue dans nos Conditions de service. Ces conditions régissent votre utilisation de nos services et établissent le cadre juridique de notre relation avec vous en tant qu'utilisateur. Utilisez uniquement votre compte dans les limites de vos habilitations. En cas de désaccord, n’utilisez pas ce service.",
                "Licence d’utilisation" to "La licence permet un usage professionnel autorisé, sans transfert de propriété. La copie, la modification, la présentation, la diffusion, la décompilation, la rétroconception, le retrait des mentions de propriété, le transfert et la mise en miroir sans autorisation sont interdits.",
                "Responsabilité" to "Les ressources sont fournies en l’état, sous réserve des engagements et droits applicables. Vérifiez les informations avant d’agir. Gardez vos identifiants confidentiels.",
                "Limitations" to "Le droit applicable et vos contrats encadrent la responsabilité en cas d’interruption, de dommage ou de perte de données ou de profits. Les droits impératifs et obligations professionnelles demeurent.",
                "Révisions" to "Vous serez informé des changements. Une nouvelle acceptation sera demandée si nécessaire. Votre contrat particulier et les consentements distincts restent applicables."
            )
            Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
                Text("14/12/2026")
                articles.forEachIndexed { i, item ->
                    Text("${i + 1}. ${item.first}", Modifier.padding(top = 16.dp), fontWeight = FontWeight.Bold)
                    Text(item.second)
                }
            }
        }
    }
}

/** The activity removes this composition on stop. No saved state, token cache or offline grant. */
@Composable
fun <T : AuthorizedRead> AccessForm(title: String, staff: Boolean,
    connect: (String, String, String) -> T, content: @Composable (T, Boolean) -> Unit) {
    val en = LocalConfiguration.current.locales[0].language == "en"
    var active by remember { mutableStateOf<T?>(null) }
    var identifier by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var logoutPending by remember { mutableStateOf(false) }
    var logoutUnconfirmed by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val current = active
    fun disconnect() {
        active?.clear()
        active = null
    }
    if (current != null) {
        DisposableEffect(current) { onDispose { current.clear() } }
        LaunchedEffect(current) {
            val limit = SystemClock.elapsedRealtime() + (current.untilMillis - System.currentTimeMillis())
            // Expiration cannot wait for a slow revalidation request.
            val deadline = launch {
                delay((limit - SystemClock.elapsedRealtime()).coerceAtLeast(0L))
                if (active === current) { disconnect(); failed = true }
            }
            while (isActive && active === current) {
                val remaining = minOf(current.untilMillis - System.currentTimeMillis(), limit - SystemClock.elapsedRealtime())
                if (remaining <= 0) break
                delay(minOf(remaining, 45_000L))
                if (remaining <= 45_000L) break
                try {
                    withContext(Dispatchers.IO) { current.revalidate() }
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { break }
            }
            deadline.cancel()
            if (active === current) { disconnect(); failed = true }
        }
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            TextButton(modifier = Modifier.testTag("account-sign-out"), onClick = {
                val revoke = current.signOut()
                disconnect()
                logoutPending = true
                scope.launch {
                    try { withContext(Dispatchers.IO) { revoke() } }
                    catch (e: CancellationException) { throw e }
                    catch (_: Exception) { logoutUnconfirmed = true }
                    finally { logoutPending = false }
                }
            }) { Text(if (en) "Sign out" else "Se déconnecter") }
            Box(Modifier.weight(1f)) { content(current, en) }
        }
        return
    }
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
            OutlinedTextField(identifier, { identifier = it.take(254) }, Modifier.fillMaxWidth().testTag("account-id"),
                enabled = !busy, singleLine = true, label = { Text(if (staff) { if (en) "Staff email" else "E-mail professionnel" } else "Identifiant KS / KS ID") })
            OutlinedTextField(password, { password = it.take(256) }, Modifier.fillMaxWidth().testTag("account-secret"), enabled = !busy,
                singleLine = true, visualTransformation = PasswordVisualTransformation(), label = { Text(if (en) "Password" else "Mot de passe") })
            if (staff) OutlinedTextField(code, { code = it.filter { c -> c in '0'..'9' }.take(6) },
                Modifier.fillMaxWidth().testTag("account-code"), enabled = !busy, singleLine = true, visualTransformation = PasswordVisualTransformation(),
                label = { Text(if (en) "Authenticator code if enabled" else "Code de vérification si activé") })
            if (failed) Text(if (en) "Access unavailable. Check your sign-in details, permissions and connection."
                else "Accès indisponible. Vérifiez vos identifiants, vos droits et votre connexion.")
            if (logoutUnconfirmed) Text(if (en) "Signed out locally. Server confirmation unavailable."
                else "Session locale fermée. Révocation distante à confirmer.")
            Terms(en)
            Button(onClick = {
                logoutUnconfirmed = false
                busy = true
                failed = false
                val login = identifier.trim()
                val secret = password
                val second = code
                password = ""
                code = ""
                scope.launch {
                    var opened: T? = null
                    try {
                        withContext(Dispatchers.IO) { opened = connect(login, secret, second) }
                        ensureActive()
                        active = checkNotNull(opened)
                        identifier = ""
                    } catch (e: CancellationException) { throw e }
                    catch (_: Exception) { failed = true }
                    finally {
                        if (active !== opened) opened?.clear()
                        busy = false
                    }
                }
            }, enabled = !busy && !logoutPending && identifier.isNotBlank() && password.isNotEmpty() && (code.isEmpty() || code.length == 6),
                modifier = Modifier.fillMaxWidth().testTag("account-submit")) {
                Text(if (busy) { if (en) "Checking…" else "Vérification…" } else if (en) "Sign in" else "Se connecter")
            }
        }
    }
}
