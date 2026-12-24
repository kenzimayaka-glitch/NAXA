# Hôtel et Campus — reprise Android, contrôle des accès

Base : [06f112c8, tests DUO](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50777011620). Nouvelle preuve attendue sur la branche QA : une référence native remplacée ou déconnectée ne sollicite plus la source d'identifiants. Le fournisseur actif sans identifiant reste sans session ; la recette n'ouvre aucune connexion réseau. Ne valide ni l'identité hébergée ni les fonctionnalités opérationnelles des deux APK.

## Résultats terminaux — révoquer l'ancienne référence

- [Hôtel, job 156717796936](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50784141974/job/156717796936), `0fb733fb` : 9 Room, 3 contrats d'action, 6 UI tâches, 1 retour/restauration, 1 offline accéléré, 1 fournisseur Android ; tous passent.
- [Campus, job 156717796662](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50784141974/job/156717796662), `0fb733fb` : mêmes contrôles, plus coffre brouillon 1/1 et Bourse 3/3 ; tous passent.
- Sous-cas suivant : un contrat de réponse autorisée (fixture JSON locale) doit correspondre exactement à l'application, l'organisation, le site et l'unique droit de lecture, et ne doit pas être expiré. Test instrumenté sur les deux APK, sans réseau. Le raccordement à un fournisseur réel et à des identités hébergées reste ouvert.
