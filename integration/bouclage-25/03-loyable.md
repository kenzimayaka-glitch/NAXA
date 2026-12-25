# 03 · LOYABLE

[Dernière vérification Android et réserves au 25 décembre](CINQ.md#loyable) · [Justificatifs par critère](CINQ-DUO.md). Le relevé antérieur est conservé ci-dessous.

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

## Reprise des six applications du 25 décembre

[Registre des six](SIX.md) · [Continuité de référence](../FAMILLE-NAXA/docs/loyable/LOYABLE_CONTINUITE.md) · [Complément](../FAMILLE-NAXA/docs/loyable/PLAN_CLOTURE_C01_C12_20261224.md) · [Variante 106a7df4](../../ecarts/FAMILLE-NAXA/106a7df4ce26b155a3e405625566746a0ad55f2e/docs/loyable/LOYABLE_CONTINUITE.md) · [Version précédemment affichée](https://github.com/kenzimayaka-glitch/NAXA/blob/d5b9c8d3d80bebb21ea1376919dff50139a10d95/integration/FAMILLE-NAXA/docs/loyable/LOYABLE_CONTINUITE.md)

🟢 **Acquis historiques.** Le plan du 24 décembre distingue les 166 tests Node et les 44 tests JVM de 31bea6e9 des 13 parcours instrumentés plus anciens. Les preuves Web N6 après interruption restent acquises. Le logo de la famille a été récupéré à l’identique. Le relevé 4c34faab ajoute 11 vérifications Edge et 8 du relais Web. Les parcours propriétaire, locataire et récupération d’une mutation sont déjà documentés sur Jobly.

🟢 **Complément vérifié.** L’application bailleur relit le devis et l’état dans le même PostgreSQL N6 que Services. Un accusé étranger au dossier est écarté. Le devis de 10 000 FCFA est approuvé une seule fois. Les deux APK indépendants ont été exercés sur un même émulateur Android 15.

[7 essais Android N6 communs](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51779083399/job/160074026315) · [Assemblage hors ligne](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51779994634/job/160076968951) · [Parcours natifs historiques](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51734663601/job/159931421819)

🟡 **À terminer.** Clôturer les justificatifs manquants de C01 à C12, dont rappel à 72 h, retrait et réactivation du QR, quittance unique, retrait de l’annonce, restauration Google et essais sur serveurs et comptes autorisés. Voir les limites de la [recette de décembre](../FAMILLE-NAXA/docs/loyable/qualification/RECETTE_4c34faab_20261224.md), dont les tests Android interrompus.

🔴 **Distribution.** L’empreinte du propriétaire concorde avec les deux kits et le lien Android du domaine. Le kit 18bfb900 contient un APK non signé. Le PKCS12 permanent reste requis. [Justificatif de signature](../FAMILLE-NAXA/docs/loyable/LOYABLE_SIGNATURE_ANDROID.md#L19-L23).

---

Les constats suivants décrivent les campagnes antérieures. Les compléments ci-dessus prévalent pour les points réexaminés.

## Qualification CTO du 25 décembre

**Commerce et paiements** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** 12 critères C01 à C12 · seuil 11. Les deux clients Web ne certifient pas la parité Android.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Archive locative | 2/2 sur JVM. Montants XAF entiers et identités de pièces contrôlés avant lecture de l’archive. | [eda5757a](https://github.com/kenzimayaka-glitch/NAXA/commit/eda5757a213a6a67b042f807ca5adca5295c8cd2) · [Actions 160053544207](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772674174/job/160053544207) | Aucune restauration Google ni réactivation du QR sur abonnement réel. |
| 🟢 LOYABLE et Services · devis après coupure | Deux sessions Chromium et SQL N6 jetable. Pour deux unités à 5 000 FCFA, accusé d’un autre dossier refusé, décision interrompue puis rejouée. Un devis et une approbation persistés. Mission masquée après révocation. | [a7331426](https://github.com/kenzimayaka-glitch/NAXA/commit/a73314262390886e1834da779e1f75eb563e7d8c) · [Actions 160055671807](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773319596/job/160055671807) | Transport commandé par la recette. Hébergement et appareils Android à qualifier. |

**Distribution** · loyable · Compilation Release · [8546fb1a](https://github.com/kenzimayaka-glitch/NAXA/commit/8546fb1aed0244ddad5742801149b1167d960d6e) · [Actions 160055455012](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773252933/job/160055455012). Sans signature commerciale.

**Prochaine validation** · Comparer quittance et paiement sur deux clients Android après réabonnement.

### Derniers contrôles transversaux

- 🟢 [Cinq contrôles des brouillons et reçus](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774171686/job/160058418251) sur la PR.
- 🔴 [Projet FAMILLE-NAXA](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774466444/job/160059322913) · Contrôle des métadonnées refusé, HTTP 403. Le résultat concerne la liaison centrale. Les produits autonomes ont leurs propres vérifications.
- 🔴 [Comptes pilotes](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774466444/job/160059323002) · Paramètres incomplets pour NAXA+, GrillaD, LOYABLE et les deux profils Services. Cette vérification par groupe ne dénombre pas les comptes existants.
- 🟢 [Références Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774569540/job/160059638798) · Contrôle collectif réussi pour les 19 identités attendues et la validité du certificat de transfert. Aucune preuve de mise à niveau du nouveau code ne s’en déduit.

## Historique et réserves antérieures

## Reprise du 25 décembre · contrôles complémentaires

[Source retenue d502346d](https://github.com/kenzimayaka-glitch/NAXA/commit/d502346ddcb59368e69020a6be7aee3e429c9ed6) · [Registre des preuves](REPRISE.md) · [Parcours restant à qualifier](#conditions-restant-à-remplir)

| Contrôle réussi | Source et tâche GitHub Actions | Limite de la preuve |
|---|---|---|
| 🟢 2/2 Compose Android 15. Devis modifié, expiré ou remplacé, nouvelle approbation après relecture. | [bc9292c6](https://github.com/kenzimayaka-glitch/NAXA/commit/bc9292c62a83a4f5269094e30d9e624047091f1d) · [Tâche 160028401864](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51764890019/job/160028401864) | Transport simulé, les deux appareils sur le même serveur restent à vérifier. |
| 🟢 7 jalons Chromium avec deux sessions, Auth et PostgreSQL isolés, devis de 10 000 FCFA, changement de validité avant décision, approbation après relecture, clôture, refus et révocation relus. | [97c0ced9](https://github.com/kenzimayaka-glitch/NAXA/commit/97c0ced97a0c80c74cb1438048aff76eece9f991) · [Tâche 160029086282](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51765101888/job/160029086282) | Aucune preuve sur deux appareils physiques. |
| 🟢 Cinq essais Compose sur Android 15. Acceptation de la mission dans Services, approbation du devis de 10 000 FCFA dans LOYABLE malgré la réponse perdue, relecture du statut approuvé, fin des travaux, refus d’une seconde mission et rejet après révocation. La base confirme la clôture et le rejeu sans doublon. | [4e4aa4d4](https://github.com/kenzimayaka-glitch/NAXA/commit/4e4aa4d4342f61aaa8a380adc728dfb1800ac38e) · [Tâche 160034905837](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51766895498/job/160034905837) | Deux applications installées sur le même émulateur. Un relais local associe leurs écrans à deux sessions Web authentifiées, sur une base jetable. Le devis initial et la clôture sont pilotés par API. Restent les transports natifs sur deux téléphones. |

Le résultat vaut pour le scénario et la révision cités. Les conditions commerciales restent ouvertes.

## Références de la campagne antérieure

Branche `bulk/qualification-20261225` · [9d4ac613](https://github.com/kenzimayaka-glitch/NAXA/commit/9d4ac613c86f07b5255d2fa71e9a22d60c7d020f) · [Contrôle commun](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326)

## Acquis antérieurs conservés

Retrait du QR en cas de perte du rôle ou d’expiration. Contrôle périodique et avant export. Une erreur propose une nouvelle lecture. 48 tests JVM et 1 scénario Android de retrait du QR. Une autre campagne a validé la liaison avec Services dans deux sessions de navigateur avec données synthétiques.

[c99191de · 51745452306](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51745452306) · [1df92853 · 51742223204](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51742223204)

## Contrôles ciblés

| Exigence | État | Résultat et environnement | Révision et preuve |
|---|:---:|---|---|
| Devis après changement de mission | 🟢 | 1 parcours Compose, Android 15. Le bailleur ne peut pas accepter une ancienne décision si le montant ou l’état a changé après relecture. | [57a85df8](https://github.com/kenzimayaka-glitch/NAXA/commit/57a85df837075b01ca6f7c31431a2802954dc4c8) · [Actions 51752928209](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51752928209/job/159989801237) |
| Restauration des archives | 🟢 | 2 essais Android 15. Le bailleur peut prévisualiser et confirmer la restauration. Une archive d’une autre organisation est rejetée avant tout appel métier. Transport Google simulé. | [a8726f57](https://github.com/kenzimayaka-glitch/NAXA/commit/a8726f57c199d92b1499cbdc0b3ab13fbe2451ef) · [Actions 51754666959](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51754666959/job/159995400938) |

La [recette Web sous deux sessions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51751271795/job/159984534139) couvre le devis, la décision, la clôture, le refus, la révocation et le rejeu sur environnement isolé. Les clients Android ont ensuite été reliés sur un émulateur à des sessions de laboratoire séparées.

## Conditions restant à remplir

| État | Prochain contrôle | Responsable et dépendance |
|:---:|---|---|
| 🟡 | Clôturer chaque critère C01 à C12 avec ses pièces | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Prouver le rappel à 72 h et la réapparition du QR après réabonnement | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Rapprocher paiement, quittance unique, contact et retrait de l’annonce | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Rejouer tout le circuit avec deux clients Android sur le même serveur | Équipe produit et recette · candidat intégré et données de test |
| 🔴 | Confirmer la restauration Google sur le compte du bailleur et l’abonnement de référence | Référent Immobilier et exploitation · accès, matériel ou visa requis |

Vérifier les parcours modifiés avec les références visuelles, les langues attendues, les deux thèmes, les grands caractères, le lecteur d’écran et le retour natif selon la plateforme.

La distribution exige une version identifiée, la preuve de son origine, la mise à niveau ou le retour arrière et la conservation des données. Aucun accord de publication n’est déduit de ce document.

[Registre des 25 périmètres](README.md) · [Révisions de la reprise](reprise.json) · [Révisions antérieures](revisions.json)
