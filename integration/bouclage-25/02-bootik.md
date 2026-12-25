# 02 · BOOTIK

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

## Qualification CTO du 25 décembre

**Commerce et paiements** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** Périmètre complet à dénombrer. Les contrôles disponibles ne suffisent pas pour calculer un taux de livraison.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Bons · contrôle chronologique | 2/2 sur JVM. Signataire manquant ou date de signature antérieure à l’émission refusés avant remise du bon. | [eda5757a](https://github.com/kenzimayaka-glitch/NAXA/commit/eda5757a213a6a67b042f807ca5adca5295c8cd2) · [Actions 160053543785](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772674174/job/160053543785) | L’impression physique et la synchronisation entre sites restent ouvertes. |
| 🟢 BC, BA, BL et BR · PDF et QR | 4/4 sur émulateur Android 15 hors ligne. Les dates absentes ou antérieures à l’émission interrompent l’export. Chaque QR est décodé. La réouverture restitue le même rendu signé. | [8546fb1a](https://github.com/kenzimayaka-glitch/NAXA/commit/8546fb1aed0244ddad5742801149b1167d960d6e) · [Actions 160054931053](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773091459/job/160054931053) | Signatures synthétiques. L’imprimante physique et la vérification publique restent à éprouver. |

**Distribution** · bootik · Compilation Release · [8546fb1a](https://github.com/kenzimayaka-glitch/NAXA/commit/8546fb1aed0244ddad5742801149b1167d960d6e) · [Actions 160055454928](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773252933/job/160055454928). Sans signature commerciale.

**Prochaine validation** · Vérifier la reprise au second site et l’avoir d’un refus partiel.

### Derniers contrôles transversaux

- 🔴 [Projet FAMILLE-NAXA](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774466444/job/160059322913) · Contrôle des métadonnées refusé, HTTP 403. Le résultat concerne la liaison centrale. Les produits autonomes ont leurs propres vérifications.
- 🔴 [Livraison pilote](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774466444/job/160059322886) · Prérequis des APK pilotes BOOTIK et ZIPPLE incomplets.
- 🟢 [Références Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774569540/job/160059638798) · Contrôle collectif réussi pour les 19 identités attendues et la validité du certificat de transfert. Aucune preuve de mise à niveau du nouveau code ne s’en déduit.

## Historique et réserves antérieures

## Reprise du 25 décembre · contrôles complémentaires

[Source retenue d502346d](https://github.com/kenzimayaka-glitch/NAXA/commit/d502346ddcb59368e69020a6be7aee3e429c9ed6) · [Registre des preuves](REPRISE.md) · [Parcours restant à qualifier](#conditions-restant-à-remplir)

| Contrôle réussi | Source et tâche GitHub Actions | Limite de la preuve |
|---|---|---|
| 🟢 3/3 JVM. Preuve de débit bilingue, refus des SMS multiples ou comportant un code privé. | [0e96dbc3](https://github.com/kenzimayaka-glitch/NAXA/commit/0e96dbc38785ae1d1205cbe2be2591fc74837c65) · [Tâche 160028130532](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51764805265/job/160028130532) | Les deux sites hébergés et les pièces imprimées restent à valider. |
| 🟢 6/6 Chromium. Achat, coupure, retour, avoir, refus, tentative dans un autre onglet avec quantité modifiée et deux sites synthétiques. | [972c86a9](https://github.com/kenzimayaka-glitch/NAXA/commit/972c86a96faf383bbfd41614956c845f29c6a1ec) · [Tâche 160029652115](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51765283580/job/160029652115) | Inventaire et service HTTP simulés, pas de rapprochement hébergé. |

Le résultat vaut pour le scénario et la révision cités. Les conditions commerciales restent ouvertes.

## Références de la campagne antérieure

Branche `bulk/qualification-20261225` · [9d4ac613](https://github.com/kenzimayaka-glitch/NAXA/commit/9d4ac613c86f07b5255d2fa71e9a22d60c7d020f) · [Contrôle commun](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326)

## Acquis antérieurs conservés

Contrôles de ligne, quantité, unité et relecture après signature des bons BC, BA, BL et BR. Lecture bilingue des montants. 26 tests JVM et 9 Android, dont les PDF signés, le QR et les refus partiels sur données de recette.

[368f7d74 · 51745246165](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51745246165)

## Contrôles ciblés

| Exigence | État | Résultat et environnement | Révision et preuve |
|---|:---:|---|---|
| Réception et reprise hors ligne | 🟢 | 2 essais Android 15. Une resérialisation du bon ne crée pas de nouvelle empreinte. Une modification de quantité reste distincte. Site, agent, organisation, bail et reçu contrôlés. | [7f288909](https://github.com/kenzimayaka-glitch/NAXA/commit/7f2889090d40476af91db4e6e539db239e4ed321) · [Actions 51753315688](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753315688/job/159991030664) |
| Réception partielle et retour client | 🟢 | 4 essais Chromium sur écrans réels, serveur et stocks simulés. Réception de 2 sur 10 après coupure, dette de 1 000 FCFA, une seule écriture. Retour séparé, deux unités bloquées et un seul avoir de 1 600 FCFA. Rejet d’un accusé étranger et d’un onglet obsolète. | [35c00f9c](https://github.com/kenzimayaka-glitch/NAXA/commit/35c00f9cf70fb3d599327f0cb12c747029bfd28f) · [Actions 51755508926](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755508926/job/159998243624) |

## Conditions restant à remplir

| État | Prochain contrôle | Responsable et dépendance |
|:---:|---|---|
| 🟡 | Suivre BC, BA, BL et BR ensemble jusqu’à la signature, au QR, à l’impression et à la relecture | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Rapprocher le refus partiel avec le mouvement de stock et l’avoir sur deux sites | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Relire la caisse, l’alerte ouverte et le rapprochement après coupure | Équipe produit et recette · candidat intégré et données de test |
| 🔴 | Vérifier les pièces sur les équipements autorisés et la synchronisation des deux sites hébergés | Référent Commerce B2B et exploitation · accès, matériel ou visa requis |

Vérifier les parcours modifiés avec les références visuelles, les langues attendues, les deux thèmes, les grands caractères, le lecteur d’écran et le retour natif selon la plateforme.

La distribution exige une version identifiée, la preuve de son origine, la mise à niveau ou le retour arrière et la conservation des données. Aucun accord de publication n’est déduit de ce document.

[Registre des 25 périmètres](README.md) · [Révisions de la reprise](reprise.json) · [Révisions antérieures](revisions.json)
