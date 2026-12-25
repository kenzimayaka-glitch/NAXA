# NAXA Collect · Continuité du 25 décembre 2026

## Reprise BULK 11 · qualification sur GitHub Actions

Le [candidat Android 0.11 405ffeba](https://github.com/kenzimayaka-glitch/NAXA/commit/405ffeba4b768dd00c0c2e632b9b63933e3fc3ac) a été relancé sans changement de code. Les trois tâches ont réussi après le blocage initial avant démarrage. Le commit de continuité qui suit ne change pas le candidat.

[Campagne GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51725605721) · [Archive de débogage](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51725605721/artifacts/17826240367) · [Rapport Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51725605721/artifacts/17824584899). Les artefacts peuvent expirer.

### Ce que les preuves couvrent

- Compilation et tests unitaires Android. Les trois filtres intégrés sont « RDV à traiter », « Promesses », « Revue humaine ».
- Dix tests instrumentés sous Android 15, dont la session isolée, la reprise, la navigation vers une fiche et le journal métier. Le scénario de synchronisation construit 4 opérations par code, les transmet, les relit, les rejoue puis vérifie le refus d’une modification divergente.
- Supabase temporaire sur les machines GitHub. Les tests ciblent notamment l’ordre, l’isolation entre utilisateurs, les doublons et la révocation. La migration 004_book.sql est qualifiée uniquement dans cet environnement.
- L’APK téléchargeable reste une démonstration locale. L’interface connectée utilise une configuration éphémère dans la tâche de recette. Aucun déploiement permanent.

### Reste à faire pour la validation intégrale

Le registre recense 99 parcours et 181 surfaces. Ce sont des objectifs de couverture. Les groupes ci-dessous incluent des fonctions partielles et des validations encore à produire. Les résultats automatisés ne prouvent pas chaque variante par rôle ou chaque écran.

| Parcours | Domaine | Réserve à fermer |
|---|---|---|
| P001–P018 | Institution, agents et clients | Vérifier les habilitations par institution, agence et tournée, le contrôle d’identité client, les consentements et les doublons. |
| P019–P039 | Épargne et crédit | Versionner les produits et plafonds, qualifier les comptes et échéanciers, séparer instruction, décision humaine, déblocage et remboursement. |
| P040–P059 | Collecte terrain | Relier tournées, visites et carnet journalier. Vérifier les références espèces et Mobile Money, la preuve de versement, les doublons et les reçus avant confirmation. |
| P060–P068 | Caisse | Contrôler fonds d’ouverture, plafonds hors ligne, remise à double contrôle, écarts et clôture provisoire ou définitive. |
| P069–P073 | Recouvrement | Vérifier le consentement avant rappel, transmettre la revue au superviseur et ne clore que sur règlement vérifié. Une promesse ne vaut pas paiement. |
| P074–P089 | Comptabilité, conformité et clients | Valider le mapping PCEMF, les exports, la piste d’audit, les contrôles KYC/LBC, le portefeuille à risque et les preuves visibles par le client. |
| P090–P099 | Intégrations et administration | Tester les échanges avec le système central, résoudre les conflits financiers avec supervision et qualifier My NAXA. |

### Critères transversaux de sortie

1. Relier chaque parcours et surface à une preuve sur le même candidat. Contrôler rôle autorisé et refusé, site, saisie, relecture, absence de doublon, erreur, conflit et retour.
2. Vérifier les filtres par interactions réelles, puis comparer les captures et mouvements aux références du dépôt et du stockage. Couvrir langues, mode sombre, texte agrandi, TalkBack, rotation, retour prédictif et mouvement réduit.
3. Tester plusieurs appareils et comptes concurrents, coupure réseau, arrêt complet et redémarrage, révocation pendant un envoi et restauration. La file des brouillons et le journal métier ont des mécanismes différents. Vérifier la reprise du journal hors de son écran.
4. Préparer les migrations et la restauration permanentes, les contrôles métier et le suivi d’exploitation. Qualifier la signature, l’installation et la mise à jour sur téléphone physique avant diffusion. Conserver les recettes sur GitHub Actions et Supabase isolé jusqu’à instruction contraire.

Les bilans précédents restent ci-dessous pour la traçabilité. Leurs réserves de transmission du journal sont partiellement levées par la campagne ci-dessus.

## Historique BULK 10 · Suivi amiable

[Branche work/naxa-collect](https://github.com/kenzimayaka-glitch/NAXA/tree/work/naxa-collect) · [candidat 0.10 ca26909c](https://github.com/kenzimayaka-glitch/NAXA/commit/ca26909cb06525ece2b11b12f48ad7c22f745dee) · [continuité précédente](https://github.com/kenzimayaka-glitch/NAXA/commit/64db7b53b9cb7a874e1d4950b9d06174277fa2ad). Le commit documentaire suivant conserve le code testé.

### Fonctions ajoutées

Depuis l’accueil ou le tiroir, ouvrir « Suivi amiable ». Créer un dossier par « Entretien », vérifier les valeurs calculées puis enregistrer localement. Rechercher le dossier, ouvrir sa fiche et toucher une ligne pour lire ses valeurs. Aucun message envoyé. Une promesse ne vaut pas paiement.

| Opération | Données |
|---|---|
| Entretien | Code client, Date AAAA-MM-JJ, Issue de la visite, Canal autorisé, Prochain rendez-vous AAAA-MM-JJ |
| Promesse | Montant XAF, Échéance AAAA-MM-JJ, Rappel souhaité |
| Difficulté | Motif non sensible, Option proposée, Responsable de revue |
| Report | Nouvelle date AAAA-MM-JJ, Motif |

Les références P070–P072 indiquent la partie du registre abordée. Ces opérations ne constituent pas des parcours intégralement qualifiés. Les données de ce module utilisent un fichier chiffré séparé pour la démonstration et pour chaque espace connecté. La déconnexion avec effacement supprime aussi ce journal local.

### Preuves et réserves

[GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51701922744) · [APK de démonstration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51701922744/artifacts/17815961265) · [Rapport Android 15](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51701922744/artifacts/17815841536). Les trois tâches ont réussi. Cinq tests unitaires supplémentaires couvrent l’enchaînement, un cas invalide, une référence absente, le rejeu et le résumé. Le neuvième test instrumenté ouvre le module depuis l’accueil, consulte une fiche préremplie et compare le résumé au journal relu. La saisie de chaque formulaire et les animations ne sont pas intégralement testées.

Le canal et le souhait de rappel sont déclaratifs. Aucun message ni rappel automatique. Une promesse ne solde rien. La revue humaine reste à transmettre au superviseur, avec vérification du consentement et de l’affectation.

Le journal ajouté en BULK 10 ne passe pas par la file serveur des brouillons antérieurs. Ajouter les habilitations, les contrôles de version et les accusés serveur propres au module avant usage partagé. Garder les instances de recette isolées sur GitHub Actions. Vérifier le geste de retour, les listes, l’historique dépliable et les mouvements sur appareil, avec les références vidéo du dépôt et du stockage citées plus bas. Conserver les réserves non fermées des lots précédents, notamment la couverture du registre, les langues, les essais physiques et la production.

## Historique BULK 9

Branche [work/naxa-collect](https://github.com/kenzimayaka-glitch/NAXA/tree/work/naxa-collect) · [candidat Android 0.9 f470e723](https://github.com/kenzimayaka-glitch/NAXA/commit/f470e7237f34515b07257fad33d9734620ec14d8) · [base documentaire b6383412](https://github.com/kenzimayaka-glitch/NAXA/commit/b63834128a9ccc4e5440b5e419b7401ae298f4ab). La mise à jour documentaire suit le code testé. Vérifier ces deux références à la reprise.

[Campagne GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697963884) · [APK local de démonstration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697963884/artifacts/17812959058) · [Rapport des huit tests instrumentés Android 15](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697963884/artifacts/17813983530). Les trois tâches ont réussi sur le candidat. Le fichier de configuration de la connexion est généré uniquement sur la machine de recette Android, séparément du paquet distribué.

### Session et données

La migration database/003_session.sql vérifie le droit d’écriture du compte sur le site de recette avant l’ouverture de l’espace. La recette serveur vérifie également le refus après révocation. La session est en mémoire côté interface. La file de travail conserve les données nécessaires chiffrées par compte et site. Les anciens brouillons du mode local ne sont pas attribués au compte.

Le test Compose ouvre une session par e-mail et mot de passe, charge un brouillon préparé dans l’espace privé, attend la confirmation de WorkManager, ferme la session après confirmation explicite et relit les données locales. Il vérifie que la copie du dossier et les accusés privés ont disparu, et que les brouillons de démonstration sont inchangés. La déconnexion demande aussi la révocation distante de la session courante sans garantir son succès en cas de coupure.

### Réserves actuelles

- Le bilan de tournée reste provisoire. Vérifier plafond, session de caisse, droits du superviseur, affectation et traitement des écarts avant tout reçu ou encaissement.
- La vérification de site porte sur le droit d’écriture des brouillons. Compléter la matrice des rôles métier, le changement de site, l’expiration en cours d’utilisation et les conflits entre opérateurs.
- Qualifier la coupure réseau réelle, le redémarrage du téléphone, la fermeture avec travail en cours et le renouvellement des jetons. L’effacement volontaire peut supprimer des modifications non transmises.
- Conserver le cahier des charges, le prompt maître, les vidéos du dépôt et l’audit du stockage référencés plus bas. Restent les parcours non couverts, les captures par état, la comparaison des mouvements, TalkBack et les langues. Aucun déploiement permanent.
- À la prochaine passe, privilégier les parcours métier encore ouverts. Ne pas réimporter les dossiers initiaux. Les bilans antérieurs ci-dessous sont historiques.

## Historique BULK 8

La branche work/naxa-collect contient le candidat Android 0.8 [f52486d9](https://github.com/kenzimayaka-glitch/NAXA/commit/f52486d942fdc6831fd51468d332f59a04edca6d). Le commit documentaire ultérieur conserve le code testé. Avant la prochaine passe, comparer la tête de branche au candidat et à sa continuité.

[GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51696066687) · [APK de débogage](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51696066687/artifacts/17813915062) · [Rapport émulateur](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51696066687/artifacts/17812578287). Compilation et tests unitaires, Supabase isolé et émulateur Android 15 réussis. Les sept tests instrumentés incluent les six scénarios de la BULK 7.

### Ce qui change

La recette utilise une session temporaire pour mettre le dossier et ses opérations liées en file. WorkManager attend une connexion réseau et exécute les envois dans l’ordre des révisions. Les sessions, les dossiers, les opérations et les accusés de cette file sont chiffrés avec des clés séparées par compte et site. Une révision inchangée déjà confirmée est ignorée. Une erreur réseau temporaire permet une reprise différée avec temporisation croissante. Un refus HTTP 401 ou 403 entraîne la suppression des données de session de cette file.

Le test vérifie un premier envoi avec opérations liées, la réouverture de la file sans renvoi, le refus d’utiliser la session sur un autre site, l’absence d’accusé visible pour un autre compte, une deuxième révision et la purge explicite. Il ne simule ni redémarrage complet de l’appareil ni perte de connectivité physique.

L’interface distingue le mode local et affiche la dernière saisie. Les contrôles de détail exposent leur état déplié ou replié aux services d’accessibilité. Le retour depuis une fiche garde l’onglet d’origine sélectionné. La revue visuelle complète et la validation TalkBack restent ouvertes.

### Limites et suite

L’application distribuée fonctionne en mode local. La recette déclenche la mise en file depuis un compte fictif. Aucun identifiant de production ne doit être intégré à l’APK. Raccorder l’ouverture et la fermeture de session à la file, isoler également les anciens brouillons de démonstration sans les attribuer automatiquement, traiter les conflits de version et vérifier l’expiration des droits, le redémarrage, le retour réseau et la purge après déconnexion. La suppression explicite des données de file ne supprime pas les brouillons de démonstration.

## Historique BULK 7

Branche [work/naxa-collect](https://github.com/kenzimayaka-glitch/NAXA/tree/work/naxa-collect). Le candidat Android 0.7 [dc15e001](https://github.com/kenzimayaka-glitch/NAXA/commit/dc15e0011da88262af1bb6efe24c2259b3da3814) prolonge le candidat 0.6 [28901dd2](https://github.com/kenzimayaka-glitch/NAXA/commit/28901dd24f80ee636e87d04affed33d7d11cd129). Le commit de continuité qui suit ne change pas le code. Vérifier la tête de branche avant toute reprise.

[Campagne GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693912567) · [Archive APK de débogage](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693912567/artifacts/17812776226) · [Rapport Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693912567/artifacts/17812229514). Les trois tâches ont réussi. Six tests instrumentés ont été exécutés sous Android 15. Les artefacts GitHub ont une durée de conservation limitée.

## Acquis et limites de preuve

| Lot | Fonction vérifiée ou livrée | Limite |
| --- | --- | --- |
| 1–2 | P042 · Visite avec motif et issue déclarée. Correction et historique chiffrés. | Brouillons de test. |
| 3–4 | P043 · Report de visite après absence ou refus. Recherche et récapitulatif local. | Fonctions partielles, sans décision métier distante. |
| 5–6 | P045, P058 et P092. File locale, contrôle du site, relecture de la source après reconnexion. | Identité et données éphémères sur les machines GitHub Actions. |
| 7 | Envoi des versions liées avec référence à la révision exacte du parent, retour serveur contrôlé, détail dépliable dans la file. | L’envoi est déclenché par le test instrumenté. Aucun serveur permanent dans l’APK. |

Les scripts database/001_drafts.sql et database/002_links.sql sont appliqués dans cet ordre en recette isolée. Les contrôles couvrent le rejet des doublons divergents, des versions manquantes, des nouvelles opérations sur parent dépassé et de l’accès hors périmètre. Un rejeu identique conserve le premier résultat. Le test de perte de réponse injecte une erreur après écriture. La reprise est bornée à trois essais pour les erreurs d’entrée-sortie et HTTP 502–504. Les refus métier ne sont pas relancés automatiquement.

## Réserves à reprendre

1. Le bilan de tournée reste provisoire. Vérifier plafond, session de caisse, droits du superviseur, affectation et traitement des écarts avant tout reçu ou encaissement.
2. Pour les accusés persistants et le travail en arrière-plan, se reporter au bilan BULK 8 ci-dessus. Les autres critères métier restent ouverts.
3. Le registre contient 99 parcours et 181 surfaces. Les identifiants mentionnés ci-dessus indiquent les fonctions abordées. La couverture complète par rôle, langue et état reste à établir. Ne pas déduire de pourcentage des tests techniques.
4. Conserver le cahier des charges et le prompt maître du dossier. Le détail dépliable reprend la logique liste–fiche des [vidéos de suivi et réservation](https://github.com/kenzimayaka-glitch/NAXA/tree/3cf18bda507d8229397532bb5f973796f32a9c65/VIDEOS). Voir aussi [l’audit des références stockées](https://github.com/kenzimayaka-glitch/NAXA/blob/3cf18bda507d8229397532bb5f973796f32a9c65/docs/apps/naxa-tv/AUDIT_UI_UX_CANALPLUS_NAXA_TV_2026-12-24.md). Restent la comparaison visuelle sur appareil, TalkBack, le retour prédictif annulé, les modes de mouvement et la localisation.
5. Aucun déploiement commercial. Utiliser uniquement GitHub Actions pour les recettes et conserver les instances temporaires isolées.

---

## Archive du cadrage initial du 24 décembre

Ce qui suit décrit la situation avant développement.

# NAXA COLLECT — continuité et contre-audit documentaire (24/12/2026)
**Aucun code, déploiement, CI, appareil, données réelles, approbation de prêt, paiement ou contact client.** 99 parcours, 181 surfaces logiques distinctes (pages/feuilles/racines selon rôle) et 13 familles en proposition. Vérification structurelle exécutée : 99 IDs P001–P099 uniques; 181 S001–S181 uniques, zéro liaison P→S inexistante, zéro surface orpheline, champs TSV homogènes (9 parcours et 10 surfaces). Pas 181 pages codées ni 99 scénarios exécutés. La matrice règle le périmètre de conception ; une nouvelle exigence après validation versionne CDC et prompt, conserve les identifiants existants et documente la différence. 
## Contre-audit
1. Benchmark approfondi : Opes, Blucash, Telios, ndakti, Musoni (ACEP Cameroun), Oradian Edge/SEAP Nigeria, Temenos Enda Tunisie, Mifos, Craft Ujjivan et Mambu (10 offres) documentées par éditeurs ; aucune feature non documentée décrétée manquante. Comparaison 11 axes, aucun prix public comparable vérifié ni test de démo connecté. 
2. Risque réglementation : CEMAC 01/17 + 04/18 + PCEMF et loi données personnelles Cameroun 2024/017 références officielles. Conception SaaS EMF agréée, aucun NAXA dépositaire ni prêteur ni PSP, politiques catégorie/agrément à évaluer; pas de déclaration conformité. Droit protection consommateur et LBC applicabilité exacte à confirmer. 
3. Risque modèle core : overlay terrain A et extension institution B explicitement décrits; C core autonome optionnel et bloqué avant cadre et autorité unique. Source institutionnelle uniquement; pas généralisation DSF NAXA+ au PCEMF.
4. Risque preuve : caisse constatée, remise, crédit effectif séparés; MM déclaratif non preuve; rejet/rejeu après réponse perdue et correction compensatrice prévus. Recettes numériques restent futures, besoin pilote institutionnel pour preuve vraie.
5. Risque terrain : scope agent, offline provisoire et TTL, révocation, aucun suivi continu, retrait/décaissement/approbation off-line interdits; retour à agence et rapprochement prévus. 
6. Risque client : accès individuel, reçu QR opaque/version et confidentialité, droits/reclamation, relance suspendue litige, pas de honte/pression. 
7. Risque MTN/Orange : aucun secret opérateur, aucun appel API opérateur inventé, aucun paiement. 
8. Risque UI : cinq onglets par espace, central mis en avant, registre d'interfaces lié, labels métier et état confirmé vs attente, FR/EN, 3+5 palette proposée, mode sombre, predictive back et UNSLOP. Références vidéo auditées dans TV, rapport relu uniquement; pas nouvelle inspection vidéo revendiquée. 
9. Risque mises à jour : politique commune version poids ajouts notification et installation explicite, scope/queue préservés. 
10. Gouvernance : My NAXA six rôles inchangés, contrôle d'exploitation, support minimal, aucune transaction EMF et pas nouveau rôle. 
## Prochaine passe
- Arbitrage Mayak de proposition commerciale, identité/charte et étendue A+B; sources du core institutionnel, protocole reçu offline et cash, catégorie, approbations et exigences PCEMF/AML/data validées par partenaire compétent; accord de coût zéro et pilotage QA. 
- Figer avec une institution et données synthétiques seulement. Audit technique des composants déjà qualifiés (pas de rework sur les autres apps), inventorier interfaces de lecture/écriture et preuve réelle. Séparer terminal matériel/imprimante et intégration officielle. Si code explicitement autorisé : candidat cumulatif, droits/recettes en parallèle, corriger puis relancer tout échec, pas fusion/deploiement production. 
- Aucun nouveau périmètre réglementé ne doit être construit comme activé; mécanisme prêt pour qualification mais bloqué par défaut, ne pas afficher "conforme COBAC", "zéro fraude", "paiement confirmé" sur hypothèse. 


### 24/12/2026 — Proposition de logo générée [P]
Le fichier [naxa-collect-logo.png](./naxa-collect-logo.png), PNG RGBA 1312 × 1199 (blob `0e6b3e94f90c1ce5a0031f0b1e1541f12964428d`), est la **proposition visuelle candidate**. C bicolore autour d'un reçu, identifiants visuels de collecte. Contrôle visuel effectué sur fond blanc, texte et symbole lisibles. L'identité, le slogan et la charte restent à faire valider par Mayak ; le PNG n'est pas un SVG vectoriel et ne constitue pas un jeu de ressources de production complet. Prévoir après validation des déclinaisons sombre, monogramme adaptatif Android, monochrome et signature horizontale à géométrie cohérente. Aucun code, changement de données ni déploiement.
