# NAXA · pilotage de la livraison du 25 décembre 2026

**36 tâches fonctionnelles et d’installation réussies dans 23 exécutions, sur les 25 périmètres.** Les 15 contrôles de distribution sont comptés séparément. Aucun des 25 dossiers ne démontre 90 % du livrable commercial. Les recettes ciblées sont vertes, les produits restent en qualification.

[21 applications et 4 composants](README.md) · [Révisions et empreintes](cto.json) · [Détail des preuves](CTO-PREUVES.md) · [Grilles historiques](EXIGENCES.md) · [PR nº 2](https://github.com/kenzimayaka-glitch/NAXA/pull/2)

Point de départ [5ae72af2](https://github.com/kenzimayaka-glitch/NAXA/commit/5ae72af21cc53c600ab4149d0d4a2d3e0c04cc30) · [contrôle précédent](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51770888067/job/160047723226). Assemblage [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · base de production inchangée [b81c00ab](https://github.com/kenzimayaka-glitch/NAXA/commit/b81c00ab4f039ed3e70e947136c7f29a3cacb6d1). Les cinq produits sectoriels sont conservés sur leurs branches. Aucun changement de droits, déploiement, migration, paiement ou envoi externe. La simulation R10 se trouve dans les contrôles du commit de ce registre. R11 est réservé au commit effectivement fusionné.

## Répartition et règles de décision

| Responsable | Périmètres | Révision |
|---|---|---|
| CTO et intégration | 09 à 11, 19 et 25, cohérence des sources, qualification et assemblage | [8b8b018d](https://github.com/kenzimayaka-glitch/NAXA/commit/8b8b018d546b7ad31629d99717f3ff6d78b0f753) |
| Commerce et paiements | 01 à 08, y compris les deux clients LOYABLE et Services | [be1fdbdc](https://github.com/kenzimayaka-glitch/NAXA/commit/be1fdbdc36991975d79923e41c2e1ca52abd65be) |
| Opérations et terrain | 12 à 18, dont le contrôle SQL COTIZ isolé | [1b385f7a](https://github.com/kenzimayaka-glitch/NAXA/commit/1b385f7a347006d5f4399439ec4351c6f1f34fc4) |
| Métiers et médias | 20 à 24, cinq branches séparées et installation des quatre démonstrations Android | [a6dbfd21](https://github.com/kenzimayaka-glitch/NAXA/commit/a6dbfd214104bb0e7458f083cdb039dc4eaf6752) · [révisions des produits](cto.json) |

Le contrôle de rapprochement vérifie que chaque fichier de l’assemblage relève d’une seule équipe, que les 76 fichiers applicatifs et de recette ont la même empreinte que leur révision testée et que les cinq branches séparées n’ont évolué qu’en documentation depuis leur contrôle. Il relit aussi les 106 chemins de revue et les 101 fichiers historiques. Les 46 tâches de la campagne précédente et les 19 installations historiques restent archivées séparément. Quatre compilations de référence déclenchées avec la matrice de distribution sont exclues du résultat courant.

**Mesure du seuil.** Pour une grille dénombrable, le minimum indiqué est 90 % des unités de cette grille arrondi au supérieur. Les vues, parcours, modules et approbations ne sont pas additionnés. Une preuve de laboratoire reste partielle quand le scénario commercial exige un autre environnement. Sans inventaire exhaustif et pièces du candidat, la part livrable est indéterminée. Une réserve critique bloque la mise en service quel que soit le taux.

## État par application et composant

| Périmètre | Technique | Commercial | Grille et minimum indicatif | Dernier apport vérifié | Prochaine validation |
|---|:---:|:---:|---|---|---|
| [01 · NAXA+](01-naxa-plus.md) | 🟡 | 🔴 | 194 vues · seuil 175 | Livraison · reprise de la confirmation · DSF · export XLSX · DSF · 95 correspondances du régime Normal | Vérifier les annexes sur les pièces autorisées et rapprocher sur appareils le reçu de livraison avec la caisse Express. |
| [02 · BOOTIK](02-bootik.md) | 🟡 | 🔴 | Périmètre complet à dénombrer | Bons · contrôle chronologique · BC, BA, BL et BR · PDF et QR | Vérifier la reprise au second site et l’avoir d’un refus partiel. |
| [03 · LOYABLE](03-loyable.md) | 🟡 | 🔴 | 12 critères C01 à C12 · seuil 11 | Archive locative · LOYABLE et Services · devis après coupure | Comparer quittance et paiement sur deux clients Android après réabonnement. |
| [04 · NAXA Services](04-services.md) | 🟡 | 🔴 | 37 critères actifs · seuil 34 | Session hors ligne · Services et LOYABLE · rattachement de la mission | Vérifier la remise, la caisse et la perte des droits sur les deux appareils Android. |
| [05 · ZIPPLE](05-zipple.md) | 🟡 | 🔴 | 179 scénarios historiques · seuil 162 | Pièces de caisse | Reprendre une commande depuis le QR de table et comparer le reçu après partage de l’addition. |
| [06 · GrillaD](06-grillad.md) | 🟡 | 🔴 | Périmètre complet à dénombrer | Reprise des lots hors ligne | Reprendre les deux inventaires après annulation d’une commande liée. |
| [07 · NAXA Paiement](07-paiement.md) | 🟡 | 🔴 | Périmètre complet à dénombrer | Trois variantes du compagnon | Comparer retard et doublon avec consentement sur les appareils payeur et bénéficiaire. |
| [08 · Services · Bénéficiaire](08-beneficiaire.md) | 🟡 | 🔴 | Périmètre complet à dénombrer | Retrait du consentement | Vérifier le retrait d’autorisation pendant une attente et la relecture après reconnexion. |
| [09 · My NAXA](09-my-naxa.md) | 🟡 | 🔴 | Périmètre complet à dénombrer | Abonnements et commissions · Rappels avant et après l’échéance | Relier chaque droit à l’écriture et à son bénéficiaire sur une instance habilitée. |
| [10 · Console centrale](10-console.md) | 🟡 | 🔴 | Périmètre complet à dénombrer | Récupération ZIPPLE · Indicateurs GrillaD et WideMeet · Assistance WideMeet | Vérifier le journal et la révocation sur une instance autorisée. |
| [11 · KIOSKO](11-kiosko.md) | 🟡 | 🔴 | Périmètre complet à dénombrer | Clôture et reçu PDF | Vérifier les mêmes droits et les reçus sur deux sites du service autorisé. |
| [12 · NAXA 360](12-naxa360.md) | 🟡 | 🔴 | Périmètre complet à dénombrer | Identité et indicateurs | Rapprocher les cinq destinations et toutes les périodes avec deux profils réels. |
| [13 · NAXA RH](13-rh.md) | 🟡 | 🔴 | 60 modules · seuil 54 | Heures ERP | Contrôler le message employeur hors séquence et rapprocher le calcul de paie. |
| [14 · AGRICOLTE · Kultiva](14-agricolte.md) | 🟡 | 🔴 | 76 exigences Android · seuil 69 | Reprise des parcelles | Vérifier V09 à V15 sur deux sites, puis contrôler les écritures du marché et de la finance. |
| [15 · SUITE by Naxa](15-suite.md) | 🟡 | 🔴 | 38 critères de recette · seuil 35 | Chambres et QR | Relier séjour, folio et caisse puis relever H0, H24, H48 et H72 sur les deux téléphones. |
| [16 · Vigil by Naxa](16-vigil.md) | 🟡 | 🔴 | Périmètre complet à dénombrer | Rondes et reçus | Déclencher la chaîne P1 en réseau dégradé avec les équipements habilités. |
| [17 · NAXA Edu](17-edu.md) | 🟡 | 🔴 | 220 critères de recette · seuil 198 | Classe virtuelle et droits | Rapprocher les dossiers multi-enfants de deux établissements et le reçu Minesecpay. |
| [18 · COTIZ](18-cotiz.md) | 🟡 | 🔴 | 61 critères B2 · seuil 55 | B2-10.08 · ventilation · B2-X.02 et B2-10.07 · restauration et confirmation | Vérifier la chaîne DRAW, la contestation, les deux SMS volontaires et le procès-verbal du groupe. |
| [19 · WideMeet](19-widemeet.md) | 🟡 | 🔴 | Périmètre complet à dénombrer | Compte rendu publié et assistance · Stockage Android interrompu | Qualifier l’envoi FCM avec le rôle requis, la réception Android et l’ouverture de la salle. |
| [20 · NAXA BTP](20-btp.md) | 🟡 | 🔴 | 113 parcours · seuil 102 | P046 · rapprochement du bon · R13 · installation sans réseau | Rejouer le visa de réception à deux comptes et vérifier le crédit de stock unique chez le destinataire. |
| [21 · NAXA Collect](21-collect.md) | 🟡 | 🔴 | 99 parcours · seuil 90 | P061 · comptage · R13 · installation sans réseau | Confronter la remise à deux, le retrait du consentement et la preuve opérateur. |
| [22 · NAXA Finance](22-finance.md) | 🟡 | 🔴 | 128 parcours · seuil 116 | P028, P030, P052 · justificatif · R13 · installation sans réseau | Contrôler séparation saisie et approbation, lettrage, dépassement et états de clôture. |
| [23 · NAXA Logistics](23-logistics.md) | 🟡 | 🔴 | 142 parcours · seuil 128 | P132 · bagages · R13 · installation sans réseau | Vérifier réservation concurrente, expiration, QR à usage unique et remboursement. |
| [24 · NAXA TV](24-tv.md) | 🟡 | 🔴 | 207 parcours · seuil 187 | P024, P025, P027 · guide et rappels | Associer chaque source aux droits gratuits et vérifier le direct avec trois invités autorisés. |
| [25 · NAXA.CM](25-portail.md) | 🟡 | 🔴 | Périmètre complet à dénombrer | Vitrine V2 en trois langues | Mesurer les trois versions sur mobile, vérifier le support distant et les manifestes signés. |

## Réserves de diffusion

- **Métiers et médias.** Sur 689 parcours, 154 sont partiels, dont des constats de code seul, et 535 insuffisamment qualifiés. Le seuil par application représente au moins 623 parcours complets répartis selon les cinq grilles. BTP P046 reste bloqué entre deux agents. La valorisation locale ne crédite pas le destinataire.
- **Distribution.** Dix assemblages non signés et cinq compilations Release du code modifié. Les quatre démonstrations installées utilisent des certificats de débogage. Les six identités de signature historiques à confirmer concernent NAXA+, BOOTIK, LOYABLE, Services, ZIPPLE et GrillaD. Aucune rotation de clé.
- **Exploitation.** Derniers blocages connus, sans sondage de production dans cette passe, accès aux deux organisations Supabase, disponibilité de COTIZ, comptes pilotes, configuration des médias Vigil, autorisation FCM WideMeet, paramètres COTIZ et TV. Les preuves de laboratoire ne lèvent pas ces dépendances.
- **Terrain et validation.** Essai SUITE de 72 heures sur deux téléphones, paiements et SMS consentis, restauration Google, matériels, visa fiscal et droits de diffusion selon les produits. Les fiches indiquent les responsables et les contrôles restants.

## Traçabilité

[Exigences et réserves de cette passe](cto-exigences.tsv) · [Détail par tâche](CTO-PREUVES.md) · [Registre antérieur](REPRISE.md) · [Contrôle automatisé](verifier-cto.py)

Le premier essai Android de WideMeet a [échoué sur une erreur de stockage non remontée](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772461482/job/160052862198). Le nouveau contrôle inclut une erreur de vidage du flux. Le [contrôle initial de l’agenda TV](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773098290) a été remplacé par le dernier essai réussi. Les exécutions annulées, ignorées ou en échec sont exclues des décomptes.

Le [premier contrôle de typage DSF](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773850137) omettait les déclarations Next. Le chargement des types du projet a rétabli le contrôle strict sans modifier les accès serveur. La correction du décompte de Collect et celle de la lecture du guide TV figurent dans les continuités sectorielles.
