# NAXA Edu — BULK 5 du 25 décembre 2026

## État au 25 décembre 2026 — BULK 5

Branche `work/naxa-edu`

**4 points verts · 5 jaunes · 3 rouges.** Vert signifie vérifié sur le périmètre indiqué. Jaune signifie partiellement réalisé ou vérifié. Rouge signifie bloqué ou sans preuve indispensable. Ces décomptes concernent les points suivis ici et ne mesurent pas un pourcentage de réalisation du produit.

| Statut | Point | Acquis ou constat | Suite ou preuve |
|---|---|---|---|
| 🟢 Vert | Android 14 | 19 tests JVM et un scénario instrumenté réussis, sans échec ni test ignoré. | [Rapport GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727263284). |
| 🟢 Vert | Bourse aux livres | Plafonds invalides refusés, recherche vide et remise à zéro des six filtres vérifiées. | Acquis sur le scénario ciblé. |
| 🟢 Vert | Session de la bourse | Révocation contrôlée en test. | Acquis sur données de test. |
| 🟢 Vert | Release non signée | Paquet non débogable, libellés de fermeture de la démo absents des DEX. | [Preuve release](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51728223412). |
| 🟡 Jaune | Famille et bibliothèque | Démonstration limitée au debug. | Vérifier avec des comptes habilités les accès multi-enfants et multi-écoles, puis leur révocation. |
| 🟡 Jaune | Hors ligne | File locale et reprise après rotation travaillées. | Prouver la reprise après erreur, sans doublon, et la synchronisation sur la durée prévue. |
| 🟡 Jaune | Langues | Parcours anglais de démonstration contrôlé antérieurement. | Achever les contrôles FR, EN, arabe avec mise en page droite à gauche et fulfulde. |
| 🟡 Jaune | Parcours scolaires | La recette de la bourse couvre une partie du produit. | Documenter séparément admissions, transferts, notes, convocations, classes virtuelles et messagerie. |
| 🔴 Rouge | Minesecpay | Aucune preuve de paiement réel dans cette passe. | Qualifier le rapprochement et le reçu sur une cible autorisée. |
| 🔴 Rouge | Distribution | Seule la variante non signée a été contrôlée ici. | Signer le candidat puis vérifier installation et absence de démo sur appareil. |
| 🟡 Jaune | Interface et accessibilité | Des extraits vidéo ont été consultés. La comparaison reste partielle. | Comparer les variantes du dépôt et du stockage, puis vérifier clair et sombre, petite largeur, texte agrandi et TalkBack. |
| 🔴 Rouge | Validation commerciale | La recette ciblée ne suffit pas pour autoriser la diffusion. | Lever les réserves, documenter les essais physiques et valider le candidat final. |

## Détail des preuves et réserves


Branche `work/naxa-edu`. [BULK 4](../continuite-bulk4/campus237.md) · [Continuité Android](../../apps/android/campus237/CONTINUITE_JOBLY_20261225.md)

## Candidat Android

[GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727263284) sur `1bc5648d`. Rapports XML contrôlés, 19 tests JVM et un scénario instrumenté ciblé sur Android 14 réussis, aucun échec ni test ignoré.

La bourse aux livres refuse les plafonds négatifs, décimaux et trop longs sans en modifier le montant. Le compteur, l’état vide et la réinitialisation des six filtres rendent la recherche réversible. Le scénario vérifie les détails, les filtres et la révocation de session.

## Variante release

[Compilation GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51728223412) sur `8e1a2c9a`. Identifiant cm.naxa.campus237 vérifié, paquet non débogable et libellés FR/EN de fermeture de la démonstration absents des DEX. APK non signé contrôlé sur le runner, sans publication. SHA-256 `84ba854c40f8352a12615f6f32e717f7b897e44a4788a7adf77e07ea4414032a`. Reste à vérifier le comportement sur appareil avec la version signée.

## À reprendre

Contrôler la session famille et les habilitations réelles de la bibliothèque, puis les versions arabe et fulfulde. La démonstration reste en debug. Référence visuelle consultée sur le stockage, SkillUp de The Flutter Lover, pour la hiérarchie de l’action principale.

## Limites de cette passe

Références du dépôt et du stockage à conserver. Les extraits consultés ne couvrent pas toutes les variantes vidéo. La conformité visuelle exhaustive, les essais physiques et la qualification commerciale restent ouverts. Aucune mise en production.
