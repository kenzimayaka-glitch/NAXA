# Audit 360° des références UI/UX — NAXA TV Android
24/12/2026, avant code. Base documentaire : commit 68e5b260913807542a8f22e3cceeb0e5ec7fd096. Méthode : contre-audit distinct du benchmark fonctionnel, comparaison des surfaces et parcours, lecture des référentiels NAXA, inventaire et décodage des vidéos, cartographie exhaustive des 141 parcours connus (18 familles, 17 modules). Le prompt maître fixe une direction, pas une interface construite ou testée. 

## 1. CANAL+ : audit de l'interface et des interactions
Les cinq surfaces publiques camerounaises ont réellement été parcourues dans le navigateur le 23/12 ([preuve et limites](AUDIT_REFERENCE_CANALPLUS_CAMEROUN_2026-12-23.md)). Cette passe complète avec l'inspection visuelle de **23 images officielles distinctes** exposées par [la fiche Android Google Play](https://play.google.com/store/apps/details?hl=fr&id=com.canal.android.canal) (29 positions, 6 doublons ; captures promotionnelles de marchés/versions/formats différents, pas test Android en session Cameroun).
| Surface/position des images Google Play | Observation | Transposition et contre-audit |
|---|---|---|
| 1,7 | Créations publicitaires ; ne sont pas des écrans | Exclure des preuves de navigation, pas réutiliser images |
| 2 | Accueil mobile sombre, avatar, hero jaune, pagination, thèmes, reprise paysage, 5 onglets | Accueil éditorial NAXA après login, cinq onglets validés différents, TV centrale, pas d'autoplay |
| 3 | Grille compacte logos chaînes/prestataires, rubriques | Catalogue direct, favoris non imposés, filtre pays/langue/catégorie, identité réelle et droits |
| 4,28 | Fiche grand visuel, gradient de contraste, CTA dominant, actions compactes, synopsis | Poster → fiche → lecture, retour contextuel ; supprimer CTAs abonnement, aucun faux média |
| 5 | Épisodes, saisons, visuels/numéros/meta/synopsis, icône download dédiée | Sélection, reprise, disponibilité et qualité réelles, éligibilité download, offline |
| 6 | Profils/Kids, paramètres et déconnexion | Profil responsable/enfant, PIN, rubrique accessibilité, langue, bibliothèque, contact et réglages |
| 8–12 | Variantes tablette de mise en page | Fenêtres adaptatives, sans multiplier onglets ou réduire un desktop |
| 19–23 | TV grand écran : hero en deux zones, catégories, logos/progression rouge, mosaïque live, horaires Ce soir, genre, fiche | Même identité et règles sur mobile, guide ancré/date/horloge, plein écran natif, ne pas imposer cette géométrie TV au téléphone |
| 24–27 | Captures anciennes tablette thème clair : recherche, favoris, détail, downloads | Rendre clair/sombre également complets, pas d'écart fonctionnel |
| 29 | Exemple téléphone Mode Expert : score, onglets temps forts/compos/résultats et barres possession | Panneau Expert fondé sur données horodatées, anti-spoiler et retour lecteur, pas overlay interdit |
**Parcours observés** site CM : accueil → univers cinéma et sport ; fiche série (Deux sœurs) → saisons/épisodes/infos → fermer et retour ; guide TV → choix jour/tranche/chaîne → programme. Les captures montrent la hiérarchie des fiches et commandes, mais pas un geste réellement exécuté sur Android CM ni disponibilité par source. Le [modèle officiel CM](https://www.canalplus.com/cm/plateforme-canal-plus/) annonce Multi-Live/Mode Expert, alors que la fiche Android mise à jour le 16/12/2026 limite explicitement les deux fonctionnalités à la France métropolitaine. Ne pas affirmer équivalence Android CM. Les exigences NAXA TV sont indépendamment validées au CDC §31. [Signalements utilisateurs sur le forum officiel](https://canal-assistance.canalplus.com/fr/conversations/application-canal-android/anomalies-multiples-sur-mycanal-android/68d59a5239f1f365bc396d55) (non reproduits ici) concernant favoris et perte de contexte justifient un contrôle de retour/scroll/filtres. Pas de reprise du branding, des affiches, du catalogue, des offres ni des droits CANAL+.

## 2. Audit des 17 référentiels NAXA
14 prompts maîtres de dépôt ont été récupérés intégralement, et 3 autres prompts originaux ont été relus via leurs conversations ; les 17 produits existants ont ainsi un référentiel audité ; pour les trois prompts originaux Loyable, GrillaD, ZippLe, la preuve combine conversations d'origine et docs de dépôt, et non un fichier maître GitHub identique. Les répertoires ci-dessous et commits/blobs correspondent aux sources vérifiées.
| Application | Source lue | Exigence transférée et contextualisée |
|---|---|---|
| BootiK | FAMILLE-NAXA @9798e8c… apps/bootik/PROMPT_MAITRE_UNIFIE_UI_UX_ANDROID.md | En-tête, tiroir 2 traits, ⋮ ancré, mouvement contextualisé et preuves |
| NAXA Services | @f21e4115144efcd7f72799ec8345384b74bf57f2 apps/naxa-services/PROMPT_MAITRE_UNIFIE_UI_UX_ANDROID.md | Navigation typée, barre système, hiérarchie métier, gestes et retour |
| NAXA+ | NAXA/main docs/design/NAXA-PLUS-PROMPT-MAITRE-UI-UX-ANDROID.md (blob 879d2894…) | Création visuelle à neuf, preuve de chaque parcours et aucun faux succès |
| Loyable | Conversation prompt d'origine (texte paginé intégral) ; @e1703df0… docs/loyable/LOYABLE_CDC_EXCELLENCE_UIUX.md | Photographie exacte, fiche immersive, scroll restauré |
| GrillaD | Conversation prompt d'origine ; @202f0cd3… docs/apps/grillad/PROMPTS.md | Architecture par intention, états/indicateurs réellement persistés |
| ZippLe | Conversation prompt d'origine ; @57ae7b3c… docs/apps/zipple/qualification-immersive/DECISIONS.md | Trois rendus complets/légers/express, adaptation data, mouvement interrompable |
| Jobly | Jobly @ac5df8cef976935dfc5a319ef418e70ddefb5b6f docs/design/JOBLY-PROMPT-MAITRE-IMMERSIVE-360-20261210.md | Destination typée unique, états/alias, 200% texte, photo de profil soignée |
| WideMeet | @06d763507c25e2efbfd6027ed1e351ca5ed90512 docs/widemeet/PROMPT_MAITRE_UI_UX_ANDROID_WIDEMEET.md | Attente, preview micro/caméra, rôle modérateur, interruption pour 3 invités |
| Cotiz | @700437af0d03b4b9295efa89169f3715f8ba4f9c docs/apps/cotiz/PROMPT_MAITRE_UI_UX_ANDROID_COTIZ.md | Droits, refus, files/reprise, confirmations réelles |
| Kiosko | @33f13f12511a065a5688814481a2c281f10c5da6 docs/apps/kiosko/PROMPT_MAITRE_UI_UX_ANDROID_KIOSKO.md | Parcours rapides, preuves persistées, offline distinct |
| NAXA Hôtel | @ea2627012751b61864835d0a2dc2a40c6112a3de docs/apps/naxa-hotel/PROMPT_MAITRE_UI_UX_ANDROID_NAXA_HOTEL.md | Photo/galerie, immersion fiche, hiérarchie émotionnelle |
| Campus237 | @724e4f19… docs/apps/campus237/PROMPT_MAITRE_UI_UX_ANDROID_CAMPUS237.md | Adaptation par profil/âge, maquettes/états, Kids |
| Agricolte | @c0694242… docs/apps/kultiva/PROMPT_MAITRE_UI_UX_ANDROID_AGRICOLTE.md | Faible signal, état ancien distinct, accès alternatives |
| NAXA 360 | @571396fe… docs/naxa360/PROMPT_MAITRE_UI_UX_ANDROID_NAXA360.md | Mesures datées, drill-down et rôles existants |
| NAXA RH | @25a75df5… docs/naxa-rh/PROMPT_MAITRE_UI_UX_ANDROID_NAXA_RH.md | Droits et états persistés, accès selon scope |
| NAXA Security | @910d0b60… docs/naxa-security/PROMPT_MAITRE_UI_UX_ANDROID_NAXA_SECURITY.md | Consentement et incidents, réseau faible, pas de fausse présence |
| My NAXA | @5c7de23b… docs/naxa-control/PROMPT_MAITRE_UI_UX_ANDROID_MY_NAXA.md | Six rôles déjà connus, administration/régie/Audience 360 dans My NAXA |

Référentiel transversal [UNSLOP Android @32f0c2dae7d943f3753948e0a8c3543be64654be](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/32f0c2dae7d943f3753948e0a8c3543be64654be/docs/PROMPT_MAITRE_TRANSVERSAL_UNSLOP_ANDROID.md), blob 568b92c… : supprimer chevrons systématiques, faux statuts système, liserés/halos, cartes imbriquées, néon/blobs/verre systématiques, pastilles sans sens, graphiques sans unité/source, jargon/placeholder/texte IA, cascades auto-motion. Conserver focus, tri, action et alternatives. Niveau d'exigence : 48 dp, AA, 200% police, TalkBack, thèmes, FR/EN et langues approuvées, Predictive Back confirmé/annulé, mouvement inverse/interrompable, Edge-to-Edge, Navigation 3, Kotlin+Compose+Material 3, preuve par route/profil/état/candidat. L'héritage concerne l'exigence, pas les écrans métier ni les palettes. Les anciens prompts à quatre onglets n'annulent pas la règle spécifique des cinq onglets NAXA TV avec centre TV. Motion typique des références 80–180 ms feedback, 150–250 ms sélection, 250–450 ms écran, jusqu'à 600 ms uniquement immersion non bloquante ; ajuster au contenu média et aux mesures. 

## 3. Vidéos GitHub : 12/12 références visuelles vérifiées
[VIDÉOS du dépôt](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/tree/9798e8c819345af22bb5b9a5122118876c145889/VIDEOS), arbre non tronqué ; mêmes 12 blobs sur docs/naxa-tv @68e5b260. Récupération réelle des fichiers, FFprobe durée/taille et 9 photogrammes temporels par clip (108 images plus échantillons Clic Droit). H.264/AAC, 720×1280 sauf Dark Mode 716×930. Visionnage échantillonné, pas mesure de performances Android, pas preuve d'une interaction exécutable ni audit complet audio.
| Référence · durée · blob abrégé | Observations temporelles | Application NAXA TV / exclusion |
|---|---|---|
| Clic Droit · 43,818s · 3a07df43 | Heart liquide 6,8s ; toggle 7s ; segmented 11s ; search 15s ; menu 18,7s ; skeleton 22s ; morph CTA 26s ; hold 31s ; magnetic 36s ; velocity tilt 40s | Favoris, thèmes/Éco, filtre EPG, recherche, ⋮ ancré, chargement, statut confirmé, suppression accessible, feedback et scrubbing sans déplacer cible |
| Code&Chill OTP · 5,412s · d74e4bbb | cases/chiffres 0–2s, orbite 2,6–4,4, succès 5,1 | Auth/PIN si prévus ; uniquement après confirmation réelle ; nombre de chiffres non importé |
| Liquid login · 5,226s · cf6818f6 | aller et retour login/inscription, voile 2–2,6s | Transition réversible, état clavier/texte, réduire mouvement |
| Delete button · 9,081s · 613f5cb3 | absorption du texte 1,4–3,4 et 5,4–7,5 | Retirer favori, annuler/supprimer ; confirmation/undo quand permis |
| Dark mode · 18,554s · f8085640 | profils clair/sombre 7–15, accueil sombre 17,3 | Thème réel et contraste/focus, aucun flash |
| Live tracking · 20,412s · be6437b3 | liste et suivi 0,9–16,8, retour 19,1 | État download/enregistrement/file live, pas de fausse carte |
| Ticket Express · 19,065s · ae458309 | scan panier 0,8–9,3, QR 11,4, ticket 13,6–15,7 | Feedback progressif ; scan vente/QR paiement/impression hors métier TV |
| Kree8 · 10,102s · ae0b9384 | hero produit, parallax 2,7–3,8, fiche 7–9 | Hero réel et affiche→fiche, effet léger non bloquant |
| Sabir Doctor · 73,633s · 451eb0c1 | splash, liste, fiche 19,6–27,8, calendrier vers 36, graphiques 44–60 | Guide/rappels, hiérarchie fiche et sport/audience avec données vraies |
| Pizza · 13,539s · d1db9c51 | sélecteur direct 0,6–9,6, four vers 11 | Sélecteur Multi-Live/Ma soirée, jeux ; pas de caisse/menu |
| Wueprey · 25,025s · 09dc4394 | QR, hub action 6,7, fidélité puis commande | Hub et action confirmée ; QR/points/commande hors TV |
| Zee Palm Booking · 18,044s · b993ad6c | accueil photo 2,8–6,8, transition fiche 8,8, retour 14,8–16,8 | Shared element affiche→fiche, scroll conservé, CTA stable |
Autres dépôts : NAXA main n'a pas de MP4 de référence (docs/videos/README.md sans clips) ; Jobly main @fb120e237c54f2f5c832625af7664a83f792a91f contient 109 assets vidéo J'IA (54 paires MP4/WebM et un ambient loop), **pas** un lot de vidéos UI/UX de référence ; non visionnés comme tels, hors inventaire source. 

## 4. Vidéos du stockage ChatGPT
Inventaire exhaustif de 95 MP4 (81 importés, 14 générés) sur 5 pages ; SHA-256 intégral sur les fichiers décodés : **37 séquences distinctes, 58 duplicatas binaires**, 156 photogrammes réellement examinés (4 par séquence à 6/32/60/88% de durée + 8 sur Cléa). Les hash SHA256 abrégés ci-dessous identifient les médias, pas les fichiers privés. Cela ne constitue pas une lecture image-par-image ou une mesure FPS. Les 9 correspondances de préfixes SHA blob Git / SHA1 Git calculé localement (OTP, liquid login, delete, dark, tracking, Kree8, POS, Sabir, Booking) indiquent recoupement des corpus ; ne pas additionner naïvement 12 et 37 ni certifier le total intersources sans rapprochement intégral.
| # · Séquence | Durée(s) | SHA256 (préfixe) | Occurrences | Enseignement et limite |
|---|---:|---|---:|---|
| 01 Cléa | 25,7 | 304231892f82 | 1 | Feedback, undo, raccourcis et reprise ; 8 réflexes vérifiés en détail |
| 02 OTP orbit | 5,4 | 002723cfc6c5 | 4 | Succès OTP uniquement après réponse réelle |
| 03 Liquid login | 5,2 | 35ea669fda52 | 5 | Connexion/inscription réversible, focus |
| 04 Delete label | 9,1 | c48e7be84cca | 4 | Suppression et annuler, aucun faux succès |
| 05 Dark Mode | 18,6 | 3466a38679cc | 7 | Thèmes complets, mêmes états/scroll |
| 06 Tracking | 20,4 | bc4a220f3790 | 9 | Suivi réel des enregistrements/téléchargements, pas carte fictive |
| 07 Azhar navigation | 51,7 | 387e29dd9964 | 1 | Onglets et gestes locaux, garder 5 onglets TV |
| 08 Divan multiscreen | 7,0 | aa9fd14895a3 | 3 | Adaptation tablette/portrait/paysage, pas continuité TV supposée |
| 09 FideleFlow | 61,2 | 7328d1df825c | 1 | Rappel opt-in, pas géosollicitation intrusive |
| 10 Fidélia | 46,6 | 3911056cf37e | 1 | Simplicité geste et retour, fidélité exclue |
| 11 Billing POS | 19,1 | a25cdc77c9fb | 3 | Preuve état réel, paiement hors périmètre |
| 12 Ilias Miah | 22,0 | 41b30457bc4a | 3 | Synthèse/alertes régie datées, pas crypto |
| 13 Kree8 | 10,1 | 36ca79d273a4 | 7 | Image→fiche, geste réversible, pas 3D gratuite |
| 14 LOYABLE Android | 28,5 | 0ed7c1f41922 | 1 | Identité de photo, contexte/historique de l'action |
| 15 MINT Labs | 27,5 | 1d4c2298cc0f | 1 | Hiérarchie éditoriale et contraste |
| 16 Maxence Foulon | 30,0 | 8e9dcd638e92 | 1 | Retour et consentement, pas fidélité QR |
| 17 NAXA Compose | 3,2 | d845f40ae2bf | 1 | Accès→accueil→recherche, image authentique |
| 18 NAXA Reference mobile | 4,4 | eb8cbc54e759 | 1 | Hero et collections, palette propre |
| 19 Services Android | 38,2 | c4369b2cf66a | 1 | Onglets stables, actions contextuelles, pas dashboard générique |
| 20 NAXA Transition 1200 | 4,4 | 2e5065798b41 | 1 | Composition fenêtre large |
| 21 NAXA Transition 390 | 4,4 | 5ac8dbad6326 | 1 | Mobile dense lisible, filtres/retour |
| 22 NAXA Vitrine épurée | 4,3 | bb7e9b45515a | 1 | Hero simple, CTA distinct |
| 23 Panthera Cards | 84,6 | 4ff01ef2c802 | 1 | Consentement et identité, pas carte/monétisation |
| 24 Revoila | 46,3 | ca0198ef5211 | 1 | Accès direct, pas wallet |
| 25 Sabir Doctor | 73,6 | 524ee596c366 | 11 | Fiche, indicateurs lisibles, pas médical |
| 26 SkillU | 13,8 | cf8e024fea48 | 2 | Onboarding photo et progression, pas formation |
| 27 Web Designer | 27,1 | d2fc3569c1c2 | 1 | Sections éditoriales et contraste, pas copie de site |
| 28 Wueprey | 25,0 | 1b8afcb94ddd | 1 | Hub et confirmation vraie, pas QR/table |
| 29 ZIPPLE Android 35-3D | 24,7 | 1171ee3c033e | 1 | Aperçu, rotation/zoom/fermeture, éviter blanc |
| 30 ZIPPLE Android 6b6aef08 | 72,5 | f6c24d38c333 | 1 | Lancement/blanc/retour : référence QA négative |
| 31 ZIPPLE Parcours QR 3D | 41,2 | 87424917aa04 | 1 | Sélections persistées et fermeture, pas 3D imposée |
| 32 ZIPPLE QR 3D | 10,7 | 32bd5a47a2db | 1 | Carte→aperçu et retour, pas 3D imposée |
| 33 ZIPPLE Service Android 35 | 41,6 | 3c816a3b7c25 | 1 | Dialog→détail/état vide ; blancs à rejeter |
| 34 ZIPPLE Univers QR | 40,9 | c2d2206459eb | 1 | Sélection univers, retour/repli honnête |
| 35 Zee Booking | 18,0 | 9c4bea52281b | 12 | Photo→fiche exacte→confirmation |
| 36 Zee Uber Eats | 18,0 | 00f9d5af46d5 | 1 | Hero→fiche→suivi, état et action cohérents |
| 37 Loyable Theme | 4,2 | 48581776a53e | 1 | Maintien formulaire jour/nuit, flash noir à exclure |
Cléa (2,8 / 5,5 / 8,2 / 11,2 / 14,2 / 17,2 / 20,2 / 23,3 secondes) : recherche immédiate (Cmd+K sur clavier physique si pertinent), auto-enregistrement préférences/brouillons (pas PVR fictif), annuler envoi avant opération si possible, skeleton à géométrie stable, raccourcis visibles, édition directe, reprise au bon endroit et exemple prérempli seulement en démo indiquée. Aucune vidéo ne donne licence sur ses visuels/musiques ni droit d'alimenter le catalogue. Les clips démontrant des blancs ou des écrans de test servent au contre-audit, pas de finalité à reproduire.

## 5. Cartographie et contre-audit
Le [registre UI/UX](recensement/MATRICE_UI_UX_ANDROID_NAXA_TV.tsv) conserve l'identifiant, famille, modules/recettes, acteurs, parcours nominal, variantes/sortie de chaque obligation P001–P141 et ajoute surfaces logiques, règle UI et preuve de sortie. Chaque route proposée n'est pas une route de code. Les feuilles/panneaux et états ne sont pas artificiellement déclarés pages. P001–P133 préservés, P134–141 déjà validés. Le [prompt maître](PROMPT_MAITRE_UI_UX_ANDROID_NAXA_TV.md) précise palette originale proposée, 5 onglets, architecture native, expérience par famille, effets, /unslop, qualité et recette. Les 17 modules, 18 familles, droits, économie, compte gratuit, 512 candidats et six rôles My NAXA demeurent inchangés.
Contre-audit : vérifier identité et droits artwork/lecture au clic, retour et scroll, EPG temporalité, distinction rappel/replay/record/download, capacité vrai lecteur, cache hors ligne sous licence, Multi-Live ≠ invités ≠ watch party, expert/score honnête, enfant filtré avant affichage, régie staff distincte du spectateur, audience et quotas réels, clair/sombre, 200% texte, TalkBack et retrait des animations. Tous les critères de rendu/gestes restent à qualifier sur le candidat futur ; aucune maquette, image promotionnelle ou photogramme ne constitue une preuve de fonctionnement NAXA TV. Aucune implémentation, déploiement ni dépense.

## 6. Contre-audit exécuté AVANT consolidation de la direction (24/12)
Base fonctionnelle 68e5b260… ; lecture comparée stricte des lignes du registre et de la matrice proposée.
| Contrôle contradictoire | Verdict et correction appliquée |
|---|---|
| Couverture fonctionnelle | 141/141 IDs, même ordre et 8 champs d'origine identiques ; 18 familles et 17 modules maintenus. Matrice de 12 colonnes cohérente, chaque ligne a surface, intention, recette attendue et statut ouvert. |
| Confusion routes/écrans | 163 clés de surfaces distinctes (120 client, 43 staff), incluent panneaux/feuilles/états, non APK et non nombre de pages codées. Les références alternatives sont séparées dans la matrice. |
| Frontière administrative | Les 43 surfaces staff vivent dans My NAXA, aucun nouveau rôle ou nouvel onglet client. |
| Benchmark marché/appareil | Les 23 images sont officielles mais promotionnelles ; les cinq surfaces sont observations web CM ; pas de revendication de test Android authentifié. Multi-Live/Expert limités au marché France dans la fiche Android malgré annonce CM : exigence NAXA distincte. |
| Exhaustivité des références | 17 prompts (14 dépôt, 3 conversations) + UNSLOP transversal. 12/12 clips dépôt, 95/95 fichiers Library recensés et décodés, 37 uniques, 58 doublons binaires ; échantillonnage 108+ et 156 images, sans prétendre visionnage image par image. Pas de total intersources gonflé ni assets avatar Jobly assimilés à des clips de référence. |
| Contraste palette | Calcul luminance sRGB : or/ivoire 1,38:1, ambre/ivoire 4,34:1 ; ardoise/jade/carmin sur nuit 3,65/3,19/3,13:1 échouent texte normal AA. Prompt corrigé avec variantes de tons (6 paires contrastées 5,97–10,67:1) et encre nuit sur or (12,16:1) ; surfaces sur affiches devront être testées sur rendu. |
| Mouvement | Dix effets Clic Droit réconciliés, y compris toggle et menu ancré ; aucune animation de succès avant réponse. Alternative sans mouvement, focus, interruption et véritable geste système. |
| /unslop | Ajout registre par destination/profil/état, photo sans contour, pas de CTA/jargon génériques, pas de faux statut, absence ≠ zéro, silhouettes et images réelles, audit avant/après. |
| Restrictions et économie | TV centrale vraie, compte obligatoire, accueil global, pas PWA, données faibles, ma soirée et Kids, enregistrement et téléchargements conditionnés, régie et flux autorisés. Refus explicite plutôt qu'imitation des options CANAL+. Pas de paiement ou source ouverte par cette passe. |
| Maquettes et tests | Cahier et prompt de conception uniquement ; maquettes haute fidélité/storyboards et tests réels restent à réaliser à la phase suivante. Ne pas présenter la conformité documentaire comme mise au vert logiciel. |
**Résultat du contre-audit :** les écarts documentaires identifiés ont été corrigés dans le prompt avant sauvegarde. Direction proposée, palette candidate et matrice traçable prêtes pour validation, aucune construction de code. Aucune preuve de droits/lecture supplémentaire. 

## 7. Arbitrage charte graphique validé (24/12 à 00 h 23)
Palette validée par Mayak le 24/12/2026 à 00 h 23 : trois couleurs principales (bleu nuit #111B35, jaune canari #F9D923, ivoire #FFFDF6), cinq secondaires (ardoise #66758D, jade #177A50, carmin #C52F42, turquoise #21A9B4, ambre #B56300), **noir profond #000000** comme neutre structurel additionnel pour le lecteur, l'arrière-plan cinéma et les transitions vers le plein écran. Le bleu nuit demeure le fond de navigation et des surfaces éditoriales, le noir n'est ni une couleur de statut ni une quatrième couleur principale. Mode nuit par défaut à la première ouverture, mode jour/système et préférences préservés. Les tons de contraste corrigés restent applicables, contrôler texte/commandes sur le noir et les affiches, jamais de flash noir accidentel. Aucun logo ni contenu tiers inventés.
Contre-audit : le noir distingue l'espace de visionnage de l'espace de découverte ; les 3+5 restent inchangés, avec noir fonctionnel additionnel. Le contraste théorique blanc ivoire/noir dépasse 20:1 et le contraste des overlays doit encore être mesuré sur média réel. Aucune simulation de conformité du rendu.


## 8. Contre-audit de l’identité et de l’affiche validées
Direction visuelle validée par Mayak le 24/12/2026 : **logo NAXA TV bleu nuit/jaune canari/blanc ivoire sur fond noir, avec le symbole de lecture et le slogan « Le divertissement sans frontières »**. Dernière variante envoyée à 00 h 55 (version au bleu plus lumineux) retenue comme référence de logo à préserver : image 1600×1600, typographie Naxa blanche, TV jaune, symbole triangulaire rubané bleu et or. Ne pas reprendre l'ancienne variante multicolore rose/violet. Prévoir futures déclinaisons vectorielles, fond transparent, claire/sombre, icône adaptive Android composée du symbole seul, version sans slogan aux petits formats, contraste et marge optique ; conserver sa silhouette et le dessin, pas de réinvention. La charte 3 principales #111B35/#F9D923/#FFFDF6, 5 secondaires et noir #000000 reste intacte ; les nuances du dégradé du symbole ne deviennent pas des couleurs supplémentaires d'interface. Ne pas présenter une version vectorielle non créée comme existante.
**Affiche de référence Web/UI (2048×1152)** : composition cinématographique avec en-tête sombre, grand hero panoramique (texte blanc ivoire et CTA jaune, image personnage à droite fondue dans le fond), trois niveaux de titre/méta/synopsis, action principale Regarder, secondaire Ma liste, carousel, rangées horizontales de vignettes larges, collections tendances/films, recherche et profil. Retenir le rythme, cadrage, densité, hiérarchie et contraste. Remplacer le logo multicolore de l'affiche par la dernière variante validée ; garder les cinq onglets natifs Android Accueil/Replay/TV centrale/Radio/Mon espace, ne pas recopier les six liens desktop. Web/PWA responsive après Android avec même identité. Les titres, NAXA Original, #1, LIVE, Ligue des Champions, affiches, 4K, App Store/Google Play et promesses d'équipements de cette maquette sont illustratifs et non preuves de catalogue, droit, qualité ou disponibilité ; ne jamais les publier sans qualification. Retirer mentions boutiques et 4K non confirmées ; aucun titre/pays/score/rang fictif. Le logo et l'affiche sont des références privées du compte (pas de publication des JPEG dans le dépôt public) ; le document fixe leurs couleurs, composition et règles de finalité.
Les 203 parcours et 244 surfaces logiques restent inchangés. Aucun code, maquette opérationnelle, publication des visuels ou déploiement.

## 9. Contre-audit d'alignement du prompt maître et des interfaces
Alignement intégral du prompt : P001–P203 et S001–S244 (198 client / 46 My NAXA) ; 203 parcours couverts exactement, 244 interfaces sans orphelin, cinq racines, 18 familles, 17 modules ; Feuille 26 ; Page 180 ; État 10 ; Panneau 22 ; Racine 5 ; Composant 1. Règles FR/EN/AR, Web/PWA après Android, et exigences depuis TOUR/SOC/NOT/CAST/OFF/LANG incluses. Logo de référence commité par Mayak : [IMG-20261224-WA4689.jpg](IMG-20261224-WA4689.jpg), blob eea9fa4e1d0b531c4176c6c951024ad9d4c06752, vérifié sur branche. La précédente mention « non publié » est historique et est remplacée pour le logo uniquement ; l'affiche reste référence privée. Aucune interface exécutée ni code.
Vérifications : 203/203 lignes source identiques aux huit colonnes métier et douze UI d'origine, plus deux colonnes de traçabilité ; 244 IDs uniques avec compositions spécifiques, actions, états et preuve, tous associés à au moins un parcours ; toutes clés de la matrice résolues (aucune surface ajoutée ou orpheline), cinq racines correctes et staff 46. Correction des anciens nombres historiques, langues et périmètre Web/PWA, logo effectivement commité. Aucune maquette ou qualification graphique prétendue.

## 10. Contre-audit de l'extension UPDATE
207 parcours P001–P207 (203 conservés + 4 nouveaux), 252 surfaces S001–S252 (203 client / 49 My NAXA), 17 modules et 18 familles, 5 onglets. UPDATE01–04 ouverts. Aucun code, diffusion ni installation exécuté.
Anciennes lignes et identifiants intacts, +4 obligations et +8 surfaces reliées, réutilisation profile/settings et notification/detail. Vérification 8/14/15 colonnes et liaison P↔S. Ne pas confondre contenu rechargé via CMS et logiciel signé. Aucune preuve de test logiciel.
