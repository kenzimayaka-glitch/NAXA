# Reprise Android du 25 décembre 2026

## Audit contradictoire du 25 décembre 2026

**COTIZ · work/cotiz · 🔴 Sortie commerciale ouverte**

48 lots, 61 critères B2 et 92 contrôles nommés du CDC. Les états historiques divergents de B2 sont conservés comme traces. Le §42 impose le rapprochement SMS sans API de paiement. DRAW reste ouvert, 61/61 non acquis.

**Synthèse** · 🟢 2 vérifications ciblées · 🟡 5 points partiels · 🔴 5 écarts ou preuves indispensables manquantes. Les totaux concernent ce tableau uniquement. Les annexes se recoupent et ne donnent pas un pourcentage de réalisation.

[Registre détaillé](https://github.com/kenzimayaka-glitch/NAXA/blob/work/cotiz/integration/FAMILLE-NAXA/docs/audit-contradictoire/cotiz/Registre.md) · [CDC et prompts par section](https://github.com/kenzimayaka-glitch/NAXA/blob/work/cotiz/integration/FAMILLE-NAXA/docs/audit-contradictoire/cotiz/README.md) · [24 références vidéo](https://github.com/kenzimayaka-glitch/NAXA/blob/work/cotiz/integration/FAMILLE-NAXA/docs/audit-contradictoire/cotiz/Videos.md) · [Preuves et composants](https://github.com/kenzimayaka-glitch/NAXA/blob/work/cotiz/integration/FAMILLE-NAXA/docs/audit-contradictoire/cotiz/Preuves.md)

| Statut | Point | Constat | Suite |
|---|---|---|---|
| 🟢 | Formulaires et PIN | [Actions 51727269421](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727269421) vérifie les blocages de configuration et les saisies invalides. | Conserver les refus et l’effacement. |
| 🟡 | Navigation | [CotizShell](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/CotizShell.kt) définit cinq destinations et distingue index 2 selon les droits. | Tester les changements de rôle, le retour et le mouvement réduit. |
| 🔴 | Activation | Sept paramètres manquants lors de [Actions 51701971125](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51701971125). Les drapeaux KYC et envoi de pièces sont désactivés par défaut. | Vérifier les propriétés Gradle et la cible approuvée avant de tester consentement, verrouillage et KYC. |
| 🔴 | Gouvernance publiée | [MainActivity](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/MainActivity.kt#L59) exige à la fois le statut vérifié, DEBUG et COTIZ_B3_PAGE_PREVIEW. | Raccorder les fonctions validées au parcours de distribution avec contrôle serveur des rôles. |
| 🟢 | Réunion en laboratoire | [Actions 51727387315](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727387315) valide deux modes simulés, annulation et restauration sous PostgreSQL 17. | Conserver ces preuves dans leur périmètre. |
| 🟡 | DRAW B2-16.01 et B2-16.02 | 61/61 non acquis. Le jalon historique 59/61 ne vaut pas validation actuelle. | Fermer P1–P6, variantes de règlement, publication unique, PV, accès et recours sur web et Android. Aucune TSA externe imposée. |
| 🟡 | Rapprochement SMS | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt#L222) contient le traitement des messages. Le §42 écarte l’API de paiement. | Tester les deux SMS volontaires, montants, doublons et incohérences. Refuser un SMS isolé et séparer cotisations et abonnement. |
| 🔴 | Reçu final | Le PDF seul ne prouve pas le rapprochement. | Prouver la relecture du registre et le reçu après confirmation, sans encaissement par COTIZ. |
| 🟡 | Communautés et hors ligne | Des routes et brouillons existent. Les 48 lots ne sont pas clos. | Tester conflits de rejeu, changement de membre, invitations et admission. |
| 🔴 | Livraison | Signature et notifications réelles non établies. | Conserver Firebase en B6. Vérifier permissions, réception en arrière-plan et paquet signé. |
| 🟡 | Références visuelles | 24 transpositions documentées. Le visionnage par échantillons ne prouve pas la conformité du rendu. | Comparer sur candidat clair et sombre, petit écran, texte agrandi, TalkBack, mouvement réduit et retour système. |
| 🔴 | Sortie commerciale | Preuves de bout en bout et physiques incomplètes. | Lever les réserves du registre et rattacher les preuves au candidat livré. |

Le vert exige une preuve limitée à l’assertion indiquée. Le jaune signale une réalisation partielle ou une correspondance à vérifier. Le rouge signale un écart observable ou l’absence d’une preuve décisive dans le périmètre consulté. Il ne signifie pas nécessairement qu’aucun développement n’existe.

Inventaire GitHub Actions [Actions 51730638990](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51730638990) sur les sources applicatives de `24465389b432a9139dcdd7a8da5b9d3149486817`. Relecture des rapports disponibles sans nouvelle recette fonctionnelle, sans appel à une base hébergée ni déploiement. Les preuves historiques restent attachées à leurs candidats. Les vérifications des branches portent sur le module Android actif et les registres. Les parcours web, services, composants partagés et variantes non rattachées ne sont pas tous retracés de bout en bout.

## Historique antérieur à l’audit

Les états et nombres ci-dessous décrivent leurs dates respectives. Utiliser le tableau et les annexes ci-dessus pour la reprise.


### Bilan initial de la BULK 5 avant confrontation

Branche `work/cotiz` · [Bilan et preuves](https://github.com/kenzimayaka-glitch/NAXA/blob/work/cotiz/integration/FAMILLE-NAXA/docs/continuite-bulk5/cotiz.md)

**3 points verts · 5 jaunes · 5 rouges.** Vert signifie vérifié sur le périmètre indiqué. Jaune signifie partiellement réalisé ou vérifié. Rouge signifie bloqué ou sans preuve indispensable. Ces décomptes concernent les points suivis ici et ne mesurent pas un pourcentage de réalisation du produit.

| Statut | Point | Acquis ou constat | Suite ou preuve |
|---|---|---|---|
| 🟢 Vert | Android 14 | 4 tests JVM et un scénario instrumenté réussis, sans échec ni test ignoré. | [Rapport GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727269421). |
| 🟢 Vert | Connexion et récupération | Blocage des actions si le service manque, message FR/EN et changement de formulaire contrôlés. | Acquis pour le scénario testé. |
| 🟢 Vert | DRAW en réunion | Modes physique simulé et assisté, annulation et restauration réussis sous PostgreSQL 17 isolé. | [Preuve des quatre contrôles](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727387315). |
| 🟡 Jaune | Recherche de tontines | État vide et réinitialisation ajoutés. | Vérifier le parcours avec un catalogue autorisé. |
| 🟡 Jaune | PIN | Saisie masquée et effacement mis en place. | Tester limites, collage invalide et persistance du verrouillage avec les paramètres approuvés. |
| 🟡 Jaune | DRAW B2-16.01 et B2-16.02 | Des contrôles de gouvernance sont acquis en laboratoire. **61/61 non acquis**. | Terminer P1–P6, variantes de gouvernance, publication unique et recours sur web et Android. |
| 🔴 Rouge | Configuration | Sept paramètres absents au dernier [inventaire](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51701971125). | Raccorder à Gradle les valeurs approuvées listées ci-dessous et vérifier la cible. |
| 🔴 Rouge | KYC et droits | Qualification réelle sans preuve dans cette passe. | Vérifier identité, pièces, scanner et habilitations par rôle. |
| 🔴 Rouge | Paiement | Aucun débit réel qualifié ici. | Valider paiement, rapprochement et reçu sur cible autorisée. |
| 🟡 Jaune | Médias et notifications | Couverture de bout en bout à établir. | Vérifier voix, médias et réception FCM. |
| 🔴 Rouge | Signature | Clé de distribution non identifiée dans les preuves. | Confirmer la clé existante et tester le paquet signé. |
| 🟡 Jaune | Interface et accessibilité | Des extraits vidéo ont été consultés. La comparaison reste partielle. | Comparer les variantes du dépôt et du stockage, puis vérifier clair et sombre, petite largeur, texte agrandi et TalkBack. |
| 🔴 Rouge | Validation commerciale | La recette ciblée ne suffit pas pour autoriser la diffusion. | Lever les réserves, documenter les essais physiques et valider le candidat final. |

**Paramètres COTIZ** — `COTIZ_B1_ENDPOINT`, `COTIZ_DRAW_URL`, `COTIZ_INVITE_URL`, `COTIZ_PIN_MIN`, `COTIZ_PIN_ATTEMPTS`, `COTIZ_PIN_LOCK_MS`, `COTIZ_TERMS_VERSION`.

## Historique Android — états aux dates indiquées


Branche `work/cotiz` issue de `e7de4a7d`. Complément à `docs/cotiz/COTIZ_CONTINUITE.md`. Les réserves précédentes restent ouvertes.

## Modification et contrôle attendu

Les trois saisies PIN utilisent le clavier numérique masqué. Tester un collage non numérique, 13 chiffres, le minimum configuré et deux saisies successives après refus. Vérifier que le champ est vide après vérification et que le compteur de tentatives persiste. Le contrôle de configuration de production demeure obligatoire.

## Preuves

Workflow `android-cotiz.yml` ajouté à la racine GitHub. Compilation, tests JVM et compilation des tests instrumentés à confirmer. Aucune exécution sur appareil attestée. Extraits du stockage consultés (Cléa, SkillUp, Wueprey). Comparaison vidéo complète en attente.

## BULK 2

Effacement du PIN aux changements de contexte et du mot de passe au passage en arrière-plan. Vérifier le retour depuis une autre application.

Le filtre push confirme le déclenchement. Échec initial KSP dans naxa-services. Configuration Gradle à la demande sur les modules ciblés. [Contrôle de configuration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51690514824). Les tests instrumentés doivent encore être exécutés sur appareil ou émulateur.

## BULK 3 — Android 14

[Preuve JVM de la BULK 2](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51691319793) sur 273cf8b242b3a897757b6e32fbd283893f47f2a0 avec 4 tests réussis. Le workflow de branche poursuit avec les tests instrumentés et leur rapport XML. Contrôler la protection des identifiants et le retour depuis l’inscription sans requête réseau.

## BULK 4 — 25 décembre 2026

Contrôle de visibilité et effacement du mot de passe lors du changement de formulaire. Affichage du minimum et de la disponibilité des conditions.

Reprise du candidat 6ab2e25796a4d99fb27e32871eee191707b243ab après le [contrôle Android ciblé](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51698492924). Scénarios instrumentés cumulés précédents 14/14. Les tests de cette passe ciblent Bulk4JourneyTest et la navigation concernée. Ne pas assimiler ces résultats à une qualification en production.
