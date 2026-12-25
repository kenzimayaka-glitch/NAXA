# 09 · My NAXA

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

Branche `bulk/qualification-20261225` · [9d4ac613](https://github.com/kenzimayaka-glitch/NAXA/commit/9d4ac613c86f07b5255d2fa71e9a22d60c7d020f) · [Contrôle commun](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326)

## Acquis antérieurs conservés

Lecture des affectations et du rôle, second facteur lorsque requis, rejet des rôles inconnus et des droits contradictoires. 7 tests JVM et 4 Android, dont saisie, second facteur et révocation avec réponses simulées.

[2bde481e · 51746063129](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746063129)

## Contrôles ciblés

| Exigence | État | Résultat et environnement | Révision et preuve |
|---|:---:|---|---|
| Droits en cours de lecture | 🟢 | 8 tests JVM. Perte du droit pendant la requête, retrait d’affectation, retour après panne et second facteur. Les accès retirés imposent une nouvelle connexion. | [db226b58](https://github.com/kenzimayaka-glitch/NAXA/commit/db226b581aa8b8f000723aa0f1de145fba4a70d5) · [Actions 51753387603](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753387603/job/159991261414) |
| Indicateurs GrillaD et WideMeet | 🟢 | 32 tests Node du client et du raccordement. Relecture de la session et de l’affectation active, refus des rôles non autorisés, des chiffres invalides et d’une réponse obsolète. Transport simulé. | [751ef766](https://github.com/kenzimayaka-glitch/NAXA/commit/751ef76691e55b7539af26918c27b4f3307ce536) · [Actions 51753782955](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753782955/job/159992521322) |

## Conditions restant à remplir

| État | Prochain contrôle | Responsable et dépendance |
|:---:|---|---|
| 🟡 | Tester les affectations interapplications, l’essai de 72 h et les rappels | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Rapprocher commissions, support et abonnements avec les écritures d’origine | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Prouver au serveur le refus de confirmation de paiement par un ambassadeur | Équipe produit et recette · candidat intégré et données de test |
| 🔴 | Contrôler les affectations et la révocation sur les comptes hébergés autorisés | Référent Pilotage et exploitation · accès, matériel ou visa requis |

Vérifier les parcours modifiés avec les références visuelles, les langues attendues, les deux thèmes, les grands caractères, le lecteur d’écran et le retour natif selon la plateforme.

La distribution exige une version identifiée, la preuve de son origine, la mise à niveau ou le retour arrière et la conservation des données. Aucun accord de publication n’est déduit de ce document.

[Registre des 25 périmètres](README.md) · [Révisions exactes](revisions.json)
