# NAXA Services Android · Continuité du 20 décembre 2026

Candidat [aaacb32e](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/commit/aaacb32e83e81a1f7d1a68416c258b35311c244b) sur la branche work/naxa-services-completion-20261120. Base de reprise b0ecf86e. Le [prompt maître](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/f21e4115144efcd7f72799ec8345384b74bf57f2/apps/naxa-services/PROMPT_MAITRE_UNIFIE_UI_UX_ANDROID.md) et les douze références vidéo restent applicables. Aucun changement de production, du Web ou des autres applications. Aucune diffusion d’APK ni opération financière réelle.

**Décision globale ouverte.** La réussite des contrôles logiciels disponibles n’épuise ni les scénarios du mandat ni les conditions commerciales. Les six fonctions de réunion retirées restent hors périmètre. Les 37 critères actifs gardent leurs exigences initiales.

## Comparaison des qualifications

[Départ](../immersion/qualification-b0ecf86e.csv) et [résultats](../immersion/qualification-aaacb32e.csv). Les deux registres ont été calculés depuis les 37 rapports individuels de chaque révision avec vérification de leur identifiant de commit. La [campagne de qualification](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50652128591) maintient un échec global quand une preuve est partielle ou externe.

| Lot | Départ | Candidat | Écart |
|---|---:|---:|---:|
| B1 | 4 | 4 | +0 |
| B2 | 1 | 1 | +0 |
| B3 | 2 | 2 | +0 |
| B4 | 2 | 3 | +1 |
| B5 | 3 | 3 | +0 |
| B6 | 1 | 1 | +0 |
| Total | 13/37 | 14/37 | +1 |

Nouveaux critères validés dans leur périmètre, B4-03. Critères perdus, aucun. Écart de +2.70 points de pourcentage.

Le nombre de contrôles validés dans les rapports passe de 58/62 à 62/62. Répartition au dernier relevé, 14 validés dans leur périmètre, 9 preuves partielles, 14 dépendances externes et 0 échecs ou preuves incomplètes. Une preuve logicielle sur un critère externe ne vaut pas accord de publication, validation professionnelle ou validation d’un fournisseur.

## Changements et contre-exemples

- La lampe facultative était désactivée par défaut. Son test active explicitement la préférence puis restaure sa valeur. La navigation privée de l’application conserve le contexte de l’activité lors des changements de langue. Avant correction la campagne s’arrêtait après quinze vues, à l’entrée de Clients. Le contrôle vérifie désormais la présence de l’activité qui reçoit les réponses Android.
- Le second appui sur un ticket périmé pouvait faire avancer l’étape suivante. La transaction vérifie l’état relu avant toute mutation. Le scénario local teste deux demandes successives du même créneau, le rejeu du traitement, trois transitions, les exclusions d’une autre organisation et d’un autre site, ainsi que la remise.
- Le comptoir suit la décision métier de déclaration manuelle d’un encaissement déjà reçu. Le canal Mobile Money est séparé des espèces. Les ventes historiques en attente restent annulables. L’écran et les PDF n’attribuent pas à un opérateur une vérification inexistante.
- Le tableau d’activité conserve le site. Les prévisions et les objectifs sont distingués. Le calendrier limite les jours couverts au début de l’historique local et signale les jours antérieurs. La barre empilée remplace l’anneau sur petite largeur ou texte agrandi.
- Les préférences de langue tiennent sur des lignes distinctes. Les choix du catalogue, les périodes et les explications des coûts manquants ont été revus après inspection en anglais. Les cinq libellés inférieurs s’adaptent à l’espace disponible.
- Les 55 émissions locales ont été rapprochées de leur registre après le déplacement des lignes. Aucun changement de classification. Les tests locaux de scripts passent, 12 sur 12.

## Portée des preuves

Le [contrôle Android et Auth](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50652128627), la [construction isolée Navigation 3](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50652128516), le [film du parcours](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50652128552) et la [revue des écrans](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50652128571) doivent être lus séparément. Navigation 3 1.0.1 utilise le projet Gradle isolé, SDK de compilation 36. La construction commune SDK 35 et l’APK de recette associé conservent la navigation de compatibilité. Ne pas attribuer à cet APK la preuve de Navigation 3.

Les cinq onglets donnent accès à l’accueil, aux trois tâches autorisées prioritaires et au menu. Pour le promoteur pressing, les trois tâches sont Agenda, Tickets et Caisse. La caisse, l’accueil et les stocks ont des priorités distinctes selon les droits. Un poste à droits limités dispose de ses destinations de compte et de site. La [projection des 308 configurations](../immersion/navigation.csv) ne représente pas 308 connexions réelles.

Le [registre des rendus](../immersion/rendus-android.csv) distingue 84 écrans de recette hors ligne et 18 états de parcours. Les 15 destinations du promoteur sont rendues en français et anglais, dans les deux thèmes, puis en français à 150 %. Les neuf autres rôles couvrent l’accueil. Les [420 mesures](../immersion/cibles.csv) donnent un minimum de 75.8 dp de largeur et 80.0 dp de hauteur pour les onglets. Quatre tentatives d’ouverture non autorisée sont vérifiées à l’écran. Ces contrôles ne certifient pas les autorisations serveur.

Le film est issu d’une base Room en mémoire. Plusieurs écritures y sont réalisées par le dépôt de données, pas par un utilisateur au clavier. Les deux PDF sont générés puis ouverts par Android. L’impression réelle reste à faire. Voir [les repères](../immersion/reperes-video.csv), [les animations](../immersion/animations.md) et [les scénarios](../immersion/storyboards.md). Les 39 maquettes et leurs deux thèmes sont des compositions de conception.

## Vérifications du même candidat

Les 13 tâches de la campagne Android et authentification ont réussi. Le [journal de l’émulateur Android 15](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50652128627/job/156295843407) annonce 43 tests au démarrage et 46 en fin de tâche, dont trois marqués comme ignorés. Le [redémarrage avec authentification native](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50652128527) a réussi séparément. La simulation des capteurs et le parcours connecté de navigation métier ne sont pas validés par cette suite générale.

Les campagnes de [redémarrage indépendant](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50652128564), de [sauvegarde chiffrée](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50652128511) et de [concurrence des commissions](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50652128537) ont réussi dans leur périmètre. L’[APK technique](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50652128580) a pour empreinte SHA-256 `e4673040aae2a24e5af004b5882bc0438eb661cc4104cc5af786cfef0067b5e2`.

Les quatre états du ticket apparaissent à 31,847 s, 32,732 s, 33,543 s et 34,364 s dans la vidéo originale. L’écart médian entre images est de 46,7 ms et le 95e centile de 392,0 ms. Cette cadence variable de capture empêche d’en déduire la fluidité du rendu. Les repères du dossier se rapportent à l’original complet. Le film séparé commence 8,557 s plus tard.

La revue de conception a produit 234 rendus pour 39 maquettes, deux thèmes et trois largeurs. La visionneuse du dossier rassemble 78 images de conception et 102 captures Android. Le test des 180 choix a utilisé un modèle de document simulé sous Node. La vérification des maquettes dans Chromium en CI est distincte.

Le [rejeu isolé Auth, Storage et facturation](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50652128541) a réussi. Sur les 14 campagnes du candidat, 13 ont réussi. La qualification individuelle reste en échec.

## Ordre de reprise

1. Poursuivre depuis le même arbre Android. Rattacher les états protégés en ligne à des comptes de recette autorisés, puis les refus, les retours de notification, les gestes prédictifs interrompus, le focus et les erreurs. Les 24 destinations hors de la série visuelle de quinze restent à examiner individuellement.
2. Finaliser la revue des libellés indirects, l’accessibilité avec lecteur d’écran, les effets restants, la réduction du mouvement et la mesure des performances. Raccorder la variante Navigation 3 à la chaîne destinée à la distribution avant toute décision commerciale.
3. Conserver au registre les preuves manquantes par rôle et site, les commissions de bout en bout, les validations tierces, la restauration de Storage indépendante et les décisions juridiques et comptables. Aucun suivi de livraison sans source autorisée.
4. Réserver la [fiche physique unique](../immersion/test-physique-groupe.md) au candidat distribuable. Aucun test demandé à Mayak pendant cette passe.
