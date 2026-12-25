# 15 · SUITE by Naxa

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

## Reprise du 25 décembre · contrôles complémentaires

[Source retenue d472f3ba](https://github.com/kenzimayaka-glitch/NAXA/commit/d472f3ba8d74b9fe54a3cb9308cfcb754a2cdd3d) · [Registre des preuves](REPRISE.md) · [Parcours restant à qualifier](#conditions-restant-à-remplir)

| Contrôle réussi | Source et tâche GitHub Actions | Limite de la preuve |
|---|---|---|
| 🟢 Essais isolés de taxe, folio, caisse et ménage. Après une interruption et une nouvelle tentative, un mouvement et une facture. Les écarts, habilitations et exports PDF et XLSX sont contrôlés. | [117b17b6](https://github.com/kenzimayaka-glitch/NAXA/commit/117b17b6fb0bb012bf9fae8db652e589e732ad98) · [Tâche 160028845691](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51765028092/job/160028845691) | L’endurance réelle sur deux appareils de H0 à H72 reste indispensable. |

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

[Registre des 25 périmètres](README.md) · [Révisions exactes](revisions.json)
