# Raccordement aux bases d’origine · 25 décembre 2026

Les builds de recette ciblent le projet historique NAXA+ pour la pharmacie et le projet FAMILLE-NAXA pour ses applications. Les profils ne changent ni les projets, ni les clés actives, ni les politiques de production. Aucun fichier de migration à appliquer. Les jobs de tests utilisent GitHub Actions du dépôt Jobly.

## Résultats par périmètre

| Client | Contrôle exécuté | Limite de la preuve |
|---|---|---|
| NAXA+ | [Build Next.js](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51743187653), [cinq indicateurs publics identiques sur le Worker et les RPC d’origine](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51745352171) | Aucune session client de production ouverte |
| NAXA+ | [Deux sessions, durées des cookies, droits client, profil suspendu, lecture du seul profil autorisé](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51745081638) | Route de connexion et Auth réels sur runner. Schéma, sélection de rôle et limiteur synthétiques |
| NAXA+ | [Neuf contrôles de fichiers PDF privés et d’URL signée](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746165207), zéro objet et zéro utilisateur après nettoyage | Bucket et trois politiques du dépôt dans Storage local, hors scénarios administrateur et promoteur |
| Android | [Dix APK debug vérifiés](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51745299399), signature et destination dans les DEX. [Révisions et empreintes](apk-origines-20261225.md) | Sources de travail épinglées, dont Vigil par clé publique. Aucun APK de livraison publié |
| BOOTIK | [Santé 200, prévol de connexion 204 et requête vide rejetée](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51744872647/job/159964062740). [Deux builds Web, cinq tests de proxy et quatre scénarios Chromium](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51747163408) | La racine de la fonction ne correspondait pas à la route de santé. Réseau simulé dans Chromium. Fond CSS conservé, photo optionnelle indisponible |
| Loyable | [Recherche publique 200 avec résultat vide](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51745030719), [refus du message vide sur la fonction POST](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51744872647/job/159964063161) | La route de connexion exige une session de recette pour vérifier un vrai compte |
| ZIPPLE | [Deux prévols avec origine déclarée](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51743243297), [parcours MFA en isolation](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51740096930) | Le premier lot de prévols inclut aussi les échecs BOOTIK et COTIZ. Seuls les deux résultats ZIPPLE sont retenus ici |
| GrillaD, WideMeet, Services | [Prévols natifs HTTP 204](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51742523555/job/159956532392), [deux comptes Services, navigation Android et déconnexion](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51745757759), [échange local Services et Loyable](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51742223204) | Prévols extraits du lot mixte. Les scénarios locaux emploient des comptes synthétiques. Les notifications réelles ne sont pas attestées |
| Vigil et Kiosko | [Huit prévols Vigil](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746338754), [neuf tests Kiosko d’identité et de relais](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746563829) et [refus croisés et restauration de session sur GoTrue local](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51747126583) | La base locale utilise un schéma de test. L’activation de comptes Kiosko en production exige un service d’identité confirmé |
| Campus237, Hôtel, GrillaD, Kiosko, Kultiva, Loyable, portail | [Entrées et destinations des sept clients, 51 tests, dix builds en incluant COTIZ, Services et WideMeet](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746109955) | Retours des relais simulés, configuration de l’hébergement hors de ces essais |
| Admin-console, My NAXA, ZIPPLE, Vigil | [Trois entrées, routes et clés](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746815901) puis [Vigil ciblé](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746937411) | Le contrôle initial confondait le préfixe qu’interdit Vigil avec une clé complète |
| COTIZ | [Six cas du verrou et 59 scénarios simulés](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51745167608), [réponse hébergée 503 release_locked](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51744872647/job/159964063269) | **Lancement bloqué**. La passerelle reste fermée. Ne pas activer les flux KYC ou financiers pour réussir une recette |

## Utilisation

Appeler le profil `plus` ou `family` avant le build, dans deux jobs distincts. Les valeurs sont destinées aux clients. La clé de compatibilité de la famille doit être une clé anonyme du projet attendu. Aucune clé serveur dans les clients. Les workflows de vérification sont disponibles sur demande.

```yaml
- uses: ./.github/actions/original-clients
  env:
    FAMILY_ANON: ${{ vars.LOYABLE_PUBLIC_KEY }}
  with:
    source: family
```

Conserver les relais HTTP de même origine. Campus237 et Hôtel utilisent `/api/duo/workspace` et `/api/duo/command`. Le portail utilise `/api/livechat`, Kultiva `/land-search` et Loyable `/session/`. Kiosko utilise `/api/session` avec une origine serveur explicite `KIOSKO_WEB_ORIGIN` et les paramètres du projet famille. Sans origine de confiance, la session est refusée. Le point d’entrée d’identité reste distinct.

## Points ouverts

- Le [contrôle des paramètres de recette](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51744851830) n’a pas trouvé les identifiants hébergés recherchés dans le dépôt. Les clients et les autorisations d’administration Supabase sont indépendants. L’accès de gestion Jobly aux deux projets reste à confirmer.
- [Finance, BTP, Collect et Logistics](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51745158021) ciblent des instances de développement locales. NAXA TV attend sa propre configuration `TV_URL` et `TV_PUBLIC_KEY`. Aucune base hébergée historique confirmée pour ces cinq produits. Aucune substitution de la base des pharmacies ou de la famille. Les douze jobs de [BTP](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746706899), [Finance](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746713728), [Collect](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746819054) et [Logistics](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746710424) ont réussi, dont 48 tests instrumentés sur des bases locales.
- Aucune validation globale des sessions, des opérations métier et de l’isolation interentreprises en production. Conserver les anciennes bases et les autorisations existantes.

## Continuité des versions Web

Les entrées actives de connexion, création de compte, mot de passe oublié et changement de mot de passe sont celles du groupe `(auth)`. Les anciens fichiers sont conservés dans [la révision antérieure](https://github.com/kenzimayaka-glitch/NAXA/tree/e7de4a7d8952e8d971fecd9e760cdc883bd5ed6d/integration/NAXA/src/app). Les variantes PWA de Loyable et du portail provenant de [la branche de qualification](https://github.com/kenzimayaka-glitch/NAXA/commit/e0379d7012c3a46faceb30aa2e3b8883a11be335) ont passé [les contrôles de compilation et de destination](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51747596398).

[La variante intégrée de Loyable](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51747824215) conserve la PWA, le résumé hors ligne et son effacement à la déconnexion. Les vérifications de compatibilité ne publient aucun binaire et ne modifient aucun serveur.
