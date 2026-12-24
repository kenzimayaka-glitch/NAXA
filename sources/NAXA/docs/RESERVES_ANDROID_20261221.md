# NAXA+ Android · Continuité et réserves du 21 décembre 2026

**268/268 tests Android réussis. Sept réserves de bout en bout restent ouvertes.** Les deux pilotes sont activés. Le bilan additionne 223 tests unitaires, 35 tests de rendu et 10 tests sur émulateur. Les essais SQL et la première campagne stock et reçus sont comptés séparément pour éviter les doublons.

## Point de reprise

Candidat applicatif [6b61efc6](https://github.com/audreymendomo23-netizen/NAXA/commit/6b61efc622d098ed0e00944284b4a008b57aaf49) sur la branche `qa/naxa-android-parite-ciblee-20261221`. Aucune fusion dans `main`, mise en production Cloudflare ou distribution d’un nouvel APK dans cette passe. L’ancien APK `ce59e2c7` ne déclare pas le chemin `/invitation/acces`. Pour les essais sur téléphone, identifier le nouvel APK signé par son commit, son numéro de version, son empreinte SHA-256 et son certificat.

Les scénarios SQL synthétiques sont annulés en fin de transaction. La migration des droits et le ciblage J’IA sont persistants. L’abonnement TEST de l’officine Invitations reste actif jusqu’au 20 janvier 2027 inclus.

| Domaine | Résultat observé | Limite de la preuve |
|---|---|---|
| Invitations | Sur l’officine active, création, rotation, rejet de l’ancien lien et du mauvais compte, acceptation, relecture du titulaire, refus du rejeu et révocation réussis. Aucune invitation persistée. | Migration hébergée [20261221212716](../supabase/qualification/20261221212716_naxa_invitation_pilot_scoped_qa.sql). Commande sous rôle authenticated limitée à l’administrateur et au titulaire du pilote jusqu’au 20 janvier 2027, marqueur sous service_role. Refus vérifiés hors site et hors compte en transaction annulée. Ni envoi, ni réception, ni ouverture Android attestés. Le titulaire possédait déjà ses droits. |
| Livraison | [Recette SQL](../supabase/qualification/naxa_delivery_replay_20261221.sql) sur naxa-ci-replay-2, Orange Money et MTN MoMo. Attente du crédit, rejet de 900 pour 1 000 attendus, correction, confirmation rattachée et même reçu au rejeu. | SMS synthétiques. Aucun débit opérateur, aucune vente en caisse. Les séquences de recette peuvent avancer. |
| Parité | [Contrôle](android-design/check_partial_routes.py) de 112 routes partielles sur 172, reliées à 119 vues. | Équivalence des actions, refus et erreurs par rôle à démontrer. |
| UI/UX | 194 couples profil et intention, 189 libellés. 35 tests de rendu réussis. 162 PNG au premier niveau de reports/naxa, 120 fichiers distincts par empreinte. | L’inventaire ne mesure ni gestes, ni accessibilité, ni fluidité. |
| J’IA | Ciblage déplacé avec autorisation vers Pilote interne NAXA+ &#124; Invitations. Commutateur actif. Une officine admise, un destinataire dans le test du titulaire, ancien site exclu. | Aucun rapport Gemini hébergé vérifié. |
| Drive | Restauration locale acquise. | Restauration Google avec le même compte sur APK signé à vérifier. |
| DSF | Préparation et annexes en recette. | Modèle applicable à qualifier. Envoi officiel exclu. Scan de provenance reporté. |

## Preuves GitHub Actions

[CI ciblée réussie](https://github.com/audreymendomo23-netizen/NAXA/actions/runs/50901842066) sur dc45521a avec le miroir Google de Maven Central dans ce job uniquement. Stock, reçus et rattachement du registre. [Résultats XML](https://github.com/audreymendomo23-netizen/NAXA/actions/runs/50901842066/artifacts/17482465939). Aucun APK distribué par ce job.

## Contrôles supplémentaires

[Campagne Android 02a4c1a9](https://github.com/audreymendomo23-netizen/NAXA/actions/runs/50902771388) · 223 tests unitaires et 35 tests de rendu réussis sans test ignoré dans ces suites. Les tests couvrent notamment les règles de rôles, les liens Android, la lecture des reçus, les transports Drive et le portail DSF. [Rendus et rapports](https://github.com/audreymendomo23-netizen/NAXA/actions/runs/50902771388/artifacts/17480729596).

[Émulateur Android 35](https://github.com/audreymendomo23-netizen/NAXA/actions/runs/50903339778) · 10 tests réussis sur 73dc76f1. Quatre contrôles Admin, quatre examens et deux étapes Drive. Après désinstallation et réinstallation du même APK de recette, aucune session, programmation ni file locale récupérée. Aucun compte Google connecté dans ce test.

## Sept réserves et critères de clôture

| Réserve ouverte | Vérification attendue | Preuve à conserver |
|---|---|---|
| 1. Invitations | Vérifier que le Worker hébergé sert le parcours du candidat. Envoyer par e-mail au titulaire autorisé, recevoir puis ouvrir le lien depuis la messagerie Android sans forcer l’activité. Refuser un autre compte, accepter avec le titulaire et relire les droits après reconnexion. Le compte client de contrôle est distinct du titulaire. | Horodatages d’envoi et de réception, ouverture dans l’APK identifié, résultat du refus et droits avant/après. Ne pas enregistrer le jeton. Distinguer la relecture des droits existants d’une attribution nouvelle. |
| 2. Paiement à la livraison | Sur une commande de test autorisée, vérifier pour Orange Money et MTN MoMo le débit opérateur et le crédit marchand, le montant, le bénéficiaire, le rattachement à la livraison et la confirmation hébergée. Rejouer la notification sans nouveau débit. | Références masquées de la commande, de la confirmation et du reçu unique, identique après rejeu. Vérifier séparément la vente en caisse si le statut attend encore la caisse. |
| 3. Parité Android et Web | Pour chaque [route partielle](ANDROID_PARITE_20261212.md), comparer les deux interfaces sur les mêmes données et avec les mêmes rôles. Vérifier l’action autorisée, sa persistance après relecture, le refus sans mutation et la reprise après erreur réseau. | Ligne par route, rôle et action avec preuves Web et Android. Couvrir Admin, partenaires, examens et soins, support, caisse, comptabilité, stock, livraison et espaces professionnels. |
| 4. UI/UX | Rattacher chaque résultat à l’identifiant des 194 entrées, au profil et à l’état. Vérifier chargement, vide, refus, erreur, reprise, transitions, gestes, retour prédictif, texte agrandi, TalkBack et fluidité. | Registre avec captures ou vidéos, résultats d’accessibilité et mesures de fluidité par scénario. Distinguer émulateur et appareil physique. Les images répétées d’une animation ne valident pas plusieurs vues. |
| 5. J’IA | Sur la seule officine autorisée, déclencher un rapport de test, vérifier une génération effective par Gemini, sa réception par le destinataire prévu et le refus hors périmètre. | Identifiant du rapport, modèle utilisé, état de traitement et réception horodatée. Un rendu local ou une réponse simulée ne prouve pas l’appel Gemini. |
| 6. Google Drive | Avec le même compte Google et l’APK signé, sauvegarder des données de test identifiables, retrouver l’archive distante après réinstallation, restaurer et relire les données. | Date et identifiant masqué de l’archive, comparaison avant/après des enregistrements et contrôle d’absence de doublons. La purge locale déjà validée reste acquise. |
| 7. DSF | Identifier le régime et l’exercice de l’officine, confirmer le modèle applicable puis contrôler hors transmission le préremplissage, les corrections, les formules, les annexes et la réouverture de l’export. | Référence et version du modèle, rapprochement chiffré et résultat des contrôles. Aucune transmission officielle autorisée dans cette passe. Le scan de provenance reste reporté. |

## Périmètre persistant et reprise

- L’écriture d’abonnement de 30 000 FCFA du 21 décembre 2026 au 20 janvier 2027 porte la référence `TEST-NAXA-INV-20261221-SANS-DEBIT-REEL`. Aucun débit réel. Ne pas la compter comme preuve de paiement à la livraison.
- L’accès pilote Invitations expire après le 20 janvier 2027. Le ciblage J’IA est indépendant. Vérifier son état à la fin de la campagne. Aucune extension aux autres officines n’est autorisée par cette activation.
- Reprendre les contrôles logiciels de parité, d’interface, de génération Gemini et de DSF indépendamment du téléphone. Grouper sur le même APK signé les essais d’invitation, de paiement autorisé, de restauration Drive et d’ergonomie physique.
- À chaque clôture, consigner le candidat, la date, l’environnement et la preuve expurgée. Conserver les résultats acquis pour les parties inchangées.
