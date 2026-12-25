# NAXA Edu — Dossier de contrôle

## Audit contradictoire du 25 décembre 2026

**NAXA Edu · work/naxa-edu · 🔴 Sortie commerciale ouverte**

16 familles, 12 cas EXAM, 16 cas MC, 17 critères BMS, 21 cas FAM09 dont 15 contrôles TRF pour le transfert. Le CDC Jobly finit au §53. Le [§54 de la révision contractuelle](https://github.com/audreymendomo23-netizen/FAMILLE-NAXA/blob/a906f5d0ee86fef63bad413791fc6c9eee439428/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md#L3544) complète les droits et tarifs. Les sections de conception suivantes figurent dans le prompt de la branche.

**Synthèse** · 🟢 3 vérifications ciblées · 🟡 2 points partiels · 🔴 8 écarts ou preuves indispensables manquantes. Les totaux concernent ce tableau uniquement. Les annexes se recoupent et ne donnent pas un pourcentage de réalisation.

[Registre détaillé](https://github.com/kenzimayaka-glitch/NAXA/blob/work/naxa-edu/integration/FAMILLE-NAXA/docs/audit-contradictoire/campus237/Registre.md) · [CDC et prompts par section](https://github.com/kenzimayaka-glitch/NAXA/blob/work/naxa-edu/integration/FAMILLE-NAXA/docs/audit-contradictoire/campus237/README.md) · [24 références vidéo](https://github.com/kenzimayaka-glitch/NAXA/blob/work/naxa-edu/integration/FAMILLE-NAXA/docs/audit-contradictoire/campus237/Videos.md) · [Preuves et composants](https://github.com/kenzimayaka-glitch/NAXA/blob/work/naxa-edu/integration/FAMILLE-NAXA/docs/audit-contradictoire/campus237/Preuves.md)

| Statut | Point | Constat | Suite |
|---|---|---|---|
| 🟢 | Bourse | Détails, filtres et révocation vérifiés sur émulateur. [Actions 51727263284](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727263284) | Conserver le scénario comme référence. |
| 🟢 | Réservation | Les tests JVM rejettent les dossiers étrangers, doublons et confirmations après changement de session. | Conserver ces refus lors du raccordement. |
| 🟡 | Bibliothèque et espace professionnel | [MainActivity](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/apps/android/campus237/src/main/java/cm/naxa/campus237/MainActivity.kt#L36) conditionne la bibliothèque à un hôte. La file de démonstration reste en debug. | Prouver prêt, retour, retard et synchronisation avec deux établissements autorisés. |
| 🔴 | Navigation §62 | [MainActivity](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/apps/android/campus237/src/main/java/cm/naxa/campus237/MainActivity.kt#L61) présente des accès dans une colonne. Les cinq destinations et le centre distinct manquent à cette racine. | Implémenter les cinq piles selon le rôle, puis tester retour, état et accessibilité. |
| 🔴 | Admission et résultats | EXAM-01 à EXAM-12 ne disposent pas de preuve complète sur cette branche. | Tester dossier, OCR, correction, publication et accès du seul destinataire. |
| 🔴 | Pédagogie et vie scolaire | Le hub professionnel partagé ne prouve pas les notes, bulletins, convocations, transfert et retrait des droits enseignant. | Tracer chaque opération de l’école au compte famille, y compris correction et révocation. |
| 🔴 | Cours et masterclass | Deux formats de classes virtuelles et MC01 à MC16 sans preuve terminale. | Qualifier séances, ateliers, présence, modération et droits de rediffusion. |
| 🔴 | Services famille | Pas de preuve intégrale pour avis, météo, annuaire et fratries multi-écoles. | Tester séparation des enfants, retrait des avis et accès selon le forfait. |
| 🔴 | Frais et interopérabilité | La file de démonstration ne prouve aucun règlement. | Qualifier Minesecpay, reçu, ERP tiers et tarifs autorisés avec comptes distincts. |
| 🟢 | Release non signée | [Actions 51728223412](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51728223412) confirme le paquet non débogable sans les libellés de fermeture de la démo. | Limiter le verdict à cette vérification. |
| 🔴 | Distribution | Installation signée sur appareil non prouvée. | Vérifier signature, mise à jour et fonctionnement sans laboratoire. |
| 🟡 | Références visuelles | 24 transpositions documentées. Le visionnage par échantillons ne prouve pas la conformité du rendu. | Comparer sur candidat clair et sombre, petit écran, texte agrandi, TalkBack, mouvement réduit et retour système. |
| 🔴 | Sortie commerciale | Preuves de bout en bout et physiques incomplètes. | Lever les réserves du registre et rattacher les preuves au candidat livré. |

Le vert exige une preuve limitée à l’assertion indiquée. Le jaune signale une réalisation partielle ou une correspondance à vérifier. Le rouge signale un écart observable ou l’absence d’une preuve décisive dans le périmètre consulté. Il ne signifie pas nécessairement qu’aucun développement n’existe.

Inventaire GitHub Actions [Actions 51730633636](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51730633636) sur les sources applicatives de `55a9a689929493350e081732d1d8a53bfddc9d7b`. Relecture des rapports disponibles sans nouvelle recette fonctionnelle, sans appel à une base hébergée ni déploiement. Les preuves historiques restent attachées à leurs candidats. Les vérifications des branches portent sur le module Android actif et les registres. Les parcours web, services, composants partagés et variantes non rattachées ne sont pas tous retracés de bout en bout.

## Index des sources

### [CDC](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/7%20famille%20naxa/Cahiers%20de%20charge/Cahier_des_charges_08_Campus237_V3.0.md)

- [CDC-1.md](CDC-1.md) · 1.1 Vision → 8.2 Programme et progression pédagogique
- [CDC-2.md](CDC-2.md) · 8.2 Programme et progression pédagogique → 16.2 Transport
- [CDC-3.md](CDC-3.md) · 16.3 Boutique et fournitures → 29.6 Cours et pédagogie
- [CDC-4.md](CDC-4.md) · 29.7 Portail, sécurité et NAXA SECURITY → 40.3 Contenu du livret
- [CDC-5.md](CDC-5.md) · 40.3 Contenu du livret → 47.5 LEARNING CONTINUITY — continuité pédagogique et rattrapa
- [CDC-6.md](CDC-6.md) · 47.5 LEARNING CONTINUITY — continuité pédagogique et rattrapa → 49.9 Critères de recette obligatoires
- [CDC-7.md](CDC-7.md) · 49.9 Critères de recette obligatoires → 53. CAMPUS237 BOOK EXCHANGE — EXTENSIONS COMMERCIALES ET SOLI

### [Prompt](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/docs/apps/campus237/PROMPT_MAITRE_UI_UX_ANDROID_CAMPUS237.md)

- [Prompt-1.md](Prompt-1.md) · PROMPT MAÎTRE DÉFINITIF — NAXA Edu ANDROID NATIF, REFONTE IMM → 63.2. Fin d'affectation d'un enseignant et retrait d'accès
- [Prompt-2.md](Prompt-2.md) · 63.2. Fin d'affectation d'un enseignant et retrait d'accès → 63.3. Direction UI/UX et recettes

L’index est une aide à la vérification, établie par rapprochement thématique. Les lignes longues sont abrégées avec lien vers la source. Les éléments de gouvernance, historiques, propositions et clauses composites exigent encore une revue individuelle. Le registre détaillé et la synthèse prévalent sur les pistes automatiques.
