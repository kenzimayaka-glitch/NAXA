# COTIZ — BULK 5 du 25 décembre 2026

## État au 25 décembre 2026 — BULK 5

Branche `work/cotiz`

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

## Détail des preuves et réserves


Branche `work/cotiz`. [BULK 4](../continuite-bulk4/cotiz.md) · [Continuité Android](../../apps/android/cotiz/CONTINUITE_JOBLY_20261225.md)

## Candidat Android

[GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727269421) sur `ff88286a`. Rapports XML contrôlés, 4 tests JVM et un scénario instrumenté ciblé sur Android 14 réussis, aucun échec ni test ignoré.

Après la limitation HTTP 429 de Maven Central, le même job relancé a réussi. Le scénario couvre les conditions d’accès à la connexion et à la récupération. L’interface FR/EN signale le service indisponible, efface le mot de passe au changement de formulaire et permet de réinitialiser une recherche de tontine vide.

## DRAW — clôture 61/61 non acquise

[PostgreSQL 17 isolé](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727387315) sur `ba52efa2`. Quatre contrôles réussis avec données synthétiques, réunion physique simulée, mode assisté, annulation et restauration de l’historique et des tours. Le script vérifie notamment les refus d’auto-approbation, de double publication et de validation pendant une contestation. Aucun accès à une base hébergée. Conserver le dénominateur 61. Finaliser B2-16.01 et B2-16.02 sur P1–P6 avec toutes les variantes de gouvernance, une cible autorisée et les preuves de bout en bout web et Android.

## À reprendre

[Inventaire précédent](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51701971125) à compléter dans le contexte de recette pour COTIZ_B1_ENDPOINT, COTIZ_DRAW_URL, COTIZ_INVITE_URL, COTIZ_PIN_MIN, COTIZ_PIN_ATTEMPTS, COTIZ_PIN_LOCK_MS et COTIZ_TERMS_VERSION. Relier les paramètres approuvés à Gradle avant de qualifier les services, le KYC, les paiements et la signature.

## Limites de cette passe

Références du dépôt et du stockage à conserver. Les extraits consultés ne couvrent pas toutes les variantes vidéo. La conformité visuelle exhaustive, les essais physiques et la qualification commerciale restent ouverts. Aucune mise en production.
