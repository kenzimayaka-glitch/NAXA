# Vigil by Naxa — CDC · 3

[Source de référence](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md) · [Cas numérotés](Registre.md) · [Preuves](Preuves.md) · [Visuel](Videos.md)

Les liens L renvoient au texte intégral. Un passage long peut porter plusieurs conditions. Les tests nommés, décisions récentes et limites du registre priment sur cet index de lecture. 🟡 Le sujet a un socle ou une référence identifiée, à vérifier. 🔴 La preuve du parcours complet manque dans le périmètre revu. Une piste de code est un rapprochement thématique, jamais une validation. Les propositions et sources historiques restent du contexte.


## 14.10 Test, maintenance et preuve

Documenter compatibilité et limites par équipement

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L879](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L879) | échéance de maintenance ; | Contrôle de section |
| 🔴 | [L880](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L880) | test fonctionnel selon fabricant ; | Contrôle de section |
| 🟡 | [L881](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L881) | contrôle de l'intégrité des circuits ; | [SecurityNativeWorkspace](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeWorkspace.kt) |
| 🔴 | [L883](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L883) | rapport de défaut ; | Contrôle de section |
| 🔴 | [L884](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L884) | rapport de mise en service ; | Contrôle de section |
| 🔴 | [L885](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L885) | validation par installateur/technicien compétent. | Contrôle de section |
| 🔴 | [L887](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L887) | Les essais utilisent les méthodes et outils prescrits par le fabricant et la norme applicable. Ne pas provoquer de fumée, flamme ou rejet de gaz réel hors procédure professionnelle contrôlée. | Qualification matérielle par modèle et site requise. Simulation insuffisante. |

## 15.1 Analyses vidéo

Comparer alertes à un jeu de référence validé

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L897](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L897) | détection de personne/véhicule ; | Contrôle de section |
| 🔴 | [L898](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L898) | franchissement de ligne ; | Contrôle de section |
| 🔴 | [L899](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L899) | intrusion de zone ; | Contrôle de section |
| 🔴 | [L900](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L900) | occupation et comptage anonyme ; | Contrôle de section |
| 🔴 | [L901](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L901) | stationnement prolongé ; | Contrôle de section |
| 🔴 | [L902](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L902) | objet laissé ou retiré ; | Contrôle de section |
| 🔴 | [L903](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L903) | mouvement inhabituel ; | Fournir deux captures en mouvement, normale et réduite, avec interruption et retour. |
| 🔴 | [L904](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L904) | sabotage/caméra masquée ; | Contrôle de section |
| 🔴 | [L905](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L905) | caméra déplacée ; | Contrôle de section |
| 🔴 | [L906](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L906) | comportement ou mouvement incompatible avec un horaire/zone, avec règles transparentes ; | Fournir deux captures en mouvement, normale et réduite, avec interruption et retour. |
| 🔴 | [L907](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L907) | analyse thermique/flamme lorsque capteur approprié ; | Contrôle de section |
| 🔴 | [L908](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L908) | recherche d'événements dans les métadonnées. | Contrôle de section |

## 15.2 Analyses audio

Comparer alertes à un jeu de référence validé

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L912](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L912) | sirène ; | Qualification matérielle par modèle et site requise. Simulation insuffisante. |
| 🔴 | [L913](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L913) | bris de verre ; | Contrôle de section |
| 🔴 | [L914](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L914) | choc ; | Contrôle de section |
| 🔴 | [L915](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L915) | appel à l'aide/cri lorsque faisable et juridiquement autorisé ; | Contrôle de section |
| 🔴 | [L916](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L916) | bruit industriel anormal ; | Contrôle de section |
| 🔴 | [L917](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L917) | signal acoustique d'un équipement ; | Contrôle de section |
| 🔴 | [L918](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L918) | événement acoustique persistant. | Contrôle de section |
| 🔴 | [L920](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L920) | Ne pas transcrire automatiquement les conversations ni identifier les personnes par la voix. Les fonctions d'analyse doivent être paramétrées, justifiées et limitées. | Contrôle de section |

## 15.3 Corrélation multimodale

Comparer alertes à un jeu de référence validé

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L924](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L924) | Exemples : | Contrôle de section |
| 🔴 | [L925](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L925) | ouverture de porte + mouvement vidéo + badge refusé ; | Fournir deux captures en mouvement, normale et réduite, avec interruption et retour. |
| 🔴 | [L926](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L926) | caméra déconnectée + perte d'alimentation + alarme de sabotage ; | Qualification matérielle par modèle et site requise. Simulation insuffisante. |
| 🟡 | [L927](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L927) | mouvement + sortie de zone + absence de pointage valide ; | [SecurityAttendanceCapture](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityAttendanceCapture.kt) |
| 🔴 | [L928](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L928) | préalarme fumée + température en hausse + deuxième détecteur ; | Qualification matérielle par modèle et site requise. Simulation insuffisante. |
| 🟡 | [L929](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L929) | présence dans une zone interdite + horaire fermé ; | [SecurityAttendanceCapture](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityAttendanceCapture.kt) |
| 🟡 | [L930](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L930) | GPS d'un agent + checkpoint de ronde non atteint ; | [SecurityNativeField](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeField.kt) |
| 🔴 | [L931](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L931) | traceur véhicule + mouvement hors zone ; | Fournir deux captures en mouvement, normale et réduite, avec interruption et retour. |
| 🔴 | [L932](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L932) | alarme intrusion et déclenchement manuel. | Qualification matérielle par modèle et site requise. Simulation insuffisante. |
| 🔴 | [L934](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L934) | La corrélation ne doit pas retarder un système local certifié. Elle sert à enrichir le contexte, prioriser et aider les responsables. | Contrôle de section |

## 15.4 Alertes

Comparer alertes à un jeu de référence validé

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L938](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L938) | Niveaux : | Contrôle de section |
| 🔴 | [L939](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L939) | P1 : événement critique nécessitant une action immédiate selon le plan du client ; | Contrôle de section |
| 🔴 | [L940](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L940) | P2 : événement grave ou fortement suspect ; | Contrôle de section |
| 🔴 | [L941](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L941) | P3 : anomalie importante ou maintenance ; | Contrôle de section |
| 🔴 | [L942](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L942) | P4 : information, statistique ou action non urgente. | Contrôle de section |
| 🔴 | [L944](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L944) | La gravité et la confiance IA sont séparées. Une alarme incendie issue de la centrale reste une alarme incendie même si l'IA n'a pas d'image ou classe l'image comme incertaine. | Qualification matérielle par modèle et site requise. Simulation insuffisante. |

## 15.5 Gestion anti-bruit

Comparer alertes à un jeu de référence validé

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L948](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L948) | déduplication ; | Contrôle de section |
| 🟡 | [L949](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L949) | regroupement par incident ; | [SecurityIncidentTimeline](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityIncidentTimeline.kt) |
| 🔴 | [L950](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L950) | fenêtre de corrélation ; | Contrôle de section |
| 🔴 | [L951](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L951) | règles par site/zone/horaire ; | Contrôle de section |
| 🔴 | [L952](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L952) | seuils configurables et historisés ; | Contrôle de section |
| 🔴 | [L953](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L953) | suppression des répétitions non pertinentes sans masquer la source ; | Contrôle de section |
| 🔴 | [L954](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L954) | maintien des alarmes critiques ; | Qualification matérielle par modèle et site requise. Simulation insuffisante. |
| 🔴 | [L955](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L955) | accusés et escalades ; | Contrôle de section |
| 🔴 | [L956](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L956) | mesure des faux positifs et faux négatifs ; | Contrôle de section |
| 🔴 | [L957](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L957) | retour opérateur pour amélioration. | Contrôle de section |

## 15.6 Assistant IA

Comparer alertes à un jeu de référence validé

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L961](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L961) | expliquer un événement ; | Contrôle de section |
| 🔴 | [L962](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L962) | résumer le journal du site ; | Contrôle de section |
| 🔴 | [L963](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L963) | rechercher les séquences par métadonnées ; | Contrôle de section |
| 🟡 | [L964](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L964) | proposer une checklist d'intervention ; | [SecurityIncidentTimeline](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityIncidentTimeline.kt) |
| 🔴 | [L965](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L965) | préparer un rapport ; | Contrôle de section |
| 🔴 | [L966](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L966) | signaler les équipements en maintenance ; | Contrôle de section |
| 🔴 | [L967](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L967) | analyser les tendances ; | Contrôle de section |
| 🔴 | [L968](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L968) | aider à configurer des règles ; | Contrôle de section |
| 🔴 | [L969](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L969) | guider l'utilisateur ; | Contrôle de section |
| 🔴 | [L970](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L970) | proposer des actions réversibles et autorisées. | Contrôle de section |
| 🔴 | [L972](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L972) | L'assistant ne déclenche pas seul les commandes sensibles et ne prétend pas avoir vérifié une personne, une intrusion ou un incendie lorsque les données ne le prouvent pas. | Qualification matérielle par modèle et site requise. Simulation insuffisante. |

## 16.1 Visiteurs

Vérifier registre, code unique et sortie

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L980](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L980) | pré-enregistrement ; | Contrôle de section |
| 🟡 | [L981](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L981) | identité et informations nécessaires ; | Contrôle de section |
| 🟡 | [L982](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L982) | rendez-vous/raison ; | Contrôle de section |
| 🟡 | [L983](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L983) | QR temporaire ; | Contrôle de section |
| 🟡 | [L984](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L984) | badge ; | Contrôle de section |
| 🟡 | [L985](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L985) | personne hôte ; | Contrôle de section |
| 🟡 | [L986](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L986) | site/zone autorisé ; | Contrôle de section |
| 🟡 | [L987](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L987) | entrée et sortie ; | Contrôle de section |
| 🟡 | [L988](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L988) | expiration automatique ; | Contrôle de section |
| 🟡 | [L989](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L989) | liste des visiteurs présents ; | [SecurityNativeVisitorPass](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeVisitorPass.kt) |
| 🟡 | [L990](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L990) | visiteur non sorti ; | [SecurityNativeVisitorPass](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeVisitorPass.kt) |

## 16.2 Véhicules

Vérifier registre, code unique et sortie

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L995](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L995) | flotte autorisée ; | Contrôle de section |
| 🟡 | [L996](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L996) | plaque si la lecture est disponible et légitime ; | Contrôle de section |
| 🟡 | [L997](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L997) | QR/badge véhicule ; | Contrôle de section |
| 🟡 | [L998](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L998) | entrée/sortie ; | Contrôle de section |
| 🟡 | [L999](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L999) | barrières et parkings ; | Contrôle de section |
| 🟡 | [L1000](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1000) | places/aires ; | Contrôle de section |
| 🟡 | [L1002](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1002) | alerte véhicule inconnu ; | Contrôle de section |
| 🟡 | [L1003](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1003) | GPS de flotte ; | [SecurityAttendanceCapture](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityAttendanceCapture.kt) |
| 🟡 | [L1004](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1004) | rapport. | Contrôle de section |
| 🟡 | [L1006](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1006) | La reconnaissance de plaque est une fonction sensible qui nécessite une finalité et des conditions de traitement appropriées. | Contrôle de section |

## 16.3 Sécurité personnelle

Vérifier registre, code unique et sortie

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L1010](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1010) | bouton SOS ; | Contrôle de section |
| 🟡 | [L1011](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1011) | géolocalisation d'urgence ; | Contrôle de section |
| 🟡 | [L1012](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1012) | alerte d'immobilité ; | Contrôle de section |
| 🟡 | [L1013](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1013) | détection de chute lorsque l'appareil supporte la fonction ; | Contrôle de section |
| 🟡 | [L1014](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1014) | détection de perte de verticalité si le capteur le permet ; | Contrôle de section |
| 🟡 | [L1015](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1015) | alerte homme à terre ; | Contrôle de section |
| 🟡 | [L1016](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1016) | check-in de travailleur isolé ; | Contrôle de section |
| 🟡 | [L1017](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1017) | rappel de sécurité ; | Contrôle de section |
| 🟡 | [L1018](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1018) | vérification de situation ; | Contrôle de section |
| 🟡 | [L1019](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1019) | escalade si aucune réponse ; | Contrôle de section |
| 🟡 | [L1020](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1020) | historique. | Contrôle de section |
| 🟡 | [L1022](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1022) | La chute ou l'immobilité détectée par un téléphone n'est pas une preuve médicale. Il faut présenter une alerte à confirmer. | [SecurityNativeEvidencePolicy](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeEvidencePolicy.kt) |

## 17. ERP de sécurité — périmètre Professional

Rapprocher planning, remplacement et budget

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L1030](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1030) | gestion des organisations, contrats et sites ; | [SecurityNativeWorkspace](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeWorkspace.kt) |
| 🔴 | [L1031](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1031) | bâtiments, plans et zones ; | Contrôle de section |
| 🔴 | [L1032](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1032) | inventaire des équipements ; | Contrôle de section |
| 🔴 | [L1033](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1033) | profils, équipes et affectations ; | Contrôle de section |
| 🔴 | [L1034](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1034) | planning, vacations et horaires ; | Contrôle de section |
| 🟡 | [L1035](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1035) | présence et pointage ; | [SecurityAttendanceCapture](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityAttendanceCapture.kt) |
| 🟡 | [L1036](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1036) | rondes et checkpoints ; | [SecurityNativeField](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeField.kt) |
| 🟡 | [L1037](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1037) | visiteurs et accès ; | [SecurityNativeVisitorPass](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeVisitorPass.kt) |
| 🔴 | [L1038](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1038) | alarmes et règles ; | Qualification matérielle par modèle et site requise. Simulation insuffisante. |
| 🟡 | [L1039](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1039) | événements et incidents ; | [SecurityIncidentTimeline](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityIncidentTimeline.kt) |
| 🟡 | [L1040](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1040) | demandes/interventions ; | [SecurityIncidentTimeline](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityIncidentTimeline.kt) |
| 🔴 | [L1041](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1041) | ordres de travail ; | Contrôle de section |
| 🔴 | [L1042](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1042) | maintenance préventive/corrective ; | Contrôle de section |
| 🔴 | [L1043](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1043) | planning d'entretien ; | Contrôle de section |
| 🔴 | [L1044](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1044) | documents, garanties et licences ; | Contrôle de section |
| 🔴 | [L1045](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1045) | pièces et consommables de maintenance ; | Contrôle de section |
| 🔴 | [L1046](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1046) | fournisseurs/installateurs tiers ; | Contrôle de section |
| 🔴 | [L1047](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1047) | contrats de maintenance ; | Contrôle de section |
| 🔴 | [L1048](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1048) | tickets support ; | Contrôle de section |
| 🔴 | [L1049](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1049) | rapports ; | Contrôle de section |
| 🔴 | [L1050](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1050) | suivi des coûts opérationnels ; | Contrôle de section |
| 🟡 | [L1051](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1051) | indicateurs par site et organisation ; | [SecurityNativeWorkspace](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeWorkspace.kt) |
| 🔴 | [L1053](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1053) | abonnements et facturation ; | Contrôle de section |
| 🔴 | [L1054](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1054) | export PDF/CSV/XLSX selon disponibilité. | Contrôle de section |
| 🔴 | [L1056](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1056) | La gestion financière opérationnelle peut enregistrer budgets, coûts et engagements, mais ne remplace pas une comptabilité certifiable SYSCOHADA ou la paie réglementaire. | Contrôle de section |

## 18. Incidents et interventions

Tracer prise en charge, escalade et rapport

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L1060](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1060) | Chaque incident contient : | [SecurityIncidentTimeline](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityIncidentTimeline.kt) |
| 🟡 | [L1061](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1061) | identifiant ; | Contrôle de section |
| 🟡 | [L1063](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1063) | heure de première détection ; | Contrôle de section |
| 🟡 | [L1064](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1064) | état courant ; | Contrôle de section |
| 🟡 | [L1065](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1065) | priorité ; | Contrôle de section |
| 🟡 | [L1066](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1066) | organisation/site/bâtiment/zone ; | [SecurityNativeWorkspace](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeWorkspace.kt) |
| 🟡 | [L1067](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1067) | appareil/source ; | Contrôle de section |
| 🟡 | [L1068](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1068) | personnes responsables ; | Contrôle de section |
| 🟡 | [L1069](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1069) | description ; | Contrôle de section |
| 🟡 | [L1070](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1070) | pièces et preuves ; | [SecurityNativeEvidencePolicy](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeEvidencePolicy.kt) |
| 🟡 | [L1072](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1072) | actions ; | Contrôle de section |
| 🟡 | [L1073](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1073) | notification/accusé ; | Contrôle de section |
| 🟡 | [L1074](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1074) | intervenant ; | Contrôle de section |
| 🟡 | [L1075](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1075) | commentaire et diagnostic ; | Contrôle de section |
| 🟡 | [L1076](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1076) | décision et motif de clôture. | Contrôle de section |
| 🟡 | [L1078](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1078) | États : nouveau, en qualification, confirmé, assigné, en cours, en attente d'information, en attente d'un tiers, résolu, clôturé, réouvert. | Contrôle de section |
| 🟡 | [L1080](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1080) | Une alerte automatique ne doit pas être confondue avec un incident confirmé. Le système conserve la distinction entre événement brut, incident créé, confirmation humaine, action et résolution. | [SecurityIncidentTimeline](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityIncidentTimeline.kt) |

## 19. Maintenance et santé des appareils

Prouver entretien et historique du matériel

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L1084](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1084) | disponibilité ; | Contrôle de section |
| 🟡 | [L1085](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1085) | heartbeat ; | Contrôle de section |
| 🟡 | [L1087](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1087) | firmware ; | Qualification matérielle par modèle et site requise. Simulation insuffisante. |
| 🟡 | [L1088](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1088) | signal réseau ; | Contrôle de section |
| 🟡 | [L1089](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1089) | température interne lorsque disponible ; | Contrôle de section |
| 🟡 | [L1090](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1090) | alimentation ; | Contrôle de section |
| 🟡 | [L1091](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1091) | stockage ; | Contrôle de section |
| 🟡 | [L1092](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1092) | statut d'enregistrement ; | Contrôle de section |
| 🟡 | [L1093](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1093) | santé du capteur ; | Contrôle de section |
| 🟡 | [L1094](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1094) | batterie ; | Contrôle de section |
| 🟡 | [L1095](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1095) | qualité de transmission ; | Contrôle de section |
| 🟡 | [L1096](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1096) | dernière communication ; | Contrôle de section |
| 🟡 | [L1098](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1098) | maintenance préventive ; | Contrôle de section |
| 🟡 | [L1099](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1099) | ticket et ordre de travail ; | Contrôle de section |
| 🟡 | [L1100](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1100) | contact du fournisseur ; | Contrôle de section |
| 🟡 | [L1101](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1101) | garantie/fin de support ; | Contrôle de section |
| 🟡 | [L1102](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1102) | rapport de diagnostic. | Contrôle de section |
| 🟡 | [L1104](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1104) | NAXA ne met pas à jour le firmware d'un équipement si le fabricant ne fournit pas une procédure sûre et autorisée. Toute opération de mise à jour nécessite sauvegarde de configuration, fenêtre… | Qualification matérielle par modèle et site requise. Simulation insuffisante. |

## 20. Principe général : architecture multi-marque, multi-fabricant

Vérifier le modèle et sa version

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1112](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1112) | Le moteur de compatibilité est fondé sur des adaptateurs interchangeables. L'application métier ne doit pas connaître les détails propriétaires de chaque appareil. | Contrôle de section |

## 20.1 Familles à prendre en charge

Vérifier le modèle et sa version

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1118](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1118) | Vidéo  ·  caméras IP, PTZ, dômes, NVR/DVR, encodeurs, VMS  ·  ONVIF, RTSP/RTP, API/SDK, passerelle | Contrôle de section |
| 🔴 | [L1119](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1119) | Audio  ·  microphones, haut-parleurs, interphones, sirènes  ·  ONVIF, SIP/API, RTSP, I/O, API constructeur | Qualification matérielle par modèle et site requise. Simulation insuffisante. |
| 🔴 | [L1120](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1120) | Intrusion  ·  détecteurs, centrales, claviers, sirènes  ·  API, IP, bus fabricant, contact supervisé, passerelle | Qualification matérielle par modèle et site requise. Simulation insuffisante. |
| 🔴 | [L1121](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1121) | Fumée/incendie  ·  détecteurs, centrales, alarmes, déclencheurs manuels  ·  API fabricant, passerelle certifiée, I/O supervisée, protocole documenté | Qualification matérielle par modèle et site requise. Simulation insuffisante. |
| 🟡 | [L1122](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1122) | Accès  ·  lecteurs, portes, tourniquets, contrôleurs  ·  ONVIF Access Control si applicable, API, Wiegand/OSDP via contrôleur adapté, relais | [SecurityNativeWorkspace](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeWorkspace.kt) |
| 🟡 | [L1123](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1123) | GPS  ·  trackers véhicules/personnes/actifs  ·  API HTTP, TCP/UDP documenté, MQTT, protocole fabricant | [SecurityAttendanceCapture](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityAttendanceCapture.kt) |
| 🔴 | [L1124](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1124) | IoT  ·  température, eau, gaz, vibration, énergie  ·  MQTT, Modbus, BACnet, Zigbee/Z-Wave via gateway | Contrôle de section |
| 🟡 | [L1125](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1125) | Présence  ·  badge, NFC, QR, BLE, biométrie tiers  ·  NFC/RFID, BLE, QR, API, événements contrôleur | [SecurityAttendanceCapture](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityAttendanceCapture.kt) |
| 🔴 | [L1126](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1126) | Environnement  ·  fumée, CO, chaleur, fuite, humidité  ·  contact/centrale, API, BACnet/Modbus, gateway | Qualification matérielle par modèle et site requise. Simulation insuffisante. |
| 🟡 | [L1127](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1127) | Interphonie  ·  visiophones et contrôle d'entrée  ·  SIP, ONVIF, API fabricant | [SecurityNativeMedia](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeMedia.kt) |
| 🟡 | [L1128](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1128) | Sécurité personnelle  ·  SOS, wearable, chute  ·  BLE, GPS, API, événements appareil | [SecurityAttendanceCapture](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityAttendanceCapture.kt) |
| 🔴 | [L1130](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1130) | Ces familles d'interface sont des objectifs d'intégration. Chaque protocole dépend du modèle, de la licence, du fabricant et de la conformité. Un appareil ne devient pas compatible par le seul… | Contrôle de section |

## 20.2 NAXA Compatibility Registry

Vérifier le modèle et sa version

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1134](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1134) | Pour chaque modèle : | Contrôle de section |
| 🔴 | [L1135](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1135) | fabricant ; | Contrôle de section |
| 🔴 | [L1136](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1136) | gamme ; | Contrôle de section |
| 🔴 | [L1137](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1137) | modèle ; | Contrôle de section |
| 🔴 | [L1138](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1138) | révision matérielle ; | Qualification matérielle par modèle et site requise. Simulation insuffisante. |
| 🔴 | [L1139](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1139) | firmware ; | Qualification matérielle par modèle et site requise. Simulation insuffisante. |
| 🔴 | [L1140](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1140) | protocole ; | Contrôle de section |
| 🔴 | [L1142](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1142) | fonctions supportées ; | Contrôle de section |
| 🔴 | [L1143](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1143) | fonctions conditionnelles ; | Contrôle de section |
| 🔴 | [L1144](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1144) | limites ; | Contrôle de section |
| 🔴 | [L1145](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1145) | modèle d'authentification ; | Contrôle de section |
| 🔴 | [L1146](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1146) | type de flux ; | Contrôle de section |
| 🔴 | [L1147](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1147) | fréquence d'événement ; | Contrôle de section |
| 🔴 | [L1148](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1148) | exigences réseau ; | Contrôle de section |
| 🔴 | [L1149](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1149) | essai de sécurité ; | Contrôle de section |
| 🔴 | [L1150](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1150) | essais fonctionnels ; | Contrôle de section |
| 🔴 | [L1151](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1151) | date du dernier test ; | Contrôle de section |
| 🔴 | [L1153](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1153) | testeur ; | Contrôle de section |
| 🔴 | [L1154](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1154) | statut de certification interne ; | Contrôle de section |
| 🟡 | [L1155](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1155) | note et preuve. | [SecurityNativeEvidencePolicy](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeEvidencePolicy.kt) |
| 🔴 | [L1157](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1157) | Statuts : | Contrôle de section |
| 🔴 | [L1158](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1158) | Certifié NAXA : testé sur matériel/firmware défini, matrice complète vérifiée ; | Qualification matérielle par modèle et site requise. Simulation insuffisante. |
| 🔴 | [L1159](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1159) | Validé : fonctions principales testées ; | Contrôle de section |
| 🔴 | [L1160](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1160) | Partiel : certaines capacités seulement ; | Contrôle de section |
| 🔴 | [L1161](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1161) | Expérimental : connecteur en test, non vendu comme stable ; | Contrôle de section |
| 🔴 | [L1162](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1162) | Non pris en charge : aucune garantie d'interopérabilité. | Contrôle de section |
| 🔴 | [L1164](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1164) | NAXA ne revendique pas une certification officielle ONVIF ou fabricant pour un produit qui ne l'a pas obtenue. Le statut « certifié NAXA » signifie uniquement recette interne sur le périmètre … | Contrôle de section |

## 20.3 Compatibilité et limites

Vérifier le modèle et sa version

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1168](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1168) | modèle inconnu : mode découverte uniquement, sans activer de commande ; | Contrôle de section |
| 🔴 | [L1169](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1169) | firmware non testé : avertissement ; | Qualification matérielle par modèle et site requise. Simulation insuffisante. |
| 🔴 | [L1170](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1170) | fonctions non exposées : non affichées comme disponibles ; | Contrôle de section |
| 🔴 | [L1171](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1171) | API propriétaire inaccessible : statut partiel ou non pris en charge ; | Contrôle de section |
| 🔴 | [L1172](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1172) | clé/licence nécessaire : doit être fournie légalement par le client ou fabricant ; | Contrôle de section |
| 🔴 | [L1173](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1173) | absence d'enregistrement sur caméra : renvoi au NVR ou serveur tiers ; | Contrôle de section |
| 🔴 | [L1174](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1174) | flux RTSP sans événements : vidéo disponible, IA locale possible si capacité suffisante, commandes absentes ; | Contrôle de section |
| 🟡 | [L1175](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1175) | appareil hors réseau : état non joignable, pas de fausse promesse de contrôle. | [SecurityNativeWorkspace](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeWorkspace.kt) |

## 21.1 Rôle

Tester autonomie et resynchronisation de la passerelle

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1183](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1183) | NAXA EDGE est le composant local entre les équipements et les applications NAXA. | Qualification matérielle par modèle et site requise. Simulation insuffisante. |
| 🔴 | [L1185](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1185) | Il assure : | Contrôle de section |
| 🔴 | [L1186](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1186) | découverte et connectivité ; | Contrôle de section |
| 🔴 | [L1187](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1187) | stockage sécurisé des identifiants d'appareils ; | Contrôle de section |
| 🔴 | [L1188](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1188) | adaptateurs protocolaires ; | Contrôle de section |
| 🔴 | [L1189](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1189) | normalisation des événements ; | Contrôle de section |
| 🔴 | [L1190](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1190) | traitement vidéo/audio local selon droits ; | Contrôle de section |
| 🔴 | [L1191](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1191) | exécution des règles locales approuvées ; | Contrôle de section |
| 🔴 | [L1192](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1192) | relais sécurisé des flux ; | Contrôle de section |
| 🔴 | [L1193](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1193) | file d'attente d'événements ; | Contrôle de section |
| 🔴 | [L1194](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1194) | cache de configuration ; | Contrôle de section |
| 🔴 | [L1195](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1195) | gestion des commandes ; | Contrôle de section |
| 🔴 | [L1196](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1196) | mode hors connexion ; | Contrôle de section |
| 🔴 | [L1197](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1197) | santé et diagnostic ; | Contrôle de section |
| 🔴 | [L1198](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1198) | synchronisation signée ; | Contrôle de section |
| 🔴 | [L1199](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1199) | mise à jour contrôlée. | Contrôle de section |

## 21.2 Déploiement

Tester autonomie et resynchronisation de la passerelle

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1203](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1203) | Le logiciel EDGE peut être installé sur les ordinateurs/serveurs du client ou sur une machine dédiée fournie par lui ou son intégrateur. NAXA ne fournit pas cette machine. | Qualification matérielle par modèle et site requise. Simulation insuffisante. |
| 🔴 | [L1205](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1205) | Environnements cibles à tester : Linux x86_64 et ARM64, Windows selon connecteurs disponibles, virtualisation/conteneurs lorsque les capacités matérielles et l'accès réseau le permettent. La m… | Qualification matérielle par modèle et site requise. Simulation insuffisante. |

## 21.3 Sécurité EDGE

Tester autonomie et resynchronisation de la passerelle

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1209](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1209) | identité unique de passerelle ; | Contrôle de section |
| 🔴 | [L1210](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1210) | certificat/jeton par équipement ; | Contrôle de section |
| 🔴 | [L1211](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1211) | secrets chiffrés ; | Contrôle de section |
| 🔴 | [L1212](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1212) | rotation ; | Contrôle de section |
| 🔴 | [L1213](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1213) | mises à jour signées ; | Contrôle de section |
| 🔴 | [L1214](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1214) | démarrage contrôlé ; | Contrôle de section |
| 🔴 | [L1215](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1215) | segmentation réseau ; | Contrôle de section |
| 🔴 | [L1216](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1216) | pare-feu ; | Contrôle de section |
| 🔴 | [L1217](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1217) | liste de flux autorisés ; | Contrôle de section |
| 🔴 | [L1218](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1218) | audit ; | Contrôle de section |
| 🔴 | [L1219](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1219) | détection d'altération ; | Contrôle de section |
| 🔴 | [L1220](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1220) | sauvegarde de configuration ; | Contrôle de section |
| 🔴 | [L1221](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1221) | retour arrière ; | Contrôle de section |
| 🔴 | [L1222](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1222) | révocation distante ; | Contrôle de section |
| 🟡 | [L1223](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1223) | accès de support temporaire, tracé et consenti. | [SecurityNativeWorkspace](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeWorkspace.kt) |

## 21.4 Architecture hybride

Tester autonomie et resynchronisation de la passerelle

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1227](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1227) | Vidéo/audio prioritairement local. | Contrôle de section |
| 🔴 | [L1228](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1228) | Les flux complets ne sont pas envoyés au Cloud par défaut. | Contrôle de section |
| 🔴 | [L1229](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1229) | Le Cloud reçoit les événements, métadonnées, états, alertes et extraits explicitement autorisés. | Contrôle de section |
| 🔴 | [L1230](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1230) | La visualisation distante passe par un relais sécurisé et authentifié. | Contrôle de section |
| 🔴 | [L1231](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1231) | Les règles de sécurité locale critiques fonctionnent indépendamment du Cloud. | Contrôle de section |
| 🔴 | [L1232](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1232) | Une panne Internet n'arrête ni la centrale incendie, ni les alarmes locales, ni l'enregistrement assuré par le matériel client. | Qualification matérielle par modèle et site requise. Simulation insuffisante. |

## 22. Réutilisation transversale — sans duplication aveugle

Démontrer le raccordement du composant partagé

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1240](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1240) | NAXA SECURITY doit consommer les services communs de FAMILLE-NAXA après audit et validation de chaque contrat. L'existence d'un package ne prouve pas sa maturité opérationnelle. | Contrôle de section |

## 22.1 Identité et Auth

Démontrer le raccordement du composant partagé

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1244](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1244) | création/activation de compte selon gouvernance ; | Contrôle de section |
| 🔴 | [L1245](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1245) | connexion ; | Contrôle de section |
| 🔴 | [L1246](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1246) | OTP si activé ; | Contrôle de section |
| 🔴 | [L1247](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1247) | récupération et changement mot de passe ; | Contrôle de section |
| 🟡 | [L1248](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1248) | renouvellement de session ; | [SecurityNativeWorkspace](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeWorkspace.kt) |
| 🔴 | [L1249](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1249) | PIN local ; | Contrôle de section |
| 🔴 | [L1250](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1250) | biométrie locale Android ; | Contrôle de section |
| 🔴 | [L1251](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1251) | appareils actifs ; | Contrôle de section |
| 🔴 | [L1252](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1252) | révocation ; | Contrôle de section |
| 🔴 | [L1254](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1254) | protection anti-bruteforce ; | Contrôle de section |
| 🔴 | [L1255](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1255) | MFA renforcée pour commandes sensibles. | Contrôle de section |
| 🟡 | [L1257](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1257) | Les identités peuvent être communes au niveau technique, mais les autorisations et profils sont isolés par application et organisation. | [SecurityNativeWorkspace](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeWorkspace.kt) |

## 22.2 Profil et préférences

Démontrer le raccordement du composant partagé

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1261](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1261) | informations personnelles minimales ; | Contrôle de section |
| 🔴 | [L1262](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1262) | photo/avatar ; | Contrôle de section |
| 🔴 | [L1263](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1263) | langue ; | Vérifier annonce, focus, texte agrandi, langues, sens de lecture et thèmes. |
| 🔴 | [L1264](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1264) | thème ; | Contrôle de section |
| 🔴 | [L1265](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1265) | notifications ; | Contrôle de section |
| 🔴 | [L1266](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1266) | appareils ; | Contrôle de section |
| 🔴 | [L1267](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1267) | sécurité ; | Contrôle de section |
| 🟡 | [L1268](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1268) | sessions ; | [SecurityNativeWorkspace](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeWorkspace.kt) |
| 🔴 | [L1269](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1269) | support ; | Contrôle de section |
| 🔴 | [L1270](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1270) | abonnement ; | Contrôle de section |
| 🔴 | [L1271](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1271) | factures ; | Contrôle de section |
| 🔴 | [L1272](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1272) | consentements et préférences de confidentialité. | Contrôle de section |

## 22.3 Organisations et multi-sites

Démontrer le raccordement du composant partagé

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L1276](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1276) | Réutiliser les contrats d'organisations/sites après vérification des champs, règles RLS, relations, délégations et capacités à gérer bâtiments/zones/appareils. Si les modèles transversaux sont… | [SecurityNativeWorkspace](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeWorkspace.kt) |

## 22.4 Billing Core

Démontrer le raccordement du composant partagé

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1280](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1280) | Réutiliser le catalogue partagé, le calcul des échéances, les versions tarifaires, les périodes, entitlements, essais, extensions, prorata si adopté, historique et règles annuelles. Le catalog… | Contrôle de section |

## 22.5 Paiements

Démontrer le raccordement du composant partagé

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1284](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1284) | Réutiliser les adaptateurs autorisés Orange Money, MTN Mobile Money, banque et facturation B2B, après vérification du fournisseur, clés, webhooks, idempotence et rapprochement. NAXA SECURITY n… | Contrôle de section |

## 22.6 Notifications

Démontrer le raccordement du composant partagé

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1288](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md#L1288) | Canaux : push/FCM, Web Push, SMS, WhatsApp Business, e-mail et alertes audio locales. Les préférences définissent canaux, horaires et escalades. Les alertes P1/feu ont des règles prioritaires … | Contrôle de section |
