# NAXA Engineering Cloud

Un environnement Codex par dépôt avec le même lanceur. Utiliser main et une copie isolée par tâche. Les commandes ne déclenchent aucune publication. L'inventaire couvre les modules Android et les paquets npm avec scripts présents dans le checkout. Les applications documentées sans code et les autres branches restent hors inventaire.

## Configuration

Linux, Python 3.11+, Node 24, JDK 17, ANDROID_HOME avec outils de ligne de commande et licences déjà acceptées. Prévoir les plateformes 35 et 36, Build Tools 35.0.0 et les versions demandées par les modules. Configurer le script de démarrage avec `bash .codex/naxa-cloud/bootstrap.sh`. Le script installe les composants SDK avec sdkmanager si présent, récupère Gradle 8.14.3 vérifié si nécessaire puis exécute npm ci à la racine. Pour la maintenance sans installation utiliser `bash .codex/naxa-cloud/bootstrap.sh --check`. Prévoir l'accès aux dépôts npm, Maven, Google et Gradle pendant le chargement des dépendances. Les caches Gradle doivent être alimentés avant utilisation de --offline.

Aucun secret de production dans le conteneur de développement ou son cache. Fournir les fichiers de configuration client attendus par chaque application dans son répertoire de module à la préparation. Ne jamais stocker les magasins de clés dans Git. Exécuter sur des sources de confiance dans un compte isolé sans identifiants persistants.

## Commandes depuis la racine

- `python3 .codex/naxa-cloud/run.py list` donne les identifiants exacts.
- `python3 .codex/naxa-cloud/run.py test` exécute les tests racine ou les quatre suites partagées de la famille.
- `python3 .codex/naxa-cloud/run.py web` compile le Web. Un chemin npm en deuxième argument cible un seul paquet.
- Pour Android, passer successivement unit, lint et apk avec la cible fournie par list. Utiliser device pour les tests instrumentés sur appareil de recette isolé avec ADB. Les résultats JUnit restent dans build/test-results ou build/outputs/androidTest-results. La commande apk imprime le SHA-256. Elle ne certifie ni signature ni installation.
- Conserver le commit, les commandes, les résultats XML, les empreintes et les réserves métier dans la continuité. Un contrôle absent ou simulé ne valide pas une recette réelle.

Exemple de cible vérifiée sur les manifestes de la famille : `python3 .codex/naxa-cloud/run.py unit android:apps/android/bootik`. Vérifier les paramètres propres au module avant toute compilation de distribution.
