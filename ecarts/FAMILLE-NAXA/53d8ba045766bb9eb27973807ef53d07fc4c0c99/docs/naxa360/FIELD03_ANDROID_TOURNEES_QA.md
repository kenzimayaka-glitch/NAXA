# FIELD-03 — Raccordement et recette Android des tournées

Candidat audité : `7d952c80`. **Ouvert** : aucun nouveau chemin de production ni test prétendument exécuté.

## Contrats examinés

- [FIELD-03 et FIELD-04](../cahiers-des-charges/NAXA_360_V1_0.md) : planning/tournée, affectation, check-in ponctuel avec permission explicite, contrôles métier, pas de surveillance continue.
- [Applicabilité Bulk 4](BULK4_MATRICE_APPLICABILITE_20261221.md) : contrat d’affectation et source Android autoritative requis.
- [Slice Android](../../apps/android/naxa360/README.md) : port passif de lecture du cockpit uniquement, aucune session ni origine réseau configurée au lancement. La collecte Smart Collect et le CRM ne sont pas la source des tournées.

## Prérequis de raccord unique

Épingler un service QA autorisé et l’identité Android correspondante ; identifier le contrat canonique de lecture, d’affectation et d’enregistrement du check-in. Il faut deux sites et des rôles QA synthétiques, un contrôle serveur de l’unité et du rôle, une réponse persistée reconsultable sur l’identifiant exact, et un résultat de reprise sans doublon. Ne pas coder de route HTTP hypothétique ni réutiliser la façade cockpit comme autorité métier.

## Critères de sortie pour la recette dédiée

1. Affecter une tournée de recette par un compte autorisé ; installer le candidat Android et relire l’identifiant, le site et l’état au rôle affecté.
2. Refuser la consultation et la commande hors site, hors rôle et après révocation ; une réponse tardive ne change pas le site courant.
3. Tester refus de permission, indisponibilité et reprise (aucune fausse position réelle). Si le contrat permet un check-in synthétique, confirmer uniquement après relecture persistée.
4. Simuler réponse réseau perdue, rejouer la même opération selon le mécanisme canonique et vérifier aucune écriture supplémentaire.
5. Redémarrer puis relire le résultat, consigner SHA, scénario, rôle, site synthétique et preuve. Ne pas redémarrer les recettes cockpit déjà vertes.

Aucun lancement : tant que l’autorité n’est pas identifiable, ajouter un adaptateur fictif ou rejouer le cockpit n’apporte aucune preuve FIELD-03.
