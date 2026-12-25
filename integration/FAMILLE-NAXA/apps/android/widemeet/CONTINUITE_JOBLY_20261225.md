# Reprise Android du 25 décembre 2026

Branche `work/widemeet` issue de `e7de4a7d`. Complément à `docs/widemeet/CONTINUITE_WIDEMEET.md`. Les réserves précédentes restent ouvertes.

## Modification et contrôle attendu

Dans les notifications, contrôler les filtres sur petit écran avec police agrandie, puis les annonces TalkBack des actions sur deux notifications de titres différents. Vérifier la progression et le retour d’erreur hors ligne. Conserver les tests de changement d’espace et de confirmation de lecture.

## Preuves

Workflow `android-widemeet.yml` ajouté à la racine GitHub. Compilation, tests JVM et compilation des tests instrumentés à confirmer. Aucune exécution sur appareil attestée. Extraits du stockage consultés (Cléa, SkillUp, Wueprey). Comparaison vidéo complète en attente.

## BULK 2

Filtre des notifications restauré après rotation et retour direct à toutes les notifications depuis un filtre vide. Vérifier le changement de compte.

Le filtre push confirme le déclenchement. Échec initial KSP dans naxa-services. Configuration Gradle à la demande sur les modules ciblés. [Contrôle de configuration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51690521816). Les tests instrumentés doivent encore être exécutés sur appareil ou émulateur.

## BULK 3 — Android 14

[Preuve JVM de la BULK 2](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51690804615) sur eee0ec5b293cef298cfed7609533ef9e0ff89483 avec 7 tests réussis. Le workflow de branche poursuit avec les tests instrumentés et leur rapport XML. Contrôler les notifications, la récupération des salles et la protection des captures. La livraison FCM réelle dépend du paramétrage.

## BULK 4 — 25 décembre 2026

Filtrage bilingue des options en conservant les restrictions de paiement et les destinations d’origine.

Reprise du candidat 34f92db8e582405e20cd25a0434306f4dbfa2c7c après le [contrôle Android ciblé](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51699520783). Scénarios instrumentés cumulés précédents 21/22, FCM réel non exécuté. Les tests de cette passe ciblent Bulk4JourneyTest et la navigation concernée. Ne pas assimiler ces résultats à une qualification en production.
