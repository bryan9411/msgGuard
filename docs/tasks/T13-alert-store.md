# T13 AlertRecord on-device store, cleared at midnight
Phase 3 · Deps: T12 · Uses: app/src/main/java/com/msgguard/model/Models.kt, app/src/main/java/com/msgguard/pipeline/ScanPipeline.kt

## Goal
Keep today's warnings on the phone only, without any message text.

## Do
- `app/src/main/java/com/msgguard/alerts/AlertStore.kt`: JSON file in filesDir, injected clock, drops records not from today on every read/write, exposes StateFlow<List<AlertRecord>>
- `app/src/main/java/com/msgguard/pipeline/ScanPipeline.kt`: save an AlertRecord whenever a warning is shown
- `app/src/test/java/com/msgguard/alerts/AlertStoreTest.kt`

## Done when
- AlertStoreTest: add/read works; after clock moves to next day list is empty; stored JSON contains no message text field
- ScanPipelineTest still passes

## Findings
-
