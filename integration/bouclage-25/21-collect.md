# 21 · NAXA Collect

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

## Qualification CTO du 25 décembre

**Métiers et médias** · [Continuité sectorielle](https://github.com/kenzimayaka-glitch/NAXA/blob/657ba118a6b98a085bb47dcd1940ae8ea878021c/docs/apps/naxa-collect/CONTINUITE_ET_CONTRE_AUDIT_NAXA_COLLECT.md) · [657ba118](https://github.com/kenzimayaka-glitch/NAXA/commit/657ba118a6b98a085bb47dcd1940ae8ea878021c) · [Tableau CTO](CTO.md)

**90 % non démontrés.** 99 parcours · seuil 90. 20 partiels, 79 insuffisamment qualifiés. Aucun parcours intégralement certifié.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 P061 · comptage | 5 tests JVM et un parcours tactile Android 15 avec journal PostgreSQL isolé. Décompte de 5 000 XAF, refus d’un écart et d’un doublon présenté dans un autre ordre. | [60347a3d](https://github.com/kenzimayaka-glitch/NAXA/commit/60347a3d400035a9130c1abacebf5ac8d45c37af) · [Actions 160054510726](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772959878/job/160054510726) | La pièce locale ne vaut ni remise de fonds ni paiement. |
| 🟢 R13 · installation sans réseau | L’archive issue de la recette a été rapprochée de son empreinte et de son certificat de débogage. Installation sur Android 15, ouverture et annulation du formulaire, arrêt forcé et réouverture hors connexion. | [a6dbfd21](https://github.com/kenzimayaka-glitch/NAXA/commit/a6dbfd214104bb0e7458f083cdb039dc4eaf6752) · [Actions 160056471035](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773568045/job/160056471035) | APK de démonstration. Signature commerciale et mise à niveau sans perte à prouver. |

**Distribution** · naxa-collect · APK non signé · [60347a3d](https://github.com/kenzimayaka-glitch/NAXA/commit/60347a3d400035a9130c1abacebf5ac8d45c37af) · [Actions 160055172778](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773159088/job/160055172778). Sans signature commerciale.

[Archive Android de démonstration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772959878/artifacts/17844255252) · [Preuves R13](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773568045/artifacts/17842979493). Certificat de débogage uniquement.

**Prochaine validation** · Confronter la remise à deux, le retrait du consentement et la preuve opérateur.

## Historique et réserves antérieures

## Reprise du 25 décembre · contrôles complémentaires

[Source retenue ad2f7d8e](https://github.com/kenzimayaka-glitch/NAXA/commit/ad2f7d8e427ae3b23f8ac72043b118d970934db4) · [Registre des preuves](REPRISE.md) · [Parcours restant à qualifier](#conditions-restant-à-remplir)

| Contrôle réussi | Source et tâche GitHub Actions | Limite de la preuve |
|---|---|---|
| 🟢 7 tests JVM et 3 essais Android, dont conflit de version et erreur 503. La correction ne réactive pas un consentement retiré. | [d638cd13](https://github.com/kenzimayaka-glitch/NAXA/commit/d638cd133983d5daa30bb8bac85ae25cde61d1af) · [Tâche 160028122140](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51764802838/job/160028122140) | Les encaissements et la remise à deux restent à démontrer en situation réelle. |
| 🟢 Deux sessions PostgreSQL 17. Après interruption et rejeu, une promesse unique subsiste sans rappel SMS hérité de la tentative abandonnée. | [68f08201](https://github.com/kenzimayaka-glitch/NAXA/commit/68f08201f1e9b03cbc5cdc0eb75751b08bf96864) · [Tâche 160031510312](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51765857787/job/160031510312) | Aucun SMS externe ni encaissement. |

Le résultat vaut pour le scénario et la révision cités. Les conditions commerciales restent ouvertes.

## Références de la campagne antérieure

Branche `work/naxa-collect` · [9adad6f9](https://github.com/kenzimayaka-glitch/NAXA/commit/9adad6f90fc41f18352e1b30a8aa77fd3d9dd754) · [Contrôle commun](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326)

## Acquis antérieurs conservés

Deux agents ne peuvent plus enregistrer la même visite pour un client, un site et une date. Une promesse ne crée aucun encaissement. 24 tests unitaires et contrôle de base isolée. 12 tests Android réussis.

[050030b3 · 51746819054](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746819054)

## Contrôles ciblés

| Exigence | État | Résultat et environnement | Révision et preuve |
|---|:---:|---|---|
| Correction tactile de collecte | 🟢 | Android 15 et PostgreSQL 17 jetable. Conflit, refus, annulation, 503, reprise et relecture des journaux des deux agents. | [e50ff51d](https://github.com/kenzimayaka-glitch/NAXA/commit/e50ff51d8a7fdd4078da6101ed832ad2ebd26894) · [Actions 51752740826](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51752740826/job/159989181026) |
| Retrait du consentement | 🟢 | 5 tests JVM et 2 contrôles Android, dont une reprise. Retrait local des rappels, conservation des promesses et séparation du compte invité. | [ab8263ab](https://github.com/kenzimayaka-glitch/NAXA/commit/ab8263abdb346bf67965dfae35305ba6832b36cc) · [Actions 51753388573](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753388573/job/159991262205) · [APK de démonstration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753388573/artifacts/17835503026) |

## Conditions restant à remplir

| État | Prochain contrôle | Responsable et dépendance |
|:---:|---|---|
| 🟡 | Documenter les 99 parcours, dont 19 partiels | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Séparer visite, promesse et règlement vérifié et propager le retrait du consentement | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Vérifier KYC, crédit, tournée, caisse, reçu, remise à deux et rapprochement central | Équipe produit et recette · candidat intégré et données de test |
| 🔴 | Rapprocher les preuves opérateur et la remise de fonds autorisée | Référent Recouvrement et exploitation · accès, matériel ou visa requis |

[Exigences détaillées](EXIGENCES.md) · Les résultats partiels du registre restent distincts des essais ciblés de cette fiche.

Vérifier les parcours modifiés avec les références visuelles, les langues attendues, les deux thèmes, les grands caractères, le lecteur d’écran et le retour natif selon la plateforme.

La distribution exige une version identifiée, la preuve de son origine, la mise à niveau ou le retour arrière et la conservation des données. Aucun accord de publication n’est déduit de ce document.

[Registre des 25 périmètres](README.md) · [Révisions de la reprise](reprise.json) · [Révisions antérieures](revisions.json)
