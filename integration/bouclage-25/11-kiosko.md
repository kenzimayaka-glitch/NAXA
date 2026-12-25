# 11 · KIOSKO

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

## Qualification CTO du 25 décembre

**CTO et intégration** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** Périmètre complet à dénombrer. Les contrôles disponibles ne suffisent pas pour calculer un taux de livraison.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Clôture et reçu PDF | 7/7 sur Android 15, dont deux nouveaux contrôles. Le changement de site réinitialise la pièce. Une restauration interrompue suspend l’export jusqu’à une relecture cohérente. | [7d1ad45a](https://github.com/kenzimayaka-glitch/NAXA/commit/7d1ad45ae24e0d9227b83f15e2b8baa2736d6946) · [Actions 160052859038](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772461410/job/160052859038) | Port de caisse simulé. Huit critères SMS suspendus et exclus. |

**Distribution** · kiosko · APK non signé · [0c1e601d](https://github.com/kenzimayaka-glitch/NAXA/commit/0c1e601d149955c83e7104c0a11b31a1672efc78) · [Actions 160053035274](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772514751/job/160053035274). Sans signature commerciale.

**Prochaine validation** · Vérifier les mêmes droits et les reçus sur deux sites du service autorisé.

### Derniers contrôles transversaux

- 🔴 [Projet FAMILLE-NAXA](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774466444/job/160059322913) · Contrôle des métadonnées refusé, HTTP 403. Le résultat concerne la liaison centrale. Les produits autonomes ont leurs propres vérifications.
- 🟢 [Références Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774569540/job/160059638798) · Contrôle collectif réussi pour les 19 identités attendues et la validité du certificat de transfert. Aucune preuve de mise à niveau du nouveau code ne s’en déduit.

## Historique et réserves antérieures

## Reprise du 25 décembre · contrôles complémentaires

[Source retenue d502346d](https://github.com/kenzimayaka-glitch/NAXA/commit/d502346ddcb59368e69020a6be7aee3e429c9ed6) · [Registre des preuves](REPRISE.md) · [Parcours restant à qualifier](#conditions-restant-à-remplir)

| Contrôle réussi | Source et tâche GitHub Actions | Limite de la preuve |
|---|---|---|
| 🟢 8 essais Android 15. Actualiser relit le journal après une panne. Une seule clôture est envoyée. Les soldes contradictoires restent masqués. Le reçu PDF est écrit et relu. | [9f9f6e7b](https://github.com/kenzimayaka-glitch/NAXA/commit/9f9f6e7b6534ecaa7452c10d04c8c43009b30022) · [Tâche 160028157871](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51764814062/job/160028157871) | Serveur de caisse simulé. Refaire le parcours entre deux sites autorisés. |

Le résultat vaut pour le scénario et la révision cités. Les conditions commerciales restent ouvertes.

## Références de la campagne antérieure

Branche `bulk/qualification-20261225` · [9d4ac613](https://github.com/kenzimayaka-glitch/NAXA/commit/9d4ac613c86f07b5255d2fa71e9a22d60c7d020f) · [Contrôle commun](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326)

## Acquis antérieurs conservés

Le lanceur peut utiliser l’identité KS, Auth et le contexte KIOSKO. Vérification du titulaire et des droits, jetons en mémoire seulement. 30 tests JVM et 12 Android, dont connexion et révocation avec réponses simulées.

[2bde481e · 51746063129](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746063129)

## Contrôles ciblés

| Exigence | État | Résultat et environnement | Révision et preuve |
|---|:---:|---|---|
| Accès agent et changement de site | 🟢 | 6 tests JVM. Une réponse tardive après fermeture, une autre affectation ou un changement obligatoire de mot de passe ne permettent pas de rouvrir le site. | [db226b58](https://github.com/kenzimayaka-glitch/NAXA/commit/db226b581aa8b8f000723aa0f1de145fba4a70d5) · [Actions 51753387603](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753387603/job/159991261783) |

## Conditions restant à remplir

| État | Prochain contrôle | Responsable et dépendance |
|:---:|---|---|
| 🟡 | Enchaîner saisie autorisée, reçu PDF, clôture et reprise intersites | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Vérifier console agent, consentement média, Vigil, IA et Web | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Maintenir séparément les huit critères SMS suspendus, sans les compter comme réussis | Équipe produit et recette · candidat intégré et données de test |
| 🔴 | Confirmer le domaine canonique et l’autorisation des usages SMS concernés | Référent Point de vente et exploitation · accès, matériel ou visa requis |

Vérifier les parcours modifiés avec les références visuelles, les langues attendues, les deux thèmes, les grands caractères, le lecteur d’écran et le retour natif selon la plateforme.

La distribution exige une version identifiée, la preuve de son origine, la mise à niveau ou le retour arrière et la conservation des données. Aucun accord de publication n’est déduit de ce document.

[Registre des 25 périmètres](README.md) · [Révisions de la reprise](reprise.json) · [Révisions antérieures](revisions.json)
