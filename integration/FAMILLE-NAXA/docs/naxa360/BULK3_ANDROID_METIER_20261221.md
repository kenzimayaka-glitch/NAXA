# NAXA 360 — Bulk 3 Android : dossier, collecte et pilotage

**Ouvert, dépend du raccordement B9.** La tranche Android de lecture [0aaaad02](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50791932072) lance un cockpit non raccordé. Le port de prévisualisation réessaie une lecture sur fixture ; il n’exécute ni collecte ni pipeline ni écriture de dossier.

| Obligation Android | Source métier réutilisable | Preuve de sortie manquante |
| --- | --- | --- |
| Dossier prospect et opportunité | B3.4 : activité acceptée, prospect avec provenance, opportunité transactionnelle, étape issue de la configuration | Depuis une collecte autorisée, relire dossier/provenance/étape persistés ; refus d’une source non autorisée ; répétition sans doublon |
| Intervention et suivi | B3/B7/B8 : portefeuille, routage interne, pause/clôture et état de suivi ; contrat distinct de tout envoi | Identifier le contrat Android approuvé, vérifier l’annulation sans écriture, le conflit sans écrasement et la reprise sur dernière version ; aucun envoi réel |
| Pilotage | B9.1/B10.2 et cockpit-model : aperçu selon unité, sujet et période | Raccorder la lecture et le catalogue autoritatifs ; relire indicateur et fraîcheur ; ne rien afficher hors droits ou après retrait de portée |

Précondition : session et service de lecture Android en laboratoire isolé (B9), puis qualification des contrats de collecte/pipeline applicables aux profils. Pas d’authentification, fournisseur, UI fictive, backend ou contrat ajouté. Mise à jour documentaire seulement, sans relancer l’ancienne recette.
