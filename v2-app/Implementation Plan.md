# HitandFut v2 — Implementation Plan (phase by phase)

> Companion to [`Android Final Design.md`](Android%20Final%20Design.md) (§20 has the summary; this file is the working plan).
> **Branch:** `v2-app` (integration branch, cut from `master`). **Date:** 2026-12-24.

## 0. How we work

> **Repo layout on this branch:** `v2-app/` (all v2 work) and `old/` (read-only legacy reference: the PHP economy/flow files, schema and seed data the extractor reads). The full legacy site stays on `master`.

| Item | Rule |
|---|---|
| Tags | 🤖 Claude does it alone · 🤝 Claude writes, **you** run/see/approve · 👤 only you (accounts, art, audio, devices, legal) |
| Branches | Integration branch `v2-app`. One working branch per phase: `v2/p1-extractor`, `v2/p2-engine`, … merged into `v2-app` when the phase's **exit checks** pass. *(Not `v2-app/p1…`: git cannot have both `v2-app` and `v2-app/…`.)* |
| Each phase ends with | code + tests (with run output) + updated docs + a short **"what you do now"** checklist + a decision-log entry in `v2-app/docs/decisions.md` |
| Your review | You review at the end of each phase; nothing starts on the next phase until you say go (except phases explicitly marked *parallel*). |
| Tests | Kotlin/JVM and Python tests run on this machine (JDK 21 ✔, Android Studio + SDK ✔, Python ✔). Unity code cannot be compiled here until Unity is installed. |
| Source of truth | Money, state, scoring and time live in the **Kotlin core**; Unity only renders and sends inputs (Design §5.3). |

> **Releases:** every git tag publishes an installable APK (see [`docs/ci-release.md`](docs/ci-release.md)).

## 1. Phase map

```mermaid
flowchart LR
  P0["P0 Setup + decisions"] --> P1["P1 Legacy extractor + content data"]
  P1 --> P2["P2 Kotlin engine (parity)"]
  P2 --> P3["P3 Clock, ledger, Room"]
  P3 --> P4["P4 Economy simulator"]
  P0 --> P5["P5 Unity bootstrap + bridge + spikes"]
  P3 --> P5
  P5 --> P6["P6 Vertical slice (one shot)"]
  P6 --> P7["P7 Lot + develop rooms"]
  P7 --> P8["P8 Shooting complete"]
  P8 --> P9["P9 Post-production"]
  P9 --> P10["P10 Market, release, run, vault"]
  P3 --> P11["P11 Native Data Hub"]
  P11 --> P12["P12 Sync, notifications, widget"]
  P8 --> P13["P13 Art integration + perf tiers"]
  P10 --> P14["P14 QA + store release"]
  P12 --> P14
  P13 --> P14
```

**Parallel tracks:** P1–P4 (engine, fully autonomous) can run while you install Unity and decide art (P0). P11 (native Data Hub) can run alongside P5–P10 once P3 is done.

| Phase | Name | Mostly | Est. effort (Claude time) | Gate to start | Status | Comments |
|---|---|---|---|---|---|---|
| P0 | Setup + decisions | 🤖/👤 | 0.5 d | — | ✅ Done | Skeleton + Gradle project created; offline build and JUnit run verified (`./gradlew --offline :engine:test` passes). **You still need to:** install Unity (D2) and approve Git LFS install. Package `com.hitandfut.producer`. |
| P1 | Legacy extractor + content data | 🤖 | 2–3 d | P0 | ✅ Done | Extracted from `old/` by parser: 415 crew, 1,346 theatres, 10 verdict tiers × 18 milestones, 18 opening brackets, 17 re-pricing slots, run playback, scene rules. Parser fails on any unrecognised line (this caught INDUSTRY HIT's `1+round(` form). `addcenters.php` tiers are identical to `shootout.php`. Authoritative values differ slightly from the design doc's Appendix A (e.g. 2nd actor ×0.05, music/cine ×0.0143) — see `docs/parity/extraction-report.md`. 120 environments, scene cards, music/VFX metadata and `economy.json` generated. **Please review** the derived names (real↔derived map is local only: `tools/legacy-extractor/private/real-names.json`). Validator + 10 extractor tests pass. |
| P2 | Kotlin engine (parity) | 🤖 | 3–4 d | P1 | ✅ Done | Pure-Kotlin `engine` (JSON, seeded RNG, formulas, tier interpreter driven by extracted JSON, run playback, theatre allocator, `finalizeShoot`). **21 tests pass** offline: HIT-tier golden recomputed by hand from the PHP (incl. PHP round-half-away); legacy shooting verdict distribution reproduced within 0.7 pp of the documented table (both scenarios). `ParityConfig` toggles: scene-1 jitter, week-1 zero term, legacy vs interpolated playback. Legacy playback has a real dip on days 21–28 (d25 ÷ 11 quirk) — kept in LEGACY, absent in FIXED. No PHP CLI here, so per-bucket PHP-vs-Kotlin distribution diffs are not done (hand goldens + documented distributions instead). Fixed an extractor bug found by the tests (`max_coll` sum). |
| P3 | Clock, ledger, Room, state machine | 🤖 | 3–4 d | P2 | ✅ Done (Room module unbuilt) | Pure-Kotlin core in `engine/game`: clock (60 s/day, calendar, festivals, tamper-resistant trusted clock), append-only idempotent ledger, film state machine, Studio use-cases (sign, takes, post, **Final Cut Lock once**, promos/buzz, release scheduling, **weekly settlement + offline catch-up**, music/TV rights with 18 % cap, force-out guard, XP/levels/slots, upgrades), snapshot schema v4. **42 engine tests pass** incl. 40 random careers (money conservation, no negative balance, unique ledger ids, states never go backwards, theatrical credited = total) and *catch-up after any absence = day-by-day play*. Room entities/DAOs/repository are **written but not compiled** (need AGP/KSP; verified in P11 with an emulator) — see `android-core/data/README.md`. |
| P4 | Economy simulator + calibration | 🤖 | 2 d | P3 | ✅ Done — needs your approval | Simulator (`:sim:run`) + report `docs/parity/economy-report.md` and summary `economy-decisions.md`. Applied: global timing-difficulty shift −0.15 (competent 3.38 / skilled 4.04 vs targets 3.3 / 4.1), Auto-Direct fixed accuracy 0.58 (was bankrupting casual players), promo Buzz coefficients cut to +5 % centres / +3 % week-1 (return was 5–7×, now 1.4–2.3×). **Please decide:** D14 skilled-player variance (hit ≈ 99.6 %), D16 level pacing (L10 ≈ 6–8 h), and approve `economy.json` v1. Skill profiles are assumptions until Phase 8 play-tests. |
| P5 | Unity bootstrap + bridge + spikes | 🤝 | 2–3 d + your testing | Unity installed | 🟡 Code ready — waiting for you (Unity) | **Verified here:** Kotlin bridge (protocol v2, validation, idempotent replay, room guards, whole film via JSON; 11 tests), contract examples in `docs/protocol/examples`, desktop stdio host (smoke-tested), Android plugin **AAR builds offline** (engine+bridge+placeholder native screen+content, 262 KB), build script `tools/build-android-plugin.sh`. **Written but NOT compiled (no Unity):** UPM package `unity-packages/com.hitandfut.core` (C# bridge client, Editor/Android transports, S1 controller, PerfProbe, editor setup + scene builders, EditMode tests). **You do:** follow `docs/unity-setup.md` then `docs/spikes.md` (S1, S2) and send `spike-s1.txt`, `spike-s2-medium.json` + a screenshot. S2 also needs a sample stylised character prefab. Room module still unbuilt: needs approval to download `kotlinx-coroutines-android 1.7.3` (~100 KB). |
| P6 | Vertical slice (one scene, end to end) | 🤝 | 4–5 d + testing | P5 pass | 🟡 Kotlin side done — Unity side waiting | **Done and tested (no Unity needed):** Direct-mode scoring engine (`ShootingEngine`: camera coverage, marks/ACTION timing windows, cast fit incl. chemistry, story fit, investment, seeded luck, Auto-Direct, editor hint), 50 scenes + 72 animation clips (validated), storyboard/location rules, bridge `SET_STORYBOARD / START_SHOOTING / TAKE_COMPLETED`. Real-engine calibration: competent ≈ 0.22 s tap error, skilled ≈ 0.07 s (report §H). **Needs Unity (you):** choreography runtime, camera director, timing UI, take result (U12–U14). Docs: `docs/protocol/PROTOCOL.md`. |
| P7 | Studio Lot + develop rooms | 🤝 | 1–2 wk | P6 + art decision | ⏳ Not started | |
| P8 | Shooting complete (5 stages, 3 modes) | 🤝 | 1–2 wk | P7 | ⏳ Not started | |
| P9 | Post-production | 🤝 | 1 wk | P8 | ⏳ Not started | |
| P10 | Marketing, release, run, vault | 🤝 | 1–2 wk | P9 | ⏳ Not started | |
| P11 | Native Data Hub (N01–N19) | 🤖 | 1–2 wk | P3 | ✅ Done (verified on emulator) | **19 screens** (N01–N19) in Compose, run on the Pixel_7 emulator with the real engine (no crashes; screenshots in `docs/data-hub-screens/`). `hubmodel` layer: 11 golden tests (every chart value = engine value; rate trends replay to live rates). New engine bits: rewards (daily streak, share bonus, tickets), studio profile, bridge messages `CLAIM_DAILY/CLAIM_SHARE/SET_PROFILE/SET_PAYOUT`, room hand-off to Unity. Run: `tools/run-hub-demo.sh`. **Not done / later:** real share sheet, Play Games, WorkManager/widget (P12), Unity Gradle Compose dependencies untested until Unity exists. **Decide:** D18 (legacy playback dip). |
| P12 | Sync, notifications, widget | 🤝 | 1 wk | P11 | ⏳ Not started | |
| P13 | Art integration + quality tiers | 👤/🤝 | art-bound | P8 | ⏳ Not started | |
| P14 | QA + store release | 👤/🤝 | 2–4 wk | P10, P12, P13 | ⏳ Not started | |

*Estimates are Claude working time, excluding your review/play-test turnaround and art/audio production, which dominate P7–P13.*

---

## Phase 0 — Setup and decisions

**Goal:** a clean base and the decisions that block Phase 1.

| # | Task | Tag |
|---|---|---|
| 0.1 | Create folder skeleton: `android-core/`, `android-hub/`, `unity-project/`, `content/`, `tools/{legacy-extractor,economy-simulator,content-validator}/`, `docs/decisions.md` | 🤖 |
| 0.2 | Pick identifiers: app id, package root, Kotlin/Unity versions, Gradle wrapper (needs your OK to download) | 🤖 propose → 👤 approve |
| 0.3 | `.gitignore` for Unity (`Library/`, `Temp/`, `Logs/`, `Builds/`), Gradle, Python caches; **Git LFS** rules for art (`*.fbx`, `*.png` in art folders, `*.wav`, `*.psd`) | 🤖 |
| 0.4 | Answer the blocking doubts in §3 (A1–A5) | 👤 |
| 0.5 | Install Unity Hub + Unity 6 LTS Editor (+ Android Build Support) | 👤 |

**Exit:** skeleton committed; decisions A1–A5 logged; Unity installed (needed for P5, not for P1–P4).

---

## Phase 1 — Legacy extractor and content data

**Goal:** turn the PHP/SQL into machine-readable game data so nothing is hand-copied (design requirement).

| # | Task | Tag |
|---|---|---|
| 1.1 | Parse `old/db/Data.sql` → `content/crew.json` (≈ 415 people, 7 roles, grades, rate, rating) and `content/theatres.json` (1,346); **drop all user/password rows** | 🤖 |
| 1.2 | Extract opening-centre brackets, crew point table, re-pricing multipliers, verdict thresholds from `shootout.php` | 🤖 |
| 1.3 | Extract **all 10** box-office tier branches (`old/shootout.php` ≈ 696–1262) → `box_office_tiers.json` with `phpQuirk` flags; diff every number back against the source | 🤖 |
| 1.4 | Extract run-playback rules from `old/runningAjax.php` | 🤖 |
| 1.5 | Generate `content/environments.json` (120 presets from the merged design §16.2), `genres.json` (15), `sceneCards.json` (cards per beat/genre, per Approach V2) | 🤖 |
| 1.6 | Create **fictional** display names + appearance recipes for the catalogue (mapping file kept out of public output if you choose — see doubt B2) | 🤖 → 👤 review |
| 1.7 | Draft `music.json` (40 BGM + 12 title-song **metadata only**), `vfx.json` (packs), `economy.json` (all new 🔵 constants) | 🤖 |
| 1.8 | JSON Schemas + `content-validator` (cross-references, required fields, unique ids) | 🤖 |

**Exit checks:** validator passes; extractor re-run is deterministic; a diff report shows every tier constant matches the PHP source; counts match (415 crew, 1,346 theatres, 120 environments).
**You do:** skim the fictional-name list (1.6) and the genre/scene-card lists (1.5).

---

## Phase 2 — Kotlin engine (parity with the web game)

**Goal:** a pure-Kotlin, no-Android library that reproduces the legacy economy exactly (and can switch quirks off).

| # | Task | Tag |
|---|---|---|
| 2.1 | Gradle multi-module `android-core` (`engine`, `model`); JUnit5; JDK 21 | 🤖 |
| 2.2 | `GameRng` interface (seeded, deterministic) | 🤖 |
| 2.3 | Scene costs a/b/c, classic rolls, best-of, `rateavg`, verdict, crew point, re-pricing (with parity flags) | 🤖 |
| 2.4 | Opening-centre brackets; theatre allocator (nested subsets from `theatreSeed`) | 🤖 |
| 2.5 | Box-office model for all 10 tiers from JSON; `runState(day)`; `dayLengthMs` parameter | 🤖 |
| 2.6 | Config toggle `parity=true/false` for each quirk (week-1 ×0, d25÷11, day-175 jump, INDUSTRY HIT typo, etc.) | 🤖 |
| 2.7 | Parity tests: deterministic unit tests + 100 k-run distribution tests (legacy distribution table from the base doc §2.8: e.g. A-only 45.3 % FLOP) | 🤖 |
| 2.8 | PHP CLI harness that runs the original `centers()` function to produce golden distributions for comparison | 🤖 (needs PHP CLI — see doubt C3) |

**Exit checks:** all tests green; per-bucket mean and p10/p90 within ±2 % of PHP; Classic verdict distribution within tolerance of the documented one.

---

## Phase 3 — Clock, ledger, Room, state machine

| # | Task | Tag |
|---|---|---|
| 3.1 | `GameClock` (60 000 ms/day, calendar, festivals, integrity guard, offline catch-up) | 🤖 |
| 3.2 | Ledger (money as `Long`, balance = Σ, idempotency keys) | 🤖 |
| 3.3 | Film state machine (DEVELOPING … OUT) with guards; idempotent `signContract`, `printTake`, `lockFinalCut`, `release`, `collect`, `forceOut` | 🤖 |
| 3.4 | Post-production modifier, Buzz/promotion, rights, weekly settlement, XP/levels, upgrades (formulas from Design §11–§14) | 🤖 |
| 3.5 | Room schema + migrations (all entities in Design §16.1), DAOs, repositories | 🤖 (instrumented DB tests need an emulator → 🤝) |
| 3.6 | Snapshot v4 export/import (+ gzip), merge rules | 🤖 |
| 3.7 | Property tests: money conservation, no double credit, monotonic states, catch-up after N days offline | 🤖 |

**Exit checks:** simulate "app closed 8 h" → all weekly settlements credited exactly once; conservation holds over random sequences.

---

## Phase 4 — Economy simulator and calibration

| # | Task | Tag |
|---|---|---|
| 4.1 | Simulator running full careers (casting → release → run) for Classic / Auto / Direct skill profiles | 🤖 |
| 4.2 | Calibrate Direct-mode score weights so competent ≈ Classic with re-shoots (mean rateavg ≈ 3.3), skilled ≈ 4.1+ | 🤖 |
| 4.3 | Calibrate Buzz, rights, polish `P`, reserve use; enforce the 18 % non-theatrical cap | 🤖 |
| 4.4 | Report: verdict distribution, profit by budget band, time-to-level curve, runs per hour of play | 🤖 → 👤 approve constants |

**Exit:** `economy.json` v1 frozen with your approval. **Phases 1–4 need nothing from you except decisions and review.**

---

## Phase 5 — Unity bootstrap, bridge and spikes *(needs Unity installed)*

| # | Task | Tag |
|---|---|---|
| 5.1 | Unity project (URP, Addressables, Cinemachine, Input System); folder structure; assembly definitions | 🤝 |
| 5.2 | Kotlin AAR build + Unity custom Gradle templates; `GameCoreBridge` (JNI) and C# `BridgeClient`; protocol v2 + validator | 🤝 |
| 5.3 | **Spike S1:** Unity launcher → bridge round-trip → open a native Compose Activity → back, on a real phone | 🤝 |
| 5.4 | **Spike S2:** one stylised-realistic character in a lit room, Medium tier on your phone, FPS/memory logged | 🤝 (needs a sample character, see doubt A2) |
| 5.5 | Spike report; pin Unity version; confirm host model (else fall back to Unity-as-a-Library) | 🤖 |

**You do:** open the project, build to your phone, send me the log/screenshots. **Exit:** S1 passes; S2 meets ≥ 30 FPS Medium on your device.

---

## Phase 6 — Vertical slice (one shot, end to end)

Design Appendix D prototype: Action · Warehouse · hero + villain · Interval scene · 4 cameras · marks · ACTION · Kotlin scoring.

| # | Task | Tag |
|---|---|---|
| 6.1 | Choreography runtime (waypoints, clips, marks, seeded variation) | 🤝 |
| 6.2 | Camera director (live-cut, 4 presets), timing meter, HUD | 🤝 |
| 6.3 | `START_SHOOTING` → `TAKE_COMPLETED` → `TAKE_SCORED`; dailies; print/reshoot charging once | 🤝 |
| 6.4 | Kill/relaunch test: no double charge; Unity re-entry; pause/resume | 🤝 |

**Exit:** you can play one scene on your phone; score and money come from Kotlin; reshoot costs 2× once.

---

## Phase 7 — Studio Lot and develop rooms

| # | Task | Tag |
|---|---|---|
| 7.1 | Persistent Lot scene, avatar, **door-airlock** transition (U03), room loader, entourage | 🤝 |
| 7.2 | U01 avatar select; U02 Lot HUD, pipeline pins, day/night cycle | 🤝 |
| 7.3 | U04 Office, U05–U07 Casting Hall (carousel, chemistry, tech wall), U08 Contract | 🤝 |
| 7.4 | U09 Storyboard (scene cards), U10 Location scout (120 presets, variants) | 🤝 |
| 7.5 | "Browse full list" hand-off to native catalogue (needs P11 list screen or a stub) | 🤝 |

**Exit:** walk in/out of 3+ rooms, no black loading, memory flat over 20 cycles. *Placeholder art until P13.*

---

## Phase 8 — Shooting complete

5 stages, Classic / Direct / Auto-Direct, stage select (U11), wrap party, set-to-set door transitions, genre choreography packs (start with Action, Drama, Romance, Comedy), take result (U13), mode variants (U14).
**Exit:** a full film shot in all three modes; Direct calibrated by simulator.

## Phase 9 — Post-production

U15 Cut, U16 Sound booth, U17 VFX bay, U18 Screening + Final Cut Lock, U19 Verdict reveal; wires `P = −0.10 + 0.30E` and `finalizeShoot()` once.
**Exit:** locking twice is impossible; verdict matches engine.

## Phase 10 — Marketing, release, run, vault

U20–U23 promotions, U24 release planner (calendar, centres), U25 premiere, U26 box office live, U27 vault (weekly settlement), U28 milestones + force-out, U29 upgrades, U30 pause.
**Exit:** close the app for 2 h → settlements, run end and rights credited exactly once on return.

---

## Phase 11 — Native Data Hub *(parallel; Claude-heavy)*

| # | Task | Tag |
|---|---|---|
| 11.1 | Compose theme + navigation rail (landscape), Hub shell N02, deep-link intents | 🤖 |
| 11.2 | N03 Library, N04 Report, N05 Run analytics (charts) | 🤖 |
| 11.3 | N06/N07 Talent, N08 Stats, N09 Ledger + CSV, N10 News, N11 Theatres, N12 Posters | 🤖 |
| 11.4 | N13 Leaderboards (local fallback), N14 Rewards, N15 Profile, N16 Settings, N19 About | 🤖 |
| 11.5 | N01 consent / sign-in flow | 🤖 |
| 11.6 | Golden tests: every chart equals engine values; Compose previews | 🤖 |

**You do:** run on emulator/phone, tell me what looks wrong. **Exit:** every screen reads real Room data.

## Phase 12 — Sync, notifications, widget

Auto Backup rules, Play Games sign-in + Saved Games + conflict merge (N17), leaderboards/achievements, WorkManager notifications, Glance widget (N18).
**You do:** Play Console + Play Games project, SHA-1, test accounts (doubt B4). **Exit:** two-device conflict test passes.

## Phase 13 — Art integration and quality tiers *(art-bound)*

Replace placeholders (characters, kits, props, UI), bake lightmaps, LODs, Low/Medium/High tiers, Play Asset Delivery packs, audio, VFX polish, device profiling.
**You do:** supply art/audio (decision D1/D11); Claude does import settings, validators, tier config, perf hooks. **Exit:** budgets in Design §3.3 met on your device matrix.

## Phase 14 — QA and store release

Closed testing, policy forms, privacy policy, Data Safety, content rating, signing, store listing, crash/ANR triage.
**Exit:** Play review passed.

---

## 2. Immediately actionable (no Unity needed)

Phases **P0 → P1 → P2 → P3 → P4** and **P11** (Data Hub) can start as soon as you say go. Suggested first step: **P0 + P1**.

---

## 3. Doubts and questions for you

### A. Blocking before Phase 1 — **answered 2026-12-24** (logged in [`docs/decisions.md`](docs/decisions.md))

| # | Question | Decision |
|---|---|---|
| **A1** | Which remote? | `upstream` only; `origin` unused |
| **A2** | Where does the Unity project live? | Same repo (`v2-app/unity-project`), Git LFS for art/audio (install after your OK in P0) |
| **A3** | Real names in the repo? | **Semi-real names derived from the originals** (altered, never identical); faces always fictional; real-name mapping not committed; you review the list in P1.6 |
| **A4** | App id / package | `com.hitandfut.producer` (placeholder) |
| **A5** | Downloads | Ask before each download |

### B. Needed before Phase 5–7

| # | Question | Default |
|---|---|---|
| **B1** | Which **phone(s)** will you test on (model, RAM)? This sets the Medium tier baseline. | Assume mid-range 6 GB, Android 13+ |
| **B2** | **Character art source** (D1): license a modular pack / hire a studio / DIY. If licensing, do you have a budget or specific pack in mind? | Licensed modular pack |
| **B3** | **Unity licence:** Personal is fine to start; is the splash/revenue threshold a concern for release? | Personal during development |
| **B4** | **Google accounts** for Play Console + Play Games (needed only at P12). Do you already have a developer account? | Postpone to P12 |
| **B5** | Is a **Mac-only** workflow fine (Unity Android builds from macOS) and do you have a USB-debugging phone? | Yes |

### C. Design clarifications (can wait, but affect scope)

| # | Question | Default |
|---|---|---|
| **C1** | **Landscape-only** for the whole app OK (including the data screens)? | Yes |
| **C2** | **Monetisation:** none in v1 (no ads), tickets free daily only? | None |
| **C3** | Is **PHP CLI** available to run the original `centers()` for golden distributions (P2.8)? (Checked: **PHP is not installed** on this machine.) | Port formulas by reading the source and validate against the documented distributions; install PHP if you allow it |
| **C4** | Should **Classic mode** exist in v1 at all, or ship only Auto-Direct + Direct? (Classic is the parity oracle; keeping it is cheap.) | Keep Classic |
| **C5** | **Weekly revenue payout** as default (vs legacy "at end")? | Weekly |
| **C6** | **Which genres first?** Vertical slice and P8 start with Action, Drama, Romance, Comedy; others follow with the content packs. | As stated |
| **C7** | Do you want **Telugu text** in 1.0 (fonts, poster text, UI) or English first? | English first |
| **C8** | **Working language/style:** code comments and docs in English OK? | Yes |
| **C9** | How involved do you want to be per phase: review at **every phase end** (default) or only at P4, P8, P10, P12? | Every phase end |

### D. Risks I want you to know about

1. **Unity + native hybrid is unproven until Spike S1.** If it fails we switch to Unity-as-a-Library; schedule moves about a week.
2. **Art quality is the long pole.** Code can be ready long before the visuals match your reference; budget time and money for art early.
3. **Every Unity phase needs your hands** (open the project, press Play, send feedback). I can't see the Unity Editor.
4. **Economy numbers are baselines** until P4 approval.

---

## 4. Next step

A1–A5 are answered. When you say **go for P0 + P1**, I'll create `v2/p0-setup` and `v2/p1-extractor` branches off `v2-app`. P0 will ask your OK before installing Git LFS.
