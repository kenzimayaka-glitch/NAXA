# NAXA Logistics · Continuité du 25 décembre 2026

## Point de reprise BULK 7

Branche [work/naxa-logistics](https://github.com/kenzimayaka-glitch/NAXA/tree/work/naxa-logistics). Le candidat Android 0.7 [0154c021](https://github.com/kenzimayaka-glitch/NAXA/commit/0154c021a6fe8e46a35bfbaeade7257707db4dae) prolonge le candidat 0.6 [e5201461](https://github.com/kenzimayaka-glitch/NAXA/commit/e520146106aa1ec5731e71884aa8fd9c55a6c1b0). Le commit de continuité qui suit ne change pas le code. Vérifier la tête de branche avant toute reprise.

[Campagne GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693915783) · [Archive APK de débogage](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693915783/artifacts/17812222287) · [Rapport Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693915783/artifacts/17811708452). Les trois tâches ont réussi. Six tests instrumentés ont été exécutés sous Android 15. Les artefacts GitHub ont une durée de conservation limitée.

## Acquis et limites de preuve

| Lot | Fonction vérifiée ou livrée | Limite |
| --- | --- | --- |
| 1–2 | P006 · Demande de transport. Correction et historique chiffrés. | Brouillons de test. |
| 3–4 | P007 · Devis et P012 · Demande d’enlèvement. Recherche et récapitulatif local. | Fonctions partielles, sans décision métier distante. |
| 5–6 | P098 et P099. File locale, contrôle du site, relecture de la source après reconnexion. | Identité et données éphémères sur les machines GitHub Actions. |
| 7 | Envoi des versions liées avec référence à la révision exacte du parent, retour serveur contrôlé, détail dépliable dans la file. | L’envoi est déclenché par le test instrumenté. Aucun serveur permanent dans l’APK. |

Les scripts database/001_drafts.sql et database/002_links.sql sont appliqués dans cet ordre en recette isolée. Les contrôles couvrent le rejet des doublons divergents, des versions manquantes, des nouvelles opérations sur parent dépassé et de l’accès hors périmètre. Un rejeu identique conserve le premier résultat. Le test de perte de réponse injecte une erreur après écriture. La reprise est bornée à trois essais pour les erreurs d’entrée-sortie et HTTP 502–504. Les refus métier ne sont pas relancés automatiquement.

## Réserves à reprendre

1. Recalculer le tarif autorisé côté serveur, vérifier la disponibilité du véhicule et l’affectation exclusive. Aucun devis émis, aucun enlèvement ni billet confirmé.
2. Relier la session Android à un site autorisé et cloisonner les données locales par utilisateur. Persister les accusés et programmer la reprise au retour du réseau, y compris après arrêt du processus. Prévoir une résolution explicite des conflits et la purge après révocation.
3. Le registre contient 142 parcours et 314 surfaces. Les identifiants mentionnés ci-dessus indiquent les fonctions abordées. La couverture complète par rôle, langue et état reste à établir. Ne pas déduire de pourcentage des tests techniques.
4. Conserver le cahier des charges et le prompt maître du dossier. Le détail dépliable reprend la logique liste–fiche des [vidéos de suivi et réservation](https://github.com/kenzimayaka-glitch/NAXA/tree/3cf18bda507d8229397532bb5f973796f32a9c65/VIDEOS). Voir aussi [l’audit des références stockées](https://github.com/kenzimayaka-glitch/NAXA/blob/3cf18bda507d8229397532bb5f973796f32a9c65/docs/apps/naxa-tv/AUDIT_UI_UX_CANALPLUS_NAXA_TV_2026-12-24.md). Restent la comparaison visuelle sur appareil, TalkBack, le retour prédictif annulé, les modes de mouvement et la localisation.
5. Aucun déploiement commercial. Utiliser uniquement GitHub Actions pour les recettes et conserver les instances temporaires isolées.

---

## Archive du cadrage initial du 24 décembre

Ce qui suit décrit la situation avant développement.

# NAXA Logistics — Continuité
24/12/2026 : conception V0.1 + correctif demande Mayak transport routier voyageurs explicitement confirmé, avec réservation, siège, paiement constaté, billet, bagages, embarquement, départ/arrivée, annulation et droits. 142 parcours et 314 surfaces logiques proposées (12 My NAXA), 21 familles. International multimodal, messagerie, distribution, entrepôts, froid et fret, pas soumission douane ou transaction; preuve technique à construire. Tarif/identité proposés à valider. Pas de nouveau code, service, contrat, dépense, déploiement; future passe QA autorisée avec règlement juridique, compatibilité composants, sources et rôles. Les versions précédentes restent documentaires; registres actualisés et références contrôlées.


### 24/12/2026 — Proposition de logo générée [P]
Le fichier [naxa-logistics-logo.png](./naxa-logistics-logo.png), PNG RGBA 1536 × 1024 (blob `cace44a6eb247ae31c912fbeeab60b820898956d`), est la **proposition visuelle candidate**. L à trajectoires convergentes et chevron safran, mot-symbole NAXA Logistics. Contrôle visuel effectué sur fond blanc, texte et symbole lisibles. L'identité, le slogan et la charte restent à faire valider par Mayak ; le PNG n'est pas un SVG vectoriel et ne constitue pas un jeu de ressources de production complet. Prévoir après validation des déclinaisons sombre, monogramme adaptatif Android, monochrome et signature horizontale à géométrie cohérente. Aucun code, changement de données ni déploiement.
