# Reprise Android du 25 décembre 2026

## Bouclage ciblé du 25 décembre 2026 · GitHub Actions Jobly

**Verdict technique 🟡 partiel. Verdict commercial 🔴 non validé.**

Reprise de [3ffbb5d6](https://github.com/kenzimayaka-glitch/NAXA/commit/3ffbb5d6b1fea4bf8c1de719c290ee2010118dfa) sur `work/widemeet`. Contrôles nouveaux sur données synthétiques et runners isolés. Aucune migration Supabase, publication ni opération réelle. Les résultats ci-dessous remplacent seulement les constats correspondants dans l’historique. Les autres preuves restent attachées à leur version.

| Exigence | État | Résultat vérifié ou contrôle restant | Révision et preuve, ou responsable |
|---|---|---|---|
| Réunion et reprise réseau | 🟢 | Android 14, 3 tests instrumentés réussis dans RoomResumeIsolationTest. La salle ouverte doit correspondre à la dernière révision observée, y compris après coupure, changement de salle et retour à un agenda périmé. Un autre espace est refusé avant lecture. | [b4b6a8aa](https://github.com/kenzimayaka-glitch/NAXA/commit/b4b6a8aa28d255f401356c9b715d50aed06f0d31) · [Actions 51752681006](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51752681006/job/159988986544) |
| Appel et autorisation média | 🟢 | Une réponse tardive à la demande de micro ou caméra est refusée si l’appel ou son état a changé. Un accord ne peut servir qu’une fois. Aucune capture réelle pendant ce contrôle. | [b4b6a8aa](https://github.com/kenzimayaka-glitch/NAXA/commit/b4b6a8aa28d255f401356c9b715d50aed06f0d31) · [Actions 51752681006](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51752681006/job/159988986544) |
| Présence et accusés privés | 🟢 | Android 15, 4 tests instrumentés réussis dans CommunicationReceiptDeviceTest. Après réponse perdue, le statut et le message sont relus. La vérification ne réémet pas le message. Les preuves divergentes et les doublons sont refusés. Une annulation interrompt le parcours. | [b7880409](https://github.com/kenzimayaka-glitch/NAXA/commit/b7880409f847ee18f81bd77d6601ffa9bb9a8aae) · [Actions 51753790301](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753790301/job/159992545919) |
| FCM et WM09 | 🟡 | La preuve antérieure d’ouverture d’une salle avec référence fraîche est conservée. Le suivi FCM réel est séparé. Rattacher au même candidat la réception Android par le service et l’ouverture effective de la bonne salle. | Responsable des notifications et QA Android |
| Appel, présence, partage et reconnexion | 🟡 | Vérifier la remise réelle du message au destinataire, deux utilisateurs simultanés, le changement de salle en cours de partage et le retour de réseau avec le service média autorisé. | Exploitation WideMeet et QA sur deux appareils |
| Consentement audio, traduction, transcription et procès-verbal | 🟡 | Tracer le retrait pendant la capture, vérifier les traductions, puis la remise et la restauration du PDF avec comptes habilités. L’autorisation Android seule ne couvre pas ce consentement. | Responsable métier et service média |
| Distribution | 🔴 | Rapprocher version, signature et preuves du candidat commun avant toute publication. | Responsable de livraison |

Les campagnes ciblées ne certifient ni la qualification complète du produit, ni le candidat commun, ni le fonctionnement sur matériel réel. Les contrôles ordinaires des workflows restent prévus pour les modifications ultérieures.

## Historique de qualification


## Correctifs du 25 décembre 2026 · Jobly

**🟡 Notifications et salles de réunion. 🔴 Sortie commerciale non validée.**

- 🟢 [d6c7c993](https://github.com/kenzimayaka-glitch/NAXA/commit/d6c7c9939b4cadb5bda8b1fe73e421e2363b09de), [exécution 51742918715](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51742918715). La boîte relit la session et la référence avant ouverture. Un rappel ouvre précisément sa salle et la cible est consommée une fois. Trois nouveaux tests instrumentés vérifient la référence fraîche, le refus d’une référence modifiée et la remise en lecture après un accusé de commande visant une autre salle.
- 🟢 [0f80de52](https://github.com/kenzimayaka-glitch/NAXA/commit/0f80de52a908facf320db86e1a0cf770f56cef2a), [exécution 51743990240](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51743990240). Le troisième onglet Chat reste repérable hors sélection. La recette Android 14 vérifie la sélection, une cible tactile d’au moins 48 dp et la stabilité de sa position.
- 🟡 Le scénario FCM réel a été ignoré. Le transport de test et l’émulateur Android 14 ne prouvent ni la livraison push sur un appareil, ni les parcours sous Android 15. Vérifier les droits après changement d’espace, la reprise réseau, la présence et le partage entre deux salles.
- 🔴 Courrier professionnel, flux média réel, consentement et diffusion des minutes, paiement et exploitation restent ouverts. Aucun envoi distant n’a été effectué.

Les constats antérieurs qui suivent restent datés de leurs propres versions. Ce complément remplace uniquement les points repris ci-dessus. Les vérifications ont été exécutées dans GitHub Actions sur le dépôt de Jobly. Aucun changement hébergé ni publication de ce lot.

## Historique avant les correctifs


## Audit contradictoire du 25 décembre 2026

**WideMeet · work/widemeet · 🔴 Sortie commerciale ouverte**

25 modules, 12 familles et 315 entrées du registre, dont 46 actions et 269 recettes. Un test API 34 ne clôt pas le scénario API 35. Les options d’entreprise et le courrier sont distingués du chat.

**Synthèse** · 🟢 2 vérifications ciblées · 🟡 5 points partiels · 🔴 5 écarts ou preuves indispensables manquantes. Les totaux concernent ce tableau uniquement. Les annexes se recoupent et ne donnent pas un pourcentage de réalisation.

[Registre détaillé](https://github.com/kenzimayaka-glitch/NAXA/blob/work/widemeet/integration/FAMILLE-NAXA/docs/audit-contradictoire/widemeet/Registre.md) · [CDC et prompts par section](https://github.com/kenzimayaka-glitch/NAXA/blob/work/widemeet/integration/FAMILLE-NAXA/docs/audit-contradictoire/widemeet/README.md) · [24 références vidéo](https://github.com/kenzimayaka-glitch/NAXA/blob/work/widemeet/integration/FAMILLE-NAXA/docs/audit-contradictoire/widemeet/Videos.md) · [Preuves et composants](https://github.com/kenzimayaka-glitch/NAXA/blob/work/widemeet/integration/FAMILLE-NAXA/docs/audit-contradictoire/widemeet/Preuves.md)

| Statut | Point | Constat | Suite |
|---|---|---|---|
| 🟢 | Notifications locales | [Actions 51727272849](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727272849) vérifie la recherche, la remise à zéro et l’absence de lecture supplémentaire. | Conserver ce scénario isolé. |
| 🟢 | Retour public et identité | [Actions 51703279793](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51703279793) confirme le retour. [Actions 51701824817](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51701824817) confirme l’identité Jobly et trois refus. | Ne pas étendre la conclusion à la réception push. |
| 🟡 | Cinq destinations | [MainActivity](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/MainActivity.kt#L42) définit Accueil, Agenda, Chat, Archives et Profil. | Vérifier les piles indépendantes et la restauration par espace. |
| 🔴 | Accent du centre | Les icônes partagent le même rendu à 22 sp et un indicateur transparent. | Différencier Chat hors sélection, puis vérifier contraste et mouvement réduit. |
| 🟡 | Fonctions conditionnelles | Les propriétés WM_NOTICES_ENABLED, WM_PRESENCE_ENABLED et WM_MINUTES_ENABLED exigent une activation explicite. | Prouver la configuration du candidat, les droits et le refus hors espace. |
| 🔴 | Courrier professionnel WM09 | Le chat et ses pièces jointes ne prouvent pas une boîte de courrier avec brouillons. | Qualifier réception, envoi, pièces, destinataires, révocation et recherche. |
| 🟡 | Réunions et communication | [RoomPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/RoomPanel.kt) et [GroupChat](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/GroupChat.kt) existent. Une référence de salle périmée est refusée en test. | Prouver appels directs, présence, accusés, partage, reconnexion et séparation de deux salles. |
| 🟡 | Minutes et traduction | Les règles de débit et de fraîcheur du discours sont testées. | Tracer audio consenti, transcription, validation, PDF et destinataires dans chaque langue. |
| 🔴 | FCM réel | Livraison de bout en bout non prouvée. Campagne désactivée par défaut. | Après autorisation du candidat, vérifier émission, réception, expiration et ouverture dans le bon espace. |
| 🔴 | Exploitation | Les contrôles de payeur ne démontrent pas une vente ni une restauration complète. | Qualifier paiement, administration, reprise, support supervisé et retrait de consentement. |
| 🟡 | Références visuelles | 24 transpositions documentées. Le visionnage par échantillons ne prouve pas la conformité du rendu. | Comparer sur candidat clair et sombre, petit écran, texte agrandi, TalkBack, mouvement réduit et retour système. |
| 🔴 | Sortie commerciale | Preuves de bout en bout et physiques incomplètes. | Lever les réserves du registre et rattacher les preuves au candidat livré. |

Le vert exige une preuve limitée à l’assertion indiquée. Le jaune signale une réalisation partielle ou une correspondance à vérifier. Le rouge signale un écart observable ou l’absence d’une preuve décisive dans le périmètre consulté. Il ne signifie pas nécessairement qu’aucun développement n’existe.

Inventaire GitHub Actions [Actions 51730635804](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51730635804) sur les sources applicatives de `d9759dee8a705204e600d8228531b5f6f98b85b5`. Relecture des rapports disponibles sans nouvelle recette fonctionnelle, sans appel à une base hébergée ni déploiement. Les preuves historiques restent attachées à leurs candidats. Les vérifications des branches portent sur le module Android actif et les registres. Les parcours web, services, composants partagés et variantes non rattachées ne sont pas tous retracés de bout en bout.

## Historique antérieur à l’audit

Les états et nombres ci-dessous décrivent leurs dates respectives. Utiliser le tableau et les annexes ci-dessus pour la reprise.


### Bilan initial de la BULK 5 avant confrontation

Branche `work/widemeet` · [Bilan et preuves](https://github.com/kenzimayaka-glitch/NAXA/blob/work/widemeet/integration/FAMILLE-NAXA/docs/continuite-bulk5/widemeet.md)

**4 points verts · 4 jaunes · 2 rouges.** Vert signifie vérifié sur le périmètre indiqué. Jaune signifie partiellement réalisé ou vérifié. Rouge signifie bloqué ou sans preuve indispensable. Ces décomptes concernent les points suivis ici et ne mesurent pas un pourcentage de réalisation du produit.

| Statut | Point | Acquis ou constat | Suite ou preuve |
|---|---|---|---|
| 🟢 Vert | Android 14 | 7 tests JVM et un scénario instrumenté réussis, sans échec ni test ignoré. | [Rapport GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727272849). |
| 🟢 Vert | Recherche de notifications | Recherche sans accents, absence de résultat et réinitialisation vérifiées sans appel de lecture supplémentaire. | Acquis sur la session simulée. |
| 🟢 Vert | Retour système | Retour de la fiche vers son origine puis de l’onglet vers l’accueil réussi. | [Preuve Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51703279793). |
| 🟢 Vert | Identité GitHub Actions | Identité Jobly et trois contrôles négatifs vérifiés. | [Preuve OIDC](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51701824817). |
| 🟡 Jaune | Confidentialité des notifications | Filtrage local et portée de session en place. | Confirmer le changement de compte et d’espace, les erreurs hors ligne et les reçus de lecture. |
| 🟡 Jaune | Salles et communications | Les scénarios de notifications ne couvrent pas toute la communication. | Vérifier reconnexion aux salles, appels directs, présence et reçus sur plusieurs appareils. |
| 🟡 Jaune | Campagne FCM | Fonction modifiée sur la branche, campagne désactivée par défaut. | Préparer le déploiement contrôlé et limiter temporairement l’autorisation au SHA retenu. |
| 🔴 Rouge | Livraison FCM réelle | Aucun envoi réel confirmé. | Après autorisation, tracer émission, réception sur appareil et ouverture dans le bon espace. |
| 🟡 Jaune | Interface et accessibilité | Des extraits vidéo ont été consultés. La comparaison reste partielle. | Comparer les variantes du dépôt et du stockage, puis vérifier clair et sombre, petite largeur, texte agrandi et TalkBack. |
| 🔴 Rouge | Validation commerciale | La recette ciblée ne suffit pas pour autoriser la diffusion. | Lever les réserves, documenter les essais physiques et valider le candidat final. |

## Historique Android — états aux dates indiquées


Branche `work/widemeet` issue de `e7de4a7d`. Complément à `docs/widemeet/CONTINUITE_WIDEMEET.md`. Les réserves précédentes restent ouvertes.

## Modification et contrôle attendu

Dans les notifications, contrôler les filtres sur petit écran avec police agrandie, puis les annonces TalkBack des actions sur deux notifications de titres différents. Vérifier la progression et le retour d’erreur hors ligne. Conserver les tests de changement d’espace et de confirmation de lecture.

## Preuves

Workflow `android-widemeet.yml` ajouté à la racine GitHub. Compilation, tests JVM et compilation des tests instrumentés à confirmer. Aucune exécution sur appareil attestée. Extraits du stockage consultés (Cléa, SkillUp, Wueprey). Comparaison vidéo complète en attente.

## BULK 2

Filtre des notifications restauré après rotation et retour direct à toutes les notifications depuis un filtre vide. Vérifier le changement de compte.

Le filtre push confirme le déclenchement. Échec initial KSP dans naxa-services. Configuration Gradle à la demande sur les modules ciblés. [Contrôle de configuration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51690521816). Les tests instrumentés doivent encore être exécutés sur appareil ou émulateur.

## BULK 3 — Android 14

[Preuve JVM de la BULK 2](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51690804615) sur eee0ec5b293cef298cfed7609533ef9e0ff89483 avec 7 tests réussis. Le workflow de branche poursuit avec les tests instrumentés et leur rapport XML. Contrôler les notifications, la récupération des salles et la protection des captures. La livraison FCM réelle dépend du paramétrage.

## BULK 4 — 25 décembre 2026

Filtrage bilingue des options en conservant les restrictions de paiement et les destinations d’origine.

Reprise du candidat 34f92db8e582405e20cd25a0434306f4dbfa2c7c après le [contrôle Android ciblé](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51699520783). Scénarios instrumentés cumulés précédents 21/22, FCM réel non exécuté. Les tests de cette passe ciblent Bulk4JourneyTest et la navigation concernée. Ne pas assimiler ces résultats à une qualification en production.
