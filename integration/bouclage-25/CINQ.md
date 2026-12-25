# BOOTIK, LOYABLE, NAXA Services, ZIPPLE et GrillaD

25 décembre 2026 · [Point de départ figé](https://github.com/kenzimayaka-glitch/NAXA/blob/ff177f4bb017da4a1cfaa1af7ac19a4b7be8b3e0/integration/bouclage-25/SIX.md) · [Empreintes et tâches](cinq-preuves.json) · [Détail LOYABLE et Services](CINQ-DUO.md)

**Distribution suspendue pour les cinq applications.** Les APK installés sur Android 15 sont des versions de recette. Leur signature de débogage a été vérifiée par comparaison entre Gradle et apksigner. Aucune clé historique n’a été remplacée et aucun APK n’a été publié.

## Sources retenues

Les correctifs applicatifs sont isolés sur la [branche de finition](https://github.com/kenzimayaka-glitch/NAXA/tree/bulk/cinq-finition-2512) qui prolonge les [15 commits intermédiaires](https://github.com/kenzimayaka-glitch/NAXA/compare/ff177f4bb017da4a1cfaa1af7ac19a4b7be8b3e0...a8d5631ac5ff0df54a2f52f5500dc2ed35ece9cc). Aucune fusion de cette branche dans `main` n’a eu lieu. Les trois branches d’origine sont conservées. Deux contrôles ont été ajoutés séparément à `main` pour [les identités de signature](https://github.com/kenzimayaka-glitch/NAXA/commit/b9dfc86b0df7428e91720325e242cc13a99fa997) et [la comparaison en lecture seule de la PWA Services](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51791251115). Le rapprochement des 644 fichiers reste acquis. NAXA+ poursuit son propre circuit. Aucun déploiement, aucune migration Supabase, aucun débit et aucun message à un client.

Les trois modules Android corrigés sont figés à [9d6bef0a](https://github.com/kenzimayaka-glitch/NAXA/commit/9d6bef0ae0a7e5d93159ac32aee22ac89787f139). Les deux autres restent à [7bf740cf](https://github.com/kenzimayaka-glitch/NAXA/commit/7bf740cfd7ecb5fdebfa3d70c07067ca2b0507a3). Quand la révision du test diffère, la tâche extrait explicitement les sources du produit à la révision indiquée. Le [contrôle du registre réussi pour les cinq applications](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51791931787/job/160115062160) rapproche chaque module Android de sa révision, ses tâches GitHub et les empreintes lues lors des deux installations. La réinstallation du même binaire avec conservation d’un témoin ne prouve pas une mise à niveau depuis une version commerciale antérieure.

## Preuves Android

| Application | Sources | Contrôle Release | Installation et métier sur Android 15 | Signature officielle |
|---|---|---|---|---|
| BOOTIK | `9d6bef0a` | 🟢 [Assemblage non signé](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51790230679/job/160109639107) | 🟢 [Deux tests de caisse](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51790230795/job/160109638387) | 🔴 En attente |
| LOYABLE | `9d6bef0a` | 🟢 [Assemblage non signé](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51790230679/job/160109638700) | 🟢 [Trois tests QR et quittance](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51790230795/job/160109638695) | 🔴 En attente |
| NAXA Services | `9d6bef0a` | 🟢 [Compilation](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51790230679/job/160109638971) | 🟢 [Quatre tests avec Room](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51790230795/job/160109638634) | 🔴 En attente |
| ZIPPLE | `7bf740cf` | 🟢 [Assemblage non signé](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51787955568/job/160102389507) | 🟢 [Cuisine et remise](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51790881780/job/160111714160) | 🔴 En attente |
| GrillaD | `7bf740cf` | 🟢 [Compilation](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51787955568/job/160102389690) | 🟢 [Prime collective et montant dû](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51790099103/job/160109229452) | 🔴 En attente |

Les résultats Android portent uniquement sur les parcours indiqués. Pour BOOTIK, LOYABLE et ZIPPLE, l’assemblage Release utilise une configuration hors ligne. Pour Services et GrillaD, la compilation n’établit pas la construction d’un APK Release. Les empreintes des binaires de recette et de leurs certificats figurent dans le [registre JSON](cinq-preuves.json). Les cinq valeurs `official_signed_apk` sont nulles.

## Écarts traités et limites

### BOOTIK

- 🟢 Après interruption, le client retrouve le mouvement, vérifie le site et le contenu du panier et empêche un second envoi d’une vente déjà confirmée. La caisse passe de 5 000 à 6 600 FCFA et le stock de trois à une unité dans le scénario isolé. Un accusé d’un autre site est rejeté. Deux soumissions simultanées donnent un seul appel. Room est réel et le serveur est simulé.
- 🟢 Les [deux sites isolés](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51787955776/job/160102391062) conservent un avoir unique après perte de réponse. Cette preuve porte sur la révision antérieure et n’est pas ajoutée au nombre des tests Android.
- 🟢 Les [quatre PDF BC, BA, BL et BR](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51790810319/job/160111492107) ont été relus à partir des pages rendues pour l’impression. Les quatre QR, numéros, noms et dates de signature correspondent. La tâche commune a ensuite échoué sur le sélecteur séparé.
- 🟢 La [recette ciblée du retour de pièce](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51793408527/job/160119783190) a ensuite réussi sur `9d6bef0a`. Le sélecteur de fichiers Android a ouvert un PNG de 320 × 180 pixels. Le test vérifie l’absence de dépôt avant confirmation, un seul envoi, les dimensions, deux pixels témoins et la réouverture après réception. La pièce est synthétique et le serveur est simulé.
- 🟡 Vérifier l’avoir et les mouvements avec deux sites hébergés, le scanner et l’imprimante physiques, les pièces et la réception des notifications sur un appareil autorisé.

### LOYABLE

- 🟢 Le statut du QR peut être relu après sa disparition sans recréer le code. L’ancien code reste absent après le retour d’un nouveau. Sept quittances incohérentes sont refusées. Un paiement partiel reste un reçu. Pour 50 000 FCFA intégralement réglés, le PDF compte une page A4 et le QR du PNG renvoie à la bonne archive. Le transport est simulé.
- 🟢 [Rappel unique à 72 h, deux versements et quittance unique](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51788137579/job/160102964925) sur serveur isolé. [Retrait puis republication d’une annonce](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51788945053/job/160105550245) dans le modèle N6. Une ancienne candidature n’autorise plus une décision sur la nouvelle publication.
- 🟡 Les douze rubriques gardent notamment les réserves sur les comptes hébergés, la livraison de l’alerte, l’abonnement et le règlement réels, la restauration Drive et la mise à niveau signée.

### NAXA Services

- 🟢 Le règlement est lié au site, à l’échéance et au solde qui ont été affichés. Deux appuis ne règlent plus le cycle suivant. Les essais couvrent 5 000 puis 10 000 FCFA, un conflit de rendez-vous, la remise, une seule clôture à 7 500 FCFA et 1 kg en stock après réouverture. Un des quatre tests parcourt 13 activités dans trois configurations locales. Ces 39 combinaisons Room ne constituent pas 39 tests supplémentaires.
- 🟢 [Dix vérifications des origines](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51791205946/job/160112754004) ont réussi sur les cinq passerelles. Elles vérifient les réponses OPTIONS et ne prouvent ni la parité des sources déployées ni une connexion métier.
- 🔴 La [construction Web a réussi](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51791251115/job/160112900421). Sur le domaine public, seul le manifeste correspond parmi les trois fichiers comparés. La page d’entrée et le service worker diffèrent du candidat. Aucune publication n’a été lancée.
- 🟡 Les 37 critères actifs sont séparés des six retraits. Restent entre autres la clôture sur deux comptes hébergés, les droits, les périphériques, l’accessibilité et les validations externes. La base Room de cette passe ne démontre pas le chiffrement du cache de production.

### ZIPPLE

- 🟢 Après lecture de l’empreinte et de la taille sur l’émulateur, les 60 267 171 octets installés et réinstallés sont identiques. Le test cuisine suit la préparation, le changement de site, le refus de remise puis l’autorisation sur le bon site. Le transport est simulé.
- 🟢 [Retour de stock après annulation](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51787955564/job/160102389641) et [restauration isolée de deux points](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51788673933/job/160104690951). Le stock ZIPPLE revient de 12 à 14 et la réservation GrillaD passe de 2 à 5 puis à 2. Le rejeu de la restauration ne crée aucune ligne.
- 🟢 [Sept vérifications de la passerelle](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51790502217/job/160110505185) sur [c9ab375a](https://github.com/kenzimayaka-glitch/NAXA/commit/c9ab375a5ca89c8ac564b528b7ea2c6e7170146b). L’inscription accepte l’en-tête Android et le format historique, rejette les identifiants contradictoires et exige toujours l’accord du serveur simulé. Le changement concerne la fonction serveur seule.
- 🔴 La [requête GET sans session](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51790502217/job/160110505600) reçoit HTTP 401. Elle ne démontre ni le déploiement du correctif ni une panne de connexion utilisateur. Le pilote Android des notifications reste réservé au débogage. Reste à qualifier la réception et l’ouverture de la commande, puis le parcours complet et le stock avec les pilotes hébergés.

### GrillaD

- 🟢 Sur l’écran des primes, le test retire un bénéficiaire absent, refuse un montant incohérent, exige une nouvelle lecture et conserve le même identifiant après un accusé erroné. Aucun versement réel.
- 🟢 [Objectif et primes](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51787955564/job/160102389641) et [intrants et pertes](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51788673933/job/160104690951) sur base jetable. Une vente annulée ne participe pas au calcul des deux primes de 5 001 et 5 000 FCFA.
- 🟢 Le [banc de restauration](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51790502205/job/160110505082) chiffre et rouvre un export v3 synthétique, puis réinjecte dix lignes dans onze tables isolées. Le stock disponible vaut cinq, la vente 3 000 FCFA et la caisse 7 900 FCFA. L’essai rejette une mauvaise portée, un mot de passe erroné, les domaines non pris en charge et le rejeu. Une référence invalide annule la transaction.
- 🟡 Ce banc n’installe aucun mécanisme de restauration sur un compte réel. Les domaines supplémentaires non vides sont refusés. Restent Drive, la caméra, la réouverture des photos sur les appareils autorisés, la fluidité physique et la liaison en réseau réel.

## Signature et reprise

Le [contrôle du canal de production](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51790005930) a vérifié les noms historiques et leurs variantes après remise des cinq fichiers. GitHub Actions ne reçoit aucun des cinq coffres. Le contrôle sait comparer l’empreinte du certificat et vérifier la clé sur un défi éphémère en mémoire. Il s’est arrêté avant cette étape.

| Application | Référence et condition de reprise | Contrôle |
|---|---|---|
| BOOTIK | BOOTIK_SIGNING_CERT_SHA256 disponible. Certificat du coffre à comparer. | [Coffre](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51790005930/job/160108922550) |
| LOYABLE | Référence du propriétaire ee4ae58c… disponible dans les deux kits. | [Coffre](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51790005930/job/160108922589) |
| NAXA Services | NAXA_SERVICES_APPROVED_SIGNER_SHA256 désigne le certificat interne bf191f3a… exclu. Le certificat 5bf74d33… signalé exposé reste interdit. | [Décision séparée](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51790005930/job/160108922777) |
| ZIPPLE | ZIPPLE_SIGNING_CERT_SHA256 disponible. Certificat du coffre à comparer. | [Coffre](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51790005930/job/160108922525) |
| GrillaD | GRILLAD_SIGNING_CERT_SHA256 disponible. Le circuit historique impose aussi un dépôt privé, les contrôles de la révision qualifiée et la version de distribution. Le dépôt Jobly est public. | [Coffre](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51790005930/job/160108922095) · [Garde historique](../FAMILLE-NAXA/.github/workflows/grillad-commercial-release.yml) |

### Raccorder les coffres sans les exposer

Le propriétaire peut utiliser les [paramètres GitHub](https://github.com/kenzimayaka-glitch/NAXA/settings/environments) de l’environnement `production`. Chaque coffre est codé en Base64 dans un secret. Ne transmettre ni ce texte, ni le fichier, ni les mots de passe dans une conversation ou dans Git.

| Cas | Secrets du canal protégé |
|---|---|
| BOOTIK, LOYABLE, ZIPPLE, GRILLAD | Remplacer APP par le nom en capitales dans `APP_SIGNING_KEYSTORE_B64` et `APP_SIGNING_STORE_PASSWORD`. Si le coffre contient plusieurs entrées ou qu’un mot de passe distinct est utilisé, compléter `APP_SIGNING_KEY_ALIAS` et `APP_SIGNING_KEY_PASSWORD`. |
| NAXA Services | Obtenir d’abord la décision du propriétaire sur le certificat de production du paquet `cm.naxa.naxaservices`, distinct du bénéficiaire. Rapprocher l’empreinte publique de [six-origines.json](six-origines.json) et faire examiner la décision avant toute signature. Les secrets sont `NAXA_SERVICES_RELEASE_KEYSTORE_BASE64`, `NAXA_SERVICES_RELEASE_STORE_PASSWORD`, `NAXA_SERVICES_RELEASE_KEY_ALIAS` et `NAXA_SERVICES_RELEASE_KEY_PASSWORD`. |

L’[assistant de transfert PowerShell](Coffres-Jobly.ps1) est facultatif. Il nécessite PowerShell 7.2 ou plus et la commande GitHub CLI connectée au compte propriétaire. Après téléchargement du script, adapter le chemin du dossier privé. La première commande affiche les fichiers attendus. La seconde demande confirmation pour chacun puis transporte uniquement le coffre et son mot de passe dans les secrets de production. Il ignore les configurations préexistantes et exclut Services. [Seule la prévisualisation a été testée](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51790763662/job/160111352291), avec des fichiers factices. Si le second secret échoue, compléter le secret manquant dans GitHub sans remplacer le premier.

```powershell
./Coffres-Jobly.ps1 -Dossier 'C:\Release'
./Coffres-Jobly.ps1 -Dossier 'C:\Release' -Importer
```

Après modification des secrets concernés, exécuter le [contrôle d’identité](https://github.com/kenzimayaka-glitch/NAXA/actions/workflows/cinq-controle-identites.yml) sur main. Avant toute livraison, vérifier les paramètres de connexion réels, signer la révision métier retenue sur le canal autorisé et contrôler le paquet, la version, l’empreinte et l’installation du binaire signé. Les APK hors ligne et les fichiers de débogage ne doivent pas être distribués. La [vérification des comptes pilotes](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774466444/job/160065652721) ne confirme pas les accès LOYABLE, Services et GrillaD. Les [paramètres de livraison BOOTIK et ZIPPLE](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51774466444/job/160065707606) restent également à fournir.
