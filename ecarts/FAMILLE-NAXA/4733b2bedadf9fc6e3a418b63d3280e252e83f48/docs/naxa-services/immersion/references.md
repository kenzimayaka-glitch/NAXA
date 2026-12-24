# NAXA Services · Registre des références

Les [12 MP4 et le README](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/tree/f21e4115144efcd7f72799ec8345384b74bf57f2/VIDEOS) sont sur main. La branche applicative est distincte. Deux séries de photogrammes répartis sur chaque durée, six puis vingt-quatre, servent au relevé. Les plages en secondes sont approximatives. Elles localisent un mouvement et ne permettent ni une mesure précise de sa durée ni une validation du rendu Android.

| Clip | Passage | Observation | Décision Android |
|---|---|---|---|
| Clic Droit | 11–25 s | Le sélecteur s’étire, le menu part de son point d’ancrage et la structure du contenu précède les données. | Indicateur d’onglet et menu du compte. Stabiliser les dimensions avant chargement. |
| Code & Chill · 4 Boxes | 2–5 s | Les cases se rapprochent, changent de position puis convergent en un signe de validation. | Distinguer saisie et validation du code local. Aucun vert tant que la vérification du code a échoué ou reste en cours. |
| Code & Chill · Liquid Login | 1–4 s | Une surface glisse entre les deux parties du formulaire. | Garder le clavier et les champs stables. Ne pas transporter la vague sur un écran de téléphone étroit. |
| Code & Chill · Delete Button | 2–4 et 6–8 s | Le texte du bouton disparaît vers l’icône et la surface se contracte. | Ne pas faire disparaître le motif ni la conséquence d’une suspension. Confirmer d’abord la décision puis relire le résultat. |
| DailyFlutterUI · Dark Mode | 8–15 s | La même liste passe du clair au sombre puis revient, sans perdre ses repères. | Palette commune. Préserver le compte, le site, la pile et les champs. Tester le contraste en cours de bascule. |
| DailyFlutterUI · Live Tracking | 3–17 s | La commande laisse place au tracé. Le détail reste sous la carte. | Frise de ticket et référence visibles. Les coordonnées client et les preuves de présence ne constituent pas un flux de livraison. Aucun trajet extrapolé. |
| Flutter Billing | 6–16 s | Passage de la vente au reçu, puis au papier et au QR. | Montants immédiatement exacts. Distinguer génération et sortie physique. Aucun ajout de scanner. |
| Kree8 Studios | 2–8 s | Le sujet reste identifiable quand le défilement laisse apparaître le texte. | Déplacement borné de la photo de l’accueil. Pas de défilement automatique derrière les champs de connexion. |
| Sabir Developer | 9–33 s | Les mesures et les options précèdent la fiche, puis un état de confirmation distinct apparaît. | Donner priorité au créneau et à l’état relu. Séparer progression réelle et projection dans les objectifs. |
| UX/UI Brainy | 3–11 s | Les options modifient progressivement le visuel principal sans déplacer la sélection. | Conserver le contexte du dossier et le choix des prestations. Écarter le moteur 3D. |
| Wueprey | 1–10 et 13–18 s | Le QR mène à une carte, puis les étapes sont distinguées avant la commande. | Le reçu et les étapes doivent se lire indépendamment. Pas de nouvelle règle de fidélité. |
| Zee Palm Labs | 6–15 s | La photo passe de la liste à la fiche et reste un repère au retour. | Retenir une entrée photographique à destination explicite. La continuité par élément partagé reste à démontrer. |

## Registre des effets

| Effet | Usage ou décision |
|---|---|
| LiquidHeart | Écarté, aucun favori à créer. |
| SquashToggle | Conserver la réponse tactile native des interrupteurs. |
| SegmentedControl | Sélection de période, indication visuelle à qualifier. |
| ExpandingSearchBar | Applicable aux recherches existantes. Vérifier le focus et la fermeture du clavier. |
| OriginMenu | Menu de compte ancré. |
| SkeletonReveal | Réserver aux données différées. Le chargement du bilan reste indéterminé. |
| MorphingButton | Réserver à un résultat relu, sans masquer le texte. |
| HoldToConfirmButton | Pas de maintien obligatoire. |
| MagneticButton | Écarté sur écran tactile. |
| VelocityTiltSlider | Écarté sans curseur métier existant. |

## Parcours et mouvement

| Déclencheur | Entrée, sortie et retour | Interruption ou réduction | Preuve attendue |
|---|---|---|---|
| Choix d’un onglet | Couleur en 180 ms. Fondu avec déplacement vertical léger de la destination, restauration de la pile. | Changement de cible, conserver la dernière sélection. Avec animations système à zéro, atteindre la cible directement. | WorkspaceUiTest et vidéo du parcours hors ligne. |
| Appui sur le menu du haut | Panneau et voile natifs. Les droits limitent la liste. Retour au contenu précédent. | Fermeture sans enregistrement. Vérifier le retour du focus. | WorkspaceJourneyTest et TalkBack. |
| Défilement de l’accueil | La photo suit une fraction du déplacement. La légende reste lisible. | Retour sans minuteur. Contrôler la parallaxe en mode réduit. | Enregistrement du défilement aller et retour à compléter. |
| Retour système | Progression du contenu et nom de la destination. Dépiler seulement au terme du geste. | Annulation sans changer la route. | Aperçu intégral, clavier, formulaires et liens entrants à vérifier. |
| Modification du site ou de la période | Relecture des montants, barres à échelle commune pour les deux valeurs de chaque site. | Aucune interpolation de l’argent affiché. | Contrôle des valeurs et de la période à compléter. |
| Changement de statut du pressing | Segment de 250 ms, historique horodaté associé à la pièce. | Un échec laisse l’état enregistré inchangé. | Relecture après interruption à vérifier. |

## Données et représentations

La jauge circulaire dépend du montant de l’objectif enregistré. Seul le tracé est borné à 100 %. La prévision reste violette. L’anneau distingue les canaux du mois à Douala sur les ventes positives enregistrées, y compris Mobile Money déclaré manuellement. Les barres des rapports comparent deux montants au sein du même site. La courbe s’interrompt aux périodes sans vente positive. Les valeurs journalières restent lisibles dans la liste.

Le détail des 18 situations, les variantes conditionnelles et les limites des mesures figurent dans [le registre des animations](animations.md). Les capteurs de pointage et les adresses clients ne constituent pas une source autorisée de suivi de livraison. Aucun itinéraire n’est inventé.

Le relevé par photogrammes est complété par [les mesures des 12 vidéos](mesures-references.csv). Les [scénarios de mouvement](storyboards.md) relient les choix de conception à la recette Android.
