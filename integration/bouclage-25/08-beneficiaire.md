# 08 · Services · Bénéficiaire

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

## Qualification CTO du 25 décembre

**Commerce et paiements** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** Périmètre complet à dénombrer. Les contrôles disponibles ne suffisent pas pour calculer un taux de livraison.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Retrait du consentement | 3/3 sur JVM. Changement de compte, canal ou appareil pendant la capture, coupure et fragments absents. | [19c2c4b9](https://github.com/kenzimayaka-glitch/NAXA/commit/19c2c4b9f321024de3c0cba498128d537b485927) · [Actions 160052763066](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772432601/job/160052763066) | La révocation sur appareil et le transport réel restent à prouver. |

**Distribution** · services-beneficiaire · APK non signé · [8546fb1a](https://github.com/kenzimayaka-glitch/NAXA/commit/8546fb1aed0244ddad5742801149b1167d960d6e) · [Actions 160055172716](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773159088/job/160055172716). Sans signature commerciale.

**Prochaine validation** · Vérifier le retrait d’autorisation pendant une attente et la relecture après reconnexion.

### Derniers contrôles transversaux

- 🔴 [Projet FAMILLE-NAXA](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774466444/job/160059322913) · Contrôle des métadonnées refusé, HTTP 403. Le résultat concerne la liaison centrale. Les produits autonomes ont leurs propres vérifications.
- 🟢 [Références Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774569540/job/160059638798) · Contrôle collectif réussi pour les 19 identités attendues et la validité du certificat de transfert. Aucune preuve de mise à niveau du nouveau code ne s’en déduit.

## Historique et réserves antérieures

## Reprise du 25 décembre · contrôles complémentaires

[Source retenue d502346d](https://github.com/kenzimayaka-glitch/NAXA/commit/d502346ddcb59368e69020a6be7aee3e429c9ed6) · [Registre des preuves](REPRISE.md) · [Parcours restant à qualifier](#conditions-restant-à-remplir)

| Contrôle réussi | Source et tâche GitHub Actions | Limite de la preuve |
|---|---|---|
| 🟢 6/6 JVM. Rejet de plusieurs crédits dans le même message ou de codes personnels. | [0e96dbc3](https://github.com/kenzimayaka-glitch/NAXA/commit/0e96dbc38785ae1d1205cbe2be2591fc74837c65) · [Tâche 160028130856](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51764805265/job/160028130856) | Inscription et retrait des permissions sur appareil autorisé à valider. |
| 🟢 4/4 Deno. Montants XAF sur les deux canaux, dates impossibles, reprise, mise en attente, rejet, relecture et retrait des droits via la passerelle. | [50ce25d1](https://github.com/kenzimayaka-glitch/NAXA/commit/50ce25d1e060e3d4159877e789ba839731dd87fc) · [Tâche 160031220826](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51765765049/job/160031220826) | Auth et RPC simulés sans réseau. Aucune activation réelle. |

Le résultat vaut pour le scénario et la révision cités. Les conditions commerciales restent ouvertes.

## Références de la campagne antérieure

Branche `bulk/qualification-20261225` · [9d4ac613](https://github.com/kenzimayaka-glitch/NAXA/commit/9d4ac613c86f07b5255d2fa71e9a22d60c7d020f) · [Contrôle commun](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326)

## Acquis antérieurs conservés

Intégration Gradle. La capture dépend du bénéficiaire, de son consentement et des autorisations. Démarrage sans lecture des SMS. 5 tests JVM, compilation, installation et ouverture sur émulateur. Seul le job Bénéficiaire est vert dans ce premier workflow. Compagnon corrigé séparément.

[be35cb62 · 51742787722](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51742787722)

## Contrôles ciblés

| Exigence | État | Résultat et environnement | Révision et preuve |
|---|:---:|---|---|
| Réexamen et changement de bénéficiaire | 🟢 | 3 tests JVM et construction Android. Les lignes et décisions antérieures sont écartées après changement de compte. La capture et le rejet sont soumis au contexte actif. | [2c29e6d2](https://github.com/kenzimayaka-glitch/NAXA/commit/2c29e6d27658e5a132b5b07da6280f06d8d3fcb2) · [Actions 51752742554](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51752742554/job/159989186704) |

## Conditions restant à remplir

| État | Prochain contrôle | Responsable et dépendance |
|:---:|---|---|
| 🟡 | Terminer l’inscription et le contrôle des permissions révocables | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Rejouer mise en attente, rejet, coupure puis relecture serveur sans validation automatique | Équipe produit et recette · candidat intégré et données de test |
| 🔴 | Qualifier le changement de bénéficiaire et le retrait de permission sur l’appareil habilité | Référent Bénéficiaire et exploitation · accès, matériel ou visa requis |

Vérifier les parcours modifiés avec les références visuelles, les langues attendues, les deux thèmes, les grands caractères, le lecteur d’écran et le retour natif selon la plateforme.

La distribution exige une version identifiée, la preuve de son origine, la mise à niveau ou le retour arrière et la conservation des données. Aucun accord de publication n’est déduit de ce document.

[Registre des 25 périmètres](README.md) · [Révisions de la reprise](reprise.json) · [Révisions antérieures](revisions.json)
