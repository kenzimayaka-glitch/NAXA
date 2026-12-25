# COTIZ — Preuves et limites

## Contrôles qui ont réussi

Les XML de [Actions 51727269421](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727269421) sont ventilés ci-dessous. Un résultat de test ne couvre que son assertion. Aucun cumul avec les campagnes antérieures.

– 🟢 `PinInputTest.respectsConfiguredMinimumAndUpperBound`  
– 🟢 `PinInputTest.invalidConfigurationBlocksEnrollment`  
– 🟢 `PinInputTest.invalidPasteLeavesPreviousInputIntact`  
– 🟢 `PinInputTest.preservesLeadingZerosAndAllowsDeletion`  
– 🟢 `Bulk5AuthTest.serviceGatesAndRecovery`  

## Vérification du code Android

[Configuration du module](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/build.gradle.kts) · [Actions 51730638990](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51730638990) · Révision source `24465389b432a9139dcdd7a8da5b9d3149486817`. L’existence d’un composant ne prouve ni son accessibilité depuis l’accueil ni son bon fonctionnement à distance.

- [B3Pages](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/B3Pages.kt) · `B3Option`, `B3Field`, `B3Action`, `B3Page`, `rows`
- [CotizApi](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/CotizApi.kt) · `CotizConflict`, `CotizApi`, `call`
- [CotizShell](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/CotizShell.kt) · `cotizTabs`, `CotizShell`, `title`, `CotizTabIcon`, `pt`
- [DraftDiscardDialog](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/DraftDiscardDialog.kt) · `DraftDiscardDialog`, `DraftQueueNotice`
- [DraftPolicy](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/DraftPolicy.kt) · `DraftPolicy`, `accepts`
- [DraftReplaySummary](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/DraftReplaySummary.kt) · `draftReplaySummary`
- [DraftSync](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/DraftSync.kt) · `DraftSync`, `close`, `allowed`, `enqueue`, `pending`
- [ExtraPages](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/ExtraPages.kt) · `arr`, `hex`, `ExtraPages`, `t`, `reload`
- [Finance](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/Finance.kt) · `financeLabel`, `CotizSmsChoice`, `FinanceWorkspace`, `t`, `selectSms`
- [FinanceImports](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/FinanceImports.kt) · `FinanceImports`, `Target`, `begin`, `current`, `invalidate`
- [GroupForm](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/GroupForm.kt) · `GroupForm`, `submit`, `GroupReview`, `GroupMemberActions`
- [InvitationLinks](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/InvitationLinks.kt) · `InvitationLinks`, `t`, `token`, `reload`
- [LocalSecurity](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/LocalSecurity.kt) · `LocalSecurity`, `grant`, `key`, `verifier`, `enrolled`
- [MainActivity](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/MainActivity.kt) · `MainActivity`, `onCreate`, `Cotiz`, `tr`, `run`
- [NativeKycEditor](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/NativeKycEditor.kt) · `NativeKycEditor`, `t`, `closePreview`, `renderPage`, `view`
- [OfflineQueue](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/OfflineQueue.kt) · `OfflineEvent`, `OfflineEventDao`, `enqueue`, `queued`, `updateState`
- [PinInput](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/PinInput.kt) · `validDigits`, `acceptPinEdit`, `canEnrollPin`
- [ReceiptPdf](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/ReceiptPdf.kt) · `cotizReceiptLines`, `writeCotizReceiptStream`, `writeCotizReceipt`
- [ScopedDraftVault](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/ScopedDraftVault.kt) · `ScopedDraftVault`, `key`, `scope`, `save`, `load`
- [ScopedOutbox](https://github.com/kenzimayaka-glitch/NAXA/blob/24465389b432a9139dcdd7a8da5b9d3149486817/integration/FAMILLE-NAXA/apps/android/cotiz/src/main/java/cm/naxa/cotiz/ScopedOutbox.kt) · `ScopedEvent`, `ScopedOutboxDao`, `enqueue`, `pending`, `discard`
