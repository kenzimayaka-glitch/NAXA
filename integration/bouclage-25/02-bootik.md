# 02 · BOOTIK

[Dernière vérification Android et réserves au 25 décembre](CINQ.md#bootik). Le relevé antérieur est conservé ci-dessous.

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

## Reprise des six applications du 25 décembre

[Registre des six](SIX.md) · [Continuité de référence](../FAMILLE-NAXA/docs/BOOTIK_CONTINUITE.md) · [Complément](../FAMILLE-NAXA/docs/qualification/BOOTIK_BULK8_CUMUL_20261221.md) · [Variante 8f731cf7](../../ecarts/FAMILLE-NAXA/8f731cf78895f99a5c7205969e4c0f3ff3f03cd0/docs/BOOTIK_CONTINUITE.md) · [Variante ead8ff46](../../ecarts/FAMILLE-NAXA/ead8ff46f3d8149248ad377e9125ad52b8ecf647/docs/BOOTIK_CONTINUITE.md)

🟢 **Acquis historiques.** L’exécution du 20 décembre atteste 19 tests unitaires, 32 tests locaux sur émulateur et 4 tests Android connectés à un serveur isolé. La preuve des quatre bons et de leur chronologie reste rattachée aux contrôles précédents. Jobly a déjà enregistré un refus d’une unité avec reçu, la consultation du bon et des pièces sur le client isolé.

🟢 **Complément vérifié.** Le refus partiel reprend l’identifiant envoyé. Une seconde saisie sur un reliquat périmé est bloquée. Trois tests JVM et un contrôle PostgreSQL isolé ont validé la règle. Un rejet de 2,5 laisse 4,5. Une commande tierce et un dépassement de 0,000001 sont refusés.

[3 contrôles JVM](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51779130997/job/160074183717) · [Stock PostgreSQL](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51779306207/job/160074767093) · [Assemblage hors ligne](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51779994634/job/160076969146) · [Parcours historique de réception](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51735334437/job/159933552070)

🟡 **À terminer.** Rapprocher l’avoir et le stock entre deux sites hébergés, suivre les quatre bons sur imprimante et scanner, contrôler la caisse après coupure, le retour du sélecteur de pièces et les notifications sur appareil autorisé.

🔴 **Distribution.** Le coffre historique a passé son contrôle. Récupérer la référence BOOTIK_SIGNING_CERT_SHA256 et utiliser le signataire correspondant dans le canal protégé. [Justificatif de signature](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50052622766/job/154302691363).

---

Les constats suivants décrivent les campagnes antérieures. Les compléments ci-dessus prévalent pour les points réexaminés.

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
