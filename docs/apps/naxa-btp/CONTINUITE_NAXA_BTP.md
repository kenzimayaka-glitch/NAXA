# NAXA BTP · Continuité du 25 décembre 2026

## BULK 16 · Bon de transfert et valeur des matériaux · 25 décembre 2026

**🟢 Recette ciblée réussie · 🟡 Technique partielle · 🔴 Commercial non validé**

Branche `work/naxa-btp` · [Reprise 31f9368d](https://github.com/kenzimayaka-glitch/NAXA/commit/31f9368d64ed431a596c62e48da3cb75fea45dd4) · [Révision testée 58f38189c023a710ecfbe7fc74fc3c225579d984](https://github.com/kenzimayaka-glitch/NAXA/commit/58f38189c023a710ecfbe7fc74fc3c225579d984) · [GitHub Actions Jobly 51772567791 · tâche 160053213788](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772567791/job/160053213788)

| Parcours partiel | Résultat observé | Reste à qualifier |
| --- | --- | --- |
| P046 | Sur le bon TR712, 30 kg à 120 XAF donnent 3 600 XAF. Une quantité de 31 kg, un coût nul ou un bon absent sont refusés. Lorsque le journal reçoit AC-9, la pièce distingue l’arrivée du transit. | Le responsable chantier doit désigner le réceptionnaire et obtenir le visa. La pièce locale ne crédite aucun stock. |

Le [contrôle du journal actuel](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51766107239/job/160032322158) confirme que chaque mouvement appartient à son agent. La [référence isolée de réception](https://github.com/kenzimayaka-glitch/NAXA/blob/a682d7009b4847d940617d81e0d0cdb68b5ad3de/qa/reference/README.md) dispose d’une [preuve séparée](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51766863854/job/160034797912). Pour 20 kg reçus, le solde du destinataire passe de 1 à 21 kg une seule fois. Le contrat de laboratoire reste à raccorder et à faire approuver. Le client actuel ne propose aucune réception interagents.

Le détail du dossier ouvre un registre local chiffré par espace de travail. Les références sont contrôlées avant enregistrement. La pièce est séparée du journal synchronisé. La déconnexion avec effacement la supprime de cet appareil.

5 tests JVM et 1 parcours tactile sur émulateur Android 15. La recette saisit une valeur invalide, ferme sans enregistrer, enregistre une pièce valide, rouvre le coffre, vérifie la séparation des espaces, bloque le doublon et confirme le retrait avec conservation de l’historique. Une ancienne version ne peut pas écraser le registre. Le journal métier reste inchangé et les opérations sont relues sur PostgreSQL 17 éphémère avec une identité de laboratoire.

[APK de démonstration hors ligne 0.16 et empreinte](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772567791/artifacts/17843451910) · [Rapports JVM et Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772567791/artifacts/17842713860)

SHA-256 de naxa-btp.apk · `101cc17a4441091a340c10ce07f9a7117587dad01515bb7ec9005cde064c4e80`

La démonstration est compilée sans les fichiers de configuration de recette. Le scénario connecté utilise une compilation distincte du même code et des données synthétiques. La signature de distribution et les essais sur terminaux physiques restent ouverts.

### Écart aux critères de livraison

Sur 113 parcours distincts, le registre de reprise recense 0 validation intégrale, 18 parcours partiels et 95 sans qualification suffisante. Le seuil de 90 % exige encore 102 dossiers de preuve complets. Un appui de code ou un essai limité à un seul rôle reste partiel. Aucun pourcentage d’avancement produit ne se déduit du nombre de tests réussis. Les bilans plus anciens conservent leur date et leur périmètre.

Aucune migration, modification de droits, écriture sur une base hébergée ou publication.

## BULK 15 · Inventaire et mouvements de stock · 25 décembre 2026

**Technique 🟡 partiel · Commercial 🔴 non validé**

Reprise de [41db3336](https://github.com/kenzimayaka-glitch/NAXA/commit/41db3336b0ea1a3f3ac586a342d11a0403881fdc) sur la branche `work/naxa-btp`. Les preuves antérieures gardent leur portée sur les révisions indiquées.

### 🟢 Contrôles ciblés de P043–P048

La liste et le détail gardent l’écart du dernier inventaire après un mouvement ultérieur. Un comptage de 68 kg pour 70 kg conserve l’écart de −2 kg après une sortie de 5 kg et une réception de 3 kg. Le comptage suivant de 68 kg lève l’alerte sans modifier le disponible. Un bon déjà saisi reste refusé malgré les espaces ou la casse.

7 contrôles JVM et 2 essais Android. Le parcours tactile rejette un coût nul, ferme la saisie puis valorise l’écart à −600 XAF avant de relire le journal distant.

Les deux instances du coffre tentent de remplacer la même version du journal dans le même processus. Une seule écriture est acceptée. La seconde ne modifie ni le journal ni l’archive des refus. Une nouvelle lecture permet une reprise. Cette protection locale complète la relecture distante effectuée séparément sur PostgreSQL 17 éphémère avec un émulateur Android 15.

Révision contrôlée · [00871d50332f07c9c3d0e51a63e128c86a594e6f](https://github.com/kenzimayaka-glitch/NAXA/commit/00871d50332f07c9c3d0e51a63e128c86a594e6f)  
Preuve GitHub Actions Jobly · [Actions 51764806447 · tâche 160028134293](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51764806447/job/160028134293)

[Rapports des essais](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51764806447/artifacts/17840755662) · [APK de démonstration hors ligne et empreinte](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51764806447/artifacts/17840511167)

SHA-256 de naxa-btp.apk · `6859e9d529244f588a0c1d181d71b5f0666c1b47dcd1e28f44ea5e1cab535741`

La démonstration conserve la version Android 0.14. La signature de distribution et la mise à niveau sans perte restent à vérifier sur un candidat de livraison ultérieur.

### 🟡 Couverture métier et 🔴 conditions de livraison

Le responsable chantier et l’équipe stock doivent rapprocher le transfert et ses pièces de réception entre deux agents, contrôler le visa et les droits par site puis relier achats, planning, coûts et réception. Le résultat de cette passe ne couvre pas à lui seul les 113 parcours. Les autres exigences conservent leur statut documenté. Aucune migration, publication ou écriture en production.


## BULK 14 · BTP-06 · Valorisation et écarts

**🟢 Contrôles ciblés réussis · 🟡 Produit technique partiel · 🔴 Mise en service non validée**

| Contrôle et révision | Résultat sur GitHub Actions Jobly |
| --- | --- |
| 🟢 [Correction tactile · 5d4c932d](https://github.com/kenzimayaka-glitch/NAXA/commit/5d4c932dbfc0ad02eb2408ba554938922fee029a) · [GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51752739877/job/159989177854) · [Rapport de contrôle](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51752739877/artifacts/17836115331) | P044, P110, S121 · Deux agents saisissent le bon BR-C90. Le second écran conserve les 20 kg saisis et permet de corriger la référence en BR-C91. |
| 🟢 [Android 0.14 · ca845814](https://github.com/kenzimayaka-glitch/NAXA/commit/ca8458140e4ff41b87c4ddd7c031e1435859dd7b) · [GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753345788/job/159991127203) · [Rapport de contrôle](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753345788/artifacts/17836530068) | P043, P046–P048, S054, S058 et S059 · Une entrée de 130 kg et un transfert de 30 kg laissent 100 kg disponibles. Un comptage de 95 kg donne un écart de −5 kg. L’émulateur refuse un coût nul. Après fermeture, un coût unitaire de 120 XAF affiche −600 XAF. Le calcul n’ajuste aucun stock. |

**Correction de la dernière ligne refusée.** Deux agents fictifs opèrent sur le même site. PostgreSQL refuse le doublon (PT409). L’interface bloque une valeur inchangée et présente l’ancien et le nouveau champ avant confirmation. Après annulation, une nouvelle tentative reçoit une erreur HTTP 503 au contrôle d’accès. La saisie reste disponible et le journal reste inchangé. La confirmation suivante réussit. Les assertions comparent les deux journaux relus sur le serveur, le refus archivé dans le coffre local et la séparation du compte invité. Les conflits antérieurs et les modifications de plusieurs champs demandent encore une revue.

**Recette métier.** Les cinq contrôles vérifient la séparation du transit, l’écart historique après un mouvement, la réception, les grands montants sans dépassement et les coûts invalides. Le scénario Android vérifie aussi l’absence d’altération du journal métier relu sur le serveur. La correction tactile a sa propre preuve sur la première révision. La seconde campagne cible les nouveaux calculs et leur interface.

**Livrable.** [APK de démonstration 0.14 et somme SHA-256](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753345788/artifacts/17836450489). Le paquet hors ligne est construit avant ajout des données de connexion du laboratoire. Le contrôle de l’archive vérifie leur absence. Les essais instrumentés utilisent ensuite une compilation de recette issue du même code, configurée pour la boucle locale.

- Révision du candidat Android 0.14 · `ca8458140e4ff41b87c4ddd7c031e1435859dd7b`
- SHA-256 de naxa-btp.apk · `146b1c7ee162a83363b5640f737fba986104f01fc73db3112f58c437f70f4cf4`
- Révision de la correction · `5d4c932dbfc0ad02eb2408ba554938922fee029a`

**Limites de la preuve.** Émulateur Android 15, PostgreSQL 17 éphémère et définitions SQL du projet sur runner GitHub hébergé. Le service HTTP et les identités sont simulés. Aucun accès hébergé, aucune migration Supabase ni opération réelle dans cette passe. Les campagnes antérieures sont conservées sur leurs révisions propres. Les artefacts GitHub ont une durée de conservation limitée.

**À reprendre.** Le responsable des stocks doit préciser la méthode de valorisation et les justificatifs de visa. L’équipe métier doit éprouver la remise et la réception par deux agents habilités distincts, puis la correction d’inventaire approuvée. L’équipe Android doit encore qualifier langues, thèmes, grands caractères, TalkBack, gestes de retour, comparaison vidéo et mise à niveau sur appareil. La distribution signée et la réception commerciale exigent une validation distincte.


## Historique des preuves BULK 13 · BTP-06 · Stocks et transferts

**🟢 Trois contrôles techniques réussis · 🟡 Métier et interfaces à compléter · 🔴 Mise en service à qualifier**

[Android 0.13 · d195bbd2](https://github.com/kenzimayaka-glitch/NAXA/commit/d195bbd2b94a752cade03273fb4d79faf41a6b06) · [Campagne GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746706899) · [APK de démonstration et tests unitaires](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746706899/artifacts/17833154004) · [Rapport de l’émulateur](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746706899/artifacts/17832893960)

| Contrôle du candidat | Résultat observé |
| --- | --- |
| 🟢 Saisie depuis Android 15 | Saisie de 100 kg de sable puis transfert de 20 kg du chantier Nord au chantier Sud. L’écran distingue les 80 kg disponibles des 20 kg en transit. Chaque opération est relue sur le serveur de recette et dans le coffre associé au compte. Le coffre de démonstration reste inchangé. |
| 🟢 Contrôles côté serveur | La réception crédite une seule fois le chantier destinataire. Deux sacs sont utilisables, puis quatre après réception. Trois requêtes identiques sur la seconde arrivée laissent un total de six. Une unité incompatible, la consommation pendant le transit et la sortie au-delà du solde échouent. |
| 🟢 Refus et correction entre deux comptes | Deux comptes présentent le même bon de réception. La seconde saisie conserve la quantité et le dossier, puis la référence corrigée est relue deux fois. |
| 🟡 Parcours à compléter | Les deux chantiers sont des stocks nommés dans le périmètre d’un seul agent et d’un seul site habilité. La remise entre agents ou entre deux sites d’autorisation, le visa distinct, les ajustements d’inventaire et la valorisation restent à qualifier. |

La campagne valide [la compilation et les tests unitaires](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746706899/job/159969956787), [les douze tests instrumentés sous Android 15](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746706899/job/159969957099) et [les essais sur Supabase temporaire](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746706899/job/159969957140). Le rapport répertorie 25 tests unitaires réussis, sans échec ni test ignoré. Le premier parcours utilise les contrôles de saisie Compose. Le scénario de correction appelle directement le client Android et le serveur isolé avec deux comptes fictifs. Le formulaire de correction a ensuite été contrôlé dans la campagne BULK 14, décrite plus haut.

Le serveur arbitre les tentatives concurrentes. Un refus de doublon ou de réservation reste visible dans le dossier local et les autres dossiers indépendants peuvent avancer. La correction vérifie les droits et les opérations antérieures. Elle porte sur un seul champ de la dernière ligne refusée. L’ancienne valeur reste dans le coffre local jusqu’à la déconnexion. Les refus plus anciens ou les dossiers dépendants nécessitent une revue.

Pour BULK 13, GitHub Actions a exécuté les contrôles sur une base neuve et jetable avec la CLI Supabase 3.8.0. Le fichier `database/004_book.sql` est une définition de laboratoire. Une cible qui a déjà appliqué cette version nécessiterait une migration distincte et un contrôle des données existantes. L’APK distribué ici fonctionne en démonstration locale. Aucun service permanent n’a été modifié. Les artefacts GitHub peuvent expirer.

## Tableau de continuité au 25 décembre 2026

**🟢 Contrôles historiques BULK 13 · 🟡 Couverture métier et UI · 🔴 Mise en service non validée**

🟢 Vert signifie que la preuve couvre le contrôle nommé. 🟡 Jaune indique un acquis partiel ou une préparation documentée. 🔴 Rouge indique qu’aucune preuve suffisante du résultat demandé n’est identifiée. Vérifier l’existant avant de développer un point rouge. Aucun échec technique n’est déduit d’une preuve absente.

| Contrôle | Statut | Acquis sur le candidat lié ci-dessus | Suite |
| --- | --- | --- | --- |
| Android | 🟢 Validé | Compilation et tests unitaires réussis | Conserver le résultat pour ce SHA. |
| Émulateur | 🟢 Validé | 12 tests instrumentés réussis sous Android 15 | Conserver le rapport de campagne. |
| Supabase isolé | 🟢 Validé | Contrôles de migration, isolation et rejet des doublons réussis sur runner temporaire | Réutiliser les preuves pour ce périmètre. |
| Journal métier | 🟢 Validé | Saisie depuis l’écran, relecture après chaque envoi, rejeu, correction après refus et refus de divergence | Reste à qualifier la saisie de bout en bout par rôle sous R01. |

## Priorités métier au terme de BULK 14

| Point | Statut | Domaine | Acquis | Reste à faire ou à démontrer |
| --- | --- | --- | --- | --- |
| BTP-01 | 🟡 Partiel | Organisation et droits · P001–P015 | Accès en recette limité au site | Qualifier les invitations, rôles, changements de chantier et révocations. |
| BTP-02 | 🔴 À prouver | Contrats et portefeuille · P007–P015 | Aucun résultat spécifique confirmé | Gérer lots, jalons, contrats, autorisations, assurances et archivage. |
| BTP-03 | 🟡 Partiel | Métrés et planning · P016–P028 | Quantités DQE dans le suivi terrain | Relier études de prix, devis, charge et calendrier au budget. |
| BTP-04 | 🟡 Partiel | Exécution · P029–P035 | Journal, avancement et calcul des heures | Ajouter photos, visa indépendant, arrêts et reprises. |
| BTP-05 | 🟡 Partiel | Achats · P036–P042 | Demande avec contrôle du budget | Tracer consultation, commande, réception fournisseur et retour. |
| BTP-06 | 🟡 Partiel | Stocks · P043–P049 | Débit, transit, crédit à réception, seuils et valorisation locale des quantités et écarts | Qualifier remise à un autre agent habilité, visa indépendant, affectation comptable et correction approuvée. |
| BTP-07 | 🟡 Partiel | Personnel · P050–P055 | Effectifs et heures agrégés dans le journal | Valider pointage individuel, affectations et variables RH. |
| BTP-08 | 🔴 À prouver | Engins et sous-traitance · P056–P067 | Aucun résultat spécifique confirmé | Gérer parc, maintenance, contrats, retenues et litiges. |
| BTP-09 | 🔴 À prouver | Qualité et HSE · P068–P080 | Aucun résultat spécifique confirmé | Versionner les plans et contrôler incidents, actions et levées des réserves. |
| BTP-10 | 🟡 Partiel | Coûts et situations · P081–P095 | Budget indicatif sur demande d’achat | Rapprocher coûts, avenants, situations, factures et marge. |
| BTP-11 | 🔴 À prouver | Livraison · P096–P101 | Aucun résultat spécifique confirmé | Qualifier procès-verbaux, garanties, décompte final et clôture. |
| BTP-12 | 🟡 Partiel | Pilotage · P102–P113 | Filtres métier et file de synchronisation | Prouver les rapports, alertes, exports, gouvernance et intégration My NAXA. |

## Réserves transversales

| Point | Statut | Contrôle | Acquis | Condition de clôture |
| --- | --- | --- | --- | --- |
| R01 | 🟡 Partiel | Parcours métier | Saisie sur écran et correction tactile avec deux comptes, annulation et reprise contrôlées | Tester les autres rôles et branches du registre puis relire les effets serveur. |
| R02 | 🟡 Partiel | Écrans et états | Navigation et fiches ciblées | Associer chaque S à son écran, ses états et ses captures. |
| R03 | 🟡 Partiel | Interface immersive | Navigation Android existante | Vérifier en-têtes, gestes, transitions et retour prédictif avec conservation du contexte. |
| R04 | 🟡 Partiel | Vidéos de référence | Références documentées | Comparer les gestes filmés aux vidéos du dépôt et du stockage, consigner et corriger les écarts. |
| R05 | 🟡 Partiel | FR et EN | Libellés français présents | Contrôler les deux langues, les erreurs, les formats et les textes longs. |
| R06 | 🟡 Partiel | Accessibilité | Socle Compose | Prouver TalkBack, focus, cibles tactiles, contraste clair/sombre, texte à 200 % et mouvement réduit. |
| R07 | 🟡 Partiel | Identités et rôles | Session isolée et restrictions ciblées | Tester la matrice des droits, les invitations, expirations et révocations. |
| R08 | 🟡 Partiel | Hors ligne | Conservation du refus et correction après une interruption HTTP 503 | Contrôler les conflits multiappareils, la restauration et l’arrêt du processus pendant la correction. |
| R09 | 🟡 Partiel | Notifications et mises à jour | Exigences documentées uniquement | Démontrer réception, refus de permission, ouverture ciblée et mise à jour sans perte. |
| R10 | 🔴 À prouver | My NAXA | Aucune validation de cette étape | Prouver les habilitations, la supervision et la traçabilité depuis le pilotage central. |
| R11 | 🔴 À prouver | Supabase permanent | Aucune validation de cette étape | Qualifier migrations, isolation et restauration sur la cible durable du monorepo. |
| R12 | 🟡 Partiel | Sécurité | Isolation et refus testés en environnement temporaire | Étendre les contrôles aux données sensibles, journaux et accès inter-organisations sur le candidat final. |
| R13 | 🔴 À prouver | Distribution signée | Aucune validation de cette étape | Produire la version signée, enregistrer son empreinte et vérifier installation et mise à niveau. |
| R14 | 🔴 À prouver | Validation commerciale | Aucune validation de cette étape | Faire valider les parcours prioritaires sur appareils physiques et consigner la décision de mise en service. |

## Détail des registres

[PARCOURS_NAXA_BTP_360.tsv](recensement/PARCOURS_NAXA_BTP_360.tsv) · [REGISTRE_INTERFACES_UI_UX_NAXA_BTP_360.tsv](recensement/REGISTRE_INTERFACES_UI_UX_NAXA_BTP_360.tsv)

| Périmètre | Total | 🟢 Intégralement validés | 🟡 Partiels | 🔴 À prouver |
| --- | --- | --- | --- | --- |
| Parcours | 113 | 0 | 18 | 95 |
| Interfaces et états | 124 | 0 | 22 | 102 |

Les fiches en jaune incluent les contrôles ciblés de BULK 14. Toutes les variantes, les rôles et les écrans de référence ne sont pas encore justifiés.

Ce classement documentaire est provisoire. Les scénarios techniques verts ne certifient aucun parcours complet à eux seuls. Pour passer au vert, associer à chaque ligne le SHA, le rôle, le résultat attendu et observé, le lien GitHub Actions et la preuve de relecture ou de rendu. Ne relancer que les contrôles manquants ou concernés par une modification.

<details>
<summary>Parcours métier · 113 points</summary>

Chaque parcours doit couvrir le cas nominal, les variantes et les refus du registre source, sans doublon ni faux succès.

| ID | Statut | Parcours | Acquis identifié | À vérifier ou compléter |
| --- | --- | --- | --- | --- |
| P001 | 🔴 À prouver | Créer entreprise | Non démontré | nom, pays, devise, fuseau, scope, journal |
| P002 | 🔴 À prouver | Invitation | Non démontré | rôle périmètre et acceptation expirante |
| P003 | 🟡 Partiel | Connexion | Connexion en recette | session et récupération, révocation |
| P004 | 🟡 Partiel | Sites | Contrôle d’un site autorisé | entité et adresse, pas de fuite multisite |
| P005 | 🟡 Partiel | Rôles | Droit d’écriture limité aux brouillons | délégations et séparation des tâches |
| P006 | 🟡 Partiel | Révocation | Refus après révocation en recette | date et audit, préserver historique |
| P007 | 🔴 À prouver | Portefeuille | Non démontré | synthèse autorisée et fraîcheur |
| P008 | 🔴 À prouver | Créer chantier | Non démontré | client, contrat, devise et dates, brouillon puis décision |
| P009 | 🔴 À prouver | Lots et zones | Non démontré | WBS code unique, métier, pas de cycle |
| P010 | 🔴 À prouver | Jalons | Non démontré | baseline contractuelle versionnée |
| P011 | 🔴 À prouver | Gouvernance | Non démontré | seuils et approbateurs, version |
| P012 | 🔴 À prouver | Autorisation et permis | Non démontré | pièce émise, date, autorité, vérification humaine, pas de permis NAXA |
| P013 | 🔴 À prouver | Marché public | Non démontré | dossier/échéances/contrat, aucun dépôt |
| P014 | 🔴 À prouver | Assurance | Non démontré | police, expiration et preuve, pas de garantie présumée |
| P015 | 🔴 À prouver | Archivage | Non démontré | réserves/dossiers clôturés, histoire conservée |
| P016 | 🔴 À prouver | Métré | Non démontré | quantités et unités exactes, plan et révision, validation compétente |
| P017 | 🔴 À prouver | DQE | Non démontré | quantités × prix unitaires, totaux décimaux et lignes versionnées |
| P018 | 🔴 À prouver | Sous-détail prix | Non démontré | ressources et coefficients déclarés, coût incertain signalé |
| P019 | 🔴 À prouver | Devis | Non démontré | hypothèses, remises et taxe datées, comparaison versions |
| P020 | 🔴 À prouver | Revue devis | Non démontré | seuil, décision et motif, auteur distinct si requis |
| P021 | 🔴 À prouver | Offre remise | Non démontré | PDF validé, partage volontaire |
| P022 | 🔴 À prouver | Contrat accepté | Non démontré | preuve importée et approbation humaine, pas d'accord implicite |
| P023 | 🔴 À prouver | Planning initial | Non démontré | dates, dépendances acycliques et baseline conservée |
| P024 | 🔴 À prouver | Plan de charge | Non démontré | calendrier des équipes/engins et conflits |
| P025 | 🔴 À prouver | Affectation | Non démontré | habilitation, lot, créneau, conflits et dérogation motivée |
| P026 | 🔴 À prouver | Planning révisé | Non démontré | cause, approbation et écart |
| P027 | 🔴 À prouver | Alerte retard | Non démontré | date et faits réels |
| P028 | 🔴 À prouver | Prévision achèvement | Non démontré | hypothèses et incertitude, pas certification |
| P029 | 🔴 À prouver | Briefing | Non démontré | activités, zones, responsables, consignes humaines |
| P030 | 🔴 À prouver | Prise service | Non démontré | mission et site, heure serveur et appareil, GPS optionnel ponctuel |
| P031 | 🔴 À prouver | Tâches | Non démontré | échéance, responsable, blocage et preuves |
| P032 | 🟡 Partiel | Journal quotidien | Journal daté, météo, zone, effectifs et historique | météo source ou déclarée, effectif et travaux |
| P033 | 🟡 Partiel | Avancement mesuré | Quantité DQE, taux et reste à réaliser | quantité et unité DQE, photo et état non validé |
| P034 | 🔴 À prouver | Validation avancement | Non démontré | métrés, preuve, refus ou correction |
| P035 | 🔴 À prouver | Arrêt/reprise | Non démontré | décision humaine, motif et statut, pas instruction dangereuse |
| P036 | 🟡 Partiel | Demande achat | Article, quantité, coût et dépassement budgétaire | article quantité site et budget brouillon |
| P037 | 🔴 À prouver | Consultation | Non démontré | pièces fournisseurs, conditions et date validité |
| P038 | 🔴 À prouver | Comparaison | Non démontré | unité taxe et délai comparables, motivation |
| P039 | 🔴 À prouver | BC | Non démontré | référence, seuil et décision, commande distincte |
| P040 | 🔴 À prouver | Réception | Non démontré | commandé/livré/accepté et contrôle, partiels |
| P041 | 🔴 À prouver | Écart livraison | Non démontré | manque, dommage, quarantaine et preuve |
| P042 | 🔴 À prouver | Retour fournisseur | Non démontré | motif, quantité, référence, mouvement inverse et avoir séparé |
| P043 | 🟡 Partiel | Stock multi-site | Solde et unité par chantier et article, crédit à réception, simulation exacte au coût unitaire saisi | Réservation, quarantaine et transfert entre sites habilités séparément |
| P044 | 🟡 Partiel | Entrée | Bons uniques au niveau du site et correction tactile d’une référence refusée entre deux agents | Qualifier les justificatifs, la vérification indépendante et les corrections chaînées |
| P045 | 🟡 Partiel | Sortie | Sortie par tâche avec contrôle du disponible | bon par tâche/zone, coût analytique |
| P046 | 🟡 Partiel | Transfert | Transit valorisé séparément, débit à l’envoi et crédit unique à réception | Affectation à un réceptionnaire distinct, visa et transfert entre sites d’autorisation différents |
| P047 | 🟡 Partiel | Inventaire | Comptage sans modification du stock et conservation de l’écart à la date du comptage après un mouvement ultérieur | Contre-comptage indépendant, motif et autorisation de correction |
| P048 | 🟡 Partiel | Écart | Écart calculé en unités et valorisé localement en XAF à partir du prix entré | Approuver la correction et tracer la contrepassation |
| P049 | 🟡 Partiel | Réapprovisionnement | Seuil et proposition calculée | seuil et proposition, décision humaine |
| P050 | 🔴 À prouver | Affectation équipe | Non démontré | rôle site lot dates et capacité |
| P051 | 🔴 À prouver | Pointage | Non démontré | heures et pauses, GPS non obligatoire |
| P052 | 🔴 À prouver | Feuille heures | Non démontré | réel corrigé validé, nuit et minuit |
| P053 | 🔴 À prouver | Anomalies | Non démontré | raison et correction, pas sanction auto |
| P054 | 🔴 À prouver | Habilitations | Non démontré | document date, contrôle par compétent |
| P055 | 🔴 À prouver | Variables RH | Non démontré | export heures approuvées, pas de paie ou paiement |
| P056 | 🔴 À prouver | Parc | Non démontré | identité site propriété/location et état |
| P057 | 🔴 À prouver | Réservation | Non démontré | dates et capacité, conflit |
| P058 | 🔴 À prouver | Remise retour | Non démontré | état déclaré et preuve, litige |
| P059 | 🔴 À prouver | Compteur | Non démontré | index monotone ou anomalie, carburant déclaré |
| P060 | 🔴 À prouver | Entretien | Non démontré | rappel et intervention par compétent, aucune instruction technique |
| P061 | 🔴 À prouver | Panne | Non démontré | immobilisation, reprise autorisée humaine |
| P062 | 🔴 À prouver | Dossier | Non démontré | société pièces et accès au lot |
| P063 | 🔴 À prouver | Consultation | Non démontré | offres comparables et choix documenté |
| P064 | 🔴 À prouver | Contrat | Non démontré | périmètre échéances retenue et version |
| P065 | 🔴 À prouver | Situation | Non démontré | travaux déclarés puis validés, facture séparée |
| P066 | 🔴 À prouver | Retenue garantie | Non démontré | échéance contractuelle et décision de libération, non paiement |
| P067 | 🔴 À prouver | Litige et compte final | Non démontré | pièces et résolution, blocage clôture |
| P068 | 🔴 À prouver | Plans versionnés | Non démontré | PDF autorisé, révision, annotation non destructrice, cache |
| P069 | 🔴 À prouver | Question technique RFI | Non démontré | référence plan, délai, réponse et journal |
| P070 | 🔴 À prouver | Visa documentaire | Non démontré | rôle habilité, aucune certification étude |
| P071 | 🔴 À prouver | Contrôle qualité | Non démontré | checklist et constat, signature compétente |
| P072 | 🔴 À prouver | Non-conformité | Non démontré | emplacement, preuve et responsabilité |
| P073 | 🔴 À prouver | Action corrective | Non démontré | affectation, suivi et recontrôle |
| P074 | 🔴 À prouver | Réserve et levée | Non démontré | vérification indépendante et preuve |
| P075 | 🔴 À prouver | Accueil sécurité | Non démontré | briefing et présence, pas habilitation auto |
| P076 | 🔴 À prouver | Équipement déclaré | Non démontré | anomalie, preuve, contrôle compétent |
| P077 | 🔴 À prouver | Observation danger | Non démontré | signaler, suivre protocole site en urgence |
| P078 | 🔴 À prouver | Incident | Non démontré | heure lieu faits minimisés et escalade humaine |
| P079 | 🔴 À prouver | Mesures et suivi | Non démontré | responsable et statut, aucune assurance technique |
| P080 | 🔴 À prouver | Revue HSE | Non démontré | indicateurs agrégés, accès sensible restreint |
| P081 | 🔴 À prouver | Budget initial | Non démontré | lot et poste, baseline |
| P082 | 🔴 À prouver | Engagement | Non démontré | BC/contrat approuvé, reste engagé distinct |
| P083 | 🔴 À prouver | Dépense | Non démontré | justificatif et dédup, ventilation, aucun paiement |
| P084 | 🔴 À prouver | Situation client | Non démontré | cumul validé moins déjà attesté, retenir règles contractuelles |
| P085 | 🔴 À prouver | Facture et avoir | Non démontré | référence, taxe qualifiée, version |
| P086 | 🔴 À prouver | Encaissement déclaré | Non démontré | preuve et source, non confirmé |
| P087 | 🔴 À prouver | Rapprochement | Non démontré | import canonique Finance ou fichier validé, écarts |
| P088 | 🔴 À prouver | Marge et prévision | Non démontré | estimé, réalisé et encaissé distincts |
| P089 | 🔴 À prouver | Variation | Non démontré | origine, plan, lot et motif |
| P090 | 🔴 À prouver | Impact | Non démontré | chiffrage et délais versionnés |
| P091 | 🔴 À prouver | Avenant | Non démontré | preuve accord selon contrat, baseline intacte |
| P092 | 🔴 À prouver | Réclamation | Non démontré | pièces et résolution motivée |
| P093 | 🔴 À prouver | Compte rendu | Non démontré | décisions et actions versionnées |
| P094 | 🔴 À prouver | Coffre | Non démontré | droits, checksum, versions, expiration |
| P095 | 🔴 À prouver | Partager client | Non démontré | publication volontaire, coûts internes masqués |
| P096 | 🔴 À prouver | Pré-réception | Non démontré | checklist et réserves par lot |
| P097 | 🔴 À prouver | PV réception | Non démontré | décision et document signé importé, pas certification NAXA |
| P098 | 🔴 À prouver | Dossier ouvrage | Non démontré | index plans récolement et pièces |
| P099 | 🔴 À prouver | Garantie | Non démontré | échéance selon contrat, signalement |
| P100 | 🔴 À prouver | Compte final | Non démontré | situations avenants retenues et rapprochements |
| P101 | 🔴 À prouver | Clôture | Non démontré | export historique et conservation, réouverture tracée |
| P102 | 🔴 À prouver | Cockpit | Non démontré | délai coût stock avancement et fraîcheur, absence distincte de zéro |
| P103 | 🔴 À prouver | Alertes approbations | Non démontré | écart et tâche par rôle, validation humaine |
| P104 | 🔴 À prouver | Rapports | Non démontré | export scope, date et provenance |
| P105 | 🔴 À prouver | Notifications | Non démontré | événements réels, liens exacts et dédup |
| P106 | 🟡 Partiel | Préférences et support | Mode clair et sombre | FR EN thèmes, accessibilité et tickets |
| P107 | 🔴 À prouver | Mise à jour | Non démontré | version poids exact et ajouts, téléchargement et installation volontaire |
| P108 | 🟡 Partiel | Paquet hors ligne | Brouillons chiffrés uniquement | chantier appareil et timestamp, chiffrement et droits |
| P109 | 🟡 Partiel | File synchronisation | File et accusés validés sur machine isolée | brouillon envoyé accusé et relecture, pas succès cache |
| P110 | 🟡 Partiel | Conflit | Correction tactile après prise du bon par un autre agent, annulation, refus HTTP 503 puis nouvelle confirmation et relecture | Révision supervisée des conflits anciens ou portant sur plusieurs opérations |
| P111 | 🔴 À prouver | Connecteurs | Non démontré | mapping version et source canonique, pas secret |
| P112 | 🔴 À prouver | Journal audit | Non démontré | identité site avant après source et correlation |
| P113 | 🔴 À prouver | Rétention et export | Non démontré | politique et droits, révocation et suppression contrôlée |

</details>

<details>
<summary>Interfaces et états · 124 points</summary>

Le jaune indique une fonction ou un composant apparenté, sans confirmation visuelle de l’écran complet. Pour chaque ligne, vérifier les droits, les états vide, chargement, erreur et hors ligne, puis joindre les captures FR/EN et la vidéo des gestes applicables.

| ID | Statut | Interface | Parcours liés | Acquis et prochaine action |
| --- | --- | --- | --- | --- |
| S001 | 🟡 Partiel | Accueil cockpit | P102,P103,P104,P105,P106,P107 | Fonction apparentée · qualifier le rendu |
| S002 | 🟡 Partiel | Chantiers | P007,P008,P009,P010,P011,P012,P013,P014,P015,P016,P017,P018,P019,P020,P021,P022,P023,P024,P025,P026,P027,P028,P062,P063,P064,P065,P066,P067,P089,P090,P091,P092,P093,P094,P095,P096,P097,P098,P099,P100,P101 | Fonction apparentée · qualifier le rendu |
| S003 | 🟡 Partiel | Terrain | P029,P030,P031,P032,P033,P034,P035,P068,P069,P070,P071,P072,P073,P074,P075,P076,P077,P078,P079,P080 | Fonction apparentée · qualifier le rendu |
| S004 | 🟡 Partiel | Ressources | P036,P037,P038,P039,P040,P041,P042,P043,P044,P045,P046,P047,P048,P049,P050,P051,P052,P053,P054,P055,P056,P057,P058,P059,P060,P061 | Fonction apparentée · qualifier le rendu |
| S005 | 🟡 Partiel | Espace | P001,P002,P003,P004,P005,P006,P081,P082,P083,P084,P085,P086,P087,P088,P108,P109,P110,P111,P112,P113 | Fonction apparentée · qualifier le rendu |
| S006 | 🟡 Partiel | Revue métier | P001,P002,P003,P004,P005,P006,P008,P009,P010,P011,P012,P013,P014,P015,P016,P017,P018,P019,P020,P021,P022,P023,P024,P025,P026,P029,P030,P031,P032,P033,P034,P035,P036,P037,P038,P039,P040,P041,P042,P044,P045,P046,P047,P048,P049,P050,P051,P052,P053,P054,P055,P057,P058,P059,P060,P061,P062,P063,P064,P065,P066,P067,P068,P069,P070,P071,P072,P073,P074,P075,P076,P077,P078,P079,P081,P082,P083,P084,P085,P086,P087,P089,P090,P091,P092,P093,P094,P095,P096,P097,P098,P099,P100,P101,P103,P106,P107,P108,P109,P110,P111,P113 | Fonction apparentée · qualifier le rendu |
| S007 | 🔴 À prouver | Preuve | P012,P014,P021,P022,P031,P033,P034,P037,P039,P041,P042,P044,P054,P058,P062,P063,P067,P068,P069,P071,P072,P074,P076,P083,P085,P086,P091,P092,P097,P098 | Rendu non prouvé · localiser ou réaliser puis tester |
| S008 | 🟡 Partiel | Résultat relu | P001,P002,P003,P004,P005,P006,P008,P009,P010,P011,P012,P013,P014,P015,P016,P017,P018,P019,P020,P021,P022,P023,P024,P025,P026,P029,P030,P031,P032,P033,P034,P035,P036,P037,P038,P039,P040,P041,P042,P044,P045,P046,P047,P048,P049,P050,P051,P052,P053,P054,P055,P057,P058,P059,P060,P061,P062,P063,P064,P065,P066,P067,P068,P069,P070,P071,P072,P073,P074,P075,P076,P077,P078,P079,P081,P082,P083,P084,P085,P086,P087,P089,P090,P091,P092,P093,P094,P095,P096,P097,P098,P099,P100,P101,P103,P106,P107,P108,P109,P110,P111,P113 | Fonction apparentée · qualifier le rendu |
| S009 | 🟡 Partiel | Recherche / filtres | P007,P027,P028,P043,P056,P080,P088,P102,P104,P105,P112 | Fonction apparentée · qualifier le rendu |
| S010 | 🔴 À prouver | Accès refusé | P001,P002,P003,P004,P005,P006,P007,P008,P009,P010,P011,P012,P013,P014,P015,P016,P017,P018,P019,P020,P021,P022,P023,P024,P025,P026,P027,P028,P029,P030,P031,P032,P033,P034,P035,P036,P037,P038,P039,P040,P041,P042,P043,P044,P045,P046,P047,P048,P049,P050,P051,P052,P053,P054,P055,P056,P057,P058,P059,P060,P061,P062,P063,P064,P065,P066,P067,P068,P069,P070,P071,P072,P073,P074,P075,P076,P077,P078,P079,P080,P081,P082,P083,P084,P085,P086,P087,P088,P089,P090,P091,P092,P093,P094,P095,P096,P097,P098,P099,P100,P101,P102,P103,P104,P105,P106,P107,P108,P109,P110,P111,P112,P113 | Rendu non prouvé · localiser ou réaliser puis tester |
| S011 | 🟡 Partiel | Réseau et file | P001,P002,P003,P004,P005,P006,P007,P008,P009,P010,P011,P012,P013,P014,P015,P016,P017,P018,P019,P020,P021,P022,P023,P024,P025,P026,P027,P028,P029,P030,P031,P032,P033,P034,P035,P036,P037,P038,P039,P040,P041,P042,P043,P044,P045,P046,P047,P048,P049,P050,P051,P052,P053,P054,P055,P056,P057,P058,P059,P060,P061,P062,P063,P064,P065,P066,P067,P068,P069,P070,P071,P072,P073,P074,P075,P076,P077,P078,P079,P080,P081,P082,P083,P084,P085,P086,P087,P088,P089,P090,P091,P092,P093,P094,P095,P096,P097,P098,P099,P100,P101,P102,P103,P104,P105,P106,P107,P108,P109,P110,P111,P112,P113 | Fonction apparentée · qualifier le rendu |
| S012 | 🔴 À prouver | Créer entreprise | P001 | Rendu non prouvé · localiser ou réaliser puis tester |
| S013 | 🔴 À prouver | Invitation | P002 | Rendu non prouvé · localiser ou réaliser puis tester |
| S014 | 🟡 Partiel | Connexion | P003 | Fonction apparentée · qualifier le rendu |
| S015 | 🔴 À prouver | Sites | P004 | Rendu non prouvé · localiser ou réaliser puis tester |
| S016 | 🔴 À prouver | Rôles | P005 | Rendu non prouvé · localiser ou réaliser puis tester |
| S017 | 🔴 À prouver | Révocation | P006 | Rendu non prouvé · localiser ou réaliser puis tester |
| S018 | 🔴 À prouver | Portefeuille | P007 | Rendu non prouvé · localiser ou réaliser puis tester |
| S019 | 🔴 À prouver | Créer chantier | P008 | Rendu non prouvé · localiser ou réaliser puis tester |
| S020 | 🔴 À prouver | Lots et zones | P009 | Rendu non prouvé · localiser ou réaliser puis tester |
| S021 | 🔴 À prouver | Jalons | P010 | Rendu non prouvé · localiser ou réaliser puis tester |
| S022 | 🔴 À prouver | Gouvernance | P011 | Rendu non prouvé · localiser ou réaliser puis tester |
| S023 | 🔴 À prouver | Autorisation et permis | P012 | Rendu non prouvé · localiser ou réaliser puis tester |
| S024 | 🔴 À prouver | Marché public | P013 | Rendu non prouvé · localiser ou réaliser puis tester |
| S025 | 🔴 À prouver | Assurance | P014 | Rendu non prouvé · localiser ou réaliser puis tester |
| S026 | 🔴 À prouver | Archivage | P015 | Rendu non prouvé · localiser ou réaliser puis tester |
| S027 | 🔴 À prouver | Métré | P016 | Rendu non prouvé · localiser ou réaliser puis tester |
| S028 | 🔴 À prouver | DQE | P017 | Rendu non prouvé · localiser ou réaliser puis tester |
| S029 | 🔴 À prouver | Sous-détail prix | P018 | Rendu non prouvé · localiser ou réaliser puis tester |
| S030 | 🔴 À prouver | Devis | P019 | Rendu non prouvé · localiser ou réaliser puis tester |
| S031 | 🔴 À prouver | Revue devis | P020 | Rendu non prouvé · localiser ou réaliser puis tester |
| S032 | 🔴 À prouver | Offre remise | P021 | Rendu non prouvé · localiser ou réaliser puis tester |
| S033 | 🔴 À prouver | Contrat accepté | P022 | Rendu non prouvé · localiser ou réaliser puis tester |
| S034 | 🔴 À prouver | Planning initial | P023 | Rendu non prouvé · localiser ou réaliser puis tester |
| S035 | 🔴 À prouver | Plan de charge | P024 | Rendu non prouvé · localiser ou réaliser puis tester |
| S036 | 🔴 À prouver | Affectation | P025 | Rendu non prouvé · localiser ou réaliser puis tester |
| S037 | 🔴 À prouver | Planning révisé | P026 | Rendu non prouvé · localiser ou réaliser puis tester |
| S038 | 🔴 À prouver | Alerte retard | P027 | Rendu non prouvé · localiser ou réaliser puis tester |
| S039 | 🔴 À prouver | Prévision achèvement | P028 | Rendu non prouvé · localiser ou réaliser puis tester |
| S040 | 🔴 À prouver | Briefing | P029 | Rendu non prouvé · localiser ou réaliser puis tester |
| S041 | 🔴 À prouver | Prise service | P030 | Rendu non prouvé · localiser ou réaliser puis tester |
| S042 | 🔴 À prouver | Tâches | P031 | Rendu non prouvé · localiser ou réaliser puis tester |
| S043 | 🟡 Partiel | Journal quotidien | P032 | Fonction apparentée · qualifier le rendu |
| S044 | 🟡 Partiel | Avancement mesuré | P033 | Fonction apparentée · qualifier le rendu |
| S045 | 🔴 À prouver | Validation avancement | P034 | Rendu non prouvé · localiser ou réaliser puis tester |
| S046 | 🔴 À prouver | Arrêt/reprise | P035 | Rendu non prouvé · localiser ou réaliser puis tester |
| S047 | 🟡 Partiel | Demande achat | P036 | Fonction apparentée · qualifier le rendu |
| S048 | 🔴 À prouver | Consultation | P037 | Rendu non prouvé · localiser ou réaliser puis tester |
| S049 | 🔴 À prouver | Comparaison | P038 | Rendu non prouvé · localiser ou réaliser puis tester |
| S050 | 🔴 À prouver | BC | P039 | Rendu non prouvé · localiser ou réaliser puis tester |
| S051 | 🔴 À prouver | Réception | P040 | Rendu non prouvé · localiser ou réaliser puis tester |
| S052 | 🔴 À prouver | Écart livraison | P041 | Rendu non prouvé · localiser ou réaliser puis tester |
| S053 | 🔴 À prouver | Retour fournisseur | P042 | Rendu non prouvé · localiser ou réaliser puis tester |
| S054 | 🟡 Partiel | Stock multi-site | P043 | Simulation de valorisation affichée par dossier. Reste le rapprochement entre sites habilités. |
| S055 | 🟡 Partiel | Entrée | P044 | Saisie d’une entrée de 100 kg sur émulateur avec relecture serveur. Reste la preuve fournisseur. |
| S056 | 🟡 Partiel | Sortie | P045 | Fonction apparentée · qualifier le rendu |
| S057 | 🟡 Partiel | Transfert | P046 | Saisie d’un transfert et contrôle du transit et du solde sur écran. Reste le visa à destination. |
| S058 | 🟡 Partiel | Inventaire | P047 | Lecture de l’inventaire et de sa valorisation sur émulateur. Reste le contre-comptage. |
| S059 | 🟡 Partiel | Écart | P048 | Écart négatif valorisé à l’écran. Reste la décision de régularisation. |
| S060 | 🟡 Partiel | Réapprovisionnement | P049 | Fonction apparentée · qualifier le rendu |
| S061 | 🔴 À prouver | Affectation équipe | P050 | Rendu non prouvé · localiser ou réaliser puis tester |
| S062 | 🔴 À prouver | Pointage | P051 | Rendu non prouvé · localiser ou réaliser puis tester |
| S063 | 🔴 À prouver | Feuille heures | P052 | Rendu non prouvé · localiser ou réaliser puis tester |
| S064 | 🔴 À prouver | Anomalies | P053 | Rendu non prouvé · localiser ou réaliser puis tester |
| S065 | 🔴 À prouver | Habilitations | P054 | Rendu non prouvé · localiser ou réaliser puis tester |
| S066 | 🔴 À prouver | Variables RH | P055 | Rendu non prouvé · localiser ou réaliser puis tester |
| S067 | 🔴 À prouver | Parc | P056 | Rendu non prouvé · localiser ou réaliser puis tester |
| S068 | 🔴 À prouver | Réservation | P057 | Rendu non prouvé · localiser ou réaliser puis tester |
| S069 | 🔴 À prouver | Remise retour | P058 | Rendu non prouvé · localiser ou réaliser puis tester |
| S070 | 🔴 À prouver | Compteur | P059 | Rendu non prouvé · localiser ou réaliser puis tester |
| S071 | 🔴 À prouver | Entretien | P060 | Rendu non prouvé · localiser ou réaliser puis tester |
| S072 | 🔴 À prouver | Panne | P061 | Rendu non prouvé · localiser ou réaliser puis tester |
| S073 | 🔴 À prouver | Dossier | P062 | Rendu non prouvé · localiser ou réaliser puis tester |
| S074 | 🔴 À prouver | Consultation | P063 | Rendu non prouvé · localiser ou réaliser puis tester |
| S075 | 🔴 À prouver | Contrat | P064 | Rendu non prouvé · localiser ou réaliser puis tester |
| S076 | 🔴 À prouver | Situation | P065 | Rendu non prouvé · localiser ou réaliser puis tester |
| S077 | 🔴 À prouver | Retenue garantie | P066 | Rendu non prouvé · localiser ou réaliser puis tester |
| S078 | 🔴 À prouver | Litige et compte final | P067 | Rendu non prouvé · localiser ou réaliser puis tester |
| S079 | 🔴 À prouver | Plans versionnés | P068 | Rendu non prouvé · localiser ou réaliser puis tester |
| S080 | 🔴 À prouver | Question technique RFI | P069 | Rendu non prouvé · localiser ou réaliser puis tester |
| S081 | 🔴 À prouver | Visa documentaire | P070 | Rendu non prouvé · localiser ou réaliser puis tester |
| S082 | 🔴 À prouver | Contrôle qualité | P071 | Rendu non prouvé · localiser ou réaliser puis tester |
| S083 | 🔴 À prouver | Non-conformité | P072 | Rendu non prouvé · localiser ou réaliser puis tester |
| S084 | 🔴 À prouver | Action corrective | P073 | Rendu non prouvé · localiser ou réaliser puis tester |
| S085 | 🔴 À prouver | Réserve et levée | P074 | Rendu non prouvé · localiser ou réaliser puis tester |
| S086 | 🔴 À prouver | Accueil sécurité | P075 | Rendu non prouvé · localiser ou réaliser puis tester |
| S087 | 🔴 À prouver | Équipement déclaré | P076 | Rendu non prouvé · localiser ou réaliser puis tester |
| S088 | 🔴 À prouver | Observation danger | P077 | Rendu non prouvé · localiser ou réaliser puis tester |
| S089 | 🔴 À prouver | Incident | P078 | Rendu non prouvé · localiser ou réaliser puis tester |
| S090 | 🔴 À prouver | Mesures et suivi | P079 | Rendu non prouvé · localiser ou réaliser puis tester |
| S091 | 🔴 À prouver | Revue HSE | P080 | Rendu non prouvé · localiser ou réaliser puis tester |
| S092 | 🔴 À prouver | Budget initial | P081 | Rendu non prouvé · localiser ou réaliser puis tester |
| S093 | 🔴 À prouver | Engagement | P082 | Rendu non prouvé · localiser ou réaliser puis tester |
| S094 | 🔴 À prouver | Dépense | P083 | Rendu non prouvé · localiser ou réaliser puis tester |
| S095 | 🔴 À prouver | Situation client | P084 | Rendu non prouvé · localiser ou réaliser puis tester |
| S096 | 🔴 À prouver | Facture et avoir | P085 | Rendu non prouvé · localiser ou réaliser puis tester |
| S097 | 🔴 À prouver | Encaissement déclaré | P086 | Rendu non prouvé · localiser ou réaliser puis tester |
| S098 | 🔴 À prouver | Rapprochement | P087 | Rendu non prouvé · localiser ou réaliser puis tester |
| S099 | 🔴 À prouver | Marge et prévision | P088 | Rendu non prouvé · localiser ou réaliser puis tester |
| S100 | 🔴 À prouver | Variation | P089 | Rendu non prouvé · localiser ou réaliser puis tester |
| S101 | 🔴 À prouver | Impact | P090 | Rendu non prouvé · localiser ou réaliser puis tester |
| S102 | 🔴 À prouver | Avenant | P091 | Rendu non prouvé · localiser ou réaliser puis tester |
| S103 | 🔴 À prouver | Réclamation | P092 | Rendu non prouvé · localiser ou réaliser puis tester |
| S104 | 🔴 À prouver | Compte rendu | P093 | Rendu non prouvé · localiser ou réaliser puis tester |
| S105 | 🔴 À prouver | Coffre | P094 | Rendu non prouvé · localiser ou réaliser puis tester |
| S106 | 🔴 À prouver | Partager client | P095 | Rendu non prouvé · localiser ou réaliser puis tester |
| S107 | 🔴 À prouver | Pré-réception | P096 | Rendu non prouvé · localiser ou réaliser puis tester |
| S108 | 🔴 À prouver | PV réception | P097 | Rendu non prouvé · localiser ou réaliser puis tester |
| S109 | 🔴 À prouver | Dossier ouvrage | P098 | Rendu non prouvé · localiser ou réaliser puis tester |
| S110 | 🔴 À prouver | Garantie | P099 | Rendu non prouvé · localiser ou réaliser puis tester |
| S111 | 🔴 À prouver | Compte final | P100 | Rendu non prouvé · localiser ou réaliser puis tester |
| S112 | 🔴 À prouver | Clôture | P101 | Rendu non prouvé · localiser ou réaliser puis tester |
| S113 | 🔴 À prouver | Cockpit | P102 | Rendu non prouvé · localiser ou réaliser puis tester |
| S114 | 🔴 À prouver | Alertes approbations | P103 | Rendu non prouvé · localiser ou réaliser puis tester |
| S115 | 🔴 À prouver | Rapports | P104 | Rendu non prouvé · localiser ou réaliser puis tester |
| S116 | 🔴 À prouver | Notifications | P105 | Rendu non prouvé · localiser ou réaliser puis tester |
| S117 | 🔴 À prouver | Préférences et support | P106 | Rendu non prouvé · localiser ou réaliser puis tester |
| S118 | 🔴 À prouver | Mise à jour | P107 | Rendu non prouvé · localiser ou réaliser puis tester |
| S119 | 🔴 À prouver | Paquet hors ligne | P108 | Rendu non prouvé · localiser ou réaliser puis tester |
| S120 | 🟡 Partiel | File synchronisation | P109 | Fonction apparentée · qualifier le rendu |
| S121 | 🟡 Partiel | Conflit | P110 | Annulation, interruption et reprise du formulaire contrôlées sous Android 15. Reste la revue des refus antérieurs. |
| S122 | 🔴 À prouver | Connecteurs | P111 | Rendu non prouvé · localiser ou réaliser puis tester |
| S123 | 🔴 À prouver | Journal audit | P112 | Rendu non prouvé · localiser ou réaliser puis tester |
| S124 | 🔴 À prouver | Rétention et export | P113 | Rendu non prouvé · localiser ou réaliser puis tester |

</details>

## Historique conservé

### Stabilisation des écrans de saisie

La [première campagne 0.13](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51744758403) a relevé un conflit lors du calcul de la mise en page Compose. Le candidat retenu reprend le défilement sur le fil principal Android après les lectures de stockage. Le test attend l’enregistrement local et interagit avec chaque champ à sa position dans la liste. Une campagne réussie documente ce scénario sur un émulateur. Il reste à observer sa stabilité sur plusieurs appareils et lors des interruptions réseau.

La [vérification intermédiaire](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51745724578) a montré qu’atteindre le récapitulatif ne rendait pas toujours visible le bouton sous le clavier. Le test fait désormais défiler le formulaire jusqu’au bouton et vérifie sa visibilité avant de l’utiliser.

## Historique BULK 12 · Saisie connectée

[Candidat Android 0.12](https://github.com/kenzimayaka-glitch/NAXA/commit/287eb892384cfa09b78241d61257679ce224dd70) · [Campagne](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51743956506). Les trois contrôles ont réussi avec onze tests instrumentés. La version suivante ajoute l’essai de correction entre deux comptes.

## Historique BULK 11 · qualification sur GitHub Actions

Le [candidat Android 0.11 6462c013](https://github.com/kenzimayaka-glitch/NAXA/commit/6462c013493d3a097687973086da4b0f4e22ece8) a été relancé sans changement de code. Les trois tâches ont réussi après le blocage initial avant démarrage. Le commit de continuité qui suit ne change pas le candidat.

[Campagne GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51725603151) · [Archive de débogage](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51725603151/artifacts/17824714635) · [Rapport Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51725603151/artifacts/17825632306). Les artefacts peuvent expirer.

### Ce que les preuves couvrent

- Compilation et tests unitaires Android. Les trois filtres intégrés sont « Seuil atteint », « En transit », « Écart à vérifier ».
- Dix tests instrumentés sous Android 15, dont la session isolée, la reprise, la navigation vers une fiche et le journal métier. Le scénario de synchronisation construit 6 opérations par code, les transmet, les relit, les rejoue puis vérifie le refus d’une modification divergente.
- Supabase temporaire sur les machines GitHub. Les tests ciblent notamment l’ordre, l’isolation entre utilisateurs, les doublons et la révocation. La migration 004_book.sql est qualifiée uniquement dans cet environnement.
- L’APK téléchargeable reste une démonstration locale. L’interface connectée utilise une configuration éphémère dans la tâche de recette. Aucun déploiement permanent.



Le tableau ci-dessus prévaut sur les anciens statuts et les consignes de relance antérieures.

<details>
<summary>Réserves et notes des passes précédentes</summary>

### Reste à faire pour la validation intégrale

Le registre recense 113 parcours et 124 surfaces. Ce sont des objectifs de couverture. Les groupes ci-dessous incluent des fonctions partielles et des validations encore à produire. Les résultats automatisés ne prouvent pas chaque variante par rôle ou chaque écran.

| Parcours | Domaine | Réserve à fermer |
|---|---|---|
| P001–P015 | Organisation et chantiers | Attribuer les droits par entreprise et chantier, tester la révocation et les vues client, puis qualifier contrats, lots, jalons, permis et archivage. |
| P016–P035 | Études et terrain | Relier métrés, DQE, devis et planning au budget. Exiger unité, photo et décision humaine pour valider l’avancement. Suivre arrêts et reprises. |
| P036–P049 | Achats et stocks | Boucler consultation, commande, réception et retours. Créditer le site destinataire une seule fois, rapprocher le transit, justifier les écarts et valoriser les consommations. |
| P050–P067 | Ressources | Qualifier pointage, feuilles d’heures, anomalies, affectation et entretien des engins, contrats et situations des sous-traitants. |
| P068–P080 | Qualité et sécurité | Gérer les versions des plans, non-conformités, incidents et levée des réserves avec preuves et habilitations. |
| P081–P107 | Coûts et livraison | Rapprocher coûts réels et prévisionnels, situations, avenants, retenues, procès-verbaux, réception, clôture et tableaux de bord. |
| P108–P113 | Résilience | Tester les dossiers terrain hors ligne, la résolution de conflits intersites, les pièces jointes et les droits retirés avant reprise. |

### Critères transversaux de sortie

1. Relier chaque parcours et surface à une preuve sur le même candidat. Contrôler rôle autorisé et refusé, site, saisie, relecture, absence de doublon, erreur, conflit et retour.
2. Vérifier les filtres par interactions réelles, puis comparer les captures et mouvements aux références du dépôt et du stockage. Couvrir langues, mode sombre, texte agrandi, TalkBack, rotation, retour prédictif et mouvement réduit.
3. Tester plusieurs appareils et comptes concurrents, coupure réseau, arrêt complet et redémarrage, révocation pendant un envoi et restauration. La file des brouillons et le journal métier ont des mécanismes différents. Vérifier la reprise du journal hors de son écran.
4. Préparer les migrations et la restauration permanentes, les contrôles métier et le suivi d’exploitation. Qualifier la signature, l’installation et la mise à jour sur téléphone physique avant diffusion. Conserver les recettes sur GitHub Actions et Supabase isolé jusqu’à instruction contraire.

Les bilans précédents restent ci-dessous pour la traçabilité. Leurs réserves de transmission du journal sont partiellement levées par la campagne ci-dessus.

## Historique BULK 10 · Stock chantier

[Branche work/naxa-btp](https://github.com/kenzimayaka-glitch/NAXA/tree/work/naxa-btp) · [candidat 0.10 52a71f10](https://github.com/kenzimayaka-glitch/NAXA/commit/52a71f1023b173715d8a2c3f92ff16f6abfcbbb7) · [continuité précédente](https://github.com/kenzimayaka-glitch/NAXA/commit/c71e387c124473c8228705bf37268526772f0e3b). Le commit documentaire suivant conserve le code testé.

### Fonctions ajoutées

Depuis l’accueil ou le tiroir, ouvrir « Stock chantier ». Créer un dossier par « Entrée », vérifier les valeurs calculées puis enregistrer localement. Rechercher le dossier, ouvrir sa fiche et toucher une ligne pour lire ses valeurs. Un dossier par site et par article. Le comptage signale un écart sans modifier le stock.

| Opération | Données |
|---|---|
| Entrée | Site, Article, Unité, Quantité, Bon de réception, Seuil de réapprovisionnement |
| Sortie | Quantité, Bon de sortie, Tâche ou zone |
| Transfert | Quantité, Site destinataire, Bon de transfert |
| Comptage | Quantité comptée, Référence inventaire |
| Arrivée | Bon de transfert, Preuve de réception |
| Réception | Quantité, Bon de réception |

Les références P044–P049 indiquent la partie du registre abordée. Ces opérations ne constituent pas des parcours intégralement qualifiés. Les données de ce module utilisent un fichier chiffré séparé pour la démonstration et pour chaque espace connecté. La déconnexion avec effacement supprime aussi ce journal local.

### Preuves et réserves

[GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51700703109) · [APK de démonstration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51700703109/artifacts/17815695164) · [Rapport Android 15](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51700703109/artifacts/17815741466). Les trois tâches ont réussi. Cinq tests unitaires supplémentaires couvrent l’enchaînement, un cas invalide, une référence absente, le rejeu et le résumé. Le neuvième test instrumenté ouvre le module depuis l’accueil, consulte une fiche préremplie et compare le résumé au journal relu. La saisie de chaque formulaire et les animations ne sont pas intégralement testées.

Le transfert réduit le disponible du site de départ. La réception enregistre la preuve locale sans créditer automatiquement le stock du site destinataire. Le comptage montre l’écart sans passer de correction. Restent les validations des écarts, la valorisation analytique et les mouvements intersites atomiques.

Le journal ajouté en BULK 10 ne passe pas par la file serveur des brouillons antérieurs. Ajouter les habilitations, les contrôles de version et les accusés serveur propres au module avant usage partagé. Garder les instances de recette isolées sur GitHub Actions. Vérifier le geste de retour, les listes, l’historique dépliable et les mouvements sur appareil, avec les références vidéo du dépôt et du stockage citées plus bas. Conserver les réserves non fermées des lots précédents, notamment la couverture du registre, les langues, les essais physiques et la production.

## Historique BULK 9

Branche [work/naxa-btp](https://github.com/kenzimayaka-glitch/NAXA/tree/work/naxa-btp) · [candidat Android 0.9 b1fb6a02](https://github.com/kenzimayaka-glitch/NAXA/commit/b1fb6a024240dea41accb5186c1b913647df1f38) · [base documentaire ebf73927](https://github.com/kenzimayaka-glitch/NAXA/commit/ebf73927ee5769662954500321a716b2ebfe8724). La mise à jour documentaire suit le code testé. Vérifier ces deux références à la reprise.

[Campagne GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697966607) · [APK local de démonstration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697966607/artifacts/17813846804) · [Rapport des huit tests instrumentés Android 15](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697966607/artifacts/17814390883). Les trois tâches ont réussi sur le candidat. Le fichier de configuration de la connexion est généré uniquement sur la machine de recette Android, séparément du paquet distribué.

### Session et données

La migration database/003_session.sql vérifie le droit d’écriture du compte sur le site de recette avant l’ouverture de l’espace. La recette serveur vérifie également le refus après révocation. La session est en mémoire côté interface. La file de travail conserve les données nécessaires chiffrées par compte et site. Les anciens brouillons du mode local ne sont pas attribués au compte.

Le test Compose ouvre une session par e-mail et mot de passe, charge un brouillon préparé dans l’espace privé, attend la confirmation de WorkManager, ferme la session après confirmation explicite et relit les données locales. Il vérifie que la copie du dossier et les accusés privés ont disparu, et que les brouillons de démonstration sont inchangés. La déconnexion demande aussi la révocation distante de la session courante sans garantir son succès en cas de coupure.

### Réserves actuelles

- Rattacher les justificatifs photo, vérifier les unités DQE et les budgets côté serveur. Séparer la saisie de l’approbation et interdire tout engagement avant validation.
- La vérification de site porte sur le droit d’écriture des brouillons. Compléter la matrice des rôles métier, le changement de site, l’expiration en cours d’utilisation et les conflits entre opérateurs.
- Qualifier la coupure réseau réelle, le redémarrage du téléphone, la fermeture avec travail en cours et le renouvellement des jetons. L’effacement volontaire peut supprimer des modifications non transmises.
- Conserver le cahier des charges, le prompt maître, les vidéos du dépôt et l’audit du stockage référencés plus bas. Restent les parcours non couverts, les captures par état, la comparaison des mouvements, TalkBack et les langues. Aucun déploiement permanent.
- À la prochaine passe, privilégier les parcours métier encore ouverts. Ne pas réimporter les dossiers initiaux. Les bilans antérieurs ci-dessous sont historiques.

## Historique BULK 8

La branche work/naxa-btp contient le candidat Android 0.8 [069204cc](https://github.com/kenzimayaka-glitch/NAXA/commit/069204cca278bf50570d1afcb8949979e3352b59). Le commit documentaire ultérieur conserve le code testé. Avant la prochaine passe, comparer la tête de branche au candidat et à sa continuité.

[GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51696061530) · [APK de débogage](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51696061530/artifacts/17812273636) · [Rapport émulateur](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51696061530/artifacts/17813960040). Compilation et tests unitaires, Supabase isolé et émulateur Android 15 réussis. Les sept tests instrumentés incluent les six scénarios de la BULK 7.

### Ce qui change

La recette utilise une session temporaire pour mettre le dossier et ses opérations liées en file. WorkManager attend une connexion réseau et exécute les envois dans l’ordre des révisions. Les sessions, les dossiers, les opérations et les accusés de cette file sont chiffrés avec des clés séparées par compte et site. Une révision inchangée déjà confirmée est ignorée. Une erreur réseau temporaire permet une reprise différée avec temporisation croissante. Un refus HTTP 401 ou 403 entraîne la suppression des données de session de cette file.

Le test vérifie un premier envoi avec opérations liées, la réouverture de la file sans renvoi, le refus d’utiliser la session sur un autre site, l’absence d’accusé visible pour un autre compte, une deuxième révision et la purge explicite. Il ne simule ni redémarrage complet de l’appareil ni perte de connectivité physique.

L’interface distingue le mode local et affiche la dernière saisie. Les contrôles de détail exposent leur état déplié ou replié aux services d’accessibilité. Le retour depuis une fiche garde l’onglet d’origine sélectionné. La revue visuelle complète et la validation TalkBack restent ouvertes.

### Limites et suite

L’application distribuée fonctionne en mode local. La recette déclenche la mise en file depuis un compte fictif. Aucun identifiant de production ne doit être intégré à l’APK. Raccorder l’ouverture et la fermeture de session à la file, isoler également les anciens brouillons de démonstration sans les attribuer automatiquement, traiter les conflits de version et vérifier l’expiration des droits, le redémarrage, le retour réseau et la purge après déconnexion. La suppression explicite des données de file ne supprime pas les brouillons de démonstration.

## Historique BULK 7

Branche [work/naxa-btp](https://github.com/kenzimayaka-glitch/NAXA/tree/work/naxa-btp). Le candidat Android 0.7 [c03bee57](https://github.com/kenzimayaka-glitch/NAXA/commit/c03bee572bbf6ec6cd6222a7132ad099903ebc8e) prolonge le candidat 0.6 [ecca68d3](https://github.com/kenzimayaka-glitch/NAXA/commit/ecca68d304f8f0790209cf2776eb7a161f311b1b). Le commit de continuité qui suit ne change pas le code. Vérifier la tête de branche avant toute reprise.

[Campagne GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693909995) · [Archive APK de débogage](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693909995/artifacts/17812096883) · [Rapport Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693909995/artifacts/17812741066). Les trois tâches ont réussi. Six tests instrumentés ont été exécutés sous Android 15. Les artefacts GitHub ont une durée de conservation limitée.

## Acquis et limites de preuve

| Lot | Fonction vérifiée ou livrée | Limite |
| --- | --- | --- |
| 1–2 | P032 · Journal de chantier et calcul des heures-personnes. Correction et historique chiffrés. | Brouillons de test. |
| 3–4 | P033 · Avancement mesuré et P036 · Demande d’achat. Recherche et récapitulatif local. | Fonctions partielles, sans décision métier distante. |
| 5–6 | P109. File locale, contrôle du site, relecture de la source après reconnexion. | Identité et données éphémères sur les machines GitHub Actions. |
| 7 | Envoi des versions liées avec référence à la révision exacte du parent, retour serveur contrôlé, détail dépliable dans la file. | L’envoi est déclenché par le test instrumenté. Aucun serveur permanent dans l’APK. |

Les scripts database/001_drafts.sql et database/002_links.sql sont appliqués dans cet ordre en recette isolée. Les contrôles couvrent le rejet des doublons divergents, des versions manquantes, des nouvelles opérations sur parent dépassé et de l’accès hors périmètre. Un rejeu identique conserve le premier résultat. Le test de perte de réponse injecte une erreur après écriture. La reprise est bornée à trois essais pour les erreurs d’entrée-sortie et HTTP 502–504. Les refus métier ne sont pas relancés automatiquement.

## Réserves à reprendre

1. Rattacher les justificatifs photo, vérifier les unités DQE et les budgets côté serveur. Séparer la saisie de l’approbation et interdire tout engagement avant validation.
2. Pour les accusés persistants et le travail en arrière-plan, se reporter au bilan BULK 8 ci-dessus. Les autres critères métier restent ouverts.
3. Le registre contient 113 parcours et 124 surfaces. Les identifiants mentionnés ci-dessus indiquent les fonctions abordées. La couverture complète par rôle, langue et état reste à établir. Ne pas déduire de pourcentage des tests techniques.
4. Conserver le cahier des charges et le prompt maître du dossier. Le détail dépliable reprend la logique liste–fiche des [vidéos de suivi et réservation](https://github.com/kenzimayaka-glitch/NAXA/tree/3cf18bda507d8229397532bb5f973796f32a9c65/VIDEOS). Voir aussi [l’audit des références stockées](https://github.com/kenzimayaka-glitch/NAXA/blob/3cf18bda507d8229397532bb5f973796f32a9c65/docs/apps/naxa-tv/AUDIT_UI_UX_CANALPLUS_NAXA_TV_2026-12-24.md). Restent la comparaison visuelle sur appareil, TalkBack, le retour prédictif annulé, les modes de mouvement et la localisation.
5. Aucun déploiement commercial. Utiliser uniquement GitHub Actions pour les recettes et conserver les instances temporaires isolées.

---

## Archive du cadrage initial du 24 décembre

Ce qui suit décrit la situation avant développement.

# Continuité NAXA BTP — étude initiale [P]
24/12/2026. Mandat utilisateur : reproduire la méthode NAXA TV pour quatre nouvelles applications, BTP en troisième. Livrables documentaires : [CDC](CAHIER_DES_CHARGES_NAXA_BTP.md), [audit](AUDIT_REFERENCES_NAXA_BTP.md), [prompt](PROMPT_MAITRE_UI_UX_ANDROID_NAXA_BTP.md), [parcours](recensement/PARCOURS_NAXA_BTP_360.tsv), [surfaces](recensement/REGISTRE_INTERFACES_UI_UX_NAXA_BTP_360.tsv), [contre-audit](CONTRE_AUDIT_NAXA_BTP.md). 113 parcours P001–P113, 124 surfaces logiques S001–S124 dont 5 racines, 6 surfaces mutualisées et 113 surfaces métier, 17 modules. Ces surfaces sont documentaires, pas des pages codées. Toutes reliées aux parcours, aucun identifiant orphelin. Preuves et contraintes lues ; aucun code écrit, branche QA ou prod modifiée, coût ou déploiement. À valider avec Mayak : tarifs Accès/Premium et règles de limites, charte/nom/slogan/logo, rôles et V1 périmètre, Web/PWA éventuels. Avant code : qualifier briques réelles sur candidat Android, contrat d'intégration Finance/Logistics/RH et source canonique, validation locale compta/contrats/HSE et habilitations, droit des données/permissions, coût hébergement et sauvegarde hors site, besoins réels des entreprises. Après mandat : créer candidat cumulatif, test de chaque P, preuve S, recette hébergée et physique distinctes, correctifs/rejeu, aucun paiement/production sans accord.

### 24/12/2026 — Proposition de logo générée [P]
Le fichier [naxa-btp-logo.png](./naxa-btp-logo.png), PNG RGBA 1312 × 1199 (blob `d664011154a51f8cb32393f75f0d540f8e8482f4`), est la **proposition visuelle candidate**. B intégrant un plan architectural, ocre chantier et bleu ardoise. Contrôle visuel effectué sur fond blanc, texte et symbole lisibles. L'identité, le slogan et la charte restent à faire valider par Mayak ; le PNG n'est pas un SVG vectoriel et ne constitue pas un jeu de ressources de production complet. Prévoir après validation des déclinaisons sombre, monogramme adaptatif Android, monochrome et signature horizontale à géométrie cohérente. Aucun code, changement de données ni déploiement.


</details>
