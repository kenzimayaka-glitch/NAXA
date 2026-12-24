# NAXA Services — exécution autonome des réserves V1, 21 décembre

Point de départ vérifié : `0e8671b099df03f96cb54f7548db42ef9fe0af97` et [campagne Android en cours](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50699370650), sans confusion avec la [campagne V1 de référence](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50652128591).

La lecture du [registre de référence](../immersion/qualification-aaacb32e.csv) totalise **37 critères actifs : 14 validés dans leur périmètre, 9 preuves partielles, 14 dépendances externes**. Les 23 critères non clos ci-dessous ont été rapprochés sans doublon ni critère absent. Cette réconciliation documentaire n'est pas un nouveau résultat de recette.

## Lots autonomes lancés en parallèle

| Lot | Preuve attendue |
|---|---|
| Android : qualification visuelle et accessibilité | Registre par destination, artefacts par état, gestes/pile et preuve vidéo. Les cinq onglets et le retour clavier/popup ne valent pas, seuls, preuve d'un geste système ou de TalkBack. |
| Droits et équipe | Sessions autorisées, deux sites/deux postes et jeux de données isolés ; refus transversaux, suspension, révocation et reprise effectivement vérifiés. |
| Agenda, bilans et messagerie V1 | Création, modification, annulation, rejeu et remise, support hors connexion et absence de doublons, sans envoi de production. |
| Caisse, commissions et documents | Confirmation, annulation, cas concurrents et extourne ; comparer montants, reçu/PDF et exports, sans argent réel. |
| Fiabilité et qualité | Vérifier les tâches, la compilation/qualification, les mesures et la couverture logicielle accessibles ; pas d'essai physique simulé ni de signature. |

## Ventilation contrôlée par critère

### Droits
- `B1-01` : Droits positifs/négatifs des 10 rôles, site, poste, hiérarchie.

### Agenda
- `B2-01` : Agenda, récurrences, invitations et rappels.
- `B3-07` : Bilan complet multi-périodes, archives, notifications et Q&A vocal.

### Caisse
- `B4-04` : Raccordement automatique prestations/exécutants/encaissements.
- `B4-05` : Parité Android/Web/PWA, rôles et deux appareils.

### Fiabilite
- `B6-01` : Inventaire interactions et traductions FR/EN/FF.
- `B6-04` : Sécurité, performance et audit CDC final.

### Interface
- `B6-03` : Accessibilité et responsive Web/PWA/Android.
- `B6-05` : APK debug connecté et recette propriétaire.

### Fiche matérielle groupée
- `B1-07` : Capteurs et permissions physiques.
- `B2-05` : Reprise de l’agenda après coupure.
- `B3-08` : Lecture locale des bilans.
- `B4-06` : Impression et export matériel.
- `B5-04` : FCM livraison et révocation réelles.
- `B5-05` : NAXA SECURITY matériel, WhatsApp, support/partage écran.

### Recettes hébergées
- `B1-06` : Nettoyage automatique hébergé des preuves temporaires.
- `B5-02` : Premier promoteur et authentification cible.
- `B5-03` : OM/MoMo abonnement et rapprochement.
- `B5-07` : Restauration hébergée base et Storage.

### Validations et sortie
- `B4-07` : Fiscalité SYSCOHADA, paie et commissions réglementaires.
- `B5-09` : Roue promotionnelle et parrainage en exploitation.
- `B6-02` : CGU/PC Fulfulde et consentement versionné.
- `B6-07` : Release signée, distribution et autorisation finale.

La [fiche matérielle groupée](../immersion/test-physique-groupe.md) reste la seule fiche à remettre une fois le candidat réellement qualifié : y inscrire le SHA, la version et l'empreinte retenus. Aucun APK à installer maintenant. Avant tout essai hébergé, établir la cible de test autorisée et isolée ; aucun nouveau compte réel, écriture de production, argent ou notification externe. Séparer signature, validation commerciale et publication.

Conserver les acquisitions du candidat de référence, ne pas reclasser de preuve partielle parce qu'un test partiel réussit, et ne pas comptabiliser les exclusions V1. Le vert autonome exclut uniquement les gestes incompressibles sur le matériel réel une fois le reste prouvé. Charges n'est pas renommé et ne fait l'objet d'aucune refonte dans ce lot.
