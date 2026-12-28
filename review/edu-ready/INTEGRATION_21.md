# NAXA Edu 0.7.1 (21) · Complément de continuité du 28 décembre 2026

**Transfert et intégration Android réussis. Signature de distribution en attente du créneau central.** La branche `work/naxa-edu` porte ce complément à la [continuité Audrey du code 21](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/583e604561a2d450553d81f1699ee32087c24e16/docs/apps/campus237/CONTINUITE_CAMPUS237.md). Aucun changement des branches principales.

[Source Audrey](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/tree/13ec9144a696578cd4d253c07367ea4c1dfe96c0/apps/android/campus237) · [Jobly, exécution 52362148226](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/52362148226/job/161956561007) · [Workflow isolé](https://github.com/kenzimayaka-glitch/NAXA/blob/f66777d575b3170f29668132a8cb89c5c1a594ec/.github/workflows/edu-integration21-isolated.yml) · [Registre de preuve](INTEGRATION_21.json) · [Kit de signature inactif](SIGNATURE_21.md)

## Périmètre exécuté

Le client Android complet en variante debug et son APK d’instrumentation ont été compilés une seule fois, sur la source `13ec9144a696578cd4d253c07367ea4c1dfe96c0`. Le runner a signalé un incident au premier démarrage du démon de compilation, puis la compilation a réussi en 2 min 43 s dans le même job. Les hôtes de recette et les données de test sont synthétiques. Seules les deux méthodes jusqu’ici en attente ont été exécutées.

| Contrôle | API 26 | API 35 |
|---|---|---|
| `CampusSchoolExamsTest#verifiedExamPreviewCannotSurviveAChangedMandate` | Réussi | Réussi |
| `CampusFamilySubscriptionTest#summerBoundaryAndRollback` | Réussi | Réussi |

Le premier scénario vérifie l’accès au lien météo dans le calendrier et son absence dans les notes. Dans la vue d’un examen, il ouvre le PDF puis constate sa disparition après correction. Il rouvre la fiche et contrôle l’absence de l’aperçu après retrait du mandat. Le second scénario vérifie le dernier instant valide avant le 1er octobre à Douala, le terme exact, le recul du compteur et le refus d’une continuation estivale hors période. Ces preuves sont des contrôles du client sur émulateur. Elles ne couvrent ni une facture réelle ni la signature d’un document d’autorité.

## Intégrité et préparation du créneau

Les 273 entrées du [manifeste Git](source-blobs.json) ont été relues à la révision Audrey et vérifiées sur Jobly. La charge de 288 816 octets a été transmise sous enveloppe chiffrée à usage unique. Le script de préparation a reproduit le même condensat en mémoire.

SHA-256 de la charge source comprimée — `bdbc54f50bad2dea763424bbd80d41f5d5e0ec31f188098d2deea85515c9a714`

L’enveloppe temporaire a été [retirée de la tête de branche](https://github.com/kenzimayaka-glitch/NAXA/commit/84b440f86e8831c83bfd322739c41485030c78a4). L’étape de suppression des données de travail et de la clé temporaire du runner a réussi. Le [diff de préparation](https://github.com/kenzimayaka-glitch/NAXA/blob/d06b75b3ea4773783f8efb947ef8ae079c34c3f7/review/edu-ready/edu21.patch.in) contient désormais l’empreinte du paquet. Le contrôle d’application et d’inversion en mémoire a restitué le fichier d’origine `cad0bedbd893b87712f03505d2c636735d17053d`.

La prochaine intervention sur le circuit protégé requiert la libération explicite du créneau BTP par le pilote. Seul le fichier `.github/workflows/audrey-edu-android-ui.yml` est proposé pour ce futur passage. Une nouvelle clé publique de réception de l’APK sera nécessaire lors du créneau. Le destinataire du transfert d’entrée sera propre au futur run. Ne pas rejouer ce banc isolé si la source reste identique. Les contrôles obligatoires du circuit officiel restent en place.

## Limites

Le code 20 demeure le dernier APK privé signé. Aucun binaire de distribution produit, aucune signature officielle demandée, aucune publication ni intervention sur le Honor. Le registre reste à 54 exigences qualifiées en laboratoire et 25 partielles. Le [bilan détaillé](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/583e604561a2d450553d81f1699ee32087c24e16/docs/apps/campus237/ANDROID_RESERVES_21.md) reste applicable aux autres périmètres, dont la visioconférence native hébergée, le rattachement scolaire et les justificatifs externes. Les deux points spécifiques désormais résolus sont le transfert de la source et la vérification d’intégration dans le client Android complet.
