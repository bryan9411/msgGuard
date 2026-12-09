# T09 Setup screen: notification access, notification + overlay permission, battery exemption
Phase 1 · Deps: T08 · Uses: app/src/main/java/com/msgguard/MainActivity.kt, T02 Findings (restricted settings)

## Goal
An elderly user can grant every permission by following big, numbered steps, and sees which ones are done.

## Do
- `app/src/main/java/com/msgguard/ui/PermissionStatus.kt`: listener enabled, POST_NOTIFICATIONS, canDrawOverlays, ignoring battery optimizations
- `app/src/main/java/com/msgguard/ui/SetupScreen.kt`: one row per step, text >= 20sp, ✅/button opening the exact settings page; restricted-settings hint if T02 found it needed
- `app/src/main/java/com/msgguard/MainActivity.kt`: show Setup while any step is missing
- `app/src/main/res/values/strings.xml`: zh-TW copy

## Done when
- On fresh emulator install each button opens the right settings page; after granting via adb all 4 rows show ✅ (screencap)
- `./gradlew lint` passes

## Findings
-
