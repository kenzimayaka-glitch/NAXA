# 06 · GrillaD

[Dernière vérification Android et réserves au 25 décembre](CINQ.md#grillad). Le relevé antérieur est conservé ci-dessous.

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

## Reprise des six applications du 25 décembre

[Registre des six](SIX.md) · [Continuité de référence](../FAMILLE-NAXA/docs/grillad/GRILLAD_CONTINUITE.md) · [Complément](../FAMILLE-NAXA/docs/grillad/CONTINUITE_C01_C02_C03_20261224.md) · [Version précédemment affichée](https://github.com/kenzimayaka-glitch/NAXA/blob/d5b9c8d3d80bebb21ea1376919dff50139a10d95/integration/FAMILLE-NAXA/docs/grillad/GRILLAD_CONTINUITE.md)

🟢 **Acquis historiques.** Les recettes Jobly complètent la continuité C01 à C03 du 24 décembre. Le QR, la navigation et le parcours vendeur, gérant et propriétaire avec déconnexion puis reprise ont déjà passé leurs essais isolés.

🟢 **Complément vérifié.** La lecture de la photo de pointage contrôle l’identité, le site, les droits et la disponibilité de la pièce à l’ouverture et au retour. Trois tests JVM sont passés. La fonction SQL journalise deux lectures autorisées et rejette les quatre cas invalides avec droits simulés. Les deux essais de préconnexion passent en mode avion sur Android 15 sans route par défaut. Les écrans de connexion, de récupération et d’invitation s’ouvrent hors ligne.

[Navigation et QR](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51745452306/job/159965944821) · [Synchronisation](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746824243/job/159970330797) · [3 contrôles JVM](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51779130997/job/160074183396) · [Lecture SQL](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51779390662/job/160075035343) · [Compilation Release](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51779580438/job/160075645092) · [Préconnexion hors ligne et rendu](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51780922813/job/160079948545)

🟡 **À terminer.** Rapprocher les inventaires GrillaD et ZIPPLE après annulation, les intrants, pertes, primes et objectifs. Vérifier la caméra, la restauration Google et les comptes habilités sur les installations prévues. Mesurer la fluidité sur téléphone. Sur émulateur debug, 13 images sur 37 sont saccadées, le 95e centile est de 150 ms et les trois démarrages prennent de 3,65 à 4,06 s.

🔴 **Distribution.** Le contrôle du coffre historique a réussi. Le paquet commercial reste soumis au circuit qualifié, à la référence GRILLAD_SIGNING_CERT_SHA256 et au canal privé. [Justificatif de signature](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/49657523022/job/154293531348).

---

Les constats suivants décrivent les campagnes antérieures. Les compléments ci-dessus prévalent pour les points réexaminés.

## Qualification CTO du 25 décembre

**Commerce et paiements** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** Périmètre complet à dénombrer. Les contrôles disponibles ne suffisent pas pour calculer un taux de livraison.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Reprise des lots hors ligne | 2/2 sur JVM. La file reste intacte si l’accusé vise un autre événement ou si les compteurs du lot divergent. | [eda5757a](https://github.com/kenzimayaka-glitch/NAXA/commit/eda5757a213a6a67b042f807ca5adca5295c8cd2) · [Actions 160053544167](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772674174/job/160053544167) | L’inventaire entre GrillaD et ZIPPLE et la restauration Google restent ouverts. |

**Distribution** · grillad · Compilation Release · [8546fb1a](https://github.com/kenzimayaka-glitch/NAXA/commit/8546fb1aed0244ddad5742801149b1167d960d6e) · [Actions 160055454959](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773252933/job/160055454959). Sans signature commerciale.

**Prochaine validation** · Reprendre les deux inventaires après annulation d’une commande liée.

### Derniers contrôles transversaux

- 🔴 [Projet FAMILLE-NAXA](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774466444/job/160059322913) · Contrôle des métadonnées refusé, HTTP 403. Le résultat concerne la liaison centrale. Les produits autonomes ont leurs propres vérifications.
- 🔴 [Comptes pilotes](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774466444/job/160059323002) · Paramètres incomplets pour NAXA+, GrillaD, LOYABLE et les deux profils Services. Cette vérification par groupe ne dénombre pas les comptes existants.
- 🟢 [Références Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774569540/job/160059638798) · Contrôle collectif réussi pour les 19 identités attendues et la validité du certificat de transfert. Aucune preuve de mise à niveau du nouveau code ne s’en déduit.

## Historique et réserves antérieures

## Reprise du 25 décembre · contrôles complémentaires

[Source retenue d502346d](https://github.com/kenzimayaka-glitch/NAXA/commit/d502346ddcb59368e69020a6be7aee3e429c9ed6) · [Registre des preuves](REPRISE.md) · [Parcours restant à qualifier](#conditions-restant-à-remplir)

| Contrôle réussi | Source et tâche GitHub Actions | Limite de la preuve |
|---|---|---|
| 🟢 8/8 Node dont sept sous-tests. Chromium et PostgreSQL jetable avec les fonctions métier des deux stocks. ZIPPLE 17 → 14 → 17 et GrillaD 2 → 0 → 2, commande concurrente, reprise, erreurs de site, annulations et restitutions uniques. | [c0e45a07](https://github.com/kenzimayaka-glitch/NAXA/commit/c0e45a076ec6f3f3b9a3bdb0ebf462def4233eee) · [Tâche 160030079717](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51765416323/job/160030079717) | Fixtures de schéma, identité et transport simulés, pas de synchronisation hébergée ni de restauration Google. |
| 🟢 3/3 Node supplémentaires sur la passerelle GrillaD avec RPC simulés. La lecture de 6 000,00 FCFA conserve 6 000 FCFA, coupure et saisie ambiguë couvertes. | [db61c58f](https://github.com/kenzimayaka-glitch/NAXA/commit/db61c58f994b9b90e5a612d53fd4abb5923c94ba) · [Tâche 160028764175](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51765002187/job/160028764175) | Paiement opérateur non testé. |
| 🟢 Contrôle de non-régression de la PR nº 2. Les 25 tests de lecture et de rapprochement passent après ajout du fichier GrillaD au dossier extrait par GitHub Actions. Les messages recomposés et les dates impossibles restent refusés. | [e937e585](https://github.com/kenzimayaka-glitch/NAXA/commit/e937e585f5f29706dda96652fb766137af34c816) · [Tâche 160037006316](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51767556049/job/160037006316) | Reprise du même jeu de tests. Ces résultats de la PR ne sont pas 25 scénarios métier supplémentaires. Aucun paiement réel. |

Le résultat vaut pour le scénario et la révision cités. Les conditions commerciales restent ouvertes.

## Références de la campagne antérieure

Branche `bulk/qualification-20261225` · [9d4ac613](https://github.com/kenzimayaka-glitch/NAXA/commit/9d4ac613c86f07b5255d2fa71e9a22d60c7d020f) · [Contrôle commun](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326)

## Acquis antérieurs conservés

Lot hors ligne isolé par utilisateur, site, caisse et jour. Un article retiré ou dont le prix change bloque l’envoi. 67 tests JVM et 3 Android. GRILLADUI

[c99191de · 51745452306](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51745452306) · [e0379d70 · 51746824243](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746824243)

## Contrôles ciblés

| Exigence | État | Résultat et environnement | Révision et preuve |
|---|:---:|---|---|
| Reprise des lots de vente | 🟢 | 1 essai Android 15. Deux instances partagent la même file chiffrée. Écritures concurrentes, doublon de ligne, mauvais site et ordre de reprise contrôlés. | [7f288909](https://github.com/kenzimayaka-glitch/NAXA/commit/7f2889090d40476af91db4e6e539db239e4ed321) · [Actions 51753315688](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753315688/job/159991030770) |
| Annulation après perte de réponse | 🟢 | 7 contrôles communs avec ZIPPLE. Deux portions réservées puis rendues une seule fois. Deuxième commande refusée faute de stock. Accusé invalide rejeté. Fonctions métier sur PostgreSQL jetable, transport simulé. | [5d7bf722](https://github.com/kenzimayaka-glitch/NAXA/commit/5d7bf722d174bdde31edeeed0f0dc3005dc366d0) · [Actions 51754933723](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51754933723/job/159996293085) |

## Conditions restant à remplir

| État | Prochain contrôle | Responsable et dépendance |
|:---:|---|---|
| 🟡 | Clôturer les exigences C01 à C03, dont intrants, pertes, primes et objectifs | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Rapprocher la clôture et les deux inventaires après une annulation entre applications | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Vérifier les photos, leur réouverture et la récupération du dossier | Équipe produit et recette · candidat intégré et données de test |
| 🔴 | Valider le circuit de restauration Google et les recettes sur les deux installations autorisées | Référent Grillades et exploitation · accès, matériel ou visa requis |

Vérifier les parcours modifiés avec les références visuelles, les langues attendues, les deux thèmes, les grands caractères, le lecteur d’écran et le retour natif selon la plateforme.

La distribution exige une version identifiée, la preuve de son origine, la mise à niveau ou le retour arrière et la conservation des données. Aucun accord de publication n’est déduit de ce document.

[Registre des 25 périmètres](README.md) · [Révisions de la reprise](reprise.json) · [Révisions antérieures](revisions.json)
