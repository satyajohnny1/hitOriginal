# data (Room persistence) — **sources only, not yet compiled**

Status: written in Phase 3, **not built or tested**. Compiling needs the Android Gradle Plugin + KSP + Room, which are not part of the offline
JVM build used for `:engine`/`:sim`. It is wired into the Android project and verified (with instrumented tests on an emulator) in **Phase 11**.

Design: the domain (`engine` module, tested) is the source of truth; Room stores
* query columns for reports/graphs (state, verdict, profit, collections, ledger by type/day),
* a lossless `payload` JSON per film/studio produced by `Snapshot` (so schema changes never lose state).

`GameRepository.save(studio)` writes ledger/film/crew/studio rows in one transaction; `load()` rebuilds a `Studio` via `Snapshot.import`.

## Verification attempt (Phase 5)
`android-plugin/data` compiles these sources with AGP 8.5.2 + Kotlin 2.0.21 + KSP 2.0.21-1.0.28 + Room 2.6.1 (all in the local Gradle cache).
Dependency resolution and KSP start fine; the build stops only because **`kotlinx-coroutines-android:1.7.3` (~100 KB) is not in the cache** and
downloads need the owner's OK (decision A5). After approval run, from `v2-app/android-plugin`:

    ANDROID_HOME=~/Library/Android/sdk ../android-core/gradlew :data:compileReleaseKotlin

Anything else that fails after that is a real bug in the Room sources and gets fixed in Phase 11.
