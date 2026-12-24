# NAXA Services : qualification des interactions du candidat commun

Base de l’audit : `73b43fcdd5ea495b9e5f3db6f483f606cf28d4c7`. Aucun changement de l’application et aucune nouvelle preuve de résultat à l’écriture de cette recette.

## Recette autonome ajoutée

Sur le couple APK/instrumentation du même candidat, en émulateur hors réseau, utiliser `NS_RECIPE_APK_DIR=.recipe-apks bash qa/naxa-services/interaction.sh`. Les deux tailles de police (100 % et 150 %) doivent produire un journal et un marqueur écrit seulement après les assertions. Les cinq onglets, l’état sélectionné, les cibles d’au moins 48 dp et les libellés accessibles du tiroir et du menu sont vérifiés sur le workspace Compose. Le promoteur de recette ouvre le profil depuis un onglet de travail, revient à l’accueil puis retrouve le profil dans la pile de son onglet. L’envoi d’un début et d’une progression suivis d’une annulation conserve la route et le nombre de navigations ; la validation suivante dépile une seule fois.

## Preuves qui doivent rester ouvertes

| Contrôle | Risque restant et preuve attendue |
|---|---|
| Navigation et rôles | La recette utilise un profil promoteur fictif. Vérifier sur les jeux de recette de chaque rôle les onglets, le menu et les refus, après changement de site, retrait de droit et lien entrant. Les restrictions d’interface ne prouvent pas une autorisation serveur. |
| Predictive Back | Le dispatcher exercé ne remplace pas un geste de bord Android. Enregistrer le démarrage depuis la sous-page, l’aperçu de la bonne destination, l’annulation à mi-geste et la confirmation. Rejouer aussi avec clavier, tiroir, panneau et formulaire modifié. `adb input keyevent BACK` ne qualifie pas la progression gestuelle. |
| Navigation 3 et transitions | Vérifier la présence de Navigation 3 dans le DEX du même APK, puis les interactions sur cet APK. Les captures finales ne qualifient ni la fluidité ni la continuité ; vidéos dans les deux sens, avec interruption et réduction des animations. Vérifier conservation du scroll et du brouillon, qui ne sont pas prouvés par la seule pile de routes. |
| TalkBack | Les libellés et cibles sont un précontrôle. Sur un émulateur doté de TalkBack ou un appareil disponible, vérifier ordre des annonces, sélection des onglets, portée du focus dans le panneau et retour du focus au déclencheur, navigation et actions à texte agrandi. Ne pas reporter au test physique ce qu'un émulateur équipé permet. |
| Registre visuel | Relier chaque preuve au même commit et à l’APK certifié ; un test d’interaction ne qualifie pas une nouvelle destination parmi les 39. Séparer appareil physique, autorisations externes, preuve hébergée et campagne commerciale. |

Les seules opérations réellement impossibles sans appareil de Mayak vont dans la fiche groupée. Les recettes logicielles ou preuves de mouvement non exécutées restent ouvertes, même si une compilation ou une campagne visuelle passe.
