# Android NS-16 — Historique et relecture, 21 décembre 2026

- Base de travail `ca41d3127a18555ac3435be43d36150dee495e02` ; dernier natif historique distinct `ade9ce75`, seul écart de base = continuité.
- [Build et 3 JVM PASS](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50765684328) sur `6a6bf2d4`.
- [Build, 3 JVM et 2 Compose émulateur API35 PASS](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50766034535) sur `9bb4007f` : ordre réellement affiché, changement de sélection sans note de l'ancien dossier, absence d'historique et date indéterminée distinctes.
- Rejeu de relecture : conserve les deux appels de lecture existants, rejette également les lignes d'une autre organisation ou site et les notes sans incident visible dans le jeu reçu. Les deux résultats sont projetés ensemble : si la seconde lecture est refusée, aucune réponse partielle n'est présentée. Deux tests synthétiques d'instrumentation ajoutés, verdict encore à relever.

**Non prouvé :** parcours distant authentifié déclarer → affecter → fermer → relire selon les rôles, exhaustivité de la fenêtre des 100 lignes, flux de notification, équipement, distribution et production. L'API/RLS existante reste seule autorité. Aucune nouvelle requête ni modification de backend, Web/PWA ou commande matérielle. Le prochain test métier devra utiliser un laboratoire isolé autorisé et vérifier les refus entre sites, les doublons et la clôture relue ; ne pas déclarer NS-16 livré sur la seule preuve locale.

## Passe suivante

`685d0977` : [rejeu 50769644178](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50769644178) **3/3 JVM et 4/4 Android API35** ; ordre, cloisonnement, état vide, dossier clôturé relu sur fixture, et refus du second appel sans résultat partiel.

Le changement de dossier conservait jusqu'ici les champs de note, responsable et preuve dans des états communs à l'écran. Ils sont maintenant conservés en mémoire par incident et génération de session/site, sans persistance, puis effacés pour le dossier confirmé ou devenu invisible. Recette supplémentaire : changer de dossier préserve son brouillon à part, effacer une action n'efface pas les autres et aucun brouillon d'une autre génération n'est repris. Aucun changement de réseau, contrat, serveur ni matériel. Verdict en attente sur le candidat du lot.

## Bulk accès, sélection native

La sélection de site est bornée aux sites du compte courant tant que la session n'a pas expiré. Un test instrumenté sans connexion couvre un site délégué autorisé, le refus hors organisation, l'expiration et la déconnexion. Cela ne constitue ni une preuve IAM hébergée ni un contrôle sur matériel.

### Résultat terminal Bulk accès

Sur `c4533c8c`, [job 156718045772](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50784215677/job/156718045772) : compilation, JVM 3/3 et Compose/instrumentation API 35 6/6. La sélection accepte le site délégué tant que le droit courant est valide et refuse site hors périmètre, session expirée et déconnexion. Les fixtures n'affichent aucun compte et n'utilisent pas le réseau. Une recette d'identité et de révocation hébergée avec comptes QA autorisés reste distincte ; aucune commande matérielle n'a été exécutée.
