# Configuration GitHub Actions de NAXA et FAMILLE-NAXA

25 décembre 2026 · [Contrôle des 107 entrées](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51733693986)

Les listes fournies pour les deux dépôts historiques comprennent 22 et 55 secrets, 4 et 22 variables. Les deux noms Cloudflare communs ramènent le total à 75 secrets et 26 variables. Quatre noms figurent dans les deux catégories. Les six accès supplémentaires correspondent au workflow de migration.

Le contrôle mesure la disponibilité de chaque nom pour le job push sur la branche de migration sans environnement associé. Une valeur disponible peut être différente de celle de la source. Les droits et la validité restent à tester. Une entrée indisponible peut aussi relever d’un autre environnement. Aucun transfert de données effectué.

## Décisions avant bascule

- Conserver les originaux des 24 paramètres de signature Android des six applications et la clé de chiffrement des sauvegardes. Vérifier les certificats avant diffusion.
- Vérifier séparément les autorisations Cloudflare pour chaque service.
- Conserver la configuration de production Loyable sur la source tant que la fonction loyable-auth et les droits d’accès ne sont pas validés sur la cible. Mettre à jour ensemble l’URL et la clé publique à la bascule.
- Garder les deux paramètres NAXA_STORAGE_E2E sur le projet de test. Vérifier les références secrets et vars dans les workflows avant de retirer un doublon.
- Vérifier la destination réelle de NAXA_DATABASE_URL et SUPABASE_SERVICE_ROLE_KEY avant de les associer à la source NAXA+. Les clés anonymes ne donnent pas les accès administratifs de migration.

## Inventaire par catégorie

| Type | Nom | Origine | Disponibilité Jobly |
|---|---|---|---|
| Secret | `AGRICOLTE_OPENALEX_API_KEY` | FAMILLE-NAXA | Indisponible |
| Secret | `BOOTIK_PILOT_DELIVERY_PASSWORD` | FAMILLE-NAXA | Indisponible |
| Secret | `BOOTIK_SIGNING_KEYSTORE_B64` | FAMILLE-NAXA | Indisponible |
| Secret | `BOOTIK_SIGNING_KEY_ALIAS` | FAMILLE-NAXA | Indisponible |
| Secret | `BOOTIK_SIGNING_KEY_PASSWORD` | FAMILLE-NAXA | Indisponible |
| Secret | `BOOTIK_SIGNING_STORE_PASSWORD` | FAMILLE-NAXA | Indisponible |
| Secret | `CLOUDFLARE_ACCOUNT_ID` | NAXA + FAMILLE-NAXA | Disponible |
| Secret | `CLOUDFLARE_API_TOKEN` | NAXA + FAMILLE-NAXA | Disponible |
| Secret | `FIREBASE_SERVICE_ACCOUNT_JSON` | NAXA | Indisponible |
| Secret | `GEMINI_API_KEY` | NAXA | Indisponible |
| Secret | `GRILLAD_HOSTED_REPLAY_OWNER_PASSWORD` | FAMILLE-NAXA | Indisponible |
| Secret | `GRILLAD_HOSTED_REPLAY_OWNER_PHONE` | FAMILLE-NAXA | Indisponible |
| Secret | `GRILLAD_HOSTED_REPLAY_SELLER_PASSWORD` | FAMILLE-NAXA | Indisponible |
| Secret | `GRILLAD_HOSTED_REPLAY_SELLER_PHONE` | FAMILLE-NAXA | Indisponible |
| Secret | `GRILLAD_SIGNING_KEYSTORE_B64` | FAMILLE-NAXA | Indisponible |
| Secret | `GRILLAD_SIGNING_KEY_ALIAS` | FAMILLE-NAXA | Indisponible |
| Secret | `GRILLAD_SIGNING_KEY_PASSWORD` | FAMILLE-NAXA | Indisponible |
| Secret | `GRILLAD_SIGNING_STORE_PASSWORD` | FAMILLE-NAXA | Indisponible |
| Secret | `GROQ_API_KEY` | NAXA | Indisponible |
| Secret | `LOYABLE_AUTH_URL` | FAMILLE-NAXA | Indisponible |
| Secret | `LOYABLE_CLOUDFLARE_API_TOKEN` | FAMILLE-NAXA | Indisponible |
| Secret | `LOYABLE_E2E_PASSWORD` | FAMILLE-NAXA | Indisponible |
| Secret | `LOYABLE_FIREBASE_API_KEY` | FAMILLE-NAXA | Indisponible |
| Secret | `LOYABLE_FIREBASE_APP_ID` | FAMILLE-NAXA | Indisponible |
| Secret | `LOYABLE_FIREBASE_PROJECT` | FAMILLE-NAXA | Indisponible |
| Secret | `LOYABLE_FIREBASE_SENDER` | FAMILLE-NAXA | Indisponible |
| Secret | `LOYABLE_KEYSTORE_BASE64` | FAMILLE-NAXA | Indisponible |
| Secret | `LOYABLE_KEY_ALIAS` | FAMILLE-NAXA | Indisponible |
| Secret | `LOYABLE_KEY_PASSWORD` | FAMILLE-NAXA | Indisponible |
| Secret | `LOYABLE_O08C_LOGIN` | FAMILLE-NAXA | Indisponible |
| Secret | `LOYABLE_O08C_MEMBER_ID` | FAMILLE-NAXA | Indisponible |
| Secret | `LOYABLE_O08C_ORG_ID` | FAMILLE-NAXA | Indisponible |
| Secret | `LOYABLE_O08C_PASSWORD` | FAMILLE-NAXA | Indisponible |
| Secret | `LOYABLE_PUBLIC_KEY` | FAMILLE-NAXA | Indisponible |
| Secret | `LOYABLE_STORE_PASSWORD` | FAMILLE-NAXA | Indisponible |
| Secret | `NAXA_ANDROID_KEYSTORE_BASE64` | NAXA | Indisponible |
| Secret | `NAXA_ANDROID_KEYSTORE_PASSWORD` | NAXA | Indisponible |
| Secret | `NAXA_ANDROID_KEY_ALIAS` | NAXA | Indisponible |
| Secret | `NAXA_ANDROID_KEY_PASSWORD` | NAXA | Indisponible |
| Secret | `NAXA_BACKUP_ENCRYPTION_KEY` | NAXA | Indisponible |
| Secret | `NAXA_COUNTER_QA_CF_API_TOKEN` | NAXA | Indisponible |
| Secret | `NAXA_DATABASE_PASSWORD` | NAXA | Indisponible |
| Secret | `NAXA_DATABASE_URL` | NAXA | Indisponible |
| Secret | `NAXA_DRIVE_GOOGLE_SERVICES_JSON` | NAXA | Indisponible |
| Secret | `NAXA_REPLAY_AUTH_MANAGEMENT_TOKEN` | NAXA | Indisponible |
| Secret | `NAXA_REPLAY_GRILLAD_OWNER_PASSWORD` | FAMILLE-NAXA | Indisponible |
| Secret | `NAXA_REPLAY_GRILLAD_OWNER_PHONE` | FAMILLE-NAXA | Indisponible |
| Secret | `NAXA_REPLAY_GRILLAD_SELLER_PASSWORD` | FAMILLE-NAXA | Indisponible |
| Secret | `NAXA_REPLAY_GRILLAD_SELLER_PHONE` | FAMILLE-NAXA | Indisponible |
| Secret | `NAXA_SERVICES_RELEASE_KEYSTORE_BASE64` | FAMILLE-NAXA | Indisponible |
| Secret | `NAXA_SERVICES_RELEASE_KEY_ALIAS` | FAMILLE-NAXA | Indisponible |
| Secret | `NAXA_SERVICES_RELEASE_KEY_PASSWORD` | FAMILLE-NAXA | Indisponible |
| Secret | `NAXA_SERVICES_RELEASE_STORE_PASSWORD` | FAMILLE-NAXA | Indisponible |
| Secret | `NAXA_SERVICES_SUPABASE_ANON_KEY` | FAMILLE-NAXA | Indisponible |
| Secret | `NAXA_STORAGE_E2E_ADMIN_EMAIL` | NAXA | Indisponible |
| Secret | `NAXA_STORAGE_E2E_ADMIN_KEY` | NAXA | Indisponible |
| Secret | `NAXA_STORAGE_E2E_ADMIN_PASSWORD` | NAXA | Indisponible |
| Secret | `NAXA_STORAGE_E2E_ANON_KEY` | NAXA | Indisponible |
| Secret | `NAXA_STORAGE_E2E_URL` | NAXA | Indisponible |
| Secret | `NS_ATTENDANCE_CLEANUP_SECRET` | FAMILLE-NAXA | Indisponible |
| Secret | `NS_E2E_BASE_URL` | FAMILLE-NAXA | Indisponible |
| Secret | `NS_E2E_ENVIRONMENT` | FAMILLE-NAXA | Indisponible |
| Secret | `NS_E2E_OTHER_TENANT_LOGIN` | FAMILLE-NAXA | Indisponible |
| Secret | `NS_E2E_OTHER_TENANT_PASSWORD` | FAMILLE-NAXA | Indisponible |
| Secret | `NS_E2E_PROMOTER_LOGIN` | FAMILLE-NAXA | Indisponible |
| Secret | `NS_E2E_PROMOTER_PASSWORD` | FAMILLE-NAXA | Indisponible |
| Secret | `SUPABASE_SERVICE_ROLE_KEY` | NAXA | Indisponible |
| Secret | `SUPABASE_URL` | NAXA | Indisponible |
| Secret | `ZIPPLE_CLOUDFLARE_API_TOKEN` | FAMILLE-NAXA | Indisponible |
| Secret | `ZIPPLE_FCM_SERVICE_ACCOUNT_JSON` | FAMILLE-NAXA | Indisponible |
| Secret | `ZIPPLE_PILOT_DELIVERY_PASSWORD` | FAMILLE-NAXA | Indisponible |
| Secret | `ZIPPLE_SIGNING_KEYSTORE_B64` | FAMILLE-NAXA | Indisponible |
| Secret | `ZIPPLE_SIGNING_KEY_ALIAS` | FAMILLE-NAXA | Indisponible |
| Secret | `ZIPPLE_SIGNING_KEY_PASSWORD` | FAMILLE-NAXA | Indisponible |
| Secret | `ZIPPLE_SIGNING_STORE_PASSWORD` | FAMILLE-NAXA | Indisponible |
| Variable | `BOOTIK_FIREBASE_API_KEY` | FAMILLE-NAXA | Indisponible |
| Variable | `BOOTIK_FIREBASE_APP_ID` | FAMILLE-NAXA | Indisponible |
| Variable | `BOOTIK_FIREBASE_PROJECT` | FAMILLE-NAXA | Indisponible |
| Variable | `BOOTIK_FIREBASE_SENDER` | FAMILLE-NAXA | Indisponible |
| Variable | `BOOTIK_SIGNING_CERT_SHA256` | FAMILLE-NAXA | Indisponible |
| Variable | `GRILLAD_FIREBASE_API_KEY` | FAMILLE-NAXA | Indisponible |
| Variable | `GRILLAD_FIREBASE_APP_ID` | FAMILLE-NAXA | Indisponible |
| Variable | `GRILLAD_FIREBASE_PROJECT` | FAMILLE-NAXA | Indisponible |
| Variable | `GRILLAD_FIREBASE_SENDER` | FAMILLE-NAXA | Indisponible |
| Variable | `GRILLAD_SIGNING_CERT_SHA256` | FAMILLE-NAXA | Indisponible |
| Variable | `LOYABLE_AUTH_URL` | FAMILLE-NAXA | Indisponible |
| Variable | `LOYABLE_MARKETPLACE_URL` | FAMILLE-NAXA | Indisponible |
| Variable | `LOYABLE_PUBLIC_KEY` | FAMILLE-NAXA | Indisponible |
| Variable | `NAXA_ANDROID_PREVIOUS_VERSION_CODE` | NAXA | Indisponible |
| Variable | `NAXA_ANDROID_SIGNING_CERT_SHA256` | NAXA | Indisponible |
| Variable | `NAXA_ANDROID_VERSION_CODE` | NAXA | Indisponible |
| Variable | `NAXA_ANDROID_VERSION_NAME` | NAXA | Indisponible |
| Variable | `NAXA_SERVICES_APPROVED_SIGNER_SHA256` | FAMILLE-NAXA | Indisponible |
| Variable | `NAXA_SERVICES_FIREBASE_API_KEY` | FAMILLE-NAXA | Indisponible |
| Variable | `NAXA_STORAGE_E2E_ANON_KEY` | FAMILLE-NAXA | Indisponible |
| Variable | `NAXA_STORAGE_E2E_URL` | FAMILLE-NAXA | Indisponible |
| Variable | `ZIPPLE_FIREBASE_API_KEY` | FAMILLE-NAXA | Indisponible |
| Variable | `ZIPPLE_FIREBASE_APP_ID` | FAMILLE-NAXA | Indisponible |
| Variable | `ZIPPLE_FIREBASE_PROJECT` | FAMILLE-NAXA | Indisponible |
| Variable | `ZIPPLE_FIREBASE_SENDER` | FAMILLE-NAXA | Indisponible |
| Variable | `ZIPPLE_SIGNING_CERT_SHA256` | FAMILLE-NAXA | Indisponible |
| Secret | `FAMILLE_NAXA_SOURCE_DB_URL` | Migration | Indisponible |
| Secret | `FAMILLE_NAXA_SOURCE_SERVICE_ROLE_KEY` | Migration | Indisponible |
| Secret | `NAXA_JOBLY_DB_URL` | Migration | Indisponible |
| Secret | `NAXA_JOBLY_SERVICE_ROLE_KEY` | Migration | Indisponible |
| Secret | `NAXA_SOURCE_DB_URL` | Migration | Indisponible |
| Secret | `NAXA_SOURCE_SERVICE_ROLE_KEY` | Migration | Indisponible |
