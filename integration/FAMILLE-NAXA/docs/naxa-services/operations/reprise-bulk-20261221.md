# NAXA Services Android — reprise et recette groupée du 21 décembre 2026

Candidat de départ : `73b43fcdd5ea495b9e5f3db6f483f606cf28d4c7` (inclut le correctif Découverte à texte agrandi). Sources : [prompt maître](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/f21e4115144efcd7f72799ec8345384b74bf57f2/apps/naxa-services/PROMPT_MAITRE_UNIFIE_UI_UX_ANDROID.md), [vidéos](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/tree/main/VIDEOS).

| Lot | Périmètre avant modification | Non-régression requise |
| --- | --- | --- |
| En-tête | Activité Android, fenêtre du menu ⋮, tiroir, thème, contexte de l’onglet et barre d’état native. Le journal d’échec s’arrête avant le sombre ; il ne prouve pas un défaut du rendu sombre. | Vérifier le retour natif, la fermeture du menu, le maintien de l’onglet, les deux traits, le scroll et la géométrie en clair/sombre, à 100 % et 150 %. |
| FR/EN | Libellés affichés dans les destinations protégées, navigation partagée et contenus statiques associés ; aucun droit ni contrat de données concerné. | Tester les titres depuis le vrai Compose dans les deux langues et conserver la couverture des destinations et rôles du rejeu précédent. |
| Captures et Découverte | Émulateur de qualification, alertes système, première connexion et positions des actions sur affichage étroit ou à 150 %. Le bandeau Pixel Launcher est extérieur à l’application ; une alerte NAXA Services reste un échec. | Conserver le parcours, les huit variantes et les libellés ; refuser une capture polluée au lieu de la publier comme preuve. |
| Navigation, mouvement et accessibilité | Navigation commune et sémantique des commandes ; distinguer contrôle automatisé, preuve vidéo/rendu et usage TalkBack. | Préserver les cinq onglets, leurs actions accessibles et le retour sans mutation métier ; ne pas assimiler le dispatcher simulé à un geste physique ni la sémantique à TalkBack. |
| Connexion et Charges | Rejeu de non-régression sur le même binaire : écrans publics sans envoi et accès Charges avec comptes de recette. | L’authentification hébergée et les transactions réelles ne font pas partie de ces preuves. |

## Clôture

Une seule compilation du candidat, validation de la paire d’APK et recettes indépendantes lancées en parallèle. La couverture publiée reste **15/39** tant que les nouvelles preuves n’ont pas été examinées et inscrites au registre. La compilation n’est pas une preuve de rendu. Ne pas inférer la parité commerciale, couvrir séparément les mouvements ou états non démontrés et ne solliciter aucun essai physique intermédiaire. Aucune modification de `main`, du Web, de la PWA ou de la production.
