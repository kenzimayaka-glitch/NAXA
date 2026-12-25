# NAXA BTP · Continuité du 25 décembre 2026

## Point de reprise BULK 11 · recette bloquée

[Code Android 0.11 6462c013](https://github.com/kenzimayaka-glitch/NAXA/commit/6462c013493d3a097687973086da4b0f4e22ece8) · [campagne GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51725603151). Ce candidat n’est pas validé. Le dernier candidat qualifié reste la version 0.10 indiquée plus bas. Le commit documentaire qui suit ne modifie pas le code.

### Modifications à qualifier

- Vue de suivi avec compteurs, recherche combinée et filtres « Seuil atteint », « En transit », « Écart à vérifier ». La fiche affiche le point à traiter.
- En session de recette, le module tente de transmettre le journal à son ouverture et lors des changements. Le client contrôle les accusés et relit les lignes par dossier. La démonstration reste locale. Aucun déploiement permanent.
- Nouvelle migration database/004_book.sql et scénarios de contrôle des séquences, des renvois, de l’isolation et des droits. Le test Android prépare 6 opérations, les renvoie et tente une modification divergente. Il reste à exécuter.
- Vérifier les mouvements, le seuil et les transferts. Le crédit atomique du site destinataire reste ouvert.

### Reprise de la qualification

Les trois tâches android, supabase et recovery ont échoué avant la première étape, sans machine affectée. La relance ciblée de la compilation a rencontré le même blocage. Aucun résultat de test ni APK 0.11. La cause exacte n’a pas été confirmée. Consulter les annotations de la campagne depuis le compte Jobly. Relancer les tâches en échec sur le candidat ci-dessus lorsque GitHub Actions peut affecter une machine. Conserver Supabase sur les machines isolées. Vérifier les migrations, les tests métier, le parcours liste–fiche et les filtres sur émulateur avant de promouvoir le candidat. Les références vidéo et les réserves commerciales du lot précédent restent applicables.

## Historique BULK 10 · Stock chantier

[Branche work/naxa-btp](https://github.com/kenzimayaka-glitch/NAXA/tree/work/naxa-btp) · [candidat 0.10 52a71f10](https://github.com/kenzimayaka-glitch/NAXA/commit/52a71f1023b173715d8a2c3f92ff16f6abfcbbb7) · [continuité précédente](https://github.com/kenzimayaka-glitch/NAXA/commit/c71e387c124473c8228705bf37268526772f0e3b). Le commit documentaire suivant conserve le code testé.

### Fonctions ajoutées

Depuis l’accueil ou le tiroir, ouvrir « Stock chantier ». Créer un dossier par « Entrée », vérifier les valeurs calculées puis enregistrer localement. Rechercher le dossier, ouvrir sa fiche et toucher une ligne pour lire ses valeurs. Un dossier par site et par article. Le comptage signale un écart sans modifier le stock.

| Opération | Données |
|---|---|
| Entrée | Site, Article, Unité, Quantité, Bon de réception, Seuil de réapprovisionnement |
| Sortie | Quantité, Bon de sortie, Tâche ou zone |
| Transfert | Quantité, Site destinataire, Bon de transfert |
| Comptage | Quantité comptée, Référence inventaire |
| Arrivée | Bon de transfert, Preuve de réception |
| Réception | Quantité, Bon de réception |

Les références P044–P049 indiquent la partie du registre abordée. Ces opérations ne constituent pas des parcours intégralement qualifiés. Les données de ce module utilisent un fichier chiffré séparé pour la démonstration et pour chaque espace connecté. La déconnexion avec effacement supprime aussi ce journal local.

### Preuves et réserves

[GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51700703109) · [APK de démonstration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51700703109/artifacts/17815695164) · [Rapport Android 15](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51700703109/artifacts/17815741466). Les trois tâches ont réussi. Cinq tests unitaires supplémentaires couvrent l’enchaînement, un cas invalide, une référence absente, le rejeu et le résumé. Le neuvième test instrumenté ouvre le module depuis l’accueil, consulte une fiche préremplie et compare le résumé au journal relu. La saisie de chaque formulaire et les animations ne sont pas intégralement testées.

Le transfert réduit le disponible du site de départ. La réception enregistre la preuve locale sans créditer automatiquement le stock du site destinataire. Le comptage montre l’écart sans passer de correction. Restent les validations des écarts, la valorisation analytique et les mouvements intersites atomiques.

Le journal ajouté en BULK 10 ne passe pas par la file serveur des brouillons antérieurs. Ajouter les habilitations, les contrôles de version et les accusés serveur propres au module avant usage partagé. Garder les instances de recette isolées sur GitHub Actions. Vérifier le geste de retour, les listes, l’historique dépliable et les mouvements sur appareil, avec les références vidéo du dépôt et du stockage citées plus bas. Conserver les réserves non fermées des lots précédents, notamment la couverture du registre, les langues, les essais physiques et la production.

## Historique BULK 9

Branche [work/naxa-btp](https://github.com/kenzimayaka-glitch/NAXA/tree/work/naxa-btp) · [candidat Android 0.9 b1fb6a02](https://github.com/kenzimayaka-glitch/NAXA/commit/b1fb6a024240dea41accb5186c1b913647df1f38) · [base documentaire ebf73927](https://github.com/kenzimayaka-glitch/NAXA/commit/ebf73927ee5769662954500321a716b2ebfe8724). La mise à jour documentaire suit le code testé. Vérifier ces deux références à la reprise.

[Campagne GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697966607) · [APK local de démonstration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697966607/artifacts/17813846804) · [Rapport des huit tests instrumentés Android 15](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697966607/artifacts/17814390883). Les trois tâches ont réussi sur le candidat. Le fichier de configuration de la connexion est généré uniquement sur la machine de recette Android, séparément du paquet distribué.

### Session et données

La migration database/003_session.sql vérifie le droit d’écriture du compte sur le site de recette avant l’ouverture de l’espace. La recette serveur vérifie également le refus après révocation. La session est en mémoire côté interface. La file de travail conserve les données nécessaires chiffrées par compte et site. Les anciens brouillons du mode local ne sont pas attribués au compte.

Le test Compose ouvre une session par e-mail et mot de passe, charge un brouillon préparé dans l’espace privé, attend la confirmation de WorkManager, ferme la session après confirmation explicite et relit les données locales. Il vérifie que la copie du dossier et les accusés privés ont disparu, et que les brouillons de démonstration sont inchangés. La déconnexion demande aussi la révocation distante de la session courante sans garantir son succès en cas de coupure.

### Réserves actuelles

- Rattacher les justificatifs photo, vérifier les unités DQE et les budgets côté serveur. Séparer la saisie de l’approbation et interdire tout engagement avant validation.
- La vérification de site porte sur le droit d’écriture des brouillons. Compléter la matrice des rôles métier, le changement de site, l’expiration en cours d’utilisation et les conflits entre opérateurs.
- Qualifier la coupure réseau réelle, le redémarrage du téléphone, la fermeture avec travail en cours et le renouvellement des jetons. L’effacement volontaire peut supprimer des modifications non transmises.
- Conserver le cahier des charges, le prompt maître, les vidéos du dépôt et l’audit du stockage référencés plus bas. Restent les parcours non couverts, les captures par état, la comparaison des mouvements, TalkBack et les langues. Aucun déploiement permanent.
- À la prochaine passe, privilégier les parcours métier encore ouverts. Ne pas réimporter les dossiers initiaux. Les bilans antérieurs ci-dessous sont historiques.

## Historique BULK 8

La branche work/naxa-btp contient le candidat Android 0.8 [069204cc](https://github.com/kenzimayaka-glitch/NAXA/commit/069204cca278bf50570d1afcb8949979e3352b59). Le commit documentaire ultérieur conserve le code testé. Avant la prochaine passe, comparer la tête de branche au candidat et à sa continuité.

[GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51696061530) · [APK de débogage](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51696061530/artifacts/17812273636) · [Rapport émulateur](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51696061530/artifacts/17813960040). Compilation et tests unitaires, Supabase isolé et émulateur Android 15 réussis. Les sept tests instrumentés incluent les six scénarios de la BULK 7.

### Ce qui change

La recette utilise une session temporaire pour mettre le dossier et ses opérations liées en file. WorkManager attend une connexion réseau et exécute les envois dans l’ordre des révisions. Les sessions, les dossiers, les opérations et les accusés de cette file sont chiffrés avec des clés séparées par compte et site. Une révision inchangée déjà confirmée est ignorée. Une erreur réseau temporaire permet une reprise différée avec temporisation croissante. Un refus HTTP 401 ou 403 entraîne la suppression des données de session de cette file.

Le test vérifie un premier envoi avec opérations liées, la réouverture de la file sans renvoi, le refus d’utiliser la session sur un autre site, l’absence d’accusé visible pour un autre compte, une deuxième révision et la purge explicite. Il ne simule ni redémarrage complet de l’appareil ni perte de connectivité physique.

L’interface distingue le mode local et affiche la dernière saisie. Les contrôles de détail exposent leur état déplié ou replié aux services d’accessibilité. Le retour depuis une fiche garde l’onglet d’origine sélectionné. La revue visuelle complète et la validation TalkBack restent ouvertes.

### Limites et suite

L’application distribuée fonctionne en mode local. La recette déclenche la mise en file depuis un compte fictif. Aucun identifiant de production ne doit être intégré à l’APK. Raccorder l’ouverture et la fermeture de session à la file, isoler également les anciens brouillons de démonstration sans les attribuer automatiquement, traiter les conflits de version et vérifier l’expiration des droits, le redémarrage, le retour réseau et la purge après déconnexion. La suppression explicite des données de file ne supprime pas les brouillons de démonstration.

## Historique BULK 7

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
2. Pour les accusés persistants et le travail en arrière-plan, se reporter au bilan BULK 8 ci-dessus. Les autres critères métier restent ouverts.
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
