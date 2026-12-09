# T16 Signed release APK + zh-TW family install guide
Phase 3 · Deps: T14, T15 · Uses: app/build.gradle.kts, .gitignore · ⚠ where the keystore lives and how it is backed up

## Goal
A signed APK family members can install, plus a guide an elder's helper can follow in 10 minutes.

## Do
- `app/build.gradle.kts`: release signingConfig from `keystore.properties` (gitignored), R8 minify on
- `.gitignore`: keystore.properties
- `docs/install-guide.md`: zh-TW with steps: allow unknown sources, restricted settings, each permission, battery/autostart for Xiaomi/OPPO/vivo/Samsung, how to verify protection works

## Done when
- `./gradlew assembleRelease` succeeds; `apksigner verify` passes
- Release APK installed on emulator passes the T12 scam-SMS check

## Findings
-
