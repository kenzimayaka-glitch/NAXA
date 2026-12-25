# Vigil by Naxa — Preuves et limites

## Contrôles qui ont réussi

Les XML de [Actions 51727266124](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727266124) sont ventilés ci-dessous. Un résultat de test ne couvre que son assertion. Aucun cumul avec les campagnes antérieures.

– 🟢 `SecurityDomainTest.deviceHealth`  
– 🟢 `SecurityDomainTest.fireAlarm`  
– 🟢 `SecurityDomainTest.maintenance`  
– 🟢 `SecurityDomainTest.siteEligibility`  
– 🟢 `SecurityDomainTest.delegation`  
– 🟢 `SecurityDomainTest.attendance`  
– 🟢 `SecurityIncidentTimelineTest.unknownStateDoesNotClaimProgressOrClosure`  
– 🟢 `SecurityIncidentTimelineTest.ordersActualNotesAcrossOffsetsAndIsolatesIncident`  
– 🟢 `SecurityIncidentTimelineTest.keepsUndatedNotesWithoutInventingATimeAndFiltersBlankNotes`  
– 🟢 `SecurityNativeContractTest.paymentAndMedia`  
– 🟢 `SecurityNativeContractTest.scopeAndExpiry`  
– 🟢 `SecurityNativeContractTest.persistentPayloads`  
– 🟢 `SecurityModuleRulesTest.deniesMediaWithoutConsent`  
– 🟢 `SecurityModuleRulesTest.coversAllPreviouslyRedModules`  
– 🟢 `SecurityModuleRulesTest.samplesAndUnexpectedPrivileges`  
– 🟢 `SecurityModuleRulesTest.deniesNegativePayment`  
– 🟢 `SecurityNativeFieldTest.maintenanceReviewDistinct`  
– 🟢 `SecurityNativeFieldTest.presenceReportReusedOnlyOnExistingScreens`  
– 🟢 `SecurityNativeFieldTest.patrolRequiresAssignedActor`  
– 🟢 `SecurityNativeFieldTest.attendanceAndSafetyNeverSelfReviewed`  
– 🟢 `SecurityPatrolReadbackTest.assignedAgentCanStartThenSubmitButCannotReview`  
– 🟢 `SecurityPatrolReadbackTest.administrativeClosureRequiresExactReviewer`  
– 🟢 `SecurityPatrolReadbackTest.wrongTargetOrStaleStateNeverConfirms`  
– 🟢 `Bulk5DeviceTest.capabilitiesSurviveRotation`  

## Vérification du code Android

[Configuration du module](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/build.gradle.kts) · [Actions 51730643782](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51730643782) · Révision source `0180744f020d1e7de630bae8c4386105f7c92e7c`. L’existence d’un composant ne prouve ni son accessibilité depuis l’accueil ni son bon fonctionnement à distance.

- [MainActivity](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/MainActivity.kt) · `searchKey`, `MainActivity`, `onCreate`, `SecurityNavigation`, `updateSearch`
- [OfflineQueue](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/OfflineQueue.kt) · `OfflineEvent`, `OfflineEventDao`, `enqueue`, `queued`, `updateState`
- [SecurityActivityInbox](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityActivityInbox.kt) · `SecurityActivityInbox`, `run`, `preference`
- [SecurityAttendanceCapture](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityAttendanceCapture.kt) · `securityFreshLocation`, `onLocationChanged`, `onProviderEnabled`, `onProviderDisabled`, `onStatusChanged`
- [SecurityBusinessFields](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityBusinessFields.kt) · Déclarations de données ou de configuration
- [SecurityBusinessPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityBusinessPanel.kt) · `SecurityBusinessPanel`
- [SecurityDomain](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityDomain.kt) · `SecurityDomain`, `quote`, `fresh`, `alarm`, `position`
- [SecurityHardwarePrimitives](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityHardwarePrimitives.kt) · `securityTemporaryQrBitmap`, `securityUsableGps`, `securityReadEvidence`, `securityEvidenceDigest`
- [SecurityHelp](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityHelp.kt) · `SecurityHelp`
- [SecurityIncidentDrafts](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityIncidentDrafts.kt) · `SecurityIncidentDraft`, `SecurityIncidentDrafts`, `get`, `update`, `remove`
- [SecurityIncidentNotesTimeline](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityIncidentNotesTimeline.kt) · `SecurityIncidentNotesTimeline`
- [SecurityIncidentRead](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityIncidentRead.kt) · `SecurityIncidentRead`, `securityReadIncidentSnapshot`, `JSONObject`
- [SecurityIncidentTimeline](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityIncidentTimeline.kt) · `SecurityIncidentNote`, `String`, `SecurityIncidentNote`, `securityIncidentTimeline`, `securityIncidentStateLabel`
- [SecurityLocalAccessPin](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityLocalAccessPin.kt) · `LocalAccessPinGatePolicy`, `requiresUnlock`, `LocalAccessPinPolicy`, `isValid`, `lockoutDurationMillis`
- [SecurityModulePanel](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityModulePanel.kt) · `SecurityModulePanel`, `choices`
- [SecurityModuleRules](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityModuleRules.kt) · `SecurityModule`, `SecurityModuleRules`, `evaluate`, `clean`, `ref`
- [SecurityNativeAlarm](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeAlarm.kt) · `SecurityNativeAlarm`, `act`
- [SecurityNativeApi](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeApi.kt) · `SecurityNativeSite`, `SecurityNativeSession`, `SecurityNativeContract`, `payload`, `s`
- [SecurityNativeAudit](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeAudit.kt) · `SecurityNativeAudit`, `load`, `quote`, `retention`
- [SecurityNativeBilling](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeBilling.kt) · `SecurityNativeBilling`, `load`, `allocate`
- [SecurityNativeCaseReport](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeCaseReport.kt) · `securityReportCsv`, `quote`, `add`, `SecurityNativeCaseReport`, `editNote`
- [SecurityNativeCatalog](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeCatalog.kt) · `SecurityNativeCatalog`, `act`, `load`
- [SecurityNativeControl](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeControl.kt) · `SecurityNativeControl`, `run`
- [SecurityNativeEvidenceInventory](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeEvidenceInventory.kt) · `SecurityNativeEvidenceInventory`, `upload`, `download`, `run`
- [SecurityNativeEvidencePolicy](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeEvidencePolicy.kt) · `SecurityNativeEvidencePolicy`, `run`
- [SecurityNativeEvidenceShare](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeEvidenceShare.kt) · `SecurityNativeEvidenceShare`, `run`, `download`
- [SecurityNativeField](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeField.kt) · `patrolReadbackMatches`, `FieldChoice`, `nativeFieldChoices`, `SecurityNativeField`, `perform`
- [SecurityNativeMedia](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeMedia.kt) · `SecurityMediaPlayback`, `validSecurityMediaUrl`, `SecurityNativeMedia`, `load`, `open`
- [SecurityNativePresence](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativePresence.kt) · `securityNativePresenceSupported`, `securityNativePresenceCsv`, `quote`, `SecurityNativePresence`, `export`
- [SecurityNativePresenceExceptions](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativePresenceExceptions.kt) · `SecurityNativePresenceExceptions`, `run`, `overtime`
- [SecurityNativePresenceQr](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativePresenceQr.kt) · `QrPending`, `SecurityNativePresenceQr`, `run`
- [SecurityNativeProvision](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeProvision.kt) · `SecurityNativeProvision`, `load`, `act`
- [SecurityNativeSupportAttachments](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeSupportAttachments.kt) · `SecurityNativeSupportAttachments`, `run`
- [SecurityNativeSupportRoster](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeSupportRoster.kt) · `SecurityNativeSupportRoster`, `run`
- [SecurityNativeTracker](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeTracker.kt) · `SecurityNativeTracker`, `run`
- [SecurityNativeVisitorLifecycle](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeVisitorLifecycle.kt) · `SecurityNativeVisitorLifecycle`, `run`
- [SecurityNativeVisitorPass](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeVisitorPass.kt) · `securityPassToken`, `PassPending`, `SecurityNativeVisitorPass`, `act`
- [SecurityNativeWorkspace](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityNativeWorkspace.kt) · `SecurityNativeState`, `reset`, `select`, `SecurityNativeWorkspace`, `SecurityNativeSessionPanel`
- [SecurityOperationalPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityOperationalPanel.kt) · `SecurityOperationalPanel`
- [SecurityScreens](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecurityScreens.kt) · `SecurityScreen`
- [SecuritySessionVault](https://github.com/kenzimayaka-glitch/NAXA/blob/0180744f020d1e7de630bae8c4386105f7c92e7c/integration/FAMILLE-NAXA/apps/android/naxa-security/src/main/java/cm/naxa/naxasecurity/SecuritySessionVault.kt) · `SecuritySessionVault`, `key`, `save`, `refreshToken`, `clear`
