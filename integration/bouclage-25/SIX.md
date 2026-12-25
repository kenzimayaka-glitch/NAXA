# Six applications historiques · 25 décembre 2026

**Suite du 25 décembre** · [Candidats et preuves Android des cinq applications](CINQ.md) · [Douze rubriques LOYABLE et 37 critères Services](CINQ-DUO.md). Les résultats ci-dessous restent rattachés au rapprochement historique. NAXA+ suit sa propre continuité.

**Décision de livraison — diffusion suspendue pour les six versions courantes.** Trois ressources ont été rétablies à l’identique. Pour LOYABLE, ZIPPLE et GrillaD, les fichiers de continuité détaillés étaient conservés parmi les variantes. Le registre de sélection pointait encore vers des textes plus anciens. La sélection et les trois documents sont mis en cohérence, en conservant les deux états.

## Périmètre du contrôle

Les nombres portent sur les chemins Android sous `src/main` des six références, ressources comprises. Un fichier modifié est comparé à sa révision d’origine, sans annuler les corrections plus récentes. Les scénarios de versions différentes ne sont pas additionnés. Ces chiffres ne mesurent pas un pourcentage de livraison.

| Produit | Origine | Retrouvés | Identiques | Modifiés | Dont Kotlin au départ |
|---|---|---:|---:|---:|---:|
| [NAXA+](01-naxa-plus.md) | 3ec06d4e | 219 | 214 | 5 | 169 |
| [BOOTIK](02-bootik.md) | b9f8639a | 68 | 61 | 7 | 61 |
| [LOYABLE](03-loyable.md) | b5cbc9fe | 89 | 81 | 8 | 58 |
| [NAXA Services](04-services.md) | 67d8fa30 | 52 | 45 | 7 | 44 |
| [ZIPPLE](05-zipple.md) | 18739a91 | 99 | 94 | 5 | 57 |
| [GrillaD](06-grillad.md) | 29acc8e6 | 117 | 112 | 5 | 75 |
| **Total** | | **644** | **607** | **37** | **464** |

Dix fichiers Kotlin ajoutés depuis les versions historiques sont également conservés. Le tableau les exclut du décompte des originaux.

[Inventaire des originaux](six-historique.tsv) · [Écarts et ajouts](six-ecarts.tsv) · [50 correspondances dans 20 exécutions](six-traces.md) · [Références et certificats publics](six-origines.json) · [Révisions et tâches de contrôle](six-preuves.json) · [Comparaison de huit variantes](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51779433414/job/160075174213)

Le [rapprochement des fichiers](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51781241880/job/160080957967) relie les 50 éléments à des tâches réussies dont les révisions contiennent les mêmes fichiers. Il confirme leur présence, sans mesurer les fonctions exercées.

## Signature et accès

Le [contrôle des identités Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51780204942/job/160077653388) rapproche six identifiants, deux empreintes et trois références de coffre. Il refuse les deux cas erronés et les deux certificats Services exclus. Les applications principales et Services Bénéficiaire ont des identités distinctes. Les certificats publics servent à vérifier une signature et ne donnent aucun pouvoir de signature. Aucun certificat de débogage ne remplace un certificat de distribution.

Les vérifications de disponibilité des coffres BOOTIK, ZIPPLE et GrillaD restent reconnues. Aucune clé de distribution n’a été créée ou transférée. Pour un APK signé, le contrôle [verifier-six-identites.py](verifier-six-identites.py) utilise aapt et apksigner et rapproche le paquet et son certificat. La vérification des références historiques est la seule partie exercée ici. Le [contrôle du projet FAMILLE](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774466444/job/160059322913) avait reçu HTTP 403 pour son accès de gestion. L’origine apparaît active sur le compte historique. Les droits de la recette Jobly et les [sessions pilotes](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774466444/job/160059323002) restent à prouver séparément. Les essais ci-dessous sont isolés. Aucun débit, envoi à un client, déploiement ou changement de base hébergée.

Les contrôles de distribution ont assemblé BOOTIK, LOYABLE et ZIPPLE en mode hors ligne ou sans signature. Pour GrillaD et Services, les contrôles portent sur la compilation Release. Les règles de signature existantes restent en place.

## Décisions par application

### NAXA+

[Continuité de référence](../NAXA/docs/CONTINUITE_IA_NAXA.md) · [Complément](../NAXA/docs/RESERVES_ANDROID_20261221.md) · [Fiche détaillée](01-naxa-plus.md)

🟢 **Acquis historiques.** Les 268 contrôles du 21 décembre restent acquis sur leur candidat. Le 24 décembre, la campagne Alpha 4 sur Pixel 8 a réussi 32 scénarios. Le code 1 signé et la révision 2 du code 8 ont des statuts différents. La révision 2 du code 8 a passé 237 tests unitaires Release sur c4bc0fa9.

🟢 **Complément vérifié.** Ticket Express contrôle à nouveau les droits et les fenêtres de 5 et 10 minutes après interruption. Deux validations concurrentes d’un même encaissement simulé produisent une écriture, un retrait de stock et un reçu stable. PostgreSQL jetable, MTN et Orange simulés. Les deux scripts SQL restent des brouillons.

[Ticket Express](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51779179281/job/160074346244)

🟡 **À terminer.** Invitations chez le destinataire et règlement réel avec reçu, parité des vues et rôles, génération Gemini, restauration Google, annexes et dépôt DSF. Le test physique Alpha 4 ne couvre pas le candidat modifié.

🔴 **Distribution.** L’empreinte du certificat officiel du code 1 concorde avec la référence du code 8. La révision 2 du code 8 (APK non signé 25c9a49f…) a remplacé la première livraison (c4fb5de3…). Écarter le premier kit. Les changements Jobly ultérieurs nécessitent un nouveau candidat signé et une preuve de mise à niveau. [Justificatif de signature](../NAXA/.codex/naxa-cloud/RELEASE-8.md#L15).

### BOOTIK

[Continuité de référence](../FAMILLE-NAXA/docs/BOOTIK_CONTINUITE.md) · [Complément](../FAMILLE-NAXA/docs/qualification/BOOTIK_BULK8_CUMUL_20261221.md) · [Fiche détaillée](02-bootik.md) · [Variante 8f731cf7](../../ecarts/FAMILLE-NAXA/8f731cf78895f99a5c7205969e4c0f3ff3f03cd0/docs/BOOTIK_CONTINUITE.md) · [Variante ead8ff46](../../ecarts/FAMILLE-NAXA/ead8ff46f3d8149248ad377e9125ad52b8ecf647/docs/BOOTIK_CONTINUITE.md)

🟢 **Acquis historiques.** L’exécution du 20 décembre atteste 19 tests unitaires, 32 tests locaux sur émulateur et 4 tests Android connectés à un serveur isolé. La preuve des quatre bons et de leur chronologie reste rattachée aux contrôles précédents. Jobly a déjà enregistré un refus d’une unité avec reçu, la consultation du bon et des pièces sur le client isolé.

🟢 **Complément vérifié.** Le refus partiel reprend l’identifiant envoyé. Une seconde saisie sur un reliquat périmé est bloquée. Trois tests JVM et un contrôle PostgreSQL isolé ont validé la règle. Un rejet de 2,5 laisse 4,5. Une commande tierce et un dépassement de 0,000001 sont refusés.

[3 contrôles JVM](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51779130997/job/160074183717) · [Stock PostgreSQL](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51779306207/job/160074767093) · [Assemblage hors ligne](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51779994634/job/160076969146) · [Parcours historique de réception](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51735334437/job/159933552070)

🟡 **À terminer.** Rapprocher l’avoir et le stock entre deux sites hébergés, suivre les quatre bons sur imprimante et scanner, contrôler la caisse après coupure, le retour du sélecteur de pièces et les notifications sur appareil autorisé.

🔴 **Distribution.** Le coffre historique a passé son contrôle. Récupérer la référence BOOTIK_SIGNING_CERT_SHA256 et utiliser le signataire correspondant dans le canal protégé. [Justificatif de signature](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50052622766/job/154302691363).

### LOYABLE

[Continuité de référence](../FAMILLE-NAXA/docs/loyable/LOYABLE_CONTINUITE.md) · [Complément](../FAMILLE-NAXA/docs/loyable/PLAN_CLOTURE_C01_C12_20261224.md) · [Fiche détaillée](03-loyable.md) · [Variante 106a7df4](../../ecarts/FAMILLE-NAXA/106a7df4ce26b155a3e405625566746a0ad55f2e/docs/loyable/LOYABLE_CONTINUITE.md) · [Version précédemment affichée](https://github.com/kenzimayaka-glitch/NAXA/blob/d5b9c8d3d80bebb21ea1376919dff50139a10d95/integration/FAMILLE-NAXA/docs/loyable/LOYABLE_CONTINUITE.md)

🟢 **Acquis historiques.** Le plan du 24 décembre distingue les 166 tests Node et les 44 tests JVM de 31bea6e9 des 13 parcours instrumentés plus anciens. Les preuves Web N6 après interruption restent acquises. Le logo de la famille a été récupéré à l’identique. Le relevé 4c34faab ajoute 11 vérifications Edge et 8 du relais Web. Les parcours propriétaire, locataire et récupération d’une mutation sont déjà documentés sur Jobly.

🟢 **Complément vérifié.** L’application bailleur relit le devis et l’état dans le même PostgreSQL N6 que Services. Un accusé étranger au dossier est écarté. Le devis de 10 000 FCFA est approuvé une seule fois. Les deux APK indépendants ont été exercés sur un même émulateur Android 15.

[7 essais Android N6 communs](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51779083399/job/160074026315) · [Assemblage hors ligne](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51779994634/job/160076968951) · [Parcours natifs historiques](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51734663601/job/159931421819)

🟡 **À terminer.** Clôturer les justificatifs manquants de C01 à C12, dont rappel à 72 h, retrait et réactivation du QR, quittance unique, retrait de l’annonce, restauration Google et essais sur serveurs et comptes autorisés. Voir les limites de la [recette de décembre](../FAMILLE-NAXA/docs/loyable/qualification/RECETTE_4c34faab_20261224.md), dont les tests Android interrompus.

🔴 **Distribution.** L’empreinte du propriétaire concorde avec les deux kits et le lien Android du domaine. Le kit 18bfb900 contient un APK non signé. Le PKCS12 permanent reste requis. [Justificatif de signature](../FAMILLE-NAXA/docs/loyable/LOYABLE_SIGNATURE_ANDROID.md#L19-L23).

### NAXA Services

[Continuité de référence](../FAMILLE-NAXA/docs/naxa-services/NAXA_SERVICES_CONTINUITY_2026-11-21.md) · [Complément](../FAMILLE-NAXA/docs/naxa-services/operations/BULK8_CANDIDAT_CUMULATIF_20261221.md) · [Fiche détaillée](04-services.md)

🟢 **Acquis historiques.** Le socle Android et authentification conserve ses 13 succès. Le redémarrage hors ligne et le refus de l’ancien journal sont attestés le 20 décembre. La grille métier conserve 37 critères actifs après les six retraits. La connexion et la navigation avec session ont un résultat réussi sur le banc Jobly.

🟢 **Complément vérifié.** L’application prestataire bloque les devis hors plafond et contrôle l’accusé de l’envoi. Après approbation dans LOYABLE, Services relit la décision et masque la mission quand la session est révoquée. Essai à deux applications sur un émulateur, serveur N6 jetable.

[7 essais Android N6 communs](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51779083399/job/160074026315) · [Compilation Release](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51779994634/job/160076969347) · [Session et navigation antérieures](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51745757759/job/159966921446)

🟡 **À terminer.** Terminer les preuves par activité sur les 37 critères maintenus, notamment rendez-vous, dossiers, remise, charges, caisse et stock hors ligne. Vérifier la clôture unique avec les profils métier hébergés.

🔴 **Distribution.** Le certificat de novembre signalé exposé figure dans l’approbation du 11 décembre. Le 20 décembre, l’APK interne utilise un autre certificat et porte une interdiction de diffusion. Une décision du propriétaire sur la référence de production est nécessaire. [Justificatif de signature](../FAMILLE-NAXA/docs/naxa-services/operations/qualification-408a4ac9.md#L7-L10).

### ZIPPLE

[Continuité de référence](../FAMILLE-NAXA/docs/apps/zipple/CONTINUITE_ZIPPLE.md) · [Complément](../FAMILLE-NAXA/docs/qualification/ZIPPLE_BULK8_CUMUL_20261221.md) · [Fiche détaillée](05-zipple.md) · [Variante cb992d09](../../ecarts/FAMILLE-NAXA/cb992d092bf81d2997573935c40375f7eb5b4fba/docs/apps/zipple/CONTINUITE_ZIPPLE.md) · [Version précédemment affichée](https://github.com/kenzimayaka-glitch/NAXA/blob/d5b9c8d3d80bebb21ea1376919dff50139a10d95/integration/FAMILLE-NAXA/docs/apps/zipple/CONTINUITE_ZIPPLE.md)

🟢 **Acquis historiques.** Le 19 décembre, 125 contrôles QR ont réussi dans des environnements différents. 87 utilisent un serveur isolé, 24 séparent l’interface et le SQL, 14 simulent les réponses. Les 400 et 600 FCFA relevaient d’un règlement mixte unique. Le client Android a également conservé chaque versement lors d’une recette antérieure.

🟢 **Complément vérifié.** Les deux modèles DSF Normal et SMT manquants ont été récupérés depuis NAXA+. La compilation Release a retrouvé les deux originaux octet pour octet dans le paquet non signé. À table, la passerelle et le SQL ont traité la commande QR de 3 × 500 FCFA, la cuisine, le service puis deux versements de 500 et 1 000 FCFA. Clôture et reçu refusés avant solde. Un seul reçu reste accessible au bon invité. Aucun débit réel.

[Modèles dans le paquet](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51778922453/job/160073511945) · [Addition fractionnée à table](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51780563786/job/160078808499) · [Addition native antérieure](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51732789970/job/159925457597) · [Enrôlement sur installation jetable](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51742025292/job/159954914203)

🟡 **À terminer.** Valider le parcours sur les pilotes hébergés, la cuisine sur appareil et la notification reçue sur appareil, la restauration multisite et le retour de stock avec GrillaD sur réseau réel.

🔴 **Distribution.** Le test de coffre a réussi sur l’ancien compte. La référence ZIPPLE_SIGNING_CERT_SHA256 et le signataire historique restent à raccorder à la distribution. [Justificatif de signature](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50053792526/job/154306706138).

### GrillaD

[Continuité de référence](../FAMILLE-NAXA/docs/grillad/GRILLAD_CONTINUITE.md) · [Complément](../FAMILLE-NAXA/docs/grillad/CONTINUITE_C01_C02_C03_20261224.md) · [Fiche détaillée](06-grillad.md) · [Version précédemment affichée](https://github.com/kenzimayaka-glitch/NAXA/blob/d5b9c8d3d80bebb21ea1376919dff50139a10d95/integration/FAMILLE-NAXA/docs/grillad/GRILLAD_CONTINUITE.md)

🟢 **Acquis historiques.** Les recettes Jobly complètent la continuité C01 à C03 du 24 décembre. Le QR, la navigation et le parcours vendeur, gérant et propriétaire avec déconnexion puis reprise ont déjà passé leurs essais isolés.

🟢 **Complément vérifié.** La lecture de la photo de pointage contrôle l’identité, le site, les droits et la disponibilité de la pièce à l’ouverture et au retour. Trois tests JVM sont passés. La fonction SQL journalise deux lectures autorisées et rejette les quatre cas invalides avec droits simulés. Les deux essais de préconnexion passent en mode avion sur Android 15 sans route par défaut. Les écrans de connexion, de récupération et d’invitation s’ouvrent hors ligne.

[Navigation et QR](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51745452306/job/159965944821) · [Synchronisation](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746824243/job/159970330797) · [3 contrôles JVM](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51779130997/job/160074183396) · [Lecture SQL](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51779390662/job/160075035343) · [Compilation Release](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51779580438/job/160075645092) · [Préconnexion hors ligne et rendu](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51780922813/job/160079948545)

🟡 **À terminer.** Rapprocher les inventaires GrillaD et ZIPPLE après annulation, les intrants, pertes, primes et objectifs. Vérifier la caméra, la restauration Google et les comptes habilités sur les installations prévues. Mesurer la fluidité sur téléphone. Sur émulateur debug, 13 images sur 37 sont saccadées, le 95e centile est de 150 ms et les trois démarrages prennent de 3,65 à 4,06 s.

🔴 **Distribution.** Le contrôle du coffre historique a réussi. Le paquet commercial reste soumis au circuit qualifié, à la référence GRILLAD_SIGNING_CERT_SHA256 et au canal privé. [Justificatif de signature](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/49657523022/job/154293531348).

## Portée de la revue

Le contrôle de rapprochement vérifie la filiation, les travaux parallèles, les fichiers suivis, les 14 références, les 101 fichiers de la première réconciliation et les 106 entrées de revue. Les tâches retenues dans le registre sont identifiées individuellement. Les essais infructueux ont été isolés et ne valent pas réussite. La [simulation des six applications](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51780890288/job/160079843924) a réussi. La fusion et le contrôle sur la version fusionnée sont distincts.

[Portefeuille complet](README.md) · [Campagne précédente](CTO.md)
