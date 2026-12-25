# NAXA Logistics · Continuité du 25 décembre 2026

## BULK 16 · Bagages et sièges du groupe · 25 décembre 2026

**🟢 Recette ciblée réussie · 🟡 Technique partielle · 🔴 Commercial non validé**

Branche `work/naxa-logistics` · [Reprise 051f0014](https://github.com/kenzimayaka-glitch/NAXA/commit/051f0014531cbf54ca3f7beefca3b33d409e9524) · [Révision testée 98a01e7875a40b74aa0b672343b6167ee7fb79d4](https://github.com/kenzimayaka-glitch/NAXA/commit/98a01e7875a40b74aa0b672343b6167ee7fb79d4) · [GitHub Actions Jobly 51772576232 · tâche 160053241438](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772576232/job/160053241438)

| Parcours partiel | Résultat observé | Reste à qualifier |
| --- | --- | --- |
| P132 | Au départ Yaoundé–Douala, le groupe GR772 occupe 1 et 23. L’étiquette ET-772 déclare 18 kg au siège 23. Le siège 22, un poids nul, la libération du groupe et le retrait du départ bloquent la proposition. | L’agent bagages doit confirmer le billet, la franchise, les objets interdits, le supplément et la prise en charge physique. |

L’étiquette est locale et provisoire. Elle n’émet ni billet, ni QR, ni supplément. Le décompte réintègre également P136, déjà partiellement démontré lors de la [rectification de sièges du lot 15](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51764796144/job/160028100958). Une modification de billet payée et validée reste ouverte.

Le détail du dossier ouvre un registre local chiffré par espace de travail. Les références sont contrôlées avant enregistrement. La pièce est séparée du journal synchronisé. La déconnexion avec effacement la supprime de cet appareil.

5 tests JVM et 1 parcours tactile sur émulateur Android 15. La recette saisit une valeur invalide, ferme sans enregistrer, enregistre une pièce valide, rouvre le coffre, vérifie la séparation des espaces, bloque le doublon et confirme le retrait avec conservation de l’historique. Une ancienne version ne peut pas écraser le registre. Le journal métier reste inchangé et les opérations sont relues sur PostgreSQL 17 éphémère avec une identité de laboratoire.

[APK de démonstration hors ligne 0.16 et empreinte](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772576232/artifacts/17842464416) · [Rapports JVM et Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772576232/artifacts/17843212418)

SHA-256 de naxa-logistics.apk · `6f659fdfa4a47a847867f5a314b93e4b7ad7e7877df46e8781906336750ae71e`

La démonstration est compilée sans les fichiers de configuration de recette. Le scénario connecté utilise une compilation distincte du même code et des données synthétiques. La signature de distribution et les essais sur terminaux physiques restent ouverts.

### Écart aux critères de livraison

Sur 142 parcours distincts, le registre de reprise recense 0 validation intégrale, 20 parcours partiels et 122 sans qualification suffisante. Le seuil de 90 % exige encore 128 dossiers de preuve complets. Un appui de code ou un essai limité à un seul rôle reste partiel. Aucun pourcentage d’avancement produit ne se déduit du nombre de tests réussis. Les bilans plus anciens conservent leur date et leur périmètre.

Aucune migration, modification de droits, écriture sur une base hébergée ou publication.

## BULK 15 · Rectification des sièges au guichet · 25 décembre 2026

**Technique 🟡 partiel · Commercial 🔴 non validé**

Reprise de [e0cef190](https://github.com/kenzimayaka-glitch/NAXA/commit/e0cef190e7a85409575e45486e0a5ef34aea3557) sur la branche `work/naxa-logistics`. Les preuves antérieures gardent leur portée sur les révisions indiquées.

### 🟢 Contrôles ciblés de P124–P125 et P136

Une place reste identique après permutation des numéros ou ajout de zéros. La correction doit changer la sélection réelle en conservant le groupe et le nombre de passagers. Le contrôle refuse un nombre de voyageurs incompatible avec le format serveur et deux villes identiques après suppression des espaces. Les horaires de disponibilité suivent l’heure de Douala.

7 contrôles JVM et 2 essais Android. Le parcours tactile refuse une capacité insuffisante, ferme la simulation et repère le siège 23 à réaffecter sur 20 places avant de relire le journal distant.

Les deux instances du coffre tentent de remplacer la même version du journal dans le même processus. Une seule écriture est acceptée. La seconde ne modifie ni le journal ni l’archive des refus. Une nouvelle lecture permet une reprise. Cette protection locale complète la relecture distante effectuée séparément sur PostgreSQL 17 éphémère avec un émulateur Android 15.

Révision contrôlée · [c4fc378ad31a95331ade31abb026d14ee227308b](https://github.com/kenzimayaka-glitch/NAXA/commit/c4fc378ad31a95331ade31abb026d14ee227308b)  
Preuve GitHub Actions Jobly · [Actions 51764796144 · tâche 160028100958](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51764796144/job/160028100958)

[APK de démonstration hors ligne et empreinte](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51764796144/artifacts/17840486417) · [Rapports des essais](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51764796144/artifacts/17840406758)

SHA-256 de naxa-logistics.apk · `7bd113543f8e4eea41cdb364961800d08908a23dee763ca7cea4febcadc401b9`

La démonstration conserve la version Android 0.14. La signature de distribution et la mise à niveau sans perte restent à vérifier sur un candidat de livraison ultérieur.

### 🟡 Couverture métier et 🔴 conditions de livraison

L’équipe transport doit rapprocher expiration, règlement autorisé, émission du billet, lecture unique du QR et remboursement sur les systèmes prévus. Les bagages, le fret, l’entrepôt, la chaîne du froid et les corridors gardent leur suivi distinct. Le résultat de cette passe ne couvre pas à lui seul les 142 parcours. Les autres exigences conservent leur statut documenté. Aucune migration, publication ou écriture en production.


## BULK 14 · LOG-10 et LOG-12 · Capacité et horaires d’un véhicule de remplacement

**🟢 Contrôles ciblés réussis · 🟡 Produit technique partiel · 🔴 Mise en service non validée**

| Contrôle et révision | Résultat sur GitHub Actions Jobly |
| --- | --- |
| 🟢 [Correction tactile · 26c7a2af](https://github.com/kenzimayaka-glitch/NAXA/commit/26c7a2af893aae7a65b1b1e647cd0907f5492e8e) · [GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51752738041/job/159989172609) · [Rapport de contrôle](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51752738041/artifacts/17835911508) | P099, P124, S175 · Deux guichets convoitent le siège 1 du même départ. Le choix refusé devient le siège 2 après confirmation. La relecture conserve le siège 1 du premier guichet. |
| 🟢 [Android 0.14 · 3f5a8cc1](https://github.com/kenzimayaka-glitch/NAXA/commit/3f5a8cc11aa09d6281313fec75697c4badc386c8) · [GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753324950/job/159991061351) · [Rapport de contrôle](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753324950/artifacts/17835627341) | P120, P121, P135, S268 et S300 · Les sièges 1 et 23 sont sélectionnés. Un véhicule d’une place est refusé pour deux voyageurs. Après fermeture et réouverture, le contrôle d’un véhicule de 20 places signale le siège 23 à déplacer. Le calcul ne réaffecte ni ne vend aucune place. |

**Correction de la dernière ligne refusée.** Deux agents fictifs opèrent sur le même site. PostgreSQL refuse le doublon (PT409). L’interface bloque une valeur inchangée et présente l’ancien et le nouveau champ avant confirmation. Après annulation, une nouvelle tentative reçoit une erreur HTTP 503 au contrôle d’accès. La saisie reste disponible et le journal reste inchangé. La confirmation suivante réussit. Les assertions comparent les deux journaux relus sur le serveur, le refus archivé dans le coffre local et la séparation du compte invité. Les conflits antérieurs et les modifications de plusieurs champs demandent encore une revue.

**Recette métier.** Les cinq contrôles couvrent les numéros incompatibles, la capacité, les conflits avant et après minuit, la limite de l’intervalle saisi, l’annulation et la libération des groupes. Le scénario Android vérifie aussi l’absence d’altération du journal métier relu sur le serveur. La correction tactile a sa propre preuve sur la première révision. La seconde campagne cible les nouveaux calculs et leur interface.

**Livrable.** [APK de démonstration 0.14 et somme SHA-256](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753324950/artifacts/17834509841). Le paquet hors ligne est construit avant ajout des données de connexion du laboratoire. Le contrôle de l’archive vérifie leur absence. Les essais instrumentés utilisent ensuite une compilation de recette issue du même code, configurée pour la boucle locale.

- Révision du candidat Android 0.14 · `3f5a8cc11aa09d6281313fec75697c4badc386c8`
- SHA-256 de naxa-logistics.apk · `e5ac7cb3dea4651e2cda3e1e155f2ea90d51c2a1baf079ce357941a8d70174a9`
- Révision de la correction · `26c7a2af893aae7a65b1b1e647cd0907f5492e8e`

**Limites de la preuve.** Émulateur Android 15, PostgreSQL 17 éphémère et définitions SQL du projet sur runner GitHub hébergé. Le service HTTP et les identités sont simulés. Aucun accès hébergé, aucune migration Supabase ni opération réelle dans cette passe. Les campagnes antérieures sont conservées sur leurs révisions propres. Les artefacts GitHub ont une durée de conservation limitée.

**À reprendre.** L’exploitation doit préciser temps de rotation, horaires d’arrivée et capacité homologuée. L’équipe transport doit arbitrer entre tous les guichets sur le serveur, valider la réaffectation et contrôler la chaîne paiement, billet, QR unique et remboursement. L’équipe Android doit encore qualifier langues, thèmes, grands caractères, TalkBack, gestes de retour, comparaison vidéo et mise à niveau sur appareil. La distribution signée et la réception commerciale exigent une validation distincte.


## Historique des preuves BULK 13 · LOG-10 · Disponibilité et blocage des places

**🟢 Trois contrôles techniques réussis · 🟡 Métier et interfaces à compléter · 🔴 Mise en service à qualifier**

[Android 0.13 · e820ddbb](https://github.com/kenzimayaka-glitch/NAXA/commit/e820ddbb58fb794a973780cbcd53ea5ee679ba01) · [Campagne GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746710424) · [APK de démonstration et tests unitaires](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746710424/artifacts/17833845879) · [Rapport de l’émulateur](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746710424/artifacts/17834085633)

| Contrôle du candidat | Résultat observé |
| --- | --- |
| 🟢 Saisie depuis Android 15 | Saisie d’un départ Bafoussam–Douala puis sélection d’un siège pour un groupe d’un voyageur. L’écran présente le tarif simulé de 4 000 XAF et sépare la sélection locale des blocages horodatés. Chaque opération est relue sur le serveur de recette et dans le coffre associé au compte. Le coffre de démonstration reste inchangé. |
| 🟢 Contrôles côté serveur | Deux guichets demandent la même place sur un même véhicule, site et horaire. Un seul gagne. Une demande groupée en conflit ne bloque aucune place supplémentaire. L’expiration est simulée en avançant l’échéance de la donnée de recette. Le rejeu ne renouvelle rien et une libération tardive ne supprime pas le blocage du nouveau titulaire. |
| 🟢 Refus et correction entre deux comptes | Après le refus du siège 1 déjà occupé par un autre compte, le second guichet choisit le siège 2 sans changer le nombre de voyageurs. Le serveur indique deux sièges occupés et un seul blocage propre à chaque compte. |
| 🟡 Parcours à compléter | Les blocages de recette expirent au bout de dix minutes au maximum et au plus tard au départ, en heure de Douala. La durée est un choix de test à valider. Restent le canal client, le changement de véhicule, les classes, l’accessibilité, les horaires qui se chevauchent, les paiements et les billets. |

La campagne valide [la compilation et les tests unitaires](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746710424/job/159969968708), [les douze tests instrumentés sous Android 15](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746710424/job/159969968739) et [les essais sur Supabase temporaire](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746710424/job/159969968411). Le rapport répertorie 26 tests unitaires réussis, sans échec ni test ignoré. Le premier parcours utilise les contrôles de saisie Compose. Le scénario de correction appelle directement le client Android et le serveur isolé avec deux comptes fictifs. Le formulaire de correction a ensuite été contrôlé dans la campagne BULK 14, décrite plus haut.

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
| LOG-01 | 🟡 Partiel | Organisation · P001–P005 | Accès limité au site de recette | Contrôler agences, mandats et accès des partenaires. |
| LOG-02 | 🟡 Partiel | Commercial · P006–P010 | Demande et devis versionné | Recalculer les tarifs autorisés et vérifier acceptation et contrat. |
| LOG-03 | 🟡 Partiel | Livraison et messagerie · P011–P017 | Créneau d’enlèvement proposé | Confirmer disponibilité, livraison express, messagerie et retours. |
| LOG-04 | 🔴 À prouver | Expéditions · P018–P023 | Aucun résultat spécifique confirmé | Documenter colis, groupage, entrepôt, transit et chaîne du froid. |
| LOG-05 | 🟡 Partiel | Flotte · P024–P041 | Véhicule et capacité déclarés au départ | Vérifier documents, habilitations, maintenance et carburant. |
| LOG-06 | 🟡 Partiel | Dispatch · P042–P046 | Détection d’un doublon véhicule à heure identique | Bloquer les chevauchements de véhicule et conducteur sur toute la mission. |
| LOG-07 | 🔴 À prouver | Terrain · P047–P062 | Aucun résultat spécifique confirmé | Qualifier scans, consentement, suivi, preuves et livraison partielle. |
| LOG-08 | 🔴 À prouver | Incidents · P063–P065 | Aucun résultat spécifique confirmé | Tracer incidents, dommages, réclamations et résolution. |
| LOG-09 | 🔴 À prouver | International · P066–P081 | Aucun résultat spécifique confirmé | Vérifier segments multimodaux, douanes, corridors et pièces par étape. |
| LOG-10 | 🟡 Partiel | Sièges · P118–P125 | Plan local, verrou court partagé, correction tactile, contrôle des sièges à déplacer en cas de changement de capacité | Tester canal client, réaffectation approuvée, classes et accessibilité. |
| LOG-11 | 🔴 À prouver | Billets · P126–P131 | Aucun résultat spécifique confirmé | Valider le paiement, signer le billet, tester QR et embarquement unique. |
| LOG-12 | 🟡 Partiel | Voyage · P132–P135 | Contrôle local de la capacité et des horaires d’un véhicule de remplacement | Qualifier changement effectif sur serveur, manifeste, bagages, escales et information des voyageurs. |
| LOG-13 | 🟡 Partiel | Après-vente · P136–P142 | Libération de groupe, retrait de départ et disponibilité | Gérer reports, remboursement autorisé, arrivée, rapprochement et clôture. |
| LOG-14 | 🟡 Partiel | Gestion et partenaires · P082–P117 | File locale et contrôles serveur ciblés | Qualifier frais, encaissements, preuves, SLA, indicateurs, intégrations et My NAXA. |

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

[MATRICE_PARCOURS_360.tsv](MATRICE_PARCOURS_360.tsv) · [REGISTRE_INTERFACES_UI_UX.tsv](REGISTRE_INTERFACES_UI_UX.tsv)

| Périmètre | Total | 🟢 Intégralement validés | 🟡 Partiels | 🔴 À prouver |
| --- | --- | --- | --- | --- |
| Parcours | 142 | 0 | 18 | 124 |
| Interfaces et états | 314 | 0 | 28 | 286 |

Les fiches en jaune incluent les contrôles ciblés de BULK 14. Toutes les variantes, les rôles et les écrans de référence ne sont pas encore justifiés.

Ce classement documentaire est provisoire. Les scénarios techniques verts ne certifient aucun parcours complet à eux seuls. Pour passer au vert, associer à chaque ligne le SHA, le rôle, le résultat attendu et observé, le lien GitHub Actions et la preuve de relecture ou de rendu. Ne relancer que les contrôles manquants ou concernés par une modification.

<details>
<summary>Parcours métier · 142 points</summary>

Chaque parcours doit couvrir le cas nominal, les variantes et les refus du registre source, sans doublon ni faux succès.

| ID | Statut | Parcours | Acquis identifié | À vérifier ou compléter |
| --- | --- | --- | --- | --- |
| P001 | 🔴 À prouver | Créer et qualifier organisation mono/multisite, choisir flotte propre, transporteur, coursier, transitaire ou multimodal | Non démontré | Pièces manquantes, doublon, licence non validée, aucun accès avant autorisation · Tenant unique et statut revue |
| P002 | 🔴 À prouver | Configurer sites, dépôts, fenêtres, adresses et affectations | Non démontré | Site désactivé, coordonnée facultative, erreur scope · Accès et relecture site autorisé |
| P003 | 🔴 À prouver | Inviter et affecter un acteur daté, rôle et délégation | Non démontré | Invitation expirée, doublon, révocation, autre site · Rôle serveur et accusé réel |
| P004 | 🟡 Partiel | Authentifier, choisir site et récupérer accès; restaurer session | Connexion de recette et contrôle du site | Appareil perdu, session révoquée, code expiré · Refus ancien rôle, purge cache appropriée |
| P005 | 🔴 À prouver | Créer donneur d'ordre et destinataire, contacts utiles et conventions | Non démontré | Doublon, donnée non nécessaire, prospect sans contrat · Fiche relue au tenant |
| P006 | 🟡 Partiel | Demander transport origine, destination, fenêtre, charge, type de service | Adresses, créneau, service, poids et charge | Poids inconnu, adresse incomplète, spécialité non qualifiée · Dossier brouillon, aucune mission fictive |
| P007 | 🟡 Partiel | Construire devis versionné zone/kg/colis/km/forfait et services | Tarif déclaré, montant et date de validité | Taxe ou tarif inconnu, remise non autorisée, expiration · Base prix source, montant exact XAF (ou devise), version |
| P008 | 🔴 À prouver | Consulter conditions et accepter offre par compte scoped | Non démontré | Refus, expiration ou révision · Commande unique après accord réel |
| P009 | 🔴 À prouver | Gérer contrat, SLA, responsabilité et révision | Non démontré | Signature manquante, régime juridique non confirmé · Version et preuve; pas de validité légale présumée |
| P010 | 🔴 À prouver | Importer ordre CSV/source famille, mapping tenant/site et ID externe | Non démontré | Schéma invalide, doublon, source non raccordée · Rejeu idempotent, trace canonique |
| P011 | 🔴 À prouver | Paramétrer services last mile, express, routier fret, distribution, e-commerce, entrepôt/transit, reverse, international par capacités | Non démontré | Type non qualifié, périmètre réglementé, pas prestation automatique · Catalogue activé explicitement par type |
| P012 | 🟡 Partiel | Programmer enlèvement colis et fenêtre, adresse/point repère | Créneau proposé et repère local | Absence, report, adresse floue · Enlèvement planifié réellement |
| P013 | 🔴 À prouver | Course express à la demande, agent libre et priorité raisonnable | Non démontré | Conflit, aucune ressource, refus · Affectation acceptée et date réelle |
| P014 | 🔴 À prouver | Fret groupage/complet, palettes/lots/containers, segments interurbains | Non démontré | Poids ou document absent, douane hors périmètre · Segments et manifestes reliés |
| P015 | 🔴 À prouver | Logistique entrepôt en transit, emplacements client et lot; mouvements | Non démontré | Zone pleine, mauvais site, données inconnues · Emplacement actuel prouvé |
| P016 | 🔴 À prouver | Reverse: refus, retour déposant, contrôle réception | Non démontré | Partiel, endommagé, retour refusé · Garde et inventaire transit relus |
| P017 | 🔴 À prouver | Froid/spécial : conditions contrat, relevés température autorisés et rupture chaîne, contrôle humain | Non démontré | Capteur absent, seuil non qualifié, produit dangereux ou réglementé HOLD · Relevés datés réels; pas certification de conformité |
| P018 | 🔴 À prouver | Créer dossier et unités, origine/destination, parties, preuve, état | Non démontré | Révision, retour, plusieurs colis, quantité incohérente · Références uniques et version |
| P019 | 🔴 À prouver | Identifier colis, QR/code source, étiquette et poids déclaré | Non démontré | Scan invalide, doublon, poids inconnu · Étiquette générée et scan identifie seul |
| P020 | 🔴 À prouver | Prendre en charge colis au quai, compter et contrôler état | Non démontré | Partiel, avarie, article inconnu · BR/quantités réelles, transit distinct |
| P021 | 🔴 À prouver | Construire manifeste, scanner et calculer charge cumulée | Non démontré | Surcharge, capacité inconnue, manque, double chargement · Manifeste versionné et attribution atomique |
| P022 | 🔴 À prouver | Transfert cross-dock entre sites; départ et réception distincts | Non démontré | Écart/retard, relais partiel · Garde horodatée et réception réelle |
| P023 | 🔴 À prouver | Annulation selon état, retour ou relivraison si nécessaire | Non démontré | Déjà livré, annulation hors droit · Historique conservé |
| P024 | 🔴 À prouver | Créer véhicule/attelage propre, location, capacité, compteur, dépôt | Non démontré | Doublon, données inconnues · Fiche véhicule exacte |
| P025 | 🔴 À prouver | Papiers, assurance, visite technique et échéance, validation versionnée | Non démontré | Expiré, scan illisible, règle non validée · État document et blocage contrôlé |
| P026 | 🔴 À prouver | Réserver véhicule/attelage sur dates et mission | Non démontré | Conflit, immobilisé, fin location · Réservation atomique |
| P027 | 🔴 À prouver | Affecter conducteur habilité, site et fenêtre | Non démontré | Conflit, titre expiré, scope retiré · Affectation revue et date d'effet |
| P028 | 🔴 À prouver | Contrôler qualifications/permis et validité selon politique | Non démontré | Pièce incomplète, autorisation manquante · Refus affectation si contrôle requis |
| P029 | 🔴 À prouver | Contrôle avant/après départ, défaut et état réel | Non démontré | Défaut critique, offline, équipement indisponible · Départ bloqué si requis, pas d'aptitude automatique |
| P030 | 🔴 À prouver | Saisir compteur et unité, justificatif autorisé | Non démontré | Baisse, remplacement, incohérence · Correction append-only revue |
| P031 | 🔴 À prouver | Immobiliser/libérer après contrôle humain | Non démontré | Défaut critique ouvert, mission en cours · Disponibilité relue, pas action distante véhicule |
| P032 | 🔴 À prouver | Pneus, pièces/équipements, usure et remplacement déclaré | Non démontré | Capteur absent, défaut inconnu · Historique et revue réelle |
| P033 | 🔴 À prouver | Capteurs autorisés; lire source, date/precision et état fournisseur | Non démontré | Aucun capteur, signal stale, retrait autorisation · Aucun GPS simulé ni commande d'immobilisation |
| P034 | 🔴 À prouver | Plan prévention par date/km validés et criticité | Non démontré | Compteur non fiable, échéance non connue · Planning vrai et alerte |
| P035 | 🔴 À prouver | Déclarer panne, ordre atelier, pièces et travaux | Non démontré | Sous-traitant, devis absent, partiel · Coût, travail et résolution relus |
| P036 | 🔴 À prouver | Consulter référence pièce/stock source et besoin | Non démontré | Stock inconnu, incompatibilité, sortie non confirmée · Aucun stock diminué sans source |
| P037 | 🔴 À prouver | Valider ordre et nouvelle échéance, conserver historique | Non démontré | Rejet/contestation, défaut non levé · Approbation distincte et trace |
| P038 | 🔴 À prouver | Demander avance/volume/montant par mission; valider selon seuil | Non démontré | Refus, doublon, plafond · Accord ≠ paiement ni consommation |
| P039 | 🔴 À prouver | Déclarer plein, litres, prix, compteur, fournisseur et preuve | Non démontré | Pièce manquante, erreur unité, offline · Montant calculable et source |
| P040 | 🔴 À prouver | Rapprocher avance, justificatif, dette/solde et consommation | Non démontré | Écart, zéro ou km manquant, pièce contestée · Pas de paiement auto, ratio non calculable explicite |
| P041 | 🔴 À prouver | Analyser conso et demander explication, réviser anomalie | Non démontré | Donnée incomplète, écart justifié · Pas sanction automatique |
| P042 | 🔴 À prouver | Panneau missions par état/site/fenêtre, capacité et disponibilité | Non démontré | Erreur, vide, source stale · Comptages réconciliés |
| P043 | 🔴 À prouver | Composer tournée, ordonner arrêts, fenêtres et charge | Non démontré | Contradiction, surcharge, arrêt inaccessible · Version, ordre manuel utilisable |
| P044 | 🔴 À prouver | Proposition itinéraire/distance par source qualifiée ou ordre manuel | Non démontré | Provider payant/quota/licence/pas réseau · Provenance et estimation; pas ETA inventée |
| P045 | 🔴 À prouver | Affecter chauffeur/vehicule/mission libres | Non démontré | Refus, concurrence, révocation · Affectation atomique et acceptation |
| P046 | 🔴 À prouver | Réaffecter/replanifier après revue, notifier ordre versionné | Non démontré | Mission commencée, preuve déjà matérialisée · Historique conservé |
| P047 | 🔴 À prouver | Prise de service et mission assignée, checklist | Non démontré | Refus, hors ligne, scope erroné · Heure déclarée/serveur et ACK distincts |
| P048 | 🔴 À prouver | Prendre colis chez expéditeur, compter, vérifier état, preuve | Non démontré | Absence, emballage insuffisant, partiel · Prise en charge ≠ livraison |
| P049 | 🔴 À prouver | Départ et manifeste relu, prochain arrêt | Non démontré | Charge incomplète, hors mission, réseau · Départ persisté avant statut confirmé |
| P050 | 🔴 À prouver | Lire adresse/point repère, navigation externe volontaire ou carte autorisée, arrivée | Non démontré | GPS refusé, imprécis, carte indisponible · Repli texte, pas d'utilisation dangereuse en conduite |
| P051 | 🔴 À prouver | Partager position ponctuelle en mission volontairement et avec précision/date | Non démontré | Permission refusée, cache stale, retrait · Aucune collecte hors mission, destinataires limités |
| P052 | 🔴 À prouver | Signaler arrivée et attente, raison et fin | Non démontré | Destinataire absent, réseau coupé · Attente distincte remise réelle |
| P053 | 🔴 À prouver | Remise complète: scan colis, quantités, réceptionnaire, preuve autorisée | Non démontré | Signature/photo refusée, code invalide, mauvais colis · POD relu serveur; aucun faux livré |
| P054 | 🔴 À prouver | Remise partielle, unités refusées et motifs, solde transit | Non démontré | Surplus, quantité incorrecte, contestation · Statut partiel et quantité restante |
| P055 | 🔴 À prouver | Échec/refus/adresse/avarie, nouvelle action | Non démontré | Off-line, preuve absente, consentement refusé · Pas de livré sur échec |
| P056 | 🔴 À prouver | Reprogrammer tentative, nouveau créneau | Non démontré | Annulation, frais contesté · Tentatives versionnées |
| P057 | 🔴 À prouver | Collecte document physique sur mandat, chaîne de garde | Non démontré | Document illisible/tiers non autorisé · Aucune signature automatique |
| P058 | 🔴 À prouver | Fin mission, colis restants, compteur, dépenses et rapport | Non démontré | Preuves pending, incident ouvert · Revue humaine avant clôture finale |
| P059 | 🔴 À prouver | Suivi statutaire/position autorisée, date de preuve, ETA si qualifiée | Non démontré | GPS stale, retard inconnu, refus · Carte/source temporelle réelle |
| P060 | 🔴 À prouver | Suivre unique expédition via compte ou jeton scoped révocable | Non démontré | Jeton expiré, autre client, lien retiré · Pas de parcours chauffeur ou autres colis divulgués |
| P061 | 🔴 À prouver | Portail dossiers propres, exporter, preuve et coût autorisés | Non démontré | Accès révoqué ou autre organisation · Dossiers et métriques scope exact |
| P062 | 🔴 À prouver | Contester remise/quantité/dommage avec preuve minimisée | Non démontré | Pièce insuffisante, délai à revoir · Litige distinct et décision humaine |
| P063 | 🔴 À prouver | Arrêter en sécurité, déclarer incident/panne/accident/retard | Non démontré | Pas réseau, urgence procédure externe approuvée · Incident reçu ≠ aide envoyée |
| P064 | 🔴 À prouver | Escalader et traiter, affectation alternative, clôture revue | Non démontré | Refus, incident critique non résolu · Aucune commande véhicule/neutralisation distante |
| P065 | 🔴 À prouver | Réclamation/sinistre, suivi assureur externe et décision documentée | Non démontré | Contesté, délai ou responsabilité à vérifier · Pas responsabilité/indemnité automatique |
| P066 | 🔴 À prouver | Créer dossier international routier/aérien/maritime/ferroviaire ou multimodal; type et éligibilité | Non démontré | Mode non qualifié, pays non validé, cargo exclu/HOLD · Mode et capacité explicitement déclarés et relus |
| P067 | 🔴 À prouver | Décomposer origine, corridors, ports/aéroports/gare, transit, relais, destination et correspondances | Non démontré | Segment inconnu, document absent ou date estimée · Chaque segment a responsable, statut et preuve indépendante |
| P068 | 🔴 À prouver | Saisir Incoterm/version/lieu nommés selon contrat et répartition des coûts/risques par règle source | Non démontré | Version manquante, terme incompatible transport, règle non vérifiée · Données contractuelles relues, pas conseil juridique automatique |
| P069 | 🔴 À prouver | Saisir description, HS importé/vérifié par professionnel, origine et quantités; contrôler dossier | Non démontré | HS inconnu, code suggéré non vérifié, produit réglementé · Pas classification fiscale ou code inventé, HOLD si exigé |
| P070 | 🔴 À prouver | Pièces B/L maritime, AWB aérien, lettre de voiture OHADA ou CMR si régime applicable, rail selon modèle autorisé, factures, colisage et certificats | Non démontré | Droit non validé, pièce manquante, signataire indisponible · Brouillon/version/signature et original séparés; pas homologation présumée |
| P071 | 🔴 À prouver | Groupage/dégroupage conteneur, palettes, seal ID déclaré et poids mesuré/document source | Non démontré | Scellé incohérent, unités manquantes, poids absent · Chaîne de garde par lot et conteneur, pas statut fictif |
| P072 | 🔴 À prouver | Jalons booking/collecte/cut-off/terminal/embarquée/arrivée/déchargement/transit/porte et livraison selon mode | Non démontré | Provider absent, report, évènement manuel non confirmé · Marquer source et horodatage; sans tracking inventé |
| P073 | 🔴 À prouver | Dossier documentaire douane/transit fourni par agent habilité; lister pièces, échéance et état externe fourni | Non démontré | Autorité non connectée, formalité manquante, interdiction locale · Aucun dépôt officiel ni déclaration/autorisation douane générée |
| P074 | 🔴 À prouver | Valider remise/prise en charge entre partenaires, unités et scellé | Non démontré | Perte, reprise partielle, réception contestée · Identité et preuve distinctes par transfert, historique immuable |
| P075 | 🔴 À prouver | Distinguer honoraires/débours/fret/taxes/droits estimés et reçus; monnaie et taux source/date | Non démontré | Taux non vérifié, justificatif absent, montant contesté · Estimation non officielle distincte du paiement constaté; pas paiement transmis |
| P076 | 🔴 À prouver | Documenter attente/surestaries/détention, jours franchise et tarif contractuel revu | Non démontré | Dates inconnues, contrat ou taux contesté · Estimation et frais justifiés séparés, aucun calcul légal auto |
| P077 | 🔴 À prouver | Mandater transitaire/courtier/transporteur habilité, communiquer seules pièces nécessaires | Non démontré | Licence non confirmée, délégation expirée, pays/flux interdit · Aucune convention ou prestation nouvelle contractée par app |
| P078 | 🔴 À prouver | Froid et marchandises spéciales : seuils contractuels, relevés capteur réels/manuel et anomalie | Non démontré | Matériel absent, rupture, cargo dangereux ou réglementé HOLD · Condition non démontrée affichée; aucune certification automatique |
| P079 | 🔴 À prouver | Traiter retard, correspondance ratée, document manquant, frontière/port fermé, alerte source | Non démontré | Donnée périmée, replanification refusée · Décision versionnée, alertes et révision SLA |
| P080 | 🔴 À prouver | Voir segments et documents autorisés et livraison finale | Non démontré | Jeton expiré, donnée douane non communicable · Scope exact, preuve finale distincte de transit |
| P081 | 🔴 À prouver | Clôturer dossier multimodal après pièces, POD, coûts, litiges et validation | Non démontré | Segment ouvert, frais estimés, litige en cours · Clôture et archivage immuable; corrections append-only |
| P082 | 🔴 À prouver | COD : déclarer espèces/référence, montant dû/écart, preuve mandatée | Non démontré | Partiel/refus/doublon, opérateur non confirmé · Déclaré ≠ débit confirmé, pas garde fonds NAXA |
| P083 | 🔴 À prouver | Remise espèces, heure, total et écarts, revue séparée | Non démontré | Écart, partiel, contesté · Caisse et reçu réel distincts |
| P084 | 🔴 À prouver | Dépenses de mission, justificatif, catégorie et approbation | Non démontré | Hors plafond, doublon, reçu manquant · Engagé/déclaré/confirmé séparés |
| P085 | 🔴 À prouver | Saisir débours, attente, frais documentés et contrat | Non démontré | Justificatif/durée/taux inconnu · Aucun débours ou frais fictif |
| P086 | 🔴 À prouver | Facturer selon évènement contractuel et modèle revu | Non démontré | Taxe/condition non validée, contestation ou partiel · Version et montant exacts, pas certification fiscale |
| P087 | 🔴 À prouver | Rapprocher montant et preuve paiement autorisée, solde | Non démontré | Partiel, chargeback, incohérence · Idempotence, aucune transaction déclenchée |
| P088 | 🔴 À prouver | Calcul dû au partenaire selon contrat et preuve | Non démontré | Contestation/écart, refus · Obligation ≠ virement, aucune liquidation autonome |
| P089 | 🔴 À prouver | Marge tournée/segment, coûts attribués et données manquantes | Non démontré | Devises mélangées, km absent, recettes estimées · Ratio calculable et source; pas bénéfice fiscal garanti |
| P090 | 🔴 À prouver | Générer projet lettre voiture selon régime et mentions vérifiées | Non démontré | Signature manquante, régime inconnu · Projet distinct document signé, export réel |
| P091 | 🔴 À prouver | BL/BR, manifeste, reçu et pièces, exporter sous droit | Non démontré | Partiel, refus, impression inconnue · Document versionné, impression physique non présumée |
| P092 | 🔴 À prouver | Archiver preuve/fichiers, rétention et accès, litige | Non démontré | Révocation, conservation légale, refus · Journal, hash, pas lien public |
| P093 | 🔴 À prouver | Engager mandat partenaire configuré, contrat et scope | Non démontré | Licence/contrat non vérifié, offre expirée · Pas engagement commercial depuis prototype |
| P094 | 🔴 À prouver | Accepter mission déléguée et exécuter sous scope | Non démontré | Refus, révocation, délai · Seules missions déléguées |
| P095 | 🔴 À prouver | Comparer SLA/preuves/coûts sur valeurs réelles | Non démontré | Manquant, contesté · Pas sanction automatique |
| P096 | 🔴 À prouver | Comparer devis partenaires, durée/devise/contrats et décision humaine | Non démontré | Offre non vérifiée, coût inconnu · Décision et preuve, pas réservation/paiement auto |
| P097 | 🟡 Partiel | Préparer cache privé missions/colis autorisés et liste texte | Brouillons chiffrés uniquement | Droits expirés, quota, carte offline non licenciée · Pack limité et chiffré |
| P098 | 🟡 Partiel | Brouillon/event unique, reprise à reconnexion | Identifiant stable, accusé et reprise en recette | Rejeu, conflit, horloge divergence · Pending ≠ ACK serveur |
| P099 | 🟡 Partiel | Revue conflit versions, double attribution et preuve | Correction tactile après prise concurrente de siège, panne d’accès et relecture après reprise | Qualifier changements de site, revue habilitée et refus portant sur plusieurs lignes |
| P100 | 🟡 Partiel | Révoquer appareil et purger cache selon session, limites offline | Purge volontaire et refus serveur après révocation | Appareil hors réseau, accès ancien scope · Aucune lecture après révocation connue, preuve délai réel |
| P101 | 🔴 À prouver | Cockpit opérations et alertes, source/période/unité et détail | Non démontré | Source manquante, aucun indicateur valide · KPIs réconciliés, jamais faux 0 |
| P102 | 🔴 À prouver | Rapport flotte/maintenance/km/coût/dispo | Non démontré | Compteur absent, site non autorisé · Valeurs et export scope exact |
| P103 | 🔴 À prouver | Retards, taux livraison confirmée, partiels/échecs, charge | Non démontré | Fenêtre inconnue, preuve pending · Dénominateurs explicites, pas pending comme succès |
| P104 | 🔴 À prouver | Consolidation sites, filtre et export, devise | Non démontré | Donnée manquante, périmètre insuffisant · Aucun mélange tenant/devise |
| P105 | 🔴 À prouver | Indicateurs fret/corridor/multimodal, temps de séjour et coûts | Non démontré | Segment incomplet, valeur non mesurée · Source et couverture explicitée |
| P106 | 🔴 À prouver | Raccord famille BootiK/ZippLe/GrillaD/NAXA+, mapping minimal scope | Non démontré | Pas de QA real, incompatible, révocation · Préserver source commerciale; relecture et refus croisé |
| P107 | 🔴 À prouver | Finance/RH/360 : données transport et affectations autorisées | Non démontré | Données salariales/santé inutiles, service absent · Contrat API/tenants et relecture indépendants |
| P108 | 🔴 À prouver | Consulter événements source, retry et réconciliation | Non démontré | Réponse tardive, duplicata, token expiré · Rejeu no-op et trace source |
| P109 | 🟡 Partiel | Profil, langue FR/EN, thème, accessibilité, scope, sécurité | Thème clair et sombre | Droit expiré, contexte changé · Préférences persistées sans élargir accès |
| P110 | 🔴 À prouver | Catégories mission/incident/doc/updates, ouvrir objet | Non démontré | Refus OS, offline, lien expiré, compte changé · Deep link et permission revérifiés |
| P111 | 🔴 À prouver | Aide, droits données, demande retrait et déconnexion | Non démontré | Litige rétention/consentement partage écran · Données minimisées et relecture |
| P112 | 🔴 À prouver | Formules, capacité et statut réel d'abonnement | Non démontré | Tarif pas validé, échéance, payé non confirmé · Pas de facturation réelle |
| P113 | 🔴 À prouver | Version/poids/ajouts, APK officiel volontaire puis relecture installée | Non démontré | Signature invalide, refus, manque espace, annulation · Version et appId/certificat exacts, données conservées |
| P114 | 🔴 À prouver | Dossier organisation, catalogue, scopes et révocation sous six rôles existants | Non démontré | Non autorisé, activations non prouvées · Pas nouveau rôle ni vue trajet client par défaut |
| P115 | 🔴 À prouver | Suivi abonnements NAXA, preuve et rapprochement | Non démontré | Déclaré ≠ payé, autre client · Séparation argent NAXA/transporteur |
| P116 | 🔴 À prouver | Prospection/activation et assistance selon scope | Non démontré | Accès client sensible refusé, consentement absent · Données minimisées et audit |
| P117 | 🔴 À prouver | Qualité, quotas, diagnostic intégration et preuve | Non démontré | Provider non configuré, secrets interdits · Pas raccord fictif ou dépense automatique |
| P118 | 🔴 À prouver | Créer ligne, gares/arrêts ordonnés, origine-destination, horaires et classe ; publier seulement horaires fournis | Non démontré | Trajet non autorisé, gare inconnue, changement d'horaire · Version ligne et gares, horaires exacts et état de publication |
| P119 | 🔴 À prouver | Gérer terminaux, guichets, adresse, heures, responsable et point de rencontre | Non démontré | Site fermé, adresse complexe, rôle non habilité · Informations validées du terminal et scope |
| P120 | 🟡 Partiel | Programmer départ, véhicule admissible, équipage autorisé, capacité et fenêtres d'escales | Concordance par site, véhicule et départ. Contrôle de l’intervalle minimal saisi entre les départs locaux | Valider les heures d’arrivée, les équipages et les chevauchements de tous les guichets côté serveur |
| P121 | 🟡 Partiel | Configurer plan sièges et classes, accessibilité et bagages, capacité homologuée contrôlée | Plan numéroté de 80 places maximum et repérage des sièges dépassant la nouvelle capacité | Sièges indisponibles, maintenance, véhicule remplacé · Numérotation unique, aucun siège excédentaire |
| P122 | 🟡 Partiel | Définir tarifs par départ/classe/catégorie autorisée, droits et bagages, date d'effet, modifications/annulation et pénalités | Tarif simple par départ | Tarif ambigu, règle contestée, promotion expirée · Version tarifaire affichée et acceptée, aucune règle légale inventée |
| P123 | 🟡 Partiel | Rechercher départ par date, gare, origine/destination et passagers; afficher disponibilités réelles | Relevé horodaté des places occupées sur le départ et actualisation manuelle | Tester les recherches côté client, les changements et la fraîcheur sur réseau dégradé |
| P124 | 🟡 Partiel | Sélectionner siège(s) ou place non numérotée, verrou temporaire serveur et durée affichée; réservation individuelle | Blocage entre guichets, expiration et correction tactile après refus d’une place sans prolonger le verrou | Qualifier les changements de véhicule, les places non numérotées et le canal client |
| P125 | 🟡 Partiel | Saisir groupe, voyageurs et données strictement nécessaires, attribuer places, contact et conditions | Demande groupée atomique avec nombre de voyageurs et contrôle des numéros de siège | Vérifier les conditions d’accès, les autorisations et les données nécessaires par voyageur |
| P126 | 🔴 À prouver | Déclarer mode paiement ou référence, tenir en attente ou confirmer après preuve de source autorisée | Non démontré | Paiement incertain, payé partiel, réseau ou référence invalide · Réservation en attente distincte de billet émis; aucun débit réel |
| P127 | 🔴 À prouver | Émettre billet après état autorisé et preuve ; ID signé, QR, départ, siège/classe, devis et conditions, reçu séparé | Non démontré | Non payé si règle exige preuve, signature absente, réédition contrôlée · Billet unique, relecture serveur et authenticité |
| P128 | 🔴 À prouver | Télécharger billet autorisé pour lecture offline, texte/QR et état local, reçu séparé | Non démontré | Billet annulé/révoqué, cache vieilli, appareil perdu · Signature vérifiable, dernier état affiché, pas confirmation embarquement offline seul |
| P129 | 🔴 À prouver | Vente au guichet sous scope, réserver place et constater paiement réel si autorisé, imprimer/partager | Non démontré | Caisse non attribuée, place prise en ligne, preuve manquante · Guichet et web/app utilisent même réservation atomique; impression physique distincte |
| P130 | 🔴 À prouver | Vérifier titre, départ/siège, QR et statut, contrôler identité seulement si règle applicable | Non démontré | Billet faux, mauvais trajet, mineur, révocation, absence réseau · Contrôle signé; doublon refusé, état clair |
| P131 | 🔴 À prouver | Embarquement unique après validation; réserve serveur atomique ou partage d'un seul contrôleur offline autorisé avec file anti-rejeu | Non démontré | Deux scanners offline indépendants, copie QR, statut déjà embarqué, transfert de véhicule · Rejeu bloqué au point de contrôle; sans exclusion concurrence prouvée hors-ligne, retenir en attente et contrôle manuel; aucune garantie anti-double universelle sans serveur |
| P132 | 🔴 À prouver | Enregistrer bagage(s), quantité/poids déclaré, règles de franchise et supplément documenté, étiquette et lien billet | Non démontré | Objet interdit, bagage manquant, supplément contesté · Chaîne de garde et étiquette unique, aucune facturation automatique |
| P133 | 🔴 À prouver | Vérifier capacité, manifeste embarqués, véhicule et contrôle avant départ; départ réellement déclaré et relu | Non démontré | Surcapacité, défaut critique, check-in pending · Capacité et liste cohérentes, aucune mise en circulation fictive |
| P134 | 🔴 À prouver | Suivre départ, escales, ETA si source qualifiée et arrivée; recevoir notification retard/annulation/route changée | Non démontré | Aucune donnée GPS, alerte hors-ligne, permission refusée · Statut et horodatage vrais, aucune trace d'autre voyageur |
| P135 | 🟡 Partiel | Reporter départ/remplacer véhicule et replanifier places, traiter droits et informer | Comparaison d’un véhicule envisagé avec les départs locaux. Refus de capacité insuffisante et liste des sièges à déplacer | Approuver la réaffectation côté serveur et préserver les droits des voyageurs sans double attribution |
| P136 | 🔴 À prouver | Modifier date/siège/personne si contrat le permet, comparer différence et conditions, acceptation explicite | Non démontré | Règle expirée, place indisponible, billet consommé · Ancien billet révoqué seulement après nouveau titre validé, lien entre versions |
| P137 | 🟡 Partiel | Annuler réservation ou billet selon règle affichée, libérer place après validation ; calculer éventuel droit remboursement | Libération de groupe et retrait de départ en simulation | Déjà embarqué, délai/frais contestés, partenaire doit décider · Annulation et siège libéré atomiquement; jamais remboursement présumé |
| P138 | 🔴 À prouver | Traiter remboursement autorisé, documenter preuve réelle de paiement et rapprocher | Non démontré | Rejet, partiel, doublon, absence preuve · Aucune transaction réelle déclenchée, remboursement confirmé uniquement sur preuve |
| P139 | 🔴 À prouver | Enregistrer escales et arrivée, descente et relecture, traiter incidents/bagages remis | Non démontré | Retard, arrêt modifié, bagage égaré, réseau perdu · Jalons déclarés/reçus distincts; arrivée jamais extrapolée |
| P140 | 🔴 À prouver | Clôturer départ, passagers réconciliés, recettes guichet/online et écarts, annulations, litiges et bagages | Non démontré | Écart, billet non rapproché, incident ouvert · Rapport vrai et scellement historique; corrections append-only |
| P141 | 🔴 À prouver | Ouvrir réclamation retard, ticket, bagage, accès et droits; suivre traitement | Non démontré | Délai juridique à qualifier, preuve refusée, autre voyageur · Réclamation distincte, décision humaine motivée |
| P142 | 🟡 Partiel | Taux occupation, sièges disponibles/retirés, embarqués, no-show, billet/recette et ponctualité sourcés | Disponibilité et montant simulé par départ | Dénominateur inconnu, paiement contesté ou départ non confirmé · KPI et détails par période/départ, aucune donnée voyageur inutile |

</details>

<details>
<summary>Interfaces et états · 314 points</summary>

Le jaune indique une fonction ou un composant apparenté, sans confirmation visuelle de l’écran complet. Pour chaque ligne, vérifier les droits, les états vide, chargement, erreur et hors ligne, puis joindre les captures FR/EN et la vidéo des gestes applicables.

| ID | Statut | Interface | Parcours liés | Acquis et prochaine action |
| --- | --- | --- | --- | --- |
| S001 | 🔴 À prouver | analytics/costs | P089 | Rendu non prouvé · localiser ou réaliser puis tester |
| S002 | 🔴 À prouver | analytics/dashboard | P101,P105 | Rendu non prouvé · localiser ou réaliser puis tester |
| S003 | 🔴 À prouver | analytics/drilldown | P101,P102,P103,P104 | Rendu non prouvé · localiser ou réaliser puis tester |
| S004 | 🔴 À prouver | analytics/export | P089,P102,P103,P104,P105,P142 | Rendu non prouvé · localiser ou réaliser puis tester |
| S005 | 🔴 À prouver | analytics/fleet | P102 | Rendu non prouvé · localiser ou réaliser puis tester |
| S006 | 🔴 À prouver | analytics/freight | P105 | Rendu non prouvé · localiser ou réaliser puis tester |
| S007 | 🔴 À prouver | analytics/route-margin | P089 | Rendu non prouvé · localiser ou réaliser puis tester |
| S008 | 🔴 À prouver | analytics/sites | P104 | Rendu non prouvé · localiser ou réaliser puis tester |
| S009 | 🔴 À prouver | analytics/sla | P103 | Rendu non prouvé · localiser ou réaliser puis tester |
| S010 | 🟡 Partiel | auth/login | P001,P004 | Fonction apparentée · qualifier le rendu |
| S011 | 🔴 À prouver | auth/organisation | P001 | Rendu non prouvé · localiser ou réaliser puis tester |
| S012 | 🔴 À prouver | auth/recovery | P004 | Rendu non prouvé · localiser ou réaliser puis tester |
| S013 | 🔴 À prouver | auth/review | P001 | Rendu non prouvé · localiser ou réaliser puis tester |
| S014 | 🟡 Partiel | auth/session | P004 | Fonction apparentée · qualifier le rendu |
| S015 | 🔴 À prouver | billing/invoice-detail | P086,P087 | Rendu non prouvé · localiser ou réaliser puis tester |
| S016 | 🔴 À prouver | billing/invoice-edit | P086 | Rendu non prouvé · localiser ou réaliser puis tester |
| S017 | 🔴 À prouver | billing/list | P086 | Rendu non prouvé · localiser ou réaliser puis tester |
| S018 | 🔴 À prouver | billing/payment-record | P087 | Rendu non prouvé · localiser ou réaliser puis tester |
| S019 | 🔴 À prouver | billing/reconcile | P087,P088 | Rendu non prouvé · localiser ou réaliser puis tester |
| S020 | 🔴 À prouver | billing/subcontract | P088 | Rendu non prouvé · localiser ou réaliser puis tester |
| S021 | 🔴 À prouver | billing/subcontract-review | P088 | Rendu non prouvé · localiser ou réaliser puis tester |
| S022 | 🔴 À prouver | cash/collection | P082 | Rendu non prouvé · localiser ou réaliser puis tester |
| S023 | 🔴 À prouver | cash/collection-detail | P082 | Rendu non prouvé · localiser ou réaliser puis tester |
| S024 | 🔴 À prouver | cash/collection-proof | P082 | Rendu non prouvé · localiser ou réaliser puis tester |
| S025 | 🔴 À prouver | cash/handover | P083 | Rendu non prouvé · localiser ou réaliser puis tester |
| S026 | 🔴 À prouver | cash/list | P083 | Rendu non prouvé · localiser ou réaliser puis tester |
| S027 | 🔴 À prouver | cash/reconcile | P083 | Rendu non prouvé · localiser ou réaliser puis tester |
| S028 | 🔴 À prouver | claims/create | P062 | Rendu non prouvé · localiser ou réaliser puis tester |
| S029 | 🔴 À prouver | claims/detail | P062,P065 | Rendu non prouvé · localiser ou réaliser puis tester |
| S030 | 🔴 À prouver | claims/list | P065 | Rendu non prouvé · localiser ou réaliser puis tester |
| S031 | 🔴 À prouver | claims/review | P065 | Rendu non prouvé · localiser ou réaliser puis tester |
| S032 | 🔴 À prouver | clients/detail | P005 | Rendu non prouvé · localiser ou réaliser puis tester |
| S033 | 🔴 À prouver | clients/edit | P005 | Rendu non prouvé · localiser ou réaliser puis tester |
| S034 | 🔴 À prouver | clients/list | P005 | Rendu non prouvé · localiser ou réaliser puis tester |
| S035 | 🔴 À prouver | connectors/detail | P106,P107 | Rendu non prouvé · localiser ou réaliser puis tester |
| S036 | 🔴 À prouver | connectors/event-detail | P108 | Rendu non prouvé · localiser ou réaliser puis tester |
| S037 | 🔴 À prouver | connectors/events | P108 | Rendu non prouvé · localiser ou réaliser puis tester |
| S038 | 🔴 À prouver | connectors/import | P010 | Rendu non prouvé · localiser ou réaliser puis tester |
| S039 | 🔴 À prouver | connectors/list | P106 | Rendu non prouvé · localiser ou réaliser puis tester |
| S040 | 🔴 À prouver | connectors/mapping | P106,P107 | Rendu non prouvé · localiser ou réaliser puis tester |
| S041 | 🔴 À prouver | connectors/preview | P010 | Rendu non prouvé · localiser ou réaliser puis tester |
| S042 | 🔴 À prouver | connectors/review | P108 | Rendu non prouvé · localiser ou réaliser puis tester |
| S043 | 🔴 À prouver | connectors/test | P107 | Rendu non prouvé · localiser ou réaliser puis tester |
| S044 | 🔴 À prouver | contracts/detail | P009 | Rendu non prouvé · localiser ou réaliser puis tester |
| S045 | 🔴 À prouver | contracts/edit | P009 | Rendu non prouvé · localiser ou réaliser puis tester |
| S046 | 🔴 À prouver | contracts/list | P009 | Rendu non prouvé · localiser ou réaliser puis tester |
| S047 | 🔴 À prouver | costs/demurrage | P085 | Rendu non prouvé · localiser ou réaliser puis tester |
| S048 | 🔴 À prouver | costs/detail | P084,P085 | Rendu non prouvé · localiser ou réaliser puis tester |
| S049 | 🔴 À prouver | costs/entry | P084 | Rendu non prouvé · localiser ou réaliser puis tester |
| S050 | 🔴 À prouver | costs/list | P084,P085 | Rendu non prouvé · localiser ou réaliser puis tester |
| S051 | 🔴 À prouver | crew/assignment | P027,P028,P045 | Rendu non prouvé · localiser ou réaliser puis tester |
| S052 | 🔴 À prouver | crew/credentials | P028 | Rendu non prouvé · localiser ou réaliser puis tester |
| S053 | 🔴 À prouver | crew/detail | P027,P028 | Rendu non prouvé · localiser ou réaliser puis tester |
| S054 | 🔴 À prouver | crew/list | P027 | Rendu non prouvé · localiser ou réaliser puis tester |
| S055 | 🔴 À prouver | dispatch/assign | P013,P045 | Rendu non prouvé · localiser ou réaliser puis tester |
| S056 | 🔴 À prouver | dispatch/board | P013,P042 | Rendu non prouvé · localiser ou réaliser puis tester |
| S057 | 🔴 À prouver | dispatch/detail | P042,P043 | Rendu non prouvé · localiser ou réaliser puis tester |
| S058 | 🔴 À prouver | dispatch/express | P013 | Rendu non prouvé · localiser ou réaliser puis tester |
| S059 | 🔴 À prouver | dispatch/filters | P042 | Rendu non prouvé · localiser ou réaliser puis tester |
| S060 | 🔴 À prouver | dispatch/replan | P046 | Rendu non prouvé · localiser ou réaliser puis tester |
| S061 | 🔴 À prouver | documents/access | P092 | Rendu non prouvé · localiser ou réaliser puis tester |
| S062 | 🔴 À prouver | documents/archive | P092 | Rendu non prouvé · localiser ou réaliser puis tester |
| S063 | 🔴 À prouver | documents/detail | P092 | Rendu non prouvé · localiser ou réaliser puis tester |
| S064 | 🔴 À prouver | documents/list | P090,P091 | Rendu non prouvé · localiser ou réaliser puis tester |
| S065 | 🔴 À prouver | documents/manifest | P021 | Rendu non prouvé · localiser ou réaliser puis tester |
| S066 | 🔴 À prouver | documents/preview | P057,P090,P091 | Rendu non prouvé · localiser ou réaliser puis tester |
| S067 | 🔴 À prouver | documents/share | P091 | Rendu non prouvé · localiser ou réaliser puis tester |
| S068 | 🔴 À prouver | documents/waybill | P090 | Rendu non prouvé · localiser ou réaliser puis tester |
| S069 | 🔴 À prouver | driver/arrival | P050,P052 | Rendu non prouvé · localiser ou réaliser puis tester |
| S070 | 🔴 À prouver | driver/checkin | P047 | Rendu non prouvé · localiser ou réaliser puis tester |
| S071 | 🔴 À prouver | driver/close | P058 | Rendu non prouvé · localiser ou réaliser puis tester |
| S072 | 🔴 À prouver | driver/depart | P049 | Rendu non prouvé · localiser ou réaliser puis tester |
| S073 | 🔴 À prouver | driver/document-pickup | P057 | Rendu non prouvé · localiser ou réaliser puis tester |
| S074 | 🔴 À prouver | driver/failure | P055 | Rendu non prouvé · localiser ou réaliser puis tester |
| S075 | 🔴 À prouver | driver/location-control | P051 | Rendu non prouvé · localiser ou réaliser puis tester |
| S076 | 🔴 À prouver | driver/location-event | P051 | Rendu non prouvé · localiser ou réaliser puis tester |
| S077 | 🔴 À prouver | driver/mission | P047,P049,P058,P094 | Rendu non prouvé · localiser ou réaliser puis tester |
| S078 | 🔴 À prouver | driver/navigation | P050 | Rendu non prouvé · localiser ou réaliser puis tester |
| S079 | 🔴 À prouver | driver/partial | P054 | Rendu non prouvé · localiser ou réaliser puis tester |
| S080 | 🔴 À prouver | driver/proof | P053,P054 | Rendu non prouvé · localiser ou réaliser puis tester |
| S081 | 🔴 À prouver | driver/proof-review | P048,P053,P054 | Rendu non prouvé · localiser ou réaliser puis tester |
| S082 | 🔴 À prouver | driver/stop | P049,P050,P052,P053,P055,P056,P057 | Rendu non prouvé · localiser ou réaliser puis tester |
| S083 | 🔴 À prouver | driver/stop-wait | P052 | Rendu non prouvé · localiser ou réaliser puis tester |
| S084 | 🔴 À prouver | driver/summary | P058 | Rendu non prouvé · localiser ou réaliser puis tester |
| S085 | 🔴 À prouver | driver/today | P047,P097 | Rendu non prouvé · localiser ou réaliser puis tester |
| S086 | 🔴 À prouver | fleet/calendar | P026,P031 | Rendu non prouvé · localiser ou réaliser puis tester |
| S087 | 🔴 À prouver | fleet/checklist | P029 | Rendu non prouvé · localiser ou réaliser puis tester |
| S088 | 🔴 À prouver | fleet/checklist-result | P029 | Rendu non prouvé · localiser ou réaliser puis tester |
| S089 | 🔴 À prouver | fleet/document-detail | P025 | Rendu non prouvé · localiser ou réaliser puis tester |
| S090 | 🔴 À prouver | fleet/documents | P025 | Rendu non prouvé · localiser ou réaliser puis tester |
| S091 | 🔴 À prouver | fleet/equipment-detail | P032,P033 | Rendu non prouvé · localiser ou réaliser puis tester |
| S092 | 🔴 À prouver | fleet/list | P024 | Rendu non prouvé · localiser ou réaliser puis tester |
| S093 | 🔴 À prouver | fleet/odometer | P030 | Rendu non prouvé · localiser ou réaliser puis tester |
| S094 | 🔴 À prouver | fleet/odometer-review | P030 | Rendu non prouvé · localiser ou réaliser puis tester |
| S095 | 🔴 À prouver | fleet/reservation | P026 | Rendu non prouvé · localiser ou réaliser puis tester |
| S096 | 🔴 À prouver | fleet/status-review | P031 | Rendu non prouvé · localiser ou réaliser puis tester |
| S097 | 🔴 À prouver | fleet/tires | P032 | Rendu non prouvé · localiser ou réaliser puis tester |
| S098 | 🔴 À prouver | fleet/vehicle-detail | P024,P025,P026,P029,P030,P031,P032 | Rendu non prouvé · localiser ou réaliser puis tester |
| S099 | 🔴 À prouver | fleet/vehicle-edit | P024 | Rendu non prouvé · localiser ou réaliser puis tester |
| S100 | 🔴 À prouver | freight/corridor | P014 | Rendu non prouvé · localiser ou réaliser puis tester |
| S101 | 🔴 À prouver | freight/detail | P014 | Rendu non prouvé · localiser ou réaliser puis tester |
| S102 | 🔴 À prouver | freight/list | P014 | Rendu non prouvé · localiser ou réaliser puis tester |
| S103 | 🔴 À prouver | fuel/anomaly | P041 | Rendu non prouvé · localiser ou réaliser puis tester |
| S104 | 🔴 À prouver | fuel/approval | P038,P041 | Rendu non prouvé · localiser ou réaliser puis tester |
| S105 | 🔴 À prouver | fuel/detail | P039,P040 | Rendu non prouvé · localiser ou réaliser puis tester |
| S106 | 🔴 À prouver | fuel/entry | P039 | Rendu non prouvé · localiser ou réaliser puis tester |
| S107 | 🔴 À prouver | fuel/list | P038 | Rendu non prouvé · localiser ou réaliser puis tester |
| S108 | 🔴 À prouver | fuel/receipt | P039 | Rendu non prouvé · localiser ou réaliser puis tester |
| S109 | 🔴 À prouver | fuel/reconcile | P040 | Rendu non prouvé · localiser ou réaliser puis tester |
| S110 | 🔴 À prouver | fuel/report | P040,P041 | Rendu non prouvé · localiser ou réaliser puis tester |
| S111 | 🔴 À prouver | fuel/request | P038 | Rendu non prouvé · localiser ou réaliser puis tester |
| S112 | 🔴 À prouver | home/today | P101 | Rendu non prouvé · localiser ou réaliser puis tester |
| S113 | 🔴 À prouver | incidents/create | P063 | Rendu non prouvé · localiser ou réaliser puis tester |
| S114 | 🔴 À prouver | incidents/detail | P063,P064 | Rendu non prouvé · localiser ou réaliser puis tester |
| S115 | 🔴 À prouver | incidents/list | P063 | Rendu non prouvé · localiser ou réaliser puis tester |
| S116 | 🔴 À prouver | incidents/resolution | P064 | Rendu non prouvé · localiser ou réaliser puis tester |
| S117 | 🔴 À prouver | incidents/triage | P064 | Rendu non prouvé · localiser ou réaliser puis tester |
| S118 | 🔴 À prouver | international/archive | P081 | Rendu non prouvé · localiser ou réaliser puis tester |
| S119 | 🔴 À prouver | international/authority-handoff | P073,P077 | Rendu non prouvé · localiser ou réaliser puis tester |
| S120 | 🔴 À prouver | international/border-checklist | P073 | Rendu non prouvé · localiser ou réaliser puis tester |
| S121 | 🔴 À prouver | international/cargo | P069 | Rendu non prouvé · localiser ou réaliser puis tester |
| S122 | 🔴 À prouver | international/checklist | P069 | Rendu non prouvé · localiser ou réaliser puis tester |
| S123 | 🔴 À prouver | international/classification | P069 | Rendu non prouvé · localiser ou réaliser puis tester |
| S124 | 🔴 À prouver | international/client-detail | P080 | Rendu non prouvé · localiser ou réaliser puis tester |
| S125 | 🔴 À prouver | international/close | P081 | Rendu non prouvé · localiser ou réaliser puis tester |
| S126 | 🔴 À prouver | international/consolidation | P071 | Rendu non prouvé · localiser ou réaliser puis tester |
| S127 | 🔴 À prouver | international/container-detail | P071 | Rendu non prouvé · localiser ou réaliser puis tester |
| S128 | 🔴 À prouver | international/containers | P071 | Rendu non prouvé · localiser ou réaliser puis tester |
| S129 | 🔴 À prouver | international/contract-review | P068 | Rendu non prouvé · localiser ou réaliser puis tester |
| S130 | 🔴 À prouver | international/costs | P075,P076 | Rendu non prouvé · localiser ou réaliser puis tester |
| S131 | 🔴 À prouver | international/custody-transfer | P074 | Rendu non prouvé · localiser ou réaliser puis tester |
| S132 | 🔴 À prouver | international/customs-file | P073 | Rendu non prouvé · localiser ou réaliser puis tester |
| S133 | 🔴 À prouver | international/demurrage | P076 | Rendu non prouvé · localiser ou réaliser puis tester |
| S134 | 🔴 À prouver | international/document-edit | P070 | Rendu non prouvé · localiser ou réaliser puis tester |
| S135 | 🔴 À prouver | international/document-review | P070 | Rendu non prouvé · localiser ou réaliser puis tester |
| S136 | 🔴 À prouver | international/documents | P070 | Rendu non prouvé · localiser ou réaliser puis tester |
| S137 | 🔴 À prouver | international/duty-estimate | P075 | Rendu non prouvé · localiser ou réaliser puis tester |
| S138 | 🔴 À prouver | international/exception | P078,P079 | Rendu non prouvé · localiser ou réaliser puis tester |
| S139 | 🔴 À prouver | international/file | P066,P067,P068,P081 | Rendu non prouvé · localiser ou réaliser puis tester |
| S140 | 🔴 À prouver | international/home | P066 | Rendu non prouvé · localiser ou réaliser puis tester |
| S141 | 🔴 À prouver | international/incoterms | P068 | Rendu non prouvé · localiser ou réaliser puis tester |
| S142 | 🔴 À prouver | international/leg-detail | P067,P074 | Rendu non prouvé · localiser ou réaliser puis tester |
| S143 | 🔴 À prouver | international/leg-review | P074 | Rendu non prouvé · localiser ou réaliser puis tester |
| S144 | 🔴 À prouver | international/legs | P067,P072 | Rendu non prouvé · localiser ou réaliser puis tester |
| S145 | 🔴 À prouver | international/milestones | P072 | Rendu non prouvé · localiser ou réaliser puis tester |
| S146 | 🔴 À prouver | international/mode-selector | P066 | Rendu non prouvé · localiser ou réaliser puis tester |
| S147 | 🔴 À prouver | international/partner-scope | P077 | Rendu non prouvé · localiser ou réaliser puis tester |
| S148 | 🔴 À prouver | international/partners | P077 | Rendu non prouvé · localiser ou réaliser puis tester |
| S149 | 🔴 À prouver | international/reconcile | P075,P076 | Rendu non prouvé · localiser ou réaliser puis tester |
| S150 | 🔴 À prouver | international/replan | P079 | Rendu non prouvé · localiser ou réaliser puis tester |
| S151 | 🔴 À prouver | international/special | P078 | Rendu non prouvé · localiser ou réaliser puis tester |
| S152 | 🔴 À prouver | international/temperature-log | P078 | Rendu non prouvé · localiser ou réaliser puis tester |
| S153 | 🔴 À prouver | international/timeline | P072,P079,P080 | Rendu non prouvé · localiser ou réaliser puis tester |
| S154 | 🔴 À prouver | maintenance/approval | P037 | Rendu non prouvé · localiser ou réaliser puis tester |
| S155 | 🔴 À prouver | maintenance/detail | P034,P035 | Rendu non prouvé · localiser ou réaliser puis tester |
| S156 | 🔴 À prouver | maintenance/history | P037 | Rendu non prouvé · localiser ou réaliser puis tester |
| S157 | 🔴 À prouver | maintenance/list | P034 | Rendu non prouvé · localiser ou réaliser puis tester |
| S158 | 🔴 À prouver | maintenance/part-detail | P036 | Rendu non prouvé · localiser ou réaliser puis tester |
| S159 | 🔴 À prouver | maintenance/parts | P036 | Rendu non prouvé · localiser ou réaliser puis tester |
| S160 | 🔴 À prouver | maintenance/plan | P034 | Rendu non prouvé · localiser ou réaliser puis tester |
| S161 | 🔴 À prouver | maintenance/work-order | P035,P036 | Rendu non prouvé · localiser ou réaliser puis tester |
| S162 | 🔴 À prouver | maintenance/work-result | P035,P037 | Rendu non prouvé · localiser ou réaliser puis tester |
| S163 | 🔴 À prouver | my-naxa/logistics/access | P114 | Rendu non prouvé · localiser ou réaliser puis tester |
| S164 | 🔴 À prouver | my-naxa/logistics/audit | P117 | Rendu non prouvé · localiser ou réaliser puis tester |
| S165 | 🔴 À prouver | my-naxa/logistics/commercial | P116 | Rendu non prouvé · localiser ou réaliser puis tester |
| S166 | 🔴 À prouver | my-naxa/logistics/dossier | P116 | Rendu non prouvé · localiser ou réaliser puis tester |
| S167 | 🔴 À prouver | my-naxa/logistics/operations | P117 | Rendu non prouvé · localiser ou réaliser puis tester |
| S168 | 🔴 À prouver | my-naxa/logistics/organisation-detail | P114 | Rendu non prouvé · localiser ou réaliser puis tester |
| S169 | 🔴 À prouver | my-naxa/logistics/organisations | P114 | Rendu non prouvé · localiser ou réaliser puis tester |
| S170 | 🔴 À prouver | my-naxa/logistics/reconcile | P115 | Rendu non prouvé · localiser ou réaliser puis tester |
| S171 | 🔴 À prouver | my-naxa/logistics/service-detail | P117 | Rendu non prouvé · localiser ou réaliser puis tester |
| S172 | 🔴 À prouver | my-naxa/logistics/subscription-detail | P115 | Rendu non prouvé · localiser ou réaliser puis tester |
| S173 | 🔴 À prouver | my-naxa/logistics/subscriptions | P115 | Rendu non prouvé · localiser ou réaliser puis tester |
| S174 | 🔴 À prouver | my-naxa/logistics/ticket | P116 | Rendu non prouvé · localiser ou réaliser puis tester |
| S175 | 🟡 Partiel | offline/conflict-detail | P099 | Correction tactile validée après interruption. Restent la revue des conflits antérieurs et les changements de site. |
| S176 | 🟡 Partiel | offline/conflicts | P099 | Nombre de dossiers en conflit et avertissement sur chaque départ concerné. Reste la file dédiée et sa validation tactile. |
| S177 | 🟡 Partiel | offline/event-detail | P098 | Fonction apparentée · qualifier le rendu |
| S178 | 🔴 À prouver | offline/pack | P097 | Rendu non prouvé · localiser ou réaliser puis tester |
| S179 | 🟡 Partiel | offline/queue | P098 | Fonction apparentée · qualifier le rendu |
| S180 | 🔴 À prouver | offline/resolution | P099 | Rendu non prouvé · localiser ou réaliser puis tester |
| S181 | 🟡 Partiel | offline/retry | P098 | Fonction apparentée · qualifier le rendu |
| S182 | 🟡 Partiel | offline/status | P097,P100 | Fonction apparentée · qualifier le rendu |
| S183 | 🔴 À prouver | org/device-detail | P100 | Rendu non prouvé · localiser ou réaliser puis tester |
| S184 | 🔴 À prouver | org/devices | P100 | Rendu non prouvé · localiser ou réaliser puis tester |
| S185 | 🔴 À prouver | org/invite | P003 | Rendu non prouvé · localiser ou réaliser puis tester |
| S186 | 🔴 À prouver | org/site-detail | P002 | Rendu non prouvé · localiser ou réaliser puis tester |
| S187 | 🔴 À prouver | org/site-edit | P002 | Rendu non prouvé · localiser ou réaliser puis tester |
| S188 | 🔴 À prouver | org/sites | P002 | Rendu non prouvé · localiser ou réaliser puis tester |
| S189 | 🔴 À prouver | org/user-detail | P003 | Rendu non prouvé · localiser ou réaliser puis tester |
| S190 | 🔴 À prouver | org/users | P003 | Rendu non prouvé · localiser ou réaliser puis tester |
| S191 | 🔴 À prouver | packages/detail | P019 | Rendu non prouvé · localiser ou réaliser puis tester |
| S192 | 🔴 À prouver | packages/label | P019 | Rendu non prouvé · localiser ou réaliser puis tester |
| S193 | 🔴 À prouver | packages/list | P019 | Rendu non prouvé · localiser ou réaliser puis tester |
| S194 | 🔴 À prouver | partners/accept | P094 | Rendu non prouvé · localiser ou réaliser puis tester |
| S195 | 🔴 À prouver | partners/assignment | P093 | Rendu non prouvé · localiser ou réaliser puis tester |
| S196 | 🔴 À prouver | partners/detail | P093,P095 | Rendu non prouvé · localiser ou réaliser puis tester |
| S197 | 🔴 À prouver | partners/list | P093,P096 | Rendu non prouvé · localiser ou réaliser puis tester |
| S198 | 🔴 À prouver | partners/mission | P094 | Rendu non prouvé · localiser ou réaliser puis tester |
| S199 | 🔴 À prouver | partners/performance | P095 | Rendu non prouvé · localiser ou réaliser puis tester |
| S200 | 🔴 À prouver | partners/quotes | P096 | Rendu non prouvé · localiser ou réaliser puis tester |
| S201 | 🔴 À prouver | partners/review | P095,P096 | Rendu non prouvé · localiser ou réaliser puis tester |
| S202 | 🔴 À prouver | pickup/check | P048 | Rendu non prouvé · localiser ou réaliser puis tester |
| S203 | 🟡 Partiel | pickup/detail | P012,P048 | Fonction apparentée · qualifier le rendu |
| S204 | 🟡 Partiel | pickup/request | P012 | Fonction apparentée · qualifier le rendu |
| S205 | 🟡 Partiel | pickup/windows | P012 | Fonction apparentée · qualifier le rendu |
| S206 | 🔴 À prouver | portal/order-detail | P061 | Rendu non prouvé · localiser ou réaliser puis tester |
| S207 | 🔴 À prouver | portal/orders | P061 | Rendu non prouvé · localiser ou réaliser puis tester |
| S208 | 🔴 À prouver | portal/proof | P060,P062,P080 | Rendu non prouvé · localiser ou réaliser puis tester |
| S209 | 🔴 À prouver | portal/search | P060 | Rendu non prouvé · localiser ou réaliser puis tester |
| S210 | 🔴 À prouver | portal/shipment | P060,P061 | Rendu non prouvé · localiser ou réaliser puis tester |
| S211 | 🔴 À prouver | quotes/accept | P008 | Rendu non prouvé · localiser ou réaliser puis tester |
| S212 | 🟡 Partiel | quotes/detail | P007,P008 | Fonction apparentée · qualifier le rendu |
| S213 | 🟡 Partiel | quotes/edit | P007 | Fonction apparentée · qualifier le rendu |
| S214 | 🟡 Partiel | quotes/list | P007 | Fonction apparentée · qualifier le rendu |
| S215 | 🔴 À prouver | returns/detail | P016,P023,P055,P056 | Rendu non prouvé · localiser ou réaliser puis tester |
| S216 | 🔴 À prouver | returns/handover | P016 | Rendu non prouvé · localiser ou réaliser puis tester |
| S217 | 🔴 À prouver | returns/list | P016 | Rendu non prouvé · localiser ou réaliser puis tester |
| S218 | 🔴 À prouver | routes/builder | P043,P044 | Rendu non prouvé · localiser ou réaliser puis tester |
| S219 | 🔴 À prouver | routes/detail | P043,P044,P045,P046 | Rendu non prouvé · localiser ou réaliser puis tester |
| S220 | 🔴 À prouver | routes/estimate | P044 | Rendu non prouvé · localiser ou réaliser puis tester |
| S221 | 🔴 À prouver | routes/retry-stop | P056 | Rendu non prouvé · localiser ou réaliser puis tester |
| S222 | 🔴 À prouver | services/catalog | P011 | Rendu non prouvé · localiser ou réaliser puis tester |
| S223 | 🔴 À prouver | services/detail | P011 | Rendu non prouvé · localiser ou réaliser puis tester |
| S224 | 🔴 À prouver | services/service-edit | P011 | Rendu non prouvé · localiser ou réaliser puis tester |
| S225 | 🔴 À prouver | shipments/cancel | P023 | Rendu non prouvé · localiser ou réaliser puis tester |
| S226 | 🟡 Partiel | shipments/detail | P006,P008,P010,P018,P023 | Fonction apparentée · qualifier le rendu |
| S227 | 🔴 À prouver | shipments/edit | P018 | Rendu non prouvé · localiser ou réaliser puis tester |
| S228 | 🟡 Partiel | shipments/list | P006,P018 | Fonction apparentée · qualifier le rendu |
| S229 | 🟡 Partiel | shipments/request | P006 | Fonction apparentée · qualifier le rendu |
| S230 | 🔴 À prouver | space/billing | P112 | Rendu non prouvé · localiser ou réaliser puis tester |
| S231 | 🔴 À prouver | space/home | P109 | Rendu non prouvé · localiser ou réaliser puis tester |
| S232 | 🔴 À prouver | space/notification-detail | P110 | Rendu non prouvé · localiser ou réaliser puis tester |
| S233 | 🔴 À prouver | space/notifications | P110 | Rendu non prouvé · localiser ou réaliser puis tester |
| S234 | 🔴 À prouver | space/plans | P112 | Rendu non prouvé · localiser ou réaliser puis tester |
| S235 | 🔴 À prouver | space/preferences | P109,P110 | Rendu non prouvé · localiser ou réaliser puis tester |
| S236 | 🔴 À prouver | space/privacy | P111 | Rendu non prouvé · localiser ou réaliser puis tester |
| S237 | 🔴 À prouver | space/profile | P109 | Rendu non prouvé · localiser ou réaliser puis tester |
| S238 | 🔴 À prouver | space/session | P111 | Rendu non prouvé · localiser ou réaliser puis tester |
| S239 | 🔴 À prouver | space/subscription | P112 | Rendu non prouvé · localiser ou réaliser puis tester |
| S240 | 🔴 À prouver | space/support | P111 | Rendu non prouvé · localiser ou réaliser puis tester |
| S241 | 🔴 À prouver | space/update | P113 | Rendu non prouvé · localiser ou réaliser puis tester |
| S242 | 🔴 À prouver | space/update-download | P113 | Rendu non prouvé · localiser ou réaliser puis tester |
| S243 | 🔴 À prouver | space/update-result | P113 | Rendu non prouvé · localiser ou réaliser puis tester |
| S244 | 🔴 À prouver | special/conditions | P017 | Rendu non prouvé · localiser ou réaliser puis tester |
| S245 | 🔴 À prouver | special/evidence | P017 | Rendu non prouvé · localiser ou réaliser puis tester |
| S246 | 🔴 À prouver | special/list | P017 | Rendu non prouvé · localiser ou réaliser puis tester |
| S247 | 🔴 À prouver | tracking/detail | P033,P051,P059 | Rendu non prouvé · localiser ou réaliser puis tester |
| S248 | 🔴 À prouver | tracking/list | P059 | Rendu non prouvé · localiser ou réaliser puis tester |
| S249 | 🔴 À prouver | tracking/provider-status | P033 | Rendu non prouvé · localiser ou réaliser puis tester |
| S250 | 🔴 À prouver | tracking/timeline | P059 | Rendu non prouvé · localiser ou réaliser puis tester |
| S251 | 🔴 À prouver | warehouse/intake | P020 | Rendu non prouvé · localiser ou réaliser puis tester |
| S252 | 🔴 À prouver | warehouse/intake-detail | P020,P022 | Rendu non prouvé · localiser ou réaliser puis tester |
| S253 | 🔴 À prouver | warehouse/load | P021 | Rendu non prouvé · localiser ou réaliser puis tester |
| S254 | 🔴 À prouver | warehouse/load-check | P021 | Rendu non prouvé · localiser ou réaliser puis tester |
| S255 | 🔴 À prouver | warehouse/location-detail | P015 | Rendu non prouvé · localiser ou réaliser puis tester |
| S256 | 🔴 À prouver | warehouse/locations | P015 | Rendu non prouvé · localiser ou réaliser puis tester |
| S257 | 🔴 À prouver | warehouse/move | P015 | Rendu non prouvé · localiser ou réaliser puis tester |
| S258 | 🔴 À prouver | warehouse/scan | P020 | Rendu non prouvé · localiser ou réaliser puis tester |
| S259 | 🔴 À prouver | warehouse/transfer | P022 | Rendu non prouvé · localiser ou réaliser puis tester |
| S260 | 🔴 À prouver | warehouse/transfer-check | P022 | Rendu non prouvé · localiser ou réaliser puis tester |
| S261 | 🔴 À prouver | voyageurs/home | P118 | Rendu non prouvé · localiser ou réaliser puis tester |
| S262 | 🔴 À prouver | voyageurs/lines | P118 | Rendu non prouvé · localiser ou réaliser puis tester |
| S263 | 🔴 À prouver | voyageurs/line-edit | P118,P120 | Rendu non prouvé · localiser ou réaliser puis tester |
| S264 | 🔴 À prouver | voyageurs/stations | P119 | Rendu non prouvé · localiser ou réaliser puis tester |
| S265 | 🔴 À prouver | voyageurs/station-detail | P119 | Rendu non prouvé · localiser ou réaliser puis tester |
| S266 | 🔴 À prouver | voyageurs/station-edit | P119 | Rendu non prouvé · localiser ou réaliser puis tester |
| S267 | 🟡 Partiel | voyageurs/departures | P120 | Fonction apparentée · qualifier le rendu |
| S268 | 🟡 Partiel | voyageurs/departure-detail | P120,P123,P124,P135 | Vérification de la capacité et liste des sièges à déplacer. Reste le changement approuvé. |
| S269 | 🔴 À prouver | voyageurs/vehicles | P121 | Rendu non prouvé · localiser ou réaliser puis tester |
| S270 | 🟡 Partiel | voyageurs/seatplan | P121 | Fonction apparentée · qualifier le rendu |
| S271 | 🔴 À prouver | voyageurs/seatplan-review | P121 | Rendu non prouvé · localiser ou réaliser puis tester |
| S272 | 🟡 Partiel | voyageurs/fares | P122 | Fonction apparentée · qualifier le rendu |
| S273 | 🔴 À prouver | voyageurs/fare-edit | P122 | Rendu non prouvé · localiser ou réaliser puis tester |
| S274 | 🔴 À prouver | voyageurs/fare-review | P122 | Rendu non prouvé · localiser ou réaliser puis tester |
| S275 | 🟡 Partiel | voyageurs/search | P123 | Fonction apparentée · qualifier le rendu |
| S276 | 🟡 Partiel | voyageurs/results | P123 | Fonction apparentée · qualifier le rendu |
| S277 | 🟡 Partiel | voyageurs/seat-select | P124 | Sélection et décompte de sièges sur émulateur. Reste le parcours client. |
| S278 | 🟡 Partiel | voyageurs/reservation | P124,P125 | Verrou temporaire et correction tactile. Reste la relecture d’une réservation sur le nouveau véhicule. |
| S279 | 🟡 Partiel | voyageurs/passengers | P125 | Fonction apparentée · qualifier le rendu |
| S280 | 🟡 Partiel | voyageurs/booking-summary | P125,P126 | Groupe, places et prix simulé présentés avant enregistrement. Restent les conditions et le parcours de paiement. |
| S281 | 🔴 À prouver | voyageurs/payment-status | P126 | Rendu non prouvé · localiser ou réaliser puis tester |
| S282 | 🔴 À prouver | voyageurs/booking-detail | P126,P127,P129,P136,P137 | Rendu non prouvé · localiser ou réaliser puis tester |
| S283 | 🔴 À prouver | voyageurs/ticket-issue | P127,P129 | Rendu non prouvé · localiser ou réaliser puis tester |
| S284 | 🔴 À prouver | voyageurs/ticket-detail | P127,P128 | Rendu non prouvé · localiser ou réaliser puis tester |
| S285 | 🔴 À prouver | voyageurs/my-bookings | P128,P141 | Rendu non prouvé · localiser ou réaliser puis tester |
| S286 | 🔴 À prouver | voyageurs/ticket-offline | P128 | Rendu non prouvé · localiser ou réaliser puis tester |
| S287 | 🔴 À prouver | voyageurs/walk-in | P129 | Rendu non prouvé · localiser ou réaliser puis tester |
| S288 | 🔴 À prouver | voyageurs/checkin-list | P130 | Rendu non prouvé · localiser ou réaliser puis tester |
| S289 | 🔴 À prouver | voyageurs/checkin | P130,P131 | Rendu non prouvé · localiser ou réaliser puis tester |
| S290 | 🔴 À prouver | voyageurs/manifest | P130,P133,P135 | Rendu non prouvé · localiser ou réaliser puis tester |
| S291 | 🔴 À prouver | voyageurs/boarding-scan | P131 | Rendu non prouvé · localiser ou réaliser puis tester |
| S292 | 🔴 À prouver | voyageurs/boarding-review | P131 | Rendu non prouvé · localiser ou réaliser puis tester |
| S293 | 🔴 À prouver | voyageurs/baggage-list | P132 | Rendu non prouvé · localiser ou réaliser puis tester |
| S294 | 🔴 À prouver | voyageurs/baggage-check | P132 | Rendu non prouvé · localiser ou réaliser puis tester |
| S295 | 🔴 À prouver | voyageurs/baggage-tag | P132 | Rendu non prouvé · localiser ou réaliser puis tester |
| S296 | 🔴 À prouver | voyageurs/departure-check | P133 | Rendu non prouvé · localiser ou réaliser puis tester |
| S297 | 🔴 À prouver | voyageurs/run | P133,P134,P139 | Rendu non prouvé · localiser ou réaliser puis tester |
| S298 | 🔴 À prouver | voyageurs/run-status | P134 | Rendu non prouvé · localiser ou réaliser puis tester |
| S299 | 🔴 À prouver | voyageurs/notifications | P134 | Rendu non prouvé · localiser ou réaliser puis tester |
| S300 | 🟡 Partiel | voyageurs/replan | P135 | Préparation du remplacement depuis la fiche. Qualifier la replanification confirmée. |
| S301 | 🔴 À prouver | voyageurs/change-request | P136 | Rendu non prouvé · localiser ou réaliser puis tester |
| S302 | 🔴 À prouver | voyageurs/change-review | P136 | Rendu non prouvé · localiser ou réaliser puis tester |
| S303 | 🔴 À prouver | voyageurs/cancel-request | P137 | Rendu non prouvé · localiser ou réaliser puis tester |
| S304 | 🔴 À prouver | voyageurs/cancel-review | P137 | Rendu non prouvé · localiser ou réaliser puis tester |
| S305 | 🔴 À prouver | voyageurs/refunds | P138 | Rendu non prouvé · localiser ou réaliser puis tester |
| S306 | 🔴 À prouver | voyageurs/refund-detail | P138 | Rendu non prouvé · localiser ou réaliser puis tester |
| S307 | 🔴 À prouver | voyageurs/refund-reconcile | P138 | Rendu non prouvé · localiser ou réaliser puis tester |
| S308 | 🔴 À prouver | voyageurs/stops | P139 | Rendu non prouvé · localiser ou réaliser puis tester |
| S309 | 🔴 À prouver | voyageurs/arrival | P139,P140 | Rendu non prouvé · localiser ou réaliser puis tester |
| S310 | 🔴 À prouver | voyageurs/run-close | P140 | Rendu non prouvé · localiser ou réaliser puis tester |
| S311 | 🔴 À prouver | voyageurs/run-report | P140,P142 | Rendu non prouvé · localiser ou réaliser puis tester |
| S312 | 🔴 À prouver | voyageurs/complaint | P141 | Rendu non prouvé · localiser ou réaliser puis tester |
| S313 | 🔴 À prouver | voyageurs/complaint-detail | P141 | Rendu non prouvé · localiser ou réaliser puis tester |
| S314 | 🔴 À prouver | voyageurs/analytics | P142 | Rendu non prouvé · localiser ou réaliser puis tester |

</details>

## Historique conservé

### Stabilisation des écrans de saisie

La [première campagne 0.13](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51744818902) a relevé un conflit lors du calcul de la mise en page Compose. Le candidat retenu reprend le défilement sur le fil principal Android après les lectures de stockage. Le test attend l’enregistrement local et interagit avec chaque champ à sa position dans la liste. Une campagne réussie documente ce scénario sur un émulateur. Il reste à observer sa stabilité sur plusieurs appareils et lors des interruptions réseau.

La [vérification intermédiaire](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51745727398) a montré qu’atteindre le récapitulatif ne rendait pas toujours visible le bouton sous le clavier. Le test fait désormais défiler le formulaire jusqu’au bouton et vérifie sa visibilité avant de l’utiliser.

## Historique BULK 12 · Saisie connectée

[Candidat Android 0.12](https://github.com/kenzimayaka-glitch/NAXA/commit/db142e0b60c8c45d2436090f0cc361f36aad0b22) · [Campagne](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51744011283). Les trois contrôles ont réussi avec onze tests instrumentés. La version suivante ajoute l’essai de correction entre deux comptes.

## Historique BULK 11 · qualification sur GitHub Actions

Le [candidat Android 0.11 c440acd2](https://github.com/kenzimayaka-glitch/NAXA/commit/c440acd2995b7684fff56b1774d694de164f70a9) a été relancé sans changement de code. Les trois tâches ont réussi après le blocage initial avant démarrage. La première relance de l’émulateur a rencontré un conflit sur le port 54322. Seule cette tâche a été redemandée après le succès des deux autres. Le commit de continuité qui suit ne change pas le candidat.

[Campagne GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51725608428) · [Archive de débogage](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51725608428/artifacts/17825658276) · [Rapport Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51725608428/artifacts/17825687549). Les artefacts peuvent expirer.

### Ce que les preuves couvrent

- Compilation et tests unitaires Android. Les trois filtres intégrés sont « Disponibles », « Complets », « Retirés ».
- Dix tests instrumentés sous Android 15, dont la session isolée, la reprise, la navigation vers une fiche et le journal métier. Le scénario de synchronisation construit 4 opérations par code, les transmet, les relit, les rejoue puis vérifie le refus d’une modification divergente.
- Supabase temporaire sur les machines GitHub. Les tests ciblent notamment l’ordre, l’isolation entre utilisateurs, les doublons et la révocation. La migration 004_book.sql est qualifiée uniquement dans cet environnement.
- L’APK téléchargeable reste une démonstration locale. L’interface connectée utilise une configuration éphémère dans la tâche de recette. Aucun déploiement permanent.



Le tableau ci-dessus prévaut sur les anciens statuts et les consignes de relance antérieures.

<details>
<summary>Réserves et notes des passes précédentes</summary>

### Reste à faire pour la validation intégrale

Le registre recense 142 parcours et 314 surfaces. Ce sont des objectifs de couverture. Les groupes ci-dessous incluent des fonctions partielles et des validations encore à produire. Les résultats automatisés ne prouvent pas chaque variante par rôle ou chaque écran.

| Parcours | Domaine | Réserve à fermer |
|---|---|---|
| P001–P023 | Commandes et colis | Qualifier les droits par agence, les services, tarifs, taxes, acceptations et contrats. Réserver un créneau réel et gérer collecte, messagerie, fret, transit et retours. |
| P024–P046 | Flotte et affectations | Contrôler disponibilité, capacité, documents, maintenance et carburant. Empêcher les doubles affectations de véhicule et de conducteur. |
| P047–P065 | Exécution et suivi | Vérifier prises en charge, scans, preuves de livraison, livraisons partielles, incidents et suivi avec consentement et reprise hors ligne. |
| P066–P081 | International | Qualifier dossiers multimodaux, corridors, transit, documents douaniers et pièces par étape. Tester les contraintes de froid et de stockage pertinentes. |
| P082–P117 | Gestion et intégrations | Rapprocher frais, encaissements et preuves, gérer les partenaires et documents, qualifier conflits, cache privé, indicateurs, intégrations et My NAXA. |
| P118–P129 | Voyageurs et vente | Partager l’inventaire entre clients et guichets, verrouiller les sièges avec expiration serveur, tester les réservations concurrentes, les classes, l’accessibilité et le paiement vérifié avant émission du billet signé. |
| P130–P142 | Embarquement et clôture | Contrôler le QR et l’embarquement unique, les bagages, le manifeste, les reports, annulations, remboursements, réclamations et la réconciliation de fin de voyage. |

### Critères transversaux de sortie

1. Relier chaque parcours et surface à une preuve sur le même candidat. Contrôler rôle autorisé et refusé, site, saisie, relecture, absence de doublon, erreur, conflit et retour.
2. Vérifier les filtres par interactions réelles, puis comparer les captures et mouvements aux références du dépôt et du stockage. Couvrir langues, mode sombre, texte agrandi, TalkBack, rotation, retour prédictif et mouvement réduit.
3. Tester plusieurs appareils et comptes concurrents, coupure réseau, arrêt complet et redémarrage, révocation pendant un envoi et restauration. La file des brouillons et le journal métier ont des mécanismes différents. Vérifier la reprise du journal hors de son écran.
4. Préparer les migrations et la restauration permanentes, les contrôles métier et le suivi d’exploitation. Qualifier la signature, l’installation et la mise à jour sur téléphone physique avant diffusion. Conserver les recettes sur GitHub Actions et Supabase isolé jusqu’à instruction contraire.

Les bilans précédents restent ci-dessous pour la traçabilité. Leurs réserves de transmission du journal sont partiellement levées par la campagne ci-dessus.

## Historique BULK 10 · Départs routiers

[Branche work/naxa-logistics](https://github.com/kenzimayaka-glitch/NAXA/tree/work/naxa-logistics) · [candidat 0.10 68c14db0](https://github.com/kenzimayaka-glitch/NAXA/commit/68c14db02704b8b775da5399725cceb4cf5f01ab) · [continuité précédente](https://github.com/kenzimayaka-glitch/NAXA/commit/5208473b22ddc9814f6fa4ef3ed6e40b6a3871f4). Le commit documentaire suivant conserve le code testé.

### Fonctions ajoutées

Depuis l’accueil ou le tiroir, ouvrir « Départs routiers ». Créer un dossier par « Départ », vérifier les valeurs calculées puis enregistrer localement. Rechercher le dossier, ouvrir sa fiche et toucher une ligne pour lire ses valeurs. Plan de sièges local. Aucun verrou serveur, billet ou encaissement.

| Opération | Données |
|---|---|
| Départ | Origine, Destination, Date AAAA-MM-JJ, Heure HH:mm, Véhicule, Places, Tarif XAF |
| Places | Sièges, Référence groupe, Nombre de voyageurs |
| Libérer | Référence groupe, Motif |
| Annuler | Motif du retrait |

Les références P120–P125 indiquent la partie du registre abordée. Ces opérations ne constituent pas des parcours intégralement qualifiés. Les données de ce module utilisent un fichier chiffré séparé pour la démonstration et pour chaque espace connecté. La déconnexion avec effacement supprime aussi ce journal local.

### Preuves et réserves

[GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51700697176) · [APK de démonstration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51700697176/artifacts/17814727664) · [Rapport Android 15](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51700697176/artifacts/17814553230). Les trois tâches ont réussi. Cinq tests unitaires supplémentaires couvrent l’enchaînement, un cas invalide, une référence absente, le rejeu et le résumé. Le neuvième test instrumenté ouvre le module depuis l’accueil, consulte une fiche préremplie et compare le résumé au journal relu. La saisie de chaque formulaire et les animations ne sont pas intégralement testées.

Le plan limite les sélections locales à 80 places et détecte les doublons sur le même départ. Restent les classes et places adaptées, la vérification de l’équipage, les conflits horaires, les verrous concurrents avec expiration serveur, le paiement et le billet signé.

Le journal ajouté en BULK 10 ne passe pas par la file serveur des brouillons antérieurs. Ajouter les habilitations, les contrôles de version et les accusés serveur propres au module avant usage partagé. Garder les instances de recette isolées sur GitHub Actions. Vérifier le geste de retour, les listes, l’historique dépliable et les mouvements sur appareil, avec les références vidéo du dépôt et du stockage citées plus bas. Conserver les réserves non fermées des lots précédents, notamment la couverture du registre, les langues, les essais physiques et la production.

## Historique BULK 9

Branche [work/naxa-logistics](https://github.com/kenzimayaka-glitch/NAXA/tree/work/naxa-logistics) · [candidat Android 0.9 74bf9477](https://github.com/kenzimayaka-glitch/NAXA/commit/74bf9477fdde04393ccb286fb9a20488c766cd46) · [base documentaire 9743d374](https://github.com/kenzimayaka-glitch/NAXA/commit/9743d374238beabe75a45db427d7ccac0e88a681). La mise à jour documentaire suit le code testé. Vérifier ces deux références à la reprise.

[Campagne GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697961481) · [APK local de démonstration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697961481/artifacts/17813804280) · [Rapport des huit tests instrumentés Android 15](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697961481/artifacts/17814442374). Les trois tâches ont réussi sur le candidat. Le fichier de configuration de la connexion est généré uniquement sur la machine de recette Android, séparément du paquet distribué.

### Session et données

La migration database/003_session.sql vérifie le droit d’écriture du compte sur le site de recette avant l’ouverture de l’espace. La recette serveur vérifie également le refus après révocation. La session est en mémoire côté interface. La file de travail conserve les données nécessaires chiffrées par compte et site. Les anciens brouillons du mode local ne sont pas attribués au compte.

Le test Compose ouvre une session par e-mail et mot de passe, charge un brouillon préparé dans l’espace privé, attend la confirmation de WorkManager, ferme la session après confirmation explicite et relit les données locales. Il vérifie que la copie du dossier et les accusés privés ont disparu, et que les brouillons de démonstration sont inchangés. La déconnexion demande aussi la révocation distante de la session courante sans garantir son succès en cas de coupure.

### Réserves actuelles

- Recalculer le tarif autorisé côté serveur, vérifier la disponibilité du véhicule et l’affectation exclusive. Aucun devis émis, aucun enlèvement ni billet confirmé.
- La vérification de site porte sur le droit d’écriture des brouillons. Compléter la matrice des rôles métier, le changement de site, l’expiration en cours d’utilisation et les conflits entre opérateurs.
- Qualifier la coupure réseau réelle, le redémarrage du téléphone, la fermeture avec travail en cours et le renouvellement des jetons. L’effacement volontaire peut supprimer des modifications non transmises.
- Conserver le cahier des charges, le prompt maître, les vidéos du dépôt et l’audit du stockage référencés plus bas. Restent les parcours non couverts, les captures par état, la comparaison des mouvements, TalkBack et les langues. Aucun déploiement permanent.
- À la prochaine passe, privilégier les parcours métier encore ouverts. Ne pas réimporter les dossiers initiaux. Les bilans antérieurs ci-dessous sont historiques.

## Historique BULK 8

La branche work/naxa-logistics contient le candidat Android 0.8 [7fbd535e](https://github.com/kenzimayaka-glitch/NAXA/commit/7fbd535e7b82499539a6f53575dc776616437ecb). Le commit documentaire ultérieur conserve le code testé. Avant la prochaine passe, comparer la tête de branche au candidat et à sa continuité.

[GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51696070262) · [APK de débogage](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51696070262/artifacts/17812692760) · [Rapport émulateur](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51696070262/artifacts/17812489521). Compilation et tests unitaires, Supabase isolé et émulateur Android 15 réussis. Les sept tests instrumentés incluent les six scénarios de la BULK 7.

### Ce qui change

La recette utilise une session temporaire pour mettre le dossier et ses opérations liées en file. WorkManager attend une connexion réseau et exécute les envois dans l’ordre des révisions. Les sessions, les dossiers, les opérations et les accusés de cette file sont chiffrés avec des clés séparées par compte et site. Une révision inchangée déjà confirmée est ignorée. Une erreur réseau temporaire permet une reprise différée avec temporisation croissante. Un refus HTTP 401 ou 403 entraîne la suppression des données de session de cette file.

Le test vérifie un premier envoi avec opérations liées, la réouverture de la file sans renvoi, le refus d’utiliser la session sur un autre site, l’absence d’accusé visible pour un autre compte, une deuxième révision et la purge explicite. Il ne simule ni redémarrage complet de l’appareil ni perte de connectivité physique.

L’interface distingue le mode local et affiche la dernière saisie. Les contrôles de détail exposent leur état déplié ou replié aux services d’accessibilité. Le retour depuis une fiche garde l’onglet d’origine sélectionné. La revue visuelle complète et la validation TalkBack restent ouvertes.

### Limites et suite

L’application distribuée fonctionne en mode local. La recette déclenche la mise en file depuis un compte fictif. Aucun identifiant de production ne doit être intégré à l’APK. Raccorder l’ouverture et la fermeture de session à la file, isoler également les anciens brouillons de démonstration sans les attribuer automatiquement, traiter les conflits de version et vérifier l’expiration des droits, le redémarrage, le retour réseau et la purge après déconnexion. La suppression explicite des données de file ne supprime pas les brouillons de démonstration.

## Historique BULK 7

Branche [work/naxa-logistics](https://github.com/kenzimayaka-glitch/NAXA/tree/work/naxa-logistics). Le candidat Android 0.7 [0154c021](https://github.com/kenzimayaka-glitch/NAXA/commit/0154c021a6fe8e46a35bfbaeade7257707db4dae) prolonge le candidat 0.6 [e5201461](https://github.com/kenzimayaka-glitch/NAXA/commit/e520146106aa1ec5731e71884aa8fd9c55a6c1b0). Le commit de continuité qui suit ne change pas le code. Vérifier la tête de branche avant toute reprise.

[Campagne GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693915783) · [Archive APK de débogage](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693915783/artifacts/17812222287) · [Rapport Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693915783/artifacts/17811708452). Les trois tâches ont réussi. Six tests instrumentés ont été exécutés sous Android 15. Les artefacts GitHub ont une durée de conservation limitée.

## Acquis et limites de preuve

| Lot | Fonction vérifiée ou livrée | Limite |
| --- | --- | --- |
| 1–2 | P006 · Demande de transport. Correction et historique chiffrés. | Brouillons de test. |
| 3–4 | P007 · Devis et P012 · Demande d’enlèvement. Recherche et récapitulatif local. | Fonctions partielles, sans décision métier distante. |
| 5–6 | P098 et P099. File locale, contrôle du site, relecture de la source après reconnexion. | Identité et données éphémères sur les machines GitHub Actions. |
| 7 | Envoi des versions liées avec référence à la révision exacte du parent, retour serveur contrôlé, détail dépliable dans la file. | L’envoi est déclenché par le test instrumenté. Aucun serveur permanent dans l’APK. |

Les scripts database/001_drafts.sql et database/002_links.sql sont appliqués dans cet ordre en recette isolée. Les contrôles couvrent le rejet des doublons divergents, des versions manquantes, des nouvelles opérations sur parent dépassé et de l’accès hors périmètre. Un rejeu identique conserve le premier résultat. Le test de perte de réponse injecte une erreur après écriture. La reprise est bornée à trois essais pour les erreurs d’entrée-sortie et HTTP 502–504. Les refus métier ne sont pas relancés automatiquement.

## Réserves à reprendre

1. Recalculer le tarif autorisé côté serveur, vérifier la disponibilité du véhicule et l’affectation exclusive. Aucun devis émis, aucun enlèvement ni billet confirmé.
2. Pour les accusés persistants et le travail en arrière-plan, se reporter au bilan BULK 8 ci-dessus. Les autres critères métier restent ouverts.
3. Le registre contient 142 parcours et 314 surfaces. Les identifiants mentionnés ci-dessus indiquent les fonctions abordées. La couverture complète par rôle, langue et état reste à établir. Ne pas déduire de pourcentage des tests techniques.
4. Conserver le cahier des charges et le prompt maître du dossier. Le détail dépliable reprend la logique liste–fiche des [vidéos de suivi et réservation](https://github.com/kenzimayaka-glitch/NAXA/tree/3cf18bda507d8229397532bb5f973796f32a9c65/VIDEOS). Voir aussi [l’audit des références stockées](https://github.com/kenzimayaka-glitch/NAXA/blob/3cf18bda507d8229397532bb5f973796f32a9c65/docs/apps/naxa-tv/AUDIT_UI_UX_CANALPLUS_NAXA_TV_2026-12-24.md). Restent la comparaison visuelle sur appareil, TalkBack, le retour prédictif annulé, les modes de mouvement et la localisation.
5. Aucun déploiement commercial. Utiliser uniquement GitHub Actions pour les recettes et conserver les instances temporaires isolées.

---

## Archive du cadrage initial du 24 décembre

Ce qui suit décrit la situation avant développement.

# NAXA Logistics — Continuité
24/12/2026 : conception V0.1 + correctif demande Mayak transport routier voyageurs explicitement confirmé, avec réservation, siège, paiement constaté, billet, bagages, embarquement, départ/arrivée, annulation et droits. 142 parcours et 314 surfaces logiques proposées (12 My NAXA), 21 familles. International multimodal, messagerie, distribution, entrepôts, froid et fret, pas soumission douane ou transaction; preuve technique à construire. Tarif/identité proposés à valider. Pas de nouveau code, service, contrat, dépense, déploiement; future passe QA autorisée avec règlement juridique, compatibilité composants, sources et rôles. Les versions précédentes restent documentaires; registres actualisés et références contrôlées.


### 24/12/2026 — Proposition de logo générée [P]
Le fichier [naxa-logistics-logo.png](./naxa-logistics-logo.png), PNG RGBA 1536 × 1024 (blob `cace44a6eb247ae31c912fbeeab60b820898956d`), est la **proposition visuelle candidate**. L à trajectoires convergentes et chevron safran, mot-symbole NAXA Logistics. Contrôle visuel effectué sur fond blanc, texte et symbole lisibles. L'identité, le slogan et la charte restent à faire valider par Mayak ; le PNG n'est pas un SVG vectoriel et ne constitue pas un jeu de ressources de production complet. Prévoir après validation des déclinaisons sombre, monogramme adaptatif Android, monochrome et signature horizontale à géométrie cohérente. Aucun code, changement de données ni déploiement.


</details>
