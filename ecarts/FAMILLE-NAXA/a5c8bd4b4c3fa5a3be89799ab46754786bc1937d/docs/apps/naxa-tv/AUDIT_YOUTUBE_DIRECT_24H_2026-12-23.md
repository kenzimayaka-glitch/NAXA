# NAXA TV — Directs YouTube continus, recensement du 23/12/2026
## Résultat prouvé au niveau catalogue
Source indépendante [Skywall](https://getskywall.app/data/live-on-youtube/) : dépôt ouvert [simpleproducts/live-channels](https://github.com/simpleproducts/live-channels), fichiers docs/index.json, docs/live.json et docs/countries/*.json, instantané source 2026-12-23T22:02:22Z (23 h 02 min 22 s à Douala). Interrogation réelle des fichiers de pays concernés et rapprochement par id de chaîne. Aucun échec de lecture JSON ; pas de lecture Android ni sur téléphone camerounais dans cette passe. Source tierce, pas mesure indépendante d'une continuité absolue. Le catalogue attribue aux chaînes un statut live et une capacité d'intégration à son dernier contrôle, avec date de début du flux. 
- 1 138 entrées catalogue (57 pays), live.json : 544 entrées actives, dont 32 sans ID YouTube (autre plateforme), **512 directs YouTube** distincts avec ID vidéo et chaîne et statut live rapporté.
- **319** des 512 ont un même flux déclaré commencé au moins 24 h avant le dernier contrôle ; 319 ID vidéo et 319 ID chaîne distincts, 46 pays. Critère méthodologique : statut live actuel ET date de début connue et antérieure de >= 24 h, pas une mesure de disponibilité seconde par seconde ni promesse de 24/7 perpétuel. Le reste (193) était live mais sans ancienneté d'au moins 24h ; ne pas additionner avec la mesure historique.
- [Registre des 512 directs](recensement/YOUTUBE_LIVE_2026-12-23.tsv), colonne plus_de_24h_datee filtre les 319, liens directs officiels et date source. Provenance : catalogue Skywall, crédit Simple Products Labs ; seules données factuelles de métadonnées, aucune copie de média. 
- Étude longitudinale [Skywall, 12/10–02/12](https://getskywall.app/data/live-on-youtube/) : 608 entrées suivies, 163 instantanés, 182 en direct dans au moins 95% des observations. [CSV](https://getskywall.app/data/live-on-youtube/skywall-channel-uptime.csv) sous CC BY 4.0 avec attribution Skywall, accès au fichier bloqué par outil web ; le chiffre vient du rapport, pas du téléchargement local. Catégories mixtes, vérification par serveur US, pas preuve CM. Aucun cumul 182 + 319.
 
## Répartition des 319 selon catégories source
| Catégorie | Nombre |
| --- | ---: |
| Actualités | 161 |
| Généralistes (broadcast) | 21 |
| Régionales | 39 |
| Économie | 20 |
| Divertissement | 11 |
| Culture/documentaires | 6 |
| Jeunesse | 3 |
| Sport | 3 |
| Religion | 13 |
| Institutions | 10 |
| Radios vidéo | 31 |
| Caméra | 1 |
| Total flux | 319 |
Les 39 régionales comprennent notamment des stations d'actualités ; les 31 radios et une caméra ne sont pas assimilables à des chaînes TV. Les 3 sports ne garantissent aucune compétition premium. Catégories de source non requalifiées individuellement. 

## Sélection grand public à vérifier en priorité
| Piste | Direct | Ce qui est confirmé / limite |
| --- | --- | --- |
| Telemundo Al Día | [YouTube](https://www.youtube.com/watch?v=Ncgtt4pvn3o) | Éditeur vérifié, divertissement latino, culture et téléréalité ; n'est pas le signal Telemundo linéaire intégral ni une chaîne de novelas. |
| Cartoon Cartoons | [YouTube](https://www.youtube.com/watch?v=fccqawtx-ig) | Éditeur vérifié, marathon dessins animés classiques ; distinct de Cartoon Network intégral. |
| Cartoon Network Türkiye | [YouTube](https://www.youtube.com/watch?v=uPsMXDQg-eU) | Source officielle [WBD](https://www.wbd.com/details-of-broadcaster/turkey) ; flux de dessins animés turc, marathon Teen Titans Go!, non version française. |
| Love Nature | [YouTube](https://www.youtube.com/watch?v=QhahoVG0BfI) | Source officielle [Blue Ant Media](https://blueantmedia.com/canadian-channels/love-nature/), direct documentaire anglophone (Orangutan Jungle School) ; pas le signal payant exact. |
| Show TV | [YouTube](https://www.youtube.com/watch?v=WxeHEn5N1vk) | Généraliste turque [éditeur](https://www.showtv.com.tr), séries et divertissement ; contenu effectif de flux à confirmer. |
| Star TV | [YouTube](https://www.youtube.com/watch?v=82O6yOy_XwE) | Généraliste turque [éditeur](https://www.startv.com.tr) ; chaîne officielle documentée, direct exact à qualifier. |
| Kanal D | [YouTube](https://www.youtube.com/watch?v=xITTBmPRij0) | Généraliste turque, séries ; contenu exact et territoire à vérifier. |
| Distrito Comedia | [YouTube](https://www.youtube.com/watch?v=t8HuqJeu6LE) | [Chaîne officielle](https://www.youtube.com/channel/UCms2rIXwmMvIpDUU69X0PoQ), comédie hispanophone. |
| KBS WORLD TV | [YouTube](https://www.youtube.com/watch?v=OxQQsIvJTTU) | Catalogue source actif ; [KBS](https://english.kbs.co.kr/) renvoie vers chaîne, mais la diffusion YouTube peut être un programme K-pop et non toute la grille câblée. |
| Arirang TV | [YouTube](https://www.youtube.com/watch?v=hvVlyZ5GiE8) | [Éditeur](https://www.youtube.com/channel/UC-PHIZjV-oX8H7zD1cCN2NQ) annonce en continu culture coréenne. |
| Mediacorp Entertainment | [YouTube](https://www.youtube.com/watch?v=tyyYtckP6tM) | [Éditeur vérifié](https://www.youtube.com/channel/UCQrvzGHFkNkVBlqqe46kuYQ) ; podcast vidéo/entretiens en continu, pas un flux des séries TV intégral. |
| PBS KIDS | [YouTube](https://www.youtube.com/watch?v=z2EWnolxa90) | Jeunesse anglophone selon registre. |
| National Geographic | [YouTube](https://www.youtube.com/watch?v=5Z5z9s-A7Vk) | Direct thématique/événement documentaire selon sources, pas signal National Geographic payant complet. |
| Animal Planet | [YouTube](https://www.youtube.com/watch?v=roqY-OJAbN8) | Type documentaire nature ; contenu exact à confirmer. |
| Food Network | [YouTube](https://www.youtube.com/watch?v=ND6X32iwAys) | [Éditeur](https://www.foodnetwork.com/site/about-foodnetwork-com) : contenus culinaires numériques, pas signal complet câble. |
| Alkass ; A Spor | [Alkass](https://www.youtube.com/watch?v=y-l3DJDv540) ; [A Spor](https://www.youtube.com/watch?v=fxYtDJahTuM) | Sports arabe/turc ; vérifier si matchs effectifs ou magazines, et droits par rencontre. |
| Channels Television, TVC News, Arise News, NTV Kenya | [Channels](https://www.youtube.com/watch?v=d4zDorDl5UE), [TVC](https://www.youtube.com/watch?v=5qZKM7m1Moc), [Arise](https://www.youtube.com/watch?v=3Yt__A3PDi8), [NTV](https://www.youtube.com/watch?v=7e7oWCy-U8U) | Actualités africaines, ne pas les faire passer pour chaînes Nollywood. |

Pistes hors calcul : [KBS Drama](https://www.youtube.com/@KBSDrama) et [SET Drama](https://www.youtube.com/@SETDRAMA) annoncées en streaming continu par [Doubo, contrôle 23/12 09:02 UTC](https://doubo.tv/en/youtube/). [Peppa Pig](https://www.youtube.com/watch?v=QofVNekJoec) et [WildBrain Kids](https://www.youtube.com/watch?v=wYFwRNxjHCM) titres 24/7 historiques officiels, statut actuel à revérifier. Rechercher [AMCChannels](https://www.youtube.com/channel/UCHvs-WorIs9XvNMw4Jl1O_A) : ses chaînes AMC et Nolly Africa HD existent en linéaire, mais le canal YouTube trouvé est un catalogue/vidéos ; pas preuve de direct H24 YouTube. Masha et Michka, Pokémon et TMS : existence de VOD officielle mais pas preuve de direct continu présent. Ne pas inclure rééditions de films sans provenance et droits.

## Pour NAXA TV
Cette source ouverte est précieuse pour la découverte et un catalogue dynamique : employer ID chaîne + ID de live courant, renouvellement contrôlé, source officielle et statut, cache et quotas, distinction flux arrêté/événement/VOD ; utiliser uniquement l'intégration YouTube officielle permise, sans réhébergement, téléchargement ni publicité superposée. [Règles du lecteur officiel](https://developers.google.com/youtube/terms/required-minimum-functionality) et [politiques](https://developers.google.com/youtube/terms/developer-policies). Un catalogue de liens n'accorde aucun droit audiovisuel, une chaîne active sur serveur US ne prouve pas lecture CM, et le contenu direct d'un éditeur ≠ son canal payant intégral. Vérifier territoire, droits, proxy interdit, âge et publicité des chaînes, lecture et coûts. Le direct YouTube peut s'arrêter ou changer d'ID. Les pages watch directes n'ont pas été lisibles par l'outil web lors du check ; pas de déclaration de lecture réelle individuelle. 
Aucun nouveau flux déclaré intégré, aucune dépense, aucun compte ou contact, aucun code. NAXA reste Android-first, accès authentifié gratuit, et la qualification complète de l'offre demeure en cours.
