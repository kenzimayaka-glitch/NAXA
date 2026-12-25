# NAXA+ Android · 25 décembre 2026 · 1.0.0 (9)

🟢 APK officiel signé · 🟡 qualification commerciale en cours

Cette note complète la [continuité historique](CONTINUITE_IA_NAXA.md). Le code 9 remplace le code 8 pour la recette. Ne pas relancer la signature de l’ancien candidat.

## Livraison

- [Source consolidée ff177f4b](https://github.com/kenzimayaka-glitch/NAXA/tree/ff177f4bb017da4a1cfaa1af7ac19a4b7be8b3e0/integration/NAXA) sur la branche de consolidation, épinglée par le [workflow de main](https://github.com/kenzimayaka-glitch/NAXA/blob/bf59c7ef046e46cab41b56b123e4c631e10317ed/.github/workflows/naxa-plus-release9.yml). Ne pas compiler directement l’arbre Android de main en supposant qu’il contient ces écarts. Le correctif panier est présent. Les brouillons SQL Ticket Express ne sont pas déployés.
- [APK et SHA256SUMS](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51786359600/artifacts/17849306101) jusqu’au 24 janvier 2027. Aucun envoi au Play Store. Paquet cm.naxa.app.
- SHA-256 APK `c3835db6388c89d0e94e49339dd7d0f097abe5507f74f80d0a3caa14a5e59cbf`
- SHA-256 certificat officiel `7a63082628aaeceee3d0965adb678939f5ef2c5de18d666172d3e300736c52b0`

## Contrôles et suites

- 🟢 [260 tests Release, zéro ignoré, lint vital, alignement, signatures v2 et v3](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51786359600). Les contrôles croisés Web et Android des favoris et ordonnances utilisent des serveurs de test sur le runner. Les scripts manquants viennent des branches historiques des révisions 9eb76f9e et ad733bab.
- 🟢 [Installation Android 15](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51787096685) et réinstallation du même APK, démarrage hors ligne clair puis sombre à 200 %, activité et interface au premier plan. [Rendus de stock et invitations](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51785741337/job/160095329666).
- 🟢 [Association du domaine au certificat](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51786044154) après ajout de l’empreinte au Worker existant. L’émulateur résout le lien en ciblant le paquet. Tester encore le clic sans ciblage depuis un message reçu.
- 🔴 [Compte pilote](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51785741337/job/160095329783). URL présente, NAXA_STORAGE_E2E_ADMIN_EMAIL et NAXA_STORAGE_E2E_ADMIN_PASSWORD indisponibles. Vérifier la réception et l’acceptation des invitations sur deux comptes distincts.
- 🟡 [Réserves métier](https://github.com/kenzimayaka-glitch/NAXA/blob/ff177f4bb017da4a1cfaa1af7ac19a4b7be8b3e0/integration/bouclage-25/01-naxa-plus.md). Contrôler paiement opérateur et reçu réels, génération Gemini, restauration Google après réinstallation, pièces et dépôt DGI autorisé, parité des rôles et des 194 vues, mise à niveau depuis une version officielle antérieure et essai physique. Ne pas comptabiliser les simulations comme des opérations de production.
