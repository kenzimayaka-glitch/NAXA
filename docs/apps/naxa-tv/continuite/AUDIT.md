# Audit contradictoire NAXA TV · 25 décembre 2026

[Continuité](../CONTINUITE_NAXA_TV.md) · [Sources figées](https://github.com/kenzimayaka-glitch/NAXA/tree/9ad70e1a7dac8673ada5669c5876b528d568761e) · [Références vidéo](VIDEOS.md)

**🔴 Sortie globale bloquée.** Le contrôle porte sur la branche work/naxa-tv. Les sources applicatives sont celles de 5f4a560d. Les acquis sont conservés dans leur périmètre initial. Aucun résultat sur émulateur, mire, identité simulée ou serveur isolé ne vaut preuve de production.

[Détail des lots de recette regroupés](LOTS.md)

## Registre du cahier et du prompt

Les repères renvoient aux lignes originales, y compris contraintes, lots, propositions et décisions historiques. La numérotation des lignes ne constitue pas un nombre d’exigences indépendantes. Les regroupements multi-critères restent ouverts tant que toutes leurs conditions ne sont pas démontrées. Lire en complément les variantes des 207 parcours et les 420 associations. Le périmètre de mise à jour s’arrête à NAXA TV.

- [CDC §§1–13](CDC-13.md) · 51 entrées
- [CDC §§14–23](CDC-23.md) · 42 entrées
- [CDC §§24](CDC-24.md) · 100 entrées
- [CDC §§25–30](CDC-30.md) · 80 entrées
- [CDC §§31–41](CDC-41.md) · 75 entrées
- [Prompt maître §§1–15](PROMPT-15.md) · 85 entrées

## Contre-exemples décisifs

| État | Ce que les sources établissent | Ce qui reste à prouver |
|---|---|---|
| 🟢 Structure | 207 IDs de parcours, 252 interfaces, 420 couples. Le prompt §14 étend le §13. | Garder la matrice initiale et ses extensions dans la même traçabilité. |
| 🟡 Navigation | [MainActivity.kt](../../../../app/src/main/java/cm/naxa/tv/MainActivity.kt) contient cinq onglets, NavDisplay et une pile remember. | Restaurer au même endroit après destruction, changement de fenêtre et retour prédictif. |
| 🔴 Identité visuelle complète | Le JPG de référence figure dans les documents. L’accueil Android affiche des cartes textuelles. | Prouver affiches distantes, renouvellement, identité entre liste et fiche, trois langues et thèmes. |
| 🟡 Consommation | Le mode Éco limite la vidéo à 854 × 480 et 700 kbit/s. | Mesurer les octets consommés pour chaque profil du CDC §4, y compris repli et audio. |
| 🔴 Intervention Android native | [Le manifeste](../../../../app/src/main/AndroidManifest.xml) ne demande ni CAMERA ni RECORD_AUDIO. [Le client Web](../../../../web/guest.mjs) offre un choix après invitation. | Ne pas attribuer la capture Web à Android. Vérifier les deux permissions, le consentement et les refus en application. |
| 🟡 Jeux | Les quiz chronométrés et la coupe privée de morpion ont des preuves différentes. | Les distinguer des équipes, des salons publics, de la voix et de la simultanéité TV/jeu. |
| 🔴 Catalogue de jeux complet | Pas de preuve suffisante pour P167–170, P172, P175, P179 et P184. | Échecs, lettres, poker amical, dames, Songo, belote, mots croisés et devinettes attendent chacun règles, parties et clôture. |
| 🟡 Administration | Les droits de studio sont testés sur serveur isolé. | Le compte Régisseur doit aussi contrôler chaque opération publicitaire. Exercer les refus avec les autres rôles et après révocation. |
| 🔴 Mise en ligne | Le dernier constat documenté du projet partagé ne montrait pas la migration. | Relever l’état hébergé avant action. Le test SQL isolé préserve les autres applications mais ne décrit pas la production. |
| 🔴 Mise à jour distribuée | [Updates.kt](../../../../app/src/main/java/cm/naxa/tv/Updates.kt) contrôle paquet, version et signatures. adb remplace un debug dans la recette. | Prouver distribution signée, autorisation utilisateur et conservation effective de la session. |

## Contrôle par famille

Les statuts de parcours incluent les acquis de code. Le nombre de couples avec recette ne compte qu’une fois chaque couple. Le tableau ne cumule pas les périmètres des modules F01 à F17.

| Famille | 🟡 Parcours | 🔴 Parcours | Couples avec recette partielle | Couples avec code seul | Tous les couples |
|---|---:|---:|---:|---:|---:|
| [Accès & identité](P001.md) | 5 | 3 | 8 | 0 | 19 |
| [Accueil TV et recherche](P009.md) | 6 | 3 | 0 | 4 | 15 |
| [Lecteur multimédia commun](P016.md) | 2 | 12 | 0 | 2 | 30 |
| [Guide, agenda et replay](P024.md) | 5 | 0 | 4 | 1 | 12 |
| [Cinéma, séries et Ma soirée NAXA](P029.md) | 0 | 8 | 0 | 0 | 16 |
| [Économie data et téléchargement](P036.md) | 5 | 2 | 0 | 3 | 15 |
| [Traduction et accessibilité linguistique](P041.md) | 0 | 5 | 0 | 0 | 9 |
| [Radio et podcasts](P046.md) | 1 | 4 | 0 | 1 | 10 |
| [Musique](P051.md) | 0 | 4 | 0 | 0 | 9 |
| [Sport](P055.md) | 0 | 7 | 0 | 0 | 13 |
| [NAXA Play](P061.md) | 23 | 33 | 16 | 8 | 145 |
| [NAXA Live, événements et watch party](P067.md) | 6 | 4 | 2 | 3 | 17 |
| [Stories, actualités locales et promotion](P072.md) | 0 | 5 | 0 | 0 | 9 |
| [Mon espace, famille et support](P077.md) | 11 | 15 | 9 | 3 | 49 |
| [NAXA One et radio propre : production d'antenne](P092.md) | 6 | 6 | 5 | 0 | 16 |
| [NAXA Régie : cycle campagne](P099.md) | 0 | 6 | 0 | 0 | 7 |
| [My NAXA : sources, droits et opérations](P105.md) | 6 | 6 | 0 | 0 | 21 |
| [NAXA Audience 360](P115.md) | 0 | 8 | 0 | 0 | 8 |

## Recettes GitHub Actions relues

Le résultat ci-dessous est celui de l’exécution référencée. Aucun nouveau test lancé. Les onze conclusions ont été relues sur GitHub. Les essais échoués avant une tentative réussie ne sont pas comptés comme des réussites supplémentaires.

| Exécution | SHA | Tentative | Conclusion |
|---|---|---:|---|
| [51697033939](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697033939) | 32ac0932 | 1 | 🟢 success |
| [51698184818](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51698184818) | 823785b1 | 1 | 🟢 success |
| [51698259057](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51698259057) | 1492bf71 | 1 | 🟢 success |
| [51697475114](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51697475114) | e9de2735 | 1 | 🟢 success |
| [51702967681](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51702967681) | 02fd4fbf | 3 | 🟢 success |
| [51703318027](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51703318027) | 57d23b0e | 2 | 🟢 success |
| [51729374990](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51729374990) | 5f4a560d | 1 | 🟢 success |
| [51700636837](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51700636837) | 0c515a5c | 1 | 🟢 success |
| [51701446623](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51701446623) | 555c6304 | 1 | 🟢 success |
| [51679746961](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51679746961) | 894998c5 | 1 | 🟢 success |
| [51700021298](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51700021298) | 1fb58fd7 | 1 | 🟢 success |
