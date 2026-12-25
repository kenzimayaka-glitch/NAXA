# NAXA Logistics · Continuité du 25 décembre 2026

## Reprise BULK 11 · qualification sur GitHub Actions

Le [candidat Android 0.11 c440acd2](https://github.com/kenzimayaka-glitch/NAXA/commit/c440acd2995b7684fff56b1774d694de164f70a9) a été relancé sans changement de code. Les trois tâches ont réussi après le blocage initial avant démarrage. La première relance de l’émulateur a rencontré un conflit sur le port 54322. Seule cette tâche a été redemandée après le succès des deux autres. Le commit de continuité qui suit ne change pas le candidat.

[Campagne GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51725608428) · [Archive de débogage](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51725608428/artifacts/17825658276) · [Rapport Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51725608428/artifacts/17825687549). Les artefacts peuvent expirer.

### Ce que les preuves couvrent

- Compilation et tests unitaires Android. Les trois filtres intégrés sont « Disponibles », « Complets », « Retirés ».
- Dix tests instrumentés sous Android 15, dont la session isolée, la reprise, la navigation vers une fiche et le journal métier. Le scénario de synchronisation construit 4 opérations par code, les transmet, les relit, les rejoue puis vérifie le refus d’une modification divergente.
- Supabase temporaire sur les machines GitHub. Les tests ciblent notamment l’ordre, l’isolation entre utilisateurs, les doublons et la révocation. La migration 004_book.sql est qualifiée uniquement dans cet environnement.
- L’APK téléchargeable reste une démonstration locale. L’interface connectée utilise une configuration éphémère dans la tâche de recette. Aucun déploiement permanent.

### Reste à faire pour la validation intégrale

Le registre recense 142 parcours et 314 surfaces. Ce sont des objectifs de couverture. Les groupes ci-dessous incluent des fonctions partielles et des validations encore à produire. Les résultats automatisés ne prouvent pas chaque variante par rôle ou chaque écran.

| Parcours | Domaine | Réserve à fermer |
|---|---|---|
| P001–P023 | Commandes et colis | Qualifier les droits par agence, les services, tarifs, taxes, acceptations et contrats. Réserver un créneau réel et gérer collecte, messagerie, fret, transit et retours. |
| P024–P046 | Flotte et affectations | Contrôler disponibilité, capacité, documents, maintenance et carburant. Empêcher les doubles affectations de véhicule et de conducteur. |
| P047–P065 | Exécution et suivi | Vérifier prises en charge, scans, preuves de livraison, livraisons partielles, incidents et suivi avec consentement et reprise hors ligne. |
| P066–P081 | International | Qualifier dossiers multimodaux, corridors, transit, documents douaniers et pièces par étape. Tester les contraintes de froid et de stockage pertinentes. |
| P082–P117 | Gestion et intégrations | Rapprocher frais, encaissements et preuves, gérer les partenaires et documents, qualifier conflits, cache privé, indicateurs, intégrations et My NAXA. |
| P118–P129 | Voyageurs et vente | Partager l’inventaire entre clients et guichets, verrouiller les sièges avec expiration serveur, tester les réservations concurrentes, les classes, l’accessibilité et le paiement vérifié avant émission du billet signé. |
| P130–P142 | Embarquement et clôture | Contrôler le QR et l’embarquement unique, les bagages, le manifeste, les reports, annulations, remboursements, réclamations et la réconciliation de fin de voyage. |

### Critères transversaux de sortie

1. Relier chaque parcours et surface à une preuve sur le même candidat. Contrôler rôle autorisé et refusé, site, saisie, relecture, absence de doublon, erreur, conflit et retour.
2. Vérifier les filtres par interactions réelles, puis comparer les captures et mouvements aux références du dépôt et du stockage. Couvrir langues, mode sombre, texte agrandi, TalkBack, rotation, retour prédictif et mouvement réduit.
3. Tester plusieurs appareils et comptes concurrents, coupure réseau, arrêt complet et redémarrage, révocation pendant un envoi et restauration. La file des brouillons et le journal métier ont des mécanismes différents. Vérifier la reprise du journal hors de son écran.
4. Préparer les migrations et la restauration permanentes, les contrôles métier et le suivi d’exploitation. Qualifier la signature, l’installation et la mise à jour sur téléphone physique avant diffusion. Conserver les recettes sur GitHub Actions et Supabase isolé jusqu’à instruction contraire.

Les bilans précédents restent ci-dessous pour la traçabilité. Leurs réserves de transmission du journal sont partiellement levées par la campagne ci-dessus.

## Historique BULK 10 · Départs routiers

[Branche work/naxa-logistics](https://github.com/kenzimayaka-glitch/NAXA/tree/work/naxa-logistics) · [candidat 0.10 68c14db0](https://github.com/kenzimayaka-glitch/NAXA/commit/68c14db02704b8b775da5399725cceb4cf5f01ab) · [continuité précédente](https://github.com/kenzimayaka-glitch/NAXA/commit/5208473b22ddc9814f6fa4ef3ed6e40b6a3871f4). Le commit documentaire suivant conserve le code testé.

### Fonctions ajoutées

Depuis l’accueil ou le tiroir, ouvrir « Départs routiers ». Créer un dossier par « Départ », vérifier les valeurs calculées puis enregistrer localement. Rechercher le dossier, ouvrir sa fiche et toucher une ligne pour lire ses valeurs. Plan de sièges local. Aucun verrou serveur, billet ou encaissement.

| Opération | Données |
|---|---|
| Départ | Origine, Destination, Date AAAA-MM-JJ, Heure HH:mm, Véhicule, Places, Tarif XAF |
| Places | Sièges, Référence groupe, Nombre de voyageurs |
| Libérer | Référence groupe, Motif |
| Annuler | Motif du retrait |

Les références P120–P125 indiquent la partie du registre abordée. Ces opérations ne constituent pas des parcours intégralement qualifiés. Les données de ce module utilisent un fichier chiffré séparé pour la démonstration et pour chaque espace connecté. La déconnexion avec effacement supprime aussi ce journal local.

### Preuves et réserves

[GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51700697176) · [APK de démonstration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51700697176/artifacts/17814727664) · [Rapport Android 15](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51700697176/artifacts/17814553230). Les trois tâches ont réussi. Cinq tests unitaires supplémentaires couvrent l’enchaînement, un cas invalide, une référence absente, le rejeu et le résumé. Le neuvième test instrumenté ouvre le module depuis l’accueil, consulte une fiche préremplie et compare le résumé au journal relu. La saisie de chaque formulaire et les animations ne sont pas intégralement testées.

Le plan limite les sélections locales à 80 places et détecte les doublons sur le même départ. Restent les classes et places adaptées, la vérification de l’équipage, les conflits horaires, les verrous concurrents avec expiration serveur, le paiement et le billet signé.

Le journal ajouté en BULK 10 ne passe pas par la file serveur des brouillons antérieurs. Ajouter les habilitations, les contrôles de version et les accusés serveur propres au module avant usage partagé. Garder les instances de recette isolées sur GitHub Actions. Vérifier le geste de retour, les listes, l’historique dépliable et les mouvements sur appareil, avec les références vidéo du dépôt et du stockage citées plus bas. Conserver les réserves non fermées des lots précédents, notamment la couverture du registre, les langues, les essais physiques et la production.

## Historique BULK 9

Branche [work/naxa-logistics](https://github.com/kenzimayaka-glitch/NAXA/tree/work/naxa-logistics) · [candidat Android 0.9 74bf9477](https://github.com/kenzimayaka-glitch/NAXA/commit/74bf9477fdde04393ccb286fb9a20488c766cd46) · [base documentaire 9743d374](https://github.com/kenzimayaka-glitch/NAXA/commit/9743d374238beabe75a45db427d7ccac0e88a681). La mise à jour documentaire suit le code testé. Vérifier ces deux références à la reprise.

[Campagne GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697961481) · [APK local de démonstration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697961481/artifacts/17813804280) · [Rapport des huit tests instrumentés Android 15](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697961481/artifacts/17814442374). Les trois tâches ont réussi sur le candidat. Le fichier de configuration de la connexion est généré uniquement sur la machine de recette Android, séparément du paquet distribué.

### Session et données

La migration database/003_session.sql vérifie le droit d’écriture du compte sur le site de recette avant l’ouverture de l’espace. La recette serveur vérifie également le refus après révocation. La session est en mémoire côté interface. La file de travail conserve les données nécessaires chiffrées par compte et site. Les anciens brouillons du mode local ne sont pas attribués au compte.

Le test Compose ouvre une session par e-mail et mot de passe, charge un brouillon préparé dans l’espace privé, attend la confirmation de WorkManager, ferme la session après confirmation explicite et relit les données locales. Il vérifie que la copie du dossier et les accusés privés ont disparu, et que les brouillons de démonstration sont inchangés. La déconnexion demande aussi la révocation distante de la session courante sans garantir son succès en cas de coupure.

### Réserves actuelles

- Recalculer le tarif autorisé côté serveur, vérifier la disponibilité du véhicule et l’affectation exclusive. Aucun devis émis, aucun enlèvement ni billet confirmé.
- La vérification de site porte sur le droit d’écriture des brouillons. Compléter la matrice des rôles métier, le changement de site, l’expiration en cours d’utilisation et les conflits entre opérateurs.
- Qualifier la coupure réseau réelle, le redémarrage du téléphone, la fermeture avec travail en cours et le renouvellement des jetons. L’effacement volontaire peut supprimer des modifications non transmises.
- Conserver le cahier des charges, le prompt maître, les vidéos du dépôt et l’audit du stockage référencés plus bas. Restent les parcours non couverts, les captures par état, la comparaison des mouvements, TalkBack et les langues. Aucun déploiement permanent.
- À la prochaine passe, privilégier les parcours métier encore ouverts. Ne pas réimporter les dossiers initiaux. Les bilans antérieurs ci-dessous sont historiques.

## Historique BULK 8

La branche work/naxa-logistics contient le candidat Android 0.8 [7fbd535e](https://github.com/kenzimayaka-glitch/NAXA/commit/7fbd535e7b82499539a6f53575dc776616437ecb). Le commit documentaire ultérieur conserve le code testé. Avant la prochaine passe, comparer la tête de branche au candidat et à sa continuité.

[GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51696070262) · [APK de débogage](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51696070262/artifacts/17812692760) · [Rapport émulateur](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51696070262/artifacts/17812489521). Compilation et tests unitaires, Supabase isolé et émulateur Android 15 réussis. Les sept tests instrumentés incluent les six scénarios de la BULK 7.

### Ce qui change

La recette utilise une session temporaire pour mettre le dossier et ses opérations liées en file. WorkManager attend une connexion réseau et exécute les envois dans l’ordre des révisions. Les sessions, les dossiers, les opérations et les accusés de cette file sont chiffrés avec des clés séparées par compte et site. Une révision inchangée déjà confirmée est ignorée. Une erreur réseau temporaire permet une reprise différée avec temporisation croissante. Un refus HTTP 401 ou 403 entraîne la suppression des données de session de cette file.

Le test vérifie un premier envoi avec opérations liées, la réouverture de la file sans renvoi, le refus d’utiliser la session sur un autre site, l’absence d’accusé visible pour un autre compte, une deuxième révision et la purge explicite. Il ne simule ni redémarrage complet de l’appareil ni perte de connectivité physique.

L’interface distingue le mode local et affiche la dernière saisie. Les contrôles de détail exposent leur état déplié ou replié aux services d’accessibilité. Le retour depuis une fiche garde l’onglet d’origine sélectionné. La revue visuelle complète et la validation TalkBack restent ouvertes.

### Limites et suite

L’application distribuée fonctionne en mode local. La recette déclenche la mise en file depuis un compte fictif. Aucun identifiant de production ne doit être intégré à l’APK. Raccorder l’ouverture et la fermeture de session à la file, isoler également les anciens brouillons de démonstration sans les attribuer automatiquement, traiter les conflits de version et vérifier l’expiration des droits, le redémarrage, le retour réseau et la purge après déconnexion. La suppression explicite des données de file ne supprime pas les brouillons de démonstration.

## Historique BULK 7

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
2. Pour les accusés persistants et le travail en arrière-plan, se reporter au bilan BULK 8 ci-dessus. Les autres critères métier restent ouverts.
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
