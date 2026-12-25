# Vigil by Naxa — BULK 5 du 25 décembre 2026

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
