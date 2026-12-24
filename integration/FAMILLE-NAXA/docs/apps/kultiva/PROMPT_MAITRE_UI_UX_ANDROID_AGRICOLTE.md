# PROMPT MAÎTRE DÉFINITIF — AGRICOLTE Android native, direction immersive 360° 
22 décembre 2026. Le produit commercial AGRICOLTE (ancien KULTIVA, identifiants techniques et données conservés) vise une expérience de terrain claire, accessible, crédible, africaine, de la parcelle à la vente. **Conception seule : aucun code tant que Mayak ne l'autorise pas.** Ce document complète le [cahier directeur 360°](CAHIER_DES_CHARGES_360.md), ses [extensions Doctor/Academy/Coach](EXTENSION_DOCTOR_ACADEMY_COACH.md) et [Laboratoire/Experts](EXTENSION_LAB_EXPERT_360.md), la [continuité](CONTINUITE.md), le [registre historique](REGISTRE_RESIDUEL_CL01.md) et [matrice 150 IDs](LANCEMENT_METIER_360.md). Il ne supprime ni n'assouplit aucun contrat ou restriction, conserve les droits, sources scientifiques, packs de pays, coûts nuls de conception et autres choix validés du propriétaire.

**Décision impérative de Mayak du 22/12/2026 à 17h48 — cinq onglets.** Chaque barre de navigation inférieure des espaces authentifiés de travail comporte exactement cinq onglets, avec le troisième, au centre, visuellement mis en avant par le contraste, la forme/position ou un accent de la charte. Le troisième reste un vrai onglet de destination métier, pas un FAB, bouton d’action, sixième emplacement, décor ni doublon. Déduire les cinq destinations réellement utiles des parcours et habilitations du profil ; ne créer ni droit ni écran fictif pour compléter la barre. Conserver les destinations existantes, les piles, brouillons, scroll, filtres, gestes, liens directs, accès secondaires et retour prédictif. Garder les cinq cibles stables et accessibles (48 dp minimum, libellé et sélection lisibles au TalkBack), animation courte et interruptible sans déplacer les cibles, adaptation réduite et rail tablette avec mêmes cinq destinations. La mise en avant du centre ne signifie pas que ce troisième est sélectionné quand un autre onglet est actif. Ne présenter ni barre de travail ni cinq entrées artificielles pendant authentification/onboarding, écran externe ou accès public qui n’en disposent pas. Cette décision supplante exclusivement toutes les prescriptions historiques de quatre onglets maximum ; aucun autre élément de la direction ou du métier ne change. 
## Audit du candidat et non-régression
Branche QA existante `qa/agricolte-terrain-closure-20261221`, SHA `517d1db8e3d5b3c878e3689b1010a0dcdf01bf29` [recette terrain](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50895623456) réussie : UN test ciblé TerrainClosureDurabilityTest sur API35, ne démontre ni accès hébergé ni tout terrain. Candidat finance précédent et continuités distincts, qualifier les mutations réelles à partir des preuves et non du seul UI. Dernier inventaire historique 43 interfaces non-placeholder, 4 racines, 7 hubs, 6 farm, 5 market, 18 studio, 1 twin, 2 profil/sauvegarde ; 48 dossiers typés de lancement ≠ 48 pages finies ; 150 obligations historiques (CL01 7, CL02 76, CL03 29, CL04 38), 76 CL02 et 684 emplacements Android v2, 0/76 qualifiées globalement selon continuité historique ; 90 écrans proposés anciennement = estimation non validée. Le code MainActivity utilise réellement Nav3 et Detail(section), données locales, vues de démonstration. Profil « Espace de démonstration — aucun compte connecté », Notifications fallback Module, tâche dialogue démo, vue complémentaire sans serveur/satellite ; ces éléments ne sont ni interface complète ni preuve d'intégration. Préserver Room, stockage, commandes, code namespace, licences, corpus extractif. RLS, identité, sync et preuve finance réelle, validation scientifique ou capteurs ne se déduisent jamais d'une fixture. Source historique : corpus 166 publications/8725 fragments, 7433 liés AGROVOC, 0 revue signée, scienceValidated=false, adviceAuthorized=false ; recontrôler le registre actuel avant d'afficher un résultat. 
## Direction de marque 3+5
Principales : Blanc #FFFFFF (surfaces), Vert sauge foncé #386A4B (charte de thème MainActivity), Bleu ardoise #526171 (structure et texte, cohérent CDC vert sauge/bleu ardoise). Secondaires : Vert confirmation #24784C, Turquoise eau/terrain #137E79, Bleu cobalt #285CB6, Violet iris #7655A9, Ambre terre/échéance #A66A15. Rouge signal #B3261E est token sémantique d'erreur/destruction accessibilité, hors palette d'ornement, ne pas supprimer. Surfaces historiques #F5F7F1, #DCEAD9, sombre #101C17/#182820 et accent clair #A9D3AD préservés en tokens de thème; variantes contrastées, dynamic system facultatif selon contrat, aucune perte de charte. Plus Jakarta Sans/Inter OFL ; pictos terrain fonctionnels et lisibles en soleil, grands doigts, gants, faible réseau. 
Photo authentique : réutiliser Tea Farm in Cameroon CC0 source et hash SHA1 bc016a92b7371ab5b393a7d07a2ef8a8e89fd4db, 4032x3024, déjà qualifiée dans run [48890217915](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/48890217915), comme illustration documentaire, jamais preuve parcelle personnelle ; contextualiser par filière et lieu, distinguer photo utilisateur autorisée et décor. Réutiliser uniquement les photos du compte/NAXA dont fichier, droits, résolution et sujet conviennent, notamment champ réel, maraîchage/élevage, route et coopérative, personne au travail/formation, pas de faux expert ou vente. Pas de génération/addition de faux documents, pas d'achat. Demander uniquement HD manquantes : culture maïs/manioc/plantain/tomate, élevage volaille/pisciculture, outils/irrigation, récolte/stock/collecte, marchés Cameroun, coopérative, laboratoire/formation, couverture d'accueil ; photos naturelles paysage/portrait et consentement documenté. En absence de source, composition éditoriale sobre sans placeholder présenté comme preuve. 
## Architecture de l'expérience
Cinq onglets exactement, troisième central visuellement mis en avant ; Accueil, Exploitation, Marché, Assistant sont les racines historiques à conserver et réorganiser selon les parcours réels, avec une cinquième destination utile et autorisée. Profil dans en-tête ; tiroir secondaire 2 traits et menu ⋮ contextualisé. Les quatre actions rapides Observer, Consulter, Tâche, Vendre et les 8 espaces doivent rester utilisables, mais reprendre composition à neuf et supprimer menu interminable. Accueil agriculteur : prochain geste, parcelle/cycle/site, tâches et météo réelle datée (saison, unité et fraîcheur), historique court, pas de faux « meilleur rendement ». Exploitation individuel/familial/employeur/multisite/coopérative : site actif, carte consenti, sélection parcelle, cultures/semences, production, journal, santé, irrigation, stocks/achats, élevage/aqua, filières et équipements, coûts et rentabilité ; actions directes adaptées au rôle. Marché : catalogue, lot/grade/quantité, offre, besoin, devis, commande, réservation/preuve, colis/collecte, livraison partielle/substitution/reliquat, traçabilité/rappel, litige et historique ; ne pas annoncer paiement ou livraison sans preuve autorisée. Assistant : Doctor, coach, Academy, laboratoire, experts, bibliothèque, twin, alertes et aide vocale, parcours débutant sans ferme; séparer hypothèse, simulation, observation, décision humaine, résultat et source. Agent multi-producteurs et admin : bascule isolée de compte/organisation/site, révision, restrictions et consentement; acheteur, prestataire, finance, institution et contrôleur uniquement droits prévus. 
## Couverture du CDC – plans de parcours à 360° et futures sous-vues
- UX : inscription/consentement/langue/profil, choix exploitation et rôle, invitations, accueil et recherche, messages/aide/notification, paramètres et backup, confirmation, erreurs, offline et restauration. Ne créer rôle ou compte fictif; états invitation et compte suspendu/révoqué, changements sites avec rejet réponse tardive, langue FR/EN intégrale et packs pays.
- FARM : fiche exploitation/terrain, limite GPS autorisée/manuelle/precision, dossier foncier, parcelle et cycle, culture/variété, tâches et journal, semis, fertilisation, arrosage, récolte partielle, grade/unité, pertes, rendement, rotation/agroforesterie et maintenance/équipement. Timeline mesure réelle, photos autorisées, coût détaillé et bilan de cycle, dépendance/réseau/conflit.
- BIO/ANI/AQUA : observation guidée/qualité photo, inconnu/abstention, source et date, lutte intégrée sans médicament/dose prescrite ni diagnostic autonome, expert orientation. Cheptel/bande, individu, poids, reproduction, vaccination/quarantaine/délai/traitement consenti, ponte/lait/froid, bassin/alevinage/eau/mortalité/récolte, pêche/capture/glace. État d'alerte critique, refus en l'absence d'avis et aucune recommandation scientifique non autorisée ; source, contrôle et incertitude.
- GEO : carte consenti/offline source licence, données observées/prévisions distinctes, satellite NDVI/EVI/NDWI et nuage/date, SoilGrids 250m résolution et échantillon, risques et bilan hydrique, prévision rendement et intervalle/backtest, IoT absent vs zéro. Ne pas fabriquer capteur/suivi, diagnostique à partir de carte.
- Marché et LOG/FACT/TRACE/ENV : lot présent/futur, besoin/appel d'offre, devis et contrat, stock atomique, commande, livraison/annulation/reliquat/substitution, source prix, évaluation/litige/médiation, groupage, export/Incoterms, collecte/tournée, réaffectation, stockage et FIFO/FEFO, transformation et bilan matière, retenue/libération qualité, QR lot et filiation/fusion/fraction/rappel, eau/énergie/déchets ; aucun transport, norme ou certification inventé. 
- FIN/coopérative : journal/caisse/budget/comptes/coûts et seuil, XAF entier, intentions/références et rapprochement autorisé, niveau accès/renouvellement My NAXA, membres/parts/vote/quorum/PV/règle, Cotiz sans détention fonds, achats groupés/répartition/correction, simulations/assurance avec dossier consenti et recours humain. Aucun paiement réel ni crédit autonome ; les preuves offline/local restent distinctes.
- JOB/ACA/EQP/SRV/COM : offre saisonnière et Jobly, équipe et pointage consenti, matching explicable, parcours formation Campus, bibliothèque audio/photo/vidéo, quiz, progression/attestation non officielle, équipements/location, expert/rendez-vous/intervention, WideMeet seulement si habilité, communauté/modération/recours. 
- AI/Coach/Doctor/Lab/Experiments : sources RAG autorisées, citations, abstention, modèles audit/version/licence/rollback/qualité photo, apprentissage consenti, voix STT/TTS volontaire/fallback, digital human facultatif, projet débutant → terrain et viabilité → cycle et plan, hypothèse et simulation, protocole témoin/variantes, mesures/arrêt/reprise/comparaison/archivage, résultats non transposés à exploitation réelle sans validation. Experts profils/availability/consentement, dossier, avis signé réellement, preuve et confidentialité. Library cible 1500+ ressources licites selon registre, pas faux compteur ; preuves techniques d'extraction ≠ validation de science.
- SEC/COST : identifiants et OTP, RLS isolation, stockage privé, audit et consentements, export/effacement, incident/reprise/rollback, quota et licence, preuve de fraîcheur, aucune capacité activée si non autorisée, budget zéro sans achat. Tous les parcours déclinent liste/détail/action/formulaire/confirmation/échec/reprise/résultat relu, uniquement si CDC l'exige. 
## Direction d'exécution : conception à neuf, livraison autonome en une passe
La tâche de conception actuelle est documentaire : ne modifier aucun code, contrat, donnée, main, Web, PWA, workflow, production, ni engager de coût. Lors d'un futur mandat explicite d'implémentation, reprendre SHA applicatif réellement qualifié, conserver les décisions et les preuves équivalentes, utiliser composants et contrats familiaux compatibles après audit, construire uniquement l'absent. Ne pas recopier l'ancienne UI : repartir d'une feuille blanche pour la disposition, l'expérience, la hiérarchie et la narration. Être rapide en mutualisant primitives, tokens, tests et captures par famille, paralléliser les chantiers indépendants, ne pas multiplier les branches, traiter échec par famille de cause puis corriger et relancer. Une passe de clôture couvre toutes les obligations et contient des vagues internes ordonnées, pas de livraison partielle ni déclaration artificielle. Les accès/recettes distantes non disponibles demeurent ouverts, les tests physiques incompressibles ne bloquent le vert autonome qu'après toutes les autres preuves, et sont regroupés en une fiche. Respecter l'autorisation ultérieure avant toute action.
## UX 360° et navigation native
Kotlin, Jetpack Compose, Material 3, Navigation 3 stable compatible, sauvegarde de pile, scroll, filtre, sélection, contexte de rôle et brouillon par onglet ; écran natif même pour les sous-routes, aucune WebView pour une page interne, liens externes explicitement autorisés distincts. Tiroir accessible à deux traits horizontaux asymétriques (trait supérieur plus long), menu contextuel ⋮ ancré en haut selon actions utiles (préserver exception de présentation expressément validée), heure/réseau/batterie et pourcentage natifs OS visibles, bord à bord : contenu défile derrière zone système sans couvrir actions ni barres, contraste et insets clavier/gestes/3 boutons. Retour prédictif OS réel : progression avec doigt, aperçu destination réelle, annulation à mi-geste ne modifie rien, retour déroulé par pile y compris sheet, menu, clavier, lien profond, réinitialisation de processus. Navigation rail en grand écran, deux panneaux réellement accessibles selon tâche, pas de rupture au changement de taille. Aucun onglet vide ni rôle fictif. 
Construire maquettes haute fidélité par destination et profil ; captures storyboard ouverture, fermeture, inverse, interruption, chargement/public/refus/vide/erreur/conflit/hors ligne/rétablissement/confirmation. Système de tokens central, contraste WCAG AA, cibles 48dp, textes à 200%, TalkBack, clavier, switch de thème sans rechargement, réduction des mouvements, gestes alternatifs. Pas de couleur seule. Français/anglais et langues déjà prévues par CDC, dates/unités/devise/RTL si prévu, traductions réelles. 
## Mouvement et données — qualité des 24 vidéos comme seuil de finalité
Splash natif sans attente artificielle ; apparitions légères, shared element/shared bounds (photo ou objet de liste vers détail), transformation du conteneur, Shared Axis selon progression, Fade Through lors de changement d'espace ; scroll animé avec contexte ancré, repli du visuel, parallaxe légère seulement utile, conserver position au retour. Tiroir/panneau/voile liés à la position du doigt ; menu origin anchor, boutons/segments pressés, sélection, focus recherche, haptique contrôlée et non répétée. Durées cibles 80–180ms appui, 150–250 sélection, 250–450 écran, maximum 600ms non bloquant ; suspension au changement d'état, inverse ou retour de contexte ; réduire le mouvement si réglage OS. Pas d'animation permanente ou blocage. 
Registre 10 micro-interactions : LiquidHeart (favori si réel), SquashToggle, SegmentedControl, ExpandingSearchBar, OriginMenu, SkeletonReveal stable, MorphingButton après résultat persistant, HoldToConfirm avec alternative et confirmation métier, MagneticButton hover non tactile, VelocityTiltSlider angle proportionnel à la vitesse lissée 50–100ms max ±25°, pivot pointe, ressort amorti et repli instantané ; pas de curseur fictif pour l'effet. 
Bibliothèque 18 formes de statistiques : (1) compteur chiffres tabulaires de valeur précédente à valeur réelle ; (2) jauge linéaire seuil fixe, valeur/unité ; (3) arc circulaire part du haut ; (4) demi-cercle seuils réels ; (5) jauge verticale montée et onde amortie ; (6) segments d'étape ou quantité, pas de pourcentage fictif ; (7) courbe avec axes stables, lacunes non comblées ; (8) sparkline et variation contextualisée ; (9) histogramme/barres depuis zéro sur même échelle ; (10) barres empilées et catégories stables ; (11) diagramme circulaire sectoriel proportion exacte ; (12) anneau et sélection segment, ne pas le confondre avec jauge ; (13) calendrier d'intensité avec détail du jour ; (14) stepper horizontal après transition confirmée ; (15) timeline verticale datée et acteur autorisé sans saut de scroll ; (16) skeleton/attente/synchronisation/conflict/refus/confirmation ; (17) carte réelle avec chargement et frise si source autorisée ; (18) marqueurs interpolés seulement entre relevés réels, position ancienne ambre libellée, absence d'itinéraire explicite, ne déduire jamais remise de présence à destination. Ces animations colorées ne s'appliquent qu'aux données réellement disponibles et pertinentes ; les graphes ont unité, période, périmètre, source, dernière actualisation et équivalent textuel, couleurs stables ; distinction zéro, inconnu, refus et non autorisé. Le montant de caisse se lit immédiatement. À chaque graphique, révéler contexte avant mouvement, ne pas rejouer à chaque recomposition, commencer depuis valeur actuelle, temps borné 180–600ms ; ne pas inventer tranche, montant, état ou trajet.
## UNSLOP exhaustif
Appliquer [UNSLOP commun](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/32f0c2dae7d943f3753948e0a8c3543be64654be/docs/PROMPT_MAITRE_TRANSVERSAL_UNSLOP_ANDROID.md). Interdits: contours détourés type autocollant, halos, flèches/chevrons décoratifs dans cartes, retour sur chaque page, « voir plus → », cartes sur chaque texte/chiffre, cartes imbriquées, badges et pilules systématiques, gradients/neon/glass gratuit, grands titres répétitifs, icônes interchangeables en carrés pastel, dashboard fictif, mots génériques « bienvenue dans votre espace intelligent », jargon de code, emojis décoratifs, sous-titres inutiles, mise en scène permanente. Préserver contours fonctionnels de champ/focus, sorties accessibles, icônes métier et actions explicites, photo naturelle sans liseré, choix visuel humain, composition différente selon activité. Relire chaque texte dans toutes langues/surfaces, sources et erreurs propres; libellé action/conséquence et état réel. Les effets expressément validés comme portrait, glass ponctuel ou Bento contextualisé demeurent, sans prolifération. 
## Preuves de sortie et contrôle contradictoire
Registre identifiant × source CDC/route × profil/organisation × état × geste × preuve : état initial réel (complet, partiel, fallback, absent, non applicable) puis maquette/interaction natif, preuve exécutable SHA, capture clair/sombre, vidéo aller/retour+annulation, variante grand texte et accessibilité, performance (frame timing, jank, mémoire, startup, latence, offline), droits, état persistant et relu, erreurs, double geste, réseau coupé, restauration auth/pile/scroll, changement rôle/site et rejet de réponse tardive. Tester cas nominal/négatif/limite et voisinage, ne pas assimiler compilation, capture, simulation, test unitaire, écran de placeholder, réponse HTTP ou navigation à résultat métier. Chaque état est une ligne ou sous-critère testable, pas une case globale. Vérifier 100% des lignes sources et nouvelles routes réellement nécessaires; aucun total définitif de futurs écrans inventé. Vérifier que chaque recette échoue si obligation absente. Avant clôture, évaluation contradictoire indépendante sur même candidat (sans prétendre à un expert humain), inspecter tout diff et corriger chaque écart, relancer; lier preuves et candidat. Vert vérifié, vert autonome matériel seul restant (non exécuté), ouvert avec motif concret. Ne jamais imprimer/faire payer/déployer réellement sans autorisation. Fiche physique unique, pas d'APK incomplet. 

## Références vidéo — finalité et critères vérifiables
91 fichiers (79 Library dont 22 groupes SHA-256 et 57 doublons stricts, 12 GitHub dont 10 identiques et 2 uniques), 24 contenus distincts. 385 captures Library + preuves GitHub, voir Campus §58.2 [table source](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/b781a20b/docs/apps/campus237/PROMPT_MAITRE_UI_UX_ANDROID_CAMPUS237.md), PDF 24 planches SHA-256 7ea1f12006b200086db44cbfcd14e6ff44685b7cefe197683cab1ff712e671aa. Pas de prétention audio intégrale, backend, latence ou animation exacte hors échantillon. Réexaminer nouveautés de repo ou compte au démarrage, sans recopier vidéos/marques ni ajouter métier. 
| Planche / source / SHA-256 | s | Repère observé | Application et limite |
|---|---:|---|---|
| 01 Build the Pizza, G, 2eda44aa93de | 13,539 | 0–2 grille/options/prix; 2–9,5 composition progressive; 10,5–13 anneau/fin | Composition progressive protocole de laboratoire, plan exploitation et configuration projet, sans 3D alimentaire. |
| 02 Clic Droit (10 animations), G, caf1325dd357 | 43,818 | 4–6 cœur; 7–9 toggle; 10–13 segment; 14–16 recherche; 17–20 menu; 21–24 skeleton; 25–28 morph progression; 29–34 maintien; 35–38 hover magnétique; 39–41 slider incliné | Favoris documentation si autorisés, filtre période/filière, recherche, menu ancré, skeleton et confirmation contrôlée. |
| 03 Code & Chill OTP, G+L, 002723cfc6c5 | 5,412 | 0,45–2,25 saisie; 2,71–4,06 anneau; 4,51–4,96 convergence | OTP après validation serveur, jamais simuler l'identité. |
| 04 Liquid Login, G+L, 35ea669fda52 | 5,226 | 0,44 connexion; 1,74–3,05 passage inscription; 4,36 inverse | Connexion exploitant, organisation/coopérative et accès agent isolés, clavier et saisies préservés. |
| 05 Delete, G+L, c48e7be84cca | 9,081 | 1,51–3,78 lettres vers corbeille; 5,3–7,57 variante | Suppression de brouillon de protocole si autorisée, aucune disparition de lot sans trace. |
| 06 Dark Mode, G+L, 3466a38679cc | 18,554 | 0–4,64 splash; 7,73 compte; 9,28–10,82 transition; 12,37–15,46 inverse | Clair/sombre lisible dehors, mêmes données, piles, document, scroll. |
| 07 Live Tracking, G+L, bc4a220f3790 | 20,412 | 1,7 liste; 3,4 chargement; 5,1 carte/frise; 11,91–17,01 progression | Collecte et livraison réellement déclarées, GPS consenti et source autorisée uniquement, carte offline si prévue. |
| 08 Design with Azhar Navigation, L, 387e29dd9964 | 51,666 | 7,95 barre; 11,92 tiroir; 15,90 onglets haut; 19,87 panneau carte; 23,85 hub; 27,82 geste; 33,78 pile | Cinq onglets exactement, 3e central mis en avant, tiroir deux traits, sections contextuelles, panneau sélection parcelle, Predictive Back. |
| 09 Divan Raj, L, aa9fd14895a3 | 7,033 | 0–3,52 dashboard adaptatif; 5,27–6,45 retour | Tablette terrain et gestion coopérative : liste-détail adaptative, filtre stable. |
| 10 FideleFlow, L, 7328d1df825c | 61,167 | 7,89–21,70 proximité/notification; 25,65–33,54 périodes; 37,49–43,41 historique | Rappels météo/prévention/tâches selon échéance et fraîcheur; pas de géofencing commercial. |
| 11 Fidélia, L, 3911056cf37e | 46,558 | 13,58–19,40 QR/Wallet/tampons; 25,22–27,16 rappel; 31,04–32,98 récompense | Identifiant lot, traçabilité ou preuve d’un jalon; aucune carte fidélité ajoutée. |
| 12 Flutter Billing POS, G+L, a25cdc77c9fb | 19,065 | 0–9,53 scan panier/quantités; 11,12 résumé; 12,71 QR; 14,3–15,89 impression | Scan lot si prévu et preuve de remise transaction réelle ; pas de validation paiement par QR seul. |
| 13 Ilias Miah, L, 41b30457bc4a | 22 | 1,83–5,5 compteurs/anneau; 7,33 validation attente; 9,17–11 graphes; 14,67–16,5 contrôle | Farm Twin, coûts, objectifs, seuils, rendements avec qualité/intervalle, aucun crypto. |
| 14 Kree8 Beauty Cream, G+L, 36ca79d273a4 | 10,102 | 0–1,68 plans; 2,53–3,37 objet; 5,05–6,73 contexte; 8,42–9,26 action | Photos agricoles camerounaises autorisées, variété et parcelle réellement concernées, parallaxe documentaire seulement. |
| 15 Maxence, L, 8e9dcd638e92 | 29,974 | 9,99–13,99 reçu QR; 15,99–17,98 étapes Wallet; 23,98 validation | Reçu ou document traçabilité vérifiable, pas de récompense commerciale. |
| 16 MINT Digital Studio, L, 1d4c2298cc0f | 27,5 | 1,96–3,93 titre; 5,89–7,86 sections; 9,82–13,75 photo; 19,64 galerie | Bibliothèque et fiches d'espèce éditoriales, pas de clone web. |
| 17 Panthera, L, 4ff01ef2c802 | 84,592 | 23,61 tampon; 27,54 points; 31,48 rappel; 57,05–68,85 déclencheur SMS | Communication coopérative consentie, pas d'offre automatique ni SMS non prévus. |
| 18 Revoila, L, ca0198ef5211 | 46,325 | 21,23–28,95 QR/formulaire; 30,88 étape; 32,81–36,67 rédaction/revue; 38,60 verrouillage | Onboarding groupement et avis experts avec brouillon/revue, notifications non sensibles. |
| 19 Sabir Doctor App, G+L, 524ee596c366 | 73,633 | 1,99–5,97 splash; 7,96–13,93 tabs/filtres; 19,90–25,87 profil/créneau; 29,85 confirmation; 33,83–37,81 agenda; 41,79–45,77 jauges; 47,76–59,70 radial/barres | Choix expert/créneau existant, dashboard relevés, santé végétale avec abstention et unité ; aucune prescription. |
| 20 Flutter Lover SkillU, L, cf8e024fea48 | 13,771 | 0–3,44 logo; 4,59 onboarding photo; 5,74–9,18 instructeur/progression; 10,33–11,48 connexion; 12,62 recherche/cours | Academy, progression formation et quiz réellement corrigés, onboarding exploitant/élève débutant. |
| 21 Web Designer, L, d2fc3569c1c2 | 27,1 | 1,94 hero; 5,81 services; 7,74–9,68 photo; 11,61–17,42 étapes; 19,36–25,16 compositions | Portfolio exploitation et filière, photos contextualisées et hiérarchie, pas de site. |
| 22 Wueprey, G+L, 1b8afcb94ddd | 25,025 | 0–5,77 QR/NFC; 9,62 jalons; 11,55–13,47 retours; 15,40 présence; 19,25–21,17 succursales | QR lot ou preuve contrôle autorisée, traçabilité et multisite, pas de fidélité ou NFC imposés. |
| 23 Zee Palm Booking App, G+L, 9c4bea52281b | 18,044 | 1,5–7,52 filtres; 9,02–10,53 détail photo; 15,04–16,54 retour | Catalogue marché, sélection grade/quantité, services équipement ou expert/créneau réel. |
| 24 Zee Uber Eats, L, 00f9d5af46d5 | 18,044 | 1,5–4,51 recherche/détail; 6,01–9,02 quantité; 10,53–16,54 carte/ETA | Offres marché, lot/commande, panier et trajet de livraison si données autorisées, aucune position simulée. |
## Registre actuel — lecture de code, pas qualification
MainActivity.kt, Routes.kt, NativeNavigationDesign.kt, FarmScreen.kt, MarketScreen.kt, NativeStudioScreen.kt au SHA 517d1db8. 43 destinations distinctes listées ci-dessous. Hub:market et hub:farm/hub:assistant sont alias de racines ou menus, non comptés double ; Notifications et task sont placeholder/dialogue, à qualifier ou construire selon CDC, pas comptés comme surfaces métier. Profil et certaines surfaces sont elles-mêmes partielles ; les 43 ne sont pas déjà vertes. Inventaire des formulaires : farm creation exploitation/parcelle/cycle, event.record journal et close, champs et refus ; market actions offer.create, order.reserve/deliver/partial/substitute/cancelRemainder, offer.close/cancel, reservation annulée; stock et coûts liés aux opérations ; studio sections et formes d'essais/care/learning avec état sauvegardé, preuve scientifique distincte. Le registre cible décompose chaque état et dialogue sans les compter comme page indépendante.
| ID | Destination | Surface | Portée actuelle |
|---|---|---|---|
| A-01 | `Today` | Racine NavKey | Vue existante; métier partiel/local |
| A-02 | `Farm` | Racine NavKey | Vue existante; métier partiel/local |
| A-03 | `Market` | Racine NavKey | Vue existante; métier partiel/local |
| A-04 | `Assistant` | Racine NavKey | Vue existante; métier partiel/local |
| A-05 | `hub:doctor` | Hub activité | Présent, sous-états à tester |
| A-06 | `hub:coach` | Hub activité | Présent, sous-états à tester |
| A-07 | `hub:twin` | Hub activité | Présent, sous-états à tester |
| A-08 | `hub:academy` | Hub activité | Présent, sous-états à tester |
| A-09 | `hub:lab` | Hub activité | Présent, sous-états à tester |
| A-10 | `hub:experts` | Hub activité | Présent, sous-états à tester |
| A-11 | `hub:library` | Hub activité | Présent, sous-états à tester |
| A-12 | `farm:cycles` | FarmScreen | Présent avec données locales/commandes; raccord et droits distincts |
| A-13 | `farm:production` | FarmScreen | Présent avec données locales/commandes; raccord et droits distincts |
| A-14 | `farm:inputs` | FarmScreen | Présent avec données locales/commandes; raccord et droits distincts |
| A-15 | `farm:procurement` | FarmScreen | Présent avec données locales/commandes; raccord et droits distincts |
| A-16 | `farm:ledger` | FarmScreen | Présent avec données locales/commandes; raccord et droits distincts |
| A-17 | `farm:costs` | FarmScreen | Présent avec données locales/commandes; raccord et droits distincts |
| A-18 | `market:lots` | MarketScreen | Présent local; paiement/stock/serveur à qualifier |
| A-19 | `market:offers` | MarketScreen | Présent local; paiement/stock/serveur à qualifier |
| A-20 | `market:orders` | MarketScreen | Présent local; paiement/stock/serveur à qualifier |
| A-21 | `market:exchange` | MarketScreen | Présent local; paiement/stock/serveur à qualifier |
| A-22 | `market:recall` | MarketScreen | Présent local; paiement/stock/serveur à qualifier |
| A-23 | `studio:doctor` | NativeStudioScreen | Présent local/extractif, science non validée |
| A-24 | `studio:libraryEvidence` | NativeStudioScreen | Présent local/extractif, science non validée |
| A-25 | `studio:twinEvidence` | NativeStudioScreen | Présent local/extractif, science non validée |
| A-26 | `studio:guides` | NativeStudioScreen | Présent local/extractif, science non validée |
| A-27 | `studio:academyEvidence` | NativeStudioScreen | Présent local/extractif, science non validée |
| A-28 | `studio:quiz` | NativeStudioScreen | Présent local/extractif, science non validée |
| A-29 | `studio:labEvidence` | NativeStudioScreen | Présent local/extractif, science non validée |
| A-30 | `studio:germination` | NativeStudioScreen | Présent local/extractif, science non validée |
| A-31 | `studio:protocol` | NativeStudioScreen | Présent local/extractif, science non validée |
| A-32 | `studio:sectors` | NativeStudioScreen | Présent local/extractif, science non validée |
| A-33 | `studio:nursery` | NativeStudioScreen | Présent local/extractif, science non validée |
| A-34 | `studio:irrigation` | NativeStudioScreen | Présent local/extractif, science non validée |
| A-35 | `studio:doctorEvidence` | NativeStudioScreen | Présent local/extractif, science non validée |
| A-36 | `studio:expertsEvidence` | NativeStudioScreen | Présent local/extractif, science non validée |
| A-37 | `studio:care` | NativeStudioScreen | Présent local/extractif, science non validée |
| A-38 | `studio:learning` | NativeStudioScreen | Présent local/extractif, science non validée |
| A-39 | `studio:coachEvidence` | NativeStudioScreen | Présent local/extractif, science non validée |
| A-40 | `studio:coach` | NativeStudioScreen | Présent local/extractif, science non validée |
| A-41 | `Farm Twin` | FarmTwinScreen | Projection, pas résultat scientifique |
| A-42 | `Profil` | MainActivity | Démo compte non connecté; réel à construire/qualifier |
| A-43 | `Local backup` | NativeBackupScreen | Local, restaurer sans prétendre Drive réel |
## 150 obligations historiques du CDC à rattacher à l'UI/UX et tester
Source LANCEMENT_METIER_360.md (lignes répétées supprimées uniquement par identité ID, 150 uniques), réconcilier G1–G6 dans registre CL01/CL02 v2 qui distinguera ouverture Android, hors périmètre Web et technique transverse sans page dédiée. Les étiquettes sont les bases historiques, pas une assertion de disponibilité au candidat ; toute obligation manquante dans la surface actuelle sera conçue puis construite, sans déclarer une page par ID lorsque seul un contrat technique s'applique.
| ID contractuel | Base historique et limite (à réconcilier) | Statut de preuve |
|---|---|---|
| UX-01 | launch/profile; shell local | À qualifier sur candidat / état, aucun vert automatique |
| UX-02 | profil déclaratif, aucun RBAC | À qualifier sur candidat / état, aucun vert automatique |
| UX-03 | app.mjs; MainActivity | À qualifier sur candidat / état, aucun vert automatique |
| UX-04 | photo admission/voice draft; FR/EN et accessibilité à qualifier | À qualifier sur candidat / état, aucun vert automatique |
| UX-05 | profil/organisation locale, isolation serveur ouverte | À qualifier sur candidat / état, aucun vert automatique |
| UX-06 | IndexedDB CAS/Room/outbox, sync ouverte | À qualifier sur candidat / état, aucun vert automatique |
| UX-07 | launch notification/voice; messagerie, cartes offline et Digital Human à construire | À qualifier sur candidat / état, aucun vert automatique |
| UX-08 | shell adaptatif, filtres; exports partiels | À qualifier sur candidat / état, aucun vert automatique |
| FARM-01 | farm/geo/launch land+landSearch | À qualifier sur candidat / état, aucun vert automatique |
| FARM-02 | launch variety | À qualifier sur candidat / état, aucun vert automatique |
| FARM-03 | farm/operations plans; variété | À qualifier sur candidat / état, aucun vert automatique |
| FARM-04 | farm event journal; photo metadata | À qualifier sur candidat / état, aucun vert automatique |
| FARM-05 | operations inputs + launch supplier | À qualifier sur candidat / état, aucun vert automatique |
| FARM-06 | market lot + launch harvestGrade | À qualifier sur candidat / état, aucun vert automatique |
| FARM-07 | lab bilan eau + launch soil | À qualifier sur candidat / état, aucun vert automatique |
| FARM-08 | launch rotation | À qualifier sur candidat / état, aucun vert automatique |
| FARM-09 | supply equipment + launch assetCost | À qualifier sur candidat / état, aucun vert automatique |
| FARM-10 | lab scenario + coach | À qualifier sur candidat / état, aucun vert automatique |
| BIO-01 | studio case + photo admission, modèle absent | À qualifier sur candidat / état, aucun vert automatique |
| BIO-02 | care plans + treatmentGate sans traitement | À qualifier sur candidat / état, aucun vert automatique |
| BIO-03 | launch focus + studio expert | À qualifier sur candidat / état, aucun vert automatique |
| BIO-04 | launch remote observations, modèle absent | À qualifier sur candidat / état, aucun vert automatique |
| BIO-05 | studio photoCheck; voix brouillon | À qualifier sur candidat / état, aucun vert automatique |
| BIO-06 | advanced photoAdmission abstention; aucun diagnostic réel | À qualifier sur candidat / état, aucun vert automatique |
| BIO-07 | treatmentGate; corpus à qualifier | À qualifier sur candidat / état, aucun vert automatique |
| BIO-08 | care.plan / care.complete | À qualifier sur candidat / état, aucun vert automatique |
| BIO-09 | launch focus | À qualifier sur candidat / état, aucun vert automatique |
| BIO-10 | launch model registre brouillon; évaluation scientifique absente | À qualifier sur candidat / état, aucun vert automatique |
| BIO-11 | studio case | À qualifier sur candidat / état, aucun vert automatique |
| BIO-12 | studio modes et grant; changement mode à développer | À qualifier sur candidat / état, aucun vert automatique |
| BIO-13 | care plan; prescription indisponible | À qualifier sur candidat / état, aucun vert automatique |
| BIO-14 | care events/alerts; photos non conservées | À qualifier sur candidat / état, aucun vert automatique |
| BIO-15 | case.close; prévention launch focus | À qualifier sur candidat / état, aucun vert automatique |
| ANI-01 | sectors herd + launch animal | À qualifier sur candidat / état, aucun vert automatique |
| ANI-02 | launch animalCare/animal; blocage sanitaire réel à construire | À qualifier sur candidat / état, aucun vert automatique |
| ANI-03 | launch animalProduct + herd feed | À qualifier sur candidat / état, aucun vert automatique |
| ANI-04 | launch animalProduct/cold | À qualifier sur candidat / état, aucun vert automatique |
| AQUA-01 | sectors fish + launch pondWater | À qualifier sur candidat / état, aucun vert automatique |
| AQUA-02 | launch fishing | À qualifier sur candidat / état, aucun vert automatique |
| GEO-01 | geo boundary manuel; GPS/PostGIS/cache cartographique à construire | À qualifier sur candidat / état, aucun vert automatique |
| GEO-02 | launch remote; connecteur absent | À qualifier sur candidat / état, aucun vert automatique |
| GEO-03 | lab vegetationIndex + launch remote; autres indices à construire | À qualifier sur candidat / état, aucun vert automatique |
| GEO-04 | launch weather; flux absent | À qualifier sur candidat / état, aucun vert automatique |
| GEO-05 | launch soil; flux absent | À qualifier sur candidat / état, aucun vert automatique |
| GEO-06 | lab water + launch weather/rotation | À qualifier sur candidat / état, aucun vert automatique |
| GEO-07 | launch forecast; aucun modèle validé | À qualifier sur candidat / état, aucun vert automatique |
| GEO-08 | launch sensor; IoT réel absent | À qualifier sur candidat / état, aucun vert automatique |
| MKT-01 | market offer + launch demand | À qualifier sur candidat / état, aucun vert automatique |
| MKT-02 | launch demand | À qualifier sur candidat / état, aucun vert automatique |
| MKT-03 | launch quote; contrats réels à construire | À qualifier sur candidat / état, aucun vert automatique |
| MKT-04 | market order | À qualifier sur candidat / état, aucun vert automatique |
| MKT-05 | market allocation + launch partialDelivery, pas de mouvement partiel réel | À qualifier sur candidat / état, aucun vert automatique |
| MKT-06 | launch prices | À qualifier sur candidat / état, aucun vert automatique |
| MKT-07 | launch dispute | À qualifier sur candidat / état, aucun vert automatique |
| MKT-08 | launch purchase/demand | À qualifier sur candidat / état, aucun vert automatique |
| MKT-09 | launch export | À qualifier sur candidat / état, aucun vert automatique |
| MKT-10 | launch forecast | À qualifier sur candidat / état, aucun vert automatique |
| LOG-01 | market delivery + launch transport/partialDelivery | À qualifier sur candidat / état, aucun vert automatique |
| LOG-02 | launch transport | À qualifier sur candidat / état, aucun vert automatique |
| LOG-03 | supply cold + launch warehouse | À qualifier sur candidat / état, aucun vert automatique |
| FACT-01 | supply batch | À qualifier sur candidat / état, aucun vert automatique |
| FACT-02 | supply batch.review + launch harvestGrade | À qualifier sur candidat / état, aucun vert automatique |
| TRACE-01 | supply passport + launch traceLabel; QR rendu/signature non construits | À qualifier sur candidat / état, aucun vert automatique |
| TRACE-02 | supply passport JSON non signé | À qualifier sur candidat / état, aucun vert automatique |
| TRACE-03 | launch recall; pas de blocage réel | À qualifier sur candidat / état, aucun vert automatique |
| TRACE-04 | launch export; EPCIS non implémenté | À qualifier sur candidat / état, aucun vert automatique |
| ENV-01 | launch environment/rotation; pas certification | À qualifier sur candidat / état, aucun vert automatique |
| FIN-01 | launch journal + financialDraftSummary, non comptabilisé | À qualifier sur candidat / état, aucun vert automatique |
| FIN-02 | cycleEconomics + launch journal | À qualifier sur candidat / état, aucun vert automatique |
| FIN-03 | launch payment non vérifié | À qualifier sur candidat / état, aucun vert automatique |
| FIN-04 | launch subscription; pas entitlement | À qualifier sur candidat / état, aucun vert automatique |
| FIN-05 | launch vote/ballot + tally non officiel | À qualifier sur candidat / état, aucun vert automatique |
| FIN-06 | sectors pledge + launch vote; pas fonds | À qualifier sur candidat / état, aucun vert automatique |
| FIN-07 | launch purchase | À qualifier sur candidat / état, aucun vert automatique |
| FIN-08 | launch funding brouillon | À qualifier sur candidat / état, aucun vert automatique |
| FIN-09 | lab scenario + launch funding; aucun crédit automatisé | À qualifier sur candidat / état, aucun vert automatique |
| JOB-01 | sectors jobs/applications | À qualifier sur candidat / état, aucun vert automatique |
| JOB-02 | launch team | À qualifier sur candidat / état, aucun vert automatique |
| JOB-03 | launch matching + local shortlist | À qualifier sur candidat / état, aucun vert automatique |
| ACA-01 | studio catalogue/knowledge; droits et packs offline ouverts | À qualifier sur candidat / état, aucun vert automatique |
| ACA-02 | sectors learning + launch assessment | À qualifier sur candidat / état, aucun vert automatique |
| ACA-03 | studio catalogue + launch assessment | À qualifier sur candidat / état, aucun vert automatique |
| ACA-04 | studio resource.add + canonical URL | À qualifier sur candidat / état, aucun vert automatique |
| ACA-05 | knowledge search + catalogue | À qualifier sur candidat / état, aucun vert automatique |
| ACA-06 | studio study.complete | À qualifier sur candidat / état, aucun vert automatique |
| ACA-07 | catalogue liens uniquement; licences à vérifier | À qualifier sur candidat / état, aucun vert automatique |
| ACA-08 | catalogue 1 vidéo référencée; 1500 non atteint | À qualifier sur candidat / état, aucun vert automatique |
| ACA-09 | revue éditoriale pending_review; automatisation ouverte | À qualifier sur candidat / état, aucun vert automatique |
| ACA-10 | cache local de métadonnées; aucun téléchargement vidéo | À qualifier sur candidat / état, aucun vert automatique |
| ACA-11 | coachNext liens pédagogiques; personnalisation avancée ouverte | À qualifier sur candidat / état, aucun vert automatique |
| ACA-12 | launch assessment + study | À qualifier sur candidat / état, aucun vert automatique |
| EQP-01 | supply equipment/booking/hold + assetCost | À qualifier sur candidat / état, aucun vert automatique |
| EQP-02 | launch dispute/transport + supply booking | À qualifier sur candidat / état, aucun vert automatique |
| SRV-01 | studio expert/consult + launch service/intervention | À qualifier sur candidat / état, aucun vert automatique |
| SRV-02 | launch service video brouillon; RTC absent | À qualifier sur candidat / état, aucun vert automatique |
| COM-01 | launch community/report, locaux | À qualifier sur candidat / état, aucun vert automatique |
| AI-01 | lab agronomicAdvice + knowledge + launch model; RAG absent | À qualifier sur candidat / état, aucun vert automatique |
| AI-02 | photoAdmission + launch model; vision absente | À qualifier sur candidat / état, aucun vert automatique |
| AI-03 | launch voice transcription déclarée; STT/TTS absents | À qualifier sur candidat / état, aucun vert automatique |
| AI-04 | farmTwin | À qualifier sur candidat / état, aucun vert automatique |
| AI-05 | launch forecast; backtest absent | À qualifier sur candidat / état, aucun vert automatique |
| AI-06 | lab scenario + coachNext; optimisation avancée absente | À qualifier sur candidat / état, aucun vert automatique |
| AI-07 | launch voice intention; Digital Human non intégré | À qualifier sur candidat / état, aucun vert automatique |
| AI-08 | launch model | À qualifier sur candidat / état, aucun vert automatique |
| AI-09 | launch model; entraînement/consentement dataset non opérationnels | À qualifier sur candidat / état, aucun vert automatique |
| SEC-01 | expertReadPolicy candidat + scope local; RLS absent | À qualifier sur candidat / état, aucun vert automatique |
| SEC-02 | launch profile; auth réelle absente | À qualifier sur candidat / état, aucun vert automatique |
| SEC-03 | launch privacy demande; chiffrement/export complet/effacement à construire | À qualifier sur candidat / état, aucun vert automatique |
| SEC-04 | outbox + version; audit serveur/SBOM à qualifier | À qualifier sur candidat / état, aucun vert automatique |
| SEC-05 | consentement local + launch privacy; juridique à vérifier | À qualifier sur candidat / état, aucun vert automatique |
| SEC-06 | Room import/fixtures; restore et incident à qualifier | À qualifier sur candidat / état, aucun vert automatique |
| COST-01 | règles CDC, pas achat; quotas/licences à qualifier | À qualifier sur candidat / état, aucun vert automatique |
| COST-02 | connecteurs et licences ouverts | À qualifier sur candidat / état, aucun vert automatique |
| COST-03 | architecture locale; packs/APK signé non qualifiés | À qualifier sur candidat / état, aucun vert automatique |
| COACH-01 | studio coach.create | À qualifier sur candidat / état, aucun vert automatique |
| COACH-02 | coachNext marché + launch demand | À qualifier sur candidat / état, aucun vert automatique |
| COACH-03 | launch landSearch | À qualifier sur candidat / état, aucun vert automatique |
| COACH-04 | garde foncière déclarée + launch land | À qualifier sur candidat / état, aucun vert automatique |
| COACH-05 | coachNext sol/eau + launch soil | À qualifier sur candidat / état, aucun vert automatique |
| COACH-06 | coachNext choix | À qualifier sur candidat / état, aucun vert automatique |
| COACH-07 | coach budget + launch journal | À qualifier sur candidat / état, aucun vert automatique |
| COACH-08 | coachNext préparation | À qualifier sur candidat / état, aucun vert automatique |
| COACH-09 | coachNext installation + farm | À qualifier sur candidat / état, aucun vert automatique |
| COACH-10 | coachNext suivi + doctor | À qualifier sur candidat / état, aucun vert automatique |
| COACH-11 | coachNext récolte/market | À qualifier sur candidat / état, aucun vert automatique |
| COACH-12 | coachNext commercialisation/bilan | À qualifier sur candidat / état, aucun vert automatique |
| LAB-01 | studio UI progression ZIPPLE | À qualifier sur candidat / état, aucun vert automatique |
| LAB-02 | experiment.create | À qualifier sur candidat / état, aucun vert automatique |
| LAB-03 | experiment.start témoin/variante | À qualifier sur candidat / état, aucun vert automatique |
| LAB-04 | pause/resume/close | À qualifier sur candidat / état, aucun vert automatique |
| LAB-05 | scenario + physicalScenario; modèles scientifiques absents | À qualifier sur candidat / état, aucun vert automatique |
| LAB-06 | experiment.measure hypothèses; mesures réelles à intégrer | À qualifier sur candidat / état, aucun vert automatique |
| LAB-07 | trialComparison | À qualifier sur candidat / état, aucun vert automatique |
| LAB-08 | simulation isolée; promotion à construire | À qualifier sur candidat / état, aucun vert automatique |
| LAB-09 | cycle link; autres liens à étendre | À qualifier sur candidat / état, aucun vert automatique |
| LAB-10 | grant/consult draft; collaboration lab absente | À qualifier sur candidat / état, aucun vert automatique |
| LAB-11 | cache/IndexedDB + Room partiel | À qualifier sur candidat / état, aucun vert automatique |
| LAB-12 | tests logiciels, terrain absent | À qualifier sur candidat / état, aucun vert automatique |
| EXP-01 | studio expert fictif + launch matching | À qualifier sur candidat / état, aucun vert automatique |
| EXP-02 | expertReadPolicy candidat; vérification réelle absente | À qualifier sur candidat / état, aucun vert automatique |
| EXP-03 | nearbyExperts + matching | À qualifier sur candidat / état, aucun vert automatique |
| EXP-04 | launch service mode; aucun contact réel | À qualifier sur candidat / état, aucun vert automatique |
| EXP-05 | consult draft + launch intervention | À qualifier sur candidat / état, aucun vert automatique |
| EXP-06 | grant/revoke local + expertReadPolicy candidat | À qualifier sur candidat / état, aucun vert automatique |
| EXP-07 | caseSummary + intervention; espace expert distant absent | À qualifier sur candidat / état, aucun vert automatique |
| EXP-08 | launch notification; transport réel absent | À qualifier sur candidat / état, aucun vert automatique |
| EXP-09 | launch privacy + grant; journal serveur absent | À qualifier sur candidat / état, aucun vert automatique |
| EXP-10 | careAlerts + intervention | À qualifier sur candidat / état, aucun vert automatique |
| EXP-11 | launch intervention/service; labo partagé à construire | À qualifier sur candidat / état, aucun vert automatique |
| EXP-12 | tests unitaires candidats; deux comptes réels absents | À qualifier sur candidat / état, aucun vert automatique |
## Contre-audit de la conception
43/43 surfaces du registre reconstituées de MainActivity et sections, 150/150 IDs uniques, 24/24 références matérielles et applications contextuelles, 3+5 couleurs/états accessibles, 5 onglets exactement dont le 3e central valorisé, photos autorisées, 10 micro-interactions et 18 formes de données, UNSLOP, perf/accessibilité/offline/science/sécurité. Refus de faux statut ou diagnostic autonome ; non-régression Web/PWA et métier. Les variantes futures dérivent du CDC et restent à maquetter avec preuves, pas de nombre d'écrans fictif. Aucune construction, CI, paiement, release, fusion ou déploiement déclenchés. 
