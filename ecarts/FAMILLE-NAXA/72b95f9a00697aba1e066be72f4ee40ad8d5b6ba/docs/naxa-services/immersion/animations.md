# Contrat d’animation et état des preuves

Les valeurs de durée décrivent le code ou, pour les éléments ouverts, la cible du mandat. Les contrôles de rendu s’attachent au candidat aaacb32e. Une apparition dans une capture ne prouve ni la fluidité ni la durée d’une animation.

| N° | Indicateur et donnée | Déclencheur et représentation | Limites et vérification |
|---|---|---|---|
| 1 | Compteur d’activité, rendez-vous et tickets | Entier modifié, chiffres tabulaires sur 240 ms. La sémantique donne le résultat exact. | Les sommes en FCFA restent immédiates. Mesurer les changements rapprochés. |
| 2 | Objectif de période approuvé | Barre violette sur 380 ms, prévision divisée par l’objectif. | Un objectif absent ne devient pas zéro. Contrôler les valeurs supérieures à la cible. |
| 3 | Réalisation financière | Arc cobalt depuis midi sur 460 ms, vert quand la réalisation atteint la cible. Le texte peut dépasser 100 %. | Tests de fraction, absence de cible et dépassement. Reste à mesurer sur une mise à jour reçue. |
| 4 | Demi-jauge | Aucun seuil de performance n’a été déduit des références graphiques. | Dépend d’une échelle métier configurée. Aucun seuil artificiel. |
| 5 | Volume vertical | Non retenu pour les sommes ou les comptages sans capacité connue. | Variante facultative, sans oscillation permanente. |
| 6 | Progression par états | Le trait entre les quatre repères suit uniquement les changements validés localement. | Les états inconnus ne créent pas de segment. La preuve de synchronisation est distincte. |
| 7 | Courbe quotidienne | Révélation sur 520 ms des ventes locales enregistrées, détail au toucher. | Les jours antérieurs au premier enregistrement sont exclus. La couverture du téléphone ne prouve pas celle de tous les sites. |
| 8 | Mini-courbe | Pas de valeur favorable attribuée par le seul signe d’un écart. | Variante compacte encore ouverte. |
| 9 | Barres mensuelles et annuelles, comparaison par site | Croissance sur 380 ou 360 ms depuis l’origine. Libellés fixes et comparaison avec les montants affichés. | La série de ventes est non négative. Ne pas extrapoler aux flux signés. |
| 10 | Répartition empilée | Sur petite largeur ou texte agrandi, les parts se remplissent sur une même ligne. La somme est immédiatement lisible. | Vérifier les canaux absents, les très grands montants et la sélection avec lecteur d’écran. |
| 11 | Secteurs pleins | Pour la ventilation par canal, le centre sert au montant. Le choix est l’anneau. | Variante pleine non réalisée. |
| 12 | Anneau des ventes locales | Balayage sur 480 ms. Cobalt pour les espèces et violet pour Mobile Money déclaré. Le centre donne la part ou le total. | Une vente déclarée ne constitue pas une confirmation opérateur. Le rapprochement hébergé demande sa propre preuve. |
| 13 | Calendrier d’intensité | Sur 14 jours, le bleu traduit la proportion du maximum local. Un tiret signale l’absence de données. Un jour couvert à zéro est daté. | Contrôle du jour manquant, du zéro et du changement de représentation. Contrôle visuel du mois à cheval à compléter. |
| 14 | Étapes du ticket | Reçu, en cours, prêt et retiré. Le trait atteint le nouvel état en 250 ms. La coche marque une étape franchie. | Vérifier une seconde pression sur la même version du ticket puis relire les trois changements. |
| 15 | Chronologie | Le motif et l’heure locale restent lisibles. La ligne se révèle sur 260 ms, la remise est verte. | Pas d’intervenant ajouté si les droits ne permettent pas sa divulgation. Mesurer l’arrivée d’un événement en cours de lecture. |
| 16 | Attente et confirmation | La caisse conserve le contexte. Les anciens paiements en attente portent un libellé ambre. Le PDF distingue annulation, attente et encaissement déclaré. | Contrôler la reprise distante. Une préférence de réduction du mouvement ne doit jamais changer le montant. |
| 17–18 | Carte et trajet | Aucun flux autorisé de livraison en temps réel n’a été établi dans les parcours inspectés. | Condition non remplie. Les adresses clients et le pointage ne sont pas réutilisés pour simuler une trajectoire. |

## Comment lire les mesures

Les douze vidéos ont été décodées en entier, soit 7 849 images pour 261,63 secondes. Pour les observations visuelles, deux séries de six et vingt-quatre images par clip ont servi au repérage des passages. La différence entre deux images est la moyenne des écarts absolus sur une grille de luminance 90 × 160. Le fichier mesures-references.csv donne les empreintes et les variations relevées. Ces chiffres ne donnent pas la durée de chaque geste.

Les repères de la recette sont calculés avec les horodatages de la vidéo Android. Ils utilisent une comparaison de luminance réduite en ignorant les barres système et en accentuant la zone du ticket pendant les quatre étapes. Les vidéos de l’émulateur ont une cadence variable. Les repères localisent des états reconnaissables et ne constituent pas une mesure de fréquence d’affichage du téléphone.

Les 35 couples du fichier contrastes.csv couvrent les fonds unis et les teintes de texte principales, dont les variantes ambre et vert. Le minimum calculé est de 4,83 pour 1. Restent les photographies, les superpositions, les états désactivés, les transitions et les contrôles personnalisés.
