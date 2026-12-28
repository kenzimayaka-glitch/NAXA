# NAXA Edu · Préparation privée du code 22

**Kit de travail inactif.** Le candidat Android 0.7.2 attend encore des preuves métier et le créneau du pilote. Ne déclencher ni fusion ni signature depuis cette branche. Aucune clé privée n’est incluse.

- Source [Audrey b1578db7](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/commit/b1578db72f421fe44e7f8fb3fd7ad84cac14b4f2) · `cm.naxa.campus237` · 0.7.2 (22).
- [Inventaire](source-blobs.json) de 286 fichiers · objet Git `c27988c9867638211f3a6d733093856b3a4e0c2a`.
- [Préparation](prepare-input.py) · lecture des objets Git sans compilation. Exécuter depuis le dossier du kit avec Python et l’option `--audrey chemin-du-dépôt` pointant sur une copie contenant la révision intégrale. Le script vérifie le manifeste, les objets Git et le paquet avant tout envoi.
- Paquet zlib de 309393 octets · SHA-256 `754e0156c81b0acdde53c36072080beb15f56b4c8ce03325238c520b864668ca`.
- [Diff inactif](edu22.patch.in) · SHA-256 `b7e7f28c942ce6890ecade29ffe20c7a5c7c8e2b1ae92458488ecaa31c6a78c3`. Son application et son inversion ont été contrôlées en mémoire, avec validation YAML, Python et du script d’installation. Le destinataire est volontairement incomplet.
- Base du seul fichier `.github/workflows/audrey-edu-android-ui.yml` · objet Git `cad0bedbd893b87712f03505d2c636735d17053d`. Vérifier l’objet et le HEAD à la libération du créneau. Réexaminer toute divergence avec le pilote, sans écraser les autres applications.
- Certificat historique SHA-256 `d3b48bd40262a915c23bd0a2e98df481a1b048000bdb16fae4a733602221dded`. Le workflow conserve les trois étapes protégées de production. Aucun changement de secret ni de droit.
- Référence de mise à niveau 0.7.1 (21) · SHA-256 `0cfdd0fd56e4a6644d39a5dd4a2aed833c5274cde8bece1fb1809d07d4e5ca31`. Enveloppe CMS 18080648200, liée au run 52367889942. Expiration GitHub 2027-01-04T19:32:14Z. Après ce délai, faire contrôler une nouvelle enveloppe des mêmes octets depuis l’archive privée. Ne jamais substituer une reconstruction du code 21.

## Après libération explicite du créneau

Renseigner exclusivement la partie publique d’un destinataire éphémère à la place de `__EDU22_RECIPIENT_HEX__`. Garder la partie privée hors Git et des journaux. Contrôler le diff avant de l’appliquer. Ne jamais appliquer ce fichier sur une branche de signature en cours d’utilisation. Le transfert du paquet nécessite l’identifiant et l’offre de réception du nouveau run. Transférer uniquement l’enveloppe chiffrée. Après vérification de la provenance, conserver les contrôles d’intégration, d’alignement, de certificat, des permissions et de démarrage à froid. Vérifier les installations initiales et les mises à niveau 21 vers 22 sur API 35 et 26, puis restaurer le fichier antérieur et comparer les arbres. Le Honor ne fait pas partie de ce circuit.

Les bancs d’essai pour deux lecteurs et pour PostgreSQL utilisent leurs propres configurations isolées. Ils ne sont pas des habilitations d’établissement, de transport vidéo ni de distribution.
