package cm.naxa.app

import android.content.SharedPreferences
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext

internal val LocalWorkspaceEnglish = compositionLocalOf { false }

@Composable
internal fun workspaceEnglish(user: String): Boolean {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("client_language", 0) }
    var english by remember(prefs, user) { mutableStateOf(prefs.getBoolean(user, false)) }
    DisposableEffect(prefs, user) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { store, key ->
            if (key == user || key == null) english = store.getBoolean(user, false)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        english = prefs.getBoolean(user, false)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return english
}

// Translate interface labels only. Roles, stored route keys and user-entered office names stay intact.
internal fun workspaceLabel(label: String, english: Boolean): String =
    if (english) englishLabels[label] ?: label else label

private val englishLabels = mapOf(
    "Mes achats et mon compte" to "Purchases and account",
    "Activité de caisse" to "Till activity",
    "Dossiers du pharmacien" to "Pharmacist records",
    "Accueil" to "Home", "Recherche" to "Search", "Scanner" to "Scan", "Achats" to "Purchases",
    "Profil" to "Profile", "Mon profil" to "My profile", "Centre d’aide" to "Help centre",
    "Ouvrir le menu" to "Open menu", "Plus d’actions" to "More actions", "Effacer" to "Clear",
    "Menu de navigation" to "Navigation menu", "Trouver un service" to "Find a service",
    "Aucun service trouvé" to "No services found", "Assistance" to "Support",
    "Se déconnecter" to "Sign out", "Changer de pharmacie" to "Switch pharmacy",
    "Dispositifs connectés" to "Connected devices", "Mon panier" to "My basket",
    "Invitation professionnelle" to "Professional invitation", "Langue" to "Language",
    "Moyen de paiement" to "Payment method", "Payer au comptoir" to "Pay at the counter",
    "Sauvegarde Google Drive" to "Google Drive backup", "Équipe et messagerie" to "Team and messages",
    "Services de l’officine" to "Pharmacy services", "Pilotage et rapports" to "Activity and reports",
    "Finances et habilitations" to "Finances and permissions", "Suivi professionnel" to "Professional follow-up",
    "Rappels de prestations" to "Service reminders", "Centres et rendez-vous" to "Centres and appointments",
    "Catalogue et stock" to "Catalogue and stock", "Affectations" to "Assignments",
    "Administration et alertes" to "Administration and alerts", "Mes cumuls" to "My additional roles",
    "Reçus d’abonnement" to "Subscription receipts", "Assistant du centre" to "Centre assistant",
    "Comptes de règlement" to "Settlement accounts", "Règlements promoteurs" to "Owner settlements",
    "Encaissements partenaire" to "Partner receipts", "Rattachements aux univers" to "Service categories",
    "Vue" to "Overview", "Tableau" to "Dashboard", "Vue réseau" to "Network", "Pilotage" to "Activity",
    "Synthèse" to "Summary", "Pharmacies" to "Pharmacies", "Gestion des pharmacies" to "Manage pharmacies",
    "Équipe" to "Team", "Promoteurs" to "Owners", "Abonnement" to "Subscription",
    "Mon abonnement" to "My subscription", "Abonnements partenaires" to "Partner subscriptions",
    "Paiements" to "Payments", "Recettes" to "Income", "Dépenses" to "Expenses",
    "Historique" to "History", "Clôture" to "Closing", "Clôtures" to "Closings",
    "Inventaire" to "Inventory", "Inventaires" to "Inventories", "Rangement" to "Shelving",
    "Réception" to "Receiving", "Réceptions" to "Deliveries", "Opérations" to "Operations",
    "Rapports" to "Reports", "Rapports et sécurité" to "Reports and security",
    "Comptoir" to "Counter", "Ordonnances" to "Prescriptions", "Dossier" to "Record",
    "Tickets" to "Receipts", "Péremptions" to "Expiry dates", "Résultats" to "Results",
    "Demandes" to "Requests", "Plan comptable" to "Chart of accounts", "Caisse" to "Till"
)
