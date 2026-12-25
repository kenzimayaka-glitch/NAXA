# 06 · GrillaD

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

Branche `bulk/qualification-20261225` · [9d4ac613](https://github.com/kenzimayaka-glitch/NAXA/commit/9d4ac613c86f07b5255d2fa71e9a22d60c7d020f) · [Contrôle commun](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326)

## Acquis antérieurs conservés

Lot hors ligne isolé par utilisateur, site, caisse et jour. Un article retiré ou dont le prix change bloque l’envoi. 67 tests JVM et 3 Android. GRILLADUI

[c99191de · 51745452306](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51745452306) · [e0379d70 · 51746824243](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746824243)

## Contrôles ciblés

| Exigence | État | Résultat et environnement | Révision et preuve |
|---|:---:|---|---|
| Reprise des lots de vente | 🟢 | 1 essai Android 15. Deux instances partagent la même file chiffrée. Écritures concurrentes, doublon de ligne, mauvais site et ordre de reprise contrôlés. | [7f288909](https://github.com/kenzimayaka-glitch/NAXA/commit/7f2889090d40476af91db4e6e539db239e4ed321) · [Actions 51753315688](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753315688/job/159991030770) |
| Annulation après perte de réponse | 🟢 | 7 contrôles communs avec ZIPPLE. Deux portions réservées puis rendues une seule fois. Deuxième commande refusée faute de stock. Accusé invalide rejeté. Fonctions métier sur PostgreSQL jetable, transport simulé. | [5d7bf722](https://github.com/kenzimayaka-glitch/NAXA/commit/5d7bf722d174bdde31edeeed0f0dc3005dc366d0) · [Actions 51754933723](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51754933723/job/159996293085) |

## Conditions restant à remplir

| État | Prochain contrôle | Responsable et dépendance |
|:---:|---|---|
| 🟡 | Clôturer les exigences C01 à C03, dont intrants, pertes, primes et objectifs | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Rapprocher la clôture et les deux inventaires après une annulation entre applications | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Vérifier les photos, leur réouverture et la récupération du dossier | Équipe produit et recette · candidat intégré et données de test |
| 🔴 | Valider le circuit de restauration Google et les recettes sur les deux installations autorisées | Référent Grillades et exploitation · accès, matériel ou visa requis |

Vérifier les parcours modifiés avec les références visuelles, les langues attendues, les deux thèmes, les grands caractères, le lecteur d’écran et le retour natif selon la plateforme.

La distribution exige une version identifiée, la preuve de son origine, la mise à niveau ou le retour arrière et la conservation des données. Aucun accord de publication n’est déduit de ce document.

[Registre des 25 périmètres](README.md) · [Révisions exactes](revisions.json)
