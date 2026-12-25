# BTP · Remise nominative du stock · 25 décembre 2026

**P046 · Contrat de référence en laboratoire. L’application Android et son serveur restent inchangés. La remise entre agents reste bloquée sur le produit.**

Le [contrôle du serveur actuel](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51766107239/job/160032322158) vérifie le blocage sur la [révision figée](https://github.com/kenzimayaka-glitch/NAXA/tree/31f9368d64ed431a596c62e48da3cb75fea45dd4). Même avec le même site, le même dossier et le bon exact, seul l’expéditeur peut confirmer l’arrivée et voir le crédit de 20 kg.

## Périmètre de la preuve

La [référence Python](handover.py) réalise deux opérations dans des transactions PostgreSQL séparées. Elle reprend les colonnes de `btp_access` et de `btp_book`, le format des événements de transfert et d’arrivée, et le principe du crédit calculé. Le schéma temporaire `specimen` contient une désignation et une preuve de réception. Les sessions et révocations sont fictives. Le serveur PostgreSQL 17 du runner est vierge et accessible uniquement par sa boucle locale. Le test ne modifie ni le serveur actuel ni ses règles de lecture. Aucune politique d’accès en production n’est qualifiée ici.

1. L’expéditeur choisit un destinataire et un dossier de réception. La session fournit l’identité de l’expéditeur. La validation exige deux comptes distincts habilités sur le même site, deux dossiers compatibles, un bon unique et une quantité disponible. La sortie réduit le disponible et laisse le chargement en transit.
2. Le destinataire désigné confirme personnellement le bon et fournit sa preuve. La transaction revérifie les identités, les habilitations et la sortie, verrouille la remise et rattache une seule arrivée à la destination. La projection du disponible ne crédite jamais le dossier émetteur.
3. Une réponse perdue peut être redemandée avec les mêmes paramètres. Une preuve différente est refusée. Deux validations concurrentes identiques renvoient le même numéro de réception.

## Résultats du contrôle

[Recette GitHub Actions Jobly](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51766863854/job/160034797912) · [Révision de référence](https://github.com/kenzimayaka-glitch/NAXA/commit/360a3d9b4845b6a33d9f71831d000d2393d4cdf2) · [Scénarios exécutés](test_handover.py)

| Étape | Départ | Destinataire | Transit | Quantité conservée |
|---|---:|---:|---:|---:|
| Initial | 20 kg | 1 kg | 0 kg | 21 kg |
| Sortie puis rejeu de la sortie | 0 kg | 1 kg | 20 kg | 21 kg |
| Arrivée interrompue avant validation | 0 kg | 1 kg | 20 kg | 21 kg |
| Deux acquittements concurrents | 0 kg | 21 kg | 0 kg | 21 kg |
| Réponse perdue puis nouvelle lecture | 0 kg | 21 kg | 0 kg | 21 kg |

Le contrôle observe une attente de verrou réelle entre les deux connexions. Il vérifie une seule sortie et une seule arrivée après reprise, sans entrée indépendante. Il refuse l’expéditeur comme destinataire, le tiers pourtant habilité, l’autre site, le mauvais dossier, les unités incompatibles, le dépassement de stock, la preuve absente ou modifiée, le bon erroné et la révocation de chaque partie avant et après réception.

## Raccordements encore nécessaires

- **Serveur BTP** · Faire valider la persistance de l’identité du destinataire, du bon et de l’acquittement. Intégrer la sortie et l’arrivée existantes à une seule règle de transaction et d’unicité des bons. Empêcher qu’une arrivée personnelle ou une réception indépendante permette un second crédit.
- **Identité et habilitations** · Déduire les identités de sessions vérifiées côté serveur. Contrôler les mandats par site et chantier, la révocation pendant une attente et la visibilité limitée à chaque partie. Qualifier les règles de lecture réelles séparément.
- **Client Android** · Ajouter la désignation du destinataire et de son dossier, la liste limitée aux transferts qui le concernent, la saisie volontaire de la preuve, le refus motivé et la reprise après coupure. Rapprocher le solde avec la projection distante sans dupliquer la réception locale.
- **Recette de livraison** · Tester les deux clients sur le serveur intégré avec perte de réseau, révocation pendant le transfert, concurrence avec une autre sortie, refus et contrepassation. Confirmer les pièces avec le responsable du chantier. Une preuve en laboratoire ne vaut ni déploiement ni validation commerciale.
