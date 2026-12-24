# data (Room persistence) — **sources only, not yet compiled**

Status: written in Phase 3, **not built or tested**. Compiling needs the Android Gradle Plugin + KSP + Room, which are not part of the offline
JVM build used for `:engine`/`:sim`. It is wired into the Android project and verified (with instrumented tests on an emulator) in **Phase 11**.

Design: the domain (`engine` module, tested) is the source of truth; Room stores
* query columns for reports/graphs (state, verdict, profit, collections, ledger by type/day),
* a lossless `payload` JSON per film/studio produced by `Snapshot` (so schema changes never lose state).

`GameRepository.save(studio)` writes ledger/film/crew/studio rows in one transaction; `load()` rebuilds a `Studio` via `Snapshot.import`.
