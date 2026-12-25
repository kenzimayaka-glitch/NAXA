# WideMeet — Entreprise · 1

[Source de référence](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md) · [Cas numérotés](Registre.md) · [Preuves](Preuves.md) · [Visuel](Videos.md)

Les liens L renvoient au texte intégral. Un passage long peut porter plusieurs conditions. Les tests nommés, décisions récentes et limites du registre priment sur cet index de lecture. 🟡 Le sujet a un socle ou une référence identifiée, à vérifier. 🔴 La preuve du parcours complet manque dans le périmètre revu. Une piste de code est un rapprochement thématique, jamais une validation. Les propositions et sources historiques restent du contexte.


## WideMeet — Cahier des charges parallèle : extension entreprise (B7–B12)

Confronter les dispositions ci-dessous aux preuves du registre et au dernier arbitrage.

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L3](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L3) | Date : 27 novembre 2026 — Africa/Douala. | Contrôle de section |
| 🟡 | [L4](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L4) | Statut : cadrage conservé, développement différé sur décision du propriétaire. Ce document n'est pas une extension du périmètre de livraison actuel. Aucun nouveau module ni dépendance n'est re… | Contrôle de section |

## 1.1 Arbitrages du propriétaire [V]

Vérifier expiration, destinataire et compte extérieur.

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L9](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L9) | Conserver le fil d'actualité et permettre la publication de vidéos professionnelles. Tous les nouveaux services sont réservés à l'espace entreprise, inclusifs à celle-ci ; les particuliers con… | [ExternalInvite](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/ExternalInvite.kt) |
| 🔴 | [L10](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L10) | Ce cahier parallèle conserve le cadrage révisé de l'ancien §20 (historique 1e807af, proposition antérieure 361ebdfa) : pas de messagerie SMTP grand public, ni d'adresse email publique individu… | Vérifier le parcours courrier distinct du chat et ses pièces jointes. |

## 1.2 Architecture cible [V/P]

Séparer lecture locale, envoi, réception et ouverture dans le bon espace.

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L13](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L13) | Les 25 modules initiaux du §14 et les addendums §17–19 restent intégralement protégés. 15 modules complémentaires proposés, soit 40 au total. Réutiliser identité, messagerie, groupes, droits, … | [NoticeInbox](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/NoticeInbox.kt) |
| 🔴 | [L17](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L17) | 26 Courrier interne  ·  Réception, envoyés, brouillons, signatures, pièces jointes, recherche, favoris, confirmation de lecture explicite | Vérifier le parcours courrier distinct du chat et ses pièces jointes. |
| 🟡 | [L18](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L18) | 27 Identité professionnelle  ·  Identifiant/adresse applicative unique par entreprise, collaborateur ou fonction ; pas de boîte SMTP | [SessionVault](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/auth/SessionVault.kt) |
| 🔴 | [L19](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L19) | 28 Annuaire professionnel  ·  Recherche par nom, fonction, équipe, région, agence ; raccourcis chat, appel, courrier et invitation | Vérifier le parcours courrier distinct du chat et ses pièces jointes. |
| 🟡 | [L20](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L20) | 29 Communications officielles  ·  Notes, circulaires, instructions, diffusion ciblée, confirmations explicites et versions | Contrôle de section |
| 🟡 | [L21](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L21) | 30 Fil d'actualité professionnel  ·  Publications texte, images, documents, vidéos professionnelles, réactions, commentaires, sondages, favoris | [CompanyFeed](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/CompanyFeed.kt) |
| 🟡 | [L22](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L22) | 31 Organigramme interactif  ·  Directions, équipes, agences, régions et hiérarchie visuelle | Contrôle de section |
| 🟡 | [L23](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L23) | 32 Espaces collaboratifs  ·  Projets et équipes, conversations, réunions, documents et missions | [GroupChat](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/GroupChat.kt) |
| 🟡 | [L24](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L24) | 33 Drive entreprise  ·  Dossiers privés, aperçu, partage révocable, recherche et versions | Contrôle de section |
| 🟡 | [L25](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L25) | 34 Documents collaboratifs  ·  Rédaction, coédition, commentaires, versions et export | Contrôle de section |
| 🟡 | [L26](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L26) | 35 Bibliothèque de connaissances  ·  Procédures, formations, manuels et vidéos référencées, sans dupliquer les fichiers | [RoomPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/RoomPanel.kt) |
| 🟡 | [L27](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L27) | 36 Circuits d'approbation  ·  Demandes, validation/rejet motivé et suivi, sans remplacer les ERP métiers | Contrôle de section |
| 🟡 | [L28](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L28) | 37 Instructions et missions  ·  Conversion de contenus en tâches autorisées via module 18, validation humaine | Contrôle de section |
| 🟡 | [L29](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L29) | 38 Recherche universelle  ·  Résultats et index limités aux droits dans l'espace actif | Contrôle de section |
| 🟡 | [L30](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L30) | 39 Assistant IA entreprise  ·  Rédaction, synthèse, traduction, recherche autorisée, opt-in et validation humaine | [TranscriptionPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/TranscriptionPanel.kt) |
| 🟡 | [L31](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L31) | 40 Pilotage de collaboration  ·  Indicateurs agrégés, sans lecture implicite du privé ni surveillance intrusive | Contrôle de section |

## 1.3 Fil d'actualité et vidéos [V/P]

Contrôler la visibilité entreprise, les six réactions et le retrait.

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L34](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L34) | [V] Fil privé par entreprise, accessible aux collaborateurs autorisés. Publication de vidéos professionnelles : formations, consignes, démonstrations, annonces de direction, présentations et r… | [CompanyFeed](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/CompanyFeed.kt) |
| 🟡 | [L35](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L35) | [P] Composer depuis Android/Web/PWA : texte, photo, vidéo, document, sondage ou lien réunion ; brouillon, titre, description, miniature, audience entreprise/direction/équipe/canal autorisée. C… | [CompanyFeed](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/CompanyFeed.kt) |
| 🟡 | [L36](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L36) | [P] Lecteur intégré, pause, progression, plein écran, sous-titres si disponibles, débit adaptatif, économie de données, lecture automatique désactivée par défaut. Upload reprenable, compressio… | [RoomPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/RoomPanel.kt) |
| 🟡 | [L37](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L37) | [P] Quotas mutualisés par entreprise, stockage réel (source/variantes/sauvegarde), trafic et transcodage mesurés, alertes et limites. Durée, taille, résolution, rétention et répartition des qu… | Contrôle de section |

## 1.4 Expérience applicative [V/P]

Vérifier le parcours courrier distinct du chat et ses pièces jointes.

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L40](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L40) | Design mobile-first grand public, non ERP, cartes, avatars, gestes, animations légères, FR/EN, clair/sombre, accessibilité, économie de données. Conserver cinq onglets Accueil, Agenda, Chat, A… | Vérifier le parcours courrier distinct du chat et ses pièces jointes. |

## 1.5 Inclusion et coûts [V/P]

Tester deux comptes, reçus, hors ligne et retrait du groupe.

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L43](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L43) | Promoteur seul payeur, collaborateurs sans paiement individuel pour accès professionnel. Conserver §11 (Access 5 000 FCFA/mois, 50 000/an, 20 personnes ajoutées maximum ; Premium 10 000/mois, … | [GroupChat](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/GroupChat.kt) |

## 1.6 Lots et qualification [P]

Vérifier le parcours courrier distinct du chat et ses pièces jointes.

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L46](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L46) | B1–B6 protégés, critères et recettes inchangés. B7 : 26–28 courrier, identité, annuaire. B8 (Hub professionnel, appellation proposée) : 29–31 communications officielles, fil avec vidéos, organ… | Vérifier le parcours courrier distinct du chat et ses pièces jointes. |
| 🟡 | [L47](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L47) | Recettes : non-régression de tous les modules initiaux, Connect, durée et qualité de présentation ; même compte dans espaces distincts, refus des nouvelles API aux particuliers et invités, ten… | [NoticeInbox](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/NoticeInbox.kt) |

## 2. Conditions de reprise et de livraison

Tester changement d’espace, révocation et purge des données.

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L51](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L51) | Le lot initial doit être qualifié selon son propre cahier, indépendamment de l'extension. Aucune modification des tarifs, identité, navigation ou code du socle pour préparer implicitement les … | [SessionVault](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/auth/SessionVault.kt) |

## 3. Orientation révisée — communication inclusive (28/11/2026)

Vérifier le parcours courrier distinct du chat et ses pièces jointes.

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L54](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L54) | [V] Le propriétaire valide six modules et la direction graphique illustrée dans la conversation : Annuaire professionnel, Mon entreprise, Actualités, Courrier professionnel, Annonces, Document… | Vérifier le parcours courrier distinct du chat et ses pièces jointes. |
| 🟡 | [L55](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L55) | [V] Drive : utilité d'un Drive autonome non validée à ce stade ; ne pas le considérer comme exigence nouvelle approuvée. | Contrôle de section |
| 🟡 | [L56](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L56) | [V] Correction du propriétaire : « Mon entreprise » est exclusivement le nom commercial retenu pour le réseau social interne (module 30), afin d'évoquer un espace professionnel sérieux tout en… | Vérifier le parcours courrier distinct du chat et ses pièces jointes. |
| 🟡 | [L57](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L57) | [P] Inclusion : accès de tous les collaborateurs habilités, y compris terrain et agences distantes ; publication participative selon politique, traduction et sous-titres uniquement dans les ca… | [CompanyFeed](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/CompanyFeed.kt) |
| 🟡 | [L58](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L58) | [O] Les autres modules du cadrage initial de l'extension (dont connaissances, management, assistant IA et documents collaboratifs) ne sont ni supprimés ni considérés comme nouvellement validés… | Contrôle de section |

## 3.1 — Chat : quatre modes de communication (28/11/2026)

Tester deux comptes, reçus, hors ligne et retrait du groupe.

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L61](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L61) | [V] Le propriétaire exige que Chat permette : appel vocal (audio synchrone), voice (message vocal enregistré, asynchrone), message écrit et appel vidéo (synchrone). Ne pas confondre appel voca… | [GroupChat](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/GroupChat.kt) |

## 3.2 — Compilation de la nouvelle direction centrée sur Meet (28/11/2026)

Séparer lecture locale, envoi, réception et ouverture dans le bon espace.

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L64](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L64) | [V] Meet demeure l'axe principal du produit ; le périmètre initial B1–B6 et tous les droits associés sont intégralement conservés. Le propriétaire confirme pour Chat l'envoi de documents, la n… | [NoticeInbox](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/NoticeInbox.kt) |
| 🟡 | [L65](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L65) | [P] Compléments Chat : photos/vidéos, réponses, transfert selon droits, réactions, recherche, historique et notifications appels/messages. Accusés distincts envoyé/remis/lu, lecture explicite … | [NoticeInbox](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/NoticeInbox.kt) |
| 🟡 | [L66](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L66) | [P] Architecture fonctionnelle consolidée : Meet (réunions, agenda, IA de réunion, rapports, Connect, sécurité et toutes fonctions initiales) au centre ; Chat (texte, voice, appels audio/vidéo… | Vérifier le parcours courrier distinct du chat et ses pièces jointes. |

## 3.3 — Identité professionnelle visible et réorientation graphique (28/11/2026)

Vérifier le parcours courrier distinct du chat et ses pièces jointes.

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L69](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L69) | [V] Dans les surfaces professionnelles où le nom d'un collaborateur apparaît, afficher son poste à côté du nom (annuaire, Chat, publications/commentaires, courrier, annonces et participants Me… | Vérifier le parcours courrier distinct du chat et ses pièces jointes. |
| 🔴 | [L70](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L70) | [V] Le propriétaire rejette la direction graphique à multiplication de cartes, jugée artificielle. Abandonner les grilles de cartes systématiques et l'apparence de maquette générée par IA ; co… | Exiger une preuve sur la cible autorisée. Ne pas extrapoler les tests debug. |
| 🟡 | [L71](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L71) | [P] Direction à présenter pour validation : hiérarchie typographique, listes compactes avec séparateurs discrets, espaces blancs, navigation stable, avatars et poste dans l'en-tête, fil contin… | Fournir deux captures en mouvement, normale et réduite, avec interruption et retour. |

## 3.4 — MASTER graphique officiel validé, reproduction fidèle (28/11/2026)

Confronter les dispositions ci-dessous aux preuves du registre et au dernier arbitrage.

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L74](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L74) | [V] Le propriétaire valide sans réserve la seconde planche « Une journée avec WideMeet », version vert/jaune, après rejet des maquettes précédentes et correction de la version violette. Consig… | Contrôle de section |
| 🟡 | [L76](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L76) | [V] Reproduire la composition, le style des sept écrans, les arrière-plans, photographies, traitements de lumière, proportions, densité, typographie, espacements, iconographie, contours, effet… | [GroupChat](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/GroupChat.kt) |
| 🔴 | [L77](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L77) | [V] Ne pas changer la direction ni les éléments représentés au motif d'optimiser ou de moderniser. Meet reste prioritaire. Les écrans absents de la planche (notamment courrier, annonces, fiche… | Vérifier le parcours courrier distinct du chat et ses pièces jointes. |

## 3.5 — Audit détaillé et référentiel fonctionnel consolidé (28/11/2026)

Tester deux comptes, reçus, hors ligne et retrait du groupe.

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L80](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L80) | [V] Le propriétaire demande une reproduction intégrale du master validé, un audit senior et une compilation des modules ajoutés. Référentiel normatif : MASTER_UI_UX_20261128.md. Il contient l'… | [GroupChat](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/GroupChat.kt) |

## 3.6 — Validation de la vision éditoriale et de toutes les couleurs du master

Tester changement d’espace, révocation et purge des données.

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L83](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L83) | [V] Le propriétaire valide les textes de l'affiche comme vision et rappelle la présence du rouge, du bleu et des autres couleurs. Les formulations exactes, signatures des sept piliers, palette… | [SessionVault](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/auth/SessionVault.kt) |

## 3.7 — Décision propriétaire : pas de cartes IA omniprésentes, quatre bulks

Vérifier le parcours courrier distinct du chat et ses pièces jointes.

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L86](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L86) | [V] Ne pas multiplier les cartes d'apparence générique IA ; le master validé reste intangible, notamment les tuiles fonctionnelles réellement visibles, ses photos, textes, couleurs et composit… | Vérifier le parcours courrier distinct du chat et ses pièces jointes. |

## 3.8 — Mon entreprise : Actualités et Annonces intégrées (28/11/2026)

Contrôler la visibilité entreprise, les six réactions et le retrait.

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L89](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L89) | [V] Le propriétaire rattache Actualités et Annonces à Mon entreprise (réseau social interne). Une actualité est une publication récente d'un staff/collaborateur habilité ; elle apparaît dans l… | [CompanyFeed](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/CompanyFeed.kt) |

## 28/11/2026 — Arbitrage propriétaire : Actualités remplace Mon entreprise

Vérifier expiration, destinataire et compte extérieur.

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L93](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L93) | [V] Décision prioritaire sur les anciens libellés : renommer le réseau social interne « Actualités » (EN : News), supprimer le sous-onglet redondant Actualités, ouvrir directement le fil des p… | [ExternalInvite](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/ExternalInvite.kt) |

## 28/11/2026 — Six réactions professionnelles validées

Contrôler la visibilité entreprise, les six réactions et le retrait.

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L97](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md#L97) | [V] Actualités : J’aime 👍, Bravo 👏, J’adore ❤️, Instructif 💡, Soutien 🤝, Amusant 😂 ; une réaction active par compte/publication, remplaçable ou retirable. Les commentaires restent libres.… | [CompanyFeed](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/CompanyFeed.kt) |
