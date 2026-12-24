# NAXA Services · Fiche unique de test sur matériel

**Préparation uniquement. Aucune installation demandée.** Candidat logiciel aaacb32e, version de développement 0.2.0 (2). Version à installer lors du test groupé en attente de qualification et de signature autorisée. Reporter ici le SHA exact, le numéro et l’empreinte de l’APK retenu avant toute installation. Les essais ci-dessous n’ont pas été exécutés sur les appareils de Mayak.

Prévoir deux téléphones Android autorisés, dont un modèle courant de faible puissance, un compte promoteur et un compte salarié de recette, un second site réservé au promoteur, une imprimante compatible et une connexion mobile. Utiliser des données de démonstration et des identifiants de recette. Aucun transfert d’argent. Pour chaque essai, noter l’heure de Douala, l’appareil, la version Android, le résultat et une preuve expurgée.

| Parcours | Manipulation à grouper | Résultat attendu |
|---|---|---|
| Prise de poste | Autoriser puis refuser les permissions, revenir de l’arrière-plan, recommencer le pointage sur le site affecté. | Refus expliqué et récupérable. Aucun pointage fictif, dupliqué ou attribué à un autre site. |
| Appareils et révocation | Ouvrir le même site sur les deux appareils. Retirer le droit du salarié depuis le compte responsable puis reconnecter le salarié. | Le compte révoqué ne relit plus les informations protégées. Les opérations en attente restent cloisonnées. |
| Rappels et notifications | Créer un rendez-vous de recette sur le premier appareil, mettre le second en veille, tester avec autorisation puis refus des notifications. Déconnecter le profil. | Le bon destinataire reçoit une seule alerte autorisée. Un appui ouvre le bon dossier. Après révocation aucun contenu ne fuit. |
| Caisse et imprimante | Sur une vente de recette autorisée, comparer la référence, le canal et le montant du PDF au justificatif physique. Interrompre la connexion à l’imprimante puis relancer l’impression. | Le papier correspond au PDF. Une nouvelle impression ne crée aucune opération. Mobile Money déclaré ne modifie pas les espèces. |
| Gestes et lecture | Avec TalkBack puis les animations réduites, parcourir les cinq onglets et le tiroir, interrompre un retour au milieu d’un formulaire, reprendre hors ligne. Tester le moteur vocal local installé puis indisponible. | Focus, annonce des montants et statuts, brouillons, site et position préservés. Une lecture s’arrête en arrière-plan. |
| Réseau et autonomie | Saisir un rendez-vous et un ticket en mode avion, redémarrer, rétablir la connexion puis relire sur le second appareil habilité. | Une seule opération par référence, pas de doublon, état d’attente explicite et refus récupérable. |

Cette fiche ne couvre ni les autorisations de publication, ni les visas juridiques et comptables, ni les preuves serveur ou logicielles manquantes. Les contrôles réalisables par émulation restent à la charge de la recette autonome.
