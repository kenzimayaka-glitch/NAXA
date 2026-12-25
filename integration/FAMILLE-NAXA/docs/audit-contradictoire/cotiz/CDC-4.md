# COTIZ — CDC · 4

[Source de référence](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md) · [Cas numérotés](Registre.md) · [Preuves](Preuves.md) · [Visuel](Videos.md)

Les liens L renvoient au texte intégral. Un passage long peut porter plusieurs conditions. Les tests nommés, décisions récentes et limites du registre priment sur cet index de lecture. 🟡 Le sujet a un socle ou une référence identifiée, à vérifier. 🔴 La preuve du parcours complet manque dans le périmètre revu. Une piste de code est un rapprochement thématique, jamais une validation. Les propositions et sources historiques restent du contexte.


## 21. Notifications et rappels

Séparer événements internes et livraison FCM en B6

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1191](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1191) | Canaux : | Contrôle de section |
| 🔴 | [L1192](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1192) | notifications Android ; | Contrôle de section |
| 🔴 | [L1193](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1193) | notifications Web/PWA ; | Contrôle de section |
| 🔴 | [L1194](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1194) | centre de notifications interne ; | Contrôle de section |
| 🔴 | [L1195](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1195) | e-mail selon disponibilité et consentement ; | Contrôle de section |
| 🔴 | [L1196](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1196) | liens WhatsApp préparés ; | Fournir le parcours COTIZ actif, droits et preuve de résultat. |
| 🔴 | [L1197](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1197) | intégration officielle WhatsApp lorsque l'API, les modèles, le consentement et les coûts sont validés. | Fournir le parcours COTIZ actif, droits et preuve de résultat. |
| 🔴 | [L1199](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1199) | Événements : | Contrôle de section |
| 🟡 | [L1200](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1200) | invitation et candidature ; | [InvitationLinks](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/InvitationLinks.kt) |
| 🟡 | [L1201](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1201) | vérification et dossier KYC ; | [NativeKycEditor](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/NativeKycEditor.kt) |
| 🔴 | [L1202](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1202) | approbation/refus de tontine ; | Contrôle de section |
| 🟡 | [L1203](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1203) | adhésion, rôle et changement de mandat ; | [InvitationLinks](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/InvitationLinks.kt) |
| 🟡 | [L1204](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1204) | échéance et retard de cotisation ; | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🟡 | [L1205](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1205) | cotisation déclarée, vérifiée ou contestée ; | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🟡 | [L1206](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1206) | tour et tirage ; | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🟡 | [L1207](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1207) | réunion, vote et procès-verbal ; | [B3Pages](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/B3Pages.kt) |
| 🟡 | [L1208](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1208) | prêt/échéance lorsque module autorisé ; | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🟡 | [L1209](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1209) | litige et médiation ; | [B3Pages](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/B3Pages.kt) |
| 🔴 | [L1210](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1210) | statut publié/expiré ; | Contrôle de section |
| 🔴 | [L1211](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1211) | appel de groupe ; | Contrôle de section |
| 🔴 | [L1212](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1212) | abonnement, facture, renouvellement et dépassement de palier ; | Contrôle de section |
| 🔴 | [L1213](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1213) | parrainage et récompense ; | Contrôle de section |
| 🔴 | [L1214](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1214) | modération et sécurité. | Contrôle de section |
| 🔴 | [L1216](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1216) | Règles : | Contrôle de section |
| 🔴 | [L1217](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1217) | priorité selon criticité ; | Contrôle de section |
| 🔴 | [L1218](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1218) | langue préférée ; | Vérifier annonce, focus, texte agrandi, langues, sens de lecture et thèmes. |
| 🔴 | [L1219](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1219) | préférences de fréquence et horaires silencieux ; | Contrôle de section |
| 🔴 | [L1220](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1220) | déduplication et idempotence ; | Contrôle de section |
| 🔴 | [L1221](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1221) | statut d'envoi, de livraison et de lecture uniquement si techniquement confirmé ; | Contrôle de section |
| 🔴 | [L1222](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1222) | pas de promesse de livraison si le canal ne fournit pas de preuve. | Contrôle de section |
| 🔴 | [L1224](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1224) | WhatsApp préparé n'est pas un envoi automatique. L'utilisateur conserve le contrôle lorsqu'un lien ouvre WhatsApp. Des briefings du matin et du soir, hérités de la V1, peuvent être proposés en… | Fournir le parcours COTIZ actif, droits et preuve de résultat. |

## 22.1 Assistant métier

Vérifier langue, sources, consentement et indisponibilité

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1230](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1230) | Questions attendues : | Contrôle de section |
| 🔴 | [L1231](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1231) | combien le groupe a-t-il déclaré ou confirmé ce mois-ci ? | Contrôle de section |
| 🟡 | [L1232](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1232) | quels paiements restent à vérifier ? | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🔴 | [L1233](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1233) | qui est en retard selon le règlement ? | Contrôle de section |
| 🔴 | [L1234](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1234) | quel est le prochain bénéficiaire prévu ? | Contrôle de section |
| 🟡 | [L1235](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1235) | quels prêts documentés arrivent à échéance ? | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🟡 | [L1236](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1236) | quels rapprochements présentent des écarts ? | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🔴 | [L1237](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1237) | quand est prévue la prochaine réunion ? | Contrôle de section |
| 🔴 | [L1238](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1238) | quel est le bilan du dernier cycle ? | Contrôle de section |
| 🔴 | [L1239](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1239) | quelles tontines publiques correspondent à mes critères ? | Contrôle de section |
| 🟡 | [L1240](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1240) | quelles décisions ont été prises en assemblée ? | [B3Pages](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/B3Pages.kt) |
| 🔴 | [L1242](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1242) | L'assistant doit vérifier les permissions avant de consulter toute donnée. Il ne doit pas révéler les données d'une autre tontine ou d'un membre non autorisé. | Contrôle de section |

## 22.2 Fonctions

Vérifier langue, sources, consentement et indisponibilité

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1246](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1246) | rapports automatiques ; | Contrôle de section |
| 🔴 | [L1247](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1247) | synthèse de réunion ; | Contrôle de section |
| 🔴 | [L1248](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1248) | projet de procès-verbal soumis à validation ; | Contrôle de section |
| 🔴 | [L1249](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1249) | rappels contextualisés ; | Contrôle de section |
| 🔴 | [L1250](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1250) | analyse de retards ; | Contrôle de section |
| 🔴 | [L1251](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1251) | détection de doublons ; | Contrôle de section |
| 🟡 | [L1252](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1252) | rapprochement assisté ; | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🔴 | [L1253](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1253) | anomalies de déclaration ou de vue ; | Contrôle de section |
| 🟡 | [L1254](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1254) | simulation documentaire de trésorerie ; | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🔴 | [L1255](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1255) | aide à la rédaction de règlements ; | Contrôle de section |
| 🔴 | [L1256](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1256) | explication des règles ; | Contrôle de section |
| 🔴 | [L1257](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1257) | recherche de communautés ; | Contrôle de section |
| 🔴 | [L1258](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1258) | traduction et explication linguistique. | Contrôle de section |

## 22.3 Actions interdites à l'IA sans confirmation humaine explicite

Vérifier langue, sources, consentement et indisponibilité

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L1262](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1262) | confirmer ou annuler une cotisation ; | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🔴 | [L1263](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1263) | modifier le ledger ; | Contrôle de section |
| 🟡 | [L1264](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1264) | lancer ou relancer un tirage ; | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🔴 | [L1265](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1265) | prononcer une sanction ; | Contrôle de section |
| 🔴 | [L1266](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1266) | approuver une candidature ; | Contrôle de section |
| 🟡 | [L1267](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1267) | approuver un prêt ; | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🔴 | [L1268](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1268) | engager une garantie ; | Contrôle de section |
| 🟡 | [L1269](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1269) | modifier une règle de vote ; | [B3Pages](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/B3Pages.kt) |
| 🔴 | [L1270](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1270) | changer les postes et permissions ; | Contrôle de section |
| 🔴 | [L1271](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1271) | confirmer une remise de fonds ; | Contrôle de section |
| 🟡 | [L1272](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1272) | déclencher un transfert ou paiement. | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🔴 | [L1274](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1274) | Chaque proposition IA doit exposer les données utilisées, la période, les limites et un niveau de confiance compréhensible. Une fonction IA ne peut pas être présentée comme ayant effectué une … | Contrôle de section |

## 23.1 Langues de produit

Qualifier les traductions et le changement de langue

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1280](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1280) | interface initiale : français et anglais ; | Contrôle de section |
| 🔴 | [L1281](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1281) | priorité de développement vocal : Fulfulde ; | Vérifier annonce, focus, texte agrandi, langues, sens de lecture et thèmes. |
| 🔴 | [L1282](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1282) | extension progressive : Ewondo, Duala, Bassa'a, Bulu, Ghomala', Medumba, Bamoun, Pidgin et autres langues nationales selon faisabilité, disponibilité de ressources et validation par des locute… | Vérifier annonce, focus, texte agrandi, langues, sens de lecture et thèmes. |
| 🔴 | [L1284](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1284) | L'architecture doit accueillir d'autres langues camerounaises sans refonte du modèle de données. Les langues ne sont pas déclarées disponibles tant qu'elles n'ont pas été testées à un niveau d… | Vérifier annonce, focus, texte agrandi, langues, sens de lecture et thèmes. |

## 23.2 Chaîne vocale

Qualifier les traductions et le changement de langue

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1288](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1288) | 1. détection/choix de la langue ; | Vérifier annonce, focus, texte agrandi, langues, sens de lecture et thèmes. |
| 🔴 | [L1289](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1289) | 2. reconnaissance vocale ASR ; | Contrôle de section |
| 🔴 | [L1290](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1290) | 3. compréhension de la demande ; | Contrôle de section |
| 🔴 | [L1291](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1291) | 4. interrogation du moteur métier avec les autorisations de l'utilisateur ; | Contrôle de section |
| 🔴 | [L1292](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1292) | 5. génération de réponse contrôlée ; | Contrôle de section |
| 🔴 | [L1293](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1293) | 6. synthèse vocale TTS ; | Contrôle de section |
| 🔴 | [L1294](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1294) | 7. retour texte/audio et possibilité de correction. | Contrôle de section |

## 23.3 Fonctions vocales

Qualifier les traductions et le changement de langue

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1298](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1298) | demander le montant restant dû ; | Contrôle de section |
| 🔴 | [L1299](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1299) | écouter l'historique autorisé ; | Contrôle de section |
| 🔴 | [L1300](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1300) | consulter les dates de réunion ; | Contrôle de section |
| 🔴 | [L1301](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1301) | comprendre une règle ; | Contrôle de section |
| 🔴 | [L1302](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1302) | dicter une candidature ; | Contrôle de section |
| 🔴 | [L1303](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1303) | écouter une annonce ; | Contrôle de section |
| 🔴 | [L1304](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1304) | demander le résumé d'un cycle ; | Contrôle de section |
| 🔴 | [L1305](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1305) | comprendre un rappel ; | Contrôle de section |
| 🔴 | [L1306](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1306) | envoyer un message vocal ; | Contrôle de section |
| 🔴 | [L1307](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1307) | naviguer dans les fonctions de base. | Contrôle de section |

## 23.4 Exigences linguistiques

Qualifier les traductions et le changement de langue

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1311](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1311) | traductions relues par des personnes compétentes ; | Contrôle de section |
| 🔴 | [L1312](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1312) | vocabulaire des tontines validé localement ; | Contrôle de section |
| 🔴 | [L1313](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1313) | prise en compte des variantes régionales et accents ; | Contrôle de section |
| 🔴 | [L1314](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1314) | corpus obtenus avec autorisation et licences compatibles ; | Contrôle de section |
| 🔴 | [L1315](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1315) | consentement à l'enregistrement et à l'utilisation de la voix ; | Contrôle de section |
| 🔴 | [L1316](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1316) | suppression/retention contrôlées ; | Contrôle de section |
| 🔴 | [L1317](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1317) | aucune voix personnelle clonée sans consentement spécifique ; | Contrôle de section |
| 🔴 | [L1318](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1318) | comparaison qualité/latence/coût par langue ; | Vérifier annonce, focus, texte agrandi, langues, sens de lecture et thèmes. |
| 🔴 | [L1319](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1319) | repli vers français ou anglais si une langue est insuffisamment prise en charge ; | Vérifier annonce, focus, texte agrandi, langues, sens de lecture et thèmes. |
| 🔴 | [L1320](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1320) | messages audio courts et mode faible bande passante ; | Contrôle de section |
| 🔴 | [L1321](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1321) | aide humaine pour les erreurs de compréhension. | Contrôle de section |
| 🔴 | [L1323](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1323) | Aucune promesse de maîtrise immédiate de toutes les langues camerounaises ne doit être faite. | Vérifier annonce, focus, texte agrandi, langues, sens de lecture et thèmes. |

## 24. Rapports, exports et comptabilité de gestion

Comparer exports et journal relu

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L1327](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1327) | Rapports : | Contrôle de section |
| 🟡 | [L1328](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1328) | situation du membre ; | Contrôle de section |
| 🟡 | [L1329](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1329) | situation du groupe ; | Contrôle de section |
| 🟡 | [L1330](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1330) | situation du cycle ; | Contrôle de section |
| 🟡 | [L1331](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1331) | cotisations attendues/déclarées/confirmées ; | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🟡 | [L1332](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1332) | retards et pénalités ; | Contrôle de section |
| 🟡 | [L1334](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1334) | tours et bénéficiaires ; | Contrôle de section |
| 🟡 | [L1335](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1335) | trésorerie documentaire ; | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🟡 | [L1336](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1336) | rapprochement ; | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🟡 | [L1337](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1337) | dépenses ; | Contrôle de section |
| 🟡 | [L1338](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1338) | solidarité ; | Contrôle de section |
| 🟡 | [L1339](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1339) | prêts et garanties lorsque légalement activés ; | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🟡 | [L1340](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1340) | réunions, votes et présence ; | [B3Pages](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/B3Pages.kt) |
| 🟡 | [L1341](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1341) | litiges ; | [B3Pages](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/B3Pages.kt) |
| 🟡 | [L1342](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1342) | discipline et certificats ; | [B3Pages](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/B3Pages.kt) |
| 🟡 | [L1343](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1343) | abonnement et facturation ; | Contrôle de section |
| 🟡 | [L1344](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1344) | vues/statistiques de visibilité. | Contrôle de section |
| 🟡 | [L1346](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1346) | Formats : PDF, XLSX et CSV, avec : | Contrôle de section |
| 🟡 | [L1347](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1347) | période et périmètre ; | Contrôle de section |
| 🟡 | [L1350](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1350) | fuseau horaire ; | Contrôle de section |
| 🟡 | [L1352](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1352) | statut de synchronisation ; | Contrôle de section |
| 🟡 | [L1353](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1353) | distinction des montants déclarés et confirmés. | Contrôle de section |
| 🟡 | [L1355](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1355) | Le « grand livre » COTIZ est un registre de gestion communautaire, pas une comptabilité certifiée ou réglementaire. La structure comptable est un outil de suivi, à faire confirmer par un profe… | [ReceiptPdf](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/ReceiptPdf.kt) |
| 🟡 | [L1357](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1357) | Un expert-comptable peut recevoir un lien de consultation temporaire, limité à un groupe, une période et un périmètre, révocable et sans droit de modification. | Contrôle de section |

## 25.1 Principes commerciaux

Séparer abonnement et cotisation

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1363](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1363) | [V] Le modèle standard est l'abonnement par tontine/groupe et selon l'effectif actif. | Contrôle de section |
| 🔴 | [L1365](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1365) | un membre ne paie pas personnellement COTIZ pour être vérifié ; | Contrôle de section |
| 🔴 | [L1366](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1366) | l'inscription individuelle est gratuite ; | Contrôle de section |
| 🔴 | [L1367](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1367) | la vérification COTIZ ID est gratuite ; | Contrôle de section |
| 🔴 | [L1368](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1368) | consulter le répertoire et les statuts publics est gratuit ; | Contrôle de section |
| 🔴 | [L1369](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1369) | l'adhésion à une communauté n'est pas facturée individuellement par COTIZ ; | Contrôle de section |
| 🔴 | [L1370](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1370) | le groupe paie les outils de gestion et les capacités de son abonnement ; | Contrôle de section |
| 🔴 | [L1371](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1371) | les contributions de tontine restent distinctes des abonnements logiciels ; | Contrôle de section |
| 🔴 | [L1372](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1372) | une fédération peut avoir un contrat central qui couvre plusieurs groupes autonomes. | Fournir le parcours COTIZ actif, droits et preuve de résultat. |

## 25.2 Grille mensuelle de travail retenue pour les tests commerciaux

Séparer abonnement et cotisation

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1378](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1378) | Découverte  ·  5  ·  Gratuit | Contrôle de section |
| 🔴 | [L1379](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1379) | Essentiel  ·  10  ·  1 000 FCFA | Contrôle de section |
| 🔴 | [L1380](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1380) | Standard  ·  25  ·  2 000 FCFA | Contrôle de section |
| 🔴 | [L1381](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1381) | Confort  ·  50  ·  3 500 FCFA | Contrôle de section |
| 🔴 | [L1382](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1382) | Premium  ·  100  ·  6 000 FCFA | Contrôle de section |
| 🔴 | [L1383](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1383) | Association  ·  250  ·  10 000 FCFA | Contrôle de section |
| 🔴 | [L1384](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1384) | Fédération  ·  Plus de 250 ou multi-groupes  ·  Sur devis | Fournir le parcours COTIZ actif, droits et preuve de résultat. |
| 🔴 | [L1386](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1386) | Cette grille est la baseline commerciale de travail validée pour cadrer le produit et tester le marché. Elle ne remplace pas le calcul du coût de revient, de marge et de support par plan. | Exiger une preuve sur la cible autorisée. Ne pas extrapoler les tests debug. |

## 25.3 Tarifs annuels proposés

Séparer abonnement et cotisation

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1390](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1390) | Remise annuelle : 15 % sur 12 mensualités, soit 10,2 mensualités payées pour 12 mois de service. | Contrôle de section |
| 🔴 | [L1394](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1394) | Essentiel  ·  1 000  ·  10 200 FCFA | Contrôle de section |
| 🔴 | [L1395](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1395) | Standard  ·  2 000  ·  20 400 FCFA | Contrôle de section |
| 🔴 | [L1396](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1396) | Confort  ·  3 500  ·  35 700 FCFA | Contrôle de section |
| 🔴 | [L1397](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1397) | Premium  ·  6 000  ·  61 200 FCFA | Contrôle de section |
| 🔴 | [L1398](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1398) | Association  ·  10 000  ·  102 000 FCFA | Contrôle de section |
| 🔴 | [L1400](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1400) | Pas de formule de 3 ou 6 mois. Le plan Découverte reste gratuit. | Contrôle de section |
| 🔴 | [L1402](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1402) | Exception de cohérence portefeuille : le régime général Famille NAXA prévoit 10 mensualités payées pour 12 mois (16,67 % de réduction). COTIZ conserve, conformément à l'arbitrage produit formu… | Exiger une preuve sur la cible autorisée. Ne pas extrapoler les tests debug. |

## 25.4 Capacités fonctionnelles

Séparer abonnement et cotisation

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L1406](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1406) | Les fonctions de sécurité, d'audit, de correction, d'historique et de protection des membres sont disponibles dans tous les plans. Les différences portent sur effectif, capacité de stockage, v… | [ReceiptPdf](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/ReceiptPdf.kt) |
| 🔴 | [L1410](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1410) | Membres actifs  ·  5  ·  10  ·  25  ·  50  ·  100 | Contrôle de section |
| 🟡 | [L1411](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1411) | Registre cotisations  ·  Oui  ·  Oui  ·  Oui  ·  Oui  ·  Oui | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🔴 | [L1412](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1412) | Parts et tours  ·  Base  ·  Oui  ·  Oui  ·  Oui  ·  Avancé | Contrôle de section |
| 🟡 | [L1413](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1413) | Tirage audit-able  ·  Oui, base  ·  Oui  ·  Oui  ·  Oui  ·  Avancé | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🟡 | [L1414](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1414) | Pénalités et discipline  ·  Base  ·  Oui  ·  Oui  ·  Oui  ·  Avancé | [B3Pages](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/B3Pages.kt) |
| 🟡 | [L1415](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1415) | Réunions/gouvernance  ·  Base  ·  Oui  ·  Oui  ·  Oui  ·  Avancé | [B3Pages](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/B3Pages.kt) |
| 🔴 | [L1416](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1416) | Messagerie de groupe  ·  Quota limité  ·  Quota  ·  Quota étendu  ·  Étendu  ·  Étendu | Contrôle de section |
| 🔴 | [L1417](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1417) | Statuts média  ·  Quota réduit  ·  Quota  ·  Quota  ·  Étendu  ·  Étendu | Contrôle de section |
| 🔴 | [L1418](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1418) | Appels audio  ·  Quota réduit  ·  Quota  ·  Quota  ·  Étendu  ·  Étendu | Contrôle de section |
| 🔴 | [L1419](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1419) | Visioconférence  ·  Non ou démonstration limitée  ·  Limitée  ·  Oui  ·  Plus élevée  ·  Plus élevée | Contrôle de section |
| 🟡 | [L1420](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1420) | Exports  ·  Basique  ·  PDF  ·  PDF/Excel  ·  Avancés  ·  Avancés | [ReceiptPdf](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/ReceiptPdf.kt) |
| 🔴 | [L1421](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1421) | Analytique  ·  Basique  ·  Basique  ·  Standard  ·  Avancée  ·  Avancée | Contrôle de section |
| 🔴 | [L1422](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1422) | COTIZ IA  ·  Non  ·  Basique/quota  ·  Standard/quota  ·  Avancée/quota  ·  Complète/quota | Contrôle de section |
| 🔴 | [L1423](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1423) | Discover organique  ·  Oui  ·  Oui  ·  Oui  ·  Oui  ·  Oui | Contrôle de section |
| 🔴 | [L1424](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1424) | COTIZ Boost  ·  Option payante séparée  ·  Option  ·  Option  ·  Option  ·  Option | Fournir le parcours COTIZ actif, droits et preuve de résultat. |
| 🟡 | [L1426](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1426) | Les quotas exacts de stockage, durée vidéo, appels, participants, minutes IA et exports intensifs sont [O] et doivent être déterminés à partir de mesures de coûts, tests de charge et objectifs… | [ReceiptPdf](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/ReceiptPdf.kt) |

## 25.5 Comptage, palier et renouvellement

Séparer abonnement et cotisation

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1430](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1430) | membres facturables = adhésions actives à la date de référence ; | Contrôle de section |
| 🟡 | [L1431](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1431) | invitations non acceptées exclues ; | [InvitationLinks](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/InvitationLinks.kt) |
| 🔴 | [L1432](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1432) | candidatures en attente exclues ; | Contrôle de section |
| 🔴 | [L1433](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1433) | membres suspendus exclus du comptage actif mais conservés dans l'historique ; | Contrôle de section |
| 🔴 | [L1434](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1434) | changement de plan avec simulation et prorata affiché ; | Contrôle de section |
| 🔴 | [L1435](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1435) | dépassement d'effectif : alerte et proposition de palier ; pas de blocage silencieux d'une opération critique ; | Contrôle de section |
| 🔴 | [L1436](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1436) | données et historiques conservés à expiration ; | Contrôle de section |
| 🔴 | [L1437](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1437) | période de grâce à définir dans la politique commerciale ; | Exiger une preuve sur la cible autorisée. Ne pas extrapoler les tests debug. |
| 🔴 | [L1438](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1438) | restrictions après expiration appliquées côté serveur ; | Contrôle de section |
| 🔴 | [L1439](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1439) | parcours de renouvellement accessible ; | Contrôle de section |
| 🟡 | [L1440](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1440) | consultation/export des données historiques selon politique légale et contractuelle ; | [ReceiptPdf](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/ReceiptPdf.kt) |
| 🔴 | [L1441](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1441) | aucun effacement des registres financiers à la suite d'un impayé. | Contrôle de section |

## 25.6 Associations et fédérations

Séparer abonnement et cotisation

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1445](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1445) | Les organisations partenaires peuvent bénéficier d'une convention et d'un espace institutionnel. Si elles utilisent le TMS, elles souscrivent à une offre selon effectif ou contrat institutionn… | Contrôle de section |
| 🔴 | [L1447](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1447) | Une fédération peut obtenir : | Fournir le parcours COTIZ actif, droits et preuve de résultat. |
| 🔴 | [L1448](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1448) | compte central ; | Contrôle de section |
| 🔴 | [L1449](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1449) | plusieurs sous-groupes ; | Contrôle de section |
| 🔴 | [L1450](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1450) | administration centrale et responsables locaux ; | Contrôle de section |
| 🔴 | [L1451](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1451) | facturation centralisée ; | Contrôle de section |
| 🔴 | [L1452](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1452) | tableau de bord agrégé autorisé ; | Contrôle de section |
| 🔴 | [L1453](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1453) | tarifs dégressifs ; | Contrôle de section |
| 🔴 | [L1454](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1454) | permissions cloisonnées par groupe. | Contrôle de section |
| 🟡 | [L1456](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1456) | Le tarif dégressif exact est [O] : il doit être établi par calcul de capacité, volume de support et marge ; aucune remise arbitraire n'est codée. | Contrôle de section |

## 25.7 Paiement de l'abonnement

Séparer abonnement et cotisation

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L1460](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1460) | Le règlement de COTIZ est un paiement B2B de logiciel à NAXA. Les moyens, agrégateurs, confirmations serveur, remboursements et factures sont à intégrer après sélection contractuelle. Le statu… | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |

## 26.1 Parrainage membre

Tracer attribution, consentement et prévention des doublons

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1466](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1466) | Chaque utilisateur peut disposer : | Contrôle de section |
| 🔴 | [L1467](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1467) | code ; | Contrôle de section |
| 🔴 | [L1468](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1468) | lien ; | Contrôle de section |
| 🟡 | [L1470](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1470) | invitations ; | [InvitationLinks](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/InvitationLinks.kt) |
| 🔴 | [L1471](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1471) | tableau de suivi des filleuls. | Contrôle de section |
| 🔴 | [L1473](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1473) | La récompense ne doit pas être versée au simple enregistrement d'un compte. Déclencheurs possibles : | Contrôle de section |
| 🔴 | [L1474](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1474) | compte vérifié ; | Contrôle de section |
| 🔴 | [L1475](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1475) | activité réelle et anti-fraude ; | Contrôle de section |
| 🔴 | [L1476](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1476) | adhésion acceptée ; | Contrôle de section |
| 🔴 | [L1477](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1477) | groupe réellement créé et abonnement payé, selon programme. | Contrôle de section |
| 🔴 | [L1479](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1479) | Récompenses possibles : | Contrôle de section |
| 🔴 | [L1480](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1480) | badge ambassadeur ; | Contrôle de section |
| 🔴 | [L1481](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1481) | points de fidélité ; | Contrôle de section |
| 🔴 | [L1482](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1482) | avantages non monétaires ; | Contrôle de section |
| 🔴 | [L1483](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1483) | mois d'abonnement offert au groupe parrain, selon conditions contractuelles. | Contrôle de section |

## 26.2 Parrainage de groupe

Tracer attribution, consentement et prévention des doublons

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1487](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1487) | Parcours : | Contrôle de section |
| 🔴 | [L1488](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1488) | 1. groupe parrain invite une organisation ; | Contrôle de section |
| 🔴 | [L1489](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1489) | 2. celle-ci crée ou fait intégrer son dossier ; | Contrôle de section |
| 🟡 | [L1490](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1490) | 3. identité et représentants sont vérifiés ; | [NativeKycEditor](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/NativeKycEditor.kt) |
| 🔴 | [L1491](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1491) | 4. convention/partenariat ou dossier de tontine est approuvé ; | Contrôle de section |
| 🔴 | [L1492](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1492) | 5. groupe devient actif ; | Contrôle de section |
| 🔴 | [L1493](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1493) | 6. abonnement payant confirmé lorsque requis ; | Contrôle de section |
| 🔴 | [L1494](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1494) | 7. récompense créditée selon règle publiée. | Contrôle de section |

## 26.3 Contrôles

Tracer attribution, consentement et prévention des doublons

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1498](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1498) | anti-auto-parrainage ; | Contrôle de section |
| 🔴 | [L1499](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1499) | unicité du bénéficiaire ; | Contrôle de section |
| 🔴 | [L1500](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1500) | détection de fermes de comptes ; | Contrôle de section |
| 🔴 | [L1501](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1501) | pas de récompense pour faux comptes ; | Contrôle de section |
| 🟡 | [L1502](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1502) | exclusion des paiements en attente/annulés/remboursés ; | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🔴 | [L1503](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1503) | journal de récompenses ; | Contrôle de section |
| 🔴 | [L1504](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1504) | conditions et plafonds visibles ; | Contrôle de section |
| 🔴 | [L1505](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1505) | pas de rémunération assimilable à une activité réglementée sans examen. | Contrôle de section |

## 27.1 Espaces principaux

Comparer cinq destinations et états accessibles

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L1511](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1511) | 1. Accueil personnel : tontines, échéances, invitations, alertes et indicateurs de mes groupes. | [InvitationLinks](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/InvitationLinks.kt) |
| 🟡 | [L1512](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1512) | 2. Communautés : associations, GIC, réseaux et discussions. | Contrôle de section |
| 🟡 | [L1513](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1513) | 3. Mes tontines : espace opérationnel de chaque groupe. | Contrôle de section |
| 🟡 | [L1514](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1514) | 4. Découvrir : recherche, proximité, cartes populaires, statuts et candidatures. | Contrôle de section |
| 🟡 | [L1515](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1515) | 5. Profil COTIZ : ID, vérification, consentements, réputation, historique, QR et langues. | Vérifier annonce, focus, texte agrandi, langues, sens de lecture et thèmes. |
| 🟡 | [L1516](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1516) | 6. COTIZ IA : conversation écrite et audio. | Contrôle de section |
| 🟡 | [L1517](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1517) | 7. Administration NAXA : KYC, approbation, partenaires, modération, abonnements, risques et statistiques. | [NativeKycEditor](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/NativeKycEditor.kt) |

## 27.2 Règles d'interface

Comparer cinq destinations et états accessibles

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L1521](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1521) | Android natif, ergonomie tactile ; | Contrôle de section |
| 🟡 | [L1522](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1522) | Web responsive/PWA autonome ; | Contrôle de section |
| 🟡 | [L1523](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1523) | français et anglais dès le lancement ; | Contrôle de section |
| 🟡 | [L1524](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1524) | chemin de vérification visible et explicable ; | Contrôle de section |
| 🟡 | [L1525](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1525) | badges accompagnés d'un sens exact ; | Contrôle de section |
| 🟡 | [L1526](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1526) | séparation nette des espaces public et privé ; | Contrôle de section |
| 🟡 | [L1527](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1527) | filtres rapides nom/ville/proximité ; | Contrôle de section |
| 🟡 | [L1528](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1528) | cartes de statut à navigation simple ; | Contrôle de section |
| 🟡 | [L1529](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1529) | animation désactivable ; | Fournir deux captures en mouvement, normale et réduite, avec interruption et retour. |
| 🟡 | [L1530](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1530) | mode faible bande passante ; | Contrôle de section |
| 🟡 | [L1531](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1531) | contrastes accessibles et libellés explicites ; | Vérifier annonce, focus, texte agrandi, langues, sens de lecture et thèmes. |
| 🟡 | [L1532](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1532) | messages d'erreur utiles ; | Contrôle de section |
| 🟡 | [L1533](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1533) | état hors connexion clairement visible ; | Contrôle de section |
| 🟡 | [L1534](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1534) | aucune action financière critique sans confirmation explicite. | Contrôle de section |

## 27.3 Identité visuelle historique à réconcilier

Comparer cinq destinations et états accessibles

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L1538](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1538) | La V1.0 mentionnait un symbole circulaire/monétaire et une palette de travail : bleu marine #012952, vert #018A44, rouge #D81224, jaune #FDCC1D, or #B4840C, fond clair #E8F5EC, avec Poppins co… | [LocalSecurity](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/LocalSecurity.kt) |
| 🟡 | [L1540](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1540) | Cette palette est une référence historique, pas une charte graphique validée pour V2.1. Le contraste doit être recalculé : texte courant d'au moins 4,5:1 selon le référentiel WCAG usuel ; ne p… | Vérifier annonce, focus, texte agrandi, langues, sens de lecture et thèmes. |

## 28.1 Console centrale

Vérifier délégation et journal d’administration

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1546](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1546) | Espaces : | Contrôle de section |
| 🔴 | [L1547](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1547) | utilisateurs et vérification ; | Contrôle de section |
| 🟡 | [L1548](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1548) | dossiers KYC ; | [NativeKycEditor](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/NativeKycEditor.kt) |
| 🔴 | [L1549](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1549) | organisateurs ; | Contrôle de section |
| 🔴 | [L1550](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1550) | demandes de tontine ; | Contrôle de section |
| 🔴 | [L1551](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1551) | organisations partenaires ; | Contrôle de section |
| 🔴 | [L1552](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1552) | modération ; | Contrôle de section |
| 🔴 | [L1553](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1553) | appels à revue ; | Contrôle de section |
| 🔴 | [L1554](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1554) | abonnements et factures ; | Contrôle de section |
| 🔴 | [L1555](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1555) | COTIZ Boost ; | Fournir le parcours COTIZ actif, droits et preuve de résultat. |
| 🔴 | [L1556](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1556) | gestion des langues et contenus ; | Vérifier annonce, focus, texte agrandi, langues, sens de lecture et thèmes. |
| 🔴 | [L1557](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1557) | gestion des templates de notification ; | Contrôle de section |
| 🔴 | [L1558](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1558) | incidents ; | Contrôle de section |
| 🔴 | [L1559](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1559) | support ; | Contrôle de section |
| 🔴 | [L1560](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1560) | configuration des plans et quotas ; | Contrôle de section |
| 🔴 | [L1561](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1561) | indicateurs et rapports ; | Contrôle de section |
| 🟡 | [L1562](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1562) | audits et exports autorisés. | [ReceiptPdf](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/ReceiptPdf.kt) |

## 28.2 Séparation des fonctions d'administration

Vérifier délégation et journal d’administration

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1566](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1566) | Les rôles internes peuvent inclure : | Contrôle de section |
| 🟡 | [L1567](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1567) | agent KYC ; | [NativeKycEditor](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/NativeKycEditor.kt) |
| 🟡 | [L1568](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1568) | superviseur KYC ; | [NativeKycEditor](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/NativeKycEditor.kt) |
| 🔴 | [L1569](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1569) | analyste d'organisations ; | Contrôle de section |
| 🔴 | [L1570](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1570) | approbateur de tontine ; | Contrôle de section |
| 🔴 | [L1571](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1571) | responsable conformité ; | Contrôle de section |
| 🔴 | [L1572](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1572) | modérateur ; | Contrôle de section |
| 🔴 | [L1573](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1573) | support ; | Contrôle de section |
| 🔴 | [L1574](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1574) | responsable facturation ; | Contrôle de section |
| 🔴 | [L1575](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1575) | administrateur technique ; | Contrôle de section |
| 🔴 | [L1576](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1576) | auditeur. | Contrôle de section |
| 🔴 | [L1578](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1578) | Une même personne ne doit pas approuver seule toutes les étapes sensibles lorsque la séparation est nécessaire. Les accès administratifs sont soumis au MFA, à une justification et à des journa… | Contrôle de section |

## 28.3 Journal d'audit

Vérifier délégation et journal d’administration

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1582](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1582) | Journal append-only pour : | Contrôle de section |
| 🟡 | [L1583](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1583) | accès KYC ; | [NativeKycEditor](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/NativeKycEditor.kt) |
