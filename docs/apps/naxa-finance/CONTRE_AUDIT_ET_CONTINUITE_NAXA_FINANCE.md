# NAXA Finance · Continuité du 25 décembre 2026

## Point de reprise BULK 7

Branche [work/naxa-finance](https://github.com/kenzimayaka-glitch/NAXA/tree/work/naxa-finance). Le candidat Android 0.7 [4f2d4206](https://github.com/kenzimayaka-glitch/NAXA/commit/4f2d42068a28c5d3fc189215ebc17f47d89ca5a2) prolonge le candidat 0.6 [7fa8bb7f](https://github.com/kenzimayaka-glitch/NAXA/commit/7fa8bb7f86b895f5436fd3d000d67a35a848860c). Le commit de continuité qui suit ne change pas le code. Vérifier la tête de branche avant toute reprise.

[Campagne GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693918900) · [Archive APK de débogage](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693918900/artifacts/17811288849) · [Rapport Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693918900/artifacts/17812143065). Les trois tâches ont réussi. Six tests instrumentés ont été exécutés sous Android 15. Les artefacts GitHub ont une durée de conservation limitée.

## Acquis et limites de preuve

| Lot | Fonction vérifiée ou livrée | Limite |
| --- | --- | --- |
| 1–2 | P021 · Écriture simple équilibrée. Correction et historique chiffrés. | Brouillons de test. |
| 3–4 | P023 · Simulation de contrepassation. Recherche et récapitulatif local. | Fonctions partielles, sans décision métier distante. |
| 5–6 | P024 et P107. File locale, contrôle du site, relecture de la source après reconnexion. | Identité et données éphémères sur les machines GitHub Actions. |
| 7 | Envoi des versions liées avec référence à la révision exacte du parent, retour serveur contrôlé, détail dépliable dans la file. | L’envoi est déclenché par le test instrumenté. Aucun serveur permanent dans l’APK. |

Les scripts database/001_drafts.sql et database/002_links.sql sont appliqués dans cet ordre en recette isolée. Les contrôles couvrent le rejet des doublons divergents, des versions manquantes, des nouvelles opérations sur parent dépassé et de l’accès hors périmètre. Un rejeu identique conserve le premier résultat. Le test de perte de réponse injecte une erreur après écriture. La reprise est bornée à trois essais pour les erreurs d’entrée-sortie et HTTP 502–504. Les refus métier ne sont pas relancés automatiquement.

## Réserves à reprendre

1. Vérifier les périodes ouvertes, le rôle distinct du validateur, les règles de clôture et les exports privés. Aucune écriture postée, aucune DSF déclarée.
2. Relier la session Android à un site autorisé et cloisonner les données locales par utilisateur. Persister les accusés et programmer la reprise au retour du réseau, y compris après arrêt du processus. Prévoir une résolution explicite des conflits et la purge après révocation.
3. Le registre contient 128 parcours et 181 surfaces. Les identifiants mentionnés ci-dessus indiquent les fonctions abordées. La couverture complète par rôle, langue et état reste à établir. Ne pas déduire de pourcentage des tests techniques.
4. Conserver le cahier des charges et le prompt maître du dossier. Le détail dépliable reprend la logique liste–fiche des [vidéos de suivi et réservation](https://github.com/kenzimayaka-glitch/NAXA/tree/3cf18bda507d8229397532bb5f973796f32a9c65/VIDEOS). Voir aussi [l’audit des références stockées](https://github.com/kenzimayaka-glitch/NAXA/blob/3cf18bda507d8229397532bb5f973796f32a9c65/docs/apps/naxa-tv/AUDIT_UI_UX_CANALPLUS_NAXA_TV_2026-12-24.md). Restent la comparaison visuelle sur appareil, TalkBack, le retour prédictif annulé, les modes de mouvement et la localisation.
5. Aucun déploiement commercial. Utiliser uniquement GitHub Actions pour les recettes et conserver les instances temporaires isolées.

---

## Archive du cadrage initial du 24 décembre

Ce qui suit décrit la situation avant développement.

# CONTRE-AUDIT ET CONTINUITE NAXA Finance — 24/12/2026
Cadrage [P] vérifié structurellement: 16 familles, 128 IDs P uniques, 181 IDs S uniques, 7 surfaces My NAXA, cinq racines, tous P/S associés et colonnes complètes. Aucun code, test, déploiement ou conformité fiscale acquise. 
Réserves prioritaires: R01 validation prix/charte/logo/rôles/périmètre et coûts; R02 validation expert cadre fiscal/régime/exercice et modèle DSF officiel (2021 ne garantit rien), fonctions/annexes/formules/mappings; R03 aucune API de soumission ni FNE/agrément, ni transfert bancaire ou prêt autorisés; R04 connecteurs famille, données source et contrat idempotence/tenant à qualifier, paie agrégée et minimisation; R05 grand livre équilibré, contrôle soldes, devises et baux, immutabilité, période et correction, mandat cabinet; R06 reprise, migration/backup/restauration, retenir droits par version; R07 accessibilité, FR/EN et gestes natifs, APK complet et migrations, tests métier/régression avec preuve, aucun accès prod. 
Audit documentaire réel sur NAXA et FAMILLE-NAXA à commits fixes, voir sources. Audit concurrentiels = annonces, pas preuve d'exécution. Pas de nouvelle inspection vidéo intégrale revendiquée ; méthodologie et preuves de l'audit historique TV reprises. 
Reprise: lire CDC V0.1 et prompt, puis matrice P/S; sur autorisation, construire A identité/permissions/chart, B moteur/journal, C ventes/achats/caisse/reconciliations, D actifs/baux/budget/RH, E clôtures/DSF, F cabinet/intégrations, G offline/updates/accessibilité, H régression. Travailler lots indépendants simultanément et corriger périmètre de toute réserve puis relancer, un candidat cumulatif. Statut de toutes obligations PROPOSE_NON_EXECUTE. Réserver qualification légale et réelle au professionnel/habilitation et mandat.

### 24/12/2026 — Proposition de logo générée [P]
Le fichier [naxa-finance-logo.png](./naxa-finance-logo.png), PNG RGBA 1536 × 1024 (blob `4c1ef88b3e950d3d39756a86da0676966c7f3947`), est la **proposition visuelle candidate**. N géométrique à deux lignes de registre jade, mot-symbole NAXA Finance. Contrôle visuel effectué sur fond blanc, texte et symbole lisibles. L'identité, le slogan et la charte restent à faire valider par Mayak ; le PNG n'est pas un SVG vectoriel et ne constitue pas un jeu de ressources de production complet. Prévoir après validation des déclinaisons sombre, monogramme adaptatif Android, monochrome et signature horizontale à géométrie cohérente. Aucun code, changement de données ni déploiement.
