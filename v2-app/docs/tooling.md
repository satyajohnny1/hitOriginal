# Tooling (verified on the owner's Mac, 2026-12-24)

| Tool | Version | Source | Notes |
|---|---|---|---|
| JDK | 21 | installed | |
| Gradle | 8.14.6 | cached in `~/.gradle/wrapper/dists` | wrapper pinned to the same version; run with `--offline` |
| Kotlin | 2.2.21 (Gradle plugin, via buildscript classpath) | cached | The plugin *marker* is not cached, so `build.gradle.kts` loads the plugin artifact via `buildscript` |
| JUnit | 5.11.3 (+ platform-launcher 1.11.3) | cached | |
| Python | 3.9+ | installed | extractor, wireframes |
| Chrome | installed | | wireframe PNGs |
| Android Studio + SDK | installed | | needed for AGP/Room modules (P3 data, P11) |
| Unity | **not installed** | owner action | needed from P5 |
| Git LFS | **not installed** | needs owner OK | `.gitattributes` rules are added after approval |
| PHP CLI | not installed | | parity uses source-derived goldens + documented distributions |

No network downloads were needed for P0–P4 (decision A5: ask before each download).
