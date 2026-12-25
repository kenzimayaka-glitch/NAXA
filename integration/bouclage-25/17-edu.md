# 17 · NAXA Edu

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

## Qualification CTO du 25 décembre

**Opérations et terrain** · [Révision intégrée](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [ae4da952](https://github.com/kenzimayaka-glitch/NAXA/commit/ae4da9523b29e12f6ed596f7f17c016f4b1e6a83) · [Tableau CTO](CTO.md)

**90 % non démontrés.** 220 critères de recette · seuil 198. Référence Campus237 du 9 décembre, 86 validations en laboratoire, 56 partielles et 78 à qualifier.

| Contrôle ciblé | Résultat et environnement | Source et preuve | Limite |
|---|---|---|---|
| 🟢 Classe virtuelle et droits | 6/6 Web et serveur isolé. Attente WideMeet, retrait de l’invitation, changement d’identité et indisponibilité sans émission de jeton indu. | [98e5922d](https://github.com/kenzimayaka-glitch/NAXA/commit/98e5922d1fecdcfebcbfe90e690b5240bdfbe885) · [Actions 160053130088](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51772542724/job/160053130088) | Les échanges scolaires réels, les paiements et les bulletins restent ouverts. |

**Prochaine validation** · Rapprocher les dossiers multi-enfants de deux établissements et le reçu Minesecpay.

### Derniers contrôles transversaux

- 🔴 [Projet FAMILLE-NAXA](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774466444/job/160059322913) · Contrôle des métadonnées refusé, HTTP 403. Le résultat concerne la liaison centrale. Les produits autonomes ont leurs propres vérifications.

## Historique et réserves antérieures

## Reprise du 25 décembre · contrôles complémentaires

[Source retenue d502346d](https://github.com/kenzimayaka-glitch/NAXA/commit/d502346ddcb59368e69020a6be7aee3e429c9ed6) · [Registre des preuves](REPRISE.md) · [Parcours restant à qualifier](#conditions-restant-à-remplir)

| Contrôle réussi | Source et tâche GitHub Actions | Limite de la preuve |
|---|---|---|
| 🟢 26 tests sur données synthétiques. Parent de trois enfants dans deux établissements. Une affectation retirée ou expirée pendant la lecture bloque le résultat et la correction comptable. | [117b17b6](https://github.com/kenzimayaka-glitch/NAXA/commit/117b17b6fb0bb012bf9fae8db652e589e732ad98) · [Tâche 160028845542](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51765028092/job/160028845542) | Minesecpay, OCR et retraits des droits enseignants restent à prouver sur les services autorisés. |
| 🟢 21/21 tests sur SQLite, deux écoles et trois enfants. Reprise de publication, deux corrections concurrentes et une seule révision, rang passé de 2 à 1. La révocation bloque les sept types d’avis pour le seul enfant concerné et conserve l’accès aux autres. | [5c819077](https://github.com/kenzimayaka-glitch/NAXA/commit/5c819077b0b130008169f4a7927ff3166782ac29) · [Tâche 160035053358](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51766940042/job/160035053358) | Le [défaut initial](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51766874124/job/160034831788) concernait la préparation de l’avis malgré la révocation. Le correctif Web et serveur s’arrête avant l’envoi. |

Le résultat vaut pour le scénario et la révision cités. Les conditions commerciales restent ouvertes.

## Références de la campagne antérieure

Branche `work/naxa-edu` · [c76415bd](https://github.com/kenzimayaka-glitch/NAXA/commit/c76415bd997329d055746e6a44f7bcff0bd78f73) · [Contrôle commun](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326)

## Acquis antérieurs conservés

Bibliothèque, prêts, file, renouvellements, retards, retours. L’annulation d’une réservation vérifie le rang et la révocation des droits. 26 tests Android, 266 tests Node et 3 contrôles PostgreSQL sur données isolées. Sur l’assemblage commun, quatre tests ont confirmé la navigation, les filtres, les recours et la révocation.

[81f5b393 · 51743876979](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51743876979) · [d5719bbc · 51744192665](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51744192665) · [f89c57da · 51748645466](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51748645466)

## Contrôles ciblés

| Exigence | État | Résultat et environnement | Révision et preuve |
|---|:---:|---|---|
| Droits des établissements | 🟢 | 9 contrôles Node. Isolement des familles et enseignants, retrait des droits, accès interétablissements. | [011544ab](https://github.com/kenzimayaka-glitch/NAXA/commit/011544aba9a03fde468bb47d8e12065e24bf2c1e) · [Actions 51753028043](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753028043/job/159990106220) |
| Navigation par rôle | 🟢 | 4 scénarios Android 14. Les cinq onglets et les accès sont contrôlés selon le rôle. | [b2e0d31f](https://github.com/kenzimayaka-glitch/NAXA/commit/b2e0d31fd7c88cad134204cc928fd4b663d2a0ba) · [Actions 51753518466](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753518466/job/159991686170) |
| Admission et reçu Minesecpay | 🟢 | 5 contrôles Node et SQLite. Contrôle du dossier OCR, transfert et rapprochement d’un reçu synthétique. | [17b9ab8d](https://github.com/kenzimayaka-glitch/NAXA/commit/17b9ab8d48ce83e8d270f116c60a201f743e7fda) · [Actions 51753963427](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753963427/job/159993109666) |

## Conditions restant à remplir

| État | Prochain contrôle | Responsable et dépendance |
|:---:|---|---|
| 🟡 | Rapprocher sur le service autorisé les deux établissements et le dossier multi-enfants après le test synthétique | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Achever bulletins, classes virtuelles, bibliothèque, tarifs, ERP et OCR de bout en bout | Équipe produit et recette · candidat intégré et données de test |
| 🔴 | Confirmer le reçu Minesecpay, les habilitations des écoles et la cible Cloudflare | Référent Éducation et exploitation · accès, matériel ou visa requis |

Vérifier les parcours modifiés avec les références visuelles, les langues attendues, les deux thèmes, les grands caractères, le lecteur d’écran et le retour natif selon la plateforme.

La distribution exige une version identifiée, la preuve de son origine, la mise à niveau ou le retour arrière et la conservation des données. Aucun accord de publication n’est déduit de ce document.

[Registre des 25 périmètres](README.md) · [Révisions de la reprise](reprise.json) · [Révisions antérieures](revisions.json)
