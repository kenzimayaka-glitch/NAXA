# NAXA Edu — Preuves et limites

## Contrôles qui ont réussi

Les XML de [Actions 51727263284](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51727263284) sont ventilés ci-dessous. Un résultat de test ne couvre que son assertion. Aucun cumul avec les campagnes antérieures.

– 🟢 `BookNativePolicyTest.rejectsInvalid`  
– 🟢 `BookNativePolicyTest.fourModes`  
– 🟢 `PhysicalLibraryReservationTest.foreignSchoolAndRoleDenied`  
– 🟢 `PhysicalLibraryReservationTest.positionCountsOnlyLiveEntriesAndIsNotAnAllocation`  
– 🟢 `PhysicalLibraryReservationTest.duplicateStudentAndInvalidQueueDenied`  
– 🟢 `CampusPhysicalLibraryFlowTest.matchingReadbackConfirms`  
– 🟢 `CampusPhysicalLibraryFlowTest.changedSessionCannotConfirmAfterWrite`  
– 🟢 `CampusPhysicalLibraryFlowTest.absentOrForeignReadbackNeverConfirms`  
– 🟢 `NativeOnlineBusinessTest.wrongAckAndRevokedSessionNeverConfirm`  
– 🟢 `NativeOnlineBusinessTest.campusTwoActionsOnline`  
– 🟢 `NativeOnlineBusinessTest.wrongScopeDuplicateAndForeignActionDenied`  
– 🟢 `NativeOnlineBusinessTest.hotelThreeActionsOnline` · Socle DUO, scénario hôtel exclu des acquis scolaires.  
– 🟢 `NativeOnlineBusinessTest.networkFailureAndReviewAreNotSuccess`  
– 🟢 `NativeP04StatusTest.scopedStatusAndRevocation`  
– 🟢 `ScopedOutboxPolicyTest.crossScopeFails`  
– 🟢 `ScopedOutboxPolicyTest.exactReceiptMatches`  
– 🟢 `ScopedOutboxPolicyTest.wrongEventActionOrStateFails`  
– 🟢 `ScopedOutboxPolicyTest.actionAllowlistExcludesPausedProduct`  
– 🟢 `ScopedOutboxPolicyTest.malformedIdentifiersRejected`  
– 🟢 `BookNativeUiInstrumentedTest.bookDetailsFiltersAndSessionRevocation`  

## Vérification du code Android

[Configuration du module](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/apps/android/campus237/build.gradle.kts) · [Actions 51730633636](https://github.com/kenzimayaka-glitch/NAXA/actions/runs/51730633636) · Révision source `55a9a689929493350e081732d1d8a53bfddc9d7b`. L’existence d’un composant ne prouve ni son accessibilité depuis l’accueil ni son bon fonctionnement à distance.

- [BookDraftVault](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/apps/android/campus237/src/main/java/cm/naxa/campus237/BookDraftVault.kt) · `BookDraftVault`, `key`, `binding`, `normalize`, `save`
- [BookExchangeHttpsHost](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/apps/android/campus237/src/main/java/cm/naxa/campus237/BookExchangeHttpsHost.kt) · `interface`, `accessToken`, `BookExchangeHttpsHost`, `bookRequest`, `allowed`
- [BookExchangeNativeExtras](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/apps/android/campus237/src/main/java/cm/naxa/campus237/BookExchangeNativeExtras.kt) · `bookRows`, `bookArgs`, `pngFor`, `encode`, `BookNativePhotoImage`
- [BookExchangeNativeHost](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/apps/android/campus237/src/main/java/cm/naxa/campus237/BookExchangeNativeHost.kt) · `BookExchangeNativeHost`, `bookRequest`, `BookNativePolicy`, `reference`, `canDraft`
- [BookExchangeNativeScreen](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/apps/android/campus237/src/main/java/cm/naxa/campus237/BookExchangeNativeScreen.kt) · `JSONObject`, `JSONObject`, `BookExchangeNativeScreen`, `t`, `BookNativeContent`
- [BookItemCondition](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/apps/android/campus237/src/main/java/cm/naxa/campus237/BookItemCondition.kt) · `BookItemCondition`, `json`, `from`, `bookConditionLabel`, `BookNativeChoice`
- [BookNativeLabels](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/apps/android/campus237/src/main/java/cm/naxa/campus237/BookNativeLabels.kt) · `bookText`, `bookLabel`
- [BookNativeModeration](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/apps/android/campus237/src/main/java/cm/naxa/campus237/BookNativeModeration.kt) · `BookNativeModeration`, `t`, `live`, `call`, `reload`
- [CampusPhysicalLibraryScreen](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/apps/android/campus237/src/main/java/cm/naxa/campus237/CampusPhysicalLibraryScreen.kt) · `CampusLibraryHostProvider`, `campusLibraryHost`, `CampusLibraryHost`, `load`, `submit`
- [CampusVisualSystem](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/apps/android/campus237/src/main/java/cm/naxa/campus237/CampusVisualSystem.kt) · `CampusTheme`, `CampusHeading`, `CampusSection`, `CampusDestination`, `CampusStatus`
- [MainActivity](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/apps/android/campus237/src/main/java/cm/naxa/campus237/MainActivity.kt) · `MainActivity`, `demoOutbox`, `onCreate`
- [OfflineQueue](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/apps/android/campus237/src/main/java/cm/naxa/campus237/OfflineQueue.kt) · `OfflineEvent`, `OfflineEventDao`, `enqueue`, `queued`, `updateState`
- [PhysicalLibraryReservation](https://github.com/kenzimayaka-glitch/NAXA/blob/55a9a689929493350e081732d1d8a53bfddc9d7b/integration/FAMILLE-NAXA/apps/android/campus237/src/main/java/cm/naxa/campus237/PhysicalLibraryReservation.kt) · `PhysicalLibraryReservation`, `Title`, `Pupil`, `Actor`, `Entry`
