# Reprise Android du 25 décembre 2026

## Bouclage ciblé du 25 décembre 2026 · GitHub Actions Jobly

**Verdict technique 🟡 partiel. Verdict commercial 🔴 non validé.**

Reprise de [15a3254c](https://github.com/kenzimayaka-glitch/NAXA/commit/15a3254c0d337da80ffff5e4d7fb7b279aa679dc) sur `work/vigil-by-naxa`. Contrôles nouveaux sur données synthétiques et runners isolés. Aucune migration Supabase, publication ni opération réelle. Les résultats ci-dessous remplacent seulement les constats correspondants dans l’historique. Les autres preuves restent attachées à leur version.

| Exigence | État | Résultat vérifié ou contrôle restant | Révision et preuve, ou responsable |
|---|---|---|---|
| Alarmes et escalade interne | 🟢 | Android 14, quatre tests instrumentés dans VerifiedAlarmDeviceTest. L’accusé et la relecture ciblée doivent concorder sur l’alarme, le site et l’organisation. Le changement de site efface l’affichage. Une interruption impose une nouvelle lecture sans deuxième envoi automatique. | [d3334f3c](https://github.com/kenzimayaka-glitch/NAXA/commit/d3334f3cdf7e9cdbf3bf0c3800e3507cafac49f6) · [Actions 51753359272](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753359272/job/159991168767) |
| Rapport multisite | 🟢 | Même campagne. Refus des lignes étrangères ou dupliquées et d’un rapport multisite présenté pour un site unique. | [d3334f3c](https://github.com/kenzimayaka-glitch/NAXA/commit/d3334f3cdf7e9cdbf3bf0c3800e3507cafac49f6) · [Actions 51753359272](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753359272/job/159991168767) |
| Mandat du compte Web | 🟢 | Node 22, quatre tests de requêtes simulées. Contrôle avant et après lecture, interdiction d’une consultation après révocation, validation de l’organisation, du site et de l’identifiant. | [b39bb19b](https://github.com/kenzimayaka-glitch/NAXA/commit/b39bb19b5b7b809ad17efb4796556e18aa812494) · [Actions 51754568197](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51754568197/job/159995075358) |
| Accusé d’escalade Web | 🟢 | Node 22, un test couvrant les divergences d’événement, alarme, acteur, opération, effet physique et un accusé conforme. | [3f0eba88](https://github.com/kenzimayaka-glitch/NAXA/commit/3f0eba889a4a1adfb54d5b5aad093d332dd0daee) · [Actions 51754689707](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51754689707/job/159995474258) |
| Navigation et rendu Web | 🟢 | Chromium isolé. Depuis la connexion synthétique, ouverture de B3.07, escalade interne vérifiée puis relecture interrompue. Sur B3.02, calcul du rapport consolidé et affichage de la commande CSV. Le test intercepte tous les appels hors du serveur local. | [3f0eba88](https://github.com/kenzimayaka-glitch/NAXA/commit/3f0eba889a4a1adfb54d5b5aad093d332dd0daee) · [Actions 51754689674](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51754689674/job/159995474019) |
| Corrections après échecs | 🟢 | [Émulateur](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51752787535) corrigé après ambiguïté de nom dans la donnée de recette Kotlin. Les contrôles [du transport](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51754396099) puis [de la navigation](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51754568202) ont révélé un filtre de site absent et un écran non relié à la racine. Les campagnes ci-dessus vérifient les corrections. | [3f0eba88](https://github.com/kenzimayaka-glitch/NAXA/commit/3f0eba889a4a1adfb54d5b5aad093d332dd0daee) · [Actions 51754689674](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51754689674/job/159995474019) |
| Rondes, réseau et rapports | 🟡 | Les preuves antérieures de ronde restent acquises. Vérifier la reprise après arrêt du processus hors ligne, deux agents dans deux sites et le contenu final de l’export avec les autorisations hébergées. | Exploitation Vigil et QA terrain |
| P1 et secours | 🟡 | La saisie du motif P1 et l’escalade interne n’établissent aucune remise à une astreinte ou aux secours. Mesurer livraison, prise en charge, suppléance et clôture sur la chaîne autorisée. | Responsable de sûreté et astreinte |
| Badges, capteurs et caméra | 🔴 | Vérifier l’équipement habilité, sa révocation, les coupures réseau et la reprise sur appareils physiques. La validation de caméra virtuelle antérieure demeure limitée à son scénario. | Responsable du site et intégrateur matériel |
| Hébergement et distribution | 🔴 | Confirmer les droits de la cible, les options de déploiement des panneaux et la signature du candidat commun. Aucune intervention terrain réalisée. | Exploitation et responsable de livraison |

Les campagnes ciblées ne certifient ni la qualification complète du produit, ni le candidat commun, ni le fonctionnement sur matériel réel. Les contrôles ordinaires des workflows restent prévus pour les modifications ultérieures.

## Historique de qualification


## Correctifs du 25 décembre 2026 · Jobly

**🟡 Rondes manuelles. 🔴 Sortie commerciale non validée.**

- 🟢 [bbfa845f](https://github.com/kenzimayaka-glitch/NAXA/commit/bbfa845f7c387e182e4f884f3425fee6ac66567b), [exécution 51742725922](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51742725922). L’agent voit le prochain point déduit des passages relus par ronde, site et organisation. Les trois nouveaux tests JVM rejettent rupture d’ordre, doublon, mauvais agent ou mauvaise ronde et accusé divergent. La soumission attend la totalité des déclarations, sans certifier de présence physique.
- 🟢 [4fa2ea47](https://github.com/kenzimayaka-glitch/NAXA/commit/4fa2ea471120b085b30ffe7d0fc2b10a5344ced3), [exécution 51743993886](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51743993886). Le troisième onglet Alertes possède une icône dédiée, visible même hors sélection. Les 18 tests instrumentés Android 14 ont abouti. Le nouveau scénario vérifie la sélection, une cible tactile d’au moins 48 dp et la stabilité de sa position.
- 🟡 Vérifier l’usage avec plusieurs agents et sites, la reprise hors ligne, les rapports, le contraste et le focus TalkBack sur appareil physique.
- 🔴 Les panneaux non raccordés, la cible hébergée, le contrôle physique des visiteurs, les alarmes, les passerelles et les capteurs restent à qualifier. Aucune commande terrain n’a été envoyée.

Les constats antérieurs qui suivent restent datés de leurs propres versions. Ce complément remplace uniquement les points repris ci-dessus. Les vérifications ont été exécutées dans GitHub Actions sur le dépôt de Jobly. Aucun changement hébergé ni publication de ce lot.

## Historique avant les correctifs


## Audit contradictoire du 25 décembre 2026

**Vigil by Naxa · work/vigil-by-naxa · 🔴 Sortie commerciale ouverte**

35 modules et 181 destinations. Les 63 entrées annotées comme simples champs dans le prompt sont à distinguer des écrans accessibles et des services actifs. Les flux matériels restent hors du périmètre virtuel.

**Synthèse** · 🟢 2 vérifications ciblées · 🟡 3 points partiels · 🔴 5 écarts ou preuves indispensables manquantes. Les totaux concernent ce tableau uniquement. Les annexes se recoupent et ne donnent pas un pourcentage de réalisation.

[Registre détaillé](https://github.com/kenzimayaka-glitch/NAXA/blob/work/vigil-by-naxa/integration/FAMILLE-NAXA/docs/audit-contradictoire/naxa-security/Registre.md) · [CDC et prompts par section](https://github.com/kenzimayaka-glitch/NAXA/blob/work/vigil-by-naxa/integration/FAMILLE-NAXA/docs/audit-contradictoire/naxa-security/README.md) · [24 références vidéo](https://github.com/kenzimayaka-glitch/NAXA/blob/work/vigil-by-naxa/integration/FAMILLE-NAXA/docs/audit-contradictoire/naxa-security/Videos.md) · [Preuves et composants](https://github.com/kenzimayaka-glitch/NAXA/blob/work/vigil-by-naxa/integration/FAMILLE-NAXA/docs/audit-contradictoire/naxa-security/Preuves.md)

| Statut | Point | Constat | Suite |
|---|---|---|---|
| 🟢 | Navigation et diagnostic | [Actions 51703283057](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51703283057) et [Actions 51727266124](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727266124) confirment retour, restauration et rotation. | Limiter la conclusion aux fonctions déclarées par le système. |
| 🟢 | Métier et caméra | [Actions 51728138637](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51728138637) confirme 137 tests. [Actions 51728138552](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51728138552) confirme QR et flux vide sans écriture. | Conserver les preuves simulées. |
| 🟡 | Visiteur B4.26 | Le scanner web est raccordé sous condition. La lecture locale ne confirme aucune entrée. | Tester expiration, refus intersite, double usage et confirmation du passage par le serveur. |
| 🔴 | Catalogue opérationnel | [SecurityBusinessPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityBusinessPanel.kt#L15) affiche des valeurs non raccordées. Le prompt relève 63 destinations sur 181 limitées au catalogue ou aux champs. | Vérifier le branchement effectif de chaque panneau, ses données et la confirmation persistée. |
| 🔴 | Troisième onglet | [MainActivity](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/MainActivity.kt#L53) applique le même traitement aux cinq icônes initiales. | Distinguer Alertes même hors sélection et vérifier le focus sans déplacer les cibles. |
| 🟡 | Rondes et incidents | Les tests JVM distinguent agent assigné et réviseur, refusent les états périmés et ordonnent les notes. | Qualifier hors ligne, escalade P1 et rapport après intervention. |
| 🔴 | Cible et médias | [Actions 51702298512](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51702298512) signale trois paramètres absents. La session synthétique ne les remplace pas. | Vérifier la cible NAXA de Jobly, l’isolation par application et site, la révocation et le transport média. |
| 🔴 | Terrain | Capteurs, flux, alarme autonome, secours, passerelle EDGE et badges réels non certifiés. | Qualifier par modèle, site et firmware avec un installateur habilité. Aucune commande réelle pendant cet audit. |
| 🟡 | Références visuelles | 24 transpositions documentées. Le visionnage par échantillons ne prouve pas la conformité du rendu. | Comparer sur candidat clair et sombre, petit écran, texte agrandi, TalkBack, mouvement réduit et retour système. |
| 🔴 | Sortie commerciale | Preuves de bout en bout et physiques incomplètes. | Lever les réserves du registre et rattacher les preuves au candidat livré. |

Le vert exige une preuve limitée à l’assertion indiquée. Le jaune signale une réalisation partielle ou une correspondance à vérifier. Le rouge signale un écart observable ou l’absence d’une preuve décisive dans le périmètre consulté. Il ne signifie pas nécessairement qu’aucun développement n’existe.

Inventaire GitHub Actions [Actions 51730643782](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51730643782) sur les sources applicatives de `0180744f020d1e7de630bae8c4386105f7c92e7c`. Relecture des rapports disponibles sans nouvelle recette fonctionnelle, sans appel à une base hébergée ni déploiement. Les preuves historiques restent attachées à leurs candidats. Les vérifications des branches portent sur le module Android actif et les registres. Les parcours web, services, composants partagés et variantes non rattachées ne sont pas tous retracés de bout en bout.

## Historique antérieur à l’audit

Les états et nombres ci-dessous décrivent leurs dates respectives. Utiliser le tableau et les annexes ci-dessus pour la reprise.


### Bilan initial de la BULK 5 avant confrontation

Branche `work/vigil-by-naxa` · [Bilan et preuves](https://github.com/kenzimayaka-glitch/NAXA/blob/work/vigil-by-naxa/integration/FAMILLE-NAXA/docs/continuite-bulk5/naxa-security.md)

**5 points verts · 3 jaunes · 3 rouges.** Vert signifie vérifié sur le périmètre indiqué. Jaune signifie partiellement réalisé ou vérifié. Rouge signifie bloqué ou sans preuve indispensable. Ces décomptes concernent les points suivis ici et ne mesurent pas un pourcentage de réalisation du produit.

| Statut | Point | Acquis ou constat | Suite ou preuve |
|---|---|---|---|
| 🟢 Vert | Android 14 | 23 tests JVM et un scénario instrumenté réussis, sans échec ni test ignoré. | [Rapport GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727266124). |
| 🟢 Vert | Catalogue et retour | Recherche sans accents, restauration et navigation qualifiées lors de la reprise. | [Deux scénarios réussis](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51703283057). |
| 🟢 Vert | Diagnostic Android | GPS, NFC, caméra et Bluetooth LE déclarés par le système, état conservé après rotation. | Acquis pour la détection logicielle. |
| 🟢 Vert | Contrats métier | 137 tests réussis, aucun ignoré. | [Preuve métier](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51728138637). |
| 🟢 Vert | Caméra virtuelle | QR lu, flux vide ignoré, caméra libérée, aucune écriture serveur. | [Deux scénarios Chromium](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51728138552). |
| 🟡 Jaune | Passage visiteur | Composant raccordé au site actif avec activation explicite. | Vérifier la confirmation distante, le refus intersite et les codes expirés ou réutilisés. |
| 🔴 Rouge | Configuration serveur | Trois paramètres absents au dernier [inventaire](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51702298512). | Confirmer la cible NAXA isolée par application et configurer les paramètres listés ci-dessous avant activation. |
| 🔴 Rouge | Équipements | Aucune preuve matérielle issue de la caméra virtuelle. | Tester les capteurs, badges et équipements autorisés sur site. |
| 🟡 Jaune | Rondes et incidents | Les tests de contrats ne couvrent pas toute la chaîne terrain. | Prouver les checkpoints, les alertes et les rapports après coupure réseau. |
| 🟡 Jaune | Interface et accessibilité | Des extraits vidéo ont été consultés. La comparaison reste partielle. | Comparer les variantes du dépôt et du stockage, puis vérifier clair et sombre, petite largeur, texte agrandi et TalkBack. |
| 🔴 Rouge | Validation commerciale | La recette ciblée ne suffit pas pour autoriser la diffusion. | Lever les réserves, documenter les essais physiques et valider le candidat final. |

**Paramètres Vigil** — `SECURITY_MEDIA_ORIGIN`, `SECURITY_PUBLISHABLE_KEY`, `VITE_SECURITY_PUBLISHABLE_KEY`.

## Historique Android — états aux dates indiquées


Branche `work/vigil-by-naxa` issue de `e7de4a7d`. Complément à `docs/naxa-security/NAXA_SECURITY_CONTINUITE_2026-11-22.md`. Les réserves précédentes restent ouvertes.

## Modification et contrôle attendu

Vigil by Naxa conserve les identifiants techniques. Rechercher avec des espaces, ouvrir une fiche puis revenir trois fois. Vérifier la liste filtrée, la liste complète puis Accueil. Contrôler avec TalkBack les annonces de zéro, un et plusieurs résultats. La navigation reste hors connexion aux équipements.

## Preuves

Workflow `android-naxa-security.yml` ajouté à la racine GitHub. Compilation, tests JVM et compilation des tests instrumentés à confirmer. Aucune exécution sur appareil attestée. Extraits du stockage consultés (Cléa, SkillUp, Wueprey). Comparaison vidéo complète en attente.

## BULK 2

Recherche conservée par onglet, palette système et dépendances des tests restaurées. Vérifier Profil, B1.15, rotation et retour.

Le filtre push confirme le déclenchement. Échec initial KSP dans naxa-services. Configuration Gradle à la demande sur les modules ciblés. [Contrôle de configuration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51690511282). Les tests instrumentés doivent encore être exécutés sur appareil ou émulateur.

## BULK 3 — Android 14

[Preuve JVM de la BULK 2](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51691866774) sur 4c30bd38bc16a9683ce0e73245e0ca3acdb13e43 avec 23 tests réussis. Le workflow de branche poursuit avec les tests instrumentés et leur rapport XML. Contrôler le catalogue, la restauration et les équipements virtuels. Les équipements physiques restent à qualifier.

## BULK 4 — 25 décembre 2026

Recherche insensible aux accents, effacement et sortie de la liste vide.

Reprise du candidat 0a503b59ef7fbb2a177773100a1a6a4b3bbb4c94 après le [contrôle Android ciblé](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51698304966). Scénarios instrumentés cumulés précédents 15/15. Les tests de cette passe ciblent Bulk4JourneyTest et la navigation concernée. Ne pas assimiler ces résultats à une qualification en production.
