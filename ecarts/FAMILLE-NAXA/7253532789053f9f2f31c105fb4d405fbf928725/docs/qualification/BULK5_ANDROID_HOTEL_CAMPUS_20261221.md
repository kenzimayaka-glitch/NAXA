# Bulk 5 Android · Hôtel et Campus237
Statut : applicable, ouvert. Audit du candidat `32a43932`; aucune nouvelle recette ni transaction.

| Application | Contrat et patrimoine | Preuve Android manquante |
|---|---|---|
| NAXA Hôtel | Folio, facture/avoir, caisse et justificatifs prévus (continuité Hôtel, H0–H3 puis règles comptables). Moteurs historiques : proforma, taxes datées, facture différée et avoir plafonné. L'entrée native n'expose qu'une demande de revue de réservation (`booking_review`), pas une caisse ni un folio. | Encaissement de test autorisé par site, montant et solde relus du folio, refus hors rôle, absence de doublon, réouverture du reçu et export si habilité. |
| Campus237 | Frais scolaires, admission et rapprochement prévus ; APE distincte de la scolarité. L'APK actuel expose l'échange de livres, pas la scolarité financière. | Parent/enfant/périmètre d'école autorisés, montant/échéance relus, reçu après confirmation, distinction APE/frais et refus d'accès au dossier d'autrui. |

Réutiliser les contrats métier et un environnement QA autorisé avant une preuve de bout en bout ; le rendu Android issu de l'échange de livres ou de la réservation n'est pas une preuve financière. Aucun paiement réel, site de production ou impression testé.
