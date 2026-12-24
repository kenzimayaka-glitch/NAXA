# Bulk 8 — clôture autonome Android : my-naxa

Candidat applicatif exact : `31160083bce9b085536eb19cb5a0250d697536f3` sur `qa/my-naxa-android-native-slice-20261221`.

| Obligation | Preuve et limite |
| --- | --- |
| Accès non configuré | L’APK réel doit afficher son écran natif sans transport ; aucune donnée métier exposée. |
| Navigation / reprise | Touche retour système, réouverture réelle et comparaison des libellés ; pas de geste prédictif déclaré. |
| Réponses périmées et refus | Trois scénarios Compose cumulés, sources synthétiques. Pas de contrat hébergé ni de traitement hors ligne. |
| Visuel | Une destination native ; capture initiale et variante sombre à texte 150 %, sans les compter deux fois. Pas de TalkBack, mouvement métier ou couverture multilingue attestés. |

[Campagne cumulative](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50849545880) : première tentative réussie ; deuxième tentative demandée pour le Bulk 8, résultat en attente lors de cette note. [Archive émulateur de la première tentative](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50849545880/artifacts/17458704577).

## Réserves non clôturées

CRM/KYC, support terrain, gestion d’affectations, tableaux de pilotage et lecture des souscriptions/commissions par les seules habilitations prévues. Le profil BA ne peut pas confirmer un paiement. Leur source autoritative Android n’est pas raccordée à cette tranche. Reste à traiter dans le lot B9 déjà identifié : ne pas créer de recours Web, ne pas substituer de données synthétiques et ne pas déclarer la clôture globale. Production et matériel non sollicités.
