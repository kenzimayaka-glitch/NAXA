# My NAXA — Bulk 3 Android : dossiers et interventions

**Ouvert, dépend du raccordement B9.** La branche reprend la tranche Android de lecture [766b4e33](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50791935962). Son lanceur ne configure aucun fournisseur. Les fixtures de périmètre et de révocation ne créent, ne modifient et ne relisent aucun dossier métier.

| Obligation Android | Source métier réutilisable | Preuve de sortie manquante |
| --- | --- | --- |
| Dossier CRM/KYC | STAFF S3 : catalogue approuvé par solution et catégorie, pièces privées, rapport terrain, validation distincte de l’activation | Relecture Android d’un dossier réellement autorisé, pièces et état conformes ; absence d’aperçu hors périmètre |
| Intervention ou suivi terrain | STAFF S2/S3 et S5 : affectation, supervision du périmètre, rapport terrain, tickets et traçabilité | Afficher seulement les actions autorisées ; annuler sans écriture ; après action autorisée relire statut et effet persistés ; vérifier changement concurrent et refus |
| Pilotage | STAFF S4/S7 : performances et fraîcheur de données canoniques | Lecture Android par rôle/site, montant et statut inchangés après refus, absence de chiffres si indisponible |

Précondition : fournisseur de session Android et liaison QA autorisés à qualifier séparément (B9), puis contrat dossier/rapport/ticket avec rôles et identités QA. Aucune UI factice, aucun ajout de transport, endpoint ni droit. Mise à jour documentaire seulement, sans relancer l’ancienne recette.
