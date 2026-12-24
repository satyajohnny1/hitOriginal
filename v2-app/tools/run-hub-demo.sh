#!/usr/bin/env bash
# Builds the standalone Data Hub demo (no Unity needed) and runs it on a connected phone or the Pixel_7 emulator.
#   tools/run-hub-demo.sh            # use the connected device; if none, boot the Pixel_7 emulator
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
ADB="$ANDROID_HOME/platform-tools/adb"
"$ROOT/android-core/gradlew" --offline -p "$ROOT/android-plugin" :hub-app:assembleDebug -q 2>/dev/null || "$ROOT/android-core/gradlew" -p "$ROOT/android-plugin" :hub-app:assembleDebug -q
if ! "$ADB" devices | grep -q "device$"; then
  echo "No device connected: starting the Pixel_7 emulator (first boot takes ~1 minute)"
  nohup "$ANDROID_HOME/emulator/emulator" -avd Pixel_7 -no-snapshot >/dev/null 2>&1 &
  "$ADB" wait-for-device; until [ "$("$ADB" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ]; do sleep 2; done
fi
"$ADB" install -r "$ROOT/android-plugin/hub-app/build/outputs/apk/debug/hub-app-debug.apk"
"$ADB" shell am start -n com.hitandfut.producer.hubdemo/.DemoLauncherActivity
echo "Data Hub demo started (landscape). Demo data: a studio at game day ~150 with films in every state."
