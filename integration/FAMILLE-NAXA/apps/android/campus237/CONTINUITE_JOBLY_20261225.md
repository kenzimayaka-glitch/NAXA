# Reprise Android du 25 décembre 2026

Branche `work/naxa-edu` issue de `e7de4a7d`. Complément à `docs/apps/campus237/CONTINUITE_CAMPUS237.md`. Les réserves précédentes restent ouvertes.

## Modification et contrôle attendu

NAXA Edu conserve les identifiants Campus237. Depuis la bourse aux livres et depuis l’espace professionnel, effectuer une rotation puis revenir avec le geste système. Vérifier le retour interne avant la sortie et l’absence de duplication des opérations en attente. L’accueil reste une démonstration.

## Preuves

Workflow `android-campus237.yml` ajouté à la racine GitHub. Compilation, tests JVM et compilation des tests instrumentés à confirmer. Aucune exécution sur appareil attestée. Extraits du stockage consultés (Cléa, SkillUp, Wueprey). Comparaison vidéo complète en attente.

## BULK 2

Thème Campus sur la racine et actualisation de la file locale sans réinsertion. Vérifier une rotation et une erreur de lecture.

Le filtre push confirme le déclenchement. Échec initial KSP dans naxa-services. Configuration Gradle à la demande sur les modules ciblés. [Contrôle de configuration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51690518610). Les tests instrumentés doivent encore être exécutés sur appareil ou émulateur.

## BULK 3 — Android 14

[Preuve JVM de la BULK 2](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51691092851) sur e7785bd465e026a801e7cf1ba5a09a16e235048e avec 19 tests réussis. Le workflow de branche poursuit avec les tests instrumentés et leur rapport XML. Manrope Regular rétablie depuis la ressource du dépôt, licence OFL conservée.

## BULK 4 — 25 décembre 2026

Démonstration locale accessible uniquement en debug, sur ouverture explicite. Aucun ajout automatique de données de démonstration.

Reprise du candidat 259e601037dcdb439c61c638194fa4924bd8137f après le [contrôle Android ciblé](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51698301326). Scénarios instrumentés cumulés précédents 24/24. Les tests de cette passe ciblent Bulk4JourneyTest et la navigation concernée. Ne pas assimiler ces résultats à une qualification en production.
