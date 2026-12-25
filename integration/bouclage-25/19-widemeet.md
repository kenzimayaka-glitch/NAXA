# 19 · WideMeet

25 décembre 2026 · 🟡 Technique · 🔴 Commercial

## Reprise du 25 décembre · contrôles complémentaires

[Source retenue d502346d](https://github.com/kenzimayaka-glitch/NAXA/commit/d502346ddcb59368e69020a6be7aee3e429c9ed6) · [Registre des preuves](REPRISE.md) · [Parcours restant à qualifier](#conditions-restant-à-remplir)

| Contrôle réussi | Source et tâche GitHub Actions | Limite de la preuve |
|---|---|---|
| 🟢 15 essais Android 15. Le retrait local du consentement s’applique hors ligne. Les sessions sont isolées et la salle est relue avant l’ouverture de la notification. | [3eb21d38](https://github.com/kenzimayaka-glitch/NAXA/commit/3eb21d38cbb8a38c92dc710bab2e530a097a23b5) · [Tâche 160028318695](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51764863720/job/160028318695) | Aucun message envoyé. Le dernier essai FCM du compte de service a échoué sur la permission d’envoi. |

Le résultat vaut pour le scénario et la révision cités. Les conditions commerciales restent ouvertes.

🟢 [WideMeet · assemblage Release complet](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51768025161/job/160038501487) · [Source de la PR](https://github.com/kenzimayaka-glitch/NAXA/commit/e937e585f5f29706dda96652fb766137af34c816). Après deux dépassements de délai sur l’analyse Kotlin, le réglage Lint 8.8.2 a permis de terminer lintVitalRelease et assembleRelease, notifications activées. Paquet contrôlé, non débogable et non signé, supprimé en fin de tâche. La réception FCM reste bloquée. Ce contrôle s’ajoute aux 15 tâches de la matrice Android.

🔴 [Contrôle de production](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51767000902/job/160035232636) · WM_PUSH_QUALIFIED absent. L’administrateur Firebase doit examiner le [refus FCM](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51761272626), puis constater une réception réelle et l’ouverture de la bonne salle avant de déclarer ce paramètre validé.

## Références de la campagne antérieure

Branche `work/widemeet` · [77df5aa0](https://github.com/kenzimayaka-glitch/NAXA/commit/77df5aa0616d263f12339a2a3d31d7eee1a62cd1) · [Contrôle commun](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51755718326)

## Acquis antérieurs conservés

Le rappel ouvre la salle attendue. Les références périmées sont écartées. Onglet Chat distinct et cible tactile contrôlée. 28 cas Android recensés, dont 27 exécutés et le scénario FCM réel ignoré.

[0f80de52 · 51743990240](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51743990240) · [42e97e5e · 51745991522](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51745991522)

## Contrôles ciblés

| Exigence | État | Résultat et environnement | Révision et preuve |
|---|:---:|---|---|
| Retour dans la salle | 🟢 | 3 contrôles Android 14. Reprise de la salle et isolement du contexte de session. Aucune livraison FCM déduite. | [b4b6a8aa](https://github.com/kenzimayaka-glitch/NAXA/commit/b4b6a8aa28d255f401356c9b715d50aed06f0d31) · [Actions 51752681006](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51752681006/job/159988986544) |
| Présence et messages | 🟢 | 4 contrôles Android 15 sur la présence et les accusés privés. Échanges simulés. | [b7880409](https://github.com/kenzimayaka-glitch/NAXA/commit/b7880409f847ee18f81bd77d6601ffa9bb9a8aae) · [Actions 51753790301](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51753790301/job/159992545919) |

### Inscription et messagerie Android sur la branche de qualification

🟢 [Jeton obtenu puis supprimé sous Android 13](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51757444240). Sur [l’APK précédent](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51756878367), l’accès réseau et l’installation Firebase étaient valides. Les trois appels de création et celui de suppression du jeton échouaient avec IllegalStateException. La [configuration Android](https://github.com/kenzimayaka-glitch/NAXA/commit/1c3efd285cb1a423aa5380d5b153e479f5ff818c) conserve les API de jeton attendues par le serveur et maintient l’initialisation automatique désactivée. La [reprise applicative](https://github.com/kenzimayaka-glitch/NAXA/commit/397072716e7d98145fb7c82d17ded876ee2668ed) limite les réessais aux erreurs temporaires de demande du jeton. Elle ne répète pas l’envoi. [Obtention et suppression réelles via le code de l’application](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51759167616).

🔴 [Délégation Google et compilation validées](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51759182885/job/160015205068). [Contrôle des permissions FCM](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51761272626) avant compilation sur e013df85. Le workflow Jobly obtient une autorisation temporaire sans clé JSON grâce à WM_WORKLOAD_IDENTITY_PROVIDER et WM_SERVICE_ACCOUNT. La validation à blanc de FCM indique HTTP 403, IAM_PERMISSION_DENIED et FCM_MISSING_SEND_PERMISSION. Le rôle personnalisé WideMeet FCM Jobly doit accorder cloudmessaging.messages.create au compte de service wm-jobly-fcm du projet naxameet. L’accès au pool est déjà fonctionnel. Aucun message envoyé. La réception sur l’émulateur reste à prouver.

## Conditions restant à remplir

| État | Prochain contrôle | Responsable et dépendance |
|:---:|---|---|
| 🟡 | Achever WM09, appels, partage, reprise et consentement audio | Équipe produit et recette · candidat intégré et données de test |
| 🟡 | Contrôler la traduction, la transcription, le PDF et la restauration | Équipe produit et recette · candidat intégré et données de test |
| 🔴 | Attribuer le rôle d’envoi FCM, prouver la réception FCM par le service Android puis vérifier l’ouverture de la salle attendue | Référent Visioconférence et exploitation · accès, matériel ou visa requis |

Vérifier les parcours modifiés avec les références visuelles, les langues attendues, les deux thèmes, les grands caractères, le lecteur d’écran et le retour natif selon la plateforme.

La distribution exige une version identifiée, la preuve de son origine, la mise à niveau ou le retour arrière et la conservation des données. Aucun accord de publication n’est déduit de ce document.

[Registre des 25 périmètres](README.md) · [Révisions de la reprise](reprise.json) · [Révisions antérieures](revisions.json)
