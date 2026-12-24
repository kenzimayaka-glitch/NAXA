# ZippLe Android — reprise du 21 décembre 2026

Base `work/zipple-immersion-20261218@d97761ed` ; dernière modification du module Android `3e37f5a8`. Le répertoire pro ouvrait la catégorie du premier écran et la conservait si la route active changeait ; sa catégorie suit maintenant la route réelle, sans ajouter de lien. Le bouton Terminé quitte explicitement le focus de recherche. Recette Compose isolée sur deux destinations permises, sans réseau métier. Ne couvre ni parcours QR ni qualification exhaustive d’accessibilité.

## Preuve terminale

Candidat d’application `be3da006b8a20e8c6639027e5bc1303ab49873f9` : [recette Android 50769629652](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50769629652) réussie. 1/1 sur l’émulateur : changement de route Compose et affichage/sélection de la bonne catégorie. Aucun parcours caisse, QR ou paiement n'a été exercé.

## Passe Android suivante

Candidat `4f1f6c4cc0845c73fd72b41a9433363c6198996c` : [recette 50771637302](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50771637302) terminée et verte. 2/2 instrumentés : alignement du groupe sur la route active et libellé complet de l’onglet cliquable à facteur 2. Aucun parcours QR ni paiement.

## Bulk 3 — assistance et isolation d’une session ou d’un site

Candidat `4f7845c00d2c8dac40fd18d9b7aa4a2b21a328fa` : [recette 50806577963](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50806577963) réussie sur Android. La garde de composition par session et site est compilée ; les cinq recettes du répertoire professionnel ne vérifient pas l'assistance elle-même.

Le candidat `e59373a949c8ad73add159c0ff0c52843b0c3919` est [en qualification 50816526196](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50816526196). Nouveau contrôle Compose du rendu : mêmes identifiants de commande, nouveau site puis nouvelle session ; aucun ancien ticket/brouillon visible et aucune écriture ; uniquement des relectures injectées. Ne prouve ni la persistance métier ni un échange hébergé. La recette du rendu de performance, les conflits réseau et la chaîne hébergée d’assistance restent à qualifier.
