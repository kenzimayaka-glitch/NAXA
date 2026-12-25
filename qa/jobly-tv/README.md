# Recette des cinq nouveaux clients

Exécution dans GitHub Actions Jobly. Les fichiers de `qa/jobly-five/revisions.txt` épinglent les variantes retenues. Le contrôle compare les prédicats de lecture aux sources puis utilise uniquement des tables de test sur une pile Supabase éphémère. Il ne lit aucun dossier métier et n’exécute aucun script de migration.

Les cinq comptes de test partagent un identifiant de site. Le jeu de données inclut volontairement une ligne de chaque utilisateur dans chaque registre. Seul le compte autorisé doit recevoir sa ligne. Le catalogue TV ajoute des entrées masquées, périmées et hors droits. Les vérifications portent sur les contrats HTTP, les refus croisés et la révocation en cours de session. La portée ne couvre ni une interface utilisateur ni les rôles d’une base hébergée.

## Profil TV pour une future compilation

Dans un checkout de recette, après confirmation de la référence du projet partagé et de la vue `public.tv_catalog`, passer au script les deux variables clientes déjà prévues par TV, `TV_URL` et `TV_PUBLIC_KEY`. Fournir la référence attendue depuis la configuration de la cible indépendamment de l’URL. Appeler `python3 qa/jobly-tv/prepare_tv.py "$REF_ATTENDUE" candidate/web/config.mjs` avant les builds dans le même job. Le script alimente le module Web de la copie et les étapes Android suivantes. Il refuse le remplacement d’une origine existante ou la réutilisation des deux projets historiques. Les identifiants apparemment publics doivent encore être confirmés par le service. La recette de profil utilise uniquement des valeurs synthétiques.

BTP, Finance, Collect et Logistics restent explicitement limités à un serveur de développement local dans leur client Android actuel. Ne pas étendre le profil TV à ces applications. Une cible hébergée exige un projet confirmé et les contrats de chaque application.
