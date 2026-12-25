# NAXA Edu — BULK 5 du 25 décembre 2026

## Audit contradictoire du 25 décembre 2026

**NAXA Edu · work/naxa-edu · 🔴 Sortie commerciale ouverte**

16 familles, 12 cas EXAM, 16 cas MC, 17 critères BMS, 21 cas FAM09 dont 15 contrôles TRF pour le transfert. Le CDC Jobly finit au §53. Le [§54 de la révision contractuelle](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/a906f5d0ee86fef63bad413791fc6c9eee439428/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L3544) complète les droits et tarifs. Les sections de conception suivantes figurent dans le prompt de la branche.

**Synthèse** · 🟢 3 vérifications ciblées · 🟡 2 points partiels · 🔴 8 écarts ou preuves indispensables manquantes. Les totaux concernent ce tableau uniquement. Les annexes se recoupent et ne donnent pas un pourcentage de réalisation.

[Registre détaillé](https://github.com/kenzimayaka-glitch/NAXA/blob/work/naxa-edu/integration/FAMILLE-NAXA/docs/audit-contradictoire/campus237/Registre.md) · [CDC et prompts par section](https://github.com/kenzimayaka-glitch/NAXA/blob/work/naxa-edu/integration/FAMILLE-NAXA/docs/audit-contradictoire/campus237/README.md) · [24 références vidéo](https://github.com/kenzimayaka-glitch/NAXA/blob/work/naxa-edu/integration/FAMILLE-NAXA/docs/audit-contradictoire/campus237/Videos.md) · [Preuves et composants](https://github.com/kenzimayaka-glitch/NAXA/blob/work/naxa-edu/integration/FAMILLE-NAXA/docs/audit-contradictoire/campus237/Preuves.md)

| Statut | Point | Constat | Suite |
|---|---|---|---|
| 🟢 | Bourse | Détails, filtres et révocation vérifiés sur émulateur. [Actions 51727263284](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727263284) | Conserver le scénario comme référence. |
| 🟢 | Réservation | Les tests JVM rejettent les dossiers étrangers, doublons et confirmations après changement de session. | Conserver ces refus lors du raccordement. |
| 🟡 | Bibliothèque et espace professionnel | [MainActivity](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/apps/android/campus237/src/main/java/cm/naxa/campus237/MainActivity.kt#L36) conditionne la bibliothèque à un hôte. La file de démonstration reste en debug. | Prouver prêt, retour, retard et synchronisation avec deux établissements autorisés. |
| 🔴 | Navigation §62 | [MainActivity](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/apps/android/campus237/src/main/java/cm/naxa/campus237/MainActivity.kt#L61) présente des accès dans une colonne. Les cinq destinations et le centre distinct manquent à cette racine. | Implémenter les cinq piles selon le rôle, puis tester retour, état et accessibilité. |
| 🔴 | Admission et résultats | EXAM-01 à EXAM-12 ne disposent pas de preuve complète sur cette branche. | Tester dossier, OCR, correction, publication et accès du seul destinataire. |
| 🔴 | Pédagogie et vie scolaire | Le hub professionnel partagé ne prouve pas les notes, bulletins, convocations, transfert et retrait des droits enseignant. | Tracer chaque opération de l’école au compte famille, y compris correction et révocation. |
| 🔴 | Cours et masterclass | Deux formats de classes virtuelles et MC01 à MC16 sans preuve terminale. | Qualifier séances, ateliers, présence, modération et droits de rediffusion. |
| 🔴 | Services famille | Pas de preuve intégrale pour avis, météo, annuaire et fratries multi-écoles. | Tester séparation des enfants, retrait des avis et accès selon le forfait. |
| 🔴 | Frais et interopérabilité | La file de démonstration ne prouve aucun règlement. | Qualifier Minesecpay, reçu, ERP tiers et tarifs autorisés avec comptes distincts. |
| 🟢 | Release non signée | [Actions 51728223412](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51728223412) confirme le paquet non débogable sans les libellés de fermeture de la démo. | Limiter le verdict à cette vérification. |
| 🔴 | Distribution | Installation signée sur appareil non prouvée. | Vérifier signature, mise à jour et fonctionnement sans laboratoire. |
| 🟡 | Références visuelles | 24 transpositions documentées. Le visionnage par échantillons ne prouve pas la conformité du rendu. | Comparer sur candidat clair et sombre, petit écran, texte agrandi, TalkBack, mouvement réduit et retour système. |
| 🔴 | Sortie commerciale | Preuves de bout en bout et physiques incomplètes. | Lever les réserves du registre et rattacher les preuves au candidat livré. |

Le vert exige une preuve limitée à l’assertion indiquée. Le jaune signale une réalisation partielle ou une correspondance à vérifier. Le rouge signale un écart observable ou l’absence d’une preuve décisive dans le périmètre consulté. Il ne signifie pas nécessairement qu’aucun développement n’existe.

Inventaire GitHub Actions [Actions 51730633636](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51730633636) sur les sources applicatives de `55a9a689929493350e081732d1d8a53bfddc9d7b`. Relecture des rapports disponibles sans nouvelle recette fonctionnelle, sans appel à une base hébergée ni déploiement. Les preuves historiques restent attachées à leurs candidats. Les vérifications des branches portent sur le module Android actif et les registres. Les parcours web, services, composants partagés et variantes non rattachées ne sont pas tous retracés de bout en bout.

## Historique antérieur à l’audit

Les états et nombres ci-dessous décrivent leurs dates respectives. Utiliser le tableau et les annexes ci-dessus pour la reprise.


### Bilan initial de la BULK 5 avant confrontation

Branche `work/naxa-edu`

**4 points verts · 5 jaunes · 3 rouges.** Vert signifie vérifié sur le périmètre indiqué. Jaune signifie partiellement réalisé ou vérifié. Rouge signifie bloqué ou sans preuve indispensable. Ces décomptes concernent les points suivis ici et ne mesurent pas un pourcentage de réalisation du produit.

| Statut | Point | Acquis ou constat | Suite ou preuve |
|---|---|---|---|
| 🟢 Vert | Android 14 | 19 tests JVM et un scénario instrumenté réussis, sans échec ni test ignoré. | [Rapport GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727263284). |
| 🟢 Vert | Bourse aux livres | Plafonds invalides refusés, recherche vide et remise à zéro des six filtres vérifiées. | Acquis sur le scénario ciblé. |
| 🟢 Vert | Session de la bourse | Révocation contrôlée en test. | Acquis sur données de test. |
| 🟢 Vert | Release non signée | Paquet non débogable, libellés de fermeture de la démo absents des DEX. | [Preuve release](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51728223412). |
| 🟡 Jaune | Famille et bibliothèque | Démonstration limitée au debug. | Vérifier avec des comptes habilités les accès multi-enfants et multi-écoles, puis leur révocation. |
| 🟡 Jaune | Hors ligne | File locale et reprise après rotation travaillées. | Prouver la reprise après erreur, sans doublon, et la synchronisation sur la durée prévue. |
| 🟡 Jaune | Langues | Parcours anglais de démonstration contrôlé antérieurement. | Achever les contrôles FR, EN, arabe avec mise en page droite à gauche et fulfulde. |
| 🟡 Jaune | Parcours scolaires | La recette de la bourse couvre une partie du produit. | Documenter séparément admissions, transferts, notes, convocations, classes virtuelles et messagerie. |
| 🔴 Rouge | Minesecpay | Aucune preuve de paiement réel dans cette passe. | Qualifier le rapprochement et le reçu sur une cible autorisée. |
| 🔴 Rouge | Distribution | Seule la variante non signée a été contrôlée ici. | Signer le candidat puis vérifier installation et absence de démo sur appareil. |
| 🟡 Jaune | Interface et accessibilité | Des extraits vidéo ont été consultés. La comparaison reste partielle. | Comparer les variantes du dépôt et du stockage, puis vérifier clair et sombre, petite largeur, texte agrandi et TalkBack. |
| 🔴 Rouge | Validation commerciale | La recette ciblée ne suffit pas pour autoriser la diffusion. | Lever les réserves, documenter les essais physiques et valider le candidat final. |

## Détail des preuves et réserves


Branche `work/naxa-edu`. [BULK 4](../continuite-bulk4/campus237.md) · [Continuité Android](../../apps/android/campus237/CONTINUITE_JOBLY_20261225.md)

## Candidat Android

[GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727263284) sur `1bc5648d`. Rapports XML contrôlés, 19 tests JVM et un scénario instrumenté ciblé sur Android 14 réussis, aucun échec ni test ignoré.

La bourse aux livres refuse les plafonds négatifs, décimaux et trop longs sans en modifier le montant. Le compteur, l’état vide et la réinitialisation des six filtres rendent la recherche réversible. Le scénario vérifie les détails, les filtres et la révocation de session.

## Variante release

[Compilation GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51728223412) sur `8e1a2c9a`. Identifiant cm.naxa.campus237 vérifié, paquet non débogable et libellés FR/EN de fermeture de la démonstration absents des DEX. APK non signé contrôlé sur le runner, sans publication. SHA-256 `84ba854c40f8352a12615f6f32e717f7b897e44a4788a7adf77e07ea4414032a`. Reste à vérifier le comportement sur appareil avec la version signée.

## À reprendre

Contrôler la session famille et les habilitations réelles de la bibliothèque, puis les versions arabe et fulfulde. La démonstration reste en debug. Référence visuelle consultée sur le stockage, SkillUp de The Flutter Lover, pour la hiérarchie de l’action principale.

## Limites de cette passe

Références du dépôt et du stockage à conserver. Les extraits consultés ne couvrent pas toutes les variantes vidéo. La conformité visuelle exhaustive, les essais physiques et la qualification commerciale restent ouverts. Aucune mise en production.
