# Contre-audit de cohérence documentaire NAXA BTP
24/12/2026. 113 parcours P001–P113, 124 surfaces logiques S001–S124 dont 5 racines, 6 surfaces mutualisées et 113 surfaces métier, 17 modules. Ces surfaces sont documentaires, pas des pages codées. Toutes reliées aux parcours, aucun identifiant orphelin.
Contrôle programmatique : 113 IDs P uniques, 124 IDs S uniques, chaque référence S existe, total exact 124 surfaces reliées ; chaque module et ses intentions couvert, cinq racines Terrain central. Surfaces communes (preuve, revue, état relu, filtres, refus et offline) mutualisées ; alternatives explicitement séparées du nominal. Matrice conserve rôle/règle/état/preuve.
| Risque | Décision documentaire |
|---|---|
| Devis, quantités, factures, retenue et stock en double | Baselines versionnées, quantités et mouvements confirmés, reçu distinct du commandé, corrections inverses, rapprochement et source canonique |
| NAXA Finance / RH / 360 / BootiK / Logistics | Audits des prompts réellement lus ; compatibilité de design ≠ connecteur déjà en service. Finance/Logistics conception parallèle, pas d'API fictive |
| HSE/permis/visa/incident | Support de constat, escalade et professionnel; aucune certification, aucune autorisation ou instruction structurelle; texte OIT repère et pas obligation nationale présumée |
| Données personnelles & client | contrôle serveur tenant/site/lot et doc, photos autorisées, GPS ponctuel optionnel, accès support limité |
| Signature et paiements | aucun engagement, paiement ni soumission exécutés; preuve importée et décision humaine |
| Hors ligne et conflits | hors ligne local ≠ effet serveur, idempotence, relecture, refus si compte change |
| UI/UX | 5 onglets, 3+5 couleurs proposées, motion vraie, états, accessibilité, pas de logo ni faux contenu, /unslop complet; aucune preuve de performance |
| Réglementaire | validation des règles fiscales/contractuelles et de données par professionnels avant production |
**Résultat : cohérence documentaire proposée vérifiée, aucune qualification logiciel, droit ou intégration déclarée verte.** Tarif, charte/slogan et choix V1 à valider.