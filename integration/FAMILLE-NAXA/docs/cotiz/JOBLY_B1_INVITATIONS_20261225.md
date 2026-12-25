# COTIZ · Journal B1 du 25 décembre 2026

La branche `work/cotiz` partait de `50733940`. Le contrôle porte sur `a0140fd6` puis sur le contrôle de paramètres `c21a7c67`. Seules les entrées de cette passe actualisent les résultats historiques ci-dessous.

## BULK Jobly du 25 décembre 2026 · B1, lot 07, invitations

🟢 Sur [a0140fd6](https://github.com/kenzimayaka-glitch/NAXA/commit/a0140fd6132149b578cb8ebc7d1a7d92df725c83), le compte destinataire doit avoir consulté la même invitation. Le changement de code annule le consentement, une ancienne réponse ne peut plus montrer un autre règlement. L’adhésion attend le reçu du serveur. [Android 14, 18 cas confirmés](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51744410922) sur émulateur avec réponses de test.

🟡 Le [contrôle Jobly de présence](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746380799) au commit [c21a7c67](https://github.com/kenzimayaka-glitch/NAXA/commit/c21a7c67b17d04267abd81164d90ec0c8acdc3b7) relève désormais le paramètre du service B1. Les six autres prérequis de base et les deux réglages KYC ne sont pas renseignés dans cette campagne. La présence du paramètre ne prouve ni la validité ni la disponibilité du service.

🔴 L’activation réelle, la totalité de B1 et la qualification de DRAW B2-16.01 et B2-16.02 restent ouvertes. Aucun changement en production. 
### Périmètre et réemploi

Le CDC §4.5 réserve l’adhésion au profil vérifié. Le contrat existant est dans [05-invitation-links.sql](../../supabase/drafts/cotiz/05-invitation-links.sql). L’écran pouvait accepter une réponse parvenue après la modification du champ et afficher un succès pour une réponse vide. Le serveur conserve le dernier mot sur l’identité, la validité et l’adhésion.

| Porte | Résultat vérifiable | Reste à établir |
|---|---|---|
| P1 · Construction | 🟢 Compilation debug, contrôle de l’URL de référence et du code nu, invalidation des réponses obsolètes et du consentement, contrôle de la version, du règlement, de la date et du reçu. | 🟡 Compléter identité, consentements, habilitations et KYC de B1. |
| P2 · Données | 🟡 Contrat SQL relu. Aucun changement de schéma ni exécution de migration. | 🔴 Prouver sur cible autorisée la concurrence et l’adhésion unique. |
| P3 · Parcours | 🟢 L’invitation en attente de vérification ne propose aucune adhésion. La réponse d’un ancien code ne peut plus servir au nouveau code. | 🟡 Lien, scanner, adhésion et révocation sur deux appareils. |
| P4 · Technique | 🟢 Tests JVM et 18 tests Android. 🟡 1 paramètre présent sur 7, sans lecture des valeurs. | 🔴 Version des conditions, minimum PIN, tentatives, temporisation, URL d’invitation et URL DRAW. Les réglages de collecte et de téléversement KYC restent à part. |
| P5 · Métier | 🟡 Les scénarios locaux distinguent règlement, accord et reçu. Les réponses sont synthétiques. | 🔴 Relecture effective du registre, révocation pendant l’opération, doublons et droits par groupe. |
| P6 · Non-régression | 🟢 [Tests Android](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51744410922) et [inventaire](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51746380799). | 🔴 Pas de validation de distribution, de signature ni de clôture B1 ou B2. |

Le lot 07 reste partiel. Les fichiers modifiés sont `InvitationLinks.kt`, `CotizInvite.kt`, `CotizInviteTest.kt`, `InvitationLocalUiTest.kt`, le fichier Gradle du module et `qualification-cotiz.yml`. La prochaine preuve consiste à créer une invitation, la révoquer dans l’autre session avant acceptation, vérifier l’absence d’adhésion puis accepter une nouvelle invitation et relire une seule inscription.

Le règlement par deux SMS volontaires, le rapprochement et les abonnements ne sont pas qualifiés par ces tests. Les contrôles commerciaux restent suspendus, dont DRAW B2-16.01 et B2-16.02. Aucun compte hébergé, secret ou fichier de pièce n’a été transmis. 
