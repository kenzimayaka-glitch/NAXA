# Bulk 6 — Android ZippLe, BootiK et GrillaD

- ZippLe : test instrumenté ciblé de réouverture Room et brouillon local, doublon de clé, reçu d'un membre étranger refusé, conflit bloquant et lignes historiques isolées. La recette ne transmet aucun événement réel et ne qualifie pas le rejeu serveur. Un brouillon local et une réponse incertaine ne constituent pas une commande confirmée.
- BootiK : le DAO natif filtre la file par organisation, membre et site ; la validation de reçu est liée à l'événement et à l'action. La recette finance précédente ne prouve pas la reprise après redémarrage ou le rejeu effectif avec serveur QA ; garder ouvert.
- GrillaD : le parcours de lot hors ligne distingue brouillon local et confirmation de synchronisation ; le code du lot ne constitue pas une preuve de réouverture/rejeu côté appareil et serveur. Le Bulk 5, distinct, a échoué sur Maven 429 et a été relancé sans modifier les tests.
