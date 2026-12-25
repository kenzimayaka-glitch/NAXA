# Reprise Android du 25 décembre 2026

Branche `work/cotiz` issue de `e7de4a7d`. Complément à `docs/cotiz/COTIZ_CONTINUITE.md`. Les réserves précédentes restent ouvertes.

## Modification et contrôle attendu

Les trois saisies PIN utilisent le clavier numérique masqué. Tester un collage non numérique, 13 chiffres, le minimum configuré et deux saisies successives après refus. Vérifier que le champ est vide après vérification et que le compteur de tentatives persiste. Le contrôle de configuration de production demeure obligatoire.

## Preuves

Workflow `android-cotiz.yml` ajouté à la racine GitHub. Compilation, tests JVM et compilation des tests instrumentés à confirmer. Aucune exécution sur appareil attestée. Extraits du stockage consultés (Cléa, SkillUp, Wueprey). Comparaison vidéo complète en attente.

## BULK 2

Effacement du PIN aux changements de contexte et du mot de passe au passage en arrière-plan. Vérifier le retour depuis une autre application.

Le filtre push confirme le déclenchement. Échec initial KSP dans naxa-services. Configuration Gradle à la demande sur les modules ciblés. [Contrôle de configuration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51690514824). Les tests instrumentés doivent encore être exécutés sur appareil ou émulateur.

## BULK 3 — Android 14

[Preuve JVM de la BULK 2](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51691319793) sur 273cf8b242b3a897757b6e32fbd283893f47f2a0 avec 4 tests réussis. Le workflow de branche poursuit avec les tests instrumentés et leur rapport XML. Contrôler la protection des identifiants et le retour depuis l’inscription sans requête réseau.

## BULK 4 — 25 décembre 2026

Contrôle de visibilité et effacement du mot de passe lors du changement de formulaire. Affichage du minimum et de la disponibilité des conditions.

Reprise du candidat 6ab2e25796a4d99fb27e32871eee191707b243ab après le [contrôle Android ciblé](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51698492924). Scénarios instrumentés cumulés précédents 14/14. Les tests de cette passe ciblent Bulk4JourneyTest et la navigation concernée. Ne pas assimiler ces résultats à une qualification en production.
