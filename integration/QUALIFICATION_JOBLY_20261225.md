# Qualification Jobly du 25 décembre 2026

La branche de qualification part de `e7de4a7d`. La [PR initiale](https://github.com/kenzimayaka-glitch/NAXA/pull/1) contient le [rapprochement des 211 écarts](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51686194844) et la [preuve des écritures Cloudflare](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51685550894). Ces écarts ne s’ajoutent pas aux historiques rejoués. Les liens ci-dessous renvoient aux exécutions GitHub Actions. Les jobs d’une même campagne peuvent avoir des résultats différents. Une correction ultérieure ne modifie pas le verdict historique du premier job.

## Déploiements

| Cible | Version ou contrôle | Preuve |
| --- | --- | --- |
| NAXA+ | Worker ebbc21a9-1a69-4fb1-ac31-ff57af8c0523. Liaisons, planification, refus sans authentification, gardes et invitations vérifiés | [Déploiement](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51688793109) |
| BootiK | Worker 008b9836-dab4-4c01-80e6-4b262dd81e1f. Proxy, manifeste, accueil, service worker et santé | [Déploiement](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51690140368) |
| Pages | Portail, My NAXA, Services, ZIPPLE, Cotiz, WideMeet, GrillaD, BootiK et Loyable. Comparaison du HTML servi avec le build | [Publications](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51689540375) |
| GrillaD | Rétablissement de VITE_GRILLAD_FIRST_USE lors du build. Le navigateur retrouve le bouton de première connexion au compte My NAXA | [Publication et Chrome](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51690326433) |
| NAXA Security | Pages en préproduction. Contrôle de la révision et des largeurs 360, 768 et 1440. Le Worker existant reste indépendant | [Vérifications](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51690489438) |

Le [contrôle Chrome initial](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51689981672) a signalé GrillaD. Les autres écrans d’entrée ont répondu. Ces tests n’établissent pas la réussite de connexions réelles, de paiements ou d’un parcours complet par rôle. Les scripts de publication sont accessibles dans la révision de chaque exécution. Ils utilisent les cibles et versions existantes à cet instant.

## Android et correctifs

- NAXA+ en variante parallèle. [254 cas recensés](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51689374325), dont 251 réussis, deux ignorés et un serveur HTTP manquant. [Rejeu ciblé réussi](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51689540375) avec refus des acteurs non autorisés, envoi du PDF fictif et lecture via le SDK Web. Le filtre des notifications est testé sur le composant actif.
- [NAXA RH, My NAXA et Kultiva](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51687045137), [NAXA 360 et compagnon de paiement](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51687795025), [GrillaD](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51688152307), [BootiK](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51688482014), [Loyable](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51688924114), [NAXA Services](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51689030853), [WideMeet, ZIPPLE, Campus237 et NAXA Security](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51689865386). Les modules autonomes utilisent leurs propres paramètres Gradle. Les contrôles ciblés incluent les ressources, la session Loyable, la passerelle de maintenance Services, la relecture des rondes et le pilote Firebase ZIPPLE désactivé par défaut.
- [Autres modules de la famille](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51687427051) et [rapport des tests disponibles](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51689865386). Le premier build global est rouge. Les quatre modules en erreur ont été repris séparément. Cette campagne ne garantit pas que chaque module possède des tests.
- [Émulateur initial](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51689943146) et [reprise des installations](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51690423478). Le contrôle porte sur le démarrage hors ligne et la présence au premier plan. La compilation des APK de tests instrumentés ne signifie pas que toutes les suites ont été exécutées.
- [Kultiva CL02](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51691282623). Les tests multiplateformes disposent de leur propre périmètre. La matrice Android active est contrôlée séparément. Aucun justificatif métier n’a été inventé.

## Traçabilité des variantes

Les registres historiques de choix décrivent le premier assemblage. Les fichiers [NAXA](NAXA-delta.json) et [FAMILLE-NAXA](FAMILLE-NAXA-delta.json) donnent les empreintes actives des chemins divergents au [contrôle de la branche](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693966352). La recherche de déclarations par nom signale 37 chemins NAXA et 69 chemins famille. Elle ne détecte pas une différence de comportement à nom identique et ne distingue pas un renommage d’une suppression. Une revue métier reste nécessaire avant de considérer tous les correctifs comme intégrés.

### Arbitrages vérifiés dans les sources

- Le précontrôle des quatre sessions simultanées dans une ancienne route de connexion contredit les migrations [20261021040125](historique-valide/NAXA/20261021040125_remove_concurrent_session_cap.sql) et [20261021040237](historique-valide/NAXA/20261021040237_bypass_legacy_session_count_precheck.sql). La route actuelle conserve la limitation des tentatives.
- Le retour d’authentification accepte les invitations du personnel d’examen et des livreurs avec contrôle de la forme du jeton. La fonction historique dédiée au seul personnel d’examen ne doit pas remplacer ce contrôle.
- Les composants DeliveryPaymentSelector et PartnerUniversePaymentPanel utilisent cameroonPaymentTimeToIso dans client-payment-stage. Le traitement de l’intention médicale utilise requestAiJson puis validateIntent. Ces constatations portent sur le code et ne qualifient ni un débit réel ni un appel réel au fournisseur.
- La gestion d’équipe distingue le promoteur du responsable et contrôle le profil actif. Réintroduire sans adaptation l’ancienne fonction réservée au promoteur empêcherait le parcours du responsable.

- La tâche de notification lit le titre et le corps dans la politique de notification. La route de santé répond sans consulter la base et prouve uniquement la disponibilité du service HTTP.

Les quatre anciennes routes d’authentification qui doublaient le groupe (auth) restent dans les archives. Les deux entrées WideMeet et le pilote de livraison sont conservés sous NAXA/src/optional-routes, hors du routage Next.js actif. Les migrations historiques restent séparées des répertoires de déploiement.

[Dernière vague d’installations](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51691097445) réussie sur dix autres paquets. Les trois variantes du compagnon de paiement comptent séparément. Le total est de 19 identifiants de paquet, dont les applications de QA My NAXA et NAXA 360.

## Supabase sur runners isolés

[Analyse PostgreSQL](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51692212479) réussie sur 590 migrations NAXA+ (7 631 instructions) et 110 migrations FAMILLE-NAXA (6 976 instructions). Le parseur lit les instructions de premier niveau. Les préconditions de données, les corps PL/pgSQL et les droits nécessitent un rejeu effectif.

[Rejeu FAMILLE-NAXA](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51692158239) réussi sur les 110 versions, avec 555 tables publiques en fin de parcours. Le laboratoire ajoute les prérequis de gestion des collaborateurs, les fonctions BootiK v7 et des fixtures isolées pour les premières activations, le compte administrateur et deux destinations de paiement désactivées. Le script révoque les droits temporaires à la fin de la passerelle BootiK. Les gardes des migrations restent actives. Aucun débit ni aucune mise à jour d’une base hébergée. L’autre job de cette campagne, NAXA+, a été repris séparément.

[Rejeu NAXA+](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51695622206) arrêté après 550 versions réussies sur 590. La [migration 20261211160533](historique-valide/NAXA/20261211160533_reconcile_role_resolver_self_scope_internal_callers.sql) impose 89 fonctions et 127 appels au résolveur de rôles. Le [catalogue du runner](NAXA-resolveur-20261211160533.tsv) contient 92 fonctions et 130 appels. Toutes sont SECURITY DEFINER et appartiennent à postgres. La migration échoue dans le contrôle préalable. Les 39 versions suivantes ne sont pas exécutées. Au total 660 versions sur 700 ont terminé sur les deux runners.

Le [dossier de référence](NAXA/docs/RECONCILIATION_SUPABASE_PASSE2.md) confirme les totaux historiques. Les signatures publiques et privées de naxa_can_manage_team_member, naxa_grant_privilege et naxa_has_privilege coexistent. Cette observation ne démontre pas que ces trois paires expliquent l’écart. La reprise exige de rapprocher le catalogue des définitions historiques avant cette migration, puis de vérifier les accès entre profils distincts avec des profils fictifs. Aucun seuil ou droit n’a été relâché pour franchir ce contrôle. Le [workflow](../.github/workflows/qualification-bulk.yml) est préparé pour un déclenchement manuel par projet une fois disponible sur la branche par défaut.

Les étapes de compatibilité sont réservées au laboratoire éphémère. Ne pas les utiliser comme migration de production. Les historiques d’origine et les archives n’ont pas été réécrits.

## Maintenance Loyable dans NAXA Services

La passerelle est raccordée aux clients Web et Android et au gestionnaire d’authentification cumulatif. [Vérification des types](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693966352) puis [53 tests Deno et 118 tests Web réussis](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51694257136). Le parcours Web est conditionné par VITE_NAXA_SERVICES_LOYABLE_ENABLED. La fonction hébergée n’a pas été modifiée. Un test du pont avec deux sessions de recette et le contrôle serveur des appareils restent nécessaires avant activation. La publication Pages précédente reste en ligne.

## Limites

Les tests de lancement et d’entrée ne couvrent pas tous les scénarios métier. Les résultats Android concernent les variantes de test. La mise en production de NAXA Security et les produits dépourvus d’une cible Cloudflare identifiée restent hors des publications constatées. Le seul environnement SQL utilisé est celui des runners. Les projets de production ne constituent pas des bases de test.
