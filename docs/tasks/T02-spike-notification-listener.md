# T02 (S) Emulator + NotificationListener captures SMS/fake notifications
Phase 0 · Deps: T01 · Uses: app/src/main/java/com/msgguard/model/Models.kt

## Why a spike
Assumption: a sideloaded app's NotificationListenerService on an emulator receives readable title/text (EXTRA_TITLE/TEXT/BIG_TEXT, MessagingStyle) from SMS, and we can enable it and feed messages with adb only, no GUI.

## Do
- `scripts/emulator.sh`: install system image (android-36 google_apis arm64), create AVD `msgguard`, boot headless, grant listener via `adb shell cmd notification allow_listener`
- `app/src/main/java/com/msgguard/listener/MessageListenerService.kt`: map StatusBarNotification -> IncomingMessage, log tag `MsgGuard` (source pkg + text length only in release; full text only in debug)
- `app/src/main/java/com/msgguard/listener/NotificationTextExtractor.kt`: title/text/bigText/MessagingStyle extraction
- `app/src/main/AndroidManifest.xml`: listener service with BIND_NOTIFICATION_LISTENER_SERVICE

## Done when
- `adb emu sms send 0912345678 "退稅通知 http://mof-gov.top"` -> logcat `MsgGuard` shows SMS package + text within 3s
- Findings record: SMS app package name, which extras carry the text, whether Android 13+ "restricted settings" blocks enabling listener for a sideloaded APK

## Findings
-
