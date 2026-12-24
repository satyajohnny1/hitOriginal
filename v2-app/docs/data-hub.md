# Native Data Hub (Phase 11) — status and how to use it

Compose, landscape, 19 screens (wireframes N01–N19). Screenshots from a real emulator run: [`data-hub-screens/`](data-hub-screens/).

## Run it without Unity
```bash
v2-app/tools/run-hub-demo.sh        # builds the demo APK, installs on the connected phone (or boots the Pixel_7 emulator) and opens the Hub
```
The demo installs the real Kotlin game core with a generated **demo studio** (level 6, day ≈ 150: films released, running, scheduled, shooting and in editing; ~118 ledger entries) and ticks the world once per real minute. Every number on screen comes from the engine.

## Architecture
| Layer | Where | Tested how |
|---|---|---|
| Game rules + data | `android-core/engine` | 45 JVM tests |
| Screen models (every chart/table value) | `android-core/hubmodel` (`HubModels`) | 11 JVM golden tests: curve end = legacy total, costs + income = profit, ledger series ends at the balance, replayed rate trend = live rate for every credited person, theatre lists = allocator output … |
| Compose UI (thin renderer) | `android-plugin/hub` | built + run on emulator, screenshots reviewed |
| Actions (claim, profile, payout, tick) | bridge messages `CLAIM_DAILY`, `CLAIM_SHARE`, `SET_PROFILE`, `SET_PAYOUT`, `TICK` | bridge tests |
| Standalone dev app | `android-plugin/hub-app` | run on emulator |

`hubmodel` is compiled into the **plugin AAR**; the **datahub AAR** contains only the Compose screens (no duplicate classes in Unity).

## Screens
| Wireframe | Screen | Real data? | Placeholder / later |
|---|---|---|---|
| N01 | Consent (4 steps, shown once) | ✔ | Real Play Games sign-in → Phase 12 |
| N02 | Hub home (wallet, level/XP, hit ratio, clock, pipeline, "while you were away") | ✔ | Pipeline row → Unity room hand-off works via `setPendingRoom` (Unity side in Phase 7) |
| N03 | Film library (filter, search, sort) | ✔ | |
| N04 | Film report (collection curve, cost breakdown, credits, timeline, income) | ✔ | |
| N05 | Run analytics (daily, centres, weekly settlements, buzz, milestones) | ✔ | |
| N06 / N07 | Talent catalogue + profile (rate trend replayed from results) | ✔ | portraits are placeholders until art |
| N08 | Studio stats | ✔ | |
| N09 | Finance (balance, income, spending, ledger, CSV export to app storage) | ✔ | Android share sheet for the CSV |
| N10 | News | ✔ | |
| N11 | Theatre explorer (1,346 theatres, per-film milestone lists) | ✔ | |
| N12 | Poster gallery with 25–175-day variants | generated thumbnails | real posters from the Unity composer (Phase 10), share sheet |
| N13 | Leaderboards (local records) + 10 achievements | ✔ local | Play Games boards → Phase 12 |
| N14 | Rewards (7-day streak, share bonus, tickets) | ✔ | using a ticket in the studio (Phase 10) |
| N15 | Profile (name, banner, avatar choices) | ✔ saved to the game save | 3D avatar preview in Unity |
| N16 | Settings | stored on device | Unity reads them from Phase 6 |
| N17 | Sync & backup | status + export | Saved Games, import, conflict dialog → Phase 12 |
| N18 | Notifications & widget | preview + schedule | WorkManager + Glance → Phase 12 |
| N19 | About / privacy / delete data | ✔ | credits list when assets exist |

## Using the Hub inside the Unity build
`UnityBridge.openNative(activity, "DATA_HUB", "{}")` launches `HubActivity` (falls back to the S1 placeholder if the datahub AAR is missing). `tools/build-android-plugin.sh` now puts both AARs in the Unity package. **Unity's Gradle project must also pull the Compose libraries** (the AAR only contains our code). Add to the project's custom `mainTemplate.gradle` dependencies (needs internet at build time; *not yet tried inside Unity*):

```gradle
implementation platform('androidx.compose:compose-bom:2025.06.00')
implementation 'androidx.compose.ui:ui'
implementation 'androidx.compose.foundation:foundation'
implementation 'androidx.compose.material3:material3'
implementation 'androidx.activity:activity-compose:1.10.1'
implementation 'androidx.core:core-ktx:1.13.1'
```
and set Unity's Android *Target API level* to 35+ (Compose 1.8 requires compileSdk 35). Spike S1 verifies this combination.

## Known limits
* Offline build pinned `kotlinx-coroutines-core 1.7.3 / android 1.9.0` from the local Gradle cache (works on the emulator; the Unity build resolves current versions online).
* Charts are plain Canvas drawings (no chart library), no tooltips yet.
* Hit-ratio, run curves etc. follow the **legacy parity** playback, which has a visible dip on days ≈ 14–28 (the "25-day bucket ÷ 11" quirk) — see decision D18 below.
