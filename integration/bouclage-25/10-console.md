# 10 · Console centrale

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

## Qualification CTO du 25 décembre

**CTO et intégration** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** Périmètre complet à dénombrer. Les contrôles disponibles ne suffisent pas pour calculer un taux de livraison.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Récupération ZIPPLE | Tests du client et parcours Chromium. Refus d’un acquittement portant un autre identifiant. Retour à la connexion sans conserver la demande. | [649cd9d9](https://github.com/kenzimayaka-glitch/NAXA/commit/649cd9d9839086da346a92091ba391ba3ac8b0af) · [Actions 160054010306](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772816019/job/160054010306) | La disparition de la file ne prouve pas la révocation des anciennes sessions. |
| 🟢 Indicateurs GrillaD et WideMeet | Chromium sur l’écran de diagnostic. L’affichage est limité au produit sélectionné et écarté en sortie de page, changement de session ou retrait des droits. | [8b8b018d](https://github.com/kenzimayaka-glitch/NAXA/commit/8b8b018d546b7ad31629d99717f3ff6d78b0f753) · [Actions 160055753011](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773343882/job/160055753011) | Transport de test. Les habilitations des comptes réels restent à qualifier. |
| 🟢 Assistance WideMeet | La réponse tardive d’un autre opérateur et la réponse visant un autre ticket sont refusées. Le retrait du rôle ferme le panneau. | [bdd0a666](https://github.com/kenzimayaka-glitch/NAXA/commit/bdd0a666926764e64c7c77109e96fe6d6003f180) · [Actions 160054325776](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772913412/job/160054325776) | Composant isolé, hors session réelle. |

**Prochaine validation** · Vérifier le journal et la révocation sur une instance autorisée.

### Derniers contrôles transversaux

- 🔴 [Projet FAMILLE-NAXA](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774466444/job/160059322913) · Contrôle des métadonnées refusé, HTTP 403. Le résultat concerne la liaison centrale. Les produits autonomes ont leurs propres vérifications.

## Historique et réserves antérieures

## Reprise du 25 décembre · contrôles complémentaires

[Source retenue d502346d](https://github.com/kenzimayaka-glitch/NAXA/commit/d502346ddcb59368e69020a6be7aee3e429c9ed6) · [Registre des preuves](REPRISE.md) · [Parcours restant à qualifier](#conditions-restant-à-remplir)

| Contrôle réussi | Source et tâche GitHub Actions | Limite de la preuve |
|---|---|---|
| 🟢 4 tests Node et un parcours Chromium. Relecture avant réinitialisation. Le passage d’une demande en traitement bloque la deuxième tentative et efface la saisie. | [a9a68a3c](https://github.com/kenzimayaka-glitch/NAXA/commit/a9a68a3c445fe9e83265bc880cc31414b3128388) · [Tâche 160028842623](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51765027072/job/160028842623) | API simulée. Le second facteur réel reste à qualifier. |
| 🟢 PostgreSQL 17 jetable et adaptateur ZIPPLE. La tentative interrompue et sa reprise laissent quatre écritures d’audit. L’accès et le renouvellement antérieurs sont refusés. La nouvelle session peut écrire. | [a9a68a3c](https://github.com/kenzimayaka-glitch/NAXA/commit/a9a68a3c445fe9e83265bc880cc31414b3128388) · [Tâche 160028842678](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51765027072/job/160028842678) | Ce contrôle porte sur le schéma ZIPPLE isolé. |

Le résultat vaut pour le scénario et la révision cités. Les conditions commerciales restent ouvertes.

## Références de la campagne antérieure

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
| 🟡 | Vérifier sur le serveur autorisé le journal et la révocation déjà validés sur PostgreSQL jetable | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Rapprocher les commandes GrillaD et le support WideMeet avec les habilitations réelles | Équipe produit et recette · candidat intégré et données de test |
| 🔴 | Identifier la cible de la console Cloudflare et prouver le retour à la version précédente | Référent Administration et exploitation · accès, matériel ou visa requis |

Vérifier les parcours modifiés avec les références visuelles, les langues attendues, les deux thèmes, les grands caractères, le lecteur d’écran et le retour natif selon la plateforme.

La distribution exige une version identifiée, la preuve de son origine, la mise à niveau ou le retour arrière et la conservation des données. Aucun accord de publication n’est déduit de ce document.

[Registre des 25 périmètres](README.md) · [Révisions de la reprise](reprise.json) · [Révisions antérieures](revisions.json)
