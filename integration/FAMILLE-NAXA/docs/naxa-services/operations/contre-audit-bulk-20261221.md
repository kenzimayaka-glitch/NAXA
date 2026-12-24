# NAXA Services Android — contre-audit de la relance groupée

[Campagne du candidat a5b83470](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/actions/runs/50697230962) : compilation réussie, quatre recettes automatisées sur six (public, première connexion, Charges, destinations protégées).

- Première connexion : 80 images produites. Relecture des huit captures Découverte en français à 150 %, sans alerte du lanceur et avec des boutons sur une ligne.
- Public : 16 captures produites. Charges : 32 captures produites, libellé et périmètre inchangés.
- Destinations protégées : 136 fichiers PNG produits et assertions de l’interface réussies sur 17 destinations. Un échantillon des captures est recouvert d’une alerte Pixel Launcher. Les PNG concernés ne sont pas des preuves de rendu, même quand le journal n’a pas signalé d’ANR dans sa fenêtre de collecte.
- En-tête : l’échec se produit avant le changement de thème. La recette appelle l’action réelle ; elle attendait un titre dans la langue artificiellement injectée pour le corps tandis que le menu natif affiche sa propre langue. Attendre le libellé exact de la fenêtre, puis vérifier le passage effectif en sombre. Ce n’est pas la qualification de la localisation du menu en français.
- Interactions : les cinq onglets passent le contrôle qui précède l’échec. Sur le tiroir, le test a mesuré la boîte peinte à 40 dp, pas la zone tactile. Maintenir le seuil de 48 dp sur la vraie zone et injecter un toucher dans la marge lorsqu’elle est étendue. Ne pas créer de modification visuelle sur ce seul constat.

Pas de validation exhaustive des transitions, de TalkBack, des droits hébergés ni des transactions. Le registre de couverture 15/39 reste inchangé. Aucune modification de la production.