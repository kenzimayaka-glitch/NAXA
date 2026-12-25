# COTIZ — Dossier de contrôle

## Audit contradictoire du 25 décembre 2026

**COTIZ · work/cotiz · 🔴 Sortie commerciale ouverte**

48 lots, 61 critères B2 et 92 contrôles nommés du CDC. Les états historiques divergents de B2 sont conservés comme traces. Le §42 impose le rapprochement SMS sans API de paiement. DRAW reste ouvert, 61/61 non acquis.

**Synthèse** · 🟢 2 vérifications ciblées · 🟡 5 points partiels · 🔴 5 écarts ou preuves indispensables manquantes. Les totaux concernent ce tableau uniquement. Les annexes se recoupent et ne donnent pas un pourcentage de réalisation.

[Registre détaillé](https://github.com/kenzimayaka-glitch/NAXA/blob/work/cotiz/integration/FAMILLE-NAXA/docs/audit-contradictoire/cotiz/Registre.md) · [CDC et prompts par section](https://github.com/kenzimayaka-glitch/NAXA/blob/work/cotiz/integration/FAMILLE-NAXA/docs/audit-contradictoire/cotiz/README.md) · [24 références vidéo](https://github.com/kenzimayaka-glitch/NAXA/blob/work/cotiz/integration/FAMILLE-NAXA/docs/audit-contradictoire/cotiz/Videos.md) · [Preuves et composants](https://github.com/kenzimayaka-glitch/NAXA/blob/work/cotiz/integration/FAMILLE-NAXA/docs/audit-contradictoire/cotiz/Preuves.md)

| Statut | Point | Constat | Suite |
|---|---|---|---|
| 🟢 | Formulaires et PIN | [Actions 51727269421](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727269421) vérifie les blocages de configuration et les saisies invalides. | Conserver les refus et l’effacement. |
| 🟡 | Navigation | [CotizShell](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/CotizShell.kt) définit cinq destinations et distingue index 2 selon les droits. | Tester les changements de rôle, le retour et le mouvement réduit. |
| 🔴 | Activation | Sept paramètres manquants lors de [Actions 51701971125](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51701971125). Les drapeaux KYC et envoi de pièces sont désactivés par défaut. | Vérifier les propriétés Gradle et la cible approuvée avant de tester consentement, verrouillage et KYC. |
| 🔴 | Gouvernance publiée | [MainActivity](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/MainActivity.kt#L59) exige à la fois le statut vérifié, DEBUG et COTIZ_B3_PAGE_PREVIEW. | Raccorder les fonctions validées au parcours de distribution avec contrôle serveur des rôles. |
| 🟢 | Réunion en laboratoire | [Actions 51727387315](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727387315) valide deux modes simulés, annulation et restauration sous PostgreSQL 17. | Conserver ces preuves dans leur périmètre. |
| 🟡 | DRAW B2-16.01 et B2-16.02 | 61/61 non acquis. Le jalon historique 59/61 ne vaut pas validation actuelle. | Fermer P1–P6, variantes de règlement, publication unique, PV, accès et recours sur web et Android. Aucune TSA externe imposée. |
| 🟡 | Rapprochement SMS | [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt#L222) contient le traitement des messages. Le §42 écarte l’API de paiement. | Tester les deux SMS volontaires, montants, doublons et incohérences. Refuser un SMS isolé et séparer cotisations et abonnement. |
| 🔴 | Reçu final | Le PDF seul ne prouve pas le rapprochement. | Prouver la relecture du registre et le reçu après confirmation, sans encaissement par COTIZ. |
| 🟡 | Communautés et hors ligne | Des routes et brouillons existent. Les 48 lots ne sont pas clos. | Tester conflits de rejeu, changement de membre, invitations et admission. |
| 🔴 | Livraison | Signature et notifications réelles non établies. | Conserver Firebase en B6. Vérifier permissions, réception en arrière-plan et paquet signé. |
| 🟡 | Références visuelles | 24 transpositions documentées. Le visionnage par échantillons ne prouve pas la conformité du rendu. | Comparer sur candidat clair et sombre, petit écran, texte agrandi, TalkBack, mouvement réduit et retour système. |
| 🔴 | Sortie commerciale | Preuves de bout en bout et physiques incomplètes. | Lever les réserves du registre et rattacher les preuves au candidat livré. |

Le vert exige une preuve limitée à l’assertion indiquée. Le jaune signale une réalisation partielle ou une correspondance à vérifier. Le rouge signale un écart observable ou l’absence d’une preuve décisive dans le périmètre consulté. Il ne signifie pas nécessairement qu’aucun développement n’existe.

Inventaire GitHub Actions [Actions 51730638990](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51730638990) sur les sources applicatives de `24465389b432a9139dcdd7a8da5b9d3149486817`. Relecture des rapports disponibles sans nouvelle recette fonctionnelle, sans appel à une base hébergée ni déploiement. Les preuves historiques restent attachées à leurs candidats. Les vérifications des branches portent sur le module Android actif et les registres. Les parcours web, services, composants partagés et variantes non rattachées ne sont pas tous retracés de bout en bout.

## Index des sources

### [CDC](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cahiers-des-charges/COTIZ_360_V2_1.md)

- [CDC-1.md](CDC-1.md) · 1.1 Vision → 5.1 Intégration par NAXA
- [CDC-2.md](CDC-2.md) · 5.1 Intégration par NAXA → 11. Prêts, garanties et engagements de crédit
- [CDC-3.md](CDC-3.md) · 11. Prêts, garanties et engagements de crédit → 20.4 Conditions techniques
- [CDC-4.md](CDC-4.md) · 21. Notifications et rappels → 28.3 Journal d'audit
- [CDC-5.md](CDC-5.md) · 28.3 Journal d'audit → Condition impérative de fermeture de COTIZ — décision du port

### [Prompt-Android](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/apps/cotiz/PROMPT_MAITRE_UI_UX_ANDROID_COTIZ.md)

- [Prompt-Android-1.md](Prompt-Android-1.md) · 1. Mandat et couverture → Précision normative — troisième onglet central (22 décembre 2

### [Prompt-execution](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/docs/cotiz/COTIZ_PROMPT_MAITRE_EXECUTION.md)

- [Prompt-execution-1.md](Prompt-execution-1.md) · 1. Mandat et posture → 7 décembre 2026 — confirmation de l'arbitrage DRAW

L’index est une aide à la vérification, établie par rapprochement thématique. Les lignes longues sont abrégées avec lien vers la source. Les éléments de gouvernance, historiques, propositions et clauses composites exigent encore une revue individuelle. Le registre détaillé et la synthèse prévalent sur les pistes automatiques.
