# COTIZ — BULK 5 du 25 décembre 2026

Branche `work/cotiz`. [BULK 4](../continuite-bulk4/cotiz.md) · [Continuité Android](../../apps/android/cotiz/CONTINUITE_JOBLY_20261225.md)

## Candidat Android

[GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727269421) sur `ff88286a`. Rapports XML contrôlés, 4 tests JVM et un scénario instrumenté ciblé sur Android 14 réussis, aucun échec ni test ignoré.

Après la limitation HTTP 429 de Maven Central, le même job relancé a réussi. Le scénario couvre les conditions d’accès à la connexion et à la récupération. L’interface FR/EN signale le service indisponible, efface le mot de passe au changement de formulaire et permet de réinitialiser une recherche de tontine vide.

## DRAW — clôture 61/61 non acquise

[PostgreSQL 17 isolé](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727387315) sur `ba52efa2`. Quatre contrôles réussis avec données synthétiques, réunion physique simulée, mode assisté, annulation et restauration de l’historique et des tours. Le script vérifie notamment les refus d’auto-approbation, de double publication et de validation pendant une contestation. Aucun accès à une base hébergée. Conserver le dénominateur 61. Finaliser B2-16.01 et B2-16.02 sur P1–P6 avec toutes les variantes de gouvernance, une cible autorisée et les preuves de bout en bout web et Android.

## À reprendre

[Inventaire précédent](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51701971125) à compléter dans le contexte de recette pour COTIZ_B1_ENDPOINT, COTIZ_DRAW_URL, COTIZ_INVITE_URL, COTIZ_PIN_MIN, COTIZ_PIN_ATTEMPTS, COTIZ_PIN_LOCK_MS et COTIZ_TERMS_VERSION. Relier les paramètres approuvés à Gradle avant de qualifier les services, le KYC, les paiements et la signature.

## Limites de cette passe

Références du dépôt et du stockage à conserver. Les extraits consultés ne couvrent pas toutes les variantes vidéo. La conformité visuelle exhaustive, les essais physiques et la qualification commerciale restent ouverts. Aucune mise en production.
