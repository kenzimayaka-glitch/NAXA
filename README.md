# NAXA+ et FAMILLE-NAXA

## Arbres de travail du 25 décembre 2026

- [NAXA+](integration/NAXA)
- [FAMILLE-NAXA](integration/FAMILLE-NAXA)

Les originaux du [point de reprise](https://github.com/kenzimayaka-glitch/NAXA/tree/b4cbc494325ac7b1ff322686c9a460d66a53dc90) restent dans sources, variantes et ecarts. Les workflows imbriqués ne sont pas actifs. Les autres branches de développement du compte Jobly restent indépendantes.

## Choix des versions

Les registres [NAXA+](integration/NAXA-choix.json) et [FAMILLE-NAXA](integration/FAMILLE-NAXA-choix.json) indiquent les chemins retenus et les alternatives. Chaque fichier conserve son contenu Git original. Les versions de référence priment, avec priorité aux branches Android cumulatives ou ciblées reconnues pour le module correspondant. Pour les chemins absents de la référence, le classement privilégie les branches ciblées, puis la date inscrite dans le nom de branche, les branches work et enfin l’ordre lexical. Ce classement ne garantit pas que chaque correctif exclusif à une autre version soit actif. Vérifier les parcours métier avant livraison.

## Supabase

| Projet | Versions | Correspondances SQL | Restituées depuis l’historique |
| --- | ---: | ---: | ---: |
| [NAXA+](integration/NAXA-sql.json) | 590 | 463 | 127 |
| [FAMILLE-NAXA](integration/FAMILLE-NAXA-sql.json) | 110 | 26 | 84 |

Les fichiers de [l’historique validé](integration/historique-valide) sont classés par projet et version. Les registres associent chaque version au fichier historique, à son empreinte SHA-256 et aux correspondances trouvées. Les scripts de supabase/migrations restent dans les originaux, hors des arbres intégrés, afin d’éviter un double passage. Ne pas rejouer cet historique en production. Les empreintes attestent le contenu enregistré, sans garantir la reconstruction d’une base vierge.

## Preuves GitHub Actions

- [Assemblage des sources et rapprochement SQL](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51686194844)
- [Contrôle des arbres et des versions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51686392840)
- [Écriture, relecture et suppression sur Workers et Pages](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51685550894)
