# CDC · sections 1 à 13

[Continuité](../CONTINUITE_NAXA_TV.md) · 25 décembre 2026 · 9ad70e1a

Chaque lien ouvre la ligne intégrale du texte de référence. Les libellés sont abrégés. 🟡 appui partiel, 🔴 exigence non démontrée ou bloquée. Les constats décrivent le socle du domaine, jamais une validation implicite de toutes les sous-conditions. Les contrôles 🟢 figurent au bilan. Les références méthodologiques ne sont pas des fonctionnalités.

## Préambule

| Source | État | Repère | Constat contradictoire | Suite à vérifier |
|---|---|---|---|---|
| [CDC-2](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L2) | 🔴 | **23 décembre 2026 — Africa/Douala.** Cadrage documentaire validé progressivement par Mayak Noirts. … | Les preuves GitHub Actions portent sur plusieurs SHA et plateformes. Les états non nominaux restent à démontrer par interface. | Associer à chaque couple sa vidéo, ses variantes et le résultat Actions sur le candidat retenu. |

## Section 1

| Source | État | Repère | Constat contradictoire | Suite à vérifier |
|---|---|---|---|---|
| [CDC-5](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L5) | 🔴 | NAXA TV est un média numérique familial camerounais, prioritairement Android natif, qui offre le plu… | Les preuves GitHub Actions portent sur plusieurs SHA et plateformes. Les états non nominaux restent à démontrer par interface. | Associer à chaque couple sa vidéo, ses variantes et le résultat Actions sur le candidat retenu. |

## Section 2

| Source | État | Repère | Constat contradictoire | Suite à vérifier |
|---|---|---|---|---|
| [CDC-8](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L8) | 🟡 | - Inventaire sans plafond arbitraire : importer tous les candidats des sources admissibles, dédoublo… | Inventaires et audit_rights.py · contrôle de justificatifs synthétiques. Ni la présence dans un annuaire ni un lien public ne valent autorisation. | P105–109 · consigner territoire, coût nul, échéance et usages par source, puis prouver lecture et retrait. |
| [CDC-9](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L9) | 🔴 | - Priorité éditoriale : divertissement populaire et cinéma (films africains, Nollywood, comédies, sé… | Inventaires et audit_rights.py · contrôle de justificatifs synthétiques. Ni la présence dans un annuaire ni un lien public ne valent autorisation. | P105–109 · consigner territoire, coût nul, échéance et usages par source, puis prouver lecture et retrait. |
| [CDC-10](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L10) | 🔴 | - Public familial : programmes grand public assortis d'une classification d'âge si nécessaire, 18+ u… | Inventaires et audit_rights.py · contrôle de justificatifs synthétiques. Ni la présence dans un annuaire ni un lien public ne valent autorisation. | P105–109 · consigner territoire, coût nul, échéance et usages par source, puis prouver lecture et retrait. |
| [CDC-11](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L11) | 🟡 | - Sources officielles candidates et niveau de preuve : IPTV-org API, playlist globale, CRTV, YouTube… | Inventaires et audit_rights.py · contrôle de justificatifs synthétiques. Ni la présence dans un annuaire ni un lien public ne valent autorisation. | P105–109 · consigner territoire, coût nul, échéance et usages par source, puis prouver lecture et retrait. |

## Section 3

| Source | État | Repère | Constat contradictoire | Suite à vérifier |
|---|---|---|---|---|
| [CDC-14](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L14) | 🟡 | Parcours : ouverture → authentification si nécessaire → accueil global (§29) → dernière chaîne/favor… | MainActivity.kt · Watch utilise Media3, lance un média et restaure une position de replay. Aucun flux de production qualifié. | P016–023 · documenter source autorisée, commande, état avant/après et reprise sur terminal. |

## Section 4

| Source | État | Repère | Constat contradictoire | Suite à vérifier |
|---|---|---|---|---|
| [CDC-17](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L17) | 🟡 | Mode Ultra-éco et Éco accessibles en un geste, choix distinct Wi-Fi/réseau mobile ; adaptation dynam… | MainActivity.kt, Transfer.kt et Vault.kt · limite 700 kbit/s, copie vérifiée et stockage privé. Un plafond ne mesure pas la consommation. | P036–040, P201–202 · mesurer octets et qualité, couper le réseau, reprendre puis retirer les droits. |
| [CDC-20](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L20) | 🔴 | Audio (si autorisé)  ·  64 kb/s  ·  29 | MainActivity.kt, Transfer.kt et Vault.kt · limite 700 kbit/s, copie vérifiée et stockage privé. Un plafond ne mesure pas la consommation. | P036–040, P201–202 · mesurer octets et qualité, couper le réseau, reprendre puis retirer les droits. |
| [CDC-21](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L21) | 🔴 | Ultra-éco  ·  150 kb/s  ·  68 | MainActivity.kt, Transfer.kt et Vault.kt · limite 700 kbit/s, copie vérifiée et stockage privé. Un plafond ne mesure pas la consommation. | P036–040, P201–202 · mesurer octets et qualité, couper le réseau, reprendre puis retirer les droits. |
| [CDC-22](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L22) | 🔴 | Éco  ·  250 kb/s  ·  113 | MainActivity.kt, Transfer.kt et Vault.kt · limite 700 kbit/s, copie vérifiée et stockage privé. Un plafond ne mesure pas la consommation. | P036–040, P201–202 · mesurer octets et qualité, couper le réseau, reprendre puis retirer les droits. |
| [CDC-23](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L23) | 🔴 | Standard  ·  400 kb/s  ·  180 | MainActivity.kt, Transfer.kt et Vault.kt · limite 700 kbit/s, copie vérifiée et stockage privé. Un plafond ne mesure pas la consommation. | P036–040, P201–202 · mesurer octets et qualité, couper le réseau, reprendre puis retirer les droits. |
| [CDC-24](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L24) | 🔴 | Haute qualité  ·  1500 kb/s  ·  675 | MainActivity.kt, Transfer.kt et Vault.kt · limite 700 kbit/s, copie vérifiée et stockage privé. Un plafond ne mesure pas la consommation. | P036–040, P201–202 · mesurer octets et qualité, couper le réseau, reprendre puis retirer les droits. |
| [CDC-25](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L25) | 🟡 | Téléchargement [V] : contenu propre dont NAXA dispose des droits ou VOD partenaire expressément auto… | MainActivity.kt, Transfer.kt et Vault.kt · limite 700 kbit/s, copie vérifiée et stockage privé. Un plafond ne mesure pas la consommation. | P036–040, P201–202 · mesurer octets et qualité, couper le réseau, reprendre puis retirer les droits. |

## Section 5

| Source | État | Repère | Constat contradictoire | Suite à vérifier |
|---|---|---|---|---|
| [CDC-28](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L28) | 🟡 | Lecture gratuite avec compte client authentifié obligatoire, sans accès visiteur aux contenus ni ser… | MainActivity.kt, Api.kt, Vault.kt · formulaires et stockage local. Les tests de formulaire ne prouvent ni livraison du courriel ni identité hébergée. | P001–008 · ouvrir une vraie session puis exercer refus, expiration et changement de compte. |

## Section 6

| Source | État | Repère | Constat contradictoire | Suite à vérifier |
|---|---|---|---|---|
| [CDC-33](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L33) | 🟡 | NAXA Direct  ·  TV en direct, catalogue, grille, recherche et personnalisation ; priorité absolue. | MainActivity.kt et web/app.mjs · liste, filtre et détail. Aucun chargement d’affiches dynamiques démontré dans ce parcours. | P009–015, P133 · relier visuel et contenu autorisés puis vérifier retour, droits et renouvellement. |
| [CDC-34](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L34) | 🟡 | NAXA Replay  ·  Émissions précédentes, filtre date/chaîne, lecture autorisée, reprise, expiration et… | Agenda.kt et recorder/capture.py · événement, rappel et enregistrement sur mire. La capture technique ne démontre pas la restitution. | P024–028 · exercer changement de grille, lecture du fichier, retrait et expiration sous licence. |
| [CDC-35](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L35) | 🔴 | NAXA Originals  ·  Chaîne et espace éditorial NAXA : épisodes, reportages, débats, émissions, interv… | my-naxa/host.mjs et mixer.mjs · sortie de test et coupure. Aucune grille propre diffusée de bout en bout. | P092–098 · comparer deux lecteurs sur une même grille puis vérifier incident, reprise et archivage. |
| [CDC-36](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L36) | 🟡 | NAXA Radio  ·  Notre radio : grille, émission en cours, présentateurs, direct audio, podcasts, repla… | Onglet Radio dans MainActivity.kt et vue Web contrôlée. Aucun bouquet national ou service audio de fond qualifié. | P046–050 · fournir la preuve de diffusion, puis tester perte du focus, grille et reprise. |
| [CDC-37](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L37) | 🔴 | NAXA Music  ·  Artistes, clips, albums/playlists et musique locale/africaine autorisée, recherche, f… | Aucune chaîne musicale sous licence démontrée. | P051–054 · établir les autorisations et qualifier file, listes et mode avion. |
| [CDC-38](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L38) | 🟡 | NAXA Play  ·  Jeux gratuits, quiz et défis multijoueur compétitifs (PvP), invitation amis, matchmaki… | Arcade.kt, Boards.kt, QuizDuel.kt et web/cup.mjs · jeux locaux, quiz privé et coupe de morpion. Ces scénarios ne couvrent pas le catalogue complet. | P061–066, P142–191 · prouver règles, état privé, erreurs, reprise et fin de chaque mode. |
| [CDC-39](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L39) | 🔴 | NAXA Local  ·  Informations, annonces et événements par région; source, date, lieu, expiration, corr… | Aucune édition locale ou publication Stories complète attestée. | P072–076 · suivre création, publication, expiration et retrait. |
| [CDC-40](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L40) | 🟡 | NAXA TV Live  ·  Participation aux émissions NAXA : questions, votes/sondages, quiz, résultats réels… | LivePanel.kt, web/guest.mjs, web/rtc.mjs et my-naxa/mixer.mjs · chat et régie isolés. Manifeste Android sans permissions caméra ni micro. | P067–071, P122–132 · éprouver consentement, trois intervenants, refus du quatrième et coupure sur terminaux. |
| [CDC-41](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L41) | 🔴 | NAXA Découverte  ·  Ponts directs vers 16 solutions, offres Jobly, formations Campus, démonstrations… | Le rôle Régisseur existe pour le studio. Aucun cycle publicitaire complet attesté. | P099–104 · réserver les opérations au Régisseur et tracer approbation, impression, arrêt et attribution. |
| [CDC-42](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L42) | 🟡 | NAXA Guide  ·  Guide, agenda personnel, recommandations explicables et préférences. | Agenda.kt et recorder/capture.py · événement, rappel et enregistrement sur mire. La capture technique ne démontre pas la restitution. | P024–028 · exercer changement de grille, lecture du fichier, retrait et expiration sous licence. |
| [CDC-43](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L43) | 🔴 | NAXA Stories  ·  Vidéos courtes verticales, extraits et talents; sources propres/partenaires autoris… | Aucune édition locale ou publication Stories complète attestée. | P072–076 · suivre création, publication, expiration et retrait. |
| [CDC-44](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L44) | 🟡 | NAXA Éco  ·  Transversal : mode bas débit, suivi données, repli audio, téléchargement Wi-Fi, reprise… | MainActivity.kt, Transfer.kt et Vault.kt · limite 700 kbit/s, copie vérifiée et stockage privé. Un plafond ne mesure pas la consommation. | P036–040, P201–202 · mesurer octets et qualité, couper le réseau, reprendre puis retirer les droits. |
| [CDC-45](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L45) | 🔴 | Les noms sont fonctionnels [P] pour les modules ; pas de logo/charte définitifs à ce stade. Tous res… | Les preuves GitHub Actions portent sur plusieurs SHA et plateformes. Les états non nominaux restent à démontrer par interface. | Associer à chaque couple sa vidéo, ses variantes et le résultat Actions sur le candidat retenu. |

## Section 7

| Source | État | Repère | Constat contradictoire | Suite à vérifier |
|---|---|---|---|---|
| [CDC-48](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L48) | 🔴 | NAXA TV est le canal de communication de NAXA : bandeaux sobres et annonces clairement identifiées, … | Le rôle Régisseur existe pour le studio. Aucun cycle publicitaire complet attesté. | P099–104 · réserver les opérations au Régisseur et tracer approbation, impression, arrêt et attribution. |
| [CDC-49](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L49) | 🔴 | - ImpactTech : Cotiz (finance collective), Agricolte (émissions agricoles), Campus237 (éducation), J… | Le rôle Régisseur existe pour le studio. Aucun cycle publicitaire complet attesté. | P099–104 · réserver les opérations au Régisseur et tracer approbation, impression, arrêt et attribution. |
| [CDC-50](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L50) | 🔴 | - RetailTech : BootiK (commerce de gros/détail), GrillaD (restauration grillades), ZippLe (restaurat… | Le rôle Régisseur existe pour le studio. Aucun cycle publicitaire complet attesté. | P099–104 · réserver les opérations au Régisseur et tracer approbation, impression, arrêt et attribution. |
| [CDC-51](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L51) | 🔴 | - BizTech : Loyable (logement), WideMeet (collaboration), NAXA+ (gestion pharmacie, communication no… | Le rôle Régisseur existe pour le studio. Aucun cycle publicitaire complet attesté. | P099–104 · réserver les opérations au Régisseur et tracer approbation, impression, arrêt et attribution. |
| [CDC-52](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L52) | 🔴 | - OpsTech : NAXA Security, Hôtel, RH, 360 (pilotage métiers). | Le rôle Régisseur existe pour le studio. Aucun cycle publicitaire complet attesté. | P099–104 · réserver les opérations au Régisseur et tracer approbation, impression, arrêt et attribution. |
| [CDC-53](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L53) | 🔴 | Exemples éditoriaux : « Le rendez-vous des talents » avec offres publiques Jobly, « Cultivons ensemb… | Le rôle Régisseur existe pour le studio. Aucun cycle publicitaire complet attesté. | P099–104 · réserver les opérations au Régisseur et tracer approbation, impression, arrêt et attribution. |

## Section 8

| Source | État | Repère | Constat contradictoire | Suite à vérifier |
|---|---|---|---|---|
| [CDC-56](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L56) | 🟡 | My NAXA pilotage interne, pas de nouveau rôle. Réutiliser les six rôles existants (administrator, fi… | supabase/shared/naxa_tv.sql et tests/shared.sql · isolation et habilitations testées sur runner. Aucun rattachement hébergé démontré. | P105–114 · éprouver les permissions par opération, le retrait et le journal sur le candidat raccordé. |

## Section 9

| Source | État | Repère | Constat contradictoire | Suite à vérifier |
|---|---|---|---|---|
| [CDC-59](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L59) | 🟡 | Kotlin + Jetpack Compose + Material 3 + Navigation 3 après vérification SDK/version, Edge-to-Edge, P… | MainActivity.kt · cinq onglets et NavDisplay. Pile, onglet et requête utilisent remember. La restauration après destruction reste à démontrer. | P001–207 · filmer rotation, retour prédictif, restauration et navigation adaptative. |

## Section 10

| Source | État | Repère | Constat contradictoire | Suite à vérifier |
|---|---|---|---|---|
| [CDC-62](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L62) | 🟡 | Inventaire en lecture de FAMILLE-NAXA : packages/core-android, core-kotlin, design-system, contracts… | Les preuves GitHub Actions portent sur plusieurs SHA et plateformes. Les états non nominaux restent à démontrer par interface. | Associer à chaque couple sa vidéo, ses variantes et le résultat Actions sur le candidat retenu. |

## Section 11

| Source | État | Repère | Constat contradictoire | Suite à vérifier |
|---|---|---|---|---|
| [CDC-65](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L65) | 🔴 | CNC : loi n°2015/007, articles 24–34 et télédistribution ; droits d'auteur MINAC. Qualifier obligati… | Les preuves GitHub Actions portent sur plusieurs SHA et plateformes. Les états non nominaux restent à démontrer par interface. | Associer à chaque couple sa vidéo, ses variantes et le résultat Actions sur le candidat retenu. |

## Section 12

| Source | État | Repère | Constat contradictoire | Suite à vérifier |
|---|---|---|---|---|
| [CDC-70](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L70) | 🟡 | TV00  ·  Recensement exhaustif par source, normalisation et dédoublonnage, registre catégorie/pays/f… | Inventaires et audit_rights.py · contrôle de justificatifs synthétiques. Ni la présence dans un annuaire ni un lien public ne valent autorisation. | P105–109 · consigner territoire, coût nul, échéance et usages par source, puis prouver lecture et retrait. |
| [CDC-71](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L71) | 🔴 | TV01  ·  Validation source, droits, territoire, protocoles, restrictions/licences, absence de contou… | Inventaires et audit_rights.py · contrôle de justificatifs synthétiques. Ni la présence dans un annuaire ni un lien public ne valent autorisation. | P105–109 · consigner territoire, coût nul, échéance et usages par source, puis prouver lecture et retrait. |
| [CDC-72](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L72) | 🟡 | TV02  ·  Lecteur Android réel, lecture/zapping/pause compatibles, erreurs, qualité minimale, mesure … | MainActivity.kt · Watch utilise Media3, lance un média et restaure une position de replay. Aucun flux de production qualifié. | P016–023 · documenter source autorisée, commande, état avant/après et reprise sur terminal. |
| [CDC-73](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L73) | 🟡 | TV03  ·  Guide/fiche programme, favoris, rappels et changements, replay effectivement disponible, re… | Agenda.kt et recorder/capture.py · événement, rappel et enregistrement sur mire. La capture technique ne démontre pas la restitution. | P024–028 · exercer changement de grille, lecture du fichier, retrait et expiration sous licence. |
| [CDC-74](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L74) | 🟡 | TV04  ·  Téléchargement autorisé, Wi-Fi, taille, pause/reprise, hors connexion, expiration, interdic… | MainActivity.kt, Transfer.kt et Vault.kt · limite 700 kbit/s, copie vérifiée et stockage privé. Un plafond ne mesure pas la consommation. | P036–040, P201–202 · mesurer octets et qualité, couper le réseau, reprendre puis retirer les droits. |
| [CDC-75](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L75) | 🟡 | TV05  ·  Préférences/profils et verrouillage PIN y compris recherche, lien, cast, cache, notificatio… | MainActivity.kt · thème et langue. Les contrôles axe Web ne démontrent pas TalkBack Android. | P077–091, P203 · vérifier les états du compte, les préférences et le retour avec lecteur d’écran. |
| [CDC-76](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L76) | 🔴 | TV06  ·  Originals/Radio/Music/Stories/Local : production, programmation, publication, droits, direc… | my-naxa/host.mjs et mixer.mjs · sortie de test et coupure. Aucune grille propre diffusée de bout en bout. | P092–098 · comparer deux lecteurs sur une même grille puis vérifier incident, reprise et archivage. |
| [CDC-77](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L77) | 🟡 | TV07  ·  Play et interactions : deux vrais comptes, duel, défi async, refus, anti-triche, classement… | Arcade.kt, Boards.kt, QuizDuel.kt et web/cup.mjs · jeux locaux, quiz privé et coupe de morpion. Ces scénarios ne couvrent pas le catalogue complet. | P061–066, P142–191 · prouver règles, état privé, erreurs, reprise et fin de chaque mode. |
| [CDC-78](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L78) | 🔴 | TV08  ·  Promotion NAXA 16 solutions, CTA réel, consentement, fréquence, statistiques agrégées; zéro… | Le rôle Régisseur existe pour le studio. Aucun cycle publicitaire complet attesté. | P099–104 · réserver les opérations au Régisseur et tracer approbation, impression, arrêt et attribution. |
| [CDC-79](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L79) | 🟡 | TV09  ·  My NAXA CMS + droits existants, audit et révocation, publication/rollback, aucune élévation… | supabase/shared/naxa_tv.sql et tests/shared.sql · isolation et habilitations testées sur runner. Aucun rattachement hébergé démontré. | P105–114 · éprouver les permissions par opération, le retrait et le journal sur le candidat raccordé. |
| [CDC-80](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L80) | 🔴 | TV10  ·  Candidat QA cumulatif, qualification technique/native, test faible réseau, sécurité, donnée… | Les preuves GitHub Actions portent sur plusieurs SHA et plateformes. Les états non nominaux restent à démontrer par interface. | Associer à chaque couple sa vidéo, ses variantes et le résultat Actions sur le candidat retenu. |
| [CDC-81](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L81) | 🔴 | Une preuve de catalogue ne prouve pas la lecture ; une lecture sur le site officiel ne prouve pas le… | Les preuves GitHub Actions portent sur plusieurs SHA et plateformes. Les états non nominaux restent à démontrer par interface. | Associer à chaque couple sa vidéo, ses variantes et le résultat Actions sur le candidat retenu. |

## Section 13

| Source | État | Repère | Constat contradictoire | Suite à vérifier |
|---|---|---|---|---|
| [CDC-84](../CAHIER_DES_CHARGES_NAXA_TV_V1.md#L84) | 🟡 | Voir audit du recensement et qualification, registre exhaustif associé et continuité. Ils distinguen… | Référence documentaire. Sa présence ne certifie ni intégration ni conformité. | Rattacher les preuves du candidat aux exigences citées. |
