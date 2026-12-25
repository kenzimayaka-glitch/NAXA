# NAXA TV — Continuité au 25 décembre 2026

## BULK 16 · Guide, agenda et reprise après interruption · 25 décembre 2026

**🟢 Recette ciblée réussie · 🟡 Technique partielle · 🔴 Commercial non validé**

Branche `work/naxa-tv` · [Reprise 5e8c3337](https://github.com/kenzimayaka-glitch/NAXA/commit/5e8c333781922352ebc74f78285200d0bd648943) · [Révision testée f9cd39a58276d3e6dbbefb0791610c18554b51a5](https://github.com/kenzimayaka-glitch/NAXA/commit/f9cd39a58276d3e6dbbefb0791610c18554b51a5) · [GitHub Actions Jobly 51773188301 · tâche 160055258735](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773188301/job/160055258735)

| Parcours partiel | Résultat observé | Reste à qualifier |
| --- | --- | --- |
| P024 | Le guide masque un ancien titre après modification. Le client refuse une opération basée sur l’ancien horaire. | Éprouver les données de programme autorisées, le détail éditorial et l’affichage sur Android. |
| P025 | Ajout et retrait du rappel au moyen de l’adaptateur. Fermeture du guide avant retour de la vérification sans écriture tardive. | Vérifier la notification sur terminal, le délai, les autorisations et la replanification. |
| P027 | La licence doit couvrir la fin du créneau. Un refus 409 ne crée rien. Après double appui ou perte de réponse à l’ajout et au retrait, l’état est relu sans répéter la commande. | La régie doit fournir la preuve de fixation, de stockage, d’expiration et de téléchargement autorisé. |
| P006 | Une réponse 401 suspend l’accès et efface le guide. | Tester le retrait d’appareil depuis un autre compte habilité et la révocation hors ligne. |
| P078 | Après un passage au profil enfant côté serveur simulé, le client retire les programmes concernés. | Création des profils, bascule par le responsable, temps d’écran et code parental. |
| P079 | La lecture est coupée et la programmation refusée après retrait des droits correspondants. | Tester les autres modes de lecture, liens, notifications et bibliothèque. |
| P140 | Le contrôle d’âge est appliqué avant de présenter le programme au profil enfant. | L’espace Kids, la recherche et la sortie protégée nécessitent une recette distincte. |

Les trois parcours du guide étaient déjà partiels. Quatre lignes du bilan historique, P006, P078, P079 et P140, reçoivent chacune une preuve limitée à une règle de contrôle d’accès Web. Ce reclassement ne valide aucune surface Android ni parcours familial complet. La sélection des chaînes et le retour des droits sont revérifiés auprès du profil. La règle de gratuité du [cahier des charges](CAHIER_DES_CHARGES_NAXA_TV_V1.md#L10) est inchangée. Aucune offre payante ni diffusion pour adultes.

19 contrôles de catalogue et les parcours Chromium de sélection, de compte et de programmation, dont trois essais de profil et trois essais de reprise en français, anglais et arabe sur écran de 360 × 780. Les API et médias sont simulés. La recette déclenche directement le contrôle périodique de quinze secondes. Un premier essai de retour de licence avait laissé le créneau masqué. La correction compare aussi la règle actualisée lorsque la liste des chaînes reste identique. Le nouvel essai confirme le rétablissement après relecture et le blocage après révocation. Les profils et autorisations restent à éprouver sur le service final.

### Écart aux critères de livraison

Sur 207 parcours distincts, le registre de reprise recense 0 validation intégrale, 80 parcours partiels et 127 sans qualification suffisante. Le seuil de 90 % exige encore 187 dossiers de preuve complets. Un appui de code ou un essai limité à un seul rôle reste partiel. Aucun pourcentage d’avancement produit ne se déduit du nombre de tests réussis. Les bilans plus anciens conservent leur date et leur périmètre.

Aucune migration, modification de droits, écriture sur une base hébergée ou publication.

## BULK 15 · Profil, lecture et guide Web · 25 décembre 2026

**Technique 🟡 partiel · Commercial 🔴 non validé**

Reprise de [febbdfa8](https://github.com/kenzimayaka-glitch/NAXA/commit/febbdfa81f3adb6bb5a8f545aef96eae48a9914c) sur la branche `work/naxa-tv`. Les preuves antérieures gardent leur portée sur les révisions indiquées.

### 🟢 Contrôles ciblés de P006, P024–P025, P078–P079 et P140

Le lecteur relit le profil côté authentification en même temps que le catalogue lors du choix d’un contenu, puis toutes les quinze secondes pendant la lecture ou l’ouverture du guide. Le changement de compte, la disparition d’une règle existante ou une panne suspendent l’accès. La reprise passe par un nouveau contrôle. Une restriction d’âge coupe le flux et masque dans l’agenda un titre devenu inaccessible.

19 contrôles du catalogue et cinq parcours Chromium avec média intercepté et identités fictives. Les deux contrôles antérieurs liés à la sélection ont été rejoués. Les trois parcours de profil utilisent chacun un écran de 360 × 780 en français, en anglais et en arabe avec sens de lecture vérifié. Ils éprouvent le mauvais compte, le retrait de règle, la coupure, la reprise et le passage à un profil enfant en lecture. Le test appelle le contrôle périodique sans attendre quinze secondes.

Le [cahier des charges, ligne 10](CAHIER_DES_CHARGES_NAXA_TV_V1.md#L10) écarte la proposition payante de 1 000 FCFA. La classification 18+ concerne les programmes grand public sous contrôle parental. L’essai reste limité à un contenu synthétique. Aucune tarification ni diffusion n’a été activée.

Révision contrôlée · [30298d466f8b9445cc1dd2ec8ae26c41ac82430d](https://github.com/kenzimayaka-glitch/NAXA/commit/30298d466f8b9445cc1dd2ec8ae26c41ac82430d)  
Preuve GitHub Actions Jobly · [Actions 51764957500 · tâche 160028617859](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51764957500/job/160028617859)

### 🟡 Couverture métier et 🔴 conditions de livraison

L’équipe identité doit imposer les règles côté serveur et éprouver le PIN et le changement de profil sur Android. La régie doit confirmer les licences par contenu et le direct avec trois invités sur matériel autorisé. Le guide et le catalogue ne certifient ni le replay hors connexion, ni les jeux et tournois, ni les notifications sur appareils réels. Le résultat de cette passe ne couvre pas à lui seul les 207 parcours. Les autres exigences conservent leur statut documenté. Aucune migration, publication ou écriture en production.


## Bouclage ciblé du 25 décembre 2026 · GitHub Actions Jobly

**Verdict technique 🟡 partiel. Verdict commercial 🔴 non validé.**

Reprise de [decad7eb](https://github.com/kenzimayaka-glitch/NAXA/commit/decad7eb547dc36d6dee3d254c0383bc6226d645) sur `work/naxa-tv`. Contrôles nouveaux sur données synthétiques et runners isolés. Aucune migration Supabase, publication ni opération réelle. Les résultats ci-dessous remplacent seulement les constats correspondants dans l’historique. Les autres preuves restent attachées à leur version.

| Exigence | État | Résultat vérifié ou contrôle restant | Révision et preuve, ou responsable |
|---|---|---|---|
| Invitation audio ou vidéo et capture native | 🟢 | Android 15, APK de débogage compilé avec WebRTC. 9 tests instrumentés de StudioConsentDeviceTest avec signalisation et média simulés. Le consentement, la permission Android et le démarrage sont des gestes distincts. Relecture avant offre, réponse et partage, refus d’un autre ticket, arrêt sur retrait ou coupure du micro par la régie. | [cd3cde0d](https://github.com/kenzimayaka-glitch/NAXA/commit/cd3cde0d6de5b46cf03e288e0fdca3d3a8076ee2) · [Actions 51753276697](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753276697/job/159990905973) |
| Trois invités et arrêt d’urgence | 🟢 | Node et Chromium, 7 contrôles de places, identités et autorisations. La régie ignore une réponse antérieure à l’arrêt, coupe localement et attend la confirmation de fermeture. Trois invités synthétiques, aucun flux public. | [e8c019f5](https://github.com/kenzimayaka-glitch/NAXA/commit/e8c019f5cf23401afedbfa94d771964a6b5f8251) · [Actions 51753672765](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753672765/job/159992165833) |
| Gratuité et limites du catalogue Web | 🟢 | 19 contrôles de sélection et deux parcours Chromium. La lecture est refusée après déconnexion ou retrait du contenu. Le lecteur relit le catalogue avant lecture et périodiquement. Le guide applique le même filtrage des chaînes. | [bbc1c356](https://github.com/kenzimayaka-glitch/NAXA/commit/bbc1c356bc626bcf45e2f051ddb5b92ad7179e30) · [Actions 51754180930](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51754180930/job/159993822890) |
| Contrôle parental et 18+ | 🟡 | Le filtre facultatif de profil tv_policy limite la classification, le déverrouillage et les droits gratuits par contenu. Sans projection, le catalogue historique autorisé par le serveur reste la référence. Raccorder les règles vérifiées par le serveur, le PIN et les profils Android, puis contrôler guide, affiches et réglages. | Équipe identité et responsable éditorial |
| Capture native, régie et réseau | 🟡 | La couche Android est compilée. Le transport a été doublé pour les tests. Contrôler micro et caméra physiques, réception en régie, traversée réseau et coupure mesurée avec trois comptes. Le test TURN Web antérieur ne qualifie pas la liaison native. | Régisseur My NAXA et QA média |
| Direct, replay, radio, guide, téléchargements | 🟡 | Rapprocher le titre de chaque autorisation gratuite, le territoire, les supports et les usages, puis vérifier retrait, copie autorisée et expiration sur le candidat. | Ayants droit et équipe catalogue |
| Jeux, tournois, audience et notifications | 🟡 | Conserver les preuves antérieures, relier chaque résultat aux 207 parcours, vérifier l’éligibilité des profils, la mesure autorisée et la réception des alertes. | Produit et QA |
| Distribution et droits de diffusion | 🔴 | Aucune autorisation externe ni signature de distribution n’a été établie pendant cette passe. | Éditeur et responsable de publication |

Les campagnes ciblées ne certifient ni la qualification complète du produit, ni le candidat commun, ni le fonctionnement sur matériel réel. Les contrôles ordinaires des workflows restent prévus pour les modifications ultérieures.

## Historique de qualification


## Correctifs du 25 décembre 2026 · Jobly

**🟡 Intervention des invités et régie. 🔴 Mise en production toujours bloquée.**

- 🟢 Android [d2264305](https://github.com/kenzimayaka-glitch/NAXA/commit/d22643052a43cb657b11ca16667716f03bb827a2), [exécution 51743499210](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51743499210) et [exécution 51743499220](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51743499220). L’application relit la file après demande, retrait ou consentement audio. Un échec réseau ne déclenche aucun second envoi. Le chat isole brouillon et messages par session et par chaîne. Les quatre nouveaux tests JVM vérifient le mode, la salle, le retrait et la réponse perdue. Les 12 scénarios Android 15 couvrent entre autres le redémarrage et la mise à jour de test. La signature de recette est éphémère.
- 🟢 Web [694abd7a](https://github.com/kenzimayaka-glitch/NAXA/commit/694abd7ab06165fb5983d1350eb6f54ab6addbd8), [exécution 51744301454](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51744301454). Les sept tâches ont réussi, dont Chromium et le relais TURN isolé. L’invité contrôle son micro et l’arrêt de la capture. La coupure ordonnée en régie désactive la piste à la source. Le retour du son exige un geste de l’invité. Le client relit le consentement avant la négociation et arrête les pistes en cas de retrait, de mode modifié ou de sortie de page. Chromium vérifie aussi les permissions tardives sur flux synthétiques. Le [premier essai](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51743670019) a relevé une assertion trop précoce, corrigée en attendant l’état de réactivation.
- 🟡 La régie Web utilise un état interrogé périodiquement. Mesurer la latence de révocation et la continuité des flux sur réseau mobile avec trois invités, des comptes distincts et des appareils physiques.
- 🔴 Capture native Android, raccordement hébergé, droits de diffusion et signature de distribution restent ouverts. Le résultat Web ne prouve aucune transmission depuis Android.

Les constats antérieurs qui suivent restent datés de leurs propres versions. Ce complément remplace uniquement les points repris ci-dessus. Les vérifications ont été exécutées dans GitHub Actions sur le dépôt de Jobly. Aucun changement hébergé ni publication de ce lot.

## Historique avant les correctifs


[Audit contradictoire par exigence](continuite/AUDIT.md) · [Comparaison vidéo](continuite/VIDEOS.md)

**11 modules jaunes, 6 rouges et aucun intégralement vert** sur F01–F17. Sport est suivi séparément en rouge. Le décompte précédent de 12 et 5 était erroné.

**🔴 Mise en production bloquée** · **🟡 Produit partiellement qualifié** · [Candidat 5f4a560d](https://github.com/kenzimayaka-glitch/NAXA/commit/5f4a560d4f0157626d7f92df7131d9271016aca3) · `work/naxa-tv`

Ce bilan remplace les états antérieurs pour la reprise. Périmètre limité à NAXA TV dans le monorepo Jobly. Service familial gratuit avec compte obligatoire. La régie relève exclusivement du compte Régisseur dans My NAXA. La cible est le projet Supabase NAXA partagé avec isolation par application. L’ancienne option d’une base dédiée est abandonnée.

🟢 Le contrôle indiqué a réussi dans les conditions précisées. 🟡 Une partie existe ou a été testée, avec des limites. 🔴 Un prérequis bloque ou la preuve est insuffisante. Le rouge documentaire ne prouve pas l’absence de code.

## Reprise prioritaire

1. 🔴 Déploiement des données. Après interruption, la lecture du projet partagé ne montre ni migration enregistrée, ni schémas `naxa_tv` et `tv_internal`, ni vue `public.tv_catalog`. Recontrôler avant application, préparer le retour arrière puis appliquer une seule fois [le script partagé](../../../supabase/shared/naxa_tv.sql). Ne pas cumuler ce script avec les 14 migrations autonomes.
2. 🔴 Accès hébergés. Raccorder les clients, l’adhésion TV, le compte Régisseur et sa révocation. Prouver le refus anonyme, interapplication et intercompte, puis le maintien des accès légitimes. Ne consigner aucun secret.
3. 🔴 Diffusion. Obtenir les autorisations gratuites par territoire, durée, support et usage. Vérifier lecture, retrait, expiration et repli sur chaque source. Les 11 451 entrées brutes et 10 447 identifiants recensés dans 182 pays restent des pistes.
4. 🟡 Compléter les parcours ci-dessous en conservant les preuves existantes. Pour chaque écart, joindre le SHA, le lien GitHub Actions, les résultats et les captures correspondant au cas manquant.
5. 🔴 Livraison. Qualifier la signature durable, la mise à jour sans perte, les notifications distantes et la distribution Web/PWA. Réunir les preuves sur un même candidat avant intégration à main. Aucune fusion attestée ici.

## Contrôles acquis et limites

| Contrôle | Preuve GitHub Actions | Limite ou suite |
|---|---|---|
| 🟢 Isolation PostgreSQL · 5f4a560d | [51729374990](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51729374990) · 6 tables TV, 6 vues avec droits de l’appelant, restrictions par ligne, favoris privés, retrait d’adhésion, table tierce préservée | Runner isolé. Migration hébergée ouverte. |
| 🟢 Quiz général Android · 02fd4fbf | [51702967681](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51702967681) · tentative 3, deux émulateurs API 35 FR et EN, invitation, 5 manches de 20 s, 10 réponses et corrections privées | Serveur éphémère. Étendre aux interruptions et autres modes. |
| 🟢 Web · 57d23b0e | [51703318027](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51703318027) · 7/7 jobs, quiz Afrique/Cameroun à deux sessions, coupe de morpion, chat signé à trois identités et révocation du Régisseur | Serveur isolé. Vérifier la chaîne hébergée. |
| 🟢 Accessibilité automatisée Web | [51703318027](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51703318027) · 11 vues × 360 et 960 px × FR, EN, AR, soit 66 configurations axe | Étendre aux autres écrans, lecteurs d’écran, focus, gestes et RTL. |
| 🟢 Régie sur réseau isolé | [51703318027](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51703318027) · relais TURN, trois vidéos synthétiques, pistes audio négociées, coupure, retrait et mixage | Son audible, appareils réels et diffusion publique non démontrés. |
| 🟢 Android API 35 | [51698184818](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51698184818) · 12 tests instrumentés, redémarrage, remplacement debug, langue, coffre synthétique et notification injectée | Vérifier la session avec mise à jour signée distribuée. |
| 🟢 Installation release de test | [51697033939](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697033939) · trois langues et texte à 130 % | Signature éphémère. |
| 🟢 Capture double et retrait | [51697475114](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697475114) · mires, interruption, quarantaine et purge | Valider rétention, droits et restitution au spectateur. |
| 🟢 Contrôle documentaire des droits | [51700636837](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51700636837) · concordance de justificatif et empreinte synthétiques | Aucun droit réel déduit. |
| 🟢 Web Push de test | [51701446623](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51701446623) · HTTPS local, réponses 503, 201 et 410 | Configurer contact, clés VAPID et preuve sur terminal distant. |
| 🟡 PWA | [51679746961](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51679746961) · rechargement hors connexion du formulaire | Qualifier installation, cache, renouvellement et déconnexion sans fuite de données. |

Les trois campagnes récentes totalisent neuf jobs réussis sur trois commits distincts. Aucune recette supplémentaire pour cette modification documentaire. Les recettes restent exclusivement sur GitHub Actions.

## Modules et décisions de clôture

| Module | Acquis ou état constaté | Reste à faire |
|---|---|---|
| 🟡 F01 TV et lecteur | Catalogue de test, Media3, vue Web | Sources autorisées, zapping, ratios, pistes, reprise, PiP, Multi-Live et diffusion Android TV |
| 🟡 F02 Guide | Programme simulé et rappels | Grilles réelles, fuseaux, conflits et reprogrammation |
| 🟡 F03 Replay | Planification et capture sur mires | Direct différé, retour au direct, lecture des archives et expiration |
| 🔴 F04 Cinéma et séries | Aucun catalogue VOD qualifié | Saisons, bandes-annonces, listes et Ma soirée avec recommandations licites et repli |
| 🟡 F05 Éco et téléchargements | Coffre Android, intégrité locale | Débit mesuré, file, reprise, quota, expiration et synchronisation |
| 🔴 F06 Translate | Langues de l’interface uniquement attestées | Pistes natives, doublage, traduction, transcription et restauration |
| 🟡 F07 Radio | Vue Web | Radios camerounaises autorisées, grille, arrière-plan, podcasts et interruptions |
| 🔴 F08 Music | Aucune écoute qualifiée | Droits, catalogue, listes, file et écoute hors connexion |
| 🟡 F09 Play | Jeux locaux, duels et coupe privée | Voir P142–P191 pour chaque jeu, équipes, arbitrage, public, caméra, voix, replays et Mode Duo |
| 🟡 F10 Live | Chat, relais et mixage isolés | Consentement, attente, trois invités réels, secours, replay, événements et visionnage collectif |
| 🔴 F11 Stories et local | Aucune publication qualifiée | Édition, modération, diffusion locale et retrait |
| 🟡 F12 Espace personnel | Formulaires, préférences, langues et favoris isolés | Identités hébergées, appareils, personnalisation, historique, recherche vocale et notifications |
| 🟡 F13 Famille et assistance | Contrôles automatisés d’accessibilité | Profils Kids, PIN, récupération, signalement, assistance, suivi et confidentialité |
| 🟡 F14 NAXA One | Prévisualisation et régie de test | Conducteur, programmation commune sur deux lecteurs, radio propre et fin d’antenne |
| 🔴 F15 Régie publicitaire | Aucune campagne complète démontrée | Création, validation, bandeau, planification, arrêt, attribution et bilan sous Régisseur |
| 🟡 F16 My NAXA | Rôles et modération en isolation, contrôle des justificatifs | Habilitations hébergées, publication, retrait, supervision, coûts et support |
| 🔴 F17 Audience 360 | Aucun bilan consolidé qualifié | Consentement, collecte, dédoublonnage, temps réel, rapports régionaux et correction |
| 🔴 Sport | Aucun match autorisé qualifié | Calendrier, suivi, statistiques, mode Expert, quotas et après-match |

## Registre de reprise

| Niveau | 🟢 Complet | 🟡 Partiel | 🔴 Bloqué ou sans preuve | Total |
|---|---:|---:|---:|---:|
| Parcours | 0 | 76 | 131 | 207 |
| Interfaces | 0 | 55 | 197 | 252 |
| Liaisons | 0 | 69 | 351 | 420 |

Sur les 69 couples jaunes, 44 ont un résultat partiel de recette et 25 un appui dans le code uniquement. Sur les 55 interfaces jaunes, 34 ont au moins un appui de recette et 21 supplémentaires un appui de code seul. Les parcours P019, P028, P036, P068, P122, P123, P124 et P192 passent au jaune après lecture des sources. Aucun de ces changements ne vaut recette réussie.

Ces trois lectures se recoupent. Un parcours peut avoir du code ou un test serveur sans preuve directe de son interface. Les 41 couples du [registre automatisé](../../../tests/coverage.py) contrôlé par [51700021298](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51700021298) sont conservés. Ce bilan complète P182/S085 et ajoute P182/S072, P182/S103 et P069/S027. Les trois ajouts sont documentaires. Une preuve Web reste limitée au Web. Les étapes nominales et variantes décrivent la cible complète, à comparer aux acquis avant de reprendre uniquement les écarts.

### Parcours par famille

- [Accès & identité](continuite/P001.md) · 8 parcours
- [Accueil TV et recherche](continuite/P009.md) · 9 parcours
- [Lecteur multimédia commun](continuite/P016.md) · 14 parcours
- [Guide, agenda et replay](continuite/P024.md) · 5 parcours
- [Cinéma, séries et Ma soirée NAXA](continuite/P029.md) · 8 parcours
- [Économie data et téléchargement](continuite/P036.md) · 7 parcours
- [Traduction et accessibilité linguistique](continuite/P041.md) · 5 parcours
- [Radio et podcasts](continuite/P046.md) · 5 parcours
- [Musique](continuite/P051.md) · 4 parcours
- [Sport](continuite/P055.md) · 7 parcours
- [NAXA Play](continuite/P061.md) · 56 parcours
- [NAXA Live, événements et watch party](continuite/P067.md) · 10 parcours
- [Stories, actualités locales et promotion](continuite/P072.md) · 5 parcours
- [Mon espace, famille et support](continuite/P077.md) · 26 parcours
- [NAXA One et radio propre : production d'antenne](continuite/P092.md) · 12 parcours
- [NAXA Régie : cycle campagne](continuite/P099.md) · 6 parcours
- [My NAXA : sources, droits et opérations](continuite/P105.md) · 12 parcours
- [NAXA Audience 360](continuite/P115.md) · 8 parcours

### Interfaces et liaisons

[S001–S042](continuite/S001.md) · [S043–S084](continuite/S043.md) · [S085–S126](continuite/S085.md) · [S127–S168](continuite/S127.md) · [S169–S210](continuite/S169.md) · [S211–S252](continuite/S211.md)

Les six tableaux TSV suivent l’ordre de la matrice. Chaque ligne indique le couple, sa couleur, la preuve ou le code disponible, l’action, les variantes et le justificatif attendu.

[1–70](continuite/L1-70.tsv) · [71–140](continuite/L71-140.tsv) · [141–210](continuite/L141-210.tsv) · [211–280](continuite/L211-280.tsv) · [281–350](continuite/L281-350.tsv) · [351–420](continuite/L351-420.tsv)

Références · [Cahier des charges](CAHIER_DES_CHARGES_NAXA_TV_V1.md) · [Prompt maître](PROMPT_MAITRE_UI_UX_ANDROID_NAXA_TV.md) · [Matrice et registre d’origine](recensement/) · [Audit notifications](AUDIT_NOTIFICATIONS_NAXA_TV_360.md)

---

## Archive historique des décisions et BULK

Les statuts, contraintes de quota, choix de base et prochaines étapes ci-dessous sont datés. Le bilan en tête fait foi pour la reprise.

# NAXA TV — Continuité
23/12/2026 — Démarrage documentaire. Vision validée : média familial entièrement gratuit, TV prioritaire, très faible consommation, programmes et radio NAXA, musique, jeux compétitifs gratuits, publicité NAXA et annonces, Stories, replay, téléchargements autorisés, favoris/guide/rappels/PIN/préférences persistées. Pas de bouquet adulte payant. [Cahier](CAHIER_DES_CHARGES_NAXA_TV_V1.md) et [audit](AUDIT_CATALOGUE_2026-12-23.md).
- TV00 : recensement global d'une source terminé ; 11 451 flux candidats / 10 447 identifiants chaînes / 182 pays-territoires, qualification individuelle ouverte. Registre TSV exhaustif.
- TV01 : contrôles documentaires prioritaires effectués, 3 directs CRTV lus sur site officiel et 1 replay ; 0 diffusion intégrée NAXA TV intégralement qualifiée. Droits et territoire non établis. Candidats divertissement prioritaires inscrits.
- TV02–TV10 : conception, implémentation Android et recettes non démarrées ; réutiliser patrimoine famille, aucune régression ni nouveaux rôles.
- Prochaine passe : continuer qualification de sources officielles autorisées et étendre recensement à sources supplémentaires, sans plafond arbitraire ; accords et licences avant publication, tester débit et droits par source. Pas de code avant validation de direction et mandat.

## Audit international — 23/12/2026, après recensement initial
[Rapport de 42 sources/opportunités](AUDIT_SOURCES_INTERNATIONALES_2026-12-23.md) : Broadcast Atlas interrogé (export du jour 53 129 objets, dont sous-ensemble indépendant de 1 088 directs officiels TV/radio, 129 pays), AVO 120+ chaînes, TF1+ Cameroun, Afree/AMC/Nolly Africa, contenus ouverts, musique et sources sport. Ne rien additionner sans dédoublonnage, droits par flux et territoire. Découverte documentaire uniquement ; aucun nouveau test de lecture, licence, paiement, code ou déploiement. Prochaine qualification : import registre officiel, séparation radio/TV, source officielle et preuve d'autorisation, préparation des accords sans engagement, Android réel et débit sur le réseau cible. Les trois directs CRTV et le replay restent prouvés sur site officiel.

## Qualification des 42 sources et NAXA Translate — 23/12/2026
[Qualification](QUALIFICATION_SOURCES_INTERNATIONALES_2026-12-23.md) : 41/42 réponses 200 initialement ; correction World Athletics 404 → adresse 200 (coquille HTML). Atlas CSV vérifié 53 129 entrées, 7 738 TV et 45 362 radio ; 886 TV officielles selon fournisseur dans 119 pays, 202 radios officielles, 884 lignes TV déjà concordantes avec IPTV-org. [Registre des 886 TV](recensement/ATLAS_TV_OFFICIELLES_2026-12-23.tsv). Radio Browser 70 580 stations, 51 lignes Cameroun ; TVmaze aucun programme retourné pour CM au 23/12. AVO : catalogue et guide affichés, connexion demandée au direct Saira Movies ; Al Jazeera et Blender : lecteurs identifiés, lecture non attestée. Anciennes preuves CRTV conservées. Zéro chaîne intégrée NAXA qualifiée de bout en bout ; droits, territoire et playback Android restent distincts. Cahier §15 : NAXA Translate FR/EN, piste native en priorité, traduction locale et ASR local uniquement si autorisé, pas d'API payante, TN01–TN10 à qualifier. Exécution documentaire uniquement ; aucun code, coût ou déploiement. Prochaine étape : qualifier droits par œuvre/flux et disponibilité physique Cameroun, puis recettes Android après mandat.

## 23/12 — droits, lecture CM et lecteur complet
[Rapport droits/CM](QUALIFICATION_DROITS_CAMEROUN_2026-12-23.md) : terminal et navigateur reconnus CM (3 services terminal). CRTV News/Sport lus en 1080p ; généraliste restreint sur programme courant. TF1+ catalogue CM observé, accès complet soumis aux conditions de compte/traceurs ; direct hors France non accessible selon message. 10 VOD .240p échantillons 8s décodés (10/10), 9 candidats droits libres sous conditions ; Sprite Fright licence à concilier. 42 sources reclassées par droits, 4 offres populaires Canal+ CM identifiées ; demandes de partenariat prêtes, aucun contact ni contrat ; droits NAXA chaînes propriétaires non acquis. Cahier §17 PLAYER01–PLAYER12 : formats, plein écran, volume/mute, commandes lecture progressives et DVR sous droits, navigation et restauration. §18 bilan territorial. Pas de code/deploiement/dépense ; continuer sur accords et licence OTT, puis appareil Android et réseau mobile CM. 

## 23/12 — API existantes sans contact
[Rapport](QUALIFICATION_API_CHAINES_LIBRES_2026-12-23.md), [registre](recensement/REGISTRE_API_LIBRES_2026-12-23.json), [preuves](recensement/PREUVES_API_LIBRES_2026-12-23.json). Starlite 13/13 chaînes JSON/XML et 636 programmes, pont officiel ; SepiaSearch 15/15 origines vérifiées, 6 HLS scientifiques décodés à 360p (2 INGV chaînes sous CC BY4 et 4 caméras distinctes). EBS/EBS+ oEmbed 2/2 ; TV Câmara embed 200 limité aux activités législatives sous CC BY ; Al Jazeera YouTube oEmbed 200 ; NASA remplacement ancien API SVS (HTML) → NASA Library JSON 8 903 fiches vidéo candidates. Droits programme/tiers, territoire et lecture Android distincts. Catalogue des 42 sources et 886 candidats conservé. Aucun contact conforme instruction Mayak, pas de frais ni code. Cahier §19 prévoit adaptateurs et recettes API01–API08.

## 23/12 — chaînes grand public et preuve d'embed
[Rapport ciblé](QUALIFICATION_CHAINES_GRAND_PUBLIC_2026-12-23.md) : 8 éditions linéaires de 5 marques TV, 2 directs jeunesse et 2 VOD Nollywood ; tous ont oEmbed 200/titre/auteur. Les deux lectures YouTube tentées n'ont pas fourni d'image, Starlite Cartoon 552×434 lu mais pub de pari observée au zapping ; exclure profil enfant. NNA Africa = Sky News (correction attribution). FilmOn/SoFast piste agrégée sous contrat, zéro frais/CM non démontrés, aucune démarche. Pas de bouquet propriétaire grand public acquis, ne pas confondre preuve du lecteur avec réception ni rediffusion. 

## 23/12 — Amagi CONNECT, source prioritaire validée
[Cahier §21](CAHIER_DES_CHARGES_NAXA_TV_V1.md#21-amagi-connect--acquisition-de-chaînes-tv-en-direct-v-23122026) et [registre](QUALIFICATION_AMAGI_CONNECT_2026-12-23.md) : inscription professionnelle annoncée gratuite, >400 profils de chaînes selon FAQ, 8 candidats nommés publiquement associés à CONNECT, 8 autres chaînes du réseau technique et Nolly Africa HD (preuve de chaîne réelle chez Plex, CONNECT non confirmé). Ces 17 noms sont des pistes, pas des droits ni flux acquis. Aucun changement de code, compte, coût, contact ou déploiement. Prochaine action : qualifier le catalogue authentifié et les conditions par chaîne au Cameroun sans engagement financier ; raccorder puis tester seulement les flux autorisés. AMAGI01–07 ouverts ; la TV linéaire existante prime sur les programmes isolés, sans supprimer ces modules du cahier.

## 23/12 — extension fournisseurs linéaires
[Audit complémentaire](AUDIT_FOURNISSEURS_FAST_2026-12-23.md) : FAST Channels TV (80+ chaînes, partage publicitaire possible, six fiches internationales vérifiées dont Qube TV, Plug tv, Nigbati TV), FreeCast (500 FAST, piste de co-marque sans coût sous réserve accord), Xumo Enterprise, OTTera, SoFast. DistroTV domaine stationné à requalifier, Recast hors priorité. Communiqué AMC décembre 2026 confirme Nolly Africa HD distribuée via Amagi (pas preuve du profil CONNECT/CM/coût). Quatre pages de lecture Watchie identifiées sans preuve de décodage. Aucun droit acquis, dépenses, contacts ni code. Ne pas ajouter les catalogues entre eux. Amagi demeure source validée ; autres fournisseurs candidats à qualifier.

## 23/12 — six fournisseurs retenus et comparaison CANAL+ CM
[Cahier §22](CAHIER_DES_CHARGES_NAXA_TV_V1.md) et [audit croisé](AUDIT_CROISE_CANAL_PLUS_FAST_2026-12-23.md). Intégration documentaire des six sources validée : Amagi, FAST Channels TV, SoFast, FreeCast, Xumo, OTTera. Six marques recoupées publiquement (France 24, Africanews, Euronews, NHK World-Japan sur plan Afrique historique, Love Nature, BBC Earth) ; aucune licence NAXA acquise et le même flux CM/édition n'est pas établi. 11 chaînes AfricaXP annoncées sur FreeCast le 22/12 et distribution subsaharienne VIDAA à explorer. THEMA-Amagi existe mais ne prouve pas la gratuité des prémiums. AB1/Mangas/Novelas TV/Nollywood TV non trouvées comme offres gratuites licenciables. Alternatives distinctes recensées. MULTI01–08 ouverts, accès aux portails professionnels et conditions de chaque chaîne nécessaires ; aucune modification applicative ni contact/coût.

## 23/12 — AfricaXP validé et couverture nationale TV/radio
[Cahier §23](CAHIER_DES_CHARGES_NAXA_TV_V1.md) ; [recensement](AUDIT_TV_CANAL_PLUS_RADIOS_CM_2026-12-23.md) : AfricaXP/PremiumFree septième fournisseur, 37 pistes nominales TV (dont six marques déjà rapprochées ; 237 noms historiques Canal+ normalisés comparés à Atlas, quatre concordances strictes plausibles, deux faux positifs écartés). 298 radios commerciales/communautaires recensées par CNC au 30/11/2024 (129+169, dix régions), 51 lignes de flux FreqTrail enregistrées (45 HTTPS selon annuaire, 6 HTTP) et quatre radios CRTV officielles identifiées. Les listes nominatives CNC restent à transcrire/dédoublonner et raccorder ; aucun flux ajouté en production. Pas de nouveau test de lecture ni droit acquis. RADIO01–08 ouverts. Mayak demeure insatisfait du bouquet grand public : priorité aux chaînes de cinéma, séries, mangas, sport réellement diffusées sur Canal+, ne pas remplacer par webcams/VOD. Continuité, registre TV et radio sauvegardés ; aucune dépense ni code.

## 23/12 — bouquet de divertissement populaire
[Audit ciblé](AUDIT_DIVERTISSEMENT_POPULAIRE_2026-12-23.md) : nouvelles pistes Côte Ouest/Mediawan (Afro Novelas, Télé.novela, chaînes FAST francophones), comparaison cinéma, anime, jeunesse et sport. A+ Ivoire et A+ Bénin confirmées gratuites sur TNT locale, pas droits OTT CM ; AfricaXP demeure meilleure piste groupée. AB1, Mangas, Novelas TV, Nollywood TV : aucune source gratuite licenciable CM prouvée. Aucune nouvelle chaîne qualifiée intégralement, aucun coût, contact, code ou déploiement. Prochaine étape demandée : fonctionnalités, parcours, UI/UX Android, puis finalisation du cahier. Qualification des droits et du catalogue maintenue ouverte.

## 23/12 — proposition fonctionnelle à 360°
[Proposition fonctionnalités et régie](PROPOSITION_FONCTIONNELLE_NAXA_TV_360.md) : 16 modules fonctionnels, enrichissement cinéma/VOD, antenne propre (nom proposé NAXA One), régie d'annonces défilantes et publicité, administration My NAXA avec six rôles conservés, garanties de droits par placement et contrôle d'âge. Le cahier V1 n'est pas modifié ni finalisé avant validation ; aucun code, coût, compte ni diffusion. Prochaine étape : parcours, puis UI/UX, puis consolidation du cahier. Les droits de diffusion restent ouverts séparément.

## 23/12 — maîtrise des chiffres d'audience
La [proposition fonctionnelle](PROPOSITION_FONCTIONNELLE_NAXA_TV_360.md#8-naxa-audience-360-f17--maîtrise-des-chiffres-daudience-par-naxa) passe à 17 modules. F17 Audience 360 : mesures first-party autorisées, spectateurs simultanés estimés, rétention, visionnage, engagement, qualité, attribution des campagnes et conversions vérifiées, agrégats nationaux/régionaux et export My NAXA selon six rôles existants ; déduplication, consentement, données tiers distinctes, coûts et 12 recettes AUD01–12 ouvertes. Aucun code, aucun dispositif de collecte déployé ni chiffres d'audience inventés. Prochain exercice : parcours exhaustifs avant UI/UX et finalisation.

## 23/12 — cahier consolidé et compte client obligatoire
Cahier §5 et §24 synchronisés avec la proposition fonctionnelle 360° : 17 modules F01–F17 détaillés intégralement (antenne propre, régie et ticker sous droits, Audience 360, 12 recettes AUD) et AUTH01–12. Décision d'accès : aucun visiteur aux contenus/services, inscription et connexion gratuites, session, récupération, isolation et protection des profils, consentement aux mesures facultatives distinct de l'accès. Ancienne règle de consultation sans compte remplacée, aucun autre périmètre fonctionnel retiré. Les modalités techniques et paramètres proposés restent à qualifier. Prochaine étape : parcours exhaustifs puis UI/UX et clôture documentaire. Aucun code, coût, compte créé ni déploiement.

## 23/12 — YouTube : recensement des directs continus
[Rapport et registre](AUDIT_YOUTUBE_DIRECT_24H_2026-12-23.md) : source Skywall instantané 22:02:22 UTC, 1 138 entrées et 544 live dont 32 non YouTube ; 512 YouTube actifs avec IDs, 319 flux distincts dont début déclaré ≥24 h (46 pays, catégories mixtes). Étude indépendante 182/608 en direct ≥95 % de 163 observations historiques, pas de cumul. Priorités Telemundo Al Día, Cartoon Cartoons, Cartoon Network Turquie, Love Nature, séries turques, Distrito Comedia, KBS. Pas d'équivalence aux chaînes payantes. Lecture Android/CM, droits et publicité tiers non prouvés. Aucun code ou coût. Registre conservé ; qualification directe et contrôle des droits restent à faire.

## 23/12 — registre YouTube 512 fixé et propositions Ma soirée/NAXA Sport
Cahier §25 : annexe normative des 512 lignes [registre YouTube](recensement/YOUTUBE_LIVE_2026-12-23.tsv), dont 319 datées ≥24h au dernier contrôle source, YT01–08, aucun droit ni flux intégré supposé. §26 [P] : assistant cinéma conversationnel (salutations locales, genre, année réelle, VF/VOSTFR/VO, jusqu'à dix films complets vérifiés, clic et lecture officielle, Gemini gratuit si disponible, fallback) et centre sport (calendrier, scores horodatés, favoris, alertes, vidéos officielles par rencontre ; API-Football 100/jour, football-data 12 compétitions différées/10 par minute, cache commun). MS01–08 et SPORT01–10 ouverts ; propositions à valider, aucun code, compte, paiement, contact ni déploiement. Toujours parcours avant UI/UX et finalisation.

## 23/12 — 23 h 40 : validation Ma soirée NAXA et NAXA Sport
Mayak valide explicitement les deux extensions. Le [cahier §26](CAHIER_DES_CHARGES_NAXA_TV_V1.md#26-ma-soirée-naxa-et-naxa-sport-v--23122026) est marqué [V] sans retrait du contenu ; la [proposition fonctionnelle §10](PROPOSITION_FONCTIONNELLE_NAXA_TV_360.md) renvoie au périmètre validé. 17 modules inchangés, 512 candidats YouTube conservés, compte gratuit obligatoire maintenu. MS01–08 et SPORT01–10 ouverts : qualification technique, droits, disponibilité et quotas gratuits distincts. Prochaine phase : parcours exhaustifs, UI/UX et finalisation documentaire. Aucun code, coût, compte fournisseur ou déploiement.

## 23/12 — contre-audit fonctionnel et proposition des parcours
[Audit des parcours](AUDIT_PROPOSITION_PARCOURS_360_2026-12-23.md) : 26 sections du cahier avant §27 vérifiées, 17 identifiants F01–17, 512 lignes YouTube uniques et 319 datées ≥24h, tous candidats. 16 points de cohérence et périmètre, 121 parcours proposés en 18 familles avec nominal, variantes et rattachements ; [registre TSV](recensement/PARCOURS_FONCTIONNELS_360_2026-12-23.tsv). À la demande de Mayak, §27 [V] intégré profil/photo/paramètres/langue/jour-nuit/accessibilité/déconnexion, livechat support et demandes collaboration, suivi staff via My NAXA rôles existants. 17 modules conservés ; PRO01–06 et CONTACT01–08 ouverts. Parcours P001–P121 proposés avant validation, UI/UX et finalisation, aucun code ni dépense.

## 23/12 — live interactif et accueil visuel CANAL+ [V]
Mayak précise chat/réactions pendant émission en direct et appels audio/vidéo depuis l'app ; la régie My NAXA sélectionne et contrôle jusqu'à 3 spectateurs simultanément à l'antenne (présentateur distinct, quatrième en attente, consentements, permissions et repli). Cahier §28 LIVE01–12. À 23 h 50, accueil global post-login avec affiches remplace TV comme première destination ; TV conserve onglet central et accès immédiat. CDC §29 HOME01–06 ; [audit de référence CANAL+ Cameroun](AUDIT_REFERENCE_CANALPLUS_CAMEROUN_2026-12-23.md) : accueil, cinéma, fiche série, guide TV, sport réellement parcourus dans navigateur public, sans login/achat, identité et contenus tiers non copiés. Matrice actualisée : 133 parcours, 18 familles et 17 modules ; P001–P121 conservés, 12 extensions P122–P133 ; 512 candidats YouTube et gratuité maintenus. Aucun code, dépense, émission publique, compte ou déploiement. Direction UI/UX définitive après validation des parcours.

## 24/12 — affiches dynamiques, enregistrement anticipé, contre-audit CANAL+
Demandes Mayak 23/12 23 h 58–59 : §29.3 [V] correspondance affiche/vignette temporalisée au contenu réellement disponible, clic vers fiche exacte et lecture, actualisation EPG/droits, HOME07–10 ; §30 [V] enregistrement programmé avec confirmation, notification, téléchargement et hors connexion si droits/capacités autorisés, REC01–08. [Contre-audit CANAL+](CONTRE_AUDIT_FONCTIONNEL_CANALPLUS_2026-12-24.md) compare fonctionnalités officielles CM et distingue le décodeur satellite. Six compléments proposés, notamment Multi-Live, Mode Expert et bibliothèque unifiée ; validation attendue. 133 parcours et 17 modules conservés, dix lignes renforcées sans doublons. Aucun code, coût, capture de flux ou production ; contrôles ouverts.

## 24/12 — 00 h 05 : validation des six propositions CANAL+ [V]
Mayak valide la totalité des extensions. [CDC §31](CAHIER_DES_CHARGES_NAXA_TV_V1.md), proposition, audit, registre et continuité consolidés. Multi-Live 2–4, Mode Expert et temps forts, Ma bibliothèque, lecture intelligente (intro/récap, épisode suivant, zapping, depuis le début), NAXA Kids et recherche vocale facultative. 17 modules, 18 familles, 141 parcours (133 conservés + 8 nouveaux, 23 enrichis). MUL01–04, EXP01–04, LIB01–04, INT01–05, KID01–04, VOI01–03 ouverts. Gratuité, droits, 512 candidats, accès obligatoire et six rôles My NAXA inchangés. Aucun code, recette verte ni dépense. Prochaine phase : écrans et états, direction UI/UX et prompt maître.

## 24/12 — audit, contre-audit et direction UI/UX Android
Audit CANAL+ (5 surfaces web observées, 23 captures officielles distinctes), 17 référentiels NAXA (14 prompts GitHub et 3 conversations), 12 vidéos GitHub et 95 vidéos Library dont 37 séquences distinctes (58 duplicatas exacts). Matrice 141/141 parcours, 18 familles, 17 modules et 163 surfaces logiques proposées (120 client, 43 staff My NAXA). Contre-audit des preuves, contradictions marché, palettes/contraste et /unslop exécuté avant consolidation. Architecture Kotlin/Jetpack Compose/Material 3/Navigation 3, cinq onglets dont TV centrale. Direction et palette candidates, aucune implémentation ni recette exécutée.
[Audit](AUDIT_UI_UX_CANALPLUS_NAXA_TV_2026-12-24.md), [prompt maître contre-audité](PROMPT_MAITRE_UI_UX_ANDROID_NAXA_TV.md), [matrice](recensement/MATRICE_UI_UX_ANDROID_NAXA_TV.tsv). Aucun droit, branche production ni dépense.

## 24/12 — charte graphique validée
Palette validée par Mayak le 24/12/2026 à 00 h 23 : trois couleurs principales (bleu nuit #111B35, jaune canari #F9D923, ivoire #FFFDF6), cinq secondaires (ardoise #66758D, jade #177A50, carmin #C52F42, turquoise #21A9B4, ambre #B56300), **noir profond #000000** comme neutre structurel additionnel pour le lecteur, l'arrière-plan cinéma et les transitions vers le plein écran. Le bleu nuit demeure le fond de navigation et des surfaces éditoriales, le noir n'est ni une couleur de statut ni une quatrième couleur principale. Mode nuit par défaut à la première ouverture, mode jour/système et préférences préservés. Les tons de contraste corrigés restent applicables, contrôler texte/commandes sur le noir et les affiches, jamais de flash noir accidentel. Aucun logo ni contenu tiers inventés.
Prompt et CDC actualisés ; contre-audit de la cohérence des couleurs et des thèmes. Aucun code.

## 24/12 — 00 h 28 : NAXA Play et Mode Duo [V]
NAXA Play 360° et Mode Duo validés : cinq espaces internes, Ludo, échecs, jeu de lettres générique, cartes, poker adulte amical sans valeur monétaire, moteur commun et parties programmables/notifications, jeu+TV simultanés avec repli. 150 parcours uniques (141 préservés, neuf nouveaux, neuf enrichis), 18 familles, 17 modules, 178 surfaces logiques proposées (135 client, 43 My NAXA). PLAY01–09 et DUO01–05 à qualifier ; une seule vidéo active en Duo. Aucun code, droit acquis, paiement, service facturable ni recette verte.
[CDC §34](CAHIER_DES_CHARGES_NAXA_TV_V1.md), [prompt maître](PROMPT_MAITRE_UI_UX_ANDROID_NAXA_TV.md), registres fonctionnel et UI/UX synchronisés ; contre-audit : ne pas confondre jeu+vidéo, Multi-Live et watch party, préserver droit/âge/repli et 5 onglets.

## 24/12 — consolidation finale jeux, tournois, public, notifications, Android TV, offline et 3 langues [V]
203 parcours uniques (53 nouveaux, 150 identifiants préservés), 244 surfaces logiques (198 client / 46 My NAXA), 18 familles et 17 modules inchangés. 19 fiches jeux (deux corpus quiz sur moteur commun), TOUR01–15, GAME, SOC01–07, NOT01–06, CAST01–03, OFF01–02, LANG01 ouverts ; Android-first puis Web/PWA, FR/EN/AR et mode offline. Aucun code, droit, coût ou test logiciel déclaré acquis.
Slogan « Le divertissement sans frontières ». [CDC §§35–37](CAHIER_DES_CHARGES_NAXA_TV_V1.md), [règlement](REGLEMENT_NAXA_PLAY_TOURNOIS_360.md), [audit notifications](AUDIT_NOTIFICATIONS_NAXA_TV_360.md), registres et prompt synchronisés ; blind test musical exclu. Aucune décision d'adoption du logo proposée dans la conversation.


## 24/12 — logo et affiche validés
Direction visuelle validée par Mayak le 24/12/2026 : **logo NAXA TV bleu nuit/jaune canari/blanc ivoire sur fond noir, avec le symbole de lecture et le slogan « Le divertissement sans frontières »**. Dernière variante envoyée à 00 h 55 (version au bleu plus lumineux) retenue comme référence de logo à préserver : image 1600×1600, typographie Naxa blanche, TV jaune, symbole triangulaire rubané bleu et or. Ne pas reprendre l'ancienne variante multicolore rose/violet. Prévoir futures déclinaisons vectorielles, fond transparent, claire/sombre, icône adaptive Android composée du symbole seul, version sans slogan aux petits formats, contraste et marge optique ; conserver sa silhouette et le dessin, pas de réinvention. La charte 3 principales #111B35/#F9D923/#FFFDF6, 5 secondaires et noir #000000 reste intacte ; les nuances du dégradé du symbole ne deviennent pas des couleurs supplémentaires d'interface. Ne pas présenter une version vectorielle non créée comme existante.
**Affiche de référence Web/UI (2048×1152)** : composition cinématographique avec en-tête sombre, grand hero panoramique (texte blanc ivoire et CTA jaune, image personnage à droite fondue dans le fond), trois niveaux de titre/méta/synopsis, action principale Regarder, secondaire Ma liste, carousel, rangées horizontales de vignettes larges, collections tendances/films, recherche et profil. Retenir le rythme, cadrage, densité, hiérarchie et contraste. Remplacer le logo multicolore de l'affiche par la dernière variante validée ; garder les cinq onglets natifs Android Accueil/Replay/TV centrale/Radio/Mon espace, ne pas recopier les six liens desktop. Web/PWA responsive après Android avec même identité. Les titres, NAXA Original, #1, LIVE, Ligue des Champions, affiches, 4K, App Store/Google Play et promesses d'équipements de cette maquette sont illustratifs et non preuves de catalogue, droit, qualité ou disponibilité ; ne jamais les publier sans qualification. Retirer mentions boutiques et 4K non confirmées ; aucun titre/pays/score/rang fictif. Le logo et l'affiche sont des références privées du compte (pas de publication des JPEG dans le dépôt public) ; le document fixe leurs couleurs, composition et règles de finalité.
Les 203 parcours et 244 surfaces logiques restent inchangés. Aucun code, maquette opérationnelle, publication des visuels ou déploiement.

## 24/12 — prompt maître aligné et logo retrouvé
Alignement intégral du prompt : P001–P203 et S001–S244 (198 client / 46 My NAXA) ; 203 parcours couverts exactement, 244 interfaces sans orphelin, cinq racines, 18 familles, 17 modules ; Feuille 26 ; Page 180 ; État 10 ; Panneau 22 ; Racine 5 ; Composant 1. Règles FR/EN/AR, Web/PWA après Android, et exigences depuis TOUR/SOC/NOT/CAST/OFF/LANG incluses. Logo de référence commité par Mayak : [IMG-20261224-WA4689.jpg](IMG-20261224-WA4689.jpg), blob eea9fa4e1d0b531c4176c6c951024ad9d4c06752, vérifié sur branche. La précédente mention « non publié » est historique et est remplacée pour le logo uniquement ; l'affiche reste référence privée. Aucune interface exécutée ni code.
Contre-audit du prompt et des matrices réalisé, aucun code. [Registre interfaces](recensement/REGISTRE_INTERFACES_UI_UX_NAXA_TV_360.tsv).

## 24/12 — notification de mise à jour [V]
207 parcours P001–P207 (203 conservés + 4 nouveaux), 252 surfaces S001–S252 (203 client / 49 My NAXA), 17 modules et 18 familles, 5 onglets. UPDATE01–04 ouverts. Aucun code, diffusion ni installation exécuté.
CDC §40, prompt, audit notifications et matrices synchronisés. Une mise à jour est téléchargement volontaire puis installation Android autorisée/contrôlée, jamais forcée. Confirmation du CMS visuel sans APK.

## 24/12 — généralisation à toutes les applications
Le 24/12/2026 à 01 h 10–11, Mayak généralise la règle à toutes les applications NAXA (18 avec NAXA TV). [Politique transverse obligatoire](../../POLITIQUE_TRANSVERSALE_MISE_A_JOUR_NAXA.md). Chaque notification de nouvelle version contient impérativement le numéro de version, le poids exact de l'APK et ses ajouts/nouveautés, améliorations et corrections ; bouton Télécharger et Plus tard. Les notes complètes sont disponibles au dépliage/détail. Même mécanisme sécurisé et preuve, appId/certificat/version distincts par produit. Aucun code ni mise à jour réelle. NAXA TV : P001–P207/S001–S252 préservés.

## 24 décembre 2026 · reprise sur kenzimayaka-glitch/NAXA, work/naxa-tv

Le code applicatif est à 8dc3fed6. Les recettes complémentaires vont jusqu’à 894998c5. Les mentions antérieures de projet documentaire décrivent la période avant développement.

- [Actions 51678613505](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51678613505) — compilation debug et tests JVM, contrôles de catalogue Node, PostgreSQL 16 isolé et extraction d’images des 12 références GitHub. Les tests SQL simulent auth.uid et les rôles de la plateforme.
- [Émulateur API 35](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51679362744/job/159750730363) — ouverture de l’APK, EN, arabe puis FR. L’autre tâche du même lancement a échoué avant Chromium sur Ubuntu 26.04.
- [Chromium sous Ubuntu 24.04](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51679746961/job/159752006732) — fenêtre 360 × 780, langues, direction, largeur et rechargement hors ligne du formulaire. Pas de test de flux hors ligne.

Décision du propriétaire : garder les deux migrations en attente pour une base dédiée. Aucune base partagée à modifier. Les clients attendent une URL et une clé publique (variables TV_URL et TV_PUBLIC_KEY sur Android, web/config.mjs sur le Web). Aucun secret serveur côté client.

Restent partiels P001–008 (session en mémoire, récupération sans retour de lien), P012 (favoris Android), P065/P151 (génération du calendrier local toutes rondes uniquement), régie (file et contrainte de trois places, sans transport audiovisuel). Ne pas assimiler les essais de requêtes SQL à la validation de bout en bout. La validation des droits de diffusion et la mise à disposition de programmes réels restent ouvertes. La grille 207 parcours / 252 surfaces demeure le référentiel, sans validation exhaustive. Poursuivre les jeux, le guide, les profils, les notifications, la synchronisation, l’accessibilité, la lecture et les recettes après connexion. Revue visuelle des planches et références privées à effectuer.

## Suite BULK · régie sous compte Régisseur uniquement

Décision du propriétaire du 24 décembre 2026. Le compte Régisseur de My NAXA est le seul à piloter la régie TV. Aucun accès administratif implicite. Le rattachement unique est conservé dans tv_internal.regisseur et doit correspondre à l’identité authentifiée du Régisseur. Faute de rattachement, accès refusé. Le module my-naxa/regie.mjs expose mountRegie(root,session), où session fournit le jeton utilisateur courant. Appeler la fonction de démontage à la déconnexion. Intégration dans l’hôte My NAXA, branchement des pistes audiovisuelles et attribution réelle encore ouverts. Aucune migration appliquée à une base distante.

Candidat applicatif 82d8d4b8. [Campagne](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51680667084) avec Android, émulateur API 35, Web, Chromium et extraction vidéo réussis. Échec initial de la requête du guide sur valid_from, corrigé dans 2937bad1. [Recette PostgreSQL finale](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51680907799) réussie sur 8684595d après restriction des droits techniques. Les contrôles reposent sur une base isolée et une identité simulée. Les commandes Chromium visent un serveur simulé. Le test émulateur couvre l’entrée et les langues, sans authentification.

Évolutions partielles : demandes audio avec confirmation, trois places et journal, guide à l’heure de Douala, plafond de débit vidéo, Dominos solo double-six (120 simulations de partie), calendrier local. Une commande de régie modifie l’état serveur, sans preuve de modification d’un flux. L’arrêt ferme la file et libère les places. Les autres jeux, le transport en direct, le mixage, les téléchargements, le replay complet, les publications, les notifications, les droits et la couverture des parcours restent ouverts. Préserver les preuves antérieures.

## BULK 4 · bilan des preuves sur work/naxa-tv

Candidat 862f150e, suivi des correctifs de recette 3cf18bda et 0cff4a69. La base dédiée reste en attente. La régie est toujours réservée à l’unique compte Régisseur. Aucun déploiement en production.

- [Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51682448451/job/159761070468) — compilation, tests JVM avec Morpion, Mémoire, reprise et intégrité des fichiers. Le premier relevé UI a échoué car la racine était indisponible. [Reprise sur le même APK](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51683395761) réussie pour accueil de connexion et langues sur API 35.
- [SQL](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51682017401) — publication trilingue, droits de copie, cloisonnement des offres WebRTC et retrait après sortie sur PostgreSQL isolé.
- [Web](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51682448341) — vidéo locale WebRTC à partir d’une mire, désactivation de la sortie audio et retrait du récepteur, refus de fichier altéré avec serveur simulé. Aucune preuve de mixage, de transmission audio humaine ni de diffusion publique. Le test local ne qualifie pas le réseau mobile, TURN ou le raccordement de My NAXA.
- [Traçabilité](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51682263966) — 420 associations entre 207 parcours et 252 interfaces. Structure uniquement.

Les copies locales sont limitées à la session Android et aux fichiers explicitement autorisés. Le contrôle des mises à jour se fait dans Mon espace. Restent à vérifier ou à compléter la session persistante, les notifications système, l’installation réelle, la gestion de file, les droits territoriaux, les sources réelles, la régie hébergée, les autres jeux et compétitions, les parcours éditoriaux, la modération et la qualification exhaustive UI/UX et accessibilité. Conserver les résultats de la BULK 3 sans les extrapoler.

## BULK 5 · 25 décembre 2026 · reprise b601d98a

Le dernier candidat cumulé avant cette mise à jour est f3aea52b. Les recettes sont séparées par composant. Supabase dédié reste en attente. Aucune base distante modifiée, aucune chaîne activée ni diffusion publique. L’accès de régie est réservé au Régisseur.

| Composant | Preuve GitHub Actions | Limite |
|---|---|---|
| Android d5ac8d42 | [Compilation, tests JVM et appareil API 35](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51684469702) | Le test VaultDeviceTest réouvre le stockage dans le même processus avec jeton et fichier fictifs. Il contrôle expiration des droits et purge à la déconnexion. Redémarrage réel, session distante, média réel et récupération après interruption restent ouverts. |
| Web et régie dcd26e33 | [Tests Chromium](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51684649735) | Trois mires dans la composition, changement de cadre, exclusion d’une autre salle et arrêt. Pas de voix humaines, de régie My NAXA hébergée, de relais TURN ni de diffusion publique vérifiés. |
| Catalogue f3aea52b | [PostgreSQL isolé](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51684825211) | Preuves de licence simulées. Aucun droit réel déduit. La migration replace les publications existantes en brouillon. Préparer les justificatifs et une republication contrôlée avant migration d’une base existante. |

Le jeton de session et les métadonnées hors ligne sont chiffrés via Android Keystore. Les fichiers média restent dans le stockage privé de l’application. La durée autorisée est bornée par le jeton et les droits. Le mode de repli local est limité aux erreurs réseau. Thèmes et préférences mémorisés. Les alertes de mise à jour sont volontaires et vérifiées en session ouverte. La distribution push et l’installation réelle ne sont pas qualifiées. Les classements locaux donnent 3 points pour une victoire, 1 pour une égalité et 0 pour une défaite. Ce barème est un choix provisoire pour le tournoi local, pas une règle générale officielle.

La console fournit le flux composé via le troisième argument de mountRegie, onOutput(room,stream). L’hôte My NAXA et son transport de production doivent encore le raccorder et arrêter toute diffusion quand les pistes se terminent. Pour les prochaines recettes, conserver les preuves structurelles de la BULK 4. Restent ouverts le catalogue réel, les enregistrements programmés, les autres jeux et formats, la modération, l’accessibilité et la recette visuelle et fonctionnelle des 207 parcours et 252 surfaces.

## BULK 6 · 25 décembre 2026 · reprise 3397269c

Candidat cumulé 251cfeed. Les recettes ci-dessous ont tourné exclusivement sur GitHub Actions et portent chacune sur le composant indiqué. Supabase dédié est exclu. Aucune migration distante, aucune nouvelle diffusion publique et aucun changement de compte Régisseur.

| Candidat | Preuve | Portée observée |
|---|---|---|
| ad6faacd | [Android et appareil](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51686758703) | Compilation, tests de la fenêtre de rappel et de l’unicité des grilles Sudoku, entrée FR/EN/AR et trois tests instrumentés sur API 35. Contrôle du certificat et de la version, arrêt forcé, remplacement de l’APK debug par une version 2 de recette via ADB, relecture de la langue, du jeton fictif et du fichier témoin puis rejet de la même version. |
| 3c4985e5 | [Web et régie](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51686967795) | Chromium avec services simulés, inscription, récupération par code, agenda et chat, réactions et modération dans le code. Le test de chat vérifie signalement, blocage, publication en attente, approbation et affichage du texte sans exécution HTML. |
| 251cfeed | [PostgreSQL et capture](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51687051477) | Isolement des agendas, droit de fixation, révocation, restrictions du chat et modération. Mire MPEG-TS locale capturée vers MP4, contrôle du fichier, état review, interruption de la seconde capture et purge après retrait. |

Le service recorder/capture.py traite une demande disponible par appel. Il attend un flux local fourni par la régie via un tube nommé par identifiant de chaîne. Le fichier de contrôle ne vaut pas publication. Seul un replay publié avec droits et empreinte correspondants peut être associé par finish_recording. Prévoir en exploitation le service de déclenchement, les flux autorisés, la surveillance du stockage et la purge périodique. L’accès au chat est fermé sans habilitation nominative active dans tv_internal.chat_access. La modération du direct appartient au seul Régisseur.

Les rappels WorkManager sont soumis au réseau et aux délais Android. Le test ADB ne valide ni l’installateur utilisateur, ni une clé commerciale, ni la livraison push. À poursuivre sur les services réels, les médias autorisés, l’intégration My NAXA et TURN, les jeux et compétitions manquants, les parcours de modération et d’accessibilité, ainsi que les recettes métier et visuelles des 207 parcours et 252 interfaces. Ne pas compter un lien documentaire comme une recette. 

## BULK 7 · 25 décembre 2026 · reprise e16e221c

Candidat cumulé 2b72f150. Branche work/naxa-tv du compte kenzimayaka-glitch. Supabase dédié en attente, aucune publication externe, aucun changement de main ni des consoles des autres produits.

| Candidat | Résultats GitHub Actions | Limites |
|---|---|---|
| c1098919 | [Android et API 35](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51689029498) · compilation, règles solo, test d’ouverture et de mise à jour debug | Jeux P171, P173 et P176 en solo contre un adversaire automatique. P069 ajoute le panneau chat au lecteur TV. Le test de l’émulateur ne couvre pas toutes les interactions de ces nouveautés. |
| 11ace115 | [PostgreSQL et capture](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51688777929) · tournoi privé, refus des coups invalides, arbitrage, démarrage et retrait de capture | Identités de recette, base isolée et mire MPEG-TS. Aucun service de production démarré. |
| 2b72f150 | [Web, trois clients, régie et accessibilité](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51689471641) · quatre tâches réussies | Tournoi de morpion, deux joueurs et un organisateur arbitre distinct. PostgreSQL réel en CI, appels interceptés par un adaptateur de test. Contrôle automatisé de six vues sur deux formats et trois langues, soit 36 configurations et non 36 interfaces distinctes. |

Le classement du tournoi repose sur les résultats confirmés ou arbitrés. La publication est privée aux membres du tournoi. La simulation de recours et décision motivée est exécutée en SQL. Les clients Chromium jouent une partie, confirment le résultat et publient le palmarès. Le compte organisateur de tournoi n’obtient aucun privilège de régie.

Le raccord my-naxa/host.mjs attend une session utilisateur, un abonnement aux changements de compte, un transport de publication et éventuellement les serveurs ICE fournis par l’hôte. Le contrôle serveur du Régisseur reste obligatoire. La prévisualisation reste privée jusqu’à action explicite. Le test contrôle la coupure sur déconnexion avec une sortie simulée. Raccordement à l’hôte réel, transport et TURN en conditions terrain à qualifier.

Le service recorder/service.py orchestre le moteur de capture, avec trois tâches simultanées par défaut et exclusion des lectures concurrentes d’une même chaîne. Les entrées doivent être des flux locaux dédiés et autorisés. La recette a vérifié la capture automatique, le retrait et la purge, sans mesure de charge multi-chaînes.

Réserves ouvertes : justificatifs de diffusion et catalogue réel, exploitation de la régie et de l’enregistrement, push et installation commerciale, formats de jeu et de compétition restants, recette Android des jeux et du chat, revue manuelle TalkBack, médias privés et qualification générale des 207 parcours et 252 surfaces. Ne pas étendre les résultats de ces tests à ces réserves.


## BULK 8 — 25 décembre 2026

Reprise de `482285ed` sur `work/naxa-tv`. Recettes GitHub Actions uniquement, par périmètre. Supabase dédié reste en attente. Aucune migration appliquée sur une base hébergée.

| Candidat | Preuves | Portée |
|---|---|---|
| 092a86fb | [Android, 2 jobs](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51690216148) | Ludo solo contre automate ou duel local, Solitaire Klondike solo, règles et tests unitaires. Émulateur API 35, six scénarios instrumentés dont lancer et redémarrage, pioche et annulation, envoi et signalement du chat avec transport simulé. Coffre et remplacement APK debug inclus. |
| 86909fa7 | [PostgreSQL et enregistreur](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51690713482) | Deux flux synthétiques capturés simultanément, retrait et purge. Abonnements Web Push, protection intercomptes, réservation des envois, retrait de version et déduplication. |
| e0ed6d88 | [Web et régie, 4 jobs](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51691722107) | Web, navigateur, tournoi et accessibilité. Un PushEvent synthétique injecté dans le service worker entraîne un affichage natif et la relecture du titre et du corps dans Chromium. L’injection via le protocole DevTools n’a pas abouti. Transport et base simulés pour ce scénario. |

Les sept jobs ont réussi sur les trois révisions indiquées. [Archive APK debug](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51690216148/artifacts/17811455165).

Pour le Web Push, configurer endpoint, key et vapidPublicKey publics dans web/config.mjs. Le processus my-naxa/dispatch.mjs requiert ses dépendances et les variables serveur TV_DATABASE_URL, TV_CONTACT, TV_VAPID_PUBLIC et TV_VAPID_PRIVATE. Aucun secret dans le client. Envoi externe et réception appareil à qualifier.

Restent ouverts les droits et le catalogue réel, l’exploitation de l’enregistreur et de la régie My NAXA réservée au Régisseur, les transports réels du chat et des appels, TURN, les notifications natives et l’installation commerciale, les formats de jeu et de compétition manquants, les médias privés, TalkBack et la couverture intégrale des 207 parcours et 252 interfaces. Les contrôles automatisés d’accessibilité Web restent limités à six vues sur 36 configurations.


## BULK 9 — 25 décembre 2026

Reprise de f225efe6 sur work/naxa-tv. Dernier candidat applicatif 98c287c4. Huit jobs GitHub Actions réussis sur les trois révisions ci-dessous. Les bases PostgreSQL sont éphémères. Aucune opération sur Supabase dédié.

| Révision | Recette | Limites |
|---|---|---|
| 3f580f6f | [Android, 2 jobs](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51692215918) · quiz solo de logique hors ligne, 100 séries contrôlées, version périodique par JobScheduler avec session valide, sept scénarios instrumentés API 35. Le nouveau scénario contrôle planification, affichage natif, report, déduplication, retrait et annulation du job. [Archive debug](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51692215918/artifacts/17812071290) | Version injectée sur émulateur. Pas de preuve de réveil après une heure, de réception FCM ni de distribution signée commerciale. |
| a3fee40e | [PostgreSQL et enregistreur](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51692424973) · reprise au démarrage sur état interrompu reconstitué, isolement du fichier incomplet, préservation de la capture scellée, expiration des tâches même sans nouvelle demande | Deux mires locales. Journal lié au répertoire verrouillé. Les fichiers .quarantine restent privés sur disque et nécessitent une procédure de rétention et de purge avant exploitation. |
| 98c287c4 | [Web et My NAXA, 5 jobs](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51692740364) · auteur, spectateur et Régisseur dans trois sessions Chromium sur PostgreSQL via adaptateur de recette. Attente, approbation, signalement, masquage, arrêt et purge. Commandes de modération FR/EN/AR. Contrôle avant envoi Web Push, construction de requête par web-push, retrait après réservation, déduplication et réponse 410 simulée. | Aucun envoi fournisseur. L’adaptateur ne qualifie pas le transport hébergé. 60 configurations axe sur dix vues ou états, trois langues et deux formats. |

Réserves de reprise hors Supabase dédié

- Obtenir et vérifier les droits par source, le catalogue réellement diffusable et les médias privés.
- Qualifier My NAXA avec le compte Régisseur exclusif, les appels et TURN, le chat hébergé et l'exploitation de la capture avec flux autorisés.
- Qualifier réception réelle des alertes, signature et installation commerciales, reprise après redémarrage du téléphone.
- Compléter les jeux et formats de compétition, les deux corpus de quiz éditoriaux et les parcours restants. Le quiz de logique est un entraînement local.
- Achever la revue manuelle TalkBack et les preuves par parcours et par interface sur les 207 parcours et 252 interfaces. Aucun vert commercial global déduit des huit jobs.


## BULK 10 — 25 décembre 2026

Reprise de 765b7c73 sur work/naxa-tv. Dix jobs GitHub Actions réussis sur quatre révisions. Aucun déploiement, aucune intervention Supabase dédiée.

| Révision | Preuve et portée |
|---|---|
| 6c0c6349 | [Android, 2 jobs](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693580642) · [APK debug en archive](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693580642/artifacts/17812631469). Deux séries de cinq questions originales, culture générale et Afrique/Cameroun, en FR/EN/AR avec sources et date en correction. Structure contrôlée pour les deux corpus, partie solo Afrique en français sur émulateur, score, correction différée et nouvelle manche. JobScheduler déclaré persistant et attribut testé. Pas de redémarrage matériel vérifié. |
| cd3b1d7d | [Web et régie, 6 jobs](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693659996). Trois flux vidéo synthétiques en parallèle sur coturn local. Candidats relayés aux deux extrémités, retrait d’un siège, arrêt de la piste vidéo sur retrait du consentement et fermeture. Signalisation simulée. Le compte Régisseur reste seul habilité à la régie My NAXA. |
| 8a592add | [PostgreSQL et enregistrement](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51693713377). Nouvelles captures interrompues identifiées par empreinte, purge au contrôle suivant après retrait de licence ou après 24 h. Délai choisi pour cette implémentation, à confirmer avant exploitation. Test par horodatage ancien. Les anciens fichiers non identifiés et les fichiers modifiés sont conservés pour examen. |
| 0965efc3 | [Traçabilité](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51694603308) · [registre TSV en archive](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51694603308/artifacts/17812331532). Dix liens partiels parcours/interface reliés à des jobs vérifiés. Les entrées sans preuve indexée restent à qualifier. La matrice cite les révisions testées et ne certifie pas les révisions futures. |

Réserves ouvertes hors Supabase dédié

- Justificatifs de droits, catalogue réel et médias privés. Aucun nouveau flux commercial activé.
- Exploitation réelle du Régisseur dans My NAXA, audio, TURN sur réseaux distincts, signalisation et chat hébergés, capture sur flux autorisés et politique de rétention.
- Redémarrage et réception réels des alertes, signature, distribution et installation commerciales.
- Relecture éditoriale indépendante, enrichissement des corpus, jeux et compétitions restants, notamment quiz multijoueurs et chronométrage serveur.
- TalkBack manuel et preuves complètes pour les 207 parcours et 252 interfaces. Les dix contrôles partiels ne valent pas validation intégrale.


## BULK 11 — 25 décembre 2026

Reprise de e2a1cab0 sur work/naxa-tv. Onze jobs réussis sur quatre révisions GitHub Actions. Aucun déploiement. Migration 20261225001000_tv_quiz.sql appliquée uniquement sur les runners PostgreSQL isolés.

| Révision | Preuve et portée |
|---|---|
| a2ed755f | [Android, deux jobs](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51694995028) · [Archive APK debug](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51694995028/artifacts/17812352337). Onze tests instrumentés, dont duel Compose avec transport injecté et deux étapes séparées par redémarrage API 35. Identifiant de démarrage changé, tâche persistante et locale arabe conservées. Le test n'atteste pas la livraison distante. |
| 27cb140e | [PostgreSQL et capture](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51695092179). Code de salon privé, capacité deux, choix mélangés, horloge et score côté serveur. Contrôles de rejeu idempotent, réponse modifiée, troisième compte, délai et masquage du résultat. |
| 17b36871 | [Web et My NAXA, sept jobs](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51695578313). Deux sessions Chromium reliées par adaptateur à PostgreSQL pour le quiz Afrique. Une réponse par client et date de départ ajustée pour atteindre la clôture. Filtrage du mixeur dès mise à jour des autorisations même si la vidéo demeure connectée. Régie réservée au Régisseur. |
| bd1e5843 | [Traçabilité](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51696066606) · [Archive TSV](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51696066606/artifacts/17812637235). 27 preuves partielles indexées sur 420 liaisons, contre 10 à la BULK 10. Les 393 autres liaisons ne sont pas documentées par ce registre de preuves. |

Règles retenues pour le duel privé à confirmer avant publication · invitation de dix minutes, départ au second joueur, cinq questions de vingt secondes, un point par réponse juste et égalité possible. Le mode solo reste disponible hors ligne. Les deux corpus existants sont réutilisés. Le duel reste dépendant du raccord serveur.

Réserves hors Supabase dédié

- Justificatifs de droits par source et médias privés. Aucun nouveau droit de diffusion établi.
- Exploitation réelle de la régie, audio et relais sur réseaux distincts, chat hébergé, capture sur flux autorisés et validation de la durée de conservation.
- Notifications distantes, signature commerciale, distribution et installation sur matériel physique.
- Duel Android avec serveur réel, partie complète en temps réel, relecture et extension des corpus, autres modes et compétitions.
- TalkBack manuel et qualification exhaustive des 207 parcours et 252 interfaces. Aucun vert commercial global déduit de la CI.


## BULK 12 — 25 décembre 2026

Reprise de ac985aba sur work/naxa-tv. Douze jobs validés sur cinq campagnes GitHub Actions distinctes. Dernière révision de recette 1fb58fd7. Aucun déploiement. Migration 20261225001100_tv_review.sql appliquée uniquement sur PostgreSQL éphémère des runners. Supabase dédié demeure exclu.

| Révision | Preuve et limites |
|---|---|
| 823785b1 | [Android, deux jobs](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51698184818) · [archive debug](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51698184818/artifacts/17814456170). Douze tests instrumentés sur API 35 et retour à la connexion après remplacement APK. Duel Afrique/Cameroun avec un joueur Compose et un second client de test, deux identités temporaires, PostgREST via adb reverse, cinq tours réels de 20 s, dix réponses, scores croisés et cinq corrections. Le transport injectable de recette ne qualifie pas la connexion HTTPS de production. |
| 1492bf71 | [Web et régie, sept jobs](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51698259057). Deux sessions Chromium avec connexion simulée et requêtes de duel relayées à PostgREST, sans avance de l’horloge. Révélation des réponses après clôture seulement. Trois pistes audio négociées via TURN local, coupure individuelle, reprise et retrait, sans contenu sonore ni mesure de qualité audio. Régie My NAXA réservée au Régisseur. |
| e9de2735 | [PostgreSQL et enregistreur](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697475114). Correction personnelle, absence de réponse et refus aux tiers. Option --quarantine-hours de 0 à 24, défaut 24, retrait de licence prioritaire. Zéro entraîne une suppression au prochain contrôle. Seuil testé à 3599 et 3600 secondes. Correction de la comparaison de fichiers pour ignorer uniquement les effets de lecture sur la date d’accès tout en vérifiant identité et empreinte. |
| 32ac0932 | [Installation release isolée](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697033939) · [preuves](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697033939/artifacts/17814185469). Compilation du candidat, signature éphémère vérifiée, installation sans débogage, connexion FR/EN/AR à taille de texte 130 %. Aucune clé commerciale utilisée. APK release non distribué. |
| 1fb58fd7 | [Traçabilité](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51700021298) · [archive TSV](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51700021298/artifacts/17814771024). 41 preuves partielles contre 27 à la BULK 11, dont des acquis désormais référencés. 379 liaisons sur 420 sans preuve indexée. |

Réserves à reprendre

- Justificatifs de diffusion par source, médias privés et catalogue réel.
- Exploitation de la régie, audio sur réseaux distincts et appareils réels, chat hébergé, flux autorisés, validation du délai de conservation.
- Notifications distantes, identité de signature commerciale, distribution et installation sur appareil physique.
- Duel entre deux appareils avec authentification et transport hébergés, extension et relecture des corpus, compétitions et modes restants.
- TalkBack manuel et qualification exhaustive des 207 parcours et 252 interfaces. Les preuves partielles ne certifient pas une liaison complète.


## BULK 13 — 25 décembre 2026

Reprise séquentielle de 21b107ec. Recettes GitHub Actions exclusivement. Aucune base dédiée touchée, aucun déploiement ni changement de facturation. Ne pas certifier le candidat 57d23b0e. Dernière révision ayant obtenu le succès de son workflow ciblé · 555c6304.

1. [Droits et captures, 0c515a5c](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51700636837) · succès. recorder/audit_rights.py compare en lecture seule les entrées du catalogue et les licences avec un dossier privé de fichiers UUID.proof. Les cas de données absentes, altérées, conformes et de lien symbolique sont contrôlés sur pièces synthétiques. Aucune autorisation de chaîne réelle obtenue.
2. [Régie et Web, eb9b5a80](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51700924812) · sept jobs réussis. Trois identités JWT temporaires, appels PostgREST sur runner, refus des spectateurs et révocation effective du Régisseur. Restent exploitation My NAXA, audio sur réseaux terrain, sources autorisées et validation de la rétention.
3. [Transport Web Push, 555c6304](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51701446623) · succès TLS local avec réponses 503, 201 et 410. Aucun envoi fournisseur. Paramètres non disponibles sous les noms TV_CONTACT, TV_VAPID_PUBLIC, TV_VAPID_PRIVATE, TV_KEYSTORE_BASE64, TV_KEY_ALIAS, TV_KEYSTORE_PASSWORD, TV_KEY_PASSWORD dans ce workflow. Noms de signature proposés pour le diagnostic. Ne pas créer une identité de remplacement. Signature commerciale, distribution et réception sur téléphone restent ouvertes.
4. [Première recette deux émulateurs](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51701599268) · compilation et PostgREST réussis, attente ADB expirée avant le duel. [Correctif 02fd4fbf](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51702967681) · initialisation échelonnée des deux appareils préparée. Deux tentatives sans démarrage du runner. Duel Culture générale FR/EN sur deux appareils non validé. Corpus et modes de compétition restants ouverts.
5. [Accessibilité 57d23b0e](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51703318027) · annonces de manche, compteur silencieux et navigation clavier du salon préparés. Sept jobs avec zéro étape exécutée. Objectif 66 configurations Web, 60 précédemment validées. Maintenir le précédent bilan de 41 preuves partielles sur 420 liaisons. TalkBack manuel et preuves complètes sur 207 parcours et 252 interfaces non acquis.

Arrêt et ordre de reprise · GitHub Actions refuse les démarrages pour facturation. Calcul inclus épuisé, réinitialisation indiquée dans sept jours au moment du contrôle. Reprendre le duel 51702967681 puis le Web 51703318027, chacun jusqu’au succès, avant de revoir la matrice. Ne pas relancer les trois premières campagnes sans changement pertinent.
