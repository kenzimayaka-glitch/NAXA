# COTIZ Android — reprise du 21 décembre 2026

Base `57ee411c` : [tests d’états du rejeu, verts](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50765974647). Cette passe distingue visuellement et pour l’accessibilité les états de la file des erreurs ; n'altère aucune mutation, aucun reçu ni aucune vérification KYC. Recette locale sur émulateur sans service ; preuve de la sonorisation TalkBack sur appareil non acquise.

Lot suivant : confirmation d’un abandon local, conservation par défaut lors de la fermeture, statut mis à jour après succès et verrou de la file pendant la suppression. L’action existante reste limitée au membre et à l’appareil actifs. Base `7f7404df` [2/2 émulés](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50769628252). Nouveau rejeu prévu sur 4 tests ciblés, hors backend, finance et KYC.

## Preuve terminale

Candidat d’application `5c5c608a38072104c4ece551381c0d501f743331` : [recette Android 50770595911](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50770595911) réussie. 4/4 sur l’émulateur Android, sans ignoré : deux états de reprise, conservation sans appel destructif et confirmation explicite. Ce test ne prouve pas un scénario backend ni la lecture vocale TalkBack.

## Passe Android suivante

Candidat `10424c127d780cee7b65ac7b83916c0b58419562` : [recette 50771646613](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50771646613) terminée et verte. 5/5 instrumentés, dont vérification réelle de la LiveRegion du résultat de reprise. Cette vérification ne prouve pas la lecture vocale sur un téléphone.


### Reprise Android — nouvelle campagne

Candidat `2ab93dabfe78fb78eee815d43cb039c59452b948`. [Campagne dédiée](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50777024420) lancée ; verdict en attente au premier relevé.

Retour dans Tontines : réaffichage de la file locale du membre vérifié, sans synchronisation ni écriture distante. Recette : fermeture/réouverture Room, brouillon visible seulement dans son périmètre membre/appareil et suppression locale persistante. Six tests attendus. Ne prouve ni la reprise d’une session distante ni le retour TalkBack parlé.

**Verdict terminal : réussite**, [journal du job 156693613471](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50777024420/job/156693613471). 6/6 tests Android ciblés, aucun saut d’après les contrôles XML obligatoires du workflow. Réserves hors de cette recette maintenues.

## Bulk 1 — Accès Android

Bulk 1 : si les droits retirent la destination ouverte, le rendu retourne immédiatement à l’accueil et ne maintient pas une confirmation de brouillon pour un ancien membre. Une recette Android sur fixture vérifie l’accès à Tontines puis sa sortie immédiate après retrait sans clôturer IAM/KYC hébergé.

**Verdict terminal sur `20fac2e5`** : [recette 50784246854 réussie](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50784246854). 7/7 Android exacts ; le nouveau test porte sur la projection appelée par le rendu du shell, et non une session hébergée.
