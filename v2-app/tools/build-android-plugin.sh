#!/usr/bin/env bash
# Builds what Unity needs from the Kotlin core:
#   1. android-plugin AAR (engine + bridge + placeholder native screen + game content)   -> unity package Plugins/Android/
#   2. kotlin-stdlib + annotations jars the AAR depends on                              -> unity package Plugins/Android/
#   3. desktop core (bridge:installDist) used by the Unity Editor "EditorProcessBridge"  -> android-core/bridge/build/install
# Needs JDK 17+ and the Android SDK (ANDROID_HOME, default ~/Library/Android/sdk). Uses the Gradle cache offline when possible.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
export ANDROID_HOME="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
GRADLE="$ROOT/android-core/gradlew"
OUT="$ROOT/unity-packages/com.hitandfut.core/Plugins/Android"
run() { "$GRADLE" --offline "$@" 2>/dev/null || { echo "(offline failed, retrying online)"; "$GRADLE" "$@"; }; }

echo "== desktop core (Editor play mode)"; run -p "$ROOT/android-core" :bridge:installDist -q
echo "== Android plugin AAR + Compose Data Hub AAR"; run -p "$ROOT/android-plugin" :plugin:assembleRelease :hub:assembleRelease -q
mkdir -p "$OUT"
cp "$ROOT/android-plugin/plugin/build/outputs/aar/plugin-release.aar" "$OUT/hitandfut-plugin.aar"
cp "$ROOT/android-plugin/hub/build/outputs/aar/hub-release.aar" "$OUT/hitandfut-datahub.aar"

echo "== Kotlin runtime jars for the AAR"
CACHE="$HOME/.gradle/caches/modules-2/files-2.1"
STDLIB="$(find "$CACHE/org.jetbrains.kotlin/kotlin-stdlib/2.0.21" -name 'kotlin-stdlib-2.0.21.jar' | head -1)"
ANNOT="$(find "$CACHE/org.jetbrains/annotations/13.0" -name 'annotations-13.0.jar' | head -1)"
[ -f "$STDLIB" ] && cp "$STDLIB" "$OUT/" || echo "!! kotlin-stdlib-2.0.21.jar not found in the Gradle cache; add it to $OUT manually"
[ -f "$ANNOT" ] && cp "$ANNOT" "$OUT/" || echo "!! annotations-13.0.jar not found; add it to $OUT manually"
ls -la "$OUT"
echo "Done. In Unity: Window > Package Manager is not needed; the package picks these files up from Plugins/Android."
