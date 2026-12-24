# PROMPT MAÎTRE UNIFIÉ — Refonte immersive UI/UX Android BootiK

> Référentiel : [texte source NAXA Services conservé mot pour mot](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/4653c8218f7ec00dd6cf422d36a438ef5ad6954b/apps/naxa-services/PROMPT_MAITRE_UNIFIE_UI_UX_ANDROID_TEXTE_SOURCE.txt). Cette adaptation BootiK ne modifie pas le texte source. Les directives d’exécution ci-dessous s’appliquent à la future passe autorisée ; l’enregistrement du document n’est pas un lancement.

 
## 1. Mandat
 
Refonds intégralement l’expérience **Android native de BootiK**. Commence au dernier candidat BootiK vérifié, sans recommencer ce qui est déjà acquis. Exécute la refonte **en une seule passe**, sans pause de routine, et avance **en parallèle des chantiers BootiK déjà ouverts** que tu peux corriger, raccorder ou qualifier sans Mayak. La refonte concerne Android uniquement : ne refonds pas le Web, la PWA ni d’autres applications. Un correctif Web ou serveur déjà autorisé dans un chantier en cours reste un lot distinct.
 
Mobilise selon le besoin le Product Designer, l’UX Architect, le directeur artistique, le Motion Designer, l’ingénieur Android natif, le spécialiste de l’accessibilité, l’architecte métier des commerce de détail et distribution B2B et le responsable des recettes. Confronte chaque nouvelle page, chaque composant et chaque mouvement à ce prompt, aux vidéos et à la direction artistique. Ne modifie pas un élément sans rapport avec le chantier traité.
 
**Résultat attendu :** une application où le blanc, le bleu nuit et l’orange donnent une identité nette au commerce de terrain, immersive jusque dans ses détails, aussi agréable à découvrir que rapide à utiliser en plein service. **Cinq onglets dans la barre de navigation inférieure sont obligatoires. Détermine toi-même lesquels, à partir des parcours et des droits réels. Ne demande pas à Mayak de les choisir.**
 
## 2. Conception à neuf, continuité métier
 
Ne prends pas l’ancienne interface comme référence visuelle, ergonomique ou organisationnelle. Reconçois l’expérience comme si tu recevais aujourd’hui le cahier des charges. En revanche, réutilise le moteur métier, les services, les repositories, les contrats de données, les droits et les ressources déjà qualifiés. Une refonte ne justifie ni réécriture inutile ni régression.
 
Raisonne d’abord par **intention** : qui agit, sur quel site, sous quel rôle, pour obtenir quel résultat ? Quelle information doit être comprise en premier ? Quel geste doit être immédiat ? Quelle action nécessite un écran, un panneau ou une confirmation ? Que retrouve la personne après un retour, une interruption ou une reconnexion ? Les fichiers et les routes servent au contrôle de couverture, pas à dicter l’expérience.
 
Inventorie les activités actives, profils, écrans, sous-écrans, variantes et états. Produis des maquettes individuelles haute fidélité et des storyboards pour les transitions qui le nécessitent. Couvre aussi le vide, le chargement, le refus, le hors-ligne, le conflit, la reprise et la confirmation. Une page d’accueil ne vaut pas conception du parcours entier.
 
## 3. Référentiel vidéo complet
 
Le [dossier commun VIDEOS de FAMILLE-NAXA](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/tree/2c617565019b9c737be7c36f7d68931b2d3dcb52/VIDEOS) comptait **12 MP4 et un README** au moment du relevé. Au démarrage, vérifie le dossier sur le commit utilisé et couvre aussi les vidéos ajoutées depuis. Le dépôt fait foi, pas le chiffre de départ.
 

|Référence|Piste à vérifier au visionnage|
|---|---|
|Zee Palm Labs · Booking App|Découverte, fiche d’article, continuité de la sélection vers le panier ou la commande|
|Sabir Developer · Doctor App|Hiérarchie, sélecteurs, indicateurs et confirmations|
|DailyFlutterUI · Live Tracking|Étapes authentiques d’une commande, d’une livraison ou d’une réception ; preuve de service|
|DailyFlutterUI · Dark Mode Transformation|Passage clair/sombre sans perte d’état ni baisse de contraste|
|Kree8 Studios · Beauty Cream|Photographie, détourage, profondeur et mouvement au défilement|
|Clic Droit · 10 animations|Micro-interactions pertinentes, sans les appliquer mécaniquement|
|Code \& Chill · 4 Boxes, One Ring|Retour de saisie d’un code, sans changer les règles de connexion|
|Code \& Chill · Liquid Login Form|Continuité visuelle de la connexion sans gêner la saisie|
|Code \& Chill · Delete Button|Retour de suppression après confirmation métier, jamais à sa place|
|Flutter Billing App · Offline-First POS|Lisibilité du comptoir, du total, du reçu et de la reprise hors ligne|
|UX/UI Brainy · Build the Pizza|Composition progressive d’unités et conditionnements existants, sans imposer la 3D|
|Wueprey · QR et fidélité|Lisibilité d’un parcours QR ou fidélité, uniquement s’il est déjà prévu|
 
Pour chaque vidéo : nom, passage observé, principe, écran ciblé et décision motivée. **Visionne et analyse les clips pertinents**, pas seulement leur titre. N’importe ni marque, ni code visuel incompatible, ni fonctionnalité absente. Si un fichier est inaccessible, consigne-le sans prétendre l’avoir vu et avance sur les autres lots. Fais l’analyse des références utiles à chaque lot en parallèle du reste.
 
## 4. Direction visuelle et langage

### Trois couleurs principales

| Couleur | Hex | Rôle |
|---|---|---|
| Blanc | `#FFFFFF` | Fonds, surfaces de travail, lisibilité du catalogue, des reçus et des bons |
| Bleu nuit BootiK | `#052163` | Identité officielle, navigation, titres, action principale en gestion, série principale |
| Orange BootiK | `#FC7820` | Accent de marque, action de vente ou de commande quand prioritaire, sélections et repères commerciaux |

Viser en clair environ 70 % de blanc, 22 % de bleu nuit et neutres, 8 % d’orange et d’accents, hors textes et photos. Ce n’est pas un quota par page. En sombre, utiliser des variantes distinctes des surfaces, pas une inversion mécanique. Respecter le logo officiel et l’identité des moyens de paiement. Le bleu nuit et l’orange reprennent le thème Android BootiK existant ; le système graphique ne doit pas réinventer la marque.

### Quatre couleurs secondaires

| Accent | Hex | Rôle |
|---|---|---|
| Vert validation | `#1F7A4D` | Réception confirmée, encaissement effectivement rapproché ou vérifié, objectif atteint |
| Ambre vigilance | `#8A5100` | Stock à surveiller, attente, échéance proche, dernière actualisation ancienne |
| Rouge incident | `#B3261E` | Rupture, erreur, refus, écart avéré ou action destructive |
| Ardoise | `#526171` | Historique, légendes, étapes futures, séries de référence |

Centralise les couleurs, typographies, espacements, formes et mouvements en tokens Material 3. Vérifie les contrastes réellement rendus dans les deux thèmes et dans les états sélectionné, pressé, désactivé et en erreur. Sur l’orange vif, privilégie un texte foncé ; pour de petits textes orange sur blanc et pour les accents en sombre, définis des variantes suffisamment contrastées. Une série de comparaison utilise l’orange, l’ardoise, un motif ou un tracé distinct lorsque cela n’entre pas en conflit avec le sens métier. Associe libellé ou icône à tout état : rupture et attente ne se distinguent pas par la seule couleur.

Utilise **Manrope** et des compositions éditoriales qui laissent respirer les informations. Ne transforme pas le comptoir en grille de cartes, les entrepôts en tableau bureautique tassé, ni chaque page en répétition « grand titre + cartes + chevrons ». Supprime les flèches décoratives, liserés de détourage, cartes vides, badges gratuits et explications techniques. Préserve les contrôles utiles, le focus et le retour Android.

Audite chaque texte visible, en français et en anglais : tiroir, cinq onglets, filtres, formulaires, erreurs, documents et notifications. Utilise les mots du métier : « Bon de livraison », « Écart de réception », « Quantité reçue », « Paiement à vérifier », « Reprendre la vente ». Conserve les langues supplémentaires déjà qualifiées. N’affiche ni jargon d’implémentation ni promesse non vérifiée.

Choisis des photos HD authentiques ou autorisées du commerce camerounais : boutiques, comptoirs, rayons, dépôts de gaz, entrepôts, équipes de tournée et produits réellement proposés. Les fiches de découverte peuvent utiliser un visuel d’environ 30 à 45 % de la hauteur s’il apporte du contexte ; privilégie la rapidité en caisse, à l’inventaire et à la réception. Ne substitue pas une image illustrative à une photo d’article ou d’établissement réel. N’expose aucune pièce client ni image privée.

## 5. Périmètre métier : deux univers séparés

Consulte le [cahier des charges BootiK V1.1](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/bd14ed67fd18d5593b5a30903af548ad26f0dc1b/docs/BOOTIK_CAHIER_DES_CHARGES_V1.1.md), la continuité de la branche active et les décisions plus récentes. Elles prévalent sur tout exemple de ce prompt. Distingue ce qui existe, ce qui a été explicitement validé et ce qui est hors périmètre. Une fonction absente n’est pas à créer parce qu’une vidéo la montre.

### Détaillants

- **Activité, profils et sites :** boutique, commerce et dépôt de gaz ; configurations solo, équipe ou multisite et profils du cahier des charges. Adapte la densité et les gestes au métier, sans inventer de rôle ni la même navigation pour tous.
- **Catalogue et stock :** fiche article et conditionnements réels, recherche, scan ou saisie lorsqu’ils existent, emplacement physique, unités et conversions, disponibilité, mouvements, inventaire, stock faible et ruptures, import Excel/CSV là où autorisé. Respecte lots, péremption, pesée, consigne et retours uniquement selon l’univers concerné.
- **Caisse :** vente, panier, quantités, prix, remises et promotions autorisées, espèces, crédit, paiement mixte, reçu, retour, annulation et clôture. Mettre montant dû, reçu et solde au premier plan ; ne jamais déduire une confirmation du seul geste d’un utilisateur.
- **Clients et fournisseurs :** dossier client, ardoise, fidélité et mini-catalogue lorsqu’existants, commandes, réapprovisionnement, factures, dépenses, trésorerie, objectifs, équipe, stock et déclarations fiscales selon les droits. Ne pas imposer un compte ou une installation à un client quand le cahier ne le prévoit pas.

### Distributeurs

- **Opérations B2B :** achats, fournisseur, catalogue, prix professionnels et conditions, entrepôts, disponibilité par site, devis ou commande autorisés, préparation, sortie, réception et écart, retours, crédit et recouvrement. Montrer les limites de stock et les droits au bon moment.
- **Quatre bons :** bon de commande **BC**, bon d’achat **BA**, bon de livraison **BL**, bon de réception **BR**. Préserver les transitions et rôles autorisés, la référence, l’historique, les quantités commandées, livrées et reçues, les refus et réceptions partielles. Conserver selon configuration l’entête, la signature, le QR optionnel, l’aperçu, le téléchargement et l’impression. Une copie signée ne se déclare disponible qu’après génération effective.
- **Terrain et pilotage :** commandes par territoire, équipes de vente, dossiers détaillants, livraison et preuve de remise, flotte, performances, marge, créances et délais si prévu. Représenter l’affectation et la progression réelles ; ne déduire ni une remise d’une position GPS ni une réception d’un minuteur.
- **Interconnexion :** conserver le rapprochement Détaillant–Distributeur, la compatibilité par profil, les seuils, règles de validation humaine, commandes et documents existants. Cloisonner chaque organisation, site, rôle, stock, caisse, bénéficiaire et comptabilité. N’ajoute pas d’intégration produit ou fonction d’un autre univers sans décision validée.

### Règles communes à ne pas modifier

- **Paiements :** appliquer l’[arbitrage BootiK sans API de paiement](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/main/docs/BOOTIK_ARBITRAGE_PAIEMENTS_SMS_2026-12-01.md). Pas d’initiation de fonds. Séparer encaissements du commerçant et abonnements NAXA ; conserver la saisie manuelle et les preuves volontaires autorisées. Afficher déclaré, en attente, rapproché, confirmé manuellement, refusé ou contesté selon le modèle existant. Une déclaration, un SMS seul ou un retour opérateur n’est pas une preuve de réception. L’abonnement s’active uniquement selon les règles existantes.
- **Hors ligne :** distinguer brouillon, opération locale, en attente de transmission, conflit, refus et confirmation serveur. Préserver reprise, idempotence, attribution du site, évitement du double débit de stock ou de caisse et traçabilité. Ne pas promouvoir l’état local en résultat confirmé.
- **Champ de la refonte :** Android natif uniquement. Préserver les contrats communs sans refondre le Web ou la PWA. Pas de nouveau paiement, tarif, droit, suivi GPS, add-on ou 3D sous prétexte de refonte. Les ajouts et exclusions propres à NAXA Services ne se transfèrent pas dans BootiK.

## 6. Architecture native et cinq onglets inférieurs
 
Utilise **Kotlin, Jetpack Compose, Material 3 et Navigation 3**, avec Edge-to-Edge, clair/sombre, gestes natifs, Predictive Back, tiroir, menus ancrés et Bottom Sheets. Vérifie les versions et le SDK avant toute migration ; préserve les liens entrants, l’authentification et la restauration d’état. Aucune WebView pour imiter Android.
 
Place **exactement cinq onglets dans la barre inférieure des espaces de travail**. Fais toi-même l’inventaire des tâches fréquentes, des droits et des destinations existantes ; déduis les cinq intitulés et leur contenu pour chaque configuration pertinente. **Ne propose pas une liste à Mayak pour validation et ne lui demande pas lesquels.** Documente brièvement tes choix. N’ajoute pas d’écran vide, de module fictif ni d’accès interdit pour remplir la barre. L’action rapide, les filtres et le tiroir ne comptent pas comme des onglets.
 
Anime l’indicateur actif et la transition du libellé sans déplacer les cibles. Chaque onglet conserve sa pile, son scroll, ses filtres et ses brouillons autorisés. Un nouvel appui ne doit pas effacer le travail ni rejouer une opération. Déduis les cinq onglets selon les droits du vendeur, du caissier, du responsable de stock, du distributeur et du promoteur, sans inventer cinq destinations métier là où un rôle n’y a pas accès : utilise les destinations communes réellement permises. Vérifie le retour depuis une sous-page, un lien direct, une notification et un redémarrage. La barre ne doit pas masquer une action, le clavier ou les zones système.
 
## 7. Immersion intégrale : tiroir, scroll, transitions et gestes
 
**Aucun détail n’est hors audit**, du splash natif au dernier écran de confirmation. Conçois le mouvement de chacune des surfaces, y compris lorsque la bonne décision est un changement instantané. Définis un système commun de durées, de courbes, de ressorts et d’alternatives avec réduction des animations. N’empile pas un nouvel effet sur une animation native déjà suffisante.
 
- **Démarrage** : révélation sobre de l’identité, passage fluide vers le bon état, sans délai artificiel.
- **Tiroir** : panneau et voile synchronisés avec le doigt ; annulation du geste sans saut ; site et rôle visibles ; retour du focus au déclencheur. Le geste de bord ne doit pas entrer en conflit avec celui du système. Préserve un bouton d’ouverture accessible.
- **Menus et panneaux** : menu ⋯ ancré à son déclencheur ; Bottom Sheets cohérentes pour date, site, filtre ou action secondaire, avec préservation du contexte quand le clavier s’ouvre. Un geste de fermeture ne vaut pas validation métier.
- **Scroll animé** : sur les fiches d’article, replie le visuel et conserve le titre ou l’action utile. En entrepôt, fixe le contexte de site et d’emplacement ; en caisse, garde le total stable. Utilise parallaxe légère, révélation et profondeur seulement lorsqu’elles clarifient la lecture. Pas de relance systématique des animations au retour. Préserve la position après relecture, modification d’un filtre, chargement de la suite et retour depuis une fiche.
- **Transitions** : choisis selon le sens métier Shared Element, Shared Bounds, transformation de conteneur, Shared Axis, Fade Through ou fondu court. Article vers fiche : conserve la photo et le conditionnement. Fiche vers panier : conserve quantité, prix et contexte. Commande vers bon, puis de bon vers réception : conserve référence, rôle, site et quantités. Caisse vers reçu : garde le montant stable et attends l’état réel. Pilotage vers un point de vente ou entrepôt : rends le changement de périmètre visible.
- **Retour prédictif** : aperçu de la destination réelle, progression liée au doigt, annulation à mi-geste, validation au relâchement. Vérifie le comportement avec clavier, tiroir, panneau, formulaire non enregistré et piles distinctes des cinq onglets. Un geste amorcé n’exécute aucune action métier.
- **Micro-interactions** : état pressé, sélection, changement de période ou de site, unité, quantité, scan autorisé, relevé d’écart, chargement, reprise et confirmation. Utilise les retours haptiques avec parcimonie. Cibles indicatives, à mesurer sur l’APK : 80–180 ms pour l’appui, 150–250 ms pour la sélection, 250–450 ms pour les transitions d’écran ; jusqu’à 600 ms uniquement pour une transition immersive non bloquante. Tout doit rester interruptible et réversible visuellement. Aucun effet ne déclenche une seconde opération.

 
Pour chaque liaison, documente **déclencheur, objet partagé, entrée, sortie, sens inverse, interruption, réduction de mouvement et preuve**. Confronte-la au passage vidéo pertinent, sans reproduire à l’identique une technique Web ou Flutter dans Compose.
 
### 7.1. En-tête Android : tiroir à deux traits, menu ⋮ et barre d’état native

- **En haut à gauche :** afficher deux traits horizontaux alignés à gauche, celui du haut plus long que celui du bas. Ce bouton ouvre le tiroir latéral existant et conserve un libellé accessible. Les liens du tiroir restent soumis aux droits du profil.
- **En haut à droite :** afficher trois points verticaux **⋮**, distincts du bouton du tiroir. Ils ouvrent un menu ancré qui ne contient que les actions utiles et autorisées pour l’écran courant. Ne jamais ajouter d’action ni de menu vide pour remplir un emplacement.
- **Derrière la barre d’état :** laisser le fond et le contenu défiler derrière la **vraie barre d’état Android**, transparente. L’heure, le réseau, la batterie et le pourcentage lorsque le téléphone l’affiche restent visibles. Ne recréer aucune de ces informations dans BootiK. Placer les commandes tactiles sous la zone système, sans chevauchement avec les icônes ni la découpe de l’écran.
- **Non-régression :** conserver les cinq onglets inférieurs, les piles de navigation, le retour prédictif et l’état de l’écran. Prouver sur l’APK le défilement aller-retour derrière la barre d’état et l’ouverture distincte du tiroir et du menu, en clair et sombre, avec texte agrandi et sur un écran à découpe. Vérifier le contraste des icônes système, les cibles tactiles et TalkBack.

## 8. Effets facultatifs et données authentiques
 
Conserve au registre les dix références : **LiquidHeart, SquashToggle, SegmentedControl, ExpandingSearchBar, OriginMenu, SkeletonReveal, MorphingButton, HoldToConfirmButton, MagneticButton et VelocityTiltSlider**. Ne crée pas de favori ni de curseur pour remplir la liste.
 
Donne la priorité à l’étirement discret des sélecteurs de période, à la recherche qui s’ouvre avec le bon focus, aux menus ancrés, aux squelettes de dimensions stables et au retour d’enregistrement. Une progression n’affiche un pourcentage que s’il est mesuré. Le maintien ne remplace pas une confirmation métier et doit avoir une alternative accessible. Pas de magnétisme de survol sur Android tactile.
 
Pour les chiffres, choisis le graphique d’après la décision à prendre : rotation et valeur du stock, ruptures, commandes en retard, réception partielle, encaissements, créances, écarts et comparaison de sites. Affiche source métier, unité, période, site, dernière actualisation et alternative textuelle. Distingue zéro, inconnu et non autorisé. Une commission estimée n’est pas acquise.
 
Pour le suivi d’une commande, d’une livraison, d’une réception ou d’un paiement, anime **l’état réel**, jamais un compte à rebours fictif. Distingue brouillon, enregistré sur le téléphone, en attente de transmission, conflit, refus et confirmé. En cas de réseau intermittent, préserve la reprise sans doublon et sans mélange de données au changement de compte ou d’établissement.
 
## 9. Exécuter vite, en une seule passe et sans perdre en pertinence

**Une seule passe autonome, un seul candidat de livraison.** Reprends le dernier candidat BootiK vérifié et sa continuité. N’attends pas la fin de la conception complète pour faire avancer un lot indépendant. Commence par un inventaire court et utile : routes, états, rôles, dépendances réelles, preuves acquises, écarts à corriger, fichiers partagés et critères d’arrêt. Ne reconstruis ni moteur métier, ni API, ni composant déjà qualifié s’il convient au rendu.

**Fais avancer en parallèle :**

1. **Socle visuel et navigation.** Tokens, cinq onglets, tiroir, menus, défilement, transitions, retour prédictif et réduction du mouvement.
2. **Détaillants.** Catalogue, stock, caisse, client, reçu et reprise, sur les parcours existants et les rôles concernés.
3. **Distributeurs.** Commande, entrepôt, chaîne des bons, livraison et réception, avec le cloisonnement des droits et les traces métier.
4. **Recettes et preuves.** Préparer les jeux de données isolés et les tests en même temps que les lots. Répartir les recettes indépendantes sans annuler les autres en cas d’échec ; compiler ensemble avant la qualification finale.

Préviens les conflits sur les composants partagés : un responsable de l’intégration et un périmètre clair par lot. **Ne repars pas de zéro, ne refais pas les preuves déjà valables, ne génère pas de livrables intermédiaires sans intérêt.** Avant de lancer la CI, vérifie les scénarios, données, droits, dépendances, sélecteurs, conditions de réussite et provenance des captures. Un problème localisé appelle diagnostic, correction ciblée puis rejeu ciblé ; pas la relance indistincte de tout le lot. Lorsqu’une cause est confirmée, les autres travaux continuent pendant le rejeu.

**La rapidité vient de la réutilisation, du parallélisme et de la réduction des reprises.** Elle ne justifie ni suppression d’une assertion, ni dégradation de l’accessibilité, des états métier ou du rendu, ni contournement des droits. Qualifie ensuite les interactions entre lots sur le **même SHA et le même candidat Android**, et mets à jour la continuité avec les preuves, les écarts et les contrôles restants. Aucun passage commercial implicite. Les contraintes réellement hors autonomie sont consignées séparément et ne stoppent pas le travail indépendant.

## 10. Preuves, non-régression et vert global autonome
 
Pour chaque écran et parcours, tiens un registre **profil × site × écran × état × geste × preuve**. Joins les maquettes, captures Android clair/sombre, vidéos d’interaction, vérifications de compilation et recettes. Teste notamment : cinq onglets et leurs piles, tiroir, liens directs, gestes rapides ou interrompus, scroll long et inverse, Predictive Back, clavier, français/anglais, texte agrandi, cibles d’au moins 48 dp, TalkBack, réduction des animations, performances sur les moyens disponibles et reprise hors ligne. Mesure le mouvement ; une capture fixe ne valide pas une transition.
 
Teste les chaînes métier jusqu’au résultat relu : vente et reçu, stock et mouvement, achat et réception, BC/BA/BL/BR, paiement déclaré puis rapproché ou confirmé, livraison, changement de site et retrait de droits. Couvre les cas de refus, concurrence, double geste, perte de réseau et accès hors périmètre. Un bouton qui répond ne prouve pas que l’opération est autorisée et enregistrée.
 
**Applique cette règle de clôture sans exception :**
 
- **Vert — vérifié** : conception, code et recettes accessibles validés sur le candidat.
- **Vert autonome — à tester sur matériel réel lors du test groupé** : toute la préparation, les corrections et les vérifications autonomes sont achevées. Il ne reste qu’un geste incompressible sur le téléphone ou l’appareil de Mayak. **Ce cas ne bloque jamais le vert global.** L’essai physique lui-même reste explicitement non exécuté.
- **Ouvert** : tant qu’un correctif, un raccordement ou une preuve exécutable manque, le point n’est pas vert. Un manque d’accès non matériel, un test non lancé ou une régression ne se reclassent pas en « test physique ».

 
Mets à jour le document de continuité avec le candidat, la couverture, les corrections, les preuves et les réserves. Remets à Mayak **une seule fiche de test physique groupé**, avec la version à installer, le profil, le matériel, les étapes et le résultat attendu. Sépare, par exemple, la génération du reçu vérifiable en logiciel de sa sortie sur l’imprimante réelle. Ne demande pas d’essai intermédiaire sur un APK incomplet.


# SECTION 11— Interdiction des interfaces génériques
 
Cette section complète le prompt maître BootiK **sans le remplacer ni en réduire les exigences**. Conserve la charte blanc, bleu nuit et orange, les quatre accents métier, les cinq onglets inférieurs, l’immersion, le scroll animé, les transitions et le retour prédictif natif. Le but n’est pas de retirer le caractère de l’application : c’est de supprimer les automatismes visuels et rédactionnels qui donnent à des produits différents la même apparence.
 
## 11.1. Interdictions visuelles
 
- **Pas de contours décoratifs.** Aucun liseré détouré autour d’un personnage, d’un objet ou d’une photo ; aucun double contour, bord lumineux, halo artificiel ou effet autocollant. Un détourage photographique reste autorisé, **sans liseré**, avec des bords naturels.
- **Pas de flèche dans les cartes.** Interdiction des flèches diagonales dans les coins, des chevrons ajoutés à chaque ligne et des flèches accolées aux boutons « Voir », « Ouvrir » ou « Découvrir ». Si une carte mène à un détail, rends sa zone interactive identifiable et accessible. Si elle ne fait rien, ne lui donne pas l’apparence d’un bouton.
- **Pas de flèche de retour dans l’en-tête de chaque page.** Préserve le **retour système Android et Predictive Back**. Quand une tâche nécessite une sortie visible, utilise un libellé qui décrit la conséquence : « Fermer », « Annuler » ou « Revenir à la commande ». Ne supprime jamais un moyen de sortie nécessaire à l’accessibilité. Les indicateurs directionnels restent réservés à une fonction réelle, par exemple le sens d’un tri ou un déplacement sur une carte autorisée.
- **Pas de carte pour tout.** Interdiction d’encadrer chaque titre, montant, paragraphe ou ligne ; pas de carte dans une carte, de cadre vide ni de grille de tuiles pour habiller un écran pauvre. Choisis entre composition ouverte, séparateurs, liste, chronologie, fiche ou tableau selon la tâche. Réserve les cartes aux objets qui gagnent réellement à être regroupés.
- **Pas de pilules, badges ou arrondis par réflexe.** Un statut a un badge seulement si cela aide à le distinguer. Une option a une forme de sélection parce qu’elle est sélectionnable. Les rayons marquent une différence de surface, pas un style appliqué à tous les rectangles.
- **Pas d’effets gratuits.** Pas de dégradés génériques, de verre dépoli omniprésent, de blobs, de néons, de grosses ombres flottantes ou de fonds à points par défaut. Pas de confettis pour une sauvegarde courante. Préserve les nuances photographiques et les transitions précises quand elles servent un parcours.
- **Pas de tableau de bord de démonstration.** Pas de jauges sans unité, compteurs fictifs, graphiques décoratifs ou chiffres sans période et sans site. Pas d’icônes génériques en carré pastel pour chaque module, ni de photos interchangeables sans rapport avec l’activité. Ne présente jamais une image illustrative comme la photo réelle d’une équipe ou d’un établissement.
- **Pas de composition répétée partout.** Ne reproduis pas la même suite « grand titre + sous-titre + trois cartes + bouton » dans le catalogue, les bons et la caisse. Le catalogue doit se lire comme un catalogue, les bons comme une chaîne documentaire et la caisse comme un espace de transaction.

 
**Ces interdictions ne visent pas les repères utiles :** conserve les contours de focus, les limites de champs quand elles aident à les repérer, les séparateurs de lecture, les indicateurs de sélection et les états d’erreur accessibles. Ne remplace pas un signe supprimé par un autre décor qui joue le même rôle inutile.
 
## 11.2. Interdictions dans les textes
 
Supprime les accroches interchangeables et autocongratulantes : « Bienvenue dans votre espace intelligent », « Gérez tout en un clic », « Simplifiez votre quotidien », « Découvrez une expérience unique ». Pas de titres composés artificiellement avec des tirets, de questions rhétoriques, d’emojis décoratifs ou de paragraphe d’introduction qui répète le titre. Pas de sous-titre s’il ne change ni la compréhension ni la décision.
 
N’expose pas le langage du code : « endpoint », « payload », « workflow », « module activé », « erreur RPC » ou journal technique. Ne remplace pas ces termes par des phrases vagues. **Dis ce qui s’est passé et ce qu’il reste à faire.**
 
- Au lieu de « Simplifiez la gestion de votre commerce » : **« Remises prévues aujourd’hui »**.
- Au lieu de « Oups, une erreur est survenue » : **« La vente n’a pas été enregistrée. Réessayer »**, si cet état est confirmé.
- Au lieu d’un état vide décoratif : **« Aucune réception attendue aujourd’hui »**, avec une action uniquement si elle est utile.
- Au lieu de « Voir plus → » : nomme la destination, par exemple **« Historique de la commande »**.

 
Garde les termes métier précis : acompte, solde, caisse, quantité reçue, écart et créance. Applique la même exigence au **français et à l’anglais**, dans le tiroir, les cinq onglets, les filtres, les confirmations, les notifications et les erreurs.
 
## 11.3. Immersion sans mise en scène automatique
 
Ne transforme pas cette règle en prétexte pour aplatir l’application. Conserve le **tiroir qui suit le geste**, le **scroll animé**, les **transitions entre éléments liés**, la **continuité des cinq onglets** et le **retour prédictif**. Retire les effets qui se rejouent à chaque affichage, les textes qui glissent avant de pouvoir être lus et les animations identiques sur toutes les cartes.
 
Pour chaque effet, réponds à une question : **qu’est-ce que ce mouvement fait comprendre ?** Un bon qui s’ouvre depuis sa position dans la liste aide à retrouver son contexte. Une carte qui rebondit sans raison n’aide à rien. Les opérations quotidiennes doivent rester rapides, et le mode de réduction des animations doit conserver toutes les informations et actions.
 
## 11.4. Contrôle exhaustif avant de déclarer le vert
 
Sur le **candidat réel**, inspecte toutes les routes et tous les états visibles par rôle et configuration : accueil, cinq onglets, tiroir, fiches, formulaires, listes, menus ⋯, panneaux, dialogues, états vides, erreurs, confirmations, notifications et reçus. Vérifie en clair et sombre, en français et en anglais, et avec le texte agrandi.
 
1. **Repère** dans le code les flèches, contours, cartes imbriquées, badges et libellés répétés ; confirme leur usage au rendu. Ne supprime jamais une icône ou un contour en masse à partir de son nom.
2. **Corrige** chaque occurrence générique et conserve les exceptions fonctionnelles motivées : focus, tri, contrôle système, accessibilité ou nécessité métier.
3. **Rejoue** les parcours touchés : navigation aller-retour, conservation des brouillons et du scroll, ouverture du tiroir, Predictive Back, TalkBack et tâches métier. Vérifie que retirer un ornement n’a supprimé ni une action ni un repère.
4. **Prouve** la couverture : écran, élément repéré, correction ou justification, capture avant/après et vidéo si le mouvement est concerné. Ne déclare pas un écran audité si tu as seulement parcouru son fichier ou sa page d’accueil.


# SECTION 12 — Animations colorées des statistiques, des étapes et des livraisons
 
Construis une **bibliothèque native d’animations métier en Jetpack Compose**, utilisable dans tous les écrans concernés de BootiK. Les graphiques, jauges, frises et cartes doivent être **visiblement colorés**, pas gris par défaut. La couleur doit révéler une valeur, une série ou un état, jamais simplement habiller l’écran. Le blanc et le bleu nuit dominent, l’orange signale les choix et actions utiles ; les quatre accents secondaires restent concentrés dans les données et les états.
 
Cette section ne retire rien au prompt maître : cinq onglets inférieurs, scroll animé, transitions, Predictive Back, accessibilité, périmètre V1 et vert global autonome restent inchangés. Les durées ci-dessous sont des cibles de conception, pas des mesures extraites des vidéos.
 
## 12.1. Couleurs et ordre d’apparition

- **Bleu nuit BootiK `#052163`** : série principale, activité ou étape active, trajet sélectionné.
- **Orange BootiK `#FC7820`** : repère commercial ou seconde série quand son usage ne prête pas à confusion ; ne représente jamais un incident à lui seul.
- **Vert validation `#1F7A4D`** : objectif réellement atteint, règlement confirmé, réception ou remise effectivement enregistrée.
- **Ambre vigilance `#8A5100`** : attente, stock à surveiller, échéance proche, donnée à vérifier ou dernière position ancienne.
- **Rouge incident `#B3261E`** : rupture, refus, retard avéré, écart ou erreur.
- **Ardoise `#526171`** : référence, historique, étape future ou segment inactif.

Prévois des variantes plus lumineuses en mode sombre et plus foncées quand le contraste l’exige en clair. Si plusieurs catégories n’ont pas de sens positif ou négatif, différencie-les par des teintes de série, des motifs ou des libellés ; **n’attribue pas le rouge à une catégorie simplement parce qu’elle arrive en troisième**. Garde la même couleur pour la même série quand la période change. Ne communique jamais un état par la couleur seule.
 
**À l’apparition d’un graphique :** montre d’abord le titre, la période, l’unité et le site ; révèle ensuite les données avec leur mouvement propre ; rends la légende et les valeurs accessibles sans attendre la fin de l’effet. Déclenche l’animation lorsque le graphique devient réellement visible, pas quand il est encore sous l’écran. Ne la rejoue pas à chaque retour d’onglet ou recomposition.
 
## 12.2. Compteurs, jauges et graphiques
 
**1. Compteur animé.** Le nombre rejoint la valeur réelle, avec des chiffres tabulaires pour éviter que la largeur saute. Au changement de période, pars de la valeur affichée et non de zéro. Conserve l’unité et le signe. Sur un total de caisse ou un paiement, préfère l’affichage immédiat du montant exact à un défilement de chiffres qui ferait croire à une autre somme. Mouvement : **180 à 350 ms**.
 
**2. Jauge linéaire.** Affiche une piste neutre. Le remplissage avance depuis la valeur précédente jusqu’à la valeur mesurée. Place le seuil ou l’objectif sur un repère fixe et affiche « 18 sur 24 », pas seulement « 75 % ». Bleu nuit en cours, vert si l’objectif est atteint, ambre ou rouge seulement si une règle métier réelle l’indique. Mouvement : **300 à 500 ms**.
 
**3. Jauge circulaire.** L’arc s’ouvre à partir du haut et s’étend jusqu’au pourcentage réel, dans le sens horaire. Le centre donne la valeur et son libellé. Le reste de l’anneau est neutre. À la mise à jour, conserve la continuité angulaire ; ne fais pas tourner l’anneau entier. Mouvement : **400 à 600 ms**. à utiliser pour un objectif mesurable, jamais pour une attention générique.
 
**4. Jauge semi-circulaire et échelle de seuils.** Fais avancer l’arc ou le repère sur une échelle dont les graduations restent fixes. Sépare visuellement les zones, chacune avec un libellé compréhensible. À employer pour un indicateur dont les seuils sont réellement configurés. Le passage en ambre ou rouge correspond à un seuil franchi, pas à une mise en scène. Mouvement : **300 à 500 ms**.
 
**5. Jauge verticale ou à remplissage liquide.** Remplis le volume de bas en haut jusqu’au niveau exact. Une onde légère peut accompagner la montée puis s’aplatir ; pas d’oscillation permanente. Variante facultative pour un indicateur de capacité où la métaphore est utile, à écarter sur un montant financier. L’indicateur de niveau doit rester lisible sans animation. Mouvement : **400 à 600 ms**.
 
**6. Progression par segments.** Révèle chaque segment selon sa part ou son état réel. Pour un objectif, la fraction remplie correspond aux quantités effectivement acquises ; pour des étapes, les segments correspondent aux étapes, pas à un temps écoulé. Étapes futures en ardoise, étape active en bleu nuit, terminées en vert, attente en ambre et refus en rouge. Mouvement : **180 à 300 ms par changement**, sans faire défiler les segments un à un à chaque visite.
 
**7. Courbe d’évolution.** Trace la courbe du début vers la fin ; fais apparaître le remplissage sous la ligne avec une opacité légère dans la teinte de la série. Garde axes, dates et unités stables. L’interaction révèle le point, sa période et sa valeur exacte. Une période manquante crée une rupture, pas un faux zéro ni une courbe inventée. Au changement de filtre, interpole les points comparables ; sinon fais un fondu entre les deux séries légendées. Mouvement : **350 à 600 ms**.
 
**8. Sparkline dans un indicateur.** Révèle la mini-courbe en un mouvement court. Bleu nuit par défaut ; vert ou rouge uniquement si la tendance est démontrée et que son sens métier est connu. Ajoute « en hausse », « stable » ou « en baisse » et la période de comparaison. Une baisse de commandes en retard peut être favorable : le signe seul ne décide pas de la couleur. Mouvement : **180 à 300 ms**.
 
**9. Histogramme et barres horizontales.** Les barres grandissent depuis **l’origine de l’axe**, dans la bonne direction pour une valeur négative. Les étiquettes ne bougent pas. Au besoin, décale les apparitions de quelques dizaines de millisecondes, sans faire attendre la dernière barre. Sur une comparaison, bleu nuit et orange, avec une même échelle ; sur un classement, pas de changement d’ordre calculé pendant le geste de lecture. Mouvement : **250 à 450 ms**.
 
**10. Barres empilées.** Révèle la hauteur totale et les segments sans détacher un segment de sa barre. Conserve l’ordre des catégories, les couleurs et la légende. Permets de lire chaque part et le total, au toucher et en texte. À employer, par exemple, pour répartir des commandes par état ou des encaissements réellement confirmés par canal. Ne mélange pas paiements déclarés et encaissés. Mouvement : **300 à 500 ms**.
 
**11. Diagramme circulaire plein.** Ouvre les secteurs dans un balayage continu : chaque angle représente sa proportion exacte. Au toucher, mets le secteur en relief par un léger déplacement et affiche le libellé, le nombre et la part. Pas d’effet 3D qui déforme les proportions. Si les catégories sont trop nombreuses pour rester lisibles, utilise des barres. Mouvement : **400 à 600 ms**.
 
**12. Diagramme en anneau.** Révèle les segments autour du centre, qui affiche le total ou la valeur du segment sélectionné. Exemple : commandes terminées en vert, en cours en bleu nuit, en attente en ambre, en anomalie avérée en rouge. Garde un ordre stable pour que les segments ne se croisent pas au changement de période. **Un anneau de répartition n’est pas une jauge d’objectif** : ne le présente pas comme un taux d’avancement. Mouvement : **400 à 600 ms**.
 
**13. Calendrier d’intensité.** Révèle les jours en gardant la grille stable. Utilise des nuances d’une même couleur, avec une légende chiffrée et l’accès au détail du jour. Distingue visuellement un jour à zéro d’un jour sans donnée. Un changement de mois ne doit pas faire perdre la date sélectionnée sans nécessité. Révélation globale : **250 à 450 ms**.
 
## 12.3. Étapes et suivi d’une opération
 
**14. Stepper horizontal.** Sur un parcours à quelques étapes, anime le trait jusqu’à la prochaine étape **après** la transition métier confirmée. Étapes terminées avec coche et libellé, étape active bleu nuit, futures ardoise ; attente ambre ou refus rouge là où il se produit. Sur un refus, affiche la cause et l’action disponible au lieu d’avancer la frise. Ne transforme pas le nombre d’étapes en pourcentage si elles n’ont pas le même poids. Mouvement : **200 à 350 ms**.
 
**15. Timeline verticale.** Pour une commande B2B, un bon, une réception, un écart ou une remise, révèle les événements dans leur ordre réel avec date, heure, état et intervenant si autorisé. La ligne relie les événements ; le dernier changement peut être brièvement mis en évidence. Un nouvel événement ne doit pas faire sauter le scroll pendant la lecture de l’historique. Ne fabrique ni événement intermédiaire ni date. Mouvement d’ajout : **200 à 350 ms**.
 
**16. Attente, synchronisation et confirmation.** Avant les données, utilise un squelette stable ou une progression indéterminée, jamais une jauge fictive. Une opération locale en attente reste ambre avec son libellé. Après confirmation réelle, transforme l’état en coche verte et révèle la référence ou le reçu. En cas d’erreur, reste sur le contexte, indique le motif utile et propose la reprise. Les confirmations répétitives restent brèves et non bloquantes.
 
## 12.4. Carte animée pour la livraison
 
**17. Ouverture de la carte.** Uniquement si le parcours de livraison figure dans la V1 et dispose d’une source autorisée. Depuis la livraison ou le bon associé, ouvre la carte en conservant la référence, le site et le statut. Fais apparaître d’abord la carte, puis les points connus et le tracé réellement calculé s’il existe. Le panneau inférieur donne le statut, la dernière actualisation et l’heure estimée **uniquement si elle est disponible et fiable**. Préserve le retour à la livraison et sa position de lecture.
 
**18. Itinéraire, marqueurs et actualisation.**
 
- Origine et destination ont des icônes distinctes et des libellés ; utilise le bleu nuit sur l’itinéraire actif. La partie parcourue ne change de couleur que si elle est effectivement connue.
- Quand une nouvelle position fiable arrive, interpole brièvement le marqueur **entre les deux positions reçues**. Ne simule aucun déplacement entre les relevés. Si l’écart est important ou la position imprécise, mets le point à jour sans fabriquer de trajet.
- Une position ancienne passe en ambre avec « Dernière position connue » et son heure ; en l’absence de données, affiche la frise et une alternative textuelle. Ne dessine pas de ligne droite qui se ferait passer pour un itinéraire confirmé.
- Laisse la personne explorer la carte sans recentrage forcé. Propose un bouton « Recentrer » et une alternative accessible aux gestes de zoom. Pas de zoom, de rotation ou de poursuite caméra imposés ; en mouvement réduit, les positions s’actualisent directement.
- À la remise **confirmée par le parcours métier**, passe le statut au vert et affiche l’heure ou la preuve prévue. La présence du marqueur à destination ne prouve jamais la remise. Ne révèle pas une position à un compte ou un site non habilité.

 
## 12.5. Preuves de qualification
 
Pour chaque animation, enregistre **l’écran réel, la source de données, les couleurs, la valeur avant/après, le déclenchement et le repli**. Qualifie par vidéo : première apparition, changement de période ou de site, interruption, retour d’onglet, données absentes ou anciennes, réseau coupé et réduction des animations. Pour la carte, teste séparément : position reçue, arrêt des mises à jour, absence d’itinéraire et livraison confirmée.
 
Ne valide ni une fausse donnée, ni une animation qui masque un montant, ni une carte qui invente un mouvement. **Tous les contrôles réalisables sans Mayak doivent être verts.** Les seuls essais incompressibles sur téléphone ou appareil réel sont signalés dans la fiche du test groupé et ne bloquent pas le vert global autonome.

 
**Critère final :** le contenu, la composition et le mouvement doivent être reconnaissables comme ceux de **BootiK**, pas comme ceux d’un modèle réutilisable pour n’importe quelle application. Un défaut logiciel encore corrigeable bloque le vert global ; seuls les essais physiques incompressibles, regroupés et signalés, n’en empêchent pas la déclaration.
 
**Livraison attendue : une refonte cohérente dans chaque détail, cinq onglets inférieurs décidés et qualifiés sans solliciter Mayak, et le vert global pour tout ce qui peut être terminé de façon autonome.**