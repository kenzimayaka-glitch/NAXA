# Bulk 1 — contrôle ciblé des accès Android

Base : `02cb6e1c101ae29b2066cdc4216a95ec00225f82`. Les huit destinations sont contrôlées à l’ouverture depuis chaque racine, avec propriétaire, locataire et profils hors de ce shell. La qualification vérifie aussi les validations de formulaire d’activation déjà implémentées. Aucun nouveau rôle, activation réelle, contrôle de droit serveur, test biométrique ou autorisation commerciale. Le rejeu du retour prédictif reste indépendant (50782943908), ses fichiers ne sont pas modifiés.

Les preuves attendues sont les assertions et les rapports JUnit du candidat exact sur la branche QA. Une compilation seule ne valide aucune autorisation.
