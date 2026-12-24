# NAXA 360 Android natif — tranche QA, hors distribution

Base de reprise : `aa9dd1a3972ee7a573fcb250539b7d7482532aaa`. Référence métier en lecture seule : `apps/naxa360/bi/cockpit-model.mjs`.
Projet Gradle autonome, aucun changement au Gradle famille ni à un produit donneur. Hérite des versions Compose/AGP/JDK du socle Android Security. Aucun accès réseau, WebView, persistance de credentials ou données et aucune valeur d'exemple présentée à l'utilisateur.

Point d'entrée Compose en lecture seule ; absence de transport Android qualifié affichée explicitement. Le modèle prototype les états du contrat existant mais ne donne aucun accès. Reste : session et service autoritatifs Android à qualifier en laboratoire, test Compose, qualification visuelle et transport hébergé. Aucun verdict de livraison.

Compiler avec Gradle 8.7+, JDK 17, Android SDK 35 : `gradle assembleDebug`. Le contrat Java se contrôle en compilant `src/main/java/cm/naxa/naxa360/CockpitReadState.java` et `qualification/ContractCheck.java` puis en exécutant `cm.naxa.naxa360.ContractCheck`.

## Port de lecture passif et suite vérifiable

Le port `CockpitPreviewRead` transmet exclusivement une demande de preview au service injecté, contrôle le contexte demandé, la date UTC canonique, les clefs de périmètre et la concordance d'une réponse avant sa projection. Prochaines étapes : pinner un hôte et établir une session autorisés en laboratoire, prouver les refus croisés face au vrai service, raccorder le catalogue source et ses indicateurs natifs, puis qualifier les états d’attente, la navigation et l’accessibilité. La collecte et ses accusés de réception restent hors de cette tranche de lecture.

La façade sans transport reste affichée par le lanceur. Aucun endpoint n'est configuré et les fixtures ne sont pas embarquées dans l'application. Exécution JVM locale : ajouter aussi `qualification/ReadPortChecks.java` et `src/main/java/cm/naxa/naxa360/CockpitPreviewRead.java` à la commande `javac` ci-dessus. En QA : `gradle assembleDebug testDebugUnitTest`.

### Périmètre fixture Compose
La recette injecte un port fictif dans le test uniquement. Elle vérifie un résultat autorisé puis le retrait immédiat de l’affichage au changement de périmètre. Le lanceur n’active jamais cette fixture. La qualification du service réel demeure ouverte.

### Rejeu QA
Le run 50769477409 n’a pas lancé les tests : Maven Central a renvoyé HTTP 429 pendant la résolution des dépendances. Le workflow retente une seule fois sur l’autre hôte officiel Maven Central, uniquement sur cette erreur, sans changer source, dépendances, tests ni assertion.

### Bulk 1 — autorisation et réponse tardive
Une réponse obsolète pour une autre unité du même tenant ne publie aucun score ; le refus 403 au rejeu masque le score et n’offre pas le bouton de reprise. Test d’instrumentation sur port fictif uniquement. Les deux scénarios antérieurs restent obligatoires. Aucun fournisseur B9, aucune session réelle et aucun verdict de livraison. Résultat de CI attendu.
