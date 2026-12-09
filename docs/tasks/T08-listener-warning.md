# T08 Listener v2: app allowlist, dedupe, warning notification, debug fake-notification hook
Phase 1 · Deps: T02, T07 · Uses: app/src/main/java/com/msgguard/listener/*, app/src/main/java/com/msgguard/rules/Prefilter.kt, T02 Findings

## Goal
End-to-end rules-only protection: a scam message in an allowlisted app produces one warning notification.

## Do
- `app/src/main/java/com/msgguard/listener/AppAllowlist.kt`: LINE, SMS apps (from T02 Findings), Messenger, WhatsApp, Gmail, Outlook, Yahoo Mail; ignore own package
- `app/src/main/java/com/msgguard/listener/SeenCache.kt`: LRU 200 by message hash; `app/src/test/java/com/msgguard/listener/SeenCacheTest.kt`
- `app/src/main/java/com/msgguard/notify/WarningNotifier.kt`: high-importance channel, title "⚠️ 可能是詐騙訊息", source app + reason
- `app/src/main/java/com/msgguard/listener/MessageListenerService.kt`: allowlist -> dedupe -> prefilter -> notify; load bundled rules
- `app/src/debug/.../DebugFakeNotificationReceiver.kt` + debug manifest: adb broadcast with pkg/title/text feeds the same path
- Manifest: POST_NOTIFICATIONS

## Done when
- SeenCacheTest passes; on emulator (screencap saved): scam SMS -> 1 warning within 3s; fake LINE + fake Gmail scam -> warning; normal message -> none; same scam twice -> 1 warning

## Findings
-
