# 16 · Vigil by Naxa

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

## Qualification CTO du 25 décembre

**Opérations et terrain** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** Périmètre complet à dénombrer. Les contrôles disponibles ne suffisent pas pour calculer un taux de livraison.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Rondes et reçus | 2/2 Web. Reçus de ronde isolés entre sites, interruption et reprise simulées. | [98e5922d](https://github.com/kenzimayaka-glitch/NAXA/commit/98e5922d1fecdcfebcbfe90e690b5240bdfbe885) · [Actions 160053130058](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772542724/job/160053130058) | Matériel, capteurs et alerte de secours non éprouvés. |

**Prochaine validation** · Déclencher la chaîne P1 en réseau dégradé avec les équipements habilités.

### Derniers contrôles transversaux

- 🟢 [Neuf contrôles et parcours Chromium](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774171818/job/160058418569) sur la PR.
- 🔴 [Projet FAMILLE-NAXA](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774466444/job/160059322913) · Contrôle des métadonnées refusé, HTTP 403. Le résultat concerne la liaison centrale. Les produits autonomes ont leurs propres vérifications.
- 🔴 [Médias Vigil](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774569540/job/160059638694) · Paramètre absent, SECURITY_MEDIA_ORIGIN.

## Historique et réserves antérieures

## Reprise du 25 décembre · contrôles complémentaires

[Source retenue d502346d](https://github.com/kenzimayaka-glitch/NAXA/commit/d502346ddcb59368e69020a6be7aee3e429c9ed6) · [Registre des preuves](REPRISE.md) · [Parcours restant à qualifier](#conditions-restant-à-remplir)

| Contrôle réussi | Source et tâche GitHub Actions | Limite de la preuve |
|---|---|---|
| 🟢 7 essais sur transport simulé. Une ancienne alerte ou un rapport périmé ne peuvent être restitués après un changement de compte, de session ou de site. | [117b17b6](https://github.com/kenzimayaka-glitch/NAXA/commit/117b17b6fb0bb012bf9fae8db652e589e732ad98) · [Tâche 160028845270](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51765028092/job/160028845270) | Matériel, astreinte et secours P1 à vérifier en conditions réelles. |
| 🟢 Sur la PR nº 2, les 9 tests de secteur et de rôle et le parcours Chromium ont réussi. L’escalade, la reprise du suivi interrompu et le rapport d’entreprise sont confirmés. Les 43 ressources et 51 opérations historiques sont préservées. | [5fcc0ce4](https://github.com/kenzimayaka-glitch/NAXA/commit/5fcc0ce45c5b7313b7e69dcd7e74286695f98eef) · [Tâche 160036722719](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51767469073/job/160036722719) | Les réponses de la session de recette sont simulées. Les essais des badges, de la caméra et des secours sur site restent ouverts. |

Le résultat vaut pour le scénario et la révision cités. Les conditions commerciales restent ouvertes.

🔴 [Contrôle de production](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51767000902/job/160035232413) · SECURITY_MEDIA_ORIGIN absent. L’exploitation doit confirmer l’origine des médias avant la recette de capture et de lecture sur appareils.

## Références de la campagne antérieure

Branche `work/vigil-by-naxa` · [baa17a58](https://github.com/kenzimayaka-glitch/NAXA/commit/baa17a58468d60befdc5328663ec38901b5432e5) · [Contrôle commun](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326)

## Acquis antérieurs conservés

Passages manuels de ronde ordonnés et relus. Onglet Alertes reconnaissable au repos. 18 tests Android. Les essais ne prouvent pas une présence physique. L’assemblage commun conserve la navigation Web bilingue et passe la reprise du filtre et de la fiche Android.

[4fa2ea47 · 51743993886](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51743993886) · [f89c57da · 51748645466](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51748645466)

## Contrôles ciblés

| Exigence | État | Résultat et environnement | Révision et preuve |
|---|:---:|---|---|
| Alarmes terrain | 🟢 | 4 scénarios Android 14. Validation de l’escalade interne et du justificatif sur environnement simulé. | [d3334f3c](https://github.com/kenzimayaka-glitch/NAXA/commit/d3334f3cdf7e9cdbf3bf0c3800e3507cafac49f6) · [Actions 51753359272](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753359272/job/159991168767) |
| Contrôle de la console réunie | 🟢 | 7 tests et Chromium. Le code commun conserve les ressources et commandes autorisées. Escalade, interruption de la relecture et rapport multisite vérifiés. | [192c1fba](https://github.com/kenzimayaka-glitch/NAXA/commit/192c1fba108063c4710ba901b2e3a0efae0dc883) · [Actions 51754872768](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51754872768/job/159996097459) |

## Conditions restant à remplir

| État | Prochain contrôle | Responsable et dépendance |
|:---:|---|---|
| 🟡 | Achever rondes hors ligne, refus entre sites et chaîne de rapports P1 | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Vérifier la correspondance du domaine et du Worker à la préversion autorisée | Équipe produit et recette · candidat intégré et données de test |
| 🔴 | Qualifier badges, capteurs, caméra, alerte et secours en réseau dégradé sur matériel habilité | Référent Sécurité et exploitation · accès, matériel ou visa requis |

Vérifier les parcours modifiés avec les références visuelles, les langues attendues, les deux thèmes, les grands caractères, le lecteur d’écran et le retour natif selon la plateforme.

La distribution exige une version identifiée, la preuve de son origine, la mise à niveau ou le retour arrière et la conservation des données. Aucun accord de publication n’est déduit de ce document.

[Registre des 25 périmètres](README.md) · [Révisions de la reprise](reprise.json) · [Révisions antérieures](revisions.json)
