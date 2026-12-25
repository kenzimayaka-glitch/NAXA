# Reprise Android du 25 décembre 2026

## État au 25 décembre 2026 — BULK 5

Branche `work/naxa-edu` · [Bilan et preuves](https://github.com/kenzimayaka-glitch/NAXA/blob/work/naxa-edu/integration/FAMILLE-NAXA/docs/continuite-bulk5/campus237.md)

**4 points verts · 5 jaunes · 3 rouges.** Vert signifie vérifié sur le périmètre indiqué. Jaune signifie partiellement réalisé ou vérifié. Rouge signifie bloqué ou sans preuve indispensable. Ces décomptes concernent les points suivis ici et ne mesurent pas un pourcentage de réalisation du produit.

| Statut | Point | Acquis ou constat | Suite ou preuve |
|---|---|---|---|
| 🟢 Vert | Android 14 | 19 tests JVM et un scénario instrumenté réussis, sans échec ni test ignoré. | [Rapport GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727263284). |
| 🟢 Vert | Bourse aux livres | Plafonds invalides refusés, recherche vide et remise à zéro des six filtres vérifiées. | Acquis sur le scénario ciblé. |
| 🟢 Vert | Session de la bourse | Révocation contrôlée en test. | Acquis sur données de test. |
| 🟢 Vert | Release non signée | Paquet non débogable, libellés de fermeture de la démo absents des DEX. | [Preuve release](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51728223412). |
| 🟡 Jaune | Famille et bibliothèque | Démonstration limitée au debug. | Vérifier avec des comptes habilités les accès multi-enfants et multi-écoles, puis leur révocation. |
| 🟡 Jaune | Hors ligne | File locale et reprise après rotation travaillées. | Prouver la reprise après erreur, sans doublon, et la synchronisation sur la durée prévue. |
| 🟡 Jaune | Langues | Parcours anglais de démonstration contrôlé antérieurement. | Achever les contrôles FR, EN, arabe avec mise en page droite à gauche et fulfulde. |
| 🟡 Jaune | Parcours scolaires | La recette de la bourse couvre une partie du produit. | Documenter séparément admissions, transferts, notes, convocations, classes virtuelles et messagerie. |
| 🔴 Rouge | Minesecpay | Aucune preuve de paiement réel dans cette passe. | Qualifier le rapprochement et le reçu sur une cible autorisée. |
| 🔴 Rouge | Distribution | Seule la variante non signée a été contrôlée ici. | Signer le candidat puis vérifier installation et absence de démo sur appareil. |
| 🟡 Jaune | Interface et accessibilité | Des extraits vidéo ont été consultés. La comparaison reste partielle. | Comparer les variantes du dépôt et du stockage, puis vérifier clair et sombre, petite largeur, texte agrandi et TalkBack. |
| 🔴 Rouge | Validation commerciale | La recette ciblée ne suffit pas pour autoriser la diffusion. | Lever les réserves, documenter les essais physiques et valider le candidat final. |

## Historique Android — états aux dates indiquées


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
