# Bulk 2 · Navigation Android · cotiz

Base QA `493d9a63`.

CTZ-B2-PUBLIC-BACK — Le retour système depuis Inscription gratuite ramène à Connexion, comme le bouton « Déjà inscrit ». Les champs réservés à l’inscription et le mot de passe sont effacés, sans envoyer de demande. Le test ouvre, ferme et rouvre la vraie activité publique. Aucun renseignement KYC, aucune demande à l’API et aucune transaction. Pas de preuve de geste prédictif tactile ou de pile connectée.

Verdict : [campagne 50791883659](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50791883659) réussie sur `6caf133c`. 8/8 Android confirmés par XML et job 156743879721. Navigation Web/PWA et production exclues.

## Liens directs

Le lot 07 `docs/cotiz/COTIZ_CONTINUITE.md` prévoit un lien/QR et note l’App Link ou le scan intégré non qualifiés. Le candidat génère QR/code mais n’enregistre pas d’`ACTION_VIEW`; la preuve exige une origine Android QA publiée et autorisée, l’association du domaine et une session de recette. Rien de cela n’est déduit du retour public.
