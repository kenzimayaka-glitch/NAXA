# NAXA TV — Contre-audit du cahier et proposition des parcours 360°
23 décembre 2026 (Douala). Audit de la version documentaire vérifiée `327dc7db929a494511ae7c045c68c737b068155d` et du registre annexé. À la demande suivante de Mayak, profil, paramètres, photo, livechat support, collaboration et contact sont intégrés comme exigences §27 du cahier. Le présent document propose l'ordre, les parcours et leurs sorties avant la phase d'interface. Aucun code, compte, achat, contact extérieur, émission ou publication en production. 

## A. Preuves de lecture et périmètre
- Le [CDC](CAHIER_DES_CHARGES_NAXA_TV_V1.md) comporte 26 sections avant l'ajout §27 et contient effectivement tous les identifiants F01–F17. Les 16 solutions commerciales sont intactes, My NAXA interne, Android premier, zéro abonnement et zéro dépense supplémentaire. Les nouveaux parcours Ma soirée NAXA et NAXA Sport sont validés §26 ; l'accès obligatoire compte gratuit remplace l'ancien accès visiteur §5 et §24.9.
- [Registre YouTube](recensement/YOUTUBE_LIVE_2026-12-23.tsv) relu par traitement des lignes : 512 entrées, 512 identifiants vidéo distincts, 512 identifiants chaîne distincts, 319 dates de début de flux ≥24h. Toutes portent encore CANDIDAT_NON_QUALIFIE_CM. Ce registre ne couvre que cette source, pas l'ensemble des candidates des 7 fournisseurs ; TV, radio, caméras et programmes sont distingués.
- Le cahier ne prouve pas une application construite. Lettres V = décision validée et non recette réussie ; état des 17 modules logiciel à construire/qualifier. Les 121 parcours ci-dessous sont une **proposition de familles de parcours à vérifier** à la prochaine étape, pas 121 interfaces ou routes déjà codées ; variantes multiples à dériver ensuite par rôle, droits, état et mode de lecture. Aucun nombre exhaustif d'écrans avant inventaire de navigation et UI/UX.

## B. Audit contradictoire : dépendances, incohérences et corrections proposées
| Point | Constat relu | Décision/proposition de parcours |
|---|---|---|
| A01 — Accès | §5/24.9 compte obligatoire ; §26 précise ouverture YouTube officielle et chemin direct ; une ancienne formulation de lecture publique sans compte a été remplacée. | Authentifier l'espace NAXA, conserver écran d'aide accès/CGU ; ne jamais imposer engagement/publicité pour une vidéo YouTube. Si intégration non compatible : lien officiel externe. Déconnexion, deep link et cache contrôlés partout. |
| A02 — Catalogue vs droits | 512 directs YouTube, 319 datés ≥24h, autres sources et offres FAST ; aucune preuve d'accès complet CM sur l'ensemble. | En gestion : importer → dédupliquer → qualifier par édition, type, droit, territoire, coût et âge → seulement publier. Mêmes parcours data-driven sur chaque source, aucun total artificiel. |
| A03 — TV linéaire vs programmes | Direct central ; vidéos à la demande, marathons, animateurs live, radio, caméra et chaîne réelle diffèrent. | Catalogue/liste/EPG par nature, direct et VOD séparés. Afficher clairement replay, live, programme à venir et état indisponible. Priorité TV et divertissement plutôt que numéros gonflés. |
| A04 — Lecteurs différents | §17 prévoit toutes les commandes mais les sources n'ont pas les mêmes droits ni capacités. | Contrat par média : lecture, seek/DVR, cast/PiP, sous-titres natifs, traduction, download, audio et publicité indépendants. Bouton indisponible avec motif quand pertinent ; ne pas imiter une commande sur lecteur tiers. Un seul parcours de lecteur commun avec adaptateurs éprouvés. |
| A05 — Continuité/offline | §4/24.9 impose hors ligne sous droits/session, pas de direct sans Internet. | Mode éco et téléchargements séparés ; interruption/reprise, compte changé/révocation/expiration et données cachées, contrôle PIN aux entrées hors ligne. |
| A06 — Antenne propre | NAXA One envisagée en linéaire ; §9 interdit hébergement vidéo non maîtrisé ; coût zéro. | Distinguer VOD, diffusion programmée synchronisée sous droits et vraie antenne technique continue. Test commun sur deux lecteurs ; ne pas déclarer du live ni programmer publiquement sans capacité, droits et coût vérifiés. |
| A07 — Régie | §7 protège le lecteur tiers ; §24.4 précise ticker dans signal propre ou tiers explicitement autorisé. | Politique de placements par chaîne/version/âge : plein écran propre, zone propre extérieure si autorisée, aucun overlay YouTube, pas de coupure publicitaire non autorisée. Prévisualisation, choix de fréquence, expiration et retrait immédiat ; aucune vue maquillée. |
| A08 — Ma soirée | §26.1 exige choix précis et jusqu'à 10 films ; année upload/langue recherchée ≠ métadonnée de l'œuvre confirmée, quota Gemini/YouTube. | Dialogue libre ou choix, prénom/heure local, Gemini sans PII ; catalogue vérifié, ne pas promettre 10 titres en tout état, retour filtrage ou recherche directe, fallback local. |
| A09 — Sport | §26.2 : données sport ≠ droits vidéo, gratuit API-Football 100/jour, football-data différé. | Score horodaté, données partielles et couverture saison ; bouton regarder uniquement sur rencontre rattachée à un flux réellement autorisé au CM. Pas de cotes/pari. Mutualiser et plafonner ; affichage de retard. |
| A10 — Audience | §24.8 distingue sessions, comptes, installations, personnes et consentements ; lecteur tiers n'expose pas nécessairement les métriques souhaitées. | Mesurer événements accessibles et agrégats NAXA, pas individus réels sans preuve ; distinguer direct/replay/clic/vente, source/estimation, avertir couverture. Aucun accès bloqué pour refus de mesure facultative. |
| A11 — Administration | §8/F16 répartissent les missions, mais pas de nouveaux rôles ; rôle technique ne doit pas publier sans habilitation. | My NAXA et ses six rôles existants, opérations et habilitations granulaires, refus côté serveur, journal. Permissions exactes à vérifier avant code ; aucune nouvelle identité staff implicite. |
| A12 — Famille, jeux et chat | §2,5,6 prévoient classification, PIN et modération ; les chats F09/F10 sont participatifs, pas support. | Toujours dissocier profil adulte/enfant, verrou global sur tous les chemins, contrôle parental et signalements ; pas de contact privé adulte-enfant. Ajouter livechat *support* et demande collaboration comme demandé §27, sans transformer en réseau social ouvert. |
| A13 — Profil incomplet | §5/F12 mémorisent préférences et déconnexion, mais le profil personnel/photo, écran paramètres complet, choix jour/nuit et contact ne formaient pas un parcours explicite. | Ajout §27 : photo/nom/compte, préférences, thème, langue, accessibilité, consentements, déconnexion, support et collaboration avec circuit My NAXA. |
| A14 — Radio & musique | §23 donne 298 radios recensées historiquement, 51 lignes de flux, pas de preuve de lecture de toutes ; musique exige droits voisins et streaming distincts. | Radio/sources, grille, direct, épisodes et réécoute par capacité ; audio de fond seulement autorisé. Pas de réutilisation brute de flux ou musique protégée. |
| A15 — Frais et exploitation | Gratuit pour le téléspectateur ne veut pas dire infrastructure, données, droits ni production sans frais. Aucun service payant/compte contacté autorisé. | Prévoir budget/alertes et repli au catalogue ou statut honnête ; recettes réelles après mandat. Auth et livechat ne doivent pas réclamer SMS payant ou conseiller 24/7 non disponible. |
| A16 — UI et navigation | §9 propose 5 onglets, TV centrale, header/tiroir/menu et navigation Android. L'inventaire des parcours n'est pas une liste définitive d'écrans. | Ne pas figer les couleurs/maquettes maintenant. Proposer organisation logique : dossiers d'accès, lecture et recherche communs, TV au centre, radio/replay et Mon espace, univers accessibles sans prolifération d'onglets. Contre-auditer toute destination avant prompt maître. |

## C. Propositions structurantes pour cette étape
1. **L'expérience TV sans friction** : après première authentification, accueil global avec accès TV en un geste ; onboarding goûts (genre/langue/région) facultatif et court, configuration fine accessible ensuite. La télévision reste principale, pas une page d'accueil encombrée.
2. **Un moteur de lecture commun et un registre de capacités** : chaque lecteur et contenu annonce ses droits et possibilités réels ; le spectateur voit les actions disponibles, récupère le bon état, et n'a pas besoin de comprendre la différence entre protocoles.
3. **Mon espace complet** : profil/photo, réglages langue, jour/nuit, accessibilité, notifications, qualité/data, sécurité familiale, téléchargements/rappels/favoris et déconnexion ; aide accessible depuis profil/paramètres et en cas d'erreur lecture ; support NAXA livechat et demande de collaboration séparés des interactions des émissions.
4. **Une seule chaîne de publication** : catalogue, programmes propres, radio, événements, annonces et campagnes passent par l'administration My NAXA du brouillon à la validation, publication, retrait et rapport ; pas de console staff parallèle. La régie connaît les placements autorisés et les statistiques réelles.
5. **Des parcours qui se terminent par un résultat lisible** : lecture effective ou motif, demande de collaboration avec référence et suivi, rappel effectif ou erreur, score confirmé, profil sauvegardé et relu. Dans les erreurs récupérables, préserver le contexte/choix ; action destructive confirmée, distinction entre hors ligne, droit absent, statut inconnu et source expirée.
6. **Réduire la multiplication d'écrans** : les 121 parcours correspondent à des tâches distinctes ou à une variante structurante, et peuvent partager les mêmes destinations (lecteur, profil, recherche, fiche contenu, formulaire support). Les traitements communs auth, droits, âge et coût sont référencés, pas re-développés par module. Les 5 onglets et le centre TV sont maintenus comme direction déjà prévue, maquettes et effets décidés à la phase UI/UX.
7. **Maîtriser coûts et preuves** : réutiliser briques famille vérifiées, sources gratuites en cache dans limites, test lecture réelle CM, mesures de consommation, qualification des droits et variantes sur candidat Android cumulatif. Ne pas demander d'APK partiel et ne pas lancer de développement avant achèvement du CDC/prompt maître.

## D. Règles communes pour tous les parcours
- Acteurs : non connecté (auth, mentions et aide accès seulement), client adulte (compte gratuit), profil enfant géré par responsable, joueur/participant/ami selon permissivité, staff My NAXA via les six rôles déjà existants ; pas de création implicite de rôle. Les permissions s'appliquent aux routes, API, notifications, liens, notifications internes, chat et stockage, pas simplement à ce qui est visible.
- Exigences d'état transversales : première ouverture et session restaurée, compte suspendu/révoqué/changé, réseau lent/coupé, processus interrompu, chargement, attente, résultat absent/vide, erreur actionnable, succès après vérification, annulation/retour/pause, expiration/licence retirée, restauration des choix, contrôle parental, orientation et accessibilité. Test états uniquement lorsqu'ils sont applicables, pas de variante fictive.
- Recette future : ID parcours, module/route, acteur et précondition, source/édition, droit, action, résultat observable/persisté, matrice d'états, candidat SHA, recette et preuve (capture, vidéo, log autorisé, valeur avant/après) et verdict. Les critères originaux TV00–10, TN, PLAYER, API, AMAGI, MULTI, RADIO, AUD, AUTH, YT, MS, SPORT, PRO et CONTACT demeurent ; le parcours est une organisation fonctionnelle et ne réduit pas les recettes techniques existantes. 
- Aucun parcours de lecture/film/chaîne non qualifiée n'est marqué vert. Les parcours utilisables hors intégration peuvent être réalisés séparément plus tard mais les preuves de bout en bout restent distinctes. Aucune publicité additionnelle sur lecteur incompatible, aucun faux live, pas de paiement ni offre pour adultes payante.
- Pour les 512 YouTube et les autres sources, même parcours de qualification par entrée, et validation individuelle quand nécessaire ; ne pas compter 512 écrans ni refaire le même composant. 
- Les lignes de la matrice ne sont pas des routes finales. Le registre de destinations Android, les états visuels, les overlays natifs, navigation et UI/UX seront figés après validation de ces parcours.

## E. Matrice proposée : 121 parcours en 18 familles

### 1. Accès & identité (8 parcours)
Rattachement : F12–F13 · AUTH01–12. Acteurs : Client, responsable familial.

| ID | Parcours | Séquence nominale | Variantes/contrôle de sortie |
|---|---|---|---|
| P001 | Installation et première ouverture | Lancement → présentation → inscription ou connexion → choix de langue → accueil global | Aucun accès contenu avant session ; compte gratuit |
| P002 | Inscription et validation | Adresse → validation → création → session → accueil global | Compte existant, code expiré, réseau lent, pas de SMS facturable |
| P003 | Connexion & session | Connexion → restauration → accueil global ou destination explicitement demandée | Erreur identifiant, compte suspendu, restauration autorisée seulement |
| P004 | Récupération | Demande → vérification → renouvellement → session | Limitation d'essais, code expiré, non-divulgation du compte |
| P005 | Déconnexion et changement de compte | Déconnexion → purge de la session → nouvelle connexion | Aucun historique, profil, cache ou téléchargement d'un autre compte |
| P006 | Appareils et révocation | Mon espace → appareils → retirer → retour état | Session révoquée bloquée ; accès hors ligne sous licence et session valides |
| P007 | Lien direct, notification, raccourci | Destination reçue → auth → vérification droits → destination | Refus avant connexion, après révocation, âge ou territoire non autorisé |
| P008 | Identité, confidentialité, retrait | Compte → préférences de données → export, suppression ou fermeture | Consentement de mesures facultatives distinct ; retour à connexion et nettoyage |

### 2. Accueil TV et recherche (7 parcours)
Rattachement : F01–F02–F12 · TV02–03. Acteurs : Spectateur.

| ID | Parcours | Séquence nominale | Variantes/contrôle de sortie |
|---|---|---|---|
| P009 | Accueil personnalisé | Accueil global → collections/affiches actualisées → fiche exacte ou direct → retour | Pas de lancement automatique mobile, première visite sans historique |
| P010 | Explorer catalogue | Pays → langue → catégorie → chaîne → fiche | Filtres cumulables ; inconnu, indisponible et contenu interdit distincts |
| P011 | Recherche unifiée | Recherche → résultats par type (chaîne, programme, film, radio) → fiche | Aucun résultat, orthographe approximative, source/territoire non confirmé |
| P012 | Favoris et listes | Fiche → ajouter/retirer → liste → réordonner → rouvrir | Dédoublonnage, synchronisation, préservation sur retour |
| P013 | Chaîne en cours | Fiche chaîne → maintenant/ensuite → lire | Programme inconnu ≠ faux EPG ; actualiser heure, affiche, programme et état ensemble |
| P014 | Zapping | Lecture → précédent/suivant/choix direct → nouvelle chaîne | Pas de double session, pas de préchargement excessif, reprendre ancienne chaîne |
| P015 | Partager et retrouver | Partager lien autorisé → ouvrir chez autre client → vérifier | Pas de partage d'URL privée, stream hors droits ou accès visiteur |

### 3. Lecteur multimédia commun (8 parcours)
Rattachement : F01/F03/F05/F06 · PLAYER01–12. Acteurs : Spectateur.

| ID | Parcours | Séquence nominale | Variantes/contrôle de sortie |
|---|---|---|---|
| P016 | Lire une source | Fiche → choix lecture → première image/son → état réel | Source HLS/DASH/MP4 ou lecteur officiel ; échec codec/droit/geo |
| P017 | Plein écran et ratios | Lecture → grand écran portrait/paysage → ajuster/zoom → revenir | Position, état et navigation système restaurés |
| P018 | Commande audio et sous-titres | Lecture → volume/mute → pistes/langues → reprise | Focus audio, appel, Bluetooth, volume restauré ; commandes accessibles |
| P019 | Contrôler le temps | Replay/VOD → barre temporelle / -/+ → reprise | Durée, chapitres/vitesse si support ; seek hors limite bloqué |
| P020 | Retour en direct | Live avec DVR → pause/revenir → badge retard → retour au direct | Si pas de DVR, action désactivée ; pas de simulation |
| P021 | Mini-lecteur / PiP / cast | Lecture autorisée → bascule → contrôle système → retour | Si non autorisé, pas de bascule ; PIN et droits réévalués |
| P022 | Interruption / reprise | Perte réseau, appel, fermeture ou rotation → reprise autorisée | Pas de double lecture, ni de volume inattendu, ni de position fictive |
| P023 | Écran verrouillé et accessibilité | Verrou gestes → déverrouiller → TalkBack/texte → retour | Toujours contrôle de sortie, gestes système, réduction animation |

### 4. Guide, agenda et replay (5 parcours)
Rattachement : F02–F03 · TV03. Acteurs : Spectateur.

| ID | Parcours | Séquence nominale | Variantes/contrôle de sortie |
|---|---|---|---|
| P024 | Guide par journée et chaîne | Guide → créneau → détails (titre, synopsis, heure locale, classification) | EPG expiré/manquant : libellé honnête ; image liée au vrai programme |
| P025 | Rappels et agenda | Programme futur → délai → rappel → confirmer → ouvrir | Conflit, annuler, changement heure, notification désactivée |
| P026 | Programme terminé | Guide → émission passée → replay → reprendre | Absent/expiré : état explicite, alternative autorisée |
| P027 | Enregistrement programmé | Fiche programme futur → droit de fixation/prestation → programmer → état réel → terminé → notification → télécharger si autorisé → hors connexion | Conflit/report, réseau, échec/stockage, annulation, expiration ; aucun fichier fictif. Rappel/replay si enregistrement non permis |
| P028 | Historique et continuité | Continuer → reprendre film/épisode/replay → fin → supprimer historique | Mode privé, expiration/compte changé, reprise autorisée uniquement |

### 5. Cinéma, séries et Ma soirée NAXA (7 parcours)
Rattachement : F04–F12 · MS01–08. Acteurs : Spectateur.

| ID | Parcours | Séquence nominale | Variantes/contrôle de sortie |
|---|---|---|---|
| P029 | Vidéothèque | Genre/collection dynamique → affiche exacte → fiche œuvre → disponibilité → lecture officielle | Film complet ≠ trailer ; affiche/source/licence par œuvre, contenu expiré signalé |
| P030 | Séries et saisons | Fiche → saison → épisode → suite contrôlable | Épisode non licencié ou absent ; pas de faux épisode |
| P031 | Recherche de film | Titre/acteur/genre → filtre langue/année → résultat → ouvrir | Année de sortie ≠ upload, VF/VO/VOSTFR vérifiées |
| P032 | Liste à voir et bandes-annonces | Fiche → bande-annonce autorisée → liste → lecture volontaire | Trailers séparés ; ne pas démarrer automatiquement |
| P033 | Compagnon IA personnalisé | Ma soirée → salutation locale → genre/humeur → période → format | Prénom local, âge; choix textuel ou bouton ; modifier sans repartir |
| P034 | Résultats de Ma soirée | Critères finalisés → catalogue qualifié/Gemini → jusqu'à 10 films → sélectionner → bon film → lecture | Moins de 10 affichés honnêtement ; pas de lien inventé, revalider avant lecture |
| P035 | Repli conversationnel | Quota IA/YouTube, réseau ou aucun film → filtre guidé / élargissement proposé | Aucune bascule payante ; accès direct recherche sans obligation de dialogue |

### 6. Économie data et téléchargement (5 parcours)
Rattachement : F05 · TV04/PLAYER. Acteurs : Spectateur.

| ID | Parcours | Séquence nominale | Variantes/contrôle de sortie |
|---|---|---|---|
| P036 | Configurer consommation | Mon espace/lecture → Wi-Fi/mobile → qualité et budget → appliquer | Profil unique : expliquer limite, pas de débit fictif |
| P037 | Réseau faible et repli | Buffering → choix baisse qualité / audio autorisé → reprise | Mesure débit et résolution réelle ; arrêter si budget atteint selon choix |
| P038 | Télécharger | Fiche ou enregistrement terminé autorisé → résolution/taille → Wi-Fi ou auto Wi-Fi consenti → file → intégrité/fin | Droits, espace, quota, autorisation manquants : refus clair |
| P039 | Gérer la file | Téléchargements → pause/reprise/annulation/suppression → état local | Doublon, réseau ou espace insuffisant ; pas de téléchargement YouTube non permis |
| P040 | Regarder hors ligne | Session locale valide → contenu téléchargé → lecture → reprise | Licence expirée, compte changé, révocation/PIN : refuser et expliquer |

### 7. Traduction et accessibilité linguistique (5 parcours)
Rattachement : F06 · TN01–10. Acteurs : Spectateur.

| ID | Parcours | Séquence nominale | Variantes/contrôle de sortie |
|---|---|---|---|
| P041 | Pistes natives et doublage | Lecteur → audio/sous-titres → piste fournie → choisir | Pas de doublage inventé ; persister préférence |
| P042 | Traduire piste texte | Piste autorisée → FR/EN → modèle Wi-Fi → sous-titres synchronisés | Modèle absent, langue non supportée, faible confiance visible |
| P043 | Transcrire localement | Pas de piste → droit explicite → analyse locale → traduction | Lecteur externe/DRM/refus : pas d'extraction |
| P044 | Restaurer après changement | Seek, zapping, silence, connexion ou retour → recalage | Aucun segment ancien ; retard/CPU/accents et désactivation |
| P045 | Adapter la lecture | Réglages sous-titres position/taille/fond/double piste → relire | TalkBack et scores/commandes non masqués |

### 8. Radio et podcasts (5 parcours)
Rattachement : F07 · RADIO01–08. Acteurs : Auditeur.

| ID | Parcours | Séquence nominale | Variantes/contrôle de sortie |
|---|---|---|---|
| P046 | Chercher une radio | Pays/région/fréquence/langue → station → fiche → écouter | Radio sans flux autorisé reste indisponible, 298 ≠ stations en écoute |
| P047 | Radio NAXA et grille | Radio propre → émission/présentateur → direct ou calendrier → rappel | Radio propre non diffusée : annoncer indisponibilité |
| P048 | Écoute arrière-plan | Radio autorisée → verrouillage, casque/Bluetooth, interruption → reprise | Respect lecteur et droits ; pas d'audio YouTube détourné |
| P049 | Podcasts et replays | Émission → épisodes → lecture / téléchargement autorisé → reprendre | Date, durée, expiration et licence distinctes |
| P050 | Favoris et file audio | Station/podcast → favori/listes → mini-lecteur → retrouver | Changer de compte et priorité audio sans double son |

### 9. Musique (4 parcours)
Rattachement : F08 · TV06. Acteurs : Auditeur.

| ID | Parcours | Séquence nominale | Variantes/contrôle de sortie |
|---|---|---|---|
| P051 | Découvrir | Artiste/album/genre → fiche → titre ou clip autorisé | Source/droits musique et image, pas de catalogue inventé |
| P052 | Écouter et file | Titre → lecture → file/suivant/shuffle/répétition → fin | Piste indisponible, avec transitions et respect focus audio |
| P053 | Playlists | Créer, ajouter, retirer, réordonner → rejouer | Isolation par compte et synchronisation |
| P054 | Musique hors ligne | Téléchargement autorisé → lecture hors ligne → retrait | Pas de capture d'un service extérieur ; licence et compte valides |

### 10. Sport (6 parcours)
Rattachement : F02/F10 · SPORT01–10. Acteurs : Fan.

| ID | Parcours | Séquence nominale | Variantes/contrôle de sortie |
|---|---|---|---|
| P055 | Calendrier sportif | Sport → compétition/équipe → aujourd'hui/en cours/à venir/finis → fiche | Couverture saison, décalage, report/annulation |
| P056 | Fiche match et statistiques | Rencontre → score/statut/minute/buteurs/cartons/compos/classement → rafraîchir | Horodatage et retard explicites, donnée manquante jamais inventée |
| P057 | Suivre son équipe | Lions Indomptables/club/compétition → favori → alertes choisies | Pas d'alerte doublon, correction score, option anti-spoiler |
| P058 | Regarder la rencontre | Fiche match → rapprochement EPG/flux officiel → lecture si CM/droits | Sinon score et lien officiel, pas de fausse retransmission |
| P059 | Après-match | Résultat → résumé/vidéo officielle → classement → prochain match | Pas d'extraits piratés, statistiques réelles |
| P060 | Quota sportif | Source à la limite → cache partagé et fraîcheur → reprise prochaine actualisation | Pas de fausse minute, aucune API facturable |

### 11. NAXA Play (6 parcours)
Rattachement : F09 · TV07. Acteurs : Joueur, profil admissible.

| ID | Parcours | Séquence nominale | Variantes/contrôle de sortie |
|---|---|---|---|
| P061 | Découvrir jeux et quiz | Catalogue → règles → choisir solo/duel → lancer | Gratuité, aucune mise ni récompense liée à vues tierces |
| P062 | Matchmaking public | Choix jeu/niveau → attente → adversaire → duel → score | Refus, timeout, appariement protégé par âge |
| P063 | Duel entre amis | Inviter par lien/code → accepter → partie privée → résultat | Sans partage coordonnées privées, invitation peut être refusée |
| P064 | Défi asynchrone | Choisir → jouer → envoyer défi → second joueur → résultat | Expiration, égalité, serveur autoritaire |
| P065 | Tournoi et classement | Inscrire → rounds → score → classement/badge → historique | Anti-triche, contestation et audit, aucun gain monétaire |
| P066 | Interruption et modération jeu | Déconnexion → reconnecter ou abandon reconnu → score/contestation | Blocage/signalement, pas de contact adulte-enfant |

### 12. NAXA Live, événements et watch party (5 parcours)
Rattachement : F10 · TV06–07. Acteurs : Spectateur, participant.

| ID | Parcours | Séquence nominale | Variantes/contrôle de sortie |
|---|---|---|---|
| P067 | Agenda événements | Calendrier → direct programmé → compte à rebours/rappel → accès | Événement annulé, changement d'heure/territoire |
| P068 | Participer à une émission | Direct → question/vote/sondage → modération → résultat | Consentement, vote idempotent, pas de résultats fabriqués |
| P069 | Chat / réactions | Direct → chat public de l'émission / réactions emoji en temps réel → mute/blocage/signalement | Modération, profil enfant, réactions réelles et absence de contact privé adulte-enfant |
| P070 | Regarder ensemble | Inviter → salle → chacun ouvre son flux autorisé → synchroniser | Pas de retransmission du flux d'un autre utilisateur ; refus/retard/départ |
| P071 | Replay, extraits et retour | Événement terminé → replay/extrait autorisé → liste/partage | Droit absent ou publication retardée : afficher statut réel |

### 13. Stories, actualités locales et promotion (5 parcours)
Rattachement : F11/F15 · TV08. Acteurs : Spectateur.

| ID | Parcours | Séquence nominale | Variantes/contrôle de sortie |
|---|---|---|---|
| P072 | Stories et talents | Choisir catégorie → extrait autorisé → détail → épisode complet | Pas d'UGC V1, pas d'autoplay mobile abusif |
| P073 | Actualité et événements locaux | Région choisie → annonce/date/source → détail → calendrier | Pas de géolocalisation imposée ; actif/expiré/corrigé/motif |
| P074 | Découvrir la famille NAXA | Émission ou annonce → fiche solution → lien officiel / demande de démo | Les 16 solutions, pas d'exposition données internes ni envoi sans geste |
| P075 | Publicité et bannière côté client | Programme → ticker autorisé → disparaît ou clic facultatif → destination → retour | Pas de surimpression YouTube ; sous-titres/contrôles libres ; fréquence et âge |
| P076 | Notifications des campagnes | Opt-in → catégories → réception → ouvrir ou ignorer → désactiver | Aucune notification marketing obligatoire ; distinguer annonce NAXA et officielle |

### 14. Mon espace, famille et support (15 parcours)
Rattachement : F12–F13 · TV05/AUTH. Acteurs : Adulte responsable, enfant, support.

| ID | Parcours | Séquence nominale | Variantes/contrôle de sortie |
|---|---|---|---|
| P077 | Gérer les préférences | Langue, qualité, thème, liste, rappels, mode privé → enregistrer → restaurer | Choix et historique distincts par profil ; consentement indépendant |
| P078 | Créer/changer profil familial | Adulte → profil enfant → âge/temps d'écran → PIN → basculer | Privé adulte inaccessible, validation avant achat n'existe pas |
| P079 | Verrouiller chaîne/contenu | Profil responsable → catégorie/chaîne → PIN → refuser en lecture | Test recherche, notification, lien, cast, replay, historique, téléchargement |
| P080 | Récupérer contrôle parental | Adulte → récupération sûre → nouveau PIN → retrouver règles | Pas de réinitialisation accessible au profil enfant |
| P081 | Signaler une chaîne ou contenu | Fiche/lecteur/jeu → motif → preuve minimale → statut | Support avant auth seulement pour accès ; contenu signalé non publié par défaut |
| P082 | Support / accessibilité | FAQ, réglages lecteur, signalement incident → suivi → réponse | Données limitées, TalkBack et grossissement, recontact autorisé |
| P083 | Profil personnel | Mon espace → profil → consulter nom/prénom/pseudo et identité → modifier → confirmer → relire | Validation et édition des champs autorisés ; pas de fuite intercomptes |
| P084 | Photo de profil | Profil → photo → galerie/caméra consentie → aperçu et recadrage → enregistrer ou supprimer | Permission refusée, fichier invalide, poids/format, avatar par défaut et suppression effective |
| P085 | Paramètres langue | Paramètres → français/anglais/système → appliquer → retour à la même destination | Autres langues seulement si qualifiées, contenu/piste audio indépendants |
| P086 | Mode jour/nuit/système | Paramètres → thème clair/sombre/système → appliquer → relancer | Contrastes et préférence persistante sans redémarrage forcé |
| P087 | Accessibilité personnalisée | Paramètres → taille texte/sous-titres/contraste/réduction du mouvement selon système → tester | Respect système, TalkBack et zones tactiles, pas d'option trompeuse |
| P088 | Notifications et confidentialité | Paramètres → catégories rappels/sport/service/marketing séparées → consentir/refuser → enregistrer | Refuser marketing ou analyse facultative ne bloque pas l'accès gratuit |
| P089 | Livechat support NAXA | Aide → contacter NAXA → chat → conseiller disponible → échanges → clôture/historique | Hors horaires/panne : message/ticket et statut ; pas de faux conseiller connecté |
| P090 | Nous contacter / demande de collaboration | Aide → motif collaboration → identité/organisation/contact/objet/message/pièces optionnelles → consentement → soumettre → référence/suivi | Pas de paiement ni promesse d'accord ; validation, pièces limitées et double envoi bloqué |
| P091 | Feedback et suivi des demandes | Aide → demandes → ouvrir conversation/ticket → compléter/fermer → relire | Références et états réels, accès limité au compte ; réponse et délais non inventés |

### 15. NAXA One et radio propre : production d'antenne (7 parcours)
Rattachement : F14/F07 · TV06. Acteurs : Administration, technique, intervenant autorisé.

| ID | Parcours | Séquence nominale | Variantes/contrôle de sortie |
|---|---|---|---|
| P092 | Créer contenu propre | My NAXA → médias → provenance/licences/âge/langues → brouillon | Source et droits musique/image validés ; pas de publication implicite |
| P093 | Préparer conducteur et grille | Choix programme/durée → calendrier/récurrence → validation → EPG | Conflits, trou de grille, version antérieure, date locale |
| P094 | Programmer lecture commune | Grille validée → lancement → spectateurs synchronisés → fin/transition | Réel linéaire ou mode programmé clairement nommé ; coût plafonné |
| P095 | Préparer direct studio | Test technique/audio → aperçu → validation → lancement | Invité consentant, source non valide ou réseau insuffisant : ne pas diffuser |
| P096 | Gérer antenne en direct | Conducteur → titre/transition → questions → urgence/arrêt → reprise | Programme de secours autorisé, aucune mise en scène de direct fictif |
| P097 | Après émission | Fin → archiver si droit → préparer replay/extraits → validation → publier | Droits replay/clip séparés ; expiration et retrait |
| P098 | Radio propre | Programmation émissions → direct audio → replay/podcast autorisé → arrêté | Pas de duplication des capacités ni coût non autorisé |

### 16. NAXA Régie : cycle campagne (6 parcours)
Rattachement : F15 · TV08. Acteurs : Commercial, administration, finance, technique.

| ID | Parcours | Séquence nominale | Variantes/contrôle de sortie |
|---|---|---|---|
| P099 | Préparer campagne | My NAXA → solution/objectif → message/média → destination validée → brouillon | CTA vérifié ; hors famille, données sensibles et mineurs exclus |
| P100 | Prévisualiser ticker | Choix chaîne/type/âge/durée → aperçu normal/plein écran/CC → contrôler | Bandeau non permis bloqué ; YouTube sans overlay |
| P101 | Planifier et approuver | Date/heure/catégorie → règles fréquence/priorité → validation par habilitation → publier | Collision, droits expirés, publication non validée interdite |
| P102 | Diffuser et arrêter | Campagne active → affichages autorisés → pause/arrêt → retrait propagé | Expiration locale, offline et cache ; aucun résidu |
| P103 | Gérer clic et attribution | Impression réellement rendue → clic/QR → lien cible → conversion confirmée | Pas de conversion inventée, dédup et consentement |
| P104 | Analyser / optimiser | Bilan campagne → comparaison créneaux/chaînes → nouvelle version → validation | Coût, fréquence plafond, contrôles finance, pas d'insertion forcée |

### 17. My NAXA : sources, droits et opérations (10 parcours)
Rattachement : F16 · TV00–01/TV09/API/MULTI/AMAGI/YT/RADIO. Acteurs : Administration, technique, finance, support, commercial, BA.

| ID | Parcours | Séquence nominale | Variantes/contrôle de sortie |
|---|---|---|---|
| P105 | Importer les sources | Registre → 512 YouTube et autres candidats → normaliser → dédup → HOLD | Vraie identité/édition, distinction programmes/TV/radio/caméras |
| P106 | Qualifier une chaîne | Fiche → source officielle + droits territoriaux + coût + âge + lecture → arbitrage | Pas de vert sur preuve annuaire ; accès externe/provider distinct |
| P107 | Valider capacités et publications | Autoriser direct/replay/overlay/CC/cast/téléchargement séparément → publier | Droit manquant : HOLD ; tester accès client réel |
| P108 | Rafraîchir flux et EPG | ID ancien/expiré → contrôle officiel → même édition validée → rafraîchir EPG et artwork lié | Lien rompu, contenu changé, aucune substitution silencieuse |
| P109 | Révoquer / retirer | Licence expirée/incidents → suspendre → clients informés → audit | Bloquer cache/replay/dl et campagne incompatible, mécanisme de secours |
| P110 | Gérer droits et sécurité staff | My NAXA → rôle courant → périmètre → action auditée | Six codes existants, aucun privilège implicite ; refus serveur |
| P111 | Modération et support internes | File d'incidents → examen minimal → décision → informer statut → journal | Plainte/examen, contestation, retrait autorisé ; pas de données enfant inutiles |
| P112 | Pilotage coût & disponibilité | État source/quota → alerte → stopper appels à seuil → reprise | Pas de facture ni accès payant non autorisé ; statut exact |
| P113 | Livechat support côté staff | My NAXA → file chats → disponibilité/prise en charge → réponse → clôture/escalade | Support habilité seulement, protection des pièces et traces, annonce honnête hors ligne |
| P114 | Gestion des demandes de collaboration | My NAXA → demandes → catégorie, attribution au rôle existant → examiner/réponse autorisée → statut/journal | Aucun nouveau rôle, aucune signature ou engagement automatique, contenu minimisé et suivi client |

### 18. NAXA Audience 360 (7 parcours)
Rattachement : F17 · AUD01–12. Acteurs : Administration et rôles habilités My NAXA.

| ID | Parcours | Séquence nominale | Variantes/contrôle de sortie |
|---|---|---|---|
| P115 | Collecte permise | Lecture/écoute officielle → événement effectivement rendu → session → agrégat | Exclure clic/page seule, QA, tampon, doublon, tiers non mesurable |
| P116 | Suivi temps quasi-réel | Tableau → lecteurs actifs, pic, durée, régions → filtre → détail | Latence estimée, couverture, compte ≠ personne |
| P117 | Résultats éditoriaux | Programme/chaîne → temps/achèvement/rétention → comparaison → décision grille | Pas de double attribution, direct/replay séparés |
| P118 | Bilan publicité | Campagne → exposition/clic → conversion attestée → rendement | Droit, consentement, attribution et déduplication ; clic ≠ vente |
| P119 | Rapports nationaux et régionaux | Période + filtre/rôle → export CSV/PDF → journal | Agrégats et petites cohortes protégés, rôle non autorisé bloqué |
| P120 | Rapprochement et correction | Événements offline/rejoués → dédup → agrégats et corrections → audit | Pas de chiffres inventés ni statistiques externes fusionnées sans preuve |
| P121 | Confidentialité et gestion quota | Consentement retiré → mesures facultatives arrêtées → suppression/export → contrôle | Ne pas bloquer contenu gratuit ; coûts et alertes avant limites |

## F. Conclusion du contre-audit
Le socle documentaire est cohérent sous réserve des précisions de la section B, aucun module accepté retiré. Exigences profil/paramétrage/livechat/contact ont été ajoutées au CDC sur mandat explicite. Les parcours P001–P121 sont proposés à arbitrage et à décliner en écrans/états après validation. Le TSV [registre des parcours](recensement/PARCOURS_FONCTIONNELS_360_2026-12-23.tsv) reprend les 121 lignes indépendamment de la mise en forme, chaque ID unique. Aucun code, preuve opérationnelle nouvelle ni mise en production.

## G. Enrichissement validé : live interactif et accueil global
À 23 h 48–23 h 50, Mayak complète F10/F14/F16/F17 et l'accueil F01/F02/F04/F12. Les parcours P001–P121 conservent leurs identifiants ; P001/P002/P003/P009 sont rectifiés pour placer l'accueil global après connexion, P069 enrichi pour chat/réactions live. Les douze lignes P122–P133 ci-dessous prolongent les familles existantes, pas de nouvelle famille ni module principal. Total cumulatif : 133 parcours proposés, 18 familles, 17 modules. Le [CDC §28–29](CAHIER_DES_CHARGES_NAXA_TV_V1.md) définit le plafond de trois spectateurs et la direction de l'accueil ; l'[audit CANAL+](AUDIT_REFERENCE_CANALPLUS_CAMEROUN_2026-12-23.md) est une référence observée et non une licence ou reproduction. 

| ID | Famille et rattachement | Acteur | Parcours | Séquence nominale | Variantes et contrôle de sortie |
|---|---|---|---|---|---|
| P122 | NAXA Live, événements et watch party (F10 · LIVE03) | Spectateur | Demander un appel audio | Direct → demander parole audio → sujet/consentement → attendre | Statut réel, annuler/refus, micro jamais activé seul |
| P123 | NAXA Live, événements et watch party (F10 · LIVE04) | Spectateur | Demander une intervention vidéo | Direct → vidéo → demander consentement/permissions → aperçu privé → envoyer | Caméra refusée → audio optionnel ; aucune image publique avant entrée |
| P124 | NAXA Live, événements et watch party (F10 · LIVE03–05) | Spectateur | Salle d'attente et contrôle technique | Demande → file → accepter prévisualisation/régie → vérifier micro/caméra → prêt | Réseau/faible qualité, timeout, retirer demande, acteur admissible |
| P125 | NAXA Live, événements et watch party (F10 · LIVE06–08) | Intervenant | Passer à l'antenne | Régie accepte → spectateur confirme → entrée audio/vidéo → vignette/son → quitter | Maximum trois intervenants ; consentement local, quitter stoppe capture |
| P126 | NAXA Live, événements et watch party (F10 · LIVE08–09) | Intervenant | Changer de mode ou reprendre liaison | À l'antenne → couper micro/caméra / demander mode → reprise/retour attente | Reconnexion sans double place, régie confirme, pas d'écho |
| P127 | NAXA One et radio propre : production d'antenne (F14/F16 · LIVE05) | Régie My NAXA | Gérer file de demandes | Émission → file → sujet/mode/consentement → trier/accepter/refuser → prévisualiser | Rôle existant et droit source, attente/expiration, pas de données privées exposées |
| P128 | NAXA One et radio propre : production d'antenne (F14/F16 · LIVE06) | Régie My NAXA | Admettre trois intervenants | Prévisualisation → admission atomique → un/deux/trois invités → quatrième en attente | Concurrence/réouverture et révocation : jamais quatre intervenants |
| P129 | NAXA One et radio propre : production d'antenne (F14/F16 · LIVE07) | Régie My NAXA | Composer et mixer l'antenne | Studio → choisir cadre principal/vignettes 1/2/3 → preview → diffuser → contrôler mix | Contrôle audio/mute, portrait/paysage, témoin reçoit vraie composition |
| P130 | NAXA One et radio propre : production d'antenne (F14/F16 · LIVE10) | Régie My NAXA | Modération et arrêt d'urgence | Live → message ou invité signalé → couper/retirer/bloquer → continuer/retour studio | Arrêt individuel/global sans allumer caméra/micro ; audit |
| P131 | NAXA One et radio propre : production d'antenne (F14/F16 · LIVE11) | Régie My NAXA | Fin du live et consentement replay | Clôturer file/chat → retirer invités → sauvegarde si droits → publier replay validé | Consentement distinct, expiration, capture supprimée si non autorisée |
| P132 | NAXA Audience 360 (F17 · LIVE12) | Rôles My NAXA habilités | Bilan interactions et interventions | Émission → messages/réactions/demandes/participants/qualité → agrégats → bilan | Compteurs réels, déduplication et coûts ; ne pas qualifier sur simulation |
| P133 | Accueil TV et recherche (F01/F02/F04/F12 · HOME01–06) | Spectateur | Accueil global et affiches immersives | Connexion → accueil hero/collections dynamiques → choisir affiche réelle → fiche exacte/lecture autorisée → retour | TV centrale une action, scroll conservé, profil enfant, source/affiche réelle et changeante, éco, expiration entre clic et lecture |

## H. Précisions validées du 23/12/2026 à 23 h 58 et 59
Le cahier §29.3 rattache visuels dynamiques à contenus réels et temporalisés, clic exact, HOME07–10 ; P009/P013/P024/P029/P034/P108/P133 concernés. §30 : enregistrement programmé, notification, téléchargement manuel/automatique Wi-Fi et lecture hors ligne si droits ; P027/P038–P040 renforcés avec REC01–08. Les parcours communs de téléchargement et lecteur ne sont pas redéveloppés. **133 parcours** conservés. [Contre-audit fonctionnel CANAL+](CONTRE_AUDIT_FONCTIONNEL_CANALPLUS_2026-12-24.md) : extensions proposées à valider, non ajoutées aux 133. Aucun code.

## I. Extensions CANAL+ validées et contre-audit — 24/12/2026 00 h 05
Multi-Live 2–4, Mode Expert et temps forts, Ma bibliothèque, lecture intelligente (intro/récap, épisode suivant, zapping, depuis le début), NAXA Kids et recherche vocale facultative. 17 modules, 18 familles, 141 parcours (133 conservés + 8 nouveaux, 23 enrichis). MUL01–04, EXP01–04, LIB01–04, INT01–05, KID01–04, VOI01–03 ouverts. Gratuité, droits, 512 candidats, accès obligatoire et six rôles My NAXA inchangés. Aucun code, recette verte ni dépense.
Les lignes P011, P012, P014, P019, P020, P025, P027, P028, P030, P038, P039, P040, P056, P058, P059, P060, P078, P079, P080, P107, P115, P116, P133 sont enrichies dans le TSV canonique ; les tableaux précédents sont historiques. Les nouveaux IDs sont VALIDE_NON_EXECUTE ; les anciens gardent leur statut de qualification.

| ID | Famille | Parcours | Nominal | Variantes et sortie |
|---|---|---|---|---|
| P134 | Lecteur multimédia commun | Composer Multi-Live | Direct → Multi-Live → choisir 2 à 4 chaînes → mosaïque | Droits, réseau, plafond, refus 5e, débit cumulé, mode Éco un flux |
| P135 | Lecteur multimédia commun | Contrôler la mosaïque | Mosaïque → choisir son → permuter/remplacer/retirer → plein écran → retour | Son exclusif, arrêt des flux retirés, focus et position |
| P136 | Lecteur multimédia commun | Replier le Multi-Live | Quota/coupure/rotation/expiration → avertir → réduire flux → lecteur simple | Aucun flux caché, pas de relance multiple, audience distincte |
| P137 | Sport | Mode Expert pendant le match | Direct du match → panneau statistiques/temps forts → anti-spoiler → fermer/revenir au direct | Horodatage, retard, source réelle, panneau adjacent si interdit, quota |
| P138 | Mon espace, famille et support | Ma bibliothèque unifiée | Mon espace → reprise/favoris/à voir/rappels/enregistrements/téléchargements → ouvrir/action → relire | États réels, dédoublonnage, expiration, confidentialité et hors ligne |
| P139 | Cinéma, séries et Ma soirée NAXA | Lecture intelligente | VOD → passer intro/récap selon marqueurs → fin → prochain épisode ou annuler | Pas de saut publicitaire, marqueurs réels, droits/âge/data |
| P140 | Mon espace, famille et support | Naviguer dans NAXA Kids | Profil enfant → accueil par âge → recherche/fiche/lecture → sortie PIN | Tous chemins filtrés, temps écran, aucune pub personnalisée ou interaction adulte-enfant |
| P141 | Accueil TV et recherche | Rechercher à la voix | Recherche → micro volontaire → permission → texte modifiable → confirmer → résultat exact | Refus/silence/langue/modèle absent → texte ; local, âge/droits, aucune écoute de fond |

Non-régression : Multi-Live distinct de watch party et régie trois invités ; Expert reprend fiches sport et clips autorisés, pas d'API payante ; bibliothèque réunit états et n'ajoute aucun moteur PVR/download ; zapping et DVR conservés, intro/récap distincts ; Kids hérite du PIN et filtres ; voix réutilise recherche texte. 5 onglets et accueil global conservés. Aucune preuve technique ni de droits ajoutée.

## J. Extension NAXA Play et Mode Duo — contre-audit 24/12 00 h 28
NAXA Play 360° et Mode Duo validés : cinq espaces internes, Ludo, échecs, jeu de lettres générique, cartes, poker adulte amical sans valeur monétaire, moteur commun et parties programmables/notifications, jeu+TV simultanés avec repli. 150 parcours uniques (141 préservés, neuf nouveaux, neuf enrichis), 18 familles, 17 modules, 178 surfaces logiques proposées (135 client, 43 My NAXA). PLAY01–09 et DUO01–05 à qualifier ; une seule vidéo active en Duo. Aucun code, droit acquis, paiement, service facturable ni recette verte.
| ID | Parcours | Séquence | Sortie |
|---|---|---|---|
| P142 | Jouer solo ou local | Catalogue jeu → règles/mode/difficulté → partie solo/local → résultat → sauvegarde/reprise | Coups/règles propres au jeu, bot local, offline si prévu, résultat réel, pas de mise |
| P143 | Gérer salon et équipes | Salons → créer public/privé → paramétrer capacité → inviter/rejoindre → choisir équipe → prêt → partie | Refus/retrait/places, rôles, équipe, concurrence, âge, cartes privées et permissions |
| P144 | Programmer une partie | Jeu/salon → date/heure/fuseau/règles/places → programme facultatif → invités → confirmer → calendrier | Conflit EPG/heure, éditer/annuler, droits/âge distincts, aucun faux rendez-vous |
| P145 | Recevoir rappel et rejoindre une partie programmée | Invitation → accepter/refuser → notification paramétrée → deep link → lobby prêt → jouer | Permission notification refusée, délai, rappel déduplé, partie annulée/pleine, compte/âge, accès calendrier |
| P146 | Démarrer Mode Duo depuis la TV | Lecteur → Jouer en regardant → choisir jeu/salon → ouvrir panneau et jouer | Source/droits/matériel, refus/repli, pas de double vidéo, état de TV conservé |
| P147 | Démarrer Mode Duo depuis le jeu | Partie → Regarder en jouant → choisir programme/chaîne → lecteur autorisé → retour au jeu | Catalogue réel, droit, repli tiers, aucun coup perdu ni deuxième session de jeu |
| P148 | Ajuster et contrôler le Mode Duo | Panneaux → régler taille/orientation → choisir plein écran jeu/TV → revenir → régler son de chaque espace | Cibles accessibles, focus/audio, pas de coup perdu, source/position réévaluées, aucun flux caché abusif |
| P149 | Interruption et repli du Mode Duo | Réseau/permission/droits/ressource → statut → Eco ou repli jeu seul/TV seule → reprise permise | Aucun faux direct/score, reconnexion ou forfait, compte/profil isolé, licence offline |
| P150 | Mon espace joueur et revanche | Profil joueur → historique/stats/amis/parties prévues → détail résultat → proposer revanche → accepter | Statistiques réelles, invitation refusée/expiry, confidentialité, aucune récompense de valeur |
Contrôle contradictoire réalisé : anciens IDs et ordre préservés, les huit champs du registre métier correspondent exactement à ceux de la matrice UI/UX, douze champs par ligne UI/UX, une seule destination propriétaire pour chaque nouvelle intention. P021/P025/P061–066/P070 enrichis, pas de deuxième module de tournoi ou notification. Le Mode Duo ne comporte pas quatre vidéos (Multi-Live distinct), synchronisation watch party facultative et indépendance de flux/licence. Aucun accès adulte depuis Kids, aucun poker à valeur ni marque tierce sans autorisation. Registres actuels P001–P150 ; anciens décomptes dans sections historiques.

## K. Contre-audit jeux, tournoi, social, notifications et plateformes
203 parcours uniques (53 nouveaux, 150 identifiants préservés), 244 surfaces logiques (198 client / 46 My NAXA), 18 familles et 17 modules inchangés. 19 fiches jeux (deux corpus quiz sur moteur commun), TOUR01–15, GAME, SOC01–07, NOT01–06, CAST01–03, OFF01–02, LANG01 ouverts ; Android-first puis Web/PWA, FR/EN/AR et mode offline. Aucun code, droit, coût ou test logiciel déclaré acquis.
Contrôles : catalogue 19 fiches et nom distinct, règles/tournois figés avant démarrage et modes selon jeu ; aucune valeur monétaire ; blind test exclu. Autorisations AV/public/record séparées, TV jamais capturée, notifications F01–F17 et seuils, CAST média vs écran, offline sans faux live, trois langues RTL et web/PWA qualifiés séparément. Anciens 150 IDs maintenus, champs alignés fonctionnel/UI, toutes nouvelles lignes 12 colonnes, staff six rôles. 

| ID | Parcours | Rattachement | Sortie/variantes |
|---|---|---|---|
| P151 | Créer tournoi | F09 · TOUR01 | Annuler/dupliquer, formats incompatibles refusés, aucune mise |
| P152 | Définir le règlement | F09 · TOUR02 | Paramètres autorisés seulement, simulation structure et cohérence, verrouillage avant inscriptions |
| P153 | Publier et inviter | F09 · TOUR03 | Contrôle âge, confidentialité, quota, retrait avant acceptation ; pas de contact externe forcé |
| P154 | Découvrir et s'inscrire | F09 · TOUR04 | Refus, plein, liste d'attente, âge, doublon, retrait et fermeture |
| P155 | Inscrire une équipe | F09 · TOUR05 | Remplaçant, conflit équipe, taille, inscription confirmée/retirée |
| P156 | Check-in et gel des inscrits | F09 · TOUR06 | Retard, absence, promotion liste d'attente selon règle ; pas double admission |
| P157 | Générer les confrontations | F09 · TOUR07 | Tirage audité, bye, nombre impair, aucune réattribution arbitraire |
| P158 | Calendrier et convocations | F09 · TOUR08 | Chevauchement, fuseau, report, annulation, notification corrigée |
| P159 | Lancer une confrontation | F09 · TOUR09 | Retard/absence/forfait, deux sessions interdites, reprise ou pause autorisée |
| P160 | Enregistrer le résultat d'une manche | F09 · TOUR10 | Coups invalides, nulle, timeout, résultat litigieux en attente, idempotence |
| P161 | Contester et arbitrer | F09 · TOUR11 | Arbitre habilité distinct participant, conflit intérêt, accès limité, journal |
| P162 | Modifier ou annuler tournoi | F09 · TOUR12 | Règles verrouillées : version substantielle exige réacceptation avant début ou nouveau tournoi ; jamais rétroactive |
| P163 | Suivre tournoi | F09 · TOUR13 | Pas de mains privées, spectateur inactif sur plateau, délai anti-triche, âge |
| P164 | Clôturer et publier palmarès | F09 · TOUR14 | Nul/ex aequo selon règles, forfait, contestation ouverte interdit final, badges sans valeur |
| P165 | Archives et nouvelle édition | F09 · TOUR15 | Ne pas réécrire ancien règlement ; preuves/consentements/expiration, aucun gain réel |
| P166 | Jouer : Ludo | F09 · GAME-LUDO | 2–4 ; solo bot, local, en ligne, équipes 2v2, tournoi selon format ; Premier à rentrer ses 4 pions ; en équipes cumul/ordre de rentrée selon règlement affiché ; délai, blocage et abandon. ; interruption/refus, anti-triche et reprise selon PLAY08 |
| P167 | Jouer : Échecs | F09 · GAME-CHESS | 2 ; solo bot, local, duel en ligne, tournoi individuel/équipes par échiquiers ; Échec et mat, nulle, abandon ou temps selon règles ; vérifier cas matériel insuffisant/temps. ; interruption/refus, anti-triche et reprise selon PLAY08 |
| P168 | Jouer : Jeu de lettres | F09 · GAME-WORDS | 1–4 ; entraînement, duel, multi, tournoi ; Fin sur épuisement/passes définies, retrait des tuiles restantes selon barème, égalité ou départage annoncé. ; interruption/refus, anti-triche et reprise selon PLAY08 |
| P169 | Jouer : Poker amical | F09 · GAME-POKER | 2–8 adultes admissibles ; table privée/publique modérée, entraînement ; pas de classement avec prix ; Meilleure combinaison ou derniers joueurs ; partage en égalité, limite de temps, aucun prix réel ni mise de valeur. Audience retardée et mains privées protégées. ; interruption/refus, anti-triche et reprise selon PLAY08 |
| P170 | Jouer : Dames internationales | F09 · GAME-DRAUGHTS | 2 ; solo bot, local, duel, tournoi équipes par plateaux ; Capture/blocage total, nulle selon règlement, forfait et horloge. ; interruption/refus, anti-triche et reprise selon PLAY08 |
| P171 | Jouer : Awalé | F09 · GAME-AWALE | 2 ; solo bot/local/duel, tournoi individuel ou par tables ; Majorité des 48 graines ou blocage prévu ; égalité 24–24, fin et répartition selon variante publiée. ; interruption/refus, anti-triche et reprise selon PLAY08 |
| P172 | Jouer : Songo | F09 · GAME-SONGO | 2 ; solo bot/local/duel, tournoi individuel ou par tables ; Victoire selon objectif de graines ou fin de manche du règlement ; manche(s) et départage annoncés. Règle exacte Eton/Ewondo à transcrire/qualifier sur source spécialisée, aucune prétention à une homologation. ; interruption/refus, anti-triche et reprise selon PLAY08 |
| P173 | Jouer : Bataille navale générique | F09 · GAME-NAVAL | 2 ; solo bot, local écran alterné, duel, tournoi ; Couler toutes pièces adverses, forfait/temps selon règle ; révélation autorisée uniquement après fin. ; interruption/refus, anti-triche et reprise selon PLAY08 |
| P174 | Jouer : Dominos | F09 · GAME-DOMINO | 2–4 ; solo bot, local, duel/2v2, tournoi ; Main vide ou bloqueur ; points restants et seuil de manches fixés ; égalité/forfait. ; interruption/refus, anti-triche et reprise selon PLAY08 |
| P175 | Jouer : Belote | F09 · GAME-BELOTE | 4, 2v2 ; entraînement bot, local sécurisé, équipes en ligne, tournoi ; Contrat réussi/chute, total de manches et seuil, égalité selon barème prédéfini ; mains privées, pas d'assistance externe. ; interruption/refus, anti-triche et reprise selon PLAY08 |
| P176 | Jouer : 8 américain | F09 · GAME-CRAZY_EIGHTS | 2–6 ; solo bot/local/multi, tournoi individuel ; Main vide ; score des cartes restantes et égalités selon règlement, mains privées. ; interruption/refus, anti-triche et reprise selon PLAY08 |
| P177 | Jouer : Solitaire | F09 · GAME-SOLITAIRE | 1 ; solo local, défi asynchrone et tournoi sur même distribution ; 4 fondations complètes, abandon ou fin insoluble ; défi même seed, score/temps/coups fixés, aide exclue du classement si utilisée. ; interruption/refus, anti-triche et reprise selon PLAY08 |
| P178 | Jouer : Sudoku | F09 · GAME-SUDOKU | 1 ; solo offline, défi asynchrone, tournoi même grille ; Grille valide complète ; score temps/erreurs selon règle, aide entraîne catégorie entraînement si compétition l'interdit. ; interruption/refus, anti-triche et reprise selon PLAY08 |
| P179 | Jouer : Mots croisés | F09 · GAME-CROSSWORD | 1 ; solo offline, coopération si grille conçue, défi/compétition même grille ; Grille complétée et validée ; classement temps/exactitude, abandon et correction. ; interruption/refus, anti-triche et reprise selon PLAY08 |
| P180 | Jouer : Mémoire | F09 · GAME-MEMORY | 1–4 ; solo local, duel/coopération, tournoi ; Toutes paires trouvées ; nombre de paires/temps/coups, départage prédéfini. ; interruption/refus, anti-triche et reprise selon PLAY08 |
| P181 | Jouer : Morpion | F09 · GAME-TIC_TAC_TOE | 2 ; solo bot, local, duel, tournoi ; Trois marques alignées ; nulle grille pleine, série de manches et alternance départ. ; interruption/refus, anti-triche et reprise selon PLAY08 |
| P182 | Jouer : Quiz culture générale | F09 · GAME-QUIZ_GENERAL | 1 ou plusieurs ; solo, duel, équipe, live, tournoi ; Score exact, délai et départage temps selon règle, question invalide annulée pour tous, recours. ; interruption/refus, anti-triche et reprise selon PLAY08 |
| P183 | Jouer : Quiz Afrique/Cameroun | F09 · GAME-QUIZ_AFRICA | Même modes quiz générique ; éditions régionales et langues choisies ; Même calcul que quiz général ; prix symboliques sans valeur, correction de question et nouvelle publication auditée. ; interruption/refus, anti-triche et reprise selon PLAY08 |
| P184 | Jouer : Devinettes par équipes | F09 · GAME-RIDDLES | 2 équipes ou plus ; solo entraînement, local/équipe en ligne, tournoi ; Points par réponses valides, manches et départage définis ; litige via arbitre, pas de réponse inventée. ; interruption/refus, anti-triche et reprise selon PLAY08 |
| P185 | Salon vocal pendant la partie | F09/F10 · SOC01 | Micro absent/refus, permission/réseau, pas de micro forcé ni contact adulte-enfant |
| P186 | Montrer son visage en direct | F09/F10 · SOC02 | Caméra facultative et jamais active avant accord, photo alternative, cesser instantanément |
| P187 | Autoriser le public à voir la caméra | F09/F10 · SOC03 | Refus = photo autorisée/pseudonyme, pas de diffusion implicite, mineurs protégés, retrait en cours |
| P188 | Inviter un public | F09/F10 · SOC04 | Pas de contact externe forcé, contrôle profil et droits, retirer/bloquer, public ne joue pas |
| P189 | Voir la partie en direct | F09/F10 · SOC05 | Cartes privées/positions cachées, délai anti-triche, aucun microphone public par défaut, signaler, qualité/repli |
| P190 | Chronométrer et enregistrer la partie | F09/F10 · SOC06 | Temps autoritaire, consentement retiré, stockage/quota, TV/flux tiers exclus, aucune capture de mains privées |
| P191 | Consulter et partager un replay de jeu | F09/F10 · SOC07 | Pas de flux TV ou tiers enregistré, publication et téléchargement séparés, suppression/expiration |
| P192 | Configurer notifications | F12/F13/F16 · NOT01 | Refus OS, enfant, marketing opt-in, sans bloquer TV |
| P193 | Centre de notifications | F12/F13/F16 · NOT02 | Pagination/cache, expiré, changement de compte, aucune fuite écran verrouillé |
| P194 | Ouvrir notification enrichie | F12/F13/F16 · NOT03 | Image non chargée texte, animation/média seulement dans app sur choix, data et âge |
| P195 | Agir depuis notification | F12/F13/F16 · NOT04 | Action sensible déverrouillée, expiration/révocation, erreur, pas de double clic |
| P196 | Gérer rappels et changements | F12/F13/F16 · NOT05 | Dédupe, fuseau, retard appareil, mode avion, pas de rappel périmé |
| P197 | Administrer notifications | F16/F17 · NOT06 | Droit et opt-in, fréquence, règles mineur, envoi idempotent, distinction livré/vu/clic, aucun service payant |
| P198 | Caster le média vers Android TV | F01/F05/F12 · CAST01 | Droits DRM et appareil compatible, absence Wi-Fi/TV, refus, position, pas double flux |
| P199 | Partager écran NAXA vers TV | F01/F05/F12 · CAST02 | Exclure zones privées, DRM et médias non autorisés, consentement session, arrêt système/repli, jamais contourner protection |
| P200 | Reprendre après diffusion | F01/F05/F12 · CAST03 | TV occupée/compte changé, session révoquée, écran protégé, sortie propre |
| P201 | Entrer en mode hors connexion | F01/F05/F12 · OFF01 | Aucun direct/score live/chat multi, expiration licence, cache daté et compte isolé |
| P202 | Synchroniser et reprendre en sécurité | F01/F05/F12 · OFF02 | Conflit, réponse tardive, suppression/revocation, échec visible, pas écriture dans ancien compte |
| P203 | Utiliser français anglais ou arabe | F01/F05/F12 · LANG01 | RTL, chiffres/texte bidi, accessibilité, pack local hors connexion, langue du média distincte |
