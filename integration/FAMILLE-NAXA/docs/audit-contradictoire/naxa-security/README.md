# Vigil by Naxa — Dossier de contrôle

## Audit contradictoire du 25 décembre 2026

**Vigil by Naxa · work/vigil-by-naxa · 🔴 Sortie commerciale ouverte**

35 modules et 181 destinations. Les 63 entrées annotées comme simples champs dans le prompt sont à distinguer des écrans accessibles et des services actifs. Les flux matériels restent hors du périmètre virtuel.

**Synthèse** · 🟢 2 vérifications ciblées · 🟡 3 points partiels · 🔴 5 écarts ou preuves indispensables manquantes. Les totaux concernent ce tableau uniquement. Les annexes se recoupent et ne donnent pas un pourcentage de réalisation.

[Registre détaillé](https://github.com/kenzimayaka-glitch/NAXA/blob/work/vigil-by-naxa/integration/FAMILLE-NAXA/docs/audit-contradictoire/naxa-security/Registre.md) · [CDC et prompts par section](https://github.com/kenzimayaka-glitch/NAXA/blob/work/vigil-by-naxa/integration/FAMILLE-NAXA/docs/audit-contradictoire/naxa-security/README.md) · [24 références vidéo](https://github.com/kenzimayaka-glitch/NAXA/blob/work/vigil-by-naxa/integration/FAMILLE-NAXA/docs/audit-contradictoire/naxa-security/Videos.md) · [Preuves et composants](https://github.com/kenzimayaka-glitch/NAXA/blob/work/vigil-by-naxa/integration/FAMILLE-NAXA/docs/audit-contradictoire/naxa-security/Preuves.md)

| Statut | Point | Constat | Suite |
|---|---|---|---|
| 🟢 | Navigation et diagnostic | [Actions 51703283057](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51703283057) et [Actions 51727266124](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727266124) confirment retour, restauration et rotation. | Limiter la conclusion aux fonctions déclarées par le système. |
| 🟢 | Métier et caméra | [Actions 51728138637](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51728138637) confirme 137 tests. [Actions 51728138552](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51728138552) confirme QR et flux vide sans écriture. | Conserver les preuves simulées. |
| 🟡 | Visiteur B4.26 | Le scanner web est raccordé sous condition. La lecture locale ne confirme aucune entrée. | Tester expiration, refus intersite, double usage et confirmation du passage par le serveur. |
| 🔴 | Catalogue opérationnel | [SecurityBusinessPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityBusinessPanel.kt#L15) affiche des valeurs non raccordées. Le prompt relève 63 destinations sur 181 limitées au catalogue ou aux champs. | Vérifier le branchement effectif de chaque panneau, ses données et la confirmation persistée. |
| 🔴 | Troisième onglet | [MainActivity](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/MainActivity.kt#L53) applique le même traitement aux cinq icônes initiales. | Distinguer Alertes même hors sélection et vérifier le focus sans déplacer les cibles. |
| 🟡 | Rondes et incidents | Les tests JVM distinguent agent assigné et réviseur, refusent les états périmés et ordonnent les notes. | Qualifier hors ligne, escalade P1 et rapport après intervention. |
| 🔴 | Cible et médias | [Actions 51702298512](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51702298512) signale trois paramètres absents. La session synthétique ne les remplace pas. | Vérifier la cible NAXA de Jobly, l’isolation par application et site, la révocation et le transport média. |
| 🔴 | Terrain | Capteurs, flux, alarme autonome, secours, passerelle EDGE et badges réels non certifiés. | Qualifier par modèle, site et firmware avec un installateur habilité. Aucune commande réelle pendant cet audit. |
| 🟡 | Références visuelles | 24 transpositions documentées. Le visionnage par échantillons ne prouve pas la conformité du rendu. | Comparer sur candidat clair et sombre, petit écran, texte agrandi, TalkBack, mouvement réduit et retour système. |
| 🔴 | Sortie commerciale | Preuves de bout en bout et physiques incomplètes. | Lever les réserves du registre et rattacher les preuves au candidat livré. |

Le vert exige une preuve limitée à l’assertion indiquée. Le jaune signale une réalisation partielle ou une correspondance à vérifier. Le rouge signale un écart observable ou l’absence d’une preuve décisive dans le périmètre consulté. Il ne signifie pas nécessairement qu’aucun développement n’existe.

Inventaire GitHub Actions [Actions 51730643782](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51730643782) sur les sources applicatives de `0180744f020d1e7de630bae8c4386105f7c92e7c`. Relecture des rapports disponibles sans nouvelle recette fonctionnelle, sans appel à une base hébergée ni déploiement. Les preuves historiques restent attachées à leurs candidats. Les vérifications des branches portent sur le module Android actif et les registres. Les parcours web, services, composants partagés et variantes non rattachées ne sont pas tous retracés de bout en bout.

## Index des sources

### [CDC](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/NAXA_SECURITY_CAHIER_DES_CHARGES_V1.1.md)

- [CDC-1.md](CDC-1.md) · 1. Vision du produit → 8.4 Protection et règles de suivi
- [CDC-2.md](CDC-2.md) · 8.4 Protection et règles de suivi → 14.10 Test, maintenance et preuve
- [CDC-3.md](CDC-3.md) · 14.10 Test, maintenance et preuve → 22.6 Notifications
- [CDC-4.md](CDC-4.md) · 22.7 Livechat et support NAXA LIVECARE → 28.4 Recette commande distante
- [CDC-5.md](CDC-5.md) · 28.4 Recette commande distante → 28.5 Critères VERT GLOBAL

### [Prompt](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/docs/naxa-security/PROMPT_MAITRE_UI_UX_ANDROID_NAXA_SECURITY.md)

- [Prompt-1.md](Prompt-1.md) · PROMPT MAÎTRE — Refonte immersive UI/UX Android VIGIL by Naxa → Impératif complémentaire — barre inférieure et troisième ongl

L’index est une aide à la vérification, établie par rapprochement thématique. Les lignes longues sont abrégées avec lien vers la source. Les éléments de gouvernance, historiques, propositions et clauses composites exigent encore une revue individuelle. Le registre détaillé et la synthèse prévalent sur les pistes automatiques.
