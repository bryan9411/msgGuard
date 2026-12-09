# T14 Home screen + bubble badge
Phase 3 · Deps: T10, T13 · Uses: app/src/main/java/com/msgguard/alerts/AlertStore.kt, app/src/main/java/com/msgguard/bubble/BubbleView.kt, app/src/main/java/com/msgguard/ui/PermissionStatus.kt

## Goal
Opening the app shows protection status and today's warnings; the bubble shows today's count.

## Do
- `app/src/main/java/com/msgguard/ui/HomeScreen.kt`: big status ("保護中" / what is missing), list rows: app name, time, level, reason, domain; empty state
- `app/src/main/java/com/msgguard/MainActivity.kt`: Home when setup complete
- `app/src/main/java/com/msgguard/bubble/BubbleView.kt`: red badge with count from AlertStore, hidden at 0

## Done when
- Emulator: after 2 different scam messages, Home lists 2 rows and bubble shows "2" (screencaps); after changing emulator date to next day both reset

## Findings
-
