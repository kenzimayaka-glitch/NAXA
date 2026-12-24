# Reprise Android du 25 décembre 2026

Branche `work/cotiz` issue de `e7de4a7d`. Complément à `docs/cotiz/COTIZ_CONTINUITE.md`. Les réserves précédentes restent ouvertes.

## Modification et contrôle attendu

Les trois saisies PIN utilisent le clavier numérique masqué. Tester un collage non numérique, 13 chiffres, le minimum configuré et deux saisies successives après refus. Vérifier que le champ est vide après vérification et que le compteur de tentatives persiste. Le contrôle de configuration de production demeure obligatoire.

## Preuves

Workflow `android-cotiz.yml` ajouté à la racine GitHub. Compilation, tests JVM et compilation des tests instrumentés à confirmer. Aucune exécution sur appareil attestée. Extraits du stockage consultés (Cléa, SkillUp, Wueprey). Comparaison vidéo complète en attente.
