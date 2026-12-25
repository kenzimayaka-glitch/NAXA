# WideMeet — Preuves et limites

## Contrôles qui ont réussi

Les XML de [Actions 51727272849](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727272849) sont ventilés ci-dessous. Un résultat de test ne couvre que son assertion. Aucun cumul avec les campagnes antérieures.

– 🟢 `FoundationTest.payerAndTenantPolicy`  
– 🟢 `FoundationTest.meetingCountdownBoundaryAndPermission`  
– 🟢 `FoundationTest.supportFiltersCombineWithoutUnmaskingSubjects`  
– 🟢 `LiveSpeechPolicyTest.rateIsBounded`  
– 🟢 `LiveSpeechPolicyTest.acceptsOnlyCurrentTranslatedSpeech`  
– 🟢 `NoticeScopeComposeTest.localSearchIsAccentInsensitiveAndNeverMarksRead`  
– 🟢 `RoomReloadReferenceTest.acceptsSameRoomAtSameOrNewerRevision`  
– 🟢 `RoomReloadReferenceTest.rejectsOlderStateAndDifferentRoom`  

## Vérification du code Android

[Configuration du module](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/build.gradle.kts) · [Actions 51730635804](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51730635804) · Révision source `d9759dee8a705204e600d8228531b5f6f98b85b5`. L’existence d’un composant ne prouve ni son accessibilité depuis l’accueil ni son bon fonctionnement à distance.

- [ArchiveEvidence](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/ArchiveEvidence.kt) · `evidenceRows`, `ArchiveEvidence`, `tr`
- [ChatMediaPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/ChatMediaPanel.kt) · `boundedRead`, `chatMediaDigest`, `mediaItems`, `ChatAudio`, `clearPlayer`
- [CompanyFeed](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/CompanyFeed.kt) · `CompanyFeed`, `tr`, `req`, `load`, `loadComments`
- [ConnectSource](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/ConnectSource.kt) · `ConnectSource`, `tr`, `req`, `refresh`, `work`
- [ExternalInvite](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/ExternalInvite.kt) · `ExternalInvite`, `tr`, `req`, `refresh`, `work`
- [GroupChat](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/GroupChat.kt) · `groupRows`, `GroupChat`, `tr`, `request`, `req`
- [HelpCenter](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/HelpCenter.kt) · `HelpCenter`, `tr`, `go`
- [IdentityPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/IdentityPanel.kt) · `entries`, `IdentityPanel`, `tr`, `roleLabel`, `titleOf`
- [LanguageCenter](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/LanguageCenter.kt) · `LanguageChoice`, `LanguageCenter`, `tr`, `work`, `set`
- [LiveListening](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/LiveListening.kt) · `LiveListening`, `tr`, `stop`
- [LiveSpeechPolicy](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/LiveSpeechPolicy.kt) · `LiveSpeechWindow`, `liveSpeechWindow`, `liveListeningRate`
- [MainActivity](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/MainActivity.kt) · `searchKey`, `MainActivity`, `onCreate`, `WideMeetRoot`, `changeWorkspace`
- [MeetingClock](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/MeetingClock.kt) · `MeetingClockView`, `meetingClockView`
- [MeetingDeadlineCard](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/MeetingDeadlineCard.kt) · `MeetingDeadlineCard`, `tr`
- [MinutesPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/MinutesPanel.kt) · `minuteRows`, `MinutesPanel`, `tr`, `req`, `refresh`
- [MinutesPdf](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/MinutesPdf.kt) · `writeMinutesPdf`, `tr`, `date`
- [NativeMediaPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/NativeMediaPanel.kt) · `RemoteVideo`, `NativeMediaPanel`, `tr`, `captureParams`, `configureDefaults`
- [NoticeInbox](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/NoticeInbox.kt) · `NoticeInbox`, `ScopedNoticeInbox`, `NoticeInboxContent`, `tr`, `refresh`
- [PresentationDisplayCard](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/PresentationDisplayCard.kt) · `PresentationDisplayCard`, `tr`
- [ProfilePhoto](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/ProfilePhoto.kt) · `photoJpeg`, `ProfilePhoto`, `tr`, `load`
- [PushPreferences](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/PushPreferences.kt) · `prefs`, `scopeKey`, `permission`, `configured`, `channel`
- [RoomPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/RoomPanel.kt) · `RoomReloadReference`, `accepts`, `rows`, `RecordingAnnouncement`, `onStart`
- [SupportCenter](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/SupportCenter.kt) · `supportRows`, `SupportCenter`, `tr`, `req`, `refresh`
- [SupportFilters](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/SupportFilters.kt) · `supportMatches`
- [SupportMediaPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/SupportMediaPanel.kt) · `SupportRemoteScreen`, `SupportMediaPanel`, `tr`, `req`, `dispose`
- [SupportRecoveryReview](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/SupportRecoveryReview.kt) · `SupportRecoveryReview`, `tr`, `req`, `refresh`, `work`
- [TasksPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/TasksPanel.kt) · `taskRows`, `TasksPanel`, `tr`, `req`, `refresh`
- [TranscriptionPanel](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/TranscriptionPanel.kt) · `asrRows`, `stamp`, `TranscriptionPanel`, `tr`, `req`
- [WideMeetPhoto](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/WideMeetPhoto.kt) · `WideMeetPhoto`, `WideMeetSignInBackground`
- [WorkspaceCenters](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/WorkspaceCenters.kt) · `centerRows`, `chatJobTitle`, `ChatProfessionalProfile`, `tr`, `WorkspaceChat`
- [AuthGateway](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/auth/AuthGateway.kt) · `AuthRequestRejected`, `AuthGateway`, `hasRememberedSession`, `canRefresh`, `clearLocalSession`
- [BiometricUnlock](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/auth/BiometricUnlock.kt) · `BiometricUnlock`, `store`, `strongAvailable`, `Attempt`, `save`
- [ChangePassword](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/auth/ChangePassword.kt) · `ChangePassword`, `tr`
- [CommercialLegal](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/auth/CommercialLegal.kt) · `CommercialLegal`
- [LocalUnlock](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/auth/LocalUnlock.kt) · `LocalUnlock`, `key`, `encode`, `decode`, `mac`
- [RecoveryKey](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/auth/RecoveryKey.kt) · `ProtectSecretScreen`, `RecoveryEnrollment`, `tr`, `RecoveryForm`, `tr`
- [RoomGateway](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/auth/RoomGateway.kt) · `RoomGateway`, `endpoint`, `request`, `downloadRecording`, `downloadReport`
- [SessionPolicy](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/auth/SessionPolicy.kt) · `Workspace`, `Session`, `validSession`, `validLease`, `activeWorkspace`
- [SessionVault](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/auth/SessionVault.kt) · `SessionVault`, `save`, `loadRefreshToken`, `loadAccessToken`, `loadDeviceId`
- [SignIn](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/auth/SignIn.kt) · `SignIn`, `tr`
- [UnlockRemembered](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/auth/UnlockRemembered.kt) · `UnlockRemembered`, `tr`, `finishFailure`, `restore`, `onAuthenticationSucceeded`
- [VaultSession](https://github.com/kenzimayaka-glitch/NAXA/blob/d9759dee8a705204e600d8228531b5f6f98b85b5/integration/FAMILLE-NAXA/apps/android/widemeet/src/main/java/cm/naxa/widemeet/auth/VaultSession.kt) · `VaultSession`
