# Bulk 4 Android — Applicabilité de cinq applications

Cette revue ne qualifie aucune intégration hébergée et ne relance pas les recettes du Bulk 3.

| Application | Décision | Obligation ou motif vérifié |
|---|---|---|
| Jobly | Non applicable | Recherche, candidature et suivi relèvent du recrutement (Bulk 3) ; pas de stock, commande ou livraison dans cette tranche. |
| My NAXA | Non applicable sur le périmètre identifié | L'application native ne dispose que d'un contrôle de périmètre en lecture ; la continuité métier STAFF S2/S3/S5 et S4/S7 couvre missions, support et pilotage, pas une autorité de réservation, stock, commande ou tournée logistique. Les intégrations vers d'autres applications ne lui transfèrent pas leur métier. |
| NAXA 360 | Applicable, ouvert | [FIELD-03](../cahiers-des-charges/NAXA_360_V1_0.md) : planning/tournées et check-in ponctuel. Tranche Android actuelle : aperçu lecture seule. Prérequis : contrat d'affectation par site, source Android autoritative, stockage/relecture et recette du changement de périmètre (raccordement distinct Bulk 9). Les réservations Hôtel mentionnées par ARCH-05 sont des connecteurs candidats, non un double moteur. |
| NAXA RH | Non applicable | Planning et affectation du personnel sont des opérations RH ; l'annulation d'une place en formation RH32 reste formation, pas réservation hôtelière/logistique. L'annuaire Android ne qualifie pas un parcours de service. |
| NAXA Security | Applicable, ouvert | [NS-06 PATROL](../naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md) : ronde, itinéraire, checkpoint et compte rendu. La tranche Android incidents/notes ne prouve pas ces opérations. Prérequis : portée site et rôle réels en QA, données de ronde et checkpoint de test fournies par une source autoritative, relecture de progression et compte rendu. Aucun GPS réel, site réel ou matériel déclenché. |

Aucune modification applicative ; aucune preuve de tournée n'est remplacée par une fixture d'incident ou de pilotage.
