# T10 Floating bubble service
Phase 1 · Deps: T09 · Uses: app/src/main/java/com/msgguard/ui/PermissionStatus.kt · ⚠ wording of the persistent "protection on" notification

## Goal
iPhone-style translucent bubble over all apps: draggable, snaps to the nearest edge, fades when idle, grey when protection is off, tap opens the app.

## Do
- `app/src/main/java/com/msgguard/bubble/BubbleMath.kt`: pure snap-to-edge, clamp to screen, idle alpha; `app/src/test/java/com/msgguard/bubble/BubbleMathTest.kt`
- `app/src/main/java/com/msgguard/bubble/BubbleView.kt`: overlay view (TYPE_APPLICATION_OVERLAY), drag/tap handling, status color
- `app/src/main/java/com/msgguard/bubble/BubbleService.kt`: foreground service (specialUse type) + persistent notification; restarts status on listener changes
- `app/src/main/java/com/msgguard/bubble/BootReceiver.kt`: restart after reboot
- `app/src/main/AndroidManifest.xml`: overlay, foreground service, boot permissions

## Done when
- BubbleMathTest passes; on emulator (screencaps): drag via `adb shell input swipe` snaps to edge; alpha <= 0.5 after 3s idle; grey after `cmd notification disallow_listener`; tap opens app; bubble back after `adb reboot`

## Findings
-
