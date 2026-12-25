# Reprise Android du 25 décembre 2026

## Bouclage ciblé du 25 décembre 2026 · GitHub Actions Jobly

**Verdict technique 🟡 partiel. Verdict commercial 🔴 non validé.**

Reprise de [8553ba69](https://github.com/kenzimayaka-glitch/NAXA/commit/8553ba691c158d925e752f40b01b34dffdc0920a) sur `work/naxa-edu`. Contrôles nouveaux sur données synthétiques et runners isolés. Aucune migration Supabase, publication ni opération réelle. Les résultats ci-dessous remplacent seulement les constats correspondants dans l’historique. Les autres preuves restent attachées à leur version.

| Exigence | État | Résultat vérifié ou contrôle restant | Révision et preuve, ou responsable |
|---|---|---|---|
| Famille multi-enfants et établissements | 🟢 | Node 22 et SQLite en mémoire, 9 tests au total. Deux établissements peuvent réutiliser un identifiant local. La consultation reste liée au parent, à chaque enfant et à son établissement. Une révocation, une expiration ou un changement de parent pendant la consultation annule le résultat concerné. | [011544ab](https://github.com/kenzimayaka-glitch/NAXA/commit/011544aba9a03fde468bb47d8e12065e24bf2c1e) · [Actions 51753028043](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753028043/job/159990106220) |
| Retrait enseignant, classe et notes | 🟢 | Même campagne. L’affectation est relue avant et après la publication ou la correction. Une révocation provoque le retour arrière, sans note partielle ni consommation de l’événement. | [011544ab](https://github.com/kenzimayaka-glitch/NAXA/commit/011544aba9a03fde468bb47d8e12065e24bf2c1e) · [Actions 51753028043](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753028043/job/159990106220) |
| Navigation §62 | 🟢 | Android 14, 4 tests instrumentés de CampusRoleDeviceTest. Cinq onglets par rôle sont alimentés par une projection autorisée. Le centre ouvre les notes du parent, les devoirs de l’élève, l’agenda de l’enseignant ou l’appel de la direction. Les listes et détails sont indépendants. Révocation et changement d’élève ou d’école effacent le contexte visible. | [b2e0d31f](https://github.com/kenzimayaka-glitch/NAXA/commit/b2e0d31fd7c88cad134204cc928fd4b663d2a0ba) · [Actions 51753518466](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753518466/job/159991686170) |
| Admission, contrôle OCR et transfert | 🟢 | Node 22 et SQLite en mémoire, 5 tests au total. Le dossier exige une revue OCR rattachée à l’élève et une validation officielle du transfert requis. La chaîne simulée atteint ENR-10. Le moteur d’extraction des documents ne fait pas partie du test. | [17b9ab8d](https://github.com/kenzimayaka-glitch/NAXA/commit/17b9ab8d48ce83e8d270f116c60a201f743e7fda) · [Actions 51753963427](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753963427/job/159993109666) |
| Rapprochement Minesecpay et reçu | 🟢 | Même campagne. Le reçu synthétique est relu dans le registre après rapprochement. Le rejeu reprend la même référence. La déclaration seule, une autre facture, une incohérence de solde ou une lecture indisponible ne permettent pas la confirmation. | [17b9ab8d](https://github.com/kenzimayaka-glitch/NAXA/commit/17b9ab8d48ce83e8d270f116c60a201f743e7fda) · [Actions 51753963427](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753963427/job/159993109666) |
| Hébergement, annuaire et rôles | 🟡 | Fournir les projections CampusPortalProvider des deux établissements, raccorder les résolveurs de droits et de paiement au service habilité, puis constater le retrait effectif après réouverture. En leur absence, le portail ne propose aucun rôle fictif. | Intégration scolaire et responsables des établissements |
| OCR, bulletins, classes virtuelles, bibliothèque | 🟡 | Mesurer l’extraction sur pièces autorisées, la publication et révocation d’un bulletin, l’accès aux séances, puis la reprise de la file de prêts multisite. Les preuves bibliothèque antérieures sont conservées. | Référents pédagogiques et QA |
| Tarifs, ERP et paiement externe | 🔴 | Rapprocher les barèmes approuvés, les écritures et une preuve officielle du prestataire avec le reçu final. Aucun paiement ni document officiel émis. | Direction financière et partenaire de paiement |

Les campagnes ciblées ne certifient ni la qualification complète du produit, ni le candidat commun, ni le fonctionnement sur matériel réel. Les contrôles ordinaires des workflows restent prévus pour les modifications ultérieures.

## Historique de qualification


## Correctifs du 25 décembre 2026 · Jobly

**🟡 Bibliothèque physique. 🔴 Sortie commerciale non validée.**

- 🟢 Android [81f5b393](https://github.com/kenzimayaka-glitch/NAXA/commit/81f5b3936b24eda1a391c9de28dbcc2268a5055f), [exécution 51743876979](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51743876979). Les 26 tests instrumentés Android 14 ont abouti. Le bibliothécaire voit un rang indicatif. Après une réponse perdue, il peut relire la réservation sans la soumettre à nouveau. Les contrôles vérifient l’établissement, le titre, l’élève, l’éligibilité et la session avant et après relecture. Après [deux échecs liés à la langue](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51743195295) sur l’émulateur anglophone, la recette fixe explicitement le français et ajoute un parcours anglais avec réponse perdue, un seul envoi et confirmation tardive.
- 🟢 Services [d5719bbc](https://github.com/kenzimayaka-glitch/NAXA/commit/d5719bbc9aee72d6c38ce5ee0946735b003e422c), [exécution 51744192665](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51744192665). Les 266 tests Node et les 3 tests PostgreSQL ont réussi. Les 5 nouveaux scénarios SQLite couvrent prêt, prolongation, retard, restitution, position et annulation de réservation, priorité de la file, séparation des établissements, reprise après incident et refus des doublons. Les 3 tests PostgreSQL concernent la bourse.
- 🟡 Le circuit de prêt tourne en laboratoire. Il reste à raccorder les commandes et leur historique au service métier de deux établissements, à vérifier la révocation réelle des droits et à qualifier la synchronisation hors ligne.
- 🔴 Navigation par rôle, admission, notes et bulletins, classes, frais, interopérabilité et distribution restent à qualifier selon le registre.

Les constats antérieurs qui suivent restent datés de leurs propres versions. Ce complément remplace uniquement les points repris ci-dessus. Les vérifications ont été exécutées dans GitHub Actions sur le dépôt de Jobly. Aucun changement hébergé ni publication de ce lot.

## Historique avant les correctifs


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

Branche `work/naxa-edu` · [Bilan et preuves](https://github.com/kenzimayaka-glitch/NAXA/blob/work/naxa-edu/integration/FAMILLE-NAXA/docs/continuite-bulk5/campus237.md)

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

## Historique Android — états aux dates indiquées


Branche `work/naxa-edu` issue de `e7de4a7d`. Complément à `docs/apps/campus237/CONTINUITE_CAMPUS237.md`. Les réserves précédentes restent ouvertes.

## Modification et contrôle attendu

NAXA Edu conserve les identifiants Campus237. Depuis la bourse aux livres et depuis l’espace professionnel, effectuer une rotation puis revenir avec le geste système. Vérifier le retour interne avant la sortie et l’absence de duplication des opérations en attente. L’accueil reste une démonstration.

## Preuves

Workflow `android-campus237.yml` ajouté à la racine GitHub. Compilation, tests JVM et compilation des tests instrumentés à confirmer. Aucune exécution sur appareil attestée. Extraits du stockage consultés (Cléa, SkillUp, Wueprey). Comparaison vidéo complète en attente.

## BULK 2

Thème Campus sur la racine et actualisation de la file locale sans réinsertion. Vérifier une rotation et une erreur de lecture.

Le filtre push confirme le déclenchement. Échec initial KSP dans naxa-services. Configuration Gradle à la demande sur les modules ciblés. [Contrôle de configuration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51690518610). Les tests instrumentés doivent encore être exécutés sur appareil ou émulateur.

## BULK 3 — Android 14

[Preuve JVM de la BULK 2](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51691092851) sur e7785bd465e026a801e7cf1ba5a09a16e235048e avec 19 tests réussis. Le workflow de branche poursuit avec les tests instrumentés et leur rapport XML. Manrope Regular rétablie depuis la ressource du dépôt, licence OFL conservée.

## BULK 4 — 25 décembre 2026

Démonstration locale accessible uniquement en debug, sur ouverture explicite. Aucun ajout automatique de données de démonstration.

Reprise du candidat 259e601037dcdb439c61c638194fa4924bd8137f après le [contrôle Android ciblé](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51698301326). Scénarios instrumentés cumulés précédents 24/24. Les tests de cette passe ciblent Bulk4JourneyTest et la navigation concernée. Ne pas assimiler ces résultats à une qualification en production.
