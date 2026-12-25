# NAXA BTP · Continuité du 25 décembre 2026

## Point de reprise BULK 7

Branche [work/naxa-btp](https://github.com/kenzimayaka-glitch/NAXA/tree/work/naxa-btp). Le candidat Android 0.7 [c03bee57](https://github.com/kenzimayaka-glitch/NAXA/commit/c03bee572bbf6ec6cd6222a7132ad099903ebc8e) prolonge le candidat 0.6 [ecca68d3](https://github.com/kenzimayaka-glitch/NAXA/commit/ecca68d304f8f0790209cf2776eb7a161f311b1b). Le commit de continuité qui suit ne change pas le code. Vérifier la tête de branche avant toute reprise.

[Campagne GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693909995) · [Archive APK de débogage](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693909995/artifacts/17812096883) · [Rapport Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693909995/artifacts/17812741066). Les trois tâches ont réussi. Six tests instrumentés ont été exécutés sous Android 15. Les artefacts GitHub ont une durée de conservation limitée.

## Acquis et limites de preuve

| Lot | Fonction vérifiée ou livrée | Limite |
| --- | --- | --- |
| 1–2 | P032 · Journal de chantier et calcul des heures-personnes. Correction et historique chiffrés. | Brouillons de test. |
| 3–4 | P033 · Avancement mesuré et P036 · Demande d’achat. Recherche et récapitulatif local. | Fonctions partielles, sans décision métier distante. |
| 5–6 | P109. File locale, contrôle du site, relecture de la source après reconnexion. | Identité et données éphémères sur les machines GitHub Actions. |
| 7 | Envoi des versions liées avec référence à la révision exacte du parent, retour serveur contrôlé, détail dépliable dans la file. | L’envoi est déclenché par le test instrumenté. Aucun serveur permanent dans l’APK. |

Les scripts database/001_drafts.sql et database/002_links.sql sont appliqués dans cet ordre en recette isolée. Les contrôles couvrent le rejet des doublons divergents, des versions manquantes, des nouvelles opérations sur parent dépassé et de l’accès hors périmètre. Un rejeu identique conserve le premier résultat. Le test de perte de réponse injecte une erreur après écriture. La reprise est bornée à trois essais pour les erreurs d’entrée-sortie et HTTP 502–504. Les refus métier ne sont pas relancés automatiquement.

## Réserves à reprendre

1. Rattacher les justificatifs photo, vérifier les unités DQE et les budgets côté serveur. Séparer la saisie de l’approbation et interdire tout engagement avant validation.
2. Relier la session Android à un site autorisé et cloisonner les données locales par utilisateur. Persister les accusés et programmer la reprise au retour du réseau, y compris après arrêt du processus. Prévoir une résolution explicite des conflits et la purge après révocation.
3. Le registre contient 113 parcours et 124 surfaces. Les identifiants mentionnés ci-dessus indiquent les fonctions abordées. La couverture complète par rôle, langue et état reste à établir. Ne pas déduire de pourcentage des tests techniques.
4. Conserver le cahier des charges et le prompt maître du dossier. Le détail dépliable reprend la logique liste–fiche des [vidéos de suivi et réservation](https://github.com/kenzimayaka-glitch/NAXA/tree/3cf18bda507d8229397532bb5f973796f32a9c65/VIDEOS). Voir aussi [l’audit des références stockées](https://github.com/kenzimayaka-glitch/NAXA/blob/3cf18bda507d8229397532bb5f973796f32a9c65/docs/apps/naxa-tv/AUDIT_UI_UX_CANALPLUS_NAXA_TV_2026-12-24.md). Restent la comparaison visuelle sur appareil, TalkBack, le retour prédictif annulé, les modes de mouvement et la localisation.
5. Aucun déploiement commercial. Utiliser uniquement GitHub Actions pour les recettes et conserver les instances temporaires isolées.

---

## Archive du cadrage initial du 24 décembre

Ce qui suit décrit la situation avant développement.

# Continuité NAXA BTP — étude initiale [P]
24/12/2026. Mandat utilisateur : reproduire la méthode NAXA TV pour quatre nouvelles applications, BTP en troisième. Livrables documentaires : [CDC](CAHIER_DES_CHARGES_NAXA_BTP.md), [audit](AUDIT_REFERENCES_NAXA_BTP.md), [prompt](PROMPT_MAITRE_UI_UX_ANDROID_NAXA_BTP.md), [parcours](recensement/PARCOURS_NAXA_BTP_360.tsv), [surfaces](recensement/REGISTRE_INTERFACES_UI_UX_NAXA_BTP_360.tsv), [contre-audit](CONTRE_AUDIT_NAXA_BTP.md). 113 parcours P001–P113, 124 surfaces logiques S001–S124 dont 5 racines, 6 surfaces mutualisées et 113 surfaces métier, 17 modules. Ces surfaces sont documentaires, pas des pages codées. Toutes reliées aux parcours, aucun identifiant orphelin. Preuves et contraintes lues ; aucun code écrit, branche QA ou prod modifiée, coût ou déploiement. À valider avec Mayak : tarifs Accès/Premium et règles de limites, charte/nom/slogan/logo, rôles et V1 périmètre, Web/PWA éventuels. Avant code : qualifier briques réelles sur candidat Android, contrat d'intégration Finance/Logistics/RH et source canonique, validation locale compta/contrats/HSE et habilitations, droit des données/permissions, coût hébergement et sauvegarde hors site, besoins réels des entreprises. Après mandat : créer candidat cumulatif, test de chaque P, preuve S, recette hébergée et physique distinctes, correctifs/rejeu, aucun paiement/production sans accord.

### 24/12/2026 — Proposition de logo générée [P]
Le fichier [naxa-btp-logo.png](./naxa-btp-logo.png), PNG RGBA 1312 × 1199 (blob `d664011154a51f8cb32393f75f0d540f8e8482f4`), est la **proposition visuelle candidate**. B intégrant un plan architectural, ocre chantier et bleu ardoise. Contrôle visuel effectué sur fond blanc, texte et symbole lisibles. L'identité, le slogan et la charte restent à faire valider par Mayak ; le PNG n'est pas un SVG vectoriel et ne constitue pas un jeu de ressources de production complet. Prévoir après validation des déclinaisons sombre, monogramme adaptatif Android, monochrome et signature horizontale à géométrie cohérente. Aucun code, changement de données ni déploiement.
