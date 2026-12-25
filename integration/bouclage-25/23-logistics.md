# 23 · NAXA Logistics

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

Branche `work/naxa-logistics` · [e0cef190](https://github.com/kenzimayaka-glitch/NAXA/commit/e0cef190e7a85409575e45486e0a5ef34aea3557) · [Contrôle commun](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326)

## Acquis antérieurs conservés

Une place est réservée une seule fois entre guichets avec gestion de l’expiration et des conflits. 26 tests unitaires et contrôle de base isolée. 12 tests Android réussis.

[e820ddbb · 51746710424](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746710424)

## Contrôles ciblés

| Exigence | État | Résultat et environnement | Révision et preuve |
|---|:---:|---|---|
| Correction tactile du transport | 🟢 | Android 15 et PostgreSQL 17 jetable. Révision concurrente, annulation, panne puis reprise et vérification des deux journaux. | [26c7a2af](https://github.com/kenzimayaka-glitch/NAXA/commit/26c7a2af893aae7a65b1b1e647cd0907f5492e8e) · [Actions 51752738041](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51752738041/job/159989172609) |
| Remplacement de véhicule | 🟢 | 5 tests JVM et 1 essai Android. Capacité et intervalle de disponibilité contrôlés hors ligne. | [3f5a8cc1](https://github.com/kenzimayaka-glitch/NAXA/commit/3f5a8cc11aa09d6281313fec75697c4badc386c8) · [Actions 51753324950](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753324950/job/159991061351) · [APK de démonstration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753324950/artifacts/17834509841) |

## Conditions restant à remplir

| État | Prochain contrôle | Responsable et dépendance |
|:---:|---|---|
| 🟡 | Documenter les 142 parcours, dont 18 partiels | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Enchaîner réservation concurrente, expiration, billet, QR à usage unique et remboursement | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Achever bagages, livraison, flotte, fret, entrepôt, froid, douanes et corridors | Équipe produit et recette · candidat intégré et données de test |
| 🔴 | Rapprocher le paiement et le remboursement sur les systèmes de transport autorisés | Référent Transport et exploitation · accès, matériel ou visa requis |

[Exigences détaillées](EXIGENCES.md) · Les résultats partiels du registre restent distincts des essais ciblés de cette fiche.

Vérifier les parcours modifiés avec les références visuelles, les langues attendues, les deux thèmes, les grands caractères, le lecteur d’écran et le retour natif selon la plateforme.

La distribution exige une version identifiée, la preuve de son origine, la mise à niveau ou le retour arrière et la conservation des données. Aucun accord de publication n’est déduit de ce document.

[Registre des 25 périmètres](README.md) · [Révisions exactes](revisions.json)
