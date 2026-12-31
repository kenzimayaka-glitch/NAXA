# Continuité NAXA BTP

## 31/12/2026 — 18h21 Yaoundé · Confirmation de la livraison BTP 0.29

**🟢 Rattachement institutionnel serveur, compilation Release, signature officielle et dépôt privé vérifiés.** La migration `20261231162208_btp_institution_bindings_and_site_access` est confirmée dans FAMILLE-NAXA. Révision Android cumulée `48290e3f0cb49e8b64a309919b70e8fd6020a77b`.

- [Compilation Jobly réussie](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/53002887089/job/164113265178), puis [signature vérifiée](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/53004264461/job/164117931772).
- Paquet `cm.naxa.btp`, version 0.29, code 29. APK `NAXA BTP-0.29-code29.apk`, 11 710 334 octets ; SHA-256 `78b50788322c439f55cdeb936b9e3ca5a81e84418c06b75565deff61c1273730`. Certificat officiel SHA-256 `a56c862edd5ef41f7bfc5c47fc07e254072a932959fbef29c1f6d19c7605cf7d`.
- Dépôt dans le dossier Drive privé de reprise Claude ; taille, empreinte et accès restreint relus après dépôt. Index de reprise actualisé. La version 28 historique demeure préservée.
- Le candidat inclut les travaux UI/UX présents dans la révision compilée. Ne pas assimiler la signature à une homologation complète du prompt maître : mise à niveau, notification réelle et parcours institutionnels sur appareil restent à vérifier ; aucune institution réelle créée, aucune régression déclarée sans preuve.


## 31/12/2026 — Livraison Android 0.29, code 29

Le [réessai Gradle](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/53002887089) a abouti avec le même lot que le [premier essai](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/53000339464). Le premier journal signale une erreur de résolution sans identifier la dépendance. La cause exacte reste inconnue. La migration institutionnelle est restée inchangée.

La [signature officielle](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/53003761838) a vérifié le paquet `cm.naxa.btp`, le code 29, la version 0.29 et le certificat de la version 28. Le fichier `NAXA-BTP-0.29.apk` a été déposé dans le dossier Drive NAXA BTP. L’empreinte SHA-256 relue sur Drive correspond à celle de la sortie signée.

- APK de 11 710 334 octets · `78b50788322c439f55cdeb936b9e3ca5a81e84418c06b75565deff61c1273730`
- Certificat SHA-256 · `a56c862edd5ef41f7bfc5c47fc07e254072a932959fbef29c1f6d19c7605cf7d`

Le workflow ponctuel de signature a été retiré après livraison. Restent à vérifier sur appareil la mise à niveau 28 vers 29 et les parcours institutionnels décrits ci-dessous.

## 31/12/2026 — Rattachement institutionnel des chantiers

**État à la reprise.** La migration Supabase `20261231162208_btp_institution_bindings_and_site_access` est appliquée dans FAMILLE-NAXA. Le pilote SQL a réussi avant et après installation. Au contrôle final, la base comptait zéro rattachement et zéro droit d’accès BTP. Aucune institution réelle n’a été activée. La validation Android reste à faire.

### Fonctionnement côté serveur

- `private.btp_institution_bindings` relie un chantier BTP à une organisation, à son établissement et à l’application `naxa_btp`. Le rattachement porte une référence de décision et une période de validité.
- Pour un chantier rattaché, l’utilisateur doit déjà disposer d’un droit BTP et d’une adhésion active à cette organisation pour cette application. L’organisation, l’établissement, l’application et son activation pour l’organisation doivent être actifs. La première échéance entre le droit et le rattachement limite l’accès.
- Treize fonctions BTP et la vue de notifications `private.btp_push_live` utilisent `private.btp_effective_access`. L’inventaire d’intégration inclut la table de rattachement. Les espaces sans rattachement conservent leurs règles antérieures.

### Pilote fictif et contrôles

Les essais ont utilisé une organisation, un établissement, un chantier et deux comptes fictifs. Le membre actif a obtenu l’accès. Le second compte, initialement extérieur, a été refusé malgré son droit BTP, puis accepté après son adhésion.

Les tests ont confirmé le blocage après suspension de l’adhésion, de l’organisation ou de l’application pour cette organisation, désactivation de l’établissement, expiration et révocation. Le renouvellement a rétabli l’accès avant révocation. L’espace personnel témoin est resté accessible. Chaque essai s’est terminé par `ROLLBACK`. Le contrôle final a confirmé l’absence de l’organisation fictive.

### Prochaine reprise

1. Ne pas rejouer la migration sur FAMILLE-NAXA. Pour une nouvelle recette, utiliser un chantier de test avec des droits BTP préexistants. Faire enregistrer le rattachement par un administrateur de la base avec la décision et son échéance. Pour révoquer, renseigner `revoked_at` et conserver la ligne.
2. Sur Android, vérifier la liste des chantiers, l’ouverture d’un dossier, l’écriture et les notifications avec un membre et un compte extérieur. Refaire les contrôles après révocation et après reconnexion. Confirmer que l’espace personnel reste accessible.

## Étude initiale [P]

24/12/2026. Mandat utilisateur : reproduire la méthode NAXA TV pour quatre nouvelles applications, BTP en troisième. Livrables documentaires : [CDC](CAHIER_DES_CHARGES_NAXA_BTP.md), [audit](AUDIT_REFERENCES_NAXA_BTP.md), [prompt](PROMPT_MAITRE_UI_UX_ANDROID_NAXA_BTP.md), [parcours](recensement/PARCOURS_NAXA_BTP_360.tsv), [surfaces](recensement/REGISTRE_INTERFACES_UI_UX_NAXA_BTP_360.tsv), [contre-audit](CONTRE_AUDIT_NAXA_BTP.md). 113 parcours P001–P113, 124 surfaces logiques S001–S124 dont 5 racines, 6 surfaces mutualisées et 113 surfaces métier, 17 modules. Ces surfaces sont documentaires, pas des pages codées. Toutes reliées aux parcours, aucun identifiant orphelin. Preuves et contraintes lues ; aucun code écrit, branche QA ou prod modifiée, coût ou déploiement. À valider avec Mayak : tarifs Accès/Premium et règles de limites, charte/nom/slogan/logo, rôles et V1 périmètre, Web/PWA éventuels. Avant code : qualifier briques réelles sur candidat Android, contrat d'intégration Finance/Logistics/RH et source canonique, validation locale compta/contrats/HSE et habilitations, droit des données/permissions, coût hébergement et sauvegarde hors site, besoins réels des entreprises. Après mandat : créer candidat cumulatif, test de chaque P, preuve S, recette hébergée et physique distinctes, correctifs/rejeu, aucun paiement/production sans accord.

### 24/12/2026 — Proposition de logo générée [P]
Le fichier [naxa-btp-logo.png](./naxa-btp-logo.png), PNG RGBA 1312 × 1199 (blob `d664011154a51f8cb32393f75f0d540f8e8482f4`), est la **proposition visuelle candidate**. B intégrant un plan architectural, ocre chantier et bleu ardoise. Contrôle visuel effectué sur fond blanc, texte et symbole lisibles. L'identité, le slogan et la charte restent à faire valider par Mayak ; le PNG n'est pas un SVG vectoriel et ne constitue pas un jeu de ressources de production complet. Prévoir après validation des déclinaisons sombre, monogramme adaptatif Android, monochrome et signature horizontale à géométrie cohérente. Aucun code, changement de données ni déploiement.


## Livraison Android — point de reprise du 31/12/2026 à 19h04 WAT

- 🟢 APK Release signé avec le certificat officiel et sauvegardé : NAXA BTP — ajout 31/12/2026 18h00 WAT ; NAXA BTP-0.29-code29.apk | 11710334 octets
- SHA-256 APK : `78b50788322c439f55cdeb936b9e3ca5a81e84418c06b75565deff61c1273730`
- Certificat SHA-256 : `a56c862edd5ef41f7bfc5c47fc07e254072a932959fbef29c1f6d19c7605cf7d`
- Source Android : 48290e3f0cb49e8b64a309919b70e8fd6020a77b (Audrey)
- Compilation : https://github.com/kenzimayaka-glitch/NAXA/actions/runs/53002887089
- Signature : https://github.com/kenzimayaka-glitch/NAXA/actions/runs/53004264461
- Stockage : dossier individuel **NAXA BTP** sous NAXA – APK commerciaux, accès privé.

La livraison d’un APK signé n’est pas une preuve d’homologation fonctionnelle intégrale, de test physique ou de mise en production des réserves restantes. Préserver les acquis, les versions et les identités historiques ; ne pas répéter un contrôle vert sans régression constatée. Les statuts métier/UI/UX ci-dessus restent distincts de la livraison du binaire.
