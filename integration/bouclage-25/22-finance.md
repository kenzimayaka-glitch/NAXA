# 22 · NAXA Finance

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

Branche `work/naxa-finance` · [cb9ad07b](https://github.com/kenzimayaka-glitch/NAXA/commit/cb9ad07bbc69c817f6837ab6e7516161e161660f) · [Contrôle commun](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326)

## Acquis antérieurs conservés

Contrôle des références de vente et règlement entre dossiers. Reprise d’un rejet sans recréer les lignes déjà reçues. 24 tests unitaires et contrôle de base isolée. 12 tests Android réussis.

[b3323c29 · 51746713728](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746713728)

## Contrôles ciblés

| Exigence | État | Résultat et environnement | Révision et preuve |
|---|:---:|---|---|
| Correction tactile financière | 🟢 | Android 15 et PostgreSQL 17 jetable. Rejet de la valeur inchangée, annulation, panne puis reprise et deux journaux relus. | [f65ce81b](https://github.com/kenzimayaka-glitch/NAXA/commit/f65ce81b881b7db03be8bf87dcbab44702873e51) · [Actions 51752732821](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51752732821/job/159989155277) |
| Pointage avant lettrage | 🟢 | 7 tests JVM et 1 essai Android. Contrôle des doublons et des références ambiguës, y compris les variantes de casse Unicode. | [9691c203](https://github.com/kenzimayaka-glitch/NAXA/commit/9691c203a76d9159fa231c619ed31b732408ead6) · [Actions 51754164866](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51754164866/job/159993768653) · [APK de démonstration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51754164866/artifacts/17835214255) |

## Conditions restant à remplir

| État | Prochain contrôle | Responsable et dépendance |
|:---:|---|---|
| 🟡 | Documenter les 128 parcours, dont 16 partiels | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Contrôler la séparation saisie et approbation, les pièces, écritures, doublons et dépassements | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Relier trésorerie, achats, actifs, fiscalité, exercices, DSF, annexes et consolidation | Équipe produit et recette · candidat intégré et données de test |
| 🔴 | Faire valider les états de référence et les règles fiscales applicables | Référent Comptabilité et exploitation · accès, matériel ou visa requis |

[Exigences détaillées](EXIGENCES.md) · Les résultats partiels du registre restent distincts des essais ciblés de cette fiche.

Vérifier les parcours modifiés avec les références visuelles, les langues attendues, les deux thèmes, les grands caractères, le lecteur d’écran et le retour natif selon la plateforme.

La distribution exige une version identifiée, la preuve de son origine, la mise à niveau ou le retour arrière et la conservation des données. Aucun accord de publication n’est déduit de ce document.

[Registre des 25 périmètres](README.md) · [Révisions exactes](revisions.json)
