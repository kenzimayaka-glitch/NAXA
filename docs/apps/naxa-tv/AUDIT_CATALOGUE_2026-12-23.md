# Audit de catalogue NAXA TV — 23 décembre 2026
## Recensement exhaustif d'une source, sans plafond
Source globale [IPTV-org](https://github.com/iptv-org/iptv/blob/gh-pages/index.m3u), blob SHA 323aea1aa47137f74afa43ee57a47f5584411735. Calcul effectué sur le document entier : 11451 lignes EXTINF et 11451 identifiants de flux uniques, 10447 identifiants de chaînes après suppression du suffixe d'édition @, 182 codes pays/territoires de l'ID, aucun ID absent. Aucun plafond appliqué, registre complet en 6 TSV successifs. Les identifiants du fournisseur ne prouvent pas l'identité éditoriale exacte ; chaînes multilingues ou variantes peuvent nécessiter rapprochement. Les TSV contiennent identifiants, titres, catégories et indicateurs techniques de provenance, pas les liens directs non autorisés ; statut candidat par défaut. Liste [Cameroun source](https://github.com/iptv-org/iptv/blob/master/streams/cm.m3u) : 20 entrées, 19 identifiants uniques (2 entrées Kemet TV), source globale 19. Répertoire général IPTV-org affiche plus de 30 000 fiches (dont sans flux) : ne pas confondre.
- 9099 entrées HTTPS, 2338 HTTP, 14 autres protocoles ou URL incompatibles ; 11014 URL à extension HLS, 123 DASH, 314 format indéterminé. 700 entrées déclarent des en-têtes supplémentaires : vérifier accès légitime avant intégration, pas de contournement. 609 marquées géobloquées, 1241 non 24/7. Marqueurs source, pas mesures en direct. Ne pas éliminer une chaîne si un autre flux officiel et autorisé existe. 4489 hôtes distincts.
- Catégories sources, nombre d'entrées (multicatégories donc sommes non exclusives) :
  - General: 2914
  - Undefined: 1375
  - News: 1088
  - Entertainment: 926
  - Religious: 835
  - Music: 772
  - Movies: 767
  - Sports: 547
  - Series: 469
  - Kids: 452
  - Documentary: 238
  - Education: 209
  - Culture: 199
  - Comedy: 184
  - Animation: 177
  - Legislative: 175
  - Lifestyle: 158
  - Classic: 88
  - Business: 80
  - Shop: 79
  - Outdoor: 73
  - Travel: 64
  - Cooking: 61
  - Family: 60
  - Public: 47
  - Auto: 33
  - Science: 23
  - Weather: 19
  - Relax: 14
  - Interactive: 2
- Aucune catégorie NSFW dans cet index ; décision finale NAXA TV familiale sans bouquet adulte, classification d'âge des programmes grand public uniquement.
## Qualification technique sur le site officiel CRTV (navigateur cloud, non situé/qualifié au Cameroun)
| Source | Contrôle exécuté | Résultat |
|---|---|---|
| [CRTV](https://crtv.cm/live/crtv) | Lecteur officiel, sélection 480p, élément vidéo prêt (readyState 4), non en pause, progression 36.13→39.69 s, 854×480 | Lecture échantillon confirmée ; menu Auto/1080p/720p/480p. Débit non mesuré, autorisation intégration absente. |
| [CRTV News](https://crtv.cm/live/crtv-news) | Changement par tuile, 1920×1080, readyState 4, t 5.46→9.33 s, non en pause | Lecture échantillon confirmée ; droits non démontrés. |
| [CRTV Sport](https://crtv.cm/live/crtv-sport) | Changement par tuile, 1920×1080, readyState 4, t 13.53→18.17 s, non en pause | Lecture échantillon confirmée ; menu Auto/1080p uniquement observé. L'index annonçant 360p ne suffit pas à prouver le mode économique officiel. |
| [Catalogue Replay CRTV](https://crtv.cm/replaytv) | Ouverture de la grille, catégories, émissions datées | Catalogue officiel visible. |
| [Cameroon Daylight du 22/12](https://crtv.cm/replaytv/cameroon-daylight-du-mardi-22-dec-2026) | Lecture 1920×1080, readyState 4, non en pause, t 3.40 s, durée 11103.96 s | Replay disponible sur site officiel, pas de droit de téléchargement/réutilisation établi. |
| Cameroon Daylight du 23/12 | Ouverture, message initial Aucune source vidéo, navigation vers 22/12 | État initial non conclusif : le 22/12 s'est chargé après délai, le 23/12 non requalifié. |
Les 3 chaînes directes sont techniquement lues sur leur site officiel ; ces preuves ne démontrent ni droit d'intégration, ni accès depuis Cameroun mobile, ni fonctionnement dans un APK. 0 chaîne qualifiée intégralement à ce stade, 10 447 candidates de cette source, pas un plafond global. Autres diffuseurs à recenser, dont les non présents dans l'index.
## Priorité divertissement : qualification documentaire des candidats
| Candidat | Présence et source officielle | Verdict droits |
|---|---|---|
| AB1 | Index AB1.fr ; [Canal+ Cameroun](https://www.canalplus.com/cm/chaines/ab1) | Bouquet distribué commercialement ; aucun droit NAXA. À négocier ; jamais utiliser un lien communautaire en lieu d'accord. |
| Mangas | Index Mangas.fr ; [Canal+](https://www.canalplus.com/cm/chaines/mangas) | Même statut. |
| Novelas TV | Index NovelasTV.fr ; [Canal+](https://www.canalplus.com/cm/chaines/novelas) | Même statut. |
| Nollywood TV / Epic | [Canal+](https://www.canalplus.com/cm/chaines/nollywood), non trouvés sous ce nom dans index global | Bouquet commercial, demande accord ; pas d'API gratuite présumée. |
| Nolly Africa HD | Index NollyAfrica.uk ; [titulaire AMC](https://www.africanmoviechannel.tv/products-and-services) | FAST gratuit pour spectateurs sur partenaires autorisés ; priorité accord distribution territoire Cameroun. |
| TV5MONDEplus | [Catalogue officiel gratuit](https://www.tv5mondeplus.com/en/films) | VOD gratuite chez l'éditeur, ne pas copier ni intégrer sans conditions validées. |
| Pluto TV Novelas/Anime | Présents comme éditions dans index, [source officielle](https://pluto.tv/us/watch/live-tv/18245/) | Offre étrangère gratuite selon territoire, disponibilité Cameroun non établie ; ne pas contourner. |
| Uche Nancy TV | [Chaîne du créateur](https://www.youtube.com/channel/UCzKrLr1ZD1uds-7c7vaSjVA) | Films Nollywood gratuits chez YouTube, intégration officielle uniquement si autorisée et sans altération; pas de direct linéaire présumé. |
Les 10 priorités publiques initiales CRTV, News, Sport, Afrique Média, CAM10, Africanews, France24, TV5Monde Africa, BBC News Africa, Al Jazeera English restent recensées. Divertissement prioritaire ; qualifier par genre ET territoire. Aucun accès réel à un flux payant ni contournement géographique.
## Bouclage de qualification
Inventaire complet de la source globale traité, pas de sélection arbitraire parmi ses 11 451 entrées. États restants pour chaque candidat : origine officielle et titularité → accord/gratuité/insertion/cast/download/territoire → test lecture réelle et qualité → preuve de consommation → qualification Android/Cameroun. Une chaîne publiée avec pont officiel est distincte d'une chaîne intégrée à NAXA TV. Le recensement ne déclenche ni contact ni coût ni déploiement ; toute autorisation commerciale relève du porteur. Aucun test massif sur CDN tiers non autorisés : respecter limites et conditions, tester les sources admissibles et agréger les preuves. La vérification globale des droits et lecture effective des 10 447 chaînes ne peut pas être proclamée verte sur un inventaire.