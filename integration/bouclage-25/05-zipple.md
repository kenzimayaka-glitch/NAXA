# 05 · ZIPPLE

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

Branche `bulk/qualification-20261225` · [9d4ac613](https://github.com/kenzimayaka-glitch/NAXA/commit/9d4ac613c86f07b5255d2fa71e9a22d60c7d020f) · [Contrôle commun](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326)

## Acquis antérieurs conservés

Conservation des paniers incertains, rejet des champs ambigus et des SMS avec deux paiements ou une date impossible. 32 tests JVM et 5 Android. Une autre campagne confirme l’enrôlement Firebase sur appareil jetable.

[368f7d74 · 51745246165](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51745246165) · [d57d38c3 · 51742025292](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51742025292)

## Contrôles ciblés

| Exigence | État | Résultat et environnement | Révision et preuve |
|---|:---:|---|---|
| Addition fractionnée après interruption | 🟢 | 1 essai Android 15. Une seconde demande ne remplace pas le règlement en attente. Une réponse tardive ne supprime pas le règlement suivant. Séparation par site. | [7f288909](https://github.com/kenzimayaka-glitch/NAXA/commit/7f2889090d40476af91db4e6e539db239e4ed321) · [Actions 51753315688](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753315688/job/159991030336) |
| Liaison avec GrillaD | 🟢 | 7 contrôles Node, Chromium et PostgreSQL local. Partage avec consentement, ticket distinct, changement de site, retrait d’accès et réouverture. L’inventaire témoin ZIPPLE simulé reste à 17. | [5d7bf722](https://github.com/kenzimayaka-glitch/NAXA/commit/5d7bf722d174bdde31edeeed0f0dc3005dc366d0) · [Actions 51754933723](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51754933723/job/159996293085) |

## Conditions restant à remplir

| État | Prochain contrôle | Responsable et dépendance |
|:---:|---|---|
| 🟡 | Enchaîner QR de table, commande, cuisine, addition fractionnée et reçu | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Comparer les deux stocks indépendants après annulation et tester la restauration Web multisite | Équipe produit et recette · candidat intégré et données de test |
| 🔴 | Recevoir la notification sur un appareil autorisé et ouvrir la bonne commande | Référent Restauration et exploitation · accès, matériel ou visa requis |

Vérifier les parcours modifiés avec les références visuelles, les langues attendues, les deux thèmes, les grands caractères, le lecteur d’écran et le retour natif selon la plateforme.

La distribution exige une version identifiée, la preuve de son origine, la mise à niveau ou le retour arrière et la conservation des données. Aucun accord de publication n’est déduit de ce document.

[Registre des 25 périmètres](README.md) · [Révisions exactes](revisions.json)
