# 01 · NAXA+

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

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
| 🟡 | Vérifier le rapprochement des deux parties pour la caisse Express et la livraison sur les mêmes identifiants | Équipe produit et recette · candidat intégré et données de test |
| 🔴 | Accepter une invitation signée sur le compte destinataire | Référent Pharmacie et exploitation · accès, matériel ou visa requis |
| 🔴 | Restaurer une sauvegarde Google après réinstallation | Référent Pharmacie et exploitation · accès, matériel ou visa requis |
| 🔴 | Valider la génération Gemini et la preuve de dépôt DGI autorisée | Référent Pharmacie et exploitation · accès, matériel ou visa requis |
| 🔴 | Rapprocher un paiement opérateur et son reçu | Référent Pharmacie et exploitation · accès, matériel ou visa requis |

[Exigences détaillées](EXIGENCES.md) · Les 194 entrées du registre restent ouvertes. Cinq écrans et neuf composants ont une capture isolée. Les 180 autres entrées n’ont aucune capture liée dans ce registre.

Vérifier les parcours modifiés avec les références visuelles, les langues attendues, les deux thèmes, les grands caractères, le lecteur d’écran et le retour natif selon la plateforme.

La distribution exige une version identifiée, la preuve de son origine, la mise à niveau ou le retour arrière et la conservation des données. Aucun accord de publication n’est déduit de ce document.

[Registre des 25 périmètres](README.md) · [Révisions exactes](revisions.json)
