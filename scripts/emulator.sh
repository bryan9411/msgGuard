#!/usr/bin/env bash
# Headless emulator for Msg Guard.
# Usage: scripts/emulator.sh [setup|boot|install|all]   (default: all)
#   setup   install emulator + system image, create AVD "msgguard"
#   boot    start the AVD headless and wait for boot
#   install build + install debug APK, grant notification listener
set -euo pipefail

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}"
IMAGE="system-images;android-36;google_apis;arm64-v8a"
AVD="msgguard"
PKG="com.msgguard"
LISTENER="$PKG/$PKG.listener.MessageListenerService"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"

ADB="$SDK/platform-tools/adb"
EMULATOR="$SDK/emulator/emulator"
# Prefer the SDK's own cmdline-tools: Homebrew's avdmanager uses its install dir as SDK root
# and cannot see system images under $SDK.
tool() { [ -x "$SDK/cmdline-tools/latest/bin/$1" ] && echo "$SDK/cmdline-tools/latest/bin/$1" || command -v "$1"; }
SDKMANAGER="$(tool sdkmanager)"
AVDMANAGER="$(tool avdmanager)"

setup() {
  yes | "$SDKMANAGER" --sdk_root="$SDK" --licenses >/dev/null || true
  "$SDKMANAGER" --sdk_root="$SDK" "emulator" "platform-tools" "$IMAGE"
  if ! ANDROID_SDK_ROOT="$SDK" "$AVDMANAGER" list avd -c | grep -qx "$AVD"; then
    echo no | ANDROID_SDK_ROOT="$SDK" "$AVDMANAGER" create avd -n "$AVD" -k "$IMAGE" -d pixel_6
  fi
}

boot() {
  if "$ADB" devices | grep -q '^emulator-'; then
    echo "emulator already running"
  else
    ANDROID_SDK_ROOT="$SDK" nohup "$EMULATOR" -avd "$AVD" -no-window -no-audio -no-boot-anim \
      -no-snapshot-save >"${TMPDIR:-/tmp}/msgguard-emulator.log" 2>&1 &
  fi
  "$ADB" wait-for-device
  until [ "$("$ADB" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ]; do sleep 2; done
  echo "booted"
}

install() {
  (cd "$ROOT" && ./gradlew -q :app:assembleDebug)
  "$ADB" install -r "$ROOT/app/build/outputs/apk/debug/app-debug.apk"
  "$ADB" shell cmd notification allow_listener "$LISTENER"
  "$ADB" shell cmd notification list_listeners 2>/dev/null | grep -i msgguard || true
}

case "${1:-all}" in
  setup) setup ;;
  boot) boot ;;
  install) install ;;
  all) setup; boot; install ;;
  *) echo "usage: $0 [setup|boot|install|all]" >&2; exit 2 ;;
esac
