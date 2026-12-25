# NAXA Finance · Continuité du 25 décembre 2026

## Reprise BULK 11 · qualification sur GitHub Actions

Le [candidat Android 0.11 40aa46e0](https://github.com/kenzimayaka-glitch/NAXA/commit/40aa46e099991916a601b078becdb347a4d73249) a été relancé sans changement de code. Les trois tâches ont réussi après le blocage initial avant démarrage. Le commit de continuité qui suit ne change pas le candidat.

[Campagne GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51725599850) · [Archive de débogage](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51725599850/artifacts/17826130645) · [Rapport Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51725599850/artifacts/17826465882). Les artefacts peuvent expirer.

### Ce que les preuves couvrent

- Compilation et tests unitaires Android. Les trois filtres intégrés sont « En retard », « En litige », « Devis expirés ».
- Dix tests instrumentés sous Android 15, dont la session isolée, la reprise, la navigation vers une fiche et le journal métier. Le scénario de synchronisation construit 5 opérations par code, les transmet, les relit, les rejoue puis vérifie le refus d’une modification divergente.
- Supabase temporaire sur les machines GitHub. Les tests ciblent notamment l’ordre, l’isolation entre utilisateurs, les doublons et la révocation. La migration 004_book.sql est qualifiée uniquement dans cet environnement.
- L’APK téléchargeable reste une démonstration locale. L’interface connectée utilise une configuration éphémère dans la tâche de recette. Aucun déploiement permanent.

### Reste à faire pour la validation intégrale

Le registre recense 128 parcours et 181 surfaces. Ce sont des objectifs de couverture. Les groupes ci-dessous incluent des fonctions partielles et des validations encore à produire. Les résultats automatisés ne prouvent pas chaque variante par rôle ou chaque écran.

| Parcours | Domaine | Réserve à fermer |
|---|---|---|
| P001–P017 | Dossiers et référentiels | Isoler sociétés, sites et exercices, contrôler les habilitations du cabinet et valider le plan de comptes, les tiers et soldes d’ouverture. |
| P018–P024 | Pièces et journal | Qualifier scan, PDF, détection de doublons et pièces sources. Exiger un validateur distinct, refuser les périodes closes, tracer les contrepassations et protéger les exports. |
| P025–P042 | Ventes et achats | Vérifier les barèmes et taxes, les factures, avoirs, preuves des règlements partiels, impayés, litiges, lettrage, devises, dettes et justificatifs fournisseurs. |
| P043–P055 | Trésorerie | Boucler les sessions de caisse, imports de relevés, rapprochements banque et Mobile Money, rejets et écarts. |
| P056–P073 | Actifs et pilotage | Qualifier immobilisations, amortissements, baux, stock financier, axes analytiques, budgets et alertes. |
| P074–P097 | États, fiscalité et groupe | Valider les clôtures, états et consolidations. Faire vérifier le régime, le modèle DSF applicable, les annexes et les calculs avant tout dépôt réel. |
| P098–P128 | Interopérabilité et support | Contrôler migrations, sauvegarde et restauration, confidentialité, intégrations, abonnements, mises à jour et assistance. |

### Critères transversaux de sortie

1. Relier chaque parcours et surface à une preuve sur le même candidat. Contrôler rôle autorisé et refusé, site, saisie, relecture, absence de doublon, erreur, conflit et retour.
2. Vérifier les filtres par interactions réelles, puis comparer les captures et mouvements aux références du dépôt et du stockage. Couvrir langues, mode sombre, texte agrandi, TalkBack, rotation, retour prédictif et mouvement réduit.
3. Tester plusieurs appareils et comptes concurrents, coupure réseau, arrêt complet et redémarrage, révocation pendant un envoi et restauration. La file des brouillons et le journal métier ont des mécanismes différents. Vérifier la reprise du journal hors de son écran.
4. Préparer les migrations et la restauration permanentes, les contrôles métier et le suivi d’exploitation. Qualifier la signature, l’installation et la mise à jour sur téléphone physique avant diffusion. Conserver les recettes sur GitHub Actions et Supabase isolé jusqu’à instruction contraire.

Les bilans précédents restent ci-dessous pour la traçabilité. Leurs réserves de transmission du journal sont partiellement levées par la campagne ci-dessus.

## Historique BULK 10 · Ventes et échéances

[Branche work/naxa-finance](https://github.com/kenzimayaka-glitch/NAXA/tree/work/naxa-finance) · [candidat 0.10 6fe9e29c](https://github.com/kenzimayaka-glitch/NAXA/commit/6fe9e29c328c25d4110958c7a2445c9be6d7cd7e) · [continuité précédente](https://github.com/kenzimayaka-glitch/NAXA/commit/8c9d539e9e450fae7fd51d5a50f88dbae812aa05). Le commit documentaire suivant conserve le code testé.

### Fonctions ajoutées

Depuis l’accueil ou le tiroir, ouvrir « Ventes et échéances ». Créer un dossier par « Devis », vérifier les valeurs calculées puis enregistrer localement. Rechercher le dossier, ouvrir sa fiche et toucher une ligne pour lire ses valeurs. Simulation commerciale. Ni émission fiscale ni écriture comptable automatique.

| Opération | Données |
|---|---|
| Devis | Référence devis, Client, Montant HT XAF, Taxe XAF, Version du barème, Validité AAAA-MM-JJ |
| Facture | Référence facture, Date AAAA-MM-JJ, Échéance AAAA-MM-JJ |
| Avoir | Référence avoir, Montant XAF, Justification |
| Règlement | Référence externe, Montant XAF, Date AAAA-MM-JJ |
| Litige | Motif, Responsable |

Les références P025–P029 indiquent la partie du registre abordée. Ces opérations ne constituent pas des parcours intégralement qualifiés. Les données de ce module utilisent un fichier chiffré séparé pour la démonstration et pour chaque espace connecté. La déconnexion avec effacement supprime aussi ce journal local.

### Preuves et réserves

[GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51700706933) · [APK de démonstration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51700706933/artifacts/17814862692) · [Rapport Android 15](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51700706933/artifacts/17814329109). Les trois tâches ont réussi. Cinq tests unitaires supplémentaires couvrent l’enchaînement, un cas invalide, une référence absente, le rejeu et le résumé. Le neuvième test instrumenté ouvre le module depuis l’accueil, consulte une fiche préremplie et compare le résumé au journal relu. La saisie de chaque formulaire et les animations ne sont pas intégralement testées.

La taxe et sa version sont saisies manuellement. Le règlement déclaré réduit uniquement le solde simulé. Restent la preuve du règlement, les règles fiscales vérifiées, le circuit de validation, le lettrage et l’émission autorisée.

Le journal ajouté en BULK 10 ne passe pas par la file serveur des brouillons antérieurs. Ajouter les habilitations, les contrôles de version et les accusés serveur propres au module avant usage partagé. Garder les instances de recette isolées sur GitHub Actions. Vérifier le geste de retour, les listes, l’historique dépliable et les mouvements sur appareil, avec les références vidéo du dépôt et du stockage citées plus bas. Conserver les réserves non fermées des lots précédents, notamment la couverture du registre, les langues, les essais physiques et la production.

## Historique BULK 9

Branche [work/naxa-finance](https://github.com/kenzimayaka-glitch/NAXA/tree/work/naxa-finance) · [candidat Android 0.9 328b1f37](https://github.com/kenzimayaka-glitch/NAXA/commit/328b1f372438e4b392b38452bbe68479ac95f762) · [base documentaire 0ff45b5e](https://github.com/kenzimayaka-glitch/NAXA/commit/0ff45b5ec6cf2fda3d6320282d9a21653d537862). La mise à jour documentaire suit le code testé. Vérifier ces deux références à la reprise.

[Campagne GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697957589) · [APK local de démonstration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697957589/artifacts/17812569850) · [Rapport des huit tests instrumentés Android 15](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697957589/artifacts/17813647933). Les trois tâches ont réussi sur le candidat. Le fichier de configuration de la connexion est généré uniquement sur la machine de recette Android, séparément du paquet distribué.

### Session et données

La migration database/003_session.sql vérifie le droit d’écriture du compte sur le site de recette avant l’ouverture de l’espace. La recette serveur vérifie également le refus après révocation. La session est en mémoire côté interface. La file de travail conserve les données nécessaires chiffrées par compte et site. Les anciens brouillons du mode local ne sont pas attribués au compte.

Le test Compose ouvre une session par e-mail et mot de passe, charge un brouillon préparé dans l’espace privé, attend la confirmation de WorkManager, ferme la session après confirmation explicite et relit les données locales. Il vérifie que la copie du dossier et les accusés privés ont disparu, et que les brouillons de démonstration sont inchangés. La déconnexion demande aussi la révocation distante de la session courante sans garantir son succès en cas de coupure.

### Réserves actuelles

- Vérifier les périodes ouvertes, le rôle distinct du validateur, les règles de clôture et les exports privés. Aucune écriture postée, aucune DSF déclarée.
- La vérification de site porte sur le droit d’écriture des brouillons. Compléter la matrice des rôles métier, le changement de site, l’expiration en cours d’utilisation et les conflits entre opérateurs.
- Qualifier la coupure réseau réelle, le redémarrage du téléphone, la fermeture avec travail en cours et le renouvellement des jetons. L’effacement volontaire peut supprimer des modifications non transmises.
- Conserver le cahier des charges, le prompt maître, les vidéos du dépôt et l’audit du stockage référencés plus bas. Restent les parcours non couverts, les captures par état, la comparaison des mouvements, TalkBack et les langues. Aucun déploiement permanent.
- À la prochaine passe, privilégier les parcours métier encore ouverts. Ne pas réimporter les dossiers initiaux. Les bilans antérieurs ci-dessous sont historiques.

## Historique BULK 8

La branche work/naxa-finance contient le candidat Android 0.8 [50d890df](https://github.com/kenzimayaka-glitch/NAXA/commit/50d890df10b2547b6103ff055306845af0eaceb4). Le commit documentaire ultérieur conserve le code testé. Avant la prochaine passe, comparer la tête de branche au candidat et à sa continuité.

[GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51696064618) · [APK de débogage](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51696064618/artifacts/17813671500) · [Rapport émulateur](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51696064618/artifacts/17812244479). Compilation et tests unitaires, Supabase isolé et émulateur Android 15 réussis. Les sept tests instrumentés incluent les six scénarios de la BULK 7.

### Ce qui change

La recette utilise une session temporaire pour mettre le dossier et ses opérations liées en file. WorkManager attend une connexion réseau et exécute les envois dans l’ordre des révisions. Les sessions, les dossiers, les opérations et les accusés de cette file sont chiffrés avec des clés séparées par compte et site. Une révision inchangée déjà confirmée est ignorée. Une erreur réseau temporaire permet une reprise différée avec temporisation croissante. Un refus HTTP 401 ou 403 entraîne la suppression des données de session de cette file.

Le test vérifie un premier envoi avec opérations liées, la réouverture de la file sans renvoi, le refus d’utiliser la session sur un autre site, l’absence d’accusé visible pour un autre compte, une deuxième révision et la purge explicite. Il ne simule ni redémarrage complet de l’appareil ni perte de connectivité physique.

L’interface distingue le mode local et affiche la dernière saisie. Les contrôles de détail exposent leur état déplié ou replié aux services d’accessibilité. Le retour depuis une fiche garde l’onglet d’origine sélectionné. La revue visuelle complète et la validation TalkBack restent ouvertes.

### Limites et suite

L’application distribuée fonctionne en mode local. La recette déclenche la mise en file depuis un compte fictif. Aucun identifiant de production ne doit être intégré à l’APK. Raccorder l’ouverture et la fermeture de session à la file, isoler également les anciens brouillons de démonstration sans les attribuer automatiquement, traiter les conflits de version et vérifier l’expiration des droits, le redémarrage, le retour réseau et la purge après déconnexion. La suppression explicite des données de file ne supprime pas les brouillons de démonstration.

## Historique BULK 7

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
2. Pour les accusés persistants et le travail en arrière-plan, se reporter au bilan BULK 8 ci-dessus. Les autres critères métier restent ouverts.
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
