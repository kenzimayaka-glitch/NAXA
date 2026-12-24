# Bulk 2 · Navigation Android · widemeet

Base QA `9628ddc5`.

WM-B2-BACK — Le retour système dépile le détail natif vers l’onglet d’origine puis cet onglet vers l’accueil. Recette de la vraie activité publique, sans connexion, utilisant deux événements système. La preuve est le résultat instrumenté et l’état sélectionné après retour. FLAG_SECURE est conservé ; aucun screenshot ni geste prédictif tactile n’est prétendu. Piles connectées et notifications réelles hors de cette seule preuve.

Verdict : [campagne 50791894183](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50791894183) réussie sur `d99fcf5e`. 6 cas instrumentés bornés, dont le test de retour public ; les suites JVM et émulateur ont réussi. Navigation Web/PWA et production exclues.

## Liens directs

Le lien d’invitation historique (continuité WideMeet ligne 297) est intersurface ; `ExternalInvite.kt` accepte code/lien collé et scan natifs. Le manifeste n’a pas d’`ACTION_VIEW` et la notification OS ouvre l’activité générique, sans preuve d’un App Link associé. Le routage d’un item dans la boîte n’est pas le clic sur la notification OS.
