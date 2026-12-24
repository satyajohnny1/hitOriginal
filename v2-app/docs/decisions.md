# Decision log

| ID | Date | Decision | Notes |
|---|---|---|---|
| A1 | 2026-12-24 | Push to **`upstream`** (satyajohnny1/hitOriginal) only. `origin` (smlcodes) is not used. | Branch `v2-app` is the integration branch; phase branches are `v2/pN-…`. |
| A2 | 2026-12-24 | Unity project lives **in this repo** at `v2-app/unity-project`, art/audio tracked with **Git LFS**. | Git LFS is not installed yet. Install (`brew install git-lfs && git lfs install`) is done in P0 **after the owner's OK**; `.gitattributes` rules are added then. |
| A3 | 2026-12-24 | Character names are **semi-real: derived from the original names** (altered, not identical). Faces/likenesses are always fictional. | Derivation rule to be fixed in P1.6 (e.g. changed surname/spelling, kept initial and feel). Risk: names too close to real people may still conflict with Play impersonation/publicity rules, so the rule must make each name clearly different; owner reviews the list before it ships. The real-name ↔ derived-name mapping is **not committed**. |
| A4 | 2026-12-24 | App id / package root: **`com.hitandfut.producer`** (placeholder, owner can change before first release). | Studio/product name: HitandFut. |
| A5 | 2026-12-24 | **Ask before each download** (Gradle wrapper, Maven/Google dependencies, Unity packages, tools). | |
| T1 | 2026-12-24 | Build offline from the locally cached Gradle 8.14.6 / Kotlin 2.2.21 / JUnit 5.11.3. Kotlin plugin loaded through `buildscript` classpath. | Avoids downloads (A5). Documented in `docs/tooling.md`. |
