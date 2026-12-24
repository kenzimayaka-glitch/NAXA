# NAXA+ Android · Réserves du 21 décembre 2026

Candidat applicatif 6b61efc6. Branche QA uniquement. Les contrôles SQL utilisent des données de test et sont annulés en fin de transaction. L’abonnement TEST de l’officine Invitations reste actif jusqu’au 20 janvier 2027 inclus.

| Domaine | Résultat observé | Limite de la preuve |
|---|---|---|
| Invitations | Sur l’officine active, création, rotation, rejet de l’ancien lien et du mauvais compte, acceptation, relecture du titulaire, refus du rejeu et révocation réussis. Aucune invitation persistée. | Exécution SQL privilégiée. Les deux fonctions publiques restent réservées à postgres. Ni envoi, ni réception, ni ouverture Android attestés. Le titulaire possédait déjà ses droits. |
| Livraison | [Recette SQL](../supabase/qualification/naxa_delivery_replay_20261221.sql) sur naxa-ci-replay-2, Orange Money et MTN MoMo. Attente du crédit, rejet de 900 pour 1 000 attendus, correction, confirmation rattachée et même reçu au rejeu. | SMS synthétiques. Aucun débit opérateur, aucune vente en caisse. Les séquences de recette peuvent avancer. |
| Parité | [Contrôle](android-design/check_partial_routes.py) de 112 routes partielles sur 172, reliées à 119 vues. | Équivalence des actions, refus et erreurs par rôle à démontrer. |
| UI/UX | 194 couples profil et intention distincts, 189 libellés. | L’inventaire ne mesure ni gestes, ni accessibilité, ni fluidité. |
| J’IA | Le pilote configuré est distinct de la pharmacie Invitations. Site inactif et commutateur désactivé. | Aucun rapport Gemini hébergé vérifié. |
| Drive | Restauration locale acquise. | Restauration Google avec le même compte sur APK signé à vérifier. |
| DSF | Préparation et annexes en recette. | Modèle applicable à qualifier. Envoi officiel exclu. Scan de provenance reporté. |

[CI ciblée réussie](https://github.com/audreymendomo23-netizen/NAXA/actions/runs/50901842066) sur dc45521a avec le miroir Google de Maven Central dans ce job uniquement. Stock, reçus et rattachement du registre. [Résultats XML](https://github.com/audreymendomo23-netizen/NAXA/actions/runs/50901842066/artifacts/17482465939). Aucun APK distribué par ce job.
