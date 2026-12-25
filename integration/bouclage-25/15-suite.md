# 15 · SUITE by Naxa

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

## Qualification CTO du 25 décembre

**Opérations et terrain** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** 38 critères de recette · seuil 35. Référence Hôtellerie du 9 décembre, 22 validations en laboratoire, 7 partielles et 9 à qualifier.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Chambres et QR | 1/1 sur serveur SQLite de laboratoire. Rejet d’une chambre substituée, d’un jeton expiré ou révoqué en cours de lecture. Deux chambres et trois traces après réouverture. | [f8326612](https://github.com/kenzimayaka-glitch/NAXA/commit/f8326612190aae177c1fab674b09aa678a26b065) · [Actions 160054067097](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772834099/job/160054067097) | Aucun QR de production. Les 72 heures ne sont pas simulées. |

**Prochaine validation** · Relier séjour, folio et caisse puis relever H0, H24, H48 et H72 sur les deux téléphones.

### Derniers contrôles transversaux

- 🔴 [Projet FAMILLE-NAXA](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774466444/job/160059322913) · Contrôle des métadonnées refusé, HTTP 403. Le résultat concerne la liaison centrale. Les produits autonomes ont leurs propres vérifications.

## Historique et réserves antérieures

## Reprise du 25 décembre · contrôles complémentaires

[Source retenue d502346d](https://github.com/kenzimayaka-glitch/NAXA/commit/d502346ddcb59368e69020a6be7aee3e429c9ed6) · [Registre des preuves](REPRISE.md) · [Parcours restant à qualifier](#conditions-restant-à-remplir)

| Contrôle réussi | Source et tâche GitHub Actions | Limite de la preuve |
|---|---|---|
| 🟢 Essais isolés de taxe, folio, caisse et ménage. Après une interruption et une nouvelle tentative, un mouvement et une facture. Les écarts, habilitations et exports PDF et XLSX sont contrôlés. | [117b17b6](https://github.com/kenzimayaka-glitch/NAXA/commit/117b17b6fb0bb012bf9fae8db652e589e732ad98) · [Tâche 160028845691](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51765028092/job/160028845691) | L’endurance réelle sur deux appareils de H0 à H72 reste indispensable. |
| 🟢 Deux hôtels, mêmes références. Une interruption à la deuxième nuit laisse zéro écriture. Après trois demandes concurrentes et l’arrêt forcé de trois serveurs avant réponse, la reprise conserve deux réservations de 30 000 et 48 000 FCFA et quatre nuitées. Les quatre accès entre hôtels sont refusés. | [6f835d2b](https://github.com/kenzimayaka-glitch/NAXA/commit/6f835d2b891bac90fe95b749a24da7338697dd22) · [Tâche 160034232123](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51766692895/job/160034232123) | HTTP local, SQLite jetable et Node.js 22. Aucun appareil physique ni mesure d’endurance. |

Le résultat vaut pour le scénario et la révision cités. Les conditions commerciales restent ouvertes.

## Références de la campagne antérieure

Branche `work/suite-by-naxa` · [3e2cad8c](https://github.com/kenzimayaka-glitch/NAXA/commit/3e2cad8ce0c3b03553416db538d76bb9781be3d7) · [Contrôle commun](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326)

## Acquis antérieurs conservés

Devis avec disponibilités, réservation unique pour deux demandes concurrentes et rejeu après perte de réponse et recréation de l’écran. 22 tests Android et concurrence SQLite sur deux connexions. Référence conservée en mémoire. Sur l’assemblage commun, trois tests de navigation et de devis ont réussi.

[ff390b56 · 51745011656](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51745011656) · [f89c57da · 51748645466](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51748645466)

## Contrôles ciblés

| Exigence | État | Résultat et environnement | Révision et preuve |
|---|:---:|---|---|
| Réservation après arrêt du processus | 🟢 | Deux processus Android. Accusé perdu puis reprise avec la même référence. Un autre agent est exclu. Une réservation et deux nuitées relues en SQLite. | [6edb5feb](https://github.com/kenzimayaka-glitch/NAXA/commit/6edb5feb76e7207b7e72cda3d2ea4b67d710bc8c) · [Actions 51752690422](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51752690422/job/159989017126) |
| Folio, caisse, départ et ménage | 🟢 | Séjour synthétique, taxe illustrative, sous-paiement refusé. Après la panne, une écriture, une facture et un départ. Ménage réservé à l’employé affecté. | [0abf0131](https://github.com/kenzimayaka-glitch/NAXA/commit/0abf0131913b324415247148d3f0cafbb7f5b500) · [Actions 51753433682](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753433682/job/159991409020) |

## Conditions restant à remplir

| État | Prochain contrôle | Responsable et dépendance |
|:---:|---|---|
| 🟡 | Qualifier les séjours complets, le folio, les règles de taxe et la clôture de caisse | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Croiser les profils de ménage et les accès de plusieurs hôtels | Équipe produit et recette · candidat intégré et données de test |
| 🔴 | Recueillir les quatre relevés de deux appareils à H0, H24, H48 et H72 | Référent Hôtellerie et exploitation · accès, matériel ou visa requis |
| 🔴 | Confirmer la cible Cloudflare et les règles fiscales de l’hôtel | Référent Hôtellerie et exploitation · accès, matériel ou visa requis |

Vérifier les parcours modifiés avec les références visuelles, les langues attendues, les deux thèmes, les grands caractères, le lecteur d’écran et le retour natif selon la plateforme.

La distribution exige une version identifiée, la preuve de son origine, la mise à niveau ou le retour arrière et la conservation des données. Aucun accord de publication n’est déduit de ce document.

[Registre des 25 périmètres](README.md) · [Révisions de la reprise](reprise.json) · [Révisions antérieures](revisions.json)
