# NAXA 360 — continuité Android QA, 21 décembre

Candidat `00c018722ee7744dea2097be76389a07e658e927` : [50770231250](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50770231250), compilation Android, JUnit, lancement sans transport et 1/1 vraie recette Compose. La fixture de prévisualisation fournit un score valide ; la lecture sur un autre tenant enlève sa valeur immédiatement. Tous les comptes et résultats du scénario sont synthétiques. Le port est passif et l'application lancée normalement ne configure aucun endpoint.

Le run 50769477409 a échoué avant les tests sur HTTP 429 Maven Central. Le workflow corrige uniquement ce cas par une tentative sur l'autre hôte officiel, sans altérer les preuves. Les étapes Gradle et Android ont toutes réussi au rejeu.

Restant : qualifier le service de preview dans un environnement isolé autorisé (hôte et identité), recetter les refus et changements de tenant face au service, puis raccorder un catalogue d'indicateurs vérifiés et la lecture Android par rôle. La collecte, ses accusés, les écrans métier, la complétude UI/UX et le test physique ne sont pas validés par cette tranche. Aucun Web, PWA, backend ou déploiement modifié.

### Relecture et accessibilité du statut (fixture Android)

Ajout d’un statut qui annonce les changements d’état, et d’une relance explicite uniquement si une lecture est raccordée et indisponible. La fixture teste l’échec initial, l’absence de chiffre inventé, puis le succès de la relecture dans le même périmètre et le retrait du bouton. Aucun transport réel ajouté.

Résultat du candidat `84a00ddd639b835b3d27e53083e0b8f5ec969501` : [50771534265](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50771534265) vert (compilation, JVM, smoke, 2/2 Compose). Le composant expose une région active polie et une action de relecture en cas d'indisponibilité lorsque le lecteur existe. Cela ne vaut pas audit TalkBack sur téléphone réel ni transport hébergé validé.

### Bulk 1 — validation des refus et réponses obsolètes

Candidat testé `9fe99cecd60037789be01f1973aab0e92c4105e7` : [recette terminée](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50784144373), ouverture sans transport en refus par défaut, contrat JVM et **3/3 tests Compose sur émulateur API 35**. [Preuves de la recette](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50784144373/artifacts/17430249636) : un score hors unité du même tenant n’est pas affiché ; un refus 403 confirmé ne propose pas de nouvelle tentative.

Seulement des réponses injectées en recette. Pour continuer le Bulk 1 sans fixture redondante, il faut session Android vérifiée, adaptateur de transport autorisé et service de preview qui impose les droits tenant, unité et sujet ; aucune configuration dans le lanceur. Aucun compte, raccordement ou droit réel qualifié ; pas de clôture B9 ni de relance de recette pour la présente note seule.


### 22/12/2026 — gel direction UI/UX Android avant code
[Prompt maître](PROMPT_MAITRE_UI_UX_ANDROID_NAXA360.md) : 60 exigences CDC (51+CONFIG-01..09), 24 modules, 10 studios, 12 vues PERF06, 24 vidéos de référence transposées, charte 3+5, FR/EN/AR RTL, 5 onglets, UNSLOP. Head de départ 1938a0d20b18cc60c58e1329a505e11771e239be, candidat 7d952c80e0c66ae3fc1a7255930004ba7519415d [run 50849540258](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50849540258) success. Une seule destination cockpit passive, sept états, pas de transport réel; FIELD03, ORG07, CRM04 et PERF06 ouverts. Contre-audit documentaire : aucune destination future présentée comme existante, aucune preuve fixture assimilée à intégration, ne pas refaire preuve acquise, pas de CI/code lancé. Conception seule, reprendre sur mandat Mayak ; images HD groupées à sélectionner selon droits et authenticité. Aucun changement Web/PWA/main/production/coût. 


### 22/12/2026 — précision du mandat UI/UX
Exactement cinq onglets inférieurs, troisième onglet central visuellement mis en avant, vraie destination métier (Terrain (Contrats/abonnements dans le portail client)), jamais FAB ni sixième accès. Contraste et accessibilité préservés, animation brève sans déplacement, ordre existant maintenu si compatible. Clause normative ajoutée au prompt maître, uniquement documentation [skip ci]. Aucun code ni recette lancés.
