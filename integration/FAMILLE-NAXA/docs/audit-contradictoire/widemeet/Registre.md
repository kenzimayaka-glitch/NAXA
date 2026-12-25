# WideMeet — Contrôle des obligations numérotées

Chaque identifiant renvoie à sa définition. 🟢 Preuve ciblée. 🟡 Socle ou résultat antérieur, preuve complète à fournir. 🔴 Écart ou preuve décisive manquante. Les références historiques ne valent pas recette du candidat actuel.

## 12 familles du prompt

| Statut | Famille | Socle recensé | Cible à confronter au candidat |
|---|---|---|---|
| 🟡 | [WM01 Auth/public](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/PROMPT_MAITRE_UI_UX_ANDROID_WIDEMEET.md#L13) | MainActivity accueil, actions Nouvelle réunion/Programmer/Rejoindre/Mes rapports, entrées public indisponibles sans session, tour photos 5 écrans, SignIn, ChangePassword, UnlockRemembered, RecoveryForm, RecoveryEnrollment, ProtectSecretScreen, CommercialLegal, VaultSession, SessionPolicy, BiometricUnlock | inscription autonome individuelle/entreprise, établissement espace personnel/organisation, adhésion invitation, CGU/confidentialité versionnées, mail identifiant, mot de passe, OTP uniquement si contrat réel, récupération et PIN local 4 chiffres/biométrie autorisés, offline verrou session, renouvellement, réauth, changement mdp obligatoire, invitation acceptée/refusée/expirée/indisponible, rôle, déconnexion locale vs révocation distante, découverte tutoriel persisté |
| 🟡 | [WM02 Profil/espaces](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/PROMPT_MAITRE_UI_UX_ANDROID_WIDEMEET.md#L14) | IdentityPanel modes dashboard, profile, contacts, company, team, security, billing; ProfilePhoto; switchDialog, switchError, logoutError | identité et poste professionnel, photo autorisée, préférences, invitation membre, créé/refus, promoteur/manager/staff/invité/modérateur; espace personnel et plusieurs entreprises, sélection workspace, droits selon serveur, suspension/révocation; aucune fuite d'un ancien scope; payeur unique |
| 🟡 | [WM03 Agenda/meet](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/PROMPT_MAITRE_UI_UX_ANDROID_WIDEMEET.md#L15) | onglet Agenda (Calendar); RoomPanel : nouvelle réunion, programmer, rejoindre, filtres, réunions simultanées, détail room; MeetingClock et MeetingDeadlineCard; ExternalInvite; ConnectSource, PresentationDisplayCard | préparation titre/description/date+fuseau/durée/agenda par sujet temps responsable/pièces privées/invité/contacts/groupes/permission/modérateur/coorganisateur; récurrent, édition occurrence/série, annulation, dupliquer/model, sondage disponibilité autorisé, calendrier individuel/équipe/entreprise; liste/vide/filtrée/indispo, invitations urgentes, envoyé/remise/ouvert/réponse/ouverture agenda distincts, vues uniques, rappels, code/coller/QR et lien révocable, salle attente, conflit de quota, pass et date fin réelle |
| 🟡 | [WM04 Média live](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/PROMPT_MAITRE_UI_UX_ANDROID_WIDEMEET.md#L16) | RoomPanel + NativeMediaPanel/RemoteVideo, LiveListening, LiveSpeechPolicy et ConnectSource; aucun média réel prouvé par la CI ciblée | préflight matériel réseau, micro/caméra désactivés jusqu'au geste local, choisir périphérique, salle d'attente et refus, admission, grille/locuteur actif, audio éco, partage écran explicite, présentation et affichage personnel distant WideMeet Connect/autorisation, file parole/main levée, réactions, chat et modération; perte réseau/reconnexion/coupure média, pause salle vs pause rec, déconnexion/expulsion SFU réelle, plusieurs salles Premium indépendantes, un micro/caméra par appareil, durée/alerte/prolongation autorisée, fin et reprise de tâche, transition visuelle jamais preuve de transport |
| 🟡 | [WM05 Chat](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/PROMPT_MAITRE_UI_UX_ANDROID_WIDEMEET.md#L17) | tab Chat + WorkspaceChat/PrivateWorkspaceChat, ChatProfessionalProfile, ChatMediaPanel, GroupChat, RoomPanel(center=chat), presence preferences | texte, vocal asynchrone, images/vidéos et docs autorisés, réponse, transfert, recherche, réactions, mentions, groupes, message privé en/entre réunion et entreprise, appels audio/vidéo directs, appel demandé/sonnerie délivrée/accepté/refusé/annulé/expiré/terminé vs média connecté, historique, présence opt-in et masquage, envoyé/remis/lu distincts, suppression pour soi/pour tous et éventuelles limites, pièces upload/download réelles, débit faible/offline |
| 🟡 | [WM06 Fil/annuaire](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/PROMPT_MAITRE_UI_UX_ANDROID_WIDEMEET.md#L18) | CompanyFeed actualités et annonces + admin; IdentityPanel contacts/company/team, filtre poste; six réactions prévues, photos du master | Actualités fil privé (remplace Mon entreprise), auteurs/postes, ciblage entreprise/direction/agence/équipe, publication texte/photos/vidéos/docs, réaction, commentaires, sondages, favoris et modération, brouillon et versions/signalement si prévu, annonces officielles rubrique distincte, épinglage/confirmations réelles selon règles; annuaire professionnel par nom/poste/service/équipe/région/agence, fiche contact, favoris/groupes, chat/audio/vidéo/courrier/invitation selon permissions; aucun HR sensible ni réseau public. |
| 🟡 | [WM07 Votes/statistiques](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/PROMPT_MAITRE_UI_UX_ANDROID_WIDEMEET.md#L19) | RoomPanel center=polls/statistics + WorkspaceStatistics/PeriodicReports | préparation vote/sondage, type oui/non..., quorum, majorité, nominatif/anonyme, modification si paramétrée, lancement, résultat ouvert/fermé/différé, vote réel éligible et idempotent, refus, abstention ≠ non-réponse, taux de réponse/dénominateur · enquêtes avancées/agrégats et graphique en direct, export conforme plan |
| 🟡 | [WM08 Audio/IA/archives](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/PROMPT_MAITRE_UI_UX_ANDROID_WIDEMEET.md#L20) | TranscriptionPanel, LiveListening, LanguageCenter + LanguageChoice, MinutesPanel, MinutesPdf, ArchiveEvidence, TasksPanel · feature flag WIDEMEET_MINUTES_ENABLED | consentement audio Premium, demander/accept/refuser/retirer, arrivée d'un nouveau non consentant suspend, capture effective/pause/arrêt/échec/disponible, aucun enregistrement vidéo intégré, REC lié moteur réel · audio privé→ASR→traduction→brouillon minutes→correction humaine→validation version exacte→destinataires→publication→notification→PDF autorisé, remplacement/révocation/retention, liste et détail réunions, sources et incertitudes, rapport identité/agenda/participants/durée/votes/décisions/action responsables échéances/prévision non inventée; tâche ouverte/affectée/acceptée/en cours/retard/close/reopen selon contrat, suivi/filtre, exports PDF/XLSX Premium, preuves horodatées; archivage après pass selon droits |
| 🔴 | [WM09 Courrier/docs (V2)](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/PROMPT_MAITRE_UI_UX_ANDROID_WIDEMEET.md#L21) | CDC et MASTER §7: courrier et documents validés · pas de panneau intégral distinct dans MainActivity relu | courrier professionnel interne réception/envoyés/brouillons, composer destinataire+objet+corps+pièces/sig autorisée, copie selon droits, réponse/transfert/recherche et archivage · documents Récents/Partagés/Mes documents, source Meet/Chat/Actualités/Courrier/Annonces, aperçu/téléchargement/partage/révocation selon ACL source et versions · aucun Drive autonome, SMTP externe, coédition non confirmés |
| 🟡 | [WM10 Notifications/rapports](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/PROMPT_MAITRE_UI_UX_ANDROID_WIDEMEET.md#L22) | NoticeInbox/ScopedNoticeInbox/NoticeInboxContent, PushPreferences, dashboard stats, filtre réunions et rapports | inbox, reçu/livré/lu et notification clic→route autorisée, préférences et confidentialité écran verrouillé, invitation/tâche/minutes/rapport périodique/abonnement/actualité/annonce, réponse tardive et accès révoqué · présence serveur, arrivé/retard/excusé/absent/durée nette, agrégat salle/équipe/organisation et périodes, consommations quota/rapports selon rôle |
| 🟡 | [WM11 Abonnements/administration](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/PROMPT_MAITRE_UI_UX_ANDROID_WIDEMEET.md#L23) | IdentityPanel billing, menu payeur conditionné mayPay/session, CommercialLegal, Security | compte individuel/entreprise, inscription commerciale et preuves, Access/Premium/pass/capacité par CDC et dernières décisions, paiement déclaré/confirmé, attente/refus/expiration/renouvellement/recours, utilisateur non payeur et quota, prolongation réelle session, admin central et support selon droits, aucune nouvelle tarification |
| 🟡 | [WM12 Assistance/préférences](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/PROMPT_MAITRE_UI_UX_ANDROID_WIDEMEET.md#L24) | HelpCenter FAQ/support/connect/transcription/translation · SupportCenter, SupportMediaPanel, SupportRemoteScreen, SupportRecoveryReview, SupportFilters, PushPreferences · langue/thème/paramètres, home public, options/dialog/tour | FAQ et tickets, demande/chat, rendez-vous support autorisé, consentement média et session, refus/fin, absence d'accès/canal indispo, sécurité sessions et récupération, langue/interface/originale/parlée/écoute/PDF/sous-titres/vitesse et mémorisation/effacement; FR/EN de base, langues Premium et capacités ASR/TTS/traduction qualifiées séparément seulement · Fulfulde etc selon CDC, arabe proposé non annoncé comme disponible. Préférences jour/nuit, réduction motion, notifications, logout. |

## 25 modules du CDC

| Statut | Module | Critères de son lot à démontrer |
|---|---|---|
| 🟡 | [01 Auth](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L76) | Recettes Android/Web/PWA, comptes individu/entreprise, première connexion, rôles, plan/capacité/pass, expiration, paiement simulé distinct de réel, anti-abus |
| 🟡 | [02 profil](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L76) | Recettes Android/Web/PWA, comptes individu/entreprise, première connexion, rôles, plan/capacité/pass, expiration, paiement simulé distinct de réel, anti-abus |
| 🟡 | [03 entreprises](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L76) | Recettes Android/Web/PWA, comptes individu/entreprise, première connexion, rôles, plan/capacité/pass, expiration, paiement simulé distinct de réel, anti-abus |
| 🟡 | [04 contacts](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L76) | Recettes Android/Web/PWA, comptes individu/entreprise, première connexion, rôles, plan/capacité/pass, expiration, paiement simulé distinct de réel, anti-abus |
| 🟡 | [05 dashboard](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L76) | Recettes Android/Web/PWA, comptes individu/entreprise, première connexion, rôles, plan/capacité/pass, expiration, paiement simulé distinct de réel, anti-abus |
| 🟡 | [23 abonnements/paiements](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L76) | Recettes Android/Web/PWA, comptes individu/entreprise, première connexion, rôles, plan/capacité/pass, expiration, paiement simulé distinct de réel, anti-abus |
| 🟡 | [06 agenda](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L77) | Deux comptes réels, récurrence/idempotence, accusés, vrai média bidirectionnel, TURN, partage, réactions temps réel, isolement salles et délégation |
| 🟡 | [07 invitations](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L77) | Deux comptes réels, récurrence/idempotence, accusés, vrai média bidirectionnel, TURN, partage, réactions temps réel, isolement salles et délégation |
| 🟡 | [08 média](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L77) | Deux comptes réels, récurrence/idempotence, accusés, vrai média bidirectionnel, TURN, partage, réactions temps réel, isolement salles et délégation |
| 🟡 | [09 simultanéité](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L77) | Deux comptes réels, récurrence/idempotence, accusés, vrai média bidirectionnel, TURN, partage, réactions temps réel, isolement salles et délégation |
| 🟡 | [10 messagerie](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L77) | Deux comptes réels, récurrence/idempotence, accusés, vrai média bidirectionnel, TURN, partage, réactions temps réel, isolement salles et délégation |
| 🟡 | [11 modération](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L77) | Deux comptes réels, récurrence/idempotence, accusés, vrai média bidirectionnel, TURN, partage, réactions temps réel, isolement salles et délégation |
| 🟡 | [12 votes](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L78) | Quorum/anonymat, concurrence, pause/reprise, retrait consentement, éviction SFU, capture Android, vrais fichiers audio, tests négatifs |
| 🟡 | [13 enquêtes](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L78) | Quorum/anonymat, concurrence, pause/reprise, retrait consentement, éviction SFU, capture Android, vrais fichiers audio, tests négatifs |
| 🟡 | [14 enregistrement](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L78) | Quorum/anonymat, concurrence, pause/reprise, retrait consentement, éviction SFU, capture Android, vrais fichiers audio, tests négatifs |
| 🟡 | [22 sécurité](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L78) | Quorum/anonymat, concurrence, pause/reprise, retrait consentement, éviction SFU, capture Android, vrais fichiers audio, tests négatifs |
| 🟡 | [15 langues](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L79) | Audio réel→transcription→brouillon→validation→destinataires→notification→PDF, versions/révocation, présence réelle, bilans, qualification linguistique et absence d'hallucination |
| 🟡 | [16 transcription/minutes](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L79) | Audio réel→transcription→brouillon→validation→destinataires→notification→PDF, versions/révocation, présence réelle, bilans, qualification linguistique et absence d'hallucination |
| 🟡 | [17 validation](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L79) | Audio réel→transcription→brouillon→validation→destinataires→notification→PDF, versions/révocation, présence réelle, bilans, qualification linguistique et absence d'hallucination |
| 🟡 | [18 tâches](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L79) | Audio réel→transcription→brouillon→validation→destinataires→notification→PDF, versions/révocation, présence réelle, bilans, qualification linguistique et absence d'hallucination |
| 🟡 | [19 présences](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L79) | Audio réel→transcription→brouillon→validation→destinataires→notification→PDF, versions/révocation, présence réelle, bilans, qualification linguistique et absence d'hallucination |
| 🟡 | [20 archives](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L79) | Audio réel→transcription→brouillon→validation→destinataires→notification→PDF, versions/révocation, présence réelle, bilans, qualification linguistique et absence d'hallucination |
| 🟡 | [21 rapports](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L79) | Audio réel→transcription→brouillon→validation→destinataires→notification→PDF, versions/révocation, présence réelle, bilans, qualification linguistique et absence d'hallucination |
| 🟡 | [24 support](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L80) | Livechat et tickets, limites d'accès, intégrations sœurs, paiements/FCM réels autorisés, appareils physiques et réseaux faibles, accessibilité, charge/coûts, backup/restore, signature APK, conformité et autorisation release |
| 🟡 | [25 admin/interconnexion](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L80) | Livechat et tickets, limites d'accès, intégrations sœurs, paiements/FCM réels autorisés, appareils physiques et réseaux faibles, accessibilité, charge/coûts, backup/restore, signature APK, conformité et autorisation release |

Les lignes suivantes distinguent une action de son scénario d’acceptation. La case vide du registre historique ne suffit pas à conclure à une absence de code. Un résultat partiel de la BULK 5 ne valide pas un scénario composé. Le rouge désigne ici une preuve de sortie non retrouvée pour la recette entière.

## B1.1 — Build, contrats et fondation

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B1.1-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L40) | Stabiliser dépendances, caches CI et socle commun; consolider parcours N0/N1 non attribués ailleurs. |
| 🔴 | [B1.1-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L41) | Contrats Node : exécuter tous les tests domaine, prix, sessions et scripts; zéro échec/skip obligatoire. |
| 🔴 | [B1.1-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L42) | Compilation Kotlin/JUnit native : versions verrouillées, tâches réelles, aucune tâche de test NO-SOURCE. |
| 🔴 | [B1.1-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L43) | Résolution Maven : cache froid/chaud, offline, 429/502/503 et miss connu; reprise bornée sur endpoints officiels et échec sur erreur de code. |
| 🔴 | [B1.1-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L44) | Inscription individuelle réelle GoTrue : unicité, retry exact, mot de passe invalide, pas de droit automatique. |
| 🔴 | [B1.1-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L45) | Création entreprise, invitation/adhésion multi-entreprises, changement espace; pas de mélange de données. |
| 🔴 | [B1.1-R06](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L46) | Profil, photo privée, contacts/favoris, groupes de contacts, onboarding 5 onglets, CGU versionnées, reprise et persistance. |
| 🔴 | [B1.1-R07](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L47) | Dashboard par rôle, affectation manager/staff, promoteur seul payeur, compteurs scope et révocation. |
| 🔴 | [B1.1-R08](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L48) | Prix Access/Premium mois/année et pass 20/50/100 : frontières, maximum, refus capacité non arbitrée, FCFA entier. |
| 🔴 | [B1.1-R09](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L49) | Paiement intention : montant/devise/plan, pending sans droit, rejeu, annulation, expiration et accès archives préservé. |
| 🔴 | [B1.1-R10](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L50) | Paiement réel OM/MoMo, remboursement et reçus [autorisation/qualification commerciale], aucun PIN/OTP ni débit de recette non autorisé. |
| 🔴 | [B1.1-R11](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L51) | Inventaire logo source exact, marque/nom/domaine, contrastes et charte; arbitrages capacité, quotas, SLA consignés sans promesses fictives. |

## B1.2 — Android et artefacts

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B1.2-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L54) | Assurer build installable et matrice native reproductible. |
| 🟢 | [B1.2-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L55) | Gradle SDK35/Java17/KVM : assembleDebug et assembleDebugAndroidTest produisent APK non vide. |
| 🟡 | [B1.2-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L56) | Instrumentation Compose API35 : navigation, connexion, profil, accès par rôle, absence de crash. |
| 🟡 | [B1.2-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L57) | Installation APK, lancement à froid, rotation, reprise arrière-plan et restauration sûre d'état. |
| 🔴 | [B1.2-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L58) | Keystore/PIN quatre chiffres et biométrie : stockage chiffré, refus mauvais code, invalidation; physique pour biométrie. |
| 🔴 | [B1.2-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L59) | Responsive natif sur tailles et versions supportées, clavier, lecteurs d'écran, zones tactiles et reduced motion. |
| 🔴 | [B1.2-R06](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L60) | APK archivé avec SHA/taille, installable et signé selon circuit autorisé; ne pas assimiler debug à release. |

## B1.3 — Web/PWA

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B1.3-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L63) | Qualifier le socle Web responsive et PWA sans fuite de données. |
| 🔴 | [B1.3-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L64) | Vite build, contrôle routes et navigation 5 onglets, hamburger et droits, textes sans détails techniques. |
| 🔴 | [B1.3-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L65) | Chromium 320/1440, clavier, lecteurs d'écran, contraste AA, thème clair/nuit Horizon et reduced motion. |
| 🔴 | [B1.3-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L66) | PWA installation, mise à jour/service worker, cache public uniquement; hors ligne aucun faux login ou mutation officielle. |
| 🔴 | [B1.3-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L67) | Session Web persistée selon choix, cookie HttpOnly/Secure, reload et logout; aucun refresh secret exposé. |
| 🔴 | [B1.3-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L68) | Export PDF/XLSX : fixture ouverte par lecteurs indépendants, caractères Unicode, aucune formule injectée; contenu métier B4. |
| 🔴 | [B1.3-R06](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L69) | Compatibilité navigateurs supportés, reload, onglets multiples, perte réseau et retour; mesurer anomalies. |

## B1.4 — SQL

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B1.4-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L72) | Standardiser installation complète et non-régression PostgreSQL. |
| 🔴 | [B1.4-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L73) | Installer tous drafts dans PostgreSQL17 vierge dans ordre exact, ON_ERROR_STOP; vérification intégrité et rollback. |
| 🔴 | [B1.4-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L74) | Recette syntaxe des littéraux SQL/regex/délimiteurs; rejet des motifs hash malformés RPC/CHECK. |
| 🔴 | [B1.4-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L75) | Assertions de schéma, contraintes, ACL/RLS, fonctions service-only; contrôle métier détaillé B6. |
| 🔴 | [B1.4-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L76) | Transactions concurrentes, idempotence et erreurs rollback, aucune fixture persistante. |
| 🔴 | [B1.4-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L77) | Migration répétable/ordre et compatibilité intégration : inventaire wm_ et préservation des objets sœurs; hébergé seulement autorisé. |

## B1.5 — Edge

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B1.5-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L80) | Qualifier contrats réseau, environnement et flags. |
| 🔴 | [B1.5-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L81) | Deno check auth/room/scheduler et nouveaux modules; validation types et entrées malformées. |
| 🔴 | [B1.5-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L82) | GoTrue/PostgREST réels : HTTP succès/refus, erreurs neutres, CORS/origines, expiration, timeouts, flags fail-closed. |
| 🔴 | [B1.5-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L83) | Secrets serveur uniquement, redaction journaux et isolation des environnements; aucune clé ou jeton dans APK/JS. |
| 🔴 | [B1.5-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L84) | Scheduler/Edge : appel autorisé, cadence, reprise et idempotence; aucune exécution hors périmètre. |
| 🔴 | [B1.5-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L85) | Régression intégrations sœurs et API, contrôle app_id/tenant, rollback sans toucher leurs ressources. |

## B1.6 — Replay + SFU

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B1.6-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L88) | Piloter une qualification commune cohérente et éliminer les relances redondantes. |
| 🔴 | [B1.6-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L89) | Gate PR et Push sur SHA identique, déclencheurs paths media-core/audio/scripts/SQL; les deux gates terminaux. |
| 🔴 | [B1.6-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L90) | Replay GoTrue/Edge/Chromium réel complet avec comptes distincts et absence de mock métier. |
| 🔴 | [B1.6-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L91) | Replay SFU réel : RTP, média bidirectionnel, screen-share, preuve paquet/décodage, éviction et non-régression. |
| 🔴 | [B1.6-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L92) | Préparation CI isolée : ports mail TOML local_smtp/inbucket, boucle locale, cleanup même en échec. |
| 🔴 | [B1.6-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L93) | Perte réponse, lecture agent et session fixture : exact message_id, HTTP 200, trois messages uniques, pas de nouveau login inutile. |
| 🔴 | [B1.6-R06](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L94) | Audit contradictoire des logs, premier point causal, preuve SHA/run/job/artifact, aucun skip ou vert historique transféré. |
| 🔴 | [B1.6-R07](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L95) | Intégration B1–B6 par hunks et comparaison des branches, vérifier tous workflows spécialisés avant clôture commune. |

## B1.7 — Audio + ASR infrastructure

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B1.7-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L98) | Stabiliser chaîne audio et moteur offline sans changer métier B3/B6. |
| 🔴 | [B1.7-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L99) | Redis/SFU/Egress isolés; capture audio non vide décodable sans piste vidéo, fichier privé. |
| 🔴 | [B1.7-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L100) | Environnement ASR épinglé, pip check, révision modèle fixe, aucun téléchargement durant inférence. |
| 🔴 | [B1.7-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L101) | Préflight réel parole synthétique et silence, même environnement worker, diagnostic étape/type non sensible. |
| 🔴 | [B1.7-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L102) | Replay audio produit complet avec Storage réel, SHA/taille et vérification Whisper horodatée. |
| 🔴 | [B1.7-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L103) | Résilience infrastructure : ports, démarrage/arrêt, timeout, erreur moteur, nettoyage des fichiers/containers; aucun faux PASS. |

## B2.1 — Audio/vidéo, agenda et contrôle de salle

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B2.1-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L106) | Finaliser parcours communication et calendrier du CDC §4–5,18, parité native/Web/PWA. |
| 🔴 | [B2.1-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L107) | Créer/programmer/dupliquer réunion, agenda sujets/temps/responsables, modèles, disponibilité et fuseaux. |
| 🔴 | [B2.1-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L108) | Récurrence quotidienne/hebdo/mensuelle/personnalisée, édition occurrence/série, annulation et rollback/rejeu. |
| 🔴 | [B2.1-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L109) | Invitations nominatives/urgence/en cours, lien/QR exact, expiry, RSVP, lobby, verrou et refus tiers. |
| 🔴 | [B2.1-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L110) | Agenda équipe/entreprise, rappels, modification/annulation/version, ICS si retenu; vues uniques et totales. |
| 🔴 | [B2.1-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L111) | Vrai A/V entre appareils, caméra/micro gestes explicites, grille/locuteur actif, périphériques et test matériel. |
| 🔴 | [B2.1-R06](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L112) | Partage écran autorisé, réactions/main levée, file parole, modérateur temporaire et refus d'escalade. |
| 🔴 | [B2.1-R07](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L113) | Pause/reprise/fin salle, restrictions entrants, chat politique, suspension des flux et reprise correcte. |
| 🔴 | [B2.1-R08](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L114) | Simultanéité par plan, superviseur bascule sans fuite, capacité atomique et refus supplémentaire (exclusivité B6). |
| 🔴 | [B2.1-R09](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L115) | Durée : 05:01/05:00, alerte organisateur, +15/30/60/personnalisé, répétition et pause. |
| 🔴 | [B2.1-R10](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L116) | Prolongation : rôle/tenant/pass/quota, double clic/perte réponse/révision concurrente, historique, reconnect, fermeture réelle à zéro. |
| 🔴 | [B2.1-R11](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L117) | Qualité présentation Low/Medium/High réellement mesurée, plafond, ratio, distinction caméra, repli et remontée. |
| 🔴 | [B2.1-R12](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L118) | Modes formation/quiz, entretien, webinaire, sous-groupes, tableau blanc et questions anonymes [proposés, arbitrer]. |

## B2.2 — Chat privé

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B2.2-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L121) | Terminer échange direct temps réel et historique parité. |
| 🔴 | [B2.2-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L122) | Deux comptes autorisés : envoi, réception, lecture explicite, recherche et pagination. |
| 🔴 | [B2.2-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L123) | Idempotence, réponse perdue, reconnexion, ordre stable, aucun doublon. |
| 🔴 | [B2.2-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L124) | Réponses, mentions, signalement et résolution par rôle autorisé; refus de références hors scope. |
| 🔴 | [B2.2-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L125) | Watch authentifié : changements reçus, arrêt sur révocation, isolement tenant, reprise sans ancienne fuite. |
| 🔴 | [B2.2-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L126) | Web/Android/PWA E2E sur compte individuel/entreprise selon politique, latence mesurée et offline explicite. |

## B2.3 — Chat réunion

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B2.3-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L129) | Qualifier collaboration en salle sans contourner modération. |
| 🔴 | [B2.3-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L130) | Chat salle et privé entre admis, refus tiers même admis au privé; politique d'envoi et lecture. |
| 🔴 | [B2.3-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L131) | Réactions et main levée via événements réels, ordre, latence et reconnexion. |
| 🔴 | [B2.3-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L132) | Mentions/réponses/signalement, recherche/pagination, modération et rate limit. |
| 🔴 | [B2.3-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L133) | Pause/reprise, exclusion, clôture : aucun envoi hors état, visibilité historique selon droit. |
| 🔴 | [B2.3-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L134) | Parité native/Web/PWA, notifications liées sans fuite de contenu. |

## B2.4 — Notifications internes

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B2.4-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L137) | Rendre inbox et navigation fiables, sans fausse preuve de réception. |
| 🔴 | [B2.4-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L138) | Invitation, rappel, annulation/modification, échéance, publication, tâche et expiration au bon destinataire. |
| 🟡 | [B2.4-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L139) | Lecture explicite et horodatage, refus tiers, navigation vers ressource autorisée et refus après révocation. |
| 🔴 | [B2.4-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L140) | Rejeu du scheduler sans doublon, retard et rattrapage après interruption. |
| 🟡 | [B2.4-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L141) | Inbox Android/Web/PWA, compteur et état lu/non lu synchronisés. |
| 🔴 | [B2.4-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L142) | États envoyé, remis si preuve, ouvert, agenda ouvert, RSVP et lecture distincts; pas de déduction depuis Push. |

## B2.5 — WideMeet Connect

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B2.5-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L145) | Terminer récepteur distinct source Android vers ordinateur/TV compatible. |
| 🔴 | [B2.5-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L146) | Code/QR aléatoire à usage unique, expiré/réutilisé/mauvais appareil, confirmation source et politique hôte. |
| 🔴 | [B2.5-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L147) | Appairage produit réel entre deux installations, autorisation salle/tenant/session, hash exact et refus malformés. |
| 🔴 | [B2.5-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L148) | RTP décodé sur récepteur subscribe-only, aucune publication, data/chat/enregistrement ou commande. |
| 🔴 | [B2.5-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L149) | Un récepteur actif, remplacement, renouvellement bail et refus de l'ancien jeton. |
| 🔴 | [B2.5-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L150) | Filigrane nominatif, indicateur source, arrêt distant et historique. |
| 🔴 | [B2.5-R06](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L151) | Pas de double présence/vote, choix sortie audio sans écho, source conserve commandes. |
| 🔴 | [B2.5-R07](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L152) | Pause/reprise, fin, perte droits, sortie source, reconnexion, purge buffers; politique réactivée ne ressuscite rien. |
| 🔴 | [B2.5-R08](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L153) | Refus mode strict et confidentialité non qualifiée; Android→Web/PWA et TV physique, interop et charge. |

## B2.6 — Pièces jointes

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B2.6-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L156) | Finaliser fichiers privés direct/groupe/agenda/salle et cycle complet. |
| 🔴 | [B2.6-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L157) | Formats/taille/signature/nom sûrs, contrôle contenu, malware en quarantaine; refus fichier falsifié. |
| 🔴 | [B2.6-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L158) | Réservation staging, upload sans écrasement, SHA et taille, publication atomique et retry. |
| 🔴 | [B2.6-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L159) | Storage privé direct/groupe : ACL au téléchargement et après lecture, refus inter-tenant et non-membre. |
| 🔴 | [B2.6-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L160) | Agenda/salle : upload hôte, RSVP et périmètre, pause/clôture, accès autorisé. |
| 🔴 | [B2.6-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L161) | Web/Android/PWA : choisir, annuler, envoyer, télécharger et ouvrir, comparer octets et erreur/retry. |
| 🔴 | [B2.6-R06](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L162) | Révocation/expiration, nettoyage staging/orphelins, suppression vérifiée et restauration interdite (politique B6). |

## B2.7 — Groupes de discussion

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B2.7-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L165) | Clore gestion collective, historique et accès membres. |
| 🔴 | [B2.7-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L166) | Créer/renommer, ajouter/retirer/réadmettre; rôle, tenant et refus membre tiers. |
| 🔴 | [B2.7-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L167) | Trois comptes réels : envoi, réception, accusés, retry et ordre stable. |
| 🔴 | [B2.7-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L168) | Historique pré-admission interdit, curseur/pagination et reprise sans fuite. |
| 🔴 | [B2.7-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L169) | Mentions/réponses/signalements autorisés et résolution, refus identifiant étranger. |
| 🔴 | [B2.7-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L170) | Watch temps réel, révocation en vol, purge UI et accès réadmission. |
| 🔴 | [B2.7-R06](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L171) | Parcours natif complet Android/Web/PWA, gestion groupe et latence. |

## B2.8 — Messages vocaux

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B2.8-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L174) | Qualifier capture volontaire et lecteur sans confusion avec enregistrement de réunion. |
| 🔴 | [B2.8-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L175) | Permission microphone explicite, capture/arrêt/annulation, limite durée/taille et formats compatibles. |
| 🔴 | [B2.8-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L176) | Préécoute et envoi volontaire avec UUID stable; aucun envoi automatique. |
| 🔴 | [B2.8-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L177) | Transport privé, SHA, décodage réel voix, erreur codec et refus fichier falsifié. |
| 🔴 | [B2.8-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L178) | Lecteur Web/Android/PWA, reprise, révocation purge lecture/cache, refus membre retiré. |
| 🔴 | [B2.8-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L179) | Appareil physique micro/audio, interruption, perte réseau et interop codecs. |

## B2.9 — Push FCM

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B2.9-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L182) | Prouver livraison réelle et cycle d'appareil, avec autorisation de test bornée. |
| 🔴 | [B2.9-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L183) | Inscription token chiffré, opt-in/off, rotation et invalidation, refus autre appareil/tenant. |
| 🔴 | [B2.9-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L184) | Ledger/scheduler : claim atomique, envoi idempotent, retry borné et invalid token, payload minimal. |
| 🔴 | [B2.9-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L185) | FCM HTTP v1 réel autorisé, validate_only distinct d'envoi et réception. |
| 🔴 | [B2.9-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L186) | Chromium foreground : token réel, message reçu exact, pas de lecture déduite. |
| 🔴 | [B2.9-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L187) | Web/PWA background sans fenêtre : vrai service worker, tag exact, notification et clic autorisé. |
| 🔴 | [B2.9-R06](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L188) | Android émulateur Firebase : réception réelle au foreground et background, permission refusée, diagnostic sans secrets. |
| 🔴 | [B2.9-R07](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L189) | Appareil Android physique et navigateur cible : livraison, révocation et suppression token, aucun double envoi. |
| 🟡 | [B2.9-R08](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L190) | Relais CI OIDC temporaire limité SHA/plateforme/quota, refus non authentifié, expiration et nettoyage. |

## B3.1 — Préférences linguistiques

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B3.1-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L193) | Finaliser préférences persistantes et capacités affichées. |
| 🔴 | [B3.1-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L194) | FR/EN interface, langue parlée, écoute, PDF, sous-titres et vitesse mémorisées par compte. |
| 🔴 | [B3.1-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L195) | Réinitialiser/restaurer sur changement appareil, isolation et validation codes langues. |
| 🔴 | [B3.1-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L196) | Langue non qualifiée : repli explicite par capacité, aucune clé technique ou support fictif. |
| 🔴 | [B3.1-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L197) | Préférence PDF et langue en appel appliquées, parité Android/Web/PWA, pas de profilage ethnique. |

## B3.2 — ASR et transcription

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B3.2-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L200) | Qualifier pipeline durable de l'audio autorisé vers brouillon. |
| 🔴 | [B3.2-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L201) | Micro réel synthétique Chromium→SFU→Egress→Storage→ASR, identité source et horodatage conservés. |
| 🔴 | [B3.2-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L202) | FR/EN corpus représentatif, bruit/silence, accents, chevauchements et mesure erreur/latence; autres langues par corpus validé. |
| 🔴 | [B3.2-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L203) | Job durable claim/lease, retry/crash/multi-instance, aucun doublon et diagnostic non sensible. |
| 🔴 | [B3.2-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L204) | SHA/segment/durée/ordre/incertitude; fichier corrompu, vide, accès interdit et retrait consentement. |
| 🔴 | [B3.2-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L205) | UI Android/Web/PWA : états en traitement, erreur/retry et texte horodaté, insertion brouillon non approuvé. |
| 🔴 | [B3.2-R06](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L206) | Coût, capacité multi-salles et rétention selon arbitrages, limites explicites. |

## B3.3 — Diarisation

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B3.3-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L209) | Implémenter attribution fiable ou inconnue, sans identité inventée. |
| 🔴 | [B3.3-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L210) | Deux voix distinctes et alternées, chevauchement et silence; métrique diarisation et horodatages. |
| 🔴 | [B3.3-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L211) | Association locuteur à identité seulement avec preuve autorisée, ambiguïté marquée. |
| 🔴 | [B3.3-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L212) | Correction humaine des segments et révisions, journal et propagation au brouillon. |
| 🔴 | [B3.3-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L213) | Refus accès tiers et anonymisation; corpus multilingue et limites de précision. |

## B3.4 — Synthèse sourcée et IA de briefing

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B3.4-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L216) | Construire synthèse vérifiable, bilans et questions sur archives autorisées. |
| 🔴 | [B3.4-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L217) | Résumé exécutif et thèmes, chaque affirmation reliée au segment/source horodatée. |
| 🔴 | [B3.4-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L218) | Contradictions, incertitude, négations, contenu vide et refus de conclure sans preuve. |
| 🔴 | [B3.4-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L219) | Briefing réunions précédentes, recherche sémantique et glossaire dans archives autorisées uniquement. |
| 🔴 | [B3.4-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L220) | Synthèse personnalisée écrite/vocale, bilan périodique IA et questions vocales selon rôle. |
| 🔴 | [B3.4-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L221) | Tests injection de consignes via transcript, fuite tenant, hallucination, contenu supprimé et citation invalide. |
| 🔴 | [B3.4-R06](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L222) | Brouillon modifiable par humain, aucun envoi/validation automatique; coût/latence et qualité FR/EN mesurés. |

## B3.5 — Extraction décisions/actions

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B3.5-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L225) | Distinguer propositions, décisions et engagements attestés. |
| 🔴 | [B3.5-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L226) | Corpus décisions positives, refus, condition, question, proposition et abstention; pas de faux engagement. |
| 🔴 | [B3.5-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L227) | Responsable/échéance uniquement attestés, sinon inconnus, citation exacte. |
| 🔴 | [B3.5-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L228) | Insérer dans brouillon explicite, modification humaine, validation version exacte B4. |
| 🔴 | [B3.5-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L229) | Concurrence et retry extraction, pas de doublon tâche, accès source et refus tiers. |
| 🔴 | [B3.5-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L230) | Évaluation précision/rappel et cas difficiles multilingues, audit correction humaine. |

## B3.6 — Traduction vocale simultanée

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B3.6-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L233) | Raccorder ASR→traduction→TTS personnel sans couper piste originale. |
| 🔴 | [B3.6-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L234) | Pipeline live réel avec audio traduit audible, qualité sémantique et latence mesurées FR/EN. |
| 🟡 | [B3.6-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L235) | Sélecteur langue personnelle, vitesse, original disponible, changement pendant réunion. |
| 🔴 | [B3.6-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L236) | Mutualisation par langue, concurrence plusieurs salles, plafond et coût. |
| 🔴 | [B3.6-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L237) | Langues premium/locales par capacité qualifiée (Fulfulde, ES, IT, ZH et autres arbitrées), repli explicite. |
| 🔴 | [B3.6-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L238) | Consentement, révocation et pause/fin : interruption TTS, aucun cache privé résiduel. |
| 🔴 | [B3.6-R06](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L239) | Parité Android/Web/PWA, appareils physiques et tests réseau dégradé avec B6. |

## B3.7 — Sous-titres multilingues

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B3.7-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L242) | Finaliser fenêtre live sur capture active et synchronisation. |
| 🔴 | [B3.7-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L243) | Audio Ogg accessible pendant Egress, traitement avant arrêt; pas de fixture après clôture. |
| 🔴 | [B3.7-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L244) | Fenêtre original FR/EN et traduction texte effective, horodatage/latence/incertitude mesurés. |
| 🔴 | [B3.7-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L245) | Changement langue, préférence restaurée, repli Fulfulde/non qualifié et piste originale. |
| 🔴 | [B3.7-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L246) | Consentement avant/après inférence, autre salle/jeton invalide refusés. |
| 🔴 | [B3.7-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L247) | TTL, purge fenêtre à retrait/pause/fin et worker crash; aucun résultat ancien ressuscité. |
| 🔴 | [B3.7-R06](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L248) | UI réelle Android/Web/PWA, débit, multi-salles, contrôle charge et capacités. |

## B4.1 — KPI et rapports consolidés

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B4.1-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L251) | Compléter agrégations autorisées et visualisations. |
| 🔴 | [B4.1-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L252) | Périodes calendrier Douala quotidien/hebdo/mois/trimestre/année, frontières et fuseaux. |
| 🔴 | [B4.1-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L253) | KPI salles, invitations, RSVP, présence observée, votes clôturés, tâches validées et retards; exact dénominateur. |
| 🔴 | [B4.1-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L254) | Dimensions employé/manager/équipe/service/site/entreprise, relations autorisées et absence de faux rattachement. |
| 🔴 | [B4.1-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L255) | Promoteur/manager/staff : scope, refus tiers et revalidation droits; données nulles/inconnues explicites. |
| 🔴 | [B4.1-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L256) | Graphiques, filtres, historique, recherche, consolidation/export et parité Web/Android/PWA. |

## B4.2 — Vote simple Access

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B4.2-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L259) | Garantir vote simple serveur autoritaire. |
| 🔴 | [B4.2-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L260) | Oui/non, pour/contre/abstention, éligibles, un vote par personne et rejeu exact. |
| 🔴 | [B4.2-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L261) | Clôture manuelle/temporisée, refus après échéance, modification selon politique. |
| 🔴 | [B4.2-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L262) | Anonymat et visibilité, compte agrégé exact et aucun nom exposé. |
| 🔴 | [B4.2-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L263) | Organisateur/modérateur autorisé seulement, refus non admis/tiers et concurrence. |
| 🔴 | [B4.2-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L264) | UI réelle Android/Web/PWA et résultat intégré au rapport sans altération. |

## B4.3 — Enquêtes avancées et quorum

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B4.3-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L267) | Terminer tous formats et règles CDC §6. |
| 🔴 | [B4.3-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L268) | Choix unique/multiple, notes 1–5/1–10, questions multiples, texte libre. |
| 🔴 | [B4.3-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L269) | Classement, matrices, modèles et question conditionnelle si retenue. |
| 🔴 | [B4.3-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L270) | Électorat ciblé figé, refus identifiants invalides/doublons et non-réponse distincte. |
| 🔴 | [B4.3-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L271) | Quorum, majorité simple/absolue/seuil, abstention, égalité et zéro exprimé; calculs exacts. |
| 🔴 | [B4.3-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L272) | Anonymat/nominatif, affichage immédiat/différé, modification avant clôture, secret avant clôture. |
| 🔴 | [B4.3-R06](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L273) | Graphiques, parts/nombres/taux, dénominateurs, export sans identité anonyme. |
| 🔴 | [B4.3-R07](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L274) | Parité UI et E2E réel, concurrence de clôture/vote et validation version. |

## B4.4 — Décisions, tâches et suivi

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B4.4-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L277) | Compléter suivi, preuve et continuité interversions. |
| 🔴 | [B4.4-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L278) | Tâche issue version approuvée, responsable/échéance explicites, refus autres rôles. |
| 🔴 | [B4.4-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L279) | Preuve texte/fichier privé si exigence, correction, approbation, retour et états. |
| 🔴 | [B4.4-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L280) | Rappel/retard/escalade, timezone, création nouvelle passée refusée, retry historique exact autorisé. |
| 🔴 | [B4.4-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L281) | Historique append-only, concurrence/CAS et tableaux par responsable. |
| 🔴 | [B4.4-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L282) | Remplacement/révocation version : historique et reprise explicite sans ancien droit. |
| 🔴 | [B4.4-R06](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L283) | Web/Android/PWA E2E, export et notifications B2; IA B3 ne crée pas de tâche approuvée. |

## B4.5 — Minutes, PDF, Excel et archives

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B4.5-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L286) | Compléter rapport structuré et cycle de validation. |
| 🔴 | [B4.5-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L287) | Rapport identité/date/durée/agenda, participants, discussions, décisions/votes/quorum, enquêtes, actions, pièces, points ouverts. |
| 🔴 | [B4.5-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L288) | Brouillon manuel/IA sourcé, correction humaine, approbation exacte et auteur/heure/version. |
| 🔴 | [B4.5-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L289) | Sélection destinataires, publication idempotente, notification individuelle, refus autres comptes. |
| 🔴 | [B4.5-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L290) | Versions immuables, remplacée/révoquée, concurrence et historique, accès après pass selon droits. |
| 🔴 | [B4.5-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L291) | PDF multipage Unicode, filigrane nominatif/identifiant vérification, langue, contrôle pagination et contenu. |
| 🔴 | [B4.5-R06](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L292) | XLSX indépendant openpyxl, données typées, chaînes non-formules, anonymat, agrégats/extractions consolidées. |
| 🔴 | [B4.5-R07](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L293) | Archives recherche/filtres, consultation/téléchargement réellement audités, accès révoqué et export non rappelable. |
| 🔴 | [B4.5-R08](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L294) | Parité native/Web/PWA : génération/téléchargement, erreur/retry, fichier exact et droits au moment de lecture. |

## B4.6 — Présences et participation

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B4.6-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L297) | Construire registre de transport honnête et complet. |
| 🔴 | [B4.6-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L298) | Invités/confirmés/excusés/absents/retards selon seuils arbitrés, RSVP et non-réponse. |
| 🔴 | [B4.6-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L299) | Arrivées/départs observés, durée nette sans doublon, reconnexions et lacunes inconnues. |
| 🔴 | [B4.6-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L300) | Échantillons SFU réels, écart réseau vérifiable vs inconnu, jamais présence humaine supposée. |
| 🔴 | [B4.6-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L301) | Observateur durable/scheduler, concurrence, interruption, rattrapage et rapport fermé. |
| 🔴 | [B4.6-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L302) | Scope Access/Premium et agrégats par période/rôle, export cohérent, refus tiers. |
| 🔴 | [B4.6-R06](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L303) | Parcours UI natif/Web, contrôle fixture et métriques réelles, aucune sanction automatique. |

## B4.7 — Bilans périodiques automatiques

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B4.7-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L306) | Implémenter planificateur de rapports non IA et diffusion autorisée. |
| 🔴 | [B4.7-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L307) | Génération quotidien/hebdo/mensuel/trimestriel/annuel aux frontières calendaires. |
| 🔴 | [B4.7-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L308) | Idempotence et concurrence worker, rattrapage après panne, absence de doublon. |
| 🔴 | [B4.7-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L309) | Consolidation période et dimensions, historique et version, exactitude contre requêtes source. |
| 🔴 | [B4.7-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L310) | Distribution aux rôles autorisés, revalidation à livraison et refus après révocation. |
| 🔴 | [B4.7-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L311) | UI planification/préférences, export et observabilité sans données privées; mesurer charge. |

## B5.1 — FAQ

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B5.1-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L314) | Finaliser aide cohérente et accessible. |
| 🔴 | [B5.1-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L315) | FAQ publique et authentifiée, recherche/thèmes/liens, retour navigation. |
| 🔴 | [B5.1-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L316) | FR/EN sans promesses fictives, langues supplémentaires uniquement qualifiées. |
| 🔴 | [B5.1-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L317) | Android/Web/PWA, accessibilité et aide contextuelle selon état/role. |

## B5.2 — Tickets et Livechat texte

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B5.2-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L320) | Stabiliser cycle support et habilitations. |
| 🔴 | [B5.2-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L321) | Demande privée, catégories, file masquée, claim atomique et affectation/réaffectation. |
| 🔴 | [B5.2-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L322) | Deux acteurs : réponse réelle, HTTP 200 sent:true, même message_id, trois messages exactement et auteur; lecture agent. |
| 🔴 | [B5.2-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L323) | Retry après réponse perdue, polling/reconnexion, aucun doublon et contrôle latence. |
| 🔴 | [B5.2-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L324) | Refus tiers, agent non affecté, révocation, clôture et état inaccessible si droits perdus. |
| 🔴 | [B5.2-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L325) | Feedback, suivi, provisionnement/révocation agents, audit et quotas. |
| 🔴 | [B5.2-R06](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L326) | Android/Web/PWA E2E, accessibilité et aucune donnée réunion/secret visible. |

## B5.3 — Récupération supervisée

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B5.3-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L329) | Terminer perte de clé avec validation de politique, sans reset abusif. |
| 🔴 | [B5.3-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L330) | Clé individuelle valide/incorrecte/consommée, changement GoTrue et révocation tous appareils. |
| 🔴 | [B5.3-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L331) | Code secours préenregistré et preuve de possession, référence opaque; secret jamais à agent. |
| 🔴 | [B5.3-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L332) | Deux examinateurs habilités distincts, pas d'auto-examen, cas expiré/refus et usage unique. |
| 🔴 | [B5.3-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L333) | Concurrence et retry exact, clôture du dossier et journal, aucun reset avant preuve. |
| 🔴 | [B5.3-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L334) | Perte de toutes preuves : procédure indépendante à arbitrer, refus fermé jusqu'à validation. |
| 🔴 | [B5.3-R06](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L335) | Corriger JSX RecoveryKey et qualifier parcours Web/Android/PWA réel, flags désactivés par défaut. |

## B5.4 — Assistance audio

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B5.4-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L338) | Finaliser appel support consenti et transport réel. |
| 🔴 | [B5.4-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L339) | Demande/acceptation/refus, un appel par ticket, droit agent assigné, bail et état. |
| 🔴 | [B5.4-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L340) | RTP audio bidirectionnel réel deux clients, micro volontaire, aucune réunion jointe. |
| 🔴 | [B5.4-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L341) | Refus tiers, fin/retrait/révocation agent/session/ticket, ancien grant refusé. |
| 🔴 | [B5.4-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L342) | Parcours UI Android/Web/PWA, permission micro physique, perte réseau, audit et feedback. |

## B5.5 — Partage écran support

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B5.5-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L345) | Qualifier capture explicitement consentie, jamais invisible. |
| 🔴 | [B5.5-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L346) | Demande/acceptation/refus et sélection écran par utilisateur, aucun audio système. |
| 🔴 | [B5.5-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L347) | Flux réel reçu, refus publication par agent, aucune lecture réunion. |
| 🔴 | [B5.5-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L348) | Arrêt/retrait, nouvelle autorisation sans résurrection ancien grant, clôture et révocation. |
| 🔴 | [B5.5-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L349) | Web getDisplayMedia et Android MediaProjection sur appareil physique, course callback/polling et nettoyage. |
| 🔴 | [B5.5-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L350) | Audit et limites Web/capture externe, compatibilité sécurité B6. |

## B5.6 — Administration centrale et interconnexion

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B5.6-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L353) | Construire console à moindre privilège selon CDC §12, sans extension B7–B12. |
| 🔴 | [B5.6-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L354) | Rôles admin/support dédiés, authentification renforcée/MFA si arbitrée, refus élévation. |
| 🔴 | [B5.6-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L355) | Comptes/organisations/membres/droits : consultation, suspension/réactivation et journal. |
| 🔴 | [B5.6-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L356) | Offres/paiements/quotas : lecture et mutation explicitement autorisée, aucune opération financière implicite. |
| 🔴 | [B5.6-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L357) | Incidents, support, langues qualifiées et métriques infrastructure sans contenu réunion. |
| 🔴 | [B5.6-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L358) | Interconnexion autorisée des solutions sœurs via contrat explicite, pas de doublon facturation ni fuite. |
| 🔴 | [B5.6-R06](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L359) | Console responsive et audit de toutes mutations, tests négatifs et récupération; aucun déploiement sans accord. |

## B6.01 — Sessions, appareils et révocation

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B6.01-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L362) | Assurer cycle de session et preuves d'accès. |
| 🔴 | [B6.01-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L363) | Jeton opaque haché, login/refresh/rotation/logout, expiration et ancien secret refusé. |
| 🔴 | [B6.01-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L364) | Mauvaise installation, autre produit, compte désactivé et espace retiré : refus. |
| 🟡 | [B6.01-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L365) | Révocation appareil, password change, changement workspace et sessions concurrentes. |
| 🔴 | [B6.01-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L366) | Anti-brute force, récupération neutre et rate limit, aucun contournement par fixtures. |
| 🟡 | [B6.01-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L367) | Client purge données/session sur refus et offline borné; Android Keystore et Web cookie. |

## B6.02 — Isolation tenant/salle/produit

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B6.02-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L370) | Garantir moindre privilège sur toutes interfaces. |
| 🔴 | [B6.02-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L371) | RLS et grants table/RPC/storage : anon/authenticated refusés hors contrat, service role serveur seul. |
| 🔴 | [B6.02-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L372) | Promoteur/manager/staff/invité/modérateur/agent : accès positif et refus scope/tenant/salle. |
| 🔴 | [B6.02-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L373) | Accès direct API, UUID deviné, token d'un autre produit, données à cache périmé. |
| 🔴 | [B6.02-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L374) | Révalidation après lecture octets/mutation sous verrou, révocation concurrente et fail-closed. |
| 🔴 | [B6.02-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L375) | Audit et journaux minimisés; aucun secret ou données métier sœurs, contrôle compatibilité. |

## B6.03 — Consentement audio et retrait

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B6.03-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L378) | Qualifier état enregistrement et protection participant. |
| 🔴 | [B6.03-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L379) | Premium/pass et responsable habilité, information visible et audible avant capture, consentements explicites. |
| 🔴 | [B6.03-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L380) | Refus/absence/nouvel entrant non consentant : aucune capture active ou suspension sûre. |
| 🔴 | [B6.03-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L381) | Retrait pendant capture : arrêt Egress, discard segment et refus accès; pas de vidéo. |
| 🔴 | [B6.03-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L382) | Pause enregistrement indépendante de salle, reprise segment nouveau et arrêt normal/hôte/échéance. |
| 🔴 | [B6.03-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L383) | Consentement pour transcription/sous-titres/traduction et droit de retrait, audit sans secret. |
| 🔴 | [B6.03-R06](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L384) | Annonce audible réellement entendue sur appareils physiques, erreur TTS visible, aucune garantie inventée. |

## B6.04 — Révocation média effective

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B6.04-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L387) | Fermer droits réellement dans SFU et stockage associé. |
| 🔴 | [B6.04-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L388) | Exclusion participant, révocation délégation/session, fin salle : éviction effective. |
| 🔴 | [B6.04-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L389) | Ancien jeton non expiré refusé, renouvellement et reconnexion interdits. |
| 🔴 | [B6.04-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L390) | Retrait politique/consentement et pause : fence capture/grant, reprise autorisée distincte. |
| 🔴 | [B6.04-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L391) | Tests proxy/SFU sous concurrence et crash, pas de fenêtre de réadmission silencieuse. |
| 🔴 | [B6.04-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L392) | Historique autorisé indépendant de flux, purge client et droits export contrôlés. |

## B6.05 — Confidentialité avancée et capture

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B6.05-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L395) | Qualifier modes et limites réelles de protection. |
| 🔴 | [B6.05-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L396) | Standard/confidentiel/strict : politique serveur, refus mode non qualifié et restrictions partage. |
| 🔴 | [B6.05-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L397) | FLAG_SECURE Android écran complet, rotation/recreation, screenshot/record/casting physiques. |
| 🔴 | [B6.05-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L398) | Web/PWA filigrane dynamique nominatif et avertissement; aucune promesse blocage OS. |
| 🔴 | [B6.05-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L399) | Connect refus strict, politique renforcée et appareil qualifié en confidentiel. |
| 🔴 | [B6.05-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L400) | Détection et réaction aux pertes de capacité, droits restreints, annonce et audit; caméra externe non bloquable. |

## B6.06 — Exclusivité média par appareil

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B6.06-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L403) | Relier bail SQL durable à publication SFU et Connect. |
| 🔴 | [B6.06-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L404) | Bail account/installation unique, verrou, renew/release, expiration et révocation SQL. |
| 🔴 | [B6.06-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L405) | Deux salles concurrentes même installation : une publication autorisée, autre refusée; installations distinctes autorisées. |
| 🔴 | [B6.06-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L406) | Fencing multi-instance et crash : ancien lease/grant ne republie pas. |
| 🔴 | [B6.06-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L407) | Connect subscribe-only et pas de double identité; contrôle source/récepteur et sortie audio B2. |
| 🔴 | [B6.06-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L408) | Tests simultanés SFU réels et bascule Android/Web/PWA sans fuite de flux. |

## B6.07 — Réseau faible et résilience

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B6.07-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L411) | Qualifier TURN, faible débit et reprise sans fuite. |
| 🔴 | [B6.07-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L412) | TURN réel, NAT/relais et refus credentials expirés, réseau faible représentatif. |
| 🔴 | [B6.07-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L413) | Perte paquets/latence/jitter/débit, dégradation adaptative et mode audio économique. |
| 🔴 | [B6.07-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L414) | Reconnexion, interruption, bascule réseau et recovery sans double présence ni renouvellement interdit. |
| 🔴 | [B6.07-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L415) | Crash SFU/proxy/worker et failover, éviction/reprise sûre, mesures de transport inconnues. |
| 🔴 | [B6.07-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L416) | Charge par plan et multi-salles, coût média/IA et seuils SLA arbitrés; appareil physique. |

## B6.08 — Rétention, purge et droits

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B6.08-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L419) | Terminer effacement vérifié et cycle de vie de données. |
| 🔴 | [B6.08-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L420) | Politique rétention audio/PDF/chat/transcription/dérivés et droit après pass approuvés. |
| 🔴 | [B6.08-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L421) | Expiration bloque lecture avant suppression; purge Storage réelle et copie locale vérifiée. |
| 🔴 | [B6.08-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L422) | Nettoyage staging/orphelins, retry après crash, idempotence, contenu frais préservé. |
| 🔴 | [B6.08-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L423) | Course purge/export/ASR/revocation, worker multi-instance et registre durable. |
| 🔴 | [B6.08-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L424) | Suppression des minutes, fichiers, transcriptions, chat et dérivés; journal minimisé. |
| 🔴 | [B6.08-R06](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L425) | Demandes accès/rectification/effacement, preuve de traitement, limites copies exportées et backups. |

## B6.09 — Sauvegarde et sécurité opérationnelle

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B6.09-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L428) | Qualifier restauration, durcissement et exploitation. |
| 🔴 | [B6.09-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L429) | Archive chiffrée, manifeste SHA/taille, chemins sûrs et refus clé erronée/altération. |
| 🔴 | [B6.09-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L430) | pg_dump/pg_restore réels, ACL/RLS et Storage privé restaurés dans environnement jetable. |
| 🔴 | [B6.09-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L431) | Ancienne archive contenant objet expiré : registre courant avant/après, refus indisponible, suppression compensatoire. |
| 🔴 | [B6.09-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L432) | Reprise crash et historique complet SQL : aucune résurrection d'accès/purge, stratégie WAL/backups tiers. |
| 🔴 | [B6.09-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L433) | XSS/CSRF/injection, limites payload, analyse dépendances/secrets, antivirus/validation contenu. |
| 🔴 | [B6.09-R06](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L434) | Chiffrement transport/stockage, clés, MFA sensible si validée, audit, supervision, incident et récupération. |
| 🔴 | [B6.09-R07](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L435) | Plan backup/restore autorisé, RPO/RTO et tests charge; aucune restauration production non autorisée. |

## B6.10 — Langues, transparence et conformité

| Statut | ID | Action ou recette à justifier |
|---|---|---|
| 🟡 | [B6.10-A01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L438) | Clore informations, droits et validation juridique sans promesse non qualifiée. |
| 🔴 | [B6.10-R01](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L439) | FR/EN exhaustif : interface, erreurs, notifications, CGU, FAQ, PDF, consentement et sécurité. |
| 🔴 | [B6.10-R02](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L440) | Langues premium/locales par capacité (UI/ASR/traduction/TTS/PDF) et validation locuteurs natifs. |
| 🔴 | [B6.10-R03](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L441) | Registre finalités/sous-traitants/transferts, consentement, durée et droit de retrait; validation juridique avant release. |
| 🔴 | [B6.10-R04](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L442) | Demandes confidentialité via support et rôle habilité, pas de transmission de secrets. |
| 🔴 | [B6.10-R05](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L443) | Information honnête sur capture, E2EE non revendiqué, copies exportées non rappelables. |
| 🔴 | [B6.10-R06](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/REGISTRE_RECETTES_ACTIONS_B1_B6.md#L444) | Gate release : revue loi applicable/CGU/PC, accessibilité, appareils physiques, coûts et autorisation propriétaire; B7–B12 exclus. |

B1.2-R01 est limité à la construction debug et instrumentation [Actions 51727272849](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727272849). La campagne Android 14 ne vaut pas instrumentation API 35. La preuve OIDC ne vaut pas reçu FCM. Les 315 entrées se décomposent en 46 actions et 269 recettes. Ne pas les additionner aux 25 modules.
