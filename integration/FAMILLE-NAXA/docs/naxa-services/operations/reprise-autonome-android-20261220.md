# NAXA Services Android — candidat de reprise autonome

Base `f054d5b8`. Cette branche de recette réunit l'en-tête natif, Charges (promoteur uniquement), le build de recette Navigation 3 et les recettes autonomes. Aucun accès hébergé, déploiement, transfert, signature commerciale ni SMS.

La recette autonome utilise le projet Gradle Services avec SDK 36 et vérifie l'appel réel à NavDisplay dans l'APK debug. La compilation familiale historique et les définitions hébergées et commerciales ne sont pas modifiées. Le workflow démarre sur cette branche, sur un runner standard du dépôt public.

Vérifications prévues : tests JVM du menu et de la matrice de droits Charges, ouverture de Charges depuis Profil et refus pour un autre rôle (fixture locale), parcours de l'en-tête, rotation du mot de passe, rendu connexion/récupération sans soumission, et rejouage de la base hors ligne. Ne compter une destination au vert qu'après examen de la preuve. Les 17 destinations sous session ne sont pas déclarées qualifiées par ces essais ni par un test local échantillonné.

Les résultats doivent être associés au SHA exact de la campagne. Les tests physiques et les réserves nécessaires à la clôture commerciale restent séparés.
