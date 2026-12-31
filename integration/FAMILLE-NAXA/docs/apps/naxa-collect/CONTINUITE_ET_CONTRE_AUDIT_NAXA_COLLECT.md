# NAXA Collect — continuité et contre-audit

## 31/12/2026 — 18h39 Yaoundé · APK Collect 0.48 signé et déposé

**🟢 Compilation Release connectée et signature officielle vérifiées.** Candidat Android `2e0bb47104b07895f3d6356b7b759dc222f9049b`, arbre produit `efe51aff445d20ed9f62c918806edb27699b9c43`. Les 136 blobs Android de construction ont été relus et vérifiés par leurs SHA Git, puis une nouvelle archive d'entrée de 1 540 864 octets, SHA-256 `b2ea25854d14a22ced73b0f56353c7cad27dd2e572cea28f4c83191819558506`, transférée sous enveloppe chiffrée. Aucun changement des sources.

- [Compilation Jobly 53008795321](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/53008795321/job/164133213092) : empreinte historique du profil confirmée ; les quatre paramètres JOIN/NOTICE figurent dans les DEX.
- [Signature Jobly 53009947511](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/53009947511/job/164136978448) : paquet `cm.naxa.collect`, version 0.48/code 48 ; certificat historique SHA-256 `edd24d6f2d638d471cfee2d303810985ee42581c2c7996307940a766850a1f9b`.
- Fichier `NAXA Collect-0.48-code48.apk`, 11 734 842 octets, SHA-256 `e7e1634e17694fc6e3730e657ad358833b42e8909bea16fbbe6874aa5ed0c425`. Dépôt privé dans le dossier individuel NAXA Collect ; taille, empreinte et partage relus. L'ancien run attendant l'archive invalidée ne constitue pas le build livré.
- Recettes réseau/terminal, mise à niveau et FCM distincts du raccordement JOIN/NOTICE ; le profil Firebase exact n'est pas injecté dans ce build. Aucune qualification physique ou homologation commerciale exhaustive déduite de la signature.


## 31/12/2026 — 18h17 Yaoundé · Profil JOIN/NOTICE rétabli

**🟢 Configuration de compilation : 4/4 paramètres présents sur Jobly.** Les deux hôtes étaient déjà enregistrés. Les deux clés **publiques** RSA 3072 au format DER/SPKI ont été retrouvées dans la preuve de la [vérification indépendante du déploiement officiel](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/52815208724/job/163487354233), validées syntaxiquement et cryptographiquement, puis enregistrées dans les secrets du dépôt Jobly `NAXA` sous les noms `NAXA_COLLECT_JOIN_SPKI` et `NAXA_COLLECT_NOTICE_SPKI`. Les quatre noms JOIN/NOTICE ont été relus dans la liste des paramètres immédiatement après l'écriture.

- Empreinte SHA-256 du profil historique canonique reconstitué : `46f405d73112a97bce07e191faafbdc825c86ab641632128df6146bebf01e498`, correspondance exacte.
- Les clés sont distinctes ; aucune clé privée n'a été exportée, remplacée ou générée. Aucun changement Cloudflare, Supabase, Audrey ni code Android.
- Le contrôle 0/4 antérieur décrit le run précédent, pas l'état de configuration actuel. Le contrôle CI sur les quatre valeurs enregistrées et la compilation connectée restent à exécuter sur la source `2e0bb47104b07895f3d6356b7b759dc222f9049b` (0.48/code48) via le [workflow de reprise](https://github.com/kenzimayaka-glitch/NAXA/actions/workflows/collect-048-profile-check.yml). Aucun APK de production code48 signé ni livré à ce stade. La recette sur terminal et les droits institutionnels restent distincts.


## 31/12/2026 — Audit Android 0.48, code 48

**Livraison de production bloquée avant Gradle.** Le [contrôle du profil](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/53004393710) a trouvé 0 paramètre sur 4 dans le contexte de production. Le job de compilation a été ignoré. Le [lot de qualification](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/52983731145) avait compilé hors raccordement. Il ne constitue pas un APK de production.

### Constats vérifiables

- Le [contrôle historique de la 0.37](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/52652006857) indiquait déjà 0 sur 4. Le [contrat de préparation](https://github.com/kenzimayaka-glitch/NAXA-Android-Recette/blob/qualification/naxa-collect-036-p093-fcb07f31/collect/0.36-36/points-prives/WRANGLER.md) décrit deux hôtes et deux clés publiques de vérification. Les modèles de revue retrouvés ne fournissent pas de profil approuvé pour la 0.48.
- Le [contrôle du service privé](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/52815208724/job/163487354233) rapporte un refus HTTP 403 pour JOIN et NOTICE avec annuaire vide. La réussite du test de refus ne valide ni une adhésion autorisée ni la réception d’une notification.
- La branche `transfer-naxa-collect-52983731145` contient trois fragments chiffrés pour le destinataire éphémère de cette exécution. Le circuit supprime sa clé de réception. Une nouvelle exécution requiert un nouvel envoi depuis le lot original. Aucun lot source 48 réutilisable en clair n’a été identifié dans les emplacements consultés.

### Circuit corrigé et reprise

1. Obtenir les deux noms d’hôtes approuvés et les exports publics JOIN et NOTICE du coffre officiel. Dans l’environnement GitHub `production`, renseigner `NAXA_COLLECT_JOIN_HOST`, `NAXA_COLLECT_JOIN_SPKI`, `NAXA_COLLECT_NOTICE_HOST` et `NAXA_COLLECT_NOTICE_SPKI`. Utiliser les noms DNS seuls et les clés publiques RSA distinctes au format SPKI DER encodé en Base64. Vérifier leur provenance indépendamment du contrôle de format. Aucune clé privée dans le lot Android.
2. Retrouver l’archive source 48 de 1 556 199 octets, SHA-256 `d6a045a72b946d555c8e113596e1e6494d3e27a3eaa57042f1b94d70821b58ee`. Lancer le [workflow protégé](https://github.com/kenzimayaka-glitch/NAXA/actions/workflows/collect-048-profile-check.yml) sur `main` et transmettre le lot au nouveau destinataire du run via le circuit de transfert existant.
3. Le workflow transmet les quatre paramètres à Gradle et vérifie leur présence dans le DEX. Les contrôles de format et de présence ont été exercés sur des données synthétiques. Le chemin de compilation avec profil réel reste à valider.
4. Contrôler le paquet `cm.naxa.collect`, le code 48 et la version 0.48. Tester sur appareil l’adhésion autorisée, la notification destinée au bon membre et le refus après révocation avant diffusion.

## Étude documentaire du 24/12/2026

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


## Livraison Android — point de reprise du 31/12/2026 à 19h04 WAT

- 🟢 APK Release signé avec le certificat officiel et sauvegardé : NAXA Collect — 0.48 code48 ; 11734842 octets | SHA-256 e7e1634e17694fc6e3730e657ad358833b42e8909bea16fbbe6874aa5ed0c425
- SHA-256 APK : `e7e1634e17694fc6e3730e657ad358833b42e8909bea16fbbe6874aa5ed0c425`
- Certificat SHA-256 : `edd24d6f2d638d471cfee2d303810985ee42581c2c7996307940a766850a1f9b`
- Source : 2e0bb47104b07895f3d6356b7b759dc222f9049b ; profil JOIN/NOTICE 4/4 intégré, FCM et recette réseau distinctes.
- Build https://github.com/kenzimayaka-glitch/NAXA/actions/runs/53008795321 ; signature https://github.com/kenzimayaka-glitch/NAXA/actions/runs/53009947511
- Stockage : dossier individuel **NAXA Collect** sous NAXA – APK commerciaux, accès privé.

La livraison d’un APK signé n’est pas une preuve d’homologation fonctionnelle intégrale, de test physique ou de mise en production des réserves restantes. Préserver les acquis, les versions et les identités historiques ; ne pas répéter un contrôle vert sans régression constatée. Les statuts métier/UI/UX ci-dessus restent distincts de la livraison du binaire.
