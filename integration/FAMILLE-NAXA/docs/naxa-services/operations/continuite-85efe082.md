# NAXA Services — contrôles du 20 décembre 2026

Candidat applicatif 85efe082c1d10635485d3889231371c3dcc7cf9a. Le commit suivant 4d695b001b528a6a784d4865d1820401dc8e1cab modifie uniquement la recette de charge et d’accessibilité. La distribution commerciale reste suspendue.

## Résultats vérifiés

- [Contrôle technique](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287322) 13/13. Ajout du test Room sur deux organisations, deux sites, deux postes, deux employés et refus des identifiants vides. [Recette isolée](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287257) avec 154 marqueurs de réussite, dont les dix rôles et deux téléchargements CSV identiques pour un bilan personnel et son archive. Les colonnes financières sont absentes. Android conserve le résumé et propose aussi les lignes par jour.
- [Rappel hors ligne après redémarrage et reprogrammation](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287299). Le [contrôle SQL](report-isolation-85efe082.sql) a vérifié 1, 2, 7, 30 et 366 jours, le rejeu de l’archivage et les refus intersites et entre membres. Les données synthétiques ont été annulées. Sur la fenêtre observée, 38 exécutions du rappel et 568 de la réconciliation ont réussi sans échec.
- [Charge, langues et accessibilité](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600340349). 800 lectures cloisonnées sur 800, p95 de 13,128 ms et p99 de 21,321 ms sur base isolée. Quatre traitements concurrents, deux ventes et une commission par vente. Les 36 combinaisons de connexion et de récupération, tailles, langues et thèmes ne présentent aucun défaut remonté par axe sur les règles exécutées. 315 ressources Android par langue, 630 paires Web et 241 libellés directs vérifiés. Ces contrôles ne certifient pas la qualité linguistique ni TalkBack.
- [Restauration chiffrée isolée](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287307) réussie. [Recette PostgreSQL sur cible hébergée séparée](restore-isolated-85efe082.sql) validée dans une transaction annulée. 106 tables publiques, 7 internes, 847 contraintes, 24 index uniques supplémentaires. Aucun droit de lecture anonyme. Les tables temporaires utilisent les colonnes et contraintes de la source avec identifiants Auth synthétiques, sans reconstituer toutes les politiques applicatives, fonctions ni valeurs par défaut. La première exécution a transféré un jeu chiffré synthétique depuis FAMILLE-NAXA. Le script reproductible génère localement un équivalent. Le fichier PNG est vérifié en base et le bucket Storage indépendant reste à qualifier. Aucun transfert de données de clients. Le compte de recette de la passe précédente reste suspendu, deux appareils révoqués. Confirmation de suppression expirée.
- [APK de recette](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287310) compilé après relance du téléchargement de KSP. Archive GitHub et contenu ZIP contrôlés. SHA-256 de l’APK d020dbbb6a9405b9c1fc6d312680f74b32bdb9ced2225212d31cee5ad7dce931. [Certificat précontrôlé](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287342). Aucun APK commercial de cette révision. Conserver le déclenchement explicite par tag ou lancement manuel. [Cloudflare](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287368) conforme.

## Matrice de référence

[Deuxième collecte](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/attempts/2) après la relance de compilation. 14 critères validés dans leur périmètre, 9 partiels, 14 dépendances externes, 6 développements. Aucun échec de preuve technique non vérifié ne subsiste dans cette collecte. Les affectations restent celles du registre, sans promotion manuelle.

| Critère | État enregistré |
|---|---|
| [B1-01](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561404) | PARTIAL_PROOF |
| [B1-02](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561290) | PASS_SCOPED |
| [B1-03](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561289) | PASS_SCOPED |
| [B1-04](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561363) | PASS_SCOPED |
| [B1-05](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561519) | PASS_SCOPED |
| [B1-06](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561315) | BLOCKED_EXTERNAL |
| [B1-07](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561433) | BLOCKED_EXTERNAL |
| [B2-01](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561292) | PARTIAL_PROOF |
| [B2-02](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561467) | PASS_SCOPED |
| [B2-03](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561392) | BLOCKED_DEVELOPMENT |
| [B2-04](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561314) | BLOCKED_DEVELOPMENT |
| [B2-05](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561428) | BLOCKED_EXTERNAL |
| [B3-01](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561311) | PASS_SCOPED |
| [B3-02](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561353) | BLOCKED_DEVELOPMENT |
| [B3-03](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561351) | BLOCKED_DEVELOPMENT |
| [B3-04](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561328) | BLOCKED_DEVELOPMENT |
| [B3-05](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561364) | BLOCKED_DEVELOPMENT |
| [B3-06](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561310) | PASS_SCOPED |
| [B3-07](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561399) | PARTIAL_PROOF |
| [B3-08](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561302) | BLOCKED_EXTERNAL |
| [B4-01](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561466) | PASS_SCOPED |
| [B4-02](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561318) | PASS_SCOPED |
| [B4-03](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561445) | PASS_SCOPED |
| [B4-04](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561450) | PARTIAL_PROOF |
| [B4-05](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561406) | PARTIAL_PROOF |
| [B4-06](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561352) | BLOCKED_EXTERNAL |
| [B4-07](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561423) | BLOCKED_EXTERNAL |
| [B5-01](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561366) | PASS_SCOPED |
| [B5-02](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561295) | BLOCKED_EXTERNAL |
| [B5-03](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561355) | BLOCKED_EXTERNAL |
| [B5-04](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561338) | BLOCKED_EXTERNAL |
| [B5-05](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561357) | BLOCKED_EXTERNAL |
| [B5-06](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561377) | PASS_SCOPED |
| [B5-07](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561583) | BLOCKED_EXTERNAL |
| [B5-08](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561334) | PASS_SCOPED |
| [B5-09](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561512) | BLOCKED_EXTERNAL |
| [B6-01](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561413) | PARTIAL_PROOF |
| [B6-02](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561394) | BLOCKED_EXTERNAL |
| [B6-03](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561403) | PARTIAL_PROOF |
| [B6-04](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561358) | PARTIAL_PROOF |
| [B6-05](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561432) | PARTIAL_PROOF |
| [B6-06](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561369) | PASS_SCOPED |
| [B6-07](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50600287324/job/156137561490) | BLOCKED_EXTERNAL |

Restent notamment à établir la couverture croisée des opérations par rôle et appareil, l’accessibilité hors écrans publics, la relecture des textes et PDF, la restauration indépendante des droits et des objets, la signature sur le candidat retenu et la recette physique groupée.
