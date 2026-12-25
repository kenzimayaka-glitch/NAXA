# 20 · NAXA BTP

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

Branche `work/naxa-btp` · [41db3336](https://github.com/kenzimayaka-glitch/NAXA/commit/41db3336b0ea1a3f3ac586a342d11a0403881fdc) · [Contrôle commun](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326)

## Acquis antérieurs conservés

Le transfert crédite le stock destinataire. Le rejeu et la correction après conflit restent rattachés au même dossier. 25 tests unitaires et contrôle de base isolée. 12 tests Android réussis.

[d195bbd2 · 51746706899](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746706899)

## Contrôles ciblés

| Exigence | État | Résultat et environnement | Révision et preuve |
|---|:---:|---|---|
| Correction tactile du stock | 🟢 | Android 15 et PostgreSQL 17 jetable. Écart PT409, refus à valeur identique, annulation, 503, reprise, coffre chiffré et deux journaux relus. | [5d4c932d](https://github.com/kenzimayaka-glitch/NAXA/commit/5d4c932dbfc0ad02eb2408ba554938922fee029a) · [Actions 51752739877](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51752739877/job/159989177854) |
| Stock et écarts de comptage | 🟢 | 5 tests JVM et 1 scénario Android ciblé. Valorisation et écarts de quantité en démonstration hors ligne. | [ca845814](https://github.com/kenzimayaka-glitch/NAXA/commit/ca8458140e4ff41b87c4ddd7c031e1435859dd7b) · [Actions 51753345788](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753345788/job/159991127203) · [APK de démonstration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753345788/artifacts/17836450489) |

## Conditions restant à remplir

| État | Prochain contrôle | Responsable et dépendance |
|:---:|---|---|
| 🟡 | Documenter les 113 parcours, dont 18 partiels selon la continuité sectorielle | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Réconcilier la remise de stock, le visa et la valorisation avec les pièces du chantier | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Enchaîner contrats, achats, planning, pointage, engins, sécurité, coûts et réception | Équipe produit et recette · candidat intégré et données de test |
| 🔴 | Valider la réception et les habilitations avec le responsable chantier | Référent Construction et exploitation · accès, matériel ou visa requis |

[Exigences détaillées](EXIGENCES.md) · Les résultats partiels du registre restent distincts des essais ciblés de cette fiche.

Vérifier les parcours modifiés avec les références visuelles, les langues attendues, les deux thèmes, les grands caractères, le lecteur d’écran et le retour natif selon la plateforme.

La distribution exige une version identifiée, la preuve de son origine, la mise à niveau ou le retour arrière et la conservation des données. Aucun accord de publication n’est déduit de ce document.

[Registre des 25 périmètres](README.md) · [Révisions exactes](revisions.json)
