# 03 · LOYABLE

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

Branche `bulk/qualification-20261225` · [9d4ac613](https://github.com/kenzimayaka-glitch/NAXA/commit/9d4ac613c86f07b5255d2fa71e9a22d60c7d020f) · [Contrôle commun](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326)

## Acquis antérieurs conservés

Retrait du QR en cas de perte du rôle ou d’expiration. Contrôle périodique et avant export. Une erreur propose une nouvelle lecture. 48 tests JVM et 1 scénario Android de retrait du QR. Une autre campagne a validé la liaison avec Services dans deux sessions de navigateur avec données synthétiques.

[c99191de · 51745452306](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51745452306) · [1df92853 · 51742223204](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51742223204)

## Contrôles ciblés

| Exigence | État | Résultat et environnement | Révision et preuve |
|---|:---:|---|---|
| Devis après changement de mission | 🟢 | 1 parcours Compose, Android 15. Le bailleur ne peut pas accepter une ancienne décision si le montant ou l’état a changé après relecture. | [57a85df8](https://github.com/kenzimayaka-glitch/NAXA/commit/57a85df837075b01ca6f7c31431a2802954dc4c8) · [Actions 51752928209](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51752928209/job/159989801237) |
| Restauration des archives | 🟢 | 2 essais Android 15. Le bailleur peut prévisualiser et confirmer la restauration. Une archive d’une autre organisation est rejetée avant tout appel métier. Transport Google simulé. | [a8726f57](https://github.com/kenzimayaka-glitch/NAXA/commit/a8726f57c199d92b1499cbdc0b3ab13fbe2451ef) · [Actions 51754666959](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51754666959/job/159995400938) |

La [recette Web sous deux sessions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51751271795/job/159984534139) couvre le devis, la décision, la clôture, le refus, la révocation et le rejeu sur environnement isolé. Les essais Android de cette passe restent séparés.

## Conditions restant à remplir

| État | Prochain contrôle | Responsable et dépendance |
|:---:|---|---|
| 🟡 | Clôturer chaque critère C01 à C12 avec ses pièces | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Prouver le rappel à 72 h et la réapparition du QR après réabonnement | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Rapprocher paiement, quittance unique, contact et retrait de l’annonce | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Rejouer tout le circuit avec deux clients Android sur le même serveur | Équipe produit et recette · candidat intégré et données de test |
| 🔴 | Confirmer la restauration Google sur le compte du bailleur et l’abonnement de référence | Référent Immobilier et exploitation · accès, matériel ou visa requis |

Vérifier les parcours modifiés avec les références visuelles, les langues attendues, les deux thèmes, les grands caractères, le lecteur d’écran et le retour natif selon la plateforme.

La distribution exige une version identifiée, la preuve de son origine, la mise à niveau ou le retour arrière et la conservation des données. Aucun accord de publication n’est déduit de ce document.

[Registre des 25 périmètres](README.md) · [Révisions exactes](revisions.json)
