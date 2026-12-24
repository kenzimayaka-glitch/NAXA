# Loyable Android — preuve du retour système sur la photo

- Candidat APK : `02cb6e1c101ae29b2066cdc4216a95ec00225f82`; [recette 50782943908](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50782943908) ; [archive 17429298465](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50782943908/artifacts/17429298465).
- Émulateur Pixel 2/API 35, 1080 × 1920, 420 dpi, navigation gestuelle 2, animation Retour Android activée.
- Test témoin Activity : progression observée `0.3293638`, validation reçue ; progression de fin `0.3540509`.
- Fenêtre photo : progression tenue `0.4539596`, remise à zéro `0.0` après annulation. La recette exige aussi que la validation ferme effectivement la photo et rende le contexte natif. Trois captures de la fenêtre avant, pendant et après ; archive vérifiée et captures non identiques.
- Deux autres contrôles du même détail passent, en mouvement normal et réduit. Pas d'appareil physique, pas de session hébergée, pas de mise en production. L'ancien échec provenait d'un banc incapable de déclencher le témoin, pas d'un défaut photo établi.

Voir la [continuité principale](android-v2-coverage.md). Ce reçu documentaire dédié n’est pas dans les déclencheurs de la recette, afin d’éviter un doublon.
