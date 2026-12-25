# NAXA Collect · Continuité du 25 décembre 2026

## BULK 16 · Comptage d’espèces et préparation du bordereau · 25 décembre 2026

**🟢 Recette ciblée réussie · 🟡 Technique partielle · 🔴 Commercial non validé**

Branche `work/naxa-collect` · [Reprise ad2f7d8e](https://github.com/kenzimayaka-glitch/NAXA/commit/ad2f7d8e427ae3b23f8ac72043b118d970934db4) · [Révision testée 60347a3d400035a9130c1abacebf5ac8d45c37af](https://github.com/kenzimayaka-glitch/NAXA/commit/60347a3d400035a9130c1abacebf5ac8d45c37af) · [GitHub Actions Jobly 51772959878 · tâche 160054510726](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772959878/job/160054510726)

| Parcours partiel | Résultat observé | Reste à qualifier |
| --- | --- | --- |
| P061 | L’agent compte trois billets de 1 000 et quatre de 500 XAF. Un écart de 500 XAF bloque le bordereau. Une autre référence, une permutation ou un autre signe de multiplication ne masquent pas un comptage identique dans le même dossier. | La caisse doit rapprocher la session, traiter le partiel et signer séparément. Aucun reçu ni encaissement. |

Le montant déclaré sur le bordereau est comparé aux espèces saisies. Une promesse existante de 5 000 XAF reste une promesse. Une seconde remise de composition identique nécessite une vérification humaine avant toute décision. Le premier essai de compilation a été remplacé par la recette sur la version corrigée du contrôle des coupures.

Le détail du dossier ouvre un registre local chiffré par espace de travail. Les références sont contrôlées avant enregistrement. La pièce est séparée du journal synchronisé. La déconnexion avec effacement la supprime de cet appareil.

5 tests JVM et 1 parcours tactile sur émulateur Android 15. La recette saisit une valeur invalide, ferme sans enregistrer, enregistre une pièce valide, rouvre le coffre, vérifie la séparation des espaces, bloque le doublon et confirme le retrait avec conservation de l’historique. Une ancienne version ne peut pas écraser le registre. Le journal métier reste inchangé et les opérations sont relues sur PostgreSQL 17 éphémère avec une identité de laboratoire.

[APK de démonstration hors ligne 0.16 et empreinte](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772959878/artifacts/17844255252) · [Rapports JVM et Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772959878/artifacts/17844135690)

SHA-256 de naxa-collect.apk · `ca779875007ab481d7b1b659ef2360daf565c5f3d11e0c845efe3ab8413112e9`

La démonstration est compilée sans les fichiers de configuration de recette. Le scénario connecté utilise une compilation distincte du même code et des données synthétiques. La signature de distribution et les essais sur terminaux physiques restent ouverts.

### Écart aux critères de livraison

Sur 99 parcours distincts, le registre de reprise recense 0 validation intégrale, 20 parcours partiels et 79 sans qualification suffisante. Le seuil de 90 % exige encore 90 dossiers de preuve complets. Un appui de code ou un essai limité à un seul rôle reste partiel. Aucun pourcentage d’avancement produit ne se déduit du nombre de tests réussis. Les bilans plus anciens conservent leur date et leur périmètre.

Aucune migration, modification de droits, écriture sur une base hébergée ou publication.

## BULK 15 · Retrait du consentement et correction de visite · 25 décembre 2026

**Technique 🟡 partiel · Commercial 🔴 non validé**

Reprise de [9adad6f9](https://github.com/kenzimayaka-glitch/NAXA/commit/9adad6f90fc41f18352e1b30a8aa77fd3d9dd754) sur la branche `work/naxa-collect`. Les preuves antérieures gardent leur portée sur les révisions indiquées.

### 🟢 Contrôles ciblés de P013, P058 et P071

Le contrôle du consentement s’applique au code d’origine et au code de remplacement d’une visite refusée. Une correction avec canal actif ne peut pas rétablir les rappels d’un client bloqué. Une visite sans canal reste rectifiable et la promesse reste distincte de l’encaissement. Le coffre du retrait est relu avant la correction.

7 contrôles JVM et 3 essais Android. Le scénario de conflit vérifie le refus PT409 et la reprise après HTTP 503 avec deux agents fictifs. L’autre parcours tactile vérifie le retrait local, la promesse inchangée et la relecture distante. Aucun rappel ni règlement réel.

Les deux instances du coffre tentent de remplacer la même version du journal dans le même processus. Une seule écriture est acceptée. La seconde ne modifie ni le journal ni l’archive des refus. Une nouvelle lecture permet une reprise. Cette protection locale complète la relecture distante effectuée séparément sur PostgreSQL 17 éphémère avec un émulateur Android 15.

Révision contrôlée · [d638cd133983d5daa30bb8bac85ae25cde61d1af](https://github.com/kenzimayaka-glitch/NAXA/commit/d638cd133983d5daa30bb8bac85ae25cde61d1af)  
Preuve GitHub Actions Jobly · [Actions 51764802838 · tâche 160028122140](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51764802838/job/160028122140)

[APK de démonstration hors ligne et empreinte](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51764802838/artifacts/17839903074) · [Rapports des essais](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51764802838/artifacts/17839399273)

SHA-256 de naxa-collect.apk · `07ba5ce6d8e29a7d7377500b7df8e226210da11e15013cdf871a08edf3222656`

La démonstration conserve la version Android 0.14. La signature de distribution et la mise à niveau sans perte restent à vérifier sur un candidat de livraison ultérieur.

### 🟡 Couverture métier et 🔴 conditions de livraison

Le retrait concerne ce compte et ce site sur cet appareil, jusqu’à la déconnexion. L’équipe de recouvrement doit propager le retrait entre agents, vérifier les pièces KYC, les justificatifs opérateur, la remise à deux et le rapprochement central. Le résultat de cette passe ne couvre pas à lui seul les 99 parcours. Les autres exigences conservent leur statut documenté. Aucune migration, publication ou écriture en production.


## BULK 14 · COL-02 et COL-09 · Retrait local des rappels

**🟢 Contrôles ciblés réussis · 🟡 Produit technique partiel · 🔴 Mise en service non validée**

| Contrôle et révision | Résultat sur GitHub Actions Jobly |
| --- | --- |
| 🟢 [Correction tactile · e50ff51d](https://github.com/kenzimayaka-glitch/NAXA/commit/e50ff51d8a7fdd4078da6101ed832ad2ebd26894) · [GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51752740826/job/159989181026) · [Rapport de contrôle](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51752740826/artifacts/17834958680) | P042, P092, S166 · Deux agents consignent le même code C901 à la même date. Après vérification, le client de recette du second dossier devient C-ACCESS-42. La date et le motif restent intacts. |
| 🟢 [Android 0.14 · ab8263ab](https://github.com/kenzimayaka-glitch/NAXA/commit/ab8263abdb346bf67965dfae35305ba6832b36cc) · [GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753388573/job/159991262205) · [Rapport de contrôle](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753388573/artifacts/17835443041) | P013, P071, S027 et S128 · L’émulateur affiche une promesse de 5 000 XAF et le rappel SMS souhaité. L’annulation laisse le registre vide. La confirmation bloque les rappels sur ce compte, ce site et cet appareil pour les dossiers du même code. Le retrait est horodaté dans un coffre distinct, effacé à la déconnexion. La promesse et son journal distant restent inchangés. Aucun envoi ni encaissement. |

**Correction de la dernière ligne refusée.** Deux agents fictifs opèrent sur le même site. PostgreSQL refuse le doublon (PT409). L’interface bloque une valeur inchangée et présente l’ancien et le nouveau champ avant confirmation. Après annulation, une nouvelle tentative reçoit une erreur HTTP 503 au contrôle d’accès. La saisie reste disponible et le journal reste inchangé. La confirmation suivante réussit. Les assertions comparent les deux journaux relus sur le serveur, le refus archivé dans le coffre local et la séparation du compte invité. Les conflits antérieurs et les modifications de plusieurs champs demandent encore une revue.

**Recette métier.** Les cinq contrôles couvrent l’historique préservé, les visites du même client, l’isolation d’un autre code, une nouvelle promesse sans rappel et le refus d’une réactivation implicite. Le scénario Android vérifie aussi l’absence d’altération du journal métier relu sur le serveur. La modification du contrôle des saisies a nécessité de revérifier la correction tactile sur le même candidat.

**Livrable.** [APK de démonstration 0.14 et somme SHA-256](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753388573/artifacts/17835503026). Le paquet hors ligne est construit avant ajout des données de connexion du laboratoire. Le contrôle de l’archive vérifie leur absence. Les essais instrumentés utilisent ensuite une compilation de recette issue du même code, configurée pour la boucle locale.

- Révision du candidat Android 0.14 · `ab8263abdb346bf67965dfae35305ba6832b36cc`
- SHA-256 de naxa-collect.apk · `c02c224af7d59a0daa1b438a145918326bbde196201461f2c03a69c1061eda2b`
- Révision de la correction · `e50ff51d8a7fdd4078da6101ed832ad2ebd26894`

**Limites de la preuve.** Émulateur Android 15, PostgreSQL 17 éphémère et définitions SQL du projet sur runner GitHub hébergé. Le service HTTP et les identités sont simulés. Aucun accès hébergé, aucune migration Supabase ni opération réelle dans cette passe. Les campagnes antérieures sont conservées sur leurs révisions propres. Les artefacts GitHub ont une durée de conservation limitée.

**À reprendre.** L’équipe conformité doit préciser les finalités et règles de conservation. L’équipe identité doit propager le retrait au serveur et aux autres agents, puis contrôler la reconnexion. La preuve de règlement et la remise à deux restent distinctes. L’équipe Android doit encore qualifier langues, thèmes, grands caractères, TalkBack, gestes de retour, comparaison vidéo et mise à niveau sur appareil. La distribution signée et la réception commerciale exigent une validation distincte.


## Historique des preuves BULK 13 · COL-05 et COL-09 · Visites et promesses

**🟢 Trois contrôles techniques réussis · 🟡 Métier et interfaces à compléter · 🔴 Mise en service à qualifier**

[Android 0.13 · 050030b3](https://github.com/kenzimayaka-glitch/NAXA/commit/050030b3d6898dc4a14b6757bb46fd6cac17ecb8) · [Campagne GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746819054) · [APK de démonstration et tests unitaires](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746819054/artifacts/17832549815) · [Rapport de l’émulateur](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746819054/artifacts/17832953375)

| Contrôle du candidat | Résultat observé |
| --- | --- |
| 🟢 Saisie depuis Android 15 | Saisie d’un entretien puis d’une promesse de 8 500 XAF. L’écran affiche le prochain rendez-vous et le souhait de rappel par SMS. Aucun message ni encaissement. Chaque opération est relue sur le serveur de recette et dans le coffre associé au compte. Le coffre de démonstration reste inchangé. |
| 🟢 Contrôles côté serveur | Deux agents soumettent en parallèle une visite pour le même code, le même site et le même jour. Une seule est acceptée, même si la casse et les espaces extérieurs diffèrent. Un autre jour ou un autre site reste indépendant. Les dates invalides et la seconde promesse sont refusées. |
| 🟢 Refus et correction entre deux comptes | Deux agents tentent d’enregistrer la même visite. Le second reçoit un refus. La correction du code client fictif conserve la date, le canal et le résultat de l’entretien. Le second envoi est relu sans doublon. |
| 🟡 Parcours à compléter | Unicité par code déclaré, site et jour dans la recette. Restent la réconciliation des identités, le retrait du consentement, l’affectation et la supervision des tournées, la revue humaine et la preuve de règlement avant clôture. |

La campagne valide [la compilation et les tests unitaires](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746819054/job/159970314508), [les douze tests instrumentés sous Android 15](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746819054/job/159970314181) et [les essais sur Supabase temporaire](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746819054/job/159970314440). Le rapport répertorie 24 tests unitaires réussis, sans échec ni test ignoré. Le premier parcours utilise les contrôles de saisie Compose. Le scénario de correction appelle directement le client Android et le serveur isolé avec deux comptes fictifs. Le formulaire de correction a ensuite été contrôlé dans la campagne BULK 14, décrite plus haut.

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
| COL-01 | 🟡 Partiel | Institution et agences · P001–P009 | Accès de recette par site | Valider agrément, agences, mandats et seuils de délégation. |
| COL-02 | 🟡 Partiel | Clients et KYC · P010–P018 | Recherche par code client et registre chiffré des retraits locaux de consentement aux rappels | Contrôler identité, avis, représentants, doublons et retrait partagé entre appareils. |
| COL-03 | 🔴 À prouver | Produits et épargne · P019–P026 | Aucun résultat spécifique confirmé | Versionner produits, soldes, intérêts, plafonds et clôtures. |
| COL-04 | 🔴 À prouver | Crédit · P027–P039 | Aucun résultat spécifique confirmé | Séparer instruction, décision humaine, décaissement et remboursement. |
| COL-05 | 🟡 Partiel | Tournées · P040–P045 | Une visite par code client, site et jour, contrôlée entre agents | Qualifier affectation, couverture et supervision des remplacements. |
| COL-06 | 🟡 Partiel | Encaissements · P046–P052 | Montants préparés uniquement | Vérifier espèces, références Mobile Money et dépôts mixtes avant confirmation. |
| COL-07 | 🟡 Partiel | Carnets et reçus · P053–P059 | Rejeu sans doublon sur brouillons | Émettre et vérifier les reçus sur opérations confirmées, traiter les corrections. |
| COL-08 | 🔴 À prouver | Caisse · P060–P068 | Aucun résultat spécifique confirmé | Contrôler ouverture, remise à deux personnes, écarts et clôture. |
| COL-09 | 🟡 Partiel | Recouvrement · P069–P073 | Visite et promesse distinctes, vérification du canal, retrait des rappels par client dans le coffre du compte | Propager le retrait aux autres agents, transmettre la revue et exiger une preuve de paiement avant clôture. |
| COL-10 | 🔴 À prouver | Conformité · P074–P080 | Aucun résultat spécifique confirmé | Valider écritures PCEMF, contrôles KYC/LBC, exports et piste d’audit. |
| COL-11 | 🟡 Partiel | Espace client et rapports · P081–P089 | Récapitulatif provisoire agent | Qualifier risque, tableaux de bord, carnet client et réclamations. |
| COL-12 | 🟡 Partiel | Intégration et administration · P090–P099 | Synchronisation de recette isolée | Rapprocher le système central, restaurer une sauvegarde et tester My NAXA. |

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

[PARCOURS_NAXA_COLLECT_360.tsv](PARCOURS_NAXA_COLLECT_360.tsv) · [SURFACES_UI_UX_NAXA_COLLECT.tsv](SURFACES_UI_UX_NAXA_COLLECT.tsv)

| Périmètre | Total | 🟢 Intégralement validés | 🟡 Partiels | 🔴 À prouver |
| --- | --- | --- | --- | --- |
| Parcours | 99 | 0 | 19 | 80 |
| Interfaces et états | 181 | 0 | 17 | 164 |

Les fiches en jaune incluent les contrôles ciblés de BULK 14. Toutes les variantes, les rôles et les écrans de référence ne sont pas encore justifiés.

Ce classement documentaire est provisoire. Les scénarios techniques verts ne certifient aucun parcours complet à eux seuls. Pour passer au vert, associer à chaque ligne le SHA, le rôle, le résultat attendu et observé, le lien GitHub Actions et la preuve de relecture ou de rendu. Ne relancer que les contrôles manquants ou concernés par une modification.

<details>
<summary>Parcours métier · 99 points</summary>

Chaque parcours doit couvrir le cas nominal, les variantes et les refus du registre source, sans doublon ni faux succès.

| ID | Statut | Parcours | Acquis identifié | À vérifier ou compléter |
| --- | --- | --- | --- | --- |
| P001 | 🔴 À prouver | Vérifier agrément | Non démontré | Référence officielle, catégorie, périmètre et revue humaine · Non vérifié/expiré = désactivation production et brouillon synthétique uniquement |
| P002 | 🔴 À prouver | Configurer institution | Non démontré | Entité, agence, juridiction et devise XAF persistées · Pas d'institution fictive, accès tenant tiers refusé |
| P003 | 🔴 À prouver | Créer réseau agences et caisse | Non démontré | Création agence, site, caisse, horaires et droits distincts · Doublon/réaffectation, agence inactive interdite |
| P004 | 🔴 À prouver | Inviter personnel | Non démontré | Invitation unique, rôle limité, acceptée et relue · Expirée/refus/suspendu, pas de mot de passe transmis |
| P005 | 🟡 Partiel | Première connexion / identité | Connexion de recette | Session serveur, rôle, agence sélectionnée et droits visibles · Identité incorrecte, MFA requis, verrouillage réel |
| P006 | 🔴 À prouver | Récupérer compte | Non démontré | Réinitialisation autorisée, sessions révoquées · OTP expiré/rejeu, aucun compte révélé |
| P007 | 🟡 Partiel | Appareil et session | Session isolée et purge explicite | Appareil associé/retiré, anciens événements quarantainés · Perte/vol, token expiré, réponse tardive ignorée |
| P008 | 🟡 Partiel | Changer agence ou fermer session | Contrôle du site à la connexion | Contexte validé, purge cache ou déverrouillage borné · Drafts non synchronisés emportés nulle part, récupération supervisée |
| P009 | 🔴 À prouver | Délégation seuils et maker-checker | Non démontré | Règles versionnées, double acteur et droits serveur · Auto-validation, élévation et hors scope refusés |
| P010 | 🟡 Partiel | Chercher client existant | Recherche sur les codes de visites | ID stable, agence et droits, résultat actualisé · Homonymes, dossier incomplet, cache périmé |
| P011 | 🔴 À prouver | Créer candidature client commerçant | Non démontré | Minimisation, activité/marché et pièces nécessaires, consentement/notice, brouillon clairement marqué · Absence identité/autorisation, OCR à confirmer, offline non validé |
| P012 | 🔴 À prouver | Contrôler KYC et doublon | Non démontré | Revue indépendante datée, dossier approuvé ou refus motivé · Faux positif, preuve manquante, réexamen |
| P013 | 🟡 Partiel | Mettre à jour dossier / consentement | Retrait local des rappels, daté par code client, dans le coffre de l’agent et du site. Journal original conservé | Vérifier identité, historique serveur, droits et diffusion interagents du retrait après reconnexion |
| P014 | 🔴 À prouver | Mandat représentant/ayant droit | Non démontré | Identité et mandat vérifiés, portée et expiration · Contesté/expiré, aucun bénéficiaire arbitraire |
| P015 | 🔴 À prouver | Créer groupe de commerçants | Non démontré | Groupe, adhésions, individuel et collectif distingués · Consentement absent ou responsable non habilité |
| P016 | 🔴 À prouver | Affecter clients/groupe à agent | Non démontré | Affectation datée et relue sans double délégation · Passage agence, suppression d'accès immédiat et cache |
| P017 | 🔴 À prouver | Suspendre/réactiver dossier | Non démontré | Motif et habilitation, blocage opérations concernées · Gel litige/AML discret, pas suppression transactions |
| P018 | 🔴 À prouver | Demande accès/rectification | Non démontré | Demande horodatée, traitement autorisé, rétention légale · Suppression interdite si rétention justifiée, accès tiers |
| P019 | 🔴 À prouver | Définir produit d'épargne | Non démontré | Catégorie/autorisation, min/max, frais/taux/arrondi/version et approbation · Produit interdit à la catégorie, calcul non validé |
| P020 | 🔴 À prouver | Ouvrir compte d'épargne | Non démontré | Validation KYC et règles produit, compte officiel identifié · Pas d'ouverture hors ligne définitive, refus catégorie |
| P021 | 🔴 À prouver | Lire solde et historique épargne | Non démontré | Solde autoritatif à heure de référence, attente séparée · Cache daté, solde non disponible, hors rôle |
| P022 | 🔴 À prouver | Calculer intérêts/frais autorisés | Non démontré | Base/taux versionnés, référence et écriture approuvée dans SI · Pas d'arrondi arbitraire, recalcul idempotent, correction |
| P023 | 🔴 À prouver | Dépôt à terme et échéance | Non démontré | Échéance et clause rupture confirmées par SI · Retrait anticipé refus/revue humaine, pas de pénalité inventée |
| P024 | 🔴 À prouver | Souscrire ou céder parts | Non démontré | Parts distinctes épargne/fonds, statut, flux autorisé · Cession/retrait selon statuts approuvés, pas de portefeuille NAXA |
| P025 | 🔴 À prouver | Demander retrait sur compte | Non démontré | Vérification solde/disponibilité/identité + autorisation et résultat externe réel · Insuffisant/compte gelé, aucune validation offline |
| P026 | 🔴 À prouver | Clôturer compte | Non démontré | Solde soldé et autorisation, rétention pièces · Attentes/litige ou dépôt à terme non clos |
| P027 | 🔴 À prouver | Configurer produit crédit | Non démontré | Barème/frais/taux/TEG/échéancier et version contrôlés · Catégorie non autorisée, barème ou calcul non validé |
| P028 | 🔴 À prouver | Déposer demande de crédit individuelle | Non démontré | Montant/objet/pièces/dossier versionné, candidature reçue · Hors scope/refus KYC, brouillon offline sans accord |
| P029 | 🔴 À prouver | Demande crédit groupé | Non démontré | Chaque membre/obligation/mandat et solidarité contractuelle distincts · Consentement membre manquant, refus groupe; pas dette collective inventée |
| P030 | 🔴 À prouver | Analyse de capacité et dossier risque | Non démontré | Flux déclarés/sources et dettes vérifiés, analyse manuelle tracée · Information insuffisante, aucune décision par IA |
| P031 | 🔴 À prouver | Gérer garantie/avaliste | Non démontré | Garantie identifiée et statut/consentement avaliste vérifiés · Garant non consentant, aucune saisie automatique |
| P032 | 🔴 À prouver | Approuver/refuser/conditionner crédit | Non démontré | Décision humaine à quorum/rôle, raison et historique, pas création de dette sans validation · Conflit intérêt, auto-validation ou plafond dépassé refus |
| P033 | 🔴 À prouver | Présenter offre/contrat et accepter | Non démontré | Version contrat, taux/frais/total et échéancier présentés, signature conforme EMF · Rétractation selon règle, pas de signature fictive |
| P034 | 🔴 À prouver | Finaliser dossier décaissement | Non démontré | Contrat signé, conditions, validateur distinct, demande au SI/PSP habilité · Conditions non remplies, cash non autorisé, pas de transfert automatique |
| P035 | 🔴 À prouver | Réconcilier décaissement externe | Non démontré | Référence source et résultat autoritatif, encours relu · Déclaration ou SMS seul = en attente, référence incohérente |
| P036 | 🔴 À prouver | Consulter échéancier et allocation | Non démontré | Capital/intérêt/frais distingués, allocation contractuelle, arrondi correct · Échéancier périmé/refusér ; pas d'allocation offline définitive |
| P037 | 🔴 À prouver | Demander moratoire/rééchelonnement | Non démontré | Situation client documentée, double validation et nouvel échéancier versionné · Ancien contrat conservé, aucune rétroactivité silencieuse |
| P038 | 🔴 À prouver | Passer en perte/provision | Non démontré | Instruction officielle approuvée, créance/état distincts et journal · Ne pas considérer comme paiement ni calcul prudentiel sans référentiel |
| P039 | 🔴 À prouver | Clôture et libération de garanties | Non démontré | Solde autoritatif nul et aucune attente, décision et état suivi · Remboursement contesté ou allocation incohérente bloque |
| P040 | 🔴 À prouver | Planifier et affecter tournée | Non démontré | Arrêts, clients, horaires, agent et périmètre, ordre modifiable · Conflit agent/date, hors agence, pas suivi GPS continu |
| P041 | 🟡 Partiel | Préparer tournée et synchroniser | File locale et contrôle de site | Dossiers minimum, epoch, version, droits et plafond offline reçus · Connexion absente au premier démarrage, scope expiré |
| P042 | 🟡 Partiel | Effectuer visite commerçant | Visite horodatée, motif, résultat et résolution tactile du conflit sur le code client | Présence horodatée et motif, localisation ponctuelle seulement si permise · Client absent / refus / GPS non permis ; pas point fictif |
| P043 | 🟡 Partiel | Modifier ordre/visite ratée | Report, créneau et responsable | Motif, prochain créneau et responsabilité relus · Fermé, contestation, gel ou désaffectation |
| P044 | 🔴 À prouver | Suivre couverture et affecter secours | Non démontré | Pointage réel dernier événement, pas traces GPS permanentes, réaffectation autorisée · Absence réseau = inconnu, ancien agent révoqué |
| P045 | 🟡 Partiel | Fin de tournée et récapitulatif | Bilan provisoire de tournée | Comptes visités, reçus locaux, écarts/attente et prochaine action · Reçus non synchronisés, cash non remis, fermeture provisoire |
| P046 | 🟡 Partiel | Sélectionner compte et intention | Saisie du compte en brouillon | Dépôt/épargne, remboursement crédit ou part permise, échéance et rôle · Montant hors contrat, catégorie/refus, compte du tiers |
| P047 | 🟡 Partiel | Constater dépôt cash | Préparation sans encaissement | Comptage accepté, canal espèces, événement unique et reçu EMF selon politique · Refus/doublon/montant incohérent, preuve provisoire offline |
| P048 | 🔴 À prouver | Remboursement cash partiel ou total | Non démontré | Échéance/partiel relu après confirmation SI, allocation et reste séparés · Montant supérieur, surpaiement selon règle, pas règlement intégral fictif |
| P049 | 🔴 À prouver | Déclarer versement MM externe | Non démontré | Bénéficiaire exact officiel, libellé, référence/montant et preuve structurée · SMS ou capture seul = déclaration, pas de PIN/USSD automatisé |
| P050 | 🔴 À prouver | Confirmer preuve MM/banque | Non démontré | Confirmation indépendante officielle, matching référence/devise/compte et idempotence · Annulé, reversed, mismatch, preuve tiers ou doublon en litige |
| P051 | 🔴 À prouver | Versement mixte plusieurs canaux | Non démontré | Une ligne/état par mode, total confirmé et attente distincts · Un canal en attente empêche clôture globale ; annulation liée |
| P052 | 🔴 À prouver | Feuille de collecte groupe | Non démontré | Déclaration et validation individuelle par compte, total dérivé · Manquant/partiel/refus, pas de crédit de masse fictif |
| P053 | 🔴 À prouver | Imprimer/partager reçu sécurisé | Non démontré | Reçu identifié, PDF/QR opaque, consentement canal, preuve renommée si provisoire · BLE absent/refus, téléchargement alternatif, pas d'impression présumée |
| P054 | 🔴 À prouver | Vérifier reçu/annulation | Non démontré | Code et possession/identité contrôlés, état/canal/institution vérifiés · QR invalide/expiré, reçu tiers masqué, révocation visible |
| P055 | 🟡 Partiel | Corriger collecte avant confirmation | Correction versionnée de brouillon | Demande versionnée, acteur distinct, confirmation officielle · Pas d'édition écriture confirmée, doublon/rejeu refusé |
| P056 | 🔴 À prouver | Demander contrepassation confirmée | Non démontré | Événement compensateur lié à original, preuve et état reçu mis à jour · Original immuable, jamais suppression ou remboursement automatique |
| P057 | 🔴 À prouver | Gérer versement inconnu | Non démontré | Quarantaine, référence, décision d'imputation indépendante · Pas de transfert à autre client au hasard, trace complète |
| P058 | 🟡 Partiel | Reprendre après réponse perdue | Rejeu avec accusé sur données de recette | ACK exact eventId, relecture même enregistrement sans doublon · Timeout serveur, conflit et état non confirmé |
| P059 | 🟡 Partiel | Voir carnet de collecte du jour | Récapitulatif des montants préparés | Totaux espèces confirmées/reçues attente/MM séparés par site · Aucune addition provisoire au solde officiel |
| P060 | 🔴 À prouver | Ouvrir session caisse | Non démontré | Fonds départ approuvé, compteur et devise, un opérateur/session selon règle · Écart initial/permissions, double ouverture refusée |
| P061 | 🔴 À prouver | Préparer et remettre espèces terrain | Non démontré | Bordereau par agent/session, décompte billets, signataires distincts · Montant partiel, remise non reçue, écarts |
| P062 | 🔴 À prouver | Accepter remise agent | Non démontré | Réception physique indépendante et signature, liste événements liée · Écart déclaré, accepter avec exception seulement après autorité |
| P063 | 🔴 À prouver | Résoudre écart de caisse | Non démontré | Motif/pièce et double validation, écart demeure jusqu'au rapprochement · Remise manquante, litige, aucune compensation fictive |
| P064 | 🔴 À prouver | Collecter dépôt/repaiement guichet | Non démontré | Mêmes règles qu'en tournée, affectation guichet · Caisse close, plafond, scope, canal non autorisé |
| P065 | 🔴 À prouver | Transférer coffre / caisse inter-agence | Non démontré | Ordre institutionnel, réception distincte et bordereau source/destination · En transit, écart/retard, aucun transfert automatique |
| P066 | 🔴 À prouver | Rapprocher banque/MM et représentations | Non démontré | Import officiel valide, checksum, matching/doublon/réconciliation · Mandat absent, écart/unmatched conservé |
| P067 | 🔴 À prouver | Clôturer session caisse | Non démontré | Comptage physique, attendu recalculé, écart soumis, état relu · Attentes/cash manquant ou document incomplet, clôture bloquée |
| P068 | 🔴 À prouver | Consolider liquidité agences | Non démontré | As-of, cash physique, SI, transit et prévisions distincts · Source ancienne, pas de prévisions comme disponibles |
| P069 | 🟡 Partiel | Prioriser échéances et retards | Filtres des échéances et promesses | Dues/PAR source autoritative, tâche au bon agent, priorisation non punitive · Litige/gel/retard de sync = pause |
| P070 | 🟡 Partiel | Entretien amiable et contact choisi | Saisie et relecture du canal et du rendez-vous, contrôle concurrent de la visite | Consentement vérifié et révocable, arrêt de la relance et supervision |
| P071 | 🟡 Partiel | Consigner promesse de versement | Montant et date déclarés, rappel conditionné au canal et bloqué après retrait local. Aucun encaissement | Modification consentie, traitement des promesses non tenues et contrôle de la preuve de règlement |
| P072 | 🟡 Partiel | Escalader difficulté/incident | Motif et responsable de revue | Revue humaine, vulnérabilité minimale, options compatibles · Gel contestation, aucun message menaçant ou saisie |
| P073 | 🔴 À prouver | Clore tâche sur règlement vérifié | Non démontré | État officiel relu, raison de clôture et trace · Paiement attendu/disputé = demeure ouvert |
| P074 | 🔴 À prouver | Journal opérations / piste d'audit | Non démontré | Débit/crédit ou référence SI, source et pièce, immuabilité · Non confirmé exclu, aucune écriture comptabilité simulée |
| P075 | 🔴 À prouver | Mapper PCEMF et valider écriture | Non démontré | Version référentiel EMF validée, équilibrage et source, approbation · Plan générique inadmissible, total non équilibré, période close |
| P076 | 🔴 À prouver | Exporter vers core/compta | Non démontré | Lot signé si autorisé, contrôles totaux, ACK exact, journal et reprise · Fichier refusé/doublon, import hors environnement |
| P077 | 🔴 À prouver | Clôture période et réouverture exceptionnelle | Non démontré | Tous écarts analysés, double validation, verrou de période · Écarts non résolus, réouverture avec motif et audit |
| P078 | 🔴 À prouver | Préparer états PCEMF/prudentiels | Non démontré | Version référentiel applicable, revue comptable et validation humaine · Modèle non confirmé, aucune soumission officielle auto |
| P079 | 🔴 À prouver | Contrôles KYC/LBC et cas sensibles | Non démontré | Cas restreint, décision habilitée, escalade réglementaire hors service · Pas de divulgation agent/client, ni signalement automatique |
| P080 | 🔴 À prouver | Auditer anomalie et preuves | Non démontré | Traçabilité acteur, site, événement, avant/après et motif, lecture seule · Données minimisées, export autorisé, pas effacement |
| P081 | 🔴 À prouver | Performance tournée/collecteur | Non démontré | Nombre clients visités/retards, reçu et remis, périodes, hors ligne distinct · Aucun taux inventé ni score coercitif; objectifs non incitatifs aux excès |
| P082 | 🔴 À prouver | Portefeuille risque PAR et vieillissement | Non démontré | Encours à risque/scope/denominateur/version, date d'arrêté, formule approuvée · Aucun solde source = indicateur indisponible, pas zéro fictif |
| P083 | 🔴 À prouver | Pilotage épargne/crédit/parts agence | Non démontré | Totaux autoritatifs par site/produit/canal, navigation détail · Cache ancien, agrégats et droits stricts |
| P084 | 🔴 À prouver | Table KPI et export période | Non démontré | Filtres, source, périodes, rapport validé · Révoqué/inter-tenant, génération/retour et expiration |
| P085 | 🔴 À prouver | Accès carnet individuel et obligations | Non démontré | Compte vérifié, solde officiel as-of, reçus et attente séparés · Client tiers/refus, session locale bornée |
| P086 | 🔴 À prouver | Consulter crédit et échéances | Non démontré | Date et reste à payer officiel, conditions et contacts EMF · Valeur périmée signalée, pas de décision de crédit |
| P087 | 🔴 À prouver | Demander dépôt/retrait/document | Non démontré | Demande à EMF, état et référence, aucune transaction autonome · Requête en attente/annulée, hors droits |
| P088 | 🔴 À prouver | Déposer réclamation ou preuve écart | Non démontré | Ticket, accusé de réception, propriétaire, délais selon EMF, traitement · Litige bloque relances; pièces minimisées, pas de partage tiers |
| P089 | 🔴 À prouver | Notifications et préférences | Non démontré | Opt-in canal, texte minimal, liens authentifiés · Refus permission, offline, référence sensible masquée |
| P090 | 🔴 À prouver | Configurer et tester connecteur core | Non démontré | Contrat versionné, tenant/env et permissions, test QA synthétique · Aucune API inventée, pas prod ni clé app |
| P091 | 🔴 À prouver | Importer initial accounts et échéances | Non démontré | Contrôle totaux, données synthétiques puis migration autorisée validée, mapping · Doublon/mismatch, rollback d'import selon contrat, pas d'acte automatique |
| P092 | 🟡 Partiel | Traiter conflit local/serveur | Reprise tactile du code après refus par le serveur et interruption, avant et après correction relus | Supervision des corrections sensibles et arbitrage des versions divergentes |
| P093 | 🔴 À prouver | Sauvegarde et restauration testée | Non démontré | Export chiffré et restauration QA contrôlée par tenant, RPO/RTO mesurés · Données production/tenant tiers interdites, aucune fuite |
| P094 | 🔴 À prouver | Limiter quotas et interruption service | Non démontré | Capacité réelle, alertes et repli sans perte, lecture sous conformité · Pas d'appel payant, écriture bloquée si source indisponible |
| P095 | 🔴 À prouver | Notifications de mise à jour APK | Non démontré | Version/poids/ajouts réels, téléchargement autorisé, digest/certificat et installateur Android explicite, version relue · Refus/annulation/tamper/compatibilité, brouillons compatibles conservés |
| P096 | 🔴 À prouver | Piloter abonnement institution | Non démontré | Abonnement institution facturé séparément, scope et note, pas fonds clients · Pas de coupure arbitraire des traces et droits de réclamation |
| P097 | 🔴 À prouver | Traiter assistance bornée | Non démontré | Ticket entité et métadonnées minimales, consentement et traçabilité · Pas accès portefeuilles, aucun nouveau rôle My NAXA |
| P098 | 🔴 À prouver | Version et qualification QA | Non démontré | Manifeste signé et preuve QA, distinction annonce/version, autorisations existantes · Version non qualifiée/retrait, pas distribution réelle ici |
| P099 | 🔴 À prouver | Suivre incident sécurité | Non démontré | Signalement, chronologie, confinement/revue et procédure interne · Pas de PII en alerte, accès strict et décision notification réglementaire humaine |

</details>

<details>
<summary>Interfaces et états · 181 points</summary>

Le jaune indique une fonction ou un composant apparenté, sans confirmation visuelle de l’écran complet. Pour chaque ligne, vérifier les droits, les états vide, chargement, erreur et hors ligne, puis joindre les captures FR/EN et la vidéo des gestes applicables.

| ID | Statut | Interface | Parcours liés | Acquis et prochaine action |
| --- | --- | --- | --- | --- |
| S001 | 🔴 À prouver | Accès — Présentation et choix institution/entrée | P001 | Rendu non prouvé · localiser ou réaliser puis tester |
| S002 | 🔴 À prouver | Institution — Agrément | P001 | Rendu non prouvé · localiser ou réaliser puis tester |
| S003 | 🔴 À prouver | Institution — État institution/connexion | P001, P002 | Rendu non prouvé · localiser ou réaliser puis tester |
| S004 | 🔴 À prouver | Institution — Création institution | P002 | Rendu non prouvé · localiser ou réaliser puis tester |
| S005 | 🔴 À prouver | Institution — Paramètres validés | P002 | Rendu non prouvé · localiser ou réaliser puis tester |
| S006 | 🔴 À prouver | Institution — Agences | P003 | Rendu non prouvé · localiser ou réaliser puis tester |
| S007 | 🔴 À prouver | Institution — Fiche agence | P003 | Rendu non prouvé · localiser ou réaliser puis tester |
| S008 | 🔴 À prouver | Caisse et trésorerie — Guichets | P003, P060 | Rendu non prouvé · localiser ou réaliser puis tester |
| S009 | 🔴 À prouver | Équipe — Personnel | P004 | Rendu non prouvé · localiser ou réaliser puis tester |
| S010 | 🔴 À prouver | Équipe — Invitation | P004 | Rendu non prouvé · localiser ou réaliser puis tester |
| S011 | 🔴 À prouver | Équipe — Droits | P004, P009 | Rendu non prouvé · localiser ou réaliser puis tester |
| S012 | 🟡 Partiel | Accès — Connexion | P005, P006 | Fonction apparentée · qualifier le rendu |
| S013 | 🔴 À prouver | Accès — Validation identité | P005, P006 | Rendu non prouvé · localiser ou réaliser puis tester |
| S014 | 🟡 Partiel | Accueil | P005, P041, P083 | Fonction apparentée · qualifier le rendu |
| S015 | 🔴 À prouver | Accès — Récupération | P006 | Rendu non prouvé · localiser ou réaliser puis tester |
| S016 | 🔴 À prouver | Équipe — Appareils | P007 | Rendu non prouvé · localiser ou réaliser puis tester |
| S017 | 🔴 À prouver | Équipe — Révocation | P007 | Rendu non prouvé · localiser ou réaliser puis tester |
| S018 | 🟡 Partiel | Accès — État session | P007, P008 | Fonction apparentée · qualifier le rendu |
| S019 | 🔴 À prouver | Mon espace — Accueil | P008 | Rendu non prouvé · localiser ou réaliser puis tester |
| S020 | 🔴 À prouver | Mon espace — Choix périmètre | P008 | Rendu non prouvé · localiser ou réaliser puis tester |
| S021 | 🔴 À prouver | Institution — Règles versionnées | P009, P094 | Rendu non prouvé · localiser ou réaliser puis tester |
| S022 | 🔴 À prouver | Équipe — Validation indépendante | P009 | Rendu non prouvé · localiser ou réaliser puis tester |
| S023 | 🔴 À prouver | Clients / KYC — Liste et recherche | P010 | Rendu non prouvé · localiser ou réaliser puis tester |
| S024 | 🔴 À prouver | Clients / KYC — Détail | P010, P012, P013, P014, P016, P017, P020, P042 | Rendu non prouvé · localiser ou réaliser puis tester |
| S025 | 🔴 À prouver | Clients / KYC — Dossier candidature | P011 | Rendu non prouvé · localiser ou réaliser puis tester |
| S026 | 🔴 À prouver | Clients / KYC — Pièces KYC | P011 | Rendu non prouvé · localiser ou réaliser puis tester |
| S027 | 🟡 Partiel | Clients / KYC — Consentement et notice | P011, P013 | Retrait et confirmation intégrés à la fiche. Restent la notice complète, les finalités et le statut distant. |
| S028 | 🔴 À prouver | Clients / KYC — État de revue | P011 | Rendu non prouvé · localiser ou réaliser puis tester |
| S029 | 🔴 À prouver | Clients / KYC — Revue KYC | P012, P014 | Rendu non prouvé · localiser ou réaliser puis tester |
| S030 | 🔴 À prouver | Clients / KYC — Détection doublon | P012 | Rendu non prouvé · localiser ou réaliser puis tester |
| S031 | 🔴 À prouver | Clients / KYC — Modification | P013 | Rendu non prouvé · localiser ou réaliser puis tester |
| S032 | 🔴 À prouver | Clients / KYC — Mandats | P014 | Rendu non prouvé · localiser ou réaliser puis tester |
| S033 | 🔴 À prouver | Groupes — Liste et recherche | P015 | Rendu non prouvé · localiser ou réaliser puis tester |
| S034 | 🔴 À prouver | Groupes — Créer | P015 | Rendu non prouvé · localiser ou réaliser puis tester |
| S035 | 🔴 À prouver | Groupes — Détail | P015, P029, P052 | Rendu non prouvé · localiser ou réaliser puis tester |
| S036 | 🔴 À prouver | Tournées — Affectation | P016, P040, P044 | Rendu non prouvé · localiser ou réaliser puis tester |
| S037 | 🔴 À prouver | Tournées — Détail | P016, P040, P041, P042, P043, P044, P045 | Rendu non prouvé · localiser ou réaliser puis tester |
| S038 | 🔴 À prouver | Clients / KYC — Revue statut | P017 | Rendu non prouvé · localiser ou réaliser puis tester |
| S039 | 🔴 À prouver | Espace client — Confidentialité | P018 | Rendu non prouvé · localiser ou réaliser puis tester |
| S040 | 🔴 À prouver | Conformité — Droits des personnes | P018 | Rendu non prouvé · localiser ou réaliser puis tester |
| S041 | 🔴 À prouver | Espace client — Mes demandes | P018, P087, P088 | Rendu non prouvé · localiser ou réaliser puis tester |
| S042 | 🔴 À prouver | Produits — Catalogue | P019, P027 | Rendu non prouvé · localiser ou réaliser puis tester |
| S043 | 🔴 À prouver | Produits — Édition produit | P019, P022 | Rendu non prouvé · localiser ou réaliser puis tester |
| S044 | 🔴 À prouver | Produits — Validation indépendante | P019, P027 | Rendu non prouvé · localiser ou réaliser puis tester |
| S045 | 🔴 À prouver | Comptes — Ouverture | P020, P023 | Rendu non prouvé · localiser ou réaliser puis tester |
| S046 | 🔴 À prouver | Comptes — Détail | P020, P021, P025, P026 | Rendu non prouvé · localiser ou réaliser puis tester |
| S047 | 🔴 À prouver | Comptes — Relevé | P021, P024, P026 | Rendu non prouvé · localiser ou réaliser puis tester |
| S048 | 🔴 À prouver | Comptes — Aperçu calcul | P022 | Rendu non prouvé · localiser ou réaliser puis tester |
| S049 | 🔴 À prouver | Comptes — Validation calcul | P022, P024 | Rendu non prouvé · localiser ou réaliser puis tester |
| S050 | 🔴 À prouver | Comptes — Dépôt à terme | P023 | Rendu non prouvé · localiser ou réaliser puis tester |
| S051 | 🔴 À prouver | Caisse et trésorerie — Demande retrait | P023, P025 | Rendu non prouvé · localiser ou réaliser puis tester |
| S052 | 🔴 À prouver | Comptes — Parts sociales | P024 | Rendu non prouvé · localiser ou réaliser puis tester |
| S053 | 🔴 À prouver | Caisse et trésorerie — Validation retrait | P025 | Rendu non prouvé · localiser ou réaliser puis tester |
| S054 | 🔴 À prouver | Caisse et trésorerie — Résultat retrait | P025 | Rendu non prouvé · localiser ou réaliser puis tester |
| S055 | 🔴 À prouver | Comptes — Demande clôture | P026 | Rendu non prouvé · localiser ou réaliser puis tester |
| S056 | 🔴 À prouver | Produits — Paramètres crédit | P027 | Rendu non prouvé · localiser ou réaliser puis tester |
| S057 | 🔴 À prouver | Crédit — Liste et recherche | P028 | Rendu non prouvé · localiser ou réaliser puis tester |
| S058 | 🔴 À prouver | Crédit — Dossier crédit | P028 | Rendu non prouvé · localiser ou réaliser puis tester |
| S059 | 🔴 À prouver | Crédit — État dossier | P028, P029, P030, P032 | Rendu non prouvé · localiser ou réaliser puis tester |
| S060 | 🔴 À prouver | Crédit — Crédit groupé | P029 | Rendu non prouvé · localiser ou réaliser puis tester |
| S061 | 🔴 À prouver | Crédit — Analyse risque | P030, P031 | Rendu non prouvé · localiser ou réaliser puis tester |
| S062 | 🔴 À prouver | Crédit — Comité | P030, P032, P037 | Rendu non prouvé · localiser ou réaliser puis tester |
| S063 | 🔴 À prouver | Crédit — Garanties | P031, P039 | Rendu non prouvé · localiser ou réaliser puis tester |
| S064 | 🔴 À prouver | Crédit — Décision | P032, P033 | Rendu non prouvé · localiser ou réaliser puis tester |
| S065 | 🔴 À prouver | Crédit — Offre | P033 | Rendu non prouvé · localiser ou réaliser puis tester |
| S066 | 🔴 À prouver | Crédit — Accord contrat | P033, P034 | Rendu non prouvé · localiser ou réaliser puis tester |
| S067 | 🔴 À prouver | Crédit — Demande décaissement | P034 | Rendu non prouvé · localiser ou réaliser puis tester |
| S068 | 🔴 À prouver | Crédit — Autorisation décaissement | P034, P035 | Rendu non prouvé · localiser ou réaliser puis tester |
| S069 | 🔴 À prouver | Crédit — Preuve décaissement | P035 | Rendu non prouvé · localiser ou réaliser puis tester |
| S070 | 🔴 À prouver | Crédit — Détail | P035, P036, P037, P038, P039, P073, P082 | Rendu non prouvé · localiser ou réaliser puis tester |
| S071 | 🔴 À prouver | Crédit — Échéancier | P036, P037 | Rendu non prouvé · localiser ou réaliser puis tester |
| S072 | 🔴 À prouver | Crédit — Aperçu allocation | P036, P048 | Rendu non prouvé · localiser ou réaliser puis tester |
| S073 | 🔴 À prouver | Crédit — Restructuration | P037, P072 | Rendu non prouvé · localiser ou réaliser puis tester |
| S074 | 🔴 À prouver | Crédit — Classement risque | P038 | Rendu non prouvé · localiser ou réaliser puis tester |
| S075 | 🔴 À prouver | Comptabilité — Validation indépendante | P038, P056, P075, P077 | Rendu non prouvé · localiser ou réaliser puis tester |
| S076 | 🔴 À prouver | Crédit — Clôture | P039 | Rendu non prouvé · localiser ou réaliser puis tester |
| S077 | 🔴 À prouver | Tournées — Calendrier | P040 | Rendu non prouvé · localiser ou réaliser puis tester |
| S078 | 🟡 Partiel | Synchronisation — File | P041, P058, P092 | Fonction apparentée · qualifier le rendu |
| S079 | 🟡 Partiel | Tournées — Visite | P042, P043 | Fonction apparentée · qualifier le rendu |
| S080 | 🟡 Partiel | Tournées — Replanification | P043 | Fonction apparentée · qualifier le rendu |
| S081 | 🔴 À prouver | Tournées — Supervision | P044, P081 | Rendu non prouvé · localiser ou réaliser puis tester |
| S082 | 🟡 Partiel | Tournées — Fin tournée | P045 | Fonction apparentée · qualifier le rendu |
| S083 | 🔴 À prouver | Caisse et trésorerie — Remise espèces | P045, P061 | Rendu non prouvé · localiser ou réaliser puis tester |
| S084 | 🟡 Partiel | Collecte — Accueil | P046 | Fonction apparentée · qualifier le rendu |
| S085 | 🔴 À prouver | Collecte — Choix compte | P046, P064 | Rendu non prouvé · localiser ou réaliser puis tester |
| S086 | 🔴 À prouver | Collecte — Intention | P046, P047, P048, P049, P051 | Rendu non prouvé · localiser ou réaliser puis tester |
| S087 | 🔴 À prouver | Collecte — Constat espèces | P047, P048 | Rendu non prouvé · localiser ou réaliser puis tester |
| S088 | 🔴 À prouver | Collecte — Revue montant | P047, P051, P064 | Rendu non prouvé · localiser ou réaliser puis tester |
| S089 | 🔴 À prouver | Collecte — Reçu | P047, P048, P050, P051, P052, P053, P064 | Rendu non prouvé · localiser ou réaliser puis tester |
| S090 | 🔴 À prouver | Collecte — Déclaration mobile money | P049 | Rendu non prouvé · localiser ou réaliser puis tester |
| S091 | 🔴 À prouver | Collecte — Preuve | P049, P050 | Rendu non prouvé · localiser ou réaliser puis tester |
| S092 | 🔴 À prouver | Collecte — Rapprochement mobile money | P050, P057 | Rendu non prouvé · localiser ou réaliser puis tester |
| S093 | 🔴 À prouver | Collecte — Ventilation | P051 | Rendu non prouvé · localiser ou réaliser puis tester |
| S094 | 🔴 À prouver | Collecte — Feuille collective | P052 | Rendu non prouvé · localiser ou réaliser puis tester |
| S095 | 🔴 À prouver | Collecte — Revue groupe | P052 | Rendu non prouvé · localiser ou réaliser puis tester |
| S096 | 🔴 À prouver | Collecte — Partager reçu | P053 | Rendu non prouvé · localiser ou réaliser puis tester |
| S097 | 🔴 À prouver | Espace client — Reçu | P053, P054, P088 | Rendu non prouvé · localiser ou réaliser puis tester |
| S098 | 🔴 À prouver | Espace client — Vérifier reçu | P054 | Rendu non prouvé · localiser ou réaliser puis tester |
| S099 | 🔴 À prouver | Collecte — Événement | P055, P056, P057, P058, P059 | Rendu non prouvé · localiser ou réaliser puis tester |
| S100 | 🔴 À prouver | Collecte — Demande correction | P055 | Rendu non prouvé · localiser ou réaliser puis tester |
| S101 | 🔴 À prouver | Collecte — Revue correction | P055 | Rendu non prouvé · localiser ou réaliser puis tester |
| S102 | 🔴 À prouver | Collecte — Demande contrepassation | P056 | Rendu non prouvé · localiser ou réaliser puis tester |
| S103 | 🔴 À prouver | Collecte — État contrepassation | P056 | Rendu non prouvé · localiser ou réaliser puis tester |
| S104 | 🔴 À prouver | Collecte — En attente imputation | P057 | Rendu non prouvé · localiser ou réaliser puis tester |
| S105 | 🟡 Partiel | Synchronisation — Élément synchronisation | P058, P092 | Fonction apparentée · qualifier le rendu |
| S106 | 🔴 À prouver | Collecte — Carnet journalier | P059 | Rendu non prouvé · localiser ou réaliser puis tester |
| S107 | 🔴 À prouver | Caisse et trésorerie — Ouverture | P060 | Rendu non prouvé · localiser ou réaliser puis tester |
| S108 | 🔴 À prouver | Caisse et trésorerie — Session | P060, P062, P064, P067 | Rendu non prouvé · localiser ou réaliser puis tester |
| S109 | 🔴 À prouver | Caisse et trésorerie — Décompte remise | P061 | Rendu non prouvé · localiser ou réaliser puis tester |
| S110 | 🔴 À prouver | Caisse et trésorerie — Bordereau | P061, P062 | Rendu non prouvé · localiser ou réaliser puis tester |
| S111 | 🔴 À prouver | Caisse et trésorerie — Valider remise | P062, P063 | Rendu non prouvé · localiser ou réaliser puis tester |
| S112 | 🔴 À prouver | Caisse et trésorerie — Liste écarts | P063 | Rendu non prouvé · localiser ou réaliser puis tester |
| S113 | 🔴 À prouver | Caisse et trésorerie — Détail écart | P063 | Rendu non prouvé · localiser ou réaliser puis tester |
| S114 | 🔴 À prouver | Caisse et trésorerie — Coffre | P065, P068 | Rendu non prouvé · localiser ou réaliser puis tester |
| S115 | 🔴 À prouver | Caisse et trésorerie — Demande transfert | P065 | Rendu non prouvé · localiser ou réaliser puis tester |
| S116 | 🔴 À prouver | Caisse et trésorerie — Autorisation transfert | P065 | Rendu non prouvé · localiser ou réaliser puis tester |
| S117 | 🔴 À prouver | Caisse et trésorerie — Résultat transfert | P065 | Rendu non prouvé · localiser ou réaliser puis tester |
| S118 | 🔴 À prouver | Caisse et trésorerie — Rapprochement | P066 | Rendu non prouvé · localiser ou réaliser puis tester |
| S119 | 🔴 À prouver | Caisse et trésorerie — Importer relevé | P066 | Rendu non prouvé · localiser ou réaliser puis tester |
| S120 | 🔴 À prouver | Caisse et trésorerie — Détail rapprochement | P066 | Rendu non prouvé · localiser ou réaliser puis tester |
| S121 | 🔴 À prouver | Caisse et trésorerie — Clôture | P067 | Rendu non prouvé · localiser ou réaliser puis tester |
| S122 | 🔴 À prouver | Caisse et trésorerie — Autoriser clôture | P067 | Rendu non prouvé · localiser ou réaliser puis tester |
| S123 | 🔴 À prouver | Rapports — Liquidité | P068 | Rendu non prouvé · localiser ou réaliser puis tester |
| S124 | 🟡 Partiel | Suivi amiable — Liste suivi | P069 | Fonction apparentée · qualifier le rendu |
| S125 | 🟡 Partiel | Suivi amiable — Dossier | P069, P070, P071, P072, P073 | Fonction apparentée · qualifier le rendu |
| S126 | 🟡 Partiel | Suivi amiable — Contact | P070 | Choix du canal depuis le formulaire sur émulateur. Reste le retrait du consentement. |
| S127 | 🟡 Partiel | Suivi amiable — Historique suivi | P070, P071 | Fonction apparentée · qualifier le rendu |
| S128 | 🟡 Partiel | Suivi amiable — Promesse | P071 | Demandes de rappel visibles avant retrait et bloquées ensuite. Qualifier la révision de la promesse. |
| S129 | 🟡 Partiel | Suivi amiable — Escalade | P072 | Fonction apparentée · qualifier le rendu |
| S130 | 🔴 À prouver | Suivi amiable — Résultat suivi | P073 | Rendu non prouvé · localiser ou réaliser puis tester |
| S131 | 🔴 À prouver | Comptabilité — Journal | P074, P075, P076 | Rendu non prouvé · localiser ou réaliser puis tester |
| S132 | 🔴 À prouver | Comptabilité — Écriture | P074 | Rendu non prouvé · localiser ou réaliser puis tester |
| S133 | 🔴 À prouver | Audit — Événement audité | P074, P080 | Rendu non prouvé · localiser ou réaliser puis tester |
| S134 | 🔴 À prouver | Comptabilité — Mapping | P075 | Rendu non prouvé · localiser ou réaliser puis tester |
| S135 | 🔴 À prouver | Comptabilité — Export | P076 | Rendu non prouvé · localiser ou réaliser puis tester |
| S136 | 🔴 À prouver | Intégrations — Lots | P076 | Rendu non prouvé · localiser ou réaliser puis tester |
| S137 | 🔴 À prouver | Comptabilité — Période comptable | P077 | Rendu non prouvé · localiser ou réaliser puis tester |
| S138 | 🔴 À prouver | Comptabilité — Clôture | P077 | Rendu non prouvé · localiser ou réaliser puis tester |
| S139 | 🔴 À prouver | Rapports — États réglementaires | P078 | Rendu non prouvé · localiser ou réaliser puis tester |
| S140 | 🔴 À prouver | Rapports — Validation état | P078 | Rendu non prouvé · localiser ou réaliser puis tester |
| S141 | 🔴 À prouver | Rapports — Export | P078, P084 | Rendu non prouvé · localiser ou réaliser puis tester |
| S142 | 🔴 À prouver | Conformité — File | P079 | Rendu non prouvé · localiser ou réaliser puis tester |
| S143 | 🔴 À prouver | Conformité — Dossier | P079, P099 | Rendu non prouvé · localiser ou réaliser puis tester |
| S144 | 🔴 À prouver | Conformité — Décision | P079 | Rendu non prouvé · localiser ou réaliser puis tester |
| S145 | 🔴 À prouver | Audit — Journal audit | P080 | Rendu non prouvé · localiser ou réaliser puis tester |
| S146 | 🔴 À prouver | Audit — Export | P080 | Rendu non prouvé · localiser ou réaliser puis tester |
| S147 | 🔴 À prouver | Rapports — Pilotage terrain | P081 | Rendu non prouvé · localiser ou réaliser puis tester |
| S148 | 🔴 À prouver | Rapports — Portefeuille | P082 | Rendu non prouvé · localiser ou réaliser puis tester |
| S149 | 🔴 À prouver | Rapports — Ancienneté | P082 | Rendu non prouvé · localiser ou réaliser puis tester |
| S150 | 🔴 À prouver | Rapports — Vue synthèse | P083, P084 | Rendu non prouvé · localiser ou réaliser puis tester |
| S151 | 🔴 À prouver | Rapports — Agence | P083 | Rendu non prouvé · localiser ou réaliser puis tester |
| S152 | 🔴 À prouver | Espace client — Accueil | P085, P087 | Rendu non prouvé · localiser ou réaliser puis tester |
| S153 | 🔴 À prouver | Espace client — Compte(s) | P085, P086 | Rendu non prouvé · localiser ou réaliser puis tester |
| S154 | 🔴 À prouver | Espace client — Relevé | P085, P086 | Rendu non prouvé · localiser ou réaliser puis tester |
| S155 | 🔴 À prouver | Espace client — Échéancier crédit | P086 | Rendu non prouvé · localiser ou réaliser puis tester |
| S156 | 🔴 À prouver | Espace client — Demande | P087 | Rendu non prouvé · localiser ou réaliser puis tester |
| S157 | 🔴 À prouver | Espace client — Réclamation | P088 | Rendu non prouvé · localiser ou réaliser puis tester |
| S158 | 🔴 À prouver | Espace client — Notifications | P089 | Rendu non prouvé · localiser ou réaliser puis tester |
| S159 | 🔴 À prouver | Mon espace — Préférences | P089 | Rendu non prouvé · localiser ou réaliser puis tester |
| S160 | 🔴 À prouver | Intégrations — Configuration | P090 | Rendu non prouvé · localiser ou réaliser puis tester |
| S161 | 🔴 À prouver | Intégrations — Recette contrat | P090 | Rendu non prouvé · localiser ou réaliser puis tester |
| S162 | 🔴 À prouver | Intégrations — État institution/connexion | P090, P093, P094 | Rendu non prouvé · localiser ou réaliser puis tester |
| S163 | 🔴 À prouver | Intégrations — Importer données | P091 | Rendu non prouvé · localiser ou réaliser puis tester |
| S164 | 🔴 À prouver | Intégrations — Mapping | P091 | Rendu non prouvé · localiser ou réaliser puis tester |
| S165 | 🔴 À prouver | Intégrations — Revue import | P091 | Rendu non prouvé · localiser ou réaliser puis tester |
| S166 | 🟡 Partiel | Synchronisation — Conflit | P092 | Annulation, coupure et reprise sur formulaire validées. Reste la revue des versions concurrentes par rôle. |
| S167 | 🔴 À prouver | Intégrations — Sauvegardes | P093 | Rendu non prouvé · localiser ou réaliser puis tester |
| S168 | 🔴 À prouver | Intégrations — Revue restauration | P093 | Rendu non prouvé · localiser ou réaliser puis tester |
| S169 | 🔴 À prouver | Mon espace — Modification | P095 | Rendu non prouvé · localiser ou réaliser puis tester |
| S170 | 🔴 À prouver | Mon espace — Téléchargement | P095 | Rendu non prouvé · localiser ou réaliser puis tester |
| S171 | 🔴 À prouver | Mon espace — Installation | P095 | Rendu non prouvé · localiser ou réaliser puis tester |
| S172 | 🔴 À prouver | My NAXA — Institutions | P096 | Rendu non prouvé · localiser ou réaliser puis tester |
| S173 | 🔴 À prouver | My NAXA — Abonnement | P096 | Rendu non prouvé · localiser ou réaliser puis tester |
| S174 | 🔴 À prouver | My NAXA — Facturation | P096 | Rendu non prouvé · localiser ou réaliser puis tester |
| S175 | 🔴 À prouver | My NAXA — Assistance | P097 | Rendu non prouvé · localiser ou réaliser puis tester |
| S176 | 🔴 À prouver | My NAXA — Détail ticket | P097 | Rendu non prouvé · localiser ou réaliser puis tester |
| S177 | 🔴 À prouver | My NAXA — Versions | P098 | Rendu non prouvé · localiser ou réaliser puis tester |
| S178 | 🔴 À prouver | My NAXA — Contrôle version | P098 | Rendu non prouvé · localiser ou réaliser puis tester |
| S179 | 🔴 À prouver | My NAXA — Publication version | P098 | Rendu non prouvé · localiser ou réaliser puis tester |
| S180 | 🔴 À prouver | Institution — Incidents | P099 | Rendu non prouvé · localiser ou réaliser puis tester |
| S181 | 🔴 À prouver | Institution — Statut incident | P099 | Rendu non prouvé · localiser ou réaliser puis tester |

</details>

## Historique conservé

### Stabilisation des écrans de saisie

La [première campagne 0.13](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51744856604) a relevé un conflit lors du calcul de la mise en page Compose. Le candidat retenu reprend le défilement sur le fil principal Android après les lectures de stockage. Le test attend l’enregistrement local et interagit avec chaque champ à sa position dans la liste. Une campagne réussie documente ce scénario sur un émulateur. Il reste à observer sa stabilité sur plusieurs appareils et lors des interruptions réseau.

La [vérification intermédiaire](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51745730396) a montré qu’atteindre le récapitulatif ne rendait pas toujours visible le bouton sous le clavier. Le test fait désormais défiler le formulaire jusqu’au bouton et vérifie sa visibilité avant de l’utiliser.

## Historique BULK 12 · Saisie connectée

[Candidat Android 0.12](https://github.com/kenzimayaka-glitch/NAXA/commit/0f23861a80d83cd92ddb7ce9a25db7811f0a5da6) · [Campagne](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51743935232). Le premier test de saisie a rencontré une erreur de mesure de l’écran Compose. La campagne suivante cible la position de chaque champ et attend la stabilisation de la liste avant de sélectionner les options.

## Historique BULK 11 · qualification sur GitHub Actions

Le [candidat Android 0.11 405ffeba](https://github.com/kenzimayaka-glitch/NAXA/commit/405ffeba4b768dd00c0c2e632b9b63933e3fc3ac) a été relancé sans changement de code. Les trois tâches ont réussi après le blocage initial avant démarrage. Le commit de continuité qui suit ne change pas le candidat.

[Campagne GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51725605721) · [Archive de débogage](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51725605721/artifacts/17826240367) · [Rapport Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51725605721/artifacts/17824584899). Les artefacts peuvent expirer.

### Ce que les preuves couvrent

- Compilation et tests unitaires Android. Les trois filtres intégrés sont « RDV à traiter », « Promesses », « Revue humaine ».
- Dix tests instrumentés sous Android 15, dont la session isolée, la reprise, la navigation vers une fiche et le journal métier. Le scénario de synchronisation construit 4 opérations par code, les transmet, les relit, les rejoue puis vérifie le refus d’une modification divergente.
- Supabase temporaire sur les machines GitHub. Les tests ciblent notamment l’ordre, l’isolation entre utilisateurs, les doublons et la révocation. La migration 004_book.sql est qualifiée uniquement dans cet environnement.
- L’APK téléchargeable reste une démonstration locale. L’interface connectée utilise une configuration éphémère dans la tâche de recette. Aucun déploiement permanent.



Le tableau ci-dessus prévaut sur les anciens statuts et les consignes de relance antérieures.

<details>
<summary>Réserves et notes des passes précédentes</summary>

### Reste à faire pour la validation intégrale

Le registre recense 99 parcours et 181 surfaces. Ce sont des objectifs de couverture. Les groupes ci-dessous incluent des fonctions partielles et des validations encore à produire. Les résultats automatisés ne prouvent pas chaque variante par rôle ou chaque écran.

| Parcours | Domaine | Réserve à fermer |
|---|---|---|
| P001–P018 | Institution, agents et clients | Vérifier les habilitations par institution, agence et tournée, le contrôle d’identité client, les consentements et les doublons. |
| P019–P039 | Épargne et crédit | Versionner les produits et plafonds, qualifier les comptes et échéanciers, séparer instruction, décision humaine, déblocage et remboursement. |
| P040–P059 | Collecte terrain | Relier tournées, visites et carnet journalier. Vérifier les références espèces et Mobile Money, la preuve de versement, les doublons et les reçus avant confirmation. |
| P060–P068 | Caisse | Contrôler fonds d’ouverture, plafonds hors ligne, remise à double contrôle, écarts et clôture provisoire ou définitive. |
| P069–P073 | Recouvrement | Vérifier le consentement avant rappel, transmettre la revue au superviseur et ne clore que sur règlement vérifié. Une promesse ne vaut pas paiement. |
| P074–P089 | Comptabilité, conformité et clients | Valider le mapping PCEMF, les exports, la piste d’audit, les contrôles KYC/LBC, le portefeuille à risque et les preuves visibles par le client. |
| P090–P099 | Intégrations et administration | Tester les échanges avec le système central, résoudre les conflits financiers avec supervision et qualifier My NAXA. |

### Critères transversaux de sortie

1. Relier chaque parcours et surface à une preuve sur le même candidat. Contrôler rôle autorisé et refusé, site, saisie, relecture, absence de doublon, erreur, conflit et retour.
2. Vérifier les filtres par interactions réelles, puis comparer les captures et mouvements aux références du dépôt et du stockage. Couvrir langues, mode sombre, texte agrandi, TalkBack, rotation, retour prédictif et mouvement réduit.
3. Tester plusieurs appareils et comptes concurrents, coupure réseau, arrêt complet et redémarrage, révocation pendant un envoi et restauration. La file des brouillons et le journal métier ont des mécanismes différents. Vérifier la reprise du journal hors de son écran.
4. Préparer les migrations et la restauration permanentes, les contrôles métier et le suivi d’exploitation. Qualifier la signature, l’installation et la mise à jour sur téléphone physique avant diffusion. Conserver les recettes sur GitHub Actions et Supabase isolé jusqu’à instruction contraire.

Les bilans précédents restent ci-dessous pour la traçabilité. Leurs réserves de transmission du journal sont partiellement levées par la campagne ci-dessus.

## Historique BULK 10 · Suivi amiable

[Branche work/naxa-collect](https://github.com/kenzimayaka-glitch/NAXA/tree/work/naxa-collect) · [candidat 0.10 ca26909c](https://github.com/kenzimayaka-glitch/NAXA/commit/ca26909cb06525ece2b11b12f48ad7c22f745dee) · [continuité précédente](https://github.com/kenzimayaka-glitch/NAXA/commit/64db7b53b9cb7a874e1d4950b9d06174277fa2ad). Le commit documentaire suivant conserve le code testé.

### Fonctions ajoutées

Depuis l’accueil ou le tiroir, ouvrir « Suivi amiable ». Créer un dossier par « Entretien », vérifier les valeurs calculées puis enregistrer localement. Rechercher le dossier, ouvrir sa fiche et toucher une ligne pour lire ses valeurs. Aucun message envoyé. Une promesse ne vaut pas paiement.

| Opération | Données |
|---|---|
| Entretien | Code client, Date AAAA-MM-JJ, Issue de la visite, Canal autorisé, Prochain rendez-vous AAAA-MM-JJ |
| Promesse | Montant XAF, Échéance AAAA-MM-JJ, Rappel souhaité |
| Difficulté | Motif non sensible, Option proposée, Responsable de revue |
| Report | Nouvelle date AAAA-MM-JJ, Motif |

Les références P070–P072 indiquent la partie du registre abordée. Ces opérations ne constituent pas des parcours intégralement qualifiés. Les données de ce module utilisent un fichier chiffré séparé pour la démonstration et pour chaque espace connecté. La déconnexion avec effacement supprime aussi ce journal local.

### Preuves et réserves

[GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51701922744) · [APK de démonstration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51701922744/artifacts/17815961265) · [Rapport Android 15](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51701922744/artifacts/17815841536). Les trois tâches ont réussi. Cinq tests unitaires supplémentaires couvrent l’enchaînement, un cas invalide, une référence absente, le rejeu et le résumé. Le neuvième test instrumenté ouvre le module depuis l’accueil, consulte une fiche préremplie et compare le résumé au journal relu. La saisie de chaque formulaire et les animations ne sont pas intégralement testées.

Le canal et le souhait de rappel sont déclaratifs. Aucun message ni rappel automatique. Une promesse ne solde rien. La revue humaine reste à transmettre au superviseur, avec vérification du consentement et de l’affectation.

Le journal ajouté en BULK 10 ne passe pas par la file serveur des brouillons antérieurs. Ajouter les habilitations, les contrôles de version et les accusés serveur propres au module avant usage partagé. Garder les instances de recette isolées sur GitHub Actions. Vérifier le geste de retour, les listes, l’historique dépliable et les mouvements sur appareil, avec les références vidéo du dépôt et du stockage citées plus bas. Conserver les réserves non fermées des lots précédents, notamment la couverture du registre, les langues, les essais physiques et la production.

## Historique BULK 9

Branche [work/naxa-collect](https://github.com/kenzimayaka-glitch/NAXA/tree/work/naxa-collect) · [candidat Android 0.9 f470e723](https://github.com/kenzimayaka-glitch/NAXA/commit/f470e7237f34515b07257fad33d9734620ec14d8) · [base documentaire b6383412](https://github.com/kenzimayaka-glitch/NAXA/commit/b63834128a9ccc4e5440b5e419b7401ae298f4ab). La mise à jour documentaire suit le code testé. Vérifier ces deux références à la reprise.

[Campagne GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697963884) · [APK local de démonstration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697963884/artifacts/17812959058) · [Rapport des huit tests instrumentés Android 15](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697963884/artifacts/17813983530). Les trois tâches ont réussi sur le candidat. Le fichier de configuration de la connexion est généré uniquement sur la machine de recette Android, séparément du paquet distribué.

### Session et données

La migration database/003_session.sql vérifie le droit d’écriture du compte sur le site de recette avant l’ouverture de l’espace. La recette serveur vérifie également le refus après révocation. La session est en mémoire côté interface. La file de travail conserve les données nécessaires chiffrées par compte et site. Les anciens brouillons du mode local ne sont pas attribués au compte.

Le test Compose ouvre une session par e-mail et mot de passe, charge un brouillon préparé dans l’espace privé, attend la confirmation de WorkManager, ferme la session après confirmation explicite et relit les données locales. Il vérifie que la copie du dossier et les accusés privés ont disparu, et que les brouillons de démonstration sont inchangés. La déconnexion demande aussi la révocation distante de la session courante sans garantir son succès en cas de coupure.

### Réserves actuelles

- Le bilan de tournée reste provisoire. Vérifier plafond, session de caisse, droits du superviseur, affectation et traitement des écarts avant tout reçu ou encaissement.
- La vérification de site porte sur le droit d’écriture des brouillons. Compléter la matrice des rôles métier, le changement de site, l’expiration en cours d’utilisation et les conflits entre opérateurs.
- Qualifier la coupure réseau réelle, le redémarrage du téléphone, la fermeture avec travail en cours et le renouvellement des jetons. L’effacement volontaire peut supprimer des modifications non transmises.
- Conserver le cahier des charges, le prompt maître, les vidéos du dépôt et l’audit du stockage référencés plus bas. Restent les parcours non couverts, les captures par état, la comparaison des mouvements, TalkBack et les langues. Aucun déploiement permanent.
- À la prochaine passe, privilégier les parcours métier encore ouverts. Ne pas réimporter les dossiers initiaux. Les bilans antérieurs ci-dessous sont historiques.

## Historique BULK 8

La branche work/naxa-collect contient le candidat Android 0.8 [f52486d9](https://github.com/kenzimayaka-glitch/NAXA/commit/f52486d942fdc6831fd51468d332f59a04edca6d). Le commit documentaire ultérieur conserve le code testé. Avant la prochaine passe, comparer la tête de branche au candidat et à sa continuité.

[GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51696066687) · [APK de débogage](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51696066687/artifacts/17813915062) · [Rapport émulateur](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51696066687/artifacts/17812578287). Compilation et tests unitaires, Supabase isolé et émulateur Android 15 réussis. Les sept tests instrumentés incluent les six scénarios de la BULK 7.

### Ce qui change

La recette utilise une session temporaire pour mettre le dossier et ses opérations liées en file. WorkManager attend une connexion réseau et exécute les envois dans l’ordre des révisions. Les sessions, les dossiers, les opérations et les accusés de cette file sont chiffrés avec des clés séparées par compte et site. Une révision inchangée déjà confirmée est ignorée. Une erreur réseau temporaire permet une reprise différée avec temporisation croissante. Un refus HTTP 401 ou 403 entraîne la suppression des données de session de cette file.

Le test vérifie un premier envoi avec opérations liées, la réouverture de la file sans renvoi, le refus d’utiliser la session sur un autre site, l’absence d’accusé visible pour un autre compte, une deuxième révision et la purge explicite. Il ne simule ni redémarrage complet de l’appareil ni perte de connectivité physique.

L’interface distingue le mode local et affiche la dernière saisie. Les contrôles de détail exposent leur état déplié ou replié aux services d’accessibilité. Le retour depuis une fiche garde l’onglet d’origine sélectionné. La revue visuelle complète et la validation TalkBack restent ouvertes.

### Limites et suite

L’application distribuée fonctionne en mode local. La recette déclenche la mise en file depuis un compte fictif. Aucun identifiant de production ne doit être intégré à l’APK. Raccorder l’ouverture et la fermeture de session à la file, isoler également les anciens brouillons de démonstration sans les attribuer automatiquement, traiter les conflits de version et vérifier l’expiration des droits, le redémarrage, le retour réseau et la purge après déconnexion. La suppression explicite des données de file ne supprime pas les brouillons de démonstration.

## Historique BULK 7

Branche [work/naxa-collect](https://github.com/kenzimayaka-glitch/NAXA/tree/work/naxa-collect). Le candidat Android 0.7 [dc15e001](https://github.com/kenzimayaka-glitch/NAXA/commit/dc15e0011da88262af1bb6efe24c2259b3da3814) prolonge le candidat 0.6 [28901dd2](https://github.com/kenzimayaka-glitch/NAXA/commit/28901dd24f80ee636e87d04affed33d7d11cd129). Le commit de continuité qui suit ne change pas le code. Vérifier la tête de branche avant toute reprise.

[Campagne GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693912567) · [Archive APK de débogage](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693912567/artifacts/17812776226) · [Rapport Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693912567/artifacts/17812229514). Les trois tâches ont réussi. Six tests instrumentés ont été exécutés sous Android 15. Les artefacts GitHub ont une durée de conservation limitée.

## Acquis et limites de preuve

| Lot | Fonction vérifiée ou livrée | Limite |
| --- | --- | --- |
| 1–2 | P042 · Visite avec motif et issue déclarée. Correction et historique chiffrés. | Brouillons de test. |
| 3–4 | P043 · Report de visite après absence ou refus. Recherche et récapitulatif local. | Fonctions partielles, sans décision métier distante. |
| 5–6 | P045, P058 et P092. File locale, contrôle du site, relecture de la source après reconnexion. | Identité et données éphémères sur les machines GitHub Actions. |
| 7 | Envoi des versions liées avec référence à la révision exacte du parent, retour serveur contrôlé, détail dépliable dans la file. | L’envoi est déclenché par le test instrumenté. Aucun serveur permanent dans l’APK. |

Les scripts database/001_drafts.sql et database/002_links.sql sont appliqués dans cet ordre en recette isolée. Les contrôles couvrent le rejet des doublons divergents, des versions manquantes, des nouvelles opérations sur parent dépassé et de l’accès hors périmètre. Un rejeu identique conserve le premier résultat. Le test de perte de réponse injecte une erreur après écriture. La reprise est bornée à trois essais pour les erreurs d’entrée-sortie et HTTP 502–504. Les refus métier ne sont pas relancés automatiquement.

## Réserves à reprendre

1. Le bilan de tournée reste provisoire. Vérifier plafond, session de caisse, droits du superviseur, affectation et traitement des écarts avant tout reçu ou encaissement.
2. Pour les accusés persistants et le travail en arrière-plan, se reporter au bilan BULK 8 ci-dessus. Les autres critères métier restent ouverts.
3. Le registre contient 99 parcours et 181 surfaces. Les identifiants mentionnés ci-dessus indiquent les fonctions abordées. La couverture complète par rôle, langue et état reste à établir. Ne pas déduire de pourcentage des tests techniques.
4. Conserver le cahier des charges et le prompt maître du dossier. Le détail dépliable reprend la logique liste–fiche des [vidéos de suivi et réservation](https://github.com/kenzimayaka-glitch/NAXA/tree/3cf18bda507d8229397532bb5f973796f32a9c65/VIDEOS). Voir aussi [l’audit des références stockées](https://github.com/kenzimayaka-glitch/NAXA/blob/3cf18bda507d8229397532bb5f973796f32a9c65/docs/apps/naxa-tv/AUDIT_UI_UX_CANALPLUS_NAXA_TV_2026-12-24.md). Restent la comparaison visuelle sur appareil, TalkBack, le retour prédictif annulé, les modes de mouvement et la localisation.
5. Aucun déploiement commercial. Utiliser uniquement GitHub Actions pour les recettes et conserver les instances temporaires isolées.

---

## Archive du cadrage initial du 24 décembre

Ce qui suit décrit la situation avant développement.

# NAXA COLLECT — continuité et contre-audit documentaire (24/12/2026)
**Aucun code, déploiement, CI, appareil, données réelles, approbation de prêt, paiement ou contact client.** 99 parcours, 181 surfaces logiques distinctes (pages/feuilles/racines selon rôle) et 13 familles en proposition. Vérification structurelle exécutée : 99 IDs P001–P099 uniques; 181 S001–S181 uniques, zéro liaison P→S inexistante, zéro surface orpheline, champs TSV homogènes (9 parcours et 10 surfaces). Pas 181 pages codées ni 99 scénarios exécutés. La matrice règle le périmètre de conception ; une nouvelle exigence après validation versionne CDC et prompt, conserve les identifiants existants et documente la différence. 
## Contre-audit
1. Benchmark approfondi : Opes, Blucash, Telios, ndakti, Musoni (ACEP Cameroun), Oradian Edge/SEAP Nigeria, Temenos Enda Tunisie, Mifos, Craft Ujjivan et Mambu (10 offres) documentées par éditeurs ; aucune feature non documentée décrétée manquante. Comparaison 11 axes, aucun prix public comparable vérifié ni test de démo connecté. 
2. Risque réglementation : CEMAC 01/17 + 04/18 + PCEMF et loi données personnelles Cameroun 2024/017 références officielles. Conception SaaS EMF agréée, aucun NAXA dépositaire ni prêteur ni PSP, politiques catégorie/agrément à évaluer; pas de déclaration conformité. Droit protection consommateur et LBC applicabilité exacte à confirmer. 
3. Risque modèle core : overlay terrain A et extension institution B explicitement décrits; C core autonome optionnel et bloqué avant cadre et autorité unique. Source institutionnelle uniquement; pas généralisation DSF NAXA+ au PCEMF.
4. Risque preuve : caisse constatée, remise, crédit effectif séparés; MM déclaratif non preuve; rejet/rejeu après réponse perdue et correction compensatrice prévus. Recettes numériques restent futures, besoin pilote institutionnel pour preuve vraie.
5. Risque terrain : scope agent, offline provisoire et TTL, révocation, aucun suivi continu, retrait/décaissement/approbation off-line interdits; retour à agence et rapprochement prévus. 
6. Risque client : accès individuel, reçu QR opaque/version et confidentialité, droits/reclamation, relance suspendue litige, pas de honte/pression. 
7. Risque MTN/Orange : aucun secret opérateur, aucun appel API opérateur inventé, aucun paiement. 
8. Risque UI : cinq onglets par espace, central mis en avant, registre d'interfaces lié, labels métier et état confirmé vs attente, FR/EN, 3+5 palette proposée, mode sombre, predictive back et UNSLOP. Références vidéo auditées dans TV, rapport relu uniquement; pas nouvelle inspection vidéo revendiquée. 
9. Risque mises à jour : politique commune version poids ajouts notification et installation explicite, scope/queue préservés. 
10. Gouvernance : My NAXA six rôles inchangés, contrôle d'exploitation, support minimal, aucune transaction EMF et pas nouveau rôle. 
## Prochaine passe
- Arbitrage Mayak de proposition commerciale, identité/charte et étendue A+B; sources du core institutionnel, protocole reçu offline et cash, catégorie, approbations et exigences PCEMF/AML/data validées par partenaire compétent; accord de coût zéro et pilotage QA. 
- Figer avec une institution et données synthétiques seulement. Audit technique des composants déjà qualifiés (pas de rework sur les autres apps), inventorier interfaces de lecture/écriture et preuve réelle. Séparer terminal matériel/imprimante et intégration officielle. Si code explicitement autorisé : candidat cumulatif, droits/recettes en parallèle, corriger puis relancer tout échec, pas fusion/deploiement production. 
- Aucun nouveau périmètre réglementé ne doit être construit comme activé; mécanisme prêt pour qualification mais bloqué par défaut, ne pas afficher "conforme COBAC", "zéro fraude", "paiement confirmé" sur hypothèse. 


### 24/12/2026 — Proposition de logo générée [P]
Le fichier [naxa-collect-logo.png](./naxa-collect-logo.png), PNG RGBA 1312 × 1199 (blob `0e6b3e94f90c1ce5a0031f0b1e1541f12964428d`), est la **proposition visuelle candidate**. C bicolore autour d'un reçu, identifiants visuels de collecte. Contrôle visuel effectué sur fond blanc, texte et symbole lisibles. L'identité, le slogan et la charte restent à faire valider par Mayak ; le PNG n'est pas un SVG vectoriel et ne constitue pas un jeu de ressources de production complet. Prévoir après validation des déclinaisons sombre, monogramme adaptatif Android, monochrome et signature horizontale à géométrie cohérente. Aucun code, changement de données ni déploiement.


</details>
