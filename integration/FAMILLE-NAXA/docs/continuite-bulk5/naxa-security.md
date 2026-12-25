# Vigil by Naxa — BULK 5 du 25 décembre 2026

## État au 25 décembre 2026 — BULK 5

Branche `work/vigil-by-naxa`

**5 points verts · 3 jaunes · 3 rouges.** Vert signifie vérifié sur le périmètre indiqué. Jaune signifie partiellement réalisé ou vérifié. Rouge signifie bloqué ou sans preuve indispensable. Ces décomptes concernent les points suivis ici et ne mesurent pas un pourcentage de réalisation du produit.

| Statut | Point | Acquis ou constat | Suite ou preuve |
|---|---|---|---|
| 🟢 Vert | Android 14 | 23 tests JVM et un scénario instrumenté réussis, sans échec ni test ignoré. | [Rapport GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727266124). |
| 🟢 Vert | Catalogue et retour | Recherche sans accents, restauration et navigation qualifiées lors de la reprise. | [Deux scénarios réussis](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51703283057). |
| 🟢 Vert | Diagnostic Android | GPS, NFC, caméra et Bluetooth LE déclarés par le système, état conservé après rotation. | Acquis pour la détection logicielle. |
| 🟢 Vert | Contrats métier | 137 tests réussis, aucun ignoré. | [Preuve métier](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51728138637). |
| 🟢 Vert | Caméra virtuelle | QR lu, flux vide ignoré, caméra libérée, aucune écriture serveur. | [Deux scénarios Chromium](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51728138552). |
| 🟡 Jaune | Passage visiteur | Composant raccordé au site actif avec activation explicite. | Vérifier la confirmation distante, le refus intersite et les codes expirés ou réutilisés. |
| 🔴 Rouge | Configuration serveur | Trois paramètres absents au dernier [inventaire](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51702298512). | Confirmer la cible NAXA isolée par application et configurer les paramètres listés ci-dessous avant activation. |
| 🔴 Rouge | Équipements | Aucune preuve matérielle issue de la caméra virtuelle. | Tester les capteurs, badges et équipements autorisés sur site. |
| 🟡 Jaune | Rondes et incidents | Les tests de contrats ne couvrent pas toute la chaîne terrain. | Prouver les checkpoints, les alertes et les rapports après coupure réseau. |
| 🟡 Jaune | Interface et accessibilité | Des extraits vidéo ont été consultés. La comparaison reste partielle. | Comparer les variantes du dépôt et du stockage, puis vérifier clair et sombre, petite largeur, texte agrandi et TalkBack. |
| 🔴 Rouge | Validation commerciale | La recette ciblée ne suffit pas pour autoriser la diffusion. | Lever les réserves, documenter les essais physiques et valider le candidat final. |

**Paramètres Vigil** — `SECURITY_MEDIA_ORIGIN`, `SECURITY_PUBLISHABLE_KEY`, `VITE_SECURITY_PUBLISHABLE_KEY`.

## Détail des preuves et réserves


Branche `work/vigil-by-naxa`. [BULK 4](../continuite-bulk4/naxa-security.md) · [Continuité Android](../../apps/android/naxa-security/CONTINUITE_JOBLY_20261225.md)

## Candidat Android

[GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727266124) sur `0f144f50`. Rapports XML contrôlés, 23 tests JVM et un scénario instrumenté ciblé sur Android 14 réussis, aucun échec ni test ignoré.

Le profil présente les capacités déclarées par Android pour le GPS, le NFC, la caméra et le Bluetooth LE. Le diagnostic reste accessible après rotation. Les deux [scénarios de navigation bloqués en BULK 4](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51703283057) sont désormais réussis.

## Visiteurs

Sur `278a1735`, raccordement du composant VisitorPassWorkspace existant au site actif, avec activation explicite. [137 tests métier réussis](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51728138637). [Caméra Chromium virtuelle](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51728138552) sur Ubuntu 24.04 avec session et réseau simulés. Lecture du QR puis libération de la caméra, flux vide ignoré et arrêt manuel réussis, aucune écriture. La référence Wueprey illustre la présentation du code à la caméra. La lecture locale laisse à l’agent la confirmation distincte du passage.

## À reprendre

[Inventaire GitHub Actions](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51702298512) sans valeurs exposées. SECURITY_MEDIA_ORIGIN, SECURITY_PUBLISHABLE_KEY et VITE_SECURITY_PUBLISHABLE_KEY absents dans le contexte de recette. Qualifier le serveur dédié, les droits par site et la confirmation distante avec le contrat sec_visit_pass avant toute activation. Aucun accès physique ou capteur réel validé.

## Limites de cette passe

Références du dépôt et du stockage à conserver. Les extraits consultés ne couvrent pas toutes les variantes vidéo. La conformité visuelle exhaustive, les essais physiques et la qualification commerciale restent ouverts. Aucune mise en production.
