# WideMeet — BULK 5 du 25 décembre 2026

## État au 25 décembre 2026 — BULK 5

Branche `work/widemeet`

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

## Détail des preuves et réserves


Branche `work/widemeet`. [BULK 4](../continuite-bulk4/widemeet.md) · [Continuité Android](../../apps/android/widemeet/CONTINUITE_JOBLY_20261225.md)

## Candidat Android

[GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727272849) sur `882ed126`. Rapports XML contrôlés, 7 tests JVM et un scénario instrumenté ciblé sur Android 14 réussis, aucun échec ni test ignoré.

La recherche locale des notifications accepte les mots sans accents, combine le filtre de lecture et se réinitialise. Le scénario vérifie le résultat, l’absence de correspondance, la restauration et le nombre d’appels réseau. Le [retour système précédemment bloqué](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51703279793) a réussi sur le candidat précédent.

## À reprendre

[Identité Jobly](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51701824817) déjà vérifiée. Conserver l’envoi désactivé par défaut. Le déploiement contrôlé, l’autorisation temporaire du SHA et la preuve d’émission et de réception FCM restent ouverts. Aucun envoi réel.

## Limites de cette passe

Références du dépôt et du stockage à conserver. Les extraits consultés ne couvrent pas toutes les variantes vidéo. La conformité visuelle exhaustive, les essais physiques et la qualification commerciale restent ouverts. Aucune mise en production.
