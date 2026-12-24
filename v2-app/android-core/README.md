# android-core

Kotlin game core (no Android dependencies in `engine`): economy formulas, clock, ledger, state machine, simulator.

```bash
cd v2-app/android-core
./gradlew --offline :engine:test      # unit + parity tests (uses the locally cached toolchain)
./gradlew --offline :sim:run          # economy simulator (from P4)
```
Modules: `:engine` (pure Kotlin/JVM), `:sim` (CLI). `:data` (Room) and `:bridge` (Unity AAR) are added in P3/P5.
