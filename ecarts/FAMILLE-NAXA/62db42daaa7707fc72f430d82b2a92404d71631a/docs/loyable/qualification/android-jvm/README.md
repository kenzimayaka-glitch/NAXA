# Loyable Android — Contrôles JVM complémentaires

Cible applicative 18bfb900. Exécution sur les classes Kotlin release non obfusquées avec JUnit 4.13.2, Kotlin 2.2.21 et android-all 9-robolectric-4913185-2. Le fichier TestDrive.java appelle les huit méthodes de la classe de test déjà compilée pour 4c34faab avec le lanceur JUnit standard. Les requêtes utilisent les doubles HTTP du test. OfflineChecks.java cible directement OfflineSummaryCodec. Les deux groupes excluent le rendu Compose et les services réels de Google.

Sur OpenJDK, la classe Base64 de cette version d’android-all demande une surcharge Android de System.arraycopy pour les tableaux d’octets. Un adaptateur dans le dossier temporaire remplace uniquement le descripteur de cette surcharge par la forme standard Object. Le JAR d’origine, les classes Loyable, les tests Drive et les APK restent inchangés.

Depuis la racine, passer le chemin du JAR android-all comme premier argument à run.sh, après compilation de la release et des classes debugAndroidTest. Utiliser un JDK avec javac et le cache Gradle correspondant.
