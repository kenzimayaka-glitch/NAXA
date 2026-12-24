# Bulk 7 Android — index de rattachement, sans additionner les captures

Base de preuves par identifiants issus des manifests de `qa/naxa-services/visual-bulk.sh`, pas par nombre de fichiers PNG.

| Identité de destination | Preuve de rendu | Nature |
|---|---|---|
| Les 15 destinations de référence | [archive interaction](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50774876793/artifacts/17425489175) | Base à rapprocher du registre historique, sans ajout |
| login, recovery | [public](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50774876793/artifacts/17427415584) | 2 destinations, variations langue/thème/police non additionnées |
| change-password, activity-setup (promoteur/personnel), legal-acceptance, discovery | [première connexion](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50774876793/artifacts/17427391697) | 4 destinations ; pages de découverte, variantes de rôle et dialogues ne majorent pas le total |
| CHARGES | [Charges](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50774876793/artifacts/17427295554) | 1 destination ; [Charges → Profil](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50791882839/artifacts/17434935451) est une preuve d’action, pas un autre rendu |
| CUSTOMER_PROMOTIONS, NOTIFICATIONS, TEAM, ORGANIZATION, NETWORK, SITES, WORKSTATIONS, SECURITY, SETTINGS, HELP, PROFILE, BILLING, SUBSCRIPTIONS, TAXES, TEAM_PERFORMANCE, AI_INSIGHTS, LIVECHAT | [manifest protégé](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50774876793/artifacts/17427046498) | 17 destinations indexées ; [Promotions variant corrigée](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50777970546/artifacts/17427598167) remplace la preuve correspondante sans ajout |
| Profil → Agenda, retour prédictif | [preuve de geste](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50774876793/artifacts/17427620315) | Interactions ciblées, ne prouvent pas les animations des autres destinations |
| En-tête | [preuve](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50791882839/artifacts/17434567168) | En-tête distinct, non compté comme destination |

Comptage cumulatif déclaré : 15 historiques + 24 premiers rendus = 39. Les mêmes identités entre deux archives ne sont pas additionnées et ni les fixtures locales ni les variations ne prouvent les états métier hébergés. Les preuves ne proviennent pas toutes du même APK ; accessibilité opérationnelle, transitions et scénarios d'erreur de toutes les routes demeurent à qualifier.
