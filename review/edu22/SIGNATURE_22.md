# NAXA Edu · Préparation privée du code 22

**Kit de travail inactif.** Le candidat Android 0.7.2 attend encore des preuves métier et le créneau du pilote. Ne déclencher ni fusion ni signature depuis cette branche. Aucune clé privée n’est incluse.

- Source [Audrey fa212c1b](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/commit/fa212c1b9eb35da1c8f72bcb1bb963b4709bb6f4) · `cm.naxa.campus237` · 0.7.2 (22).
- [Inventaire](source-blobs.json) de 285 fichiers · objet Git `9a01197997a4ff75b685ec69ed688576c4e225fe`.
- [Préparation](prepare-input.py) · lecture des objets Git sans compilation. Exécuter depuis le dossier du kit avec Python et l’option `--audrey chemin-du-dépôt` pointant sur une copie contenant la révision intégrale. Le script vérifie le manifeste, les objets Git et le paquet avant tout envoi.
- Paquet zlib de 308162 octets · SHA-256 `8f3f6a64906c3cc93a41ab91eeb7cfa4448bae0b0a75aa92cbadf6cf80e63836`.
- [Diff inactif](edu22.patch.in) · SHA-256 `f0825fd03709335f8cab0f8e1b2a98eb0b5e05e13675e6d91f48b272556a8fb7`. Son application et son inversion ont été contrôlées en mémoire, avec validation YAML, Python et du script d’installation. Le destinataire est volontairement incomplet.
- Base du seul fichier `.github/workflows/audrey-edu-android-ui.yml` · objet Git `cad0bedbd893b87712f03505d2c636735d17053d`. Vérifier l’objet et le HEAD à la libération du créneau. Réexaminer toute divergence avec le pilote, sans écraser les autres applications.
- Certificat historique SHA-256 `d3b48bd40262a915c23bd0a2e98df481a1b048000bdb16fae4a733602221dded`. Le workflow conserve les trois étapes protégées de production. Aucun changement de secret ni de droit.
- Référence de mise à niveau 0.7.1 (21) · SHA-256 `0cfdd0fd56e4a6644d39a5dd4a2aed833c5274cde8bece1fb1809d07d4e5ca31`. Enveloppe CMS 18080648200, liée au run 52367889942. Expiration GitHub 2027-01-04T19:32:14Z. Après ce délai, faire contrôler une nouvelle enveloppe des mêmes octets depuis l’archive privée. Ne jamais substituer une reconstruction du code 21.

## Après libération explicite du créneau

Renseigner exclusivement la partie publique d’un destinataire éphémère à la place de `__EDU22_RECIPIENT_HEX__`. Garder la partie privée hors Git et des journaux. Contrôler le diff avant de l’appliquer. Ne jamais appliquer ce fichier sur une branche de signature en cours d’utilisation. Le transfert du paquet nécessite l’identifiant et l’offre de réception du nouveau run. Transférer uniquement l’enveloppe chiffrée. Après vérification de la provenance, conserver les contrôles d’intégration, d’alignement, de certificat, des permissions et de démarrage à froid. Vérifier les installations initiales et les mises à niveau 21 vers 22 sur API 35 et 26, puis restaurer le fichier antérieur et comparer les arbres. Le Honor ne fait pas partie de ce circuit.

Les bancs d’essai pour deux lecteurs et pour PostgreSQL utilisent leurs propres configurations isolées. Ils ne sont pas des habilitations d’établissement, de transport vidéo ni de distribution.
