# 04 · NAXA Services

[Dernière vérification Android et réserves au 25 décembre](CINQ.md#naxa-services) · [Justificatifs par critère](CINQ-DUO.md). Le relevé antérieur est conservé ci-dessous.

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

## Reprise des six applications du 25 décembre

[Registre des six](SIX.md) · [Continuité de référence](../FAMILLE-NAXA/docs/naxa-services/NAXA_SERVICES_CONTINUITY_2026-11-21.md) · [Complément](../FAMILLE-NAXA/docs/naxa-services/operations/BULK8_CANDIDAT_CUMULATIF_20261221.md)

🟢 **Acquis historiques.** Le socle Android et authentification conserve ses 13 succès. Le redémarrage hors ligne et le refus de l’ancien journal sont attestés le 20 décembre. La grille métier conserve 37 critères actifs après les six retraits. La connexion et la navigation avec session ont un résultat réussi sur le banc Jobly.

🟢 **Complément vérifié.** L’application prestataire bloque les devis hors plafond et contrôle l’accusé de l’envoi. Après approbation dans LOYABLE, Services relit la décision et masque la mission quand la session est révoquée. Essai à deux applications sur un émulateur, serveur N6 jetable.

[7 essais Android N6 communs](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51779083399/job/160074026315) · [Compilation Release](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51779994634/job/160076969347) · [Session et navigation antérieures](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51745757759/job/159966921446)

🟡 **À terminer.** Terminer les preuves par activité sur les 37 critères maintenus, notamment rendez-vous, dossiers, remise, charges, caisse et stock hors ligne. Vérifier la clôture unique avec les profils métier hébergés.

🔴 **Distribution.** Le certificat de novembre signalé exposé figure dans l’approbation du 11 décembre. Le 20 décembre, l’APK interne utilise un autre certificat et porte une interdiction de diffusion. Une décision du propriétaire sur la référence de production est nécessaire. [Justificatif de signature](../FAMILLE-NAXA/docs/naxa-services/operations/qualification-408a4ac9.md#L7-L10).

---

Les constats suivants décrivent les campagnes antérieures. Les compléments ci-dessus prévalent pour les points réexaminés.

## Qualification CTO du 25 décembre

**Commerce et paiements** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** 37 critères actifs · seuil 34. 14 à rejouer ou rapprocher, 9 partiels, 14 externes au relevé de départ. Les 6 retraits sont exclus.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Session hors ligne | 2/2 sur JVM. Une preuve sans version attendue ou des identifiants vides, ambigus ou répétés ne permettent plus de rétablir le périmètre. | [eda5757a](https://github.com/kenzimayaka-glitch/NAXA/commit/eda5757a213a6a67b042f807ca5adca5295c8cd2) · [Actions 160053544180](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772674174/job/160053544180) | 37 critères actifs à rattacher au candidat. Six retraits exclus. |
| 🟢 Services et LOYABLE · rattachement de la mission | La même preuve à deux clients vérifie les bornes du devis, le rattachement de l’accusé et la révocation après une livraison doublée dans chaque sens. | [a7331426](https://github.com/kenzimayaka-glitch/NAXA/commit/a73314262390886e1834da779e1f75eb563e7d8c) · [Actions 160055671807](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773319596/job/160055671807) | Un seul parcours partagé. Aucun second succès ajouté au décompte. |

**Distribution** · naxa-services · Compilation Release · [8546fb1a](https://github.com/kenzimayaka-glitch/NAXA/commit/8546fb1aed0244ddad5742801149b1167d960d6e) · [Actions 160055455089](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773252933/job/160055455089). Sans signature commerciale.

**Prochaine validation** · Vérifier la remise, la caisse et la perte des droits sur les deux appareils Android.

### Derniers contrôles transversaux

- 🔴 [Projet FAMILLE-NAXA](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774466444/job/160059322913) · Contrôle des métadonnées refusé, HTTP 403. Le résultat concerne la liaison centrale. Les produits autonomes ont leurs propres vérifications.
- 🔴 [Comptes pilotes](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774466444/job/160059323002) · Paramètres incomplets pour NAXA+, GrillaD, LOYABLE et les deux profils Services. Cette vérification par groupe ne dénombre pas les comptes existants.
- 🟢 [Références Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774569540/job/160059638798) · Contrôle collectif réussi pour les 19 identités attendues et la validité du certificat de transfert. Aucune preuve de mise à niveau du nouveau code ne s’en déduit.

## Historique et réserves antérieures

## Reprise du 25 décembre · contrôles complémentaires

[Source retenue d502346d](https://github.com/kenzimayaka-glitch/NAXA/commit/d502346ddcb59368e69020a6be7aee3e429c9ed6) · [Registre des preuves](REPRISE.md) · [Parcours restant à qualifier](#conditions-restant-à-remplir)

| Contrôle réussi | Source et tâche GitHub Actions | Limite de la preuve |
|---|---|---|
| 🟢 2/2 Compose Android 15. Relecture avant décision, révocation et réaffectation bloquantes, réutilisation du même identifiant après perte de réponse. | [bc9292c6](https://github.com/kenzimayaka-glitch/NAXA/commit/bc9292c62a83a4f5269094e30d9e624047091f1d) · [Tâche 160028402489](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51764890019/job/160028402489) | Transport simulé, les deux appareils sur le même serveur restent à vérifier. |
| 🟢 7 jalons Chromium avec deux sessions, Auth et PostgreSQL isolés, devis de 10 000 FCFA, changement de validité avant décision, approbation après relecture, clôture, refus et révocation relus. | [97c0ced9](https://github.com/kenzimayaka-glitch/NAXA/commit/97c0ced97a0c80c74cb1438048aff76eece9f991) · [Tâche 160029086282](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51765101888/job/160029086282) | Aucune preuve sur deux appareils physiques. |
| 🟢 Cinq essais Compose sur Android 15. Acceptation de la mission dans Services, approbation du devis de 10 000 FCFA dans LOYABLE malgré la réponse perdue, relecture du statut approuvé, fin des travaux, refus d’une seconde mission et rejet après révocation. La base confirme la clôture et le rejeu sans doublon. | [4e4aa4d4](https://github.com/kenzimayaka-glitch/NAXA/commit/4e4aa4d4342f61aaa8a380adc728dfb1800ac38e) · [Tâche 160034905837](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51766895498/job/160034905837) | Deux applications installées sur le même émulateur. Un relais local associe leurs écrans à deux sessions Web authentifiées, sur une base jetable. Le devis initial et la clôture sont pilotés par API. Restent les transports natifs sur deux téléphones. |

Le résultat vaut pour le scénario et la révision cités. Les conditions commerciales restent ouvertes.

## Références de la campagne antérieure

Branche `bulk/qualification-20261225` · [9d4ac613](https://github.com/kenzimayaka-glitch/NAXA/commit/9d4ac613c86f07b5255d2fa71e9a22d60c7d020f) · [Contrôle commun](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326)

## Acquis antérieurs conservés

Deux organisations jetables, Auth et le serveur Services. PIN défilable et retour au menu depuis ses sous-écrans. Nouvelle session après redémarrage, refus anonyme, accès d’essai et règle du mot de passe vérifiés. Les deux comptes passent le PIN, six destinations et la déconnexion. Le premier workflow échouait sur le PIN, le second cible la reprise corrigée.

[7c9b89f3 · 51744064125](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51744064125) · [3a82cf43 · 51745757759](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51745757759)

## Contrôles ciblés

| Exigence | État | Résultat et environnement | Révision et preuve |
|---|:---:|---|---|
| Affectation des interventions | 🟢 | 1 parcours Compose, Android 15. Contrôle des dates et du devis. Cloisonnement du brouillon par prestataire et réinitialisation lors d’un changement de sélection. | [57a85df8](https://github.com/kenzimayaka-glitch/NAXA/commit/57a85df837075b01ca6f7c31431a2802954dc4c8) · [Actions 51752928209](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51752928209/job/159989800870) |

La [recette Web sous deux sessions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51751271795/job/159984534139) couvre le devis, la décision, la clôture, le refus, la révocation et le rejeu sur environnement isolé. Les clients Android ont ensuite été reliés sur un émulateur à des sessions de laboratoire séparées.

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

[Registre des 25 périmètres](README.md) · [Révisions de la reprise](reprise.json) · [Révisions antérieures](revisions.json)
