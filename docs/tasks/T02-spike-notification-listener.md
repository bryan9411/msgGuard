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
- Assumption holds: sideloaded listener on android-36 google_apis arm64 emulator gets readable SMS text; enable + feed entirely via adb (`cmd notification allow_listener`, `adb emu sms send`). `scripts/emulator.sh` does setup/boot/install
- SMS app package: `com.google.android.apps.messaging` (Google Messages, default SMS role holder); notification channel `bugle_default_channel`, category `msg`, tag `...:incoming_message:<n>`
- Extras: template `MessagingStyle`; `android.title` = sender number, `android.text` = latest message, `android.messages` = whole conversation history (Parcelable[] of Bundles, key `text`). Extractor therefore takes only the LAST MessagingStyle message, else bigText, else text
- Messages posts each SMS notification twice (update) and also posts "Messages is doing work in the background" / "restoring backed up..." status notifications -> T08 must dedupe by hash and skip non-`msg` / ongoing notifications
- Latency: listener logs within ~10 ms of the notification being posted, but end-to-end `adb emu sms send` -> log was 1.6–8.6 s (5 runs; 3.8 s typical). The delay is emulator telephony (~5.5 s to dispatch to Messages, phone process restarted twice) + Messages (~3 s); not our code. "Within 3s" is not reliably met on the emulator; recheck on a real phone in T08
- Restricted settings: not triggered here because `adb install` gives `packageSource=1` (OTHER). Android 13+ applies it only to apps installed from a downloaded/local file (browser, file manager) -> family sideload WILL hit it; T09 must show the "App info -> ⋮ -> Allow restricted settings" hint before the notification-access step
- Host setup gotcha: Homebrew `avdmanager` ignores ANDROID_HOME and cannot see SDK images; script installs and prefers `$SDK/cmdline-tools/latest`
