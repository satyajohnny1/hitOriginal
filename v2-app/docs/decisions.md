# Decision log

| ID | Date | Decision | Notes |
|---|---|---|---|
| A1 | 2026-12-24 | Push to **`upstream`** (satyajohnny1/hitOriginal) only. `origin` (smlcodes) is not used. | Branch `v2-app` is the integration branch; phase branches are `v2/pN-…`. |
| A2 | 2026-12-24 | Unity project lives **in this repo** at `v2-app/unity-project`, art/audio tracked with **Git LFS**. | Git LFS is not installed yet. Install (`brew install git-lfs && git lfs install`) is done in P0 **after the owner's OK**; `.gitattributes` rules are added then. |
| A3 | 2026-12-24 | Character names are **semi-real: derived from the original names** (altered, not identical). Faces/likenesses are always fictional. | Derivation rule to be fixed in P1.6 (e.g. changed surname/spelling, kept initial and feel). Risk: names too close to real people may still conflict with Play impersonation/publicity rules, so the rule must make each name clearly different; owner reviews the list before it ships. The real-name ↔ derived-name mapping is **not committed**. |
| A4 | 2026-12-24 | App id / package root: **`com.hitandfut.producer`** (placeholder, owner can change before first release). | Studio/product name: HitandFut. |
| A5 | 2026-12-24 | **Ask before each download** (Gradle wrapper, Maven/Google dependencies, Unity packages, tools). | |
| T1 | 2026-12-24 | Build offline from the locally cached Gradle 8.14.6 / Kotlin 2.2.21 / JUnit 5.11.3. Kotlin plugin loaded through `buildscript` classpath. | Avoids downloads (A5). Documented in `docs/tooling.md`. |
| D13 | 2026-12-24 | **Timing difficulty target:** shift mean timing accuracy by −0.15 for all players (competent ≈ 0.57, skilled ≈ 0.73 in the Direct mini-game). | Solved by `android-core/sim`; window width tuned in Phase 8 play-tests. Report: `docs/parity/economy-report.md` §A. |
| D14 | 2026-12-24 | **OPEN — owner:** skilled, well-cast players get a hit in ≈ 99.6 % of films (luck weight 5 %). Option: luck 0.10 / timing 0.35. | Not changed; re-checkable in one simulator run. |
| D15 | 2026-12-24 | **Auto-Direct accuracy fixed at 0.58** (`scoring.autoDirectTimingAccuracy`). | Mean rating 3.15, i.e. between Classic first takes and Classic with re-shoots. |
| D16 | 2026-12-24 | **OPEN — owner:** level pacing. Measured: L3 ≈ 2 h, L6 ≈ 3–3.5 h, L10 ≈ 6–8 h wall time. Option: scale XP thresholds ×2. | Not changed. |
| D17 | 2026-12-24 | Promotion calibrated to **+5 % centres / +3 % week-1 rate** at Buzz 100 (was 15 % / 10 %). | Return on promo spend 1.4–2.3×; promoting a flop loses money. Pending owner approval with the rest of `economy.json` v1. |
| D18 | 2026-12-24 | **OPEN — owner:** the Data Hub shows the legacy box-office playback faithfully, including a visible dip in the daily-collection chart around days 14–28 (bucket ÷ 11 quirk). Recommend switching the default to the **FIXED** (interpolated) playback; the engine supports both. | Seen in `docs/data-hub-screens/analytics.png`. |
