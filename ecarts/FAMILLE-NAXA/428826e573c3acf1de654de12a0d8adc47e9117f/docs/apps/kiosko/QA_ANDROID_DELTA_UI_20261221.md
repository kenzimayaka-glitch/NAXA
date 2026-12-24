# QA Android native — suite ciblée kiosko

Base `611798878113f8e1a394b3f8f24cf887a3a29027`, [recette précédente](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50771104013). Mise en recette sur `qa/kiosko-treasury-android-20261221` ; ne pas assimiler le lancement à un succès.

Rendre distincts les montants enregistré/compté et l’écart dans le journal Android, sans afficher d’identifiant technique, sans inventer de valeur absente. Recette Compose de projection journal : signes et libellés exacts, motif absent, métadonnées non exposées. Pas de preuve opérateur/export SAF, de paiement, de SMS ni d’hébergement.

Aucune fusion, signature, production ou modification Web/PWA. Le registre exhaustif ne change pas de périmètre.

- [Échec f500b524](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50777164479) : HTTP 429 Maven Central lors de la résolution des dépendances de l’APK de test, avant l’émulateur. La CI réessaie les mêmes tâches au maximum deux fois avec temporisation, uniquement sur ce signal ; aucun changement d’assertion, de dépendance ou de code produit. Verdict du rejeu en attente.

## Bulk 1 — Accès Android

Après le [rejeu 429 réussi](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50782797559), Bulk 1 : le remplacement du fournisseur de session réinitialise immédiatement sites, choix et écrans associés ; l’ancien écran n’attend plus le premier effet de rafraîchissement. Le test JVM de l’entrée de session qualifie refus d’un produit étranger, lecture seule sans élévation et liste vide après retrait. Pas de provisionnement central réel.

**Verdict terminal sur `39e3cc0e`** : [recette 50784255254 réussie](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50784255254). Build et JVM verts, 7 tests sur émulateur avec garde des scénarios attendus. La nouvelle assertion de droits est JVM ; aucun remplacement de fournisseur n’a été exercé avec un compte réel.
