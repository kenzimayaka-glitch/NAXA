# Audit avant lancement — 24 destinations Android restantes

Base `06150355`, reprise NAXA Services uniquement. Quatre jobs indépendants, chacun sur le même SHA, avec Navigation 3 vérifiée dans le DEX et émulateur Android 35. Nulle dépendance entre recettes et aucun arrêt des autres jobs si l’un échoue. APK debug non publié ; seuls journaux et captures de données de recette sont exportés. Aucun secret, envoi, accès de production, paiement ou écriture hébergée. L'émulateur coupe les réseaux avant instrumentation.

| Lot | Scénario | Preuves attendues |
|---|---|---:|
| Connexion et récupération (2) | Entrée, formulaire, retour réel vers Connexion en FR/EN, deux thèmes, 100/150 %, sans soumission | 16 PNG |
| Première connexion (4) | Vrais composants Compose, callbacks de recette : mot de passe, activité promoteur/salarié, deux textes légaux consultables, découverte | 80 PNG |
| Charges (1) | Profil → Charges ; périodicité, historique vide et échéance fictive locale ; pas de paiement | 32 PNG |
| Destinations protégées (17) | Rendu des vrais écrans Compose sous session et sites fictifs sans serveur ; titre attendu et commandes de l’en-tête | 136 PNG, 2 registres |

Contrôles avant lancement : liste complète et sans doublons ; vérification des noms de classes, nombre de tests, paramètres, variantes et fichiers ; Bash et YAML valides ; validation de chaque PNG et refus du lot si test ou image manquante. Le retour de récupération à texte agrandi est ciblé, sans ignorer son assertion. La localisation et les commandes de Charges ont été ajustées avant capture, sans changer le droit promoteur ni les règles métier.

Ce sont des preuves visuelles initiales, pas la qualification des fonctionnalités distantes. Six titres des destinations protégées ont une dette FR/EN identifiée. Un écran qui s’affiche en fixture ne valide pas l’authentification, les données ni les droits serveur. Le 39/39 et le vert autonome ne se déduisent pas du seul nombre d’images ou d’un job vert. Comparer les captures au prompt et aux 12 références ; garder séparées les preuves de navigation et d’animation, les états réels, la CI commerciale et les essais matériels.
