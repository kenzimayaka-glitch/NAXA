# NAXA Services · Scénarios de mouvement

Révision aaacb32e. Les durées de conception sont des cibles. Les captures référencées sont celles de la recette Android, avec un site de test Akwa, une base en mémoire et un promoteur pressing. Les données illustratives restent hors production.

## Du planning au retrait

| Déclencheur | Continuité et entrée | Sortie, interruption et retour | Mouvement réduit | Référence et preuve |
|---|---|---|---|---|
| Sélection Agenda | Conserver le site. L’indicateur s’élargit en 190 ms et le texte change de couleur en 180 ms. Le bouton reste fixe. | Le nouvel appui sur l’onglet courant conserve sa pile. Vérifier le retour après destruction du processus. | La destination et le libellé actif restent lisibles directement. | Sabir Developer. AGENDA et booked. |
| Réserver | Le panneau de saisie couvre la partie basse du planning. Le site et Fermer restent visibles. | Fermer ou glisser vers le bas ne valide rien. Une réservation concurrente doit conserver le brouillon. | Présenter le panneau sans parcours spatial prolongé. | Zee Palm Labs. AGENDA-sheet. Conflit vérifié dans le dépôt local de données, geste de conflit à filmer. |
| Nouveau ticket | Maintenir le site et le poste. Le client, les articles et l’acompte précèdent l’enregistrement. | Retrouver la liste après fermeture. Le geste de fermeture reste indépendant du bouton métier. | Champs et titre fixes. | Code & Chill. PRESSING-sheet et PRESSING. |
| Mise en traitement | Le ticket conserve son numéro. Le premier segment passe au vert, l’étape active reste bleue. | Une copie ancienne ne peut pas avancer une seconde fois. Aucun événement n’est créé pour ce rejet. | Statut écrit, coche et date suffisent. | DailyFlutterUI Live Tracking. received et processing. |
| Linge prêt puis retrait | Après chaque écriture locale, relire le statut et les événements. La ligne rejoint la nouvelle étape en 250 ms. La marque du nouvel événement se trace en 260 ms. | Le retour à la liste ne doit pas répéter la remise. Le test local vérifie trois changements. L’historique distant reste distinct. | Statut et historique daté de Douala immédiatement accessibles. | ready et pickup. Le film montre des écritures injectées par la recette et leur rendu. |
| Encaissement | Préserver le total et la référence. Le reçu distingue déclaration manuelle, attente historique et annulation. | La fermeture, l’export et l’impression ne doivent pas créer de vente. | Afficher le montant exact dès la première image. | Flutter Billing App. CASH, register, PDF de recette FR et EN. L’impression réelle est séparée. |

## Navigation et analyse

| Déclencheur | Continuité et entrée | Sortie et interruption | Repli | Preuve |
|---|---|---|---|---|
| Ouverture du tiroir | Panneau et voile Material, compte, rôle, établissements et destinations autorisées. | Retour Android vers le contenu précédent. Le geste depuis le bord fermé est réservé au système. | Bouton nommé en français et anglais. | drawer. Restent la progression tactile, le focus et l’annulation. |
| Changement de thème | Conserver les données et le contexte en inversant les surfaces. | Le retour ne modifie ni le compte ni le site. | Le thème se lit sans lampe. Cette préférence facultative est désactivée par défaut. | DailyFlutterUI Dark Mode. home, dark et cash-en. |
| Retour prédictif | Navigation 3 sur la pile isolée. La variante commune utilise un aperçu textuel et la progression système. | L’annulation ne dépile rien. Un geste terminé ne doit pas confirmer de modification. | Retour système et fermeture explicite des panneaux. | Contrôle vidéo à produire pour demi-geste, clavier et lien direct. |
| Exploration du bilan | Conserver la source, l’unité et la date. Le calendrier des ventes présente quatorze jours avec un chiffre lisible au toucher. | Conserver la date lorsqu’elle reste dans la période. Une date antérieure à la première vente locale reste inconnue. | Valeurs et liste textuelle disponibles. | Test Compose du calendrier. Vidéo de changement de période ouverte. |
| Canaux du mois | Anneau des parts ou barre empilée sur largeur réduite. Un bouton par canal donne montant et part. | Le total revient à la désélection. Aucun montant provisoire. | Légende textuelle indépendante du balayage. | Qualification dynamique avec données de plusieurs sites ouverte. |
