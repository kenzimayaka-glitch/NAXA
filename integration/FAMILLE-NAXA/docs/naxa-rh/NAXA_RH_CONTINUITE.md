# NAXA RH — Document de continuité
**15 décembre 2026 — Initialisation documentaire**
Branche dédiée work/naxa-rh créée depuis main sur demande explicite du propriétaire. Aucun merge ni modification intentionnelle de main. Aucun déploiement, migration, changement de production ou modification de JOBLY. 
## Références canoniques de cette branche
- [Cahier maître V1.1](NAXA_RH_CAHIER_DES_CHARGES_V1.md) — 60 modules/12 univers, 21 recommandations, contrats JOBLY, 12 bulks, sécurité et paie. Commit 28469df8e6fd26f86676dfb3591586a3965a8b3a ; 60 modules conservés.
- [Matrice de qualification](NAXA_RH_MATRICE_RECETTES.md) — 60 recettes minimales + 16 campagnes transversales, toutes NON EXÉCUTÉES. Dernier commit : 0985822b9e6a231834eea5a0afd4c4fe14c431b5.
- Règles groupe : ../../AGENTS.md, ../ARCHITECTURE_CIBLE.md, ../CONTINUITE.md. La demande explicite de branche déroge à la règle main uniquement pour NAXA RH. Le périmètre historique des autres applications n'est pas modifié.
## Tableau de vérité
| Périmètre | État | Preuve / réserve | Prochaine action |
|---|---|---|---|
| Branche | 🟢 | création GitHub confirmée | maintenir isolation |
| Cahier maître | 🟢 documentaire | 60 modules relus, commit ci-dessus | revue contradictions et arbitrages |
| Matrice initiale | 🟢 documentaire | commit ci-dessus ; recettes NON EXÉCUTÉES | compléter liens route/test/CI |
| B00 audit patrimoine | 🟡 | 20 donneurs, 6 arbres Git, 6 catalogues Supabase (1769 tables), ACL ciblés et parité 2 RPC JOBLY, 4 runs historiques Jobly | dépendances/licences, branches restantes, contraintes et façades famille_core, Replay Famille, Storage, tests d'isolation et non-régression |
| B01 IAM/architecture | ⚪ | conception seulement | qualifier famille_core et NAXA Identity, isolation et Replay Famille |
| B02 dossiers/contrats | ⚪ | non construit | implémenter après IAM |
| B03 temps/planning | ⚪ | non construit | récupérer mécanismes GRILLAD/HOTEL/BOOTIK/SERVICES |
| B04 paie/commissions | ⚪ | barèmes non certifiés, aucun moteur | revue expert local et jeux d'or |
| B05 performance/finance | ⚪ | non construit | définir preuves et attribution |
| B06 JOBLY Connect | 🟡 conception | routes et 2 RPC réelles, parité de définition PROD/E2E ; passerelle inter-tenant non construite | audit code recruteur et habilitations, contrat bilatéral |
| B07 formation/carrière | ⚪ | non construit | cartographie compétences et JOBLY |
| B08 conformité/HSE | 🟡 cadrage | sources officielles repérées ; analyse juridique non achevée | expert droit social, DGI, CNPS et privacy |
| B09 connecteurs ERP | ⚪ | mapping documentaire seulement | vérifier composants, contrats et source de vérité |
| B10 Android/IA/notifications | ⚪ | non construit | design, routes, socle et tests |
| B11 qualification intégrale | ⚪ | aucune campagne, aucun APK | exécuter sur SHA cible |
| Publication/migration Production | ⚪ | non autorisées pour cette passe | autorisation distincte après qualification |
🟢 signifie ici uniquement preuve documentaire ou opération Git, jamais produit livré. 🟡 = ouvert/partiel, 🔴 = blocage ou échec établi, ⚪ = non exécuté. Aucun rouge technique n'est déclaré sans test, ce qui ne signifie pas absence de risque. 
## Reprise impérative
1. Ne pas recréer le cadrage. Lire les deux documents, les décisions groupe, puis inspecter le HEAD courant de work/naxa-rh et le patrimoine des branches des applications.
2. B00 : reprendre le registre technique versionné ; compléter branches restantes, dépendances/licences, tests et schémas en lecture seule ; ne pas refaire l'inventaire initial.
3. Contrôler le vrai code JOBLY recruteur sur branche active : API, organisation, candidature, offre et décision ; aucun changement JOBLY sans mandat de branche/écriture approprié.
4. En parallèle, préparer ADR IAM, design system, modèle tenant et contrats d'événements, plan de qualification paie camerounaise et privacy ; ne pas appliquer de migration Production.
5. Pour chaque bulk, enregistrer décision, fichiers et SHA, test ID, lien CI, résultat réel, réserve, dépendance, prochain geste. Reprendre uniquement les réserves ouvertes. Ne pas inventer de preuves ou qualifier une maquette.
## Décisions et risques
Le produit autonome et le lien JOBLY sont demandés. Android natif initial, marque vert pétrole/jaune, modèle Accès/Premium par effectifs, SLO et architecture proposés à valider. Pas de tarifs définitifs, barèmes ou règles de paie certifiés. Le dépôt est public selon le contrôle initial : aucune donnée personnelle, aucun secret. Les schémas/flux décrits sont conceptuels, non constatés. Le dépôt JOBLY est séparé ; l'accès en écriture n'a pas été qualifié dans cette passe. Règle FAM-020 mensuel/annuel 12 pour 10 préservée. 

## BULK00 — passe 1 et décision de périmètre (15/12/2026)
R22, R23, R24 retirées sur décision du propriétaire ; 60 modules et JOBLY Connect intacts, 21 recommandations restantes. [Rapport technique BULK00](NAXA_RH_BULK00_AUDIT_PATRIMOINE.md), commit 9eee442fc965878358a13a09d7f928fb070fdc42. 15 732 entrées Git sur les trois main, 20 composants donneurs inspectés, trois arbres de branches complémentaires. Contradictions prioritaires : moteur de paie historique = prévisualisation, billing-core autorise 3/6 mois (incompatible FAM-020), whitelists app/tenant historiques, lecture JOBLY peut muter état candidature, API recruteur non qualifiée pour intégration machine-to-machine, sauvegarde Drive non qualifiée RH. Aucun test CI ni migration exécuté ; B00 demeure jaune. Ne modifier aucun donneur, aucun main, aucune production. 

## BULK00 — passe 2 (15/12/2026)
Rapport technique complété §7 : commit de69ecda6bc0c521145882e7be652fe0ab02c100. 6 projets Supabase interrogés en lecture seule (1769 tables, 1752 RLS). 17 tables sec_private sans RLS mais sans DML direct anon/authenticated : réserve défense en profondeur, pas fuite prouvée. famille_core organizations/memberships/applications/organization_apps existent, candidat au socle IAM. Deux NAXA distincts ; pointage individuel et rapports présents en Replay historique, non constatés en Prod historique. JOBLY PROD/E2E : mêmes définitions des deux RPC lot6, service_role uniquement parmi rôles testés ; ACCEPT entraîne HIRED et clôture vivier, pas de transfert RH. Ne jamais rejouer ACCEPT pour synchroniser. 4 runs historiques Jobly success au SHA natif inspecté, pas de recette RH. Prochain geste : qualification contraintes, RPC, Storage et dépendances, stratégie Replay Famille et tests donneurs ; B00 reste JAUNE. Aucune migration, aucun changement des donneurs ou de production.

## Bulk Android accès — preuve de relève d'acteur

[QA `5903f451`, job 156717923037](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50784179988/job/156717923037) : compilation et JVM réussies ; démarrage déconnecté, 2/2 Compose et rendu à 200 % après redémarrage vérifiés dans le journal. Une relève d'acteur sur le même site reste refusée sans droit ; une réponse de l'acteur précédent n'est pas projetée, même après réautorisation. La recette est une fixture de projection locale. L'APK n'a toujours pas d'adaptateur d'identité autorisé et ne peut qualifier une première connexion, une invitation ou une révocation hébergée. Aucun retour physique ou droit réel déduit.


## 22/12/2026 — Direction artistique Android native figée, aucune construction
[Prompt maître RH 360°](PROMPT_MAITRE_UI_UX_ANDROID_NAXA_RH.md) enregistré sur branche QA existante qa/rh-assignment-scope-20261221, commit [bcaea588](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/commit/bcaea5880b80a606721860641fcf04c0625d093c) ; contenu intégral relu à l'identique, 49 033 caractères. Contre-audit documentaire : les RH01 à RH60 et R01–21 du CDC, tous E/R/T reproduits exactement, socle d'accès et dossiers, organisation/rôles, 12 univers, manques des parcours natifs, 24 correspondances des vidéos de finalité ; 3 principales blanc/vert pétrole/jaune canari et 5 secondaires (menthe=tonalité), 5 onglets selon profil, drawer 2 traits, ⋮, barre système native edge-to-edge, Predictive Back, scroll, motions, accessibilité, UNSLOP et critères de vert cumulatif. Aucun asset/copier du code, aucune nouvelle CI, migration, production ni coût.
Consolidation du diagnostic : dernier candidat binaire prouvé [8d0145ab / 50853442764](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50853442764/job/156956188989) vert limité (annuaire déconnecté, une racine, 6 sous-états code, build/JVM/API35). Branche dérivée 50eba36f : [50896015443](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50896015443) SUCCESS, contrôle préparatoire de relecture locale par scope/id/poste/date seulement, aucune écriture RH validée. RH-AFF-01…04, fournisseur IAM/RH, vraie lecture et insertion/relecture de mutation, paie et 60 parcours métier restent ouverts. Les rôles et permissions historiques, barèmes non certifiés et R22–24 exclus demeurent inchangés. Préserve l'ancienne continuité. Reprise uniquement sur ordre explicite : qualifier fournisseur réel isolé, concevoir maquettes chaque rôle/route/état, réutiliser acquis, traiter tous lots indépendants avec corrections/relectures/proofs sur candidat cumulatif ; pas de déclaration exhaustive verte à partir de ces preuves limitées.


### 22/12/2026 — contre-audit du nombre d'onglets (complément documentaire)
[Prompt précisé, commit 866d5cb4](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/commit/866d5cb4ca3a450f5693898a26b41276100d407e). CDC RH §1 : [V] décision explicite, [P] proposition à arbitrer. Le §13 est marqué [P] et mentionne une « Navigation basse proposée : Accueil, Équipe, Activité, Profil ». Il ne fixe pas un nombre de quatre validé. Les quatre destinations historiques sont conservées ; cinq onglets de conception par défaut selon mandat du 22/12 faute de décision contraire, la cinquième Demandes appartient au périmètre métier déjà prévu. Si décision explicite antérieure contraire établie avant développement, préserver quatre et rendre Demandes accessible via Accueil/Activité et tiroir sans perdre fonctionnalité ni inventer un onglet. RH03 conserve ses onglets internes. Palette normative 3+5 inchangée. Aucun code/CI/production, documentation seulement.


### 22/12/2026 à 17h48 — décision porteur : exactement cinq onglets et le troisième mis en avant
[Prompt corrigé commit b504755f](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/commit/b504755f9fb4c9144cb3d262468b20f553177b73) : exactement cinq onglets inférieurs ; le troisième central Activité est une destination métier réelle, visuellement mise en avant mais ni FAB, ni action prise de service, ni sixième onglet. Taille tactile ≥48dp, contraste, sémantique TalkBack/état actif et libellé, thème clair/sombre, texte agrandi, courte animation 150–250ms stable sans déplacement, préférence mouvement réduit. Cette décision explicite supplante toutes réserves/propositions antérieures à quatre ou « cinq par défaut » UNIQUEMENT sur nombre et emphase centrale ; toutes destinations/tâches/droits existants demeurent. La fiche RH03 conserve ses onglets internes. Aucun autre détail changé, aucun code/CI/production ni coût.


## 25 décembre 2026 — Reprise Android sur le compte Jobly

Branche `work/naxa-rh`, base intégrée `e7de4a7d`, candidat `c2e079cc8fa38383c380906153f463eb1fa55282`. Annuaire en lecture seule. Les lignes sans nom, identifiants absents ou dupliqués et périmètres incomplets invalident la page entière. Deux tests de régression ajoutés. Tests unitaires et assemblages réussis. Le raccordement de l’identité reste à qualifier avant affichage de données RH réelles.

[GitHub Actions 51689903353](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51689903353) — success. Les tâches assembleDebug et assembleDebugAndroidTest ne constituent pas une exécution sur appareil. Recette visuelle, TalkBack et parcours réels ouverts.

Références 06, 07, 19 et 23 contrôlées par échantillonnage des originaux (préfixes SHA-256 3466a38679cc, bc4a220f3790, 524ee596c366, 9c4bea52281b). Les 24 planches consultées portent une empreinte PDF 9334901f88cc différente de 7ea1f12006b2. Ne pas certifier la parité sur cette seule base.


## 25 décembre 2026 — BULK 2 Android

Branche `work/naxa-rh`, candidat `2b9098f40c2470e9a1d07d3e455e2df608e76b2e`. [GitHub Actions 51693811396](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693811396) · Android 15 API 35, 3/3 tests instrumentés réussis, sans omission. [Rapports et captures](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693811396/artifacts/17812867450) conservés 14 jours.

Recherche par nom FR/EN en mémoire sur les seules entrées autorisées, effacement à la révocation, annuaire défilable et prise en compte du clavier. Accès retiré, recherche réinitialisée, page vide et échec distincts validés sur fixtures. Les captures masquées par la configuration Google du run 51692763846 sont écartées. Le nouveau run vérifie la fenêtre active. L’identité et le serveur RH réels restent à qualifier.

Corpus commun vérifié au manifeste Campus237 du 22 décembre. 22 originaux de la bibliothèque contrôlés sur SHA-256 complet, 2 objets GitHub [contrôlés par Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51692763846). Les originaux sont la référence en cas de divergence du PDF. Les captures d’entrée en clair et en sombre à 200 % ne couvrent ni tous les écrans ni les transitions. TalkBack réel, qualification physique et parité exhaustive restent ouverts. Aucune publication.


## 25 décembre 2026 — BULK 3 Android

Branche `work/naxa-rh`, reprise `57b6ad84`, candidat `7e3f5b69981267ee07d264b2a1671ff9b7d97cd5`. [GitHub Actions 51699304202](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51699304202) sur Android 15 API 35, 4/4 tests instrumentés ciblés, aucun ignoré. [Captures et rapport](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51699304202/artifacts/17813868527) à conservation limitée. Classe `cm.naxa.rh.HrDirectoryScreenTest`. Ne pas additionner aux tests de BULK 2.

Recherche locale insensible à la casse et aux accents, mots dans un ordre libre, effacement, annonce du nombre de résultats et restitution du nom original. Révocation et changement de site testés sur fixtures. Le manifeste ne déclare pas Internet, le fournisseur d’identité et la source RH réelle restent à qualifier. Aucun profil synthétique dans le lanceur.

Les 24 références de la BULK 2 restent le corpus. Les captures de lancement clair et sombre à 200 % ne permettent pas de conclure sur la parité complète, les animations ou TalkBack réel. Restent ouverts les espaces authentifiés à cinq onglets selon droits, la validation métier connectée et le contrôle physique. Aucune publication ni migration.


## 25 décembre 2026 — BULK 4 Android

Branche `work/naxa-rh`, reprise `09b66013`, candidat `0ad8676fecf344bb9c368385c8f15bd586663da8`. [GitHub Actions 51701620612](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51701620612) sur Android 15 API 35, 5/5 tests instrumentés ciblés, aucun ignoré. [Captures et rapport](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51701620612/artifacts/17815364823) à conservation limitée. Classe `cm.naxa.rh.HrDirectoryScreenTest`.

DirectoryHost permet de charger une page autorisée en arrière-plan, de rejeter les réponses hors site et de réessayer. Le nouveau test couvre une mauvaise réponse, un retour conforme puis la révocation sans nouvelle lecture. Le fournisseur d’identité et le transport réel ne sont pas installés. Sans session, l’écran reste déconnecté. Les cinq destinations authentifiées ne sont pas qualifiées.

Les 24 références vidéo restent applicables. La parité immersive exhaustive, les parcours authentifiés selon rôles, TalkBack sur appareil et la recette physique restent ouverts. Aucun déploiement.


## 25 décembre 2026 — BULK 5 Android

Reprise `94016e21` sur `work/naxa-rh`, candidat `8c8319e1a9e935a87e5357f30504eca7ae242620`. [GitHub Actions 51728130146](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51728130146) · tests unitaires réussis, assemblages debug et AndroidTest, 6/6 tests instrumentés sans filtre ni omission, API 35. [Rapports et captures](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51728130146/artifacts/17826750678) à rétention limitée. Ne pas cumuler avec les campagnes antérieures.

La mise à jour de l’annuaire retire les données visibles dès la demande, puis applique la nouvelle décision d’accès. Contrôle d’un refus après actualisation et de la disparition de la recherche. Les vérifications reposent sur un fournisseur de test. L’identité, le transport RH et les cinq destinations par rôle restent à raccorder.

Référentiel inchangé des 24 vidéos. Les captures clair et sombre à texte agrandi concernent l’entrée. La conformité visuelle exhaustive, le mouvement, la lecture TalkBack sur appareil, les parcours réels par rôle et le test physique restent ouverts. Aucune migration, publication ou fusion.

## 25 décembre 2026 — BULK 6 · Android et service isolé

Branche `work/naxa-rh` · [code testé 31307b32a343f8d018ff9d6392802f2d4ebf663f](https://github.com/kenzimayaka-glitch/NAXA/commit/31307b32a343f8d018ff9d6392802f2d4ebf663f) · [GitHub Actions 51742878570](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51742878570) · [rapports et captures à rétention limitée](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51742878570/artifacts/17832371585).

Assemblages debug et AndroidTest, étape de tests unitaires et **8/8 tests instrumentés** réussis sur émulateur API 35, sans échec ni omission. Ce décompte remplace les campagnes antérieures.

🟢 L’annuaire se charge depuis l’activité de lancement via `SessionApplication`, le client HTTP et le gestionnaire de référence `server/directory.mjs`. Le serveur vérifie le périmètre, limite la réponse à l’identifiant et au nom des personnes et contrôle encore les droits après la lecture. Le banc de test a rejeté une ligne hors site et une révocation en cours de lecture. Sur émulateur, la session du banc permet de consulter et d’actualiser l’annuaire. La perte des droits retire l’accès. Le jeton invalide et l’échéance déjà dépassée sont refusés.

🟡 Le transport est raccordé à un service isolé du runner. La configuration `NAXA_RH_API_ORIGIN` attend une origine HTTPS validée. Sans fournisseur d’identité interne appelant `connect` et `disconnect`, le démarrage reste déconnecté. Les données sont synthétiques et aucune fiche RH réelle n’a été traitée.

🔴 L’exercice des cinq destinations par rôle, la recette complète des 60 modules et des campagnes transversales restent ouverts. Prochain rôle recommandé, spécialiste intégration identité et habilitations RH. Raccorder l’authentification validée et la source d’annuaire à cette API, puis faire vérifier indépendamment deux sites, une mutation de rôle et l’absence de données résiduelles après déconnexion.

Les 24 références vidéo demeurent applicables. La vérification manuelle des références, la parité visuelle et gestuelle exhaustive, TalkBack et la recette sur appareil physique restent à prouver. Aucun accès hébergé, changement de production, déploiement, paiement, migration ou fusion.

## 25 décembre 2026 · BULK 7 · Deux sociétés, interruption et réception d’événements

**Technique 🟡 · Commercial 🔴**. Départ `a17975a4797eb169eac11340adc115f577035f4b`. GitHub Actions Jobly sur données synthétiques. La première tentative [51753125385](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753125385) a rencontré des réponses 429 de Maven Central. Le miroir Google de Maven Central est limité à la CI.

| Exigence | État | Preuve et résultat | Limites et suite |
|---|---|---|---|
| Annuaire sur deux sociétés, interruption et retrait des accès | 🟢 | [2762f7a3ddeb9d65ff79bfd226572fc13f699cf7](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753786838/job/159992540038) · Android API 35 et Auth local jetable. Deux comptes et deux sites, refus croisés. Effacement après indisponibilité HTTP 503, récupération sur nouvelle lecture, déconnexion explicite, membre incohérent refusé. Retrait du droit en cours de lecture. Déconnexion Auth et rejet de l’ancien jeton. | Le moteur d’annuaire vérifie les droits synthétiques liés aux utilisateurs du laboratoire. La révocation est également appliquée dans le registre du serveur de recette. Les fiches ne sont jamais mises en cache pour lecture hors ligne. |
| X03 et X15, réception RH après authentification du transport | 🟢 | [93c4428fc5989db21a050b3ca11ee704a96283bb](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51754810933/job/159995887892) · Node et SQLite isolé. Activation explicite, acceptation sans doublon après interruption, deux répétitions, ordre incorrect, collision et retrait. Une activité ERP minimale et aucune ligne chez l’autre employeur. Refus d’un champ client, de droits révoqués et d’une durée impossible. | Contrat de référence local sur le seul versant RH. La validation du transport est simulée. Les entrées restent en attente de contrôle RH, sans création de salarié, émission de paie ou modification de JOBLY. |
| 60 modules, 16 campagnes, 5 destinations par rôle et distribution | 🔴 | L’annuaire et le journal d’entrée ne couvrent pas les autres étapes X03 et X15 ni les parcours complets de contrats, temps, paie, formation, performance et commissions. | Équipe identité RH, fournir origine HTTPS et sources autorisées. Équipes JOBLY et ERP, valider le contrat, les consentements, le transport authentifié et la réconciliation des deux côtés. QA indépendante sur appareil pour la reprise sans réseau et les 24 références vidéo, dont langues, thèmes, grands caractères et TalkBack. |

Aucune migration Supabase, intégration hébergée, opération extérieure réelle, fusion ou publication.
