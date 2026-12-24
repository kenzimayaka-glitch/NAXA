# Bulk 4 Android — Bons, achats et stock

Les candidats ci-dessous sont distincts. Une recette ciblée verte ne vaut pas qualification de l'ensemble du parcours.

| Application | Candidat et contrôle | Observation vérifiée | Réserve |
|---|---|---|---|
| BootiK | [2eca0b9e / 50818562930](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50818562930) | Émulateur : trois scénarios. Bon lié à l'événement de réception et confirmation obligatoire ; quatre documents rouverts avec copies distinctes sur métadonnées synthétiques ; refus conserve le reste retourné et ne crée pas de reçu. | Aucun bon commercial signé ni acceptation/réception hébergée avec relecture autoritative démontrés par cette recette. |
| Kiosko | [3b009f26 / 50818559349](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50818559349) | Contrôle JVM exigé, puis huit scénarios émulateur sur données de test ; rejet d'un accusé lié à un autre site ou produit. | Pas de mise en stock ni de commande réelle modifiée, ni d'accusé confirmé par un service hébergé. |
| NAXA+ | [dcf02082 / 50818625430](https://github.com/audreymendomo23-netizen/NAXA/actions/runs/50818625430) | JVM : réexamen du solde de réception, rejet d'une répétition excédant ce solde et d'un transfert sans stock ; régressions de caisse express, sans encaissement. | Pas de double geste testé sur écran réel ni de persistance hébergée ; aucune opération réelle. |

Ne pas relancer une recette identique pour combler ces réserves. La prochaine preuve utile combine le geste Android et la relecture des quantités après un refus ou une répétition sur un service QA autorisé, sans fournir de faux accusé et sans toucher à la production.
