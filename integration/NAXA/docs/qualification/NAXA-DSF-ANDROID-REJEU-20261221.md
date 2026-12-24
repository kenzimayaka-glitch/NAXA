# NAXA+ — Rejeu Android DSF, 21 décembre 2026

Base produit : `e58afeb9ee51af98c074f6cd358d56658a0c98bd`. Campagne mixte [50616250286](https://github.com/audreymendomo23-netizen/NAXA/actions/runs/50616250286) : 3/4. Le job Android a échoué pendant la résolution Maven Central (HTTP 429 pour plusieurs artefacts), avant l'exécution de la recette Compose. Ce défaut d'infrastructure ne prouve ni anomalie métier ni réussite Android.

Ce lot rejoue uniquement `NaxaDsfManualHandoffVisualTest` avec le SDK/Gradle déjà utilisés, trois tentatives bornées si la cause observée se reproduit, et contrôle des XML réels. Aucun code Android ni métier, seuil, Web/PWA, backend, données ou modèle DSF modifié. Le workflow est strictement limité à `qa/naxa-dsf-android-resilience-20261221`, runner public standard, aucun secret ni production.

Preuve encore ouverte au moment du dépôt : verdict CI sur cette révision. Un vert prouvera uniquement les états et contrôles Compose du parcours manuel avec fixtures ; ni transmission officielle, ni acceptation DGI d'un modèle/document pour un exercice, ni test physique. Les trois preuves historiques hors Android ne sont pas relancées.

## Suite de la passe

[Rejeu 50769496058](https://github.com/audreymendomo23-netizen/NAXA/actions/runs/50769496058), `106c46b8cb815f7207cf86f56c12c03234a785cd` : **3/3 Compose**, Normal/SMT conservent les noms de fichiers, le lien DGI public n'emporte ni fichier ni identité. Aucun dépôt officiel.

Le contrôle de reprise Android a relevé qu'une annulation du sélecteur laissait l'ancien message de réussite, parce qu'aucune réponse n'était définie quand Android renvoyait une URI nulle. Le panneau distingue désormais annulation et réussite ; le résultat en attente et son message ne sont pas réutilisés après changement de compte ou de rôle. Recette Compose à quatre cas : les trois scénarios intacts plus annulation, aucun message de réussite, récupération du bouton et choix du régime suivant. Aucun changement de modèle, plateforme, confirmation DGI, backend ni PWA. Verdict du nouveau rejeu à relever.
