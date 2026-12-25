# 09 · My NAXA

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

## Qualification CTO du 25 décembre

**CTO et intégration** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** Périmètre complet à dénombrer. Les contrôles disponibles ne suffisent pas pour calculer un taux de livraison.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Abonnements et commissions | 15/15 sur Node, dont quatre contrôles ajoutés. Une référence partagée est écartée sur toutes les lignes. Cinq produits distincts testés. Revoir une première activation ne génère aucune commission de renouvellement. | [649cd9d9](https://github.com/kenzimayaka-glitch/NAXA/commit/649cd9d9839086da346a92091ba391ba3ac8b0af) · [Actions 160054010647](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772816019/job/160054010647) | Traitement de rapprochement en lecture sur données fictives. Aucune écriture dans la comptabilité. |
| 🟢 Rappels avant et après l’échéance | 13/13 sur Node. Les rappels de H48 et H72 sont revalidés au moment de la remise. Paiement, blocage ou changement de destinataire les suppriment. Deux connexions SQLite, cinq produits et cinq clés uniques après réouverture. | [8b8b018d](https://github.com/kenzimayaka-glitch/NAXA/commit/8b8b018d546b7ad31629d99717f3ff6d78b0f753) · [Actions 160055753011](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773343882/job/160055753011) | Horloge et comptes synthétiques. Aucun envoi ni ordonnanceur de production. |

**Prochaine validation** · Relier chaque droit à l’écriture et à son bénéficiaire sur une instance habilitée.

## Historique et réserves antérieures

## Reprise du 25 décembre · contrôles complémentaires

[Source retenue d502346d](https://github.com/kenzimayaka-glitch/NAXA/commit/d502346ddcb59368e69020a6be7aee3e429c9ed6) · [Registre des preuves](REPRISE.md) · [Parcours restant à qualifier](#conditions-restant-à-remplir)

| Contrôle réussi | Source et tâche GitHub Actions | Limite de la preuve |
|---|---|---|
| 🟢 9 tests JVM. Le second facteur doit renouveler le jeton sans changer de titulaire. Les tests couvrent aussi le retrait de droits et l’interruption. | [9f9f6e7b](https://github.com/kenzimayaka-glitch/NAXA/commit/9f9f6e7b6534ecaa7452c10d04c8c43009b30022) · [Tâche 160028158256](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51764814062/job/160028158256) | L’identité est simulée. |
| 🟢 34 tests Node et construction Web. La console relit les droits WideMeet après les indicateurs. Un jeton provisoire inchangé est refusé. | [a9a68a3c](https://github.com/kenzimayaka-glitch/NAXA/commit/a9a68a3c445fe9e83265bc880cc31414b3128388) · [Tâche 160028842268](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51765027072/job/160028842268) | Transport simulé pour GrillaD et WideMeet. |
| 🟢 35 tests Node. À 48 h et 72 h, le rappel respecte l’affectation. Les crédits ZIPPLE, LOYABLE, GrillaD, BOOTIK et Services restent liés au compte et au forfait. La reprise conserve la référence de paiement. | [e929f2c8](https://github.com/kenzimayaka-glitch/NAXA/commit/e929f2c8428fdfb560608c92dfdcb825c1ab2241) · [Tâche 160030265026](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51765473185/job/160030265026) | Horloge et adaptateurs simulés. Restent le programme d’envoi réel et la vérification du livre de commissions. |
| 🟢 PostgreSQL 17 isolé. L’ambassadeur ne peut ni lire ni confirmer la déclaration. Une saisie administrateur est horodatée au serveur. Une interruption, un écart de montant, le rejeu et une révocation laissent une seule preuve en attente. | [8f5dd0ac](https://github.com/kenzimayaka-glitch/NAXA/commit/8f5dd0acceb77323cdc3f22d6d59ba702c3510d7) · [Tâche 160030550188](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51765562268/job/160030550188) | Brouillon du serveur corrigé après l’échec 51765482166. Aucune modification du serveur hébergé. |

Le résultat vaut pour le scénario et la révision cités. Les conditions commerciales restent ouvertes.

## Références de la campagne antérieure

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
| 🟡 | Confirmer sur une instance autorisée le refus ambassadeur déjà prouvé sur le schéma de recette | Équipe produit et recette · candidat intégré et données de test |
| 🔴 | Contrôler les affectations et la révocation sur les comptes hébergés autorisés | Référent Pilotage et exploitation · accès, matériel ou visa requis |

Vérifier les parcours modifiés avec les références visuelles, les langues attendues, les deux thèmes, les grands caractères, le lecteur d’écran et le retour natif selon la plateforme.

La distribution exige une version identifiée, la preuve de son origine, la mise à niveau ou le retour arrière et la conservation des données. Aucun accord de publication n’est déduit de ce document.

[Registre des 25 périmètres](README.md) · [Révisions de la reprise](reprise.json) · [Révisions antérieures](revisions.json)
