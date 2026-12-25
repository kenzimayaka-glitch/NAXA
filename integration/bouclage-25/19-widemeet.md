# 19 · WideMeet

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

Branche `work/widemeet` · [77df5aa0](https://github.com/kenzimayaka-glitch/NAXA/commit/77df5aa0616d263f12339a2a3d31d7eee1a62cd1) · [Contrôle commun](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326)

## Acquis antérieurs conservés

Le rappel ouvre la salle attendue. Les références périmées sont écartées. Onglet Chat distinct et cible tactile contrôlée. 28 cas Android recensés, dont 27 exécutés et le scénario FCM réel ignoré.

[0f80de52 · 51743990240](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51743990240) · [42e97e5e · 51745991522](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51745991522)

## Contrôles ciblés

| Exigence | État | Résultat et environnement | Révision et preuve |
|---|:---:|---|---|
| Retour dans la salle | 🟢 | 3 contrôles Android 14. Reprise de la salle et isolement du contexte de session. Aucune livraison FCM déduite. | [b4b6a8aa](https://github.com/kenzimayaka-glitch/NAXA/commit/b4b6a8aa28d255f401356c9b715d50aed06f0d31) · [Actions 51752681006](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51752681006/job/159988986544) |
| Présence et messages | 🟢 | 4 contrôles Android 15 sur la présence et les accusés privés. Échanges simulés. | [b7880409](https://github.com/kenzimayaka-glitch/NAXA/commit/b7880409f847ee18f81bd77d6601ffa9bb9a8aae) · [Actions 51753790301](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753790301/job/159992545919) |

🔴 [Dernier essai FCM connu avant la passe](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51752567547/job/159988625979) sur 9df53c6b. L’enregistrement a échoué avec AUTHENTICATION_FAILED. Aucune nouvelle émission réelle.

## Conditions restant à remplir

| État | Prochain contrôle | Responsable et dépendance |
|:---:|---|---|
| 🟡 | Achever WM09, appels, partage, reprise et consentement audio | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Contrôler la traduction, la transcription, le PDF et la restauration | Équipe produit et recette · candidat intégré et données de test |
| 🔴 | Après correction de l’enregistrement Firebase, prouver la réception FCM par le service Android et l’ouverture de la salle attendue | Référent Visioconférence et exploitation · accès, matériel ou visa requis |

Vérifier les parcours modifiés avec les références visuelles, les langues attendues, les deux thèmes, les grands caractères, le lecteur d’écran et le retour natif selon la plateforme.

La distribution exige une version identifiée, la preuve de son origine, la mise à niveau ou le retour arrière et la conservation des données. Aucun accord de publication n’est déduit de ce document.

[Registre des 25 périmètres](README.md) · [Révisions exactes](revisions.json)
