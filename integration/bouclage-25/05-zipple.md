# 05 · ZIPPLE

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

## Qualification CTO du 25 décembre

**Commerce et paiements** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** 179 scénarios historiques · seuil 162. Les 222 recettes d’interface forment une autre liste. Les deux séries ne sont pas additionnées.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Pièces de caisse | 2/2 sur JVM. Taille, type annoncé et en-tête des pièces contrôlés avant traitement. | [eda5757a](https://github.com/kenzimayaka-glitch/NAXA/commit/eda5757a213a6a67b042f807ca5adca5295c8cd2) · [Actions 160053544257](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772674174/job/160053544257) | La lecture de l’en-tête ne valide pas le contenu complet du fichier. |

**Distribution** · zipple · Compilation Release · [8546fb1a](https://github.com/kenzimayaka-glitch/NAXA/commit/8546fb1aed0244ddad5742801149b1167d960d6e) · [Actions 160055454708](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773252933/job/160055454708). Sans signature commerciale.

**Prochaine validation** · Reprendre une commande depuis le QR de table et comparer le reçu après partage de l’addition.

### Derniers contrôles transversaux

- 🔴 [Projet FAMILLE-NAXA](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774466444/job/160059322913) · Contrôle des métadonnées refusé, HTTP 403. Le résultat concerne la liaison centrale. Les produits autonomes ont leurs propres vérifications.
- 🔴 [Livraison pilote](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774466444/job/160059322886) · Prérequis des APK pilotes BOOTIK et ZIPPLE incomplets.
- 🟢 [Références Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774569540/job/160059638798) · Contrôle collectif réussi pour les 19 identités attendues et la validité du certificat de transfert. Aucune preuve de mise à niveau du nouveau code ne s’en déduit.

## Historique et réserves antérieures

## Reprise du 25 décembre · contrôles complémentaires

[Source retenue d502346d](https://github.com/kenzimayaka-glitch/NAXA/commit/d502346ddcb59368e69020a6be7aee3e429c9ed6) · [Registre des preuves](REPRISE.md) · [Parcours restant à qualifier](#conditions-restant-à-remplir)

| Contrôle réussi | Source et tâche GitHub Actions | Limite de la preuve |
|---|---|---|
| 🟢 2/2 JVM. Refus du crédit ambigu ou mêlé à un code privé. | [0e96dbc3](https://github.com/kenzimayaka-glitch/NAXA/commit/0e96dbc38785ae1d1205cbe2be2591fc74837c65) · [Tâche 160028130876](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51764805265/job/160028130876) | Notification réelle et rattachement à la bonne commande ouverts. |
| 🟢 8/8 Node dont sept sous-tests. Chromium et PostgreSQL jetable avec les fonctions métier des deux stocks. ZIPPLE 17 → 14 → 17 et GrillaD 2 → 0 → 2, commande concurrente, reprise, erreurs de site, annulations et restitutions uniques. | [c0e45a07](https://github.com/kenzimayaka-glitch/NAXA/commit/c0e45a076ec6f3f3b9a3bdb0ebf462def4233eee) · [Tâche 160030079717](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51765416323/job/160030079717) | Fixtures de schéma, identité et transport simulés, pas de synchronisation hébergée ni de restauration Google. |

Le résultat vaut pour le scénario et la révision cités. Les conditions commerciales restent ouvertes.

## Références de la campagne antérieure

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
| 🟡 | Valider la restauration Web multisite et le retour des stocks sur les deux clients en conditions réseau réelles | Équipe produit et recette · candidat intégré et données de test |
| 🔴 | Recevoir la notification sur un appareil autorisé et ouvrir la bonne commande | Référent Restauration et exploitation · accès, matériel ou visa requis |

Vérifier les parcours modifiés avec les références visuelles, les langues attendues, les deux thèmes, les grands caractères, le lecteur d’écran et le retour natif selon la plateforme.

La distribution exige une version identifiée, la preuve de son origine, la mise à niveau ou le retour arrière et la conservation des données. Aucun accord de publication n’est déduit de ce document.

[Registre des 25 périmètres](README.md) · [Révisions de la reprise](reprise.json) · [Révisions antérieures](revisions.json)
