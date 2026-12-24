# Loyable Android • 21 décembre 2026
Base 75dfe4a0, [13 parcours précédemment validés](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/48979105375). Préserver ebc08bfc, [trois échecs](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/48981547696) et la continuité ff1daf3a. Navigation 3 isolée SDK 36, minimum 26. Un intégrateur pour MainActivity, thème et tests.
## Inventaire avant modification
Entrées publiques, annonce, QR, lien de quittance, invitation, notification et reprise verrouillée. Bailleur et locataire ont cinq racines. Gestionnaire, associé, concierge, support et personnel central gardent les surfaces attribuées. Le serveur arbitre les droits. Sur chaque changement de session, exclure les données précédentes. Les portails sans installation restent externes. Pas de nouveaux raccordements, états des lieux ou géolocalisation.
### Destinations secondaires et formulaires
- NOTIFICATIONS bailleur et locataire
- ARCHIVE bailleur et locataire
- SUPPORT bailleur et locataire
- FAQ bailleur et locataire
- BACKUP bailleur seul
- SECURITY bailleur seul
- SUBSCRIPTION bailleur seul
- COLLABORATORS bailleur seul
- Marketplace immobilière "owner","tenant","manager","publisher","support"
- Mes annonces immobilières "owner"
- Publications assistées "publisher","support"
- Recherche de prestataires "owner","manager"
- Centre de maintenance "owner","manager","concierge"
- Missions prestataires "owner","manager"
- Messagerie de mission "owner","manager"
- Vidéosurveillance NAXA SECURITY "owner","manager"
- Règlements externes des publications "support"
### Composants Compose à contrôler
- ActivationV2.kt  ·  ActivationV2Dialog
- ApproximateLocation.kt  ·  ApproximateLocationButton
- ArchitecturePanel.kt  ·  ArchChoice, ArchCheck, ArchField, AssociateReport, AssociatePanel, ArchitecturePanel, ManagerPanel, PremiumEntitlementPanel, ManagerDelegatedActions, SupervisionTaskPanel
- B5Pages.kt  ·  B5Pages, B5Entry, B5PageBody, B5PublicMarketplace
- BillingPanel.kt  ·  BillingPanel
- CollaboratorWorkspace.kt  ·  CollaboratorWorkspace
- HomeV2.kt  ·  LoyableTenantHomeSummary, TenantHomeReceipt, ReceiptStoryCard
- LandlordQrPanel.kt  ·  LandlordQrPanel
- LivingDesignSystem.kt  ·  LivingSectionTitle, LivingOfferCard, LivingChoice, LivingRecord, LivingMetricProgress, LivingMetricGroup, LivingStatePanel, LivingListingSummary, LivingReadoutGroup, LivingDestinationGrid
- LivingFocus.kt  ·  Modifier, LivingFocusedModule
- LivingHangingLamp.kt  ·  LivingHangingLamp
- LivingMotion.kt  ·  livingMotionEnabled, LivingDetailReveal
- LivingProfileCamera.kt  ·  LivingProfileCamera
- LivingProfilePhoto.kt  ·  LivingProfileAvatar, LivingProfilePhoto
- LivingSkeleton.kt  ·  LivingSkeletonBlock, LivingDashboardSkeleton, LivingListSkeleton
- LoyableAttachments.kt  ·  LoyableAttachments
- LoyablePushService.kt  ·  LoyablePushRegistration
- LoyableStartup.kt  ·  LoyableStartup
- LoyableSupportMedia.kt  ·  LoyableSupportMedia
- LoyableTheme.kt  ·  LoyableModule
- LoyableTransverse.kt  ·  LoyableFaq, LoyableTransverse
- LoyableVideo.kt  ·  LoyableVideo
- MainActivity.kt  ·  LoyableEntry, EntryBrand, EntryHeader, Menu, Brand, Actions, LivingRouteHost, LocalPinPanel, LoyableLanguageMenu, LoyableLoginHero, LoyableLoginFrame, LoyableEditorialPhoto, LoyableNavIcon, LivingQuickActions, LivingQuickAction, Modifier, LivingContextMenu
- MaintenanceFollowup.kt  ·  MaintenanceFollowup
- MaintenanceReview.kt  ·  MaintenanceReview, MaintenanceReviewBody
- MarketNativeDetail.kt  ·  MarketNativeDetail, MarketNativeDetail, controls
- MarketOwnerPanel.kt  ·  OwnerGps, MarketOwnerPanel
- OfflineSummary.kt  ·  OfflineSummaryPanel
- OwnerAccounts.kt  ·  OwnerAccounts
- OwnerBackupPanel.kt  ·  OwnerBackupPanel
- OwnerInsightPanel.kt  ·  OwnerInsightPanel
- OwnerRentPhoto.kt  ·  OwnerRentPhoto
- PrivateDraft.kt  ·  PrivateDraftPanel
- PropertyAdvanced.kt  ·  PropertyAdvanced, choices, field, check, channels, refreshAction, destinations, RentDeclarationSection
- PropertyDraftPanel.kt  ·  PropertyDraftPanel
- PropertyFinance.kt  ·  PropertyFinance, field, choice
- PropertyWorkspace.kt  ·  PropertyWorkspace, choice, field, compactChoice, workspaceCreate, sitePicker, propertyName, workspaceTab0, workspaceTab1, workspaceTab2, workspaceTab3, workspaceTab4
- ReceiptArchive.kt  ·  ReceiptArchive, download, sharePdf, ReceiptHistory
- SupportAccounts.kt  ·  SupportAccounts
- TenantAccounts.kt  ·  TenantAccounts, TenantMemberships, TenantMembershipPanel
- TenantDossiers.kt  ·  TenantDossiers, TenantHousingCards, TenantDossierSummary
## Scénarios et preuves à obtenir
Utiliser deux portefeuilles isolés, deux sites, dossier autorisé A et dossier interdit B. Pour chaque surface appliquer chargement, absence de données, lecture, perte réseau, refus, expiration, retrait, reprise, conflit et confirmation quand applicable. Capturer rôle, site, bien pseudonymisé, état, geste, langue, thème, SHA, empreinte APK et résultat relu. Aucune ligne ci-dessus ne constitue une réception visuelle.
## Découpage des interactions
- Annonce → photo choisie → fermeture. Conserver image, index, position. Sans mouvement garder l’image fixe. En cas de retrait ne pas ouvrir une autre annonce.
- Bailleur → biens → dossier → retour. Garder sélection et défilement. Changer de compte doit invalider le contexte.
- Locataire → loyers → justificatif. Montant et référence après lecture du document, refus visible si accès retiré. Ne pas assimiler déclaration et règlement.
- Intervention → sélection → décision explicite → historique relu. Les dates viennent de la source, aucune progression temporelle simulée.
- Compte → archives, assistance ou sauvegarde selon droit. Fermer le panneau sans validation. Annuler Retour à mi-course puis vérifier la reprise.
## Références
Échantillonnage de dix images régulièrement espacées par fichier, main 9798e8c8. Les temps indiquent des images examinées, pas une mesure de fluidité.
- Clic_Droit___10_animations_que_l’IA_ne_fait_pas__sauf_si_tu_lui_demandes____laquelle_tu_ajoutes_en_premier___#webdesign_#animation_#ui_#claude_#sitewe(720p).mp4 19,7 s • menu ancré et chargement, actions du dossier
- Code___Chill___4_boxes._One_ring._Zero_dependencies._🌀__Type_the_last_digit_and_the_row_curls_onto_an_orbit,_spins_a_turn_and_a_quarter,_and_screws_d(720p).mp4 3,5 s • orbite écartée du code local, aucune nouvelle étape
- Code___Chill___Liquid_login_form_animation_💧__🛒_codeandchill.store_components_orbis__#loginform_#uianimation_#microinteractions_#frontend_#webdesign(720p).mp4 2,3 s • connexion, préserver le clavier et les champs
- Code___Chill___This_delete_button_eats_its_own_label._🗑️__Every_letter_falls_in,_the_bin_fills,_one_ring_seals_it._Done.__#microinteractions_#cssanim(720p).mp4 5,9 s • suppression, attendre la réponse réelle
- DailyFlutterUI___The_Dark_Mode_Transformation_Is_INSANE_🤯_#flutterdeveloper_#flutter_#programming_#coding___Instagram(720p).mp4 17,7 s • conserver la liste lors du changement de thème
- DailyFlutterUI___This_Live_Tracking_UI_is_TOO_SMOOTH_🤯_#flutterdeveloper_#flutter_#programming_#coding___Instagram(720p).mp4 9,2 s • rapprocher contexte et suivi, sans carte inventée
- Flutter____App____UI_Design___Flutter_Billing_App__Barcode_Scan___Print_Receipt___I_built_an_Offline-First_POS___Billing_App_using_Flutter_for_small__(720p).mp4 14,3 s • quittance, séparer aperçu et export
- Kree8_Studios___🌟Designing_an_Immersive_Beauty_Cream_Mobile_Landing_Page_🌟__WE_ARE_NOW_AVAILABLE_FOR_WORK__📧_Hit_the_DM_or_mail_us_at_contact@sprrr(720p).mp4 5,6 s • profondeur limitée à la photo de découverte
- Sabir_Developer___Doctor_App_In_Flutter_👨‍⚕️___Instagram(720p).mp4 47,8 s • confirmation après action sur échéance
- UX_UI_Brainy___Every_ordering_app_shows_a_list._This_one_lets_your_customers_build_the_pizza.__Drag_the_toppings,_pick_the_size,_fire_it_in_the_oven,.(720p).mp4 7,4 s • choix progressif des filtres existants
- Wueprey___Most_guests_visit_once._Here’s_how_you_bring_them_back.__One_code_on_every_table._Guests_scan_or_tap,_and_get_your_menu,_Wi‑Fi,_a_loyalty...(720p).mp4 3,8 s • accès direct par QR, aucune fidélité ajoutée
- Zee_Palm_Labs___Comment_“CODE”_for_Code_👇__This_Booking_App_UI_is_TOO_SMOOTH_🏝️✨__#flutterdeveloper_#flutter_#programming_#coding___Instagram(720p).mp4 9,9 s • fiche ouverte sur la photo de la liste

## Révision de la connexion et de la réception
Le [répertoire des maquettes](maquettes-android.html) s’ouvre depuis le dépôt extrait avec les ressources d’origine. Les 37 vues et 11 variantes communes sont des études statiques, sans équivalence avec une recette Android ni avec la couverture de tous les sous-écrans. Les données y sont uniquement illustratives. Le script check-immersive.py contrôle 407 compositions de texte, les états de refus, les cinq destinations et 14 contrastes de palette (minimum 5,60 sur fond de référence). Aucun contrôle de chevauchement ne peut en être déduit.
Les captures historiques de 75dfe4a0 montrent quatre onglets, le bandeau de slogans et les anciennes couleurs. La nouvelle recette impose cinq cibles de 48 dp, le maintien au second appui et dix captures supplémentaires anglais/sombre. Le document des conditions est le texte embarqué du dépôt 2026-11-v1 en français ou anglais. Aucun enregistrement d’acceptation, changement d’autorisation ou de qualification juridique dans ce travail de présentation.
## Choix de mouvement
- LiquidHeart, VelocityTiltSlider et MagneticButton écartés en l’absence de favori à remplir, curseur pertinent ou survol tactile.
- SquashToggle et OriginMenu utilisent les retours Material du sélecteur et du menu ancré. Aucun second effet superposé.
- SegmentedControl et ExpandingSearchBar restent à évaluer sur les vues de loyers et la recherche, notamment au clavier agrandi.
- SkeletonReveal conserve les emplacements de chargement existants. MorphingButton utilise l’attente réelle de connexion. HoldToConfirm n’ajoute pas de maintien aux décisions explicites.
- Montants financiers immédiats et tabulaires. Occupation rapportée au total strictement positif. Les deux périodes des loyers imputés partagent une échelle, avec dates et valeurs exactes. L’historique d’intervention affiche uniquement les événements retournés. L’attente indéterminée n’avance pas les étapes.
- Pas de seuil, de cible, de capacité liquide ou de série continue déduite de deux mois. Les variantes circulaires, demi-jauges, anneaux, secteurs et empilements dupliqueraient ici les ratios. Pas de calendrier de densité sans série journalière qualifiée. Les cartes et tracés ne disposent pas ici d’un flux de positions autorisé. Les mesures physiques, le geste prédictif interrompu et la lecture TalkBack ne sont pas exécutés.
