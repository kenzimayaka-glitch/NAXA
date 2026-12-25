# COTIZ — CDC · 5

[Source de référence](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md) · [Cas numérotés](Registre.md) · [Preuves](Preuves.md) · [Visuel](Videos.md)

Les liens L renvoient au texte intégral. Un passage long peut porter plusieurs conditions. Les tests nommés, décisions récentes et limites du registre priment sur cet index de lecture. 🟡 Le sujet a un socle ou une référence identifiée, à vérifier. 🔴 La preuve du parcours complet manque dans le périmètre revu. Une piste de code est un rapprochement thématique, jamais une validation. Les propositions et sources historiques restent du contexte.


## 28.3 Journal d'audit

Vérifier délégation et journal d’administration

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1584](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1584) | vérification et décisions ; | Contrôle de section |
| 🔴 | [L1585](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1585) | création/approbation/suspension de groupe ; | Contrôle de section |
| 🔴 | [L1586](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1586) | rôle et permissions ; | Contrôle de section |
| 🔴 | [L1587](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1587) | opérations financières documentaires ; | Contrôle de section |
| 🟡 | [L1588](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1588) | tirages ; | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🟡 | [L1589](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1589) | votes ; | [B3Pages](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/B3Pages.kt) |
| 🟡 | [L1590](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1590) | exports ; | [ReceiptPdf](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/ReceiptPdf.kt) |
| 🔴 | [L1591](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1591) | abonnements et changements de prix ; | Contrôle de section |
| 🔴 | [L1592](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1592) | modération ; | Contrôle de section |
| 🔴 | [L1593](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1593) | actions d'administration. | Contrôle de section |
| 🔴 | [L1595](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1595) | Chaque entrée contient acteur, date serveur, type, cible, organisation/groupe, motif, source et identifiant de corrélation. Les événements ne peuvent pas être réécrits par un administrateur or… | Contrôle de section |

## 29.1 Protection des données

Tester révocation et séparation de groupes

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L1601](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1601) | Concevoir les flux en respectant la loi camerounaise n° 2024/017 du 23 décembre 2024 relative à la protection des données à caractère personnel, sous réserve de l'analyse juridique du texte et… | Contrôle de section |
| 🟡 | [L1603](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1603) | Exigences : | Contrôle de section |
| 🟡 | [L1604](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1604) | finalités documentées ; | Contrôle de section |
| 🟡 | [L1605](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1605) | collecte minimisée ; | Contrôle de section |
| 🟡 | [L1606](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1606) | base juridique et consentement lorsque requis ; | Contrôle de section |
| 🟡 | [L1607](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1607) | information compréhensible ; | Contrôle de section |
| 🟡 | [L1608](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1608) | accès, rectification et autres droits applicables ; | Contrôle de section |
| 🟡 | [L1609](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1609) | conservation limitée et justifiée ; | Contrôle de section |
| 🟡 | [L1610](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1610) | sécurité au repos et en transit ; | Contrôle de section |
| 🟡 | [L1611](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1611) | contrôle des accès ; | Contrôle de section |
| 🟡 | [L1612](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1612) | journalisation ; | Contrôle de section |
| 🟡 | [L1613](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1613) | gestion des sous-traitants ; | Contrôle de section |
| 🟡 | [L1614](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1614) | transferts internationaux à examiner ; | Contrôle de section |
| 🟡 | [L1615](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1615) | procédure de violation de données ; | Contrôle de section |
| 🟡 | [L1616](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1616) | politique de sauvegarde et de purge ; | Contrôle de section |
| 🟡 | [L1617](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1617) | évaluation d'impact si nécessaire avant les fonctions à risque élevé. | Contrôle de section |
| 🟡 | [L1619](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1619) | Le KYC, la localisation du domicile, la réputation et les conversations exigent une analyse spécifique. | [NativeKycEditor](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/NativeKycEditor.kt) |

## 29.2 Réglementation financière

Tester révocation et séparation de groupes

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L1623](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1623) | Les textes CEMAC relatifs aux services de paiement (notamment le Règlement N°04/18/CEMAC/UMAC/COBAC du 21 décembre 2018) et le corpus réglementaire de la microfinance publié par la BEAC/COBAC … | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🟡 | [L1625](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1625) | Avant commercialisation, analyser séparément : | Contrôle de section |
| 🟡 | [L1626](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1626) | tenue d'un registre logiciel ; | Contrôle de section |
| 🟡 | [L1627](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1627) | collecte d'épargne ; | Contrôle de section |
| 🟡 | [L1628](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1628) | mutualisation ou conservation de fonds ; | Contrôle de section |
| 🟡 | [L1629](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1629) | prêt entre membres ; | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🟡 | [L1630](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1630) | prêt avec intérêt ; | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🟡 | [L1631](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1631) | caution et garantie ; | Contrôle de section |
| 🟡 | [L1632](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1632) | activité d'intermédiation ; | Contrôle de section |
| 🟡 | [L1633](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1633) | prestation de paiement ; | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🟡 | [L1634](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1634) | encaissement centralisé et décaissement. | Contrôle de section |
| 🟡 | [L1636](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1636) | Décision de conception : le niveau 1 — ERP de gestion documentaire sans détention de fonds — est le périmètre de lancement recommandé. Les fonctions assimilables à l'activité financière sont i… | Contrôle de section |

## 29.3 Sécurité applicative

Tester révocation et séparation de groupes

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L1640](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1640) | authentification sécurisée ; | Contrôle de section |
| 🟡 | [L1641](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1641) | MFA pour les opérations et comptes privilégiés ; | Contrôle de section |
| 🟡 | [L1642](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1642) | protection du téléphone et des sessions ; | Contrôle de section |
| 🟡 | [L1643](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1643) | révocation à distance ; | Contrôle de section |
| 🟡 | [L1644](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1644) | limitation de tentatives ; | Contrôle de section |
| 🟡 | [L1645](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1645) | séparation des rôles ; | Contrôle de section |
| 🟡 | [L1646](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1646) | RLS stricte ; | Contrôle de section |
| 🟡 | [L1647](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1647) | contrôle serveur, jamais uniquement UI ; | Contrôle de section |
| 🟡 | [L1648](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1648) | stockage privé ; | Contrôle de section |
| 🟡 | [L1649](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1649) | liens de téléchargement temporaires ; | Contrôle de section |
| 🟡 | [L1650](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1650) | chiffrement des secrets et données sensibles ; | Contrôle de section |
| 🟡 | [L1651](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1651) | gestion des clés hors client ; | Contrôle de section |
| 🟡 | [L1652](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1652) | tests d'accès inter-groupes et inter-organisations ; | Contrôle de section |
| 🟡 | [L1653](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1653) | détection des sessions anormales ; | Contrôle de section |
| 🟡 | [L1654](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1654) | sauvegardes et tests de restauration ; | Contrôle de section |
| 🟡 | [L1655](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1655) | journal d'incident ; | Contrôle de section |
| 🟡 | [L1656](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1656) | stratégie de réponse aux fuites. | Contrôle de section |
| 🟡 | [L1658](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1658) | Aucune clé Supabase service_role, aucun secret de paiement, clé de signature ou jeton privilégié ne doit être inclus dans l'application ou le dépôt public. | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |

## Compléments de sécurité issus du socle V1

Tester révocation et séparation de groupes

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L1662](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1662) | Déverrouillage local par code d'accès applicatif distinct du mot de passe, ou biométrie système lorsque disponible ; une valeur de quatre chiffres était proposée dans la V1 et doit être confir… | [LocalSecurity](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/LocalSecurity.kt) |
| 🟡 | [L1663](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1663) | Limitation des tentatives de connexion/déverrouillage ; V1 proposait un blocage temporaire après cinq échecs. La durée et le mécanisme de reprise doivent être définis et testés. | [LocalSecurity](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/LocalSecurity.kt) |
| 🟡 | [L1664](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1664) | Gestion des appareils de confiance : notification d'un nouvel appareil, consultation des sessions et déconnexion à distance. Un plafond initial de deux appareils actifs par compte peut être év… | Contrôle de section |
| 🟡 | [L1665](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1665) | Stockage local des données sensibles chiffré ; clés protégées par Android Keystore ; biométrie traitée par le système et non stockée par COTIZ. | [LocalSecurity](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/LocalSecurity.kt) |
| 🟡 | [L1666](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1666) | Protection de l'APK : signature officielle, contrôle de version minimale et mécanismes d'intégrité côté serveur lorsque techniquement pertinents. La protection anti-copie reste dissuasive et n… | Exiger une preuve sur la cible autorisée. Ne pas extrapoler les tests debug. |
| 🟡 | [L1667](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1667) | Récupération de compte fondée sur une vérification sécurisée ; aucun mot de passe, PIN, OTP ou code secret Mobile Money ne doit être demandé par un agent via WhatsApp. | [LocalSecurity](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/LocalSecurity.kt) |
| 🟡 | [L1668](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1668) | Pas de seuil fixe de 7/14 jours hors connexion repris automatiquement de V1 : la durée/quantité de cache et le risque de synchronisation sont définis par domaine, stockage et essais. Les opéra… | Contrôle de section |

## 29.4 Prévention des fraudes

Tester révocation et séparation de groupes

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L1672](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1672) | Détecter et signaler : | Contrôle de section |
| 🟡 | [L1673](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1673) | comptes en doublon ; | Contrôle de section |
| 🟡 | [L1674](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1674) | faux documents ; | Contrôle de section |
| 🟡 | [L1675](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1675) | usurpation ; | Contrôle de section |
| 🟡 | [L1676](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1676) | faux justificatifs de paiement ; | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🟡 | [L1677](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1677) | répétition de références ; | Contrôle de section |
| 🟡 | [L1678](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1678) | manipulation des vues ; | Contrôle de section |
| 🟡 | [L1679](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1679) | tirage manipulé ; | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🟡 | [L1680](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1680) | concentration de rôles ; | Contrôle de section |
| 🟡 | [L1681](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1681) | opérations sans double contrôle ; | Contrôle de section |
| 🟡 | [L1682](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1682) | écarts de caisse ; | Contrôle de section |
| 🟡 | [L1683](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1683) | conflits d'intérêts ; | Contrôle de section |
| 🟡 | [L1684](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1684) | invitations massives abusives ; | [InvitationLinks](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/InvitationLinks.kt) |
| 🟡 | [L1685](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1685) | faux avis et campagnes coordonnées ; | Contrôle de section |
| 🟡 | [L1686](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1686) | tentative de contournement d'abonnement ; | Contrôle de section |
| 🟡 | [L1687](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1687) | accès inter-tenant. | Contrôle de section |
| 🟡 | [L1689](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1689) | Une alerte n'est pas une condamnation. Les décisions de sanction sont soumises à la procédure contradictoire. | Contrôle de section |

## 29.5 Modération sociale

Tester révocation et séparation de groupes

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L1693](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1693) | signalement de contenu ; | Contrôle de section |
| 🟡 | [L1694](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1694) | signalement de compte ; | Contrôle de section |
| 🟡 | [L1695](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1695) | blocage et restriction ; | Contrôle de section |
| 🟡 | [L1696](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1696) | retrait provisoire et définitif ; | Contrôle de section |
| 🟡 | [L1697](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1697) | conservation minimale des preuves ; | Contrôle de section |
| 🟡 | [L1698](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1698) | appel ; | Contrôle de section |
| 🟡 | [L1699](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1699) | traitement des contenus illicites ; | Contrôle de section |
| 🟡 | [L1700](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1700) | prévention des menaces, fraudes, harcèlement et divulgations d'identité ; | [NativeKycEditor](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/NativeKycEditor.kt) |
| 🟡 | [L1701](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1701) | règles dédiées aux médias et appels enregistrés ; | Contrôle de section |
| 🟡 | [L1702](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1702) | politique de modération publique. | Contrôle de section |

## 30.1 Cibles technologiques du dépôt

Contrôler relecture et restauration isolée

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L1708](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1708) | Android : application autonome native Kotlin et Jetpack Compose. | Contrôle de section |
| 🟡 | [L1709](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1709) | Persistance locale Android : Room, cache et file d'opérations. | Contrôle de section |
| 🟡 | [L1710](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1710) | Web : application séparée responsive/PWA ; pas de WebView qui encapsule le site dans l'APK. | Contrôle de section |
| 🟡 | [L1711](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1711) | Backend : Supabase/PostgreSQL partagé selon les décisions de Famille NAXA, après audit de compatibilité et d'isolation. | Contrôle de section |
| 🟡 | [L1712](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1712) | Authentification : parcours COTIZ conforme aux identités applicatives distinctes. | [NativeKycEditor](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/NativeKycEditor.kt) |
| 🟡 | [L1713](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1713) | RLS : cloisonnement par application, organisation, tontine et appartenance. | Contrôle de section |
| 🟡 | [L1714](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1714) | Stockage : espaces privés séparés pour KYC, justificatifs, médias, documents et archives. | [NativeKycEditor](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/NativeKycEditor.kt) |
| 🟡 | [L1715](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1715) | Temps réel : messagerie et notifications, après contrôle des permissions. | Contrôle de section |
| 🟡 | [L1716](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1716) | Notifications : registre métier interne indépendant (B2), centre transversal (B5), Firebase/FCM et livraison push hors application exclusivement en B6. | Contrôle de section |
| 🟡 | [L1717](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1717) | Appels audio/vidéo : fournisseur WebRTC/SFU à sélectionner et auditer. | Contrôle de section |
| 🟡 | [L1718](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1718) | IA/voix : services modulaires interchangeables et quota par usage. | Fournir le parcours COTIZ actif, droits et preuve de résultat. |
| 🟡 | [L1719](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1719) | Paiements : rapprochement SMS NAXA et relevés/caisse documentaires ; pas d'API de paiement. | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🟡 | [L1720](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1720) | Observabilité : journaux, métriques, traces et alertes. | Contrôle de section |
| 🟡 | [L1721](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1721) | Fonctionnement hors connexion : opérations admissibles mises en file et synchronisées de façon idempotente. | Contrôle de section |

## 30.2 Isolation des données

Contrôler relecture et restauration isolée

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L1725](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1725) | Toute ressource métier doit être rattachée à : | Contrôle de section |
| 🟡 | [L1726](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1726) | application COTIZ ; | Contrôle de section |
| 🟡 | [L1727](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1727) | organisation ; | Contrôle de section |
| 🟡 | [L1728](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1728) | tontine ou sous-groupe ; | Contrôle de section |
| 🟡 | [L1729](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1729) | cycle ; | Contrôle de section |
| 🟡 | [L1730](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1730) | membre ou acteur autorisé. | Contrôle de section |
| 🟡 | [L1732](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1732) | Les droits sont évalués côté serveur et par RLS. L'appartenance à une association ne donne pas accès à une tontine enfant. Un utilisateur ne voit que ses données et celles de ses groupes autor… | Contrôle de section |

## 30.3 Réutilisation de composants NAXA Family

Contrôler relecture et restauration isolée

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L1736](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1736) | La mutualisation est réelle seulement après audit du code, du contrat, de la sécurité et de la compatibilité du comportement. | Contrôle de section |
| 🟡 | [L1740](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1740) | NAXA  ·  tableaux de bord, rôles, audit, statistiques, rapprochement, assistant | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🟡 | [L1741](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1741) | NAXA HOTEL  ·  calendrier, événements, responsables, multi-organisation | Contrôle de section |
| 🟡 | [L1742](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1742) | NAXA SERVICES  ·  agenda, notifications, CRM, suivi de dossiers et tâches | Contrôle de section |
| 🟡 | [L1743](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1743) | JOBLY (référence documentaire/technique uniquement selon dépôt)  ·  identité portable, QR, partage sélectif, réputation explicable | [NativeKycEditor](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/NativeKycEditor.kt) |
| 🟡 | [L1744](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1744) | LOYABLE  ·  échéanciers, rappels, documents, historiques, engagements | Contrôle de section |
| 🟡 | [L1745](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1745) | GRILLAD  ·  caisse documentaire, opérations, dépenses, clôture, offline et synchronisation | [DraftSync](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/DraftSync.kt) |
| 🟡 | [L1746](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1746) | ZIPPLE  ·  événements, calendrier, encaissements documentaires et reporting | Contrôle de section |
| 🟡 | [L1747](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1747) | NAXA SECURITY  ·  contrôle d'accès, appareils, alertes et journalisation de sécurité | Contrôle de section |
| 🟡 | [L1749](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1749) | Aucune importation de tables, packages, secrets ou logique métier ne doit être faite sans audit. Le socle partagé ne permet pas la circulation automatique des données. La cartographie détaillé… | Contrôle de section |

## 30.4 Mode hors connexion et synchronisation

Contrôler relecture et restauration isolée

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L1753](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1753) | Fonctions pouvant être préparées hors connexion : | Contrôle de section |
| 🟡 | [L1754](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1754) | consultation du cache autorisé ; | Contrôle de section |
| 🟡 | [L1755](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1755) | brouillons de formulaires ; | [DraftSync](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/DraftSync.kt) |
| 🟡 | [L1756](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1756) | préparation de réunions ; | Contrôle de section |
| 🟡 | [L1757](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1757) | saisie d'une déclaration à synchroniser ; | Contrôle de section |
| 🟡 | [L1758](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1758) | rédaction de messages en attente ; | Contrôle de section |
| 🟡 | [L1759](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1759) | consultation des documents déjà disponibles. | Contrôle de section |
| 🟡 | [L1761](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1761) | Fonctions exigeant une connexion ou une confirmation serveur : | Contrôle de section |
| 🟡 | [L1762](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1762) | vérification NAXA ; | Contrôle de section |
| 🟡 | [L1763](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1763) | approbation/activation de groupe ; | Contrôle de section |
| 🟡 | [L1764](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1764) | décision finale d'admission ; | Contrôle de section |
| 🟡 | [L1765](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1765) | tirage officiel ; | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🟡 | [L1766](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1766) | validation distante d'une transaction ; | Contrôle de section |
| 🟡 | [L1767](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1767) | abonnement payé ; | Contrôle de section |
| 🟡 | [L1768](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1768) | statut public publié ; | Contrôle de section |
| 🟡 | [L1769](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1769) | début d'appel/visioconférence. | Contrôle de section |
| 🟡 | [L1771](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1771) | Règles : | Contrôle de section |
| 🟡 | [L1772](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1772) | UUID/idempotency key sur chaque événement ; | Contrôle de section |
| 🟡 | [L1773](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1773) | horodatage serveur de référence ; | Contrôle de section |
| 🟡 | [L1774](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1774) | statut « en attente de synchronisation » ; | Contrôle de section |
| 🟡 | [L1775](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1775) | pas de confirmation financière hors connexion ; | Contrôle de section |
| 🟡 | [L1776](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1776) | résolution de conflit selon domaine ; | Contrôle de section |
| 🟡 | [L1777](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1777) | aucune écriture confirmée remplacée silencieusement ; | Contrôle de section |
| 🟡 | [L1778](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1778) | journal de synchronisation et possibilité de reprise. | Contrôle de section |

## 30.5 Entités métier conceptuelles

Contrôler relecture et restauration isolée

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L1782](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1782) | Le modèle de données devra au minimum couvrir : | Contrôle de section |
| 🟡 | [L1783](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1783) | cotiz_profiles, kyc_cases, kyc_documents, consents, verification_events ; | [NativeKycEditor](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/NativeKycEditor.kt) |
| 🟡 | [L1784](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1784) | organizers, organizations, partnerships, organization_memberships ; | Contrôle de section |
| 🟡 | [L1785](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1785) | tontines, tontine_applications, tontine_approvals, tontine_rules_versions ; | Contrôle de section |
| 🟡 | [L1786](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1786) | memberships, invitations, roles, permissions, mandates ; | [InvitationLinks](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/InvitationLinks.kt) |
| 🟡 | [L1787](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1787) | cycles, shares, contribution_obligations, contribution_events, payment_evidence ; | Contrôle de section |
| 🟡 | [L1788](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1788) | turns, draws, draw_evidence, beneficiary_receipts ; | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🟡 | [L1789](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1789) | penalties, attendance, meetings, votes, resolutions ; | [B3Pages](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/B3Pages.kt) |
| 🟡 | [L1790](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1790) | treasury_accounts_registers, ledger_entries, reconciliation_sessions, discrepancies ; | Contrôle de section |
| 🟡 | [L1791](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1791) | savings_goals, loan_cases, guarantees, solidarity_cases (fonctions sensibles désactivées par défaut) ; | Contrôle de section |
| 🟡 | [L1792](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1792) | disputes, mediation_events, appeals ; | Contrôle de section |
| 🟡 | [L1793](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1793) | personal_discipline_events, group_discipline_scores, score_versions, score_shares, certificates ; | [B3Pages](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/B3Pages.kt) |
| 🟡 | [L1794](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1794) | community_conversations, conversation_members, messages, attachments, moderation_reports ; | Contrôle de section |
| 🟡 | [L1795](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1795) | organization_statuses, status_views, discover_impressions, boost_campaigns ; | Fournir le parcours COTIZ actif, droits et preuve de résultat. |
| 🟡 | [L1796](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1796) | group_calls, meeting_sessions, participant_sessions ; | Contrôle de section |
| 🟡 | [L1797](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1797) | plans, subscriptions, invoices, subscription_events, referrals, rewards ; | Contrôle de section |
| 🟡 | [L1798](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1798) | notifications, audit_events, risk_alerts, support_cases. | Contrôle de section |
| 🟡 | [L1800](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1800) | Ces noms sont une carte conceptuelle, pas un schéma SQL approuvé. Le design physique dépend de l'audit du backend et de la modélisation des politiques RLS. | Exiger une preuve sur la cible autorisée. Ne pas extrapoler les tests debug. |

## 31. Critères non fonctionnels

Mesurer sur appareil et en réseau dégradé

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1804](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1804) | disponibilité, performance et quotas établis par tests et coûts réels ; | Contrôle de section |
| 🔴 | [L1805](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1805) | application résistante aux réseaux intermittents ; | Contrôle de section |
| 🔴 | [L1806](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1806) | authentification et autorisations testées côté serveur ; | Contrôle de section |
| 🔴 | [L1807](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1807) | isolation complète entre groupes ; | Contrôle de section |
| 🔴 | [L1808](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1808) | intégrité financière et historique append-only ; | Contrôle de section |
| 🔴 | [L1809](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1809) | idempotence des opérations ; | Contrôle de section |
| 🔴 | [L1810](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1810) | sauvegarde et restauration testées ; | Contrôle de section |
| 🔴 | [L1811](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1811) | chiffrement adapté ; | Contrôle de section |
| 🔴 | [L1812](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1812) | accessibilité et réduction des animations ; | Fournir deux captures en mouvement, normale et réduite, avec interruption et retour. |
| 🔴 | [L1813](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1813) | faible consommation de données ; | Contrôle de section |
| 🔴 | [L1814](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1814) | suivi des coûts médias, vidéo, IA et stockage ; | Contrôle de section |
| 🔴 | [L1815](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1815) | internationalisation avec repli linguistique ; | Contrôle de section |
| 🔴 | [L1816](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1816) | journalisation et observabilité ; | Contrôle de section |
| 🔴 | [L1817](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1817) | tests de charge ; | Contrôle de section |
| 🔴 | [L1818](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1818) | tests de pénétration ; | Contrôle de section |
| 🔴 | [L1819](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1819) | plan de gestion d'incident ; | Contrôle de section |
| 🔴 | [L1820](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1820) | gestion des versions et compatibilité ; | Contrôle de section |
| 🟡 | [L1821](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1821) | politiques d'export et de suppression. | [ReceiptPdf](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/ReceiptPdf.kt) |
| 🟡 | [L1823](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1823) | Les objectifs chiffrés de disponibilité, temps de réponse, RPO/RTO, volume vidéo et limites de participants sont [O] ; ils doivent être définis après mesure et ne sont pas inventés dans cette … | Contrôle de section |

## 33. Plan de recette et critères d'acceptation

Rattacher chaque scénario à une campagne

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1859](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1859) | La recette doit couvrir les scénarios suivants au minimum. Une fonctionnalité n'est pas terminée parce qu'un écran existe : le parcours complet, les permissions, la donnée, les états d'erreur,… | Contrôle de section |

## Produit et réseau

Recalculer sur les données autorisées

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1983](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1983) | comptes créés ; | Contrôle de section |
| 🔴 | [L1984](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1984) | comptes vérifiés ; | Contrôle de section |
| 🔴 | [L1985](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1985) | délai de vérification ; | Contrôle de section |
| 🟡 | [L1986](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1986) | taux de complétion KYC ; | [NativeKycEditor](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/NativeKycEditor.kt) |
| 🔴 | [L1987](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1987) | tontines soumises, approuvées, refusées et actives ; | Contrôle de section |
| 🔴 | [L1988](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1988) | partenaires intégrés ; | Contrôle de section |
| 🔴 | [L1989](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1989) | membres actifs ; | Contrôle de section |
| 🟡 | [L1990](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1990) | invitations envoyées/acceptées ; | [InvitationLinks](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/InvitationLinks.kt) |
| 🔴 | [L1991](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1991) | demandes d'adhésion et conversion ; | Contrôle de section |
| 🔴 | [L1992](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1992) | communautés actives ; | Contrôle de section |
| 🔴 | [L1993](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1993) | rétention à 7/30/90 jours. | Contrôle de section |

## TMS et confiance

Recalculer sur les données autorisées

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L1996](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1996) | cycles ouverts/clôturés ; | Contrôle de section |
| 🟡 | [L1997](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1997) | cotisations attendues, déclarées, confirmées ; | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🟡 | [L1998](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1998) | écarts de rapprochement ; | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🟡 | [L1999](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L1999) | paiements contestés ; | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🟡 | [L2000](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2000) | tirages vérifiés ; | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🟡 | [L2001](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2001) | litiges ouverts/résolus ; | [B3Pages](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/B3Pages.kt) |
| 🔴 | [L2002](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2002) | certificats émis ; | Contrôle de section |
| 🔴 | [L2003](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2003) | demandes de rectification de score ; | Contrôle de section |
| 🔴 | [L2004](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2004) | alertes antifraude et faux positifs. | Contrôle de section |

## Social et Discover

Recalculer sur les données autorisées

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L2007](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2007) | statuts publiés et consultés ; | Contrôle de section |
| 🔴 | [L2008](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2008) | vues totales et uniques ; | Contrôle de section |
| 🔴 | [L2009](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2009) | clics vers candidature ; | Contrôle de section |
| 🔴 | [L2010](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2010) | taux de conversion d'une vue en candidature ; | Contrôle de section |
| 🔴 | [L2011](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2011) | messages actifs ; | Contrôle de section |
| 🔴 | [L2012](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2012) | réunions audio/vidéo ; | Contrôle de section |
| 🔴 | [L2013](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2013) | coûts de stockage et de média ; | Contrôle de section |
| 🔴 | [L2014](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2014) | campagnes Boost et rendement. | Fournir le parcours COTIZ actif, droits et preuve de résultat. |

## Commercial

Recalculer sur les données autorisées

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L2019](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2019) | revenu moyen par groupe payant ; | Contrôle de section |
| 🔴 | [L2020](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2020) | taux gratuit/payeur ; | Contrôle de section |
| 🔴 | [L2021](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2021) | renouvellement ; | Contrôle de section |
| 🔴 | [L2022](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2022) | résiliation ; | Contrôle de section |
| 🔴 | [L2023](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2023) | utilisation et coût par plan ; | Contrôle de section |
| 🔴 | [L2024](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2024) | ARPA/ARPG ; | Contrôle de section |
| 🔴 | [L2026](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2026) | marge par plan ; | Contrôle de section |
| 🔴 | [L2027](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2027) | revenu Boost ; | Fournir le parcours COTIZ actif, droits et preuve de résultat. |
| 🔴 | [L2028](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2028) | revenu contrats institutionnels. | Contrôle de section |
| 🔴 | [L2030](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2030) | Aucun objectif numérique de croissance ou de rentabilité n'est inventé dans ce cahier ; les volumes seront définis dans le business case après collecte des coûts et hypothèses commerciales. | Exiger une preuve sur la cible autorisée. Ne pas extrapoler les tests debug. |

## 39. Définition de « terminé » pour une fonctionnalité

Conserver DRAW ouvert

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🔴 | [L2133](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2133) | Une fonction n'est déclarée terminée que si : | Contrôle de section |
| 🔴 | [L2134](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2134) | 1. les parcours positifs et négatifs sont développés ; | Contrôle de section |
| 🔴 | [L2135](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2135) | 2. les autorisations ont été testées côté serveur ; | Contrôle de section |
| 🔴 | [L2136](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2136) | 3. les données sont isolées ; | Contrôle de section |
| 🔴 | [L2137](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2137) | 4. les états d'erreur et d'attente sont gérés ; | Contrôle de section |
| 🔴 | [L2138](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2138) | 5. le fonctionnement hors connexion est défini ; | Contrôle de section |
| 🔴 | [L2139](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2139) | 6. les actions sont journalisées ; | Contrôle de section |
| 🔴 | [L2140](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2140) | 7. les tests automatisés et manuels sont exécutés ; | Contrôle de section |
| 🔴 | [L2141](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2141) | 8. les preuves de recette sont conservées ; | Contrôle de section |
| 🔴 | [L2142](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2142) | 9. la documentation et les procédures support sont à jour ; | Contrôle de section |
| 🔴 | [L2143](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2143) | 10. aucun sujet juridique conditionnel n'est activé sans autorisation. | Contrôle de section |
| 🔴 | [L2145](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2145) | Un écran, une maquette ou un build ne suffit pas à déclarer une fonction opérationnelle. | Contrôle de section |

## 42. Arbitrage paiement du 29 novembre 2026 — sans API

Appliquer SMS volontaire et FCM en B6

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L2260](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2260) | Décision explicite du porteur : COTIZ ne travaillera pas avec une API de paiement ; adapter le rapprochement SMS NAXA. Ce choix remplace les options API de paiement du référentiel, y compris a… | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
| 🟡 | [L2261](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2261) | Parcours cible : SMS débit volontaire par payeur, SMS crédit sur téléphone du bénéficiaire habilité (partage volontaire dans la première version ; capture Android facultative seulement après c… | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |

## 42.1 Notification persistante au récepteur (décision porteur, 29 novembre 2026)

Appliquer SMS volontaire et FCM en B6

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L2264](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2264) | Dès réception d'une déclaration, des données ou d'une preuve de l'envoyeur, COTIZ enregistre atomiquement une notification privée au récepteur habilité. Première version : organisateur identif… | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |

## 42.2 Arbitrage Firebase — dernier bulk uniquement (29 novembre 2026)

Appliquer SMS volontaire et FCM en B6

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L2267](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2267) | Décision explicite du porteur : repousser toute intégration Firebase au dernier bulk B6. Inclut configuration projet/app Android, empreintes, jetons FCM, permissions push, livraison en arrière… | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |

## Condition impérative de fermeture de COTIZ — décision du porteur (30 novembre 2026)

Appliquer SMS volontaire et FCM en B6

| État | Source | Point ou début du passage | Piste à vérifier |
|---|---|---|---|
| 🟡 | [L2270](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md#L2270) | La fermeture intégrale de COTIZ reste impérativement conditionnée au déblocage officiel de DRAW et à sa qualification de bout en bout (B2-16.01 et B2-16.02). Rappeler cette condition à chaque … | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) |
