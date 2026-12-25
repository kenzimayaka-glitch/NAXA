# Reprise de la PR 2 depuis 9036854b

Les recettes utilisent GitHub Actions sur le dépôt Jobly. Le contrôle SQL de cette passe utilise PostgreSQL 17 sur le runner. Aucune connexion à une instance Supabase hébergée. Le rapport précédent reste disponible dans [QUALIFICATION_JOBLY_20261225.md](QUALIFICATION_JOBLY_20261225.md).

## R01 et R02

Le [contrôle des déclarations](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697243576) et la [recherche ciblée](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697408033) expliquent trois absences apparentes de déclaration directe dans les 550 premières versions. Les fonctions naxa_creer_dossier_validation_pharmaceutique et naxa_decider_validation_pharmaceutique sont introduites par le prérequis [072](NAXA/supabase/migration_072_fonctions_validation_distance.sql). La fonction naxa_delivery_make_available_before_preparation_gate provient du renommage de la fonction de livraison dans la version 20261114001057. Une absence de déclaration directe ne prouve pas un appel surnuméraire. Le contrôle des 89 fonctions et 127 appels reste intact. Le catalogue de référence avant la version 20261211160533 manque pour identifier les différences exactes entre les droits et les corps des fonctions. Aucune des 40 versions restantes ne reçoit de verdict positif.

## R03 et R04

[Inventaire des 106 chemins](REVUE_R03_R04.tsv). Le contrôle lexical retrouve les noms dans d’autres déclarations de l’arbre actif pour 16 chemins, sans attester l’équivalence métier. Une modification postérieure à cet inventaire restaure [validateSyncEnvelope](FAMILLE-NAXA/packages/contracts/src/index.ts), la validation des événements et le traitement des conflits en conservant les états de paiement des deux variantes. [Contrôle positif, six refus et deux conflits](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697408033). Les appels métier des applications restent à examiner.

## R05

[Deux tests précédemment ignorés](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697115347) exécutés sans échec ni saut. Android et Chromium alternent sur des serveurs locaux. Les tests vérifient la confidentialité intercomptes, la persistance, la suppression, le nombre d’écritures et les lectures croisées. Total cumulé de 254 succès, sans campagne globale supplémentaire.

## R07

[Deux schémas PostgreSQL et deux tests de retour signé](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697054681). Le job dual-schema vérifie la mission, la décision, le devis, les échanges et le refus après révocation de l’appareil. La transaction de test se termine par ROLLBACK. Le retour signé refuse les faux acquittements. Les clients hébergés ne sont pas activés. Le parcours complet depuis les interfaces vers le serveur reste à démontrer.

## R08 et R09

[Configuration de publication Vigil](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51698183065) interrompue avant écriture faute de VITE_SECURITY_PUBLISHABLE_KEY. La cible Pages prévue est naxa-security-web, indépendante du Worker naxa-security. [Inventaire Cloudflare](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51696939888) et [compilations](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697753690) de Campus237, NAXA Hotel, Kiosko, admin-console et Kultiva. 250 tests Web Kultiva réussis. Les noms des projets de production correspondants ne sont pas confirmés. Des vues d’aperçu persistent dans les clients Campus et Hotel. Les paramètres publics d’identité et de session de Kiosko et de la console restent à vérifier.

## R06 et R10

[BootiK et Services](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51698553801), [GrillaD et Loyable](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51698575122), [modules autonomes](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51698779748), [groupe commun](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51699658258) et [reprise ciblée](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51701069441). Le premier lancement a échoué avant instrumentation par manque d’espace sur les runners. La configuration corrigée réduit la partition de l’émulateur et le périmètre du checkout. Le groupe commun exclut les modules déjà couverts par les projets Gradle autonomes. Les tests exigeant des utilisateurs réels ou des services hébergés ne sont pas validés par les parcours locaux.

La [lecture XML initiale](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51700703534) confirme le succès de My NAXA, NAXA RH et NAXA 360. La reprise ciblée a corrigé le test en grands caractères de Kultiva par préparation de l’image prévue par le dépôt et deux contrôles de commissions Services avec l’option de recette. BootiK exige la passerelle locale B2B et ses données de test. GrillaD attend ses paramètres de recette connectée. Le contrôle de l’en-tête Services et les deux contrôles de mouvement Loyable restent en échec. Le groupe commun signale ZIPPLE et Campus237 en échec. Plusieurs parcours restent ignorés. Les deux tentatives de [consolidation finale](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51702581807) sont en échec sans étape ni journal récupérable. Pas de total consolidé certifié.

Le workflow manuel conserve les recettes par lot. La PR reste en brouillon, sans fusion des modifications de cette passe.
