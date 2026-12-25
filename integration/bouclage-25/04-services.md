# 04 · NAXA Services

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

Branche `bulk/qualification-20261225` · [9d4ac613](https://github.com/kenzimayaka-glitch/NAXA/commit/9d4ac613c86f07b5255d2fa71e9a22d60c7d020f) · [Contrôle commun](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326)

## Acquis antérieurs conservés

Deux organisations jetables, Auth et le serveur Services. PIN défilable et retour au menu depuis ses sous-écrans. Nouvelle session après redémarrage, refus anonyme, accès d’essai et règle du mot de passe vérifiés. Les deux comptes passent le PIN, six destinations et la déconnexion. Le premier workflow échouait sur le PIN, le second cible la reprise corrigée.

[7c9b89f3 · 51744064125](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51744064125) · [3a82cf43 · 51745757759](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51745757759)

## Contrôles ciblés

| Exigence | État | Résultat et environnement | Révision et preuve |
|---|:---:|---|---|
| Affectation des interventions | 🟢 | 1 parcours Compose, Android 15. Contrôle des dates et du devis. Cloisonnement du brouillon par prestataire et réinitialisation lors d’un changement de sélection. | [57a85df8](https://github.com/kenzimayaka-glitch/NAXA/commit/57a85df837075b01ca6f7c31431a2802954dc4c8) · [Actions 51752928209](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51752928209/job/159989800870) |

La [recette Web sous deux sessions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51751271795/job/159984534139) couvre le devis, la décision, la clôture, le refus, la révocation et le rejeu sur environnement isolé. Les essais Android de cette passe restent séparés.

## Conditions restant à remplir

| État | Prochain contrôle | Responsable et dépendance |
|:---:|---|---|
| 🟡 | Vérifier les 37 critères actifs par activité et destination. Conserver les 6 retraits dans le registre historique | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Relire rendez-vous, dossiers, remise, charges et caisse | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Contrôler le stock hors ligne et la reprise du devis, du refus et de la clôture unique sur deux clients Android | Équipe produit et recette · candidat intégré et données de test |
| 🔴 | Qualifier les accès au serveur métier et les prestations sur les comptes habilités | Référent Prestations et exploitation · accès, matériel ou visa requis |

[Exigences détaillées](EXIGENCES.md) · Le mandat reprend 43 critères historiques. Le référentiel du 20 décembre écarte six fonctions de réunion (B2-03, B2-04 et B3-02 à B3-05). Les 37 critères actifs comprennent 14 recettes à vérifier sur le candidat, 9 preuves partielles et 14 validations externes.

Vérifier les parcours modifiés avec les références visuelles, les langues attendues, les deux thèmes, les grands caractères, le lecteur d’écran et le retour natif selon la plateforme.

La distribution exige une version identifiée, la preuve de son origine, la mise à niveau ou le retour arrière et la conservation des données. Aucun accord de publication n’est déduit de ce document.

[Registre des 25 périmètres](README.md) · [Révisions exactes](revisions.json)
