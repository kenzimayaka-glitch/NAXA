# My NAXA Android natif — tranche QA, hors distribution

Base de reprise : `8b0887ccd0f0379274bd478a6684a927adde226b`. Référence métier en lecture seule : `apps/web/naxa-control/src/verified-session.mjs`.
Projet Gradle autonome, aucun changement au Gradle famille ni à un produit donneur. Hérite des versions Compose/AGP/JDK du socle Android Security. Aucun accès réseau, WebView, persistance de credentials ou données et aucune valeur d'exemple présentée à l'utilisateur.

Point d'entrée Compose en lecture seule ; absence de transport Android qualifié affichée explicitement. Le modèle prototype les états du contrat existant mais ne donne aucun accès. Reste : session et service autoritatifs Android à qualifier en laboratoire, test Compose, qualification visuelle et transport hébergé. Aucun verdict de livraison.

Compiler avec Gradle 8.7+, JDK 17, Android SDK 35 : `gradle assembleDebug`. Le contrat Java se contrôle en compilant `src/main/java/cm/naxa/mynaxa/StaffReadState.java` et `qualification/ContractCheck.java` puis en exécutant `cm.naxa.mynaxa.ContractCheck`.

## Port de lecture passif et suite vérifiable

Le port `StaffWorkspaceRead` matérialise la frontière entre interface et fournisseur d’une autorisation réévaluée côté serveur. Il vérifie le périmètre exact et chaque expiration au retour, y compris la fenêtre de neuf minutes issue du contrat donneur, sans manipuler de jeton. Cas couverts avec un fournisseur injecté : absence, mauvais périmètre, réponse expirée, absence de réponse et indisponibilité. Prochaine étape : identifier puis qualifier le fournisseur Android réel, revalider après reprise et retrait de droits, raccorder une lecture My NAXA avec le rôle exact, puis vérifier la persistance interdite et les parcours sur émulateur. L'activation Loyable reste distincte et n'est jamais présentée comme un espace équipe.

La façade sans transport reste affichée par le lanceur. Aucun endpoint n'est configuré et les fixtures ne sont pas embarquées dans l'application. Exécution JVM locale : ajouter aussi `qualification/ReadPortChecks.java` et `src/main/java/cm/naxa/mynaxa/StaffWorkspaceRead.java` à la commande `javac` ci-dessus. En QA : `gradle assembleDebug testDebugUnitTest`.

### Périmètre fixture Compose
La recette injecte un port fictif dans le test uniquement. Elle vérifie un résultat autorisé puis le retrait immédiat de l’affichage au changement de périmètre. Le lanceur n’active jamais cette fixture. La qualification du service réel demeure ouverte.

### Recette précédente, 9a0b3e0d
[50769473810](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50769473810) : compilation, JVM, lancement et 1/1 instrumentation API35 réussis. Le rôle est fictif et la réévaluation réelle côté serveur reste à qualifier. Cette passe suivante ajoute la recette de reprise : en attente, périmètre changé, réponse obsolète, déconnexion puis réponse tardive. Aucune session réelle n'est créée ; l'intégration d'identité et le catalogue des droits restent des dépendances avant livraison.

### Bulk 1 — autorisation et réponse tardive
Deux lectures successives du même périmètre : le dernier refus reste affiché quand l’ancienne réponse autorisée revient, sans déconnexion ni changement de périmètre. Test d’instrumentation sur port fictif uniquement. Les deux scénarios antérieurs restent obligatoires. Aucun fournisseur B9, aucune session réelle et aucun verdict de livraison. Résultat de CI attendu.
