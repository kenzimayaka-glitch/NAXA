# NAXA 360 · START-01 · Revue du code 16 · modèle inactif

Seul candidat de cette révision de présentation. Conserver le code 15 signé dans son archive privée. Ce répertoire ne confère aucun droit d’accès à la signature ou à la production. La recette des contrats hébergés et la décision du pilote sont distinctes.

| Contrôle | Référence |
|---|---|
| Source Android | [7e274cb4b7614a19ae8bec85cc9e9b3614ee7d6a](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/tree/7e274cb4b7614a19ae8bec85cc9e9b3614ee7d6a/apps/android/naxa360) |
| Arbre du module | 06d7af05f472f7b19151f537cd3910746ec14b8d · 278 fichiers |
| Charge vérifiée SHA-256 | 7db5edc53a79416b932ace6c7cfe69a86d40ced88ee559448d4271c5707a32d8 |
| Application | cm.naxa.naxa360.nativeqa · 0.9.7 · code 16 · minimum 26 · cible 35 |
| Qualification non signée | [Jobly 52473202373](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/52473202373/job/162329605887) · inspection du paquet sans tâche de signature |
| APK non signé SHA-256 | 2165617a36bc9b3dd55050d8478102123754c25294cd69571187650860f4f456 |
| Modèle sign-097.yml.in SHA-256 | c8d336a4fdff107bbee251108ca00d3c2a5e5a5cfb031f92326e0ae71b7fc67e |
| Certificat historique attendu, SHA-256 DER | a7a92a2de57224c395b611e82b073d040cec58d9ff96747e576935ac9697601e |

Le modèle précédent reste disponible à son commit historique. Le récepteur réassemble les deux fragments du même message authentifié avant toute ouverture. La charge compressée dépasse 1 Mio depuis l’ajout de l’atlas. La coupure est à 960 000 octets de la capsule. Les deux fragments <run>.sealed et <run>-b.sealed sont déposés ensemble et retirés dès la réception sur la branche de transfert dédiée. L’empreinte de la charge et la comparaison de l’arbre demeurent obligatoires. Les exigences de branche et de protection restent les mêmes. Le contrôle du paquet est hors ligne. Le modèle ne sera utilisable qu’après autorisation du pilote et nouvelle vérification du transport. Aucun APK signé n’est produit par cette revue.

En cas de décision ultérieure du pilote, exiger un destinataire de transport éphémère neuf, vérifier le modèle avec prepare.py et faire approuver le changement exact par le circuit protégé. Ne pas reprendre un certificat de transport antérieur. Refuser tout écart du condensat compilé ou du certificat Android. Vérifier ensuite la signature et l’alignement de l’APK final, l’installation initiale et la mise à jour depuis le code 15 officiel avec conservation des données, puis le hachage après archivage privé. Aucune de ces opérations futures n’est attestée par ce document.


## Reconstitution de la charge sur le poste habilité

Prendre les 273 chemins de l’arbre Android précédent `ee98769d6cb28f8076fcee6d17b29a3cb744c30c` triés par chemin relatif, mais lire tous les octets et les modes **au nouveau commit**. Ajouter ensuite, dans cet ordre, les cinq nouveaux chemins du module. Vérifier le nombre de fichiers et la concordance de tous les objets Git avant compression.

1. src/main/java/cm/naxa/naxa360/FamilyLaunch.kt
2. src/androidTest/java/cm/naxa/naxa360/StartSceneTest.kt
3. src/main/res/drawable-nodpi/n360_start_family.webp
4. src/main/res/drawable-nodpi/n360_start_jour.webp
5. src/main/res/drawable-nodpi/n360_start_nuit.webp

Chaque ligne contient chemin, mode entier 420 ou 493 et contenu base64 standard sans coupure. Le tableau racine contient les lignes, le profil public applicatif dans l’ordre projet puis clé publiable, puis un objet vide. JSON compact sans espaces, UTF-8, zlib 1.4 niveau 9. Charge de 1 374 532 octets. Ne jamais publier la charge ou le profil en clair, modifier les protections ni introduire une exception aux contrôles du modèle. La contre-vérification hors ligne a retrouvé exactement une occurrence de chaque WebP par empreinte et le même condensat de paquet sur les deux compilations.
