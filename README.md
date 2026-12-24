# NAXA+ et FAMILLE-NAXA

Cette branche rassemble les deux instantanés du 24 décembre 2026. La branche principale et les bases de production restent inchangées.

| Dossier | Provenance |
| --- | --- |
| sources/NAXA | NAXA+ au commit 3ec06d4eca3e98372211a3b2ed7393ecfd71f569 |
| sources/FAMILLE-NAXA | Applications de la famille au commit 69486e018aecf6c8e772f5ad62c5efa568061599 |
| variantes/FAMILLE-NAXA | Versions complémentaires, dont les variantes Android |
| ecarts | Fichiers des branches de travail, classés par dépôt, empreinte Git et chemin |
| historique | Instructions SQL enregistrées par Supabase, par projet et version |
| audit | Inventaires, correspondances entre les fichiers et leurs branches, versions et empreintes de migration |

Les index de branches dans les listes de fichiers commencent à zéro. Chaque index correspond à une entrée du tableau branches du même manifeste. Les fichiers de même chemin dont les contenus divergent sont conservés séparément. Les historiques SQL servent au rapprochement documentaire. Vérifier les dépendances et les éventuels conflits avant toute application à une base.

La copie exclut les sorties de compilation Android déjà générées, le dossier Jobly indépendant et les fragments de distribution de l’APK sur la branche de test NAXA+. Les workflows copiés dans les sous-dossiers restent inactifs. Les contrôles de parité sont exécutés sur GitHub Actions depuis la branche bulk/controle-20261224.
