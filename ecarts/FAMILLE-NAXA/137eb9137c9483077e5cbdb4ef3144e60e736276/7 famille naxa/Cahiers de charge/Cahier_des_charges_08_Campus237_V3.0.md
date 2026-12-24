# CAHIER DES CHARGES MAÎTRE — NAXA Edu

**Décision de marque (24/12/2026, validée par Mayak) : NAXA Edu.** Le nom commercial remplace Campus237 dans les interfaces, le lanceur, les notifications, les documents générés et les futurs modules (NAXA Edu Family, etc.). Les identifiants stables `campus237`, `cm.naxa.campus237`, chemins, rôles, tables, liens techniques, abonnements, historiques, preuves et règles métier sont conservés. Le logo clair NAXA Edu déposé par Mayak dans [le dossier du projet](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/b397634396dea8139bfa8212d64f4c6f9800dcad/docs/apps/campus237/IMG-20261224-WA3889.jpg) (blob `7754a266cad9c26b8b8908211082a95dce5c672b`, 329867 octets) constitue la référence officielle déposée : monogramme N-livre, bleu nuit, turquoise, or discret sur blanc. À décliner à géométrie strictement identique sur fond sombre, icône adaptive et fichiers vectoriels ; le fichier actuel est JPEG. Ne pas réutiliser d'ancien logotype commercial. Harmoniser la charte lors de la refonte sans remplacer les couleurs fonctionnelles de statut ni perdre le contraste. Aucun changement fonctionnel ni déploiement dans cette passe.

## ERP scolaire, plateforme familiale, protection des élèves et écosystème éducatif à 360°

**Version :** 3.0.8 — extensions commerciales et solidaires BOOK EXCHANGE (V3.0.7 conservée)  
**Date de référence :** 11 décembre 2026  
**Produit :** NAXA Edu  
**Dépôt :** Famille NAXA  
**Document précédent :** Cahier_des_charges_08_Campus237.pdf — V2.0 du 5 novembre 2026  
**Nature :** spécification fonctionnelle, métier, opérationnelle, économique, technique et de conformité  
**Statut :** baseline V3.0 et addenda V3.0.1 à V3.0.5 préservés ; audit de capitalisation V3.0.6 du 29 novembre 2026. Les exigences validées restent verrouillées ; les choix de réemploi restent des candidats à qualifier.

---

# 0. CONTRÔLE DU DOCUMENT ET RÈGLES DE GEL

## 0.1 Objet

Le présent document est le cahier des charges maître de NAXA Edu. Il consolide :
- toutes les exigences et décisions marquées [V] dans le cahier V2.0 du 5 novembre 2026 ;
- les décisions et précisions complémentaires exprimées dans les échanges de cadrage postérieurs à la V2.0 ;
- les nouveaux parcours d'inscription, de paiement et d'identification ;
- les nouveaux parcours de notation par scan des copies et de diffusion des résultats ;
- le compte enseignant et le système d'affectation des enseignants par le chef d'établissement ;
- le suivi du programme de cours, les préparations filmées par les enseignants et le suivi réel des cours par les parents ;
- le contrôle des entrées et sorties par QR code sur le badge de l'élève ;
- l'intégration NAXA SECURITY et l'analyse IA d'événements dangereux détectés par les caméras compatibles de l'établissement ;
- la communauté privée de chaque établissement ;
- NAXA Edu KNOWLEDGE et NAXA Edu OPPORTUNITIES ;
- les exigences métier, financières, techniques, de sécurité, de conformité, de recette et d'exploitation.

La V2.0 demeure conservée comme document historique. La V3.0.6 devient le document de référence pour les nouvelles spécifications, sous réserve des arbitrages explicitement indiqués dans ce document. La V3.0 ne signifie pas que le logiciel est déjà développé, testé, certifié ou mis en production.

## 0.2 Légende des statuts

| Marque | Signification | Règle de traitement |
|---|---|---|
| 🔒 VALIDÉE / VERROUILLÉE | Décision explicitement validée dans la V2.0 ou confirmée directement par le porteur du projet | À conserver ; toute modification ultérieure doit être tracée |
| 🔵 PROPOSITION V3 | Amélioration recommandée pour atteindre le niveau cible 10/10 | À intégrer dans la conception, puis à valider si elle modifie une décision métier |
| 🟡 IDÉE | Piste non arbitrée | Ne pas développer comme exigence ferme sans validation |
| ⚠️ ARBITRAGE | Donnée contradictoire, incomplète ou décision manquante | Ne pas inventer de valeur ; bloquer uniquement le sous-parcours concerné |
| 🛡️ GATE DE CONFORMITÉ / SÉCURITÉ | Condition obligatoire avant activation d'un traitement sensible ou mise en service | Aucune mise en production du traitement concerné avant preuve de conformité |

## 0.3 Règles de gel

1. Une exigence 🔒 ne peut être modifiée que par une décision écrite et datée du porteur du projet.
2. Une décision nouvelle ne remplace une décision antérieure que si le conflit est explicitement indiqué dans le registre de décisions.
3. Une proposition IA n'est jamais présentée comme une décision du porteur.
4. Une valeur tarifaire absente n'est jamais inventée.
5. Une exigence réglementaire ou de sécurité ne peut pas être contournée pour accélérer une livraison.
6. Toute exigence fonctionnelle possède un identifiant, un acteur, une règle, des exceptions et au moins un critère de recette.
7. La conformité juridique et la sécurité des enfants sont des conditions de mise en service, pas des améliorations facultatives.
8. Le développement par jalons est autorisé ; la mise en service d'un périmètre incomplet ne l'est pas. Le projet conserve l'orientation de lancement direct, sans pilote public, mais impose une recette interne complète avant ouverture aux utilisateurs.
9. Le document n'autorise à lui seul aucune modification de code, exécution SQL, déploiement ou changement d'infrastructure.
10. Le dépôt de référence de la famille est FAMILLE-NAXA ; toute écriture documentaire doit respecter les règles de travail du dépôt.

## 0.4 Historique documentaire

| Version | Date | Description |
|---|---|---|
| V2.0 | 05/11/2026 | Cahier initial de 13 pages : ERP scolaire, paiements, gestion parent, sécurité, bibliothèque, RH, finance, IA et jalons |
| V3.0 | 22/11/2026 | Consolidation maître : SMART ENROLL, SMART GRADING, TEACHER SPACE, cours réels et préparations filmées, QR d'arrivée/sortie, NAXA SECURITY avec détection IA d'événements dangereux, COMMUNITY, KNOWLEDGE, OPPORTUNITIES et clarification des arbitrages |
| V3.0.1 | 22/11/2026 | Addendum : compte APE et réunions/visioconférences, convocations scolaires hybrides, livret scolaire unique portable et non modifiable en place, offres de rentrée et recherche conversationnelle d'établissements avec rendez-vous en présentiel |
| V3.0.2 | 22/11/2026 | Bulletin vivant, ACADEMIC RADAR et rang parental avant bulletin, modèle de licence établissement par élève, ACCESS gratuit et PREMIUM familial, continuité pédagogique, compétences, remédiation, tableau familial, réunification, GPS bus et menus cantine |
| V3.0.3 | 22/11/2026 | Correction du tarif établissement à 30/20/10 FCFA par élève selon tranches marginales ; confirmation de la grille ACCESS/PREMIUM familiale ; mise à jour des calculs, arbitrages et critères de recette |
| V3.0.4 | 22/11/2026 | Ouverture de NAXA Edu FAMILY aux données d'établissements utilisant des logiciels tiers via API partenaires sécurisées ; gouvernance des accès parentaux, synchronisation, provenance, sécurité et recette des intégrations |
| V3.0.5 | 22/11/2026 | Renforcement stratégique de NAXA Edu FAMILY comme portail parental transversal, architecture fédérée multi-prestataires, modèle de données canonique, certification des connecteurs, parcours d'activation et règles de déploiement progressif |
| V3.0.6 | 29/11/2026 | Audit documentaire et inventaire des actifs NAXA / Famille NAXA ; matrice de réemploi, adaptations scolaires, sources, lots de capitalisation et critères de qualification |

---

# 1. VISION, POSITIONNEMENT ET PÉRIMÈTRE

## 1.1 Vision

🔒 NAXA Edu est une plateforme éducative et un ERP scolaire à 360° permettant à un établissement unique ou à un groupe scolaire de gérer ses activités administratives, financières, pédagogiques, humaines, matérielles et opérationnelles, tout en donnant aux parents un suivi fiable de la scolarité et de la sécurité de leurs enfants.

La plateforme couvre les établissements publics et privés, les groupes scolaires et les centres de formation professionnelle, de la maternelle à la formation professionnelle.

NAXA Edu doit devenir une infrastructure numérique qui relie :
- promoteurs et groupes scolaires ;
- directions d'établissement ;
- secrétariats et services administratifs ;
- enseignants et professeurs principaux ;
- élèves, lorsque l'établissement active leur accès ;
- parents et tuteurs ;
- personnels de surveillance et de sécurité ;
- APEE et associations de parents ;
- prestataires de services ;
- organismes de formation et entreprises partenaires.

## 1.2 Principes non négociables

🔒 Un même outil doit couvrir l'essentiel de la vie de l'établissement, sans multiplier les applications incompatibles.

🔒 Les opérations de l'école doivent fonctionner hors connexion autant que possible et se synchroniser sans doublon.

🔒 L'IA assiste, signale, extrait, calcule et recommande ; l'humain reste responsable des décisions scolaires, pédagogiques, disciplinaires et financières.

🔒 Aucun PIN ni OTP d'opérateur ou de banque ne doit être lu, enregistré, demandé ou transmis par NAXA Edu.

🔒 La protection des mineurs, la minimisation des données et les accès par rôle sont prioritaires.

🔒 Les fonctions de sécurité de l'élève (présence, arrivée, sortie, retrait autorisé, alertes) ne sont jamais conditionnées au paiement d'un abonnement Premium parent.

🔒 Les parents ne créent pas librement un accès complet à un dossier élève : leur lien avec l'enfant est établi et vérifié par l'établissement.

🔒 NAXA Edu FAMILY peut également agréger, avec leur accord et dans un cadre contractuel sécurisé, les données scolaires provenant d'établissements qui utilisent un logiciel tiers compatible. Le prestataire tiers conserve son propre système ; les données ne sont visibles dans NAXA Edu FAMILY qu'après vérification du lien parent-enfant et des habilitations.

🔒 Une intégration API ne donne jamais au prestataire tiers, à l'établissement ou à NAXA Edu un droit d'accès plus large que les finalités et permissions accordées. La provenance et la date de mise à jour de chaque information externe doivent rester visibles.

🔒 Les écoles ne fournissent pas nécessairement de matériel informatique ou de caméras via NAXA Edu. Les intégrations matérielles utilisent les équipements compatibles de l'école ou de ses prestataires.

## 1.3 Périmètre produit

La plateforme comprend les surfaces suivantes :

| Surface | Utilisateurs | Rôle |
|---|---|---|
| NAXA Edu SCHOOL | Direction, secrétariat, économat, censeur, personnel, enseignants, vigiles et services | Application Android de l'établissement, une application avec permissions selon les rôles |
| NAXA Edu FAMILY | Parents et tuteurs | Application Android parent légère, multi-enfants et multi-écoles |
| NAXA Edu DIRECTION | Directeurs et promoteurs | Espace web responsive de direction, administration et consolidation |
| NAXA Edu PLATFORM ADMIN | Équipe d'administration NAXA Edu | Création des établissements, comptes, abonnements, support et paramètres globaux |
| NAXA Edu PARTNERS | Entreprises, centres de formation, tuteurs, éditeurs et prestataires de logiciels scolaires | Espace partenaire : publication d'opportunités, gestion des intégrations, documentation API, clés et autorisations de connecteur, état de synchronisation et suivi des incidents |
| NAXA Edu KNOWLEDGE | Parents et élèves selon les droits | Bibliothèque, encyclopédie, vidéos et annales |
| NAXA Edu COMMUNITY | Parents vérifiés et représentants de l'école | Communauté privée propre à chaque établissement |

Le professeur utilise le compte enseignant dans NAXA Edu SCHOOL. Il n'est pas nécessaire de créer une application enseignante indépendante pour la V1, sauf arbitrage ultérieur.

Les établissements qui utilisent une solution tierce peuvent conserver celle-ci et connecter les données autorisées à NAXA Edu FAMILY au moyen de NAXA Edu CONNECT / PARTNER API. Ils ne doivent pas migrer vers NAXA Edu SCHOOL pour offrir aux parents un accès dans l'application NAXA Edu FAMILY.

## 1.4 Public et secteurs couverts

🔒 Types d'établissements :
- maternelles et préscolaires ;
- écoles primaires ;
- collèges et lycées francophones ;
- collèges et lycées anglophones ;
- établissements bilingues ;
- établissements et sections arabophones, chinoises ou autres ;
- établissements publics, privés et confessionnels ;
- centres de formation professionnelle ;
- instituts et écoles techniques ;
- structures avec internat.

Les différences entre établissements publics et privés, notamment les droits exigibles, les frais, les validations et les rapports officiels, doivent être paramétrables. Les circuits officiels restent prioritaires sur toute gestion parallèle.

---

# 2. ACTEURS, COMPTES ET MATRICE DES RESPONSABILITÉS

## 2.1 Règles de création des comptes

🔒 Les accès du personnel sont créés par l'administration de la plateforme ou par le chef d'établissement selon les délégations accordées. Le chef d'établissement crée et affecte les comptes de son personnel.

🔒 Chaque professeur dispose d'un compte personnel. Ses affectations déterminent exactement les classes, matières, établissements et périodes qu'il peut consulter ou modifier.

🔒 Le parent ne dispose pas d'une inscription libre lui donnant accès à un enfant. Son compte est lié au dossier par l'établissement, avec QR d'activation, code parent ou procédure de vérification.

🔵 Un même compte parent doit pouvoir regrouper plusieurs enfants et plusieurs établissements partenaires, avec des droits distincts par enfant et par établissement.

## 2.2 Rôles de l'établissement

| Rôle | Accès et responsabilités |
|---|---|
| Promoteur | Consolidation de ses écoles : effectifs, revenus, recouvrement, trésorerie, résultats agrégés, comparatifs, budgets et validation des dépenses selon seuils |
| Chef d'établissement | Pilotage de son école, inscriptions, personnel, affectations, validations, bulletins, discipline, sécurité, communication et rapports |
| Censeur / surveillant général | Emplois du temps, appels, absences, discipline, conseils de classe, suivi des cours, retards, remplacements et vie scolaire |
| Économe / comptable | Rubriques, factures, paiements, rapprochements, relances, comptabilité, paie, achats et contrôle de caisse |
| Caissier | Encaissements autorisés sur son poste, reçus, clôture de caisse et opérations de caisse déléguées |
| Secrétariat / scolarité | Admissions, matricules, dossiers, cartes, certificats, transferts et documents |
| Enseignant | Ses classes et matières affectées : préparation de cours, vidéo pédagogique de préparation, appel si autorisé, devoirs, notes, scan, validation et diffusion |
| Professeur principal | Suivi global de sa classe, coordination des enseignants, préparation des conseils, bulletins et communication encadrée |
| Agent d'entrée / vigile | Scan des badges, contrôle visuel, visiteurs, événements d'entrée et de sortie, retrait autorisé ; aucun accès financier ou pédagogique |
| Cantine | Menus, repas, allergènes utiles, présences aux repas et stocks de son service |
| Transport | Circuits, arrêts, véhicules, conducteurs, accompagnateurs et événements de montée/descente |
| Infirmerie | Dossier de santé strictement limité aux personnels de santé autorisés |
| Bibliothèque | Catalogue, prêts, retours et retards |
| RH | Personnel, contrats, congés, planning et paie selon permissions spécifiques |
| Responsable sécurité | Caméras autorisées, événements NAXA SECURITY, alertes et suivi humain ; aucun accès automatique à tous les dossiers scolaires |
| Modérateur COMMUNITY | Publications, signalements et décisions de modération selon mandat |
| Auditeur / inspecteur | Lecture seule, temporaire, limitée à un établissement et aux données explicitement autorisées |
| Administration plateforme | Comptes, établissements, support, abonnements, configuration ; chiffres agrégés et accès exceptionnel tracé pour support |

## 2.3 Rôles parents et élèves

Le parent ou tuteur accède uniquement aux enfants qui lui sont légalement et administrativement rattachés.

Les droits d'un second tuteur, d'un parent séparé ou d'une personne disposant d'une garde ou délégation doivent être déterminés par l'école sur la base de pièces et d'une décision documentée. Un parent ne peut pas retirer à lui seul les droits d'un autre responsable légal.

Pour un établissement connecté par un prestataire tiers, le prestataire peut transmettre une proposition de rattachement parent-enfant, un identifiant parent ou un code d'activation ; cela ne vaut pas validation juridique automatique. NAXA Edu doit vérifier le rattachement auprès d'une source habilitée et appliquer les restrictions de garde, les autorisations et les éventuels refus documentés. Le matricule, le nom ou la date de naissance seuls ne permettent jamais d'accorder un accès parent.

L'accès élève est facultatif et paramétré selon son âge, le type d'établissement et les règles de l'école. Il ne donne jamais accès aux dossiers financiers, médicaux ou disciplinaires confidentiels d'autres personnes.

## 2.4 Affectation des enseignants

🔒 Le chef d'établissement affecte chaque professeur aux établissements, sections, cycles, classes, matières et périodes de cours.

Les affectations incluent :
- année scolaire ;
- établissement et campus ;
- section et cycle ;
- niveau et classe ;
- matière ;
- volume horaire ;
- période d'effet ;
- statut actif, suspendu ou terminé ;
- rôle de professeur principal, le cas échéant ;
- remplaçant désigné, si applicable.

Un professeur peut enseigner plusieurs matières et plusieurs classes. Il conserve un compte unique et un historique de ses affectations.

Un changement d'affectation n'efface ni les notes, ni les cours, ni les publications antérieures. Les opérations restent attribuées à l'enseignant qui les a réalisées.

---

# 3. ORGANISATION MULTI-ÉCOLES ET ARCHITECTURE MÉTIER

## 3.1 Établissement unique

🔒 Un établissement unique possède sa direction, son personnel, ses classes, ses élèves, ses parents et ses finances, cloisonnés dans son espace.

## 3.2 Groupe scolaire / promoteur

🔒 Un promoteur possède plusieurs établissements. Chaque établissement a ses propres données opérationnelles et sa direction.

Le promoteur voit :
- les effectifs consolidés ;
- le recouvrement consolidé ;
- les budgets et dépenses consolidés ;
- les résultats agrégés ;
- les comparaisons entre écoles ;
- les indicateurs de trésorerie et d'activité ;
- les validations de dépenses importantes selon les seuils définis.

Les données sensibles individuelles, en particulier santé, discipline, messages privés, situations familiales et dossiers RH, ne deviennent pas automatiquement accessibles au promoteur. Les permissions doivent être expressément définies.

🔵 Les tarifs, calendriers, barèmes, modèles de document et règles communes peuvent être hérités du groupe puis surchargés par chaque établissement, avec historique des changements.

🔵 Les transferts d'élèves ou d'employés au sein du groupe conservent un historique et une trace de validation.

## 3.3 Cloisonnement

Un directeur ne consulte que son établissement. Un promoteur ne consulte que les établissements rattachés à son organisation. Un parent ne voit que ses enfants. Un professeur ne voit que ses affectations. Un partenaire ne voit que ses annonces et candidatures autorisées.

Aucune appartenance à un groupe ne donne un droit général sur toutes les données individuelles de toutes les écoles.

---

# 4. SECTIONS, CYCLES, PROGRAMMES ET LANGUES

## 4.1 Structure pédagogique paramétrable

🔒 La hiérarchie est paramétrable :
- établissement ;
- section / sous-système ;
- cycle ;
- niveau ;
- série ou filière ;
- classe ;
- matière ;
- salle ;
- enseignant ;
- période pédagogique.

Sections possibles : francophone, anglophone, bilingue, arabe, chinois ou autre.

Cycles : maternelle, primaire, secondaire premier cycle, secondaire second cycle et formation professionnelle.

Rien ne doit être figé dans le code métier pour les niveaux, séries, matières, coefficients ou calendriers.

## 4.2 Programmes officiels et référentiels de cours

🔵 NAXA Edu doit disposer d'un référentiel de programmes pédagogiques par :
- ministère / organisme de référence ;
- sous-système ;
- cycle et niveau ;
- série ou filière ;
- matière ;
- année/version du programme ;
- chapitre, unité, compétence ou objectif ;
- volume horaire indicatif ;
- ressources pédagogiques autorisées ;
- examen ou certification associé.

L'administration autorisée charge les programmes et documents de référence. Une école peut ajouter ses progressions, séquences, plans de cours et supports internes sans écraser le référentiel national.

Le système conserve la version du programme réellement utilisée pour une année scolaire donnée.

## 4.3 Calendriers et évaluations

Le moteur doit prendre en charge :
- séquences et trimestres du système francophone ;
- terms du système anglophone ;
- sessions, modules et semestres de formation professionnelle ;
- calendriers personnalisés par établissement ;
- barèmes, coefficients et règles de moyenne ;
- sessions de rattrapage, devoirs, interrogations, compositions, examens pratiques et examens blancs.

Les examens officiels à référencer comprennent notamment CEP/FSLC, BEPC, Probatoire, Baccalauréat, GCE O-Level et A-Level, BTS et certifications professionnelles, sous réserve de validation de la nomenclature officielle applicable.

## 4.4 Langues

🔒 Interface française et anglaise dès le départ.

🔵 L'arabe avec prise en charge RTL, le chinois et les autres langues peuvent être ajoutés selon calendrier validé. Les documents imprimés doivent être testés avec les polices et règles typographiques correspondantes.

---

# 5. SMART ENROLL — ADMISSION, INSCRIPTION ET RÉINSCRIPTION

## 5.1 Principe

🔵 Le parcours cible est numérique, guidé et traçable : le parent ouvre le dossier, l'enfant est identifié, ses informations sont saisies, les justificatifs sont chargés, le bordereau est émis, le paiement est audité, l'inscription est confirmée et les justificatifs sont délivrés.

Le parent peut être autonome, accompagné au guichet ou pris en charge en traitement de masse par l'école.

Le parcours doit éviter la ressaisie multiple et limiter les déplacements au guichet.

## 5.2 Parcours détaillé

1. Le parent arrive à l'école ou ouvre une préinscription à distance.
2. L'agent lui présente un QR d'accueil ou crée une session d'inscription assistée.
3. Le parent choisit nouvelle inscription, réinscription ou transfert.
4. Le système recherche d'abord l'enfant par matricule officiel lorsqu'il existe, puis par les critères d'identité nécessaires afin de détecter un doublon.
5. L'enfant existant est retrouvé ; son dossier antérieur est réutilisé avec l'historique et les permissions appropriées.
6. Pour un nouvel enfant, un dossier provisoire est créé.
7. Le parent renseigne l'identité, la date de naissance, la classe visée, la section, les tuteurs, les contacts, les personnes autorisées à le récupérer, les informations utiles et les pièces exigées.
8. Une photo d'identification est prise depuis l'application par un agent autorisé ou téléversée, avec information et accord requis. La vidéo d'identification de l'enfant n'est pas requise.
9. Le système vérifie les champs obligatoires, les doublons possibles, la cohérence des identifiants et les pièces manquantes.
10. L'école confirme l'admission et la classe visée, sous réserve des règles et places disponibles.
11. Le système génère un bordereau individualisé avec détail des frais, rubriques, montants, références et moyens de paiement validés pour cette école.
12. Le parent effectue le paiement auprès du canal autorisé.
13. Le parent charge la preuve de paiement dans NAXA Edu.
14. Le moteur d'audit extrait les données, les rapproche avec les transactions et les références disponibles, et classe le résultat.
15. En cas de rapprochement fiable, le paiement est confirmé. En cas d'incertitude, il est placé en file de vérification humaine.
16. Une fois toutes les conditions d'inscription remplies ou une exonération/prise en charge autorisée enregistrée, l'élève est déclaré inscrit.
17. La classe, l'année, les droits parentaux et les services sont activés.
18. Un reçu ou justificatif approprié est remis au parent ; les reçus officiels réglementaires proviennent du système officiel concerné.
19. La carte scolaire définitive est activée lorsque les identifiants et conditions officielles sont conformes.
20. Le parent reçoit le récapitulatif d'inscription et retrouve le dossier dans NAXA Edu FAMILY.

Aucun dossier ne doit être déclaré définitivement inscrit uniquement parce qu'une image de reçu a été téléversée. La confirmation d'encaissement ou de paiement réglementaire doit provenir d'une source fiable ou d'une validation humaine documentée.

## 5.3 États du dossier

| Code | État |
|---|---|
| ENR-00 | Brouillon |
| ENR-01 | Préinscription ouverte |
| ENR-02 | Identité à compléter |
| ENR-03 | Recherche de doublon / identité à vérifier |
| ENR-04 | Matricule officiel en attente |
| ENR-05 | Admission à valider |
| ENR-06 | Bordereau émis / prêt à payer |
| ENR-07 | Paiement déclaré par le parent |
| ENR-08 | Audit de paiement en cours |
| ENR-09 | Paiement confirmé |
| ENR-10 | Inscription confirmée |
| ENR-11 | Carte définitive disponible |
| ENR-12 | Dossier incomplet |
| ENR-13 | Anomalie / contrôle humain |
| ENR-14 | Refus ou annulation motivée |
| ENR-15 | Transfert en cours |

Les états doivent être horodatés, attribués à un acteur et historisés.

## 5.4 Traitement des fratries

🔵 Le parent peut inscrire plusieurs enfants dans une même session. Chaque enfant conserve un dossier, un matricule, un bordereau et des paiements imputés séparément. Une présentation groupée dans l'application parent est possible. Un paiement groupé n'est admis que si le canal et les règles comptables le permettent et si le détail par enfant est parfaitement traçable.

## 5.5 Réinscription et transfert

La réinscription doit préremplir les informations existantes, demander seulement les mises à jour nécessaires et présenter les frais de la nouvelle année.

Le transfert exige :
- identification de l'élève ;
- établissement d'origine et d'accueil ;
- demande du tuteur ou procédure officielle applicable ;
- validation du dossier ;
- règles de transfert et de solde contrôlées juridiquement ;
- génération d'un dossier portable avec consentements et historique ;
- journal de toutes les transmissions.

---

# 6. IDENTIFIANTS, MATRICULES ET CARTE SCOLAIRE

## 6.1 Trois identifiants distincts

1. **Identifiant technique NAXA Edu :** UUID interne, permanent, non porteur de données personnelles.
2. **Matricule national officiel :** enregistré lorsqu'il existe et s'applique, notamment pour les élèves du secondaire concernés par CarteScolaire.
3. **Référence locale de l'établissement :** référence scolaire interne si l'établissement l'utilise.

Aucun identifiant NAXA Edu ne doit être présenté comme matricule national officiel.

## 6.2 CarteScolaire

🛡️ Pour les élèves du secondaire couverts par CarteScolaire, le matricule national est l'identifiant à rechercher et à conserver. NAXA Edu doit utiliser l'identifiant existant et ne jamais créer un second matricule national.

Les opérations relevant des frais officiels de scolarité ou d'examen doivent respecter le circuit MINESEC / CarteScolaire et les opérateurs autorisés. Le reçu officiel reste celui émis par la plateforme officielle. NAXA Edu peut enregistrer la référence, le statut, le justificatif et un récapitulatif interne ; il ne se substitue pas au reçu officiel.

Pour les autres cycles ou contextes où le matricule national n'est pas applicable, NAXA Edu utilise son identifiant technique et la référence locale.

Les transferts doivent être régularisés dans le circuit officiel avant tout paiement auquel le matricule national est requis.

## 6.3 Carte physique et numérique

🔒 La carte comporte les éléments d'identification nécessaires : nom, photo, classe, année, référence scolaire et QR signé. Le QR ne contient aucune donnée personnelle directement lisible.

Le QR doit être opaque, signé, révocable et associé à une version de carte. Une copie d'un QR valide ne doit pas donner un accès au dossier en ligne. Au portail, le scan est accompagné d'un contrôle visuel de l'enfant et de la photo affichée à l'agent autorisé.

États : provisoire, active, suspendue, déclarée perdue, révoquée, expirée et remplacée.

Un duplicata peut être facturé si la politique de l'école le prévoit ; la rubrique et le reçu sont tracés.

NFC ou Bluetooth ne sont pas requis pour le socle initial ; ils restent optionnels après test de terrain et analyse de sécurité.

---

# 7. SMART PAYMENT — BORDEREAUX, PREUVES ET RAPPROCHEMENT

## 7.1 Rubriques de paiement

Rubriques paramétrables :
- inscription et réinscription ;
- frais réglementaires officiels, suivis sans substitution au circuit officiel ;
- scolarité privée et tranches ;
- contributions parentales autorisées ;
- cantine ;
- transport ;
- tenues, fournitures, manuels et boutique ;
- activités, sorties, examens internes et concours ;
- carte scolaire et duplicata ;
- dons, bourses et aides ;
- internat et services ;
- autres rubriques autorisées.

## 7.2 Moyens de paiement

L'école configure les canaux autorisés pour chaque rubrique : Mobile Money, banque, CAMPOST, Express Union, Afriland First Bank, paiement en espèces au guichet ou autre canal validé. Les paiements officiels doivent utiliser exclusivement le circuit et les partenaires autorisés par l'autorité compétente.

Le système affiche le bénéficiaire exact, le compte ou code marchand autorisé et les instructions à jour. Il ne doit pas afficher un compte personnel comme compte de collecte.

## 7.3 Paiement hybride

🔒 L'école peut définir, par cycle, niveau et rubrique :
- paiement en une fois ;
- paiement par tranches ;
- mensualités ;
- échéancier négocié ;
- combinaison de modalités ;
- remise, bourse ou exonération autorisée ;
- paiement partiel et avance ;
- trop-perçu à reporter ou rembourser ;
- ordre d'imputation réglable.

Aucun impayé ne doit suspendre automatiquement l'accès aux cours, examens ou évaluations. Une règle de service concernant cantine ou transport nécessite une décision de direction et une vérification juridique.

## 7.4 Dépôt de preuve et moteur d'audit

Le parent peut photographier ou importer un reçu, une capture ou un justificatif. Le moteur extrait : montant, date, référence, opérateur, bénéficiaire et identifiants présents.

Contrôles obligatoires :
- correspondance de l'enfant et de son matricule ;
- établissement et année scolaire ;
- rubrique et montant ;
- bénéficiaire autorisé ;
- référence de transaction ;
- date et statut de la transaction ;
- détection des doublons ;
- cohérence avec les relevés et le solde ;
- éventuelle annulation ou rétrofacturation.

La preuve téléversée n'est pas elle-même une confirmation d'encaissement.

Trois niveaux :
- confirmation automatique par source fiable et intégration autorisée ;
- rapprochement documentaire avec relevé ou portail officiel ;
- vérification humaine en cas de doute.

Une transaction ne peut être affectée qu'une seule fois. Toute correction, annulation ou réaffectation conserve l'ancienne valeur et un motif.

## 7.5 Lecture des SMS et compatibilité Android

La V2.0 prévoit la lecture des SMS financiers sans API, sur téléphone de l'économat, sans jamais lire PIN ni OTP. Cette orientation est conservée comme besoin de rapprochement automatisé, mais sa mise en œuvre est conditionnée par les permissions et politiques Android/Google Play applicables au moment de la publication.

Il est interdit de bâtir la continuité du produit sur une permission SMS dont l'application ne peut légalement ou contractuellement disposer. Solutions de repli :
- intégration officielle ou API autorisée ;
- relevé ou export bancaire ;
- portail marchand ;
- notification transactionnelle transférée volontairement ;
- preuve téléversée puis rapprochée ;
- contrôle manuel par l'économat.

NAXA Edu ne doit ni contourner les permissions, ni accéder aux messages personnels hors du périmètre autorisé, ni stocker des historiques SMS inutiles.

## 7.6 Reçus, comptes et comptabilité

Chaque paiement interne confirmé génère un reçu numéroté NAXA Edu. Les reçus officiels sont téléchargés ou référencés depuis la plateforme officielle concernée.

Les reçus sont accessibles au parent, téléchargeables et partageables. Un reçu annulé reste consultable avec le statut annulé et le motif.

Les soldes des comptes marchands ou bancaires peuvent être rapprochés avec dernière heure de mise à jour ; les trous de solde et opérations manquantes sont signalés.

Le suivi financier comprend recouvrement par classe, rubrique, famille et période, restes à recouvrer, prévisions, écarts de caisse, rapprochement, remboursements et clôtures.

---

# 8. NAXA Edu TEACHER SPACE — COMPTE ENSEIGNANT ET ACTIVITÉ QUOTIDIENNE

## 8.1 Compte individuel enseignant

🔒 Chaque professeur a son propre compte. Le compte est créé ou activé par l'administration autorisée. Le chef d'établissement lui affecte ses classes, matières et périodes.

Le professeur accède à :
- son tableau de bord ;
- ses établissements et affectations ;
- ses classes et listes d'élèves ;
- son emploi du temps ;
- les programmes et progressions applicables ;
- ses cours et préparations ;
- ses devoirs et évaluations ;
- ses scans et notes ;
- ses publications et bulletins selon droits ;
- les communications avec les parents dans le cadre autorisé.

Aucun professeur ne peut accéder à des classes ou matières non affectées.

## 8.2 Programme et progression pédagogique

Le programme de cours est chargé dans NAXA Edu par l'administration habilitée. Le professeur prépare ses séances à partir du programme applicable et de sa progression.

Chaque séance comprend :
- date et horaire ;
- classe et matière ;
- thème, chapitre et objectif ;
- compétences visées ;
- notions prévues ;
- activités pédagogiques ;
- supports et ressources ;
- devoirs ou exercices ;
- progression par rapport au programme ;
- statut : préparée, confirmée, dispensée, partiellement dispensée, reportée ou non dispensée.

## 8.3 Préparation de cours filmée par l'enseignant

🔒 Le professeur doit pouvoir filmer sa préparation de cours via l'application. Il enregistre une capsule pédagogique de préparation ou de présentation de la séance, liée à la classe, la matière et la date.

Cette capsule permet au parent de comprendre ce que les élèves vont étudier pendant la journée.

Elle peut comporter :
- une présentation du thème du jour ;
- les objectifs de la séance ;
- les notions à retenir ;
- les activités ou exercices prévus ;
- les ressources et fournitures ;
- les prérequis ou rappels utiles ;
- les devoirs attendus.

Le parent reçoit le programme quotidien et, lorsque la capsule est publiée, la vidéo de préparation correspondante.

La capsule est produite par l'enseignant lui-même. Elle ne doit pas filmer les élèves, les copies nominatives, les dossiers sensibles ou des tiers sans base juridique et autorisation. La préparation filmée n'est pas une captation vidéo automatique du cours en classe.

Les vidéos ont une durée, un format, une taille et une durée de conservation définis ; elles sont accessibles uniquement aux parents des élèves concernés et aux acteurs pédagogiques habilités.

## 8.4 Absence et remplacement d'un enseignant

🔒 Si un enseignant ne peut pas assurer un cours, il le signale depuis son compte : cours concerné, date, classe, matière et statut d'absence. Il n'a pas à publier des informations médicales privées.

Le censeur ou le responsable désigné confirme l'absence et décide ou enregistre :
- remplacement par un autre enseignant ;
- réorganisation de l'emploi du temps ;
- étude surveillée ;
- travail autonome encadré ;
- report du cours ;
- annulation motivée lorsqu'elle est inévitable.

Le parent doit pouvoir connaître, pour son enfant et sa classe :
- le cours qui était prévu ;
- le cours réellement en cours ;
- le professeur initialement affecté ;
- le statut absent lorsque l'absence est confirmée ;
- le remplaçant, s'il existe ;
- l'activité réellement organisée à la place ;
- l'heure de la dernière mise à jour.

La plateforme ne doit pas afficher un état « cours en cours » sans confirmation suffisante. Le statut doit être horodaté et peut indiquer « planning prévu » si la réalité n'a pas encore été confirmée.

Le parent reçoit une notification lorsque le changement affecte le programme de son enfant. Le motif privé de l'absence n'est pas communiqué.

## 8.5 Suivi du déroulement réel

Le professeur ou le censeur peut confirmer le démarrage et la fin du cours. L'application maintient une frise quotidienne : prévu, confirmé, en cours, terminé, remplacé, reporté ou non dispensé.

Le parent consulte l'emploi du temps, le cours en cours, le cours précédent, les changements et le travail à faire.

La progression du programme est mise à jour par l'enseignant, puis suivie par la direction.

---

# 9. NAXA Edu SMART GRADING — SCAN DES COPIES, NOTES ET DIFFUSION

## 9.1 Principe

🔒 Le professeur ne doit pas être obligé de ressaisir manuellement toutes les notes. Après correction pédagogique des copies, il utilise NAXA Edu pour scanner les copies et laisser le système extraire automatiquement les notes.

Le système identifie la copie, lit la note inscrite ou la zone de notation structurée, propose la valeur et l'associe au bon élève, à la bonne matière, classe, évaluation et période.

🔒 Aucune note extraite ne devient officielle sans le OK explicite du professeur.

L'IA ou la vision ne doit pas corriger seule les réponses libres ni décider de la note de l'élève. Le professeur reste celui qui corrige et valide.

## 9.2 Préparation de l'évaluation

Le professeur sélectionne :
- établissement ;
- année ;
- classe ;
- matière ;
- type d'évaluation ;
- date ;
- barème ;
- coefficient ;
- durée éventuelle ;
- liste des élèves attendus ;
- modalités de traitement des absents et exemptions.

NAXA Edu prépare un registre et, si nécessaire, un gabarit de copie ou une fiche de notation avec QR ou code unique.

## 9.3 Scan des copies

Le professeur peut :
- scanner une copie à la fois ;
- scanner plusieurs copies en lots ;
- scanner plusieurs pages par copie ;
- reprendre une image floue ;
- associer manuellement une copie non identifiée ;
- reprendre un lot après une coupure réseau.

Le moteur :
- détecte les bords et redresse l'image ;
- identifie le QR ou la référence de copie ;
- vérifie l'élève et l'évaluation ;
- détecte les pages manquantes ou doublons ;
- localise la zone de note ;
- extrait la note et le barème ;
- indique la confiance de lecture ;
- signale les valeurs ambiguës, illisibles ou hors barème.

## 9.4 Validation par le professeur

L'interface présente la copie et la note extraite côte à côte. Le professeur peut accepter, corriger ou rejeter l'extraction. Chaque validation est nominative, horodatée et historisée.

Une note illisible, une copie sans identité fiable, une note hors barème ou une incohérence doit rester en attente.

Le scan en lot ne signifie pas validation en lot aveugle. Le professeur peut valider plusieurs notes après examen, mais chaque résultat doit être identifiable et traçable.

## 9.5 Mise à jour automatique du bulletin

Dès que le professeur valide une note :
- elle est enregistrée dans le registre de notes ;
- la moyenne de la matière est recalculée selon les règles de l'établissement ;
- les moyennes et bulletins provisoires de l'élève sont actualisés ;
- les tableaux de bord autorisés sont mis à jour.

Les règles de moyenne, coefficients, arrondis, absences, exemptions, rattrapages et notes neutralisées sont paramétrées par section et période. Tous les calculs doivent être reproductibles et vérifiables.

## 9.6 Diffusion par le professeur

🔒 Lorsque toutes les notes attendues de l'évaluation sont traitées, le professeur peut cliquer sur DIFFUSER.

Avant l'activation du bouton, le système contrôle :
- copies attendues ;
- copies scannées ;
- notes extraites ;
- validations du professeur ;
- doublons ;
- notes hors barème ;
- absents, dispensés et exemptions ;
- notes manquantes et justifications ;
- affectation du professeur ;
- statut de l'évaluation.

Les exceptions autorisées doivent être explicitement qualifiées. Aucune note manquante ne peut être remplacée par zéro automatiquement sans règle validée et traçable.

Après diffusion :
- les notes de l'évaluation deviennent visibles aux parents autorisés ;
- les moyennes sont mises à jour ;
- les parents concernés reçoivent une notification ;
- la publication est enregistrée avec son auteur, date, heure et version ;
- les parents ne reçoivent jamais le tableau nominatif des autres élèves.

La diffusion d'une évaluation par un professeur n'est pas automatiquement la clôture officielle d'un bulletin trimestriel ou annuel. La direction conserve la clôture des périodes, conseils de classe et bulletins officiels selon les règles de l'école.

## 9.7 Corrections après publication

Une note publiée ne peut jamais être modifiée silencieusement. Le professeur demande une correction avec motif ; le système conserve l'ancienne valeur, la nouvelle valeur, l'auteur, les validations et la date. Les parents concernés sont notifiés de la modification.

## 9.8 Notification parentale

La notification indique qu'une nouvelle évaluation est disponible et donne accès au dossier de l'enfant. Par défaut, la note complète n'est pas affichée sur l'écran verrouillé du téléphone. Les parents peuvent consulter les résultats après authentification.

Les notifications sont regroupées lorsque plusieurs enfants ou matières sont concernés, sans exposer des données d'autres familles.

---

# 10. NAXA Edu FAMILY — ESPACE PARENT ET SUIVI MULTI-ENFANTS

## 10.1 Compte familial

🔒 Le parent utilise un seul compte NAXA Edu FAMILY pour plusieurs enfants et plusieurs établissements, qu'ils utilisent NAXA Edu SCHOOL ou un logiciel tiers connecté. L'accueil regroupe les enfants mais chaque dossier reste cloisonné par établissement, enfant, source de données et droits de consultation.

Pour un établissement connecté par API, l'application présente les informations reçues du logiciel tiers dans les mêmes parcours parentaux que les données NAXA Edu, lorsque les modules correspondants sont disponibles. Chaque fiche ou information externe indique l'établissement émetteur, le prestataire source, la date et l'heure de dernière synchronisation et, si nécessaire, un statut de fraîcheur ou de retard.

Une donnée reçue d'un prestataire tiers est affichée comme information transmise par ce système source ; NAXA Edu ne la présente pas comme ayant été produite ou vérifiée par NAXA Edu lorsque ce n'est pas le cas.

Chaque enfant présente :
- résumé de la journée ;
- programme prévu et cours réels ;
- professeur et changements d'enseignant ;
- présence, arrivée et sortie ;
- notes publiées et bulletins ;
- devoirs et cahier de textes ;
- solde, échéances et reçus ;
- cantine et transport ;
- circulaires, convocations et rendez-vous ;
- communauté de son établissement ;
- ressources Knowledge ;
- autorisations de retrait.

## 10.2 Accès à deux niveaux

Le matricule seul ne suffit jamais à ouvrir les données confidentielles.

Niveau restreint : opérations qui peuvent être réalisées sans accès aux données scolaires personnelles, selon le mécanisme autorisé.

Niveau complet : matricule ou identifiant associé à un code parent sécurisé, compte authentifié, lien tuteur vérifié et appareils/sessions contrôlés. Pour un prestataire tiers, le lien est vérifié par le processus d'association décrit au chapitre 49 ; le jeton ou code reçu du prestataire ne remplace pas cette vérification.

Protection : limitation des tentatives, alertes de nouvelle connexion, gestion des appareils, révocation et déconnexion à distance. Après cinq échecs, blocage temporaire et alerte au tuteur, selon les tests anti-abus.

## 10.3 Vue multi-prestataires dans NAXA Edu FAMILY

🔒 Le parent retrouve dans son compte unique les enfants scolarisés dans des établissements équipés de NAXA Edu ou d'un logiciel tiers compatible et connecté. NAXA Edu FAMILY devient le point d'accès parental transversal, indépendant du logiciel de gestion choisi par chaque école. L'accueil familial peut mélanger des sources différentes sans fusionner les dossiers : chaque enfant reste rattaché à un établissement, chaque donnée à un fournisseur source, et chaque accès est contrôlé individuellement.

Le principe est celui d'une expérience parentale unifiée, pas d'une fusion des logiciels ni des bases de données. Un parent n'a pas à installer une application différente pour chaque prestataire compatible ; il utilise NAXA Edu FAMILY pour les données qui lui sont destinées et qui ont été effectivement connectées.

Pour un établissement tiers connecté, le parcours parent permet :
- d'identifier l'établissement et le prestataire à l'origine du dossier ;
- de rattacher le parent à l'enfant par invitation, QR ou code d'activation sécurisé, puis vérification ;
- de consulter les données scolaires que l'établissement a autorisées et que le contrat d'intégration permet de partager ;
- de recevoir les mises à jour et notifications prises en charge par le connecteur ;
- de visualiser l'heure de dernière synchronisation et de signaler une donnée manquante ou incohérente ;
- de consulter les autorisations et, lorsque le droit applicable le permet, demander la révocation du partage ou la correction d'une information.

Les éléments provenant d'un système tiers sont identifiés « transmis par [prestataire] pour [établissement] ». Ils ne sont pas fusionnés silencieusement avec une information NAXA Edu contradictoire. Un conflit est affiché ou mis en vérification selon son impact. L'application peut présenter une expérience unifiée, mais ne doit pas masquer l'origine ni la fiabilité temporelle des données.

## 10.4 Abonnement parent et gratuité de sécurité

🔒 NAXA Edu ACCESS est gratuit pour tout parent/tuteur autorisé et inclus dans la licence établissement par élève. Il comprend les fonctions essentielles : compte familial multi-enfants/multi-écoles, sécurité et événements arrivée/sortie, informations de bus lorsqu'elles sont disponibles, absences et changements de cours, programme du jour, statut du professeur et remplaçant confirmé, capsules de préparation publiées, notes diffusées, rang provisoire de son enfant, bulletins, convocations, rendez-vous, reçus, communauté, livret scolaire et ressources KNOWLEDGE autorisées.

🔒 NAXA Edu PREMIUM est facultatif et rattaché au compte familial. Il comprend assistant IA familial, résumés hebdomadaires écrits/audio, analyses avancées, parcours de révision recommandés, calendrier familial consolidé, détection de conflits d'agenda, recommandations de ressources, historique comparatif et préparation assistée des rendez-vous.

Le barème, les mensualités pendant neuf mois scolaires et les prix annuels égaux à sept mensualités sont définis au chapitre 23.3. Un enfant rattaché à deux écoles partenaires n'est compté qu'une fois. Le paiement ne modifie jamais les droits légaux des tuteurs.

---

# 11. BADGE QR, ARRIVÉES ET SORTIES — STUDENT GATE & FAMILY ALERTS

## 11.1 Principe

🔒 Le parent doit être informé lorsque son enfant arrive à l'école et lorsqu'il quitte l'école.

Le dispositif standard est le scan du QR code inscrit sur le badge scolaire, par un agent d'entrée autorisé ou un terminal de l'établissement. Le scan crée un événement horodaté d'entrée ou de sortie.

La notification est envoyée au parent lié à l'enfant :
- « Votre enfant est arrivé à l'école » ;
- « Votre enfant a quitté l'école ».

Le scan de badge constitue la preuve opérationnelle de l'événement de contrôle au portail ; il ne s'agit pas d'un suivi GPS continu de l'enfant.

## 11.2 Contrôles au portail

Au scan :
- vérification du QR signé et non révoqué ;
- affichage de la photo à l'agent ;
- contrôle visuel de l'enfant ;
- identification du portail et de l'appareil ;
- date, heure et sens entrée/sortie ;
- vérification des événements précédents pour éviter les doubles scans ;
- journal de l'agent.

Les scans incohérents ou répétés sont signalés. Un agent peut annuler une erreur de scan avec motif et historique.

## 11.3 Notifications et hors connexion

La notification push est envoyée dès que le réseau est disponible. Si l'école est hors connexion, l'événement reste stocké localement avec l'heure réelle de scan et l'identité de l'appareil ; il est synchronisé ensuite et la notification est marquée comme retardée. L'application ne doit jamais prétendre qu'une notification a été reçue en temps réel si le réseau était indisponible.

Les parents peuvent consulter l'historique arrivée/sortie et l'heure de l'événement.

Un SMS de secours peut être prévu sur la SIM de l'école ou par prestataire autorisé, sous réserve des permissions Android et de la réglementation télécom applicable. L'absence de smartphone ne doit pas faire perdre l'information au parent ; une procédure de contact alternative est définie par l'école.

## 11.4 Retrait sécurisé

Les personnes autorisées sont enregistrées par l'établissement, avec photo ou pièce requise selon la politique. Le parent peut autoriser un retrait ponctuel par un jeton à usage unique et durée limitée. Le vigile contrôle la personne, l'enfant et l'autorisation.

Les codes expirés, révoqués ou déjà utilisés sont refusés. En cas de réseau indisponible, une liste de secours chiffrée et limitée dans le temps peut être disponible sur terminal autorisé, avec journal de consultation.

---

# 12. NAXA SECURITY POUR NAXA Edu — CAMÉRAS ET IA DE DÉTECTION D'ÉVÉNEMENTS DANGEREUX

## 12.1 Objectif

🔒 NAXA Edu intègre les capacités logicielles pertinentes de NAXA SECURITY pour les établissements déjà équipés de caméras compatibles.

L'objectif est d'aider l'établissement à détecter plus rapidement des situations potentiellement dangereuses et à faire intervenir un responsable humain. Le système ne prétend pas garantir qu'aucun incident ne surviendra.

NAXA SECURITY reste une solution logicielle. Aucun matériel de caméra n'est fourni par défaut et aucun service de gardiennage ou de télésurveillance humaine 24/7 n'est inclus. L'établissement reste responsable de ses équipements, de leur installation, de leur alimentation, de leur réseau, de leur entretien et de la légalité du dispositif.

## 12.2 Compatibilité et raccordement

Le module doit pouvoir connecter les caméras et enregistreurs compatibles selon des protocoles et configurations validés : flux réseau, NVR/DVR ou connecteur local. La compatibilité exacte est testée caméra par caméra et modèle par modèle.

Chaque caméra dispose :
- d'un identifiant ;
- d'une école et d'un campus ;
- d'une zone ;
- d'une finalité ;
- d'un responsable autorisé ;
- d'une politique d'accès ;
- d'une durée de conservation ;
- d'un statut de connexion.

Les flux vidéo bruts ne sont pas diffusés dans l'application parent. L'accès direct au flux est réservé aux responsables de sécurité explicitement autorisés.

## 12.3 Zones vidéo autorisées et exclusions

🛡️ Avant activation, l'établissement doit réaliser une cartographie des caméras, informer les élèves, parents, personnels et visiteurs, préciser la finalité de chaque caméra et obtenir l'avis juridique nécessaire.

Zones susceptibles d'être examinées selon nécessité et base légale : portails, périmètre, accès aux bâtiments, zones de circulation autorisées et zones identifiées comme présentant un risque particulier.

Exclusions absolues du produit :
- toilettes et sanitaires ;
- vestiaires et espaces de déshabillage ;
- douches ;
- lieux de soin ou d'examen médical ;
- espaces de repos ou d'intimité ;
- toute zone où la captation serait disproportionnée ou interdite.

La captation en classe, dans les cours de récréation, cantines ou espaces de vie ne doit pas être activée par défaut. Elle nécessite une analyse de nécessité, de proportionnalité, de légalité et une validation écrite spécifique avant tout traitement.

Aucune écoute audio discrète n'est autorisée. La vidéo seule est le mode standard. Toute fonction audio est désactivée tant qu'une validation juridique distincte n'a pas été obtenue.

## 12.4 IA de détection d'événements dangereux

🔒 Le produit doit inclure une IA qui aide à détecter des cas dangereux dans les flux des caméras compatibles.

🔵 Familles d'événements candidates, sous réserve de validation, tests et analyse de faux positifs :
- altercation physique ou mouvement pouvant évoquer une bagarre ;
- personne au sol ou chute potentielle ;
- attroupement soudain ou mouvement de foule inhabituel ;
- intrusion ou présence dans une zone interdite ou en dehors des horaires ;
- franchissement du périmètre ou accès non autorisé ;
- fumée ou départ de feu lorsque la caméra et le modèle le permettent ;
- événement de sécurité au portail ou zone de circulation ;
- mouvement ou présence anormale signalés par des règles horaires et spatiales.

L'IA doit distinguer « événement possible détecté » de « incident confirmé ». Elle ne doit jamais affirmer seule qu'un élève a commis une faute ou qu'une personne est coupable.

## 12.5 Chaîne de traitement et intervention humaine

1. Le flux d'une caméra autorisée est analysé localement ou par un connecteur contrôlé.
2. L'IA détecte un événement potentiel et produit un signal avec date, zone, caméra, type, niveau de confiance et extrait strictement nécessaire.
3. L'alerte est envoyée au responsable de sécurité et aux personnes d'astreinte désignées.
4. Un humain vérifie l'événement, le qualifie comme confirmé, faux positif ou à surveiller.
5. Le responsable applique la procédure de sécurité de l'école.
6. Si l'incident concerne un enfant identifié de manière fiable par un processus non biométrique et une enquête humaine, le parent approprié peut être informé selon le protocole de l'établissement.
7. La décision, les actions et l'accès à l'extrait sont journalisés.

Les alertes critiques doivent être visibles immédiatement aux personnes responsables lorsque le réseau est disponible. Le système prévoit une procédure locale en cas de panne réseau.

## 12.6 Interdictions IA et exclusions NAXA SECURITY

🔒 Sont exclus :
- reconnaissance faciale ;
- identification biométrique d'un enfant à partir de son visage ;
- reconnaissance des émotions ;
- score de comportement ou profilage comportemental d'élève ;
- suivi individuel permanent d'un élève à travers toutes les caméras ;
- décisions automatiques de sanction, exclusion ou notation ;
- verrouillage automatique des portes ;
- appel automatique à la police ;
- IMSI ou surveillance de téléphones ;
- enregistrement vocal discret ;
- partage public d'images d'enfants.

L'IA sert à détecter un événement de sécurité, pas à surveiller la personnalité d'un enfant ni à remplacer les éducateurs.

## 12.7 Accès, preuves et conservation

Les accès sont déterminés par le rôle de sécurité et limités à l'établissement. Chaque lecture, extraction, partage ou suppression est journalisé.

Les images sont conservées pendant une durée définie par la finalité et validée juridiquement ; la conservation indéfinie est interdite. Un extrait lié à un incident peut être isolé et conservé selon une procédure documentée, une base légale et une échéance.

Les parents ne peuvent pas consulter librement les images en direct. Ils reçoivent les événements qui concernent leur enfant et qui ont été vérifiés par l'établissement. Toute demande d'accès à une image est traitée selon les droits des personnes, la protection des autres enfants et l'avis juridique.

## 12.8 Responsabilités

L'établissement est responsable de la finalité, de l'information, de l'emplacement et de l'usage de ses caméras. Le fournisseur logiciel agit selon le contrat, les instructions et obligations de sous-traitance applicables. Les procédures d'urgence, la présence de personnel et la réponse physique relèvent de l'établissement et des services compétents.

---

# 13. VIE SCOLAIRE, DISCIPLINE, SANTÉ ET SERVICES DE PROTECTION

## 13.1 Présence en classe

Appel par liste, badge ou QR selon matériel et choix de l'école. Les absences et retards sont enregistrés, justifiés et transmis au parent autorisé. La présence du portail et la présence en classe sont deux événements distincts.

## 13.2 Discipline et incidents

Le système enregistre incidents, témoins, mesures, responsables, pièces, convocations, sanctions et recours. Les sanctions sont motivées, validées par une personne habilitée et notifiées selon les règles de l'école.

L'IA peut repérer des tendances ou suggérer une alerte de répétition, mais ne décide jamais d'une sanction.

## 13.3 Infirmerie

Les données de santé sont minimales, séparées et strictement restreintes. Les enseignants ne voient pas les diagnostics et dossiers de santé, sauf consigne d'urgence strictement nécessaire. Les allergies ou consignes pratiques visibles à la cantine ou au transport sont limitées au minimum utile.

## 13.4 Convocations et mesures positives

Convocations de parents, élèves ou conseils : date, heure, lieu, motif, réception, rappel, rendez-vous et compte rendu.

Les mesures positives comprennent félicitations, encouragements et tableau d'honneur, avec règles de publication définies par l'école.

## 13.5 Urgences

L'établissement peut publier des alertes de fermeture, incident, météo, perturbation du transport ou urgence. Les messages sont validés par un responsable autorisé. Aucun appel automatique à la police ou service d'urgence n'est effectué par l'IA ; le personnel suit le protocole humain de l'établissement.

---

# 14. NAXA Edu COMMUNITY — COMMUNAUTÉ PRIVÉE PAR ÉTABLISSEMENT

## 14.1 Principe

🔒 Chaque établissement dispose de son propre espace COMMUNITY privé afin de permettre aux parents de communiquer autour de la vie scolaire.

L'accès est réservé aux parents et tuteurs vérifiés de cet établissement, ainsi qu'aux représentants de l'école disposant d'un rôle autorisé.

Un parent ayant des enfants dans plusieurs établissements peut accéder à plusieurs communautés indépendantes. Aucun flux communautaire inter-écoles n'est ouvert par défaut.

## 14.2 Espaces

Espaces possibles :
- vie générale de l'établissement ;
- communauté des parents ;
- groupe par classe ;
- communauté APEE ;
- événements et activités ;
- entraide et solidarité ;
- questions à la direction ;
- espaces temporaires liés à une réunion ou un événement.

## 14.3 Fonctions

Publications, commentaires, réactions, sondages, annonces épinglées, recherche, pièces jointes limitées, abonnements à des discussions, notifications et signalements.

Les publications sont identifiées comme :
- communication officielle de l'école ;
- échange de parents ;
- communication APEE ;
- annonce sponsorisée/partenaire, si cette catégorie est activée.

La communauté n'est pas un espace de publicité déguisée. Les critiques légitimes de l'école ne sont pas supprimées au seul motif qu'elles sont négatives.

## 14.4 Modération et mineurs

Le système propose règles affichées, modérateurs identifiés, signalement, traitement, recours, journal et retrait rapide des contenus dangereux.

Il est interdit de publier dans les espaces communautaires des photos d'enfants, des informations médicales, des données de discipline, des coordonnées privées non consenties ou des détails permettant de localiser un mineur. Aucun contact privé non encadré entre un adulte et un élève mineur n'est autorisé.

L'IA peut prioriser les signalements, jamais imposer seule une sanction irréversible.

---

# 15. MESSAGERIE, APPELS ET COMMUNICATION

Messagerie entre parent et enseignant, professeur principal, direction ou secrétariat, liée à l'enfant et à l'établissement. Les pièces jointes sont limitées. Les accusés de lecture, horaires de disponibilité, modèles, traductions FR/EN et journaux sont prévus.

Aucun enseignant ne peut avoir de conversation privée non encadrée avec un élève mineur.

Les appels intégrés parent-école sont prévus avec appel Internet et repli éventuel vers appel classique. Les coûts de relais, de stockage et d'usage doivent être mesurés et paramétrés.

Les messages groupés par classe ou établissement sont possibles avec accusé de réception. Le parent n'a pas besoin de communiquer son numéro personnel à l'enseignant.

Les communications WhatsApp sont préparées en un clic lorsque le parent ou l'agent l'initie ; NAXA Edu ne doit pas envoyer automatiquement des messages WhatsApp non autorisés.

Notifications applicatives gratuites selon le modèle retenu. SMS de secours depuis la SIM de l'école ou prestataire uniquement dans les conditions techniques, contractuelles et réglementaires autorisées.

---

# 16. SERVICES SCOLAIRES ET PATRIMOINE

## 16.1 Cantine

Menus, commandes, prépaiement, forfaits, scan des repas, comptage, stocks, achats, coûts, allergènes strictement nécessaires, prévisions, régimes déclarés, réductions de gaspillage et état de service.

## 16.2 Transport

Circuits, arrêts, véhicules, chauffeurs, accompagnateurs, assurances, maintenance, affectation des élèves, scan de montée et descente, notification au parent, incidents et alertes de retard. Pas de géolocalisation permanente de l'enfant par défaut.

## 16.3 Boutique et fournitures

Catalogue, fournisseurs, achats, bons de commande, réception, stocks, ventes, retours, inventaires, marges et imputations par élève.

## 16.4 Bibliothèque physique

Catalogue, exemplaires, prêts, retours, retards, réservations, historique et frais éventuels si autorisés.

## 16.5 Internat

Dortoirs, lits, affectations, présence de nuit, sorties, repas, frais et incidents. Réutilisation des fonctionnalités métier de NAXA HOTEL.

## 16.6 Patrimoine

Bâtiments, salles, mobilier, équipements, véhicules, contrats, assurances, entretien, inventaires, amortissements et maintenance.

---

# 17. NAXA Edu KNOWLEDGE — BIBLIOTHÈQUE ET RESSOURCES ÉDUCATIVES

## 17.1 Principe de gratuité parentale

🔒 Le parent accède gratuitement aux ressources éducatives du catalogue dans les conditions de leur licence. Une ressource dont la licence n'autorise pas le téléchargement peut rester accessible sous forme de lien externe, sans copie ni téléchargement proposé.

Les contenus sont organisés par section, cycle, niveau, classe, matière, chapitre, langue, type et année.

## 17.2 Quatre espaces

1. **Bibliothèque numérique :** livres, manuels, PDF, cours, audio et documents.
2. **Encyclopédie pédagogique :** articles structurés à la manière d'une encyclopédie scolaire, par domaines et niveaux.
3. **Vidéothèque :** liens vers des leçons vidéo, organisés par classe, matière, chapitre et objectif.
4. **Annales et examens :** anciennes épreuves, sujets, corrigés, barèmes disponibles et exercices de préparation.

Examens à indexer notamment : CEP/FSLC, BEPC, Probatoire, Baccalauréat, GCE O-Level et A-Level, BTS et examens professionnels, sous réserve de vérification de nomenclature.

## 17.3 Fonctions

Recherche, filtres, lecture, favoris, historique, progression, recommandation par niveau, audio, contrôle parental, signalement et téléchargement hors connexion uniquement lorsque la licence le permet.

Les vidéos externes sont référencées par lien ; l'app ne télécharge pas ni ne republie de contenus sans droit.

## 17.4 Acquisition et droits

Sources autorisées :
- partenariats signés ;
- ressources libres et domaine public ;
- contenus créés par enseignants avec autorisation ;
- catalogues de liens externes sans copie ;
- ressources sous licence autorisant expressément les usages proposés.

Chaque ressource conserve source, adresse, auteur, licence, date de collecte, droit de lecture, téléchargement et redistribution. Le collecteur de métadonnées respecte liste blanche, robots.txt et conditions d'utilisation ; il ne contourne aucune protection ni paywall.

Le classement par IA suggère niveau, matière, difficulté et langue avec niveau de confiance. Un modérateur humain valide le contenu et les droits.

Le catalogue cible de plus de 100 000 ressources reste un objectif de croissance, pas une quantité garantie au lancement. L'acquisition, le stockage, les licences et les coûts doivent être budgétés.

---

# 18. NAXA Edu OPPORTUNITIES — PLACE DE MARCHÉ ÉDUCATIVE

## 18.1 Principe

🔵 Place de marché d'annonces éducatives et professionnelles. Les parents consultent gratuitement. Les partenaires paient la publication selon une durée hebdomadaire. Aucun montant n'est inventé tant que le tarif n'est pas validé.

## 18.2 Catégories

Stages, formations, formations de vacances, cours de répétition, tutorat, préparation d'examens et concours, certifications, apprentissage de métiers, orientation, insertion professionnelle, événements et concours éducatifs.

## 18.3 Fiche d'annonce

Chaque annonce comprend partenaire, statut de vérification, catégorie, titre, description, objectifs, audience, âge/niveau ciblé, lieu, mode présentiel/distanciel, dates, durée, horaires, prix, places, prérequis, accréditation ou autorisation déclarée, contact, modalités de candidature et date d'expiration.

Le partenaire doit déclarer les conditions et justificatifs. Les annonces sont modérées avant publication.

## 18.4 Publication payante à la semaine

Processus :
1. ouverture du compte partenaire ;
2. vérification documentaire ;
3. dépôt de l'annonce ;
4. modération ;
5. choix de la durée ;
6. paiement ;
7. publication ;
8. expiration automatique ;
9. renouvellement ou archivage.

Formules possibles : Standard 7 jours, prolongation 7 jours, mise en avant 7 jours, campagne 30 jours. Les tarifs et niveaux de visibilité restent à arbitrer.

Les publications sponsorisées sont toujours identifiées. Aucun classement d'école dans l'annuaire ne peut être acheté.

## 18.5 Candidatures de mineurs

Le parent ou tuteur valide la candidature d'un mineur. Les partenaires ne peuvent pas contacter directement un mineur sans procédure encadrée. Les dossiers transmis sont minimisés et accessibles uniquement au partenaire sélectionné, avec traçabilité.

## 18.6 Programme de recommandation / affiliation

🔵 NAXA Edu doit prévoir un programme de recommandation pour établissements, parents et partenaires. Le code, l'attribution, l'éligibilité, les annulations, la prévention de fraude et le calcul des commissions doivent être tracés.

⚠️ Les montants, taux, plafonds, périodes de validation et bénéficiaires des commissions ne sont pas arrêtés dans le présent cahier et doivent être arbitrés avant activation commerciale.

---

# 19. ANNUAIRE DES ÉTABLISSEMENTS ET TRANSFERTS

L'annuaire recense les établissements partenaires volontaires : localisation, sections, cycles, séries, frais, services, capacité et coordonnées autorisées.

Les critères de tri sont transparents. Pas de classement payant ni publicité déguisée dans l'annuaire scolaire.

Le parent peut rechercher, comparer, préinscrire, demander un rendez-vous, programmer un appel et demander une visite. Ses recherches restent privées ; son école actuelle n'en est pas informée automatiquement.

Le transfert du dossier est demandé par le parent, notifié à l'école d'origine, contrôlé, validé, signé ou authentifié selon procédure, importé par l'école d'accueil avec autorisation et journalisé.

Un identifiant NAXA Edu stable peut relier les parcours entre établissements après arbitrage juridique et consentement lorsque requis. Il ne remplace pas les identifiants officiels.

---

# 20. ADMINISTRATION, RH, PAIE, COMPTABILITÉ, ACHATS ET GOUVERNANCE

## 20.1 Ressources humaines

Dossiers du personnel chiffrés et à accès restreint : identité, diplômes, pièces, affectations, types de contrat, historique, congés, absences, formation et évaluations.

Personnel permanent, contractuel, vacataire et intervenant externe.

Contrats CDI, CDD et vacation, modèles, avenants, période d'essai, échéances, attestations, départs et soldes. L'IA peut aider à rédiger ; humain et juriste valident les modèles et contrats.

## 20.2 Paie et obligations sociales

Bulletins, livre de paie, vacations horaires, avances, primes, retenues, congés payés et états de paie.

CNPS, impôts et cotisations gérés par tables paramétrables avec dates d'effet ; aucun taux légal figé dans le code. Les paramètres sont validés par un expert-comptable ou professionnel compétent avant mise en service.

Le dépôt officiel sur les portails concernés reste réalisé par l'établissement tant qu'une intégration habilitée n'est pas établie.

## 20.3 Comptabilité

Plan comptable SYSCOHADA, journaux, grand livre, balance, bilan, compte de résultat, TVA et taxes paramétrées, immobilisations, amortissements, budgets, centres de coûts, clôtures et rapprochements.

Les opérations doivent être traçables et respecter les règles d'écriture, de validation et de clôture. Une facture photographiée peut proposer une écriture, jamais la comptabiliser définitivement sans validation.

## 20.4 Achats, stocks et fournisseurs

Fournisseurs, demandes d'achat, appels de devis, bons de commande, réceptions, factures, paiements, dettes, stocks, inventaires et retours.

## 20.5 Gouvernance

Validation à plusieurs niveaux selon seuils, délégations, journal d'audit, rapports promoteur, consolidation multi-écoles, budgets par établissement et par service, documents partagés selon rôle.

Accès auditeur temporaire en lecture seule, limité à une école et aux informations autorisées.

---

# 21. INTELLIGENCE ARTIFICIELLE — ASSISTANTS ET LIMITES

## 21.1 Domaines

| Domaine | Fonctions assistées |
|---|---|
| Finance | prévision des retards, rapprochement suggéré, trésorerie, anomalies, prévisions de rentrée |
| Pédagogie | extraction de notes, création d'exercices, alignement au programme, propositions d'appréciation |
| Élève | aide à repérer risque de décrochage à finalité d'accompagnement, progression, recommandations |
| Vie scolaire | génération d'emploi du temps, remplacements, tri des événements et alertes vidéo |
| Parent | résumé hebdomadaire, assistant sur les échéances, emploi du temps et devoirs |
| Direction | copilote explicatif, comparatifs, alertes d'effectif, recouvrement et activité |
| RH | aide à la rédaction, classement documentaire et détection d'anomalies de paie |
| Sécurité | détection d'événements visuels dangereux dans zones autorisées et signalement à un humain |
| KNOWLEDGE | recherche sémantique dans les ressources approuvées avec citation de source |

## 21.2 Garde-fous

🔒 L'IA n'effectue aucune décision autonome de scolarité, notation, exclusion, sanction, paiement, transfert ou admission.

Les suggestions indiquent les éléments utilisés, le motif, la confiance et les limites. Les calculs déterministes restent locaux ou dans le backend contrôlé.

Aucune donnée personnelle d'enfant ne doit être envoyée à un prestataire IA externe sans base légale, minimisation/anonymisation adéquate, encadrement contractuel et autorisation requise.

Les réponses éducatives du tuteur IA doivent être adaptées à l'âge, limiter les contenus dangereux, citer les ressources de KNOWLEDGE et proposer une escalade adulte lorsque nécessaire.

## 21.3 Interdictions

Reconnaissance faciale, émotion, profilage de comportement, score de dangerosité individuel, décision autonome de sanction, correction automatique non validée par l'enseignant, décision financière, identification biométrique dans les caméras et transfert non autorisé de données de mineurs.

---

# 22. PILOTAGE, ACADEMIC RADAR, TABLEAUX DE BORD ET CLASSEMENTS

## 22.1 Pilotage global

Tableaux de bord par rôle : direction, censeur, économat, promoteur, RH, services, sécurité, professeur, parent, APE selon ses droits et administration plateforme.

Indicateurs : effectifs, inscriptions, paiements, recouvrement, trésorerie, présence, retards, progression des programmes, notes, publication des évaluations, bulletins, continuité des cours, heures non dispensées et rattrapées, incidents, repas, transports, communauté, Knowledge et Opportunities.

## 22.2 ACADEMIC RADAR — classement dynamique

🔒 Le système doit calculer et actualiser les classements à mesure que les enseignants valident et diffusent les notes, sans attendre la remise ou la clôture du bulletin trimestriel ou annuel.

Lorsqu'un professeur valide les notes puis clique sur DIFFUSER, les résultats de cette évaluation alimentent immédiatement le moteur de calcul des moyennes et classements provisoires. Les autres matières et évaluations alimentent ensuite le classement dès leur diffusion. Les mises à jour sont recalculées et propagées en temps réel lorsque la connexion le permet.

Le parent peut interroger le classement de son propre enfant avant la remise du bulletin et voir son rang évoluer au fur et à mesure des nouvelles notes diffusées. Le classement provisoire porte :
- la mention « provisoire / en cours de période » ;
- la période et le filtre sélectionnés ;
- le nombre d'évaluations et matières pris en compte ;
- le taux de couverture des notes disponibles ;
- la date et l'heure de dernière actualisation ;
- la règle de calcul et les limites de comparabilité.

Le parent ne voit que le rang, le percentile ou la tendance de son propre enfant et des informations agrégées sur le groupe de comparaison. Il ne voit ni les noms ni les notes individuelles des autres élèves. Aucun classement nominatif public d'enfants n'est publié dans COMMUNITY ou dans l'espace public.

## 22.3 Filtres ACADEMIC RADAR

Filtres combinables :
- organisation et groupe scolaire ;
- établissement et campus ;
- section et sous-système ;
- cycle ;
- niveau ;
- série et filière ;
- classe ;
- matière ;
- année scolaire ;
- trimestre, séquence, term ou semestre ;
- type d'évaluation ;
- compétence ou chapitre ;
- indicateur : meilleure moyenne, rang, percentile, progression, régularité, maîtrise ou évolution.

Le système distingue les classements bruts et les comparaisons normalisées. Il ne compare pas directement des classes, niveaux ou programmes non comparables. Un classement inter-niveaux ou inter-écoles n'est activé que si les barèmes, objectifs et évaluations sont comparables ou si un indicateur normalisé documenté est utilisé.

Les rangs ex æquo suivent une règle constante et documentée. Les notes manquantes, absences, dispenses, évaluations non diffusées et changements de barème sont gérés explicitement.

## 22.4 Deux palmarès complémentaires

- PALMARÈS PERFORMANCE : résultats, moyennes, maîtrise et réussite.
- PALMARÈS PROGRESSION : évolution, effort, régularité, compétences renforcées et rattrapage des lacunes.

La direction peut identifier le meilleur élève en mathématiques d'un niveau, d'une section ou d'un établissement sur des données comparables. Une requête « meilleur élève en mathématiques du collège » doit être précisée par niveau/période ou utiliser un indicateur normalisé ; les moyennes brutes de 6e et de 3e ne sont pas comparables par défaut.

## 22.5 SCHOOL INTELLIGENCE

Un assistant de pilotage permet aux directeurs et promoteurs de poser des questions en langage naturel : meilleurs résultats par matière, retards de programme, cours non rattrapés, notes non publiées, progression des classes, absentéisme, effectifs, recouvrement et incidents non clôturés.

Toute réponse affiche les filtres, la période, la source, l'heure de mise à jour, le périmètre et la définition de l'indicateur. L'assistant ne fabrique pas de chiffres et respecte les droits de l'utilisateur. Les réponses transversales du promoteur sont agrégées sauf permission individuelle expresse.

## 22.6 Exports et confidentialité

Exports PDF et Excel mis en forme et filtres favoris enregistrés. Les rapports nominatifs sont réservés aux personnels habilités. Le parent voit uniquement les informations de ses enfants. Aucun classement nominatif d'enfant n'est diffusé publiquement.

---

# 23. MODÈLE ÉCONOMIQUE ET TARIFICATION

## 23.1 Abonnement unique établissement — tarification dégressive par élève actif

🔒 Décision commerciale gelée V3.0.3 : un seul abonnement logiciel établissement, calculé par élève actif et par mois. L'école ne paie pas par professeur, compte, utilisateur ou module. Les comptes du personnel autorisés et tous les modules logiciels NAXA Edu sont inclus.

| Tranche marginale d'élèves actifs | Tarif par élève dans la tranche |
|---|---:|
| Du 1er au 1 000e | 30 FCFA / élève / mois |
| Du 1 001e au 5 000e | 20 FCFA / élève / mois |
| À partir du 5 001e | 10 FCFA / élève / mois |

Les tranches sont marginales : chaque taux ne s'applique qu'aux élèves compris dans sa tranche, et non à la totalité de l'effectif. Minimum de facturation : 15 000 FCFA par mois pour une école indépendante. Pour un groupe sous contrat consolidé, le minimum s'applique une seule fois au groupe.

| Élèves actifs | Calcul | Mensuel |
|---:|---|---:|
| 200 | minimum contractuel | 15 000 FCFA |
| 500 | 500 × 30 = 15 000 ; minimum contractuel applicable | 15 000 FCFA |
| 800 | 800 × 30 | 24 000 FCFA |
| 1 000 | 1 000 × 30 | 30 000 FCFA |
| 2 500 | 1 000 × 30 + 1 500 × 20 | 60 000 FCFA |
| 5 000 | 1 000 × 30 + 4 000 × 20 | 110 000 FCFA |
| 10 000 | 1 000 × 30 + 4 000 × 20 + 5 000 × 10 | 160 000 FCFA |

La licence inclut l'ensemble des modules logiciels : administration, finance, RH, Teacher Space, SMART GRADING, bulletins, Academic Radar, Family ACCESS, Community, Knowledge, School Finder, Opportunities et logiciels NAXA SECURITY. Aucun supplément par enseignant, compte ou module n'est appliqué.

Matériel, caméras, GPS, installation, SIM/données, connectivité, intervention physique et capacité exceptionnelle de stockage/calcul vidéo peuvent faire l'objet d'un contrat tiers distinct, transparent et accepté. Cela ne crée pas de frais supplémentaires par utilisateur ou module logiciel.

La licence est facturée sur 12 mois pour couvrir hébergement, sauvegardes, maintenance, support et conservation. Le comptage des élèves actifs et les mouvements d'effectif sont audités et définis uniformément.

## 23.2 Groupes scolaires

🔒 Le prix multi-sites est déterminé selon le total d'élèves inscrits dans l'ensemble des établissements du promoteur, et non par application indépendante de la tranche à chaque école. L'architecture multi-sites est incluse dans le principe de l'offre.

Pour un groupe, les effectifs actifs de toutes les écoles rattachées sont additionnés, puis les tranches marginales 30/20/10 sont appliquées au total. Une facture consolidée est émise et ventilée analytiquement par école. Le minimum de 15 000 FCFA s'applique une seule fois au groupe. Le comptage, les mouvements en cours d'année, les transferts et les doubles inscriptions temporaires sont tracés ; un élève est compté une seule fois à l'instant de facturation dans une même organisation.

## 23.3 Parents

🔒 Décision V3.0.3 confirmée : compte familial unique. ACCESS est gratuit. PREMIUM est facultatif et dégressif selon le nombre d'enfants distincts rattachés, indépendamment du nombre d'écoles partenaires.

| Enfants distincts | Mensuel | Annuel |
|---:|---:|---:|
| 1 | 600 FCFA | 4 200 FCFA |
| 2 | 900 FCFA | 6 300 FCFA |
| 3 | 1 150 FCFA | 8 050 FCFA |
| 4 | 1 350 FCFA | 9 450 FCFA |
| 5 | 1 550 FCFA | 10 850 FCFA |
| 6 et plus | 1 550 FCFA + 200 FCFA par enfant au-delà du 5e | Mensuel × 7 |

La mensualité est facturée pendant les neuf mois scolaires ; l'abonnement annuel équivaut à sept mensualités. Exemple : deux enfants dans deux écoles partenaires représentent un seul Premium familial de 900 FCFA par mois ou 6 300 FCFA à l'année. Un enfant n'est jamais recompté parce qu'il fréquente plusieurs écoles ou change d'école.

ACCESS comprend la sécurité, les arrivées/sorties, le suivi des cours, les notes diffusées, le rang de son enfant, les bulletins, les convocations, les reçus, COMMUNITY et le livret scolaire. PREMIUM comprend assistant IA familial, résumés écrits/audio, analyses avancées, révisions recommandées, calendrier consolidé, détection de conflits et fonctions d'accompagnement avancées.

Les droits légaux des tuteurs restent indépendants du rôle de payeur. Les fonctions ACCESS essentielles ne sont jamais suspendues pour défaut de souscription Premium.

## 23.4 Partage 80/20

La V2.0 prévoit 80 % pour NAXA Edu et 20 % pour le fonds de l'école géré avec l'APEE, calculés sur le montant net reçu après frais de l'opérateur.

Exemples arithmétiques avant frais :
- sur 4 200 FCFA annuels : 3 360 FCFA NAXA Edu et 840 FCFA fonds école ;
- sur 5 400 FCFA perçus sur neuf mois : 4 320 FCFA NAXA Edu et 1 080 FCFA fonds école.

Le partage est paramétrable par établissement à la création, consultable par les acteurs autorisés et reporté mensuellement. Le reversement est regroupé mensuellement ou trimestriellement selon convention et frais.

⚠️ L'arrivée d'un abonnement établissement payant crée un arbitrage : confirmer si la part de 20 % du Premium parent est maintenue en supplément de l'abonnement établissement, ou si la règle est remplacée/modifiée. La ventilation entre plusieurs écoles fréquentées par les enfants d'un même parent doit également être formalisée.

## 23.5 Opportunités et affiliation

Les partenaires paient la publication à la semaine. Les tarifs et options ne sont pas encore chiffrés.

Le programme d'affiliation est prévu, mais taux, commissions, conditions d'attribution, plafonds et calendrier de paiement restent à arbitrer.

## 23.6 Coûts à suivre

Hébergement, base de données, stockage des copies scannées et vidéos, sauvegardes, bande passante, notifications, appels, intégrations caméras, calcul IA, support, cartes imprimées, matériel compatible, SMS et conformité.

Les fonctions gratuites ou incluses ne doivent pas être considérées comme sans coût technique.

---

# 24. FRAIS OPÉRATEURS, TRÉSORERIE ET REVERSEMENTS

Les barèmes Mobile Money, banque, retrait, paiement marchand et transfert sont paramétrés par opérateur, canal, montant et date d'effet. Aucun tarif opérateur n'est supposé fixe.

Le parent voit, avant paiement, les frais qui lui sont imputés lorsqu'ils sont connus et autorisés. Le coût supporté par NAXA Edu ou l'école est comptabilisé.

Les reversements au fonds APEE sont regroupés pour éviter de multiplier les frais. Chaque versement conserve une référence, un bénéficiaire, un montant brut, frais, net, école et période.

Les relevés doivent distinguer :
- paiement initial ;
- frais opérateur ;
- remboursement ;
- annulation ;
- reversement au fonds ;
- retrait ;
- écart ou transaction manquante.

---

# 25. CONFORMITÉ ET PROTECTION DES DONNÉES

## 25.1 Cadre de conformité

🛡️ Le produit doit être conçu au regard de la loi camerounaise n° 2024/017 du 23 décembre 2024 relative à la protection des données à caractère personnel, de la loi n° 2010/012 relative à la cybersécurité et à la cybercriminalité, des règles applicables à l'éducation et des textes sectoriels pertinents.

La loi 2024/017 prévoit un délai transitoire de 18 mois à compter de sa promulgation pour la mise en conformité ; ce délai arrive à échéance le 23 juin 2026. Au 22 novembre 2026, la conformité doit donc être traitée comme une condition actuelle du produit, et non comme un chantier futur facultatif.

Le statut et les modalités de fonctionnement de l'autorité compétente, les textes d'application et les formalités propres aux traitements sensibles doivent être vérifiés par un juriste camerounais avant mise en service.

## 25.2 Programme de conformité NAXA Edu

À mettre en place :
- registre des traitements ;
- identification du responsable et des sous-traitants ;
- finalités et bases juridiques documentées ;
- information compréhensible des parents, élèves et personnels ;
- consentement ou autre base juridique valide lorsque requis ;
- collecte minimale ;
- gestion des droits des personnes ;
- durées de conservation par catégorie ;
- contrôle des accès ;
- chiffrement des données sensibles ;
- journal des consultations ;
- procédures d'incident ;
- contrats avec hébergeurs, IA et partenaires ;
- analyse et encadrement des transferts internationaux ;
- procédure de retrait et de suppression ;
- encadrement des caméras et des contenus vidéo.

Les dossiers de santé, discipline, garde, finances, RH et vidéos sont séparés logiquement et accessibles uniquement aux rôles compétents.

## 25.3 Mineurs et consentement

L'école informe les familles et les élèves selon l'âge et le contexte. Les autorisations photo, vidéo pédagogique, publication communautaire, vidéosurveillance, transport, santé et transfert ne doivent pas être confondues dans un consentement global.

Une autorisation de photo d'identification pour la carte ne vaut pas autorisation de diffusion communautaire ou de vidéosurveillance.

## 25.4 Vidéosurveillance

Chaque établissement documente ses finalités, emplacements, destinataires, durées de conservation, mesures de sécurité et informations visibles. Une validation juridique préalable est exigée. Les recommandations de la CNIL française peuvent servir de référence comparative de privacy-by-design, mais ne constituent pas le droit camerounais.

---

# 26. SÉCURITÉ TECHNIQUE, CONFIDENTIALITÉ ET JOURNALISATION

Exigences :
- contrôle d'accès par rôle, établissement, groupe, classe, affectation et relation parent-enfant ;
- authentification robuste et renouvellement/révocation des sessions ;
- limitation des tentatives et anti-bruteforce ;
- chiffrement en transit et au repos selon capacités des services ;
- journal d'audit append-only pour les opérations sensibles ;
- séparation des secrets et clés ;
- aucune clé de service dans les applications clientes ;
- validation serveur des opérations financières et pédagogiques ;
- sauvegardes chiffrées et restauration testée ;
- stockage privé des documents et images ;
- URLs de téléchargement temporaires ;
- antivirus / contrôle des fichiers téléversés ;
- limitation des pièces jointes ;
- contrôle des appareils de scan et terminaux de portail ;
- révocation de carte et d'appareil ;
- gestion des incidents et notifications ;
- tests d'intrusion et tests d'accès croisés.

Si Supabase est retenu après validation de l'architecture, toute table exposée doit avoir RLS activée et des droits SQL cohérents. Les vues, fonctions et buckets de stockage sont également sécurisés. Les clés privilégiées restent côté serveur. Les politiques sont testées en autorisant et en refusant les scénarios pour les rôles réels. L'architecture Supabase ne doit pas être considérée comme verrouillée tant que le prompt 0.1 et l'étude d'architecture du dépôt ne sont pas confirmés.

---

# 27. ARCHITECTURE TECHNIQUE ET INTÉGRATIONS

## 27.1 Applications

🔒 Pour la famille NAXA, l'orientation Android est du natif Kotlin avec Jetpack Compose. Les applications Web/PWA sont construites séparément sur le même socle de backend, contrats API et règles métier. Le code Android n'est pas supposé être converti automatiquement en Web/PWA.

Applications :
- NAXA Edu SCHOOL Android ;
- NAXA Edu FAMILY Android ;
- NAXA Edu DIRECTION Web ;
- NAXA Edu PARTNERS Web ;
- NAXA Edu PLATFORM ADMIN Web.

## 27.2 Backend

La V2.0 propose Supabase partagé avec la famille. Cette option demeure une proposition tant que la revue d'architecture du dépôt NAXA et le prompt 0.1 ne sont pas officiellement validés.

Les contrats métier doivent être indépendants des interfaces et inclure :
- API d'identité ;
- API organisation / écoles ;
- API élèves / inscriptions ;
- API paiements ;
- API pédagogique ;
- API notes / bulletins ;
- API présences / sécurité ;
- API communauté ;
- API Knowledge ;
- API partenaires / opportunités ;
- API notifications ;
- API BI et administration.

## 27.3 Hors connexion et synchronisation

Les opérations école suivantes doivent pouvoir être mises en file hors connexion selon les risques et conflits : inscription, consultation locale de listes autorisées, appel, scan de badge, scan de copies, préparation de cours, saisie de notes validées localement et événements de caisse sous contrôle.

Les opérations sensibles non confirmables hors connexion restent en état provisoire jusqu'au serveur : confirmation d'encaissement, clôture officielle de bulletin, révocation globale, validation finale de transfert et publication nécessitant contrôle central.

Chaque opération possède identifiant unique, clé d'idempotence, appareil, auteur, horodatage local et serveur, statut de synchronisation et résolution de conflit.

Aucune transaction financière, note ou alerte de sécurité ne doit être écrasée silencieusement.

## 27.4 Notifications

Canaux : push applicatif, WhatsApp préparé en un clic, SMS de secours lorsque permis, appels Internet ou classiques sous réserve de coûts et conformité.

La livraison est traçable : créée, envoyée, remise, lue lorsque le canal le permet, échec ou en attente réseau. Il ne faut pas confondre notification créée et notification effectivement reçue.

---

# 28. EXIGENCES NON FONCTIONNELLES

- Performance sur téléphones Android d'entrée de gamme.
- Interface simple en français et anglais.
- Contraste, tailles et navigation accessibles.
- Listes de milliers d'élèves fluides.
- Photos et vidéos compressées, tailles limitées et téléchargement différé.
- Haute disponibilité proportionnée au service.
- Sauvegardes régulières et tests de restauration.
- Plan de reprise après sinistre.
- Journalisation et surveillance technique.
- Séparation environnements développement, test et production.
- Gestion versionnée des programmes, barèmes, tarifs et politiques.
- Gestion des erreurs lisible.
- Tolérance réseau configurable.
- Synchronisation idempotente et anti-doublon.
- Tests de charge sur rentrée scolaire et publication massive des notes.
- Publication progressive des notifications pour éviter l'engorgement.
- Accessibilité aux parents disposant de téléphones modestes ou d'une connectivité faible.
- Stockage local limité, chiffré et révocable.
- Conservation et suppression conforme des médias et documents.

---

# 29. MODÈLE DE DONNÉES — ENTITÉS PRINCIPALES

Cette liste est un modèle conceptuel de référence, à détailler dans le dictionnaire de données et les migrations après revue d'architecture. Les noms ne constituent pas encore un schéma SQL exécuté.

## 29.1 Organisation

organizations, promoters, schools, campuses, school_years, school_settings, memberships, role_assignments, permissions, delegations, audit_log.

## 29.2 Structure pédagogique

sections, cycles, levels, series, tracks, classes, rooms, subjects, curricula, curriculum_versions, curriculum_units, calendars, terms, periods, timetable_slots, timetable_changes.

## 29.3 Élèves et familles

students, student_identifiers, national_matricules, local_student_references, guardians, family_accounts, student_guardians, guardian_permissions, custody_rules, authorized_pickups, student_photos, student_cards, card_versions, card_revocations, enrollments, admissions, transfers, student_documents, external_student_references, external_guardian_references, verified_student_identity_links.

## 29.4 Inscriptions et paiements

admission_cases, admission_steps, fee_items, fee_plans, installments, invoices, payment_orders, payment_proofs, payment_events, payment_matches, payment_allocations, receipts, reversals, refunds, scholarships, discounts, operator_fees, bank_accounts, balance_snapshots, cash_sessions, cash_movements, reconciliations, accounting_entries.

## 29.5 Personnel et enseignants

employees, teacher_profiles, teacher_assignments, teacher_substitutions, contracts, leaves, employee_attendance, payroll_runs, payslips, tax_tables, staff_documents.

## 29.6 Cours et pédagogie

lesson_plans, lesson_plan_versions, lesson_resources, teacher_preparation_videos, lesson_sessions, lesson_status_events, lesson_logs, homework, assignments, attendance, absences, justifications, assessment_types, assessments, assessment_rosters, assessment_rubrics, exam_copies, copy_pages, scan_batches, grade_extractions, grade_reviews, grade_entries, grade_approvals, grade_publications, grade_revisions, report_cards, report_card_versions, report_card_calculations, report_card_publications, live_report_snapshots, academic_rankings, ranking_snapshots, ranking_filters, ranking_publications, ranking_cohort_definitions, learning_competencies, student_competency_records, skill_evidence, learning_gap_indicators, remediation_recommendations, recovery_assignments, class_councils, exams, exam_registrations, exam_results.

## 29.7 Portail, sécurité et NAXA SECURITY

gate_devices, gate_events, student_arrival_events, student_departure_events, pickup_authorizations, pickup_events, visitor_logs, safeguarding_cases, incidents, incident_actions, camera_devices, camera_zones, camera_access_policies, camera_events, ai_event_detections, ai_detection_reviews, security_alerts, video_evidence, video_access_logs, retention_jobs.

## 29.8 Services

canteen_menus, canteen_orders, canteen_meals, canteen_checkins, allergies_minimal, bus_routes, bus_stops, bus_vehicles, bus_staff, bus_assignments, bus_events, vehicle_gps_devices, vehicle_gps_positions, bus_trip_sessions, bus_geofences, bus_eta_snapshots, student_boarding_events, student_alighting_events, safe_reunification_events, canteen_menu_versions, canteen_menu_publications, shop_items, inventory_movements, purchase_orders, library_catalog, library_loans, dormitories, beds, dormitory_assignments, assets, maintenance_tickets.

## 29.9 Communication et COMMUNITY

chat_threads, chat_messages, call_logs, notification_batches, notification_recipients, notification_deliveries, community_spaces, community_members, community_channels, community_posts, community_comments, community_reactions, community_reports, moderation_actions, school_transparency_projects, school_transparency_updates, school_transparency_documents, family_calendar_events, family_schedule_conflicts, parent_digest_snapshots, school_intelligence_queries, school_intelligence_results, moderation_appeals, community_blocks, community_events.

## 29.10 KNOWLEDGE et OPPORTUNITIES

knowledge_items, knowledge_articles, video_resources, exam_archives, content_sources, content_licenses, content_versions, content_downloads, reading_progress, link_checks, crawl_jobs, moderation_queue, partners, partner_verifications, opportunities, publication_periods, opportunity_payments, applications, application_consents, referral_codes, referral_attributions, referral_commissions.

## 29.11 Conformité et plateforme

processing_register, consent_records, privacy_requests, retention_policies, data_incidents, processor_contracts, data_transfer_records, devices, sessions, offline_operations, sync_conflicts, idempotency_keys, subscriptions, subscription_entitlements, revenue_shares, school_fund_ledger, payouts, support_tickets, external_education_providers, provider_organizations, provider_connections, provider_api_clients, provider_api_credentials, provider_scopes, provider_contracts, provider_data_sharing_authorizations, provider_student_mappings, provider_guardian_mappings, provider_sync_jobs, provider_sync_events, provider_sync_cursors, provider_webhook_deliveries, provider_data_provenance, provider_access_logs, integration_incidents.

---

# 30. RÉUTILISATION DES APPLICATIONS DE LA FAMILLE NAXA

La réutilisation porte sur les modules métier, composants et contrats d'API pertinents ; elle ne signifie pas copier des applications entières ni fusionner leurs bases sans contrôle.

| Produit source | Composants réutilisables |
|---|---|
| NAXA | paiements, caisse, ventes, stocks, facturation, fournisseurs, indicateurs |
| NAXA HOTEL | chambres, dortoirs, occupation, hébergement, restauration et internat |
| COTIZ | APEE, adhésions, cotisations, réunions, votes, contributions et transparence |
| NAXA SERVICES | tickets, interventions, maintenance, prestataires et ordres de travail |
| JOBLY | orientation, compétences, stages, insertion, entreprises et carrière |
| LOYABLE | bâtiments, locaux, contrats, patrimoine immobilier et maintenance |
| GrillaD | menus, production et restauration collective |
| ZIPPLE | commandes, ventes, achats, approvisionnements et stocks de cantine/fournitures |
| NAXA SECURITY | caméras compatibles, contrôle d'accès logiciel, événements, détection IA et alertes |
| BOOTIK | achats, stocks, inventaires, recouvrement et gestion multi-sites |
| KIOSKO | reconnaissance SMS, rapprochement, déduplication et audit des transactions |
| WideMeet | réunions, agenda, invitations, salles vidéo, présence, votes et procès-verbaux |

Le chapitre 51 détaille la matrice de capitalisation, les sources, les frontières métier scolaires et les preuves minimales de réemploi. Il complète cette cartographie sans étendre les exigences validées.

Les données restent séparées par domaine, établissement et finalité. Les intégrations internes comme externes utilisent des API versionnées et des permissions minimales.

## 30.1 NAXA Edu CONNECT — interopérabilité avec les logiciels scolaires tiers

NAXA Edu doit exposer un programme d'intégration destiné aux éditeurs, intégrateurs et prestataires qui fournissent déjà aux établissements des logiciels de gestion scolaire, de notes, de présence, de facturation ou de communication avec les familles.

Le prestataire conserve son logiciel et son référentiel opérationnel. NAXA Edu fournit une passerelle API documentée pour permettre à ce prestataire de transmettre à NAXA Edu les données scolaires qu'il est autorisé à partager. Les parents concernés retrouvent ensuite ces informations dans NAXA Edu FAMILY, sans devoir utiliser une deuxième application parentale pour les consulter.

Les flux peuvent être réalisés par API serveur-à-serveur, événements/webhooks signés ou synchronisation planifiée incrémentale. Les contrats d'API sont versionnés, documentés, testables dans un environnement sandbox et assortis de règles de quotas, de reprise et de surveillance. L'intégration ne doit jamais demander au prestataire de placer des secrets API dans l'application mobile du parent.

Le prestataire est identifié, vérifié et lié aux établissements qui l'autorisent. Chaque connexion dispose d'identifiants techniques dédiés, de permissions (scopes) limitées, d'une date d'expiration ou de rotation, d'un statut révocable et d'un journal d'utilisation. Les échanges utilisent un canal chiffré. Les notifications serveur-à-serveur sont authentifiées et protégées contre les rejeux et les doublons.

Les données sont reçues dans une zone d'intégration, validées selon le schéma et le contrat, reliées aux identifiants externes, puis mises à disposition du modèle parent seulement après validation des liens parent-enfant et des autorisations. Les noms, matricules locaux ou dates de naissance ne peuvent pas être utilisés seuls pour fusionner automatiquement deux dossiers. Tout rapprochement incertain est placé en file de vérification.

Les informations externes conservent leur source, leur établissement émetteur, leur identifiant externe, leur date d'émission, leur date de synchronisation, leur version et leur statut de validité. Les données source ne sont pas modifiées dans le logiciel tiers par NAXA Edu. La synchronisation ne crée aucun droit de modification ou d'écriture en retour, sauf contrat, API et périmètre séparément autorisés.

Les établissements et prestataires choisissent explicitement les catégories partagées. Les familles ne voient que les informations relevant du lien de responsabilité vérifié et du périmètre autorisé. La mise à disposition d'une donnée d'un autre fournisseur ne contourne jamais les restrictions de garde, les droits des autres tuteurs, les règles de confidentialité ou les droits de l'enfant.

Les catégories susceptibles d'être intégrées comprennent notamment : identité scolaire et classe, inscription et statut de scolarité, emploi du temps, présence et absence, devoirs, notes validées et diffusées, bulletins publiés, annonces officielles, échéances et reçus de frais, ainsi que les informations de transport ou de cantine lorsqu'elles sont effectivement gérées par le système source et autorisées.

Les données de santé détaillées, notes internes, dossiers disciplinaires confidentiels, messages privés, données RH, informations concernant d'autres élèves, images de vidéosurveillance et éléments de garde ou de situation familiale ne sont pas transmis par défaut. Toute catégorie particulièrement sensible requiert une analyse spécifique, une autorisation distincte et un gate juridique et sécurité avant activation.

Le parent identifie clairement la source des données dans NAXA Edu FAMILY. En cas de panne du prestataire ou d'échec de synchronisation, l'application affiche la date de dernière mise à jour et un état « synchronisation en retard » ou équivalent ; elle ne présente jamais une donnée ancienne comme une donnée temps réel.

En cas de fin de contrat, de retrait d'autorisation ou de révocation d'un connecteur, les nouveaux flux sont immédiatement suspendus. Les données déjà reçues sont traitées selon le contrat, les demandes des personnes, les durées de conservation et les obligations légales ; elles ne sont ni effacées arbitrairement ni conservées sans base et sans durée définie.

## 30.2 Parcours d'activation d'un prestataire

1. Le prestataire demande l'accès au programme NAXA Edu CONNECT et fournit son identité juridique, ses coordonnées, le descriptif de sa solution et les établissements concernés.
2. NAXA Edu vérifie le prestataire, sa capacité à partager les données et les rôles respectifs des parties.
3. Un contrat d'intégration et de traitement des données est conclu ; il précise les finalités, catégories, responsabilités, sécurité, sous-traitants, conservation, assistance, incidents, retrait et réversibilité.
4. L'établissement autorise explicitement la connexion et choisit les modules et catégories de données à partager.
5. NAXA Edu crée un client API dédié, limité à cet établissement et aux scopes approuvés.
6. Le prestataire effectue l'intégration et les tests en sandbox, puis soumet le connecteur à une recette de sécurité, de cohérence, d'identité et de droits.
7. Après validation, la connexion de production est activée et surveillée.
8. Les parents rattachent leur compte à l'enfant avec un parcours d'activation sécurisé ; les droits sont vérifiés avant l'ouverture des données.
9. Les synchronisations, incidents, changements de périmètre et révocations restent auditables.

La participation au programme ne donne pas au prestataire une licence pour accéder aux données des parents, des élèves ou des écoles en dehors de l'intégration convenue. NAXA Edu ne garantit pas automatiquement l'exactitude du système tiers : la source et sa date sont toujours identifiables.

## 30.3 Modèle canonique et adaptateurs de connecteurs

NAXA Edu maintient un modèle de données parent commun afin que des fournisseurs différents puissent alimenter les mêmes écrans sans imposer leur schéma interne. Chaque connecteur traduit le schéma du prestataire vers ce modèle canonique, sans modifier le sens métier de l'information.

Les catégories canoniques comprennent au minimum : établissements et années scolaires ; élèves et références externes ; responsables légaux et rattachements ; inscriptions et classes ; emploi du temps et séances ; présences et absences ; devoirs ; évaluations et notes ; bulletins ; communications ; échéances et transactions de paiement ; transport ; cantine ; autorisations et notifications. Les champs non pris en charge par un fournisseur sont explicitement absents ou signalés comme indisponibles, jamais remplis par supposition.

Chaque connecteur documente un mapping champ source → champ canonique, les statuts disponibles, les fuseaux/horodatages, les unités et formats, les règles de correction, les champs obligatoires, les champs facultatifs et les limites de qualité. Les données incompatibles ou non interprétables sont mises en quarantaine et remontées au tableau de bord du connecteur.

## 30.4 Certification et niveaux de partenaire

Le programme NAXA Edu CONNECT distingue les étapes suivantes :
- **Enregistré** : identité et solution du prestataire déclarées ; aucun accès de production accordé.
- **Sandbox** : accès aux données fictives et à l'environnement de test ; aucune donnée réelle d'élève.
- **Connecteur testé** : tests fonctionnels, mapping, identité, permissions et résilience passés pour un établissement donné.
- **Partenaire certifié** : audit du connecteur, conformité aux versions API, tests de sécurité et procédure de support validés.
- **Partenaire stratégique** : intégration multi-établissements, capacité de support, surveillance et engagements opérationnels renforcés, selon convention.

Un statut de partenaire n'est pas une certification réglementaire ou une garantie de conformité globale du prestataire. NAXA Edu peut suspendre un statut après incident ou changement important du connecteur. Toute modification majeure d'API ou de modèle de données repasse par les tests de compatibilité.

## 30.5 Visibilité et lancement depuis les applications partenaires

Le parcours normal reste l'utilisation de NAXA Edu FAMILY. Le prestataire tiers peut aussi proposer dans son interface un lien profond ou bouton « Ouvrir dans NAXA Edu FAMILY » menant vers l'écran de l'enfant ou de l'établissement après authentification et contrôle des droits. Le mécanisme de liaison utilise un code court-vivant ou un flux d'autorisation sécurisé ; il ne transmet jamais de secret API à l'application mobile du prestataire.

Un SDK, widget embarqué ou affichage en marque blanche peut être étudié ultérieurement. Il ne fait pas partie du socle obligatoire initial et exige une étude de sécurité, d'expérience utilisateur, de responsabilité et de gestion des sessions avant validation.

---

# 31. JALONS DE RÉALISATION

Le projet est construit par jalons testables, sans pilote public si la décision de lancement direct est maintenue. Aucun jalon ne signifie que le produit peut être mis en service sans recette complète.

| Jalon | Contenu |
|---|---|
| E0 | Architecture, comptes, multi-tenant, rôles, audit, sécurité, synchronisation et design system |
| E1 | Organisations, écoles, sections, cycles, élèves, familles, matricules, cartes et SMART ENROLL |
| E2 | Bordereaux, paiements, preuves, audit, rapprochement, reçus, caisse et comptabilité |
| E3 | NAXA Edu FAMILY, compte familial, abonnements, alertes et notifications |
| E4 | Programmes, emplois du temps, comptes enseignants, affectations, cours et préparations filmées |
| E5 | SMART GRADING, scan, validation, diffusion, calculs et bulletins |
| E6 | Badge QR, arrivées/sorties, retrait sécurisé, présences et gestion des incidents |
| E7 | NAXA SECURITY, caméras compatibles, IA événementielle, revue humaine et journalisation |
| E8 | COMMUNITY, messagerie, appels et modération |
| E9 | Cantine, transport, boutique, bibliothèque physique, internat et patrimoine |
| E10 | RH, contrats, paie, comptabilité complète, achats et gouvernance |
| E11 | KNOWLEDGE : bibliothèque, encyclopédie, vidéos, annales et licences |
| E12 | OPPORTUNITIES, partenaires, annonces hebdomadaires et affiliation |
| E13 | Annuaire, transferts, passeport scolaire, BI, IA et recette complète |
| E13.1 | NAXA Edu CONNECT : programme prestataires, API versionnée, sandbox, contrats, synchronisation externe, association vérifiée des parents et recette des connecteurs |
| E13.2 | Normalisation des données, matrice de source de vérité, adaptateurs par prestataire, certification et tableau de bord de santé des connecteurs |
| E13.3 | Expérience NAXA Edu FAMILY multi-prestataires, notifications externes, historique de provenance, liens profonds et support de premier niveau |
| E14 | Préparation de mise en service, formation, support, surveillance et plan de reprise |

---

# 32. CRITÈRES DE RECETTE OBLIGATOIRES

## 32.1 Inscription et paiement

- Une inscription existante est retrouvée sans créer un doublon.
- Un matricule national existant est réutilisé.
- Un transfert est régularisé dans le circuit officiel avant paiement réglementaire concerné.
- Un bordereau contient les bonnes rubriques et montants.
- Le parent peut charger une preuve et suivre son statut.
- Une capture d'écran seule ne confirme pas automatiquement un encaissement.
- Un paiement confirmé est imputé une seule fois.
- Une transaction incertaine est mise en file humaine.
- Un reçu officiel n'est jamais remplacé par un reçu interne.
- L'inscription n'est confirmée qu'après satisfaction des conditions ou exonération autorisée.
- Un parent peut inscrire plusieurs enfants avec des paiements distincts.
- Les pièces et données sensibles ne sont visibles que par les rôles autorisés.

## 32.2 Professeurs et cours

- Chaque professeur dispose d'un compte personnel.
- Le chef d'établissement affecte les classes, matières et périodes.
- Le professeur ne voit que ses affectations.
- Le programme applicable est visible par niveau et matière.
- Le professeur prépare le cours dans l'application.
- Le professeur peut enregistrer une capsule de préparation sans filmer les élèves.
- Le parent voit le programme prévu du jour.
- L'enseignant peut déclarer une absence liée au cours concerné.
- Le censeur peut confirmer et affecter un remplaçant ou une activité de substitution.
- Le parent voit le cours réellement en cours, le statut de l'enseignant et l'heure de mise à jour.
- Une absence non confirmée n'est pas présentée comme un fait vérifié.

## 32.3 SMART GRADING

- Une copie scannée est associée au bon élève et à la bonne évaluation.
- Une page manquante ou un doublon est détecté.
- Une note illisible ou hors barème est bloquée pour vérification.
- Le professeur visualise la copie et la note extraite.
- Aucune note n'est officielle sans le OK du professeur.
- Le bulletin provisoire se met à jour après validation.
- Le bouton DIFFUSER est bloqué tant que les éléments requis ne sont pas traités.
- Les notes diffusées sont visibles uniquement aux tuteurs concernés.
- Les parents reçoivent une notification de publication.
- Une correction après diffusion conserve l'historique et notifie.
- Un bulletin officiel peut être clôturé par la direction selon le circuit défini.

## 32.4 Badge et sécurité

- Un badge valide produit un événement d'arrivée ou de sortie.
- Un badge révoqué est refusé.
- La photo est présentée à l'agent pour contrôle visuel.
- Le parent reçoit une alerte d'arrivée et de sortie lorsque le réseau permet la livraison.
- En mode hors connexion, l'événement est conservé et la notification est marquée retardée après synchronisation.
- Le QR n'expose pas de données personnelles lisibles.
- Le double scan ou l'ordre incohérent est signalé.
- Le retrait sécurisé refuse un code expiré, révoqué ou déjà utilisé.
- Le parent ne reçoit pas de flux vidéo des caméras.

## 32.5 NAXA SECURITY / IA vidéo

- Seules les caméras autorisées et référencées peuvent être connectées.
- Chaque caméra dispose d'une finalité et d'une zone documentées.
- Les zones interdites ne peuvent pas être activées.
- L'IA crée un événement potentiel et non une culpabilité.
- Un humain qualifie l'alerte.
- Aucun profil individuel ni score comportemental n'est produit.
- Aucune reconnaissance faciale n'existe.
- Aucune écoute audio discrète n'existe.
- Aucune sanction ni action de police n'est déclenchée automatiquement.
- L'accès aux images et extraits est journalisé.
- Les règles de conservation sont appliquées et testées.
- Le parent reçoit seulement une information pertinente autorisée concernant son enfant, jamais une image d'autres enfants.

## 32.6 COMMUNITY

- Un parent accède seulement à la communauté d'une école où son lien est vérifié.
- Les communautés d'établissements distincts sont cloisonnées.
- Les annonces officielles sont distinctes des publications parentales.
- Les signalements déclenchent un suivi traçable.
- Les parents peuvent contester une décision de modération.
- Les critiques légitimes ne sont pas supprimées uniquement pour protéger l'image de l'école.
- Les photos et identifiants sensibles d'enfants sont interdits dans les espaces communautaires.

## 32.7 KNOWLEDGE et OPPORTUNITIES

- Une ressource sans droit de téléchargement n'est pas téléchargée.
- Une ressource affiche source et licence.
- Les liens morts sont détectés.
- Une ressource proposée par IA passe en modération.
- Un partenaire non vérifié ne peut pas publier.
- Une publication payée expire selon la durée.
- Une annonce destinée à un mineur exige la validation du tuteur pour candidature.
- Le contenu sponsorisé est clairement identifié.

## 32.8 Sécurité des données et exploitation

- Un parent ne peut jamais accéder aux données d'un autre enfant.
- Un professeur ne peut pas consulter finance ou santé sans habilitation spécifique.
- Un directeur ne voit que son école.
- Un promoteur ne voit que ses établissements et droits autorisés.
- Les opérations hors connexion se synchronisent sans doublon.
- Les conflits sont visibles et résolus selon règles explicites.
- Les sauvegardes peuvent être restaurées.
- Les permissions sont testées positivement et négativement.
- Les journaux et les exports respectent les règles de conservation.
- Les coûts et limites d'hébergement sont mesurés avant montée en charge.

## 32.9 NAXA Edu CONNECT et prestataires tiers

- Un prestataire ne peut pas activer une connexion sans vérification, contrat et autorisation explicite de l'établissement concerné.
- Chaque identifiant API est dédié à un prestataire et à un périmètre d'établissement ; les scopes sont testés en autorisation et en refus.
- Aucun secret API n'est embarqué dans l'application mobile parent ou transmis au terminal de l'élève.
- Un événement de synchronisation invalide, non authentifié, dupliqué ou rejoué est rejeté ou traité de façon idempotente.
- Une mise à jour reçue conserve la source, l'identifiant externe, la date d'émission, la date de réception et l'historique de version.
- Le rapprochement élève ne peut pas s'appuyer uniquement sur le nom, la date de naissance ou un matricule non vérifié.
- Un parent ne voit les données du système tiers qu'après authentification, association vérifiée et contrôle des droits de garde.
- Un parent ne peut consulter que les catégories partagées par l'établissement et autorisées pour son lien avec l'enfant.
- Les données d'un autre élève, d'une autre famille ou d'un autre établissement ne sont jamais accessibles par changement d'identifiant ou manipulation d'API.
- Les données tierces affichent leur établissement source, leur prestataire et leur dernière date de synchronisation.
- Une défaillance ou un retard de synchronisation est visible et n'est pas présenté comme une information en temps réel.
- La révocation d'un connecteur coupe les nouveaux accès et flux ; le traitement des données déjà reçues suit la politique de conservation et les obligations applicables.
- La fin d'un contrat, un incident sécurité ou une demande de retrait est traçable et déclenche les procédures prévues.

## 32.10 Expérience parentale multi-prestataires

- Un parent disposant d'un seul compte peut réunir plusieurs enfants provenant de plusieurs établissements, même si ceux-ci utilisent des logiciels scolaires différents.
- L'accueil parent affiche clairement l'établissement et la source logicielle de chaque dossier.
- Les vues et notifications rassemblent les informations autorisées sans mélanger les identités, les classes ou les établissements.
- Les données externes peuvent être filtrées par enfant, établissement, période et catégorie.
- Les informations absentes, non transmises, non autorisées ou indisponibles sont distinguées ; l'interface n'invente jamais une valeur.
- Le statut de synchronisation est visible à l'endroit où une donnée périmée pourrait induire le parent en erreur.
- Un parent peut signaler une erreur et suivre son traitement ; la correction métier est faite par le système source ou l'établissement habilité.
- Le lien profond depuis une application partenaire n'ouvre aucune donnée avant authentification et contrôle d'accès NAXA Edu.
- Les fonctions ACCESS/PREMIUM existantes ne sont pas altérées par l'ajout d'une source externe ; aucun supplément API côté parent n'est créé sans décision tarifaire explicite.

---

# 33. RISQUES MAJEURS ET MESURES DE MAÎTRISE

| Risque | Mesure |
|---|---|
| Périmètre très large | Jalons, contrats API, tests et dépendances |
| Confusion entre matricule officiel et identifiant interne | Trois identifiants distincts et intégration CarteScolaire |
| Paiement non confirmé | Rapprochement multi-source et file humaine |
| SMS non autorisés sur Android | Alternatives autorisées, aucune dépendance exclusive |
| Fausse note extraite | Validation explicite du professeur et historisation |
| Copie mal identifiée | QR, liste de session, vérification et file d'exception |
| Bulletin incohérent | Règles de calcul versionnées et recette indépendante |
| Cours annoncé mais non dispensé | Statut réel, confirmation d'absence et remplaçant |
| Notification retardée sans réseau | File locale et mention explicite du retard |
| Faux positif IA vidéo | Revue humaine, score de confiance et apprentissage contrôlé |
| Surveillance disproportionnée | Cartographie, zones restreintes, analyse de nécessité et avis juridique |
| Fuite de données de mineurs | RLS, chiffrement, journalisation, minimisation et tests d'intrusion |
| Contenu numérique sans licence | Registre de droits, liens seulement si besoin, retrait rapide |
| Partenaire frauduleux | Vérification et modération |
| Rattachement erroné d'un parent à un élève d'un système tiers | Vérification du responsable légal, preuve d'association, double contrôle des cas ambigus et journal d'audit |
| API tierce compromise ou données falsifiées | Identifiants techniques dédiés, scopes minimaux, signature des événements, limites d'usage, validation de schéma, surveillance et révocation rapide |
| Données tierces obsolètes, incomplètes ou contradictoires | Affichage de la provenance et de la fraîcheur, synchronisation traçable, quarantaine et signalement des conflits sans écrasement silencieux |
| Modèles de données trop hétérogènes entre prestataires | Modèle canonique, adaptateurs versionnés, dictionnaire de mapping et tests de non-régression |
| Dépendance excessive à un fournisseur | Connecteurs découplés, contrats d'API ouverts et versionnés, export des données selon droits et stratégie de réversibilité |
| Confusion sur la responsabilité d'une information | Source de vérité définie par catégorie, affichage provenance et procédure de correction vers l'émetteur |
| Fragmentation de l'expérience parentale | Accueil familial commun, design de données unifié, statut de synchronisation et tests multi-écoles |
| Adoption faible | Simplicité, formation, mode assisté et supports |
| Coût des médias et de l'IA | Quotas, compression, stockage séparé et suivi de coût |
| Écarts tarifaires | Arbitrage obligatoire avant facturation automatique |

---

# 34. ARBITRAGES À NE PAS INVENTER

Les décisions suivantes restent ouvertes. Elles doivent être traitées dans un registre d'arbitrage séparé, sans bloquer les fonctions indépendantes.

| ID | Arbitrage | Donnée ou décision attendue |
|---|---|---|
| A-001 | Grille abonnement école | 🔒 RÉSOLU V3.0.3 : 30 FCFA sur les 1 000 premiers élèves, 20 FCFA du 1 001e au 5 000e, 10 FCFA dès le 5 001e ; progressif marginal, minimum 15 000 FCFA/mois conservé |
| A-002 | Seuils d'effectifs | Date de comptage, élèves actifs, inscriptions tardives et changements de tranche |
| A-003 | Abonnement parent | 🔒 RÉSOLU V3.0.2 : ACCESS gratuit et PREMIUM familial progressif selon le nombre d'enfants, chapitre 23.3 |
| A-004 | Multi-écoles parent | 🔒 RÉSOLU V3.0.2 : un seul compte et abonnement familial ; un enfant compté une fois quel que soit le nombre d'écoles partenaires |
| A-005 | Partage 80/20 | Maintien ou adaptation après introduction du tarif établissement |
| A-006 | Ventilation inter-écoles | Répartition du fonds lorsque plusieurs enfants relèvent d'écoles différentes |
| A-007 | Essai parent | Confirmation de la période d'essai de deux semaines |
| A-008 | Affiliation | Taux, plafonds, éligibilité, attribution et calendrier |
| A-009 | Opportunités | Prix des annonces à la semaine et options mises en avant |
| A-010 | Public prioritaire | Ordre de couverture maternelle, primaire, secondaire et centres professionnels |
| A-011 | Sous-systèmes | Ordre de couverture et modèles officiels de bulletins |
| A-012 | CarteScolaire | Modalités techniques d'intégration autorisée, API ou partenariat |
| A-013 | Paiements internes | Corpus SMS, accès marchands, relevés et alternatives opérateurs |
| A-014 | Paie / CNPS | Paramètres datés validés par expert-comptable |
| A-015 | APEE | Convention écrite, statut et compte bénéficiaire du fonds |
| A-016 | Frais opérateurs | Barèmes réels, prise en charge et reversements |
| A-017 | Garde des enfants | Droits des tuteurs, séparation et décisions judiciaires |
| A-018 | QR / NFC / Bluetooth | Matériel à tester et sélection éventuelle |
| A-019 | Caméras | Zones autorisées, conformité, durée de conservation et finalités |
| A-020 | IA vidéo | Cas de détection, seuils, tests de faux positifs, traitement local/cloud et réponse humaine |
| A-021 | Appels | Coût du relais et prestataire |
| A-022 | Bibliothèque | Partenaires, licences, volume de 100 000 ressources et budget |
| A-023 | Arabe / chinois | Interface complète, calendrier et relecteurs natifs |
| A-024 | Transfert scolaire | Conditions, solde dû, consentements et règles de portabilité |
| A-025 | Identifiant global | Base juridique et consentement pour un identifiant scolaire transversal |
| A-026 | Écoles publiques | Frais, contributions, validations et rapports réglementaires |
| A-027 | Hébergement | Région, sauvegardes, sous-traitants et transferts |
| A-028 | SMS SIM école | Modalité conforme à Android/Google Play et réglementation télécom |
| A-029 | Stockage vidéo | Quotas, résolution, durée et coût |
| A-030 | Capsules enseignants | Durée, fréquence, publication et conservation des vidéos de préparation |
| A-036 | NAXA Edu CONNECT — technique et gouvernance | Quotas, SLA, formats d'échange, fréquence de synchronisation, catalogue final des champs, certification, versionnage, responsabilités contractuelles, assistance, réversibilité, politique de conservation et partenaires initiaux |
| A-037 | Modèle économique multi-prestataires | Qui finance le connecteur (prestataire, établissement, groupe ou autre modèle), tarification et facturation des volumes/API, statut des élèves issus d'établissements tiers dans la licence 30/20/10, inclusion des enfants tiers dans le calcul PREMIUM familial, éventuelles commissions et absence de double facturation |

---

# 35. REGISTRE DES DÉCISIONS VERROUILLÉES

Cette section rassemble les décisions explicitement validées ou formulées directement par le porteur du projet. Elles ne doivent pas être ramenées au statut de simple suggestion lors de la réalisation.

1. Le produit s'appelle NAXA Edu et appartient à la famille NAXA.
2. NAXA Edu est un ERP scolaire à 360°.
3. Il couvre établissements uniques et groupes scolaires.
4. Il couvre public et privé, de la maternelle à la formation professionnelle.
5. Il existe une application établissement Android, une application parent, un espace web direction/promoteur et des espaces partenaires.
6. Les comptes du personnel sont créés/administrés par des acteurs autorisés ; les parents n'ont pas d'accès complet libre sans lien vérifié avec l'enfant.
7. L'école fonctionne hors connexion pour ses principales opérations, avec synchronisation sans doublon.
8. Le matricule national existant doit être réutilisé lorsqu'il s'applique ; aucun second matricule national ne doit être créé.
9. Le parent suit le parcours SMART ENROLL, charge la preuve de paiement et reçoit un justificatif après validation.
10. Les canaux de paiement sont ceux autorisés par l'établissement et, pour les frais réglementaires, par l'autorité compétente.
11. La preuve téléchargée ne vaut pas automatiquement confirmation d'encaissement.
12. Chaque professeur possède un compte personnel.
13. Le chef d'établissement affecte les professeurs aux classes et matières.
14. Le professeur scanne les copies ; le système extrait les notes.
15. Chaque note extraite reste soumise au OK du professeur.
16. Le bulletin se met à jour automatiquement après validation d'une note.
17. Lorsque les notes d'une évaluation sont traitées, le professeur peut cliquer sur DIFFUSER.
18. Les parents concernés reçoivent une notification de publication.
19. L'enseignant prépare ses cours dans l'application et filme une capsule de préparation destinée à informer les parents sur le programme de la journée.
20. Le parent peut consulter le programme quotidien et le cours réellement prévu/en cours.
21. L'enseignant peut signaler son absence dans l'application ; le parent est informé du cours réellement organisé et du statut de l'enseignant après confirmation par l'école.
22. Le parent reçoit une alerte à l'arrivée et au départ de son enfant à la suite du scan de son badge QR.
23. NAXA Edu intègre les fonctions pertinentes de NAXA SECURITY pour les établissements disposant de caméras compatibles.
24. Une IA détecte des événements potentiellement dangereux et déclenche une alerte à vérifier par un humain.
25. Les exclusions NAXA SECURITY sont maintenues : reconnaissance faciale, IMSI, enregistrement vocal discret, verrouillage automatique des portes et appel automatique à la police.
26. L'IA ne décide jamais seule d'une note, sanction, exclusion, admission ou paiement.
27. Chaque établissement dispose d'un espace COMMUNITY pour les parents.
28. Les communautés des différents établissements restent séparées.
29. NAXA Edu KNOWLEDGE inclut livres numériques, encyclopédie, vidéos référencées et annales ; l'accès aux ressources autorisées est gratuit pour les parents.
30. NAXA Edu OPPORTUNITIES permet des annonces de stages, formations, répétitions, tutorat et opportunités éducatives payées à la semaine.
31. Les modules utiles de NAXA, NAXA HOTEL, COTIZ, NAXA SERVICES, JOBLY, LOYABLE, GrillaD, ZIPPLE et NAXA SECURITY sont réutilisés par composants et API.
32. Les notifications applicatives sont prévues comme canal gratuit du modèle produit ; coûts d'infrastructure suivis.
33. Le projet conserve l'orientation de lancement direct sans pilote public, avec recette interne complète avant mise en service.
34. Le tarif parent mensuel de référence de la V2.0 est 600 FCFA pendant neuf mois, avec prix annuel annoncé à 4 200 FCFA ; l'arithmétique et la nature familiale ou par enfant sont conservées explicitement.
35. La répartition historique 80 % NAXA Edu / 20 % fonds scolaire sur le net reçu est maintenue comme règle V2.0 à arbitrer après introduction du tarif établissement.
36. Le tarif établissement selon effectif a été communiqué, avec chevauchement et plages manquantes à résoudre avant facturation.
37. Aucun PIN ni OTP n'est lu ou stocké.
38. La vie privée, la sécurité et les données des mineurs ont priorité sur la commodité.
39. NAXA Edu doit permettre aux éditeurs et prestataires de logiciels scolaires tiers de connecter leurs solutions via des API partenaires sécurisées, afin que les données scolaires autorisées de leurs établissements clients puissent être consultées par les parents concernés dans NAXA Edu FAMILY, après vérification du lien parent-enfant et des permissions.
40. NAXA Edu FAMILY est conçu comme le portail parental multi-prestataires de la famille NAXA : les parents utilisent un compte unique pour consulter les informations autorisées de leurs enfants provenant de NAXA Edu et de systèmes tiers connectés, sans obligation pour les établissements de remplacer immédiatement leur logiciel source.

---

# 36. SOURCES ET RÉFÉRENCES DE CADRAGE

## 36.1 Documents internes du dépôt

- V2.0 : [Cahier des charges NAXA Edu du 5 novembre 2026](Cahier_des_charges_08_Campus237.pdf).
- Continuité famille NAXA / NAXA Edu / NAXA Security du 10 novembre 2026 : [fichier de continuité](../Continuite_projet_au_10_novembre_2026.md).
- Prompts NAXA Edu : [Prompts série 12](../Prompt/Prompts_12_Campus237.pdf).
- Répertoire applicatif : [apps/campus237](../../apps/campus237/README.md).

## 36.2 Références externes à contrôler avant mise en service

- Présidence de la République du Cameroun — loi n° 2024/017 du 23 décembre 2024 relative à la protection des données personnelles : https://prc.cm/fr/actualites/actes/lois/7588-loi-n-2024-017-du-23-decembre-2024-autorisant-le-president-de-la-republique-a-ratifier-le-traite-de-beijing-sur-les-interpretations-et-executions-audiovisuelles-adopte-le-24-juin-2012-a-beijing-chine-9
- GICAM — pilier juridique, références de conformité données personnelles et cybersécurité : https://gcicameroon.cm/index.php/component/content/article/pilier-juridique?catid=2
- CarteScolaire / MINESEC — portail officiel : https://cartescolaire.cm/minesec
- CarteScolaire — FAQ, identifiant national et vérification des reçus : https://www.cartescolaire.cm/faq
- MINESEC — informations 2026/2027 relatives au matricule et aux paiements : https://ecolesaucameroun.com/en/article.php?id=231-minesec-press-release-related-to-the-payment-of-tuition-and-examination-fecs-for-the-2026-2027-school-year
- Google Play — politique sur les permissions SMS et Call Log : https://support.google.com/googleplay/android-developer/answer/10208820
- Google Play — permissions donnant accès à des informations sensibles : https://support.google.com/googleplay/android-developer/answer/16558241
- Supabase — Row Level Security, état de la documentation consultée le 22 novembre 2026 : https://supabase.com/docs/guides/database/postgres/row-level-security
- Supabase — Storage Access Control : https://supabase.com/docs/guides/storage/security/access-control
- CNIL — dispositifs vidéo dans les établissements scolaires, référence comparative de protection de la vie privée, non substitutive au droit camerounais : https://www.cnil.fr/fr/les-dispositifs-video-dans-les-etablissements-scolaires

## 36.3 Avertissement de conformité

Les références ci-dessus structurent le travail, mais ne remplacent pas un avis juridique camerounais. Avant activation des traitements de données d'enfants, caméras, IA vidéo, transferts internationaux, paiements réglementaires et contenus sous droits, une revue par un professionnel compétent doit confirmer les textes applicables, formalités, contrats, consentements et obligations de l'établissement comme de l'éditeur.

---

# 37. CONDITION FINALE DE VALIDATION V3.0

La V3.0 est la référence de spécification. Elle sera considérée prête pour le développement détaillé lorsque :
- les arbitrages bloquants du chapitre 34 auront reçu une réponse ;
- les règles d'identité et d'intégration CarteScolaire seront définies ;
- l'architecture aura été validée au regard du dépôt NAXA et du socle de la famille ;
- les traitements de données et de vidéosurveillance auront reçu leur revue de conformité ;
- la tarification ne contiendra plus de chevauchements ;
- chaque module aura une matrice de droits, des parcours, des règles et des critères de recette ;
- la recette complète aura été préparée et les responsabilités de mise en service attribuées.

**Fin du cahier des charges maître NAXA Edu V3.0.1.**


---

# 38. ADDENDUM V3.0.1 — APE, RÉUNIONS, VISIOCONFÉRENCES ET CONVOCATIONS

Cet addendum complète les chapitres 2, 10, 14, 15, 19, 25, 27, 29, 31, 32, 34 et 35. En cas de contradiction, les exigences spécifiques du présent addendum prévalent pour les fonctionnalités qu'il introduit.

## 38.1 Compte institutionnel APE / APEE

🔒 Chaque établissement peut disposer d'un compte institutionnel propre à son association de parents d'élèves, désignée APE ou APEE selon le nom officiel retenu par l'établissement.

Ce compte n'est pas un compte parent ordinaire et n'est pas automatiquement attribué à tous les parents. Il est associé à une association identifiée, à un établissement, à un mandat et à des membres autorisés.

Le compte APE/APE doit permettre :
- de disposer d'une page institutionnelle propre à l'association dans l'application ;
- d'identifier les membres du bureau et leurs fonctions ;
- de gérer les mandats, dates de début et de fin, renouvellements et remplacements ;
- de publier les communications officielles de l'association ;
- de convoquer les parents à des réunions ;
- d'organiser des réunions physiques, des visioconférences et des réunions hybrides ;
- de partager les ordres du jour et documents préparatoires ;
- de gérer les confirmations de présence ;
- de faire l'appel et d'établir la liste des participants ;
- de rédiger et publier les procès-verbaux selon les droits ;
- d'enregistrer les résolutions et les actions à réaliser ;
- de suivre les échéances et responsables ;
- de consulter les rapports associatifs autorisés ;
- de gérer, si l'école l'autorise et si les règles applicables le permettent, les appels de cotisations, reçus et états du fonds APE.

## 38.2 Rôles APE

| Rôle | Permissions |
|---|---|
| Président(e) APE | Gestion du compte institutionnel, convocations, réunions et validations selon mandat |
| Secrétaire APE | Ordres du jour, invitations, présences, procès-verbaux et résolutions |
| Trésorier(ère) APE | États financiers associatifs, cotisations et reçus selon mandat |
| Membre du bureau | Accès limité aux fonctions explicitement déléguées |
| Parent membre | Consultation des informations diffusées à l'ensemble ou à son groupe |
| Direction de l'école | Coordination institutionnelle et consultation des éléments relevant de sa responsabilité, sans prise de contrôle arbitraire de l'association |
| Administration plateforme | Support technique et sécurité ; aucune gestion de fond ou décision associative à la place de l'APE |

Le chef d'établissement vérifie le rattachement de l'association et les personnes habilitées au moyen des pièces ou décisions appropriées. Le remplacement d'un membre du bureau entraîne la mise à jour des rôles et la révocation des accès qui ne sont plus justifiés.

Le compte APE ne donne pas automatiquement accès aux notes, à la santé, aux paiements individuels, aux dossiers disciplinaires ou aux messages privés d'un élève.

## 38.3 Gestion de bout en bout des réunions

NAXA Edu doit permettre à l'APE comme à l'école d'organiser une réunion sans sortir du parcours de gestion.

Types de réunion :
- assemblée générale de l'APE ;
- réunion ordinaire ou extraordinaire de parents ;
- réunion de parents d'une classe ;
- réunion d'information de l'établissement ;
- réunion parents-professeurs ;
- réunion de conseil ou commission lorsque les personnes ont qualité pour y participer ;
- réunion d'organisation d'un événement scolaire ;
- réunion de suivi d'une situation individuelle, avec accès restreint.

Chaque réunion possède :
- un organisateur et un responsable ;
- un établissement et éventuellement une classe ;
- un type et un niveau de confidentialité ;
- un objet et un ordre du jour ;
- une date, une heure de début et de fin ;
- un mode : présentiel, visioconférence ou hybride ;
- une salle physique ou un lien sécurisé ;
- une liste de personnes invitées ou groupes ciblés ;
- des documents préparatoires ;
- un délai de réponse ;
- des rappels ;
- un statut : brouillon, programmée, invitations envoyées, confirmée, en cours, terminée, annulée ou reportée.

Le système envoie les notifications aux bons destinataires et suit les accusés de réception lorsque le canal le permet. L'organisateur peut relancer les personnes qui n'ont pas répondu.

## 38.4 Visioconférence intégrée

🔒 Les réunions et convocations peuvent se dérouler par visioconférence.

🔵 La visioconférence doit être accessible depuis NAXA Edu FAMILY et les espaces autorisés de NAXA Edu SCHOOL/DIRECTION, par un lien sécurisé ou une intégration de service compatible.

Fonctions attendues :
- création d'une salle pour une réunion donnée ;
- lien d'accès unique ou contrôlé ;
- salle d'attente ;
- authentification ou vérification des invités ;
- contrôle de l'organisateur ;
- admission et exclusion d'un participant par l'hôte ;
- désactivation du micro ou de la caméra par l'utilisateur ;
- partage d'écran et présentation des documents lorsque nécessaire ;
- modération et prise de parole ;
- indication de connexion faible ;
- reconnexion après coupure ;
- feuille de présence issue des connexions et validée par l'organisateur ;
- fermeture de la salle et archivage des éléments autorisés.

Aucun participant ne doit rejoindre une réunion confidentielle simplement parce qu'il a reçu un lien transféré. Les droits d'accès sont contrôlés côté serveur. Les liens expirent après la réunion ou selon la politique retenue.

L'enregistrement audio/vidéo est désactivé par défaut. Il ne peut être activé qu'après information préalable des participants, base juridique et autorisations requises, avec indication claire de l'enregistrement et des règles de conservation. Un procès-verbal écrit peut être produit sans enregistrer la réunion. Les transcriptions automatiques ou résumés IA ne sont pas activés par défaut ; ils nécessitent la même analyse de conformité et un contrôle humain.

Pour les réunions concernant un enfant ou une situation familiale, le système n'invite que les responsables concernés et les personnels habilités. Aucun contenu confidentiel n'est partagé dans la communauté générale.

## 38.5 Procès-verbaux, résolutions et suivi

À la fin de la réunion, le secrétaire ou l'organisateur peut :
- établir le procès-verbal ;
- joindre les documents approuvés ;
- enregistrer les décisions prises ;
- identifier les responsables ;
- attribuer des échéances ;
- demander validation ou signature selon les règles de l'association/école ;
- diffuser le compte rendu aux seuls participants ou groupes autorisés ;
- suivre l'état des actions jusqu'à clôture.

Les versions successives d'un procès-verbal sont conservées. Une modification après validation crée une nouvelle version avec motif et auteur ; elle ne remplace pas silencieusement la version déjà approuvée.

Pour l'APE, le système conserve les règles de quorum, de vote, de procuration et de majorité uniquement lorsqu'elles sont définies dans les statuts ou règlements applicables. NAXA Edu ne doit pas inventer la validité juridique d'un vote électronique.

## 38.6 Cotisations et fonds associatif

L'APE peut publier un appel de cotisation ou de contribution, si ses statuts et l'accord de l'école l'autorisent. Les flux associatifs doivent être séparés des frais réglementaires de scolarité et de la comptabilité de l'établissement.

Chaque contribution possède un appel, un bénéficiaire associatif, un motif, un montant, un paiement, un justificatif et une trace de rapprochement. Le trésorier et les personnes autorisées consultent les états globaux. Les contributions individuelles ne sont pas exposées dans la communauté générale.

Les flux APE ne sont pas automatiquement fusionnés avec le partage 80/20 des abonnements parentaux : ils relèvent de conventions et de comptes distincts.

---

# 39. CONVOCATIONS SCOLAIRES ET RENDEZ-VOUS EN VISIOCONFÉRENCE

## 39.1 Convocation par l'établissement

🔒 L'école doit pouvoir convoquer un parent ou tuteur via NAXA Edu. Une convocation peut être organisée en présentiel, par visioconférence ou en format hybride.

La convocation peut concerner :
- entretien pédagogique ;
- suivi d'absences ou de retards ;
- rencontre avec le professeur principal ;
- échange avec un enseignant ;
- réunion avec la direction ;
- situation de discipline ou conseil, selon les droits et règles applicables ;
- accompagnement ou orientation ;
- demande de pièces ou régularisation administrative ;
- urgence ou situation de protection de l'élève.

## 39.2 Contenu de la convocation

Chaque convocation contient :
- référence unique ;
- établissement ;
- parent/tuteur destinataire ;
- enfant concerné lorsque nécessaire ;
- service ou personne convoquante ;
- objet et motif communiqué ;
- niveau de confidentialité ;
- date et plage horaire ;
- mode présentiel, visioconférence ou hybride ;
- adresse ou lien d'accès ;
- liste des participants habilités ;
- documents à apporter ou préparer ;
- délai de réponse ;
- possibilité de confirmer, demander un autre créneau ou signaler une impossibilité.

Le motif doit être rédigé avec mesure et ne doit pas exposer dans une notification verrouillée des détails sensibles de discipline, santé ou situation familiale.

## 39.3 Cycle de vie

1. L'acteur habilité crée et signe/valide la convocation selon la délégation.
2. Le parent reçoit la notification dans NAXA Edu FAMILY.
3. Le parent accuse réception, confirme, demande un autre créneau ou sollicite un autre mode autorisé.
4. L'école confirme le rendez-vous et génère l'accès sécurisé s'il s'agit d'une visioconférence.
5. Les rappels sont envoyés selon une fréquence paramétrée.
6. À la réunion, la présence est enregistrée.
7. Le compte rendu, les décisions, engagements et dates de suivi sont rattachés à la convocation.
8. La convocation est clôturée ou maintenue ouverte avec action de suivi.

L'école voit les convocations en attente, confirmées, reportées, non honorées et clôturées. Le parent voit son propre historique et les actions qui le concernent.

## 39.4 Confidentialité et droits

Une convocation individuelle ne doit jamais être visible par les autres parents. Une convocation disciplinaire n'est accessible qu'aux personnes qui ont qualité pour la traiter. L'APE n'accède pas à une convocation individuelle sans mandat et base juridique spécifique.

Une convocation concernant un mineur est adressée au(x) tuteur(s) qui disposent des droits appropriés. Les différends de garde suivent les règles documentées par l'école et les décisions légales applicables.

---

# 40. LIVRET SCOLAIRE UNIQUE — PASSEPORT SCOLAIRE PERMANENT ET TRANSFÉRABLE

## 40.1 Principe obligatoire

🔒 NAXA Edu doit gérer un livret scolaire unique qui accompagne l'élève tout au long de son cursus et qui peut être transféré d'une école partenaire à une autre via l'application.

Le livret est rattaché à un identifiant élève transversal NAXA Edu distinct :
- du matricule national officiel ;
- du matricule local de chaque établissement ;
- du compte parent ;
- du compte de l'école.

Il accompagne l'élève de la maternelle, du primaire, du secondaire et, lorsque le cadre le permet, de la formation professionnelle.

Le livret conserve l'historique de chaque établissement et chaque année. Une école d'accueil ne peut pas réécrire les données émises par une école d'origine.

## 40.2 Sens de « non modifiable »

Le livret est **non modifiable en place** par un établissement, un parent ou un utilisateur. Les informations déjà émises sont conservées avec leur provenance, leur auteur institutionnel, leur date et leur preuve d'intégrité.

Une erreur ne peut pas être corrigée par écrasement silencieux. Elle fait l'objet d'une procédure de rectification :
- demande motivée ;
- vérification de l'émetteur ou de l'autorité compétente ;
- pièce justificative si nécessaire ;
- ajout d'un acte rectificatif signé ;
- lien entre la valeur initiale et la correction ;
- horodatage, auteur et motif ;
- journal d'audit.

Ce mécanisme d'historique append-only ne supprime pas les droits légaux de rectification, d'opposition, de limitation ou d'effacement applicables aux données personnelles. Lorsqu'une obligation légale impose la rectification, restriction ou suppression, la plateforme applique la mesure requise tout en préservant uniquement les traces dont la conservation est légalement justifiée.

Le terme « immuable » décrit l'intégrité de l'historique et l'impossibilité d'une réécriture unilatérale, pas une conservation illimitée contraire à la loi.

## 40.3 Contenu du livret

Contenu principal proposé :
- identifiant transversal NAXA Edu ;
- identité et identifiants officiels applicables ;
- chronologie des inscriptions et établissements ;
- sections, cycles, classes et filières ;
- programmes/référentiels suivis ;
- résultats, notes, moyennes et bulletins officiels émis ;
- compétences et évaluations par compétences ;
- examens, attestations et certifications ;
- décisions de passage, redoublement ou orientation ;
- assiduité sous forme et niveau de détail autorisés ;
- activités scolaires ou réalisations validées lorsque pertinentes ;
- documents officiels numérisés et références de vérification ;
- provenance, émetteur, signatures, dates et versions.

Les données de santé ne font pas partie du livret portable standard. Les dossiers financiers des familles, coordonnées privées, messages, données de communauté et images de vidéosurveillance en sont exclus.

Les dossiers disciplinaires détaillés ne sont pas transférés par défaut. Toute information disciplinaire transmissible doit faire l'objet d'une règle distincte, nécessaire, proportionnée, légalement validée et explicitement portée à la connaissance du responsable concerné.

## 40.4 Émission et signature institutionnelle

Chaque établissement émet uniquement les événements et documents relevant de sa compétence. Le livret conserve :
- établissement émetteur ;
- responsable habilité ;
- date d'émission ;
- période scolaire ;
- référence de document ;
- version ;
- signature ou sceau électronique adapté ;
- empreinte d'intégrité ;
- statut de validité ;
- éventuel acte rectificatif.

Un QR ou code de vérification permet de contrôler l'authenticité et l'intégrité du document, sans exposer les notes ou les données personnelles à une personne non autorisée.

La signature électronique et la force probante des documents doivent être validées juridiquement ; une signature dessinée à l'écran n'est pas présentée automatiquement comme une signature électronique qualifiée ou un diplôme officiel.

## 40.5 Transfert d'école à école

Parcours :
1. Le parent ou représentant habilité demande le transfert depuis NAXA Edu FAMILY.
2. Le système vérifie le lien avec l'élève et les droits du demandeur.
3. L'école d'accueil est sélectionnée.
4. L'établissement d'origine est notifié uniquement lorsque la demande de transfert est effectivement initiée, pas lors d'une simple recherche d'école.
5. Les conditions officielles de transfert et l'identifiant national applicable sont contrôlés.
6. L'établissement d'origine prépare le dossier portable.
7. Les pièces et événements transférables sont vérifiés, signés et scellés.
8. Le parent autorise le transfert selon la base légale applicable.
9. Le dossier est transmis par canal sécurisé à l'école d'accueil.
10. L'école d'accueil vérifie la provenance, l'intégrité, les signatures et le contenu.
11. L'école d'accueil accepte ou retourne le dossier avec motif.
12. Le transfert est confirmé ; la nouvelle inscription est créée sans effacer l'historique antérieur.
13. Un reçu de transfert et un journal des accès sont conservés.

Les dossiers d'origine restent attribués à leur émetteur. L'école d'accueil peut ajouter ses propres événements et documents, mais ne peut pas modifier les documents émis par l'école précédente.

## 40.6 Droits d'accès au livret

Le parent/tuteur habilité consulte le livret de l'enfant selon ses droits. L'élève peut disposer d'une vue adaptée à son âge. L'école d'origine voit ses propres données émises et les demandes de transfert la concernant. L'école d'accueil consulte les éléments transférés après autorisation et validation. Le promoteur ne reçoit que les droits explicitement définis. Les auditeurs ont un accès temporaire et limité.

Une école ne peut pas rechercher ou consulter librement les livrets d'élèves qui ne lui sont pas rattachés.

## 40.7 Distinction avec les identifiants officiels et dossiers officiels

Le livret unique NAXA Edu est un dossier numérique de continuité scolaire. Il ne remplace pas les registres et documents officiels imposés par l'État, le matricule national CarteScolaire ni les procédures de transfert réglementaires. Les documents officiels restent émis ou reconnus par les autorités compétentes.

---

# 41. NAXA Edu SCHOOL FINDER — OFFRES DE RENTRÉE, RECHERCHE ET VISITES

## 41.1 Objectif

🔒 Les écoles partenaires doivent pouvoir publier dans NAXA Edu leurs offres et informations d'admission, particulièrement à l'approche de la rentrée scolaire.

Un parent qui recherche une nouvelle école pour son enfant peut interroger le volet SCHOOL FINDER, exprimer ses critères, comparer les établissements qui correspondent et prendre un rendez-vous en présentiel pour visiter l'école et obtenir des informations complémentaires.

Ce parcours de recherche reste privé. L'école actuellement fréquentée par l'enfant n'est pas avertie de la recherche ou de la comparaison.

## 41.2 Profil public d'un établissement partenaire

Chaque établissement partenaire dispose d'une fiche vérifiée comprenant, selon les données fournies :
- nom officiel et nom d'usage ;
- statut public/privé/confessionnel ;
- autorisations ou agréments, avec éléments de vérification lorsque requis ;
- adresse, quartier, ville et zone desservie ;
- sections et langues ;
- cycles, niveaux, séries et filières ;
- classes ouvertes pour la prochaine rentrée ;
- capacités et places déclarées ;
- frais détaillés et conditions d'admission ;
- dates de préinscription et d'inscription ;
- bourses, réductions ou conditions spécifiques, si elles existent ;
- cantine, transport, internat et autres services ;
- équipements et activités ;
- dispositifs d'accompagnement et accessibilité ;
- photos et médias autorisés ;
- journées portes ouvertes ;
- coordonnées institutionnelles ;
- date de dernière mise à jour et période de validité des informations.

Les caractéristiques et chiffres publiés doivent être déclarés par l'école, contrôlés selon leur importance et datés. Une information non vérifiée est identifiée comme déclarative et ne doit pas être présentée comme certifiée.

## 41.3 Campagnes et offres de rentrée

Chaque école peut créer une campagne liée à une année scolaire :
- rentrée et admissions ;
- préinscription ;
- nouvelles classes ou nouvelles filières ;
- places disponibles ;
- journées portes ouvertes ;
- bourses ou aides annoncées ;
- frais et échéanciers ;
- activités, services et options ;
- dates limites et conditions d'admission.

Chaque offre a une période de validité, un niveau concerné, des critères, un nombre de places déclaré le cas échéant, un contact responsable et un statut de modération.

Le système désactive ou archive automatiquement une offre expirée. L'établissement est responsable de l'exactitude et de la mise à jour de ses informations.

Les offres des établissements scolaires dans SCHOOL FINDER sont distinctes des annonces commerciales OPPORTUNITIES (stages, formations, tutorat, etc.). Aucun tarif de publication des offres scolaires n'est fixé dans cet addendum : la gratuité, l'inclusion ou une éventuelle facturation doit faire l'objet d'un arbitrage commercial séparé.

## 41.4 Recherche guidée et conversationnelle par critères

Le parent peut lancer une recherche classique par filtres ou interroger le volet comme un assistant conversationnel.

Exemples de critères :
- localisation, quartier, ville et temps de trajet souhaité ;
- cycle, niveau et classe recherchés ;
- section francophone, anglophone, bilingue ou autre ;
- établissement public ou privé ;
- budget et détail des frais ;
- langue d'enseignement ;
- disponibilité de places ;
- transport, cantine ou internat ;
- horaires ;
- activités ou options ;
- besoins d'accessibilité et d'accompagnement ;
- calendrier d'admission ;
- distance maximale ;
- visite possible à des dates précises.

L'assistant reformule les critères, demande une précision lorsque nécessaire et lance une recherche exclusivement à partir des fiches et offres publiées par les établissements. Il ne fabrique pas de caractéristiques, tarifs, places, résultats ou accréditations.

Chaque résultat explique les critères correspondants, les critères non renseignés et les éventuels écarts. Les filtres et raisons de classement sont visibles et modifiables par le parent.

## 41.5 Comparaison transparente

Le parent peut comparer plusieurs établissements sur des informations homogènes :
- frais connus ;
- niveau disponible ;
- section ;
- services ;
- distance ou zone ;
- conditions d'admission ;
- disponibilité déclarée ;
- dates de rentrée et de visite ;
- éléments vérifiés ou simplement déclarés.

Aucun établissement ne peut acheter un meilleur rang dans les résultats. Les annonces sponsorisées, si elles sont un jour autorisées, sont séparées et clairement étiquetées ; elles ne modifient pas le classement organique par critères.

L'absence d'une information est affichée « non renseignée », jamais remplacée par une estimation IA.

## 41.6 Rendez-vous en présentiel

🔒 Le parent peut réserver un rendez-vous physique avec un établissement de son choix pour découvrir l'école, rencontrer un responsable, visiter les locaux et obtenir des précisions.

L'école publie ses créneaux de visite :
- journées portes ouvertes ;
- créneaux individuels ;
- rendez-vous avec le responsable des admissions ;
- visite des infrastructures ;
- réunion d'information ;
- échange sur une classe, filière ou besoin précis.

Parcours :
1. le parent sélectionne l'école ;
2. consulte les créneaux disponibles ;
3. indique le cycle/niveau recherché et le motif ;
4. choisit un créneau ;
5. envoie la demande ;
6. l'école confirme, propose un autre créneau ou refuse avec motif approprié ;
7. parent et école reçoivent confirmation et rappel ;
8. le parent se présente, l'école enregistre la visite ;
9. le parent peut demander une préinscription ou un dossier d'admission après la visite.

Un rendez-vous de visite n'est pas une admission garantie. Il n'entraîne pas de transfert automatique du livret scolaire ni de communication à l'école actuelle.

## 41.7 Confidentialité des recherches

Les recherches et comparaisons du parent restent privées. Aucun établissement consulté n'est averti avant une demande de rendez-vous ou de candidature initiée par le parent. L'école actuelle n'est jamais informée automatiquement d'une recherche d'alternative.

Le parent choisit les informations qu'il transmet à l'école visitée. Les données du livret scolaire et les documents de l'enfant ne sont pas transmis pour une simple recherche. Leur transmission exige une démarche distincte avec contrôle des droits et autorisation applicable.

## 41.8 Modération et gouvernance de l'annuaire

L'administration NAXA Edu vérifie l'identité de l'établissement et les éléments requis pour le profil. Les mises à jour sensibles (agrément, tarif, adresse, places) sont historisées. Les établissements peuvent demander correction de leur fiche.

Les comparaisons ne doivent pas devenir des notes ou classements payants. Les avis parentaux, s'ils sont activés, nécessitent règles, modération, droit de réponse et protection contre la divulgation d'informations sur les enfants.

---

# 42. MODÈLE DE DONNÉES — AJOUTS V3.0.1

Les entités suivantes complètent le chapitre 29. Elles sont conceptuelles et nécessitent dictionnaire, relations, index, politiques d'accès et migrations après validation technique.

## 42.1 APE et réunions

ape_associations, ape_accounts, ape_members, ape_mandates, ape_roles, ape_meetings, meeting_agendas, meeting_invites, meeting_attendance, meeting_rooms, meeting_video_sessions, meeting_documents, meeting_minutes, meeting_minute_versions, meeting_resolutions, meeting_action_items, meeting_votes, meeting_proxies, meeting_recording_consents, meeting_access_logs.

## 42.2 Convocations et rendez-vous

parent_convocations, convocation_recipients, convocation_acks, convocation_reschedules, convocation_attendance, convocation_minutes, convocation_followups, appointment_slots, appointment_bookings, appointment_participants, appointment_reminders, appointment_outcomes.

## 42.3 Livret unique et transfert

student_portfolios, portfolio_identifiers, portfolio_events, portfolio_documents, portfolio_issuers, portfolio_signatures, portfolio_integrity_hashes, portfolio_versions, portfolio_correction_requests, portfolio_correction_events, portfolio_access_grants, portfolio_transfer_requests, portfolio_transfer_packages, portfolio_transfer_items, portfolio_transfer_signatures, portfolio_transfer_receipts, portfolio_access_logs, portfolio_retention_actions.

## 42.4 SCHOOL FINDER

school_public_profiles, school_verifications, school_admission_campaigns, school_offers, school_offer_levels, school_capacity_snapshots, school_fee_schedules, school_services, school_open_days, school_visit_slots, school_visit_bookings, school_visit_attendees, school_visit_outcomes, parent_school_searches, school_search_criteria, school_comparison_sets, school_listing_moderation, school_listing_change_logs.

---

# 43. CRITÈRES DE RECETTE ADDITIONNELS V3.0.1

## 43.1 APE et réunions

1. Une association APE possède un compte institutionnel rattaché à une école.
2. Un parent ordinaire ne peut pas agir avec les permissions du bureau APE.
3. Un mandat expiré entraîne la révocation ou suspension des droits correspondants.
4. Le président ou membre autorisé crée une réunion physique, vidéo ou hybride.
5. Les invitations ne sont envoyées qu'aux groupes sélectionnés.
6. Un parent peut confirmer, décliner ou demander un autre créneau.
7. Une personne non invitée ne peut pas entrer dans une visioconférence confidentielle avec un lien transféré.
8. La salle d'attente et le contrôle d'accès sont opérationnels.
9. La feuille de présence conserve la distinction entre connexion technique et présence confirmée.
10. L'enregistrement est désactivé par défaut.
11. Un compte rendu validé ne peut pas être modifié silencieusement.
12. Une résolution peut générer des actions, responsables et échéances.
13. Un parent ne voit aucune convocation individuelle d'une autre famille.
14. L'APE ne consulte pas les dossiers individuels d'élèves par défaut.

## 43.2 Convocations scolaires

15. Une convocation est adressée uniquement au tuteur habilité.
16. Elle peut être présentielle, vidéo ou hybride.
17. Le parent reçoit les informations d'accès et peut confirmer ou demander un report.
18. Le lien vidéo expiré ou utilisé hors droits est refusé.
19. Les rappels et accusés sont historisés.
20. Le compte rendu reste visible seulement aux personnes autorisées.
21. L'école suit les convocations en attente, tenues, reportées et clôturées.

## 43.3 Livret scolaire unique

22. L'élève conserve le même identifiant transversal NAXA Edu au fil de son cursus, si son attribution et son usage sont légalement validés.
23. Le matricule national et les références locales restent séparés.
24. Une école ne peut pas écraser ou supprimer l'événement scolaire émis par une autre école.
25. Toute rectification est un événement complémentaire traçable et lié à l'original.
26. L'intégrité du livret peut être vérifiée.
27. Un parent autorisé peut demander un transfert.
28. Une école d'accueil ne reçoit aucun document avant autorisation et déclenchement effectif du transfert.
29. L'école d'accueil vérifie la provenance et les signatures.
30. Le transfert conserve l'historique et n'efface pas les données de l'école d'origine.
31. Les informations médicales, vidéosurveillance et messages communautaires ne sont pas inclus dans le livret.
32. Une demande légale de rectification, limitation ou effacement est traitée malgré le principe d'historique non modifiable en place.
33. Un QR de vérification ne révèle pas les notes à un utilisateur non autorisé.

## 43.4 SCHOOL FINDER

34. Une école partenaire publie son profil et une campagne de rentrée.
35. Chaque offre possède une date de validité et un historique.
36. Une annonce expirée n'est plus présentée comme active.
37. Le parent recherche selon ses critères et peut poser une question conversationnelle.
38. L'IA ne crée aucun tarif, place, agrément ou service qui n'existe pas dans la fiche.
39. Les critères de comparaison sont visibles.
40. Un classement ne peut pas être acheté.
41. Le parent peut comparer plusieurs écoles.
42. Il peut réserver une visite présentielle.
43. L'école confirme, refuse ou propose un autre créneau.
44. La visite est enregistrée et peut être suivie d'une préinscription.
45. Une simple recherche ne notifie pas l'école actuelle.
46. Une simple recherche ne transmet pas le livret scolaire.
47. Une visite ne vaut pas admission.
48. Le transfert du livret exige une démarche distincte et autorisée.

---

# 44. REGISTRE DES DÉCISIONS AJOUTÉES — V3.0.1

Les exigences suivantes sont confirmées comme exigences produit par le porteur du projet :

39. L'APE/ APEE doit pouvoir disposer d'un compte institutionnel dans NAXA Edu.
40. L'APE doit pouvoir organiser des visioconférences et réunions de parents depuis l'application.
41. L'école doit pouvoir convoquer les parents et tenir les convocations en visioconférence.
42. NAXA Edu doit gérer les invitations, confirmations, accès, présences et suites de réunion de bout en bout.
43. L'élève doit disposer d'un livret scolaire unique qui suit son cursus.
44. Le livret ne doit pas être modifiable en place par une école ou un utilisateur.
45. Le livret doit pouvoir être transféré d'une école partenaire à une autre via NAXA Edu, avec traçabilité.
46. Les écoles partenaires peuvent publier des offres et informations d'admission, notamment à l'approche de la rentrée.
47. Le parent doit pouvoir interroger le volet de recherche pour trouver une école selon ses critères.
48. Le parent doit pouvoir comparer les écoles et prendre un rendez-vous en présentiel pour mieux les connaître.
49. Le bulletin est un dossier pédagogique vivant, recalculé après chaque note validée ; le bulletin officiel reste soumis à la clôture de la direction.
50. Les évaluations diffusées alimentent ACADEMIC RADAR ; le parent peut consulter avant le bulletin le rang provisoire de son enfant et voir son évolution en temps réel.
51. Les classements sont filtrables par groupe, école, section, cycle, niveau, série, classe, matière, période, année, évaluation et compétence.
52. Le parent ne voit que le rang et les indicateurs de son enfant, jamais les noms ou notes nominatives des autres élèves.
53. Licence école : tarif initial remplacé par la décision V3.0.3 : 30 FCFA/élève pour les 1 000 premiers, 20 FCFA du 1 001e au 5 000e, 10 FCFA dès le 5 001e ; progressif marginal, minimum 15 000 FCFA/mois conservé.
54. Licence école facturée sur 12 mois et incluant tous les modules logiciels et les comptes du personnel autorisés sans supplément par utilisateur ou module.
55. Les groupes scolaires cumulent les effectifs pour les tranches marginales ; le minimum s'applique une seule fois au groupe.
56. ACCESS parent est gratuit, avec sécurité, suivi des cours, notes diffusées, rang personnel, bulletins, convocations, reçus, communauté et livret.
57. PREMIUM est familial : 600 F/mois pour 1 enfant, 900 F pour 2, 1 150 F pour 3, 1 350 F pour 4, 1 550 F pour 5, puis +200 F par enfant supplémentaire ; annuel égal à sept mensualités.
58. Un compte familial suit plusieurs enfants et plusieurs écoles sans double facturation d'un même enfant.
59. LEARNING CONTINUITY suit les cours prévus, réellement dispensés et les rattrapages.
60. SKILL PASSPORT accompagne les compétences et preuves vérifiées tout au long du cursus.
61. LEARNING RECOVERY propose des remédiations supervisées par les enseignants.
62. FAMILY COMMAND CENTER consolide calendriers et événements des enfants multi-écoles.
63. SAFE REUNIFICATION trace les étapes de prise en charge, montée, descente et remise.
64. SCHOOL TRANSPARENCY permet de suivre projets et réalisations avec données autorisées.
65. SCHOOL INTELLIGENCE permet des requêtes de pilotage sourcées, datées et filtrées.
66. Les bus équipés d'un GPS compatible peuvent être connectés à NAXA SECURITY afin que les parents autorisés suivent le véhicule sur un trajet actif où leur enfant est enregistré à bord.
67. Le GPS localise le véhicule, pas l'enfant ; suivi limité au trajet et aux droits autorisés.
68. Le menu de cantine du lendemain est publié la veille dans le fil officiel COMMUNITY ; les parents concernés reçoivent une notification.
69. Les coûts matériel GPS, SIM/données et équipements tiers sont distincts du logiciel et transparents.
70. Les fonctions de classement, géolocalisation, vidéos et données enfant restent soumises aux droits d'accès et aux gates de conformité.

Les règles de sécurité, de signature, de correction, de réunion, de visite et de transfert décrites dans cet addendum sont des spécifications de mise en œuvre proposées pour rendre ces décisions sûres et testables. Les montants, frais, modalités juridiques et formalités restent soumis aux arbitrages correspondants.

---

# 45. SOURCES ET RÉFÉRENCES COMPLÉMENTAIRES V3.0.1

- Loi camerounaise n° 2024/017 du 23 décembre 2024 relative à la protection des données personnelles — texte publié par la Présidence de la République : https://www.prc.cm/fr/actualites/actes/lois/7588
- Texte et articles de la loi 2024/017, notamment principes de consentement, exactitude et durée de conservation : https://www.soso.legal/soso/legal_text/735
- Loi camerounaise n° 2010/021 du 21 décembre 2010 régissant le commerce électronique — document de référence : https://art.cm/sites/default/files/documents/Loi-commerce-electronique-N-2010-021-du-21-12-2010.pdf
- MINESEC / CarteScolaire — portail officiel : https://cartescolaire.cm/minesec
- CarteScolaire — FAQ : https://www.cartescolaire.cm/faq

La conservation du livret, la valeur des signatures ou sceaux électroniques, le transfert trans-écoles, les convocations numériques, les assemblées et votes APE, les enregistrements de visioconférence et les traitements de données de mineurs doivent être validés par un juriste camerounais au regard des textes en vigueur et des statuts des associations concernées.

---

# 46. CONDITION DE VALIDATION DE L'ADDENDUM V3.0.1

L'addendum est considéré correctement spécifié lorsque :
- le compte APE et les mandats sont définis ;
- les rôles et droits des réunions sont testés ;
- les visioconférences peuvent être gérées sans exposition de réunions privées ;
- les convocations scolaires disposent d'un cycle de vie complet ;
- le principe d'un livret unique, non modifiable en place et rectifiable par acte contrôlé est validé juridiquement ;
- le format de transfert et la signature des documents sont définis ;
- le volet SCHOOL FINDER propose des profils vérifiés, offres de rentrée, recherche multicritère et conversationnelle, comparaison transparente et réservation de visites ;
- les recherches parentales restent confidentielles ;
- les conditions commerciales de publication des offres scolaires, si une facturation est envisagée, sont arbitrées séparément ;
- les critères de recette du chapitre 43 sont couverts.

**Fin de l'addendum NAXA Edu V3.0.1.**



---

# 47. ADDENDUM V3.0.2 — BULLETIN VIVANT, ACADEMIC RADAR, ABONNEMENTS ET SERVICES INTELLIGENTS

Le présent addendum est approuvé par le porteur du projet le 22 novembre 2026. Il fige les ajouts pédagogiques, familiaux, économiques et opérationnels ci-dessous. Il complète les chapitres 9, 10, 11, 16, 21, 22, 23, 27, 29, 32, 33, 34 et 35. En cas de conflit, ses règles tarifaires et fonctionnelles prévalent sur les formulations antérieures non encore arbitrées.

## 47.1 Bulletin scolaire vivant — mise à jour au fil des soumissions

🔒 Le bulletin se met à jour progressivement au fur et à mesure que les enseignants valident et transmettent les notes.

Le fonctionnement distingue les états suivants :
1. **Scan / saisie en cours :** notes non validées ; elles ne sont pas prises en compte comme résultats pédagogiques officiels.
2. **Validée par le professeur :** la note a reçu le OK explicite de l'enseignant ; elle peut mettre à jour le bulletin de travail et les indicateurs internes.
3. **Diffusée :** le professeur clique sur DIFFUSER pour la session d'évaluation ; les notes deviennent visibles aux parents concernés et alimentent les rangs provisoires parentaux.
4. **Bulletin provisoire :** les moyennes, appréciations et indicateurs évoluent avec les évaluations diffusées.
5. **Conseil de classe / contrôle :** les résultats sont examinés selon le circuit pédagogique de l'établissement.
6. **Clôturé et publié :** la direction autorisée valide le bulletin officiel de la période.
7. **Rectifié :** toute correction postérieure est ajoutée sous forme d'événement rectificatif et n'efface pas l'historique.

Une note validée mais non diffusée peut alimenter les vues pédagogiques internes réservées aux personnels habilités, mais ne déclenche pas la publication parentale. Les notes non corrigées, non validées ou non diffusées ne sont pas considérées comme des résultats publiés.

Les bulletins provisoires portent clairement la mention « provisoire » et la date/heure de mise à jour. Les notes manquantes, absences, dispenses, évaluations neutralisées et rattrapages ne sont jamais assimilés automatiquement à un zéro.

Le calcul des moyennes utilise des règles versionnées : pondération, coefficients, arrondis, matières facultatives, absence, dispense, note neutralisée, rattrapage et changement de barème. Toute modification des règles recalcule les résultats avec trace et justification.

## 47.2 ACADEMIC RADAR — rang de l'enfant avant le bulletin

🔒 **Le parent peut interroger à tout moment le classement de son enfant avant la remise du bulletin.** Le rang affiché change au fur et à mesure que les enseignants diffusent de nouvelles évaluations.

À chaque diffusion d'une évaluation :
- le résultat validé rejoint le corpus de résultats publiés ;
- le moteur recalcule moyennes, indicateurs et cohortes pertinentes ;
- les rangs provisoires concernés sont actualisés ;
- l'application parent reçoit un événement de mise à jour ;
- le parent peut voir le nouveau rang sans attendre le bulletin de fin de période.

La fiche de rang parentale affiche :
- rang provisoire de l'enfant ;
- matière et classe/niveau ;
- taille de la cohorte de comparaison ;
- période sélectionnée ;
- nombre d'évaluations et matières prises en compte ;
- taux de couverture des données publiées ;
- percentile si pertinent ;
- évolution du rang depuis la précédente actualisation ;
- date et heure du calcul ;
- avertissement de caractère provisoire et de dépendance aux notes publiées.

Le système ne doit pas suggérer une précision supérieure à la couverture réelle. Si seulement une matière ou un petit nombre d'évaluations est disponible, le rang est marqué « partiel / précoce ». Il ne doit pas être présenté comme un verdict sur la valeur ou les capacités de l'enfant.

### 47.2.1 Règles de comparabilité

Le rang par matière est calculé dans une cohorte comparable : même établissement, même section, même niveau, même matière, même période et mêmes règles de notation, par défaut.

Le rang par classe est calculé uniquement sur les élèves de la classe et selon les règles communes à la classe.

Les comparaisons entre niveaux, séries, écoles ou groupes sont autorisées uniquement lorsque le programme, les barèmes et les évaluations sont comparables ou qu'une normalisation méthodologiquement documentée est disponible. Une moyenne brute de 6e et de 3e ne doit pas être utilisée comme si les deux niveaux étaient identiques.

Les filtres nominatifs de la direction sont limités au périmètre de l'utilisateur. Les parents ne voient jamais les noms, photos ou notes détaillées des camarades. Les classements nominatifs publics d'enfants sont interdits. Les égalités de rang suivent une règle constante et documentée.

### 47.2.2 Notifications

Les nouvelles notes sont notifiées après diffusion par le professeur. Les changements de rang peuvent être regroupés pour éviter une notification à chaque recalcul, mais le rang consultable est actualisé immédiatement après synchronisation. Une notification ne révèle pas de notes sur un écran verrouillé.

## 47.3 Licence unique établissement — modèle final

🔒 Le modèle établissement est une **licence unique par élève actif**, avec tarif progressif marginal :
- 30 FCFA par élève pour les 1 000 premiers ;
- 20 FCFA par élève du 1 001e au 5 000e ;
- 10 FCFA par élève à partir du 5 001e.

Minimum de facturation : 15 000 FCFA par mois pour un établissement indépendant. Le minimum ne s'applique qu'une fois à un groupe scolaire sous contrat consolidé.

La facturation court sur 12 mois. Tous les modules logiciels inclus dans le cahier sont compris, notamment administration, finance, RH, Teacher Space, SMART GRADING, bulletins, ACADEMIC RADAR, Family ACCESS, Community, Knowledge, School Finder, Opportunities et modules logiciels NAXA SECURITY.

Aucun supplément de licence n'est facturé par enseignant, par personnel, par compte ou par module. Les coûts tiers spécifiques — équipement, GPS, caméra, matériel, installation, SIM/données, connectivité, intervention et stockage/calcul vidéo exceptionnel — sont séparés, affichés et contractuellement approuvés avant consommation.

### 47.3.1 Calcul des tranches

Les tranches sont marginales et progressives. Exemple à 2 500 élèves :
- 1 000 × 30 = 30 000 FCFA ;
- 1 500 × 20 = 30 000 FCFA ;
- total mensuel = 60 000 FCFA.

Exemple à 10 000 élèves :
- 1 000 × 30 = 30 000 FCFA ;
- 4 000 × 20 = 80 000 FCFA ;
- 5 000 × 10 = 50 000 FCFA ;
- total mensuel = 160 000 FCFA.

Le minimum de 15 000 FCFA s'applique si le montant calculé est inférieur, à l'échelle de l'établissement indépendant ou du groupe consolidé.

### 47.3.2 Multi-écoles

Pour un groupe, le nombre d'élèves actifs des écoles de l'organisation est cumulé. Les tranches marginales s'appliquent à l'effectif cumulé. Une facture consolidée peut être produite avec ventilation analytique par école.

Un élève ne peut être compté qu'une seule fois au même instant de facturation dans une même organisation. Les règles de mouvements d'effectif, double inscription temporaire, changement d'école et transfert doivent être appliquées et auditées.

## 47.4 ACCESS gratuit et PREMIUM familial

🔒 Décision parentale confirmée V3.0.3 : un parent possède un compte familial unique pour suivre plusieurs enfants dans plusieurs établissements partenaires. ACCESS est gratuit ; PREMIUM est facultatif, tarifé selon le nombre d'enfants distincts gérés conformément au barème confirmé au chapitre 23.3.

### 47.4.1 ACCESS gratuit

ACCESS comprend sans paiement :
- sécurité, arrivée, sortie et retrait autorisé ;
- alertes de présence et de changement important ;
- suivi du bus lorsqu'il est disponible et que l'enfant est enregistré à bord ;
- absences et changements de cours ;
- programme du jour et statut du professeur/remplaçant confirmé ;
- capsules de préparation publiées ;
- notes diffusées, rang provisoire de l'enfant et bulletins ;
- convocations, rendez-vous et communications officielles ;
- consultation des frais et reçus ;
- COMMUNITY des établissements fréquentés ;
- livret scolaire unique et demande de transfert ;
- ressources KNOWLEDGE libres ou autorisées ;
- informations de cantine.

Aucune fonction essentielle de sécurité, aucune alerte arrivée/sortie, aucun accès aux notes diffusées, au rang de son enfant ou au bulletin ne peut être bloqué par défaut derrière Premium.

### 47.4.2 PREMIUM familial

| Enfants distincts dans le compte | Mensuel (9 mois scolaires) | Annuel (7 mensualités) |
|---:|---:|---:|
| 1 | 600 FCFA | 4 200 FCFA |
| 2 | 900 FCFA | 6 300 FCFA |
| 3 | 1 150 FCFA | 8 050 FCFA |
| 4 | 1 350 FCFA | 9 450 FCFA |
| 5 | 1 550 FCFA | 10 850 FCFA |
| 6 et plus | 1 550 + 200 FCFA par enfant au-delà du 5e | Mensuel × 7 |

L'abonnement est attaché au compte familial et à ses enfants vérifiés, et non à un établissement. Deux enfants dans deux écoles partenaires constituent un seul abonnement familial de deux enfants. Le même enfant n'est pas recompté lors d'un changement d'école.

Premium comprend assistant IA familial, résumés écrits et audio, analyses avancées, parcours de révision et exercices recommandés, calendrier familial consolidé, détection de conflits d'agenda, recommandations de ressources, historique comparatif avancé et préparation assistée de rendez-vous.

L'abonnement n'étend jamais les droits de garde ni les droits d'accès. Le payeur n'acquiert pas automatiquement un droit légal sur tous les enfants ; les responsables doivent être vérifiés selon les règles relatives à la famille.

## 47.5 LEARNING CONTINUITY — continuité pédagogique et rattrapage des cours

🔒 Le système compare le cours prévu au cours réellement dispensé et suit chaque cours manqué jusqu'à sa récupération ou une décision documentée.

Pour chaque séance, le registre conserve :
- cours prévu, matière, classe, date et heure ;
- enseignant initialement affecté ;
- statut de présence de l'enseignant ;
- remplacement éventuel ;
- cours réellement dispensé ;
- activité alternative encadrée ;
- heure réelle de début et fin si confirmée ;
- progression du programme ;
- devoir ou travail associé ;
- statut : dispensé, partiellement dispensé, remplacé, reporté, annulé ou à rattraper.

Toute séance non dispensée crée une action de rattrapage avec matière, durée, responsable, date proposée et statut. Le censeur suit les heures à récupérer. Les heures ne sont considérées comme rattrapées qu'après confirmation du cours réellement tenu.

Le parent voit le programme prévu, le professeur prévu, le statut d'absence confirmé, le remplaçant et l'activité réellement organisée. Le motif personnel d'une absence n'est pas communiqué.

## 47.6 SKILL PASSPORT — passeport de compétences

🔒 Le livret unique est complété par un passeport de compétences longitudinal. Il conserve :
- compétences par domaine ;
- niveau ou palier évalué ;
- date et contexte ;
- enseignant ou organisme validateur ;
- preuve ou réalisation ;
- établissement émetteur ;
- statut : déclaré, observé, évalué, attesté ou certifié.

Le système distingue les compétences évaluées dans un établissement, les réalisations déclarées par l'élève, les compétences attestées par un tiers et les certifications officielles. Le passeport ne remplace pas les diplômes, certificats ou titres réglementaires.

Il suit l'élève au transfert, dans la limite des règles de portabilité, de consentement et de conservation définies pour le livret scolaire.

## 47.7 LEARNING RECOVERY — remédiation pédagogique

🔒 Le système analyse les résultats et évaluations de compétences afin d'identifier les notions à renforcer, sans produire de profil psychologique ou de score de dangerosité de l'élève.

Il peut recommander :
- chapitres à reprendre ;
- exercices de remédiation ;
- ressources KNOWLEDGE adaptées ;
- séances de soutien ou tutorat ;
- nouvelle évaluation courte ;
- suivi de progression.

Les recommandations sont présentées à l'enseignant ou au responsable pédagogique pour validation. Le parent reçoit les objectifs et ressources autorisés. L'IA ne décide jamais qu'un élève est incapable, ne le stigmatise pas et ne déclenche pas automatiquement de sanction ou de changement de filière.

## 47.8 FAMILY COMMAND CENTER — tableau de bord familial multi-écoles

🔒 Un écran familial consolide les informations des enfants rattachés :
- emploi du temps et cours actuels ;
- arrivées, sorties et bus ;
- devoirs, évaluations et résultats ;
- changements de cours ;
- rendez-vous, réunions, convocations et visioconférences ;
- événements et visites ;
- cantine et menus ;
- paiements et échéances ;
- alertes et tâches familiales.

Le moteur repère les conflits (deux réunions simultanées, rendez-vous de deux écoles, chevauchement d'activités ou récupération impossible) et propose des rappels ou solutions. Il ne modifie jamais un rendez-vous sans accord du parent.

Chaque enfant conserve son contexte d'école et ses droits. Les agrégations ne fusionnent pas les données pédagogiques ou financières de différentes écoles dans une seule comptabilité.

## 47.9 SAFE REUNIFICATION — continuité de prise en charge

🔒 Le dispositif complète le scan du badge au portail :
1. élève enregistré à l'arrivée ;
2. élève affecté au trajet et au bus ;
3. montée dans le véhicule confirmée par scan ou agent autorisé ;
4. trajet suivi par GPS du véhicule si compatible ;
5. arrivée à l'arrêt ou à l'école confirmée ;
6. descente enregistrée ;
7. remise à un responsable autorisé si la procédure l'exige.

Le système détecte les ruptures ou incohérences d'événements et signale un état à vérifier. Le GPS localise le véhicule, pas le corps, le téléphone ou le badge de l'enfant. Les événements de prise en charge sont distincts de la géolocalisation.

En cas d'urgence, le personnel autorisé peut activer un mode de rassemblement et recenser les élèves avec statut confirmé, absent ou inconnu. L'outil assiste les équipes ; il ne garantit pas la sécurité physique.

## 47.10 GPS DES BUS SCOLAIRES — intégration NAXA SECURITY

🔒 Les bus équipés d'un dispositif GPS compatible peuvent être connectés à NAXA Edu via NAXA SECURITY. Les parents autorisés peuvent suivre sur une carte la position du bus pendant le trajet actif où leur enfant est enregistré comme étant à bord.

Fonctions :
- connexion du GPS ou fournisseur télématique compatible ;
- association du véhicule, conducteur, accompagnateur, trajet et arrêts ;
- affichage de la position du bus et de l'heure de dernière mise à jour ;
- estimation d'arrivée au prochain arrêt et à l'école ou au point de retour ;
- zones géographiques virtuelles autour des arrêts, de l'école et des points autorisés ;
- notification de proximité ou d'arrivée selon le paramétrage ;
- événement de montée et de descente confirmé par scan de badge ou agent ;
- historique de trajet limité aux finalités définies ;
- alertes de sortie de parcours, arrêt prolongé ou anomalie GPS selon règles validées ;
- écran parent restreint au bus et trajet de son enfant.

La carte montre la position du véhicule, jamais une position GPS individuelle de l'enfant. Le parent ne suit le bus en temps réel que si son enfant est inscrit sur ce trajet et, pour le suivi pendant le trajet, enregistré comme monté. Les positions en dehors d'un trajet actif ne sont pas diffusées aux parents.

L'accès parent est fermé à la fin du trajet ou après le débarquement confirmé, sauf affichage d'information d'arrivée nécessaire. Les parents ne voient ni l'historique d'autres enfants ni les trajets privés du véhicule.

Si le réseau ou le GPS tombe, la carte indique clairement « dernière position connue », la date/heure et l'ancienneté. Le système ne prétend pas être en temps réel sur une position périmée.

La connexion nécessite compatibilité du GPS, autorisation de la flotte, information des familles et du personnel, base juridique, contrat du fournisseur, minimisation et durées de conservation. Les SIM, données et équipements tiers peuvent être facturés séparément s'ils ne sont pas fournis par l'établissement.

## 47.11 CANTINE — menu publié la veille dans COMMUNITY

🔒 Le menu de la cantine du lendemain doit être diffusé la veille dans le forum / fil officiel COMMUNITY de l'établissement afin que le parent sache ce que son enfant mangera le jour suivant.

Le responsable cantine prépare et valide le menu daté. Le système publie automatiquement ou programme la publication la veille, à l'heure configurée par l'établissement. Le post est identifié comme communication officielle et épinglé ou facilement accessible.

Le menu présente, selon les données disponibles :
- date du repas ;
- petit-déjeuner, déjeuner, goûter ou dîner selon service ;
- plats et accompagnements ;
- boissons et collations ;
- options ou substitutions ;
- allergènes connus ;
- éventuelles ruptures ou changements ;
- mention provisoire si le menu n'a pas été validé.

Les parents des élèves concernés reçoivent une notification dans NAXA Edu FAMILY. Toute modification de dernière minute génère une nouvelle version et une notification de mise à jour.

Les informations individuelles sur allergies, diagnostics ou régimes médicaux ne sont jamais publiées dans le forum général. Les alertes individuelles liées aux ingrédients sont envoyées uniquement aux tuteurs autorisés et au personnel de cantine habilité, sur la base des informations nécessaires.

## 47.12 SCHOOL TRANSPARENCY — projets et reddition de comptes

🔒 L'établissement et l'APE peuvent publier un tableau de transparence sur les projets scolaires, travaux, activités, objectifs, contributions associatives, dépenses agrégées autorisées, réalisations et états d'avancement.

Chaque projet présente intitulé, objectif, responsable, calendrier, budget prévisionnel ou enveloppe autorisée, ressources ou contributions reçues, avancement, preuves de réalisation et compte rendu final.

Les informations publiées sont approuvées par les responsables habilités. Les salaires individuels, coordonnées bancaires, informations familiales et dépenses confidentielles ne sont pas exposés. Les contributions APE restent séparées des paiements de scolarité et des revenus de licence.

## 47.13 SCHOOL INTELLIGENCE — assistant de pilotage décisionnel

🔒 Le promoteur et les directions peuvent interroger le système en langage naturel. Exemples :
- « Quel établissement a la meilleure moyenne de mathématiques en 3e ce trimestre ? »
- « Quelles classes ont le plus de cours non rattrapés ? »
- « Quels enseignants n'ont pas encore diffusé les notes attendues ? »
- « Quelle matière progresse le plus ? »
- « Quel est le taux d'arrivée à l'heure par école ? »
- « Quels incidents restent sans responsable ou sans clôture ? »

Chaque réponse comprend la période, le périmètre, les filtres, les données sources, l'heure de calcul et la définition de l'indicateur. L'assistant respecte les permissions, n'invente pas de chiffres et peut répondre qu'il manque des données. Les données personnelles sont minimisées dans les réponses transversales.

## 47.14 Modèle de données complémentaire

Les entités conceptuelles à intégrer au dictionnaire de données :
- live_report_snapshots, report_card_states, published_assessment_coverage ;
- academic_rankings, ranking_snapshots, ranking_cohort_definitions, ranking_publications, ranking_change_events ;
- learning_competencies, skill_evidence, student_competency_records, competency_validations ;
- learning_gap_indicators, remediation_recommendations, remediation_assignments, remediation_assessments ;
- family_calendar_events, family_schedule_conflicts, family_digest_snapshots ;
- lesson_recovery_tasks, lesson_recovery_events, planned_vs_delivered_lessons ;
- vehicle_gps_devices, vehicle_gps_positions, bus_trip_sessions, bus_geofences, bus_eta_snapshots ;
- student_boarding_events, student_alighting_events, safe_reunification_events ;
- canteen_menu_versions, canteen_menu_publications, canteen_menu_changes ;
- school_transparency_projects, school_transparency_updates, school_transparency_documents ;
- school_intelligence_queries, school_intelligence_results, intelligence_data_sources ;
- school_subscription_snapshots, active_student_counts, family_premium_subscriptions, family_subscription_children, subscription_billing_events.

Les noms sont conceptuels, pas une migration SQL déjà appliquée.

## 47.15 Critères de recette V3.0.2 — amendés par V3.0.3

### Bulletin vivant et ACADEMIC RADAR
1. Après validation, les notes alimentent le calcul pédagogique selon leurs statuts.
2. Après DIFFUSER, le rang provisoire est recalculé sans attendre le bulletin officiel.
3. Le parent peut consulter le rang de son enfant avant la remise du bulletin.
4. L'arrivée d'une nouvelle note diffusée peut faire évoluer le rang et la tendance.
5. Le parent ne peut jamais afficher les notes ou noms de ses camarades.
6. Les rangs affichent période, périmètre, couverture, date de calcul et statut provisoire.
7. Une comparaison non comparable entre niveaux est bloquée ou clairement normalisée.
8. Les ex æquo suivent une règle documentée.
9. Un bulletin officiel demeure distinct du rang provisoire.

### Licence établissement et PREMIUM
10. La facture établissement applique les tranches marginales 30/20/10.
11. Le minimum de 15 000 FCFA est appliqué une seule fois à une école indépendante ou un groupe consolidé.
12. Les modules et comptes du personnel ne génèrent aucun supplément de licence par siège ou module.
13. Le calcul de groupe cumule les élèves actifs et ne compte pas deux fois le même élève dans l'organisation.
14. Deux enfants dans deux écoles produisent un seul Premium familial de deux enfants.
15. Les paliers 1 à 5 enfants et la formule 6+ donnent les montants exacts du chapitre 23.3.
16. Le prix annuel correspond exactement à sept mensualités.
17. ACCESS donne accès aux fonctions essentielles sans paiement Premium.
18. Le statut de payeur n'accorde pas de droits parentaux supplémentaires.

### Learning Continuity et Family Command Center
19. Toute séance non dispensée crée une tâche de rattrapage.
20. La tâche n'est clôturée qu'après cours réalisé ou décision documentée.
21. Le parent voit cours prévu, cours réel, remplacement confirmé et heure de mise à jour.
22. Le calendrier familial regroupe les enfants de plusieurs écoles.
23. Les conflits sont détectés sans déplacer automatiquement les rendez-vous.

### GPS bus et Safe Reunification
24. Un parent ne voit que le bus affecté à son enfant et les trajets autorisés.
25. Le suivi en cours de route s'active après l'enregistrement de la montée.
26. Le parent voit une position fraîche ou un horodatage de dernière position, jamais une fausse position temps réel.
27. Le GPS est celui du véhicule, pas celui de l'enfant.
28. La position parentale cesse d'être accessible à la fin du trajet selon la politique.
29. Les montées et descentes sont horodatées et rattachées au trajet.
30. Les alertes de zone et retards sont testées avec perte de réseau et GPS.
31. L'absence de réseau affiche clairement l'état dégradé.

### Menu de cantine
32. Le menu du lendemain est publié la veille sur le fil officiel COMMUNITY.
33. Les parents concernés reçoivent la notification.
34. Une modification du menu crée une nouvelle version et une alerte.
35. Les données médicales individuelles ne sont jamais publiées dans le forum.

### Intelligence et transparence
36. Learning Recovery propose une remédiation sans diagnostic ni décision automatique.
37. Skill Passport conserve la provenance et le statut de chaque compétence.
38. School Transparency n'expose que les indicateurs et pièces autorisés.
39. School Intelligence cite le périmètre, les filtres, les sources et l'heure de calcul.
40. Les réponses de l'assistant ne dépassent jamais les droits de l'utilisateur.

## 47.16 Arbitrages résiduels après gel

Les arbitrages A-001, A-003 et A-004 sont clôturés ou confirmés par les décisions V3.0.3.

Restent ouverts :
- A-002 : instantané des effectifs, mouvements, date et prorata ;
- A-005 : maintien ou adaptation du partage 80/20 du Premium vers le fonds de l'école après introduction de l'abonnement école ;
- A-006 : ventilation éventuelle d'un fonds entre plusieurs écoles ;
- A-007 : confirmation de la période d'essai Premium de deux semaines ;
- A-008 : taux/commissions d'affiliation ;
- A-009 : tarifs Opportunities ;
- A-012 à A-030 : intégrations, conformité, fournisseurs, coûts et paramètres listés au chapitre 34 ;
- A-031 : fournisseurs GPS compatibles, fréquence de position, précision, coûts SIM/data et durées de conservation ;
- A-032 : heure exacte de publication du menu la veille, définie par établissement ;
- A-033 : méthode et seuils de comparabilité des classements inter-établissements ;
- A-034 : règle de départage des ex æquo, seuils de couverture et fréquence de recalcul/actualisation des rangs ;
- A-035 : limites d'usage, quotas et coûts des services IA à forte consommation ;
- A-036 : paramètres techniques et de gouvernance de NAXA Edu CONNECT listés au chapitre 34 et aux addenda V3.0.4/V3.0.5 ;
- A-037 : modèle économique multi-prestataires, facturation des connecteurs, périmètre de la licence établissement et traitement des enfants d'établissements tiers dans PREMIUM.

Ces arbitrages ne remettent pas en cause les décisions métier gelées ; ils précisent des paramètres d'exécution ou les gates de conformité.

**Fin de l'addendum NAXA Edu V3.0.2.**

---

# 48. ADDENDUM V3.0.3 — CORRECTION DU BARÈME ÉTABLISSEMENT ET CONFIRMATION DES TARIFS PARENTS

Le présent addendum est approuvé par le porteur du projet le 22 novembre 2026. Il remplace les taux de licence établissement précédemment inscrits en V3.0.2 et confirme la grille parentale ACCESS/PREMIUM. Toutes les autres dispositions V3.0.2 non modifiées expressément demeurent applicables.

## 48.1 Barème établissement corrigé — décision verrouillée

🔒 Le tarif mensuel par élève actif est progressif et marginal :

| Tranche d'effectif actif | Tarif par élève dans la tranche |
|---|---:|
| Du 1er au 1 000e | 30 FCFA / mois |
| Du 1 001e au 5 000e | 20 FCFA / mois |
| À partir du 5 001e | 10 FCFA / mois |

Chaque taux ne s'applique qu'aux élèves de sa tranche. Le calcul se fait sur l'effectif cumulé d'un groupe scolaire sous contrat consolidé, sans recommencer les tranches par école. Le minimum de facturation de 15 000 FCFA par mois, déjà inscrit dans la baseline antérieure, est conservé dans cette mise à jour ; il s'applique une seule fois à une école indépendante ou à un groupe consolidé.

| Effectif actif | Calcul marginal | Montant mensuel |
|---:|---|---:|
| 200 | 200 × 30 = 6 000 ; minimum applicable | 15 000 FCFA |
| 500 | 500 × 30 = 15 000 | 15 000 FCFA |
| 800 | 800 × 30 | 24 000 FCFA |
| 1 000 | 1 000 × 30 | 30 000 FCFA |
| 2 000 | 1 000 × 30 + 1 000 × 20 | 50 000 FCFA |
| 2 500 | 1 000 × 30 + 1 500 × 20 | 60 000 FCFA |
| 5 000 | 1 000 × 30 + 4 000 × 20 | 110 000 FCFA |
| 10 000 | 1 000 × 30 + 4 000 × 20 + 5 000 × 10 | 160 000 FCFA |

La facturation établissement reste annuelle sur 12 mois. Aucun changement n'est apporté à l'inclusion de tous les modules logiciels ni à l'absence de supplément par enseignant, utilisateur, compte ou module.

## 48.2 Tarification parentale confirmée

🔒 Le porteur du projet confirme la tarification parentale déjà inscrite au chapitre 23.3 et à l'addendum V3.0.2 :
- ACCESS reste gratuit et inclut les fonctions essentielles de sécurité, de suivi scolaire et de communication définies dans le cahier ;
- PREMIUM est facultatif, familial et calculé sur le nombre d'enfants distincts vérifiés ;
- les montants mensuels restent de 600 FCFA pour 1 enfant, 900 FCFA pour 2, 1 150 FCFA pour 3, 1 350 FCFA pour 4, 1 550 FCFA pour 5, puis 200 FCFA supplémentaires par enfant au-delà du cinquième ;
- le paiement annuel reste égal à sept mensualités ;
- le même enfant n'est compté qu'une fois dans le compte familial, y compris en cas de scolarisation dans plusieurs écoles partenaires ou de transfert ;
- les droits parentaux et les droits de garde restent indépendants du statut de payeur.

Aucune modification n'est apportée à l'arbitrage A-005 relatif au partage 80/20 du Premium avec le fonds de l'école, qui demeure ouvert.

## 48.3 Conséquences documentaires et recette

Les anciens taux 60/50/40 sont obsolètes et ne doivent plus être utilisés dans les interfaces, devis, factures, simulations, tests ou supports commerciaux. Les critères de recette établissement doivent vérifier les taux 30/20/10, le caractère marginal des tranches, le minimum contractuel conservé et la consolidation multi-écoles. La grille parentale doit être testée selon les paliers confirmés au chapitre 23.3.

**Fin de l'addendum NAXA Edu V3.0.3.**


---

# 49. ADDENDUM V3.0.4 — NAXA Edu CONNECT ET OUVERTURE DE NAXA Edu FAMILY AUX LOGICIELS SCOLAIRES TIERS

Le présent addendum formalise la décision du porteur du projet d'ouvrir NAXA Edu FAMILY aux données scolaires produites par les logiciels d'autres prestataires. Il complète les chapitres 1, 2, 10, 29, 30, 31, 32, 33, 34 et 35. Il ne remet pas en cause la tarification de la licence NAXA Edu ni celle des parents arrêtées en V3.0.3.

## 49.1 Décision produit

🔒 NAXA Edu doit permettre à des éditeurs, intégrateurs et prestataires tiers de logiciels scolaires d'intégrer les API de NAXA Edu à leurs solutions afin que les informations scolaires de leurs établissements clients puissent être consultées par les parents dans NAXA Edu FAMILY.

L'objectif est de faire de NAXA Edu FAMILY un point d'accès familial multi-écoles et multi-prestataires. Un parent peut y suivre ses enfants même si l'un fréquente un établissement équipé de NAXA Edu et l'autre un établissement qui utilise le logiciel d'un fournisseur partenaire.

L'établissement n'est pas obligé de remplacer son logiciel existant par NAXA Edu SCHOOL. Le fournisseur tiers conserve son outil et son rôle de système source pour les opérations qu'il gère. NAXA Edu fournit la couche d'interopérabilité, d'association parent-enfant, de contrôle d'accès et de restitution parentale.

## 49.2 Produit et surfaces concernés

Le dispositif comprend :

- **NAXA Edu CONNECT** : programme B2B d'intégration, documentation technique, espace d'enregistrement et de gestion des prestataires, sandbox, credentials, scopes, quotas, suivi des flux et assistance intégration.
- **NAXA Edu PARTNER API** : API versionnée que les prestataires intègrent à leurs solutions pour transmettre les informations autorisées et les événements utiles.
- **NAXA Edu FAMILY** : application parent qui consolide les informations des établissements NAXA Edu et des établissements tiers connectés dans une seule expérience.
- **NAXA Edu PLATFORM ADMIN** : outils internes de vérification des prestataires, activation/révocation des connexions, supervision, audit et traitement des incidents.

## 49.3 Informations pouvant être intégrées

Le catalogue des données est configuré par établissement et par connecteur. Les catégories possibles comprennent :

| Domaine | Informations pouvant être transmises |
|---|---|
| Identité scolaire | Identifiant externe de l'élève, établissement, année scolaire, cycle, niveau, classe et statut d'inscription |
| Vie scolaire | Présences, absences, retards et justifications dont la diffusion au parent est autorisée |
| Pédagogie | Emploi du temps, cours, devoirs, évaluations, notes validées et diffusées, bulletins publiés et progression autorisée |
| Communication | Circulaires, annonces institutionnelles, convocations, rendez-vous et notifications destinées aux tuteurs |
| Finance scolaire | Rubriques, échéances, statut de paiement et reçus internes ou officiels selon leur origine et leur nature ; les preuves de paiement restent distinctes d'un encaissement confirmé |
| Services | Menu de cantine, transport, arrêts, statut du bus ou événements de montée/descente si le prestataire source gère ces fonctions et si le partage est autorisé |

Le tableau ci-dessus est un catalogue fonctionnel de possibilités, pas une activation automatique de tous les champs. Chaque établissement active les catégories utiles, et chaque parent voit uniquement les informations de ses enfants auxquelles il a droit.

Par défaut, ne sont pas transmis : dossiers médicaux détaillés, informations de santé non nécessaires, notes internes non destinées aux familles, dossiers disciplinaires confidentiels, échanges privés, données RH, données d'autres enfants, images de surveillance, informations de garde confidentielles ou toute donnée sensible sans finalité, base et autorisation spécifiques. Un traitement sensible supplémentaire ne peut être activé qu'après revue juridique, sécurité et protection des mineurs.

## 49.4 Association d'un parent et d'un enfant externe

Le système doit distinguer l'existence d'un compte parent de la preuve que ce parent est habilité à consulter le dossier d'un enfant.

1. L'établissement ou son prestataire source émet une invitation, un QR ou un code d'association à usage limité.
2. Le parent se connecte à NAXA Edu FAMILY ou crée son compte.
3. Il saisit ou scanne le code et confirme l'établissement et l'enfant concernés par un écran de vérification adapté.
4. NAXA Edu vérifie la correspondance auprès de la source autorisée et requiert les preuves supplémentaires définies par la politique de l'établissement.
5. Le lien parent-enfant est créé avec un statut : proposé, en vérification, vérifié, suspendu ou révoqué.
6. Les droits de chaque tuteur sont appliqués séparément ; un parent ne peut pas supprimer un droit de garde ou un accès légal appartenant à un autre responsable.
7. Après validation, les données autorisées deviennent visibles dans NAXA Edu FAMILY.
8. En cas de doute, de conflit d'identité, de séparation ou de décision de garde, l'accès reste bloqué ou limité jusqu'à examen par l'acteur habilité.

Un nom, un numéro de téléphone, une date de naissance ou un matricule local ne suffisent pas isolément à donner accès au dossier. Le prestataire ne peut pas décider seul des droits parentaux lorsque l'établissement doit vérifier la situation. La vérification du lien doit être traçable et révisable.

## 49.5 API, événements et synchronisation

Les interfaces doivent être documentées et versionnées. Les échanges s'effectuent de serveur à serveur sur un canal chiffré, au moyen de credentials dédiés et de permissions minimales.

Les modes d'échange acceptés peuvent inclure :
- API REST/JSON pour création, mise à jour, consultation de statuts et synchronisation incrémentale ;
- webhooks ou événements signés pour notifier les changements importants, notamment publication d'une note, disponibilité d'un bulletin, nouvelle absence, changement d'emploi du temps ou nouvelle communication ;
- synchronisation planifiée pour les prestataires ne disposant pas d'événements en temps réel ;
- import initial contrôlé pour l'activation d'un établissement.

Les contrats techniques doivent prévoir : version d'API, identifiants externes stables, pagination, filtres, horodatages, curseurs de synchronisation, idempotence, gestion des doublons, validation de schéma, codes d'erreur, reprise après incident, quotas, limitation de débit, rotation/révocation des secrets et journalisation.

Les webhooks sont authentifiés et protégés contre les répétitions malveillantes. Une notification peut être livrée plusieurs fois sans créer plusieurs événements métier. Les données reçues sont validées avant publication dans l'espace parent. Les opérations d'écriture en retour dans le logiciel tiers ne sont pas activées par défaut ; elles nécessitent un contrat d'interface et des scopes distincts, ainsi qu'une recette dédiée.

La règle d'architecture de départ est **lecture parentale fédérée, sans écriture distante** : NAXA Edu lit et présente les informations autorisées, mais ne modifie pas les dossiers maîtres chez un prestataire tiers. Pour chaque catégorie de donnée, une matrice contractuelle désigne le système qui fait foi, l'autorité habilitée à corriger, le statut qui déclenche la publication et la manière de signaler une correction. Toute capacité d'écriture future est conçue comme un flux métier séparé, jamais comme un droit global fourni par la simple connexion.

Les API ne doivent jamais exposer une clé secrète ou un jeton privilégié dans le code Android, dans l'application parent ou dans le terminal de l'élève. Les secrets sont stockés et renouvelés côté serveur.

## 49.6 Provenance, cohérence et gestion des conflits

Chaque enregistrement externe conserve au minimum :
- le prestataire et l'établissement émetteurs ;
- l'identifiant externe de la donnée et les références externes de l'élève ;
- le type de donnée et la catégorie autorisée ;
- la date de création ou d'émission à la source ;
- la date de réception et de dernière synchronisation ;
- le numéro de version ou la référence d'événement source ;
- le statut de validation, de publication ou de correction connu ;
- l'historique de synchronisation et les erreurs éventuelles.

Le prestataire source reste responsable de la correction métier de sa donnée. Une correction reçue doit être rattachée à la version précédente et ne pas écraser silencieusement l'historique consultable ou auditable.

NAXA Edu ne fusionne pas automatiquement deux élèves sur la seule base d'informations textuelles approximatives. Les correspondances incertaines sont mises en file de vérification. Une contradiction entre sources est marquée comme telle ; une priorité de source n'est pas inventée. L'établissement et les prestataires définissent la source faisant autorité pour chaque catégorie dans le contrat et la configuration.

La vue parentale identifie le prestataire, l'établissement et la fraîcheur de la donnée. Une donnée ancienne, une synchronisation en échec ou un service indisponible doit être signalé. Aucune donnée périmée ne doit être présentée comme « temps réel ».

## 49.7 Confidentialité, sécurité et gouvernance

Avant l'activation d'une intégration, les conditions suivantes sont obligatoires :

- vérification du prestataire, de son représentant et de sa capacité à fournir les données ;
- autorisation contractuelle de l'établissement concerné ;
- détermination des rôles et responsabilités de chaque partie dans le traitement ;
- définition de la finalité, des catégories, de la durée, des destinataires et des modalités de suppression ou de restitution ;
- validation du lien parent-enfant par une source habilitée ;
- séparation des établissements, des prestataires, des familles et des enfants ;
- permissions limitées par organisation, établissement, catégorie et opération ;
- chiffrement des échanges, gestion sécurisée des credentials, journaux d'accès et surveillance des anomalies ;
- procédure de correction, opposition, limitation ou retrait selon les droits applicables ;
- plan d'incident, notification et coopération entre les parties ;
- test négatif démontrant qu'un prestataire ne peut consulter les données d'un autre établissement ou parent.

Les contrats précisent qui est responsable de la qualité des données à la source, qui héberge les données reçues, qui répond aux demandes des parents, comment les incidents sont gérés et comment l'intégration prend fin. Un avis juridique compétent doit valider les rôles, les bases de traitement, les informations destinées aux familles et les transferts éventuels avant production.

## 49.8 Fin de partenariat, suspension et révocation

NAXA Edu doit pouvoir suspendre un connecteur en cas d'incident, d'abus, de défaut de contrat, de compromission des credentials ou de demande justifiée de l'établissement.

La révocation coupe les nouveaux appels, webhooks et synchronisations. Les accès du prestataire sont retirés et les credentials invalidés. Le traitement des données déjà reçues suit le contrat, la politique de conservation, les demandes recevables des personnes et les obligations légales ; les données ne sont ni effacées arbitrairement ni conservées indéfiniment sans justification.

Le parent et l'établissement doivent pouvoir identifier la source des données et connaître le statut d'une connexion lorsqu'il affecte la disponibilité des informations. Le retrait d'un prestataire n'efface pas un document scolaire officiel qui doit être conservé légalement, mais n'autorise pas non plus une conservation sans finalité.

## 49.9 Critères de recette obligatoires

1. Un prestataire tiers vérifié peut obtenir un accès sandbox et intégrer l'API selon la documentation.
2. Une connexion de production exige un contrat valide et l'autorisation de l'établissement concerné.
3. Le même compte parent NAXA Edu FAMILY peut regrouper un enfant provenant de NAXA Edu SCHOOL et un autre enfant provenant d'un logiciel tiers connecté.
4. Un parent ne voit jamais les données d'un enfant simplement parce qu'il connaît son nom, son matricule ou son numéro.
5. Le lien parent-enfant provenant d'un système tiers doit être vérifié avant l'ouverture des données.
6. Les restrictions de garde et les habilitations de chaque tuteur s'appliquent également aux données tierces.
7. Un établissement peut autoriser certaines catégories de données et en refuser d'autres.
8. Chaque donnée externe visible indique sa source, son établissement émetteur et sa dernière date de synchronisation.
9. Une absence, une note ou un bulletin non publié à la source ne devient pas visible comme donnée publiée.
10. Un webhook non authentifié, expiré, rejoué ou mal formé est rejeté ou mis en quarantaine.
11. La répétition d'un même événement n'entraîne aucun doublon.
12. Un retard de synchronisation est signalé au parent et dans l'espace d'administration.
13. Un conflit d'identité ne fusionne pas automatiquement deux dossiers d'élèves.
14. Un parent ou un établissement ne peut pas accéder aux données d'un autre tenant en modifiant une référence d'API.
15. La révocation d'un connecteur stoppe les nouveaux flux et invalide ses credentials.
16. Les accès, exportations, erreurs et révocations sont enregistrés dans le journal d'audit.
17. Aucune donnée médicale détaillée, discipline confidentielle, message privé ou image de surveillance n'est partagée par défaut.
18. Le système fonctionne avec une synchronisation incrémentale et reprend après interruption sans perte ni doublon.
19. La donnée source et la donnée affichée peuvent être rapprochées à partir de leurs identifiants et de leur historique.
20. Les fonctions parentales essentielles restent accessibles selon la grille ACCESS/PREMIUM ; l'arrivée d'un connecteur externe ne modifie pas les droits légaux du parent ni les tarifs décidés en V3.0.3.

## 49.10 Arbitrages encore ouverts

L'orientation fonctionnelle et le principe d'interopérabilité sont validés. Restent à spécifier avant ouverture commerciale et mise en production :
- tarification éventuelle des connecteurs et des volumes API ;
- quotas, SLA, fréquence de synchronisation et limites de charge ;
- catalogue définitif des champs et formats d'échange ;
- critères techniques de certification et processus de mise à jour des versions API ;
- règles contractuelles détaillées de responsabilité, assistance et réversibilité ;
- durée de conservation par catégorie et politique de retrait ;
- sélection des premiers prestataires partenaires et calendrier d'intégration.

Ces paramètres sont inscrits sous A-036 et ne remettent pas en cause la décision produit d'ouverture aux logiciels scolaires tiers.

**Fin de l'addendum NAXA Edu V3.0.4.**


---

# 50. ADDENDUM V3.0.5 — VISION STRATÉGIQUE ET ARCHITECTURE DU PORTAIL PARENTAL MULTI-PRESTATAIRES

Le présent addendum approfondit et complète NAXA Edu CONNECT défini en V3.0.4. Il formalise le positionnement stratégique, l'expérience parentale cible, les règles d'architecture, la gouvernance des données et le modèle d'évolution du réseau de prestataires. Il ne modifie pas les grilles de prix établissement 30/20/10 FCFA ni les prix parent ACCESS/PREMIUM approuvés en V3.0.3.

## 50.1 Avis stratégique et positionnement recommandé

🔒 La possibilité pour les éditeurs et prestataires tiers de connecter leurs logiciels afin que leurs données scolaires autorisées soient consultables dans NAXA Edu FAMILY est une orientation produit validée.

🔵 **Recommandation stratégique : faire de NAXA Edu FAMILY le portail parental transversal, multi-écoles et multi-prestataires**, pendant que NAXA Edu SCHOOL reste l'ERP natif des établissements qui choisissent d'utiliser la solution complète.

Cette orientation est différenciante pour quatre raisons :
1. **Réduction de la barrière d'adoption :** une école peut conserver son logiciel actuel tout en proposant aux familles une expérience parentale plus complète.
2. **Distribution par réseau :** chaque prestataire connecté peut apporter de nouveaux établissements et de nouvelles familles dans l'écosystème NAXA Edu.
3. **Valeur familiale réelle :** un parent dont les enfants fréquentent plusieurs établissements et plusieurs systèmes n'a plus à jongler entre des applications incompatibles.
4. **Complémentarité avec l'ERP natif :** NAXA Edu ne se limite pas à remplacer les outils existants ; il peut devenir une couche de services parentaux et d'interopérabilité qui facilite ensuite, lorsque l'école le souhaite, l'adoption d'autres modules de la plateforme.

Le projet doit donc éviter deux extrêmes : devenir un simple agrégateur de notifications sans valeur métier, ou tenter d'imposer immédiatement le remplacement de tous les logiciels tiers. La valeur centrale est une **expérience parentale unique, fiable, traçable et interopérable**.

## 50.2 Promesse par type d'utilisateur

| Utilisateur | Valeur apportée par NAXA Edu CONNECT / FAMILY |
|---|---|
| Parent/tuteur | Un compte et une application pour consulter les informations autorisées de tous ses enfants, quelle que soit la solution scolaire utilisée |
| Établissement | Proposer un meilleur parcours parent sans migration immédiate ni double saisie généralisée |
| Éditeur/prestataire tiers | Valoriser son logiciel, améliorer l'expérience de ses clients et éviter de développer seul une application parent multi-écoles |
| Groupe scolaire | Consolider l'expérience des familles entre plusieurs établissements, même lorsque les systèmes utilisés diffèrent |
| NAXA Edu | Étendre sa distribution, augmenter le réseau de familles et d'écoles accessibles et construire un écosystème d'intégrations partenaires |

Le prestataire reste libre de conserver son interface métier et ses propres outils. NAXA Edu FAMILY n'a pas vocation à remplacer les écrans administratifs ou de gestion du prestataire ; elle sert de point d'accès parent aux informations que ce dernier choisit de transmettre dans le cadre convenu.

## 50.3 Architecture cible — passerelle fédérée et non fusion de bases

Le fonctionnement de référence est :

**Logiciel du prestataire tiers → connecteur/adaptateur → API Gateway NAXA Edu → zone d'intégration et de validation → modèle canonique NAXA Edu → contrôle de l'identité et des autorisations → NAXA Edu FAMILY.**

Principes :

- Chaque logiciel tiers conserve sa base et son système opérationnel.
- NAXA Edu n'accède pas directement à la base de données du prestataire ; seuls les contrats API ou échanges sécurisés approuvés sont admis.
- Les données sont reçues dans une zone tampon, validées, normalisées, rapprochées et contrôlées avant d'être publiées.
- Les données de plusieurs prestataires ne sont pas fusionnées sans provenance.
- Le compte familial présente une vue unifiée, mais les dossiers scolaires restent distincts par enfant et établissement.
- Les règles d'accès sont exécutées côté serveur, et non uniquement dans l'application Android.
- Les données sont isolées par tenant, organisation, établissement, enfant, responsable légal, catégorie et finalité.
- Les informations essentielles déjà reçues peuvent rester consultables pendant une panne du prestataire, sous réserve des règles de fraîcheur, de conservation et de sécurité ; elles sont clairement marquées comme dernières données synchronisées.

Le modèle doit être fédéré : NAXA Edu reçoit une copie utile à la consultation parentale et à la notification, mais la source qui a émis la donnée demeure identifiable et détermine qui peut corriger l'information métier.

## 50.4 Source de vérité par domaine

Avant chaque ouverture de connecteur, une matrice contractuelle précise qui fait autorité pour chaque catégorie :

| Catégorie | Source de référence initiale | Règle |
|---|---|---|
| Identité scolaire et inscription | Logiciel de l'établissement ou registre institutionnel désigné | NAXA Edu conserve la référence externe et vérifie les correspondances |
| Notes et bulletins d'une école tierce | Système pédagogique désigné par l'établissement | Seules les notes validées et diffusées et les bulletins publiés sont présentés comme tels |
| Présence et absence | Système qui enregistre officiellement l'événement | L'heure source et l'heure de synchronisation sont distinctes |
| Paiement | Système de caisse, opérateur ou banque qui confirme la transaction | Une déclaration ou preuve téléversée ne vaut pas automatiquement encaissement |
| Transport et cantine | Système effectivement responsable du service | NAXA Edu indique lorsque ces fonctions ne sont pas connectées |
| Compte parent NAXA Edu | NAXA Edu | Authentification, appareils, préférences et accès à l'application sont gérés par NAXA Edu |
| Association parent-enfant | Établissement et acteur habilité, via une preuve vérifiable | Une simple correspondance de nom ou de matricule n'est jamais suffisante |

Cette matrice est ajustée par contrat si un établissement désigne une autre source officielle. NAXA Edu ne choisit jamais arbitrairement entre deux valeurs contradictoires.

## 50.5 Première version : consultation parentale en lecture seule

🔵 Le périmètre initial recommandé est une **lecture parentale en lecture seule** pour les données issues de systèmes tiers.

La V1 connectée doit permettre de consulter et de recevoir :
- les informations de scolarisation et de classe ;
- l'emploi du temps et les changements publiés ;
- les absences, retards et présences autorisés ;
- les devoirs et communications de l'école ;
- les notes après validation et diffusion par la source ;
- les bulletins après publication ;
- les échéances, soldes et reçus avec leur origine ;
- les informations de transport, cantine et services effectivement intégrées.

Les opérations de création, de modification, de paiement, de justification d'absence, de demande administrative ou de réponse à une convocation dans un système tiers restent réalisées dans le système source ou son parcours autorisé tant que l'écriture distante n'a pas fait l'objet d'un contrat et d'une recette séparés.

Une évolution vers des actions parentales inter-systèmes pourra être envisagée ensuite : confirmer un rendez-vous, déclarer une absence, répondre à une communication, initier une demande ou payer une échéance. Chaque action devra être explicitement prise en charge par l'API source, afficher le destinataire réel et fournir une confirmation provenant du système qui l'a exécutée. NAXA Edu ne doit jamais afficher « action réussie » sans accusé de réception fiable du système source.

## 50.6 Parcours parent unifié

1. Le parent installe ou ouvre NAXA Edu FAMILY et crée/ouvre son compte familial.
2. L'enfant scolarisé dans l'école partenaire est proposé par invitation de l'établissement ou du prestataire.
3. Le parent utilise un code, un QR ou un lien d'association sécurisé et limité dans le temps.
4. La source vérifie la relation parent-enfant et transmet le résultat ou les éléments nécessaires à une validation par l'établissement.
5. NAXA Edu vérifie les droits, notamment ceux des autres tuteurs et les éventuelles restrictions de garde.
6. L'enfant apparaît dans le tableau familial avec le nom de l'école, le prestataire source et l'état de connexion.
7. Le parent consulte les données disponibles et autorisées depuis un espace enfant dédié.
8. Les alertes sont regroupées dans le centre de notifications sans révéler sur l'écran verrouillé les données sensibles.
9. Si une donnée semble erronée, le parent signale le problème ; la demande est transmise à l'établissement ou au prestataire habilité, suivie jusqu'à réponse.
10. Le parent peut gérer les appareils, les sessions et les accès conformément aux droits qui lui sont reconnus.

Le parent peut donc retrouver dans une même interface un enfant géré nativement par NAXA Edu et un autre géré par un logiciel partenaire. Le niveau de fonctionnalités affiché dépend de ce qui est effectivement connecté ; l'interface ne doit pas laisser croire qu'un service est disponible quand la source ne le transmet pas.

## 50.7 Modèle de partenariat recommandé

Le programme NAXA Edu CONNECT doit être organisé autour d'un cadre standard commun, afin que chaque nouveau fournisseur ne nécessite pas une nouvelle architecture.

Chaque prestataire dispose :
- d'un dossier partenaire vérifié ;
- d'une documentation API et d'un environnement de test ;
- d'un ou plusieurs connecteurs identifiés et versionnés ;
- d'un périmètre par établissement explicitement autorisé ;
- d'un tableau de bord de synchronisation, erreurs et disponibilité ;
- d'une procédure de support et de mise à jour ;
- d'un statut de certification et d'une date de réévaluation ;
- d'une procédure de suspension et de sortie.

Les statuts Enregistré, Sandbox, Connecteur testé, Partenaire certifié et Partenaire stratégique décrits au chapitre 30.4 servent à contrôler la maturité technique et opérationnelle. Ils ne constituent pas une certification publique ou réglementaire.

La relation commerciale doit être équilibrée : le prestataire doit y gagner une capacité parentale différenciante, l'école un meilleur service sans migration obligatoire, le parent une expérience unifiée, et NAXA Edu une extension de son réseau et de sa distribution.

## 50.8 Modèle économique — principes de prudence

Les tarifs parentaux ACCESS/PREMIUM et la licence établissement 30/20/10 FCFA décidés précédemment ne sont pas modifiés par cet addendum.

Aucun supplément ne peut être facturé automatiquement à un parent du seul fait que les informations de son enfant proviennent d'un logiciel tiers. L'accès aux fonctions essentielles doit rester conforme au principe ACCESS gratuit.

En revanche, les frais éventuels liés au connecteur, au volume de données, à l'hébergement additionnel, à l'assistance, à la certification ou au SLA peuvent être étudiés dans le cadre B2B, sans montant fixé à ce stade.

Ne sont pas décidés :
- qui paie les frais d'intégration : prestataire, école, groupe ou partage contractuel ;
- si les élèves d'une école connectée uniquement par un logiciel tiers entrent dans l'assiette de la licence établissement NAXA Edu ;
- si les enfants issus de prestataires tiers entrent dans le nombre d'enfants servant au calcul du PREMIUM familial ;
- si une commission ou un partage de revenus s'applique entre NAXA Edu et le prestataire.

Ces décisions sont isolées dans l'arbitrage A-037. Aucune règle de facturation ne doit être codée sur la base d'une hypothèse.

## 50.9 Déploiement progressif sans pilote public

Le développement et la validation peuvent avancer par étapes internes sans ouvrir une version incomplète au public :

- **Étape 1 — Socle standard :** modèle canonique, contrats API, authentification, scopes, sandbox, journaux et données fictives.
- **Étape 2 — Connecteur de référence :** intégrer un logiciel tiers représentatif sur des données de test, documenter les correspondances et vérifier les droits.
- **Étape 3 — Certification :** tester sécurité, isolation, synchronisation, incidents, volume, provenance et expérience parentale avant toute production.
- **Étape 4 — Activation contractuelle :** ouvrir les connexions des établissements qui ont donné leur autorisation et achevé leurs contrôles.
- **Étape 5 — Extension du réseau :** réutiliser le même modèle pour les prestataires supplémentaires, avec adaptateurs dédiés et tests de non-régression.

La validation interne d'un connecteur n'est pas un pilote public. La règle de lancement direct reste applicable : aucun périmètre ne s'ouvre à des utilisateurs réels avant sa recette et les gates de conformité.

## 50.10 Indicateurs de pilotage de CONNECT

L'administration doit pouvoir suivre :
- nombre de prestataires enregistrés, testés, certifiés et actifs ;
- nombre d'établissements autorisés et connectés par prestataire ;
- nombre de comptes parent ayant terminé l'association ;
- nombre d'enfants associés avec un lien vérifié ;
- taux de synchronisation réussie, en retard et en échec ;
- délai entre émission à la source et visibilité parentale ;
- taux d'erreurs de mapping et de rapprochement ;
- nombre de doublons ou conflits d'identité détectés ;
- incidents de sécurité, révocations et temps de résolution ;
- disponibilité des API et respect des engagements SLA ;
- usage réel des vues parentales connectées et rétention des familles.

Les indicateurs ne doivent pas inclure un classement des enfants ni permettre un profilage non justifié. Les comparaisons de prestataires portent sur la qualité technique du service, pas sur des données nominatives d'élèves.

## 50.11 Critères de qualité stratégique

Le programme sera considéré comme correctement conçu si :
1. un parent peut suivre plusieurs enfants issus de plusieurs logiciels scolaires dans une seule application ;
2. le prestataire n'a pas à céder son logiciel ni à fusionner sa base dans NAXA Edu ;
3. l'école garde le contrôle des catégories de données qu'elle autorise à partager ;
4. chaque donnée conserve sa provenance, son état de publication et sa fraîcheur ;
5. les parents ne reçoivent pas d'informations d'enfants auxquels ils ne sont pas rattachés ;
6. un incident chez un fournisseur n'expose pas les données d'autres fournisseurs ;
7. un connecteur peut être suspendu ou remplacé sans casser le compte familial ni effacer les historiques qui doivent légalement être conservés ;
8. les coûts, responsabilités et règles de facturation sont définis avant contrat ;
9. l'expérience parentale demeure simple malgré l'hétérogénéité des sources ;
10. les fonctions essentielles restent conformes au principe ACCESS et aucune évolution tarifaire n'est appliquée sans validation.

## 50.12 Conclusion de cadrage

NAXA Edu ne doit pas être pensé uniquement comme un logiciel de gestion pour les établissements qui deviennent clients directs. Avec NAXA Edu CONNECT, il peut devenir une infrastructure de services parentaux qui relie plusieurs logiciels scolaires. NAXA Edu SCHOOL reste une offre ERP complète ; NAXA Edu FAMILY devient la porte d'entrée quotidienne des familles ; NAXA Edu CONNECT relie les systèmes qui, autrement, resteraient cloisonnés.

Cette architecture crée un chemin d'adoption progressif : commencer par rendre visibles les informations scolaires autorisées, gagner la confiance des établissements et des familles, puis proposer les autres services de l'écosystème lorsque leur valeur est démontrée. Elle évite d'exiger une migration immédiate tout en donnant à NAXA Edu une place transversale dans la vie scolaire des familles.

**Fin de l'addendum NAXA Edu V3.0.5.**


---

# 51. ADDENDUM V3.0.6 — AUDIT DE CAPITALISATION NAXA / FAMILLE-NAXA

**Contrôle du 29 novembre 2026.** Audit documentaire ciblé et inventaire des chemins de code ; recommandations techniques, sans certification de NAXA Edu ni extension du périmètre métier. Décision du porteur : privilégier la récupération des actifs existants avant de reconstruire un module.

## 51.1 Périmètre et méthode

Inventaire récursif non tronqué des arbres main observés : NAXA (2 485 fichiers) et FAMILLE-NAXA (6 086 fichiers). Sept branches actives de réalisation ont aussi été inventoriées, aux commits listés en 51.4. Les cahiers Markdown, audits, continuités, registres et contrats prioritaires identifiés ont été examinés pour leurs sections pertinentes. Les chemins de code et tests sont des indices d'existence, non des preuves de compatibilité ou de qualification générale.

Limites : les PDF historiques et archives binaires JOBLY ont été repérés mais non relus intégralement ; JOBLY est étudié via la capitalisation documentaire de la Famille. Tous les autres documents et branches historiques n'ont pas été lus intégralement. Le README packages ne prouve pas que les packages partagés soient déjà implémentés. Le README NAXA Edu ne prouve pas une implémentation métier opérationnelle. Aucun test, contrôle des logs CI ou essai matériel nouveau n'a été effectué durant cet audit.

- **Q** : preuve de qualification ciblée rapportée dans la documentation pour au moins un sous-parcours du donneur, avec réserves ; ne qualifie ni toute la ligne ni NAXA Edu.
- **C** : code, contrat candidat ou modèle d'intégration repéré ; dépendances et recette propre à vérifier.
- **P** : patron documentaire ou inspiration ; reprise de code non établie.

Portage = extraction/adaptation d'un composant ; intégration = consommation d'un service par contrat et droits ; adaptation = réemploi d'un patron avec construction de la logique scolaire. Les statuts Q/C/P ne sont pas des statuts de réalisation Campus.

## 51.2 Matrice de réemploi

50 regroupements fonctionnels du cahier existant : 15 lignes Q, 25 C et 10 P. Les identifiants R ci-dessous servent à tracer le réemploi, pas à créer de nouveaux modules ni à mesurer un pourcentage d'avancement.

| ID | Module NAXA Edu | Chapitres | Sources | Niveau | Mode | Actif candidat | Adaptation scolaire obligatoire |
|---|---|---|---|---|---|---|---|
| R01 | Identité, connexion, récupération, sessions et appareils | 2,10,26–27 | S1,S2,S9,S10 | Q | Portage | Auth interne, vault, reprise session, révocation, PIN/biométrie locale | Compte autonome Campus et lien tuteur vérifié ; aucune dépendance Google ou OTP e-mail importée |
| R02 | Organisations, écoles, promoteurs et multisite | 2–3 | S1,S2,S8,S9,S12 | Q | Portage | Organisations, sites, affectations, consolidation | Année scolaire, campus et droits promoteur distincts du dossier individuel |
| R03 | RBAC, RLS, invitations et délégations | 2,25–27 | S1,S2,S8,S9,S12 | Q | Portage | Affectations, garde serveur, contexte actif | Rôles scolaires, refus inter-école et inter-enfant |
| R04 | Administration centrale NAXA | 1–2,25–27 | S1,S3,S8,S9 | C | Intégration | Console, cycle de compte, support par application | Provisionnement Campus, autorisations distinctes ; aucune lecture générale des dossiers de mineurs |
| R05 | Profil, langues et accessibilité | 4,10,28 | S8,S9,S12 | C | Portage | Composants profil, connexion, ressources linguistiques | Vocabulaire scolaire FR/EN, autres langues selon cahier, identité visuelle Campus |
| R06 | Synchronisation, outbox et conflits | 27–29 | S4,S8,S9,S11,S12,S13 | C | Portage | Files locales, idempotence, reprise, bail de session | Conflits notes, événements scolaires et réévaluation des droits à chaque sync |
| R07 | Notifications et préférences | 9–15,27 | S3,S5,S8,S9,S11 | C | Portage | Inbox, outbox, préférences, mécanismes FCM | Destinataires par enfant ; contenu verrouillé minimal et push réel à qualifier |
| R08 | FAQ, Livechat, tickets et escalade | 1–2,27 | S3,S9,S10 | C | Intégration | Tickets, threads, pièces, statuts et file agent | Support Campus relié à NAXA ; accès exceptionnel tracé |
| R09 | Audit, documents et preuve d'intégrité | 25–29,40 | S2,S6,S10,S12 | C | Portage | Journal, versions, références, export, conservation | Provenance et rectification scolaire, pas de signature qualifiée présumée |
| R10 | Abonnements et entitlements | 23–24,47–48 | S7,S9,S13,S19,S20 | C | Portage | Plans, états, expiration, droits et paiement | 30/20/10 marginal, minimum existant et PREMIUM familial ; pas de tarifs donneurs |
| R11 | Parrainage et affiliation | 18.6,23.5 | S9,S11,S12,S19 | C | Portage | Codes, QR, attribution et anti-fraude | A-008 ouvert ; aucun accès dossier mineur via parrainage |
| R12 | SMART ENROLL : dossier et formulaire | 5–6 | S2,S12,S17 | C | Adaptation | Formulaires, pièces, invitations et workflow | Inscription/réinscription, matricule, garde, admission et dédoublonnage scolaires |
| R13 | Carte scolaire et jetons QR | 6,11 | S10,S12,S19 | Q | Adaptation | Jeton court, révocation, validation et journal | Badge enfant, contrôle visuel, aucune donnée sensible en clair |
| R14 | Bordereaux et facturation scolaire | 7,20,24 | S6,S7,S11,S12 | Q | Adaptation | Factures, échéances, pièces, imputations, reçus | Frais par élève/rubrique, exonération, circuits officiels distincts |
| R15 | Preuves SMS et rapprochement | 7,24 | S7,S12,S15 | C | Portage | Parser, identifiants, sources, file d'exceptions | Aucun PIN/OTP, capture non suffisante, canaux et permissions autorisés |
| R16 | Caisse, clôture, recettes, dépenses | 7,20,24 | S1,S6,S11,S12,S13 | Q | Portage | Sessions, encaissement, décompte, écart, extourne | Imputation par élève/rubrique, séparation caisse/économat |
| R17 | Recouvrement, relances et échéanciers | 7,20,24 | S6,S12,S17 | Q | Adaptation | Créances, échéancier, relances et historique | Frais scolaires, notification tuteur autorisé, aucun affichage public d'impayés |
| R18 | Comptabilité et trésorerie | 20,24 | S6,S12 | Q | Portage | Journaux, rapports, pièces, rapprochement et droits | Plan comptable scolaire validé, fonds APE séparé, fiscalité non inventée |
| R19 | Stocks, achats, inventaires, fournisseurs | 16,20 | S1,S11,S12 | Q | Portage | Catalogue, réception, lots, mouvements, commandes | Stocks scolaires/cantine/bibliothèque distincts et unités adaptées |
| R20 | RH, contrats, congés, planning | 20 | S9,S11,S12 | Q | Adaptation | Affectations staff, congés, approbations et planning | Affectations enseignant/matière/classe et horaires scolaires |
| R21 | Paie et obligations CNPS | 20.2 | S6,S11,S12 | P | Adaptation | Patrons primes, avances et approbations | Moteur paie et règles sociales scolaires à construire et valider |
| R22 | Pointage du personnel | 20 | S9,S10,S11 | Q | Intégration/portage | QR de vacation, GPS ponctuel et bilan | Adultes uniquement, aucun GPS permanent ; pointage élève distinct |
| R23 | Portail élèves et visiteurs | 11,13 | S10 | Q | Adaptation | Codes visiteurs, révocation, entrée/sortie et journal | Badge enfant, contrôle visuel, tuteur habilité, offline et exceptions scolaires |
| R24 | SAFE REUNIFICATION | 11,47.9 | S10,S14 | C | Adaptation | Chaînes d'événements, QR, états et preuve de remise | Montée/descente, retrait par personne autorisée, cohérence de prise en charge |
| R25 | Caméras et surveillance | 12 | S10,S21 | C | Intégration | ONVIF/RTSP, équipements, flux, revue, journal | Contrat Security, zones licites, pas de flux parent, matériel à qualifier |
| R26 | IA événements dangereux et incidents | 12–13 | S10,S21 | C | Intégration | Détection d'événements, revue, alertes et preuve | Pas de reconnaissance faciale, profilage ou sanction automatique |
| R27 | Transport et GPS bus | 16.2,47.10 | S10,S11 | C | Intégration | GPS véhicule, trajet, géozones, dernière position | Visible pendant trajet autorisé et après montée de l'enfant ; jamais GPS individuel |
| R28 | Infirmerie et urgences | 13.3–13.5 | S1,S10 | P | Adaptation | Patron dossier restreint, incident, notification | Dossier santé scolaire propre ; aucun accès aux données santé NAXA par défaut |
| R29 | Cantine : menus et production | 16.1,47.11 | S11,S13 | C | Portage | Menus, recettes, ingrédients, production et pertes | Portions scolaires, allergènes, menu publié la veille ; pas de bar |
| R30 | Cantine : commandes, repas, caisse | 16.1 | S11,S12 | Q | Adaptation | Commande, préparation, encaissement et stock | Bénéficiaires élèves, présence, abonnement repas et caisse école |
| R31 | Boutique et fournitures | 16.3 | S12,S11 | Q | Portage | Catalogue, caisse multi-opérateur et stock | Comptes et frais scolaires séparés des ventes |
| R32 | Bibliothèque physique | 16.4 | S12,S17 | P | Adaptation | Patrons catalogue, exemplaires, retours et échéances | Prêts, délais, disponibilité, droits élève ; ne pas assimiler prêt et vente |
| R33 | Internat et occupation | 16.5 | S16,S17 | P | Adaptation | Unités, occupation, disponibilité, affectations | Lits, dortoirs, pensionnaires et supervision ; aucun prix hôtelier |
| R34 | Patrimoine et maintenance | 16.6 | S17,S9 | P | Intégration/adaptation | Sites, tickets, devis, ordres, travaux, justificatifs | Bâtiments/équipements scolaires et mandat prestataire restreint |
| R35 | COMMUNITY et annonces | 14,47.11–47.12 | S18,S9,S19 | C | Adaptation | Fil, groupes, publications et modération candidate | Communautés séparées, parents vérifiés, protection des identités de mineurs |
| R36 | Messagerie et appels parent-école | 15,39 | S3,S18,S9 | C | Intégration/portage | Threads, pièces, lecture, appels et sessions | Droits par enfant et rôle ; média réel et confidentialité à qualifier |
| R37 | Agenda, rendez-vous, convocations | 15,38–39,41 | S9,S18 | C | Adaptation | Agenda, invitation, confirmation, report, rappels | Convocations confidentielles et rendez-vous de visite distincts de l'admission |
| R38 | Visioconférences APEE et école | 38–39 | S18 | C | Intégration | Salles, invités, présence, lobby et permissions | Réunions cloisonnées ; enregistrement désactivé par défaut, média réel à qualifier |
| R39 | PV, résolutions et votes APEE | 38,47.12 | S18,S19 | C | Adaptation | Minutes, votes, tâches, versions et validations | Mandats, quorum/statuts à valider et accès confidentiel |
| R40 | Compte APEE, adhésion et cotisations | 38 | S19 | P | Adaptation | Organisations, mandats, membres, contributions, reçus | Fonds séparés, pas de tours, prêts ou pénalités tontine |
| R41 | Fonds scolaire et transparence | 23.4,38.6,47.12 | S19,S6,S17 | P | Adaptation | Registre contributions, pièces et projets | Partage 80/20 à arbitrer, données agrégées |
| R42 | SCHOOL FINDER et campagnes | 19,41 | S1,S17,S20 | C | Adaptation | Annuaire, marketplace, filtres, cartes et contacts | Fiches vérifiées, offres datées, recherche privée, pas de classement payé |
| R43 | OPPORTUNITIES et partenaires | 18 | S19,S20,S17 | P | Adaptation | Dossier partenaire, annonce, durée et modération | Autorisation tuteur, vérification offre et tarifs ouverts |
| R44 | KNOWLEDGE : catalogue et recherche | 17 | S1,S20 | P | Adaptation | Patrons catalogue, médias, recherche, favoris et sources | Corpus pédagogique et licences à constituer ; pas de copie catalogue médicaments |
| R45 | SKILL PASSPORT : compétences | 47.6 | S20 | P | Adaptation | Patron compétences, preuves et parcours JOBLY | Émetteur scolaire, statut attesté, portabilité et rectification |
| R46 | IA familiale, briefs et pilotage | 21–22,47.13 | S6,S9,S11,S18 | C | Portage | Agrégats, requêtes, rapports et assistance IA | Données scolaires autorisées, sources, pas de décision autonome ni profilage |
| R47 | Tableaux de bord et exports | 22,47.12–47.13 | S6,S9,S11,S12 | Q | Portage | BI par rôle/site, filtres, exports et agrégats | Indicateurs scolaires, cohorte comparable, séparation finance/pédagogie |
| R48 | FAMILY COMMAND CENTER | 10,47.8 | S2,S9,S18 | C | Adaptation | Sélecteur contexte, calendrier et notifications | Multi-enfants/multi-écoles, droits par tuteur et conflits d'agenda |
| R49 | CONNECT : passerelle et partenaires | 30,49–50 | S8,S9,S13,S17 | C | Adaptation | Contrats inter-app, client API, scopes, tests de passerelle | Modèle canonique éducatif, mapping, vérification tuteur, provenance, révocation |
| R50 | Android, Web/PWA et banc de recette | 27–28,31–32 | S8,S9,S10,S11,S12,S13,S18,S22 | C | Portage | Kotlin/Compose, tests natifs, Chromium/Playwright, SQL/RLS et workflows | Fixtures Campus synthétiques, interfaces distinctes et aucun déploiement |

## 51.3 Douze blocs scolaires spécifiques

Ces blocs recoupent les lignes R : certaines fondations sont récupérables, mais la logique scolaire reste à construire ou qualifier spécifiquement. Ne pas additionner les deux tableaux pour calculer une progression.

| ID | Chapitres | Bloc spécifique | Travail indispensable |
|---|---|---|---|
| EDU-01 | 4,8 | Structure pédagogique et programmes officiels | Référentiels, cycles, niveaux, calendriers et coefficients |
| EDU-02 | 5–6,19,40 | Admission, réinscription, transfert, matricule | Règles MINESEC/CarteScolaire, identités et autorisations |
| EDU-03 | 8,47.5 | TEACHER SPACE et LEARNING CONTINUITY | Affectation enseignant, cours prévu/réel, remplacement, rattrapage |
| EDU-04 | 9 | SMART GRADING | Copies QR, extraction, barèmes, validation humaine et publication |
| EDU-05 | 9,47.1 | Bulletin vivant et officiel | Moteur scolaire de calcul, coefficients, clôture et diffusion |
| EDU-06 | 22,47.2 | ACADEMIC RADAR | Classements provisoires, cohortes, ex æquo et confidentialité |
| EDU-07 | 10–11,47.8–47.9 | Identité élève et droits tuteur | Vérification, garde, retrait autorisé et révocation |
| EDU-08 | 40,47.6 | Livret unique et passeport compétences | Émetteur, versions, transfert, rectification et conservation |
| EDU-09 | 17,47.7 | KNOWLEDGE et LEARNING RECOVERY | Corpus sous licence, progression et remédiation validée |
| EDU-10 | 23–24,48 | Tarification et comptage Campus | 30/20/10, minimum existant, ACCESS/PREMIUM, A-005/A-037 ouverts |
| EDU-11 | 49–50 | CONNECT : sémantique scolaire | Modèle canonique, notes/bulletins, identité, provenance et fraîcheur |
| EDU-12 | 12–16,25 | Protection des mineurs et conformité | Gates juridiques, santé, discipline, vidéo et validation humaine |

## 51.4 Registre des sources consultées

Points main observés : NAXA `c340b905fbb29ba412ad95b132cf91371f79605f`, FAMILLE-NAXA `bed0ddfc6041c9fae11d6f06a937a915a80dfd32`. Les liens main restent mobiles ; les branches candidates sont référencées à leur commit relevé. Avant extraction, figer le SHA du fichier et vérifier licence/dépendances.

| ID | Source | Usage |
|---|---|---|
| S1 | [FONCTIONNALITES_VALIDEES.md](https://github.com/audreymendomo23-netizen/NAXA/blob/main/FONCTIONNALITES_VALIDEES.md) — NAXA | Registre métier NAXA |
| S2 | [IDENTITE_UNIQUE_CUMUL_ESPACES_SPEC_E2E.md](https://github.com/audreymendomo23-netizen/NAXA/blob/main/docs/IDENTITE_UNIQUE_CUMUL_ESPACES_SPEC_E2E.md) — NAXA | Identité, affectations et Replay |
| S3 | [ASSISTANCE_CLIENT_NAXA.md](https://github.com/audreymendomo23-netizen/NAXA/blob/main/docs/ASSISTANCE_CLIENT_NAXA.md) — NAXA | Support, FAQ, Livechat, appels |
| S4 | [PROMPT_0_5_HORS_CONNEXION_SYNCHRONISATION.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/main/docs/architecture-360/PROMPT_0_5_HORS_CONNEXION_SYNCHRONISATION.md) — FAMILLE-NAXA | Cadrage offline commun |
| S5 | [PROMPT_0_6_NOTIFICATIONS.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/main/docs/architecture-360/PROMPT_0_6_NOTIFICATIONS.md) — FAMILLE-NAXA | Notifications et limites |
| S6 | [CAHIER_DES_CHARGES_COMPTE_COMPTABLE.md](https://github.com/audreymendomo23-netizen/NAXA/blob/main/docs/CAHIER_DES_CHARGES_COMPTE_COMPTABLE.md) — NAXA | Comptabilité et autorisations |
| S7 | [ARCHITECTURE_PAIEMENT_PILOTE.md](https://github.com/audreymendomo23-netizen/NAXA/blob/main/docs/ARCHITECTURE_PAIEMENT_PILOTE.md) — NAXA | Paiement et rapprochement |
| S8 | [AUDIT_GLOBAL_SOURCES_NAXA_FAMILLE_ET_PRIORISATION_2026-11-20.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/main/docs/audits/AUDIT_GLOBAL_SOURCES_NAXA_FAMILLE_ET_PRIORISATION_2026-11-20.md) — FAMILLE-NAXA | Audit transversal |
| S9 | [NAXA_SERVICES_CONTINUITY_2026-11-21.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/6273833395a4e428b91f24d18f0058b25aed1c85/docs/naxa-services/NAXA_SERVICES_CONTINUITY_2026-11-21.md) — FAMILLE-NAXA | SERVICES, périmètre gelé et réserves |
| S10 | [NAXA_SECURITY_CONTINUITE_2026-11-22.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/59badbe48f9d125db3d8e130cc881546b5f25bd5/docs/naxa-security/NAXA_SECURITY_CONTINUITE_2026-11-22.md) — FAMILLE-NAXA | Security, QR, présence, visiteurs et réserves |
| S11 | [CONTINUITE_ZIPPLE.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/e27e9e5a9b56fe507f1daa900e750daf8a1dc8fe/docs/apps/zipple/CONTINUITE_ZIPPLE.md) — FAMILLE-NAXA | ZIPPLE, RH, caisse, commande, CRM |
| S12 | [BOOTIK_CONTINUITE.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/bd14ed67fd18d5593b5a30903af548ad26f0dc1b/docs/BOOTIK_CONTINUITE.md) — FAMILLE-NAXA | BOOTIK, finance, stock et qualification ciblée |
| S13 | [GRILLAD_CONTINUITE.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/71dd4a1d41a6578810a99ef6965b260df7125fdb/docs/grillad/GRILLAD_CONTINUITE.md) — FAMILLE-NAXA | GRILLAD, caisse, offline et intégrations |
| S14 | [NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/main/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md) — FAMILLE-NAXA | Périmètre sécurité, QR et GPS |
| S15 | [01-kiosko-360.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/main/7%20famille%20naxa/01-cahiers-des-charges/01-kiosko-360.md) — FAMILLE-NAXA | KIOSKO, SMS et transactions |
| S16 | [07-naxa-hotel.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/main/7%20famille%20naxa/01-cahiers-des-charges/07-naxa-hotel.md) — FAMILLE-NAXA | Internat : modèle occupation et unités |
| S17 | [LOYABLE_CONTINUITE.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/aef84de3c9ec1471315e0a08de9ea2f3965e9241/docs/loyable/LOYABLE_CONTINUITE.md) — FAMILLE-NAXA | Patrimoine et interconnexion |
| S18 | [12-widemeet.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/c426ecda12f4eef13e3043969fedea990296275e/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md) — FAMILLE-NAXA | Réunions, votes, minutes, confidentialité |
| S19 | [COTIZ_360_V2_1.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/main/docs/cahiers-des-charges/COTIZ_360_V2_1.md) — FAMILLE-NAXA | Associations et cotisations |
| S20 | [CONTINUITE.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/main/docs/CONTINUITE.md) — FAMILLE-NAXA | Capitalisation JOBLY : référence indirecte |
| S21 | [AUDIT_FAISABILITE_360_NAXA_SECURITE_INTELLIGENTE_2026-11-07.md](https://github.com/audreymendomo23-netizen/NAXA/blob/main/docs/security/AUDIT_FAISABILITE_360_NAXA_SECURITE_INTELLIGENTE_2026-11-07.md) — NAXA | Vidéo, IA et limites matérielles |
| S22 | [RECETTES_E2E_BULK_TRANSVERSALES_GO_LIVE.md](https://github.com/audreymendomo23-netizen/NAXA/blob/main/docs/recettes/RECETTES_E2E_BULK_TRANSVERSALES_GO_LIVE.md) — NAXA | Catalogue E2E et niveaux de preuve |

Références complémentaires examinées :
- [docs/architecture/RAPPORTS_BI_IA_NAXA.md](https://github.com/audreymendomo23-netizen/NAXA/blob/main/docs/architecture/RAPPORTS_BI_IA_NAXA.md) — NAXA.
- [STATUT.md](https://github.com/audreymendomo23-netizen/NAXA/blob/main/STATUT.md) — NAXA.
- [NAXA_Cahier_des_charges-1.md](https://github.com/audreymendomo23-netizen/NAXA/blob/main/NAXA_Cahier_des_charges-1.md) — NAXA.
- [docs/ARCHITECTURE_CIBLE.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/main/docs/ARCHITECTURE_CIBLE.md) — FAMILLE-NAXA.
- [docs/architecture-360/DECISION_AUTHENTIFICATION_INTERNE_SANS_OTP_EMAIL.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/main/docs/architecture-360/DECISION_AUTHENTIFICATION_INTERNE_SANS_OTP_EMAIL.md) — FAMILLE-NAXA.
- [docs/architecture-360/PROMPT_0_2_SCHEMA_DONNEES_COMMUN.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/main/docs/architecture-360/PROMPT_0_2_SCHEMA_DONNEES_COMMUN.md) — FAMILLE-NAXA.
- [docs/architecture-360/PROMPT_0_3_SECURITE_RLS.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/main/docs/architecture-360/PROMPT_0_3_SECURITE_RLS.md) — FAMILLE-NAXA.
- [docs/cahiers-des-charges/ZIPPLE_V2_0.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/main/docs/cahiers-des-charges/ZIPPLE_V2_0.md) — FAMILLE-NAXA.
- [docs/cahiers-des-charges/GRILLAD_V1_5.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/main/docs/cahiers-des-charges/GRILLAD_V1_5.md) — FAMILLE-NAXA.
- [docs/loyable/LOYABLE_CAHIER_DES_CHARGES_CENTRE_MAINTENANCE_INTERCONNEXION.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/main/docs/loyable/LOYABLE_CAHIER_DES_CHARGES_CENTRE_MAINTENANCE_INTERCONNEXION.md) — FAMILLE-NAXA.
- [7 famille naxa/01-cahiers-des-charges/02-bootik.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/main/7%20famille%20naxa/01-cahiers-des-charges/02-bootik.md) — FAMILLE-NAXA.
- [7 famille naxa/01-cahiers-des-charges/03-zipple.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/main/7%20famille%20naxa/01-cahiers-des-charges/03-zipple.md) — FAMILLE-NAXA.
- [7 famille naxa/01-cahiers-des-charges/04-naxa-services.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/main/7%20famille%20naxa/01-cahiers-des-charges/04-naxa-services.md) — FAMILLE-NAXA.
- [7 famille naxa/01-cahiers-des-charges/05-cotiz.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/main/7%20famille%20naxa/01-cahiers-des-charges/05-cotiz.md) — FAMILLE-NAXA.
- [7 famille naxa/01-cahiers-des-charges/06-loyable.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/main/7%20famille%20naxa/01-cahiers-des-charges/06-loyable.md) — FAMILLE-NAXA.
- [jobly/README.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/main/jobly/README.md) — FAMILLE-NAXA.
- [packages/README.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/main/packages/README.md) — FAMILLE-NAXA.
- [apps/campus237/README.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/main/apps/campus237/README.md) — FAMILLE-NAXA.
- [docs/widemeet/CONTINUITE_INTEGRATION_B1_B6.md](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/c426ecda12f4eef13e3043969fedea990296275e/docs/widemeet/CONTINUITE_INTEGRATION_B1_B6.md) — FAMILLE-NAXA.

Indices de code repérés dans les arbres Git (existence du chemin uniquement) :
- NAXA : `android/app/src/main/java/cm/naxa/app/NativeSupportRepository.kt`, `NativeSupportRtcClient.kt`, `NativeNotificationsRepository.kt` (même dossier) et `android/payment-companion/app/src/main/java/cm/naxa/paymentcompanion/PaymentNotificationSourceClassifier.kt`.
- SERVICES : `apps/android/naxa-services/src/main/java/cm/naxa/naxaservices/auth/SessionVault.kt`, `AuthApi.kt`, `OfflineSessionPolicy.kt` (même dossier), `apps/android/naxa-services/src/main/java/cm/naxa/naxaservices/OfflineQueue.kt`.
- BOOTIK : `apps/android/bootik/src/main/java/cm/naxa/bootik/BootikCashPanel.kt`, `BootikFinancePanel.kt`, `SmsPaymentParser.kt` (même dossier), `apps/server/bootik/stock-import.mjs`.
- ZIPPLE : `apps/web/zipple/src/business/CashDeskWorkspace.tsx`, `FinanceDocuments.tsx`, `OfflineReview.tsx` (même dossier), `docs/apps/zipple/n2-n5/bulk3-offline.sql`.
- GRILLAD : `apps/android/grillad/src/main/java/cm/naxa/grillad/GrilladOfflineBatch.kt`, `GrilladCashRecount.kt`, `GrilladSupportCenter.kt` (même dossier).
- SECURITY : `apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativePresenceQr.kt`, `SecurityNativeApi.kt` (même dossier), `apps/web/naxa-security/src/PresenceQr.tsx`, `docs/naxa-security/contracts/visitor-pass-assertions.sql`.
- WideMeet : `apps/android/widemeet/src/main/java/cm/naxa/widemeet/auth/RoomGateway.kt`, `supabase/tests/drafts/widemeet_minutes.sql`, `supabase/tests/drafts/widemeet_recording.sql`.

Preuves historiques rapportées dans les continuités : NAXA POS Replay E2E 284 avec contrôle stock et clôture ; BOOTIK run 46193377285 cinq jobs réussis sur candidat 1a455291 ; ZIPPLE runs 45975561465 et 45975879038 ; SECURITY pointage QR PostgreSQL/Chromium. Les preuves matérielles, média WebRTC réel, intégrations hébergées, périmètres non testés et recettes propres Campus restent distincts. Ces identifiants ne sont pas des résultats CI fraîchement vérifiés.

## 51.5 Ordre recommandé de capitalisation

Les lots K sont des recommandations d'organisation et ne remplacent pas E0–E14.

| Lot | Périmètre | Sortie exigée |
|---|---|---|
| K0 | NAXA / SERVICES / BOOTIK : identité, RLS, sites, sessions, sync, API, admin, design et tests | Comptes Campus isolés, routes autorisées, refus inter-app et régression donneur |
| K1 | NAXA / BOOTIK / KIOSKO / ZIPPLE : caisse, paiements, comptabilité, achats, stock, RH | Élève → frais → reçu → clôture → consolidation, sans doublons |
| K2 | Noyau éducatif spécifique EDU-01 à EDU-06, en parallèle de K0/K1 | Inscription → enseignant → note diffusée → bulletin/rang → parent habilité |
| K3 | SECURITY / HOTEL / ZIPPLE / GRILLAD / LOYABLE / SERVICES : portail, bus, cantine, internat, maintenance | Qualification des parcours et des matériels distincte des simulations |
| K4 | WideMeet / COTIZ / SERVICES / NAXA : communauté, APEE, réunions, PV, agenda, support | Cloisonnement des conversations, mandats, fonds associatifs, rendez-vous et média |
| K5 | JOBLY (patrons), NAXA, SERVICES, LOYABLE, WideMeet : FAMILY, KNOWLEDGE, OPPORTUNITIES, FINDER, CONNECT et IA | Provenance, droits, catalogue autorisé, intégrations et compte familial |
| K6 | Qualification intégrée selon le cahier, tests donneurs adaptés et nouveaux tests Campus | API, SQL/RLS, Web/PWA, Android natif, réseau faible, sécurité et conformité |

## 51.6 Règles de reprise et critères de clôture

1. Pour chaque R, tenir une fiche de reprise : source, SHA, chemin/symbole, licence et dépendances, contrats, tests donneurs et limites, modifications scolaires, commit Campus et preuves.
2. Privilégier les services propriétaires existants par API lorsque possible ; extraire uniquement le générique compatible. Aucun accès direct à la base d'un prestataire CONNECT ; aucun clonage d'identité, abonnement ou registre central.
3. Préserver l'autonomie de chaque application. Backend partagé uniquement après audit de compatibilité, isolation des namespaces et migrations additives non destructives. Ne transférer ni secrets, ni dossiers réels, ni policies spécifiques pharmacie. Ne pas modifier les donneurs sans autorisation.
4. Android natif Kotlin/Compose et Web/PWA distincts, contrats communs ; pas de conversion Web vers APK présentée comme native. Reprendre les briques, adapter navigation, libellés et design Campus.
5. Contrôler côté serveur l'application, l'organisation, l'établissement, l'enfant, le tuteur, le rôle actif, la révocation, la synchronisation et le cache ; tests positifs et négatifs systématiques.
6. Couvrir doublons, concurrence, révisions, erreurs, coupures réseau, restauration, révocation et charge. Une preuve donneur ne remplace pas une recette Campus.
7. Réemployer le banc Replay/Chromium/Playwright et natif uniquement après compatibilité et autorisation, avec comptes de test et données synthétiques ; aucun dossier réel de mineur en CI.
8. Ne jamais importer tarifs, règles fiscales ou règles métier d'un donneur en contradiction avec Campus. Les tarifs 30/20/10, le minimum existant et ACCESS/PREMIUM sont préservés ; A-005, A-036 et A-037 restent ouverts.
9. Un vert exige le commit Campus, les versions de contrats/migrations, le périmètre et l'environnement réellement testés, les résultats de non-régression et les gates de conformité. Un écran, un fichier ou une simulation ne suffisent pas.
10. Cet addendum autorise uniquement la mise à jour documentaire demandée ; aucun changement applicatif, migration, lancement CI, publication APK, déploiement ou activation sensible n'en découle.

**Fin de l'addendum NAXA Edu V3.0.6.**


# 52. NAXA Edu — BOURSE AUX MANUELS SCOLAIRES ENTRE PARENTS (V3.0.7, 10 décembre 2026)

## 52.1 Décision du porteur et périmètre
🔒 Le porteur demande une marketplace d'échange de manuels au programme entre parents : livre individuel ou lot (ex. lot 5e contre lot 4e), selon état, édition et compatibilité du programme. Le module est distinct de la bibliothèque de prêt de l'établissement ; aucun transfert automatique de propriété, paiement ou publication publique. Les autres décisions V3.0.6 demeurent intactes.

## 52.2 Exigences de construction et de recette
| ID | Exigence |
|---|---|
| BMS-01 | Catalogue scolaire validé par établissement, année cible, classe, matière, titre, auteur/éditeur, édition et ISBN si disponible ; édition ancienne seulement si équivalence explicitement validée. Pas de compatibilité déduite du seul titre. |
| BMS-02 | Parent vérifié niveau 2, rattachement actif à l'établissement et droit explicite ; niveau 1, élèves, comptes révoqués et tiers exclus. Aucun nom d'enfant, matricule, téléphone ou adresse dans une annonce. |
| BMS-03 | Publier une offre de livre ou lot et rechercher classe/matière/édition ; déclarer état (neuf, très bon, bon, acceptable, abîmé), pages manquantes ou annotations ; photo facultative après filtrage des données personnelles. |
| BMS-04 | Indiquer les références recherchées ; filtrer et proposer un échange réciproque compatible, total ou partiel si les deux parties l'acceptent explicitement ; aucun prix ou équivalence monétaire présumé. |
| BMS-05 | Proposition, acceptation/refus/retrait, réservation atomique des deux lots, annulation conjointe avant remise, double confirmation de remise, historique ; protection contre concurrence, rejeu et double échange. |
| BMS-06 | Alertes privées de correspondance et d'évolution, via outbox et transport authentifié ; aucun détail d'enfant sur écran verrouillé. |
| BMS-07 | Signalement, modération, suspension d'annonce et litige ; recours selon les principes de COMMUNITY. Rendez-vous convenu par adultes, préférer un lieu public ou établissement autorisé ; messagerie privée, jamais de contact public. |
| BMS-08 | Web/PWA responsive et Android Kotlin/Compose, FR/EN et autres langues selon référentiel ; brouillon hors ligne, aucune réservation ou confirmation sans serveur, cache cloisonné et effaçable. |
| BMS-09 | Contrôle serveur, RLS, stockage photos privé, audit, rétention configurable ; tests d'accès, éditions incompatibles, états, lots, concurrence, révocation, notifications et parcours multi-écrans. |
| BMS-10 | Arbitrages à confirmer avant extension : accès ACCESS/PREMIUM (candidat ACCESS gratuit), échanges inter-écoles (par défaut même établissement), éventuelles ventes/soultes/dons, photos et frais. Aucun tarif inventé ; première version troc sans paiement, lots complets ou livres unitaires ; échange partiel multi-lots en réserve. |

## 52.3 Parcours de référence
Parent A publie le lot de 5e (références, éditions, état), recherche les manuels de 4e pour la prochaine année. Parent B publie le lot de 4e et recherche la 5e. L'application vérifie les deux listes contre le catalogue cible. Les parents consultent les états/éditions avant de proposer puis accepter. Les lots deviennent indisponibles pour les autres propositions seulement après acceptation atomique. La remise physique est confirmée par les deux adultes ; aucun paiement n'est déclenché.

## 52.4 Gouvernance
Décision fonctionnelle BMS-01 à BMS-09 à construire suivant la demande ; modalités non précisées retenues comme choix prudents de conception et non décisions commerciales figées. BMS-10 conserve les arbitrages. Qualification indépendante en laboratoire, puis intégration authentifiée et qualification Android/terrain. Mise en production soumise aux gates existants. L'ordre de développement est additif ; préserver les 258 exigences historiques et tenir un registre BMS séparé jusqu'au rapprochement.
**Fin de l'addendum V3.0.7.**


# 53. NAXA Edu BOOK EXCHANGE — EXTENSIONS COMMERCIALES ET SOLIDAIRES (V3.0.8, 11 décembre 2026)

Décision du porteur du 11/12 : implémenter les sept extensions proposées après §52. La présente décision lève les arbitrages correspondants de BMS-10, sans modifier les autres fonctions Campus.
| ID | Exigence validée |
|---|---|
| BMS-11 | Troc simple : livre ou lot contre livre ou lot, sans prix, correspondance réciproque des références, accord des deux parents. |
| BMS-12 | Troc avec compensation : montant entier positif en FCFA, sens du versement explicite, accord bilatéral sur le montant figé ; aucune collecte de fonds ni preuve de paiement automatique. |
| BMS-13 | Vente d'occasion : prix fixe déclaré en FCFA pour un livre ou un lot, demande par un parent, acceptation et réservation exclusive, remise et déclaration de règlement bilatérales. |
| BMS-14 | Don solidaire : prix zéro, demande sans contrepartie, acceptation du donateur, confidentialité des bénéficiaires et absence de classement social. |
| BMS-15 | Bourse interétablissements : opt-in de l'offre et réseau autorisé réciproquement par les établissements ; identité parentale vérifiée dans chaque école ; références de programme comparées par clé d'équivalence approuvée, jamais par titre seul. Pas d'accès aux dossiers scolaires d'une autre école. |
| BMS-16 | Alertes intelligentes : recherches enregistrées par année, références, mode, prix maximal facultatif et périmètre ; correspondance déterministe sur catalogue approuvé, déduplication, révocation et désinscription, notifications privées sans information d'élève. |
| BMS-17 | Les sept extensions sont accessibles en ACCESS gratuit, sous réserve du compte parent vérifié et des droits. Aucun abonnement Premium obligatoire, frais de transaction ou commission inventés. |

Les montants sont des accords entre adultes ; NAXA Edu ne détient pas les fonds. Un statut de remise/règlement déclaré par les deux parties n'est pas un paiement vérifié. Intégration future Orange Money/MTN MoMo seulement sur preuve serveur et contrôle de conformité, sans activation implicite. Annulation conjointe, litiges et sécurité de remise demeurent exigés. L'extension de visibilité est volontaire et limitée aux réseaux autorisés ; catalogue officiel, autorisation des écoles, modération, transport de notifications, RLS, Web authentifié et Android doivent être qualifiés avant production. Réemploi du registre des offres, réservation transactionnelle et droits parentaux du §52. Aucun déploiement autorisé par la seule construction.
**Fin de l'addendum V3.0.8.**


---

# 54. ADDENDUM V3.0.9 — NAXA Edu FAMILY, CONNECT ET RELATION ÉCOLE-PARENT GRATUITE

**Décision du porteur — 22 décembre 2026.** Le présent addendum complète sans régression les chapitres 1, 2, 6, 7, 8 à 16, 23, 25 à 27, 30, 39, 47 à 51 et les précédents addenda. Il formalise deux impératifs : (i) intégrer NAXA Edu FAMILY aux ERP et autres logiciels scolaires compatibles afin de capter les informations effectivement communicables aux parents ; (ii) donner gratuitement aux établissements toutes les fonctions de connexion et de relation école-parent, même s'ils ne souscrivent pas à NAXA Edu SCHOOL et même s'ils utilisent un ERP concurrent. Ne pas confondre décision produit, construction et qualification effective.

## 54.1 Architecture commerciale et fonctionnelle

- **NAXA Edu COMMUNICATION (nom fonctionnel)** : accès établissement gratuit, indépendant de toute licence ERP. Il permet l'identification de l'école et des personnes habilitées, la gestion minimale des liens élèves/tuteurs/classes/enseignants nécessaire à la communication, la publication, l'échange, la notification et le suivi des communications. Aucune souscription SCHOOL, frais par enseignant, frais par parent, paiement de licence ni migration du système concurrent ne conditionne ces parcours. Pas de plafond artificiel de fonctionnalités relationnelles imposé pour convertir une école vers SCHOOL.
- **NAXA Edu SCHOOL** : ERP complet payant selon le barème déjà validé au chapitre 48 ; gestion interne administrative, pédagogique, financière, comptable, achats, stocks, RH, paie, pilotage et opérations avancées. Les sorties communicables issues de ces opérations sont gratuitement accessibles dans COMMUNICATION et FAMILY ; le fait de publier une note, un bulletin ou une information financière ne donne pas gratuitement accès à la gestion interne complète qui produit cette donnée. Ne pas modifier les taux existants ni intégrer une facturation fictive.
- **NAXA Edu FAMILY ACCESS** : gratuit pour tout parent/tuteur vérifié, y compris lorsque son école n'est pas cliente SCHOOL, avec la même lisibilité et les mêmes droits que pour un enfant issu de SCHOOL.
- **NAXA Edu FAMILY PREMIUM** : facultatif ; conserver les tarifs et services avancés validés au chapitre 48 (assistant, synthèses, analyses et recommandations personnelles, etc.). Aucun droit de garde, lien parent-enfant, message, document scolaire communicable, alerte de sécurité ni information essentielle ne doit être conditionné à Premium.
- **NAXA Edu CONNECT** : infrastructure d'interopérabilité B2B existante (§49–50), commune à SCHOOL et COMMUNICATION. L'école doit pouvoir utiliser COMMUNICATION sans connecteur en saisissant ou important légalement les seules informations à communiquer. Un ERP tiers reste la source maître de ses données ; NAXA Edu ne le remplace pas. Les modalités contractuelles et économiques des connecteurs sont à définir séparément sans rendre payantes les fonctionnalités relationnelles de base. Ne pas imposer un fournisseur d'ERP, un remplacement ou une API payante.

La valeur commerciale est l'adoption de FAMILY par les parents, que l'école utilise ou non NAXA Edu SCHOOL. Les inscriptions gratuites et les abonnements ERP effectivement payés sont des KPI distincts ; ne pas comptabiliser une école gratuite comme chiffre d'affaires ERP.

## 54.2 Registre exhaustif des informations communicables à la famille

L'espace COMMUNICATION dispose, pour chaque information communicable ci-dessous, d'une interface établissement permettant selon les droits de la saisir, la publier, la corriger, la retirer ou la recevoir d'un ERP connecté ; FAMILY dispose de son parcours de consultation, notification et réponse/justification le cas échéant. Réutiliser les domaines déjà définis, ne pas les dupliquer. Une information absente de la source n'est ni inventée ni présentée comme nulle, à jour ou validée ; afficher disponibilité et dernière actualisation.

| Domaine | Informations et actions gratuites école-parent |
|---|---|
| Identité et accès | Profil de l'établissement, identité scolaire minimale de l'enfant, classe, année, contacts institutionnels, lien vérifié tuteur/enfant, invitations, révocations, changement d'école, fratries et multi-écoles ; règlement intérieur, consultation et accusé de lecture des versions. |
| Sécurité et présence | Arrivée/sortie horodatées, présence en classe, absences/retards, motif communicable, justification, personne autorisée à récupérer l'enfant, sortie anticipée, confirmation de remise et responsable habilité ; transport, montée/descente, retard et perturbations selon disponibilité ; accident/incident, harcèlement ou vol, alerte et suivi privé autorisé. |
| Scolarité | Enseignants réellement affectés à l'enfant avec matière, emploi du temps et changements, devoirs et leçons, devoir rendu/manquant, contrôles, examens, notes par matière/évaluation/période, moyennes, progression, rang de son enfant sans tableau nominatif tiers, appréciations, bulletin, orientation et recommandations validées par l'enseignant. |
| Comportement et développement | Observation factuelle de participation, efforts, comportement, signes de mal-être signalés par une personne habilitée (sans diagnostic automatique), sanctions motivées et recours, félicitations, encouragements, compétences et talents, activités extrascolaires, projets et orientation. Ne jamais attribuer des étiquettes définitives, scores de personnalité ou révéler l'identité d'autres mineurs sans droit. |
| Santé et cantine | Avis de passage à l'infirmerie, motif/action et contact du responsable uniquement dans le périmètre autorisé, incident et urgence, notification au tuteur, repas/cantine et restrictions nécessaires. Les dossiers de santé détaillés, traitements et données médicales restent cloisonnés ; communiquer uniquement ce qui est légitimement nécessaire. |
| Vie administrative | Règlement intérieur et circulaires, convocations avec motif communicable, dates, lieu ou lien autorisé, accusé, rendez-vous, replanification ; bulletin, certificat de scolarité, autorisation à signer, frais, échéances, montant payé/reste et reçus officiels ou internes clairement distingués ; demandes et retour d'état. |
| Échanges | Annuaire des enseignants de son enfant et messagerie directe parent-enseignant/professeur principal/surveillant/direction/secrétariat selon affectation et rôle ; réponses, accusés, horaires, historiques, pièces autorisées, signalements et modération ; diffusion ciblée par établissement/classe/groupe autorisé ; babillard (annonces épinglées, calendrier, changements, documents, rappels). Pas de groupe WhatsApp obligatoire ni de partage de téléphone privé. |
| Actualités publiques | Fil distinct « Informations officielles », administré par NAXA, relayant textes et communiqués authentifiés du ministère, dates, organismes, source officielle et corrections ; ne jamais laisser croire à une publication officielle de NAXA au nom de l'État. |

Les fonctions de connexion et de communication école-parent couvrent aussi les annonces, convocations, alertes, transmissions de documents, réponse, échanges et états de rendez-vous déjà prévus au cahier. Les notifications applicatives restent disponibles gratuitement. Tout canal externe potentiellement payant (SMS, appel téléphonique, relais ou prestataire tiers) est strictement optionnel et soumis à autorisation et à coût connu ; aucun déclenchement payant automatique ni dégradation de la communication native gratuite. Préserver la distinction entre communication gratuite d'un état ou document et mécanisme ERP de génération, validation ou comptabilisation de cet état.

## 54.3 Un parcours événements avant / pendant / après

L'établissement publie une fiche événement réutilisable, sans licence ERP, et le parent voit exclusivement le rôle et le suivi de ses enfants. Types : FENASCO, interclasses et entraînement, compétitions académiques (dictée, maths, génie en herbe, sciences, informatique, débats, art oratoire), sortie/visite/excursion, kermesse/journée culturelle/portes ouvertes, 11 février, 20 mai, cérémonies, diplômes, fêtes, deuils et visites officielles. Le modèle s'adapte, sans demander des champs non pertinents.

- Avant : invitation, participation/sélection, caractère obligatoire ou facultatif, rôle (équipe, titulaire/remplaçant, carré, position, prestation, prix), préparation/répétition, date/heure/lieu de rassemblement, activité, transport, dépôt et récupération, encadreur et contact professionnel, matériel/tenue, repas/eau, coût et échéance, autorisation/délégation à signer, hébergement/encadrement et rattrapage des cours si concernés.
- Pendant : arrivée confirmée par acteur habilité, étape réelle, changement/retard, score/résultat disponible, incident ou malaise et procédure de contact, besoin de récupération, état actuel réellement observé. Aucune géolocalisation ou mise en scène de position non prouvée, aucune diffusion publique de la localisation d'un mineur. Photos/vidéos uniquement pour les destinataires habilités et autorisations spécifiques, sans exposition des autres enfants.
- Après : retour/remise confirmée, résultat/classement/prix/diplôme si applicable, cours à rattraper, suivi/incident privé, médias autorisés. Historique et correction traçables. Avis de report, annulation, indisponibilité et urgence prioritaires.

Une autorisation de participation ne déclenche aucun paiement ni cession générale de droits photo/vidéo. Distinguer réponse du parent, autorisation validée, inscription, départ, arrivée et retour ; chaque état peut être absent ou corrigé avec motif.

## 54.4 Interopérabilité avec les ERP scolaires tiers : capturer les données autorisées, pas les systèmes

Réutiliser NAXA Edu CONNECT (§49–50) comme passerelle fédérée multi-prestataires. Prévoir un modèle canonique unique et versionné pour les catégories de §54.2 et 54.3. Les sources possibles sont SCHOOL, COMMUNICATION (saisie/import autorisé), ERP/EdTech tiers certifié, et référence publique officielle. Les enfants d'une même famille peuvent relever de prestataires différents ; aucune duplication des comptes, élèves, abonnements ou écritures financières.

### Connecteurs et contrats

- Connecteur par ERP compatible : API documentée, webhook signé ou synchronisation périodique (lecture des seules ressources accordées) ; import CSV/XLSX structuré fourni par l'école comme solution de repli encadrée lorsque le logiciel ne possède pas d'API. Ne jamais inventer une compatibilité, utiliser un identifiant tiers partagé, scraper un espace privé, intercepter les communications ou contourner les contrôles d'accès. Ni accès direct aux bases d'un concurrent, ni extraction clandestine. Le prestataire et l'école doivent autoriser le périmètre et l'activation.
- Associer le fournisseur, l'établissement, l'identifiant externe stable de l'enfant, l'année/classe, la catégorie, la version, l'émetteur, horodatage et référence source. Rattachement tuteur-enfant vérifié côté école, jamais seulement matricule, nom, téléphone ou date de naissance. Comptes séparés, permissions par destinataire, école et enfant ; isolation multi-tenant et révocation immédiate. Ne transmettre que les champs explicitement communicables ; données sensibles hors périmètre par défaut, consentements et autorisations complémentaires selon le droit applicable.
- API/échanges : comptes de service dédiés, moindre privilège, authentification, secrets uniquement serveur, signature, expiration, quotas, protection contre rejeu, chiffrement en transit et stockage, idempotence, validation des formats et droits, journaux sans données personnelles non nécessaires. Parcours de certification sur sandbox avec données fictives : sonde, mapping, prévisualisation, rapports d'écart, refus des champs inattendus. N'autoriser l'activation réelle qu'après validation contractuelle, protection des mineurs, sécurité et autorisations légales applicables.
- Source maître et qualité : provenance apparente, date de synchronisation, indicateur retard/indisponibilité ; distinguer valeur manquante, non autorisée, ancienne, corrigée et confirmée. Corrections versionnées, pas de fusion automatique de dossiers incertains ; identifiants idempotents, contrôle des doubles événements, annulations et suppressions répercutées selon la politique. Pas d'écriture dans l'ERP tiers sans contrat d'échange et autorisation explicites ; un parent peut répondre via NAXA Edu sans que la réponse soit déclarée livrée au tiers si elle n'a été effectivement transmise et acquittée.

### Confidentialité et droit

Le fournisseur tiers et l'établissement ne reçoivent que les données nécessaires à leurs fonctions. Autorisations et base de traitement, garde, confidentialité, conservation, effacement, accès et recours doivent être définis et contrôlés. La loi camerounaise n°2024/017 du 23 décembre 2024, notamment ses articles 18–19 sur les mineurs et l'interconnexion des données sensibles, impose des conditions spécifiques ; aucune activation de données sensibles de mineurs sans autorisation préalable requise. Source officielle : https://www.prc.cm/fr/actualites/actes/lois/7588. Toute donnée sensible ou médicale est limitée aux destinataires légalement autorisés, pas de journalisation ni notification verrouillée révélant les détails.

## 54.5 Passerelles officielles et réception de reçus

Dans FAMILY ACCESS, référentiel de liens vérifiés, distinct des services privés :

| Action | Source à vérifier avant mise en service |
|---|---|
| Retrouver matricule national | https://cartescolaire.cm/search-matricule |
| Frais de scolarité/examens officiels du secondaire | https://cartescolaire.cm/minesec (référence MINESEC) ; https://minesecpay.cm/ (condition disponibilité et redirection vers circuit agréé) |
| Vérifier paiement / récupérer reçu officiel | https://cartescolaire.cm/verify-payment |
| Résultats Bac/Probatoire et documents | https://officedubac.cm/ |
| Résultats BEPC/DECC et notes ministérielles | https://www.minesec.gov.cm/ (page officielle à jour par session) |
| GCE et documents | https://camgceb.org/ |

Ouvrir les destinations officielles HTTPS au moyen d'Android Custom Tabs ou navigateur externe sécurisé. Ne pas transformer NAXA Edu en WebView ni intercepter les secrets, cookies ou formulaires officiels. Afficher l'organisme et confirmer l'origine de la destination ; utiliser son logo seulement si les droits et règles de présentation l'autorisent. Préremplissage du matricule uniquement si le site le permet et après action explicite du parent ; aucune copie silencieuse dans le presse-papiers, aucune donnée de mineur dans un lien de suivi ou un journal. Accès au site officiel sans souscription Premium, retour vers le contexte parental et dépôt volontaire du PDF/justificatif, vérification par acteur ou mécanisme réellement autorisé ; distinguer reçu importé, reçu contrôlé, rejeté, et en attente. Ne pas simuler, émettre à la place de l'État ou conclure à un paiement confirmé sur la seule capture. Aucune transaction officielle ni SMS envoyé automatiquement. Les liens de résultat SMS 8070, MTN one et portails de demande de diplômes non vérifiés pour l'exercice concerné restent hors activation ; ne pas introduire CamPay, Notch Pay ou tout autre opérateur payant sans décision explicite. Les coûts/éligibilité et la source officielle des frais prévalent. NAXA Edu reste indépendant du MINESEC et ne se présente jamais comme son service officiel.

## 54.6 Architecture UX/UI Android native et réutilisation

Concevoir FAMILY autour des intentions « Aujourd'hui », « Scolarité », « Vie scolaire », « Messages », « Services », à titre de proposition à confirmer au regard du registre réel des parcours et des droits. Continuité multi-enfants/établissements, choix et position restaurés, navigation native, en-têtes, notifications, animations accessibles et transitions selon les exigences communes NAXA ; ne pas sacrifier la sécurité à l'immersion. COMMUNICATION fournit une vue entreprise gratuite contenant toutes les fonctions de relation école-parent sans présenter les modules ERP payants comme déjà accessibles. Toute fonction relationnelle reste accessible sans licence SCHOOL, y compris depuis une école tierce, par saisie/import/connecteur autorisé selon sa source. Réutiliser les composants qualifiés de FAMILY, COMMUNITY, CONNECT, paiements/documents, notifications, IAM, bibliothèque, agenda et messages avant de construire un delta. Périmètre de travail : Android QA et contrats serveur strictement nécessaires à cette version, sans modifications Web/PWA non autorisées, sans main, production, paiement réel, coût ou données réelles non autorisées. Aucun connecteur à un prestataire réel n'est déclaré mis en place sur la seule conception ou simulation.

## 54.7 Recettes atomiques de non-régression

| ID | Recette de sortie |
|---|---|
| FAM09-01 | Une école sans licence ERP crée un espace COMMUNICATION, rattache des tuteurs vérifiés, publie le règlement, babillard, notes/documents communicables, événements et convocations, échange et reçoit les réponses sans activation payante. |
| FAM09-02 | Un parent ACCESS de deux écoles dont une tierce voit ses enfants, enseignants, notes, présence, documents et messages selon ses droits ; aucun accès aux autres élèves ni fuite au changement de compte ou de site. |
| FAM09-03 | Le même parcours gratuit fonctionne dans une école SCHOOL et dans une école non payante ; seules les opérations internes ERP réservées à SCHOOL sont refusées et le tarif en vigueur est inchangé. Premium demeure facultatif. |
| FAM09-04 | Annuaire réel enseignant-matière et messagerie contextualisée : bon destinataire, lecture/réponse, retrait d'affectation, refus d'un tiers, notifications sans contenu sensible. |
| FAM09-05 | Toutes les catégories de §54.2 alimentées par saisie, import ou flux autorisé sont visible et identifiées par la source ; refus des champs non communicables, correction et historique, données absentes et périmètre d'accès. |
| FAM09-06 | FENASCO, interclasses, compétitions, sorties, 11 février/20 mai et cérémonies : fiche, consentement, coût, responsable, horaires, présence/retour, incident/report et médias protégés ; accès sans ERP, états réels. |
| FAM09-07 | Deux ERP de test compatibles, mapping/version différents, API/webhooks autorisés, CSV conforme ; validation, idempotence, rejeu, panne, reprise, désaffectation, transfert, révocation, source et fraîcheur. Aucun accès à un ERP réel non autorisé. |
| FAM09-08 | Lien officiel HTTPS correct, retour navigateur et récupération/import preuve de test, refus URL externe imprévue, justificatif non contrôlé jamais confirmé, pas de second paiement ni d'envoi SMS non consenti. |
| FAM09-09 | Actualités NAXA : publication source vérifiée, organisme/date/document/lien visibles, correction/archivage ; distinction des communications école et État, aucun logo ni identité trompeuse. |
| FAM09-10 | Accessibilité, FR/EN, restauration de session et de pile, état vide/hors ligne/erreur, notification et reprise, isolation, minimisation des données, interdiction des captures sensibles publiques ; recette complète sur même candidat Android, distinction preuve labo/hébergée/physique. |

La gratuité est vérifiée par les droits effectifs côté serveur, pas par la seule disparition d'un écran d'abonnement. Publier preuves par écran, rôle, établissement, source et état. Réutiliser les preuves déjà acquises si équivalentes, distinguer travaux logiciels ouverts des intégrations partenaires ou autorisations externes. Le vert autonome ne permet ni de prétendre qu'un accord tiers existe ni de déclarer une fonctionnalité logicielle non construite comme un simple test physique.

**Fin de l'addendum NAXA Edu V3.0.9.**


## 54.8 Contre-audit des variantes parentales — précision du 22/12/2026

Dans le même périmètre gratuit, compléter explicitement les champs et états des §54.2–54.3 sans supprimer aucun acquis :
- Vie quotidienne : changement de salle, cours annulé, grève, météo, appel réellement passé au parent par l'infirmerie ; repas prévu / servi / effectivement pris si constaté et autorisé ; transport et montée/descente attestés. Comportement, efforts, relations et signes de mal-être observés, sans révéler d'autres élèves ni établir de diagnostic automatique.
- FENASCO/interclasses : critères de sélection communicables, discipline, titulaire/remplaçant, entraînement, prochain match réellement programmé et adversaire, score et résultat, encadrement/hébergement autorisé (sans exposer d'autres mineurs), repas/eau/bien-être constatés, photo/vidéo autorisée, médaille, rattrapage. Bouton « Suivre le direct » vers retransmission publique autorisée de l'école/FENASCO/organisateur uniquement si lien vérifié ; pas de diffusion automatique d'enfants.
- Compétitions académiques : sujet, préparation et documents, écoles adversaires, prix, classement, éventuel effet sur la moyenne uniquement si règle pédagogique validée.
- Sorties, fêtes, cérémonies : caractère obligatoire/facultatif, rôle (danse, chant, théâtre, lecture, remise de prix), équipement/tenue, lieux d'achat s'ils sont indiqués, argent de poche, transport, échéance de frais et autorisation ; possibilité pour les parents d'assister, places disponibles, invitation et confirmation, médias officiels téléchargeables uniquement selon droits. Arrivée, repas/bien-être, prestation et retour attestés.
- 11 février/20 mai : groupe/carré/position, sélection, répétition hors cours et rattrapage, tenue détaillée/coiffure/équipement et coûts, lieu/heure rassemblement, encadreur, départ/fin de défilé et récupération attestée, eau/nourriture, pluie et consignes de report, malaise et accès aux secours, incident/sanction privés.
- Documents/ponts : demandes internes de certificat de scolarité, réponse et délivrance par l'école ; accès aux pages officielles de relevé/diplôme et résultats pour la session concernée après validation des liens. Préserver les demandes SMS 8070 et liens MTN comme candidats non vérifiés à ce stade ; aucun SMS automatique, aucun frais sans accord. Frais privés : échéances, reçu et paiement si mécanisme autorisé et qualifié, aucun agrégateur imposé. Après redirection l'utilisateur peut importer son justificatif et consulter son état réel ; une capture n'est pas une confirmation de paiement.

**FAM09-11** : recettes par type d'événement, source et rôle, en école gratuite avec/sans ERP, y compris sélection, invitation parents, annulation, pluie, repas non observé, résultat non comptabilisé, photos refusées, direct non disponible, changement horaire, récupération, confidentialité et reçu non vérifié. Les prérequis de connexion réelle aux services externes restent explicites, pas de verte fictive.

## 54.9 Météo scolaire contextuelle — NAXA Edu FAMILY ACCESS

La météo est gratuite pour le parent et disponible également dans COMMUNICATION côté établissement, avec ou sans ERP. Elle n'est pas un module météo isolé : elle aide à préparer la journée et contextualise le calendrier de chaque enfant. Afficher dans « Aujourd'hui » la météo de la localité de l'école choisie (ou du lieu d'une activité si renseigné), sans demander une géolocalisation précise du téléphone ni suivre le déplacement de l'enfant. Pour une fratrie multi-écoles, afficher la localité correcte pour chaque contexte.

- Représentation : condition et température actuelle si réellement disponible, température min/max, probabilité/plages horaires de pluie, vent et vigilance disponible ; prévisions aux heures de départ vers l'école, de sport/sortie et de récupération. Icônes expressives et animation discrète du temps, adaptée au soleil/pluie/nuages et aux modes clair/sombre/réduction des animations, sans occulter les alertes scolaires. Développer un panneau météo détaillé facultatif et une prévision des prochains jours associés aux événements.
- Utilité pratique : suggérer parapluie/imperméable, eau et protection solaire, tenue adaptée, prévoir marge de transport en cas de pluie ; indiquer une activité extérieure, FENASCO, sortie ou défilé exposé à la pluie, chaleur forte ou vent. Ces conseils sont non médicaux, contextuels, distincts des consignes officielles de l'établissement. Une prévision ne déclenche jamais automatiquement une fermeture, une annulation, un retard de bus, une localisation ni un statut de présence. Seule l'école confirmant un changement publie sa consigne et notification ; distinguer prévision, bulletin officiel et information scolaire confirmée. Sources et actualisation visibles, notifications météo seulement si choix et pertinence, éviter les rappels redondants.
- Source : consulter les bulletins de la Direction de la Météorologie Nationale du Cameroun (https://meteocameroon.gov.cm/produits-services-meteorologie-nationale/bulletins-meteorologiques/) ; ne pas prétendre à une API sans preuve. Choisir un fournisseur prévisionnel autorisant explicitement l'usage commercial de NAXA Edu, avec licence, attribution, quotas et budget zéro vérifiés avant activation. Le tarif gratuit non commercial d'Open-Meteo (https://open-meteo.com/en/pricing) ne suffit pas à autoriser l'exploitation commerciale. Mutualiser les prévisions par localité/créneau, mise en cache, actualisation bornée et désactivation sûre en cas d'indisponibilité/quota. Aucune API payante, aucune saisie de carte, aucun surcoût implicite. Si aucune source gratuite compatible n'est validée, conserver uniquement le lien officiel et un état « Prévisions indisponibles », sans fabriquer de données.
- Sécurité : aucune donnée d'un élève, parent, classe ou compte n'est envoyée au fournisseur météo. Localité non nominative de l'école/événement seulement. Indiquer la date de la dernière donnée en hors ligne ; aucune prévision ancienne présentée comme actuelle.

**FAM09-12** : écran météo et événements scolaires (identité et lieu corrects multi-enfants/multi-écoles, jour/heure, pluie/chaleur/vent, données absentes/anciennes, changement de lieu, activité intérieure/extérieure, alerte officielle séparée, notification de report émise uniquement par acteur habilité, animation réduite, FR/EN, fonctionnement sans ERP/premium ni localisation de l'enfant). Tests de source réelle et droits/licence/quota séparés du laboratoire. Aucun établissement ou enfant n'est exposé au fournisseur. Toute déclaration verte doit distinguer météo effectivement raccordée, preuve en laboratoire et accès officiel.


## 54.10 IA météo proactive et recommandations contextualisées

Le porteur confirme que NAXA Edu FAMILY doit analyser les prévisions météorologiques pour recommander au parent des actions concrètes, liées aux heures et activités de son enfant. Ce service essentiel contextuel appartient à FAMILY ACCESS gratuit et à COMMUNICATION ; aucune licence ERP ni souscription Premium n'est requise. L'assistant familial Premium existant reste indépendant.

### Données et raisonnement
- Utiliser uniquement prévisions numériques horodatées réelles d'une source autorisée au §54.9, localisation non nominative de l'établissement ou de l'activité, jour/heure locale Africa/Douala, plage effective de présence scolaire, heure de départ/retour si communiquée, calendrier des activités intérieures/extérieures et consignes validées de l'école. Aucun GPS ni donnée d'identité, santé ou autre donnée personnelle d'enfant vers un fournisseur météo ou modèle d'IA. Ne jamais afficher un chiffre, un pourcentage, une tranche horaire ou une alerte inventés. Distinguer bulletin officiel, prévision fournisseur, recommandation NAXA Edu et décision de l'école.
- Un mécanisme de règles déterministes qualifié sélectionne les plages horaires significatives et conseils non médicaux en fonction des données : pluie/averses (parapluie/imperméable si autorisé), chaleur et forte exposition (eau, chapeau ou parasol portable suivant règles de l'école, protection solaire adaptée, organiser de l'ombre), vent/orage (prévoir une alternative et consulter les consignes de l'établissement), baisse de température (vêtement approprié), changement de météo pendant transport ou activité extérieure. Ne jamais recommander un parapluie/parasol dans des conditions de vents forts ou d'orage ; ne pas donner de conseil médical personnalisé ni faire croire que NAXA Edu certifie la sécurité. Les seuils sont configurables, documentés, validés et testés selon les sources ; ne pas inventer un seuil réglementaire. Une recommandation reste conditionnelle et ne modifie jamais le calendrier, le transport, la présence, les frais ni les décisions de l'école.
- Utiliser le moteur IA déjà compatible autorisé de NAXA (Gemini uniquement si intégré et disponible dans l'enveloppe gratuite autorisée) pour transformer les faits et conseils validés en texte court, contextualisé, FR/EN, sans enrichissement libre des valeurs ni informations d'enfant. Valider le résultat et ses champs contre la prévision et les règles avant envoi ; si données/IA indisponibles, produire le même service via un gabarit déterministe ou indiquer absence de prévision. Ne pas appeler de service payant, ni présenter un gabarit comme une génération IA réelle. Mutualiser le calcul par localité/plage et type d'activité, réutiliser notifications existantes, cache et quotas bornés.

### Exemples de contenu (illustratifs, jamais assimilés à une prévision réelle)
- « À [localité], la température est prévue entre [min] et [max] °C aujourd'hui. Entre [heure début] et [heure fin], la chaleur pourrait affecter l'activité en extérieur. Prévoyez de l'eau et, si le règlement le permet, un chapeau ou un parasol. »
- « Des averses sont prévues de [heure début] à [heure fin], pendant le trajet de retour. Prévoyez un imperméable ou un parapluie adapté si les conditions le permettent. »
- « Pour [événement autorisé], une pluie/forte chaleur est prévue pendant [créneau confirmé]. Consultez les consignes de l'établissement. »
- « L'établissement a confirmé le report de [événement]. Consultez le nouveau programme. » Ce dernier message doit provenir d'une confirmation réelle de l'établissement, jamais d'une décision de l'IA.

### Notifications
Prévision personnalisée à la journée réelle et au lieu de l'école/événement. Résumé matinal avant l'heure scolaire selon préférences et disponibilités ; alerte complémentaire uniquement pour changement significatif et action utile, par exemple avant un trajet ou une activité. Accès gratuit aux recommandations et notifications applicatives, réglages de fréquence, désactivation météo et horaires silencieux, regroupement multi-enfants par lieu/plage, pas de répétition en boucle ni notification pour conditions sans action utile. Écran verrouillé : aucune information sensible enfant/école non nécessaire. La notification ouvre le détail avec source, dernière actualisation, plage horaire et conseil ; en cas de prévision ancienne, ne pas notifier comme si elle était nouvelle. Les alertes urgentes scolaires restent prioritaires et indépendantes du réglage météo.

**FAM09-13** : prévision plage 12–15h et température min/max authentiques, pluie avant départ, chaleur à FENASCO et conseil contextuel, vent/orage (aucun conseil dangereux), événement déplacé à l'intérieur, risque et source actualisés ou devenus anciens, fratrie multi-localité, absence de prévision/IA/quota, langue, regroupement, refus de notification, réduction du mouvement, absence de donnée enfant envoyée à l'IA, incohérence du texte IA refusée puis gabarit sûr, pas de report automatique. Qualifier tests déterministes puis génération Gemini réellement autorisée, sans supposer consommation gratuite ni preuve de fournisseur réel à partir d'une simulation.

## 54.11 FAMILY et espace apprenant — adaptation native aux cycles éducatifs

Le porteur confirme la diversité de FAMILY : maternelle, primaire, secondaire et centre de formation/enseignement professionnel ou technique, avec adaptation effective de l'accueil, navigation, informations, vocabulaire, actions, progression et notifications. Les types d'établissements et structures paramétrables des §1.4 et §4 restent intégralement préservés, y compris les sous-systèmes francophone, anglophone, bilingue et autres, écoles publiques, privées, confessionnelles, avec internat, filières et calendriers autorisés. Ne pas créer quatre applications ni quatre moteurs différents. Un socle commun de droits et de données, des expériences réellement différenciées à partir du cycle et du rôle, sans affichage d'options non applicables.

| Contexte | Accueil et priorités | Parcours propres, selon données/règles de l'école |
|---|---|---|
| **Maternelle / préscolaire — parent/tuteur** | Arrivée, personne autorisée à récupérer, état de la journée, messages de l'équipe, repas, sieste/hygiène et bien-être uniquement si renseignés et pertinents | Activités d'éveil, langage, motricité, autonomie, appréciations factuelles et progression adaptée, fournitures/tenue, autorisations, sorties et célébrations, incident/infirmerie, météo et heure de récupération. Pas de rang numérique, notes ou examen imposés si l'école ne les pratique pas. |
| **Primaire — parent/tuteur** | Présence, emploi du temps et enseignant(s), devoirs/leçons, communication, progrès et préparation du lendemain | Évaluations adaptées au niveau, lecture/écriture/mathématiques et autres matières réellement prévues, appréciations, bulletins, difficultés et accompagnement, cantine, transport, activités, événements, documents, rendez-vous. Examens officiels et matricules uniquement lorsqu'applicables au cycle et à la réglementation. |
| **Secondaire — parent/tuteur et élève si autorisé** | Programme, enseignants par matière, absences, contrôle/examen prochain, suivi de progression et demandes importantes | Sections et cycles réels (6e–3e/2nde–Terminale ; Form 1–7 ou autres appellations selon référentiel), séries/filières, notes, moyennes, rang de son enfant, conseils de classe et orientation, devoirs, FENASCO, clubs, compétitions, 11 février/20 mai, examens BEPC/CAP/Probatoire/Bac/GCE lorsque concernés, CarteScolaire/MINESEC et reçus officiels. Discipline/santé selon droits. L'élève ne dispose que des actions et informations autorisées pour son âge et l'établissement. |
| **Centre de formation / institut / école technique — apprenant** | Tableau de bord individuel, programme, cours/modules/ateliers, formateur(s), assiduité, échéances et progression professionnelle | Inscription et pièces, planning, parcours modulaire ou promotion, compétences pratiques, travaux, livrables, évaluations/théorie/pratique, stages/alternance et visites si prévus, sécurité de l'atelier et équipement, préparation des examens/certifications, relevés/attestations/diplômes, frais et reçus, messagerie directe avec formateur/administration, événements et opportunités autorisés. Ne pas imposer vocabulaire de parent, classe, trimestre, défilé ou bulletin scolaire si non applicable. |

### Identité, droits et navigation adaptative
- Le parent/tuteur vérifié d'un mineur conserve son compte FAMILY et tous les accès légalement prévus, quelle que soit son école ou son cycle. Le compte apprenant est disponible dans les centres de formation et autres contextes déjà prévus. Pour un majeur, l'apprenant peut avoir un compte autonome, accéder à ses propres informations et échanges sans compte parent, et décider des accès délégués conformément aux règles légales ; ni parent ni proche ne reçoit ses notes, messages, santé, paiements ou présence par défaut. Pour un apprenant mineur : création/activation et droits selon âge, établissement et tuteur légal vérifié, restrictions de garde et consentements applicables ; aucune délégation implicite. Ne pas confondre rôle apprenant, tuteur, enseignant/formateur et administratif, même lorsque la même personne possède plusieurs rôles.
- Un compte FAMILY multi-enfants et multi-écoles peut présenter plusieurs cycles simultanément. Le choix d'enfant/apprenant, établissement, cycle, rôle et sous-système change les onglets/libellés/actions et informations réellement pertinentes, conserve contexte et brouillons propres à ce dossier, invalide les anciennes réponses, évite les fuites inter-comptes et inter-établissements. Le même enfant ou apprenant n'est pas dupliqué ni facturé deux fois par changement de cycle ou d'ERP. Le statut d'un compte apprenant ou d'un rattachement ne lève pas les droits ni les tarifs déjà décidés ; aucun nouveau prix, financement ou licence inventé. La communication essentielle école-parent/apprenant reste gratuite côté établissement, y compris sans ERP. L'offre ACCESS et les services Premium précédemment définis demeurent ; l'éventuelle tarification spécifique adulte/formation n'est pas inventée.
- Les expériences doivent être natives, lisibles, réellement adaptées, cohérentes entre elles : accueil préscolaire rassurant et centré sur sécurité, primaire centré sur journée/enseignant et acquis, secondaire centré sur progression, matières/examens et orientation, formation centré sur modules/compétences/certification/assiduité. Les maquettes, états métier, navigation, notifications et accès directs sont qualifiés pour chacun, pas seulement changement de titre. Les informations météo IA s'adaptent aux heures/l'activité de chaque cycle et s'adressent directement à l'apprenant si le compte et le contexte l'exigent, sans présumer la présence d'un parent.
- L'interopérabilité CONNECT doit mapper cycle/sous-système, programme, niveau/filière, rôle du destinataire, catégories et identifiants stables provenant des ERP tiers ; prévoir les valeurs inconnues, refus des catégories non autorisées, transition de cycle ou passage à la majorité sans accès excessif. En cas de changement d'école ou de système, pas d'autorisation parentale héritée sans contrôle vérifié et respect du transfert réglementaire. Les données d'un adulte ne deviennent jamais communicables à un parent en raison d'un simple rattachement historique.

**FAM09-14** : quatre expériences haute fidélité et natives, données réalistes distinctes et rôles autorisés, accès gratuit avec/sans SCHOOL, parents de fratrie multi-cycles/écoles, apprenant majeur autonome et mineur sous règles de l'école, passage à majorité et délégation/révocation, professeur/formateur réellement affecté, sections francophone/anglophone et autres selon configuration, absence d'examen/rang non applicables, affichage de documents, frais et événements appropriés, météo IA adressée correctement, navigation/retour et restauration du contexte, tests d'isolation et de non-régression. Qualifier aussi le mapping CONNECT sur deux systèmes simulés puis connecteurs réels autorisés, sans déclarer une simple maquette ou réussite de compilation comme livraison.


## 54.12 Décision tarifaire verrouillée — gratuité de NAXA Edu CONNECT et de son API (22 décembre 2026)

Le porteur tranche explicitement l'arbitrage de §54.1 et des chapitres 49–50 sur les modalités économiques de CONNECT :

| Configuration | Offre côté établissement | Tarif NAXA Edu |
|---|---|---|
| Établissement qui choisit l'ERP NAXA Edu SCHOOL | ERP complet, relation école-parent/apprenant et échange d'informations | ERP payant selon barème validé au §48 ; communication incluse gratuitement, aucun supplément CONNECT/API |
| Établissement sans ERP | NAXA Edu COMMUNICATION : toutes les fonctions de connexion, information et communication avec les parents/apprenants, saisie et import autorisés | Gratuit, même sans licence SCHOOL |
| Établissement utilisant un ERP concurrent | NAXA Edu COMMUNICATION et NAXA Edu CONNECT : intégration des données effectivement communicables aux parents/apprenants | Gratuit, y compris accès à notre API, connecteurs compatibles et flux de synchronisation autorisés ; pas de licence SCHOOL exigée |

**Notre API CONNECT est gratuite.** Aucun droit d'entrée, abonnement API, supplément par école/élève/parent/enseignant, facturation par appel, paywall sur les informations communicables ni licence ERP imposée pour le raccordement. La gratuité ne dispense ni du contrat d'interopérabilité, ni de la certification, de l'authentification, des autorisations requises, des limites techniques non tarifaires proportionnées, de la gouvernance des données de mineurs ou de la vérification du lien parent/enfant et du périmètre apprenant. Les frais indépendants éventuellement imposés par un fournisseur ERP tiers ne sont pas des tarifs NAXA ; ne pas les engager ni les prendre en charge sans décision distincte. Préserver les options d'import/saisie gratuites lorsque la connexion externe est indisponible, sans simuler un connecteur.

Le parent/apprenant dispose de FAMILY ACCESS gratuit quel que soit l'ERP ; FAMILY PREMIUM facultatif et tarif déjà approuvé restent inchangés. Une école gratuite/connectée et un abonnement ERP payant constituent deux indicateurs commerciaux séparés. L'offre gratuite doit être conçue comme une porte d'entrée durable, non comme un essai limité. Les obligations de connexion, météo, notifications et communication prévues aux §54.1–54.11 restent intégralement accessibles selon leurs droits et sans nouvelle facturation.

**FAM09-15** : qualifier séparément les trois configurations, notamment connexion d'un ERP tiers simulé certifié et d'une école sans ERP, preuve de l'accès à notre API et des fonctionnalités COMMUNICATION/FAMILY ACCESS sans abonnement, facture nulle sur CONNECT, refus de l'ERP interne payant sans licence, contrôle des quotas techniques non tarifaires et isolation/révocation ; aucun prestataire tiers ni coût externe engagé ou déclaré validé sans preuve. Les tests réels d'intégration nécessitent toujours l'autorisation du prestataire et de l'établissement concernés.


## 54.13 Tarification établissement finale — forfaits ERP par tranche d'effectif (22 décembre 2026)

Décision du porteur : remplacer le barème marginal 30/20/10 FCFA et le minimum de 15 000 FCFA des §23.1–23.2, §47.3 et §48.1 par les six forfaits mensuels consolidés ci-dessous, validés à la suite de la proposition de répartition des tranches. Cette seule règle tarifaire prévaut sur les anciennes formules, exemples, tests et supports tarifaires ; conserver le texte historique, tous les modules, les droits et toutes les exigences non affectées.

| Effectif actif distinct couvert par NAXA Edu SCHOOL | Forfait mensuel FCFA | Forfait annuel (12 mois) FCFA |
|---:|---:|---:|
| 1 à 500 | 10 000 | 120 000 |
| 501 à 1 000 | 20 000 | 240 000 |
| 1 001 à 2 000 | 25 000 | 300 000 |
| 2 001 à 5 000 | 40 000 | 480 000 |
| 5 001 à 10 000 | 100 000 | 1 200 000 |
| 10 001 à 20 000 | 150 000 | 1 800 000 |
| Au-delà de 20 000 | Sur devis | Sur devis |

- Un forfait unique par tranche, et non un calcul marginal par élève. Les tarifs sont mensuels, sur 12 mois, avec paiement mensuel, trimestriel (trois mensualités) ou annuel (douze mensualités) selon les conditions autorisées, sans remise ni coût supplémentaire inventé. Effectif de référence établi et audité au début de la période facturée ; changement de tranche à l'échéance suivante, pas de surfacturation rétroactive arbitraire ni d'interruption de la communication gratuite. Corriger une erreur de comptage avec historique, droit et preuve. Aucun forfait à 0 élève ou devis hors grille ne doit être généré automatiquement sans contrat valide.
- **Complexes et groupes scolaires : un promoteur, un abonnement consolidé** pour les cycles et établissements exploités sous le même contrat ERP. Additionner les élèves actifs distincts des établissements effectivement équipés de SCHOOL, sans compter à nouveau un élève temporairement inscrit dans plusieurs sites du groupe. Une école en COMMUNICATION seule ou connectée à un ERP tiers ne compte pas dans la licence ERP. Exemple : 200 élèves en maternelle + 400 au primaire + 700 au secondaire = 1 300 élèves distincts ; 25 000 FCFA/mois et 300 000 FCFA/an pour le complexe. Trois écoles de 300 élèves chacune = 900 élèves distincts ; 20 000 FCFA/mois consolidés. Les comptes, classes, direction, finances et droits de chaque site restent indépendants ; accès promoteur et ventilation analytique des factures selon habilitation. Ne pas agréger juridiquement des écoles indépendantes sans contrat consolidé.
- Tous les modules logiciels ERP prévus, comptes autorisés et cycles compatibles demeurent inclus ; aucune facturation additionnelle par enseignant, compte, module, parent, API CONNECT ou communication relationnelle. Les conditions d'éventuels matériels et services tiers distincts restent transparentes et soumises à validation préalable. COMMUNICATION et CONNECT/API gratuits pour tous les établissements, avec/sans ERP, au sens §54.12. Aucun coût ou paiement supplémentaire n'est autorisé par cette décision.
- **Côté parents, aucune modification tarifaire n'est validée par cette décision.** Audit en cours des trois paliers Gratuit/Accès/Premium ; ne pas déplacer les fonctions historiquement gratuites ni modifier les tarifs familiaux sans arbitrage explicite. Le compte familial multi-enfants/multi-écoles et les droits indépendants du statut de payeur restent inchangés.

**FAM09-16** — recette tarifaire : vérifier exactitude des bornes 1/500/501/1000/1001/2000/2001/5000/5001/10000/10001/20000/20001 ; 0 élève et doublons ; calculs 1, 3, 12 mensualités ; changement d'effectif à période suivante et correction auditable ; groupe/complexe consolidé contre écoles indépendantes et écoles gratuites ; preuve du montant relu dans devis, abonnement, facture et tableau de pilotage ; accès gratuit COMMUNICATION et API maintenu hors licence ERP ; écarter de la tarification active les anciens exemples et fixtures 30/20/10. Ne pas modifier production, main, code Web/PWA ni collecter de paiement réel ; qualification Android/contrat serveur à traiter séparément. Le statut d'une recette documentaire ne valide pas l'implémentation de la facturation.


## 54.14 NAXA Edu TRANSFERT 360 — transférer un élève ou apprenant, changer d'établissement et préserver son parcours

Décision du porteur du 22 décembre 2026. Transformer la fonctionnalité existante de transfert (§5.5, §6, §19, §40 et §47.6, CONNECT §49–50) en parcours familial et institutionnel exhaustif. Réutiliser SMART ENROLL, SCHOOL FINDER, livret scolaire unique/Skill Passport, identité, vérification des tuteurs, notifications, autorisations, documents, paiements et CONNECT. Ne pas réécrire les briques prouvées ni remplacer les circuits réglementaires. Le transfert et la communication associée restent gratuitement accessibles, sans ERP SCHOOL ni Premium imposés, y compris aux établissements qui utilisent un ERP tiers compatible ; aucun prix, commission, frais de transfert ou droit d'admission créé par NAXA Edu sans décision distincte. La nouvelle tarification ERP §54.13 et les accès parentaux existants demeurent inchangés ; toute proposition tarifaire parentale différente reste un arbitrage séparé.

### 54.14.1 Cas d'utilisation et entrées

- Depuis FAMILY, dossier individuel de l'enfant, profil de l'apprenant autorisé, livret scolaire, SCHOOL FINDER après recherche/visite, règlement d'admission ou rentrée : action « Transférer un élève » / « Changer d'établissement ». Une recherche, comparaison, favori ou visite ne déclenche jamais le transfert et n'informe pas l'école d'origine. Établissement destinataire ne voit aucune donnée scolaire avant une demande explicite et une autorisation appropriée.
- Depuis l'école d'accueil (direction/scolarité habilitée) : demande de transfert entrant sur dossier et identité vérifiée, invitation au parent/apprenant pour autorisation si requis. Depuis l'école d'origine : instruction d'une demande sortante ou procédure officielle/administrative dûment autorisée, sans pouvoir substituer arbitrairement une demande à celle du tuteur. Depuis un promoteur habilité : mutation interne vers un autre établissement du complexe, avec droits indépendants des sites. Le parent peut initier plusieurs transferts de fratrie dans une session, mais chaque enfant possède son dossier, validation et résultat distincts.
- Couvrir changement d'école en cours d'année (déménagement, choix pédagogique, changement de cycle/filière, aménagement autorisé, situation particulière), transfert à la rentrée/après clôture, entrée depuis école extérieure/ancien dossier papier, transfert sortant vers une école hors réseau, transfert entre deux établissements NAXA Edu, entre école Campus et ERP tiers dans les deux sens, entre deux ERP tiers autorisés, entre sites d'un même groupe, retour vers une école fréquentée précédemment, transfert à destination encore inconnue (préparation privée/dossier de départ seulement, pas de finalisation sans accueil). Traiter le passage maternelle-primaire, primaire-secondaire, changements de sous-système/cycle, formation professionnelle, apprenant majeur et mineur, établissements publics/privés/confessionnels et transfert hors zone ou hors pays si réellement admissible. Ne pas supposer l'équivalence des programmes ou la reconnaissance d'une certification.
- Distinguer réinscription dans la même école, simple changement de classe/section au même établissement, changement de site impliquant une nouvelle inscription, formation parallèle légalement permise, suspension ou départ sans école d'accueil. Ne pas fermer une inscription indépendante légitime ; ne pas créer un élève en double ni laisser deux inscriptions principales incompatibles actives au même moment. En cas de dossier non raccordé, vérifier le lien avec le tuteur et rapprocher les identifiants sans fusion approximative.

### 54.14.2 Rôles, identité, confidentialité

| Acteur | Fonction réelle |
|---|---|
| Parent/tuteur | Démarrer, choisir l'école cible, consulter les conditions, consentir selon ses droits, fournir/rectifier pièces, suivre, demander replanification, retrait avant clôture et recours. |
| Apprenant majeur | Agir dans son propre compte, décider des données qu'il peut transmettre, autoriser les délégations. Un parent ne reçoit pas son dossier sans droit. |
| Apprenant mineur | Voir le parcours autorisé et participer selon âge/règles, sans usurper les droits ni autorisations du tuteur. |
| École d'origine | Vérifier l'inscription/identité, les pièces émises et situation administrative, préparer le dossier transférable, gérer les corrections et date de sortie, le statut de ses propres comptes/rôles. |
| École d'accueil | Vérifier conditions d'admission, disponibilité réelle, niveau, identité et dossier reçu, demander complément, accepter/refuser avec motif, instruire la démarche officielle et activer l'inscription lorsque réellement confirmée. |
| Scolarité/secretariat/finance | Agir seulement selon habilitations distinctes et école active ; finance ne consulte pas les données pédagogiques ou de santé non nécessaires. |
| Direction/proviseur habilité | Validation/décision institutionnelle et démarches officielles requises. Aucun remplacement automatique de l'autorité scolaire par NAXA ou par l'IA. |
| Administration NAXA | Support technique, traitement d'incident sur métadonnées minimales et escalade autorisée ; aucune admission, signature, décision de garde, régularisation scolaire ou ouverture arbitraire de dossier. |
| ERP tiers | Source de vérité de ses propres données, via CONNECT autorisé ; émetteur/destinataire identifié, jamais accès global aux autres dossiers. |

Vérifier identité Campus stable, identifiant école local et matricule national lorsqu'applicable ; l'identifiant national est préservé. Aucun accès par matricule seul, nom/téléphone/date de naissance seuls ; rapprochement ambigu ou double matricule mis en vérification humaine, pas de fusion automatique. Vérifier tuteurs légaux et restrictions de garde, délégations, succession d'autorités, consentements, majorité, révocation et autorité institutionnelle. Contrôle au dépôt, à chaque décision/transmission, activation et reprise ; une autorisation retirée bloque les accès futurs, sans effacer les preuves légitimement conservées. Les droits d'un responsable légal ne sont jamais conditionnés à l'abonnement ou au paiement. Ne pas demander de motifs intimes gratuits : champs facultatifs et pièces minimales ; motif sensible visible uniquement aux acteurs habilités. Les données de santé et discipline, liens familiaux, finance et messages ne sont pas exportés par défaut (§40.3) ; urgence/protection selon procédure et autorisation spécifiques. Appliquer loi camerounaise 2024/017, autorisations préalables requises pour interconnexion sensible de mineurs, règles portabilité/rétention et restriction d'accès. Source : https://www.prc.cm/fr/actualites/actes/lois/7588.

### 54.14.3 Parcours parent/apprenant de bout en bout

1. Sélection de l'élève et du dossier source actuel, identité et année/cycle affichés ; vérifier s'il s'agit d'un transfert, passage de niveau, mutation de site ou inscription parallèle. Afficher les démarches non applicables et l'accessibilité gratuite. L'école d'origine n'est avertie d'aucune recherche préalable.
2. Choisir le moment (rentrée, date envisagée en cours d'année, autre période autorisée), le motif communicable si nécessaire, le cycle/sous-système/filière cible. Sélectionner un établissement depuis SCHOOL FINDER (recherche, comparaison, filtres, visite/rendez-vous, offres de rentrée et admission) ou renseigner un établissement extérieur ; ne pas présenter un non-partenaire comme connecté. Les coordonnées et informations déclaratives restent distinctes d'une école vérifiée ; disponibilité des places et tarifs issus de la source, pas de garantie inventée.
3. Comparer conditions et pièces nécessaires au cas précis, informations de niveau, dossiers et échéances, date de dernière actualisation. Utiliser une liste paramétrable et validée par autorité/école pour l'année et le cycle : identité/matricule, justificatifs d'inscription, bulletins, acte de naissance si exigé, certificat de scolarité/radiation ou départ si requis, résultats/attestations, décision de passage, autres pièces réellement exigées. Ne pas imposer une radiation préalable, un document universel ou un certificat inventé. Préremplir le dossier vérifié ; proposer ajout volontaire de pièces visibles, source, version et état (à fournir, fourni, en cours, accepté, refusé ou expiré), téléchargement de documents déjà disponibles et rectification sans écraser historique. Le parent peut sauvegarder un brouillon sans partager d'information.
4. Prévisualiser la demande et les destinataires exacts : enfant, école d'origine, école cible, date, motif, pièces et catégories transmises, exclusions et conséquences. Distinguer autorisation du partage, candidature/admission, transfert scolaire, frais et consentements médias/santé. Confirmation explicite du parent ou de l'apprenant habilité ; demande traçable, identifiant unique, reçu et horodatage. Une préinscription/visite/candidature n'est ni un transfert ni une inscription confirmée.
5. Une fois la demande de transfert réellement envoyée, informer confidentiellement l'école d'origine et, selon la procédure, l'école cible. Afficher une timeline nominative des services (pas des coordonnées privées), étapes accomplies, attente, acteur responsable, dernière actualisation, échéances confirmées ou inconnues ; notification pour changement/action nécessaire, rappel non intrusif, canal message privé, réponse au complément, correction, recours et annulation selon état. Ne jamais afficher validation estimée comme confirmation réelle.
6. L'école d'origine vérifie identité, inscription, bulletins, cursus, dossier portable et pièces officielles ; en cas d'erreur, propose correction par acte/version émis par la source. Prépare un manifeste de pièces et données transférables dont l'inclusion est autorisée, contrôle la date de sortie, la clôture et les obligations administratives. Ne pas divulguer tiers, créances privées détaillées, messages, dossier médical, coordonnées de tiers ou images de surveillance. Le parent voit ce qui a été autorisé et l'avancement ; il peut demander correction, fournir complément ou signaler difficulté.
7. L'école cible examine le dossier, vérifie provenance/intégrité et conditions d'admission (place/niveau/filière, éventuel examen ou rendez-vous prévu, correspondance de programme, adaptation si changement francophone/anglophone ou de cycle). Elle accepte conditionnellement, demande un complément, propose une alternative, refuse avec motif approprié ou confirme l'admission selon son processus. Aucun score IA ne décide d'une admission, équivalence ou redoublement. Afficher séparément « dossier recevable », « admission conditionnelle », « admission acceptée », « transfert administratif en attente ».
8. Accomplir les formalités officielles applicables : pour le secondaire concerné par MINESEC/CarteScolaire, l'établissement d'accueil habilité conserve le matricule existant, réalise la procédure décrite en §54.14.4, importe le justificatif/liste de retour authentique, puis vérifie le rattachement à l'école cible. Pour primaire/maternelle/formation et autres contextes, suivre l'autorité et la procédure réellement compétentes ; ne pas substituer un identifiant national MINESEC à un identifiant local lorsque non applicable. Distinguer traitement initial, preuve déclarée, vérification par acteur compétent, refus/attente officielle. Une acceptation interne NAXA Edu ne vaut pas régularisation officielle.
9. Après contrôles préalables et admission, présenter avant activation : date effective, nouvelle classe/groupe, documents acceptés et conditions en attente, frais distincts et autorisés, services scolaires inclus/à choisir, contacts, calendrier, attentes matériel/tenue ; confirmer selon droits. Une échéance ou dette de l'école d'origine n'est pas automatiquement un motif de blocage logiciel ; appliquer uniquement la règle légale/contractuelle effectivement applicable après revue, gérer litige/recours. Ne pas transférer automatiquement soldes, crédits, paiements, remboursements, cotisations APE, commandes, prêts ou stocks. Pas de paiement automatique ni frais de transfert artificiels. Pour frais officiels, vérifier école et année concernées et circuit autorisé avant toute action de paiement.
10. Transaction de finalisation atomique selon le type : clôturer/borner temporellement l'inscription source et créer/activer une seule inscription destination en gardant l'identifiant élève transversal, le matricule officiel et les identifiants locaux distincts ; conserver l'historique des établissements, dates, livret et émetteurs. Distinguer obligations encore pendantes si processus réglementaire permet un statut particulier ; pas de confirmation ni suppression du dossier tant que les contrôles nécessaires ne sont pas satisfaits. Pour un ERP externe, si l'acceptation ou la clôture n'est pas effectivement confirmée par l'autre système, ne pas revendiquer un transfert bout en bout ; réconcilier états/sources et montrer en attente. Enregistrer reçu interne de transfert (pas document officiel d'État), accusés source/destination quand disponibles, preuve officielle, horodatage et journal des décisions.
11. Accueil dans la nouvelle école : programme, enseignants réellement affectés, nouveaux horaires, documents, règlement intérieur, convocations, accès COMMUNITY et communication gratuite, services disponibles, cantine/transport/internat, badge/QR et autorisations de retrait propres à la nouvelle école. Accès parent activé sur le même compte et adapté au nouveau cycle/sous-système. Aucune duplication d'abonnement, utilisateur ou facturation. L'ancien dossier reste consultable par titulaire habilité en historique ; révoquer à date effective les accès opérationnels propres à l'ancien établissement (badge, groupes, bus, notifications futures, permissions de publication) sans effacer les documents ni historiques légitimes. Veiller aux trajets et obligations en cours : pas de rupture de prise en charge ou annulation de sécurité sur simple demande non finalisée. Programmer nouvelle information seulement quand service réellement engagé.
12. Contrôle après transfert : relire inscriptions, droits, provenance, pièces, programme, effectifs facturables et états des obligations. Retours et réclamations tracés ; notifier correction à qui de droit. Un retour à l'ancienne école est un nouveau parcours, pas un écrasement du précédent. Avant finalisation, annulation selon droits et étapes avec libération d'éventuelles places réservées ; après finalisation, correction compensatrice validée par les établissements/autorité si requise, jamais retour silencieux ni suppression des traces.

### 54.14.4 CarteScolaire / démarches réglementaires et export sécurisé

La FAQ officielle CarteScolaire (§8, https://cartescolaire.cm/faq) décrit, pour le secondaire et les élèves précédemment enregistrés dans un autre établissement, un parcours exécuté par le directeur/proviseur de l'établissement d'accueil : connexion sur le portail, vérification OTP personnelle, menu de transfert, téléchargement d'un modèle, remplissage/dépôt et récupération de la liste validée après notification. La FAQ indique une attente indicative de 48 heures ; ne jamais annoncer un délai garanti, ni présumer du même processus pour tout transfert en cours d'année/année suivante ou pour les autres cycles. Vérifier le processus, le modèle et les conditions courants selon la session avant toute action. Le portail officiel reste la source de référence.

NAXA Edu peut offrir côté établissement un pont HTTPS sécurisé vers https://cartescolaire.cm/login et une aide à la constitution de la liste au format officiel courant **uniquement après vérification du modèle et des champs**, prévisualisation ligne par ligne, contrôle du matricule/année/école, consentement/autorisation et export privé à l'acteur habilité. Modèle non accessible : fournir liste interne structurée clairement non officielle, aucun faux fichier conforme. L'autorité effectue elle-même login/OTP/dépôt et récupération, aucune interception, collecte de credentials, automatisation non autorisée ou télétransmission par IA. Retour : dépôt volontaire du justificatif/liste de résultat, lecture et contrôle par acteur habilité, rapprochement ligne par ligne (identité, matricule, école, résultat, période), en attente, refusé ou accepté selon preuve. Aucun « transféré officiellement » à partir d'une capture non authentifiée, du seul envoi du fichier ou de 48 heures écoulées. Le parent reçoit uniquement l'état et les informations qui le concernent ; aucune liste de classe ou de transferts d'autres élèves. Aucun nouveau matricule généré par NAXA Edu en lieu du matricule national existant.

Pour primaire/maternelle, tenir compte de l'autorité compétente (MINEDUB : https://www.minedub.cm/) et des procédures scolaires vérifiées ; pour formation, de l'autorité compétente et conditions de l'établissement. Aucun formulaire, tarif, API ou délai unique n'est supposé. Les ponts officiels sont séparés des systèmes internes, et l'intégration directe à une API publique ou privée n'est activée qu'en présence d'un contrat, documentation exacte, authentification et autorisation démontrées.

### 54.14.5 Dossier portable inter-écoles et inter-ERP

Paquet normalisé versionné d'identité minimale, références de scolarité/cycle, année, résultats diffusés, bulletins émis, attestations, compétences, pièces transférables et informations autorisées ; aucun dossier complet brut obligatoire. Chaque pièce conserve émetteur, référence, date/validité, version, preuve d'intégrité et éventuelle rectification. Scellement/signature institutionnelle selon règles validées ; signature graphique ou QR interne ne sont jamais présentés comme un acte officiel qualifié. Manifestes, accusés, résultat d'import et refus sont tracés. Les pièces source sont conservées chez leur émetteur ; l'accueil ne les modifie pas en place. Partage contrôlé par rôle, destination, périmètre, consentement, durée limitée ; aucun accès par simple QR public ou lien permanent. Téléchargement sécurisé et révocation ; prévenir extraction/partage de données sensibles. Un paquet papier/numérique importé d'une école non connectée reste déclaré jusqu'au contrôle de sa provenance.

- NAXA Edu → NAXA Edu : réutilisation du livret, demande et réponse natives ; autorisations inter-organisations explicites, end-to-end.
- NAXA Edu → ERP tiers / ERP tiers → NAXA Edu / tiers → tiers : utiliser CONNECT gratuit §54.12, messages versionnés, sources et acquittements authentifiés, pas de transfert automatique de données manquantes ou interdites. Connecteur limité et accord école/partenaire, lecture ou écriture autorisée au cas par cas. Prévoir refus, incompatibilité de schéma, perte de connexion, clé de correspondance inconnue, dossier incomplet et retour de validation. En l'absence de connecteur, export/import sécurisé et contrôle manuel, aucune compatibilité ni synchronisation prétendue.
- Destination non équipée : parent/apprenant habilité peut obtenir dossier portable minimal et coordonnées, présenter à l'école par démarche réelle autorisée ; statut « dossier remis » uniquement avec preuve appropriée, « admission externe déclarée » distincte d'un transfert vérifié. Si l'école rejoint COMMUNICATION ultérieurement, rattachement vérifié sans refaire le dossier ni forcer l'ERP payant. Origine non équipée : pièces émises par l'école et import contrôlé, pas de création d'historique fictif. Exporter données autorisées et proposer une alternative hors NAXA Edu sans pénaliser le parent.

### 54.14.6 États, intégrité, exploitation et UX

Registre unique des demandes, avec transitions permises, auteurs/acteurs, horodatages, version et résultat relu : brouillon privé, transmis (accusé réel), origine en examen, pièces à compléter/rectification, dossier prêt, accueil en examen, admission conditionnelle ou refusée, admission acceptée, formalité officielle à initier/en attente, preuve déposée/à vérifier, formalité vérifiée/refusée/non applicable justifié, planifié, finalisation en cours, confirmé, annulé/refusé, correction et litige. Tous ne sont pas obligatoires pour chaque type ; la machine adapte le parcours explicitement sans sauter une étape réglementaire. Notifications et rappels adaptés au rôle, élève, dossier et école, sans afficher contenu sensible sur écran verrouillé. État du transport et de la présence distinct du transfert administratif. Dédupliquer demandes et actifs au serveur ; idempotence lors de retry double clic, verrous sur dossier actif, reprise de session, révocation, concurrence entre deux accueils, échec de réception ou de finalisation. Préserver brouillon hors ligne et indiquer « en attente d'envoi » ; aucune validation métier hors connexion. Conserver journal des admissions/refus, corrections, accès et export, provenance et retrait, durées de conservation légitimes. Protéger les pièces au repos/en transit, sans logs bruts ni liste d'élèves exposed; tests de sécurité et minimisation.

Interfaces Android natives distinctes : découverte/recherche école (sans transmission), démarrage par élève, choix type/date/destination, conditions et liste de pièces, aperçu de dossier/consentement, suivi/timeline, notifications, demandes et rendez-vous, aperçu résultat officiel, refus/recours/annulation, écran d'accueil nouveau cycle et historique. École origine : file sortante, détail et pièces, check-list, validation/rectification, décision et suivi; école accueil : file entrante, validation, capacité/affectation, pont CarteScolaire/export/import sécurisé, activation et contrôle; groupe : vue consolidée opérationnelle selon habilitations, sans accès arbitraire. Import par lot réservé aux personnels autorisés et certifiés ; validation par élève, erreurs ligne par ligne, capacité réelle, aucun transfert massif automatique non autorisé. Bilingue FR/EN et autres langues prévues, accessible, cinq onglets selon profil si applicables, transitions intelligibles, retour prédictif et restauration de brouillon/scroll, contrastes et mouvement réduit, pas d'effets decoratifs génériques. Les états de vide, données absentes, hors réseau, refus, conflit, annulation et droits périmés doivent être réalisés visuellement et non seulement en code.

### 54.14.7 Recettes TRANSFER 360 (FAM09-17 / TRF)

| ID | Contrôle réel attendu |
|---|---|
| TRF-01 | Recherche privée/visite/préinscription ne crée aucune demande ni notification école actuelle ; démarrage volontaire sélectionne le bon dossier/école/cycle. |
| TRF-02 | Tuteur vérifié accède seulement à ses enfants ; mandat absent/révoqué, tuteur non habilité et matricule seul refusés ; majeur autonome et mineur selon droits, conflits de garde instruits. |
| TRF-03 | Transfert maternelle, primaire, secondaire franco/anglo et formation, entrée/sortie/rentrée/cours d'année ; pièces, formalités et vocabulaire selon cycle, non applicabilité motivée. |
| TRF-04 | Deux écoles NAXA Edu sous organisations distinctes, ancienne école/groupe et destination distinctes ; demande source/destination habilitée et consentement, dossier incomplet puis complément/rectification, refus/recours et reprise. |
| TRF-05 | Complexe multisite : mutation d'école vs changement de classe, effectif actif dédupliqué, comptage facturation §54.13, données et rôles différents. |
| TRF-06 | CarteScolaire secondaire : lien HTTPS officiel, modèle réellement vérifié si disponible, export minimisé par acteur, retour de liste autorisée/ligne correspondante, rejet ancien ou discordant, attente non confirmée, même matricule ; aucun OTP, dépôt automatisé ou preuve fictive. |
| TRF-07 | CONNECT : Campus/tiers dans les deux sens, tiers/tiers, reprise et correction des états, authentification, source, provenance, refus de champ sensible, révocation, version, rejeu, arrêt réseau, absence de connecteur et import/contrôle de repli. Accord tiers et intégration réelle distinguer des mocks. |
| TRF-08 | École non-connectée à l'origine/accueil, dossier portable contrôlé, école cible inconnue, refus du partage et état externe déclaré vs effectivement vérifié. |
| TRF-09 | Transport/dossier sécurité existant préservés jusqu'à date effective, retrait badge et groupes source après activation, nouveau badge/enseignant/service selon droit, historique toujours autorisé, notifications ciblées. |
| TRF-10 | Finance et frais distincts : aucun solde/fonds/stock/commande déplacés ou dette transformée en blocage automatique ; transfert non facturé, paiement officiel restant soumis au circuit applicable, aucune duplication d'abonnement ERP ni FAMILY. |
| TRF-11 | Transfert parallèle de fratrie et demandes concurrentes pour un enfant, double clic, idempotence, refus de double inscription principale incompatible, finalisation atomique et réconciliation après réponse perdue. |
| TRF-12 | Livret et pièce avec version/sceau, provenance, intégrité, accès/téléchargement, données sensibles exclues, document ancien non écrasé, demande d'effacement/restriction selon procédure, rectification append-only. |
| TRF-13 | Annulation avant acceptation/finalisation, libération éventuelle de place, refus de transition invalide, correction compensatrice autorisée après clôture, retour par nouvelle demande sans destruction d'historique. |
| TRF-14 | Notifications et écrans sur candidat Android identique, parcours initiateur et deux écoles, arrière/avant, lien direct, erreur, absence données, hors ligne/reprise, langues, a11y, compte/école/cycle, vue adulte et tuteur ; aucune simulation présentée comme preuve d'intégration réelle. |
| TRF-15 | Contrôle final : état relu à l'école d'origine et celle d'accueil ou preuve externe appropriée, une inscription principale compatible, matricule préservé, pièces et accès corrects, continuité du compte FAMILY/COMMUNICATION gratuit et droits exacts. |

Conserver les recettes et preuves déjà valides du moteur transfert, réutiliser notamment les tests et règles de réparation de transfert existants après comparaison des contrats ; aucune duplication de moteurs. Étendre la matrice FAM09-17 avec ces 15 sous-obligations atomiques, sans compter une seule capture comme toutes les preuves. Qualifier le delta Android et les contrats nécessaires, données fictives et QA existante, aucune production, transfert administratif réel, facturation, signature officielle, soumission CarteScolaire, coût ni accès à un prestataire tiers non autorisé. Le vert d'un laboratoire ne vaut pas autorité officielle ou acceptation d'école ; distinguer logiciel achevé, preuves externes nécessaires et essais physiques incompressibles.


## 54.15 Arbitrage tarifaire familial — Gratuit, Accès et Premium (22 décembre 2026)

Décision du porteur : **Premium couvre plusieurs enfants pour un forfait familial unique de 1 000 FCFA par mois ; Accès = 500 FCFA par mois par famille.** Le nombre d'enfants distincts, de cycles, d'écoles ou d'ERP partenaires n'augmente pas ces deux forfaits. Gratuit = 0 FCFA ; aucune souscription forcée. Cette décision remplace les anciennes grilles progressives par nombre d'enfants (§23.3, §47.4.2, §48.2) et la dénomination historique ACCESS gratuit, sans supprimer les fonctionnalités gratuites précédemment approuvées : les anciennes fonctions ACCESS gratuites deviennent les fonctionnalités de Gratuit. Préserver toutes les décisions de gratuité, notamment §53/BMS-17, §54.1, §54.9–54.12, §54.14 et les droits des tuteurs. Toute référence aux anciens barèmes dans l'interface, le catalogue, les devis ou tests actifs doit être actualisée lors de la construction ; ne pas appliquer simultanément deux systèmes de facturation.

| Formule | Mensuel par famille | Annuel (règle existante 7 mensualités) | Périmètre |
|---|---:|---:|---|
| Gratuit | 0 FCFA | 0 FCFA | Droits et fonctions historiquement gratuits, relation école-parent/apprenant, notes diffusées/rang/bulletins, sécurité et météo contextuelle, documents, recherche et transferts, COMMUNICATION, COMMUNITY, fonctionnalités et alertes de la bourse aux manuels, catalogue KNOWLEDGE libre/autorisé, opportunités autorisées. |
| Accès | 500 FCFA | 3 500 FCFA | Facultatif : Gratuit + outils d'organisation/suivi consolidé multi-enfants/multi-écoles, tableaux comparatifs et courbes, synthèses déterministes, rappels personnalisés, agenda et suivi administratif/familial avancé ; détail à programmer à partir de la grille fonctionnelle auditée et à valider sans dégradation des droits gratuits. |
| Premium | 1 000 FCFA | 7 000 FCFA | Facultatif : Accès + assistant IA familial et pédagogique, analyses/remédiations et révisions personnalisées, orientation, préparation d'entretiens et recherches assistées, synthèses audio/écrites et recommandations avancées déjà prévues, dans les usages et enveloppes réels autorisés ; aucune décision automatisée éducative. |

Conserver la règle existante de mensualité scolaire sur neuf mois et tarif annuel égal à sept mensualités tant qu'elle n'est pas modifiée. Le forfait est attaché à un compte familial et aux enfants/habilitations effectivement validés, y compris ceux dans des écoles différentes et des cycles différents. Le paiement par un tuteur n'étend pas ses droits légaux ; partage familial d'abonnement seulement dans le périmètre autorisé, aucun accès par code non vérifié, aucune duplicate d'abonnement au transfert ou changement de cycle, révocation indépendante du droit de payer. La tarification ne donne pas d'accès à des ressources, services de tiers, prestations matérielles, admissions, évaluations ou données non autorisées. Préserver règles financières §23.4 (arbitrage partage 80/20 toujours ouvert), suppression volontaire/rétrogradation sans perte des informations gratuites, impossibilité de facturer le parent pour une fonction de sécurité, correctif de confidentialité ou accès à ses données. Ne pas publier le catalogue parental avant la qualification complète du nouveau modèle. Les contraintes de coût IA/stockage et de fournisseur doivent être mesurées, plafonds techniques transparents et fallback quand nécessaire ; aucun abonnement externe ou service payant engagé sans autorisation.

**FAM09-18** : tests de facturation 1 à plusieurs enfants dans une ou plusieurs écoles Campus/tiers, nombre d'enfants modifié, tarif familial toujours 500/1000, tarif annuel 3500/7000, changement de cycle/école/transfert, apprenant adulte et tuteur, révocation, abonnement gratuit/Accès/Premium, retour gratuit sans perte des informations essentielles/COMMUNITY/BMS/KNOWLEDGE, double facturation refusée, montant relu, droits non accrus par paiement et état fournisseur/IA non inventé. Vérifier aussi la suppression des anciennes conditions par nombre d'enfants dans les contrats actifs et les fixtures sans modifier l'historique ni la production.

## 54.16 Adaptation aux centres de formation — proposition de modalités contractuelles à valider

L'expérience apprenant et la gratuité des communications/API CONNECT sont déjà verrouillées (§54.11–54.12). La proposition suivante décrit comment les appliquer commercialement et opérationnellement, sans présumer un nouvel arbitrage du porteur sur les périodes d'abonnement formation :

- Centre utilisant NAXA Edu comme ERP : même principe des six forfaits du §54.13, comptés sur les **apprenants distincts actifs simultanément pendant la période de référence**, non sur le cumul des inscrits depuis plusieurs années ni le nombre de formations suivies par le même apprenant. Un centre de 300 apprenants actifs : 10 000 FCFA/mois ; 800 actifs : 20 000 FCFA/mois, à titre d'application proposée du barème ERP. Groupes/centres multisites consolidés sous un même contrat, cycles, filières, promotions et responsables isolés. Un centre qui utilise un autre ERP peut recevoir et publier gratuitement les données communicables grâce à COMMUNICATION et CONNECT/API, sans licence SCHOOL. Pas de tarification par formateur, module ou parcours en supplément.
- Formations courtes, longues, par session, promotion ou rentrée glissante : modèle de période d'activité et d'inscription facturable à adapter avec renouvellement explicite ; facturation ERP école sur 12 mois conservée. Proposition : permettre au centre des abonnements couvrant ses périodes d'activité réelles selon contrat validé, avec accès historique et communication gratuite après fin de session ; ne pas imposer 9 mois scolaires à un apprenant majeur suivant une formation de trois mois. La fréquence, arrêt/reprise, prorata et tarification annuelle spécifique des centres de formation restent des modalités à valider, pas de coût ni facture inventés.
- Apprenant majeur autonome : compte individuel FAMILY/APPRENANT, Gratuit 0 F, proposition Accès 500 FCFA/mois et Premium 1 000 FCFA/mois pour son parcours personnel, sans parent obligatoire ; si rattachement volontaire à un compte familial, consentement/droits explicites, pas de duplication de coût ni dévoilement automatique au payeur. Apprenant mineur : même forfait familial déjà approuvé, sans refacturation au changement de centre ou module. Les autres droits, restrictions de garde et protection légale ne sont jamais conditionnés au paiement. En formation continue, facturation mensuelle selon durée réelle proposée, distincte du calendrier scolaire de neuf mois ; aucune reconduction ou annualité nouvelle présumée.
- Communication gratuite centre ↔ apprenant/tuteur autorisé : inscription et confirmation, formateurs réellement affectés, planning, assiduité, cours/documents transmis, notes, résultats, compétences, évaluations, attestations, frais, reçus, consignes d'atelier, stages/alternance, convocation, absences, incidents, transports si applicables, météo et actualités officielles. Accès : organiser modules, échéances, livrables, calendrier de stage, suivi des concours/certifications et progression ; Premium : IA d'accompagnement pédagogique appropriée au cursus, bilan et révisions, orientation, recommandations d'opportunités, préparation aux examens/entretiens/certifications sans décision automatique ni promesse d'emploi. Aucun paiement pour recevoir les documents transmis ou exercer ses droits. Respecter les spécificités des formations (pas de faux bulletin/rang ni MINESEC obligatoire sans fondement).

**FAM09-19** : à programmer après confirmation des modalités commerciales formation : comparer centre ERP/non ERP/ERP tiers, comptage par apprenant actif unique et plusieurs formations simultanées, durée/fin/pause de session, droits après fin, apprenants adultes et mineurs, forfait individuel/familial si validé, maintien du gratuit et API, facturation sans période artificielle, absence d'accès parent sur adulte non consenti, interface et données réelles, preuves de qualification. Ne présumer aucune adoption de ce tarif centre spécifique avant validation du porteur.


## 54.17 Calendrier commercial FAMILY des écoles — 9 mensualités et essai Premium (décision du 22 décembre 2026)

Le porteur approuve la proposition : **pour les écoles NAXA Edu (maternelle, primaire, secondaire et cycles scolaires suivant ce calendrier), neuf mois facturables d'octobre à juin ; juillet, août et septembre gratuits pour la continuation de la formule en cours ; annuel égal à huit mensualités sur neuf**. Il s'agit des abonnements familiaux, indépendamment de la souscription de l'école à SCHOOL ou de son ERP tiers. La facturation ERP établissement sur 12 mois du §54.13 reste inchangée. Les centres de formation aux calendriers spécifiques restent soumis à un arbitrage distinct (§54.16). La présente décision remplace la règle historique annuel égal à sept mensualités (§23.3, §47.4.2, §48.2 et §54.15), sans modifier les forfaits mensuels familiaux de 500/1 000 FCFA et sans facturer par enfant ou par école.

| Formule FAMILY | Mensuel (octobre–juin) | 9 mensualités séparées | Annuel (8 mensualités) | Juillet–septembre |
|---|---:|---:|---:|---|
| Gratuit | 0 | 0 | 0 | Gratuit, demeure Gratuit |
| Accès | 500 | 4 500 | 4 000 | Droits Accès maintenus gratuitement si formule en cours éligible |
| Premium | 1 000 | 9 000 | 8 000 | Droits Premium maintenus gratuitement si formule en cours éligible |

Montants en FCFA. Un abonnement familial couvre tous les enfants légalement rattachés même multi-écoles ; un apprenant adulte/seul relève de son compte autonome autorisé lorsque applicable. Un forfait annuel décrit une période de couverture scolaire et est présenté avec dates, prix total et droits, sans renouvellement payant implicite ni facturation des trois mois gratuits. Ne jamais vendre neuf mois rétroactifs à quelqu'un qui rejoint en cours de période sans règle approuvée et présentation du coût détaillé ; proposer paiement mensuel restant ou pass annuel à l'ouverture de la période, et documenter les conditions de passage intermédiaire avant activation. La gratuité estivale est une continuation de la formule **en cours à la fin de juin**, pas un rétablissement automatique d'un abonnement expiré, résilié, impayé, d'un essai expiré ou d'un compte gratuit. Aucun débit ni remise à niveau silencieux en juillet–septembre. Si un compte choisit explicitement de changer de formule vers une offre supérieure durant la période gratuite, l'upgrade demeure payant après affichage de son montant et conséquence sur les dates/droits ; en période facturable, même principe (sans double facturation de la période déjà payée, montant/différentiel réellement validé). Les règles précises de prorata et d'upgrade annuel non arrêtées restent un paramétrage à valider, ne pas inventer de prix ni abonnement rétroactif. Un retour Gratuit ou une résiliation ne supprime jamais une information scolaire gratuite, un document, la relation parent-école, les notifications de sécurité ou les droits légaux. À la reprise du calendrier d'octobre, rappeler le renouvellement/l'échéance au compte selon préférences ; aucun prélèvement automatique non consenti, maintien/expiration conforme à l'abonnement réellement actif.

### Essai Premium de sept jours

À une première inscription éligible d'un parent/tuteur vérifié ou d'un apprenant disposant d'un compte autonome autorisé, le compte bénéficie de **sept jours Premium offerts**, sans moyen de paiement exigé. L'essai est rattaché au compte vérifié/identité familiale ou apprenant (et dates serveur) ; il ne se multiplie pas avec plusieurs enfants, écoles, ERP, réinstallations, ajouts tardifs d'enfants, refus et réinscriptions, sans restreindre un droit légal ou qualifier arbitrairement deux familles distinctes comme frauduleuses. Le compte familial comprend les enfants réellement rattachés et vérifiés ; pas d'accès automatique aux dossiers sur la seule création du compte. Afficher clairement date/heure locale de début et fin, jours restants, ce qui est offert, et la règle de retour Gratuit. Prévenir avant expiration de façon proportionnée, proposer Accès/Premium ou Gratuit. À +7 jours selon l'horloge serveur (168h depuis activation), retour automatique à Gratuit si aucune souscription payante volontaire et confirmée ; l'essai ne devient ni abonnement payant ni maintien estival jusqu'à septembre simplement parce qu'il couvre la fin de juin. Les opérations/justificatifs gratuits et les données légitimement accessibles restent consultables. Si une offre payante est choisie/confirmée avant expiration, respecter la période payée et annoncer la date d'effet sans chevauchement de facturation. Aucun achat, carte ou activation tierce nécessaire pour bénéficier de l'essai. Contrôle backend et mobile ; en hors réseau, afficher le dernier statut connu et ne pas prolonger localement l'essai ou inventer une confirmation de règlement. Le statut payeur/délégataire et les accès de garde adulte/mineur restent distincts.

**FAM09-20** : tester octobre–juin inclus, juillet–août–septembre gratuits pour droits Accès/Premium maintenus et Gratuit inchangé ; compte expiré/impayé et essai expiré jamais promus ; 9×500=4500 et 9×1000=9000 contre annuel 4000/8000, facture/échéance cohérente, date de renouvellement, achat volontaire pendant mois gratuit, passage Accès→Premium sans double paiement, retour Gratuit sans pertes de droits, trial 168h avant/après échéance, doublon identité/ajout d'enfant/multi-écoles/ERP tiers, bénéficiaire adulte autonome, changement de cycle/école, compte/dossier/révocation, date locale Africa/Douala et horloge serveur, erreurs réseau et preuves relues. Distinguer logique école et centre de formation. Pas de données réelles, transaction, facture en production ou modification des tarifs des autres applications de la famille.


## 54.18 Décision tarifaire finale des centres de formation — durée réelle, forfaits et pass (22 décembre 2026)

Le porteur approuve la proposition de §54.16 et le modèle ci-dessous. Cette décision remplace le caractère provisoire des modalités explicitement tranchées au §54.16 ; elle ne modifie ni la gratuité relationnelle/CONNECT, ni les écoles (§54.13 et §54.17), ni la conception adaptative de §54.11. Les autres produits NAXA ne sont pas concernés.

### Centre : ERP et communication
- COMMUNICATION et notre API CONNECT : gratuit permanent avec ou sans ERP NAXA Edu ; publication et échange des informations autorisées aux apprenants/tuteurs, sans obligation de souscription. Les établissements utilisant un ERP tiers bénéficient du même accès gratuit. Préserver l'accès aux communications/dossiers historiques légitimement accessibles après la formation ou lors d'une pause de licence ERP.
- Le centre qui utilise NAXA Edu SCHOOL pour sa gestion ERP bénéficie du barème établissement §54.13 (10 000 FCFA pour 1–500 apprenants actifs distincts ; 20 000 pour 501–1 000 ; 25 000 pour 1 001–2 000 ; 40 000 pour 2 001–5 000 ; 100 000 pour 5 001–10 000 ; 150 000 pour 10 001–20 000 ; au-delà devis) ; comptage consolidé par contrat et période, dédupliquer apprenants présents dans plusieurs modules/sessions/sites du même groupe, ne pas inclure les personnes ayant fini leur formation ou dont la session n'est pas active, ni les utilisateurs COMMUNICATION seule. Le centre paie par période réelle d'exploitation ERP selon contrat, avec facturation mensuelle adaptée à son activité, sans période scolaire artificielle ; pas de prix licence ERP inventé pour une période de pause, ni modification silencieuse des contrats de groupes mixtes écoles/formation. Sur une pause choisie, préserver la lecture historique légitime et la communication gratuite ; les opérations réservées à l'ERP commercial reprennent selon licence effectivement active. Aucun paiement ni renouvellement implicite.

### Apprenant : forfaits et pass prépayés
Un compte apprenant autonome vérifié (notamment adulte), ou compte familial et tuteurs vérifiés lorsqu'applicable, dispose de Gratuit, Accès et Premium selon §54.15. L'interface et les contenus sont adaptés aux modules, ateliers, compétences, stages, examens et certifications, pas au calendrier maternelle/secondaire. Un apprenant mineur couvert par une formule familiale payante déjà applicable n'est pas refacturé par centre, module, école ou session. Un majeur peut souscrire pour lui-même ; le payeur ou parent n'accède pas automatiquement à ses données. Le compte, l'autorisation légale et l'abonnement restent séparés.

| Durée/Pass apprenant | Accès (FCFA) | Premium (FCFA) | Conditions |
|---|---:|---:|---|
| 1 mois | 500 | 1 000 | Mensuel, volontaire |
| 3 mois | 1 500 | 3 000 | Prépayé, pas de remise |
| 6 mois | 2 500 | 5 000 | Prépayé, 1 mois offert (5 mensualités) |
| 9 mois | 4 000 | 8 000 | Prépayé, 1 mois offert (8 mensualités) |
| 12 mois | 5 500 | 11 000 | Prépayé, 1 mois offert (11 mensualités) |

Gratuit = 0 FCFA quelle que soit la durée ; préserver les services gratuits, documents, résultats diffusés, communications, sécurité, météo, recherche et ressources autorisées. Pas d'exigence d'ERP payant. Le pass est facultatif, facturé une seule fois et annonce le prix, la couverture, les dates de début/fin et les prestations avant validation ; si le parent/apprenant paie au mois, aucune remise de pass n'est présumée. La durée de couverture correspond à un abonnement choisi, pas à une prolongation automatique de la formation ; l'interface indique les sessions réelles et leur fin. Ne pas vendre une durée plus longue que le besoin sans informer et obtenir le choix volontaire du titulaire. En fin de formation, aucun nouveau débit forcé ; à expiration de la période souscrite (ou fin d'activité lorsque le contrat le prévoit), retour Gratuit si absence de souscription volontaire ; respecter les droits déjà payés selon conditions annoncées. Pas d'extension gratuite automatique juillet–septembre ni de neuf mois scolaires imposés à la formation, contrairement aux écoles §54.17. Une famille mixte école/formation ne perd pas ses droits familiaux en changeant de cycle ou de source ; un enfant mineur déjà couvert n'est pas refacturé et l'apprenant autonome reste soumis à ses propres dates de souscription. Respecter les limites d'usage IA réellement autorisées, données enfants protégées, pas de coûts tiers ni services différents sans accord.

Première inscription vérifiée : sept jours Premium gratuits (168 heures serveur), essai unique selon §54.17, aucun moyen de paiement imposé, aucune multiplication à chaque formation ou réinstallation ; retour Gratuit si aucune souscription payante et confirmée. Montée de formule possible avec affichage de montant et période nouvelle, pas de double encaissement ni débit automatique. Tout remboursement, arrêt de contrat avant terme et prorata non explicitement défini relève des conditions validées ; pas de règle créée sans arbitrage.

**FAM09-19 (désormais validée à programmer)** : centre sans ERP/avec ERP/ERP tiers, effectif actif distinct par période et groupe consolidé, renouvellement/pause, parcours apprenant majeur autonome et mineur couvert par famille, essai unique 7 jours, facturation mensuelle et 3/6/9/12 mois exacte, un mois offert seulement sur pass 6/9/12, changement de formule, maintien Gratuit et documents après fin, absence de nouvelle facture après expiration, pas de gratuité estivale appliquée aux comptes individuels de formation, droits et calendrier familiaux conservés dans une famille mixte, pas de duplication ni de fuite entre apprenants. Vérifier le catalogue, devis, montant, reçu et droit relus sur le même candidat QA, sans paiement réel ni migration production. Les prestations pédagogiques avancées et la méthodologie des paliers restent soumises au contre-audit fonctionnel et à la qualification ; aucun état vert automatique du fait de ce checkpoint documentaire.


# 55. PROMPT MAÎTRE UNIFIÉ — Refonte immersive UI/UX Android NAXA Edu à 360°

**Mandat de conception et livraison** — 22 décembre 2026. Le présent prompt complète le cahier maître NAXA Edu, toutes ses clauses et addenda V3.0.1 à V3.0.9 (dont §§54.1–54.18), sans supprimer, simplifier ou modifier les droits/règles métier validés. Les décisions les plus récentes prévalent quand un ancien barème ou une ancienne appellation subsiste à titre historique. Le [prompt maître BootiK](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/9798e8c819345af22bb5b9a5122118876c145889/apps/bootik/PROMPT_MAITRE_UNIFIE_UI_UX_ANDROID.md) et les exigences maîtres NAXA Services, Loyable et ZIPPLE sont le niveau de référence UX, mouvement, anti-générique, preuve et discipline de clôture, pas des interfaces ou métiers à copier. Cette section est le référentiel contextualisé de NAXA Edu. Aucune régression et aucune dérive de périmètre.

## 55.1 Mandat : refonte intégrale, rapide, autonome et en une seule passe

Agis simultanément au niveau Principal Product Designer, Senior UX Architect, directeur artistique, motion designer, expert Kotlin/Jetpack Compose/Material 3, spécialiste de la psychologie de l'expérience utilisateur, de l'accessibilité, de la cognition, de l'enseignement et des ERP scolaires, de la protection des mineurs, de l'architecture métier et de la qualification Android. Mobilise intelligemment le meilleur rôle pour chaque décision. Le résultat doit pouvoir rivaliser avec une application internationale, sans sacrifier la fiabilité, la sécurité ou la simplicité d'un usage quotidien au Cameroun.

Pars du dernier candidat Android réellement vérifié, de sa branche QA existante, de ses preuves, du cahier complet et de la continuité. **Conduis la refonte intégrale Android native en une seule passe autonome** avec un seul candidat cumulatif final : parallélise les lots indépendants, les maquettes, les raccordements et les recettes accessibles; poursuis les autres travaux NAXA Edu déjà autorisés tant qu'ils ne créent aucun conflit ou dépendance artificielle. Priorité aux acquis et aux composants fiables de la famille. Ne recommence ni une preuve équivalente ni un moteur métier stable. Aucun APK incomplet à demander à Mayak, aucun arrêt après simple compilation. Ne refonds ni le Web, ni la PWA, ni le site institutionnel; les adaptations backend nécessaires au contrat Android restent des lots distincts sur QA si autorisés. Aucun coût, paiement réel, envoi de SMS externe, données réelles de mineurs, notification à un destinataire réel, déploiement production ou fusion main sans autorisation spécifique. Préserver les décisions relatives à CONNECT, ERP, école gratuite, abonnement familial, apprenant autonome, transfert et réglementation. Une inscription documentaire n'est jamais qualifiée comme un code exécuté.

### Principe fondamental de conception à neuf

Considère que NAXA Edu n'a jamais été conçu **visuellement**. Ne prends aucune interface actuelle comme référence esthétique, ergonomique, compositionnelle ou organisationnelle. Le code, les contrats, permissions, états, contenus et services existants constituent exclusivement un patrimoine fonctionnel à préserver. Reconstruis l'expérience comme l'aurait conçue aujourd'hui une équipe de Product Designers recevant le cahier métier, **sans recommencer la construction du moteur**. Différencie soigneusement l'interface d'un parent, d'un apprenant, d'un enseignant, d'une direction et d'un personnel de terrain. Ne raisonne pas d'abord en routes, fichiers ou tables, mais en besoins : qui agit, quel enfant/établissement/classe/cycle ou rôle, quelle première information, quel geste prioritaire, quelle action secondaire, quelles données privées, quelle confirmation et quelle reprise. Chaque destination possède une composition adaptée à sa tâche, pas un gabarit interchangeable.

### Registre de couverture obligatoire

Inventorie toutes les exigences actives, les rôles, architectures d'établissement (un site, complexe multi-cycles, groupe multisite; école sans ERP, ERP SCHOOL, ERP tiers CONNECT), profils, cycles, droits, formules, destinations, sous-pages, états, dialogues, bottom sheets, formulaires, notifications, transitions, vues hors connexion/erreur/conflit/refus/chargement/vide/permission, thèmes et langues. Relie chaque exigence et recette déjà définies (§32, §43, §47–54, BMS, FAM09-01 à FAM09-20, TRF-01 à TRF-15, autres obligations actives) à un identifiant stable de parcours et une preuve; inventorie toute obligation découverte qui manque au registre sans inventer de total. Une page d'accueil n'est jamais le parcours entier. Maquette haute fidélité individuelle par destination et variante substantielle, storyboards de mouvement pour toutes les interactions complexes, preuve de la page réelle au même SHA. Pour chaque élément, identifier existant qualifié, réutilisable, à corriger, à construire, à qualifier ou hors périmètre motivé. Ne pas compter une même capture comme plusieurs preuves sans justifier exactement les états visibles.

## 55.2 Référentiel vidéo exhaustif : GitHub ET stockage du compte ChatGPT

Obligation : consulter le dossier VIDEOS du repo FAMILLE-NAXA **et** les vidéos de référence ajoutées par Mayak dans le stockage de son compte ChatGPT. Vérifier les deux sources au démarrage et toute nouvelle référence ajoutée. Au relevé du 22/12/2026, le dossier GitHub main comporte **12 MP4 + README**. Le relevé du stockage du compte (fichiers MP4 téléversés) comporte **78 entrées**, regroupables sur métadonnées en 21 familles apparentes ; il existe de nombreux doublons et recoupements avec GitHub (notamment Wueprey, Zee Palm Booking, Doctor App, DailyFlutterUI, Code & Chill, POS et Beauty Cream). Ne pas confondre nombre de fichiers et nombre de contenus distincts : contrôler titre, taille, durée et empreinte binaire avant déduplication et ne jamais omettre une variante réellement différente. Voir les vidéos, pas seulement leur titre. Une référence inaccessible est consignée, jamais prétendue vue. Ne bloque pas les lots indépendants. Si l'exécution n'a pas accès à une vidéo du stockage, utiliser un accès autorisé fourni par le compte ou demander uniquement le fichier réellement indispensable; ne publier ni copier des vidéos tierces vers un périmètre non autorisé. Aucune obligation d'importer une vidéo dans GitHub simplement pour établir ce référentiel.

### 55.2.1 Corpus GitHub — 12 références à analyser

| Référence | Principe à contrôler et adaptation éducative |
|---|---|
| Zee Palm Labs · Booking App | Photos, recherche immersive, fiche, continuité vers créneau; SCHOOL FINDER, visites et rendez-vous avec enseignant/administration. |
| Sabir Developer · Doctor App | Dashboard, apparition chiffrée, jauges, courbes, sélection et confirmation; Academic Radar, cohortes, présence, compétences, pilotage, progression. |
| DailyFlutterUI · Live Tracking | Frise, états évolutifs, recherche, carte, trajectoire; trajet scolaire réel, départ/retour événement et transfert, pas de position fabriquée. |
| DailyFlutterUI · Dark Mode Transformation | Transformation claire/sombre continue, lisibilité, conservation du contexte, statut système. |
| Kree8 Studios · Beauty Cream | Photographies HD, plans, objets détourés sans contour, profondeur, parallax, scroll; annuaire des écoles, KNOWLEDGE, événements et fiche de formation. |
| Clic Droit · 10 animations | Bibliothèque des dix micro-interactions §55.8, adaptées à Compose. |
| Code & Chill · 4 Boxes, One Ring | Saisie OTP avec retour fluide, validation réelle et erreur claire; aucune animation ne change la règle de connexion. |
| Code & Chill · Liquid Login Form | Continuité du login, première connexion et choix de profil/cycle; jamais au détriment du focus, saisie ou accessibilité. |
| Code & Chill · Delete Button | Retour cinématique après suppression autorisée et confirmée, jamais pour masquer l'enjeu ou effacer un dossier officiel immuable. |
| Flutter Billing App · Scan POS, Offline, Print Receipt | Scanner, panier/quantité, récapitulatif et récépissé; badge/QR autorisé, inventaire bibliothèque et boutique, justificatifs et reprise hors ligne selon règles, pas de paiement fantôme. |
| UX/UI Brainy · Build the Pizza | Composition progressive de choix et mise à jour d'un récapitulatif; dossier d'admission, paramètres de service ou événement, lot de manuels et panier autorisé; aucune 3D inutile. |
| Wueprey · QR/NFC et fidélité | QR et transitions vers une fiche mobile, indicateur de suivi, feedback; activation tuteur, vérification de document et invitation uniquement si prévus, sans surveillance/géolocalisation ou gamification scolaire non autorisées. |

### 55.2.2 Stockage ChatGPT — références additionnelles et doublons

Les sept vidéos du 22 décembre comprennent Wueprey (mêmes titre/taille que GitHub, contrôler l'empreinte) et :
- Maxence Foulon · QR sur reçu, ouverture de carte/service, retour différencié et étape suivante : accès au justificatif, invitation, progression ou retour au dossier; pas de récompense à un enfant pour une transaction.
- Panthera Cards · carte de points/tampons et campagnes : clarté du parcours d'activation, messages et confirmations, modèles et ciblage autorisés; aucune campagne intrusive, promesse de revenu, point, score d'élève ou offre commerciale ajoutés sans mandat.
- Revoila · QR, inscription rapide, déploiement de carte, publication et notification : passage sans friction à COMMUNICATION/FAMILY, lien tuteur vérifié toujours obligatoire; pas de compte anonyme accédant à des mineurs.
- Fidélia · carte, progression discrète, échéance et recommandation : rappels scolaires pertinents d'une échéance réelle et visibilité d'étapes; aucun système de fidélité commercial importé en milieu scolaire.
- FideleFlow · déclenchement ciblé, fréquence, action contextuelle : rappels météo, événement, rendez-vous et devoirs utiles; aucune géolocalisation personnelle des enfants, aucun message ou parrainage non autorisé.
- Zee Palm Labs · Uber Eats redesign : recherche animée, hero, transitions entre liste/fiche/choix, carte et suivi d'état; SCHOOL FINDER, catalogue KNOWLEDGE/BMS, panier de fournitures si applicable, déplacement du bus autorisé et fiche événement, pas de trajet inventé.

Autres familles repérées dans le stockage : MINT labs (Digital Studio, identité éditoriale et composition visuelle), Design with Azhar (sept patterns de navigation à comparer au besoin, sans changer l'exigence des cinq onglets), Ilias Miah (automatisations/alertes et lisibilité du pilotage ; aucune crypto, transaction automatique ni mécanisme financier absent), Divan Raj (adaptation de dashboard à plusieurs écrans), Web Designer (site de studio : hiérarchie, photos et profondeur, pas de refonte web). Ce sont des **pistes à confirmer par visionnage**. Les nombreux doublons du 15 décembre et des dates précédentes sont recontrôlés; rechercher aussi les autres formats vidéo et nouveaux fichiers pertinents. Les références web/marketing ne justifient pas de création de fonctionnalité hors CDC. N'utiliser que les principes visuels/comportementaux compatibles avec un produit éducatif et le droit, jamais une marque ni contenu source non autorisé.

Pour chaque contenu unique, rendre une ligne : nom exact/hash/source et version, durée, passage horodaté et capture du geste si autorisé, composition, mouvement, problème UX résolu, destination(s) NAXA Edu ciblée(s), décision (retenu, transposé, non applicable motivé), méthode Compose et preuve de qualification. L'analyse de fidélisation déjà effectuée sert de capitalisation, pas de preuve de visionnage de toutes les références. Chaque effet pertinent est réinterprété. Le registre vidéo doit couvrir la totalité des références accessibles des deux emplacements, pas un échantillonnage limité à quatre vidéos. Le rendu n'est pas une copie Flutter/web ni une démo de référence; il doit rester NAXA Edu.

## 55.3 Direction artistique, identité et langage

Proposition artistique de travail à harmoniser avec le logo officiel déjà arrêté s'il existe : blanc #FFFFFF (surface et lisibilité), bleu encre #16345E (confiance et structure), jaune solaire #F5C841 (énergie et sélection, sur texte contrasté). **Cinq accents secondaires** : vert forêt #1F7A4D (confirmation réelle), ambre #995800 (attente/alerte à vérifier), rouge signal #C62838 (incident/refus), violet iris #6845B5 (comparaison et connaissance), ardoise #526171 (historique/neutre). Ne pas présenter la proposition comme une modification de logo validée; inventorier les ressources NAXA Edu dans le repo (dont dossier NAXA Edu des logos), identifier les assets réellement officiels et conserver ceux-ci. Si charte officielle différente, suivre les tokens approuvés, transposer ces usages et documenter. Pas de nouvelle signature visuelle imposée au logo existant. Blanc dominant en clair, bleu encre sombre et surfaces stratifiées en sombre, accents concentrés dans les données/mouvements; ne pas transformer la couleur en décor partout. Variantes de contraste pour texte/icônes/états; couleurs jamais seul vecteur de statut.

Manrope cohérente, chiffres tabulaires, tailles adaptatives, grille d'espacement, rythme éditorial, respect des contenus longs et langues, contrastes suffisants, cibles tactiles au moins 48dp, RTL et polices pour langues effectivement prévues/activées. Construire des tokens versionnés de couleur, typographie, espace, forme, élévation, mouvement, durées, courbes, focus, pressé/actif/désactivé/erreur. Donner de la place aux informations importantes pour le parent: un état de présence ou une convocation urgente ne doit pas être masqué par un hero décoratif. Dans l'annuaire, fiche école, ressource éducative, événement ou découverte, utiliser de vraies photos HD autorisées et contextualisées au Cameroun : bâtiments, classes et espaces scolaires, ateliers, formations, ouvrages, activités et scènes d'accompagnement (modèles autorisés), plans séparés, masques, profondeur, dégradé photographique vers le blanc, prolongement derrière zone système quand cela sert l'expérience. Distinguer illustration et réalité; aucun portrait/dossier/photo de mineur non autorisé, aucune identification de mineur dans un fond de tableau de bord, pas de photo fictive présentée comme un établissement réel. Sur pointage, finance, saisie de notes et alertes urgentes : priorité à la tâche, aucune photo envahissante.

Auditer **tous les textes**, langues FR/EN complètes et autres langues validées, navigation et sous-pages, confirmations, messages, documents, notifications (y compris écran verrouillé), abonnements, aide contextuelle, menus et tiroir. Vocabulaire école/parent selon cycle, adulte « Mon parcours », « Mon module », « Mon stage » plutôt que « Votre enfant »; « Absence à justifier », « Bulletin provisoire », « Reçu importé », « Votre demande de transfert est en cours d'examen » et non phrases marketing ou techniques. Distinguer inconnu, non applicable, source ancienne, accès refusé et état vide; ne pas présumer une note de zéro, un élève absent, un trajet ou une date. Ne pas exposer les erreurs backend, code, identifiants techniques ou termes « payload », « RPC », « module activé », « workflow »; préciser l'action utile au lecteur. Un bouton nomme l'action effective, pas l'animation.

## 55.4 Architecture produit et parcours métier 360°

### 55.4.1 École, complexe, groupe, école sans ERP et école tierce connectée

L'expérience doit présenter le périmètre selon les droits et la configuration effective, pas selon un simple modèle de compte. SCHOOL ERP complet payant : forfaits d'effectifs approuvés, coûts tiers distincts, groupes consolidés et sites autonomes; COMMUNICATION et notre API CONNECT gratuits, même école sans ERP / déjà cliente d'un concurrent. Dans l'espace gratuit, **toutes** les fonctions relationnelles sont utilisables (publication, messages, documents, événements, météo, tuteurs, enseignants concernés, convocations, transferts, informations scolaires communicables par saisie/import/connecteur autorisé). L'école ne doit pas acheter un ERP pour communiquer avec les parents. Afficher la source, fraîcheur et statut des données issues du logiciel tiers, l'intégration et ses erreurs/états, la certification et révocation dans les espaces habilités, jamais la clé du connecteur ou données privées d'autres écoles. Ne pas créer un parcours improbable où le parent doit choisir son fournisseur, saisir des codes API ou payer une communication déjà incluse. SCHOOL conserve son moteur gestion/administration; distinguer vues relationnelles et écritures ERP, vues promotrices groupe et vues de chaque site; aucun compte sans profil vérifié ni rôle fictif.

### 55.4.2 FAMILY et apprenant — expérience adaptive par cycle et contexte

- Maternelle/pré-scolaire : expérience rassurante, claire et privée, arrivée/sortie/autorisation de récupération, activités d'éveil, repas/sieste si observés, communication avec équipe, météo et consignes/incident. Révèle le déroulement réel sans afficher d'indicateurs académiques non applicables.
- Primaire : rythme de journée, matières/classes, enseignant(s), devoir/leçon, cours réalisé, évaluations adaptées, compétences/progrès, cantine, transport, sorties, communication et documents.
- Secondaire : matières, enseignants affectés, notes diffusées, moyennes, rang provisoire autorisé, bulletin vivant, devoirs, contrôles/examens, FENASCO, événements/discipline, orientation, passeport, CarteScolaire/MINESEC/DECC/OBC/GCE; FR/EN et autres sous-systèmes selon l'école.
- Formation professionnelle/technique : apprenant adulte autonome ou mineur avec tuteur vérifié selon droits, modules/ateliers/formateurs, compétences pratiques, horaires, assiduité, travaux, stages/alternance, évaluations théoriques/pratiques, certificats et échéances, frais, communication, conditions de sécurité; adaptation selon sessions/périodes réelles, pas de mots « enfant » ou « trimestre » inappropriés. Les formules individuelles/familiales et l'historique de formation correspondent aux décisions validées (§54.11, §54.15, §54.18).
- Multi-enfants, multi-cycles, multi-écoles et multi-ERP : accueil familial avec sélection contextuelle sans perte de scroll, états de l'enfant/compte et accès distincts. Une seule identité par personne, contexte clairement visible dans opérations sensibles, aucune fuite au changement d'école ou compte. Parent d'élèves maternelle et secondaire sur la même interface adaptative, sans fusion de données incompatibles. Notifications ciblées, choix de l'enfant, droits de garde et majeur autonome; pas de surveillance permanente, profilage émotionnel ou jugement automatisé.

Couvrir la première connexion et activation liée au tuteur, compte privé, rôles et délégations, invitation QR/code selon autorisation, récupération, révocation et changements de cycle/établissement, accueil multi-enfants, droits parentaux, accès apprenant, historique. Préserve toutes les fonctions relationnelles gratuites et toutes les décisions de tarification : Gratuit, Accès 500 FCFA/mois familial et Premium 1000 FCFA/mois familial (tous enfants vérifiés, même multi-écoles), annuel scolaire 4000/8000, octobre-juin, continuation gratuite juil.–sept., essai Premium sept jours et retour Gratuit si absence d'abonnement volontaire; formation 1/3/6/9/12 mois selon pass validés, sans calendrier scolaire artificiel. UX abonnement et changement de formule transparent, prix exact, fin d'essai et droits du compte, pas de prélèvement forcé, pas de paywall sur sécurité, notes/bullets et communications déjà gratuites, données ou documents légitimement accessibles. Ne pas retirer la bourse aux livres ou COMMUNITY pour créer artificiellement du Premium, ne pas afficher une grille de prix antérieure. Premium ne modifie pas les droits. Couvre les tableaux/conseils avancés et le service IA seulement selon accès, règles, autorisations et coût accepté; absence de service clairement indiquée.

### 55.4.3 Parcours spécifiques FAMILY, COMMUNICATION, services et apprentissage (toutes variantes)

1. **Aujourd'hui et présence** : programme prévu/dispensé, présence portail/classe, arrivée/sortie/retrait autorisé, changement de cours/enseignant, bus, incident, urgence/absence/retard et justification. Timeline factuelle, heure réelle, état source et notification. Météo intelligente, plage horaire, recommandation et événement rattaché à l'école/lieu, distinction prévision/alerte officielle/consigne école, pas de position enfant. Prendre en compte fratries, sorties et internat. Aucune alerte sensible dans écran verrouillé non autorisé.
2. **Scolarité & apprentissage** : liste des enseignants, matières, planning, capsule vidéo et devoirs, cahier de textes, évaluation, note publiée/corrigée, rang provisoire ACADEMIC RADAR avec couverture et période, bulletin provisoire puis officiel, PDF, téléchargement, appréciations, compétences, objectifs, rattrapage, révision, le livret historique et passeport; orientations et décisions humaines. Graphiques, comparaisons par enfant/période et cohorte comparable autorisée; pas de tableau nominatif des autres enfants. Révision/assistant IA et contenus autorisés, états incertains et recommandation explicable. Aucun score de dangerosité, de personnalité ou diagnostic automatisé; progression adaptée au cycle, pas de compétition artificielle.
3. **Vie scolaire et protection** : sécurité, discipline, sanctions motivées et recours, félicitations, événements, relations/observations factuelles, santé/infirmerie selon droits, repas prévu/servi/observé, présence nuit, cantine, transport, autorisations et preuves. FENASCO et interclasses, 11 février, 20 mai, compétition, activités, excursions, cérémonies, rôles, répétitions, matériel et équipement, coût et échéance, horaires, présence, transport, encadrement, retour et récupération, résultats et médias autorisés. L'événement a trois phases avant/pendant/après, avec transitions liées aux faits; aucune position, score, incident, repas, résultat ou autorisation inventé. Bus uniquement sur trajet actif de l'enfant effectivement à bord, dernière position connue/ETA uniquement si attestées, pas de GPS individuel; alertes d'urgence prioritaires et actions accessibles. Les états santé/discipline sont privés et non décoratifs.
4. **Messages, babillard, COMMUNITY, APE/APEЕ** : fil officiel distinct de discussions et du fil ministère, annonces, règlement intérieur, pièces, commentaires/réactions, sondage, entraide, communauté par école/classe/groupe autorisé, recherche, modération, signalement/recours, conversations parent-enseignant et direction/surveillant/secrétariat selon affectation réelle, accusé, disponibilité, réponse et accès aux pièces. APE : page, bureau et mandat, invitations, réunions, ordre du jour, confirmation/participation, présentiel/hybride/visioconférence si autorisée, salle d'attente, rapport, résolutions, cotisations distinctes, reçus/contrôle de droits et transparence des projets. Convocation confidentielle complète : motif communicable, date, lieu/lien, document, réponse/replanification, présence, compte rendu, historique. Réutiliser WideMeet là où prévu et autorisé; pas de service tiers payant, enregistrement de réunion ou IA non autorisé. Aucun chat privé adulte/mineur non encadré.
5. **SCHOOL FINDER & SMART ENROLL** : découverte par photographie réelle/illustration clairement signalée, recherche locale par critères vérifiés, comparaison, profil école et offres de rentrée, places et services déclarés, bourses, budget, visite, rendez-vous, demande, admission et réinscription. Ne pas transmettre une simple recherche à l'école actuelle; état distinct candidature/visite/admission. Portails officiels par HTTPS Custom Tabs, provenance et rôle. Formulaire segmenté par cycle, données préremplies utiles, pièces et vérifications, brouillon et relecture. Préserver la recherche conversationnelle selon droits et autorisations, aucune hallucination de prix, place ou agrément.
6. **TRANSFERT 360** : totalité des étapes du §54.14. École source, destination, choix/date/validation/consentement, documents et dossier portable, état préinscription, admission, connexion ERP tiers, export/import sécurisé, pont CarteScolaire et état officiel distinct. Fiche et timeline côté familles, file et gestion origine/accueil, rôle promoteur, états incomplets, rejet, complément, attente officielle, retour/annulation, réparation, fratrie, transfert sans ERP connecté, maintien historique et nouvelle école. Badge, horaires, accès et notifications changent seulement à effet réellement confirmé. Une animation ne valide ni transfert, ni paiement, ni autorisation.
7. **KNOWLEDGE, bibliothèque et BOOK EXCHANGE** : recherche, filtre secteur/cycle/niveau/matière, fiche de livre/ressource, lecture autorisée, audio, vidéos, favoris, historique, annales et corrigés; licence et source, téléchargements licites. Bibliothèque physique : catalogue, disponibilité, réservations, prêts, retours, reçus/frais seulement autorisés. BMS : offre livre ou lot, catalogue/édition/ISBN et état réel, photo autorisée, demande, correspondance, troc simple et compensé, vente occasion, don, échange interétablissements consentis, sauvegarde, alertes de correspondance, réservation atomique, proposition/acceptation/refus, rendez-vous de remise entre adultes, confirmation bilatérale, litige/modération, pas de collecte de fonds non autorisée. Les extensions BMS-11 à 17 gratuites sont maintenues; aucun badge marchand, récompense enfant ou commission inventée.
8. **OPPORTUNITIES et orientation** : offres tutorat, formation, concours, stages, certifications et opportunités, profil fournisseur vérifié, source/prix/conditions, recherche et candidature, approbation du tuteur pour mineur, statut/réponse, publication partenaire et modération; affichage transparent des contenus sponsorisés si déjà autorisés. Aucun emploi/admission promis, aucun contact direct non encadré. Compétences et aspirations compilées seulement si autorisées, pas de score opaque.
9. **Services administratifs et finances parentales** : dossier et documents, certificats, bulletins, justificatifs et téléchargement officiel, MINESEC/CarteScolaire, vérification des paiements, échéances et reçu, demande, contrôle et statut, distinction preuve importée/paiement confirmé; demande de transfert, documents et statut officiel sans simuler un dépôt. Paiement privé uniquement via mécanismes déjà autorisés, montants authentiques, aucune animation de chiffres ambiguë ni paiement inventé. Transport, cantine, boutique, bibliothèque, internat : catalogue/commande/déclarations/retours et reçus selon droits; ne pas ajouter des opérations hors périmètre. Actualités ministérielles : fil NAXA avec source, date, document, lien organisme officiel, pas fausse identité publique. Reprise réseau, droits et transactions intactes.

### 55.4.4 TEACHER SPACE, personnels et directions

Enseignant : planning, programme, classes/matières réellement attribuées, préparation filmée autorisée, progression, devoirs, présence et rattrapage, saisie/scan de copies autorisé, lecture/validation des notes, diffusion, correction versionnée, bulletins/compétences, communication et convocations, réserves pédagogiques, remédiation et appréciations humaines. Interface de travail rapide avec contexte de classe et de matière, grille de notes mobile adaptée, scan et aperçu ciblés, mécanisme d'annulation, doublons et permissions. Ne pas afficher les dossiers de santé/finance/discipline détaillés à un enseignant non habilité.

Direction, promoteur, directeur/chef d'établissement, scolarité, secrétaire, censeur, surveillant, finance, comptable, RH, achat/stock, responsable cantine/transport/internat/bibliothèque, infirmerie, sécurité, administration et autres rôles réellement définis : admission et transfert, classe/affectation/programme, formateurs, documents/bulletins, présences, incidents, organisation des événements, caisse/frais, justificatifs, recouvrement et rapports, achats et services, RH/paie, patrimoine, reporting et gouvernance selon droit; horaires, cursus, clubs et réunions, accès parents, inscription et droits, compte et établissement; sécurité de site, prise en charge, départ et retour, badges/QR. Le périmètre promotrice groupe permet consolidation autorisée, pas accès systématique à chaque donnée sensible. Relations gratuité école-parent accessibles même sans ERP. L'espace APE et partenaires doit être conçu comme rôle distinct, pas un onglet caché derrière un compte parent. Administration NAXA : support et actualités, vérification des partenaires/CONNECT, modération, journaux et erreurs sans dossier personnel excessif ni décisions publiques fictives. Prouver toutes les tâches utiles au rôle, y compris états de refus, de droits et de session; aucune tâche non prévue n'est ajoutée pour remplir une grille.

## 55.5 Architecture native, cinq onglets et navigation multi-contextes

Kotlin et Jetpack Compose natif; Material Design 3/Material You lorsque compatible avec charte; Jetpack Navigation 3 après audit SDK, compatibilité et contrats; Edge-to-Edge, Predictive Back, Shared Element/Shared Bounds, AnimatedContent, animations contextuelles, menus ancrés, bottom sheets, retour haptique, clair/sombre, restauration d'état, notifications, liens directs. Aucun WebView pour imiter un écran Android; pages officielles via navigateur/Custom Tab vérifiée, retour au contexte. Ne pas introduire une migration coûteuse ni supprimer les routes existantes sous prétexte graphique.

**Exactement cinq onglets inférieurs** dans les espaces de travail principaux prévus. Détermine toi-même leurs intitulés et destinations à partir du registre réel de tâches, des rôles et des droits de chaque configuration. Ne demande pas à Mayak lesquels. Couvre famille, apprenant, école et professionnel sans cinq placeholders, modules fictifs, onglet de remplissage, destination interdite ou duplication. Si une variante de premier accès/connexion ou écran modal ne constitue pas un espace de travail, adapte la présence de la barre à sa fonction. Le tiroir, actions rapides et filtres ne comptent pas comme onglets. Anime indicateur actif, symbole et libellé sans déplacer les cibles; chaque onglet conserve pile native, scroll, sélection, contexte enfant/école/site, filtres et brouillons autorisés; restaurer à reprise du processus ou d'un lien entrant sans fuite. Seconde pression, double tap et navigation rapide ne rejouent ni un événement, ni une opération. Gérer clavier, insets, découpe, gestuelle système, panneau, dialogue, texte agrandi et layout adaptatif téléphone/tablette/rotation selon besoin. Les onglets n'occultent jamais un CTA, message d'erreur, total ou bouton système; navigation clavier et TalkBack.

### 55.5.1 En-tête Android obligatoire

- **Deux traits** horizontaux à gauche, trait supérieur plus long, alignement à gauche, sans effet décoratif; bouton accessible qui ouvre le tiroir latéral. Le tiroir affiche le profil, l'école ou l'enfant actif selon droit et conserve une navigation claire sans listes fantômes. Au glissement, panneau, voile et contenu suivent le doigt; annulation et inversion fluides, focus de retour au déclencheur.
- **Trois points verticaux ⋮** distincts en haut à droite : menu contextuel ancré au déclencheur, seulement actions utiles et autorisées du contexte; pas de menu vide de décoration ni d'action destructive ambiguë. Maintenir une affordance visible et accessible là où nécessaire. Pas de flèche de retour générique sur chaque page; retour système et alternative utile selon parcours.
- **Barre d'état Android vraie et transparente** : le contenu/fond défile visuellement derrière l'heure, réseau, batterie et pourcentage si activé par l'OS. Ajuster dynamique du contraste des indicateurs sans recréer ces éléments, placer actions tactiles correctement sous les zones système. Hero peut se prolonger sous la barre système; aucune interaction masquée ou chevauchement icône/cutout. Protéger textes/surface selon fond clair/sombre et scroll continu. Prouver vidéo du défilement derrière vraie barre d'état, en-tête à deux traits et ⋮, ouverture/fermeture et accès autorisé avec TalkBack, en clair/sombre et texte agrandi.

## 55.6 Immersion intégrale, transitions et scroll animé

Aucun détail n'est hors audit du splash natif au dernier reçu, de la date dans une convocation à l'erreur d'un champ de formulaire. Concevoir système de mouvement commun; chaque objet/trajet a déclencheur, courbe, durée, sens, destination inverse, interruption, état final, réduction de mouvement, preuve. Le mouvement raconte l'intention, ne remplace jamais la vérité métier.

- Démarrage : révélation sobre d'identité dans splash natif puis bon état réel (auth, lien, accueil, réinitialisation); pas de délai artificiel pour logo. Première connexion, login OTP, changement de profil, liaison d'enfant et confirmation : progression claire, focus et clavier stables, états refus/expiration, réversible; aucun code ou token affiché inutilement.
- Scroll immersif : hero photo ou illustration se replie progressivement en titre/repère stable, continuité Edge-to-Edge et barre d'état; parallaxe contrôlée et révélation de l'information visible, pas d'effet répétitif. Agenda/emploi du temps fixe date, école/enfant; note/bulletin garde période, matière et état; caisse garde montant; bourse conserve recherche/filtres; école finder conserve position/critères; dossier garde référence/étape; carte conserve contrôle utilisateur. En sens inverse, retrouve le visuel et contexte initial, pagination/reprise rafraîchissement sans jitter et sans saut de scroll; pas d'animation qui réinitialise un onglet.
- Navigation : Shared Element ou Shared Bounds pour fiche école, livre, ressource, enseignant, enfant, événement; transformation de container pour carte vers détail ou liste vers fiche; Shared Axis pour étapes admission/transfert/rendez-vous/paiement, sens métier; Fade Through/fondu court pour contexte distinct logo/onglet/rôle, afficher changement de site/classe. Animation aller-retour du bon élément, retour à sa position réelle; si la source disparaît, fallback sûr plutôt que saut ou donnée obsolète. Un enfant change de cycle : conserver identité et choix, montrer contexte sans transition qui révèle un dossier d'un autre enfant.
- **Predictive Back réel** : aperçu de la destination sous le doigt, progression du geste, annulation à mi-course, relâchement valide selon contrat; pas d'équivalent approximatif via bouton retour ou animation décorative. Tester piles des cinq onglets, deep links, école/parent, formulaire non enregistré, clavier, drawer, sheet, menu/conversation, document preview. Prévenir geste de bord du tiroir en conflit avec retour système. Un geste de retour, annulation ou fermeture n'exécute aucune opération métier ni envoi/acceptation de consentement.
- Menus/panneaux/dialogues : menu ⋮ qui émerge du point réel d'ancrage, bottom sheet contextuelle (filtres, enfant, site, période, langue, sélection, preuve) avec clavier et focus conservé. Feuille élargie seulement si utile, gestes de fermeture annulables, pas de action de validation cachée derrière un swipe. Recherche en place, accessibilité, résultats réels et état vide clair. Confirmation après résultat relu, retour de haptique parcimonieux; aucune vibration/anime de réussite sur opération encore locale, erreur et validation distinctes.
- Sports, cantine, bus, transferts et admission : progression d'étapes réelle, état actif, étape terminée, attente ou refus, preuve liée; carte uniquement si autorisée et donnée reçue. Météo : micro-animations sobres selon état réel (soleil, nuage, pluie) avec température, heure, source, vigilance toujours lisibles; transition de jour/plage et contexte; jamais de tempête fictive ni animation portrait d'élève; pas de mouvement lorsque mode réduit. Urgence : information et appel autorisé immédiats, pas de transition qui retarde la lecture.
- Documents : aperçus réellement lisibles, haute résolution/zoom accessible, sélection et retour sans perdre dossier ni note; ne jamais montrer une photo sensible à un autre rôle. À la validation d'une note, règlement ou transfert, réutiliser statut réel, ne jamais donner effet positif avant diffusion/confirmation. Animation de fichier transmis distingue dépôt, attente, accepté, rejeté, indisponibilité; progression si mesurée seulement. Messages : animation d'ajout local et accusé de réception distinct, état attente/échec/reprise; pas d'envoi doublé ni saut automatique lors de lecture d'ancien message.
- Durées de cible mesurables : feedback appui 80–180ms, sélection 150–250ms, transitions 250–450ms, jusqu'à 600ms pour geste immersif non bloquant; ressort sans rebond caricatural, mouvement interrompable, repli instantané ou fondu très court quand réduction active. Aucun effet permanent coûteux, répétitif ou bloquant. Le texte reste lisible, stable et accessible pendant toute transition. Mesurer réellement plutôt que prétendre 60 fps à partir d'un aperçu.

## 55.7 Anti-UI générique : interdictions exhaustives

Interdire les signatures visuelles et rédactionnelles automatiques que l'on retrouve dans les apps génériques : contours décoratifs autour de photos/personnes/objets, double liseré, halo lumineux, autocollant; flèches diagonales dans chaque carte, chevrons systématiques, flèche retour sur chaque page; ni carte imbriquée, ni carte pour tout, grille de tuiles répétée, empilement interminable, même composition titre/sous-titre/cartes/bouton partout, kanban systématique, tableaux bureautiques tassés, listes verticales pour toutes fonctions; arrondis/pilules/badges par réflexe, grosses ombres flottantes, verre dépoli omniprésent, blobs, néons, fonds décoratifs à points, dégradés génériques ou confettis sur sauvegarde courante, icônes interchangeables sur carré pastel. Pas de faux dashboard, chiffres sans unité/période/source, jauges décoratives, faux contenu de notes ou photos d'enfants de stock présentées comme des personnes réelles. Pas de formulaires excessivement longs, textes du code, accroches « bienvenue dans votre espace intelligent », « gérez en un clic », « Découvrez... », phrases répétitives, titres artificiels avec tirets ou emojis insignifiants, message « Oups » sans action; ne pas cacher des boutons par effet ou réduire l'accessibilité. Une animation gratuite et identique sur chaque carte ne vaut pas immersion. Ne retire pas les contours de focus, séparateurs utiles, indication de sélection, tri, repères de navigation nécessaires, contrôles système, contrastes et sorties accessibles. Toutes les exceptions sont motivées par une fonction réelle. Conserver le caractère éditorial, profondeur photo et gestes utiles. Contrôle de chaque occurrence au rendu, pas seulement nom du composant; inspecter toutes pages/états/langues/quatre cycles et vues métier, qualifier avant/après visuellement et par interaction. Les exemples de référence ne sont pas des modèles à copier ni des marques à reproduire.

## 55.8 Répertoire de micro-interactions issu des références

Audit exhaustif des dix références du clip Clic Droit, trois Code & Chill et leurs variantes, adapter nativement sans créer une fonction fictive. Chacune doit avoir registre des usages et motif de non-applicabilité quand nécessaire :

1. **LiquidHeart** (si favori d'école/ressource autorisé) : contour, liquide coloré s'élève et onde s'amortit (~800ms); retrait ~250ms et reprise si sauvegarde en erreur. N'utiliser que pour favori explicite, pas notes ou jugement d'enfant.
2. **SquashToggle** : pastille s'étire horizontalement puis retrouve rondeur, couleur piste se propage dans le sens du geste, ~350ms; état réel et alternative accessible, pas d'apparence activée si permission refusée.
3. **SegmentedControl** : indicateur s'étire, bord avant démarre puis arrière rejoint, ~200–320ms; pour périodes, enfant/école, filtres, vue; sélection mesurée dans Compose, stable au redimensionnement.
4. **ExpandingSearchBar** : loupe ronde s'ouvre en barre pilule, texte apparaît sans distorsion, focus et clavier naturels, ~400ms; restauration requête et résultats; fermeture inverse si vide, pas de suppression intempestive de texte.
5. **OriginMenu** : menu/popup sort du vrai point d'ancrage au déclencheur, scale 0.92→1 + fondu 150–200ms, fermeture ~100ms, origin recalculé espace/flip ; focus, clavier, actions destructrices explicites.
6. **SkeletonReveal** : placeholders aux dimensions exactes, shimmer diagonal doux (~1,5s) puis contenu au même emplacement dans le sillage (~400–600ms), sans mise en page sautillante, avec repli statique réduit et message erreur réel. Jamais de boucle si données absentes ou accès refusé.
7. **MorphingButton** : CTA se transforme en progression réelle si connue, sinon indéterminée, puis résultat vérifié (~450ms) ; bouton inactif le temps nécessaire, erreur contextualisée et reprise sans doublon; jamais de pourcentage fictif, confirmation note/paiement/transfert seulement après preuve.
8. **HoldToConfirm** : remplissage rouge progressif sur geste ~1,4s et rétractation si relâché avant; haptique court à réussite métier uniquement; toute suppression irréversible exige confirmation métier distincte et alternative accessible. Ne jamais effacer un livret immuable ou remplacer la demande de consentement.
9. **MagneticButton** : référence de survol non applicable sur Android tactile, adapter par retour pressé discret pour un CTA majeur si approprié, pas de mouvement des cibles tactiles. Aucun ajout de hover artificiel.
10. **VelocityTiltSlider** : bulle qui se penche selon vitesse du geste avec chiffres stables et pivot poignée (max ±25°) puis ressort; uniquement pour filtres budget/distance/quantité réels, alternatif boutons/champ accessible, pas de slider d'une note ou d'un consentement ambigu.
11. **OTP 4 boxes/ring** et **Liquid login** : interpolation de progression des champs et retour de validation, ne jamais faire tourner/masquer le chiffre avant lecture ni exposer OTP; si échec, erreur et reprise. **Delete Button** : le libellé se transforme en retour de suppression confirmé, sans confondre acte de demande et réussite; accessible, pas d'animation lors d'une annulation ou action interdite.

Pour chaque effet : storyboard, déclencheur et raison, parcours aller/retour/interruption, durée/curve, réduction du mouvement, alternative d'action, source, test et vidéo. Ne réutilise pas du code DOM, Flutter ou CSS en pseudo-Android, reconstruis les principes Compose en composants partagés compatibles avec ressources du terminal.

## 55.9 Statistiques colorées et apparition des données — bibliothèque native exhaustive

Les graphiques, jauges, frises, sélecteurs et cartes doivent être **visiblement colorés** et animer les données de manière compréhensible, pas gris par défaut ni décoratifs. Le bleu encre est série principale et étape en cours; jaune solaire repère de sélection, violet iris série comparative, vert forêt état réellement réussi, ambre attente/ancienneté/échéance, rouge incident/refus/retard démontré, ardoise historique/futur/neutre. Prévoir couleurs dans les deux thèmes et alternatives textuelles; catégorie neutre n'est pas rouge par convention. Une couleur ne qualifie jamais un enfant comme « bon/mauvais ». Aucune comparaison nominative des camarades, score d'émotion/dangerosité, mesure non autorisée ou classification stigmatisante. Pour chaque graphique : d'abord titre, unité, source, période, établissement/classe/élève et fraîcheur; révéler données ensuite, légende et valeurs accessibles immédiatement. Première apparition réellement visible, pas de relance par recomposition/retour onglet sans changement. Au changement de période, conserver continuité si données comparables, sinon fondu et nouvelle légende. Distinguer inconnu, zéro, dispense, non publié et non autorisé; aucune donnée fictive. Calculs authentiques et contrôles métier côté source.

### 55.9.1 Les 18 animations métriques, de progression et de suivi

1. Compteur : chiffres tabulaires, interpolation ancienne→nouvelle valeur réelle 180–350ms; afficher montant de frais, note évaluée et transaction exacts immédiatement si défilement pourrait induire en erreur. Pas de compte à rebours d'acceptation inventé.
2. Jauge linéaire : piste neutre, remplissage proportionnel au progrès mesuré, seuil stable, libellé « 18 séances sur 24 » etc, 300–500ms; progression de programme/objectif réellement défini, pas de santé ou personnalité.
3. Jauge circulaire : arc naît en haut horaire, rayon stable, pourcentage réel au centre, restante neutre, 400–600ms; présence/objectif si dénominateur fiable, mise à jour angulaire continue, aucune rotation décorative de l'anneau.
4. Jauge semi-circulaire à seuils : gradation fixe, repère avance selon valeur, seuils configurés et label, 300–500ms; écarts/prévision uniquement si signification claire, pas de jugement enfant.
5. Jauge verticale/liquide : niveau réel bas→haut, légère onde amortie, 400–600ms; capacité de salle/service ou objectif non financier approprié, pas d'oscillation permanente.
6. Segments : chaque segment représente réel état/quantité, futures neutres, actifs bleu, terminées vert, attente ambre, refus rouge; 180–300ms, pas d'avancement automatique; parcours modules/étapes/annexes, distinguer quantités et étapes.
7. Courbe d'évolution : tracé progressif et surface translucide dans teinte série, axes/unités fixes, touch détail et valeur exacte, rupture sur donnée manquante, 350–600ms; notes par période comparable/progression/assiduité/pilotage. Aucun lissage inventé.
8. Sparkline : courbe courte, cobalt/bleu principal, vert/rouge seulement si sens réel et favorable/défavorable établi, état + période, 180–300ms; contexte comparatif exact et texte accessible.
9. Histogramme/barres horizontales : croissance depuis origine vraie, négatif dans bon sens, labels immobiles et échelle commune, 250–450ms; présence par période, répartition par matière, pilotage effectif. Tri stable pendant inspection, pas d'animation aléatoire.
10. Barres empilées : total et segments continus, ordre stable, toucher et légende, 300–500ms; états dossiers/événements, encaissements réellement confirmés par canal si autorisés. Ne pas mélanger déclaration et règlement.
11. Diagramme circulaire plein : balayage continu, angles proportionnels exacts, secteur sélectionné légèrement déplacé + valeur/part/label, 400–600ms; si trop de catégories, barres. Pas de perspective 3D déformante.
12. Anneau de répartition : segments révélés autour du centre total/valeur, ordre stable et légende; 400–600ms; taux de participation/statuts, distinction anneau de distribution vs jauge d'objectif. Aucun rang de l'enfant assimilé à valeur personnelle.
13. Calendrier d'intensité : grille et dates stables, nuances d'une même couleur, légende chiffrée, distinguer zéro/donnée manquante, détail du jour et mois sans perte de date, 250–450ms; charge des évaluations, présence historique ou tâches autorisées.
14. Stepper : ligne progresse après événement métier confirmé, coche et libellé, actif bleu, attente ambre, refus rouge au bon endroit, 200–350ms; admission, transfert, document, paiement et événement sans transformer nombre d'étapes en pourcentage arbitraire.
15. Timeline verticale : événements chronologiques réels avec heure/émetteur et état, ajout mis en évidence sans saut de scroll, 200–350ms; présence, bus, transfert, sanctions/convocation et historique. Événements non renseignés ne sont pas fabriqués.
16. Attente/synchronisation/confirmation : squelette stable ou progression indéterminée, état local ambre avec label, après accusé réel coche verte et référence, erreur et action de reprise dans contexte. Pas de confirmation payée pour une preuve déclarée, de reçu/notes fictifs ni de migration sur mouvement.
17. Carte animée d'ouverture (bus véhicule et lieu d'événement réellement autorisés) : map puis points et tracé calculé, panel statut/dernière actualisation/ETA fiable seulement, retour au contexte sans perte de position. Position enfant individuelle interdite; pas d'affichage trajet privé ni hors plage de droit.
18. Itinéraire et marqueurs : origine/destination distinctes et labels, trait bleu sur trajet réel; partie parcourue colorée uniquement si connue; interpolation courte entre positions réellement reçues, si saut/imprécis réactualiser sans fabriquer une route. Position ancienne en ambre + heure, absence de données -> chronologie ou texte, jamais ligne droite présentée comme trajet. Zoom, recentrage volontaire et commandes accessibles, aucune poursuite caméra forcée ni rotation imposée; mouvement réduit actualisation directe. Arrivée/descente/remise réellement attestées distinct du point géographique; seul événement de prise en charge confirme l'état. Contrôles des droits et trajectoire active.

### 55.9.2 Preuves et contextualisation

Inventorier tous les graphiques des espaces parent/apprenant/enseignant/direction/APE/ERP; choisir la bonne représentation plutôt qu'imposer toutes les animations à toutes les pages. Animations météo authentiques, courbe de température ou probabilité horaire de pluie, agenda consolidé, événements, note/rang provisoire et état coverage, objectifs pédagogiques réels, fréquentation et progression de modules; hiérarchie claire. Pas de prévision économique ou pédagogique si données insuffisantes. Captures et vidéos vérifiant valeur avant/après, changement de période/école/enfant, mode clair/sombre, source, sauts et refus, interruption, absence, repli, réduction mouvement. Tester aussi mauvaise unité, rupture et comparabilité des séries, finance exact, map retard/position absente, autorisation révoquée, zoom/recadrage volontaire. Le nombre animé et la couleur n'ont pas valeur de transaction ou décision.

## 55.10 Performance, accessibilité, protection et compatibilité

Marché camerounais : terminaux modestes, réseau intermittent, français/anglais, différentes tailles/permissions/cycles. Optimiser média, image HD progressive et cache autorisé, lazy lists, pas de chargement effectif ou animation permanente hors écran; mesurer durée de démarrage, images par seconde/recompositions, scroll longue liste, mémoire, consommation réseau/CPU et stabilité (objectif 60 fps appareils adaptés, rendu réduit raisonnable en cas de terminal modeste; mesure réelle, pas résultat supposé). Dégrader effets et qualité graphique seulement, jamais les fonctions métier ou la sécurité. Alternatives textuelles, légendes, cibles 48dp, focus, ordre de lecture, TalkBack, texte agrandi, thèmes et réduction d'animation; ni geste complexe obligatoire ni couleur seule. Les classes, cycles, bourses/options et langues réelles sont configurables, sans traductions tronquées. Contrôler clavier, navigation hors ligne, redémarrage, suppression de cache selon droit, autorisation et données d'un ancien compte ou établissement. Historique local chiffré et scope strict, brouillon local clairement différent d'un état réellement relu/confirmé, replay et double clic ne dupliquent pas opérations. Notifications confidentielles, accès temporaire/révoqué, protection mineurs et autorisations légales ; ne jamais exposer fiches/notes/états santé, données de garde, incidents intimes, tiers, coordonnées, informations privées ou identité à un autre rôle. Aucune géolocalisation secrète, profilage stigmatisant, surveillance intrusive, reconnaissance faciale ou IA décidant de sanction/admission. Respecter quelle information est autorisée à la source, y compris ERP tiers et mineurs (loi 2024/017). Aucun ajout d'API payante, service non autorisé, données réelles, paiement officiel déclenché par app ou fausse source météo ; utiliser des données de QA explicites, repli et preuve distincte de l'intégration réelle. La réduction de mouvement ne réduit jamais la fonction.

## 55.11 Stratégie d'exécution : rapide, simultanée, une passe cumulée

Ordre de démarrage compact : relever candidats et dernières preuves, cahier/continuité, corpus vidéo deux emplacements, routes et droits; contre-audit des acquis, référentiel graphique/motion; maquettes et implémentation en parallèle par familles, puis qualification sur même candidat. Définir frontières pour éviter conflits sur navigation, tokens, service d'état ou contrat; un seul responsable de l'intégration finale; combiner contre-audit, recettes et preuves dès le départ. Lancer en parallèle les lots :
1. Navigation/en-tête/tokens/animations et design architecture; 
2. FAMILY et apprenant quatre cycles, accès/abonnements, aujourd'hui/météo/agenda, parcours éducatifs, présence/bus; 
3. COMMUNICATION/CONNECT, COMMUNITY/APE, messages, convocations, publications; 
4. SMART ENROLL/SCHOOL FINDER/TRANSFERT/official bridges/documents et comptes; 
5. KNOWLEDGE/bibliothèque/bourse/opportunités/événements et services; 
6. TEACHER SPACE, établissements/groupes et opérations ERP selon profil; 
7. Recettes, authenticité des données, accessibilité/mouvement/performance et non-régression transversale, avec reprise et contrôles API/SQL autorisés distincts des écrans. 
Chaque lot est un périmètre de tâches, composants et preuves, pas une nouvelle branche indiscriminée. Pendant qu'une recette tourne, poursuis les lots indépendants; avant lancement, audite fixtures, conditions, données, comptes, dépendances, assertions, routes, permissions, test de sortie, capture et candidat afin d'éviter l'échec hâtif. À chaque résultat d'échec : isoler le périmètre et cause, corriger la famille de défauts, vérifier les voisins et relancer ciblé, puis cumul; aucun contrôle sans traitement/réexécution des défauts corrigeables. Ne dupliquer aucun run identique en cours et ne pas relancer inutilement les preuves restées équivalentes. Si dépendance matérielle ou partenaire réellement indisponible, consigne exactement quoi et pourquoi, poursuis autres chantiers. Une seule passe autonome signifie un enchaînement sans interruption artificielle jusqu'à tous les objectifs accessibles; cela ne justifie ni une promesse arbitraire de temps ni du vert simulé. Approfondir un échec sans élargir inutilement les métiers. Respect des quotas et zéro coût supplémentaire. 

## 55.12 Qualification exhaustive et discipline de clôture

Registre par profil, établissement, cycle/sous-système, formule, donnée source, écran, état, geste, effet, matériel, règle métier, résultat relu, test, candidat SHA et preuve. Maquettes haute fidélité individuelles, captures Android réelles et vidéos aller-retour, axes/valeurs authentiques, modes clair/sombre, FR/EN, variantes texte agrandi et TalkBack, réduction de mouvement, gestes système et predictive back réels; vidéos du splash, drawer à deux traits, ⋮, scroll derrière vraie barre d'état, onglets et piles, changements enfant/rôle/site, formulaires/Bottom Sheets, notification/deep link, cue de chargement, stats/stepper/carte, météo, QR activation et document, transfert et all major workflows. Tester UI interactive pour chaque cycle et rôle, pas seulement compilation, rendu fixe, route déclarée, simulation d'état heureux, snapshot ou cas de démonstration. Garder preuves du même candidat et qualifier les chaînes jusqu'au résultat relu : note diffusée, sécurité arrivée/sortie, absence justifiée, message/convocation/autorisation confirmés, école gratuite sans ERP, ERP tiers réellement autorisé distinct d'un simulateur, bourse et réservation/échange/remise/droits, document et paiement confirmé vs déclaré, rendez-vous et admission, transfert et rattachement règlementaire selon cas, abonnement/essai/fin et saison/cycle, droits nouveaux/RLS/compte révoqué, retour hors ligne sans doublon. Comparer maquette et rendu; contre-audit indépendant et contradiction systématique, rechercher régressions, fausses preuves, indicateurs statiques prétendus animés, retour par bouton prétendu prédictif, screenshot unique déclaré parcours complet, faux état métier, fuite d'élève, paywall sécurité, source météo/ERP simulée déclarée réelle, paiement non confirmé présenté réglé, carte inventée, document non officiel prétendu officiel, historique scolaire perdu, double élève/transfert/abonnement, écrans gratuits bloqués derrière licence, dégradation perfs/a11y et perte de fonctionnalité. Lors d'un défaut, appliquer correction et relance directe.

Application des trois statuts **sans exception** :
- **Vert vérifié** : rendu, ergonomie, interactions, navigation, accessibilité, code métier et preuves accessibles qualifiés sur candidat. Unité/compilation seules non suffisantes.
- **Vert autonome, test physique groupé restant** : toute correction/connexion/preuve exécutable sans Mayak est achevée et il reste exclusivement un geste incompressible sur téléphone/appareil réel de Mayak (ex. lecture physique badge, imprimante si applicable). L'essai est explicite non exécuté et **ne bloque jamais le vert global autonome**. Aucun besoin d'envoyer un APK intermédiaire pour chaque point. Préparer une seule fiche de tests physiques : version, rôle, appareil, données de test, procédure, résultat attendu, sécurité.
- **Ouvert** : défaut logiciel, preuve de rendu/mouvement/accessibilité manquante, service non raccordé, données/compte/autorisation partenaire indisponibles, environnement instable, test non lancé ou régression. Ne pas reclasser un manque d'accès, une preuve hébergée manquante ou une maquette comme « physique »; poursuivre tout travail indépendant et documenter exact blocage. Un partenaire tiers, MINESEC, opérateur de paiement ou établissement externe n'est pas déclaré validé par une simulation ou un résultat documentaire.

Actualiser la continuité NAXA Edu après chaque lot significatif : inventaire, candidats, décisions, réutilisations, corrections, écarts, preuves maquettes/captures/vidéos/recettes, état des contraintes et actions résiduelles. Produire une version Android native complète et cohérente, adaptée à ses utilisateurs, pas une simple app de consultation, une coquille Web ou un thème décoratif. La refonte n'est terminée que lorsque tout ce qui peut l'être de manière autonome est réellement conçu, implémenté, connecté, qualifié et prouvé sans régression, avec uniquement les réserves externes et matérielles réellement incompressibles clairement séparées.

**Fin du Prompt maître unifié NAXA Edu.**


# 56. NAXA Edu SMART ADMISSION & EXAM RESULTS — candidatures, listes scannées et publication contrôlée

Décision du porteur du 22 décembre 2026. Compléter SMART ENROLL (§5), SMART GRADING (§9), FAMILY/COMMUNICATION (§10,54), SCHOOL FINDER (§41), transfert (§54.14), prompt maître (§55) et CONNECT (§49–50) par le parcours complet des admissions et résultats d'examens. Un compte autorisé scanne une liste, le système récupère les informations et formalise le document complet ; il peut ensuite le publier après contrôle et validation de son habilitation, sans ressaisie systématique. Ne pas confondre extraction OCR/IA, résultat officiel, décision d'admission, inscription effective et publication. Réutiliser les mécanismes de scan, extraction locale, normalisation, documents, droits, vérification et notifications déjà qualifiés ; ne pas créer de nouvelle facturation pour une annonce/résultat scolaire communicable. COMMUNICATION et CONNECT restent gratuits pour l'école avec/sans ERP ; le parent/apprenant reçoit gratuitement son résultat, avis, document communicable et notification. Les opérations internes d'administration/gestion complète relèvent de SCHOOL selon règles ; aucun paywall sur admission demandée, information publiée ou résultat officiel consultable légitimement. C'est une extension documentaire, aucun développement/recette, soumission officielle ou publication réelle à exécuter sans mandat de reprise.

## 56.1 Périmètre et centres de responsabilité

- Admissions ordinaires : maternelle, primaire, secondaire, formation, réinscriptions, nouvelles candidatures, transferts et admissions sur dossier, visite, places, offres de rentrée, éventuel examen/concours local réellement prévu, acceptation/refus/liste d'attente et formalités. Une candidature est différente d'une admission et d'un transfert/inscription effectifs.
- Examens et concours : concours d'entrée en 6e, Common Entrance et concours d'entrée en 1ère année technique/professionnelle, CEP/FSLC, BEPC, CAP, CAPIEMP/CAPIET lorsque pertinents, Probatoire, Baccalauréat, Brevet de Technicien et autres examens placés sous autorité OBC, GCE Ordinary/Advanced Level, TVE Intermediate/Advanced, certifications/concours professionnels et examens internes approuvés. Référentiel paramétrable par année/session, cycle, langue, type, organisateur, centre, série/filière et règles de l'autorité ; ne pas imposer une liste exhaustive fictive d'examens nationaux ni une nomenclature à un cycle non applicable. Le résultat d'un concours d'entrée positif n'est pas une inscription déjà terminée.
- Organismes : MINEDUB (CEP/FSLC notamment, https://www.minedub.cm/), MINESEC/DECC (BEPC, CAP et concours concernés, https://www.minesec.gov.cm/), OBC (https://officedubac.cm/ ; page de résultats à vérifier par session, y compris https://officedubac.cm/resultats/), GCE Board (https://camgceb.org/), autorités de formation et centres compétents. Les sites sources, actes, modèles et procédures de session sont vérifiés avant diffusion ; ne pas inventer une API, un résultat ou un canal SMS. L'établissement peut publier son propre résultat interne/avis d'admission dans son périmètre et relayer une publication officielle réellement reçue/vérifiée selon autorisation ; il ne se substitue pas à l'autorité d'examen. NAXA peut relayer le lien/communiqué public et sa source authentifiée, pas émettre une liste ou un diplôme à la place de l'État. Les résultats du GCE doivent être recherchés selon les canaux de l'autorité et le centre d'inscription, conformément à ses instructions de session. Aucun résultat réel ni liste nominative publique répliquée sans droits et cadre légal appropriés.

## 56.2 Demandes d'admission de bout en bout

1. Parent/tuteur ou apprenant majeur vérifié consulte SCHOOL FINDER : établissement, places déclarées, cycle/classe/section/filière, frais déclarés perturbations possibles, conditions et pièces, documents, date limite, visites et contact officiel. Recherche privée et comparaison sans transmission au tiers avant action explicite.
2. Dépose une demande de préinscription/admission (nouvelle inscription, retour, transfert, formation courte ou longue) : sélection enfant ou apprenant, données minimales, école/année/classe/formation, pièces réellement exigées, source des documents existants du livret et autorisation de partage ; brouillon, prévisualisation, consentement, transmission volontaire, identifiant/référence et accusé réel. Éviter ressaisie. La demande sans compte SCHOOL reste permise via relation gratuite ; vérifier lien revendiqué entre candidat/tuteur et dossier avant partage de données personnelles. Aucun formulaire officiel envoyé automatiquement à l'État.
3. Service habilité de l'école reçoit file de demandes, tri/filtre et dossier individualisé, identifie doublons, capacité et cohérence de niveau, vérifie pièces à partir des sources et règles applicables, sollicite complément, entretien/test si prévu et autorisé, décision humaine recevable/en examen/attente/conditionnelle/admise/refusée/annulée. Un examen officiel suit son circuit spécifique. Les sélections, critères et places ne sont jamais générés ou modifiés seuls par IA. Parent reçoit réponse, peut compléter, demander rendez-vous et recours/correction selon règles, pas de motif sensible dans notification verrouillée. L'IA peut assister la lecture, non décider l'admission, le rang ou la priorité. Délais inconnus clairement signalés.
4. Liste des candidats/reçus/attente/refus/admis : service autorisé peut saisir, importer fichier structuré ou scanner une liste externe/interne autorisée (§56.3) et la relier aux demandes existantes. Ne créer aucune inscription automatique, dossier d'enfant ou nouveau matricule à partir d'un nom mal lu ; un candidat non rapproché reste en file de vérification. Une absence sur liste des admis ne signifie jamais « refusé » sans preuve de la liste correspondante ou décision approuvée. L'école publie après contrôle des droits et validation des lignes. Distinguer le document de liste et le dossier individuel.
5. Admission acceptée : présenter instructions, échéances/pièces, rendez-vous et formalités officielles s'il y a lieu, frais réels et reçus de leur source, transfert §54.14 si nécessaire ; confirmation d'inscription selon règles existantes, affectation et accès à l'école vérifiés, pas de double inscription. Admission refusée, liste d'attente, date/report ou complément ont un parcours complet, motifs communicables et recours si prévus. Reporter/annuler et notifier sans effacer historique. Protéger recherche, documents et identifiants, révoquer les accès inutiles au dossier. Groupes/multisite : aucune fuite ni admission dans un autre site non habilité. Les centres de formation adaptent session, filière, promotion et durée réelle.

## 56.3 Scan intelligent d'une liste / OCR / import : du document source au document complet

### Saisie minimale, source et confidentialité

Acteur habilité (direction, scolarité, jury interne, secrétariat, agent habilité à recevoir/publier un résultat externe, administration NAXA pour relais public seulement) sélectionne action « Scanner une liste », type (candidats inscrits, convoqués, résultats, admissibles, admis, attente, non-admis explicitement listés, délibération, résultats interne ou officiel) et contexte (établissement/centre, examen, année/session, série/période/source/autorité). Permissions distinctes pour réception, extraction, révision, validation institutionnelle et publication ; possibilité de double contrôle suivant règles de l'établissement. Une personne peut détenir plusieurs droits s'ils sont légalement autorisés, mais l'IA ne valide/publie jamais seule.

Caméra Android avec détection des bords, recadrage, correction de perspective, rotation, éclairage et aperçu, scan plusieurs pages ordonnées, ajout/reprise/remplacement d'une page, détection de flou/contraste/coupure et doublon, compteur pages réelles détectées, boutons accessibles. Prendre en charge photo haute qualité, PDF texte, PDF scanné et import XLSX/CSV lorsque disponibles et autorisés. Lecture des tableaux multi-colonnes/multi-pages, en-têtes et pieds de page répétés, lignes qui se poursuivent, pages inversées, accents, matricules longs, zéros initiaux et caractères proches (O/0, I/1). Préserver original et provenance, pas d'altération du document source. Local/offline brouillon chiffré et cloisonné par institution et compte, aucune soumission/publ exacte si réseau coupé ; ne pas conserver en galerie partagée des listes sensibles par défaut. Priorité OCR local compatible (et parseurs de PDF/tableur existants). Si IA utilisée, seulement Gemini dans socle déjà autorisé, coûts et base juridique vérifiés, sans transmettre de listes personnelles de mineurs à un prestataire externe sans autorisation préalable et minimisation/contrat requis ; repli lecture déterministe et révision humaine sur appareil. Aucune dépense, scraping site privé, prise de contrôle OTP ou mécanisme de consultation officiel non autorisé.

### Extraction structurée et vérifications

Produire une table proposée et un rapport de contrôle : documents source/session/version, pages, lignes lues/non lues, champs extraits et niveau de confiance/origine page/zone, lignes ambiguës, candidats connus/non rapprochés, doublons et incohérences. Modèle canonique paramétrable : numéro de candidature/examen/matricule (respecter identifiants différents), noms et prénoms **si strictement nécessaires**, école/centre/session, classe/filière/examen, résultat exact publié (admissible/admis/ajourné/absent/refusé/liste d'attente etc. selon source), note/mention/rang uniquement si la liste les comporte et si l'acteur/destinataire y a droit, conditions/date éventuelles, statut vérification et provenances. Ne pas inventer les champs absents : « Non renseigné », « Illisible », « À vérifier », « Non publié » ; les codes de statut propres à l'examen sont conservés et explicités selon référentiel vérifié, ne pas assimiler « absent d'une liste » ou un zéro mal lu à un échec. Ne pas recalculer un résultat officiel à partir d'une moyenne supposée. Les correspondances d'identifiant exact + contexte + autorisation de dossier peuvent être proposées, jamais rattachement sur nom seul ; doublons, homonymes, conflit matricule/code, candidat non scolarisé, ancien compte, contexte divergent ou ligne partielle exigent arbitrage humain. Les résultats de tiers ne doivent pas intégrer les élèves hors école concernée.

Interface de contrôle : aperçu original à gauche/haut ou volet adaptable, table structurée sélectionnable avec surlignage de la zone source/ligne, zoom, filtre « à vérifier », navigation page précédente/suivante, détail champs, modifier avec motif, ajouter une ligne uniquement à partir de preuve autorisée, corriger l'ordre et doublon sans supprimer silencieusement une ligne légitime, statistiques de couverture (pages/lignes vérifiées, non lues, rejets). Chaque ligne conserve version, acteur, date, source avant/après et preuve de correction. Éditeur adapté mobile, pas de tableau bureautique tassé ; édition par fiche et aperçu page, liste virtuelle/tableau large en paysage lorsque pertinent. Contrôle de total lignes si présent, rapprochement avec la liste de référence et signalement de page manquante ; aucun bouton « Tout publier » qui inclut les lignes à vérifier. Permettre de valider groupe de lignes uniquement pour les lignes revues et concordantes, après récapitulatif explicite ; le système affiche les lignes exclues et motif. Une réussite d'OCR à 100 % affirmée n'est pas une garantie de l'authenticité du résultat.

### Formalisation document, validation et publication

À partir des lignes contrôlées, générer un **document complet, éditable avant validation** : en-tête Campus237/établissement (logo seulement autorisé), titre exact, type examen/admission, session/année, date/centre, organisme émetteur et référence/source/document d'origine, pagination, catégories, listes ordonnées, colonnes autorisées, totaux correspondant aux lignes effectivement incluses, avertissement si liste partielle, version, état « Brouillon / À vérifier / Validé / Publié / Rectifié / Retiré », identité/fonction du validateur selon droit, date/heure de publication et empreinte d'intégrité. Prévisualisation et PDF lisible/accessible, option export CSV/XLSX seulement pour personnel autorisé, document individuel de résultat/avis d'admission distinct. La formalisation est une transcription structurée NAXA Edu ; ne pas reproduire un sceau/signature d'autorité ni prétendre que le PDF est un diplôme, certificat officiel ou substitut au reçu/attestation de l'État. Joindre ou pointer vers le document officiel original lorsque son usage est autorisé. Les documents internes de l'école sont émis/validés par elle selon règle légale; aucune signature simulée. Version et historique suivent §40.

Avant publication : prévisualiser le document et les lignes incluses/exclues, établissement/centre, année/examen, source (interne ou officielle vérifiée), destinataires (parent/tuteur lié, apprenant/candidat autonome vérifié, service scolaire habilité, audience publique uniquement si droit explicite) ; vérifier permissions à nouveau, preuve de publication officielle si relais d'examens externes, validation humaine et confirmation distincte. Ne publier jamais une liste entière de mineurs dans le fil public ou à tous les parents simplement parce qu'un PDF est public ou a été scanné. Par défaut, communication privée du résultat de chaque enfant/candidat effectivement rapproché et autorisé ; annonces agrégées, texte non nominatif et lien officiel public approprié dans le babillard/fil ministère. Distinguer diffusion à ses candidats de publication générale d'un acte source. L'école ne peut diffuser aux parents d'une autre école ni à un candidat non vérifié, même via CONNECT. Les envois, notifications (texte neutre « Un résultat est disponible » sans note ou identité sensible sur verrouillage), acquittements, absence d'abonnement, refus, reprise et rectifications sont traçables. À la publication atomique/versionnée : chaque destinataire ne voit que sa fiche; les lignes non revues/non rapprochées restent en attente et ne sont jamais déclarées publiées, aucun doublon ni décision auto. Préserver document source et versions; corriger par acte rectificatif validé, notifier seulement destinataires affectés, retirer/masquer selon procédure et droits, pas de réécriture silencieuse. Maintenir preuves et durées de conservation justifiées, respect loi camerounaise 2024/017 et droits des mineurs.

## 56.4 Direction UI/UX spécifique à ce parcours (extension du prompt §55)

Écrans haute fidélité à concevoir pour le parent/apprenant : découverte candidature, demande, agenda concours/examens, pièces et état, notification de résultat, résultat individuel, source/année, document et partage/téléchargement autorisé, suite admission/recours/transfert, état non disponible sans conclure échec. Les résultats officiels accessibles restent dans FAMILY Gratuit. Vue personnel : file admissions/concours/résultats par rôle et centre, action « Scanner une liste » avec choix examen/session, capture multi-pages immersive et lisible derrière vraies insets lorsque pertinent, aperçu recadré plein écran, galerie pages, étape reconnaissance/table, champs à vérifier et provenance, validation, document PDF formalisé, aperçu avant publication, choix cible, confirmation réelle, résultat de diffusion, suivi des lignes non publiées, correction/retrait/version. Barre de progression native mesurée pour pages reconnues lorsque connue, sinon indéterminée ; skeleton reveal pour données en attente, stepper et timeline aux seuls événements confirmés, transition du scan vers la zone exacte du document, filtre/contrôle fluide, retour prédictif sans écriture ou envoi automatique, actions explicites « Reprendre le scan », « Vérifier 3 lignes », « Prévisualiser », « Valider », « Publier les résultats validés » et « Corriger la publication ». Afficher données réelles, aucune animation de réussite avant accusé et résultat relu, contraste et textes agrandis, FR/EN et langues prévues, TalkBack, contraste des marqueurs de confidence et alternatives textuelles. Ne pas afficher des couleurs qui stigmatisent un mineur, ne pas mettre publiquement en scène un refus ou un échec et ne pas imposer un effet liquide sur une donnée financière, personnelle ou sensible. L'UNSLOP et les cinq onglets/drawer/⋮/scroll/retour du prompt maître restent applicables. Ne pas construire pendant la présente passe documentaire.

## 56.5 Recettes EXAM-01 à EXAM-12 (FAM09-21, à programmer)

| ID | Preuve attendue |
|---|---|
| EXAM-01 | Demande admission gratuite école ERP/non ERP/tiers, quatre cycles, compte parent vérifié et apprenant adulte autonome, brouillon, pièces, accusé réel et refus des tiers. |
| EXAM-02 | Examen et session exacts par référentiel, concours Sixième/1ère année/Common Entrance, BEPC/Probatoire/Bac, CEP/FSLC, GCE/TVE et formation applicables, sans obligation fictive. |
| EXAM-03 | Scan multiple pages, rotation/flou/recadrage, OCR et PDF texte/import structuré, détection pages manquantes/doublons, hors ligne protégé, aucun OCR externe non autorisé. |
| EXAM-04 | Zéros initiaux, matrice multi-colonnes et pages, dates, accents, lignes partielles, homonymes, statut illisible; aucune note/rang/résultat ajouté ou candidat créé arbitrairement. |
| EXAM-05 | Revue champ/ligne à source, distinction lue/validée, correction avec motif et version, exclusion de lignes ambiguës, récapitulation des totaux. |
| EXAM-06 | Rapprochement exact candidat/examen/session/établissement et droits, refus matricule seul, anciennes sessions/tuteurs révoqués et autres sites. |
| EXAM-07 | Génération document formaté et aperçu PDF, provenance, organisme, pagination, date/statut, original intact et signature correcte selon règles, distinction document interne/papier officiel. |
| EXAM-08 | Validation et publication autorisées : refuser rôle non habilité, liste officielle non vérifiée, ligne non revue, résultat d'autre centre; publier seulement les candidats autorisés, sans exposer liste complète aux familles. |
| EXAM-09 | Notification privée, consultation gratuite par candidat/tuteur rattaché, résultat absent ≠ échec, accès apprenant majeur et tuteurs selon droit, documents et statut réel; pas de prévisualisation sensible verrouillée. |
| EXAM-10 | Refus/attente, recours, rentrée ou formation, rendez-vous/test conditionnel, passage admis→inscrit→transféré seulement après processus et preuves corrects, aucune double inscription. |
| EXAM-11 | Rejeu de publication et double clic, interruption réseau, confirmation atomique/idempotente, correction/retrait versionnés, changement de compte/établissement, accusé réel et historique. |
| EXAM-12 | Maquettes par rôle/cycle, captures et vidéos scan→table→prévisualisation→validation→publication→consultation/réponse, désactivation animations, FR/EN, lumière et performance sur moyens disponibles ; résultats de QA synthétiques distincts des preuves officielles réelles. |

Réutiliser les preuves équivalentes SMART GRADING/SMART ENROLL, ne pas les recompter. Les vérifications accessibles sans opérateur/autorité externe sont à réaliser sur candidat QA unique lors de la reprise. Aucun développement, test CI, accès à une liste réelle de mineurs, publication d'examen, contact d'établissement, envoi SMS ou dépôt officiel dans cette passe. Les liaisons officielles restent conditionnelles et ne sont pas déclarées prouvées par un PDF de démonstration.


# 57. EXTENSION AU PROMPT MAÎTRE §55 — UNSLOP INTÉGRAL OBLIGATOIRE

Appliquer le référentiel transversal « UNSLOP 360 — toutes les applications Android de la Famille NAXA, NAXA+ et Jobly » situé dans docs/PROMPT_MAITRE_TRANSVERSAL_UNSLOP_ANDROID.md. Le §55.7 demeure intégralement applicable ; la commande UNSLOP est une phase de conception, revue et qualification contradictoire de **chaque** surface/état, y compris nouveaux parcours scan, admissions, résultats et transfert, et non une permission de diminuer l'immersion ni le périmètre. Appliquer sans exception le registre d'inventaire, les interdictions concrètes, la discipline d'adaptation au métier, critères de preuve et non-régression de ce référentiel. N'effectuer aucune correction de code jusqu'à la décision explicite de reprendre l'exécution ; présent checkpoint documentaire seulement. La campagne unslop antérieure sur candidat 9467bd56 reste uniquement à contrôler en lecture seule, aucune nouvelle recette ni correction de code tant que le porteur finalise le cahier et la direction graphique.


# 58. PROMPT MAÎTRE NAXA Edu — consolidation normative Android-first et contre-audit du 22 décembre 2026

Le bloc §55 intégral, les compléments §§56–57 et le présent §58 constituent **un seul prompt maître**, à appliquer avec tout le cahier fonctionnel, notamment §54. Conserver tous les acquis et les décisions précédentes compatibles; seules les précisions explicites les plus récentes arbitrent une contradiction. Cette passe fige la conception et les parcours, pas leur réalisation logicielle. **Ne pas coder, lancer de CI, modifier main, Web/PWA, production ou engager de coût pendant ce gel.** Le prochain ordre explicite de développement déclenchera la passe cumulée Android, sans revenir à zéro techniquement, mais en repartant de zéro en matière d'expérience et d'interface. 

## 58.1 Six références maîtresses : filiation vérifiée

| Référentiel audité | Source exacte | Transposition impérative Campus |
|---|---|---|
| NAXA+ | [Prompt 22 sections](https://github.com/audreymendomo23-netizen/NAXA/blob/b82624c06e8cf997063ab8db3210c70250ee2636/docs/design/NAXA-PLUS-PROMPT-MAITRE-UI-UX-ANDROID.md) | Conception neuve, immersion, scan natif, intégrité document/transaction, états différenciés, permissions et preuve réelle. Ne pas importer le métier officinal. |
| BootiK | [Prompt unifié 12 sections](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/9798e8c819345af22bb5b9a5122118876c145889/apps/bootik/PROMPT_MAITRE_UNIFIE_UI_UX_ANDROID.md) | Cinq onglets, deux traits, menu ⋮, statut système réel, motion, contenu authentique, pas de carte pour tout, vérification en une passe. |
| NAXA Services | [Prompt unifié 12 sections](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/f21e4115144efcd7f72799ec8345384b74bf57f2/apps/naxa-services/PROMPT_MAITRE_UNIFIE_UI_UX_ANDROID.md) | Agenda, dossiers continus, retour prédictif, 18 types de mouvement et statistiques, accessibilité, anti-générique exhaustif et preuve par destination. |
| Loyable | [Prompt 12 sections conservé dans la conversation](https://chatgpt.com/c/6b28c9c9-66d8-83e8-86e2-eb21ecd3aec3?messageId=bbb21c18-f6b9-4ac5-bac9-92b92806c967), [CDC excellence UX](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/e1703df03d09864edd67dd10604ee345ad71a1d1/docs/loyable/LOYABLE_CDC_EXCELLENCE_UIUX.md) | Recherche d'établissements, galerie et fiches, continuité contextuelle, rendez-vous/visites, identité QR privée et gestion de plusieurs espaces. |
| GrillaD | [Prompt 22 sections dans la conversation](https://chatgpt.com/c/6b1e80dc-17c8-83ea-97c8-1e539f720ed8?messageId=bbb21406-5bca-4cd0-ad24-de1acc394c96), [registre de prompts](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/202f0cd3130f7d4ee921511e55cb742944f2cb1b/docs/apps/grillad/PROMPTS.md) | Onboarding réellement distinct par organisation, objectifs/indicateurs day-by-day, simplicité en situation terrain, isolement des sites; aucun compte fictif. |
| ZippLe | [Prompt 30 sections dans la conversation](https://chatgpt.com/c/6b26a881-36ec-83ea-9766-8cb6293a9a85?messageId=bbb219ba-dbd8-424c-9617-047fa9c4a4f8), [décisions de qualification](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/57ae7b3c25d6dd53d4d6ddfddcbd023db107ab94/docs/apps/zipple/qualification-immersive/DECISIONS.md) | Parcours express, trois niveaux de rendu complet/léger/express avec même contenu fonctionnel, transitions interruptibles, construction progressive d'un dossier/inscription/activité; pas de nourriture 3D ni de décor transplanté. |

Appliquer [UNSLOP transversal](../../docs/PROMPT_MAITRE_TRANSVERSAL_UNSLOP_ANDROID.md) à 100 % des écrans, tant existants que futurs. Les prompts historiques ci-dessus ne supplantent pas les exclusions et règles Campus. 

## 58.2 Audit matériel des vidéos : 24 références visuelles distinctes

Inventaire du 22/12/2026 : bibliothèque ChatGPT 79 fichiers MP4, 22 contenus uniques, 57 copies byte-identiques; GitHub VIDEOS 12 MP4, dont 10 identiques aux fichiers déjà audités dans la bibliothèque et deux nouveaux contenus uniques. **91 fichiers recensés, 24 références distinctes**. Comparaison des SHA-256 et des objets Git pour éliminer les doublons de contenu, non par titre. Les 22 vidéos de la bibliothèque ont été inspectées via 385 images échantillonnées (intervalle maximal 2 s pour ces échantillons); les deux exclusives GitHub ont été téléchargées, vérifiées avec empreintes et inspectées. Les planches horodatées (24 pages, une par contenu) et le manifeste de l'ensemble des fichiers originaux et empreintes intégrales ont été remis à Mayak dans la conversation Campus le 22/12. Fichier PDF : Campus237-Preuves-references-video-20261222.pdf, SHA-256 avant transfert 7ea1f12006b200086db44cbfcd14e6ff44685b7cefe197683cab1ff712e671aa. Le tableau est l'index de ces pages. Observation visuelle par échantillonnage : ne pas inventer dialogue, backend fonctionnel, latence, algorithme, paiement ou timing entre images. G=GitHub, L=bibliothèque. Les détails des timings sont des repères observés, non des exigences de durée d'animation.

| Planche, source, empreinte courte SHA-256 | Durée s | Séquences réellement observées (s) | Application à Campus / exclusion |
|---|---:|---|---|
| 01 Build the Pizza, G, 2eda44aa93de | 13,539 | 0–2 grille/options/prix; 2–9,5 composition progressive; 10,5–13 anneau/fin | Composer dossier admission, lot de manuels, choix activité/formation, résumé continu; sans 3D alimentaire, flammes ou fonction fictive. |
| 02 Clic Droit (10 animations), G, caf1325dd357 | 43,818 | 4–6 cœur; 7–9 toggle; 10–13 segment; 14–16 recherche; 17–20 menu; 21–24 skeleton; 25–28 morph progression; 29–34 maintien; 35–38 hover magnétique; 39–41 slider incliné | §55.8 : favoris école si prévus, sélection, recherche, menu ancré, état stable et confirmation; hover non applicable au doigt, pas de maintien obligatoire, inclinaison contextuelle. |
| 03 Code & Chill OTP, G+L, 002723cfc6c5 | 5,412 | 0,45–2,25 saisie; 2,71–4,06 anneau; 4,51–4,96 convergence | Feedback code réellement validé; aucun contournement/authentification fictive. |
| 04 Liquid Login, G+L, 35ea669fda52 | 5,226 | 0,44 connexion; 1,74–3,05 passage inscription; 4,36 inverse | Continuité connexion/inscription selon acteur, focus/kb et récupération conservés. |
| 05 Delete, G+L, c48e7be84cca | 9,081 | 1,51–3,78 lettres vers corbeille; 5,3–7,57 variante | Suppression brouillon après consentement et preuve, jamais effacement dossier scolaire par effet. |
| 06 Dark Mode, G+L, 3466a38679cc | 18,554 | 0–4,64 splash; 7,73 compte; 9,28–10,82 transition; 12,37–15,46 inverse | Thème jour/nuit animé sobre, même pile/scroll/contenus; contrastes. |
| 07 Live Tracking, G+L, bc4a220f3790 | 20,412 | 1,7 liste; 3,4 chargement; 5,1 carte/frise; 11,91–17,01 progression | Transport scolaire autorisé et sortie, frise événementielle réelle; pas de GPS de mineur ni de trajet inventé. |
| 08 Design with Azhar Navigation, L, 387e29dd9964 | 51,666 | 7,95 barre; 11,92 tiroir; 15,90 onglets haut; 19,87 panneau carte; 23,85 hub; 27,82 geste; 33,78 pile | Hiérarchie navigation, cinq onglets et piles, tiroir deux traits, panneaux, menu et Predictive Back natif. |
| 09 Divan Raj, L, aa9fd14895a3 | 7,033 | 0–3,52 dashboard adaptatif; 5,27–6,45 retour | Android téléphone/tablette/adaptive panes, pas de copie du tableau desktop/Web. |
| 10 FideleFlow, L, 7328d1df825c | 61,167 | 7,89–21,70 proximité/notification; 25,65–33,54 périodes; 37,49–43,41 historique | Rappels météo/agenda/rencontres, plages silencieuses et historique; pas de géolocalisation d'enfant ni de parrainage commercial introduit. |
| 11 Fidélia, L, 3911056cf37e | 46,558 | 13,58–19,40 QR/Wallet/tampons; 25,22–27,16 rappel; 31,04–32,98 récompense | Carte scolaire/accès autorisé, étapes administratives, rappels; pas de fidélité fictive. |
| 12 Flutter Billing POS, G+L, a25cdc77c9fb | 19,065 | 0–9,53 scan panier/quantités; 11,12 résumé; 12,71 QR; 14,3–15,89 impression | Bourse, bibliothèque, cantine si autorisées, pièces et reçus; l'apparition QR ne prouve pas débit ou rapprochement; impression physique distincte. |
| 13 Ilias Miah, L, 41b30457bc4a | 22 | 1,83–5,5 compteurs/anneau; 7,33 validation attente; 9,17–11 graphes; 14,67–16,5 contrôle | Pilotage scolaire/ERP/statistiques, revue et autorisation; aucun crypto. |
| 14 Kree8 Beauty Cream, G+L, 36ca79d273a4 | 10,102 | 0–1,68 plans; 2,53–3,37 objet; 5,05–6,73 contexte; 8,42–9,26 action | Photo école et espace formation en plans naturels, scroll immersif, pas de faux établissement/contour autocollant. |
| 15 Maxence, L, 8e9dcd638e92 | 29,974 | 9,99–13,99 reçu QR; 15,99–17,98 étapes Wallet; 23,98 validation | Document scolaire vérifiable, récépissé et étape réelle; pas de récompenses commerciales. |
| 16 MINT Digital Studio, L, 1d4c2298cc0f | 27,5 | 1,96–3,93 titre; 5,89–7,86 sections; 9,82–13,75 photo; 19,64 galerie | Annuaire scolaire/événement éditorial, rythme, pas de page Web imitée. |
| 17 Panthera, L, 4ff01ef2c802 | 84,592 | 23,61 tampon; 27,54 points; 31,48 rappel; 57,05–68,85 déclencheur SMS | Communication ciblée, planifier selon droit et consentement; pas de SMS automatique ou promos ajoutés. |
| 18 Revoila, L, ca0198ef5211 | 46,325 | 21,23–28,95 QR/formulaire; 30,88 étape; 32,81–36,67 rédaction/revue; 38,60 verrouillage | Invitation et communication sécurisées, prévisualisation avant publication, notification sans détail enfant sur écran verrouillé. |
| 19 Sabir Doctor App, G+L, 524ee596c366 | 73,633 | 1,99–5,97 splash; 7,96–13,93 tabs/filtres; 19,90–25,87 profil/créneau; 29,85 confirmation; 33,83–37,81 agenda; 41,79–45,77 jauges; 47,76–59,70 radial/barres | Rendez-vous scolaire, filtre et agenda, indicateurs notes/présence/ERP exacts, pas de suivi médical inventé. |
| 20 Flutter Lover SkillU, L, cf8e024fea48 | 13,771 | 0–3,44 logo; 4,59 onboarding photo; 5,74–9,18 instructeur/progression; 10,33–11,48 connexion; 12,62 recherche/cours | Référence pédagogique centrale : onboarding rôle/cycle, formation, professeurs, cours asynchrones et progression réelle. |
| 21 Web Designer, L, d2fc3569c1c2 | 27,1 | 1,94 hero; 5,81 services; 7,74–9,68 photo; 11,61–17,42 étapes; 19,36–25,16 compositions | Découverte native éditoriale, progression claire, sans cloner site ni grande page marketing. |
| 22 Wueprey, G+L, 1b8afcb94ddd | 25,025 | 0–5,77 QR/NFC; 9,62 jalons; 11,55–13,47 retours; 15,40 présence; 19,25–21,17 succursales | Identité/QR et événements validés, établissement/complexe/multi-école; pas de NFC ou fidélité ajoutés automatiquement. |
| 23 Zee Palm Booking App, G+L, 9c4bea52281b | 18,044 | 1,5–7,52 filtres; 9,02–10,53 détail photo; 15,04–16,54 retour | Recherche école, filtre, visite, disponibilité réelle, continuité inverse. |
| 24 Zee Uber Eats, L, 00f9d5af46d5 | 18,044 | 1,5–4,51 recherche/détail; 6,01–9,02 quantité; 10,53–16,54 carte/ETA | Sélection manuels, activité/sortie et suivi transport réel; pas d'heure de retour calculée sans source. |

Rejouer chaque référence pertinente du tableau avant conception du lot; au registre de qualification associer page de preuve, destination, mouvement, valeur, déclenchement, sens inverse, interruption et alternative accessible. Un dépôt qui gagne une vidéo impose inventaire additionnel, pas une réduction à ces 24. 

## 58.3 Contre-audit Android : réalité du candidat et registre explicitement distinct de la couverture cible

Source [9467bd56, Android Campus](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/tree/9467bd5667fbf52e5bea6df2a56108ff3e718935/apps/android/campus237/src/main), [composant professionnel partagé](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/32f0c2dae7d943f3753948e0a8c3543be64654be/packages/duo-android/src/main/java/cm/naxa/duo/offline/NativeBusinessWorkspaceScreen.kt), [tests instrumentés](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/tree/9467bd5667fbf52e5bea6df2a56108ff3e718935/apps/android/campus237/src/androidTest/java/cm/naxa/campus237). Le dernier audit statique au commit documentaire 32f0c2da conserve ce code. [CI réelle 51099213607](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/51099213607) : construction et tests unitaires réussis; 29/29 tests instrumentés Android API35, zéro échec/ignoré; [ZIP contenant les sept PNG](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/51099213607/artifacts/17563473752), job 157789554045. Sept rendus distincts inspectés : home, professional-restored, campus-book-restored, book-parent, book-moderation-dark, library-reservation, library-unavailable. Jeux de QA synthétiques; les écrans montrent états réels de l'APK de test, refus et surfaces partielles, pas les données d'une école réelle. Exemple : session professionnelle indisponible; bibliothèque réservée en fixture et état de chargement; bourse et modération; accueil des espaces. N'annoncer ni famille/élève/ERP réellement raccordés, ni preuve matérielle, ni design master réalisé.

**Inventaire des quatre racines de rendu actuellement identifiées** (MainActivity, branches de composition et non graphe Navigation 3 complet) :

| ID | Parcours présent / sous-états audités | Preuve et limite |
|---|---|---|
| CUR01 | Hub activités, chargement, file locale de démonstration, prêt/occupé/attente/erreur, accès trois espaces | home.png; MainActivity; diagnostic synthétique limité. |
| CUR02 | Espace pro partagé : session indisponible/vérifiée, actualisation, préparation séance/retour bibliothèque, outbox, conflit/revue/confirmation/rejeu/attente; repères livre/transfert/porte/bus/rattrapage/communauté, tâches paginées assigner/démarrer/terminer preuve/relire; références paiement et réparation transfert | professional-restored.png et tests de restauration; rattachement conditionnel par hôte, pas un ERP complet. |
| CUR03 | Bourse native : refus de session, parent/direction, FR/EN, offres brouillon chiffrées (année, ouvrage, état, annotations, pages, échange/compensation/vente/don/lot), ajout/suppression photo, sauvegarde/effacement, publication/retrait, mes offres, recherche et filtres/pagination, alerte correspondance, proposition/accepter/refuser/retirer, rendez-vous/annuler/remise, déclaration de paiement non certifiée; conversation privée paginée; signalements offre/message/transaction et recours; modération direction photo, litiges, recours, accord réseau/révocation | book-parent.png, book-moderation-dark.png et campus-book-restored.png; tests BookNativeUiInstrumentedTest et BookDraftVault (72h, isolation); pas d'équivalence à la bibliothèque de prêt ou à un paiement. |
| CUR04 | Bibliothèque : CampusLibraryHostProvider, contexte vérifié ou indisponible, référence ouvrage/réservation, éligibilité/site/version, contrôle double écriture, attente/confirmé/relire/refus | library-reservation.png et library-unavailable.png; CampusUnslopUiInstrumentedTest, contexte hébergé non démontré par fixtures; catalogue/prêts/retours/retards entiers à qualifier. |

Manifeste audité : une MainActivity avec INTERNET; aucune déclaration BROWSABLE/app links, caméra ou notifications explicites dans ce manifeste module; les manifests fusionnés et permissions au futur candidat seront audités, ne pas extrapoler depuis un fichier. Cinq onglets, tiroir, ⋮, graphe Navigation 3, Predictive Back système, onboarding global, langues AR et Fulfulde, fonctions élèves/parents, création école et ERP complet ne sont pas prouvés par ces quatre racines. Aucun chiffre de couverture globale ne peut être calculé en assimilant sous-états et destinations. Les 29 recettes sont une assise technique, non un vert global.

## 58.4 Registre cible des parcours et écrans, y compris absents

Les identifiants ci-dessous sont des **familles propriétaires de conception**, non des routes existantes. À développer chacune en lignes stables pour toutes les destinations et sous-états effectivement distincts (ex. F03.01), rattacher identifiants et clauses fonctionnelles FAM09, TRF01–15, EXAM01–12, BMS et tous les critères antérieurs; aucun critère antérieur ne disparaît du fait du regroupement. Lors de la reprise, ajouter les nouvelles routes découvertes, relever l'identité exacte des routes et preuves, ne compter ni une capture commune plusieurs fois ni un état simulé comme service réel. Le parcours conserve les sous-pages nécessaires, écrans de détail, confirmations, filtres, recherche, dialogues, Bottom Sheets, états vides/erreur/chargement/hors-ligne/retour et droits de refus dans chaque famille.

- **F01 Accès et identité** : splash et détermination du contexte, langue, accueil découverte, sélection parent/tuteur/apprenant/enseignant/école/staff autorisé, inscription individuelle, consentements, vérification, login/recovery, invitation, acceptation/refus/expiration, mandat/dispositif, changement de compte, révocation, déconnexion, support et déblocage. Rattachement à l'enfant par preuve du lien réel; comptes apprenants autonomes selon âge/capacité, aucune validation par simple matricule.
- **F02 Organisation** : choix école unique/complexe/multi-écoles, profil promoteur et mandat responsable, création plutôt que rattachement d'une entité préexistante, détection doublons/activation, étapes administratives, cycles (maternelle, primaire, secondaire général/technique franco-anglo, formation), sites et composantes, scolarités/programmes/classes/niveaux/groupes/sections/langues, calendrier, droits, affectations et invitations, COMMUNICATION/CONNECT gratuits ou ERP SCHOOL payant, activation/suspension/reprise, facturation selon le barème validé, lecture du contexte actif. Tableau groupe consolidé uniquement si autorisé, détail site, retour exact.
- **F03 Admissions, annuaire & examens** : recherche école publique/privée et formation, filtres, profil éditorial, photos vérifiées, contact/visite, ouverture et critères, brouillon SMART ENROLL/admission/réinscription, choix cycle/classe/session/programme, pièces et scan, dépôt, accusé, demande complément, rendez-vous, concours/résultat, décision et inscription confirmée, annulation/refus/recours; EXAM01–12 (entrée Sixième, Common Entrance, BEPC, Probatoire, Baccalauréat, autres examens officiels applicables et centres). Compte habilité choisit examen/session, scan multi-pages, OCR/lecture, revue lignes ambiguës à source et corrections, aperçu document, autorisation publication, résultat individuel, notification, rectification/retrait et preuve. Carte scolaire/matricule et boutons-ponts officiels vérifiés, pas de WebView d'imitation native ni collecte de credentials officiels.
- **F04 Famille & apprenant** : Today personnalisé et commutation des enfants/écoles, apprenant centre autonome, onboarding vérifié, calendrier et emploi du temps, présence/retard/absence, justificatif et réponse, enseignants, devoirs, leçons, contrôles, dates examens, notes par devoir/matière/séquence/trimestre, moyennes et classement uniquement autorisé, bulletin et téléchargement réel, appréciations, Academic Radar et progression réelle, travail non rendu, conseils d'orientation, compétences, projets, talents, tutorat/rattrapage, historique, retours et notifications, pass famille et abonnements. Ne jamais étiqueter automatiquement un enfant par comparaison, santé ou aptitude.
- **F05 Sécurité/bien-être** : arrivée/sortie, retard, autorisation de sortie et personne habilitée, absence/justification, incident/accident et escalade, infirmière/infirmerie et confidentialité, harcèlement/signalement et suivi contrôlé, conduite/efforts/félicitations/avertissements/sanctions avec recours, observations humaines factuelles, transport scolaire/arrêts/ponctualité via service autorisé et état de remise, cantine/restrictions et internat, caméras via NAXA Security si déjà autorisé, sans accès parents aux autres mineurs; météo réelle ville/école et horaires, conseils Gemini sourcés et réglages alertes, sans collecte GPS enfant.
- **F06 Activités et sorties** : événements calendrier et fiches, FENASCO/interclasses/compétitions, examens blanc, visites, fêtes/kermesse, culture, excursions, 11 février, 20 mai, cérémonies et diplômes. Avant : sélection/position/rôle, obligation, entraînements, lieu/heures, équipement, coût/échéance, autorisation, responsable/contact pro, transport/hébergement/restauration autorisés, point dépose/collecte. Pendant : arrivée/présence/étape réelle, incidents, résultats/score vérifiés, photos autorisées, repli réseau. Après : retour/remise, résultat/classement/prix, rattrapage, appréciation et photos publiables. Ne pas fabriquer le direct ni la position.
- **F07 Communication 360** : babillard par école/site/classe, annonces et règlement intérieur consultables, note officielle ministère publiée par NAXA habilité et source authentifiée, distinguer information officielle et discussion; messages privés enseignants/administration/tuteurs après contrôle d'affectation, disponibilité, pièces, accusés et réponses, notifications paramétrables, convocation et rendez-vous, réunions parents/profs, APE/APEЕ (bureau, mandat, réunions, ordre du jour, confirmations, PV autorisés), communication entre parents opt-in, groupes modérés, partage documents, signalement, décision de modération et recours. Gratuit côté établissement même sans ERP.
- **F08 TRANSFER360** : ouvrir demande depuis parent ou acteur habilité, école source et cible, consentements/mandats, état dossier, consultation documents autorisés, validation des parties/autorité compétente, statuts, pièces, éventuels engagements réellement applicables, réception, inscription confirmée, continuité livret et dossier sans transfert d'informations superflues, gel/annulation/refus/recours, justificatifs et notifications, réconciliation doublon/inscriptions simultanées. TRF01–15 intégraux, lien officiel externe si autorisé, aucune décision officielle simulée.
- **F09 Pédagogie enseignant** : planning et mes classes/matières/effectifs, séance et progression pédagogique, préparation de cours et médias autorisés, appel, devoirs et corrections, carnet de notes, import/scan de copies avec revue humaine, barème, appréciations, saisie/validation/publication différée par rôle, modification versionnée, retours personnalisés/rattrapage/évaluations, suivi de progression autorisé, classe virtuelle §58.7. Gestion complète du nominal, élève absent, mauvaise classe, doublon et changement d'enseignant.
- **F10 Services** : bibliothèque catalogue/filtres/détail/réservation/approbation/prêt/renouvellement/retour/retard/inventaire, bourse aux manuels complète CUR03 sans régression, échange/don/vente/compensation/signalement/recours, cantine menu/précommande/commandes/remise/état/ajustement, transport (trajet/arrêt/affectation/remise), internat, boutique et fournitures si prévus, ressources KNOWLEDGE et opportunités PARTNER, affiliation/promotions uniquement validées, patrimoine et incidents. Les partenariats affichent provenance, période, éligibilité et vérification.
- **F11 Finance, accès et abonnements** : factures/frais/échéance, payé/reste/retard, caisse et paiement autorisé, déclaration vs confirmation, preuve, rapprochement, refus, annulation et reçu/lecture/téléchargement; boutons pont MINESEC et vérification de reçu, retour au dossier avec preuve importée non authentifiée tant que non vérifiée. Barème ERP échelonné, mensualité et année, structure multi-écoles et factures consolidées, gratuit école et API CONNECT, gratuit/Accès/Premium parent ou apprenant, plusieurs enfants Premium et 7 jours d'essai au premier rattachement vérifié, formule actuelle conservée en gratuité saisonnière selon calendrier validé, pas de double facturation ni de changement forcé; conditions spécifiques centres de formation.
- **F12 ERP professionnel** : tableaux utiles par rôle, directeur/promoteur/cadre/surveillant/secrétariat/enseignant/comptable et services réellement autorisés; dossiers élèves, admissions et registres, calendrier, affectations/planning, absences et pointage du personnel, RH, paie si prévue et validation séparée, fournisseurs/stock/inventaires et patrimoine, budgets/recettes/dépenses, factures et rapports, contrôle clôtures/écarts, chiffres par site et période, export exact, progression réelle et comparaison, droits/audit. Préserver le composant partagé CUR02 là où équivalent.
- **F13 Plateforme et partenaires** : My NAXA création d'école et vérification staff, promotion/mandat, administration Campus, revue établissements et notes ministérielles; CONNECT gratuit pour ERP tiers, inscription partenaire, clés d'intégration côté serveur uniquement, consentement/contrat d'usage, mapping des données communicables, provenance/fraîcheur/correction, prévisualisation puis synchronisation, événements idempotents, suspension/révocation/rejeu, erreurs et isolation. Pas d'accès par scraping, d'import sauvage ni d'envoi de données non communicables. 
- **F14 Transversal** : compte/profil/contextes, cinq onglets et toutes piles, tiroir et ⋮, app links, notification et destination sûre, réglages thème/langue/animations/accessibilité, stockage local chiffré et scope, file attente/conflit/retour/synchronisation, réseau faible, process death, sessions révoquées, confidentialité et droits, sauvegarde et export autorisés, mises à jour APK selon canal NAXA, assistance et réclamation, retours système, confirmation/résultat relu.
- **F15 Enseignement à distance** : les deux modules de §58.7, workflow enseignant/établissement/apprenant/parent, cours en direct et cours différés, progression, évaluation, règles de sécurité, droits, ressources, accessibilité et état réseau. Relier à F04/F09/F02 sans compter leurs destinations déjà possédées une seconde fois.

## 58.5 Autorité de création, architecture organisationnelle et quatre langues obligatoires

Décision explicite du porteur : **My NAXA (application staff NAXA), et non NAXA+ pharmacie, permet aux collaborateurs habilités de créer un compte établissement NAXA Edu**. Côté Campus les promoteurs/responsables autorisés peuvent initier et créer leur propre école après vérification de leur mandat; qui initie un dossier n'obtient pas des droits d'administrateur arbitraires. Éviter les doublons, vérifier l'identité établissement et invitation/lien d'activation, journaliser création, affectation, vérification, blocage, recours et révocation; séparer les permissions de saisie, contrôle/activation et accès aux données sensibles. Le parent et l'apprenant créent personnellement leurs comptes; authentification et consentement, lien parent-enfant établi par le mécanisme autorisé de l'établissement, refus/retrait des liens, situations multi-tuteurs ou en changement de mandat; mineurs encadrés par leurs tuteurs et le droit applicable; apprenants adultes gèrent eux-mêmes leur compte. Ni NAXA+ ni un agent commercial n'accède automatiquement aux notes, dossiers, santé ou messages.

Le parcours initial impose un choix véritable **école unique / complexe scolaire (plusieurs cycles ou composantes) / gestion multi-écoles (plusieurs établissements à périmètres séparés, groupe consolidé)**. Le type structurel est indépendant du contrat: ERP payant Campus; école gratuite COMMUNICATION avec l'ensemble des fonctions permettant le lien école-parent; API CONNECT gratuite pour ERP tiers. Le mode ERP ne doit pas conditionner la disponibilité de ces fonctions gratuites. Modéliser groupes, établissements, sites, cycles, établissements tiers et droits distincts; changement de site avec données rechargées, jamais réponse ancienne. Un enfant ou apprenant est une identité unique, rattachable à la bonne scolarité et parent/tuteur; pas de double facturation par réinscription.

**Les quatre langues sont une obligation de livraison et non une option** : français, anglais, arabe et fulfulde (Fuflude, variante camerounaise). Utiliser ressources Android et locale par app, chaîne complète et adaptée au contexte, pas de chaîne codée dans un écran. Traduire chaque écran, onboarding, tiroir, menu, onglet, message erreur, aide, FAQ, notification, abonnement, PDF généré et dialogue dans les quatre langues. Manrope pour les alphabets supportés, police arabe et variante latine Fulfulde de qualité à glyphes réellement testés (ɓ ɗ ñ ŋ ƴ, accents, formes majuscules), police de repli locale autorisée. Choisir et tester locale Fulfulde appropriée au Cameroun (par ex. ff-Latn-CM si supportée); pas de translittération improvisée. Arabe réel RTL : start/end et geste retour système adaptés, tiroir de deux traits et ⋮ de part et d'autre en miroir naturel; ne jamais dessiner/falsifier l'heure, réseau ou batterie Android. Contrôler bidi, chiffres, tableurs, notes, pourcentages, noms propres, unités et chronologies : sens du graphique justifié, ne pas inverser une valeur ou un document officiel. Les écrits/titres officiels et OCR restent dans leur langue source; traductions annexes clairement séparées, relecture linguistique obligatoire. Prévoir choix de langue sans perte brouillon ni compte, texte agrandi, quatre locales × clair/sombre × rôle/configuration, compatibilité RTL des gestes et lecteurs d'écran. Documentation technique Android [langue par application](https://developer.android.com/guide/topics/resources/app-languages) et [ressources de traduction](https://developer.android.com/studio/write/translations-editor); la disponibilité de police ou d'un framework ne vaut pas preuve linguistique.

## 58.6 Exigences UI/UX supplémentaires de synthèse

Pour chaque écran et sous-état : maquette haute fidélité, storyline, source réelle de données, rôle, intention et hiérarchie, photo/illustration légitime ou absence motivée, grille et palette, action principale/secondaire, texte dans les quatre langues, focus, geste, transition entrée/sortie/inverse/annulation, repli et preuve de l'APK. Mettre une image contextualisée dans environ 30–45% de hauteur d'une vraie page de découverte si utile, jamais urgent, saisie ERP, présence porte/cantine ou sécurité. Garder le design de §55 (blanc, bleu encre, jaune solaire, cinq accents, sous réserve identité officielle vérifiée) et cohérence des accents dans statistiques. Ne jamais imiter l'OS ou répliquer un logo étranger. Deux traits horizontaux asymétriques (haut plus long) pour le seul déclencheur de tiroir, ⋮ menu vertical contextuel, exactement cinq onglets des espaces de travail, choisis selon tâches réelles et rôle sans demander leur liste, statut Android edge-to-edge réel avec heure/réseau/batterie/charge si activée, contenu défilant derrière en contraste dynamique. Pas de suppression des sorties accessibles. Les cinq piles doivent conserver sélection, scroll, filtres et brouillons autorisés même après réseau/interruption.

Définir les 18 familles statistiques/jauges/frises/cartes de §55.9 et les micro-interactions §55.8 dans des composants Compose versionnés; transitions SharedTransitionLayout/sharedElement/sharedBounds si version stable et compatible, AnimatedVisibility, AnimatedContent, animateContentSize, animate*AsState, Animatable, updateTransition, ressort amorti, graphicsLayer, Canvas/Path selon le mouvement requis; repli simple si l'API n'est pas compatible, sans simuler Predictive Back. Pas de surallocation/recomposition continue, de fond/blur coûteux, de lectures réseau par frame, ni flicker. Cibles de fluidité : 60 images/s sur candidat standard compatible, mode léger stable et réduction du mouvement (30 fps stables si appareil limité), aucune baisse de fonction/gratuité/droits; journal de mesure réel, pas de chiffres inventés. Le mode express favorise une main, soleil extérieur, lecture et action rapide à la porte, au bus, à la cantine, en classe et en urgence, une transaction unique persistée. Suivre contraste, 48dp, texte agrandi, TalkBack, focus, réduction mouvement et mode hors-ligne. Aucune signature IA, décors ou copies répétitives; le design doit être spécifique au métier éducatif, sûr et immédiatement intelligible.

## 58.7 Deux modules complémentaires de classe virtuelle, de bout en bout

**VCLASS-LIVE : classe virtuelle synchrone**. Réutiliser WideMeet (authentification par jeton court, salles, présence, audio/vidéo, chat, invitations, reconnexion) seulement après audit et preuve de compatibilité, en laissant le moteur stable et le domaine scolaire distinct. Campus demeure point d'entrée natif, pas de WebView ni obligation d'installer un autre produit. L'école active la fonctionnalité selon autorisation; enseignant planifie ou reprogramme séance pour classes/groupes exacts, matière, date/heure/fuseau, durée, objet, consigne/prérequis, pièces et accessibilité. Brouillon/validation/invitation interne, calendrier et notifications; annulation et motif, reports synchronisés. Élève/apprenant accède via rendez-vous et session vérifiée; mineur sous restrictions, pas de salle ouverte par lien public. Avant : précontrôle micro/caméra/permissions, alternative audio bas débit, salle d'attente et enseignant admit/refuse, présence. Pendant : mosaïque adaptée au téléphone, intervenant actif, partage pédagogique si compatible, tableau/ressource autorisée, micro/caméra contrôlés, lever la main, chat modéré, questions, sondage simple, sous-groupes uniquement habilités, contrôle hôte, signalement, exclusion et reconnexion sans doublon. Pas d'ouverture automatique caméra/micro, pas de contact externe libre entre mineurs et adultes. Parent voit horaires, participation et bilan autorisés sans spectateur imposé ni accès aux autres élèves. Enregistrement uniquement si déjà légalement et fonctionnellement autorisé, information/consentement et restriction de rétention, sinon non disponible; aucun replay automatique. Après : fermeture, relevé de présence réel et horodaté avec correction humaine (connexion ne vaut pas participation complète), compte-rendu, devoir/ressource, prochain cours, notification, éventuel replay autorisé; accès différencié établissement/enseignant/parent/apprenant. Preuves : créer→inviter→accepter→joindre→modérer→interruption/reconnexion→terminer→relire présence; profil incorrect/refus, double geste, site distinct, révocation, permissions refusées, débit faible, aucune RTC simulée présentée réelle. Aucun service payant ni captation de mineurs lancés pendant le gel; qualification ultérieure d'une salle hébergée et audit de coût/capacité avant engagement.

**VCLASS-LEARN : espace pédagogique asynchrone**. Cours et formation par programme/matière/niveau, séquençage par modules/leçons, enseignant crée objectif/plan, supports texte/PDF/audio/vidéo autorisés, aperçu, publie/versionne aux groupes, fixe calendrier et prérequis, archive/retire sans effacer historique; bibliothèque de ressources, téléchargement accessible et local chiffré si autorisé. Élève/apprenant retrouve ses cours, recherche, filtre, reprend dernière lecture et progression constatée, leçon/ressource/activité, questions à l'enseignant dans cadre modéré, devoir avec consigne et échéance, brouillon, remise de pièce, accusé de persistance, absence de réseau avec reprise, délais selon règles; évaluations/exercices/quiz, tentative et limite affichées, réponse sauvegardée, barème réel, correction et commentaire par enseignant, recours et historique; pas de note créée par une IA seule ni de taux de présence assimilé au visionnage. Parent retrouve échéances, acquis et compte-rendu selon droit, apprenant autonome retrouve son suivi. Administrateur configure habilitations, période, contenu validé et analytics agrégés. Reprise vers live et inverse avec contexte, agenda, notification et cours suivant; états absent, enjeu technique, refus, retard, brouillon, données indisponibles, version modifiée, session révoquée, retour. Ne pas dupliquer les données de notes, devoirs ou progression déjà servies. 
**Critères VCL01–12** : VCL01 organisation et droits; 02 planning et invitation; 03 admission et test média; 04 visio/audio réelle et contrôles; 05 réseau faible/reconnexion; 06 fin de séance et présence relue; 07 enregistrement interdit par défaut/replay autorisé le cas échéant; 08 éditeur cours et publication; 09 consultation et reprise; 10 devoir/correction/évaluation relue; 11 suivi parent/apprenant, isolation, modération et protection; 12 quatre langues, mouvement et preuves de rendu nominal/inverse/refus. Associer gratuité COMMUNICATION, ERP et formule famille aux droits décidés, sans introduire silencieusement un prix ou un paywall nouveau : choix de tarification spécifique classe virtuelle à valider séparément avant commercialisation. Préserver tout l'existant. 

## 58.8 Direction photographique à compléter par Mayak

Demander 12–20 photos originales en haute définition au minimum 1920 pixels sur grand côté, idéalement 3000+, compositions portrait et paysage, couleurs naturelles, droit d'usage et légendes de provenance. Liste : (1) façade école publique, (2) façade école privée/complexe, (3) maternelle éveil, (4) primaire, (5) secondaire francophone, (6) secondaire anglophone ou laboratoire, (7) centre de formation/atelier technique, (8) enseignants adultes en situation, (9) parent et responsable scolaire en entretien, (10) bibliothèque/manuels, (11) cour ou transport scolaire et ramassage, (12) cantine, (13) sport FENASCO/interclasses, (14) cérémonie 11 février/20 mai, (15) salle ou espace pédagogique pour classe virtuelle, (16) apprenants adultes en formation, (17) photo éditoriale bâtiment/annuaire/accueil, (18) logo Campus officiel vectoriel ou PNG transparent HD. Demander en plus modèles anonymisés de bulletin, convocation, liste résultat/examen, règlement et reçu (aucune donnée personnelle). Pour les enfants, plans sans visage identifiable, silhouettes/dos/mains, ou autorisation incontestable conforme; jamais de photo d'un mineur identifiable sans droit. Ne pas utiliser un document scolaire réel comme illustration marketing. Le registre photo associe lieu/type, auteur, droits, date et écran; sans image, utiliser surface native sobre ou illustration signalée, ne pas fabriquer une école réelle. Les images HD améliorent la direction artistique sans retarder les lots indépendants à la reprise.

## 58.9 Verdict du gel et méthode de reprise

La documentation maître est consolidée après analyse de six prompts, 24 vidéos distinctes et quatre racines du code actuellement inspectées, avec 15 familles futures à détailler en destinations vérifiables; les deux nouveaux modules VCLASS sont spécifiés et non développés. Les 29/29 tests et 7 captures rattachées à 9467bd56 sont des preuves limitées, à conserver et ne rejouer que si nécessaire. Aucun vert exhaustif de la refonte n'est attribué sur cette base. Définir avant reprise le registre cible à lignes atomiques, réutiliser les briques famille compatibles et qualifier les absentes sur la branche QA cumulée unique. Respect du gel : aucun développement, recette relancée, déploiement ni action externe dans cette passe. La prochaine étape est le complément d'images HD puis l'ordre explicite de développement de Mayak. Seuls essais physiques incompressibles une fois logiciel et preuves autonomes terminés ne bloquent pas le vert global; les accès manquants, raccordements, compatibilité WideMeet et charges non démontrées restent des réserves explicites. 


# 59. MASTERCLASS NAXA Edu — savoir-faire, ateliers et projets à 360°

Décision du 22/12/2026 : adjoindre aux modules VCLASS-LIVE et VCLASS-LEARN un **troisième univers : MASTERCLASS**. Il ne s'agit ni d'un simple catalogue de vidéos ni d'une copie de l'ERP. Il donne à une école, un centre de formation, un apprenant et sa famille accès à une offre structurée d'ateliers et de compétences pratiques, en présentiel, en direct, en différé ou hybride. Ce complément est normatif pour le cahier et la direction UI/UX §55–58, Android first, quatre langues, UNSLOP, aucune régression. Présente passe documentaire : ne coder, déployer, publier une offre commerciale, acheter du matériel ou ouvrir un compte externe.

## 59.1 Catalogue évolutif et acteurs

Catalogue de domaines et de parcours non limitatif, configurable par l'administration habilitée, avec provenance, âge/niveau, difficulté, langue, prérequis, objectif pédagogique, compétences, durée, matériel, accessibilité, date et format : Arduino et microcontrôleurs, électronique basse tension et objets connectés éducatifs, robotique civile/pédagogique, programmation et développement mobile/web, informatique et bureautique, cybersécurité défensive, initiation aux données/IA responsable, laboratoire et sciences expérimentales encadrées, maths appliquées, prise de parole, débat et éloquence, anglais/arabe/fulfulde et autres ateliers linguistiques, créativité, design, photographie autorisée, musique et arts, culture, orientation, entrepreneuriat, gestion, culture financière, métiers techniques, environnement et agriculture. Les catégories et niveaux restent extensibles sans migration de l'interface ni ouverture automatique de contenu risqué. Déterminer l'âge pertinent, le matériel et le niveau par le programme réel, jamais d'expérience dangereuse proposée à un mineur non encadré. Les activités physiques ou techniques exigeant matériel, surveillance ou laboratoire doivent avoir une alternative ou un état non disponible, non une expérience fictive. 

Rôles distincts : 
- **NAXA staff habilité via My NAXA / administration Campus** : revue experts/partenaires, catalogue, vérification de provenance, qualité, signalements, modération, publication d'offres NAXA et pilotage agrégé dans ses droits; aucune lecture automatique des dossiers privés scolaires.
- **Établissement ou centre de formation** : propose et organise ses propres masterclasses, attribue mentors, salles, matériel, sessions, places, élèves, inscriptions, validations; possibilité d'adopter une offre NAXA ou partenaire approuvée. Choisit les élèves ou groupes autorisés; pas de lien avec l'ERP payant imposé au volet gratuit communication.
- **Expert/mentor/enseignant** : profil et expertise vérifiés par acteur légitime, habilitations limitées au cours, création pédagogique, animation, correction et feedback. Expert externe invité par procédure vérifiée; charte de protection, pas d'accès libre aux coordonnées personnelles de mineurs.
- **Parent/tuteur** : découvre les ateliers adaptés à ses enfants, examine objectifs et matériel, autorise selon âge, choisit l'enfant et l'école, réserve si éligible, suit échéances/participation/projets, reçoit le bilan autorisé, demande annulation, pose une question via canal modéré. Aucun aperçu d'autres enfants.
- **Apprenant** : consulte catalogue et prérequis, choisit selon âge/droits, prépare, suit session, réalise projets, remet travaux, obtient évaluations et attestations effectives. L'adulte autonome s'inscrit et consent lui-même; l'enfant relève de son tuteur et des règles de l'établissement.
- **Partenaire pédagogique externe** : soumet une offre et sa preuve de qualification au contrôle; maîtrise seulement les données communicables pour sa session; aucun contact privé non autorisé. Conditions commerciales éventuelles à définir et valider avant mise en vente, pas de paiement réel ni de partage de revenus fixé arbitrairement.

## 59.2 Parcours exhaustif de création -> publication -> participation -> acquis

A. **Conception** : ouvrir un module depuis l'espace expert/école ou staff habilité. Choisir domaine, compétences, niveau, cycle, public et langue, visuel autorisé; composer description précise, prérequis, programme par étapes, objectifs observables, format, horaires/fuseau, nombre de places mesurable, lieu/salle ou lien interne VCLASS, matériel et kit, sécurité, adaptations, conditions d'accès, prix uniquement validé, évaluation et règles d'attestation. Ajouter supports et instructions, fichiers sûrs et versionnés, liste de projets et exemples sans données identifiantes de mineurs. Affecter formateurs validés et rôle de relecture. Aperçu fidèle parent/apprenant; enregistrer brouillon, demander revue, corrections/rejet motivé, approbation et publication versionnée. Les sessions futures peuvent changer sans effacer preuve d'inscription ou progression. 
B. **Découverte** : catalogue éditorial et recherche par thème, cycle, âge/niveau, compétence, modalité, date, disponibilité, lieu, langue, prix gratuit/payant approuvé, accessibilité, matériel requis et établissement; fiche distincte par masterclass, auteur et organisme authentifiés, objectifs, durée et programme, vidéo d'introduction autorisée, capacité restante réelle, dates, équipement fourni/à préparer, type et conditions attestations, avis vérifiés modérés si prévu. Sauvegarde/favori uniquement autorisé, suggestions contextuelles fondées sur préférences et parcours, aucune analyse de santé, aucune décision opaque de l'IA. Ne jamais présenter une certification d'État non démontrée. Pour mineurs, avis privés ou agrégés, pas de profil public détaillé.
C. **Inscription** : tuteur/enfant sélectionnés ou apprenant autonome; vérifier rôle, âge, cycle, session, prérequis, capacité et conflit horaire; consentements/autorisation de sortie le cas échéant; distinction inscription école/individuelle/groupe; réservation temporaire et expiration seulement calculées serveur, liste d'attente, confirmation ou refus précis; version des conditions et preuve. Si atelier autorisé payant ultérieurement, coût total affiché, intention de paiement, rapprochement par mécanisme NAXA validé et reçu relu; état pending/refus, aucun débit ou place confirmée par simple QR/clic; annulation/réservation libérée, remboursement seulement selon règle future approuvée. Aucun nouveau tarif ni paywall instauré ici; les offres Campus validées sont intactes.
D. **Préparation** : calendrier synchronisé, rappel mesuré avant atelier, checklist de matériel/preuve de disponibilité, lecture de consignes et règles de laboratoire, pré-évaluation facultative, support téléchargeable et chiffré si prévu, test audio/vidéo pour direct, responsable et point d'accueil pour présentiel. Alertes météo factuelles lorsque pertinentes pour trajet et atelier extérieur; pas d'inférence de position d'un enfant. Équipements physiques confirmés par l'animateur; si manque, permettre report, alternative approuvée ou absence justifiée.
E. **Participation** : ouvrir Masterclass depuis « Mes ateliers », étape en cours et calendrier, présence réellement attribuée via appel/QR privé autorisé et contrôlé, pas de géolocalisation enfant; lancer le cours live via VCLASS-LIVE et activités asynchrones via VCLASS-LEARN; leçons, vidéos et démonstrations sans accélération fictive, exercices et projets, ressources téléchargeables, notes personnelles, questions et feedback modéré, liste de tâches, points de contrôle. Session live comprend attente, admission, main levée, support, reconnexion et sortie. Présentiel : salle/animateur, vérification accès matériel et consigne, validation réelle des tâches. Hybride : lier les états sans les confondre. Une absence, un retard ou une interruption demeure distincte d'une réussite; aucune complétion par simple lecture d'écran.
F. **Projet concret** : Arduino (par exemple mesure de luminosité sur kit éducatif basse tension), robotique (robot de démonstration à déplacement simple et sûr), prise de parole (préparer/présenter un exposé), informatique (document ou présentation structurée), laboratoire (observation/rapport sous encadrement), autres projets adaptés. L'apprenant sélectionne son activité ou reçoit une affectation; objectif et étapes, journal, pièces/photos/rapport/code autorisés, sauvegarde et soumission avec preuve, revue de l'expert, corrections demandées, nouvelle version et validation par compétence. Pour travail d'équipe, groupes autorisés, rôles, visibilité commune limitée, contributions réellement constatées; pas d'exposition publique automatique. Les ateliers laboratoire/électronique nécessitent encadrement, consignes et matériels compatibles; aucun projet destiné à agresser, surveiller clandestinement ou mettre en danger un participant.
G. **Évaluation et clôture** : barème/critères prévus, feedback humain, note ou niveau de maîtrise si la discipline le prévoit, tentatives/retours versionnés, rattrapage, état absent, en attente, à corriger, non acquis, acquis, terminé. Préserver les résultats scolaires officiels indépendamment des projets; seuls les résultats intégrés selon règles explicites par un enseignant habilité comptent pour une note scolaire. Attestation de participation distincte de réussite et d'une certification officielle, identité/atelier/session/durée/compétences/organisme/date, référence unique et vérification limitée au strict nécessaire, téléchargement PDF authentique, retrait/correction/audit. Parent/tuteur ou apprenant consulte bilan et portfolio privé; possibilité d'envoyer une pièce extérieure seulement avec consentement.
H. **Suivi, rattrapage et découverte suivante** : historique attestations/compétences, portfolio projets accessible dans son périmètre, progression réelle, recommandations de niveaux suivants basées sur prérequis et intérêts déclarés, redirection vers formation ou événement validé, sans obligation commerciale ni profilage disproportionné. Experts voient leurs sessions, taux d'inscription/présence/devoirs/validation réellement établis; direction voit données par site selon droit; NAXA contrôle qualité agrégée et réclamations, sans comparaison stigmatisante d'enfants. 
I. **Modération, clôture et incidents** : contenu dangereux/inadapté, harcèlement, fausse qualité expert, plagiat/appropriation, signalement, retrait provisoire, revue autorisée, recours, exclusion, annulation session, transfert des dossiers apprenant et respect du droit à l'effacement/rétention. Historiques réglementaires intègres, accès et journal d'audit selon rôle; suspension d'un expert révoque ses accès même si une réponse réseau revient.

## 59.3 Direction UI/UX propre au module

Masterclass est une destination réelle du bon univers, intégrée dans les cinq onglets décidés par parcours, pas un sixième onglet ajouté automatiquement. Entrée via accueil/ressources/apprentissage et recherche; accès direct « Mes ateliers » pour l'apprenant, « Sessions » pour l'enseignant, filtre par enfant/école pour le parent. Fiches riches mais ouvertes, couvertures HD authentiques de laboratoire, robotique, Arduino, éloquence, informatique, sciences et atelier technique, identité de mentor sans starification; photographie d'enfants seulement avec droits vérifiés. En-tête, menu ⋮, tiroir deux traits, statut système et Edge-to-Edge de §55–58; composition adaptée à la tâche, claire/premium, aucune signature IA. 

- Catalogue : recherche expansive avec focus, filtres compacts et résultats paginés stables. Scroll immersif, réduction naturelle du visuel, conservation du titre et action « S'inscrire » uniquement si éligible. 
- Fiche -> choix session : Shared Bounds/Element sur objet authentique; frise programme/agenda réelle, places affichées en valeur, recap accessible. Inscription action unique, étape progression authentique, résultat persistant, retour inverse exact.
- Atelier -> cours : le lecteur affiche titre, étape, durée si connue, ressources, navigation « Reprendre l'atelier », notes et activité; mode portrait/paysage/tablette, sous-titres/transcription autorisés, alternative claire pour faibles données, contrôles audio/vidéo accessibles; interruption ne rejoue pas l'inscription.
- Atelier -> projet : étapes colorées à partir des preuves (cobalt en cours, vert réellement validé, ambre attente, rouge refus, ardoise future, violet comparaison), progression jauge linéaire/anneau avec unité et objectif réel, sauvegarde puis envoi séparés, photo/code/PDF prévisualisables, résultat de correction contextualisé. Ne pas utiliser une animation de progression comme note, ni inventer un pourcentage de compétence.
- Bilan/attestation : radar des compétences seulement si mesure fiable et accessible, barres/chronologie des objectifs validés, liste textuelle équivalente; compteur stable, état « En attente de correction », « Attestation disponible » réellement confirmé; partage soumis à droit. PDF, preuve et référence distincts.
- Éditeur enseignant/mentor : composition native structurée, aperçu élève/parent, sections modulaires et relecture par rôle, prévisualisation avant publication, erreurs inline non techniques, reprise brouillon et annulation.
- Pilotage : chiffres réels par session/site/période, distinction inscrit/présent/terminé/validé; cartes/diagrammes de §55.9 selon utilité, animation sans masquer le dénominateur, refus explicite en cas de données non autorisées. 
- Exigences communes : FR/EN/AR (RTL)/Fulfulde complets, contrastes et TalkBack/cibles 48dp, texte agrandi, réduction mouvement, scroll inverse et Predictive Back, états hors-ligne/reprise, sécurité par périmètre, écran de verrouillage sans donnée sensible. Registre F16 MASTERCLASS à décliner en destinations MC01 à MC16 et variantes rôle, cycle, mode, abonnement, réseau et locales; ne jamais compter les composants communs VCLASS deux fois.

## 59.4 MC01–MC16 : sortie et preuves attendues

| ID | Recette autonome à préparer, sans exécuter durant le gel |
|---|---|
| MC01 | Configuration domaines, cycles et rôle NAXA/école/centre, validation expert/partenaire, refus d'acteur tiers. |
| MC02 | Création brouillon programme, session, capacité, prix le cas échéant, matériel, sécurité, modalité, langues, version et aperçu. |
| MC03 | Relecture/rejet/correction/publication réelle et retrait/version sans effacer parcours acquis; isolation école/centre. |
| MC04 | Catalogue recherche, filtre, détail, source et places réelles, retour/scroll, sémantique accessible. |
| MC05 | Parent multi-enfants ou adulte autonome : éligibilité, autorisation et refus d'autre compte, âge/niveau et prérequis. |
| MC06 | Réservation atomique, concurrence dernière place, liste attente, confirmation, annulation, reprogrammation et lecture calendrier. |
| MC07 | Gratuité et, uniquement si tarif futur validé, paiement refus/attente/confirmation/reçu/idempotence sans paiement réel en QA. |
| MC08 | Préparation et kit/consigne nécessaires, absence/alternative, alertes et date vérifiée. |
| MC09 | Intégration VCLASS-LIVE, accès, double entrée, micro/caméra refusés, interruption et retour, clôture et présence relue. |
| MC10 | VCLASS-LEARN, supports, lecture et reprise, droits média et offline protégé, révocation. |
| MC11 | Projet individuel/équipe et étapes réelles, permission pièces, brouillon/submit/relire, correction/version. |
| MC12 | Évaluation, feedback humain, rattrapage, réussite/refus et note scolaire isolée selon rôle. |
| MC13 | Attestation participation vs réussite, référence et PDF relu, contrôle de visibilité/partage, correction/retrait. |
| MC14 | Portfolio, parcours suivant, tableau parent/apprenant/mentor/direction et donnée réelle à la source. |
| MC15 | Modération et signalement, recours, personne non habilitée, révocation et isolation mineur/école, perte réseau. |
| MC16 | Maquettes toutes destinations, captures quatre langues × thèmes/états, vidéo transitions réelle, tests accessibilité, performance, retour prédictif. |

Intégrer ces recettes au registre cumulatif, réutiliser WideMeet, admission, BMS, notification, stockage et paiement validés de la famille sans preuve ou coût artificiel. Les essais locaux/logiciels accessibles doivent être prouvés et les seuls contrôles physiques incompressibles (kit réel, laboratoire, salle, appareil) regroupés distinctement après mise au vert autonome. Décision finale : trois univers pédagogiques complémentaires, **classe virtuelle en direct + cours asynchrones + Masterclass pratique**, s'intègrent dans Campus Android sans régression du cahier, sans inventer de tarification. Demander les images HD supplémentaires : kits Arduino/robotique éducative, informatique, laboratoire sécurisé, prise de parole/exposé, atelier adulte et encadrement, sans identification de mineur non autorisée.


# 60. Référentiel photographique livré par Mayak — complément du prompt maître UI/UX (22/12/2026)

Décision de Mayak : les images sont déposées dans le stockage du compte ChatGPT plutôt que dans GitHub. Les utiliser en priorité pour la direction NAXA Edu ; réutilisation des images compatibles de toute la famille NAXA autorisée, en conservant leur provenance, les droits d'usage, l'identité officielle et le contexte métier. Ne pas acheter de nouveaux médias ni créer de faux établissements. Ce chapitre complète les §§55–59, ne modifie aucune exigence fonctionnelle et ne constitue pas un ordre de développement.

Inventaire du lot d'images ajouté vers 17h17 (UTC+1), 11 JPEG inspectés visuellement individuellement ; 10 compositions distinctes apparentes (deux exemplaires de la scène volley, même taille et aspect ; égalité binaire non contrôlée). Les noms indiquent Vecteezy : sources de banque d'images/illustrations, non photos certifiées de véritables écoles ou personnels Campus. La licence commerciale, les éventuelles exigences d'attribution, les autorisations des modèles notamment mineurs, dimensions originales et qualité de recadrage restent à vérifier avant inclusion dans un APK commercial. Aucune affirmation de licence implicite ; photographie d'illustration ne devient jamais une identité, une classe ou un événement réel. Ne pas publier une image dont le droit de réutilisation n'est pas établi ; conserver un repli neutre.

| ID | Nom du fichier fourni | Usage retenu, à confirmer selon droits et recadrage |
|---|---|---|
| PH01 | vecteezy_boy-with-books-sitting-in-the-classroom_3446046.jpg | Scène d'apprentissage jeune public, livres et tableau ; accueil primaire/découverte facultative. Mineur reconnaissable : droit de modèle indispensable, ne pas appeler cet enfant un élève Campus. |
| PH02 | vecteezy_woman-student-holding-book-in-her-hand-and-study-back-to_3492180.jpg | Portrait apprenante avec livre, fond bleu et espace à gauche ; onboarding apprenant/formation, bibliothèque, continuité portrait vers plein écran. Ne pas en faire un compte fictif. |
| PH03 | vecteezy_portrait-informal-african-american-business-woman_12110839.jpg | Adulte dans une salle de formation, visage au premier plan ; centres de formation/apprentissage adulte. Ne pas la présenter comme formatrice ou cliente réelle. |
| PH04 | vecteezy_school-class-background-illustration_23712509.jpg | Salle vide bleue, mobilier et tableau ; fond d'introduction établissement et classe virtuelle, sans masquer les actions. Illustration générique, aucune école nommée. |
| PH05 | vecteezy_african-pupils-using-laptops-in-library-learning-computer_57186703.jpg | Élèves en uniformes devant ordinateurs dans une bibliothèque ; informatique, parcours junior et Masterclass numérique. Droit des mineurs et des marques visibles à vérifier ; jamais profil individuel ni établissement réel. |
| PH06 | vecteezy_student-desk-with-volleyball-bag-books-water-bottle-and_86227068.jpg | Sac, ballon, gourde et livres ; FENASCO/interclasses, préparation sportive et checklist ; pas de prétendu événement réel. Version suffixée (1) identique visuellement ; ne retenir qu'un exemplaire. |
| PH07 | vecteezy_modern-classroom-with-technology-and-empty-desks-for_25491419.jpg | Salle vide chaude et lumineuse, tables et tableau ; découverte et espace pédagogique. Rendu illustratif ; pas photo d'une école effectivement référencée. |
| PH08 | vecteezy_classroom-essentials-school-table-with-books-pencils-and_37320211.jpg | Globe, crayons, livres ; Bourse aux manuels, ressources, rentrée et contenus éditoriaux, pas image de preuve de matériel réel. Vérifier que le visuel n'enseigne pas une carte erronée. |
| PH09 | vecteezy_librarian-assisting-student-in-school-library-scanning-book_78799030.jpg | Bibliothécaire avec scanner, élève de dos ; bibliothèque, réservations et parcours scan ouvrage. N'implique aucun raccordement ni matériel fourni. |
| PH10 | vecteezy_woman-teaching-in-a-classroom-while-engaging-students-with_75529506.jpg | Enseignante en mouvement devant écran ; cours en direct, mentorat et prise de parole ; recadrage pour éviter le texte illisible à l'arrière-plan et les logos/éléments parasites. Jamais attestation d'identité de l'enseignante. |

Direction : préserver compositions, tonalité chaude/naturelle, blanc/bleu encre/jaune solaire et accents existants ; recadrages portrait/paysage, fonds edge-to-edge uniquement où utiles, surfaces en profondeur sans détourage avec contour ni texte décoratif. Une image n'est pas systématique ; préférer composition claire et immédiate sur pointage/urgence/notes/finances. Aucun gonflement de fichier par upscale présenté comme HD originale : mesurer la définition de la ressource à réception native et choisir taille, compression et formats adaptés sans détériorer l'immersion. Charger progressivement et conserver les proportions, description accessible si informative, ignorer sémantiquement le décor. 
Pour les ateliers Arduino, robotique, laboratoire, les écoles réelles (façades, annuaire), cantine, transport et événements camerounais, chercher d'abord dans les images compatibles déjà présentes dans NAXA Famille ; distinguer visuel générique d'un établissement authentifié. Si aucune image appropriée/licenciée, utiliser un repli sobre ou illustratif signalé; ne pas bloquer le travail des autres parcours. Toute future réutilisation doit être inscrite dans le registre d'assets par source, propriétaire/autorisation, identité visuelle, rôle, écran, cadrage, dimensions, contraste, destination et preuve. 
**Gel** : images examinées, affectations documentées ; aucun transfert des JPEG vers le repo, nouveau code, recette, déploiement ou achat de média. Respect intégral du prompt maître et des trois modules pédagogiques.



# 61. Direction finale de refonte sur mesure — expérience immersive NAXA Edu de bout en bout

**Référentiel final du 22/12/2026 :** §§55 à 60 et présent §61 sont consolidés dans la version unique [PROMPT_MAITRE_UI_UX_ANDROID_CAMPUS237.md](../../docs/apps/campus237/PROMPT_MAITRE_UI_UX_ANDROID_CAMPUS237.md). Les exigences métier du cahier entier, les tarifs, les droits et les exclusions restent des contraintes impératives. Le prompt n'est pas un exemple de design ni une permission d'implémenter à ce stade : il est la spécification de la future refonte intégrale, Android native en priorité absolue, à réaliser en une seule passe autonome dès autorisation explicite. Conception visuelle/expérience à neuf, moteur et preuves compatibles préservés, aucune régression ni diminution, aucun code, recette ou déploiement maintenant.

## 61.1 Identité sensorielle, colorimétrie et contraste

Trois couleurs principales : 
1. **Blanc lumière #FFFFFF** : lisibilité, espace, rythme, surfaces de consultation et de saisie.
2. **Bleu encre #16345E** : identité éducative de confiance, ancrage navigation/typographie, titres, états actifs et profondeur nocturne.
3. **Jaune solaire #F5C841** : énergie, découverte, jalons pédagogiques, sélection et mise en évidence d'une action utile; utiliser du texte bleu encre ou quasi noir lisible, pas du texte blanc faible contraste.

Cinq couleurs secondaires, chacune avec une fonction stable et des variantes claires/sombres :
- **Vert forêt #1F7A4D** : présence/validation/réussite réellement constatées.
- **Ambre #995800** : attente, échéance, attention, information non confirmée et données anciennes.
- **Rouge signal #C62838** : erreur/refus/incident réel et action destructive, sans alarmisme visuel injustifié.
- **Violet iris #6845B5** : connaissance, compétence, deuxième série, comparaison et atelier pédagogique.
- **Gris ardoise #526171** : neutralité, historique, repères, états futurs et légendes.

Couleurs riches signifie intensité des accents, combinaison expressive dans photographies, graphiques et moments interactifs, aplats nets et contrastes maîtrisés, non accumulation de couleurs arbitraires. Garder blanc dominant pour le jour et un bleu encre profond/nuancé pour la nuit ; neutres dérivés, variantes tonales et surfaces de contraste ne sont pas de nouvelles couleurs de marque. Plus de richesse dans le catalogue, Masterclass, découverte, activités, vie scolaire et données réelles ; moins de décoration sur présence, incident, accès, note, paiement et dossiers administratifs. Les accents ne se substituent pas à des libellés ou icônes, ne renversent pas le sens d'un indicateur et ne remplacent jamais le logo officiel. Tester chaque token en thème clair/sombre, sélection, repos, pressé, focus, disabled, erreurs, reflets extérieurs, filtre chromatique et textes agrandis ; contrastes sur photo selon zone et non via halo décoratif. Établir une grille Manrope et polices AR/fulfulde réellement compatibles, titres éditoriaux personnels et chiffres tabulaires, rythme hiérarchique cohérent, sans titres répétitifs ni langage IA. 

## 61.2 Architecture d'expérience par acteur, structure et cycle

Ne pas confondre navigation parent, élève/apprenant, professeur, direction/promoteur et staff NAXA/My NAXA. Concevoir chaque accueil par intention, données et urgences du rôle, sans transformer les profils en déclinaisons cosmétiques d'un dashboard générique. Exactement cinq onglets inférieurs pour les espaces principaux, déterminés sans solliciter Mayak à partir du cahier des droits et des tâches réelles. Le tiroir a deux traits asymétriques, le menu contextuel ⋮ se trouve à l'autre extrémité, les deux s'adaptent naturellement au RTL. La barre d'état réelle Android (heure, réseau, batterie et pourcentage si activé) reste visible au-dessus du contenu en Edge-to-Edge ; ne pas la redessiner. Chaque destination ou geste part du bon contexte, garde pile, scroll, brouillon et enfant/site sélectionné, relit le résultat confirmé et supporte retour prédictif/interruption. L'architecture Android native Kotlin/Compose respecte la version compatible de Navigation 3/Material 3 et les mécanismes natifs de gestes, Focus, sheets et clavier. Aucun repli Web/PWA, sauf ouverture explicite d'un portail externe officiel par Custom Tab/navigation officielle expliquée, sans prétendre que c'est une fonctionnalité native. 

- **Parent maternelle** : priorité remise/présence/sécurité, routine, communication, soins et événements autorisés, progression descriptive et photos légitimes. Ne pas inventer des moyennes ou classements non applicables.
- **Parent primaire** : arrivée/absence, travaux et progression, bulletins/compétences, manuels, enseignants, autorisations et activité ; calendrier familial et communication.
- **Parent secondaire** : emploi du temps, notes/matières/examens, orientations et projets, enseignants, compétitions, défilés, transfert et démarches; mêmes protections de sécurité.
- **Apprenant centre de formation** : accueil « Mon parcours », modules, séances, stage et projets/attestation, planning, échéance, absence, évaluation/rattrapage, Masterclass. Compte autonome selon droit ; tuteur seulement si nécessaire et vérifié.
- **Parent multi-enfants/multi-écoles** : profil parent unique, enfants clairement distincts, établissement et période associés, switch immédiat sans contamination ; agrégation limitée à son périmètre, abonnement Premium couvrant les enfants vérifiés dans le respect des décisions validées. Ne jamais mélanger les bulletins.
- **Personnel enseignant** : compte et missions autorisés, classes et matière choisies, état du jour, appel et cours rapides, correction et revue, échanges contextualisés, classe virtuelle et suivi réel. 
- **Direction / promoteur** : vraie expérience école/complexe/multi-école, structure et contexte actif, tableaux et tâches, communication gratuite même sans ERP, API CONNECT gratuite, ERP payant séparé, accès sectorisés et consolidation autorisée. 
- **My NAXA staff habilité** : création et accompagnement d'une école, validation/révocation des habilitations, intégration et suivi commercial dans le périmètre strict des rôles, aucune consultation automatique de données enfants. NAXA+ demeure pharmacie et ne sert pas à créer les comptes écoles.
- **Autres rôles** : secrétaire, surveillant, comptable, bibliothécaire, transport, cantine, mentor, partenaire, administration ; concevoir les espaces et sorties par autorisations effectives, pas par l'accès à un parent de démonstration. Toute destination doit respecter le rôle/cycle/langue et la source.

## 61.3 Storyboards architecturaux de finalité, parcours complets 

Ces lignes sont des exigences de conception et de storyboard, par famille F01–F16, à transformer en maquettes de chaque écran/état réel ; les détails atomiques du CDC ne sont pas remplacés par un résumé. La conception doit donner à chaque famille un langage visuel et d'interaction lié à sa tâche.

| Famille / expérience | Composition immersive attendue et transitions jusqu'au résultat relu | Références vidéo / photos initiales (indices §58.2, §60) |
|---|---|---|
| F01 Accès | Accueil d'identité sobre → choix rôle/cycle → connexion/inscription par transformation liquide maîtrisée → OTP et progression visuelle vérifiée → contexte actif ; retour et échecs sans effacer. Photo onboarding adaptée au public, jamais formulaire générique répétitif. | V03,04,06,08,20 ; PH02,03,04 |
| F02 Organisation | Choix immersif des trois architectures réellement distinctes, composition progressive de l'organisation avec résumé, vérification, rattachement et activation ; sélecteur de site au doigt, confirmation et retour sans données anciennes. | V01,09,19,22 ; PH04,07 |
| F03 Admissions/annuaire/résultats | Galerie et recherche expansive, résultats filtrés, fiche école réelle au scroll profond, continuité du visuel vers visite/admission ; dossier à sections, documents/scan et revue de liste par ligne et source, aperçu, publication autorisée et résultat individuel. | V12,14,16,20,21,23 ; PH04,07 en illustration uniquement |
| F04 Famille/apprenant | « Aujourd'hui » par enfant/établissement, frise calendrier, passage partagé du devoir/événement au détail, bulletin lisible et statistiques animées colorées de progression réelle ; documents, échéances et retour au jour exact. Accueil adulte différencié. | V13,19,20 ; PH01,02,03,08 |
| F05 Sécurité/bien-être | Présence/retour enfant et statut réel immédiatement lisibles, timeline d'autorisation, map de bus uniquement si source réelle, météo et alerte intelligibles, accès incident et justificatif sans temps d'attente décoratif. | V07,10,19,22,24 ; pas de photo sur urgence |
| F06 Activités | Récit visuel événement avant/pendant/après, photo et détails vrais, jalons, inscriptions, consentement et checklist matérielle, déplacement/point de récupération et résultats, galerie autorisée. Les états à venir restent neutres. | V01,07,14,16,23,24 ; PH06 |
| F07 Communication | Babillard éditorial, annonce officielle séparée de conversation, reveal contextualisé, fichier et rendez-vous en panneau ancré, notifications/convocation et réponse, retour vers message initial. Menus de modération réellement contextuels. | V02,10,16,17,18,23 ; PH03 si contexte éditorial légitime |
| F08 Transfert | Dossier continu avec identité minimale, étapes documentées et timeline bicolore/états fiables, pièces et contrôle du statut réel, aperçu de décision, reprise/annulation/recours sans perdre le dossier. | V01,02,07,12,18 ; pas de photo décorative |
| F09 Pédagogie professeur | Agenda par date/matière, classe → séance → appel → préparation → saisie de notes/corrections → validation/publication, conservation contexte et brouillon ; chartes et gestes rapides, chiffres exacts, distinctions notes brouillon/validées. | V12,13,19,20 ; PH10 |
| F10 Services | Bibliothèque/bourse : recherche, photo véritable du manuel quand disponible, quantité/lot/réservation ou échange, scan et résultat relu, annulation et litiges. Cantine/transport : action express, disponibilité et état exacts ; carte seulement si trajet connu. | V01,07,12,15,22,24 ; PH08,09 |
| F11 Finance/abonnements | Total, échéances et solde stables, changement de plan et conditions, paiement déclaré vs confirmé et reçu relu, QR et justificatif vérifiés. Pas d'animation remplaçant un débit ; lien officiel clairement identifié, retour au dossier. | V12,13,15,22 ; pas de décor en caisse |
| F12 ERP/pilotage | Tableau de pilotage par intention et rôle, graphes colorés quand ils ont des valeurs authentiques, seuils, filtres période/site, drill-down jusqu'au dossier ou rapport, retour sans défilement perdu. Éviter les tableaux de chiffres décoratifs. | V09,13,19 ; PH03 seulement page éditoriale |
| F13 Plateforme/CONNECT | Flux d'activation école et intégration partenaire : état, origine de donnée, contrôle, synchronisation, erreurs/rejeu et autorisation ; page échange/rapport cohérente, jamais exposition de secret. | V02,13,18 ; aucune photo de données sensibles |
| F14 Transversal | Tiroir animé synchronisé, cinq piles et sélection active, menu ⋮ ancré, scroll et thème continu, retour prédictif système, interruptions, langue et accessibilité, sauvegarde/reprise sans contamination. | V02,05,06,08,09,17,18 |
| F15 Classes virtuelles | Parcours planifier → préparer → entrer salle → cours → preuve/présence → replay autorisé, et cours différé → leçon → devoir → correction. Portrait/paysage, bandeau présence réel, transitions entre ressource, question et cours sans perdre l'état. | V08,09,13,18,19,20 ; PH04,05,10 |
| F16 Masterclass | Catalogue riche, atelier et expert autorisés, session, checklist kit, participation live/présentiel/différé, projet en étapes colorées, rétroaction, acquis et attestation. Continuité de la couverture vers la session et le projet, jauge réelle et portfolio. | V01,12,13,16,19,20 ; PH03,05,10 et médias famille compatibles |

Une photo de référence peut devenir guide de composition ou média livré uniquement après droit et adéquation vérifiés ; l'image finale d'un établissement, de ses élèves ou d'un intervenant provient de cet établissement ou d'une source authentifiée autorisée. Jamais de photographie stock comme identité réelle.

## 61.4 Les 24 vidéos et les images sont des références **de finalité** et non des références décoratives

Le niveau visuel, le ressenti cinétique, la qualité de navigation, la continuité conceptuelle, la profondeur, l'apparition progressive de contenu et la hiérarchie observés doivent être effectivement retrouvés dans le résultat Android Campus. Les vidéos ne valident ni technique ni métier des auteurs et ne transforment pas un exemple en fonctionnalité hors périmètre. Pour chaque extrait, établir une fiche d'écart stricte :
- référence vidéo/planche horodatée + passage et principe précis; image PH ou asset compatible source/provenance/licence, écran/état/rôle, but et raison du choix ; préciser pourquoi un extrait hors métier ne doit pas être copié.
- dessiner les états successifs, maquettes haute fidélité et storyboard ou prototype interactif, dimensions et tokens, trajectoire/rythme/courbe, interaction à un doigt, entrée, sortie, retour, annulation, interruption, défilement, reprise et accessibilité.
- à la reprise autorisée, réaliser sur le candidat cumulatif, puis produire vidéo Android réelle et capture de même état, clair/sombre et langues, mouvement/vitesse réellement mesurés et comparatif avec référence. Un storyboard permet de figer le design, ne prouve pas l'implémentation.
- noter indépendamment **fidélité du principe, pertinence métier, qualité d'exécution, continuité dans les deux sens, lisibilité et accessibilité, performance**, et écart restant. Toute divergence doit être motivée par ergonomie, métier, droits, appareil ou réduction d'animation, pas par commodité. Une référence non pertinente ne doit pas être reproduite artificiellement : proposer la transposition et prouver la décision.
- pas de déclaration « conforme » sur la seule existence d'une API, d'une route, d'un code ou d'une capture fixe pour un effet animé ; sous-états, états d'erreur, filtres, dialogs, notifications, langues, reprise, actions réelles et données revenant après interruption sont inclus.
- enrichir le registre d'assets à partir du stockage du compte et du repo FAMILLE-NAXA, sélectionner selon contexte, qualité, droits, impact, caractère visuel spécifique au métier ; pas de besoin d'autorisation de Mayak pour chaque choix réversible compatible, mais pas d'usage externe/licence non établie ni données privées croisées.
- restituer 24 références auditées × usages pertinents, écran × état × geste × profil × langue × thème × référence × maquette × preuve. L'objectif est une refonte que l'on reconnaît à l'écran comme NAXA Edu, et dont **l'expérience finale** atteint le niveau des vidéos et images, pas une liste d'animations promises.

Renforcer tous mouvements des §§55.6, 55.8, 55.9, 58.2, 58.6 : vrais indicateurs et valeurs, jauges linéaires/circulaires/semi-circulaires/liquides, sections et segments, compteurs, courbes, sparklines, barres et empilées, secteurs/anneaux, heatmap, steppers, timelines, carte et marqueurs, transitions confirmation/attente/refus ; déclencher à la visibilité, partir de valeur précédente, légendes immédiatement disponibles, jamais de données fantômes. Le scroll implique aussi micro-mouvements des en-têtes et révélations justifiées, pas une cascade d'effets gratuits. Approche motion systémique définie dès les maquettes. Toutes les exigences UNSLOP de la famille sont obligatoires ; conserver la singularité, les repères réellement utiles, et supprimer les signatures génériques sans aplatir l'expérience.

## 61.5 Livrables de conception avant le moindre code

Pour chaque famille et profil : inventaire routes existantes et futures, table des obligations et de leur propriétaire unique ; design system complet, variantes et locales ; architecture navigation et droits ; wireframes de tâche, maquettes haute fidélité de toutes les destinations/états et storyboards de tous les mouvements ; registre source et finalité ; matrice anti-slop et accessibilité ; critères de recette sous identifiants stables et test de sortie ; réutilisation prouvée ou développement futur de l'absent. La présente consolidation est le cahier directeur de ces livrables, elle ne prétend pas que chaque maquette ou animation est déjà rendue. Les quatre racines actuellement constatées et 29/29 tests de 9467bd56 ne sont pas un dénominateur de refonte globale. Ne pas construire pendant le gel. À la décision de reprendre, avancer en lots parallèles sur un seul candidat, traiter les causes des échecs à l'échelle du périmètre, corriger et relancer, réutiliser d'abord les preuves équivalentes et poursuivre jusqu'au vert autonome. 

## 61.6 Contre-audit final contradictoire (22/12/2026)

Contrôle du cahier et du prompt maître sauvegardés : comparaison intégrale à la révision précédente, six sources maîtresses nommées et liées, 24 lignes vidéo distinctes indexées 01–24, dix familles images PH01–PH10 (11 fichiers examinés), 16 familles cibles F01–F16, trois couleurs principales et cinq secondaires présentes, exigences de conception à neuf, native Android, UNSLOP, cinq onglets, gestes et animations, trois modules pédagogiques et quatre langues obligatoires retrouvées. Les preuves du candidat 9467bd56 (quatre racines de composition, 29 tests et sept captures) sont explicitement distinctes des obligations futures ; pas de couverture inventée. Aucun métier, tarif ou rôle validé retiré. Corrections de lisibilité : toutes mentions historiques « FR/EN » des sections 55–57 sont étendues aux quatre langues FR, EN, AR RTL, fulfulde (§58.5), sans exception pour les recettes EXAM ; les mentions initiales de 15 familles et demande de photos reflètent le jalon antérieur, le verdict applicable est **16 familles et 11 fichiers photo déjà inspectés**, compléter seulement les assets utiles manquants. Les références vidéo/image sont des critères de finalité (§61.4), non de simples suggestions. Le principe de conception à zéro de l'UI/UX, avec conservation du patrimoine technique et fonctionnel, est impératif sur **tous** les écrans et sous-états, y compris ceux dont les preuves existantes restent valables pour la fonctionnalité. Navigation interne Android native ; seuls ponts explicites vers services institutionnels externes autorisés. Le lien autonome vers le prompt et le référentiel UNSLOP est vérifié et rendu absolu dans la version autonome pour éviter les erreurs de navigation entre dossiers.

Règle de clôture de ce contre-audit : toute différence future entre cahier et prompt doit être corrigée dans les deux documents et la continuité ; le document source historique reste intact. Le gel documentaire demeure, aucun développement ni nouvelle recette. La refonte et ses qualifications visuelles/techniques futures ne sont pas déclarées vertes par ce contrôle de cohérence documentaire.

## 62. Arbitrage final de navigation — cinq onglets, onglet central distinct (22/12/2026, 17h48)

Décision explicite de Mayak : exactement cinq destinations réelles dans la navigation inférieure, et **le troisième onglet (au centre) doit être visuellement mis en avant**. Déterminer sa destination par rôle et intention métier sans solliciter Mayak pour les libellés, sauf ordre contraire déjà validé compatible ; cette mise en avant n'est ni un bouton d'action flottant déguisé, ni un sixième onglet, ni une géométrie qui déplace les autres cibles. Le centre reste une vraie destination avec sa pile, titre, sélection, état, scroll et brouillons préservés. Donner une présence plus forte par un fond/forme/taille ou accent chromatique maîtrisé (jaune solaire et texte/icône contrastés selon charte, au besoin une variante contrastée sombre), une animation courte et interrompable de sélection, sans masquer des informations, couper les libellés, réduire les cibles 48 dp ni altérer le geste système/retour prédictif. Une personne doit comprendre le statut sélectionné sans couleur seule, et bénéficier du même accès via TalkBack et animations réduites ; aucune surélévation/radius décorative automatique. En RTL le troisième reste au centre, ordre et navigation adaptés selon sens de lecture. Aucun autre changement du prompt, des fonctionnalités ou du cahier ; le mandat de gel documentaire demeure, aucune modification de code, CI, déploiement ou coût.


## 63. Avis des parents sur les écoles et notification de fin d'affectation enseignante (23/12/2026)

Décisions de Mayak : les parents peuvent attribuer un nombre d'étoiles à une école ; lors du retrait des accès d'un enseignant, les parents concernés sont notifiés de la fin de son affectation. Complète FAMILY, SCHOOL FINDER, COMMUNICATION, CONNECT et le cycle de vie des droits existants, sans supprimer ni modifier les fonctionnalités déjà validées. Android d'abord, aucun code dans cette passe.

### 63.1. Évaluer un établissement

- Proposer une note de 1 à 5 étoiles avec libellés compréhensibles et confirmation explicite. Parent authentifié et lien vérifié avec l'établissement ; une note active par compte parent et établissement, même avec plusieurs enfants. Le parent peut retrouver, modifier ou retirer sa propre note ; ne pas cumuler les versions. Ne jamais imposer une note pour consulter ou utiliser une fonctionnalité.
- Depuis la fiche de l'établissement (SCHOOL FINDER et espace FAMILY concerné), afficher la moyenne calculée sur les avis admissibles, le nombre d'avis et la répartition des étoiles ; état « Pas encore d'avis » distinct d'une note zéro. Pas de note fictive, d'identité d'enfant, de classement artificiel ou de note payée. La direction peut consulter les agrégats et signaler un abus mais ne peut ni attribuer, ni changer, ni effacer une note légitime.
- Isoler écoles, composantes et groupes multisites : l'avis cible l'établissement réellement fréquenté, pas une autre école du groupe. Préserver la confidentialité (pas de liste nominative publique de parents/enfants), modération impartiale, audit des signalements, pas d'identification individuelle à partir de petits agrégats. Prévoir abus, doublon, compte non habilité, changement d'école, absence de réseau et réessai idempotent. La décision de retrait pour abus est tracée et contestable.
- Fonction parent gratuite et indépendante de la licence ERP, aussi pour les écoles reliées par CONNECT ; le connecteur n'a pas le droit d'usurper une note parentale. Aucun changement des tarifs.

### 63.2. Fin d'affectation d'un enseignant et retrait d'accès

- Déclencheur : changement d'affectation effectivement validé et persisté par une autorité habilitée (direction/gestion des droits ou source ERP connectée autorisée). Distinguer remplacement temporaire, changement de matière/classe, départ d'un établissement, suspension provisoire et révocation globale ; chacun doit produire un état exact. Une révocation technique sans changement d'affectation confirmé ne doit pas inventer un départ. Retirer les droits actifs au périmètre concerné dès l'effet de la décision ; préserver les autres affectations légitimes, les anciens bulletins et contenus historiques dont les destinataires conservent le droit. Interdire immédiatement nouvelle lecture/écriture, message ou session active hors habilitation ; vérifier caches, jetons et liens directs.
- Notifier automatiquement les parents/tuteurs habilités des élèves réellement concernés, et l'apprenant autonome le cas échéant, une seule fois par événement confirmé et destinataire. Exemple départ effectif : « Mme [nom] n'est plus enseignante de [matière/classe] à [établissement], à compter du [date]. » Si simple réaffectation : message spécifique au cours/classe ; ne pas annoncer un départ de l'école si elle y enseigne encore. Si remplaçant confirmé, préciser son nom, sa matière et l'accès à sa fiche/messagerie ; sinon « Votre établissement vous informera du remplacement. » Ne jamais divulguer motifs disciplinaires, situation RH, données privées ni notifier les parents d'une classe non concernée. La notification ouvre le contexte enfant/école puis l'annuaire actualisé, avec historique des communications accessible selon droits. Les prévisualisations sur écran verrouillé restent sobres.
- Si décision future, distinguer annonce de changement et date effective ; annulation/correction versionnée, informant seulement les destinataires concernés. Rejeu de l'ERP, conflit, enseignant multisite, déconnexion, droit révoqué entre envoi et consultation : dédupliquer et revalider les droits côté serveur. Gratuité de COMMUNICATION/CONNECT avec ou sans ERP, aucune dépendance à l'offre familiale payante.

### 63.3. Direction UI/UX et recettes

Deux parcours natifs cohérents avec la refonte intégrale : fiche école avec étoiles accessibles, répartition colorée lisible, panneau de notation et états non évaluable/vide/en cours/erreur/confirmé ; annuaire enseignant et notification de changement avec date, contexte enfant/école, transition et nouvel interlocuteur si confirmé. Respecter cinq onglets et centre distinct, UNSLOP, vrai rendu clair/sombre, français/anglais/arabe RTL/fulfulde, texte agrandi, TalkBack, zones tactiles 48 dp, mouvement réduit, aucun état transmis par couleur seule. Ne pas ajouter d'onglet pour ces parcours.

| Recette | Attendu |
|---|---|
| SCH-RATE-01 | Parent lié attribue 1 à 5 étoiles ; note relue, moyenne/nombre actualisés, école sans avis. |
| SCH-RATE-02 | Même parent réévalue/retire, multi-enfants ne dédouble pas, rejet tiers et autres écoles, modération sans manipulation de note. |
| SCH-RATE-03 | Gratuit/ERP/CONNECT, refus, réseau coupé et rejeu, agrégats sans données personnelles, quatre langues et accessibilité. |
| EDU-EXIT-01 | Retrait confirmé d'un enseignant : droits révoqués sur le bon périmètre, annuaire mis à jour, notifications ciblées, résultat relu. |
| EDU-EXIT-02 | Réaffectation temporaire, définitive ou multisite ; seuls élèves et tuteurs concernés, message exact, remplaçant connu/inconnu, conservation des historiques autorisés. |
| EDU-EXIT-03 | Événement futur/annulé/corrigé, répétition, réponse tardive, réseau interrompu, lien direct, session active et confidentialité des notifications ; absence de fuite. |

Contre-audit documentaire : §54.11–54.12 (gratuité et CONNECT), FAM09-04 (annuaire/messagerie et retrait d'affectation), SCHOOL FINDER, droits de site et enseignants multisites restent applicables. Réutiliser le moteur de transition enseignant existant après contrôle ; nouveaux critères complètent les preuves existantes sans les déclarer acquises. Aucun développement, recette, déploiement ni modification de tarifs autorisés par cet ajout.
