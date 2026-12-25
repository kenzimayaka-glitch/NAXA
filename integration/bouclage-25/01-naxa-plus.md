# 01 · NAXA+

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

## Reprise des six applications du 25 décembre

[Registre des six](SIX.md) · [Continuité de référence](../NAXA/docs/CONTINUITE_IA_NAXA.md) · [Complément](../NAXA/docs/RESERVES_ANDROID_20261221.md)

🟢 **Acquis historiques.** Les 268 contrôles du 21 décembre restent acquis sur leur candidat. Le 24 décembre, la campagne Alpha 4 sur Pixel 8 a réussi 32 scénarios. Le code 1 signé et la révision 2 du code 8 ont des statuts différents. La révision 2 du code 8 a passé 237 tests unitaires Release sur c4bc0fa9.

🟢 **Complément vérifié.** Ticket Express contrôle à nouveau les droits et les fenêtres de 5 et 10 minutes après interruption. Deux validations concurrentes d’un même encaissement simulé produisent une écriture, un retrait de stock et un reçu stable. PostgreSQL jetable, MTN et Orange simulés. Les deux scripts SQL restent des brouillons.

[Ticket Express](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51779179281/job/160074346244)

🟡 **À terminer.** Invitations chez le destinataire et règlement réel avec reçu, parité des vues et rôles, génération Gemini, restauration Google, annexes et dépôt DSF. Le test physique Alpha 4 ne couvre pas le candidat modifié.

🔴 **Distribution.** L’empreinte du certificat officiel du code 1 concorde avec la référence du code 8. La révision 2 du code 8 (APK non signé 25c9a49f…) a remplacé la première livraison (c4fb5de3…). Écarter le premier kit. Les changements Jobly ultérieurs nécessitent un nouveau candidat signé et une preuve de mise à niveau. [Justificatif de signature](../NAXA/.codex/naxa-cloud/RELEASE-8.md#L15).

---

Les constats suivants décrivent les campagnes antérieures. Les compléments ci-dessus prévalent pour les points réexaminés.

## Qualification CTO du 25 décembre

**Commerce et paiements** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** 194 vues · seuil 175. 67 vues avec trace au moins partielle et 127 sans trace dans le précédent relevé. Ce dénominateur mesure les écrans.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Livraison · reprise de la confirmation | 9/9 sur les routes du serveur avec authentification et RPC simulés. Après partage, une lecture interrompue renvoie 202. La relecture confirme la réservation sans second débit logique. Reçus incohérents refusés. | [4e2f860a](https://github.com/kenzimayaka-glitch/NAXA/commit/4e2f860a5df6175c92b2da0035b55598d63a8de8) · [Actions 160054085622](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772839990/job/160054085622) | Pas de débit opérateur ni de lecture hébergée. |
| 🟢 DSF · export XLSX | 6/6 sur les routes avec données synthétiques, 61 annexes au régime Normal et 17 au SMT. Quatre totaux par format, réouverture du classeur, refus des dossiers périmés et retrait des droits après lecture. | [6278c395](https://github.com/kenzimayaka-glitch/NAXA/commit/6278c395488f16ad3833347eeec54478febfb9d7) · [Actions 160057031570](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773740760/job/160057031570) | 95 correspondances directes encore sans données dans le premier jeu Normal. Aucun dépôt ni visa DGI. |
| 🟢 DSF · 95 correspondances du régime Normal | 2/2 sur Node et contrôle TypeScript strict. Les 95 cellules liées sont vérifiées avec des montants distincts positifs, négatifs ou nuls. Les anomalies de formule et de cache sont détectées. | [be1fdbdc](https://github.com/kenzimayaka-glitch/NAXA/commit/be1fdbdc36991975d79923e41c2e1ca52abd65be) · [Actions 160057744733](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51773964225/job/160057744733) | Le premier jeu incomplet est complété. La validation sur les pièces habilitées et le dépôt DGI restent ouverts. |

**Prochaine validation** · Vérifier les annexes sur les pièces autorisées et rapprocher sur appareils le reçu de livraison avec la caisse Express.

### Derniers contrôles transversaux

- 🟢 [Origine Supabase NAXA+](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774466444/job/160059322834) · Métadonnées accessibles, HTTP 200 et état actif confirmé. Authentification du pilote et accès aux données métier à vérifier.
- 🔴 [Comptes pilotes](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774466444/job/160059323002) · Paramètres incomplets pour NAXA+, GrillaD, LOYABLE et les deux profils Services. Cette vérification par groupe ne dénombre pas les comptes existants.
- 🟢 [Références Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774569540/job/160059638798) · Contrôle collectif réussi pour les 19 identités attendues et la validité du certificat de transfert. Aucune preuve de mise à niveau du nouveau code ne s’en déduit.

## Historique et réserves antérieures

[Registre visuel des 194 vues NAXA+](visuel-01.csv) · [Révisions, empreintes des archives et mesures Android](visuel-01.json)

## Reprise du 25 décembre · contrôles complémentaires

[Source retenue d502346d](https://github.com/kenzimayaka-glitch/NAXA/commit/d502346ddcb59368e69020a6be7aee3e429c9ed6) · [Registre des preuves](REPRISE.md) · [Parcours restant à qualifier](#conditions-restant-à-remplir)

| Contrôle réussi | Source et tâche GitHub Actions | Limite de la preuve |
|---|---|---|
| 🟢 25/25 Node.js avec stockage simulé, horodatage distinct de retransmission, récupération de l’historique, suppression des doubles crédits et rejet des SMS composés. | [db61c58f](https://github.com/kenzimayaka-glitch/NAXA/commit/db61c58f994b9b90e5a612d53fd4abb5923c94ba) · [Tâche 160028764175](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51765002187/job/160028764175) | Le rapprochement opérateur et la livraison réelle ne sont pas testés. |
| 🟢 8/8 sous Node et PostgreSQL jetable. Routes NAXA+, fonction de rapprochement et déclencheur d’arrivée du référentiel. Crédit puis débit, débit puis crédit, quatre relectures concurrentes du reçu unique en attente de caisse, excès de délai de 25 h, erreur de montant, correction, ambiguïté, troncature et expiration partenaire. | [237a42e6](https://github.com/kenzimayaka-glitch/NAXA/commit/237a42e6d82f336211e50b9c75299406c8566d52) · [Tâche 160030797635](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51765637750/job/160030797635) | Schéma de laboratoire. Authentification et appels de déclaration simulés. Pas de validation de la base hébergée, des fenêtres courtes ou de la caisse réelle. |
| 🟢 Contrôle de non-régression de la PR nº 2. Les 25 tests de lecture et de rapprochement passent après ajout du fichier GrillaD au dossier extrait par GitHub Actions. Les messages recomposés et les dates impossibles restent refusés. | [e937e585](https://github.com/kenzimayaka-glitch/NAXA/commit/e937e585f5f29706dda96652fb766137af34c816) · [Tâche 160037006316](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51767556049/job/160037006316) | Reprise du même jeu de tests. Ces résultats de la PR ne sont pas 25 scénarios métier supplémentaires. Aucun paiement réel. |
| 🟢 Sur Android 15, quatre tests et dix captures de 320 × 640 pixels couvrent huit identifiants, dont les CGU et le ticket Express. [Archive de recette](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51766745386/artifacts/17841621364). | [009c4c8a](https://github.com/kenzimayaka-glitch/NAXA/commit/009c4c8a969ca19412b21ee9169e51a211709103) · [Tâche 160034405081](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51766745386/job/160034405081) | Huit images distinctes. Le chargement, les états hors ligne et les deux images identiques du ticket restent insuffisants pour qualifier la parité ou l’agrandissement. |
| 🟢 Configuration 010 et Sécurité 145 vérifiées sur émulateur Android 15. Le premier contrôle retrouve les préférences locales. Le second exige le titre et l’onglet Sécurité, ce qui écarte la capture obsolète de Paramètres. | [bea4b942](https://github.com/kenzimayaka-glitch/NAXA/commit/bea4b94253f6228f52fe5f7b5de93f464f00c120) · [Tâche 160040804817](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51768746827/job/160040804817) | Interfaces isolées de l’administrateur et du promoteur. La modification des accès et la lecture hébergée ne sont pas testées. |
| 🟢 Le ticket Express 095 conserve la commande de quantité et le total dans quatre configurations Android, 320 × 640 et 420 × 900 à 100 % et 200 %. Le panier passe de 200 à 300 FCFA, puis revient à 200 FCFA. À 320 × 640 et 200 %, le scanner de secours reste accessible après défilement. | [d77cf374](https://github.com/kenzimayaka-glitch/NAXA/commit/d77cf374fa136486467619deaa1e21e8c397115f) · [Tâche 160044615810](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51769939542/job/160044615810) | Essai sur émulateur avec un produit fictif. Aucune image de caméra captée et aucun encaissement réel. |

Le résultat vaut pour le scénario et la révision cités. Les conditions commerciales restent ouvertes.

🟡 [Revue des états Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51767879134/job/160038026622) · La série de 52 cas sous Android 15 a produit 51 captures et 49 empreintes distinctes. Le 010 attend à tort un message réseau pour des préférences locales. Le 145 montre l’image du 142. La série reste exclue du compteur des tâches réussies. La reprise isolée des deux cas a ensuite réussi. Les 015 et 139 montrent le même registre pour deux rôles. Les données hors ligne ne démontrent pas l’action métier.

**Contrôle visuel NAXA+** · 60 vues avec une pièce dans cette série, dont 53 auparavant sans capture liée. En reprenant les pièces antérieures, 67 vues ont une preuve au moins partielle et 127 restent sans capture liée. La parité Android et Web reste ouverte.

🟢 **Ticket 095 corrigé** · Sur le [premier essai à 200 %](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51767879116/job/160038026516), le bouton d’ajout était inaccessible à 320 × 640 pixels. Le candidat [d77cf374](https://github.com/kenzimayaka-glitch/NAXA/commit/d77cf374fa136486467619deaa1e21e8c397115f) affiche l’article avant le compteur, laisse visibles le total et l’encaissement et permet le défilement des options du scanner. [Quatre combinaisons de taille et d’échelle réussies](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51769939542/job/160044615810) · [Cinq images de contrôle](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51769939542/artifacts/17841539360) · [Compilation Release de NAXA+](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51769949197/job/160044646570). Cette compilation s’ajoute à la matrice des 15 variantes. La lecture optique réelle, le paiement et la distribution signée restent ouverts.

## Références de la campagne antérieure

Branche `bulk/qualification-20261225` · [9d4ac613](https://github.com/kenzimayaka-glitch/NAXA/commit/9d4ac613c86f07b5255d2fa71e9a22d60c7d020f) · [Contrôle commun](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326)

## Acquis antérieurs conservés

Ticket Express lié à la vente, au montant entier et à l’identifiant du règlement. QR bloqué si la reprise échoue. Invitation isolée par compte. 33 tests JVM ciblés.

[481f108c · 51744952375](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51744952375)

## Contrôles ciblés

| Exigence | État | Résultat et environnement | Révision et preuve |
|---|:---:|---|---|
| Express · journal de caisse | 🟢 | 8 tests JVM. Panier lié à la vente, au montant et aux lignes. Blocage des quantités décimales, du dépassement et du renvoi incertain après reprise. | [0cc636f2](https://github.com/kenzimayaka-glitch/NAXA/commit/0cc636f27d4b9b6b83a7fb35ea18e0b30df302dd) · [Actions 51753176712](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753176712/job/159990586988) |
| Drive · contrôle avant téléchargement | 🟢 | 6 tests JVM sur transport simulé. Identifiant, taille entière, doublon de version, lecture interrompue et refus du fichier tronqué. | [a1cdd3cc](https://github.com/kenzimayaka-glitch/NAXA/commit/a1cdd3cc862c197e66afa58a91f0ab4bfbbec3ba) · [Actions 51755055878](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755055878/job/159996705763) |
| Paiement · SMS et lecture du reçu | 🟢 | Sur le serveur, le lecteur de SMS rejetait le texte anglais, multipliait 5 000,00 FCFA par 100 et acceptait le 30 février. 21 tests Node.js réussis après correction. Les routes de collecte et de consultation ont été exécutées avec une base simulée. Échec, reprise, doublon, consentement retiré et reçu d’un tiers ont été vérifiés. Aucune transaction réelle. | [473c6ade](https://github.com/kenzimayaka-glitch/NAXA/commit/473c6adeb404c4ee9bb24f643ce1431ec7504c9d) · [Actions 51756758696](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51756758696/job/160002246985) |

## Conditions restant à remplir

| État | Prochain contrôle | Responsable et dépendance |
|:---:|---|---|
| 🟡 | Rapprocher les 194 vues Android et Web par rôle, dont support et photos | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Relier les annexes DSF aux exports et relire chaque total | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Étendre le rapprochement de livraison à la caisse Express et aux fenêtres courtes sur appareils | Équipe produit et recette · candidat intégré et données de test |
| 🔴 | Accepter une invitation signée sur le compte destinataire | Référent Pharmacie et exploitation · accès, matériel ou visa requis |
| 🔴 | Restaurer une sauvegarde Google après réinstallation | Référent Pharmacie et exploitation · accès, matériel ou visa requis |
| 🔴 | Valider la génération Gemini et la preuve de dépôt DGI autorisée | Référent Pharmacie et exploitation · accès, matériel ou visa requis |
| 🔴 | Rapprocher un paiement opérateur et son reçu | Référent Pharmacie et exploitation · accès, matériel ou visa requis |

[Exigences détaillées](EXIGENCES.md) · Les 194 entrées du registre restent ouvertes. Cinq écrans et neuf composants ont une capture isolée. Les 180 autres entrées n’ont aucune capture liée dans ce registre.

Vérifier les parcours modifiés avec les références visuelles, les langues attendues, les deux thèmes, les grands caractères, le lecteur d’écran et le retour natif selon la plateforme.

La distribution exige une version identifiée, la preuve de son origine, la mise à niveau ou le retour arrière et la conservation des données. Aucun accord de publication n’est déduit de ce document.

[Registre des 25 périmètres](README.md) · [Révisions de la reprise](reprise.json) · [Révisions antérieures](revisions.json)
