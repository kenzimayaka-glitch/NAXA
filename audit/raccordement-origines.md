# Raccordement aux projets historiques · 25 décembre 2026

La branche de qualification conserve les données, les projets et les politiques existantes. Aucun script SQL à appliquer. Aucun déploiement de production.

## Configuration GitHub Actions

Dans un job dédié, après checkout, appeler le profil `plus` ou `family` avant le build. Ne pas inclure les deux dans un même job. Les profils n’exportent que des paramètres clients. La clé publique historique utilisée par Loyable et Services est contrôlée pour le rôle anon et la référence famille. Ne jamais substituer une clé serveur. Les branches de recette locales et leurs URL restent indépendantes.

```yaml
- uses: ./.github/actions/original-clients
  env:
    FAMILY_ANON: ${{ vars.LOYABLE_PUBLIC_KEY }}
  with:
    source: family
```

## Acquis et réserves

- NAXA+ pointe vers eouwtuusnsuxaejsxknf. Gradle génère le BuildConfig et Next.js retrouve l’URL et la clé dans le bundle. Les anciennes variantes d’authentification sont conservées comme legacy-page.tsx. Les parcours de connexion restent à qualifier.
- FAMILLE-NAXA pointe vers idupfjbkwjcavyisxteo. Gradle confirme les constantes pour BOOTIK, COTIZ, ZIPPLE, GrillaD, Loyable, WideMeet, NAXA Services et son bénéficiaire. Vigil est contrôlé séparément sur le module de work/vigil-by-naxa avec la racine Gradle corrigée. Ces tests ne produisent pas d’APK.
- Web famille, référence dans le JS généré pour admin-console, naxa-control, BOOTIK, Vigil, ZIPPLE, COTIZ, WideMeet et NAXA Services. Présence de la référence uniquement. Aucune preuve de session.
- Web famille, compilation sans référence statique prouvée pour campus237, GrillaD, Kiosko, Kultiva, Loyable, naxa-hotel et naxa-portal. Examiner les proxys et configurations à l’exécution avant de rattacher un autre endpoint.
- Les requêtes OPTIONS vers zipple-n1 et zipple-business aboutissent avec l’origine déclarée. BOOTIK renvoie 404 sans Origin et COTIZ 503. Confirmer les contrats de route et les configurations côté fonctions. Ne pas ouvrir les politiques pour rendre un contrôle anonyme positif.
- Les applications sans base historique identifiée restent inchangées. NAXA TV conserve sa cible distincte prévue sur Jobly. Les branches Finance, BTP, Collect et Logistics n’ont pas de paramètres de raccordement Supabase identifiés dans le build Android examiné.
- Aucun contrôle de transaction authentifiée, de données entre locataires, de stockage privé ou de notification réelle n’est déduit de la compilation. Les versions de travail non intégrées doivent reprendre le profil de manière explicite.

## Preuves

- [Android NAXA+ (job plus)](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51742552655)
- [Android famille et bénéficiaire](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51742843804)
- [Vigil, branche de travail](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51743075645)
- [Web famille, premier contrôle](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51742631798)
- [Web famille, second contrôle](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51743001921)
- [Web NAXA+ Next.js](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51743187653)
- [API historiques](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51742523555)
- [Prévol ZIPPLE et réserves BOOTIK et COTIZ](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51743243297)
