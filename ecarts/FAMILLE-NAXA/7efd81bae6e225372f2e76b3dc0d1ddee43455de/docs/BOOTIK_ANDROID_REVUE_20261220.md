# BootiK Android · revue du 20 décembre 2026

## Périmètre et provenance

Base de travail `3258f234`, branche Firebase du 17 décembre. [Recette isolée des notifications](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50077486028). Elle ne certifie pas le rendu Android. La campagne connectée [06e5e08](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/49663912072) constitue un historique, pas une validation de la nouvelle interface. La branche diverge de main. Aucune fusion globale des deux historiques.

[Prompt et références sur main au relevé](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/tree/9798e8c819345af22bb5b9a5122118876c145889). Le dossier commun manque dans la base pilote. [Échantillonnage des douze clips](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50688389467) à dix images par clip. Les plages sont approximatives. Les observations portent sur les images successives, sans mesure de courbe ou de durée native.

| Référence | Passage observé | Choix pour BootiK |
|---|---|---|
| Clic Droit, 10 animations | 13–26 s, champ de recherche, menu issu du bouton puis squelette | Ancrer les options au bouton. Réserver le squelette aux données attendues. |
| Code & Chill, 4 Boxes | 1–5 s, cases remplies puis regroupées en cercle | Conserver le champ PIN et le contrôle existant. Une animation ne peut signaler seule la réussite. |
| Code & Chill, Liquid Login | 0–4 s, vague bleue et alternance latérale du formulaire | Garder les champs immobiles lorsque le clavier est ouvert. |
| Code & Chill, Delete Button | 2–8 s, le texte du bouton se rétracte vers la corbeille | Écarter cet effet de la caisse pour laisser le libellé de retrait lisible. |
| DailyFlutterUI, Dark Mode | 5–17 s, alternance clair et noir sur le même contenu | Conserver la sélection et les surfaces distinctes. Vérification dynamique encore nécessaire. |
| DailyFlutterUI, Live Tracking | 3–18 s, la liste cède la place à une carte et à un panneau inférieur | Conserver l’ordre des arrêts et la preuve. Pas de trajet inventé. |
| Flutter Billing App | 4–18 s, action en bas, QR puis ticket imprimé | Distinguer total, reçu logiciel et impression. |
| Kree8 Studios | 2–9 s, flacon isolé puis retour dans la composition | Réserver le visuel partagé à un article réellement photographié. |
| Sabir Developer | 10–54 s, portrait en tête, sélection puis panneau de confirmation | Conserver le contexte du site pendant la consultation des bons. |
| UX/UI Brainy | 2–12 s, ajouts progressifs, action orange stable | Privilégier les unités disponibles et la lecture des quantités, sans 3D. |
| Wueprey | 2–20 s, passage du QR à la carte puis au reçu | Réserver le QR aux documents configurés. |
| Zee Palm Labs | 7–16 s, ouverture de la photo en fiche puis retour à la liste | Rétablir le défilement du catalogue. Aucun visuel fictif. |

## Navigation et rôles

Les cinq premières destinations de l’ordre autorisé composent la barre. Les autres restent au tiroir. La fonction professionnelle réordonne les destinations sans ajouter de droit. L’univers commercial seul ne confère aucun accès.

| Configuration | Onglets dans l’ordre | Motif |
|---|---|---|
| Promoteur | Accueil, Finances, Clients, Stocks, Caisse | Lecture financière avant exploitation |
| Manager sans fonction | Accueil, Caisse, Stocks, Achats, Catalogue | Opérations du site |
| Manager responsable du stock | Accueil, Stocks, Catalogue, Achats, Caisse | Disponibilité et réapprovisionnement |
| Personnel de caisse | Accueil, Caisse, Stocks, Pointage, Profil | Vente et disponibilité |
| Personnel de vente | Accueil, Stocks, Pointage, Assistance, Caisse | Ordre professionnel déjà défini dans le produit |

## Registre des effets

SegmentedControl et ExpandingSearchBar restent à qualifier sur les filtres. OriginMenu est rapproché du menu ancré. SkeletonReveal et MorphingButton restent à évaluer en chargement. LiquidHeart, SquashToggle, HoldToConfirmButton, MagneticButton et VelocityTiltSlider ne justifient aucune commande supplémentaire.

Les jauges de réception lisent les quantités des commandes et des achats. Les objectifs lisent le pourcentage calculé par le service et conservent la valeur textuelle au-delà de 100 %. La tournée dénombre seulement les preuves enregistrées. Les quantités invalides ne sont pas transformées en zéro. Les autres variantes graphiques et les cartes restent à arbitrer par source autorisée et à qualifier. La simple présence de code ne vaut pas preuve vidéo.

## 20/12/2026 · BootiK Android · CI verte, refonte ouverte

[Candidat ed945187](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/commit/ed945187f9f3116b9549862ebcf470eff1586122) sur `work/bootik-android-immersif-20261220`. [Exécution 50690386806](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50690386806/job/156416075180). 

Compilation debug avec prévisualisation B2B, 19 tests unitaires et 32 tests locaux sur émulateur API 35 réussis. Les trois scénarios HTTP sur PostgreSQL isolé incluent quatre tests Android connectés lancés séparément de la suite locale. Preuve du livreur, lecture de la pièce interne non fiscale, lecture de la copie papier déposée par la fixture, refus partiel puis BR sur la quantité acceptée. Ne pas additionner les scénarios HTTP aux tests Android comme s’ils étaient indépendants.

Changements vérifiés ou présents sur ce SHA. Cinq destinations principales filtrées selon rôle et fonction, tiroir à deux traits avec site et rôle, options verticales distinctes, défilement mémorisé par destination en session, en-tête et libellés anglais de navigation, présentation du catalogue, du panier, des bons et des approbations, jauges de réception et d’objectifs, preuves de tournée. Les tests vérifient la partition des destinations, la sélection et la conservation d’un brouillon témoin. Ils ne valident pas cinq piles persistantes après redémarrage.

[Artefact de revue à conservation limitée, trois jours](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50690386806/artifacts/17392107366). Six images et deux clips. Connexion sur surface 1080 × 1300 à 130 %, positions haute et basse, icônes système visibles en clair et sombre, retour à la position initiale observé. Le premier relevé sur 305918f4 ne montrait pas les icônes en clair et ne démontrait pas de défilement. Composants caissier sur données de test dans les deux thèmes, sans session réelle. Ces captures ne prouvent ni la couverture des autres rôles ni les transitions de travail.

**Ouvert, sans autorisation commerciale.** Restent la conception haute fidélité et la revue de chaque sous-écran, Manrope et les visuels autorisés, Navigation 3 et Predictive Back interactif, la restauration complète, la localisation des panneaux métier, les mouvements et graphiques applicables, TalkBack, la mesure des performances, les parcours hors ligne et les recettes de bout en bout restantes du registre. Ne pas classer ces tâches en essais matériels. Aucun changement Web, serveur, main ou production. Aucun APK à installer dans cette passe.

## Registre de qualification à compléter

Le périmètre de ce registre porte sur les douze destinations du sélecteur de routes. Les sous-écrans, variantes par profil et combinaisons de droits doivent être vérifiés individuellement avant clôture.

| Profil et site | Écran | État et geste | Preuve requise |
|---|---|---|---|
| Sans session | Connexion | FR, EN, FF, saisie, défilement, texte agrandi | Captures et vidéo aller-retour, contrôles de langue |
| Personnel de caisse, site A | Accueil | Ouvrir séparément les deux traits et ⋮ | Test de déclenchement et vidéo de geste, annulation et focus |
| Personnel de caisse, site A | Caisse | Panier ouvert, autre onglet, retour, double validation, ticket | Relecture caisse, reçu et stock |
| Vendeur, site A | Stocks | Recherche, changement de lot, coupure puis reprise | Identifiant unique et mouvement relu |
| Manager, site A | Catalogue | Édition, erreur, retour depuis détail | Conservation des unités et du brouillon |
| Acheteur, site A | Achats | Réception partielle puis solde | Quantités et dette relues |
| Manager, A puis B | Clients | Changement de site, crédit et fidélité | Absence de fuite de données |
| Promoteur multisite | Finances | Période, seuil, actualisation et donnée absente | Comparaison à la source et vidéo |
| Personnel, site A | Équipe | Pointage, refus de droit | Contrôles visibles et accès serveur |
| Promoteur, site A | Abonnement | Déclaration puis rapprochement | Statut relu, paiement distinct de la caisse |
| Personnel, site A | Sécurité | Verrouillage et reprise | Aucun affichage de données sans déverrouillage |
| Personnel, site A | Profil | Autre site, retour | Réinitialisation du contexte précédent |
| Personnel, site A | Assistance | Refus du consentement et fermeture | Aucun démarrage multimédia |
| Distributeur et détaillant isolés | BC, BA, BL, BR | Quantité refusée, copie signée et impression | Pièce générée et relue, accès par rôle |
| Livreur affecté | Tournées | Preuve, réactualisation, retrait du droit | Preuve liée à la commande et refus hors site |

## Fiche physique unique · ne pas exécuter avant qualification logicielle

Version installable non désignée. Aucun APK de cette passe n’est remis à Mayak. Renseigner le SHA et la signature de l’APK retenu avant essai. Prévoir un téléphone Android avec découpe et un second appareil modeste si disponible, une imprimante compatible et les profils de test autorisés.

1. Avec le profil caisse, vérifier l’heure, le réseau et la batterie en clair et sombre. Agrandir les caractères, faire défiler dans les deux sens, ouvrir et annuler le tiroir, puis ouvrir les options. Les icônes restent lisibles, les actions atteignables et le geste système disponible.
2. En caisse, utiliser le lecteur réel si configuré, activer TalkBack et vérifier l’annonce du prix, du total et du statut. Imprimer le reçu déjà relu par logiciel. Le papier correspond à la même vente, sans nouvel encaissement.
3. Avec le livreur, prendre une photo de test autorisée, joindre la preuve et vérifier le bon associé. Contrôler la copie imprimée avec la signature et le QR seulement s’ils sont configurés.
4. Vérifier la mise en veille, la reprise biométrique et la notification pilote sur l’appareil si ce pilote est activé. Noter appareil, version Android, heure, résultat et écart. Aucune notification réelle envoyée par cette passe.

## Repérage statique du candidat ed945187

Les fichiers ci-dessous contiennent une annotation Compose à la racine du paquet Android BootiK. Les nombres sont des occurrences de code, y compris les variables internes. Les textes littéraux incluent les fragments et répétitions. Aucune équivalence entre fichier et écran. La flèche de SalesPanel relie le site source au site de destination. Les deux contours de MainActivity marquent une sélection à revoir sur appareil. La revue de SecurityPanel a conduit à remplacer l'objet brut des demandes par un détail lisible. Les champs inconnus restent à vérifier.

| Fichier Kotlin | Cartes | Flèches | Contours | Pastilles | Termes techniques possibles | Textes littéraux |
|---|---:|---:|---:|---:|---:|---:|
| BootikAccountCatalog | 1 | 0 | 0 | 2 | 0 | 7 |
| BootikAttendancePanel | 0 | 0 | 0 | 0 | 0 | 9 |
| BootikB2bDocuments | 0 | 0 | 0 | 0 | 0 | 0 |
| BootikB2bTours | 0 | 0 | 0 | 1 | 0 | 12 |
| BootikBusinessPanel | 1 | 0 | 0 | 0 | 0 | 35 |
| BootikBusinessPdf | 0 | 0 | 0 | 0 | 0 | 2 |
| BootikCashPanel | 0 | 0 | 0 | 1 | 0 | 38 |
| BootikConnectedScreen | 0 | 0 | 0 | 1 | 0 | 34 |
| BootikConsignmentPanel | 1 | 0 | 0 | 0 | 2 | 13 |
| BootikCreditPanel | 0 | 0 | 0 | 0 | 0 | 12 |
| BootikCrmProfilesPanel | 0 | 0 | 0 | 0 | 0 | 12 |
| BootikDocumentQr | 0 | 0 | 0 | 0 | 0 | 1 |
| BootikEngagementPanel | 0 | 0 | 0 | 0 | 0 | 16 |
| BootikFinancePanel | 0 | 0 | 0 | 0 | 0 | 20 |
| BootikFirebasePilot | 0 | 0 | 0 | 0 | 0 | 2 |
| BootikFirstUse | 1 | 0 | 0 | 0 | 0 | 10 |
| BootikLogisticsPanel | 0 | 0 | 0 | 1 | 0 | 32 |
| BootikLoyaltyPanel | 0 | 0 | 0 | 0 | 0 | 21 |
| BootikManagementPanel | 0 | 0 | 0 | 0 | 0 | 25 |
| BootikMasterPanel | 0 | 0 | 0 | 0 | 0 | 22 |
| BootikMultisiteSummary | 1 | 0 | 0 | 0 | 0 | 13 |
| BootikNetworkInvitations | 1 | 0 | 0 | 0 | 0 | 13 |
| BootikNetworkTrade | 1 | 0 | 0 | 0 | 0 | 36 |
| BootikOrderPushOptIn | 0 | 0 | 0 | 0 | 0 | 1 |
| BootikOrganizationMode | 2 | 0 | 0 | 0 | 0 | 6 |
| BootikPaperEvidence | 0 | 0 | 0 | 0 | 0 | 11 |
| BootikPaymentPanel | 0 | 0 | 0 | 0 | 0 | 19 |
| BootikProfilePresentation | 1 | 0 | 0 | 0 | 0 | 0 |
| BootikPurchasePanel | 0 | 0 | 0 | 0 | 0 | 22 |
| BootikReceiptDiscrepancies | 0 | 0 | 0 | 0 | 0 | 13 |
| BootikReturnsPanel | 0 | 0 | 0 | 0 | 0 | 11 |
| BootikSalesPanel | 0 | 1 | 0 | 0 | 8 | 44 |
| BootikSecurityPanel | 0 | 0 | 0 | 0 | 1 | 56 |
| BootikStaffPanel | 0 | 0 | 0 | 0 | 1 | 11 |
| BootikStartup | 0 | 0 | 0 | 0 | 0 | 0 |
| BootikStockImportPanel | 0 | 0 | 0 | 0 | 0 | 8 |
| BootikTheme | 0 | 0 | 0 | 0 | 0 | 0 |
| BootikWorkspaceNavigation | 0 | 0 | 0 | 0 | 0 | 1 |
| MainActivity | 4 | 0 | 2 | 0 | 0 | 2 |


## 21/12/2026 · Sélecteur de période – preuve Android ciblée

Point de départ : dernier commit Android `6f65f8be`, campagne [50695157204](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50695157204) réussie. Le sélecteur Finances conserve le rendu compact et les règles existantes. Ses choix exposent désormais, en français et en anglais, les unités complètes à l’accessibilité, sans créer une seconde action. La recette vérifie le choix initial, l’absence de nouvelle action sur un choix déjà actif, le changement de période et la conservation de la sélection en anglais pendant le chargement. 

La branche QA exécute les recettes Android habituelles et la nouvelle assertion. Pas de preuve physique TalkBack, de mouvement graphique, ni de refonte intégrale revendiquée avant qualification. Aucun changement Web, PWA, production ou signature.

### Résultat exact du sélecteur Finances

[Candidat e2582431](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/commit/e2582431ffd1009c93c8c161605deecbe823bbc0), [recette 50769621869](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50769621869/job/156668795856) terminée en succès. Le journal indique 34 tests dans la suite émulateur, dont `financePeriodKeepsSelectionAndReadsFullUnitInBothLanguages` sans échec. Deux tests visuels distincts ont réussi et la recette B2B sur infrastructure jetable publie quatre réussites : preuve de tournée, document non fiscal, copie papier autorisée, puis refus partiel et reçu rattaché. [Artefact de revue](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50769621869/artifacts/17424753979).

La preuve couvre le sens accessible FR/EN et le changement de la période Finances, pas l'annonce TalkBack sur appareil, la performance générale ni la conformité UI/UX intégrale. Aucun changement Web/PWA/main, publication commerciale, accès commercial ou acte réel.


## 21/12/2026 · Retour prédictif Navigation 3 – preuve Android ciblée

Socle précédent : sélecteur Finances vert à `e2582431`. Branche QA distincte, compatible sans changement du fallback historique, ni des droits, ni du retour ordinaire. La transition NavDisplay des écrans secondaires suit le geste réel et respecte la désactivation système du mouvement. Le mécanisme a été repris de la preuve NAXA Services `116d1412` sans les sondes de journalisation.

Premier candidat `7941529b`, [50771712265](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50771712265) : compilation réussie, capture de référence quasi blanche avant le geste, test terminal en échec. Harnais corrigé sans baisser le seuil : navigation d'entrée par contrôles Compose, confirmation que l'écran Achats est effectivement peint dans la fenêtre Android, mesures avant annulation, diagnostics même en échec.

Candidat `b34aa573bd822397cd0a4899706b18d8507a5eaf`, [recette 50773107306](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50773107306) terminée en succès. Sur émulateur API35, la vraie entrée de bord montre l'écran précédent de la pile Achats → Catalogue ; l’annulation conserve Achats ; la validation dépile une seule fois vers Catalogue. [Artefact 17425936803](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50773107306/artifacts/17425936803) relu : 285 points de changement central dans chacun des deux cadres pendant le maintien, zéro variation entre les cadres, marqueur de réussite, SHA et empreintes APK. La fixture exerce la présentation et la pile ; elle ne couvre pas la prise d'une réservation ou d'une transaction réelle, ne mesure pas une latence physique et ne prouve ni TalkBack sur appareil ni toutes les combinaisons d'écran, retour/droits ou réduction des animations. Aucun déploiement ni APK d'installation remis.

## 21/12/2026 · BootiK Android · Caisse, sélection accessible du mode de paiement

Depuis `db1768dd`, la ligne radio entière est une cible de 48 dp minimum, avec libellé associé, rôle et sélection accessibles en Compose. Les libellés des options sont FR/EN ; mode et valeur du règlement, confirmation et droits sont inchangés. Le crédit reste absent pour le personnel de caisse.
Candidat `de0562585a56a659cb7cd4280b159de6c3b72618`, [recette API 35 50775105770](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50775105770) réussie. [Rapport 17427345688](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50775105770/artifacts/17427345688) relu : 1/1, rôle/texte/choix initial, changement de formulaire et désélection de l’ancien mode, absence du crédit pour staff et aucune action réseau. Ne couvre ni une annonce TalkBack réelle, ni une caisse en session, ni la langue EN instrumentée, ni le règlement ou le reçu de bout en bout. Pas de campagne générale rejouée, d’APK remis ou de déploiement.
