# Navigation 3 dans le candidat Android de recette

Le chemin unique des workflows APK de recette hébergé et UI Android hébergée utilise le projet Gradle Services déjà présent, Gradle 8.13, Kotlin 2.2.21, AGP 8.11.1, compile SDK 36. Il construit les mêmes sources métier, avec la variante Navigation 3 (1.0.1), et conserve le package `cm.naxa.naxaservices`, minSdk 26 et targetSdk 35. L'émulateur de la recette connectée reste API 35.

```bash
gradle --no-daemon -p apps/android/naxa-services/standalone :naxa-services:assembleDebug :naxa-services:assembleDebugAndroidTest
bash scripts/naxa-services/verify-navigation3-acceptance-apk.sh apps/android/naxa-services/build/outputs/apk/debug/naxa-services-debug.apk
```

Le contrôle vérifie la configuration du manifeste et l'appel effectif par `WorkspaceDisplayKt` à `NavDisplay` dans le DEX, pas seulement la présence de la dépendance. La recette connectée installe ensuite l'APK et son APK d'instrumentation. Aucun test connecté n'est réputé réussi avant exécution sur le candidat fusionné.

La compilation racine FamilleNAXA, les autres produits, le workflow commercial et ses paramètres de signature sont inchangés. Le contrôle technique général qui passe encore par la compilation racine continue à vérifier la variante de compatibilité. Il ne constitue pas une preuve Navigation 3. Aucun APK commercial ni APK de recette n'est publié par ce changement de configuration.
