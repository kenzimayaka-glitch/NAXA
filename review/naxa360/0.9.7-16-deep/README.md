# NAXA 360 · Revue finale du code 16 · modèle inactif

Seul candidat de cette révision de présentation. Conserver le code 15 signé dans son archive privée. Ce répertoire ne confère aucun droit d’accès à la signature ou à la production. La recette des contrats hébergés et la décision du pilote sont distinctes.

| Contrôle | Référence |
|---|---|
| Source Android | [e528f1b44e90d0aeba8eff3cf20c8822b9f5d5dc](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/tree/e528f1b44e90d0aeba8eff3cf20c8822b9f5d5dc/apps/android/naxa360) |
| Arbre du module | ee98769d6cb28f8076fcee6d17b29a3cb744c30c · 273 fichiers |
| Charge vérifiée SHA-256 | fac4e169e227395b30009553a97f6465caf56ac78ea49749c3c5f0bd35bb4990 |
| Application | cm.naxa.naxa360.nativeqa · 0.9.7 · code 16 · minimum 26 · cible 35 |
| Qualification non signée | [Jobly 52436370234](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/52436370234/job/162208345223) · inspection du paquet sans tâche de signature |
| APK non signé SHA-256 | 3fcb3565cbf0a9702585caefeae1220c6f797489178019126950abd193144355 |
| Modèle sign-097.yml.in SHA-256 | f0ede47d6317b469a8106e33db12c88943ff5065418bc1a6b282b2dac3383bc8 |
| Certificat historique attendu, SHA-256 DER | a7a92a2de57224c395b611e82b073d040cec58d9ff96747e576935ac9697601e |

Le modèle précédent reste disponible à son commit historique. Les seuls changements des ancrages concernent la révision, l’arbre, la charge, les deux comparaisons du paquet non signé et le contexte de transfert. Les exigences de branche et de protection restent les mêmes. Le contrôle de transport utilise des objets jetables et des octets aléatoires dans Jobly. Il ne signe aucun APK.

En cas de décision ultérieure du pilote, exiger un destinataire de transport éphémère neuf, vérifier le modèle avec prepare.py et faire approuver le changement exact par le circuit protégé. Ne pas reprendre un certificat de transport antérieur. Refuser tout écart du condensat compilé ou du certificat Android. Vérifier ensuite la signature et l’alignement de l’APK final, l’installation initiale et la mise à jour depuis le code 15 officiel avec conservation des données, puis le hachage après archivage privé. Aucune de ces opérations futures n’est attestée par ce document.
