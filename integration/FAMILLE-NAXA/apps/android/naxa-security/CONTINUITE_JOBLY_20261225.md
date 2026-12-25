# Reprise Android du 25 décembre 2026

Branche `work/vigil-by-naxa` issue de `e7de4a7d`. Complément à `docs/naxa-security/NAXA_SECURITY_CONTINUITE_2026-11-22.md`. Les réserves précédentes restent ouvertes.

## Modification et contrôle attendu

Vigil by Naxa conserve les identifiants techniques. Rechercher avec des espaces, ouvrir une fiche puis revenir trois fois. Vérifier la liste filtrée, la liste complète puis Accueil. Contrôler avec TalkBack les annonces de zéro, un et plusieurs résultats. La navigation reste hors connexion aux équipements.

## Preuves

Workflow `android-naxa-security.yml` ajouté à la racine GitHub. Compilation, tests JVM et compilation des tests instrumentés à confirmer. Aucune exécution sur appareil attestée. Extraits du stockage consultés (Cléa, SkillUp, Wueprey). Comparaison vidéo complète en attente.

## BULK 2

Recherche conservée par onglet, palette système et dépendances des tests restaurées. Vérifier Profil, B1.15, rotation et retour.

Le filtre push confirme le déclenchement. Échec initial KSP dans naxa-services. Configuration Gradle à la demande sur les modules ciblés. [Contrôle de configuration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51690511282). Les tests instrumentés doivent encore être exécutés sur appareil ou émulateur.

## BULK 3 — Android 14

[Preuve JVM de la BULK 2](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51691866774) sur 4c30bd38bc16a9683ce0e73245e0ca3acdb13e43 avec 23 tests réussis. Le workflow de branche poursuit avec les tests instrumentés et leur rapport XML. Contrôler le catalogue, la restauration et les équipements virtuels. Les équipements physiques restent à qualifier.

## BULK 4 — 25 décembre 2026

Recherche insensible aux accents, effacement et sortie de la liste vide.

Reprise du candidat 0a503b59ef7fbb2a177773100a1a6a4b3bbb4c94 après le [contrôle Android ciblé](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51698304966). Scénarios instrumentés cumulés précédents 15/15. Les tests de cette passe ciblent Bulk4JourneyTest et la navigation concernée. Ne pas assimiler ces résultats à une qualification en production.
