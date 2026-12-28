# NAXA Edu · Préparation privée du code 22

**Kit de travail inactif.** Le candidat Android 0.7.2 attend encore des preuves métier et le créneau du pilote. Ne déclencher ni fusion ni signature depuis cette branche. Aucune clé privée n’est incluse.

- Source [Audrey b364a214](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/commit/b364a214ff4f8ca5ab60789b7b58832b3265e655) · `cm.naxa.campus237` · 0.7.2 (22).
- [Inventaire](source-blobs.json) de 319 fichiers · objet Git `c3f0d9391e9bd9330316f5d169cfd00087a0b83f`.
- [Préparation](prepare-input.py) · lecture des objets Git sans compilation. Exécuter depuis le dossier du kit avec Python et l’option `--audrey chemin-du-dépôt` pointant sur une copie contenant la révision intégrale. Le script vérifie le manifeste, les objets Git et le paquet avant tout envoi.
- Paquet zlib de 350090 octets · SHA-256 `f612fdb482d0c39aa6d09fb6305badb65393e05749a7e1587a6a963e065de71e`.
- [Diff inactif](edu22.patch.in) · SHA-256 `e1b0547dad430bdd69daaaed40e12a49a2f749a5e6f04f7d16d2850b3c96bcb2`. Application en mémoire, lecture YAML et inversion exacte contrôlées. Le destinataire reste à renseigner. Le fichier de travail avant renseignement aurait l’objet Git `781742c9720409d53cce66eec05e4d446d6eb73f`.
- Base du seul fichier `.github/workflows/audrey-edu-android-ui.yml` · objet Git `cad0bedbd893b87712f03505d2c636735d17053d`. Vérifier l’objet et le HEAD à la libération du créneau. Réexaminer toute divergence avec le pilote, sans écraser les autres applications.
- Certificat historique SHA-256 `d3b48bd40262a915c23bd0a2e98df481a1b048000bdb16fae4a733602221dded`. Le workflow conserve les trois étapes protégées de production. Aucun changement de secret ni de droit.
- Référence de mise à niveau 0.7.1 (21) · SHA-256 `0cfdd0fd56e4a6644d39a5dd4a2aed833c5274cde8bece1fb1809d07d4e5ca31`. Enveloppe CMS 18080648200, liée au run 52367889942. Expiration GitHub 2027-01-04T19:32:14Z. Après ce délai, faire contrôler une nouvelle enveloppe des mêmes octets depuis l’archive privée. Ne jamais substituer une reconstruction du code 21.

## Après libération explicite du créneau

Renseigner exclusivement la partie publique d’un destinataire éphémère à la place de `__EDU22_RECIPIENT_HEX__`. Garder la partie privée hors Git et des journaux. Contrôler le diff avant de l’appliquer. Ne jamais appliquer ce fichier sur une branche de signature en cours d’utilisation. Le transfert du paquet nécessite l’identifiant et l’offre de réception du nouveau run. Transférer uniquement l’enveloppe chiffrée. Après vérification de la provenance, conserver les contrôles d’intégration, d’alignement, de certificat, des permissions et de démarrage à froid. Vérifier les installations initiales et les mises à niveau 21 vers 22 sur API 35 et 26, puis restaurer le fichier antérieur et comparer les arbres. Le Honor ne fait pas partie de ce circuit.

Les bancs d’essai pour deux lecteurs et pour PostgreSQL utilisent leurs propres configurations isolées. Ils ne sont pas des habilitations d’établissement, de transport vidéo ni de distribution.

## Ajouts du 29 décembre

La préparation remplace le kit ce981d42 sur la branche de recette uniquement. La commande de préparation a reproduit le paquet avec l’inventaire ci-dessus. Les trois étapes du circuit protégé sont conservées. Le contrôle de la version 21 maintient les neuf permissions originales. La version 22 comporte exclusivement trois ajouts à faire examiner par le pilote, CAMERA, RECORD_AUDIO et MODIFY_AUDIO_SETTINGS. Pas de projection d’écran ni de Bluetooth. Vérifier de nouveau le manifeste de la version de distribution et refuser tout écart.

La salle nécessite un connecteur scolaire habilité et un point de terminaison WSS autorisé. La configuration en boucle locale des tests ne doit jamais être reportée dans la version signée. Aucun jeton, mot de passe ni destinataire privé dans les sources. L’absence de service habilité garde la salle invisible.

Les simulations de courrier et de transfert ne valent pas validation en production. Consulter la continuité Edu et la matrice du 29 décembre avant toute décision de distribution. La réservation du créneau reste du ressort du pilote.
