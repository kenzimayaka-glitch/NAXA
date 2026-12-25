# NAXA Collect · Continuité du 25 décembre 2026

## Point de reprise BULK 7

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
2. Relier la session Android à un site autorisé et cloisonner les données locales par utilisateur. Persister les accusés et programmer la reprise au retour du réseau, y compris après arrêt du processus. Prévoir une résolution explicite des conflits et la purge après révocation.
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
