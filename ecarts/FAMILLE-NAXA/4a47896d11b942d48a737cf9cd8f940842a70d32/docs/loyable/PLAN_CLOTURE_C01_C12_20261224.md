# Loyable — plan de clôture commerciale du 24 décembre 2026

Point de départ vérifié sur GitHub à 701e4f90. [Continuité Android](LOYABLE_ANDROID_LIVING_CONTINUITE.md) et [campagne Spark](../../.github/workflows/loyable-spark.yml).

Le candidat 31bea6e9 conserve 166 tests Node et 44 tests JVM réussis. Les 13 parcours instrumentés de c4a46cf0 sont historiques. L’APK de test ne contient pas la configuration Firebase et sa signature diffère du certificat public. Aucun résultat Test Lab retrouvé sur 701e4f90. Le workflow cible uniquement le PIN local. Ne pas compter les anciens résultats deux fois.

## Ordre et responsabilités

L’équipe technique pilote les quatre lots en parallèle. Les contrôles connectés des lots B et C dépendent des données et accès du lot A. Le lot D prépare la livraison dès le départ et ne publie qu’après les recettes. Le propriétaire conserve la transaction réelle et les validations physiques non reproductibles. Il intervient aussi si une console demande une autorisation personnelle.

| Lot | Réserve | Action et condition de clôture |
|---|---|---|
| A — intégration | C01 | Partir de main à jour, isoler les chemins Loyable et inventorier les dépendances partagées. Comparer les modifications uniques des deux côtés, ouvrir une PR limitée à Loyable et contrôler le diff. Exiger la preuve du candidat intégré sur main et une procédure de retour arrière. |
| A — accès | C10 | Préparer deux organisations fictives, bailleurs, locataires et délégués. Vérifier autorisation, refus inter-organisations, retrait des droits pendant une session et après reconnexion, accès aux documents et au cache. Aucune fuite ni opération acceptée après révocation. |
| B — paiement | C02 | Simuler succès, refus, attente, retard et double confirmation. Une transaction donne un seul crédit et un seul reçu. Vérifier ensuite un paiement autorisé et le rapprochement opérateur, registre central et abonnement. |
| B — abonnement | C03 | Conserver les preuves SQL du seuil de 72 h et de la révocation QR. Vérifier le transport FCM, la réception sur appareil, le clic, le destinataire et l’absence de doublon. Confirmer disparition du QR expiré, rejet de l’ancien lien et retour après renouvellement. |
| B — location | C04 | Jouer bailleur et locataire sur serveur de recette accessible aux appareils. Bien, bail, rattachement, échéance, déclaration, confirmation et quittance PDF/PNG. Comparer identifiants, soldes et historiques après reconnexion. |
| B — annonces | C05 | Vérifier brouillon, soumission, refus, correction, validation centrale, recherche, contact et retrait. Ne rien diffuser au public pendant la recette. Prouver la disparition des annonces retirées et la confidentialité des brouillons. |
| B — interventions | C06 | Tester signalement, affectation, devis, refus, reprise, clôture et escalade au support. Vérifier les droits, pièces jointes et historiques des deux parties. |
| C — interface | C07 | Inventorier les destinations par rôle et les états vide, chargement, erreur, succès et hors ligne. Confronter chaque parcours au prompt et aux dix références de mouvement. Joindre captures ou vidéos, retour prédictif annulé et terminé, conservation du contexte. |
| C — accessibilité | C08 | Tester langues disponibles dont RTL, thèmes, texte agrandi, mouvement réduit, ordre de focus, libellés, TalkBack, démarrage et fluidité. Définir les budgets de performance avant mesure. Conserver les mesures par appareil et isoler les vérifications humaines restantes. |
| C — résilience | C09 | Sauvegarder avec un compte Drive de recette et restaurer sur installation vierge. Comparer pièces et données, vérifier refus d’une archive invalide, coupure réseau, reprise, conflits et absence de double écriture. |
| C — parité | C11 | Comparer Android, Web et PWA par rôle, action et résultat serveur. Corriger les écarts, contrôler la préproduction puis vérifier la version effectivement publiée, le renouvellement du cache et les liens directs. |
| D — livraison | C12 | Vérifier la signature permanente en environnement protégé, Firebase, App Links et les empreintes des paquets. Installer puis mettre à jour sur appareil physique. Joindre résultats, version, empreinte et procédure de retour arrière. |

## Déblocage immédiat du lot A et de Test Lab

1. Vérifier les droits GitHub Actions, les déclencheurs et le journal du premier job. Une liste vide ne permet pas de diagnostiquer l’échec. En cas d’indisponibilité, exécuter les mêmes tests depuis un environnement autorisé et conserver les rapports.
2. Sur loyable-5a66e, vérifier Spark, quotas et API. Configurer une identité fédérée restreinte au dépôt et à la branche, le compte de test et un appareil disponible. Ne pas activer la facturation. Stopper avant soumission si le contrôle de gratuité échoue.
3. Lancer le PIN comme essai initial. Puis étendre les classes instrumentées aux parcours métier et remplacer les dépendances localhost par une recette isolée. Produire un paquet connecté à cette recette et équipé de Firebase. Ne jamais lancer une exploration automatique sur les comptes clients.
4. Utiliser les appareils virtuels pour la couverture large et réserver les physiques aux gestes, stockage, notifications et performances. Sur quota épuisé, conserver la file de tests et reprendre à la prochaine disponibilité gratuite.

## Décision de sortie

Pour chaque scénario, enregistrer le SHA, l’environnement, le rôle, la plateforme, l’appareil, les préconditions, le résultat attendu et observé, le journal ou la capture anonymisée et le verdict. Un défaut corrigé exige un rejeu ciblé puis la non-régression du périmètre touché.

Distinguer bloqué, à vérifier, échoué et validé. Les compteurs de couverture indiquent réussis, échoués, ignorés et non exécutés sur le total inventorié. Avant publication, vérifier que le diff final reste limité à Loyable et que les preuves correspondent au candidat livré. Après publication contrôlée, vérifier les versions servies et les parcours essentiels. Si une preuve obligatoire manque, conserver la réserve explicite.
