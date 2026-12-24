# NAXA BTP – Cahier des charges V0.1 [P]
24/12/2026. Étude et conception autorisées seulement, aucun code, déploiement, paiement, démarchage ou dépense. Choix métier, slogan, charte, tarifs proposés à valider par Mayak. [Audit références](AUDIT_REFERENCES_NAXA_BTP.md), [prompt maître](PROMPT_MAITRE_UI_UX_ANDROID_NAXA_BTP.md), [parcours](recensement/PARCOURS_NAXA_BTP_360.tsv), [interfaces](recensement/REGISTRE_INTERFACES_UI_UX_NAXA_BTP_360.tsv), [contre-audit](CONTRE_AUDIT_NAXA_BTP.md), [continuité](CONTINUITE_NAXA_BTP.md).

## Vision et offre [P]
ERP chantier multi-tenant destiné entrepreneurs, PME bâtiment/génie civil, maîtres d'ouvrage, maîtres d'œuvre et sous-traitants au Cameroun ; « Pilotez chaque chantier, maîtrisez chaque coût ». De l'étude à la réception : une seule chaîne de preuve par lot ; Android natif d'abord, hors connexion, FR/EN, XAF. Web bureau et PWA ultérieurs à qualifier séparément. OpsTech [P] à arbitrer sans remanier automatiquement l'organisation commerciale. Tarifs mensuels indicatifs XAF [P] : Accès 15 000 (1 chantier actif, 5 collaborateurs, toutes protections, devis, terrain, achats, stock, qualité/HSE et export) ; Premium 35 000 (5 chantiers, 25 collaborateurs, approbations multi-niveau, consolidation, portail client/intégrations qualifiées) ; Entreprise sur devis. Découverte sur données fictives distincte du chantier productif. Taxes, stockage, support et limites à chiffrer et valider ; aucun tarif concurrent présumé, aucun investissement autorisé. Pas de marketplace, prêts ou paiement exécuté.

## Gouvernance
Tenant/entité/site/chantier/lot/date/mission, rôles proposés : promoteur admin, chef projet, économiste/métreur, conducteur/chef chantier, chef équipe, ouvrier, acheteur, magasinier, gestionnaire matériel, qualité/HSE, finance, RH, sous-traitant, client et auditeur lecture. Attribution explicite et séparation création/validation/engagement/réception/paiement. Contrôle serveur sur toutes lectures/écritures, accès client aux rapports publiés seulement, sous-traitant isolé par lot, données RH/HSE sensibles restreintes, support sans accès par défaut. My NAXA conserve ses six rôles staff existants, responsabilités abonnement/finance/support/commercial/technique/brand ambassador sans ajouter rôle ni donner accès chantier automatique. Photos et GPS ponctuel volontaires avec alternative, pas surveillance permanente, biométrie cachée ou reconnaissance faciale.
Permis/marchés/assurances/métrés/qualité/sécurité = preuves et décisions humaines compétentes, pas autorisation réglementaire délivrée, ni certification d'ingénierie ou construction, ni conseil structurel, ni instructions techniques dangereuses. En urgence suivre protocole de sécurité site et contacter services compétents. Aucune signature juridique, soumission officielle, virement, achat, salaire ou prêt exécutés par NAXA dans ce mandat. Droit local et contrat à qualifier.
## Modules
### M01 – Accès et organisation
Rôles/onglet : Administrateur organisation / Espace.
- **Créer entreprise** : nom, pays, devise, fuseau, scope, journal.
- **Invitation** : rôle périmètre et acceptation expirante.
- **Connexion** : session et récupération, révocation.
- **Sites** : entité et adresse, pas de fuite multisite.
- **Rôles** : délégations et séparation des tâches.
- **Révocation** : date et audit, préserver historique.

### M02 – Portefeuille et chantier
Rôles/onglet : Direction / chef projet / Chantiers.
- **Portefeuille** : synthèse autorisée et fraîcheur.
- **Créer chantier** : client, contrat, devise et dates, brouillon puis décision.
- **Lots et zones** : WBS code unique, métier, pas de cycle.
- **Jalons** : baseline contractuelle versionnée.
- **Gouvernance** : seuils et approbateurs, version.
- **Autorisation et permis** : pièce émise, date, autorité, vérification humaine, pas de permis NAXA.
- **Marché public** : dossier/échéances/contrat, aucun dépôt.
- **Assurance** : police, expiration et preuve, pas de garantie présumée.
- **Archivage** : réserves/dossiers clôturés, histoire conservée.

### M03 – Métrés et devis
Rôles/onglet : Économiste / conducteur / direction / Chantiers.
- **Métré** : quantités et unités exactes, plan et révision, validation compétente.
- **DQE** : quantités × prix unitaires, totaux décimaux et lignes versionnées.
- **Sous-détail prix** : ressources et coefficients déclarés, coût incertain signalé.
- **Devis** : hypothèses, remises et taxe datées, comparaison versions.
- **Revue devis** : seuil, décision et motif, auteur distinct si requis.
- **Offre remise** : PDF validé, partage volontaire.
- **Contrat accepté** : preuve importée et approbation humaine, pas d'accord implicite.

### M04 – Planning et moyens
Rôles/onglet : Chef projet / chef chantier / Chantiers.
- **Planning initial** : dates, dépendances acycliques et baseline conservée.
- **Plan de charge** : calendrier des équipes/engins et conflits.
- **Affectation** : habilitation, lot, créneau, conflits et dérogation motivée.
- **Planning révisé** : cause, approbation et écart.
- **Alerte retard** : date et faits réels.
- **Prévision achèvement** : hypothèses et incertitude, pas certification.

### M05 – Journal et exécution
Rôles/onglet : Chef chantier / chef équipe / Terrain.
- **Briefing** : activités, zones, responsables, consignes humaines.
- **Prise service** : mission et site, heure serveur et appareil, GPS optionnel ponctuel.
- **Tâches** : échéance, responsable, blocage et preuves.
- **Journal quotidien** : météo source ou déclarée, effectif et travaux.
- **Avancement mesuré** : quantité et unité DQE, photo et état non validé.
- **Validation avancement** : métrés, preuve, refus ou correction.
- **Arrêt/reprise** : décision humaine, motif et statut, pas instruction dangereuse.

### M06 – Achats et fournisseurs
Rôles/onglet : Acheteur / magasinier / direction / Ressources.
- **Demande achat** : article quantité site et budget brouillon.
- **Consultation** : pièces fournisseurs, conditions et date validité.
- **Comparaison** : unité taxe et délai comparables, motivation.
- **BC** : référence, seuil et décision, commande distincte.
- **Réception** : commandé/livré/accepté et contrôle, partiels.
- **Écart livraison** : manque, dommage, quarantaine et preuve.
- **Retour fournisseur** : motif, quantité, référence, mouvement inverse et avoir séparé.

### M07 – Stock et consommation
Rôles/onglet : Magasinier / chef chantier / Ressources.
- **Stock multi-site** : disponible réservé transit quarantaine, unités.
- **Entrée** : réception référencée et absence doublon.
- **Sortie** : bon par tâche/zone, coût analytique.
- **Transfert** : sortie et arrivée distinctes, transit.
- **Inventaire** : comptage indépendant, correction justifiée.
- **Écart** : décision et contrepassation auditée.
- **Réapprovisionnement** : seuil et proposition, décision humaine.

### M08 – Équipes et RH
Rôles/onglet : Chef chantier / RH / Ressources.
- **Affectation équipe** : rôle site lot dates et capacité.
- **Pointage** : heures et pauses, GPS non obligatoire.
- **Feuille heures** : réel corrigé validé, nuit et minuit.
- **Anomalies** : raison et correction, pas sanction auto.
- **Habilitations** : document date, contrôle par compétent.
- **Variables RH** : export heures approuvées, pas de paie ou paiement.

### M09 – Matériel et engins
Rôles/onglet : Gestionnaire matériel / conducteur / Ressources.
- **Parc** : identité site propriété/location et état.
- **Réservation** : dates et capacité, conflit.
- **Remise retour** : état déclaré et preuve, litige.
- **Compteur** : index monotone ou anomalie, carburant déclaré.
- **Entretien** : rappel et intervention par compétent, aucune instruction technique.
- **Panne** : immobilisation, reprise autorisée humaine.

### M10 – Sous-traitance
Rôles/onglet : Chef projet / achat / finance / Chantiers.
- **Dossier** : société pièces et accès au lot.
- **Consultation** : offres comparables et choix documenté.
- **Contrat** : périmètre échéances retenue et version.
- **Situation** : travaux déclarés puis validés, facture séparée.
- **Retenue garantie** : échéance contractuelle et décision de libération, non paiement.
- **Litige et compte final** : pièces et résolution, blocage clôture.

### M11 – Qualité et plans
Rôles/onglet : Contrôleur / technicien / chef projet / Terrain.
- **Plans versionnés** : PDF autorisé, révision, annotation non destructrice, cache.
- **Question technique RFI** : référence plan, délai, réponse et journal.
- **Visa documentaire** : rôle habilité, aucune certification étude.
- **Contrôle qualité** : checklist et constat, signature compétente.
- **Non-conformité** : emplacement, preuve et responsabilité.
- **Action corrective** : affectation, suivi et recontrôle.
- **Réserve et levée** : vérification indépendante et preuve.

### M12 – HSE
Rôles/onglet : Responsable HSE / conducteur / Terrain.
- **Accueil sécurité** : briefing et présence, pas habilitation auto.
- **Équipement déclaré** : anomalie, preuve, contrôle compétent.
- **Observation danger** : signaler, suivre protocole site en urgence.
- **Incident** : heure lieu faits minimisés et escalade humaine.
- **Mesures et suivi** : responsable et statut, aucune assurance technique.
- **Revue HSE** : indicateurs agrégés, accès sensible restreint.

### M13 – Coûts et finance
Rôles/onglet : Finance / chef projet / direction / Espace.
- **Budget initial** : lot et poste, baseline.
- **Engagement** : BC/contrat approuvé, reste engagé distinct.
- **Dépense** : justificatif et dédup, ventilation, aucun paiement.
- **Situation client** : cumul validé moins déjà attesté, retenir règles contractuelles.
- **Facture et avoir** : référence, taxe qualifiée, version.
- **Encaissement déclaré** : preuve et source, non confirmé.
- **Rapprochement** : import canonique Finance ou fichier validé, écarts.
- **Marge et prévision** : estimé, réalisé et encaissé distincts.

### M14 – Avenants et documents
Rôles/onglet : Chef projet / client / direction / Chantiers.
- **Variation** : origine, plan, lot et motif.
- **Impact** : chiffrage et délais versionnés.
- **Avenant** : preuve accord selon contrat, baseline intacte.
- **Réclamation** : pièces et résolution motivée.
- **Compte rendu** : décisions et actions versionnées.
- **Coffre** : droits, checksum, versions, expiration.
- **Partager client** : publication volontaire, coûts internes masqués.

### M15 – Réception et clôture
Rôles/onglet : Chef projet / client / direction / Chantiers.
- **Pré-réception** : checklist et réserves par lot.
- **PV réception** : décision et document signé importé, pas certification NAXA.
- **Dossier ouvrage** : index plans récolement et pièces.
- **Garantie** : échéance selon contrat, signalement.
- **Compte final** : situations avenants retenues et rapprochements.
- **Clôture** : export historique et conservation, réouverture tracée.

### M16 – Pilotage et support
Rôles/onglet : Direction / rôle habilité / Accueil.
- **Cockpit** : délai coût stock avancement et fraîcheur, absence distincte de zéro.
- **Alertes approbations** : écart et tâche par rôle, validation humaine.
- **Rapports** : export scope, date et provenance.
- **Notifications** : événements réels, liens exacts et dédup.
- **Préférences et support** : FR EN thèmes, accessibilité et tickets.
- **Mise à jour** : version poids exact et ajouts, téléchargement et installation volontaire.

### M17 – Offline et gouvernance
Rôles/onglet : Administrateur / rôle chantier / Espace.
- **Paquet hors ligne** : chantier appareil et timestamp, chiffrement et droits.
- **File synchronisation** : brouillon envoyé accusé et relecture, pas succès cache.
- **Conflit** : révision et arbitrage sans écraser.
- **Connecteurs** : mapping version et source canonique, pas secret.
- **Journal audit** : identité site avant après source et correlation.
- **Rétention et export** : politique et droits, révocation et suppression contrôlée.

## Règles de calcul, chaîne de preuve et intégrations
Projet brouillon→validé→actif→suspendu/réceptionné→clôturé/archivé. Jalon, planning, budget, contrat et DQE baselines versionnées, anciennes préservées ; variation soumise/revue/accord documenté avant impact, aucun accord implicite. Quantité déclarée/mesurée/validée distinctes, unités m/m²/m³/kg/u/h cohérentes et conversions validées ; XAF decimal précis, taxes/remises datées et validées localement, DQE=sum(qty×PU), remises/retentions/TVA distinctes, pas de calcul d'ingénierie. Avancement pondéré = somme poids×fraction validée / somme poids si poids comparables et dénominateur >0 ; sinon non calculable ; jamais déduire d'une photo/GPS. Planning acyclique, conflits de ressources explicites, état déclaré versus fait confirmé distinct. 
Demande→revue→BC validé→partiel/total réception→contrôle→facture distincte ; stock = solde antérieur + entrées acceptées - sorties confirmées ± ajustements/retours, transfert transit non double compté, réservé/quarantaine différent du disponible, refuser négatif sans règle qualifiée ; corrections contrepassations motivées. Budget/engagé/coût constaté/payé distincts : exposition=coûts constatés + engagements restant non facturés ; EAC=coûts constatés+reste à faire estimé (reste engagé inclus une seule fois si pertinent), écart budget=budget approuvé-EAC, marge estimée=revenu contractuel approuvé-EAC, pas résultat fiscal ni encaissement. Situation client/sous-traitant= cumul admissible validé - cumul déjà attesté ; retenues, avances, taxes paramétrées/date/contrat ; corrections tracées, pas double facturation ; aucun paiement sur déclaration. 
RH heures déclarées/corrigées/validées/export distincts ; pas double moteur RH, paie ou versement. Matériel : réservation→remise→retour/immobilisation attestée, contrôle pro. Qualité : constat→affectation→preuve→recontrôle→levée par compétent. HSE briefing et équipement déclaré, incident accès minimal et escalade, aucune assurance technique. PV réception provisoire/définitive selon contrat, réserves non levées et garanties, fichier signé importé ; pas de certification officielle NAXA.
Objets logiques tenant/site/projet/lot/user-role, devis/DQE/version, plans/doc/permit/contract, planning/tâche, journal/mesure, demande/BC/réception/article/mouvement, matériel, présence/heures, QA/HSE/RFI/reserve, avenant, engagement/budget/coût/situation/facture/accusé/reconciliation, réception/garantie, audit/approbation/notification/sync. ID immuable, provenance, date d'effet et version attendue. Offline chiffré par tenant/scope appareil, plans/photographies autorisés à volume maîtrisé, heure appareil/serveur, outbox idempotente; critique financier/contractuel brouillon seulement, aucun visa offline ; rejet/conflict/retry, pas d'écrasement ni double mouvements, revalidation accès au retour, purge à changement compte. 
Réutiliser interfaces/règles BootiK (achats, stock/réception), Services (devis, dossiers, caisse), NAXA360 (terrain et scope), RH (heures, affectation), future Finance (journal et rapprochement) et Logistics (transport et matériel) après audit de code et contrat API sur candidat vérifié. Aucun raccord déjà déclaré existant. Mode indépendant avec import/export contrôlés, une source canonique par fait, idempotence, pas double écritures. Notification lien exact et état source, catégories rappel/retard/RFI/plan/approbation/stock/HSE/situation, confidentialité et dédup ; ne remplace pas les secours. Politique mise à jour transverse (version, poids et ajouts/corrections, Télécharger, installation système volontaire) comme exigence future.
## Recettes
113 parcours P001–P113, 124 surfaces logiques S001–S124 dont 5 racines, 6 surfaces mutualisées et 113 surfaces métier, 17 modules. Ces surfaces sont documentaires, pas des pages codées. Toutes reliées aux parcours, aucun identifiant orphelin. Les matrices sont sources de recette et prompt : rôle × site × écran × état × geste × preuve, candidat Android cumulatif (migrations/backend compris), vérifications isolement, stocks/prix/quantités, versionnement, situations/avoirs/retentions, refus finance, conflit/reprise/offline, photos réelles & droits, accès client, qualité/HSE, notifications et retour prédictif/annulé, FR/EN, clair/sombre et TalkBack/200 %/48dp. Absence de matériel/validation légale distincte ; ne jamais déclarer vert logiciel à partir de ce dossier.