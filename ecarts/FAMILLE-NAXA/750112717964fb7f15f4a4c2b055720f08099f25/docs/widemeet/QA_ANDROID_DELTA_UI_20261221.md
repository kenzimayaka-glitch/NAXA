# QA Android native — suite ciblée widemeet

Base `fb2083e085ced02ce6973b01976ded0236ac0a1c`, [recette précédente](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50771106919). Mise en recette sur `qa/widemeet-room-recovery-android-20261221` ; ne pas assimiler le lancement à un succès.

Rendre les filtres Android de l’agenda sélectionnables sur toute la ligne avec groupe accessible. Distinguer aucun résultat filtré d’un agenda vide, effacer tous les filtres sans requête. Recette Compose : libellé activable, état sélectionné, résultat masqué/rétabli et aucune lecture réseau additionnelle. FCM, appels réels et média non qualifiés.

Aucune fusion, signature, production ou modification Web/PWA. Le registre exhaustif ne change pas de périmètre.

- [Échec dcb0cfec](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50777158740) : le libellé « Terminée » est absent de l’agenda, car le bloc de recherche/filtres était réservé aux autres écrans. L’agenda présente désormais les commandes ; les textes auxiliaires propres aux autres centres et le filtrage spécifique des salles sont préservés. Recette initiale et assertions inchangées, verdict en attente.

## Bulk 1 — Accès Android

Après [4/4 Android](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50782801206), Bulk 1 : invalider les notifications en cours si le rôle de l’espace actif change même membre, session et appareil constants. Compose vérifie qu’une réponse tardive n’ouvre rien dans le nouveau rôle et que l’ancien contenu disparaît. Fixture uniquement.

**Verdict terminal sur `248e85c2`** : [recette 50784251590 réussie](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50784251590). 5/5 instrumentés ; la réponse antérieure n’ouvre rien après le changement de rôle.
