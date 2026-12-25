# 10 · Console centrale

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

Branche `bulk/qualification-20261225` · [9d4ac613](https://github.com/kenzimayaka-glitch/NAXA/commit/9d4ac613c86f07b5255d2fa71e9a22d60c7d020f) · [Contrôle commun](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326)

## Acquis antérieurs conservés

La nouvelle lecture annule la sélection et efface le mot de passe temporaire. Après traitement, la liste est relue avant confirmation. La perte de droits ferme la session locale. 2 tests du client et parcours Chromium avec serveur simulé. Second facteur, retrait pendant la saisie et refus d’accès.

[fe2aa877 · 51744717205](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51744717205)

## Contrôles ciblés

| Exigence | État | Résultat et environnement | Révision et preuve |
|---|:---:|---|---|
| Second facteur et récupération | 🟢 | 3 tests Node et un parcours Chromium simulé. Un jeton inchangé après TOTP est refusé. Récupération unique, nouvelle lecture de la file et fermeture sur refus. | [751ef766](https://github.com/kenzimayaka-glitch/NAXA/commit/751ef76691e55b7539af26918c27b4f3307ce536) · [Actions 51753782955](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753782955/job/159992521701) |

## Conditions restant à remplir

| État | Prochain contrôle | Responsable et dépendance |
|:---:|---|---|
| 🟡 | Vérifier le journal d’audit et l’invalidation distante de l’ancienne session | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Rapprocher les commandes GrillaD et le support WideMeet avec les habilitations réelles | Équipe produit et recette · candidat intégré et données de test |
| 🔴 | Identifier la cible de la console Cloudflare et prouver le retour à la version précédente | Référent Administration et exploitation · accès, matériel ou visa requis |

Vérifier les parcours modifiés avec les références visuelles, les langues attendues, les deux thèmes, les grands caractères, le lecteur d’écran et le retour natif selon la plateforme.

La distribution exige une version identifiée, la preuve de son origine, la mise à niveau ou le retour arrière et la conservation des données. Aucun accord de publication n’est déduit de ce document.

[Registre des 25 périmètres](README.md) · [Révisions exactes](revisions.json)
