# Bulk 8 — clôture autonome Android : naxa360

Candidat applicatif exact : `7d952c80e0c66ae3fc1a7255930004ba7519415d` sur `qa/naxa360-android-native-slice-20261221`.

| Obligation | Preuve et limite |
| --- | --- |
| Accès non configuré | L’APK réel doit afficher son écran natif sans transport ; aucune donnée métier exposée. |
| Navigation / reprise | Touche retour système, réouverture réelle et comparaison des libellés ; pas de geste prédictif déclaré. |
| Réponses périmées et refus | Trois scénarios Compose cumulés, sources synthétiques. Pas de contrat hébergé ni de traitement hors ligne. |
| Visuel | Une destination native ; capture initiale et variante sombre à texte 150 %, sans les compter deux fois. Pas de TalkBack, mouvement métier ou couverture multilingue attestés. |

[Campagne cumulative](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50849540258) : première tentative réussie ; deuxième tentative demandée pour le Bulk 8, résultat en attente lors de cette note. [Archive émulateur de la première tentative](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50849540258/artifacts/17457773899).

## Réserves non clôturées

FIELD-03 : tournées et pointage terrain ; ORG-07 et CRM-04 : devis, factures et opérations autorisées ; PERF-06 : pilotage et exports réellement calculés. Leur source autoritative Android n’est pas raccordée à cette tranche. Reste à traiter dans le lot B9 déjà identifié : ne pas créer de recours Web, ne pas substituer de données synthétiques et ne pas déclarer la clôture globale. Production et matériel non sollicités.
