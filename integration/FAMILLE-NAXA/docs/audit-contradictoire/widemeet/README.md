# WideMeet — Dossier de contrôle

## Audit contradictoire du 25 décembre 2026

**WideMeet · work/widemeet · 🔴 Sortie commerciale ouverte**

25 modules, 12 familles et 315 entrées du registre, dont 46 actions et 269 recettes. Un test API 34 ne clôt pas le scénario API 35. Les options d’entreprise et le courrier sont distingués du chat.

**Synthèse** · 🟢 2 vérifications ciblées · 🟡 5 points partiels · 🔴 5 écarts ou preuves indispensables manquantes. Les totaux concernent ce tableau uniquement. Les annexes se recoupent et ne donnent pas un pourcentage de réalisation.

[Registre détaillé](https://github.com/kenzimayaka-glitch/NAXA/blob/work/widemeet/integration/FAMILLE-NAXA/docs/audit-contradictoire/widemeet/Registre.md) · [CDC et prompts par section](https://github.com/kenzimayaka-glitch/NAXA/blob/work/widemeet/integration/FAMILLE-NAXA/docs/audit-contradictoire/widemeet/README.md) · [24 références vidéo](https://github.com/kenzimayaka-glitch/NAXA/blob/work/widemeet/integration/FAMILLE-NAXA/docs/audit-contradictoire/widemeet/Videos.md) · [Preuves et composants](https://github.com/kenzimayaka-glitch/NAXA/blob/work/widemeet/integration/FAMILLE-NAXA/docs/audit-contradictoire/widemeet/Preuves.md)

| Statut | Point | Constat | Suite |
|---|---|---|---|
| 🟢 | Notifications locales | [Actions 51727272849](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727272849) vérifie la recherche, la remise à zéro et l’absence de lecture supplémentaire. | Conserver ce scénario isolé. |
| 🟢 | Retour public et identité | [Actions 51703279793](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51703279793) confirme le retour. [Actions 51701824817](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51701824817) confirme l’identité Jobly et trois refus. | Ne pas étendre la conclusion à la réception push. |
| 🟡 | Cinq destinations | [MainActivity](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/MainActivity.kt#L42) définit Accueil, Agenda, Chat, Archives et Profil. | Vérifier les piles indépendantes et la restauration par espace. |
| 🔴 | Accent du centre | Les icônes partagent le même rendu à 22 sp et un indicateur transparent. | Différencier Chat hors sélection, puis vérifier contraste et mouvement réduit. |
| 🟡 | Fonctions conditionnelles | Les propriétés WM_NOTICES_ENABLED, WM_PRESENCE_ENABLED et WM_MINUTES_ENABLED exigent une activation explicite. | Prouver la configuration du candidat, les droits et le refus hors espace. |
| 🔴 | Courrier professionnel WM09 | Le chat et ses pièces jointes ne prouvent pas une boîte de courrier avec brouillons. | Qualifier réception, envoi, pièces, destinataires, révocation et recherche. |
| 🟡 | Réunions et communication | [RoomPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/RoomPanel.kt) et [GroupChat](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/GroupChat.kt) existent. Une référence de salle périmée est refusée en test. | Prouver appels directs, présence, accusés, partage, reconnexion et séparation de deux salles. |
| 🟡 | Minutes et traduction | Les règles de débit et de fraîcheur du discours sont testées. | Tracer audio consenti, transcription, validation, PDF et destinataires dans chaque langue. |
| 🔴 | FCM réel | Livraison de bout en bout non prouvée. Campagne désactivée par défaut. | Après autorisation du candidat, vérifier émission, réception, expiration et ouverture dans le bon espace. |
| 🔴 | Exploitation | Les contrôles de payeur ne démontrent pas une vente ni une restauration complète. | Qualifier paiement, administration, reprise, support supervisé et retrait de consentement. |
| 🟡 | Références visuelles | 24 transpositions documentées. Le visionnage par échantillons ne prouve pas la conformité du rendu. | Comparer sur candidat clair et sombre, petit écran, texte agrandi, TalkBack, mouvement réduit et retour système. |
| 🔴 | Sortie commerciale | Preuves de bout en bout et physiques incomplètes. | Lever les réserves du registre et rattacher les preuves au candidat livré. |

Le vert exige une preuve limitée à l’assertion indiquée. Le jaune signale une réalisation partielle ou une correspondance à vérifier. Le rouge signale un écart observable ou l’absence d’une preuve décisive dans le périmètre consulté. Il ne signifie pas nécessairement qu’aucun développement n’existe.

Inventaire GitHub Actions [Actions 51730635804](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51730635804) sur les sources applicatives de `d9759dee8a705204e600d8228531b5f6f98b85b5`. Relecture des rapports disponibles sans nouvelle recette fonctionnelle, sans appel à une base hébergée ni déploiement. Les preuves historiques restent attachées à leurs candidats. Les vérifications des branches portent sur le module Android actif et les registres. Les parcours web, services, composants partagés et variantes non rattachées ne sont pas tous retracés de bout en bout.

## Index des sources

### [CDC](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-widemeet.md)

- [CDC-1.md](CDC-1.md) · 1. Vision, périmètre et identité [V] → 28/11/2026 — Parcours commercial et documents contractuels

### [Entreprise](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/7%20famille%20naxa/01-cahiers-des-charges/12-bis-widemeet-extension-entreprise.md)

- [Entreprise-1.md](Entreprise-1.md) · WideMeet — Cahier des charges parallèle : extension entrepris → 28/11/2026 — Six réactions professionnelles validées

### [Prompt](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/docs/widemeet/PROMPT_MAITRE_UI_UX_ANDROID_WIDEMEET.md)

- [Prompt-1.md](Prompt-1.md) · PROMPT MAÎTRE DÉFINITIF — WideMeet Android natif, collaborati → Décision normative de navigation inférieure — 22/12/2026, 17h

L’index est une aide à la vérification, établie par rapprochement thématique. Les lignes longues sont abrégées avec lien vers la source. Les éléments de gouvernance, historiques, propositions et clauses composites exigent encore une revue individuelle. Le registre détaillé et la synthèse prévalent sur les pistes automatiques.
