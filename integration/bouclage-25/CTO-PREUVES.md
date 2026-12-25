# Contrôles du candidat et limites

[Tableau de pilotage](CTO.md) · Un identifiant de tâche répété signale une preuve commune à plusieurs produits. Les résultats de contrôle ne constituent pas une autorisation de diffusion.

## [01 · NAXA+](01-naxa-plus.md)

**Commerce et paiements** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** 194 vues · seuil 175. 67 vues avec trace au moins partielle et 127 sans trace dans le précédent relevé. Ce dénominateur mesure les écrans.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Livraison · reprise de la confirmation | 9/9 sur les routes du serveur avec authentification et RPC simulés. Après partage, une lecture interrompue renvoie 202. La relecture confirme la réservation sans second débit logique. Reçus incohérents refusés. | [4e2f860a](https://github.com/kenzimayaka-glitch/NAXA/commit/4e2f860a5df6175c92b2da0035b55598d63a8de8) · [Actions 160054085622](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772839990/job/160054085622) | Pas de débit opérateur ni de lecture hébergée. |
| 🟢 DSF · export XLSX | 6/6 sur les routes avec données synthétiques, 61 annexes au régime Normal et 17 au SMT. Quatre totaux par format, réouverture du classeur, refus des dossiers périmés et retrait des droits après lecture. | [6278c395](https://github.com/kenzimayaka-glitch/NAXA/commit/6278c395488f16ad3833347eeec54478febfb9d7) · [Actions 160057031570](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773740760/job/160057031570) | 95 correspondances directes encore sans données dans le premier jeu Normal. Aucun dépôt ni visa DGI. |
| 🟢 DSF · 95 correspondances du régime Normal | 2/2 sur Node et contrôle TypeScript strict. Les 95 cellules liées sont vérifiées avec des montants distincts positifs, négatifs ou nuls. Les anomalies de formule et de cache sont détectées. | [be1fdbdc](https://github.com/kenzimayaka-glitch/NAXA/commit/be1fdbdc36991975d79923e41c2e1ca52abd65be) · [Actions 160057744733](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773964225/job/160057744733) | Le premier jeu incomplet est complété. La validation sur les pièces habilitées et le dépôt DGI restent ouverts. |

**Prochaine validation** · Vérifier les annexes sur les pièces autorisées et rapprocher sur appareils le reçu de livraison avec la caisse Express.

## [02 · BOOTIK](02-bootik.md)

**Commerce et paiements** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** Périmètre complet à dénombrer. Les contrôles disponibles ne suffisent pas pour calculer un taux de livraison.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Bons · contrôle chronologique | 2/2 sur JVM. Signataire manquant ou date de signature antérieure à l’émission refusés avant remise du bon. | [eda5757a](https://github.com/kenzimayaka-glitch/NAXA/commit/eda5757a213a6a67b042f807ca5adca5295c8cd2) · [Actions 160053543785](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772674174/job/160053543785) | L’impression physique et la synchronisation entre sites restent ouvertes. |
| 🟢 BC, BA, BL et BR · PDF et QR | 4/4 sur émulateur Android 15 hors ligne. Les dates absentes ou antérieures à l’émission interrompent l’export. Chaque QR est décodé. La réouverture restitue le même rendu signé. | [8546fb1a](https://github.com/kenzimayaka-glitch/NAXA/commit/8546fb1aed0244ddad5742801149b1167d960d6e) · [Actions 160054931053](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773091459/job/160054931053) | Signatures synthétiques. L’imprimante physique et la vérification publique restent à éprouver. |

**Distribution** · bootik · Compilation Release · [8546fb1a](https://github.com/kenzimayaka-glitch/NAXA/commit/8546fb1aed0244ddad5742801149b1167d960d6e) · [Actions 160055454928](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773252933/job/160055454928). Sans signature commerciale.

**Prochaine validation** · Vérifier la reprise au second site et l’avoir d’un refus partiel.

## [03 · LOYABLE](03-loyable.md)

**Commerce et paiements** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** 12 critères C01 à C12 · seuil 11. Les deux clients Web ne certifient pas la parité Android.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Archive locative | 2/2 sur JVM. Montants XAF entiers et identités de pièces contrôlés avant lecture de l’archive. | [eda5757a](https://github.com/kenzimayaka-glitch/NAXA/commit/eda5757a213a6a67b042f807ca5adca5295c8cd2) · [Actions 160053544207](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772674174/job/160053544207) | Aucune restauration Google ni réactivation du QR sur abonnement réel. |
| 🟢 LOYABLE et Services · devis après coupure | Deux sessions Chromium et SQL N6 jetable. Pour deux unités à 5 000 FCFA, accusé d’un autre dossier refusé, décision interrompue puis rejouée. Un devis et une approbation persistés. Mission masquée après révocation. | [a7331426](https://github.com/kenzimayaka-glitch/NAXA/commit/a73314262390886e1834da779e1f75eb563e7d8c) · [Actions 160055671807](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773319596/job/160055671807) | Transport commandé par la recette. Hébergement et appareils Android à qualifier. |

**Distribution** · loyable · Compilation Release · [8546fb1a](https://github.com/kenzimayaka-glitch/NAXA/commit/8546fb1aed0244ddad5742801149b1167d960d6e) · [Actions 160055455012](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773252933/job/160055455012). Sans signature commerciale.

**Prochaine validation** · Comparer quittance et paiement sur deux clients Android après réabonnement.

## [04 · NAXA Services](04-services.md)

**Commerce et paiements** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** 37 critères actifs · seuil 34. 14 à rejouer ou rapprocher, 9 partiels, 14 externes au relevé de départ. Les 6 retraits sont exclus.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Session hors ligne | 2/2 sur JVM. Une preuve sans version attendue ou des identifiants vides, ambigus ou répétés ne permettent plus de rétablir le périmètre. | [eda5757a](https://github.com/kenzimayaka-glitch/NAXA/commit/eda5757a213a6a67b042f807ca5adca5295c8cd2) · [Actions 160053544180](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772674174/job/160053544180) | 37 critères actifs à rattacher au candidat. Six retraits exclus. |
| 🟢 Services et LOYABLE · rattachement de la mission | La même preuve à deux clients vérifie les bornes du devis, le rattachement de l’accusé et la révocation après une livraison doublée dans chaque sens. | [a7331426](https://github.com/kenzimayaka-glitch/NAXA/commit/a73314262390886e1834da779e1f75eb563e7d8c) · [Actions 160055671807](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773319596/job/160055671807) | Un seul parcours partagé. Aucun second succès ajouté au décompte. |

**Distribution** · naxa-services · Compilation Release · [8546fb1a](https://github.com/kenzimayaka-glitch/NAXA/commit/8546fb1aed0244ddad5742801149b1167d960d6e) · [Actions 160055455089](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773252933/job/160055455089). Sans signature commerciale.

**Prochaine validation** · Vérifier la remise, la caisse et la perte des droits sur les deux appareils Android.

## [05 · ZIPPLE](05-zipple.md)

**Commerce et paiements** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** 179 scénarios historiques · seuil 162. Les 222 recettes d’interface forment une autre liste. Les deux séries ne sont pas additionnées.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Pièces de caisse | 2/2 sur JVM. Taille, type annoncé et en-tête des pièces contrôlés avant traitement. | [eda5757a](https://github.com/kenzimayaka-glitch/NAXA/commit/eda5757a213a6a67b042f807ca5adca5295c8cd2) · [Actions 160053544257](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772674174/job/160053544257) | La lecture de l’en-tête ne valide pas le contenu complet du fichier. |

**Distribution** · zipple · Compilation Release · [8546fb1a](https://github.com/kenzimayaka-glitch/NAXA/commit/8546fb1aed0244ddad5742801149b1167d960d6e) · [Actions 160055454708](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773252933/job/160055454708). Sans signature commerciale.

**Prochaine validation** · Reprendre une commande depuis le QR de table et comparer le reçu après partage de l’addition.

## [06 · GrillaD](06-grillad.md)

**Commerce et paiements** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** Périmètre complet à dénombrer. Les contrôles disponibles ne suffisent pas pour calculer un taux de livraison.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Reprise des lots hors ligne | 2/2 sur JVM. La file reste intacte si l’accusé vise un autre événement ou si les compteurs du lot divergent. | [eda5757a](https://github.com/kenzimayaka-glitch/NAXA/commit/eda5757a213a6a67b042f807ca5adca5295c8cd2) · [Actions 160053544167](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772674174/job/160053544167) | L’inventaire entre GrillaD et ZIPPLE et la restauration Google restent ouverts. |

**Distribution** · grillad · Compilation Release · [8546fb1a](https://github.com/kenzimayaka-glitch/NAXA/commit/8546fb1aed0244ddad5742801149b1167d960d6e) · [Actions 160055454959](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773252933/job/160055454959). Sans signature commerciale.

**Prochaine validation** · Reprendre les deux inventaires après annulation d’une commande liée.

## [07 · NAXA Paiement](07-paiement.md)

**Commerce et paiements** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** Périmètre complet à dénombrer. Les contrôles disponibles ne suffisent pas pour calculer un taux de livraison.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Trois variantes du compagnon | 9/9 sur JVM. Id de l’événement et reçu cohérent exigés. États incomplets ou réponses croisées refusés. | [19c2c4b9](https://github.com/kenzimayaka-glitch/NAXA/commit/19c2c4b9f321024de3c0cba498128d537b485927) · [Actions 160052762696](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772432601/job/160052762696) | Aucun SMS opérateur ni mouvement réel. |

**Distribution** · naxa-paiement-professional · APK non signé · [8546fb1a](https://github.com/kenzimayaka-glitch/NAXA/commit/8546fb1aed0244ddad5742801149b1167d960d6e) · [Actions 160055172743](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773159088/job/160055172743) / naxa-paiement-admin · APK non signé · [8546fb1a](https://github.com/kenzimayaka-glitch/NAXA/commit/8546fb1aed0244ddad5742801149b1167d960d6e) · [Actions 160055172768](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773159088/job/160055172768) / naxa-paiement-standard · APK non signé · [8546fb1a](https://github.com/kenzimayaka-glitch/NAXA/commit/8546fb1aed0244ddad5742801149b1167d960d6e) · [Actions 160055172774](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773159088/job/160055172774). Sans signature commerciale.

**Prochaine validation** · Comparer retard et doublon avec consentement sur les appareils payeur et bénéficiaire.

## [08 · Services · Bénéficiaire](08-beneficiaire.md)

**Commerce et paiements** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** Périmètre complet à dénombrer. Les contrôles disponibles ne suffisent pas pour calculer un taux de livraison.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Retrait du consentement | 3/3 sur JVM. Changement de compte, canal ou appareil pendant la capture, coupure et fragments absents. | [19c2c4b9](https://github.com/kenzimayaka-glitch/NAXA/commit/19c2c4b9f321024de3c0cba498128d537b485927) · [Actions 160052763066](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772432601/job/160052763066) | La révocation sur appareil et le transport réel restent à prouver. |

**Distribution** · services-beneficiaire · APK non signé · [8546fb1a](https://github.com/kenzimayaka-glitch/NAXA/commit/8546fb1aed0244ddad5742801149b1167d960d6e) · [Actions 160055172716](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773159088/job/160055172716). Sans signature commerciale.

**Prochaine validation** · Vérifier le retrait d’autorisation pendant une attente et la relecture après reconnexion.

## [09 · My NAXA](09-my-naxa.md)

**CTO et intégration** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** Périmètre complet à dénombrer. Les contrôles disponibles ne suffisent pas pour calculer un taux de livraison.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Abonnements et commissions | 15/15 sur Node, dont quatre contrôles ajoutés. Une référence partagée est écartée sur toutes les lignes. Cinq produits distincts testés. Revoir une première activation ne génère aucune commission de renouvellement. | [649cd9d9](https://github.com/kenzimayaka-glitch/NAXA/commit/649cd9d9839086da346a92091ba391ba3ac8b0af) · [Actions 160054010647](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772816019/job/160054010647) | Traitement de rapprochement en lecture sur données fictives. Aucune écriture dans la comptabilité. |
| 🟢 Rappels avant et après l’échéance | 13/13 sur Node. Les rappels de H48 et H72 sont revalidés au moment de la remise. Paiement, blocage ou changement de destinataire les suppriment. Deux connexions SQLite, cinq produits et cinq clés uniques après réouverture. | [8b8b018d](https://github.com/kenzimayaka-glitch/NAXA/commit/8b8b018d546b7ad31629d99717f3ff6d78b0f753) · [Actions 160055753011](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773343882/job/160055753011) | Horloge et comptes synthétiques. Aucun envoi ni ordonnanceur de production. |

**Prochaine validation** · Relier chaque droit à l’écriture et à son bénéficiaire sur une instance habilitée.

## [10 · Console centrale](10-console.md)

**CTO et intégration** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** Périmètre complet à dénombrer. Les contrôles disponibles ne suffisent pas pour calculer un taux de livraison.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Récupération ZIPPLE | Tests du client et parcours Chromium. Refus d’un acquittement portant un autre identifiant. Retour à la connexion sans conserver la demande. | [649cd9d9](https://github.com/kenzimayaka-glitch/NAXA/commit/649cd9d9839086da346a92091ba391ba3ac8b0af) · [Actions 160054010306](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772816019/job/160054010306) | La disparition de la file ne prouve pas la révocation des anciennes sessions. |
| 🟢 Indicateurs GrillaD et WideMeet | Chromium sur l’écran de diagnostic. L’affichage est limité au produit sélectionné et écarté en sortie de page, changement de session ou retrait des droits. | [8b8b018d](https://github.com/kenzimayaka-glitch/NAXA/commit/8b8b018d546b7ad31629d99717f3ff6d78b0f753) · [Actions 160055753011](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773343882/job/160055753011) | Transport de test. Les habilitations des comptes réels restent à qualifier. |
| 🟢 Assistance WideMeet | La réponse tardive d’un autre opérateur et la réponse visant un autre ticket sont refusées. Le retrait du rôle ferme le panneau. | [bdd0a666](https://github.com/kenzimayaka-glitch/NAXA/commit/bdd0a666926764e64c7c77109e96fe6d6003f180) · [Actions 160054325776](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772913412/job/160054325776) | Composant isolé, hors session réelle. |

**Prochaine validation** · Vérifier le journal et la révocation sur une instance autorisée.

## [11 · KIOSKO](11-kiosko.md)

**CTO et intégration** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** Périmètre complet à dénombrer. Les contrôles disponibles ne suffisent pas pour calculer un taux de livraison.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Clôture et reçu PDF | 7/7 sur Android 15, dont deux nouveaux contrôles. Le changement de site réinitialise la pièce. Une restauration interrompue suspend l’export jusqu’à une relecture cohérente. | [7d1ad45a](https://github.com/kenzimayaka-glitch/NAXA/commit/7d1ad45ae24e0d9227b83f15e2b8baa2736d6946) · [Actions 160052859038](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772461410/job/160052859038) | Port de caisse simulé. Huit critères SMS suspendus et exclus. |

**Distribution** · kiosko · APK non signé · [0c1e601d](https://github.com/kenzimayaka-glitch/NAXA/commit/0c1e601d149955c83e7104c0a11b31a1672efc78) · [Actions 160053035274](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772514751/job/160053035274). Sans signature commerciale.

**Prochaine validation** · Vérifier les mêmes droits et les reçus sur deux sites du service autorisé.

## [12 · NAXA 360](12-naxa360.md)

**Opérations et terrain** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** Périmètre complet à dénombrer. Les contrôles disponibles ne suffisent pas pour calculer un taux de livraison.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Identité et indicateurs | 2/2 sur JavaScript. Une réponse tardive ne remplace plus les indicateurs de la nouvelle session. Les périmètres restent distincts. | [98e5922d](https://github.com/kenzimayaka-glitch/NAXA/commit/98e5922d1fecdcfebcbfe90e690b5240bdfbe885) · [Actions 160053129970](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772542724/job/160053129970) | Pas de données de pilotage hébergées. |

**Prochaine validation** · Rapprocher les cinq destinations et toutes les périodes avec deux profils réels.

## [13 · NAXA RH](13-rh.md)

**Opérations et terrain** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** 60 modules · seuil 54. Les 16 campagnes transversales sont distinctes des modules.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Heures ERP | 1/1 sur adaptateur SQLite isolé. Synthèse des heures par employeur et date après interruption et retrait d’habilitation. | [98e5922d](https://github.com/kenzimayaka-glitch/NAXA/commit/98e5922d1fecdcfebcbfe90e690b5240bdfbe885) · [Actions 160053129671](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772542724/job/160053129671) | Ni paie automatique ni chaîne Jobly vers ERP en production. Les 60 modules et 16 campagnes restent à instruire. |

**Prochaine validation** · Contrôler le message employeur hors séquence et rapprocher le calcul de paie.

## [14 · AGRICOLTE · Kultiva](14-agricolte.md)

**Opérations et terrain** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** 76 exigences Android · seuil 69. CL02 exclut la preuve Web de la validation Android.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Reprise des parcelles | 3/3 Web. Vérification de l’identité et du journal avant chaque échange. Récupération du reçu après perte de réponse sans doubler la première parcelle. | [f8326612](https://github.com/kenzimayaka-glitch/NAXA/commit/f8326612190aae177c1fab674b09aa678a26b065) · [Actions 160054066601](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772834099/job/160054066601) | Stockage et transport simulés. La matrice CL02 attend une preuve Android. |

**Prochaine validation** · Vérifier V09 à V15 sur deux sites, puis contrôler les écritures du marché et de la finance.

## [15 · SUITE by Naxa](15-suite.md)

**Opérations et terrain** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** 38 critères de recette · seuil 35. Référence Hôtellerie du 9 décembre, 22 validations en laboratoire, 7 partielles et 9 à qualifier.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Chambres et QR | 1/1 sur serveur SQLite de laboratoire. Rejet d’une chambre substituée, d’un jeton expiré ou révoqué en cours de lecture. Deux chambres et trois traces après réouverture. | [f8326612](https://github.com/kenzimayaka-glitch/NAXA/commit/f8326612190aae177c1fab674b09aa678a26b065) · [Actions 160054067097](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772834099/job/160054067097) | Aucun QR de production. Les 72 heures ne sont pas simulées. |

**Prochaine validation** · Relier séjour, folio et caisse puis relever H0, H24, H48 et H72 sur les deux téléphones.

## [16 · Vigil by Naxa](16-vigil.md)

**Opérations et terrain** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** Périmètre complet à dénombrer. Les contrôles disponibles ne suffisent pas pour calculer un taux de livraison.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Rondes et reçus | 2/2 Web. Reçus de ronde isolés entre sites, interruption et reprise simulées. | [98e5922d](https://github.com/kenzimayaka-glitch/NAXA/commit/98e5922d1fecdcfebcbfe90e690b5240bdfbe885) · [Actions 160053130058](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772542724/job/160053130058) | Matériel, capteurs et alerte de secours non éprouvés. |

**Prochaine validation** · Déclencher la chaîne P1 en réseau dégradé avec les équipements habilités.

## [17 · NAXA Edu](17-edu.md)

**Opérations et terrain** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** 220 critères de recette · seuil 198. Référence Campus237 du 9 décembre, 86 validations en laboratoire, 56 partielles et 78 à qualifier.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Classe virtuelle et droits | 6/6 Web et serveur isolé. Attente WideMeet, retrait de l’invitation, changement d’identité et indisponibilité sans émission de jeton indu. | [98e5922d](https://github.com/kenzimayaka-glitch/NAXA/commit/98e5922d1fecdcfebcbfe90e690b5240bdfbe885) · [Actions 160053130088](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772542724/job/160053130088) | Les échanges scolaires réels, les paiements et les bulletins restent ouverts. |

**Prochaine validation** · Rapprocher les dossiers multi-enfants de deux établissements et le reçu Minesecpay.

## [18 · COTIZ](18-cotiz.md)

**Opérations et terrain** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** 61 critères B2 · seuil 55. 37 verts et 24 jaunes historiques. Les tests RPC ne certifient pas tout le parcours utilisateur.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 B2-10.08 · ventilation | 2/2 sur Chromium et IndexedDB. Ventilation figée, doublons refusés, brouillon conservé sans identifiant de lot valide. Réouverture d’onglet et deux reprises testées. | [7e04b0e1](https://github.com/kenzimayaka-glitch/NAXA/commit/7e04b0e1bb8bb07363e5dafc65644ec657656348) · [Actions 160054359764](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772923679/job/160054359764) | Transport simulé. Parité Android et autorisations réelles ouvertes. |
| 🟢 B2-X.02 et B2-10.07 · restauration et confirmation | PostgreSQL 17 isolé. 50 tables restaurées dont 21 B1 et 29 B2. Deux transactions concurrentes, un lot et un reçu pour 100 + 200 XAF fictifs. Contrôle indépendant de la première ligne et seconde ligne encore déclarée, accès tiers et doublons refusés. | [1b385f7a](https://github.com/kenzimayaka-glitch/NAXA/commit/1b385f7a347006d5f4399439ec4351c6f1f34fc4) · [Actions 160055329885](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773212982/job/160055329885) | Contrôles partiels de B2-10.02, 11.02, 12.01, 13.01, 20.02, 20.04 et X.01. Aucun hébergement, mouvement réel ou visa du groupe. |

**Prochaine validation** · Vérifier la chaîne DRAW, la contestation, les deux SMS volontaires et le procès-verbal du groupe.

## [19 · WideMeet](19-widemeet.md)

**CTO et intégration** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** Périmètre complet à dénombrer. Les contrôles disponibles ne suffisent pas pour calculer un taux de livraison.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Compte rendu publié et assistance | Dans Chromium, génération et relecture de deux PDF de quatre pages en français et anglais. Douze entrées invalides rejetées. Session remplacée et réponse d’un autre ticket isolées. | [bdd0a666](https://github.com/kenzimayaka-glitch/NAXA/commit/bdd0a666926764e64c7c77109e96fe6d6003f180) · [Actions 160054325776](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772913412/job/160054325776) | Le panneau d’assistance est monté isolément avec le transport média désactivé pour la recette. FCM et appels réels non prouvés. |
| 🟢 Stockage Android interrompu | 2/2 sur Android 15 après correction. Le premier essai a révélé une erreur d’écriture non signalée. Échec du flux et stockage plein sont désormais propagés. Réouverture page par page en français puis en anglais et contrôle de révocation avant écriture. | [4fc3e53c](https://github.com/kenzimayaka-glitch/NAXA/commit/4fc3e53c6af397eb5922a11bd9028fae6648c7d4) · [Actions 160054931470](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773091648/job/160054931470) | Fournisseur d’erreur simulé et documents de test. Aucune révocation d’une copie locale déjà exportée. |

**Distribution** · widemeet · APK non signé · [4fc3e53c](https://github.com/kenzimayaka-glitch/NAXA/commit/4fc3e53c6af397eb5922a11bd9028fae6648c7d4) · [Actions 160054978784](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773104740/job/160054978784). Sans signature commerciale.

**Prochaine validation** · Qualifier l’envoi FCM avec le rôle requis, la réception Android et l’ouverture de la salle.

## [20 · NAXA BTP](20-btp.md)

**Métiers et médias** · [Continuité sectorielle](https://github.com/kenzimayaka-glitch/NAXA/blob/8977a692871d62eb47b0c444683a52308ce6c07c/docs/apps/naxa-btp/CONTINUITE_NAXA_BTP.md) · [8977a692](https://github.com/kenzimayaka-glitch/NAXA/commit/8977a692871d62eb47b0c444683a52308ce6c07c) · [Tableau CTO](CTO.md)

**90 % non démontrés.** 113 parcours · seuil 102. 18 partiels, 95 insuffisamment qualifiés. Aucun parcours intégralement certifié.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 P046 · rapprochement du bon | 5 tests JVM et un parcours tactile Android 15 avec journal PostgreSQL isolé. Bon de 30 kg à 120 XAF, valorisation de 3 600 XAF. Quantité divergente refusée. | [58f38189](https://github.com/kenzimayaka-glitch/NAXA/commit/58f38189c023a710ecfbe7fc74fc3c225579d984) · [Actions 160053213788](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772567791/job/160053213788) | Le justificatif local ne crédite pas le destinataire. Le défaut interagents P046 reste rouge. |
| 🟢 R13 · installation sans réseau | L’archive issue de la recette a été rapprochée de son empreinte et de son certificat de débogage. Installation sur Android 15, ouverture et annulation du formulaire, arrêt forcé et réouverture hors connexion. | [a6dbfd21](https://github.com/kenzimayaka-glitch/NAXA/commit/a6dbfd214104bb0e7458f083cdb039dc4eaf6752) · [Actions 160056470993](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773568045/job/160056470993) | APK de démonstration. Signature commerciale et mise à niveau sans perte à prouver. |

**Distribution** · naxa-btp · APK non signé · [58f38189](https://github.com/kenzimayaka-glitch/NAXA/commit/58f38189c023a710ecfbe7fc74fc3c225579d984) · [Actions 160055172771](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773159088/job/160055172771). Sans signature commerciale.

[Archive Android de démonstration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772567791/artifacts/17843451910) · [Preuves R13](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773568045/artifacts/17843597791). Certificat de débogage uniquement.

**Prochaine validation** · Rejouer le visa de réception à deux comptes et vérifier le crédit de stock unique chez le destinataire.

## [21 · NAXA Collect](21-collect.md)

**Métiers et médias** · [Continuité sectorielle](https://github.com/kenzimayaka-glitch/NAXA/blob/657ba118a6b98a085bb47dcd1940ae8ea878021c/docs/apps/naxa-collect/CONTINUITE_ET_CONTRE_AUDIT_NAXA_COLLECT.md) · [657ba118](https://github.com/kenzimayaka-glitch/NAXA/commit/657ba118a6b98a085bb47dcd1940ae8ea878021c) · [Tableau CTO](CTO.md)

**90 % non démontrés.** 99 parcours · seuil 90. 20 partiels, 79 insuffisamment qualifiés. Aucun parcours intégralement certifié.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 P061 · comptage | 5 tests JVM et un parcours tactile Android 15 avec journal PostgreSQL isolé. Décompte de 5 000 XAF, refus d’un écart et d’un doublon présenté dans un autre ordre. | [60347a3d](https://github.com/kenzimayaka-glitch/NAXA/commit/60347a3d400035a9130c1abacebf5ac8d45c37af) · [Actions 160054510726](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772959878/job/160054510726) | La pièce locale ne vaut ni remise de fonds ni paiement. |
| 🟢 R13 · installation sans réseau | L’archive issue de la recette a été rapprochée de son empreinte et de son certificat de débogage. Installation sur Android 15, ouverture et annulation du formulaire, arrêt forcé et réouverture hors connexion. | [a6dbfd21](https://github.com/kenzimayaka-glitch/NAXA/commit/a6dbfd214104bb0e7458f083cdb039dc4eaf6752) · [Actions 160056471035](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773568045/job/160056471035) | APK de démonstration. Signature commerciale et mise à niveau sans perte à prouver. |

**Distribution** · naxa-collect · APK non signé · [60347a3d](https://github.com/kenzimayaka-glitch/NAXA/commit/60347a3d400035a9130c1abacebf5ac8d45c37af) · [Actions 160055172778](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773159088/job/160055172778). Sans signature commerciale.

[Archive Android de démonstration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772959878/artifacts/17844255252) · [Preuves R13](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773568045/artifacts/17842979493). Certificat de débogage uniquement.

**Prochaine validation** · Confronter la remise à deux, le retrait du consentement et la preuve opérateur.

## [22 · NAXA Finance](22-finance.md)

**Métiers et médias** · [Continuité sectorielle](https://github.com/kenzimayaka-glitch/NAXA/blob/b7bdfe55ed82aad7d5a1c9738dc272732bb1a39d/docs/apps/naxa-finance/CONTRE_AUDIT_ET_CONTINUITE_NAXA_FINANCE.md) · [b7bdfe55](https://github.com/kenzimayaka-glitch/NAXA/commit/b7bdfe55ed82aad7d5a1c9738dc272732bb1a39d) · [Tableau CTO](CTO.md)

**90 % non démontrés.** 128 parcours · seuil 116. 16 partiels, 112 insuffisamment qualifiés. Aucun parcours intégralement certifié.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 P028, P030, P052 · justificatif | 5 tests JVM et un parcours tactile Android 15 avec journal PostgreSQL isolé. Rapprochement fictif de 1 500 XAF, refus de date ou montant divergent et suivi du litige. | [088c5865](https://github.com/kenzimayaka-glitch/NAXA/commit/088c5865ff7bab4076d5425cefc0f28a8e6556c9) · [Actions 160053233096](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772573421/job/160053233096) | Pas d’écriture comptable validée ni de visa fiscal. |
| 🟢 R13 · installation sans réseau | L’archive issue de la recette a été rapprochée de son empreinte et de son certificat de débogage. Installation sur Android 15, ouverture et annulation du formulaire, arrêt forcé et réouverture hors connexion. | [a6dbfd21](https://github.com/kenzimayaka-glitch/NAXA/commit/a6dbfd214104bb0e7458f083cdb039dc4eaf6752) · [Actions 160056470979](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773568045/job/160056470979) | APK de démonstration. Signature commerciale et mise à niveau sans perte à prouver. |

**Distribution** · naxa-finance · APK non signé · [088c5865](https://github.com/kenzimayaka-glitch/NAXA/commit/088c5865ff7bab4076d5425cefc0f28a8e6556c9) · [Actions 160055172550](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773159088/job/160055172550). Sans signature commerciale.

[Archive Android de démonstration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772573421/artifacts/17842589049) · [Preuves R13](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773568045/artifacts/17843733880). Certificat de débogage uniquement.

**Prochaine validation** · Contrôler séparation saisie et approbation, lettrage, dépassement et états de clôture.

## [23 · NAXA Logistics](23-logistics.md)

**Métiers et médias** · [Continuité sectorielle](https://github.com/kenzimayaka-glitch/NAXA/blob/6c1c62d4aad8664e972e45af0df4a87dbd148a34/docs/apps/naxa-logistics/CONTINUITE_NAXA_LOGISTICS.md) · [6c1c62d4](https://github.com/kenzimayaka-glitch/NAXA/commit/6c1c62d4aad8664e972e45af0df4a87dbd148a34) · [Tableau CTO](CTO.md)

**90 % non démontrés.** 142 parcours · seuil 128. 20 partiels, 122 insuffisamment qualifiés. Aucun parcours intégralement certifié.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 P132 · bagages | 5 tests JVM et un parcours tactile Android 15 avec journal PostgreSQL isolé. Bagage de 18 kg lié au siège 23. Refus du siège 22, du groupe libéré et du départ retiré. | [98a01e78](https://github.com/kenzimayaka-glitch/NAXA/commit/98a01e7875a40b74aa0b672343b6167ee7fb79d4) · [Actions 160053241438](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772576232/job/160053241438) | Le justificatif ne délivre pas de billet. P136 reprend une preuve antérieure. |
| 🟢 R13 · installation sans réseau | L’archive issue de la recette a été rapprochée de son empreinte et de son certificat de débogage. Installation sur Android 15, ouverture et annulation du formulaire, arrêt forcé et réouverture hors connexion. | [a6dbfd21](https://github.com/kenzimayaka-glitch/NAXA/commit/a6dbfd214104bb0e7458f083cdb039dc4eaf6752) · [Actions 160056470615](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773568045/job/160056470615) | APK de démonstration. Signature commerciale et mise à niveau sans perte à prouver. |

**Distribution** · naxa-logistics · APK non signé · [98a01e78](https://github.com/kenzimayaka-glitch/NAXA/commit/98a01e7875a40b74aa0b672343b6167ee7fb79d4) · [Actions 160055172813](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773159088/job/160055172813). Sans signature commerciale.

[Archive Android de démonstration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772576232/artifacts/17842464416) · [Preuves R13](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773568045/artifacts/17842913892). Certificat de débogage uniquement.

**Prochaine validation** · Vérifier réservation concurrente, expiration, QR à usage unique et remboursement.

## [24 · NAXA TV](24-tv.md)

**Métiers et médias** · [Continuité sectorielle](https://github.com/kenzimayaka-glitch/NAXA/blob/31fb9fc3901bcab9c2a488f60fe154caff18282d/docs/apps/naxa-tv/CONTINUITE_NAXA_TV.md) · [31fb9fc3](https://github.com/kenzimayaka-glitch/NAXA/commit/31fb9fc3901bcab9c2a488f60fe154caff18282d) · [Tableau CTO](CTO.md)

**90 % non démontrés.** 207 parcours · seuil 187. 80 partiels, 127 insuffisamment qualifiés. Aucun parcours intégralement certifié.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 P024, P025, P027 · guide et rappels | 19 contrôles de catalogue et essais Chromium français, anglais et arabe. Report et retrait, réponse 409, ancien titre masqué, renouvellement et session révoquée. Couverture partielle de P006, P078, P079 et P140. | [f9cd39a5](https://github.com/kenzimayaka-glitch/NAXA/commit/f9cd39a58276d3e6dbbefb0791610c18554b51a5) · [Actions 160055258735](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773188301/job/160055258735) | API simulée, sans validation de licence, activation de contenu adulte, ni diffusion réelle. |

**Prochaine validation** · Associer chaque source aux droits gratuits et vérifier le direct avec trois invités autorisés.

## [25 · NAXA.CM](25-portail.md)

**CTO et intégration** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** Périmètre complet à dénombrer. Les contrôles disponibles ne suffisent pas pour calculer un taux de livraison.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Vitrine V2 en trois langues | 12 combinaisons Chromium. Français, anglais, arabe de droite à gauche à 320, 390, 768 et 1 366 px. 15 fiches, 20 images et quatre filtres par combinaison, liens conformes au catalogue, pause et mouvement réduit. | [20b1306b](https://github.com/kenzimayaka-glitch/NAXA/commit/20b1306bf415a1d1117e8f1363e36ce3edbe155b) · [Actions 160054783911](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773049510/job/160054783911) | Les cibles distantes n’ont pas été sollicitées. Performances physiques, droits médias, huit visas et retour Cloudflare restent ouverts. |

**Prochaine validation** · Mesurer les trois versions sur mobile, vérifier le support distant et les manifestes signés.

