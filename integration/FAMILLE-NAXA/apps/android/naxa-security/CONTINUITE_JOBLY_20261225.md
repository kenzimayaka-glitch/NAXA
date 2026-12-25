# Reprise Android du 25 décembre 2026

## État au 25 décembre 2026 — BULK 5

Branche `work/vigil-by-naxa` · [Bilan et preuves](https://github.com/kenzimayaka-glitch/NAXA/blob/work/vigil-by-naxa/integration/FAMILLE-NAXA/docs/continuite-bulk5/naxa-security.md)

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

## Historique Android — états aux dates indiquées


Branche `work/vigil-by-naxa` issue de `e7de4a7d`. Complément à `docs/naxa-security/NAXA_SECURITY_CONTINUITE_2026-11-22.md`. Les réserves précédentes restent ouvertes.

## Modification et contrôle attendu

Vigil by Naxa conserve les identifiants techniques. Rechercher avec des espaces, ouvrir une fiche puis revenir trois fois. Vérifier la liste filtrée, la liste complète puis Accueil. Contrôler avec TalkBack les annonces de zéro, un et plusieurs résultats. La navigation reste hors connexion aux équipements.

## Preuves

Workflow `android-naxa-security.yml` ajouté à la racine GitHub. Compilation, tests JVM et compilation des tests instrumentés à confirmer. Aucune exécution sur appareil attestée. Extraits du stockage consultés (Cléa, SkillUp, Wueprey). Comparaison vidéo complète en attente.

## BULK 2

Recherche conservée par onglet, palette système et dépendances des tests restaurées. Vérifier Profil, B1.15, rotation et retour.

Le filtre push confirme le déclenchement. Échec initial KSP dans naxa-services. Configuration Gradle à la demande sur les modules ciblés. [Contrôle de configuration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51690511282). Les tests instrumentés doivent encore être exécutés sur appareil ou émulateur.

## BULK 3 — Android 14

[Preuve JVM de la BULK 2](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51691866774) sur 4c30bd38bc16a9683ce0e73245e0ca3acdb13e43 avec 23 tests réussis. Le workflow de branche poursuit avec les tests instrumentés et leur rapport XML. Contrôler le catalogue, la restauration et les équipements virtuels. Les équipements physiques restent à qualifier.

## BULK 4 — 25 décembre 2026

Recherche insensible aux accents, effacement et sortie de la liste vide.

Reprise du candidat 0a503b59ef7fbb2a177773100a1a6a4b3bbb4c94 après le [contrôle Android ciblé](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51698304966). Scénarios instrumentés cumulés précédents 15/15. Les tests de cette passe ciblent Bulk4JourneyTest et la navigation concernée. Ne pas assimiler ces résultats à une qualification en production.
