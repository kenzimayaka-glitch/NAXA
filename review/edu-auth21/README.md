# NAXA Edu · Continuité de l’authentification Android

28 décembre 2026 · Branche dédiée `work/naxa-edu` · Révision préparée pour la version 0.7.1, code 21, sans signature de distribution.

## Point de départ

Le [dossier du code 20](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/d066a263702ef5dab4124fbee8a8e05b0e6c3e6a/docs/apps/campus237/CONTINUITE_CAMPUS237.md) reste la référence signée. Le [code source correspondant](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/tree/477ef1d82041821fe493adc0b9a55fe695be4fc0/apps/android/campus237) et le manifeste de recette ont servi à identifier le chemin réellement activé lorsque le portail est configuré. Depuis MainActivity, le bouton scolaire de CampusWelcome ouvre CampusSchoolEntry. La branche sans client ne représente pas cette connexion.

Dans le code 20, une colonne affichait le formulaire et une boîte de dialogue affichait l’aide. La photo, le logo superposé, les trois commandes en haut de cette vue et la transition liquide manquaient. Le champ de téléphone, le masquage, les CGU, la validation serveur, la protection des captures en production, le redimensionnement au clavier et le mode bord à bord existaient déjà. Ce constat provient des sources vérifiées de la version signée. Les images ci-dessous illustrent les phases de la nouvelle transition.

Le [prompt maître](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/477ef1d82041821fe493adc0b9a55fe695be4fc0/docs/apps/campus237/PROMPT_MAITRE_UI_UX_ANDROID_CAMPUS237.md) et la référence 04, page 4 du PDF Campus237-Preuves-references-video-20261222.pdf, ont guidé la lecture du clip Liquid Login de Code & Chill. Les 15 images examinées proviennent du clip vérifié dans VIDEOS. L’empreinte du PDF consulté diffère de celle mentionnée avant transfert dans le prompt. Les deux empreintes et celle du clip figurent au [manifeste](manifest.json).

## Comportement de la révision

- Une photo scolaire originale générée pour cette vue reste fixe derrière le logo transparent existant. Les commandes de langue, de thème et d’accès aux réglages d’accessibilité Android restent en haut. La connexion mémorise le thème et la langue. Elle reprend la préférence existante ou le français par défaut. L’anglais, le fulfulde et l’arabe avec écriture de droite à gauche restent disponibles.
- Le panneau du bas change de contenu sous une courbe dessinée en Compose. Le recouvrement dure 185 ms et le dévoilement 245 ms. Le retour inverse le mouvement. L’exploration tactile ou les animations système désactivées entraînent un changement immédiat. Aucun média animé ou sonore n’est embarqué.
- Le passage entre connexion et aide conserve les champs en mémoire et masque à nouveau le secret. Les erreurs sont signalées en rouge. Les CGU restent ouvrables dans leur feuille de lecture. Le profil et la récupération restent soumis aux autorisations du portail. Le formulaire de récupération utilise des commandes de visibilité par champ. Une révocation retire immédiatement les champs protégés.
- L’aide hors session explique la procédure existante. Seul un appareil déjà autorisé peut ouvrir la récupération sous session. Les règles de validation du code et du nouveau mot de passe restent en vigueur. Aucun compte public, fournisseur d’identité, droit ou canal d’envoi supplémentaire.

## Vérifications ciblées

Le laboratoire utilise la variante de test du client Android, une configuration sans adresse de production et des réponses synthétiques pour les cas de refus et de révocation. Le premier test entre par l’activité et le bouton scolaire. Les scénarios de refus et de révocation montent directement le composant avec un transport de test.

[Premier passage Jobly](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/52333868807/job/161859571625) · `54b721b4` · 3 tests sur 3 réussis sur chacune des API 26 et 35. Les contrôles couvrent la stabilité du cadre, les quatre langues, le thème après recréation, le premier Retour qui ferme le clavier, la conservation de la saisie, le masquage au retour de l’aide et un refus simulé. La capture intermédiaire couvrait presque tout le panneau. La révision suivante avance la prise de vue et améliore aussi le contraste du bouton inactif.

[Second passage Jobly](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/52335453611/job/161864989750) · [révision 1c07df2f](https://github.com/kenzimayaka-glitch/NAXA/tree/1c07df2fe36881b344a9259e4f0c941126319cd0/review/edu-auth21/apps/android/campus237) · 3 tests sur 3 réussis sur chacune des API 26 et 35. Le premier contrôle compare les pixels au-dessus du panneau, ses limites et la présence simultanée de la courbe et du fond clair pendant le mouvement. Le deuxième vérifie le masquage indépendant et la disparition des champs lors de la révocation d’une session synthétique. Le troisième vérifie l’aller et le retour avec l’échelle d’animation système à zéro.

Les deux passages ont vérifié 149 fichiers de la même base Audrey avant d’appliquer leurs modifications respectives. Les résultats du premier passage restent attribués à sa révision. Aucun test global n’a été relancé.

### Mouvement du panneau de connexion et d’aide

API | Connexion | Aller à 112 ms | Aide | Retour à 112 ms
--- | --- | --- | --- | ---
26 | ![Connexion 26](proof/26-before.jpg) | ![Aller 26](proof/26-during.jpg) | ![Aide 26](proof/26-after.jpg) | ![Retour 26](proof/26-reverse.jpg)
35 | ![Connexion 35](proof/35-before.jpg) | ![Aller 35](proof/35-during.jpg) | ![Aide 35](proof/35-after.jpg) | ![Retour 35](proof/35-reverse.jpg)

### Préférences lors du premier passage, avant correction du contraste du bouton

API | Thème sombre après recréation | Arabe
--- | --- | ---
26 | ![Thème 26](proof/26-theme.jpg) | ![Arabe 26](proof/26-arabic.jpg)
35 | ![Thème 35](proof/35-theme.jpg) | ![Arabe 35](proof/35-arabic.jpg)

## Limites et reprise

Les clichés sont pris dans la racine Compose de la variante de test. Ils ne mesurent ni le rendu des barres du constructeur ni le comportement d’un lecteur TalkBack réellement activé. Les aperçus JPEG sont réduits. Les empreintes des PNG originaux et les dates d’expiration des archives Jobly sont consignées séparément. La preuve de stabilité pixel par pixel porte sur l’aller connexion vers aide. La géométrie est également contrôlée au retour.

Le code 20 signé reste privé avec son kit physique inchangé. Le bilan métier reste à 54 exigences prouvées en laboratoire sur 79 et 25 partielles. Aucun essai Honor, paiement, SMS, établissement réel, raccordement de visioconférence, changement de production ou travail Web et PWA dans ce lot.

Après la réservation du circuit de signature, reporter uniquement les dix fichiers sous [apps/android/campus237](apps/android/campus237) de ce dossier aux mêmes chemins sur la source Audrey `477ef1d82041821fe493adc0b9a55fe695be4fc0`. Vérifier les empreintes avant et après report. La branche Jobly repose sur une base plus ancienne et ne doit pas être fusionnée en bloc. Garder la configuration de production, l’identifiant du paquet et le certificat historique du code 20. Exclure la configuration de test de toute livraison. Vérifier ensuite la signature et la mise à niveau sans suppression des données avant toute modification du kit physique. La distribution commerciale reste ouverte.
