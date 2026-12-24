# Loyable — Recette complémentaire du 24 décembre 2026

Candidat Android et référence Web `4c34faabbc1799b39ab103f7bef1cbe90008cbae`. Les 166 contrôles Web et métier et les 44 tests JVM antérieurs restent rattachés à leur campagne. Ils sont exclus de ces résultats.

## Domaine et services hébergés

- 11/11 contrôles Edge et 8/8 sur le relais Web cf-relay-v4. Marketplace publique accessible. Refus attendus pour les accès anonymes au profil, aux avatars, à la facturation, à la gratuité et au sticker opérateur. Origine interdite rejetée. Les huit réponses du relais respectent les contrôles de cache du script.
- Le domaine loyable.naxa.cm sert sept fichiers identiques aux objets Git de référence. Vérification par empreinte sur les trois manifestes, les deux service workers, loyable-pwa-route.js et .well-known/assetlinks.json. Cela ne qualifie pas le reste du déploiement. Le certificat déclaré pour cm.naxa.loyable doit être comparé au signataire final.
- Les 24 dernières exécutions consultées de loyable_prepare_72h ont réussi. Elles préparent les rappels. La réception sur téléphone reste à vérifier.

## Interface publique

Chromium en français sur les pages /, /locataire/ et /marketplace/. Réponses du domaine chargées via curl avec validation TLS et transmises à Chromium par interception Playwright. Accès anonyme uniquement. Aucun débordement horizontal sur les 12 combinaisons de page et de largeur (320, 390, 768, 1366 px). Cette méthode ne valide pas le cache du navigateur ni ses politiques réseau de bout en bout.

axe-core 4.10.3, règles WCAG A et AA jusqu’à 2.1. Contraste insuffisant de la mention de copyright sur les écrans bailleur et locataire. Mesures sur l'accueil de 4,02 à 390 px et 4,25 à 1366 px, seuil de 4,5. Correction limitée au fond de la mention dans tenant-workspace.css. Après injection locale de cette règle sur les pages hébergées, zéro violation automatique sur les huit combinaisons des deux écrans et des quatre largeurs. Une règle reste à examiner manuellement par rendu. Marketplace sans violation détectée à 390 et 1366 px. Publication du correctif et vérification après déploiement en attente.

## Base de test et résilience

PostgreSQL 17 isolé avec rôles et utilisateurs synthétiques, schémas n1-auth à n6. Les 24 exécutions validées comprennent les quatre suites n2 à n5, la matrice n4 (1 623 contrôles, zéro échec), le contrôle n6 (29 tables, 57 fonctions, 39 déclencheurs), le suivi maintenance, les transactions annulées après contrôle de l’expiration QR et des rappels à 72 h, les sept paramètres CAP 24 à 30 ainsi que la rotation des jetons et les sept domaines techniques n6 (acl, owner-tools, marketplace, notifications, support, residual, media).

Deux conditions de reproduction ont été identifiées. Il faut définir loyable.test_cap par session pour application-test.sql. La recherche accentuée échoue avec la locale C simple et réussit avec C.UTF-8 et en_US.UTF-8, cette dernière correspondant à la production. Aucun débit ni rapprochement opérateur réel.

- Sept tests de navigation PWA réussis sur les scripts du domaine dans un environnement Node simulant les événements navigateur, dont les exclusions de requêtes privées, les pages de repli et la conservation des caches étrangers.
- La transaction n6/push-rotation-test.sql confirme le remplacement du jeton côté serveur, le rejet de sa réutilisation par un autre compte, la conservation du nouveau jeton en cas de retour tardif, la désactivation et le refus après révocation. Exécution exclusivement sur la base temporaire.
- Neuf scénarios FCM réussis sur les modules du dépôt avec RPC et transport simulés, dont quota, panne, refus, invalidation, réception partielle et révocation pendant la diffusion. Aucune notification réelle envoyée.
- Contrôles de production en lecture seule. Aucun opérateur actif et aucun des huit documents attendus approuvé pour v2026-11-v1 au moment du contrôle. Maintenir les protections du flux de diffusion. La configuration serveur et la réception après rotation du jeton restent à démontrer. Le service Android ne redéfinit pas onNewToken sur ce candidat.

### Commandes depuis la racine

```sh
node docs/loyable/qualification/hosted-backend-smoke.mjs edge
node docs/loyable/qualification/hosted-backend-smoke.mjs web
node --test docs/loyable/qualification/n6/fcm-resilience.test.mjs docs/loyable/qualification/pwa-navigation.test.mjs
```

## Android

L’assemblage release existant est non signé. SHA-256 `7cd8af8b4dbcca07174d8f7e9890e21d8333bb8072663ad665ed330f73fc0889`. Le rapport Lint debug antérieur indique zéro erreur, 36 avertissements et deux indications. Aucune modification du code Android dans cette passe.

Campagne sur émulateur Android 9 (API 28), sans accélération matérielle, 720 × 1280. Installation réussie des APK debug et androidTest. AndroidJUnitRunner a sélectionné 30 tests. Les 12 scénarios RealNativeJourneysTest requièrent un environnement d’authentification et des données de recette isolés, absents de cette campagne.

- Neuf succès confirmés sur le candidat. Deux parcours en arabe, un contrôle de retrait et de rétablissement des dossiers locataires, trois vérifications des états visuels et de la navigation de détail, trois tests du code PIN dont le verrouillage au cinquième échec.
- Trois échecs de la première exécution à requalifier. LivingDetailMotionProofTest attendait les animations actives alors que le système les avait désactivées sans argument loyable_reduce. LivingDirectLinkNavigationTest a reçu un délai de démarrage dépassé (10 524 ms). LivingPhotoEdgeBackTest ne peut pas charger les API de retour prédictif sur Android 9. Utiliser Android 14 ou plus récent pour le geste animé.
- Dix-huit tests sans verdict lors de cette première exécution. L’émulateur s’est déconnecté pendant OfflineResponsiveTest. Les relances ciblées ont rencontré un redémarrage du service système Android et une indisponibilité du service activity. Aucun résultat manquant n’est compté comme un succès. Aucun essai sur téléphone physique dans cette campagne.

## Décision de livraison

| Chantier | Preuve manquante |
| --- | --- |
| C01 | Intégration du candidat dans main |
| C02 | Débit et rapprochement opérateur réels |
| C03 | Envoi autorisé, réception sur téléphone, renouvellement du jeton Android |
| C04 à C06 | Parcours authentifiés sur environnement isolé, dont publication et maintenance |
| C07 et C08 | Couverture visuelle, retour prédictif Android 14+, TalkBack et performances sur appareil |
| C09 | Restauration indépendante depuis Google Drive |
| C10 | Révocation et isolation sur sessions authentifiées réelles |
| C11 | Publication du correctif CSS et contrôle de parité au-delà des écrans publics |
| C12 | Signature par la clé historique, contrôle du certificat et essai physique du binaire signé |

Aucun changement en production, aucun paiement et aucune approbation juridique effectués durant cette campagne. La diffusion commerciale reste suspendue.
