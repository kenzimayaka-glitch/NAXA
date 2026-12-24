# Bulk 1 — contrôle ciblé des accès Android

Base : `47601ee98e8d8f65e9403994602ea3c1ded097eb`. Les tests appellent le filtre partagé des accès natifs : Promoteur contre dix autres identités ou absence de rôle, avec cinq profils, puis cas d’intersection rôle × activité. Les tests existants des Charges et du menu sont également exigés. Sans JWT, compte, changement de site serveur, ni nouveau droit. Corrigé séparément : captures Promotions sur 47601ee9 (50777970546).

Les preuves attendues sont les assertions et les rapports JUnit du candidat exact sur la branche QA. Une compilation seule ne valide aucune autorisation.
