# NAXA+ 1.0.0 (8) dans Codex Cloud

Utiliser une tâche de livraison privée isolée. Vérifier le checkout de main et l’installation avant d’associer les valeurs personnelles. Aucun secret réel dans la conversation, les fichiers du dépôt, les journaux, le cache ou un environnement partagé. Ne pas lancer les scripts d’un autre produit avec ces valeurs. Retirer les demandes et les entrées temporaires après validation.

Extraire uniquement Worker.zip de NAXA-Plus-1.0.0-8-Livraison-Windows.zip. Ne pas signer l’APK de cette archive ni celui de NAXA-Plus-8-Signature-Java21.zip. Pour Android, utiliser uniquement le kit NAXA-Plus-8-Revision2-Java21.zip (SHA-256 a170d3371a63f772ec4d1ba6020ae038de3bcddae216513ad5ef20a8e23e1391). Extraire dans un nouveau dossier. Empreinte SHA-256 de l’APK non signé 25c9a49f5207be9acb3da99a567ee1ff7e99948647dcf676fcd5700798597962. Vérifier les réserves avant signature commerciale.

## Worker

Demander le secret réseau personnel CLOUDFLARE_API_TOKEN uniquement pour api.cloudflare.com avec les droits du seul Worker naxa-plus. Autoriser aussi naxa-plus.naxa-home.workers.dev pour les contrôles publics sans jeton, et les domaines npm. Node.js 22+ et unzip requis.

Depuis NAXA, exécuter bash .codex/naxa-cloud/worker-vault-8.sh /chemin/Worker.zip check puis, avec mandat de production, remplacer check par deploy. Contrôler les droits, la version active, les gardes et le cron. Si la substitution du secret réseau est incompatible avec le flux de logs ou si les droits sont insuffisants, ne pas élargir le jeton. Confirmer la version effective après tout échec.

## Android

Dans une tâche de signature uniquement, sans installation ou accès réseau pendant la signature, demander NAXA_P12_BASE64 et NAXA_P12_PASSWORD comme variables personnelles directes. Un seul magasin PKCS#12 officiel avec une entrée privée, mot de passe commun au magasin et à la clé. Le certificat est vérifié contre le SHA-256 7a63082628aaeceee3d0965adb678939f5ef2c5de18d666172d3e300736c52b0 relu sur l’APK signé ce59e2c7 de code 1, sans variable d’empreinte à saisir. Requiert Bash, OpenSSL, JDK 17, Android Build Tools 35.0.0 et /dev/shm. La copie décodée du magasin est temporaire. Les valeurs directes restent lisibles par la tâche.

Depuis NAXA, exécuter bash .codex/naxa-cloud/sign-vault-8.sh /chemin/NAXA-Plus-1.0.0-8-non-signe.apk. Conserver l’APK signé hors Git et ses empreintes. Tester sur appareil avant diffusion.
