# NAXA Edu · Préparation privée du code 22

**Kit de travail inactif.** Le candidat Android 0.7.2 attend encore des preuves métier et le créneau du pilote. Ne déclencher ni fusion ni signature depuis cette branche. Aucune clé privée n’est incluse.

- Source [Audrey 9c113bb1](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/commit/9c113bb14ec4da5bac32604ca3b0a276e73e40ae) · `cm.naxa.campus237` · 0.7.2 (22).
- [Inventaire](source-blobs.json) de 293 fichiers · objet Git `5a70130d7d2f1439250511ec203915ff4704ce22`.
- [Préparation](prepare-input.py) · lecture des objets Git sans compilation. Exécuter depuis le dossier du kit avec Python et l’option `--audrey chemin-du-dépôt` pointant sur une copie contenant la révision intégrale. Le script vérifie le manifeste, les objets Git et le paquet avant tout envoi.
- Paquet zlib de 319580 octets · SHA-256 `22203956f2923452ee124afdba0205d7f8687ba63bd5fac60973724d7ffe7efb`.
- [Diff inactif](edu22.patch.in) · SHA-256 `f79bb23c0179b46fd8ebb9d718c741f0b3a8026c6326a7c9555a2e1772e4d8ca`. Son application et son inversion ont été contrôlées en mémoire, avec validation YAML, Python et du script d’installation. Le destinataire est volontairement incomplet.
- Base du seul fichier `.github/workflows/audrey-edu-android-ui.yml` · objet Git `cad0bedbd893b87712f03505d2c636735d17053d`. Vérifier l’objet et le HEAD à la libération du créneau. Réexaminer toute divergence avec le pilote, sans écraser les autres applications.
- Certificat historique SHA-256 `d3b48bd40262a915c23bd0a2e98df481a1b048000bdb16fae4a733602221dded`. Le workflow conserve les trois étapes protégées de production. Aucun changement de secret ni de droit.
- Référence de mise à niveau 0.7.1 (21) · SHA-256 `0cfdd0fd56e4a6644d39a5dd4a2aed833c5274cde8bece1fb1809d07d4e5ca31`. Enveloppe CMS 18080648200, liée au run 52367889942. Expiration GitHub 2027-01-04T19:32:14Z. Après ce délai, faire contrôler une nouvelle enveloppe des mêmes octets depuis l’archive privée. Ne jamais substituer une reconstruction du code 21.

## Après libération explicite du créneau

Renseigner exclusivement la partie publique d’un destinataire éphémère à la place de `__EDU22_RECIPIENT_HEX__`. Garder la partie privée hors Git et des journaux. Contrôler le diff avant de l’appliquer. Ne jamais appliquer ce fichier sur une branche de signature en cours d’utilisation. Le transfert du paquet nécessite l’identifiant et l’offre de réception du nouveau run. Transférer uniquement l’enveloppe chiffrée. Après vérification de la provenance, conserver les contrôles d’intégration, d’alignement, de certificat, des permissions et de démarrage à froid. Vérifier les installations initiales et les mises à niveau 21 vers 22 sur API 35 et 26, puis restaurer le fichier antérieur et comparer les arbres. Le Honor ne fait pas partie de ce circuit.

Les bancs d’essai pour deux lecteurs et pour PostgreSQL utilisent leurs propres configurations isolées. Ils ne sont pas des habilitations d’établissement, de transport vidéo ni de distribution.

## Complément du 28 décembre · Deux entrées et reprise de session

La préparation concerne la révision Audrey `9c113bb14ec4da5bac32604ca3b0a276e73e40ae` et remplace le kit 07f0a90b. L’APK officiel de référence reste le code 21. Le diff ne s’applique qu’au fichier historique indiqué et doit être réexaminé si la branche principale a évolué. La branche de travail conserve [la photo de bibliothèque](assets/edu_auth_visitor.webp) issue de la génération originale pour Edu, objet Git `87e4d550411f2788a38aff81c1ca18a2b62823c7`. Les trois ressources binaires sont vérifiées par leur identifiant Git lors du transfert.

- [Galerie et reprise](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/52402125046) · [Récupération et contraste](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/52401014352) · [Statut public](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/52401441454).
- Le contrôle de récupération vise le contrat Auth natif. Aucun compte n’a été créé en production. Les courriels, la configuration de redirection et l’accès scolaire hébergé ne sont pas attestés.
- Ne pas déclencher la signature avant attribution du créneau par le pilote et validation des conditions de livraison. Les 22 réserves métier partielles restent ouvertes.
