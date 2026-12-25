# 07 · NAXA Paiement

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

Branche `bulk/qualification-20261225` · [9d4ac613](https://github.com/kenzimayaka-glitch/NAXA/commit/9d4ac613c86f07b5255d2fa71e9a22d60c7d020f) · [Contrôle commun](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326)

## Acquis antérieurs conservés

Lecture des montants en français et en anglais sans multiplier les centimes nuls. Contrôle des dates impossibles, des codes sensibles, du compte et du rôle. 51 exécutions JVM sur 3 variantes, soit 17 par variante. Assemblage de débogage.

[ca5c817c · 51743096824](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51743096824)

## Contrôles ciblés

| Exigence | État | Résultat et environnement | Révision et preuve |
|---|:---:|---|---|
| Affectation et consentement | 🟢 | 3 tests JVM sur chacune des 3 variantes du compagnon. Compte, appareil, partenaire, droits de capture et session doivent encore correspondre au moment de transmettre. | [2c29e6d2](https://github.com/kenzimayaka-glitch/NAXA/commit/2c29e6d27658e5a132b5b07da6280f06d8d3fcb2) · [Actions 51752742554](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51752742554/job/159989186956) |

## Conditions restant à remplir

| État | Prochain contrôle | Responsable et dépendance |
|:---:|---|---|
| 🟡 | Rapprocher les deux preuves en présence d’un retard, d’un doublon ou d’un montant différent | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Vérifier qu’un SMS isolé ne crée ni reçu ni activation sur toutes les variantes | Équipe produit et recette · candidat intégré et données de test |
| 🔴 | Réaliser le rapprochement payeur et bénéficiaire avec consentement sur deux appareils et confirmer le reçu unique | Référent Paiement mobile et exploitation · accès, matériel ou visa requis |

Vérifier les parcours modifiés avec les références visuelles, les langues attendues, les deux thèmes, les grands caractères, le lecteur d’écran et le retour natif selon la plateforme.

La distribution exige une version identifiée, la preuve de son origine, la mise à niveau ou le retour arrière et la conservation des données. Aucun accord de publication n’est déduit de ce document.

[Registre des 25 périmètres](README.md) · [Révisions exactes](revisions.json)
