# ZIPPLE-B1-REVOKED-TAB — Android QA, 21 décembre 2026

Base de branche contrôlée : `771e475ff93b7b6b5e553be8d430f2e695d05ccd`.

Avec la projection des routes autorisées et la barre natives, la recette vérifie une bascule d’autorisations : Caisse disparaît, Accueil redevient actif et Commandes reste utilisable. Contrôle d’interface sur état synthétique, pas changement de session hébergé.

## Verdict du candidat `4ae1c6088039e54cf9a0b06430fef4fa8a4a255f`

[Recette 50784279393](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50784279393/job/156718266083) réussie. 3/3 instrumentés API 35 vérifiés par le contrôle XML (annuaire, texte agrandi et retrait de la caisse). Rapports : [zipple-android-qa-test-reports](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50784279393/artifacts/17431236534).

## Cas suivant en QA

Cas distinct : la durée de session et sa liste de sites ne dépendent pas de l’onglet demandé. Aucun accès réel au backend. Verdict à confirmer sur le nouveau candidat. Aucun vrai compte, envoi de courriel, prestataire d'identité, paiement, Web/PWA ou déploiement. Les essais locaux ne qualifient ni le rôle ni le changement de site réel sur le serveur hébergé.
