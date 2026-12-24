# NAXA RH Android — continuité QA

- Référentiel : [continuité NAXA RH](../../../docs/naxa-rh/NAXA_RH_CONTINUITE.md). Base d2847ed6, candidat initial 2e3b5962.
- [Recette initiale](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50765813550) : build, tests JVM, ouverture sur émulateur API 35 et preuve NAXA_RH_OFFLINE_ENTRY_PASS. Aucun compte réel.
- Passe suivante : état de lecture client jetable, invalidé au changement de session ou de périmètre, filtre des réponses retardées ou répétées, retrait explicite des droits après refus. Quatre nouvelles recettes JVM. Aucune capacité serveur inventée ; le test de démarrage conserve l'état volontairement déconnecté.
- Reprise : qualifier une identité réellement autorisée et un contrat de lecture minimal côté serveur avant de raccorder le contrôleur à l'annuaire. Ensuite vérifier inter-sites, révocation et pagination, puis aborder dossier salarié et planning. Aucun accès présent côté UI à une fonction RH non raccordée. Ne pas assimiler ce module à une paie ni à une qualification du SIRH.

- [Recette du cycle local `6eccc59c`](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50769728545) : build, 10 contrôles JVM et ouverture déconnectée sur émulateur réussis. Lot suivant : rendre les états audibles et vérifier par deux scénarios Compose distincts que le refus retire l’ancienne liste et que l’absence de résultats ne se confond pas avec une panne. Tests sur données de recette uniquement, sans transporter ni simuler une session réelle.

- [Recette de refus/retrait d'accès sur 133d7802](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50772710977) : compilation, état déconnecté et 2/2 Compose sur API 35. Relances précédentes corrigées sans altérer l'application : localisation APK, puis tâche de compilation du test manquante. Suite : preuve du même écran à 200 % après redémarrage, libellés distincts et non superposés. Il s'agit d'un contrôle visuel/sémantique sur émulateur, pas d'une preuve TalkBack sur appareil ou d'un raccordement IAM.

- [Vérification du rendu à 200 % sur `8933640f`](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50775488605) : build, deux tests Compose et contrôle après redémarrage réussis. Le titre et le message de déconnexion occupent des zones distinctes, sans action fictive. Pas de résultat TalkBack ou IAM réel.
- Passe suivante : deux recettes JVM sur la reprise après indisponibilité et le passage d’un site à l’autre. Une réponse périmée, un refus retardé ou une page d’un mauvais site ne doit pas affecter le résultat relu ; une nouvelle lecture autorisée récupère uniquement les lignes du site courant. Cette passe ne raccorde pas l’annuaire hébergé ; la preuve est attendue de la CI QA.

- Base de reprise [50777075448](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50777075448) verte. Bulk accès : nouvelle recette JVM acteur remplacé sur le même site, sans droit puis réautorisé. La réponse de l'ancien acteur reste rejetée et la lecture suivante ne montre que la nouvelle portée. Preuve de projection locale, sans adaptateur IAM ni accès hébergé.


### Affectations Android — périmètre de raccordement

Base Android vérifiée : `8d0145ab`, [annuaire déconnecté](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50853442764). Ce résultat n'est pas une recette d'affectation. L'APK ne dispose pas d'adaptateur d'identité authentifié ni de client d'écriture RH. Le contrat métier RH05/RH14 décrit les affectations et leur historique, mais aucun contrat de transport RH authentifié et exécutable pour ces écritures n'a été trouvé dans ce candidat. Les API JOBLY ne sont pas la source autoritative des affectations RH. Aucun écran factice n'a été ajouté et aucun test d'annuaire n'a été relancé.

| Recette prévue | Preuve attendue | État |
|---|---|---|
| RH-AFF-01 : affecter une personne synthétique sur un site autorisé | Commande autorisée et relecture du même identifiant serveur, poste/site/date d'effet exacts après réouverture | Bloquée : écriture et lecture RH QA indisponibles |
| RH-AFF-02 : tenter hors site ou hors délégation puis révoquer le droit | Refus contrôlé côté serveur, absence de mutation relue, formulaire invalidé après révocation | Bloquée : identités et périmètres RH QA indisponibles |
| RH-AFF-03 : réponse perdue, double geste et rejeu du même identifiant | Une seule affectation persistée, relecture avant affirmation du succès | Bloquée : contrat serveur d'idempotence non vérifiable |
| RH-AFF-04 : mutation future | Ancienne affectation historique inchangée, nouvelle visible à date d'effet, révocation prospective des anciens droits selon RH14 | Bloquée : historique et mutations RH QA indisponibles |

Pour raccorder : exposer ou identifier une source RH authentifiée isolée, avec deux périmètres synthétiques, un acteur autorisé et un acteur restreint, contrat des commandes idempotentes et relecture autoritative. Qualifier le parcours natif sur cet environnement, sans transmettre de données réelles. Aucun essai physique ne résout ce manque logiciel.
