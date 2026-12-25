# 07 · NAXA Paiement

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

## Qualification CTO du 25 décembre

**Commerce et paiements** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** Périmètre complet à dénombrer. Les contrôles disponibles ne suffisent pas pour calculer un taux de livraison.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Trois variantes du compagnon | 9/9 sur JVM. Id de l’événement et reçu cohérent exigés. États incomplets ou réponses croisées refusés. | [19c2c4b9](https://github.com/kenzimayaka-glitch/NAXA/commit/19c2c4b9f321024de3c0cba498128d537b485927) · [Actions 160052762696](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772432601/job/160052762696) | Aucun SMS opérateur ni mouvement réel. |

**Distribution** · naxa-paiement-professional · APK non signé · [8546fb1a](https://github.com/kenzimayaka-glitch/NAXA/commit/8546fb1aed0244ddad5742801149b1167d960d6e) · [Actions 160055172743](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773159088/job/160055172743) / naxa-paiement-admin · APK non signé · [8546fb1a](https://github.com/kenzimayaka-glitch/NAXA/commit/8546fb1aed0244ddad5742801149b1167d960d6e) · [Actions 160055172768](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773159088/job/160055172768) / naxa-paiement-standard · APK non signé · [8546fb1a](https://github.com/kenzimayaka-glitch/NAXA/commit/8546fb1aed0244ddad5742801149b1167d960d6e) · [Actions 160055172774](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773159088/job/160055172774). Sans signature commerciale.

**Prochaine validation** · Comparer retard et doublon avec consentement sur les appareils payeur et bénéficiaire.

### Derniers contrôles transversaux

- 🟢 [Références Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774569540/job/160059638798) · Contrôle collectif réussi pour les 19 identités attendues et la validité du certificat de transfert. Aucune preuve de mise à niveau du nouveau code ne s’en déduit.

## Historique et réserves antérieures

## Reprise du 25 décembre · contrôles complémentaires

[Source retenue d502346d](https://github.com/kenzimayaka-glitch/NAXA/commit/d502346ddcb59368e69020a6be7aee3e429c9ed6) · [Registre des preuves](REPRISE.md) · [Parcours restant à qualifier](#conditions-restant-à-remplir)

| Contrôle réussi | Source et tâche GitHub Actions | Limite de la preuve |
|---|---|---|
| 🟢 18/18 JVM, six tests sur chacune des trois variantes. Référence unique obligatoire, montants et confidentialité. | [0e96dbc3](https://github.com/kenzimayaka-glitch/NAXA/commit/0e96dbc38785ae1d1205cbe2be2591fc74837c65) · [Tâche 160028130937](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51764805265/job/160028130937) | Deux appareils réels et approbation du circuit opérateur nécessaires. |

Le résultat vaut pour le scénario et la révision cités. Les conditions commerciales restent ouvertes.

## Références de la campagne antérieure

Branche `bulk/qualification-20261225` · [9d4ac613](https://github.com/kenzimayaka-glitch/NAXA/commit/9d4ac613c86f07b5255d2fa71e9a22d60c7d020f) · [Contrôle commun](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326)

## Acquis antérieurs conservés

Lecture des montants en français et en anglais sans multiplier les centimes nuls. Contrôle des dates impossibles, des codes sensibles, du compte et du rôle. 51 exécutions JVM sur 3 variantes, soit 17 par variante. Assemblage de débogage.

[ca5c817c · 51743096824](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51743096824)

## Contrôles ciblés

| Exigence | État | Résultat et environnement | Révision et preuve |
|---|:---:|---|---|
| Affectation et consentement | 🟢 | 3 tests JVM sur chacune des 3 variantes du compagnon. Compte, appareil, partenaire, droits de capture et session doivent encore correspondre au moment de transmettre. | [2c29e6d2](https://github.com/kenzimayaka-glitch/NAXA/commit/2c29e6d27658e5a132b5b07da6280f06d8d3fcb2) · [Actions 51752742554](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51752742554/job/159989186956) |
| Paiement · SMS et lecture du reçu | 🟢 | Sur le serveur, le lecteur de SMS rejetait le texte anglais, multipliait 5 000,00 FCFA par 100 et acceptait le 30 février. 21 tests Node.js réussis après correction. Les routes de collecte et de consultation ont été exécutées avec une base simulée. Échec, reprise, doublon, consentement retiré et reçu d’un tiers ont été vérifiés. Aucune transaction réelle. | [473c6ade](https://github.com/kenzimayaka-glitch/NAXA/commit/473c6adeb404c4ee9bb24f643ce1431ec7504c9d) · [Actions 51756758696](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51756758696/job/160002246985) |

## Conditions restant à remplir

| État | Prochain contrôle | Responsable et dépendance |
|:---:|---|---|
| 🟡 | Rapprocher les deux preuves en présence d’un retard, d’un doublon ou d’un montant différent | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Vérifier qu’un SMS isolé ne crée ni reçu ni activation sur toutes les variantes | Équipe produit et recette · candidat intégré et données de test |
| 🔴 | Réaliser le rapprochement payeur et bénéficiaire avec consentement sur deux appareils et confirmer le reçu unique | Référent Paiement mobile et exploitation · accès, matériel ou visa requis |

Vérifier les parcours modifiés avec les références visuelles, les langues attendues, les deux thèmes, les grands caractères, le lecteur d’écran et le retour natif selon la plateforme.

La distribution exige une version identifiée, la preuve de son origine, la mise à niveau ou le retour arrière et la conservation des données. Aucun accord de publication n’est déduit de ce document.

[Registre des 25 périmètres](README.md) · [Révisions de la reprise](reprise.json) · [Révisions antérieures](revisions.json)
