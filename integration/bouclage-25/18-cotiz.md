# 18 · COTIZ

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

## Qualification CTO du 25 décembre

**Opérations et terrain** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** 61 critères B2 · seuil 55. 37 verts et 24 jaunes historiques. Les tests RPC ne certifient pas tout le parcours utilisateur.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 B2-10.08 · ventilation | 2/2 sur Chromium et IndexedDB. Ventilation figée, doublons refusés, brouillon conservé sans identifiant de lot valide. Réouverture d’onglet et deux reprises testées. | [7e04b0e1](https://github.com/kenzimayaka-glitch/NAXA/commit/7e04b0e1bb8bb07363e5dafc65644ec657656348) · [Actions 160054359764](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772923679/job/160054359764) | Transport simulé. Parité Android et autorisations réelles ouvertes. |
| 🟢 B2-X.02 et B2-10.07 · restauration et confirmation | PostgreSQL 17 isolé. 50 tables restaurées dont 21 B1 et 29 B2. Deux transactions concurrentes, un lot et un reçu pour 100 + 200 XAF fictifs. Contrôle indépendant de la première ligne et seconde ligne encore déclarée, accès tiers et doublons refusés. | [1b385f7a](https://github.com/kenzimayaka-glitch/NAXA/commit/1b385f7a347006d5f4399439ec4351c6f1f34fc4) · [Actions 160055329885](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773212982/job/160055329885) | Contrôles partiels de B2-10.02, 11.02, 12.01, 13.01, 20.02, 20.04 et X.01. Aucun hébergement, mouvement réel ou visa du groupe. |

**Prochaine validation** · Vérifier la chaîne DRAW, la contestation, les deux SMS volontaires et le procès-verbal du groupe.

### Derniers contrôles transversaux

- 🔴 [Projet FAMILLE-NAXA](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774466444/job/160059322913) · Contrôle des métadonnées refusé, HTTP 403. Le résultat concerne la liaison centrale. Les produits autonomes ont leurs propres vérifications.
- 🔴 [Point d’entrée COTIZ](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774466444/job/160059323074) · HTTP 503 sans création d’opération. Les tests B2 isolés restent acquis.
- 🔴 [COTIZ](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774569540/job/160059638725) · Huit paramètres absents, COTIZ_DRAW_URL, COTIZ_INVITE_URL, COTIZ_KYC_APPROVED, COTIZ_KYC_UPLOAD_APPROVED, COTIZ_PIN_ATTEMPTS, COTIZ_PIN_LOCK_MS, COTIZ_PIN_MIN, COTIZ_TERMS_VERSION.

## Historique et réserves antérieures

## Reprise du 25 décembre · contrôles complémentaires

[Source retenue d502346d](https://github.com/kenzimayaka-glitch/NAXA/commit/d502346ddcb59368e69020a6be7aee3e429c9ed6) · [Registre des preuves](REPRISE.md) · [Parcours restant à qualifier](#conditions-restant-à-remplir)

| Contrôle réussi | Source et tâche GitHub Actions | Limite de la preuve |
|---|---|---|
| 🟢 5 essais Android 15 sur la décision de tirage et les habilitations. Le procès-verbal est relu avant validation. | [5882d80d](https://github.com/kenzimayaka-glitch/NAXA/commit/5882d80d1030e8c58dace61c6a18e4316e13610b) · [Tâche 160028039183](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51764776559/job/160028039183) | Données de recette. L’ouverture hébergée et les paramètres B1 restent à contrôler. |
| 🟢 Deux parcours tactiles Chromium, français et anglais. Une réponse perdue puis une relecture aboutissent au PDF du même procès-verbal. | [22bcf888](https://github.com/kenzimayaka-glitch/NAXA/commit/22bcf888a675927937e5adfa4d34a950f23e197a) · [Tâche 160029489645](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51765232427/job/160029489645) | La production et ses paramètres KYC restent hors de cette preuve. |

Le résultat vaut pour le scénario et la révision cités. Les conditions commerciales restent ouvertes.

🔴 [Accès hébergé](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51766353798/job/160033122510) · COTIZ reste verrouillé, HTTP 503. [Paramètres de production](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51767000902/job/160035232671) · Les valeurs COTIZ_DRAW_URL, COTIZ_INVITE_URL, COTIZ_KYC_APPROVED, COTIZ_KYC_UPLOAD_APPROVED, COTIZ_PIN_ATTEMPTS, COTIZ_PIN_LOCK_MS, COTIZ_PIN_MIN et COTIZ_TERMS_VERSION sont absentes. L’exploitation et le responsable KYC doivent confirmer les URL, les visas et les règles applicables avant l’essai de reprise.

## Références de la campagne antérieure

Branche `bulk/qualification-20261225` · [9d4ac613](https://github.com/kenzimayaka-glitch/NAXA/commit/9d4ac613c86f07b5255d2fa71e9a22d60c7d020f) · [Contrôle commun](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326)

## Acquis antérieurs conservés

Une nouvelle invitation annule l’accord et écarte les anciennes réponses. Contrôle du règlement, de la validité du lien et du reçu. 18 cas Android confirmés. Lors du premier contrôle de présence, un paramètre B1 sur sept était détecté et les deux autorisations KYC restaient absentes. Un inventaire ne qualifie pas le service.

[a0140fd6 · 51744410922](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51744410922) · [c21a7c67 · 51746380799](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746380799)

## Contrôles ciblés

| Exigence | État | Résultat et environnement | Révision et preuve |
|---|:---:|---|---|
| DRAW B2-16.01 et B2-16.02 | 🟢 | 3 contrôles Android 15. Deux personnes distinctes requises, parts multiples et dates contrôlées. Modifier les rangs ou le registre invalide l’adoption. La publication officielle du PV reste ouverte. | [229d2e30](https://github.com/kenzimayaka-glitch/NAXA/commit/229d2e30e0af8d5859f8e8c8b42be51fe7c936e1) · [Actions 51753537744](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753537744/job/159991750928) |

## Conditions restant à remplir

| État | Prochain contrôle | Responsable et dépendance |
|:---:|---|---|
| 🟡 | Clôturer DRAW B2-16.01 et B2-16.02 avec contrôle des droits du groupe et publication unique du procès-verbal | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Rattacher les 61 critères aux preuves du candidat, y compris contestation et révocation | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Rejouer les deux SMS volontaires et contrôler l’unicité du reçu | Équipe produit et recette · candidat intégré et données de test |
| 🔴 | Confirmer les sept paramètres B1 et les deux autorisations KYC | Référent Cotisation et exploitation · accès, matériel ou visa requis |
| 🔴 | Qualifier les pièces d’identité, le consentement, la réception et les droits effectifs du groupe | Référent Cotisation et exploitation · accès, matériel ou visa requis |

[Exigences détaillées](EXIGENCES.md) · Les 37 verts et 24 jaunes du registre B2 sont historiques. La validation sur la version candidate reste à établir critère par critère.

Vérifier les parcours modifiés avec les références visuelles, les langues attendues, les deux thèmes, les grands caractères, le lecteur d’écran et le retour natif selon la plateforme.

La distribution exige une version identifiée, la preuve de son origine, la mise à niveau ou le retour arrière et la conservation des données. Aucun accord de publication n’est déduit de ce document.

[Registre des 25 périmètres](README.md) · [Révisions de la reprise](reprise.json) · [Révisions antérieures](revisions.json)
