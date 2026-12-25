# NAXA · registre de continuité

[**Six applications historiques · reprise du 25 décembre**](SIX.md) · Sources, décisions de signature et réserves actualisées. Les campagnes précédentes restent attribuées à leurs révisions.

[**Dernière qualification CTO du 25 décembre**](CTO.md) · **36 tâches fonctionnelles et d’installation réussies dans 23 exécutions, sur les 25 périmètres.** Les 15 contrôles de distribution sont comptés séparément. Aucun des 25 dossiers ne démontre 90 % du livrable commercial. Les recettes ciblées sont vertes, les produits restent en qualification.

## Historique avant le lot CTO

[**Reprise antérieure et résultats des 25 périmètres**](REPRISE.md)

**25 périmètres couverts par au moins une nouvelle recette ciblée.** 46 tâches réussies dans 31 exécutions métier distinctes. Les contrôles de distribution et les essais antérieurs sont comptés séparément. Les 25 verdicts techniques restent partiels et les 25 mises en service restent bloquées.

[Source partagée d502346d](https://github.com/kenzimayaka-glitch/NAXA/commit/d502346ddcb59368e69020a6be7aee3e429c9ed6) · [14 révisions et correspondance des fichiers](reprise.json) · [987 entrées documentaires](EXIGENCES.md) · [PR nº 2](https://github.com/kenzimayaka-glitch/NAXA/pull/2)

## Historique du premier bouclage


25 décembre 2026 · [PR nº 2](https://github.com/kenzimayaka-glitch/NAXA/pull/2) · [Révision vérifiée d8911184d8](https://github.com/kenzimayaka-glitch/NAXA/commit/d8911184d8a43930794efd7caaeac003fbcfc3cc) · [Contrôle transversal](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326)

**46 tâches ciblées réussies dans 40 exécutions GitHub Actions Jobly.** Les tâches ignorées et les autres tâches en échec dans une même exécution sont exclues du décompte. Les preuves proviennent de plusieurs révisions. Aucun produit ne réunit encore toutes les preuves techniques et commerciales.

Le statut vert des fiches se limite aux scénarios cités. Sur les 25 périmètres, le verdict technique reste partiel et la mise en service reste bloquée. Les essais utilisent des données synthétiques, des émulateurs, des serveurs isolés ou des transports simulés. Aucun débit, envoi à un client, test sur appareil personnel ou déploiement de production.

Le contrôle initial porte sur 45 tâches et 39 exécutions. Le [complément serveur des paiements](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51756758696/job/160002246985) à [473c6ade](https://github.com/kenzimayaka-glitch/NAXA/commit/473c6adeb404c4ee9bb24f643ce1431ec7504c9d) ajoute une tâche et 21 tests. Il ne modifie aucune source Android.

[Détail nominatif des 987 entrées de huit produits](EXIGENCES.md)

## État des réserves

| Réserve | Statut | Acquis et conditions de clôture | Preuve |
|---|:---:|---|---|
| R01 et R02 | Hors passe | Migrations Supabase exclues. Aucun script appliqué et aucun écart de migration dans la comparaison du candidat. | [d8911184](https://github.com/kenzimayaka-glitch/NAXA/commit/d8911184d8a43930794efd7caaeac003fbcfc3cc) · [Actions 51755718326](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326) |
| R03 et R04 | 🟡 | Sur 106 chemins, 75 sont conservés et 31 ont évolué. La présence des déclarations est contrôlée. La parité fonctionnelle exhaustive reste ouverte. | [d8911184](https://github.com/kenzimayaka-glitch/NAXA/commit/d8911184d8a43930794efd7caaeac003fbcfc3cc) · [Actions 51755718326](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326) |
| R05 | 🟢 | Les deux reprises NAXA+ sont documentées. Les 254 succès sont historiques et cumulés. | [d8acb4f0](https://github.com/kenzimayaka-glitch/NAXA/commit/d8acb4f00b0e3f325be1d9c5d9738a60b51e227f) · [Actions 51697115347](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697115347) |
| R06 | 🟡 | 34 reprises documentées sur 35, soit 535 succès sur 536 en cumul sur plusieurs révisions. WideMeet reste bloqué pendant l’enregistrement Firebase, avant réception et ouverture. | [9df53c6b](https://github.com/kenzimayaka-glitch/NAXA/commit/9df53c6bf5327900f68e2179a65931a406d016c0) · [Actions 51752567547](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51752567547) |
| R07 | 🟡 | Deux sessions Web sur environnement isolé. Devis et clôture uniques, refus, révocation et rejeu réussis. Les deux téléphones ensemble restent à éprouver. | [37587d7f](https://github.com/kenzimayaka-glitch/NAXA/commit/37587d7fa70db582a98cd281a32177addd2d1ed7) · [Actions 51751271795](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51751271795) |
| R08 | 🟡 | Vigil en préversion sur trois largeurs. Le domaine de production et le Worker restent à valider. | [04f5f293](https://github.com/kenzimayaka-glitch/NAXA/commit/04f5f293e0a71361b252edef62cd081b7f684dff) · [Actions 51750489732](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51750489732) |
| R09 | 🔴 | Cibles Cloudflare de la console, Edu, SUITE et Kultiva non rapprochées lors du contrôle. KIOSKO dispose d’un projet sans domaine canonique confirmé. | [5be79e29](https://github.com/kenzimayaka-glitch/NAXA/commit/5be79e295e4514622272bf22763f74ecc9a882ab) · [Actions 51749992788](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51749992788) |
| R10 | 🟡 | Les 101 fichiers sont présents, dont 81 identiques et 20 ayant évolué. Les contrôles techniques ciblés ont réussi. La couverture métier et les conditions de distribution restent ouvertes. | [d8911184](https://github.com/kenzimayaka-glitch/NAXA/commit/d8911184d8a43930794efd7caaeac003fbcfc3cc) · [Actions 51755718326](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326) |
| R11 | 🔴 | Sans fusion de cette révision dans main, aucune recette après fusion n’est attribuable à ce candidat. | [PR nº 2](https://github.com/kenzimayaka-glitch/NAXA/pull/2) |

Sur les 482 parcours de BTP, Collect, Finance et Logistics, les quatre registres font état de 71 parcours partiels et de 411 à prouver. Aucun parcours complet n’est certifié sur tous les environnements. Les 88 interfaces partielles sur 800 restent à vérifier avec les références visuelles.

Le [second contrôle KIOSKO](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51750291749) et [les APK de recette](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51745299399) ne donnent aucune autorisation de publication. Les cinq projets autonomes restent sur leurs branches. Les 51 fichiers explicitement liés à une recette ont le même contenu sur le candidat contrôlé. Cette vérification ne vaut pas une nouvelle exécution de toutes les suites. Le [registre des sources](revisions.json) détaille les 14 révisions de travail et les tâches retenues.

## Fiches de continuité

| Périmètre | Technique | Commercial | Dernier contrôle ciblé | Prochaine vérification autonome |
|---|:---:|:---:|---|---|
| [01 · NAXA+](01-naxa-plus.md) | 🟡 | 🔴 | Drive · contrôle avant téléchargement | Rapprocher les 194 vues Android et Web par rôle, dont support et photos |
| [02 · BOOTIK](02-bootik.md) | 🟡 | 🔴 | Réception partielle et retour client | Suivre BC, BA, BL et BR ensemble jusqu’à la signature, au QR, à l’impression et à la relecture |
| [03 · LOYABLE](03-loyable.md) | 🟡 | 🔴 | Restauration des archives | Clôturer chaque critère C01 à C12 avec ses pièces |
| [04 · NAXA Services](04-services.md) | 🟡 | 🔴 | Affectation des interventions | Vérifier les 37 critères actifs par activité et destination. Conserver les 6 retraits dans le registre historique |
| [05 · ZIPPLE](05-zipple.md) | 🟡 | 🔴 | Liaison avec GrillaD | Enchaîner QR de table, commande, cuisine, addition fractionnée et reçu |
| [06 · GrillaD](06-grillad.md) | 🟡 | 🔴 | Annulation après perte de réponse | Clôturer les exigences C01 à C03, dont intrants, pertes, primes et objectifs |
| [07 · NAXA Paiement](07-paiement.md) | 🟡 | 🔴 | Affectation et consentement | Rapprocher les deux preuves en présence d’un retard, d’un doublon ou d’un montant différent |
| [08 · Services · Bénéficiaire](08-beneficiaire.md) | 🟡 | 🔴 | Réexamen et changement de bénéficiaire | Terminer l’inscription et le contrôle des permissions révocables |
| [09 · My NAXA](09-my-naxa.md) | 🟡 | 🔴 | Indicateurs GrillaD et WideMeet | Tester les affectations interapplications, l’essai de 72 h et les rappels |
| [10 · Console centrale](10-console.md) | 🟡 | 🔴 | Second facteur et récupération | Vérifier le journal d’audit et l’invalidation distante de l’ancienne session |
| [11 · KIOSKO](11-kiosko.md) | 🟡 | 🔴 | Accès agent et changement de site | Enchaîner saisie autorisée, reçu PDF, clôture et reprise intersites |
| [12 · NAXA 360](12-naxa360.md) | 🟡 | 🔴 | Objectif modifié en cours de période | Contrôler les cinq destinations pour chaque rôle et les bornes de toutes les périodes |
| [13 · NAXA RH](13-rh.md) | 🟡 | 🔴 | Réception Jobly et ERP côté RH | Établir la couverture des 60 modules et 16 campagnes |
| [14 · AGRICOLTE · Kultiva](14-agricolte.md) | 🟡 | 🔴 | Rapprochement marché et finance | Terminer Kultiva V09 à V15 et le contrôle des écritures marché et finance |
| [15 · SUITE by Naxa](15-suite.md) | 🟡 | 🔴 | Folio, caisse, départ et ménage | Qualifier les séjours complets, le folio, les règles de taxe et la clôture de caisse |
| [16 · Vigil by Naxa](16-vigil.md) | 🟡 | 🔴 | Contrôle de la console réunie | Achever rondes hors ligne, refus entre sites et chaîne de rapports P1 |
| [17 · NAXA Edu](17-edu.md) | 🟡 | 🔴 | Admission et reçu Minesecpay | Rapprocher deux établissements et le dossier d’un parent multi-enfants |
| [18 · COTIZ](18-cotiz.md) | 🟡 | 🔴 | DRAW B2-16.01 et B2-16.02 | Clôturer DRAW B2-16.01 et B2-16.02 avec contrôle des droits du groupe et publication unique du procès-verbal |
| [19 · WideMeet](19-widemeet.md) | 🟡 | 🔴 | Présence et messages | Achever WM09, appels, partage, reprise et consentement audio |
| [20 · NAXA BTP](20-btp.md) | 🟡 | 🔴 | Stock et écarts de comptage | Documenter les 113 parcours, dont 18 partiels selon la continuité sectorielle |
| [21 · NAXA Collect](21-collect.md) | 🟡 | 🔴 | Retrait du consentement | Documenter les 99 parcours, dont 19 partiels |
| [22 · NAXA Finance](22-finance.md) | 🟡 | 🔴 | Pointage avant lettrage | Documenter les 128 parcours, dont 16 partiels |
| [23 · NAXA Logistics](23-logistics.md) | 🟡 | 🔴 | Remplacement de véhicule | Documenter les 142 parcours, dont 18 partiels |
| [24 · NAXA TV](24-tv.md) | 🟡 | 🔴 | Catalogue et droits | Rattacher les preuves aux 207 parcours |
| [25 · NAXA.CM](25-portail.md) | 🟡 | 🔴 | Navigation en trois langues | Rapprocher les trois versions, leurs liens, l’assistance et les mesures mobiles |

[Campagne précédente et registre Android](../REPRISE_35_JOBLY.md)
