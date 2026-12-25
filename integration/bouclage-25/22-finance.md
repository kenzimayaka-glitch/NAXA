# 22 · NAXA Finance

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

## Qualification CTO du 25 décembre

**Métiers et médias** · [Continuité sectorielle](https://github.com/kenzimayaka-glitch/NAXA/blob/b7bdfe55ed82aad7d5a1c9738dc272732bb1a39d/docs/apps/naxa-finance/CONTRE_AUDIT_ET_CONTINUITE_NAXA_FINANCE.md) · [b7bdfe55](https://github.com/kenzimayaka-glitch/NAXA/commit/b7bdfe55ed82aad7d5a1c9738dc272732bb1a39d) · [Tableau CTO](CTO.md)

**90 % non démontrés.** 128 parcours · seuil 116. 16 partiels, 112 insuffisamment qualifiés. Aucun parcours intégralement certifié.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 P028, P030, P052 · justificatif | 5 tests JVM et un parcours tactile Android 15 avec journal PostgreSQL isolé. Rapprochement fictif de 1 500 XAF, refus de date ou montant divergent et suivi du litige. | [088c5865](https://github.com/kenzimayaka-glitch/NAXA/commit/088c5865ff7bab4076d5425cefc0f28a8e6556c9) · [Actions 160053233096](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772573421/job/160053233096) | Pas d’écriture comptable validée ni de visa fiscal. |
| 🟢 R13 · installation sans réseau | L’archive issue de la recette a été rapprochée de son empreinte et de son certificat de débogage. Installation sur Android 15, ouverture et annulation du formulaire, arrêt forcé et réouverture hors connexion. | [a6dbfd21](https://github.com/kenzimayaka-glitch/NAXA/commit/a6dbfd214104bb0e7458f083cdb039dc4eaf6752) · [Actions 160056470979](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773568045/job/160056470979) | APK de démonstration. Signature commerciale et mise à niveau sans perte à prouver. |

**Distribution** · naxa-finance · APK non signé · [088c5865](https://github.com/kenzimayaka-glitch/NAXA/commit/088c5865ff7bab4076d5425cefc0f28a8e6556c9) · [Actions 160055172550](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773159088/job/160055172550). Sans signature commerciale.

[Archive Android de démonstration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772573421/artifacts/17842589049) · [Preuves R13](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773568045/artifacts/17843733880). Certificat de débogage uniquement.

**Prochaine validation** · Contrôler séparation saisie et approbation, lettrage, dépassement et états de clôture.

## Historique et réserves antérieures

## Reprise du 25 décembre · contrôles complémentaires

[Source retenue 1eeb419e](https://github.com/kenzimayaka-glitch/NAXA/commit/1eeb419e12bf951071c2dde5a6b8d0352fb6dc61) · [Registre des preuves](REPRISE.md) · [Parcours restant à qualifier](#conditions-restant-à-remplir)

| Contrôle réussi | Source et tâche GitHub Actions | Limite de la preuve |
|---|---|---|
| 🟢 9 tests JVM et 2 essais Android. Un excédent est détecté sur un relevé partiel. Un journal périmé ne peut pas écraser le journal courant. | [fa15f02e](https://github.com/kenzimayaka-glitch/NAXA/commit/fa15f02ef3859f9f487bace0a130687d54e26498) · [Tâche 160028112067](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51764799516/job/160028112067) | Restent les pièces réelles, la séparation des profils et la clôture complète. |
| 🟢 Deux sessions PostgreSQL 17. Avoir et règlement sur la même référence, deux soldes nuls après reprise. Le dépassement d’un franc est refusé. | [68f08201](https://github.com/kenzimayaka-glitch/NAXA/commit/68f08201f1e9b03cbc5cdc0eb75751b08bf96864) · [Tâche 160031510025](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51765857787/job/160031510025) | Livre de recette isolé. |

Le résultat vaut pour le scénario et la révision cités. Les conditions commerciales restent ouvertes.

## Références de la campagne antérieure

Branche `work/naxa-finance` · [cb9ad07b](https://github.com/kenzimayaka-glitch/NAXA/commit/cb9ad07bbc69c817f6837ab6e7516161e161660f) · [Contrôle commun](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326)

## Acquis antérieurs conservés

Contrôle des références de vente et règlement entre dossiers. Reprise d’un rejet sans recréer les lignes déjà reçues. 24 tests unitaires et contrôle de base isolée. 12 tests Android réussis.

[b3323c29 · 51746713728](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746713728)

## Contrôles ciblés

| Exigence | État | Résultat et environnement | Révision et preuve |
|---|:---:|---|---|
| Correction tactile financière | 🟢 | Android 15 et PostgreSQL 17 jetable. Rejet de la valeur inchangée, annulation, panne puis reprise et deux journaux relus. | [f65ce81b](https://github.com/kenzimayaka-glitch/NAXA/commit/f65ce81b881b7db03be8bf87dcbab44702873e51) · [Actions 51752732821](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51752732821/job/159989155277) |
| Pointage avant lettrage | 🟢 | 7 tests JVM et 1 essai Android. Contrôle des doublons et des références ambiguës, y compris les variantes de casse Unicode. | [9691c203](https://github.com/kenzimayaka-glitch/NAXA/commit/9691c203a76d9159fa231c619ed31b732408ead6) · [Actions 51754164866](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51754164866/job/159993768653) · [APK de démonstration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51754164866/artifacts/17835214255) |

## Conditions restant à remplir

| État | Prochain contrôle | Responsable et dépendance |
|:---:|---|---|
| 🟡 | Documenter les 128 parcours, dont 16 partiels | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Contrôler la séparation saisie et approbation, les pièces, écritures, doublons et dépassements | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Relier trésorerie, achats, actifs, fiscalité, exercices, DSF, annexes et consolidation | Équipe produit et recette · candidat intégré et données de test |
| 🔴 | Faire valider les états de référence et les règles fiscales applicables | Référent Comptabilité et exploitation · accès, matériel ou visa requis |

[Exigences détaillées](EXIGENCES.md) · Les résultats partiels du registre restent distincts des essais ciblés de cette fiche.

Vérifier les parcours modifiés avec les références visuelles, les langues attendues, les deux thèmes, les grands caractères, le lecteur d’écran et le retour natif selon la plateforme.

La distribution exige une version identifiée, la preuve de son origine, la mise à niveau ou le retour arrière et la conservation des données. Aucun accord de publication n’est déduit de ce document.

[Registre des 25 périmètres](README.md) · [Révisions de la reprise](reprise.json) · [Révisions antérieures](revisions.json)
