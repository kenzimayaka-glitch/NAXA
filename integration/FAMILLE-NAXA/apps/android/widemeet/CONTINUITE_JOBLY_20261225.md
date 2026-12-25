# Reprise Android du 25 décembre 2026

## État au 25 décembre 2026 — BULK 5

Branche `work/widemeet` · [Bilan et preuves](https://github.com/kenzimayaka-glitch/NAXA/blob/work/widemeet/integration/FAMILLE-NAXA/docs/continuite-bulk5/widemeet.md)

**4 points verts · 4 jaunes · 2 rouges.** Vert signifie vérifié sur le périmètre indiqué. Jaune signifie partiellement réalisé ou vérifié. Rouge signifie bloqué ou sans preuve indispensable. Ces décomptes concernent les points suivis ici et ne mesurent pas un pourcentage de réalisation du produit.

| Statut | Point | Acquis ou constat | Suite ou preuve |
|---|---|---|---|
| 🟢 Vert | Android 14 | 7 tests JVM et un scénario instrumenté réussis, sans échec ni test ignoré. | [Rapport GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727272849). |
| 🟢 Vert | Recherche de notifications | Recherche sans accents, absence de résultat et réinitialisation vérifiées sans appel de lecture supplémentaire. | Acquis sur la session simulée. |
| 🟢 Vert | Retour système | Retour de la fiche vers son origine puis de l’onglet vers l’accueil réussi. | [Preuve Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51703279793). |
| 🟢 Vert | Identité GitHub Actions | Identité Jobly et trois contrôles négatifs vérifiés. | [Preuve OIDC](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51701824817). |
| 🟡 Jaune | Confidentialité des notifications | Filtrage local et portée de session en place. | Confirmer le changement de compte et d’espace, les erreurs hors ligne et les reçus de lecture. |
| 🟡 Jaune | Salles et communications | Les scénarios de notifications ne couvrent pas toute la communication. | Vérifier reconnexion aux salles, appels directs, présence et reçus sur plusieurs appareils. |
| 🟡 Jaune | Campagne FCM | Fonction modifiée sur la branche, campagne désactivée par défaut. | Préparer le déploiement contrôlé et limiter temporairement l’autorisation au SHA retenu. |
| 🔴 Rouge | Livraison FCM réelle | Aucun envoi réel confirmé. | Après autorisation, tracer émission, réception sur appareil et ouverture dans le bon espace. |
| 🟡 Jaune | Interface et accessibilité | Des extraits vidéo ont été consultés. La comparaison reste partielle. | Comparer les variantes du dépôt et du stockage, puis vérifier clair et sombre, petite largeur, texte agrandi et TalkBack. |
| 🔴 Rouge | Validation commerciale | La recette ciblée ne suffit pas pour autoriser la diffusion. | Lever les réserves, documenter les essais physiques et valider le candidat final. |

## Historique Android — états aux dates indiquées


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
