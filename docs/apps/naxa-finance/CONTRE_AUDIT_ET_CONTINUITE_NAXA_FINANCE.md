# NAXA Finance · Continuité du 25 décembre 2026

## BULK 16 · Pièces bancaires et règlements déclarés · 25 décembre 2026

**🟢 Recette ciblée réussie · 🟡 Technique partielle · 🔴 Commercial non validé**

Branche `work/naxa-finance` · [Reprise 1eeb419e](https://github.com/kenzimayaka-glitch/NAXA/commit/1eeb419e12bf951071c2dde5a6b8d0352fb6dc61) · [Révision testée 088c5865ff7bab4076d5425cefc0f28a8e6556c9](https://github.com/kenzimayaka-glitch/NAXA/commit/088c5865ff7bab4076d5425cefc0f28a8e6556c9) · [GitHub Actions Jobly 51772573421 · tâche 160053233096](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772573421/job/160053233096)

| Parcours partiel | Résultat observé | Reste à qualifier |
| --- | --- | --- |
| P028 | La pièce EX-772 de 1 500 XAF retrouve PI772 après un avoir de 300 XAF. La date du 23 décembre est refusée pour le règlement du 22. | Le trésorier doit encore rapprocher l’original authentifié et confirmer le règlement. |
| P030 | La référence réutilise le contrôle de pointage. Une discordance de montant et une facture contestée bloquent la proposition. | Le comptable conserve la décision de lettrage, le traitement des écarts et celui du trop-perçu. |
| P052 | La référence de pièce reste consultable après réouverture. Un doublon actif est refusé. Un retrait reste historisé. | Le rapprochement bancaire définitif, les devises, la séparation des intervenants et la clôture restent ouverts. |

Le registre contient les références et montants saisis. Il ne conserve pas de fichier bancaire ni de scan et ne déclenche aucune écriture comptable.

Le détail du dossier ouvre un registre local chiffré par espace de travail. Les références sont contrôlées avant enregistrement. La pièce est séparée du journal synchronisé. La déconnexion avec effacement la supprime de cet appareil.

5 tests JVM et 1 parcours tactile sur émulateur Android 15. La recette saisit une valeur invalide, ferme sans enregistrer, enregistre une pièce valide, rouvre le coffre, vérifie la séparation des espaces, bloque le doublon et confirme le retrait avec conservation de l’historique. Une ancienne version ne peut pas écraser le registre. Le journal métier reste inchangé et les opérations sont relues sur PostgreSQL 17 éphémère avec une identité de laboratoire.

[APK de démonstration hors ligne 0.16 et empreinte](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772573421/artifacts/17842589049) · [Rapports JVM et Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772573421/artifacts/17842274964)

SHA-256 de naxa-finance.apk · `aa3484417b6a920ede4bb78210d660e1e20acb4698885a6d847a00ae5b19283b`

La démonstration est compilée sans les fichiers de configuration de recette. Le scénario connecté utilise une compilation distincte du même code et des données synthétiques. La signature de distribution et les essais sur terminaux physiques restent ouverts.

### Écart aux critères de livraison

Sur 128 parcours distincts, le registre de reprise recense 0 validation intégrale, 16 parcours partiels et 112 sans qualification suffisante. Le seuil de 90 % exige encore 116 dossiers de preuve complets. Un appui de code ou un essai limité à un seul rôle reste partiel. Aucun pourcentage d’avancement produit ne se déduit du nombre de tests réussis. Les bilans plus anciens conservent leur date et leur périmètre.

Aucune migration, modification de droits, écriture sur une base hébergée ou publication.

## BULK 15 · Pointage partiel et règlement excédentaire · 25 décembre 2026

**Technique 🟡 partiel · Commercial 🔴 non validé**

Reprise de [cb9ad07b](https://github.com/kenzimayaka-glitch/NAXA/commit/cb9ad07bbc69c817f6837ab6e7516161e161660f) sur la branche `work/naxa-finance`. Les preuves antérieures gardent leur portée sur les révisions indiquées.

### 🟢 Contrôles ciblés de P027–P030 et P052

Le pointage contrôle le journal de la facture, y compris les règlements non sélectionnés. Il refuse un excédent masqué par un relevé partiel, un avoir ou un paiement hors dossier et une référence absente ou ambiguë. Le calcul conserve le résidu des paiements non pointés. Aucune écriture comptable n’est produite.

9 contrôles JVM et 2 essais Android. Le parcours tactile refuse le montant discordant et la référence ambiguë, ferme le relevé puis rapproche le règlement déclaré de 1 500 XAF et relit le journal distant.

Les deux instances du coffre tentent de remplacer la même version du journal dans le même processus. Une seule écriture est acceptée. La seconde ne modifie ni le journal ni l’archive des refus. Une nouvelle lecture permet une reprise. Cette protection locale complète la relecture distante effectuée séparément sur PostgreSQL 17 éphémère avec un émulateur Android 15.

Révision contrôlée · [fa15f02ef3859f9f487bace0a130687d54e26498](https://github.com/kenzimayaka-glitch/NAXA/commit/fa15f02ef3859f9f487bace0a130687d54e26498)  
Preuve GitHub Actions Jobly · [Actions 51764799516 · tâche 160028112067](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51764799516/job/160028112067)

[Rapports des essais](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51764799516/artifacts/17841000869) · [APK de démonstration hors ligne et empreinte](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51764799516/artifacts/17840413772)

SHA-256 de naxa-finance.apk · `d4e76901869f0903449a8457970617b9563274fdbf14f22c9d096b99c8a9634c`

La démonstration conserve la version Android 0.14. La signature de distribution et la mise à niveau sans perte restent à vérifier sur un candidat de livraison ultérieur.

### 🟡 Couverture métier et 🔴 conditions de livraison

L’équipe comptable doit vérifier la séparation de saisie et d’approbation, les pièces et le lettrage sur les écritures réelles autorisées. Les états de référence, les exercices, la DSF et les annexes nécessitent leur propre validation. Le résultat de cette passe ne couvre pas à lui seul les 128 parcours. Les autres exigences conservent leur statut documenté. Aucune migration, publication ou écriture en production.


## BULK 14 · FIN-05 et FIN-07 · Pointage préparatoire en XAF

**🟢 Contrôles ciblés réussis · 🟡 Produit technique partiel · 🔴 Mise en service non validée**

| Contrôle et révision | Résultat sur GitHub Actions Jobly |
| --- | --- |
| 🟢 [Correction tactile · f65ce81b](https://github.com/kenzimayaka-glitch/NAXA/commit/f65ce81b881b7db03be8bf87dcbab44702873e51) · [GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51752732821/job/159989155277) · [Rapport de contrôle](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51752732821/artifacts/17834973609) | P026, P107, S094 · Deux agents présentent la référence de facture DUP-0901. Une confirmation remplace cette seule référence par FD-0902 sur le second dossier. Le devis et les dates restent intacts. |
| 🟢 [Android 0.14 · 9691c203](https://github.com/kenzimayaka-glitch/NAXA/commit/9691c203a76d9159fa231c619ed31b732408ead6) · [GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51754164866/job/159993768653) · [Rapport de contrôle](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51754164866/artifacts/17835473693) | P028, P030, P052, S123 et S144 · Sur une facture de 1 800 XAF, un avoir de 300 XAF ramène le net à 1 500 XAF. Le formulaire refuse une ligne de 1 501 XAF. Après fermeture et réouverture, la référence déclarée avec 1 500 XAF donne un résidu nul. Aucune écriture ou confirmation de paiement. |

**Correction de la dernière ligne refusée.** Deux agents fictifs opèrent sur le même site. PostgreSQL refuse le doublon (PT409). L’interface bloque une valeur inchangée et présente l’ancien et le nouveau champ avant confirmation. Après annulation, une nouvelle tentative reçoit une erreur HTTP 503 au contrôle d’accès. La saisie reste disponible et le journal reste inchangé. La confirmation suivante réussit. Les assertions comparent les deux journaux relus sur le serveur, le refus archivé dans le coffre local et la séparation du compte invité. Les conflits antérieurs et les modifications de plusieurs champs demandent encore une revue.

**Recette métier.** Les sept contrôles couvrent notamment les imputations multiples, le résidu partiel, les litiges, les montants discordants, les références ambiguës et les variantes Unicode de casse. Une seule clé normalisée sert au rapprochement, à la détection des doublons et au calcul du résidu. Le scénario Android vérifie aussi l’absence d’altération du journal métier relu sur le serveur. La correction tactile a sa propre preuve sur la première révision. La seconde campagne cible les nouveaux calculs et leur interface.

**Livrable.** [APK de démonstration 0.14 et somme SHA-256](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51754164866/artifacts/17835214255). Le paquet hors ligne est construit avant ajout des données de connexion du laboratoire. Le contrôle de l’archive vérifie leur absence. Les essais instrumentés utilisent ensuite une compilation de recette issue du même code, configurée pour la boucle locale.

- Révision du candidat Android 0.14 · `9691c203a76d9159fa231c619ed31b732408ead6`
- SHA-256 de naxa-finance.apk · `f859e3f226cf1efe2ceb1d22780612263dfa3622980a795b371165171770ce31`
- Révision de la correction · `f65ce81b881b7db03be8bf87dcbab44702873e51`

**Limites de la preuve.** Émulateur Android 15, PostgreSQL 17 éphémère et définitions SQL du projet sur runner GitHub hébergé. Le service HTTP et les identités sont simulés. Aucun accès hébergé, aucune migration Supabase ni opération réelle dans cette passe. Les campagnes antérieures sont conservées sur leurs révisions propres. Les artefacts GitHub ont une durée de conservation limitée.

**À reprendre.** La comptabilité doit préciser les pièces et les délégations applicables. L’équipe finance doit relier le relevé authentifié aux écritures et éprouver un visa indépendant du créateur, puis le traitement des devises et des trop-perçus. L’équipe Android doit encore qualifier langues, thèmes, grands caractères, TalkBack, gestes de retour, comparaison vidéo et mise à niveau sur appareil. La distribution signée et la réception commerciale exigent une validation distincte.

**Contre-audit du pointage.** La [première recette du relevé](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753420117/job/159991363054) avait réussi sur [8ac09322](https://github.com/kenzimayaka-glitch/NAXA/commit/8ac09322b30225c5780034693743e750d60eee28). La relecture a identifié deux règles de comparaison différentes pour la recherche et le décompte des doublons. Le candidat retenu unifie la clé. Le scénario tactile vérifie aussi le refus d’une seconde ligne utilisant une lettre ressemblante, sans lui affecter le même règlement.


## Historique des preuves BULK 13 · FIN-05 · Devis, factures et règlements simulés

**🟢 Trois contrôles techniques réussis · 🟡 Métier et interfaces à compléter · 🔴 Mise en service à qualifier**

[Android 0.13 · b3323c29](https://github.com/kenzimayaka-glitch/NAXA/commit/b3323c295f7455acfcc9a91888301041c10fa3da) · [Campagne GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746713728) · [APK de démonstration et tests unitaires](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746713728/artifacts/17833416048) · [Rapport de l’émulateur](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746713728/artifacts/17833203180)

| Contrôle du candidat | Résultat observé |
| --- | --- |
| 🟢 Saisie depuis Android 15 | Saisie d’un devis de 100 000 XAF TTC puis d’une facture. Le détail distingue montant hors taxe, taxe saisie, version du barème déclarée, avoirs, règlements déclarés et échéance. Chaque opération est relue sur le serveur de recette et dans le coffre associé au compte. Le coffre de démonstration reste inchangé. |
| 🟢 Contrôles côté serveur | Deux agents présentent la même référence de facture avec une casse différente. Un seul enregistrement est admis. La protection s’applique aux devis, factures, avoirs et règlements d’un même site. Sur 100 000 XAF, après 60 000 XAF déclarés et un avoir de 10 000 XAF, 30 001 XAF sont refusés et 30 000 XAF acceptés. |
| 🟢 Refus et correction entre deux comptes | Deux comptes soumettent une même référence de facture. La référence corrigée conserve le devis initial, les dates et les montants. Le renvoi et la relecture donnent un seul exemplaire. |
| 🟡 Parcours à compléter | Les montants sont simulés. Restent les barèmes validés, les pièces justificatives, la séparation des délégations, le lettrage, les devises et la résolution des litiges. Aucun règlement financier, dépôt fiscal ou enregistrement comptable réel. |

La campagne valide [la compilation et les tests unitaires](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746713728/job/159971067824), [les douze tests instrumentés sous Android 15](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746713728/job/159971066024) et [les essais sur Supabase temporaire](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746713728/job/159971103813). Le rapport répertorie 24 tests unitaires réussis, sans échec ni test ignoré. Le premier parcours utilise les contrôles de saisie Compose. Le scénario de correction appelle directement le client Android et le serveur isolé avec deux comptes fictifs. Le formulaire de correction a ensuite été contrôlé dans la campagne BULK 14, décrite plus haut.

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
| FIN-01 | 🟡 Partiel | Sociétés et exercices · P001–P008 | Session isolée et accès par site | Séparer dossiers, exercices, cabinets et droits délégués. |
| FIN-02 | 🔴 À prouver | Référentiels · P009–P017 | Aucun résultat spécifique confirmé | Valider plan comptable, tiers, devises, migration et soldes initiaux. |
| FIN-03 | 🟡 Partiel | Justificatifs · P018–P020 | Saisie d’une référence pièce | Qualifier capture, PDF, lots et détection des doublons documentaires. |
| FIN-04 | 🟡 Partiel | Journal · P021–P024 | Équilibre, simulation de contrepassation et filtres | Séparer saisie et validation, verrouiller les périodes, tester exports et audit. |
| FIN-05 | 🟡 Partiel | Ventes · P025–P033 | Références uniques, simulation TTC, avoirs, solde et comparaison poste par poste à un relevé XAF saisi | Qualifier justificatifs, taxe, lettrage comptable, litiges, devises et validation distincte. |
| FIN-06 | 🔴 À prouver | Achats et dettes · P034–P042 | Aucun résultat spécifique confirmé | Rapprocher factures fournisseurs, avoirs, dettes, paie et paiements externes. |
| FIN-07 | 🟡 Partiel | Trésorerie · P043–P055 | Comparaison locale de plusieurs lignes saisies aux règlements déclarés d’une facture | Qualifier rapprochement persistant, import bancaire, caisse, Mobile Money et rejets. |
| FIN-08 | 🔴 À prouver | Actifs · P056–P065 | Aucun résultat spécifique confirmé | Vérifier amortissements, sorties, baux et stocks financiers. |
| FIN-09 | 🟡 Partiel | Analyse · P066–P073 | Axe analytique saisi | Qualifier budgets approuvés, écarts, rentabilité et risques. |
| FIN-10 | 🔴 À prouver | Clôture · P074–P081 | Aucun résultat spécifique confirmé | Vérifier inventaire, balance, états, annexes et report à nouveau. |
| FIN-11 | 🔴 À prouver | Fiscalité et DSF · P082–P090 | Aucun résultat spécifique confirmé | Faire valider le régime, les barèmes, le modèle applicable et les annexes avant dépôt. |
| FIN-12 | 🟡 Partiel | Cabinet et intégrations · P091–P128 | Reprise et synchronisation des brouillons en recette | Qualifier consolidation, migration, restauration, interopérabilité et pilotage central. |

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

[INTERFACES_NAXA_FINANCE_360.tsv](recensement/INTERFACES_NAXA_FINANCE_360.tsv) · [PARCOURS_NAXA_FINANCE_360.tsv](recensement/PARCOURS_NAXA_FINANCE_360.tsv)

| Périmètre | Total | 🟢 Intégralement validés | 🟡 Partiels | 🔴 À prouver |
| --- | --- | --- | --- | --- |
| Parcours | 128 | 0 | 16 | 112 |
| Interfaces et états | 181 | 0 | 21 | 160 |

Les fiches en jaune incluent les contrôles ciblés de BULK 14. Toutes les variantes, les rôles et les écrans de référence ne sont pas encore justifiés.

Ce classement documentaire est provisoire. Les scénarios techniques verts ne certifient aucun parcours complet à eux seuls. Pour passer au vert, associer à chaque ligne le SHA, le rôle, le résultat attendu et observé, le lien GitHub Actions et la preuve de relecture ou de rendu. Ne relancer que les contrôles manquants ou concernés par une modification.

<details>
<summary>Parcours métier · 128 points</summary>

Chaque parcours doit couvrir le cas nominal, les variantes et les refus du registre source, sans doublon ni faux succès.

| ID | Statut | Parcours | Acquis identifié | À vérifier ou compléter |
| --- | --- | --- | --- | --- |
| P001 | 🔴 À prouver | Créer dossier | Non démontré | Forme, pays, XAF, exercice, NIU, tenant isolé ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P002 | 🔴 À prouver | Configurer exercice | Non démontré | Normal/SMT et référentiel applicable, bloque si inconnu ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P003 | 🔴 À prouver | Inviter collaborateurs | Non démontré | Scope/rôle/durée ; invitation expirée/refus ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P004 | 🔴 À prouver | Changer société/site | Non démontré | Contexte visible, brouillon scoped, purge ancienne lecture ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P005 | 🟡 Partiel | Sessions | Connexion, contrôle du site et purge de recette | Révocation et refus ancien token ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P006 | 🔴 À prouver | Délégation | Non démontré | Mandat daté, séparation tâches, révocation ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P007 | 🔴 À prouver | Inscription | Non démontré | CGU, email/code non facturable et refus ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P008 | 🔴 À prouver | Récupérer | Non démontré | Rotation et canal validé, absence fuite ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P009 | 🔴 À prouver | Plan comptes | Non démontré | Version applicable, sous-comptes et archive ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P010 | 🔴 À prouver | Journaux | Non démontré | Numéro atomique, rejet doublon ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P011 | 🔴 À prouver | Mapping | Non démontré | Date/version et comptes validés, conflit en attente ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P012 | 🔴 À prouver | Soldes ouverture | Non démontré | Prévisualisation, balance équilibrée, approbation ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P013 | 🔴 À prouver | Revue ouverture | Non démontré | Ancienne clôture rapprochée ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P014 | 🔴 À prouver | Tiers | Non démontré | Conditions et doublons, archive ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P015 | 🔴 À prouver | Devises | Non démontré | XAF base, taux source/date, absent bloque ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P016 | 🔴 À prouver | Migration historique | Non démontré | Lots, balance, tiers/pièces ; archive fermée ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P017 | 🔴 À prouver | Revue parallèle | Non démontré | Ancien/nouveau et écarts, pas effacer source ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P018 | 🟡 Partiel | Entrée Saisir | Accès à la saisie simple | Choix action selon droit, retour ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P019 | 🔴 À prouver | Capture pièce | Non démontré | Photo/PDF, OCR relu, brouillon offline ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P020 | 🔴 À prouver | Lot pièces | Non démontré | Hash et doublon, rejet quota ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P021 | 🟡 Partiel | Saisir écriture | Pièce, axe, comptes et équilibre débit/crédit | Date et lignes D/C équilibrées, axe, pièce ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P022 | 🔴 À prouver | Approuver poster | Non démontré | Validateur distinct, écriture immuable ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P023 | 🟡 Partiel | Corriger | Simulation liée et motivée | Motif et contrepassation liée, pas DELETE ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P024 | 🟡 Partiel | Rechercher journal | Recherche par période, compte, libellé et axe | Période/site/compte, export privé ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P025 | 🟡 Partiel | Devis | Devis contrôlé en local et sur le serveur, validité et unicité par site | Vérifier acceptation et expiration selon les rôles et les événements commerciaux |
| P026 | 🟡 Partiel | Facture | Facture et TTC affichés, refus concurrent de la référence et nouvelle confirmation tactile après interruption | Vérifier les versions des taxes, les justificatifs et la validation habilitée |
| P027 | 🟡 Partiel | Avoir | Avoir motivé limité au reste dû, identifié par une référence unique | Qualifier les justificatifs, autorisations et rapprochements après correction |
| P028 | 🟡 Partiel | Règlement constaté | Plafond et unicité par site. Comparaison d’un relevé aux références et montants déclarés, sans confirmation de paiement | Qualifier la preuve, le lettrage et la confirmation autorisée du règlement |
| P029 | 🟡 Partiel | Impayés | Retard calculé et litige suspensif | Aging, litige suspend, relance consentie ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P030 | 🟡 Partiel | Lettrage | Pointage préparatoire de plusieurs références d’une facture, solde à justifier après avoirs et lignes manquantes | Lettrer les écritures sous autorisation distincte et traiter le trop-perçu sans changer les soldes déclarés |
| P031 | 🔴 À prouver | Dépréciation | Non démontré | Provision selon règle pro, aucune auto-validation ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P032 | 🔴 À prouver | Facture devise | Non démontré | Devise origine/XAF et change documenté ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P033 | 🔴 À prouver | Revalorisation | Non démontré | Taux clôture et preuve, simulation ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P034 | 🔴 À prouver | Facture fournisseur | Non démontré | Pièce et BC/réception, doublon ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P035 | 🔴 À prouver | Dépense | Non démontré | Centre coût, plafond, rejet ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P036 | 🔴 À prouver | Dette | Non démontré | Échéancier et retenue validée ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P037 | 🔴 À prouver | Paiement externe | Non démontré | Preuve externe, aucun virement ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P038 | 🔴 À prouver | Avoir fournisseur | Non démontré | Pas double stock ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P039 | 🔴 À prouver | Acompte | Non démontré | Ne pas charge automatique ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P040 | 🔴 À prouver | Dette devise | Non démontré | Taux facture/paiement, écart ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P041 | 🔴 À prouver | Importer paie | Non démontré | Paie RH validée, brut/net agrégés et doublon ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P042 | 🔴 À prouver | Règlement paie | Non démontré | Preuve externe et lettrage, pas virement ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P043 | 🔴 À prouver | Ouvrir caisse | Non démontré | Fond compté, session unique ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P044 | 🔴 À prouver | Mouvement | Non démontré | Origine/bénéficiaire/preuve, offline brouillon ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P045 | 🔴 À prouver | Clôture caisse | Non démontré | Attendu/observé/écart motivé ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P046 | 🔴 À prouver | Comptes | Non démontré | Banque/MM/caisse, date/source ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P047 | 🔴 À prouver | Transfert constaté | Non démontré | Preuves des deux comptes, transit vs reçu ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P048 | 🔴 À prouver | Prévision | Non démontré | Hypothèses et réalisé séparés ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P049 | 🔴 À prouver | Financement existant | Non démontré | Contrat et échéances externes, aucun prêt ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P050 | 🔴 À prouver | Relevé | Non démontré | CSV, date/solde/hash, rejet doublon ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P051 | 🔴 À prouver | Suggestion | Non démontré | Score expliqué, aucune finalisation seule ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P052 | 🟡 Partiel | Rapprocher | Comparaison locale de plusieurs lignes XAF, résidu et refus des doublons, écarts et imputations croisées | Relevé bancaire authentifié, persistance, devises et confirmation distincte après coupure |
| P053 | 🔴 À prouver | Frais | Non démontré | Écriture séparée justifiée ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P054 | 🔴 À prouver | Annuler lien | Non démontré | Motif et période; garder historique ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P055 | 🔴 À prouver | Rapport | Non démontré | Relevé/grand livre/restes ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P056 | 🔴 À prouver | Actif | Non démontré | Coût, pièce, date/site, pas double achat ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P057 | 🔴 À prouver | Plan amortissement | Non démontré | Durée/méthode/résiduel validés ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P058 | 🔴 À prouver | Poster amortissement | Non démontré | Lot période unique, D=C ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P059 | 🔴 À prouver | Sortie actif | Non démontré | Mutation/cession/rebut, valeur nette et produit ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P060 | 🔴 À prouver | Inventaire actif | Non démontré | QR/photo, écart, offline brouillon ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P061 | 🔴 À prouver | Stock financier | Non démontré | Coût/quantité source ERP, COGS unique ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P062 | 🔴 À prouver | Contrat bail | Non démontré | Classification expert, contrat externe ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P063 | 🔴 À prouver | Échéance bail | Non démontré | Ventilation selon règle confirmée ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P064 | 🔴 À prouver | Réviser bail | Non démontré | Avenant daté/fin, pas rétroaction ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P065 | 🔴 À prouver | Ajustement stock | Non démontré | Écart et pertes, pas modification physique ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P066 | 🟡 Partiel | Axes | Axe saisi sur écriture | Clé et version, somme et résidu ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P067 | 🔴 À prouver | Budget | Non démontré | Scénario et horizon ; pas charge ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P068 | 🔴 À prouver | Approuver budget | Non démontré | Validateur distinct et seuil ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P069 | 🔴 À prouver | Comparer réel | Non démontré | Budget/réalisé/engagé séparés ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P070 | 🔴 À prouver | Rentabilité | Non démontré | Coûts réels/CA/marge si connu ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P071 | 🔴 À prouver | Seuils | Non démontré | Opt-in, scope et date ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P072 | 🔴 À prouver | Risque | Non démontré | Concentration/retards descriptifs, pas notation crédit ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P073 | 🔴 À prouver | Besoins et ressources | Non démontré | Simulation interne, aucune offre de prêt ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P074 | 🔴 À prouver | Checklist | Non démontré | Pièces/comptes/restes bloquants ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P075 | 🔴 À prouver | Écritures inventaire | Non démontré | Régularisations validées, pas AI final ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P076 | 🔴 À prouver | Balance grand livre | Non démontré | Ouverture + delta = clôture ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P077 | 🔴 À prouver | Bilan résultat | Non démontré | Version et mapping, vérifier écarts ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P078 | 🔴 À prouver | Flux annexes | Non démontré | Justification source et applicable ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P079 | 🔴 À prouver | Clôturer | Non démontré | Double validation, snapshot verrouillé ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P080 | 🔴 À prouver | Rouvrir | Non démontré | Motif et exception, historiser ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P081 | 🔴 À prouver | Reporter | Non démontré | À-nouveaux unique et archive ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P082 | 🔴 À prouver | Dossier fiscal | Non démontré | NIU, régime/centre, source/date ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P083 | 🔴 À prouver | TVA retenues | Non démontré | Assiette/règle version et exceptions ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P084 | 🔴 À prouver | Échéances | Non démontré | Rappel et statut réel ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P085 | 🔴 À prouver | Modèle DSF | Non démontré | Normal/SMT applicable, 2021 non présumé ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P086 | 🔴 À prouver | Préremplir | Non démontré | Snapshot, mapping, annexes et manuel tracé ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P087 | 🔴 À prouver | Contrôler/exporter | Non démontré | Formules/cellules/totaux/hash ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P088 | 🔴 À prouver | Dépôt manuel | Non démontré | Portail officiel, utilisateur soumet ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P089 | 🔴 À prouver | Rectification | Non démontré | Version, accusé réel, non soumis distingué ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P090 | 🔴 À prouver | Impôt résultat | Non démontré | Réintégrations/déductions documentées ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P091 | 🔴 À prouver | Mandat client | Non démontré | Invitation, date/scope et révocation ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P092 | 🔴 À prouver | Portefeuille | Non démontré | Dossiers isolés et échéances ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P093 | 🔴 À prouver | Commentaires | Non démontré | Observation et tâche correction ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P094 | 🔴 À prouver | Consolidation gestion | Non démontré | Éliminations expert, pas IFRS certifié ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P095 | 🔴 À prouver | Dossier audit | Non démontré | Pièces et journal scope ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P096 | 🔴 À prouver | Consolidation devise | Non démontré | Taux source, modèle et périmètre ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P097 | 🔴 À prouver | Revue risques | Non démontré | Échantillon/anomalies/actions, pas certification ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P098 | 🔴 À prouver | Associer NAXA+ | Non démontré | Financier pharmacie, pas santé ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P099 | 🔴 À prouver | Associer commerce | Non démontré | BootiK/Kiosko/GrillaD/ZippLe/Services autorisés ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P100 | 🔴 À prouver | Associer immobilier hôtel éducation | Non démontré | Flux autorisés, minimiser mineurs ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P101 | 🔴 À prouver | Associer RH/360/futurs | Non démontré | Paie validée, objectifs non écritures, futures apps à prouver ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P102 | 🔴 À prouver | Événements | Non démontré | Clé source tenant/id/version, inconnu à traiter ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P103 | 🔴 À prouver | Rejeu | Non démontré | Correction en quarantaine, idempotence ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P104 | 🔴 À prouver | Import manuel | Non démontré | CSV/XLSX, mapping, rejet et résultat ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P105 | 🔴 À prouver | Révoquer | Non démontré | Arrêt ingestion, historique conservé ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P106 | 🟡 Partiel | Réseau faible | Brouillons locaux chiffrés | Cache daté, brouillons non postés ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P107 | 🟡 Partiel | Synchroniser | Retrait d’une référence en double par correction tactile, contrôle des données acceptées et relecture après interruption | Prouver les droits par exercice, les corrections en chaîne et le rapprochement après coupure |
| P108 | 🔴 À prouver | Archive | Non démontré | Chiffrement, hash, stockage autorisé ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P109 | 🔴 À prouver | Restaurer | Non démontré | Dry-run isolation, version, pas écrasement prod ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P110 | 🔴 À prouver | Export données | Non démontré | Scope/permissions, privé, preuve ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P111 | 🔴 À prouver | Conservation | Non démontré | Durée légale et droit de demande ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P112 | 🟡 Partiel | Paramètres | Thème clair et sombre | FR/EN clair/sombre, préférence persiste ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P113 | 🔴 À prouver | Aide | Non démontré | FAQ, consentement pièce ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P114 | 🔴 À prouver | Offre | Non démontré | Prix exact validé, statut et limites ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P115 | 🔴 À prouver | Notification update | Non démontré | Version/poids/ajouts, Télécharger/Plus tard ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P116 | 🔴 À prouver | Télécharger APK | Non démontré | Signature/hash/package/version, consentement data ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P117 | 🔴 À prouver | Installer | Non démontré | Installateur système et version réellement relue ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P118 | 🔴 À prouver | Support | Non démontré | Pièces expurgées, état, pas modifier écriture ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P119 | 🔴 À prouver | Pilotes staff | Non démontré | Métadonnées, droit limité, 6 rôles existants ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P120 | 🔴 À prouver | Qualité staff | Non démontré | Quotas et état technique ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P121 | 🔴 À prouver | Versions staff | Non démontré | Candidat complet signé et QA isolé ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P122 | 🔴 À prouver | Accueil trésorerie | Non démontré | Source/date et réalisé/prévu ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P123 | 🔴 À prouver | Accueil direction | Non démontré | Marge/CA/creances réconciliées, absent ≠0 ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P124 | 🔴 À prouver | Accueil comptable | Non démontré | À valider et échéances réelles ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P125 | 🔴 À prouver | Assistance | Non démontré | OCR/règles, Gemini si gratuit autorisé, aucun post auto ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P126 | 🔴 À prouver | Rapport | Non démontré | Périmètre/date/format et droit ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P127 | 🔴 À prouver | Audit | Non démontré | Append-only acteur/date/avant-après ; refus droit/tenant, retour/reprise, aucun succès simulé |
| P128 | 🔴 À prouver | Notification métier | Non démontré | Opt-in, lien authentifié, lockscreen expurgé ; refus droit/tenant, retour/reprise, aucun succès simulé |

</details>

<details>
<summary>Interfaces et états · 181 points</summary>

Le jaune indique une fonction ou un composant apparenté, sans confirmation visuelle de l’écran complet. Pour chaque ligne, vérifier les droits, les états vide, chargement, erreur et hors ligne, puis joindre les captures FR/EN et la vidéo des gestes applicables.

| ID | Statut | Interface | Parcours liés | Acquis et prochaine action |
| --- | --- | --- | --- | --- |
| S001 | 🔴 À prouver | accounting/account | P009 | Rendu non prouvé · localiser ou réaliser puis tester |
| S002 | 🔴 À prouver | accounting/chart | P002,P009 | Rendu non prouvé · localiser ou réaliser puis tester |
| S003 | 🔴 À prouver | accounting/currencies | P015 | Rendu non prouvé · localiser ou réaliser puis tester |
| S004 | 🔴 À prouver | accounting/entries | P021 | Rendu non prouvé · localiser ou réaliser puis tester |
| S005 | 🟡 Partiel | accounting/entry-detail | P022,P023,P058,P127 | Fonction apparentée · qualifier le rendu |
| S006 | 🟡 Partiel | accounting/entry-edit | P021,P125 | Fonction apparentée · qualifier le rendu |
| S007 | 🟡 Partiel | accounting/entry-review | P021,P022,P031,P041,P053,P061,P064,P075,P102 | Fonction apparentée · qualifier le rendu |
| S008 | 🔴 À prouver | accounting/fx-rates | P015,P032,P040 | Rendu non prouvé · localiser ou réaliser puis tester |
| S009 | 🔴 À prouver | accounting/fx-revaluation | P033,P096 | Rendu non prouvé · localiser ou réaliser puis tester |
| S010 | 🔴 À prouver | accounting/general-ledger | P076 | Rendu non prouvé · localiser ou réaliser puis tester |
| S011 | 🔴 À prouver | accounting/journal-config | P010 | Rendu non prouvé · localiser ou réaliser puis tester |
| S012 | 🟡 Partiel | accounting/journal-view | P024 | Fonction apparentée · qualifier le rendu |
| S013 | 🟡 Partiel | accounting/journals | P010,P024 | Fonction apparentée · qualifier le rendu |
| S014 | 🔴 À prouver | accounting/mapping | P011 | Rendu non prouvé · localiser ou réaliser puis tester |
| S015 | 🔴 À prouver | accounting/mappings | P011,P102 | Rendu non prouvé · localiser ou réaliser puis tester |
| S016 | 🔴 À prouver | accounting/matching | P030,P037,P039,P042 | Rendu non prouvé · localiser ou réaliser puis tester |
| S017 | 🔴 À prouver | accounting/migration-check | P016,P017 | Rendu non prouvé · localiser ou réaliser puis tester |
| S018 | 🔴 À prouver | accounting/opening | P012,P013,P081 | Rendu non prouvé · localiser ou réaliser puis tester |
| S019 | 🟡 Partiel | accounting/reversal | P023 | Fonction apparentée · qualifier le rendu |
| S020 | 🔴 À prouver | accounting/suggestions | P125 | Rendu non prouvé · localiser ou réaliser puis tester |
| S021 | 🔴 À prouver | accounting/trial-balance | P013,P076 | Rendu non prouvé · localiser ou réaliser puis tester |
| S022 | 🔴 À prouver | analytics/alerts | P071 | Rendu non prouvé · localiser ou réaliser puis tester |
| S023 | 🔴 À prouver | analytics/allocation | P066 | Rendu non prouvé · localiser ou réaliser puis tester |
| S024 | 🔴 À prouver | analytics/budget-detail | P068,P069 | Rendu non prouvé · localiser ou réaliser puis tester |
| S025 | 🔴 À prouver | analytics/budget-edit | P067,P068 | Rendu non prouvé · localiser ou réaliser puis tester |
| S026 | 🔴 À prouver | analytics/budgets | P067 | Rendu non prouvé · localiser ou réaliser puis tester |
| S027 | 🔴 À prouver | analytics/dimensions | P066 | Rendu non prouvé · localiser ou réaliser puis tester |
| S028 | 🔴 À prouver | analytics/project-detail | P070 | Rendu non prouvé · localiser ou réaliser puis tester |
| S029 | 🔴 À prouver | analytics/projects | P070 | Rendu non prouvé · localiser ou réaliser puis tester |
| S030 | 🔴 À prouver | analytics/risk | P072,P097 | Rendu non prouvé · localiser ou réaliser puis tester |
| S031 | 🔴 À prouver | analytics/variance | P069 | Rendu non prouvé · localiser ou réaliser puis tester |
| S032 | 🔴 À prouver | approval/queue | P022,P023,P027,P033,P035,P038,P045,P058,P059,P063,P065,P068,P080,P083,P109,P124 | Rendu non prouvé · localiser ou réaliser puis tester |
| S033 | 🔴 À prouver | approval/task | P093 | Rendu non prouvé · localiser ou réaliser puis tester |
| S034 | 🔴 À prouver | assets/depreciation | P057,P058 | Rendu non prouvé · localiser ou réaliser puis tester |
| S035 | 🔴 À prouver | assets/detail | P056,P057,P059 | Rendu non prouvé · localiser ou réaliser puis tester |
| S036 | 🔴 À prouver | assets/discrepancy | P060 | Rendu non prouvé · localiser ou réaliser puis tester |
| S037 | 🔴 À prouver | assets/disposal | P059 | Rendu non prouvé · localiser ou réaliser puis tester |
| S038 | 🔴 À prouver | assets/inventory | P060 | Rendu non prouvé · localiser ou réaliser puis tester |
| S039 | 🔴 À prouver | assets/lease-detail | P062,P063,P064 | Rendu non prouvé · localiser ou réaliser puis tester |
| S040 | 🔴 À prouver | assets/lease-revision | P064 | Rendu non prouvé · localiser ou réaliser puis tester |
| S041 | 🔴 À prouver | assets/lease-schedule | P063 | Rendu non prouvé · localiser ou réaliser puis tester |
| S042 | 🔴 À prouver | assets/leases | P062 | Rendu non prouvé · localiser ou réaliser puis tester |
| S043 | 🔴 À prouver | assets/list | P056 | Rendu non prouvé · localiser ou réaliser puis tester |
| S044 | 🔴 À prouver | auth/recovery | P008 | Rendu non prouvé · localiser ou réaliser puis tester |
| S045 | 🟡 Partiel | auth/signin | P001,P008 | Fonction apparentée · qualifier le rendu |
| S046 | 🔴 À prouver | auth/signup | P007 | Rendu non prouvé · localiser ou réaliser puis tester |
| S047 | 🔴 À prouver | auth/verify | P007,P008 | Rendu non prouvé · localiser ou réaliser puis tester |
| S048 | 🔴 À prouver | auth/welcome | P001,P007 | Rendu non prouvé · localiser ou réaliser puis tester |
| S049 | 🔴 À prouver | cabinet/mandate | P091 | Rendu non prouvé · localiser ou réaliser puis tester |
| S050 | 🔴 À prouver | cabinet/portfolio | P091,P092 | Rendu non prouvé · localiser ou réaliser puis tester |
| S051 | 🔴 À prouver | cabinet/review | P092,P093,P095,P097 | Rendu non prouvé · localiser ou réaliser puis tester |
| S052 | 🔴 À prouver | capture/start | P018 | Rendu non prouvé · localiser ou réaliser puis tester |
| S053 | 🔴 À prouver | close/approve | P079 | Rendu non prouvé · localiser ou réaliser puis tester |
| S054 | 🔴 À prouver | close/checklist | P017,P033,P074,P075,P079 | Rendu non prouvé · localiser ou réaliser puis tester |
| S055 | 🔴 À prouver | close/exceptions | P074 | Rendu non prouvé · localiser ou réaliser puis tester |
| S056 | 🔴 À prouver | close/history | P079,P080,P081 | Rendu non prouvé · localiser ou réaliser puis tester |
| S057 | 🔴 À prouver | close/reopen | P080 | Rendu non prouvé · localiser ou réaliser puis tester |
| S058 | 🟡 Partiel | dashboard/home | P004,P018,P123,P124 | Fonction apparentée · qualifier le rendu |
| S059 | 🔴 À prouver | dashboard/kpi-detail | P123 | Rendu non prouvé · localiser ou réaliser puis tester |
| S060 | 🔴 À prouver | fiscal/calendar | P082,P084 | Rendu non prouvé · localiser ou réaliser puis tester |
| S061 | 🔴 À prouver | fiscal/dsf | P085 | Rendu non prouvé · localiser ou réaliser puis tester |
| S062 | 🔴 À prouver | fiscal/dsf-check | P087 | Rendu non prouvé · localiser ou réaliser puis tester |
| S063 | 🔴 À prouver | fiscal/dsf-editor | P086,P087 | Rendu non prouvé · localiser ou réaliser puis tester |
| S064 | 🔴 À prouver | fiscal/dsf-export | P087,P088 | Rendu non prouvé · localiser ou réaliser puis tester |
| S065 | 🔴 À prouver | fiscal/dsf-history | P089 | Rendu non prouvé · localiser ou réaliser puis tester |
| S066 | 🔴 À prouver | fiscal/dsf-mapping | P086 | Rendu non prouvé · localiser ou réaliser puis tester |
| S067 | 🔴 À prouver | fiscal/dsf-receipt | P088,P089 | Rendu non prouvé · localiser ou réaliser puis tester |
| S068 | 🔴 À prouver | fiscal/dsf-template | P085,P086 | Rendu non prouvé · localiser ou réaliser puis tester |
| S069 | 🔴 À prouver | fiscal/portal | P088 | Rendu non prouvé · localiser ou réaliser puis tester |
| S070 | 🔴 À prouver | fiscal/regime | P002,P082 | Rendu non prouvé · localiser ou réaliser puis tester |
| S071 | 🔴 À prouver | fiscal/task | P084 | Rendu non prouvé · localiser ou réaliser puis tester |
| S072 | 🔴 À prouver | fiscal/tax-detail | P083,P090 | Rendu non prouvé · localiser ou réaliser puis tester |
| S073 | 🔴 À prouver | fiscal/tax-evidence | P090 | Rendu non prouvé · localiser ou réaliser puis tester |
| S074 | 🔴 À prouver | fiscal/taxes | P083,P090 | Rendu non prouvé · localiser ou réaliser puis tester |
| S075 | 🔴 À prouver | group/consolidation | P094,P096 | Rendu non prouvé · localiser ou réaliser puis tester |
| S076 | 🔴 À prouver | group/consolidation-review | P096 | Rendu non prouvé · localiser ou réaliser puis tester |
| S077 | 🔴 À prouver | group/entities | P094 | Rendu non prouvé · localiser ou réaliser puis tester |
| S078 | 🔴 À prouver | import/preview | P012,P016,P020,P050,P104 | Rendu non prouvé · localiser ou réaliser puis tester |
| S079 | 🔴 À prouver | import/result | P016,P104 | Rendu non prouvé · localiser ou réaliser puis tester |
| S080 | 🔴 À prouver | import/start | P012,P016,P104 | Rendu non prouvé · localiser ou réaliser puis tester |
| S081 | 🔴 À prouver | inbox/capture | P018,P019 | Rendu non prouvé · localiser ou réaliser puis tester |
| S082 | 🔴 À prouver | inbox/documents | P019,P020 | Rendu non prouvé · localiser ou réaliser puis tester |
| S083 | 🔴 À prouver | inbox/review | P019 | Rendu non prouvé · localiser ou réaliser puis tester |
| S084 | 🔴 À prouver | integrations/catalog | P098,P099,P100,P101 | Rendu non prouvé · localiser ou réaliser puis tester |
| S085 | 🔴 À prouver | integrations/errors | P103 | Rendu non prouvé · localiser ou réaliser puis tester |
| S086 | 🔴 À prouver | integrations/events | P041,P061,P102 | Rendu non prouvé · localiser ou réaliser puis tester |
| S087 | 🔴 À prouver | integrations/link | P098,P099,P100,P101,P105 | Rendu non prouvé · localiser ou réaliser puis tester |
| S088 | 🔴 À prouver | integrations/replay | P103 | Rendu non prouvé · localiser ou réaliser puis tester |
| S089 | 🔴 À prouver | integrations/revoke | P105 | Rendu non prouvé · localiser ou réaliser puis tester |
| S090 | 🔴 À prouver | inventory/cost-adjustment | P065 | Rendu non prouvé · localiser ou réaliser puis tester |
| S091 | 🔴 À prouver | inventory/valuation | P061,P065 | Rendu non prouvé · localiser ou réaliser puis tester |
| S092 | 🔴 À prouver | notification/detail | P128 | Rendu non prouvé · localiser ou réaliser puis tester |
| S093 | 🔴 À prouver | notification/inbox | P115,P128 | Rendu non prouvé · localiser ou réaliser puis tester |
| S094 | 🟡 Partiel | offline/conflicts | P107 | Erreur 503 et reprise sur formulaire validées. Restent les refus multiples et les droits par exercice. |
| S095 | 🟡 Partiel | offline/home | P106 | Fonction apparentée · qualifier le rendu |
| S096 | 🟡 Partiel | offline/queue | P106,P107 | Fonction apparentée · qualifier le rendu |
| S097 | 🔴 À prouver | org/access | P003,P006 | Rendu non prouvé · localiser ou réaliser puis tester |
| S098 | 🔴 À prouver | org/audit | P006,P097,P127 | Rendu non prouvé · localiser ou réaliser puis tester |
| S099 | 🔴 À prouver | org/create | P001,P007 | Rendu non prouvé · localiser ou réaliser puis tester |
| S100 | 🔴 À prouver | org/invite | P003 | Rendu non prouvé · localiser ou réaliser puis tester |
| S101 | 🔴 À prouver | org/setup | P002,P015 | Rendu non prouvé · localiser ou réaliser puis tester |
| S102 | 🔴 À prouver | org/switch | P004 | Rendu non prouvé · localiser ou réaliser puis tester |
| S103 | 🔴 À prouver | org/team | P003 | Rendu non prouvé · localiser ou réaliser puis tester |
| S104 | 🔴 À prouver | partners/detail | P014 | Rendu non prouvé · localiser ou réaliser puis tester |
| S105 | 🔴 À prouver | partners/list | P014 | Rendu non prouvé · localiser ou réaliser puis tester |
| S106 | 🔴 À prouver | profile/devices | P005 | Rendu non prouvé · localiser ou réaliser puis tester |
| S107 | 🔴 À prouver | profile/language | P112 | Rendu non prouvé · localiser ou réaliser puis tester |
| S108 | 🔴 À prouver | profile/notifications | P071 | Rendu non prouvé · localiser ou réaliser puis tester |
| S109 | 🔴 À prouver | profile/personal | P112 | Rendu non prouvé · localiser ou réaliser puis tester |
| S110 | 🔴 À prouver | profile/privacy | P110,P111 | Rendu non prouvé · localiser ou réaliser puis tester |
| S111 | 🔴 À prouver | profile/security | P005 | Rendu non prouvé · localiser ou réaliser puis tester |
| S112 | 🔴 À prouver | profile/settings | P112 | Rendu non prouvé · localiser ou réaliser puis tester |
| S113 | 🔴 À prouver | profile/theme | P112 | Rendu non prouvé · localiser ou réaliser puis tester |
| S114 | 🔴 À prouver | purchases/advance | P039 | Rendu non prouvé · localiser ou réaliser puis tester |
| S115 | 🔴 À prouver | purchases/bill-detail | P034,P036,P038,P040 | Rendu non prouvé · localiser ou réaliser puis tester |
| S116 | 🔴 À prouver | purchases/bill-edit | P034,P040 | Rendu non prouvé · localiser ou réaliser puis tester |
| S117 | 🔴 À prouver | purchases/bills | P034 | Rendu non prouvé · localiser ou réaliser puis tester |
| S118 | 🔴 À prouver | purchases/credit-note | P038 | Rendu non prouvé · localiser ou réaliser puis tester |
| S119 | 🔴 À prouver | purchases/expense-edit | P035 | Rendu non prouvé · localiser ou réaliser puis tester |
| S120 | 🔴 À prouver | purchases/expenses | P035 | Rendu non prouvé · localiser ou réaliser puis tester |
| S121 | 🔴 À prouver | purchases/payables | P036,P037 | Rendu non prouvé · localiser ou réaliser puis tester |
| S122 | 🔴 À prouver | purchases/payroll-review | P041,P042 | Rendu non prouvé · localiser ou réaliser puis tester |
| S123 | 🟡 Partiel | reconcile/detail | P052,P053,P054 | Détail des lignes concordantes et du reste à justifier dans la fiche. Reste le dossier de rapprochement durable. |
| S124 | 🔴 À prouver | reconcile/import | P050 | Rendu non prouvé · localiser ou réaliser puis tester |
| S125 | 🔴 À prouver | reconcile/list | P050,P051 | Rendu non prouvé · localiser ou réaliser puis tester |
| S126 | 🔴 À prouver | reconcile/suggestion | P051,P052 | Rendu non prouvé · localiser ou réaliser puis tester |
| S127 | 🔴 À prouver | reconcile/summary | P055 | Rendu non prouvé · localiser ou réaliser puis tester |
| S128 | 🔴 À prouver | reconcile/undo | P054 | Rendu non prouvé · localiser ou réaliser puis tester |
| S129 | 🔴 À prouver | reports/cashflow | P078 | Rendu non prouvé · localiser ou réaliser puis tester |
| S130 | 🔴 À prouver | reports/catalog | P126 | Rendu non prouvé · localiser ou réaliser puis tester |
| S131 | 🔴 À prouver | reports/export | P024,P055,P081,P095,P110,P126 | Rendu non prouvé · localiser ou réaliser puis tester |
| S132 | 🔴 À prouver | reports/filters | P126 | Rendu non prouvé · localiser ou réaliser puis tester |
| S133 | 🔴 À prouver | reports/notes | P078 | Rendu non prouvé · localiser ou réaliser puis tester |
| S134 | 🔴 À prouver | reports/statement-detail | P077 | Rendu non prouvé · localiser ou réaliser puis tester |
| S135 | 🔴 À prouver | reports/statements | P077 | Rendu non prouvé · localiser ou réaliser puis tester |
| S136 | 🟡 Partiel | sales/credit-note | P027 | Fonction apparentée · qualifier le rendu |
| S137 | 🟡 Partiel | sales/invoice-detail | P026,P027,P028,P032 | TTC et numéro de facture contrôlés sur la fiche. Restent les pièces et les devises. |
| S138 | 🟡 Partiel | sales/invoice-edit | P026,P032 | Facture et échéance saisies depuis le formulaire de recette. Reste le contrôle du parcours par rôle. |
| S139 | 🟡 Partiel | sales/invoices | P026 | Fonction apparentée · qualifier le rendu |
| S140 | 🟡 Partiel | sales/quote-detail | P025 | Devis saisi et relu sur le serveur de recette. Restent les règles d’acceptation et la preuve de rendu. |
| S141 | 🟡 Partiel | sales/quotes | P025 | Fonction apparentée · qualifier le rendu |
| S142 | 🟡 Partiel | sales/receipt | P028 | Fonction apparentée · qualifier le rendu |
| S143 | 🟡 Partiel | sales/receivable-detail | P029,P031 | Fonction apparentée · qualifier le rendu |
| S144 | 🟡 Partiel | sales/receivables | P029,P030 | Reste à justifier et références non pointées. Reste la liste des créances par échéance. |
| S145 | 🔴 À prouver | sales/reminder | P029 | Rendu non prouvé · localiser ou réaliser puis tester |
| S146 | 🔴 À prouver | settings/backup | P108 | Rendu non prouvé · localiser ou réaliser puis tester |
| S147 | 🔴 À prouver | settings/backup-detail | P108,P109 | Rendu non prouvé · localiser ou réaliser puis tester |
| S148 | 🔴 À prouver | settings/plan | P114 | Rendu non prouvé · localiser ou réaliser puis tester |
| S149 | 🔴 À prouver | settings/plan-detail | P114 | Rendu non prouvé · localiser ou réaliser puis tester |
| S150 | 🔴 À prouver | settings/restore-preview | P109 | Rendu non prouvé · localiser ou réaliser puis tester |
| S151 | 🔴 À prouver | settings/retention | P111 | Rendu non prouvé · localiser ou réaliser puis tester |
| S152 | 🔴 À prouver | staff/finance/health | P120 | Rendu non prouvé · localiser ou réaliser puis tester |
| S153 | 🔴 À prouver | staff/finance/integrations | P120 | Rendu non prouvé · localiser ou réaliser puis tester |
| S154 | 🔴 À prouver | staff/finance/tenant-detail | P119 | Rendu non prouvé · localiser ou réaliser puis tester |
| S155 | 🔴 À prouver | staff/finance/tenants | P119 | Rendu non prouvé · localiser ou réaliser puis tester |
| S156 | 🔴 À prouver | staff/releases/detail | P121 | Rendu non prouvé · localiser ou réaliser puis tester |
| S157 | 🔴 À prouver | staff/releases/list | P121 | Rendu non prouvé · localiser ou réaliser puis tester |
| S158 | 🔴 À prouver | staff/releases/publish | P121 | Rendu non prouvé · localiser ou réaliser puis tester |
| S159 | 🔴 À prouver | support/help | P113 | Rendu non prouvé · localiser ou réaliser puis tester |
| S160 | 🔴 À prouver | support/ticket-detail | P118 | Rendu non prouvé · localiser ou réaliser puis tester |
| S161 | 🔴 À prouver | support/tickets | P113,P118 | Rendu non prouvé · localiser ou réaliser puis tester |
| S162 | 🔴 À prouver | treasury/account-detail | P046 | Rendu non prouvé · localiser ou réaliser puis tester |
| S163 | 🔴 À prouver | treasury/accounts | P046,P122 | Rendu non prouvé · localiser ou réaliser puis tester |
| S164 | 🔴 À prouver | treasury/cash | P043,P044 | Rendu non prouvé · localiser ou réaliser puis tester |
| S165 | 🔴 À prouver | treasury/cash-close | P045 | Rendu non prouvé · localiser ou réaliser puis tester |
| S166 | 🔴 À prouver | treasury/cash-movement | P044 | Rendu non prouvé · localiser ou réaliser puis tester |
| S167 | 🔴 À prouver | treasury/cash-open | P043 | Rendu non prouvé · localiser ou réaliser puis tester |
| S168 | 🔴 À prouver | treasury/count | P045 | Rendu non prouvé · localiser ou réaliser puis tester |
| S169 | 🔴 À prouver | treasury/financing | P049,P073 | Rendu non prouvé · localiser ou réaliser puis tester |
| S170 | 🔴 À prouver | treasury/financing-detail | P049 | Rendu non prouvé · localiser ou réaliser puis tester |
| S171 | 🔴 À prouver | treasury/forecast | P048,P072 | Rendu non prouvé · localiser ou réaliser puis tester |
| S172 | 🔴 À prouver | treasury/home | P122 | Rendu non prouvé · localiser ou réaliser puis tester |
| S173 | 🔴 À prouver | treasury/payment-record | P028,P032,P037,P040,P042 | Rendu non prouvé · localiser ou réaliser puis tester |
| S174 | 🔴 À prouver | treasury/scenario | P048,P073 | Rendu non prouvé · localiser ou réaliser puis tester |
| S175 | 🔴 À prouver | treasury/transfer | P047 | Rendu non prouvé · localiser ou réaliser puis tester |
| S176 | 🔴 À prouver | treasury/transfer-review | P047 | Rendu non prouvé · localiser ou réaliser puis tester |
| S177 | 🔴 À prouver | update/available | P115,P116 | Rendu non prouvé · localiser ou réaliser puis tester |
| S178 | 🔴 À prouver | update/download | P116 | Rendu non prouvé · localiser ou réaliser puis tester |
| S179 | 🔴 À prouver | update/install | P117 | Rendu non prouvé · localiser ou réaliser puis tester |
| S180 | 🔴 À prouver | update/status | P117 | Rendu non prouvé · localiser ou réaliser puis tester |
| S181 | 🔴 À prouver | update/verify | P116,P117 | Rendu non prouvé · localiser ou réaliser puis tester |

</details>

## Historique conservé

### Stabilisation des écrans de saisie

La [première campagne 0.13](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51744776321) a relevé un conflit lors du calcul de la mise en page Compose. Le candidat retenu reprend le défilement sur le fil principal Android après les lectures de stockage. Le test attend l’enregistrement local et interagit avec chaque champ à sa position dans la liste. Une campagne réussie documente ce scénario sur un émulateur. Il reste à observer sa stabilité sur plusieurs appareils et lors des interruptions réseau.

La [vérification intermédiaire](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51745783925) a montré qu’atteindre le récapitulatif ne rendait pas toujours visible le bouton sous le clavier. Le test fait désormais défiler le formulaire jusqu’au bouton et vérifie sa visibilité avant de l’utiliser.

La [première tentative de démarrage du laboratoire](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746713728/job/159969978621) a rencontré un port Docker déjà occupé sur la machine GitHub. La seule tâche de l’émulateur a été relancée à code constant.

## Historique BULK 12 · Saisie connectée

[Candidat Android 0.12](https://github.com/kenzimayaka-glitch/NAXA/commit/a205790504641edf4f1b15156ab216fcd4512454) · [Campagne](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51743937877). Les trois contrôles ont réussi avec onze tests instrumentés. La version suivante ajoute l’essai de correction entre deux comptes.

## Historique BULK 11 · qualification sur GitHub Actions

Le [candidat Android 0.11 40aa46e0](https://github.com/kenzimayaka-glitch/NAXA/commit/40aa46e099991916a601b078becdb347a4d73249) a été relancé sans changement de code. Les trois tâches ont réussi après le blocage initial avant démarrage. Le commit de continuité qui suit ne change pas le candidat.

[Campagne GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51725599850) · [Archive de débogage](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51725599850/artifacts/17826130645) · [Rapport Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51725599850/artifacts/17826465882). Les artefacts peuvent expirer.

### Ce que les preuves couvrent

- Compilation et tests unitaires Android. Les trois filtres intégrés sont « En retard », « En litige », « Devis expirés ».
- Dix tests instrumentés sous Android 15, dont la session isolée, la reprise, la navigation vers une fiche et le journal métier. Le scénario de synchronisation construit 5 opérations par code, les transmet, les relit, les rejoue puis vérifie le refus d’une modification divergente.
- Supabase temporaire sur les machines GitHub. Les tests ciblent notamment l’ordre, l’isolation entre utilisateurs, les doublons et la révocation. La migration 004_book.sql est qualifiée uniquement dans cet environnement.
- L’APK téléchargeable reste une démonstration locale. L’interface connectée utilise une configuration éphémère dans la tâche de recette. Aucun déploiement permanent.



Le tableau ci-dessus prévaut sur les anciens statuts et les consignes de relance antérieures.

<details>
<summary>Réserves et notes des passes précédentes</summary>

### Reste à faire pour la validation intégrale

Le registre recense 128 parcours et 181 surfaces. Ce sont des objectifs de couverture. Les groupes ci-dessous incluent des fonctions partielles et des validations encore à produire. Les résultats automatisés ne prouvent pas chaque variante par rôle ou chaque écran.

| Parcours | Domaine | Réserve à fermer |
|---|---|---|
| P001–P017 | Dossiers et référentiels | Isoler sociétés, sites et exercices, contrôler les habilitations du cabinet et valider le plan de comptes, les tiers et soldes d’ouverture. |
| P018–P024 | Pièces et journal | Qualifier scan, PDF, détection de doublons et pièces sources. Exiger un validateur distinct, refuser les périodes closes, tracer les contrepassations et protéger les exports. |
| P025–P042 | Ventes et achats | Vérifier les barèmes et taxes, les factures, avoirs, preuves des règlements partiels, impayés, litiges, lettrage, devises, dettes et justificatifs fournisseurs. |
| P043–P055 | Trésorerie | Boucler les sessions de caisse, imports de relevés, rapprochements banque et Mobile Money, rejets et écarts. |
| P056–P073 | Actifs et pilotage | Qualifier immobilisations, amortissements, baux, stock financier, axes analytiques, budgets et alertes. |
| P074–P097 | États, fiscalité et groupe | Valider les clôtures, états et consolidations. Faire vérifier le régime, le modèle DSF applicable, les annexes et les calculs avant tout dépôt réel. |
| P098–P128 | Interopérabilité et support | Contrôler migrations, sauvegarde et restauration, confidentialité, intégrations, abonnements, mises à jour et assistance. |

### Critères transversaux de sortie

1. Relier chaque parcours et surface à une preuve sur le même candidat. Contrôler rôle autorisé et refusé, site, saisie, relecture, absence de doublon, erreur, conflit et retour.
2. Vérifier les filtres par interactions réelles, puis comparer les captures et mouvements aux références du dépôt et du stockage. Couvrir langues, mode sombre, texte agrandi, TalkBack, rotation, retour prédictif et mouvement réduit.
3. Tester plusieurs appareils et comptes concurrents, coupure réseau, arrêt complet et redémarrage, révocation pendant un envoi et restauration. La file des brouillons et le journal métier ont des mécanismes différents. Vérifier la reprise du journal hors de son écran.
4. Préparer les migrations et la restauration permanentes, les contrôles métier et le suivi d’exploitation. Qualifier la signature, l’installation et la mise à jour sur téléphone physique avant diffusion. Conserver les recettes sur GitHub Actions et Supabase isolé jusqu’à instruction contraire.

Les bilans précédents restent ci-dessous pour la traçabilité. Leurs réserves de transmission du journal sont partiellement levées par la campagne ci-dessus.

## Historique BULK 10 · Ventes et échéances

[Branche work/naxa-finance](https://github.com/kenzimayaka-glitch/NAXA/tree/work/naxa-finance) · [candidat 0.10 6fe9e29c](https://github.com/kenzimayaka-glitch/NAXA/commit/6fe9e29c328c25d4110958c7a2445c9be6d7cd7e) · [continuité précédente](https://github.com/kenzimayaka-glitch/NAXA/commit/8c9d539e9e450fae7fd51d5a50f88dbae812aa05). Le commit documentaire suivant conserve le code testé.

### Fonctions ajoutées

Depuis l’accueil ou le tiroir, ouvrir « Ventes et échéances ». Créer un dossier par « Devis », vérifier les valeurs calculées puis enregistrer localement. Rechercher le dossier, ouvrir sa fiche et toucher une ligne pour lire ses valeurs. Simulation commerciale. Ni émission fiscale ni écriture comptable automatique.

| Opération | Données |
|---|---|
| Devis | Référence devis, Client, Montant HT XAF, Taxe XAF, Version du barème, Validité AAAA-MM-JJ |
| Facture | Référence facture, Date AAAA-MM-JJ, Échéance AAAA-MM-JJ |
| Avoir | Référence avoir, Montant XAF, Justification |
| Règlement | Référence externe, Montant XAF, Date AAAA-MM-JJ |
| Litige | Motif, Responsable |

Les références P025–P029 indiquent la partie du registre abordée. Ces opérations ne constituent pas des parcours intégralement qualifiés. Les données de ce module utilisent un fichier chiffré séparé pour la démonstration et pour chaque espace connecté. La déconnexion avec effacement supprime aussi ce journal local.

### Preuves et réserves

[GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51700706933) · [APK de démonstration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51700706933/artifacts/17814862692) · [Rapport Android 15](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51700706933/artifacts/17814329109). Les trois tâches ont réussi. Cinq tests unitaires supplémentaires couvrent l’enchaînement, un cas invalide, une référence absente, le rejeu et le résumé. Le neuvième test instrumenté ouvre le module depuis l’accueil, consulte une fiche préremplie et compare le résumé au journal relu. La saisie de chaque formulaire et les animations ne sont pas intégralement testées.

La taxe et sa version sont saisies manuellement. Le règlement déclaré réduit uniquement le solde simulé. Restent la preuve du règlement, les règles fiscales vérifiées, le circuit de validation, le lettrage et l’émission autorisée.

Le journal ajouté en BULK 10 ne passe pas par la file serveur des brouillons antérieurs. Ajouter les habilitations, les contrôles de version et les accusés serveur propres au module avant usage partagé. Garder les instances de recette isolées sur GitHub Actions. Vérifier le geste de retour, les listes, l’historique dépliable et les mouvements sur appareil, avec les références vidéo du dépôt et du stockage citées plus bas. Conserver les réserves non fermées des lots précédents, notamment la couverture du registre, les langues, les essais physiques et la production.

## Historique BULK 9

Branche [work/naxa-finance](https://github.com/kenzimayaka-glitch/NAXA/tree/work/naxa-finance) · [candidat Android 0.9 328b1f37](https://github.com/kenzimayaka-glitch/NAXA/commit/328b1f372438e4b392b38452bbe68479ac95f762) · [base documentaire 0ff45b5e](https://github.com/kenzimayaka-glitch/NAXA/commit/0ff45b5ec6cf2fda3d6320282d9a21653d537862). La mise à jour documentaire suit le code testé. Vérifier ces deux références à la reprise.

[Campagne GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697957589) · [APK local de démonstration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697957589/artifacts/17812569850) · [Rapport des huit tests instrumentés Android 15](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697957589/artifacts/17813647933). Les trois tâches ont réussi sur le candidat. Le fichier de configuration de la connexion est généré uniquement sur la machine de recette Android, séparément du paquet distribué.

### Session et données

La migration database/003_session.sql vérifie le droit d’écriture du compte sur le site de recette avant l’ouverture de l’espace. La recette serveur vérifie également le refus après révocation. La session est en mémoire côté interface. La file de travail conserve les données nécessaires chiffrées par compte et site. Les anciens brouillons du mode local ne sont pas attribués au compte.

Le test Compose ouvre une session par e-mail et mot de passe, charge un brouillon préparé dans l’espace privé, attend la confirmation de WorkManager, ferme la session après confirmation explicite et relit les données locales. Il vérifie que la copie du dossier et les accusés privés ont disparu, et que les brouillons de démonstration sont inchangés. La déconnexion demande aussi la révocation distante de la session courante sans garantir son succès en cas de coupure.

### Réserves actuelles

- Vérifier les périodes ouvertes, le rôle distinct du validateur, les règles de clôture et les exports privés. Aucune écriture postée, aucune DSF déclarée.
- La vérification de site porte sur le droit d’écriture des brouillons. Compléter la matrice des rôles métier, le changement de site, l’expiration en cours d’utilisation et les conflits entre opérateurs.
- Qualifier la coupure réseau réelle, le redémarrage du téléphone, la fermeture avec travail en cours et le renouvellement des jetons. L’effacement volontaire peut supprimer des modifications non transmises.
- Conserver le cahier des charges, le prompt maître, les vidéos du dépôt et l’audit du stockage référencés plus bas. Restent les parcours non couverts, les captures par état, la comparaison des mouvements, TalkBack et les langues. Aucun déploiement permanent.
- À la prochaine passe, privilégier les parcours métier encore ouverts. Ne pas réimporter les dossiers initiaux. Les bilans antérieurs ci-dessous sont historiques.

## Historique BULK 8

La branche work/naxa-finance contient le candidat Android 0.8 [50d890df](https://github.com/kenzimayaka-glitch/NAXA/commit/50d890df10b2547b6103ff055306845af0eaceb4). Le commit documentaire ultérieur conserve le code testé. Avant la prochaine passe, comparer la tête de branche au candidat et à sa continuité.

[GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51696064618) · [APK de débogage](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51696064618/artifacts/17813671500) · [Rapport émulateur](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51696064618/artifacts/17812244479). Compilation et tests unitaires, Supabase isolé et émulateur Android 15 réussis. Les sept tests instrumentés incluent les six scénarios de la BULK 7.

### Ce qui change

La recette utilise une session temporaire pour mettre le dossier et ses opérations liées en file. WorkManager attend une connexion réseau et exécute les envois dans l’ordre des révisions. Les sessions, les dossiers, les opérations et les accusés de cette file sont chiffrés avec des clés séparées par compte et site. Une révision inchangée déjà confirmée est ignorée. Une erreur réseau temporaire permet une reprise différée avec temporisation croissante. Un refus HTTP 401 ou 403 entraîne la suppression des données de session de cette file.

Le test vérifie un premier envoi avec opérations liées, la réouverture de la file sans renvoi, le refus d’utiliser la session sur un autre site, l’absence d’accusé visible pour un autre compte, une deuxième révision et la purge explicite. Il ne simule ni redémarrage complet de l’appareil ni perte de connectivité physique.

L’interface distingue le mode local et affiche la dernière saisie. Les contrôles de détail exposent leur état déplié ou replié aux services d’accessibilité. Le retour depuis une fiche garde l’onglet d’origine sélectionné. La revue visuelle complète et la validation TalkBack restent ouvertes.

### Limites et suite

L’application distribuée fonctionne en mode local. La recette déclenche la mise en file depuis un compte fictif. Aucun identifiant de production ne doit être intégré à l’APK. Raccorder l’ouverture et la fermeture de session à la file, isoler également les anciens brouillons de démonstration sans les attribuer automatiquement, traiter les conflits de version et vérifier l’expiration des droits, le redémarrage, le retour réseau et la purge après déconnexion. La suppression explicite des données de file ne supprime pas les brouillons de démonstration.

## Historique BULK 7

Branche [work/naxa-finance](https://github.com/kenzimayaka-glitch/NAXA/tree/work/naxa-finance). Le candidat Android 0.7 [4f2d4206](https://github.com/kenzimayaka-glitch/NAXA/commit/4f2d42068a28c5d3fc189215ebc17f47d89ca5a2) prolonge le candidat 0.6 [7fa8bb7f](https://github.com/kenzimayaka-glitch/NAXA/commit/7fa8bb7f86b895f5436fd3d000d67a35a848860c). Le commit de continuité qui suit ne change pas le code. Vérifier la tête de branche avant toute reprise.

[Campagne GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693918900) · [Archive APK de débogage](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693918900/artifacts/17811288849) · [Rapport Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693918900/artifacts/17812143065). Les trois tâches ont réussi. Six tests instrumentés ont été exécutés sous Android 15. Les artefacts GitHub ont une durée de conservation limitée.

## Acquis et limites de preuve

| Lot | Fonction vérifiée ou livrée | Limite |
| --- | --- | --- |
| 1–2 | P021 · Écriture simple équilibrée. Correction et historique chiffrés. | Brouillons de test. |
| 3–4 | P023 · Simulation de contrepassation. Recherche et récapitulatif local. | Fonctions partielles, sans décision métier distante. |
| 5–6 | P024 et P107. File locale, contrôle du site, relecture de la source après reconnexion. | Identité et données éphémères sur les machines GitHub Actions. |
| 7 | Envoi des versions liées avec référence à la révision exacte du parent, retour serveur contrôlé, détail dépliable dans la file. | L’envoi est déclenché par le test instrumenté. Aucun serveur permanent dans l’APK. |

Les scripts database/001_drafts.sql et database/002_links.sql sont appliqués dans cet ordre en recette isolée. Les contrôles couvrent le rejet des doublons divergents, des versions manquantes, des nouvelles opérations sur parent dépassé et de l’accès hors périmètre. Un rejeu identique conserve le premier résultat. Le test de perte de réponse injecte une erreur après écriture. La reprise est bornée à trois essais pour les erreurs d’entrée-sortie et HTTP 502–504. Les refus métier ne sont pas relancés automatiquement.

## Réserves à reprendre

1. Vérifier les périodes ouvertes, le rôle distinct du validateur, les règles de clôture et les exports privés. Aucune écriture postée, aucune DSF déclarée.
2. Pour les accusés persistants et le travail en arrière-plan, se reporter au bilan BULK 8 ci-dessus. Les autres critères métier restent ouverts.
3. Le registre contient 128 parcours et 181 surfaces. Les identifiants mentionnés ci-dessus indiquent les fonctions abordées. La couverture complète par rôle, langue et état reste à établir. Ne pas déduire de pourcentage des tests techniques.
4. Conserver le cahier des charges et le prompt maître du dossier. Le détail dépliable reprend la logique liste–fiche des [vidéos de suivi et réservation](https://github.com/kenzimayaka-glitch/NAXA/tree/3cf18bda507d8229397532bb5f973796f32a9c65/VIDEOS). Voir aussi [l’audit des références stockées](https://github.com/kenzimayaka-glitch/NAXA/blob/3cf18bda507d8229397532bb5f973796f32a9c65/docs/apps/naxa-tv/AUDIT_UI_UX_CANALPLUS_NAXA_TV_2026-12-24.md). Restent la comparaison visuelle sur appareil, TalkBack, le retour prédictif annulé, les modes de mouvement et la localisation.
5. Aucun déploiement commercial. Utiliser uniquement GitHub Actions pour les recettes et conserver les instances temporaires isolées.

---

## Archive du cadrage initial du 24 décembre

Ce qui suit décrit la situation avant développement.

# CONTRE-AUDIT ET CONTINUITE NAXA Finance — 24/12/2026
Cadrage [P] vérifié structurellement: 16 familles, 128 IDs P uniques, 181 IDs S uniques, 7 surfaces My NAXA, cinq racines, tous P/S associés et colonnes complètes. Aucun code, test, déploiement ou conformité fiscale acquise. 
Réserves prioritaires: R01 validation prix/charte/logo/rôles/périmètre et coûts; R02 validation expert cadre fiscal/régime/exercice et modèle DSF officiel (2021 ne garantit rien), fonctions/annexes/formules/mappings; R03 aucune API de soumission ni FNE/agrément, ni transfert bancaire ou prêt autorisés; R04 connecteurs famille, données source et contrat idempotence/tenant à qualifier, paie agrégée et minimisation; R05 grand livre équilibré, contrôle soldes, devises et baux, immutabilité, période et correction, mandat cabinet; R06 reprise, migration/backup/restauration, retenir droits par version; R07 accessibilité, FR/EN et gestes natifs, APK complet et migrations, tests métier/régression avec preuve, aucun accès prod. 
Audit documentaire réel sur NAXA et FAMILLE-NAXA à commits fixes, voir sources. Audit concurrentiels = annonces, pas preuve d'exécution. Pas de nouvelle inspection vidéo intégrale revendiquée ; méthodologie et preuves de l'audit historique TV reprises. 
Reprise: lire CDC V0.1 et prompt, puis matrice P/S; sur autorisation, construire A identité/permissions/chart, B moteur/journal, C ventes/achats/caisse/reconciliations, D actifs/baux/budget/RH, E clôtures/DSF, F cabinet/intégrations, G offline/updates/accessibilité, H régression. Travailler lots indépendants simultanément et corriger périmètre de toute réserve puis relancer, un candidat cumulatif. Statut de toutes obligations PROPOSE_NON_EXECUTE. Réserver qualification légale et réelle au professionnel/habilitation et mandat.

### 24/12/2026 — Proposition de logo générée [P]
Le fichier [naxa-finance-logo.png](./naxa-finance-logo.png), PNG RGBA 1536 × 1024 (blob `4c1ef88b3e950d3d39756a86da0676966c7f3947`), est la **proposition visuelle candidate**. N géométrique à deux lignes de registre jade, mot-symbole NAXA Finance. Contrôle visuel effectué sur fond blanc, texte et symbole lisibles. L'identité, le slogan et la charte restent à faire valider par Mayak ; le PNG n'est pas un SVG vectoriel et ne constitue pas un jeu de ressources de production complet. Prévoir après validation des déclinaisons sombre, monogramme adaptatif Android, monochrome et signature horizontale à géométrie cohérente. Aucun code, changement de données ni déploiement.


</details>
