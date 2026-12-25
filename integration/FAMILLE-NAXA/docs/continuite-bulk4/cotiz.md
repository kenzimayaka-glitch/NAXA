# COTIZ — BULK 4 du 25 décembre 2026

Branche `work/cotiz`. Dernier changement avant bilan `e05f2b166d70647d11b74cd6ca4fa61e6edb1136`. [Continuité du module](../../apps/android/cotiz/CONTINUITE_JOBLY_20261225.md).

## Résultats de la passe

[Recette Android 14](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51701736169) sur `8942877b`. Rapports XML GitHub Actions vérifiés. 4 tests JVM réussis et deux scénarios Android réussis sur deux. La passe cible les changements. Les campagnes précédentes restent distinctes.

Le changement de formulaire efface le mot de passe. [Inventaire des paramètres](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51701971125) sans exposition des valeurs. COTIZ_B1_ENDPOINT, COTIZ_DRAW_URL, COTIZ_INVITE_URL, COTIZ_PIN_MIN, COTIZ_PIN_ATTEMPTS, COTIZ_PIN_LOCK_MS et COTIZ_TERMS_VERSION sont absents sous ces noms dans le contexte du workflow. Configurer les valeurs approuvées et les relier aux propriétés Gradle avant qualification des services, du paiement et de la signature.

## Point de reprise

Conserver les contrôles Android réussis. La conformité de toutes les destinations aux références vidéo, les tests physiques et la qualification commerciale ne sont pas établis. Aucune mise en production effectuée.
