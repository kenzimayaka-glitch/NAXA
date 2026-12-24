# NAXA TV — Qualification internationale des 42 sources, 23/12/2026

Base : [audit international](AUDIT_SOURCES_INTERNATIONALES_2026-12-23.md), candidat documentaire d13d0371693c025a66f5b3e703fb237cb64fb647. Contrôles réels par GET publics, parsing des réponses et lecture de pages officielles ; pas d'authentification ni dépenses. Le lieu d'exécution ne démontre pas la disponibilité physique au Cameroun. HTTP 200 prouve une réponse, pas un flux lisible, un droit ni une intégration.

## 1. Recensement reproductible
- Broadcast Atlas : GET https://broadcastatlas.com/api/v1/channels/download, 200, gzip 3 651 587 octets, SHA256 66d757e129c40ab25a8b644bb7b5ac86e636519310623f9e23d4b8bc7683b5ca. 53 129 lignes ; 7 738 télévision, 45 362 radio, 22 caméras faune, 5 espace, 2 gouvernement. 886 TV marquées officielles sur 119 pays et 202 radio officielles, total 1 088 sur 129 pays. 6 852 TV non marquées officielles. Cameroun : 12 TV dont 4 marquées officielles (ACN TV, Dream Channel, For You TV, Laura Dave Media TV) et 45 radio non marquées officielles. Marquage du fournisseur uniquement ; contrôler source, titularité et droits.
- IPTV-org : GET https://raw.githubusercontent.com/iptv-org/iptv/gh-pages/index.m3u, blob Git 323aea1aa47137f74afa43ee57a47f5584411735, 10 447 identifiants déjà recensés. Normalisation de iptv_org_id avant @ ; 7 149 identifiants communs uniques. 206 lignes TV Atlas sans correspondance (25 identifiants absents du roster, 181 sans identifiant). Parmi les 886 lignes TV officielles, 884 concordent avec le roster, 2 sans correspondance : Baku.TV, Stingray CMusic. Les 206 nécessitent rapprochement par entité ; aucun ajout arithmétique au total IPTV-org.
- [886 fiches individuelles](recensement/ATLAS_TV_OFFICIELLES_2026-12-23.tsv), source, pays, langue, thèmes, site officiel, concordance, état. Thèmes multiples : général 362, religion 131, actualités 108, musique 82, divertissement 37, éducation 37, culture 26, affaires 18, législatif 18, YouTube 17, lifestyle 10, plein air 10, films 9, voyages 9, documentaire 7, sport 7, public 6, jeunesse 6, humour 5, animation 4, relaxation 4, séries 3, classique 3, automobile 2, cuisine 2, météo 2, science 1. Non additionnables.
- Radio Browser : GET https://de1.api.radio-browser.info/json/stats → 200, 70 580 stations, 89 signalées cassées, 235 codes pays. GET https://de1.api.radio-browser.info/json/stations/bycountrycodeexact/CM?hidebroken=true → 200, 51 lignes. Registres radio recoupables ; aucune station comptée comme TV, ni acquise automatiquement.
- TVmaze : GET https://api.tvmaze.com/schedule?country=CM&date=2026-12-23 → 200, tableau vide. Ne pas simuler le guide Cameroun ; source programme officielle par chaîne ou statut indisponible.
- PeerTube : GET https://peertube2.cpy.re/api/v1/videos/licences → 200, 9 valeurs dont CC BY, CC BY-SA, CC BY-ND, CC NC, domaine public et tous droits réservés. Trier œuvre par œuvre, exclure NC pour exploitation commerciale, ND si transformation/traduction non permise. Wikimedia API siteinfo rightsinfo 200 et CC BY-SA 4.0 comme licence de site ; chaque média exige sa licence propre.

## 2. Contrôle des 42 sources
41/42 URL initiales répondent 200 ; World Athletics 404. Correction et relance : https://www.worldathletics.org/watch/live?__nextLocale=en et https://www.worldathletics.org/news/news/world-athletics-plus-launch-home-fans répondent 200, HTML 1 936 octets chacun (coquille, pas de preuve de lecture). Bilan 42/42 sources avec adresse répondante après repli, sans confondre avec qualification des services. Les pages sans titre (notamment quelques YouTube, Pluto et DistroTV) restent des réponses non concluantes quant au contenu. DistroTV non retenu sans confirmation. Le détail fonctionnel et les droits par source restent tels que documentés dans l'audit initial.

| Source | HTTP initial | URL finale / preuve | Limite immédiate |
|---|---:|---|---|
| Broadcast Atlas | 200 | https://broadcastatlas.com/developers | API & MCP · Broadcast Atlas |
| Radio Browser | 200 | https://api.radio-browser.info/ | Radio Browser API - Overview |
| TVmaze | 200 | Lien initial 404, repli ci-dessus | TV API |
| YouTube Data + IFrame | 200 | https://developers.google.com/youtube/data/getting-started | YouTube Data API Overview  /  Google for Developers |
| AVO TV | 200 | https://www.avo.tv/ | AVO TV - Free TV for Africa |
| Afree TV / Sentech | 200 | Lien initial 404, repli ci-dessus | SENTECH expands Freevision Play as Afree TV launches dedicated branded platform to boost African content reach |
| Plex | 200 | Lien initial 404, repli ci-dessus | Frequently Asked Questions - Free Live TV Streaming on Plex |
| Pluto TV | 200 | https://pluto.tv/intl/ | Réponse seule ; contenu non démontré |
| Rakuten TV | 200 | https://www.enterprise.rakuten.tv/press-release/rakuten-tv-expands-fast-offering-with-sony-pictures/ | FAST Channels with Sony Pictures - Rakuten TV Enterprise |
| Wurl | 200 | Lien initial 404, repli ci-dessus | Global FAST Pass |
| Mometu | 200 | https://mometu.com/news/free-streaming-service-mometu-adds-nolly-africa-hd-channel-to-line-up/ | Nolly Africa HD Channel joins Mometu |
| FreeCast | 200 | Lien initial 404, repli ci-dessus | Nolly Africa HD Joins FreeCast’s Free Channel Lineup - Press Release - FreeCast |
| ScreenHits TV | 200 | Lien initial 404, repli ci-dessus | About AMC |
| TF1+ | 200 | Lien initial 404, repli ci-dessus | TF1+ est désormais disponible en Afrique francophone |
| TV5MONDEplus | 200 | Lien initial 404, repli ci-dessus | Films free streaming and replay |
| Nolly Africa HD / AMC | 200 | Lien initial 404, repli ci-dessus | Products and Services |
| Wano TV | 200 | WANO | Wano TV |
| Uche Nancy TV | 200 | https://www.youtube.com/channel/UCzKrLr1ZD1uds-7c7vaSjVA | Réponse seule ; contenu non démontré |
| TV Azteca Novelas y Series | 200 | https://www.youtube.com/channel/UCq49Dchmdahq2tS9TJCv7XQ | Réponse seule ; contenu non démontré |
| Tlnovelas | 200 | https://www.youtube.com/channel/UCKyU-wd-KY4PMOcOpPQgQcw | Réponse seule ; contenu non démontré |
| GUNDAM Channel INTL | 200 | Lien initial 404, repli ci-dessus | "Mobile Suit Gundam Unicorn Re:0096" is Now Streaming on YouTube! [GUNDAM Channel INTL] |
| Ani-One Asia | 200 | https://www.medialink.com.hk/en/Anione.aspx | Medialink |
| Toei Animation | 200 | https://www.youtube.com/channel/UCQYYekTKCb1y12sas08T6gQ | Réponse seule ; contenu non démontré |
| Pokémon Kids TV | 200 | https://corporate.pokemon.co.jp/en/business/movies/ | Videos｜The Pokémon Company |
| Pocoyo | 200 | https://www.pocoyo.com/episodes | Episodes |
| Blender Open Movies | 200 | https://studio.blender.org/films/ | Films - Blender Studio |
| NASA SVS | 200 | https://science.nasa.gov/svs/ | Scientific Visualization Studio (SVS) - NASA Science |
| NASA+ | 200 | https://www.nasa.gov/ways-to-watch/ | Ways to Watch - NASA |
| Wikimedia Commons | 200 | https://commons.wikimedia.org/wiki/Commons:Reusing_content_outside_Wikimedia/en | Commons:Reusing content outside Wikimedia - Wikimedia Commons |
| Internet Archive | 200 | https://archivesupport.zendesk.com/hc/en-us/articles/360014759692-Rights | Rights – Internet Archive Help Center |
| PeerTube | 200 | https://docs.joinpeertube.org/api-rest-reference/api/video.html | Video - PeerTube REST API |
| FIFA+ sur DAZN | 200 | https://vod.fifa.com/organisation/media-releases/fifa-plus-dazn-global-home-of-football | FIFA+ launches on DAZN: a major step towards the Global Home of Football |
| World Athletics+ | 404 | Lien initial 404, repli ci-dessus | Repli 200 non concluant |
| Jeux olympiques / MMS | 200 | https://www.olympics.com/cio/news/marketing-media-solutions-acquiert-les-droits-medias-des-jeux-olympiques-en-afrique-subsaharienne | Marketing & Media Solutions acquiert les droits médias des Jeux Olympiques en Afrique subsaharienne |
| Africanews | 200 | Lien initial 404, repli ci-dessus | Africanews TV en direct – l’information africaine et internationale en vidéo et VOD |
| France 24 | 200 | https://www.francemediasmonde.com/fr/nos-medias/france-24/ | France 24 - France Médias Monde |
| Al Jazeera English | 200 | Lien initial 404, repli ci-dessus | LIVE - Al Jazeera English |
| ABC News Live | 200 | https://abcnews.com/US/abc-news-live/story?id=65127516 | About ABC News Live - ABC News |
| CBS News 24/7 | 200 | https://www.cbsnews.com/essentials/streaming/ | About CBS News 24/7, the free streaming news network - CBS News |
| SABC+ | 200 | https://www.sabc.co.za/sabc/shows/ | Shows – SABC – Official Website |
| Jamendo | 200 | https://devportal.jamendo.com/api_terms_of_use | API Terms of use |
| DistroTV | 200 | https://distro.tv/ | Réponse seule ; contenu non démontré |

## 3. Contrôles de pages de lecture
- AVO TV : https://player.avo.tv/start ; catalogue et guide réels affichés (Saira Movies TV, YANGA!, TVC Entertainment, SoundCity, Old West TV, Just for Laughs, boxe). Page programme Saira Movies avec direct et reprise ; l'action Watch live a demandé une connexion e-mail dans la session de test. Aucun compte créé, aucun flux validé. Ne pas annoncer que l'ensemble de l'offre est accessible sans inscription.
- Al Jazeera English : https://www.aljazeera.com/video/live ; lecteur officiel embarqué, guide et option audio affichés. Consentement et lecture non démontrés ; aucune interception du flux.
- Blender Spring : page officielle Blender Studio, lecteur YouTube intégré identifié avec titre Spring et durée 7m44, commandes de sous-titres. Lecture vidéo effective non attestée dans cette passe. Registre des licences de chaque œuvre requis avant réutilisation ou traduction.
- Les preuves acquises antérieurement de 3 directs CRTV et d'un replay sur leur site officiel restent conservées. Ne pas transformer en preuve Android ou droits de redistribution. Les qualités vidéo mesurées ne se généralisent pas aux autres sources.

## 4. Qualification et suite
🟢 Recensement API et dédoublonnage au niveau identifiant, 42 contrôles d'adresse, correction/repli 404 ; registre des 886 TV. 🟡 Lecture réelle source par source (hors CRTV déjà lu), accès Cameroun, autorisation de diffusion, intégration native, droits replay/téléchargement/sous-titrage, économie de données. 🟡 Accords FAST destinés au cinéma, novelas, anime et Nollywood ; TF1+ et AVO restent des pistes de contenu, pas des droits de reprise. 🟡 NAXA Translate : spécification enregistrée ; tests non lancés faute de mandat de code. 🔴 Aucun nouveau droit commercial de distribution prouvé ; 0 chaîne intégrée NAXA TV démontrée de bout en bout. Aucun coût, contact contractuel, code ou déploiement. Continuer sans plafond de candidats, vérifier droits et conditions direct/replay/translation, puis quantifier la lecture réelle et le bas débit sur Android.
