# WideMeet — CDC · 1

[Source de référence](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md) · [Cas numérotés](Registre.md) · [Preuves](Preuves.md) · [Visuel](Videos.md)

Les liens L renvoient au texte intégral. Un passage long peut porter plusieurs conditions. Les tests nommés, décisions récentes et limites du registre priment sur cet index de lecture. 🟡 Le sujet a un socle ou une référence identifiée, à vérifier. 🔴 La preuve du parcours complet manque dans le périmètre revu. Une piste de code est un rapprochement thématique, jamais une validation. Les propositions et sources historiques restent du contexte.


## 1. Vision, périmètre et identité [V]

Contrôler identité et périmètre

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L9](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L9) | Application autonome de visioconférence, communication professionnelle, traduction et gouvernance intelligente, rattachée à la Famille NAXA. Comptes individuels et entreprises ; Android natif … | [TranscriptionPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/TranscriptionPanel.kt) |
| 🟡 | [L11](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L11) | Logo retenu : première proposition, écran panoramique vert profond, trois silhouettes (centrale jaune, latérales blanches), arc doré et mot WideMeet (Wide vert, Meet jaune). Slogan exact ci-de… | [GroupChat](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/GroupChat.kt) |

## 2. Comptes, identité et gouvernance [V]

Tester payeur, entreprise, délégation et révocation

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L14](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L14) | Inscription autonome pour individus, création d'entreprise distincte, adhésion sur invitation, possibilité de participer à plusieurs entreprises sans fusion de leurs données. Espace personnel … | [ExternalInvite](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/ExternalInvite.kt) |
| 🟡 | [L15](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L15) | Reprendre parcours de connexion NAXA SERVICES : FR/EN, mot de passe masquable, rester connecté, récupération sécurisée, code PIN local 4 chiffres/biométrie sur appareil compatible, sessions ré… | [SessionVault](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/auth/SessionVault.kt) |
| 🟡 | [L16](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L16) | Promoteur : seul payeur de l'abonnement entreprise, administration de l'organisation, création/affectation des managers, gestion des membres et droits, vue consolidée autorisée. Manager habili… | [ExternalInvite](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/ExternalInvite.kt) |
| 🟡 | [L17](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L17) | Modérateur désigné avant ou pendant la réunion, un ou plusieurs [P], délégation explicite par salle, temporaire et révocable : admission, file de parole, chat, micro, partage écran, exclusion,… | [GroupChat](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/GroupChat.kt) |
| 🟡 | [L18](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L18) | Toutes les opérations vérifient identité, organisation, rôle, invitation, salle, périmètre, statut, abonnement et droit précis côté serveur. Révocation d'un membre ou d'une délégation : déconn… | [ExternalInvite](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/ExternalInvite.kt) |

## 3. Expérience utilisateur [V]

Comparer la navigation aux états autorisés

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L21](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L21) | Navigation inférieure fixe : Accueil, Agenda, Chat, Archives, Profil. Menu hamburger trois traits en haut à droite, panneau latéral selon droits : contacts/favoris/groupes, entreprise, équipe,… | [NoticeInbox](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/NoticeInbox.kt) |
| 🟡 | [L22](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L22) | Dashboard simple et attrayant : salutation Bonjour/Bonsoir + nom, prochaine réunion, quatre raccourcis (nouvelle, programmer, rejoindre, rapports), compteurs pertinents pour le rôle et activit… | [ExternalInvite](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/ExternalInvite.kt) |
| 🟡 | [L23](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L23) | Animations légères : logo/onde à l'ouverture, transitions onglets, torche décorative claire→nuit héritée, appel entrant, bordure du locuteur actif, réactions et main levée, compteur REC, pause… | [CompanyFeed](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/CompanyFeed.kt) |

## 4. Agenda, contacts et invitations [V]

Vérifier invitation et récurrence sans doublon

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L26](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L26) | Création immédiate ou programmée ; titre, description, date/heure/fuseau, durée, ordre du jour par sujet/temps/responsable, pièces jointes privées, participants, permissions, modérateurs, conf… | [NoticeInbox](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/NoticeInbox.kt) |
| 🟡 | [L27](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L27) | Suivi organisateur : envoyé, remise techniquement confirmée si disponible, ouvert, agenda ouvert, réponse oui/non/peut-être, sans réponse ; nombre de vues et liste nominative des personnes aut… | [NoticeInbox](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/NoticeInbox.kt) |

## 5. Salle média et collaboration [V]

Tester deux salles et deux appareils sur réseau dégradé

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L30](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L30) | WebRTC/SFU avec TURN et qualité adaptative, audio/vidéo, grille/locuteur actif, caméra/micro, écoute originale, sous-titres, partage d'écran autorisé, liste et présence effective, salle d'atte… | [RoomPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/RoomPanel.kt) |
| 🟡 | [L31](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L31) | Chat, messages privés/groupes selon politique, réactions et mains levées réellement temps réel (événements authentifiés), messages vocaux/pièces jointes, mentions, réponses, historique, recher… | [GroupChat](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/GroupChat.kt) |
| 🟡 | [L32](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L32) | Pause/reprise de la salle par manager autorisé : état serveur atomique, suspension des flux audio/vidéo et capture audio, indicateur visible, contrôle des nouveaux entrants ; chat pendant paus… | [GroupChat](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/GroupChat.kt) |
| 🟡 | [L33](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L33) | Premium : plusieurs réunions réellement simultanées ; tableau de supervision par salle, statut, responsables et participants ; coorganisateurs/modérateurs, bascule sans fuite de flux. Micro/ca… | [RoomPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/RoomPanel.kt) |
| 🟡 | [L34](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L34) | Modes proposés : formation/quiz, entretien, webinaire, conseil confidentiel, sous-groupes, tableau blanc, questions anonymes, agenda dynamique avec chronomètre et parking des idées. Ces extens… | Contrôle de section |

## 6. Votes, enquêtes et statistiques en direct [V]

Vérifier quorum, anonymat et décompte

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L37](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L37) | Organisateur ou modérateur habilité prépare/lance/clôture un vote sans quitter la salle : oui/non, pour/contre/abstention, choix unique/multiple, nominatif ou anonyme, destinataires, chronomèt… | [MinutesPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/MinutesPanel.kt) |

## 7. Enregistrement audio, IA, validation et minutes [V]

Tracer consentement, audio, transcription et version validée

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L40](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L40) | Premium uniquement (y compris pass). Pas d'enregistrement vidéo interne. Enregistrement serveur audio sur autorisation du responsable, information visible/audible avant démarrage et pendant, c… | [RoomPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/RoomPanel.kt) |
| 🟡 | [L41](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L41) | Pipeline asynchrone : audio autorisé → transcription horodatée (locuteurs attribués avec incertitude) → langues détectées → analyse → brouillon de minutes → correction humaine → validation de … | [NoticeInbox](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/NoticeInbox.kt) |
| 🟡 | [L42](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L42) | Rapport : identité réunion/organisation, date, durée, organisateur/modérateurs, agenda, présents/absents/excusés/retards, résumé exécutif, discussions, décisions et votes/quorum, résultats enq… | [MinutesPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/MinutesPanel.kt) |
| 🟡 | [L43](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L43) | Innovations : résumé personnalisé, recherche sémantique dans archives autorisées, traduction du rapport, briefing des réunions précédentes, résumé des retards, comparaison sujets récurrents, g… | [TranscriptionPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/TranscriptionPanel.kt) |

## 8. Langues et mémorisation [V]

Vérifier mémorisation et reprise du choix

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L46](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L46) | Interface FR/EN de base ; Premium : Fulfulde (Fufulbé), espagnol, italien, mandarin et langues camerounaises progressivement qualifiées. Interface, notifications, erreurs, CGU, PDF et FAQ trad… | [NoticeInbox](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/NoticeInbox.kt) |

## 9. Présences, historiques, rapports et bilans [V]

Rapprocher présence, historique et rapport

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L49](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L49) | Registre serveur par réunion : invités, confirmés, présents à l'heure, présents en retard, absents, excusés, arrivées/départs, temps connecté net sans double comptage, déconnexions, interrupti… | [ExternalInvite](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/ExternalInvite.kt) |

## 10. Confidentialité, sécurité et conformité [V/P]

Prouver séparation et suppression des droits

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L52](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L52) | Interdire capture/enregistrement écran dans Android natif compatible (FLAG_SECURE), tester versions/appareils/casting ; Web/PWA : aucune garantie de blocage système, filigrane nominatif dynami… | [RoomPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/RoomPanel.kt) |
| 🟡 | [L53](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L53) | Chiffrement transport/stockage, RLS inter-tenant et inter-salle, moindre privilège, jetons media courts et révocables par contrôle serveur/SFU, secrets serveur seulement, journal sécurité immu… | [RoomPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/RoomPanel.kt) |

## 11. Abonnements et paiements [V]

Vérifier capacité, pass, expiration et reçu

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L56](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L56) | FCFA entiers. Entreprise : Access 5 000/mois, 50 000/an, 20 personnes ajoutées maximum ; Premium 10 000/mois, 100 000/an, 50 personnes maximum ; au-delà de 50 Premium, tarif mensuel maximum 20… | [RoomPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/RoomPanel.kt) |
| 🟡 | [L57](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L57) | Access : audio/vidéo FR/EN, agenda, invitations, chat, réactions, mains levées, modérateur, pause/reprise, révocation, sécurité, historique et présence simple, votes simples, FAQ/support. Prem… | [NoticeInbox](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/NoticeInbox.kt) |

## 12. Support, profil et administration [V]

Qualifier assistance supervisée et révocation

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L60](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L60) | Profil : photo, identifiant, contacts, entreprises, préférences, historique, documents, tâches, notifications, sécurité/appareils, données personnelles, abonnement/paiements pour payeur. Livec… | [NoticeInbox](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/NoticeInbox.kt) |

## 15. Recettes obligatoires et définition du VERT

Joindre une preuve par plateforme

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L83](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L83) | Audit → contradiction → cause racine → correction → test/preuve → documentation → état. Pour chaque module : contrat, code Android natif, Web/PWA, backend/RLS, tests unitaires, intégration et … | [NoticeInbox](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/NoticeInbox.kt) |

## 17. Addendum validé — construction famille et charte (26/11/2026)

Contrôler les conditions ajoutées

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L89](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L89) | Construire par bulk et périmètre cohérent, reprendre prioritairement le code, les parcours et les tests des applications sœurs ; chaque produit apporte ses briques compatibles, aucun doublon g… | Fournir deux captures en mouvement, normale et réduite, avec interruption et retour. |

## 18. Addendum validé — durée, alerte et prolongation en cours de session (26/11/2026)

Vérifier échéance et permissions

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L92](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L92) | [V] L'organisateur fixe la durée de chaque réunion à la création ; affichage de l'heure de début/fin prévue. À cinq minutes de l'échéance effective, un compte à rebours mm:ss visible et non bl… | [MinutesPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/MinutesPanel.kt) |
| 🟡 | [L93](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L93) | [P] Le démarrage réel fixe l'échéance initiale à started_at + durée choisie ; agenda prévu conservé séparément. Durée initiale 5–480 min par reprise du contrat NAXA SERVICES ; durée personnali… | [RoomPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/RoomPanel.kt) |
| 🟡 | [L94](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L94) | [P] Seul l'organisateur actif et habilité peut prolonger ; modérateur et participants n'ont pas ce droit par défaut. Le backend autoritaire vérifie identité, organisation, salle, état ouvert/e… | [RoomPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/RoomPanel.kt) |
| 🟡 | [L95](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L95) | Recettes N2 : 05:01 sans alerte puis 05:00 avec alerte, visibilité organisateur seulement, 15/30/60/personnalisé, répétition après prolongation, pause, refus staff/modérateur/révoqué/tenant di… | [NoticeInbox](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/NoticeInbox.kt) |

## 19.1 Affichage personnel distant (distinct du partage de présentation) [V]

Tester les droits de l’espace actif

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L99](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L99) | Depuis un téléphone/tablette connecté, afficher la réunion sur ordinateur, TV connectée ou autre récepteur WideMeet compatible ; la source garde les commandes, micro/caméra, chat et réactions.… | [GroupChat](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/GroupChat.kt) |
| 🟡 | [L100](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L100) | [P] Appairage explicite : le récepteur s'authentifie ou s'enrôle via procédure contrôlée par le même utilisateur ; code/QR aléatoire, à usage unique, validité 60 s, confirmation du nom/apparei… | [RoomPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/RoomPanel.kt) |
| 🟡 | [L101](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L101) | Le serveur doit vérifier politique, appartenance effective, invitation active, session source, appareil récepteur et consentement. Jeton d'abonnement média uniquement, bail court renouvelable … | [ExternalInvite](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/ExternalInvite.kt) |
| 🔴 | [L102](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L102) | Standard : autorisé si politique organisateur/entreprise et appareil approuvé. Confidentiel : autorisation supplémentaire et récepteur qualifié, sinon refus. Hautement confidentiel : désactivé… | Contrôle de section |
| 🟡 | [L103](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L103) | [O] Affectation Access/Premium non demandée : aucune nouvelle facturation ni restriction commerciale arbitraire ; capacité et coût supplémentaires à qualifier avant lancement. Réutiliser droit… | [SupportCenter](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/SupportCenter.kt) |
| 🟡 | [L104](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L104) | Recettes N2/N3 : source Android→ordinateur Web/PWA et TV compatible réelle, code expiré/réutilisé, mauvais tenant/membre/salle, remplacement, double affichage, refus générique/hautement confid… | [RoomPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/RoomPanel.kt) |

## 19.2 Qualité de vidéo de présentation [V]

Tester les droits de l’espace actif

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L106](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L106) | Choix visible Low Quality, Medium Quality, High Quality, indépendant de la caméra et des préférences de langue. Réglage pendant la présentation sans quitter la salle et mémorisation de la préf… | [RoomPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/RoomPanel.kt) |

## 19.3 Cohérence de durée [V]

Tester les droits de l’espace actif

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L108](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L108) | Conserver §18 et les composants déjà présents ; propagation de la nouvelle échéance également au récepteur (sans commande de prolongation) ; aucune extension implicite du bail ou des quotas, r… | Contrôle de section |

## 28/11/2026 — Décision utilisateur : inscription autonome et pilotage NAXA

Tester les droits de l’espace actif

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L112](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L112) | Conserver sans changement l'inscription autonome des particuliers ET des entreprises. Le promoteur crée son propre compte entreprise et gère ses collaborateurs ; aucune validation administrati… | [GroupChat](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/GroupChat.kt) |

## 28/11/2026 — Parcours commercial et documents contractuels

Tester les droits de l’espace actif

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L116](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md#L116) | Décision utilisateur : retirer les mentions et données de qualification des écrans commerciaux ; CGU et politique de confidentialité accessibles en FR/EN avant acceptation. Version candidate w… | [RoomPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/RoomPanel.kt) |
