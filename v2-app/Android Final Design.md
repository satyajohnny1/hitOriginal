# HitandFut — Android Final Design (v2: Unity-first game + native data hub)

> **Product:** HitandFut — *Hit & Flop*, the Tollywood Movie Producer Tycoon.
> **Document:** `Android Final Design.md` · **Date:** 2026-12-24 · **Status:** Final design for owner approval.
> **Source documents analysed:** (1) `Android App Design.md` — verified analysis of the legacy PHP/MySQL game, economy formulas, Room model, sync design; (2) `HitandFut_Android_App_Design_Unity_Merged_1.md` — the same content (its first 1,243 lines are byte-identical to document 1) plus the Unity shooting / 120-environment edition; (3) `Approch V2.md` — the story-card / beat-fit scoring proposal. This document **merges and supersedes** them where it says so in §2.
> **Wireframes:** 51 screens + 1 design diagram, as HTML and PNG, in [`wireframes/`](wireframes/index.html). Open [`wireframes/index.html`](wireframes/index.html) for a gallery.

---

## 0. How to read this document

| Marker | Meaning |
|---|---|
| 🟢 **EXISTING** | Behaviour verified in the legacy PHP/SQL by the source documents. |
| 🔵 **PROPOSED** | New in this design. Constants are tuning baselines, to be calibrated with the simulator (§15, §20). |
| ❓ **OPEN** | Owner decision required (collected in §21; each has a default). |
| 🤖 / 🤝 / 👤 | In the implementation plan (§20): **Claude can do it** / **Claude drafts, you review or test** / **needs you (or others)**. |

Wireframes are **layout and flow** wireframes. Their illustration level is deliberately lower than the final game; the target look is defined in §3.

---

## 1. Executive summary

HitandFut v2 is an **offline, single-player, Unity-first mobile game** where the player physically walks a 3D studio lot as their producer avatar:

- **Unity (≈ 68 % of total effort, ≈ 62 % of screens)** runs the *game world*: character selection, casting, storyboard and location scouting, **dynamic shooting with moving characters**, the **editing room**, **BGM/music** and **VFX**, **promotions (Web / TV / Posters)**, **release**, **box-office and revenue generation**, and every **3D transition** (the avatar visibly walks into and out of each room).
- **Native Android (Kotlin/Compose, ≈ 32 % of effort, 38 % of screens)** is the **Data Hub**: storage, graphs, reports, ledger, talent catalogue, stats, theatre explorer, sync/backup, settings, notifications and widgets.
- **Kotlin game-core stays the single authority** for money, state machine, scoring, box-office maths and save data (Room). Unity renders, animates and collects input; it never edits money or state directly.
- **Time rule (§6): 1 real minute = 1 game day.** The world clock is wall-clock based, so promotions, runs and weekly revenue settlements continue while the app is closed; production steps never penalise the player for being away.
- **Visual target (§3):** stylised-realistic 3D in the look of a premium cinema-management sim (detailed characters, warm baked lighting, glossy floors, dense props, depth of field) — *not* low-poly.
- **Zero custom server cost** remains a hard constraint (Room + Android Auto Backup + Play Games Saved Games + export file).

**What you get in this document:** the full end-to-end game flow (§7), the 3D room-transition system (§8), all 52 wireframes with element-level specs (§9), deep designs for shooting, post-production, promotions, release/revenue (§10–§13), progression (§14), economy (§15), data/graphs (§16), the Unity↔Kotlin protocol (§17), art/content production (§18), and an **implementation plan that separates what Claude can build from what needs you (§20)**.

---

## 2. What changed versus the two source documents

| # | Topic | Source documents said | This design (supersedes) |
|---|---|---|---|
| C1 | Unity scope | Unity **only** for the shooting scene; "do not silently migrate the whole app UI to Unity" | Unity owns the **whole game world** (50–70 % band); native Android keeps data-driven screens. Owner direction of 2026-12-24. |
| C2 | Host | Android app hosts Unity as a Library | **Unity is the launcher/host**; Kotlin core ships as an Android plugin (AAR); native screens are Activities launched on demand (§5). Rationale in §5.2. |
| C3 | Visuals | "Simple low-poly / cartoon, not photorealism" | **Stylised-realistic** (§3). Raises art cost, size and device requirements; compensated by quality tiers and on-demand asset packs. |
| C4 | Orientation | Portrait-first native; landscape for Unity shooting | **Landscape for the whole app** (avoids orientation flips between Unity and native). Portrait for native screens is an open item. |
| C5 | Time | Legacy 10 s = 1 day (web) | **60 s = 1 day**; runs 6× longer in real time; weekly revenue settlement + offline catch-up (§6, §13). |
| C6 | Shoot-out | Verdict computed at end of 5th stage | Verdict computed once at **Final Cut Lock** after **Editing** (post-production modifier applies to the 0–5 rating). |
| C7 | Unspent budget | Legacy creates 9 scene rows but only 5 are used (4/9 of the non-cast budget is never charged unless re-shot) | Those 4 rows become the **Post & Promo reserve** (§13.1) — parity-preserving use of dead budget. |
| C8 | Revenue | Credit full collection once at run end | **Weekly settlements** (legacy-total preserved); optional music and TV/OTT rights (capped). "At end" mode retained for parity. |
| C9 | Scoring | Weights: timing .40 / crew .25 / camera .15 / performance .10 / investment .05 / luck .05; story cards from Approach V2 | Same weights; `performance` now = **story score** (card↔beat fit, continuity, genre) and `timing` includes **mark hits** during moving-character takes (§10.4). |
| C10 | Assets | "No remote downloads for core gameplay" | Core ships in the install; genre kits come as **Play Asset Delivery** packs (Google-hosted, free), fully offline after download. |
| C11 | Environment unlock | Open question | **Progressive unlock by studio level** (§14), default; all 120 presets reachable by Lv 10. |

Everything else (feature parity F1–F20, Room entities, ledger, Classic mode parity, quirk inventory, Play Games sync, policy checklist) is **inherited unchanged**.

---

## 3. Visual direction and quality bar 🔵

**Owner reference (2026-12-24):** a stylised-realistic cinema-management game — warm interior lighting, glossy chequered floors with reflections, richly dressed counters and props, readable *real-proportioned* characters with distinct hair, faces and layered clothing, shallow depth of field on the background, crowds in the distance, in-world (diegetic) screens and floating icons instead of heavy menus. *(The reference screenshot is not committed to this repository: its licence is unknown. Keep it in the owner's art-direction folder.)*

### 3.1 Style pillars

| Pillar | Rule |
|---|---|
| Proportions | Stylised-realistic humans (~6.5 heads), expressive faces, **no chibi / low-poly**. |
| Lighting | **Baked GI + light probes + reflection probes**, one real-time key light with soft shadows, warm interiors (2700–3500 K), cool exteriors at dusk. Per-room colour-grade LUT. |
| Materials | PBR (URP Lit) with ASTC-compressed textures; glossy floors use cheap planar/probe reflections; skin uses a fake-SSS ramp; hair uses cards with alpha-to-coverage. |
| Depth | Gentle DoF in cutscenes/reveals; bokeh lights on hero shots (High tier); film grain + vignette in cinematic beats. |
| Density | Rooms are *dressed*: props, signage, posters, crowd silhouettes — but clutter is baked or instanced. |
| UI | **Diegetic first**: the Casting Hall shows portraits on the stage, the Marketing Room uses a real laptop/TV/poster wall, the Vault shows coins. Flat HUD only for wallet/date/primary buttons. |
| Palette | Warm gold accent (cinema marquee), deep navy/maroon backdrops; red-carpet and theatre cues. |

### 3.2 Characters (the biggest quality lever)

| Item | Spec (baseline, validate in the spike) |
|---|---|
| Rig | One humanoid skeleton (Unity Humanoid) shared by all characters → animation retargeting. |
| Body types | 6 base bodies (3 male, 3 female, scalable height/build). |
| Modularity | Head/face presets, hair (≈ 40 styles), outfits (≈ 120 pieces), accessories, skin tones (≥ 8). Each of the ≈ 415 catalogue persons = a **deterministic appearance recipe** from `crewId`; A-grade stars are hand-tuned. |
| Faces | 12 blendshapes (blink, smile, sad, angry, surprise, talk-open …) + eye-look IK; no lip-sync in v1. |
| Cloth/hair | Skinned only; **no cloth/hair simulation**. |
| LOD / tris | LOD0 15–20 k (≤ 3 on screen), LOD1 6–8 k, LOD2 2–3 k (extras/crowd), billboards beyond. |
| Textures | Principal characters 2 k atlas, others 1 k, ASTC 6×6. |
| Animation | ≈ 70 shared clips (§10.2) + per-scene choreography; foot/hand/look-at IK. |
| Likeness | **Fictional characters** (default) — never real actors' faces/names/voices without rights (§19.3). |

### 3.3 Quality tiers and budgets (PROPOSED — to be measured on devices in Phase 0)

| | **Low** | **Medium** (default) | **High** |
|---|---|---|---|
| Target FPS | 30 | 30 | 60 optional |
| Render scale | 0.7 + upscaler | 0.85 | 1.0 |
| Visible characters | ≤ 5 (LOD1 beyond 2) | ≤ 8 | ≤ 12 |
| Triangles / frame | ≤ 150 k | ≤ 300 k | ≤ 500 k |
| Shadows | blob decals + 1 cascade 512 | 2 cascades 1024 | 2 cascades 2048 |
| Post-processing | LUT only | LUT + bloom + vignette | + SSAO, DoF, grain |
| Real-time lights | 1 | 1 + 2 | 1 + 4 |
| Lightmap per environment | 1 k | 2 k | 2 k (+ probes denser) |
| Reflections | baked probe | baked probe | probe + planar on hero floors |
| Device class (guide) | 4 GB, entry Snapdragon 6/Helio G | 6 GB, Snapdragon 7-class | 8 GB+, Snapdragon 8-class |

Auto-select tier on first launch from RAM/GPU, user-overridable (N16). Thermal throttling steps the tier down at runtime. **Install size:** base AAB (core, Studio Lot, 3 starter kits) ≈ 350–450 MB target; remaining kits as Play Asset Delivery packs (~60–90 MB each). *(Verify current PAD size limits in Google's docs during Phase 0.)*

### 3.4 Impact of this decision (honest cost)

Higher fidelity multiplies **art** cost, not engineering cost: see the effort table in §4. The design keeps cost bounded by (a) 12 reusable environment kits → 120 presets, (b) modular characters + shared animation, (c) baked lighting, (d) licensing production-quality kits/characters instead of authoring everything (decision D1 in §21).

---

## 4. Scope split: Unity vs native Android

### 4.1 Who owns what

| Capability (from the brief) | Engine | Screens |
|---|---|---|
| Character selection (producer avatar, cast, crew) | **Unity** | U01, U05–U07 |
| Shooting with dynamic moving characters, cameras, takes | **Unity** | U11–U14, D01 |
| Entering the editing room; cut, **BGM/music**, **VFX**, screening | **Unity** | U15–U18 |
| Promotions: **Web / TV / Posters** | **Unity** | U20–U23 |
| Movie **release**, premiere, **box-office**, **revenue generation** | **Unity** (view) + Kotlin (maths) | U24–U28 |
| **Transitions** between stages (3D walk-in/out) | **Unity** | U03 (+ every room) |
| Progression board, pause menu, hub world | **Unity** | U02, U29, U30 |
| Data storage, ledger, graphs, reports, catalogues, sync, settings, notifications | **Native Android** | N01–N19 |
| Money, state machine, scoring, box-office maths, time | **Kotlin core** (no UI) | — |

### 4.2 Effort split (person-weeks, planning figures; re-baseline after Phase 1)

| Unity engineering | pw | Unity art/content | pw | Native / Kotlin | pw |
|---|---|---|---|---|---|
| Lot hub, doors, camera, airlock | 6 | Characters: bodies, faces, hair, outfits, stars | 16 | Core engine, clock, ledger, Room | 13 |
| Character runtime (modular, LOD, IK) | 7 | Animation: ≈70 clips + 120 choreographies | 12 | Data-hub screens (N02–N19) | 14 |
| Office / Casting / Storyboard / Scout rooms | 8 | 12 environment kits, dressing, lightmaps | 30 | Charts & reports | 6 |
| Shooting runtime (choreo, cams, timing, take UI) | 10 | VFX, lighting, tech-art, post | 6 | Sync / backup / Play Games | 7 |
| Environment loader, variants, validators | 4 | UI, icons, posters, 2D | 4 | Notifications, WorkManager, widget | 3 |
| Editing room (cut, sound, VFX, screening) | 5 | | | Bridge host, Gradle/Unity integration, QA | 5 |
| Audio system + VFX integration | 4 | | | Parity extractor + economy simulator | 6 |
| Marketing room + poster composer | 4 | | | Native UX/design | 4 |
| Premiere, Box Office, Vault, Upgrades | 5 | | | | |
| Bridge client, performance, device QA | 5 | | | | |
| **Subtotal** | **58** | | **68** | | **58** |

**Unity = 126 / 184 = 68.5 %** of total effort (inside the 50–70 % band, near the top; 54 % of it is art that can be licensed/outsourced). **Engineering-only: 58 Unity vs 54 Kotlin → 52 % / 48 %.** By screen count: **31 Unity vs 19 native = 62 % / 38 %**.

---

## 5. Architecture 🔵

### 5.1 Overview

```mermaid
flowchart TB
  subgraph APK["Single Android app (one process)"]
    direction TB
    U["Unity player = launcher activity<br/>Studio Lot + 30 room scenes (Addressables / PAD)<br/>characters, shooting, editing, promo, release, vault"]
    K["Kotlin game-core (AAR plugin)<br/>engine · clock · ledger · Room · sync"]
    N["Native Activities (Compose)<br/>Data Hub N02-N19 · consent N01"]
  end
  U <-->|"JSON bridge (JNI)<br/>versioned, idempotent"| K
  N --> K
  U -->|"OPEN_NATIVE(screenId)"| N
  N -->|"ENTER_ROOM deep link / back"| U
  K --> R[("Room / SQLite<br/>source of truth")]
  R --> B1["Android Auto Backup"]
  R --> B2["Play Games Saved Games"]
  R --> B3["Export / Import file"]
  W["WorkManager + notifications + Glance widget"] --> K
```

### 5.2 Why Unity is the host (not Unity-as-a-Library)

With 60–70 % of the experience in 3D and the world map *being* the home screen, the app should **start in Unity** and open native screens on demand. Unity-as-a-Library inside a native shell would put the heavy runtime *behind* a native menu, force an orientation/UI hop on every room, and double the start-up path. Trade-offs accepted: native Activities are launched from Unity (Unity paused underneath), the Kotlin core must be reachable from C# via an AAR plugin, and Gradle customisation (Unity's custom Gradle templates) is required. *(Spike S1 in §20 validates this on a device before anything else is built; fallback = Unity as a Library.)*

### 5.3 Authority and message flow

| Responsibility | Owner | Rule |
|---|---|---|
| Wallet, ledger, all money | Kotlin | Unity never debits/credits |
| Movie state machine, release/run/settlement | Kotlin | Transitions are transactional + idempotent |
| Scene scoring, post-production modifier, verdict, crew re-pricing | Kotlin | Unity sends raw inputs only |
| World clock | Kotlin (`GameClock`) | Unity displays; may *not* advance it |
| Animation, camera, VFX, audio playback | Unity | Presentation only |
| Choreography data, scene cards, environments, music/VFX catalogues | Content JSON (read by both) | Validated at build time |
| Save / sync | Kotlin | Unity runtime state is never persisted |
| Charts/reports | Native | Read-only Room queries |

### 5.4 Process, navigation and lifecycle

- **Launch:** `UnityPlayerGameActivity` (Unity 6 line; *version pinned after the spike*). First run → `ConsentActivity` (N01) once.
- **Unity → native:** `OPEN_NATIVE(DATA_HUB | FILM_REPORT(id) | TALENT(role) | LEDGER | SETTINGS …)` → `startActivity`; Unity pauses (render loop stops; audio ducks); Back returns to the same room.
- **Native → Unity:** buttons "To Studio" / deep links carry `ENTER_ROOM(roomId, params)`.
- **Low-memory / process death:** all committed state is in Room; on restart Unity reloads the **Studio Lot** and the Lot's "Resume" pin walks the player to the interrupted room. An uncommitted take is discarded; it never charges twice (idempotency key = `sessionId + takeIndex`).
- **Orientation:** sensor-landscape everywhere; safe-area insets honoured by both stacks.
- **Memory discipline:** only the Lot + the *current* room are resident; the previous room is unloaded after its exit door closes (§8).

### 5.5 Technology stack (verify versions at implementation time)

| Concern | Choice |
|---|---|
| Unity | **Unity 6 LTS line** (pin after spike), URP, Addressables, Cinemachine, Timeline, Input System, NavMesh, VFX Graph/Shuriken, Unity Localization |
| Android | Kotlin, coroutines/Flow, Jetpack Compose + Material 3, Room, DataStore, WorkManager, Glance, Hilt, kotlinx.serialization |
| Charts | Compose Canvas / a vetted Compose chart library (decision at implementation) |
| Google | Play Games Services v2 (sign-in, Saved Games, leaderboards, achievements), Play Asset Delivery, optional AdMob |
| Content | JSON catalogues + ScriptableObjects generated from JSON by editor scripts |
| Tests | JUnit5 + Turbine (Kotlin), Unity Test Framework (EditMode/PlayMode), Macrobenchmark, screenshot tests |
| Min/target | minSdk 26 (Unity device-quality gate separate), targetSdk = current Play requirement |

---

## 6. The game time system (1 minute = 1 day) 🔵

### 6.1 Constants and conversions

`GAME_DAY_MS = 60_000` (design constant; not user-configurable so leaderboards stay comparable). `gameDay = floor((trustedNow − epoch) / 60 000) + 1`; time-of-day = fractional part × 24 h.

| Real time | Game time | | Real time | Game time |
|---|---|---|---|---|
| 1 min | 1 day | | 6 h 5 m | 1 year (365 d) |
| 7 min | 1 week (settlement) | | 24 h | 1,440 days ≈ 3.9 years |
| 30.4 min | 1 month | | 8 h 20 m | 500-day run |
| 1 h | 60 days | | 10 h | 600-day run (longest tier tail) |

**Versus legacy:** web = 10 s/day (500-day run = 83 min). v2 = **6× slower**, which is why settlements are weekly and why runs are *passive* (continue offline) — see §13. Only `dayLengthMs` changes in the legacy run-playback formula (Appendix A.5 of the base doc).

### 6.2 Rules

| # | Rule |
|---|---|
| T1 | One **world clock**, wall-clock based; it never pauses (pause menus pause animation only). |
| T2 | **Passive systems** run on the clock, also while the app is closed: promotion campaigns, scheduled releases, box-office runs, weekly settlements, rights payouts, festival calendar, crew cool-downs, AI rival releases. |
| T3 | **Active production steps** (casting, storyboard, shooting, editing) consume no dedicated days and are **never penalised for time away**; they consume the days the player actually spends (recorded as `devDay`, `wrapDay`, … for reports). |
| T4 | **Offline catch-up:** on launch Kotlin replays missed days in order (settlements, campaign end, release, run end) idempotently; Unity then shows "While you were away" and (optionally) walks the avatar to the Vault. |
| T5 | **Clock integrity:** `trustedNow` = wall time guarded by `elapsedRealtime`; backwards jumps are ignored; forward jumps > 30 real days are clamped for calendar purposes (runs still complete). Residual cheating is accepted for a local game; leaderboard values come only from the engine. |
| T6 | **Calendar:** 365-day year (no leap years), real month lengths; festival windows are design constants (table below). |
| T7 | **Speed-ups:** *Fast-forward tickets* (free 1/day, more via optional rewarded video) skip up to 7 days of one film's run; Quick Run (instant) is **not** offered by default. ❓ D6 |
| T8 | **Parallelism:** production slots (not runs) are limited by studio level (L1: 1, L3: 2, L6: 3, L10: 4); any number of films may be running at once. |

**Festival windows (design constants):** Sankranti Jan 12–16 · Ugadi Mar 28–Apr 2 · Summer May 1–31 · Dasara Oct 1–8 · Diwali Oct 28–Nov 2 · Christmas–New Year Dec 24–Jan 1. Release in a festival window: **+10 % opening centres' collection factor**, but rival clashes (AI rivals) can apply **−5…−15 %**.

### 6.3 Typical film on the clock

| Phase | Where | Game days (= real minutes) | Nature |
|---|---|---|---|
| Develop: title, cast, contract | U04–U08 | 3–6 | Active |
| Pre-production: storyboard + locations | U09–U10 | 1–2 | Active |
| Shooting 5 stages (≈ 1 min per take) | U11–U14 | 5–8 | Active |
| Editing: cut, sound, VFX, screening | U15–U18 | 3–4 | Active |
| Verdict reveal | U19 | 0 | Active |
| Promotion campaigns | U20–U23 | 7–21 (player-chosen lead time) | **Passive** |
| Release day → run end | U24–U28 | 7–600 (tier dependent) | **Passive** |
| **Time to first release (fast path)** | | **≈ 20–25 minutes of play** | |

*Run lengths come from the extracted legacy tiers (`max_days` = first milestone with < 1 centre). **Measured in P4** (mean, 5 000 runs each; see `docs/parity/economy-report.md` §G): DISASTER ≈ 31 d (31 min) · FLOP ≈ 37 d · BELOW AVERAGE ≈ 62 d (1 h 2 m) · AVERAGE ≈ 78 d · ABOVE AVERAGE ≈ 98 d (1 h 38 m) · HIT ≈ 113 d (1 h 53 m) · SUPER HIT ≈ 161 d (2 h 41 m) · BLOCKBUSTER ≈ 187 d (3 h 7 m) · INDUSTRY HIT ≈ 382 d (6 h 22 m).*

### 6.4 Time-driven UI

The Lot's **sky runs one full day/night cycle per real minute** (sun arc in U02), the HUD shows `Day N · date`, and every passive process shows a countdown in game days with its real-time equivalent ("settles in 3 d ≈ 3 min").

---

## 7. End-to-end game flow

### 7.1 Master flow

```mermaid
flowchart TD
  A([Install / launch]) --> B["N01 Consent + sign-in (first run)"]
  B --> C["U00 Boot"] --> D["U01 Producer avatar + banner"] --> E["U02 Studio Lot"]
  E -->|"door: Office"| F["U04 New Film: title · genre · budget"]
  F --> G["U05-U07 Casting Hall: director, leads, chemistry, tech crew"]
  G --> H["U08 Contract: pay cast, create film"]
  H --> I["U09 Storyboard: 5 scene cards"] --> J["U10 Location scout"]
  J --> K["U11 Stage select"]
  K --> L{"Mode"}
  L -->|Direct| M["U12 Live take: moving characters, cameras, marks"]
  L -->|"Classic / Auto"| N["U14 Classic or Auto take"]
  M --> O["U13 Dailies: print or reshoot"]
  N --> O
  O -->|"reshoot"| L
  O -->|"printed, stages left"| K
  O -->|"all 5 printed"| P["Wrap party → rough cut"]
  P --> Q["U15 Cut"] --> R["U16 Sound booth: BGM"] --> S["U17 VFX bay"] --> T["U18 Screening + Lock final cut"]
  T --> V["U19 Verdict reveal"]
  V --> W["U20 Marketing room"]
  W --> W1["U21 Web"] & W2["U22 TV"] & W3["U23 Posters"]
  W1 & W2 & W3 --> X["U24 Premiere hall: date + centres"]
  X -->|"release day (clock)"| Y["U25 Premiere night"] --> Z["U26 Box office live"]
  Z -->|"every 7 days"| AA["U27 Vault: weekly settlement"]
  Z -->|"milestones / force out"| AB["U28 Milestones + force-out"]
  Z -->|"max days"| AC["Run ends: rights, XP, news"] --> E
  E -.-> AD["U29 Upgrades"] & AE["N02 Data Hub"] 
```

### 7.2 Film state machine (Kotlin-owned) 🔵

```mermaid
stateDiagram-v2
  [*] --> DEVELOPING: New film (U04)
  DEVELOPING --> READY: Contract signed (U08) · cast debited
  READY --> SHOOTING: Stage 1 started
  SHOOTING --> SHOOTING: take printed / reshoot (ledger SHOOT)
  SHOOTING --> POST: all 5 stages printed (rough cut)
  POST --> LOCKED: Final Cut Lock (U18) · finalizeShoot() once
  LOCKED --> PROMO: verdict revealed (U19)
  PROMO --> SCHEDULED: date + centres set (U24)
  LOCKED --> SCHEDULED: skip promotion
  SCHEDULED --> RUNNING: release day reached (clock)
  RUNNING --> RUNNING: weekly settlement (idempotent)
  RUNNING --> OUT: max day reached OR force-out (guarded)
  OUT --> [*]: rights paid · XP · talent re-priced already at LOCKED
```

Legacy mapping: `ready` = DEVELOPING/READY/SHOOTING/POST, `shootout` = LOCKED/PROMO/SCHEDULED, `running` = RUNNING, `out` = OUT.

### 7.3 Phase-by-phase table

| # | Phase | Screens | Player does | Engine does | Money | Time |
|---|---|---|---|---|---|---|
| 0 | Onboarding | N01, U00, U01, U02 | Pick avatar, banner | Create profile, ledger `STARTING_FUND ₹5 Cr`, clock epoch | +₹5 Cr | — |
| 1 | Develop | U04–U08 | Title, genre, budget, hire cast & crew, sign | Validate limits/availability, create film, 5×(a,b,c) scene costs, reserve | Cast − | 3–6 d |
| 2 | Pre-production | U09–U10 | Choose 5 scene cards, locations, variants | Store setup; compute story-fit hints | — | 1–2 d |
| 3 | Shoot | U11–U14, D01 | Cut cameras, hit marks, print/reshoot | Score takes (best-of), debit costs | Scene − | 5–8 d |
| 4 | Post | U15–U18 | Cut, music, VFX, screening, lock | `E=0.5C+0.3M+0.2V`, `P=−0.10+0.30E`, `finalizeShoot()` once | Post − | 3–4 d |
| 5 | Reveal | U19 | Watch verdict | Verdict, opening centres, crew re-pricing | — | 0 |
| 6 | Promote | U20–U23 | Book Web/TV/Posters | Buzz meter, campaign timers | Promo − | 7–21 d (passive) |
| 7 | Release | U24–U25 | Pick date, centres | Schedule, festival/rival factors | Centres − | lead 0–28 d |
| 8 | Run | U26–U28 | Watch, promote tap, force out | Run playback, weekly settlements | Collect + | 7–600 d (passive) |
| 9 | Close-out | Vault, N04, N08 | Review | Rights, XP, achievements, news | Rights + | — |

---

## 8. The 3D transition system (walk in / walk out) 🔵

**Requirement:** whenever the player moves between stages/rooms they *see their character walk into the room and walk out of it* (wireframe **U03**).

### 8.1 Mechanism: "door airlock"

1. The **Studio Lot** scene is always resident (street of 8 doors + upgrade board).
2. Player taps a door (or Guided mode auto-selects the next step). The avatar **auto-walks** along a NavMesh path (≈ 1.2 s) with a Cinemachine follow camera; hired cast trail behind (entourage, 1.2 m).
3. The door-open animation (0.8 s) hides the **additive load** of the room scene (Addressables `LoadSceneAsync`, activation allowed once the door animation reaches 70 %). If the load is slower than the animation, a short idle "footsteps in corridor" loop plays — **never a black loading screen**.
4. The camera cuts/dollies into the room (1.2 s); the avatar stops on the room's entry marker; the HUD fades in; ambience crossfades.
5. On **Confirm** (e.g., sign contract, lock final cut) the avatar walks to the room's exit door (≈ 2.5 s), the room unloads behind the closing door, and the **next required door glows** on the Lot.

### 8.2 Transition matrix (who walks where)

| From → To | Walk-in | Walk-out | Special |
|---|---|---|---|
| Lot → Office (U04) | Open door, desk visible | After contract (U08) | Contract pen close-up |
| Office → Casting Hall (U05) | Stage curtains part | After hiring | Candidates enter stage one by one |
| Casting → Storyboard (U09) | Corridor with film posters | After 5 cards | Cast trail sits at table |
| Storyboard → Set (U11) | Heavy studio door, "REC" light | After wrap | Crew set-up montage |
| **Set stage N → N+1** | Walk through the **set door** to the next environment (same airlock) | — | Environment swaps behind the door |
| Set → Editing (U15) | Dim corridor, monitors glow | After Final Cut Lock | — |
| Editing → Premiere curtain (U19) | Velvet curtain pull | → Marketing | Reveal |
| Marketing → Premiere Hall (U24) | Red-carpet foyer | After scheduling | — |
| Premiere night (U25) | Walk the red carpet with cast | Into theatre → Box Office Tower | Cinematic, skippable |
| Lot → Vault (U27) | Vault door spins open | After collect | Coin shower |

### 8.3 Timing, skipping, accessibility

Walk-in ≈ 3.2 s, walk-out ≈ 2.5 s. **Skip = 0.6 s** (tap anywhere): fast fade + teleport to the marker; players may set "Always skip" in Settings. Reduce-motion replaces camera dollies with cuts. The transition never changes game time (T1).

### 8.4 Technical notes

Persistent Lot + additive rooms; room prefabs expose `EntryMarker`, `ExitMarker`, `RoomHudRoot`; `RoomLoader` (Addressables, ref-counted); `DoorAirlock` prefab with Timeline; NavMesh per scene; **one avatar instance** is reparented between scenes (appearance recipe never reloaded); previous room is released only after `ExitDoorClosed`. Memory ceiling: Lot + one room + shared characters (see §3.3 budgets).

---

## 9. Screen-by-screen specification

> Conventions: wireframes are 800×360 landscape. **Red numbers** map to the *Element* rows. "Data in/out" lists what crosses the Kotlin boundary. All PNGs are generated from `tools/wireframes/` (Appendix B). Gallery: [`wireframes/index.html`](wireframes/index.html).

### 9.0 Navigation map

```mermaid
flowchart LR
  subgraph Unity["Unity 3D (31 screens)"]
    LOT["U02 Lot"] --> OFF["U04 Office"] --> CAST["U05-07 Casting"] --> CON["U08 Contract"] --> STORY["U09-10 Storyboard/Scout"]
    STORY --> SET["U11-14 Shooting"] --> EDIT["U15-18 Editing"] --> REV["U19 Reveal"] --> MKT["U20-23 Marketing"] --> PREM["U24-25 Premiere"] --> BO["U26 Box Office"] --> VAULT["U27 Vault"]
    LOT --> UPG["U29 Upgrades"]
    LOT --> PAUSE["U30 Pause"]
  end
  subgraph Native["Android native (19 screens)"]
    HUB["N02 Data Hub"] --> LIB["N03 Library"] --> REP["N04 Report"] --> RUN["N05 Run analytics"]
    HUB --> TAL["N06-07 Talent"]
    HUB --> STA["N08 Stats"] --> LB["N13 Leaderboards"]
    HUB --> FIN["N09 Ledger"]
    HUB --> MORE["N10-N19 News · Theatres · Posters · Rewards · Profile · Settings · Sync · Notifications · About"]
  end
  LOT -- "phone prop" --> HUB
  PAUSE -- "Data Hub" --> HUB
  BO -- "Analytics" --> RUN
  CAST -- "Browse full list" --> TAL
  HUB -- "To Studio / deep link" --> LOT
```

### A · Boot & onboarding

#### U00 · Boot & Loading

`Unity 3D` · Room/surface: **Splash** · [HTML wireframe](wireframes/html/U00.html)

![U00 Boot & Loading](wireframes/png/U00.png)

**Purpose.** Cold start: Unity player boots, the Kotlin game-core loads the save, the clock is reconciled, the Studio Lot is pre-loaded behind the splash.

| # | Element / interaction |
|---|---|
| 1 | Animated clapperboard logo (first render of the 3D world) |
| 2 | Progress bar fed by real init steps (core init → save restore → clock catch-up → Lot Addressables) |
| 3 | Rotating tip line (includes the time rule) |

**Data in/out:** Reads: save metadata, last wall-clock anchor. Writes: nothing.  
**Game time:** 0 days (≤ 4 s target)  
**Next:** U02 Studio Lot (returning) · N01 Consent (first run)

#### U01 · Producer Setup (Avatar Selection)

`Unity 3D` · Room/surface: **Dressing room** · [HTML wireframe](wireframes/html/U01.html)

![U01 Producer Setup (Avatar Selection)](wireframes/png/U01.png)

**Purpose.** First character-selection moment: the player picks the 3D producer avatar who will physically walk through every room.

| # | Element / interaction |
|---|---|
| 1 | Swipeable 3D avatar carousel (6 base rigs × outfits); the chosen avatar is used in every door transition |
| 2 | Name and studio banner (the only typing in the game besides title/logline) |
| 3 | Outfit and banner colour (cosmetic; banner colour tints posters and the Lot signboard) |
| 4 | Starting wallet and clock start (Day 1) |

**Data in/out:** Writes: StudioProfile, AvatarProfile, initial ledger entry (STARTING_FUND ₹5 Cr), clock epoch.  
**Game time:** 0 days (setup is free)  
**Next:** U02 Studio Lot (guided tour on)

#### U02 · Studio Lot (Hub World)

`Unity 3D` · Room/surface: **Studio Lot** · [HTML wireframe](wireframes/html/U02.html)

![U02 Studio Lot (Hub World)](wireframes/png/U02.png)

**Purpose.** The always-loaded 3D hub. Every room is a door on this street; the sky runs a full day/night cycle once per real minute (= one game day).

| # | Element / interaction |
|---|---|
| 1 | Eight room doors (Office, Casting, Storyboard, Set, Edit, Marketing, Premiere, Vault); the next logical step glows |
| 2 | Guided hint: pill that names the next action for the oldest film that needs the player |
| 3 | Pipeline pins: one chip per film (stage / promo day / run day); tap = walk to that room |
| 4 | Native hand-off buttons: Data Hub (N02) and Studio Upgrades (U29) |
| 5 | Studio level + XP and day/night sun arc |
| 6 | Producer avatar with the hired cast trailing behind |

**Data in/out:** Reads: pipeline snapshot, clock, wallet, level. Sends: ENTER_ROOM(roomId). Never writes.  
**Game time:** Clock runs (1 min = 1 day); sky cycle = 60 s  
**Next:** U03 → any room · N02 Data Hub

#### U03 · 3D Door Transition (Walk In / Walk Out)

`Unity 3D` · Room/surface: **Every room** · [HTML wireframe](wireframes/html/U03.html)

![U03 3D Door Transition (Walk In / Walk Out)](wireframes/png/U03.png)

**Purpose.** The signature transition. The producer avatar is seen walking to a door, entering the room, and walking out when the task is confirmed. A door "airlock" hides additive scene loading.

| # | Element / interaction |
|---|---|
| 1 | Auto-walk along a NavMesh path, third-person follow camera; cast entourage follows at 1.2 m |
| 2 | Door-open animation + light spill; room scene loads additively behind the door (airlock) |
| 3 | Camera cut/dolly into the room; room HUD fades in; ambient track crossfades |
| 4 | Exit: avatar walks back out; the next required door glows; Guided mode can auto-continue |

**Data in/out:** Bridge: ENTER_ROOM / ROOM_READY / EXIT_ROOM. No state written until the room confirms.  
**Game time:** Walk-in ≈ 3.2 s, walk-out ≈ 2.5 s; skip = 0.6 s (does not change game time)  
**Next:** Any room

#### N01 · Consent, Sign-in & Permissions

`Android native` · Room/surface: **First-run dialogs** · [HTML wireframe](wireframes/html/N01.html)

![N01 Consent, Sign-in & Permissions](wireframes/png/N01.png)

**Purpose.** Native first-run sequence shown before the Unity world on a fresh install (and from Settings later).

| # | Element / interaction |
|---|---|
| 1 | Welcome and local-first statement |
| 2 | Play Games sign-in (optional; guest allowed) |
| 3 | Notification permission with purpose text |
| 4 | Consent/Data-Safety summary matching the Play Console form |

**Data in/out:** Writes: DataStore flags (consentShown, signedIn). No game data.  
**Game time:** 0 days  
**Next:** U00 → U01

### B · Develop

#### U04 · Producer's Office — New Film

`Unity 3D` · Room/surface: **Office** · [HTML wireframe](wireframes/html/U04.html)

![U04 Producer's Office — New Film](wireframes/png/U04.png)

**Purpose.** Creates the film shell: title, genre, budget. Replaces the legacy "basics" tab and adds genre as a first-class attribute.

| # | Element / interaction |
|---|---|
| 1 | Title field (only mandatory typing) |
| 2 | Primary genre (15) + optional secondary tags; drives suggested scene cards and environments |
| 3 | Tone tags (Mass / Emotional / Dark …) bias scene-card fit |
| 4 | Budget slider in ₹ Cr, capped by wallet (Indian grouping on long-press) |
| 5 | Optional logline (140 chars, no scoring; shown on posters/news) |
| 6 | Checks panel (funds, free production slot) and the single forward action |

**Data in/out:** Writes (on Next): Movie(state=DEVELOPING, genre, tags, budget). No money moves yet.  
**Game time:** Clock runs; no time cost  
**Next:** U05 Casting Hall

#### U05 · Casting Hall — Lead Audition (Character Selection)

`Unity 3D` · Room/surface: **Casting Hall** · [HTML wireframe](wireframes/html/U05.html)

![U05 Casting Hall — Lead Audition (Character Selection)](wireframes/png/U05.png)

**Purpose.** Primary character-selection scene. Candidates walk onto the audition stage one by one; the player swipes the 3D carousel and hires.

| # | Element / interaction |
|---|---|
| 1 | Role tabs for all seven roles (legacy limits: up to 3 director/actor/actress/writer/music, 1 cine, 1 editor) |
| 2 | Centre candidate performs an idle/pose loop; neighbours are lower-LOD; swipe or ◀ ▶ |
| 3 | Info plate: grade, rating trend, rate, P/L, films/hits, availability, genre strength |
| 4 | "Hire as primary ★" makes the explicit primary (fixes legacy last-checked quirk) |
| 5 | Screen test: 10 s clip that reveals chemistry hints (unlocks at Lv 2) |
| 6 | Running cast-cost vs budget; hand-off to the native catalogue for sort/filter-heavy browsing |

**Data in/out:** Reads: CrewSeed + CrewState (rate, rating), availability rules. Sends: CAST_BROWSE_REQUEST / HIRE_CONFIRM. Kotlin validates limits and funds.  
**Game time:** No time cost (clock runs)  
**Next:** U06 · U07 · U08

#### U06 · Casting Hall — Lead Pair & Chemistry

`Unity 3D` · Room/surface: **Casting Hall** · [HTML wireframe](wireframes/html/U06.html)

![U06 Casting Hall — Lead Pair & Chemistry](wireframes/png/U06.png)

**Purpose.** Hero and heroine stand together so the player sees chemistry as a visible, understandable bonus (not hidden maths).

| # | Element / interaction |
|---|---|
| 1 | Hero card (rate, rating, genre strengths, availability) |
| 2 | Chemistry meter from past pairings + genre match; feeds crewFit in scene scoring |
| 3 | Heroine card |
| 4 | Hire pair / swap one member without leaving the scene |

**Data in/out:** Reads: pairing history (CrewState.pairs), genre tags. Chemistry shown = value Kotlin uses (no hidden modifier).  
**Game time:** No time cost  
**Next:** U07 Technical crew

#### U07 · Casting Hall — Technical Crew Wall

`Unity 3D` · Room/surface: **Casting Hall** · [HTML wireframe](wireframes/html/U07.html)

![U07 Casting Hall — Technical Crew Wall](wireframes/png/U07.png)

**Purpose.** Music director, cinematographer, editor and writer are picked from a framed "wall of portraits" (denser roles use this view instead of the audition stage).

| # | Element / interaction |
|---|---|
| 1 | Column per role with three suggested portraits (filter by genre fit); scroll for more |
| 2 | Selected frames glow gold; selection limits enforced by Kotlin |
| 3 | Budget bar: cast cost vs budget (remaining for scenes + reserve) |
| 4 | Forward to contract |

**Data in/out:** Same bridge messages as U05. Technical crew skills feed Editing (editor), Sound (music) and Shoot (cine).  
**Game time:** No time cost  
**Next:** U08 Contract

#### U08 · Contract Signing ("Make Sure")

`Unity 3D` · Room/surface: **Office** · [HTML wireframe](wireframes/html/U08.html)

![U08 Contract Signing ("Make Sure")](wireframes/png/U08.png)

**Purpose.** Final confirmation of cast, crew and costs. Cast cost is debited here (legacy: at creation).

| # | Element / interaction |
|---|---|
| 1 | Itemised contract: cast & crew lines (tap to expand all credits) |
| 2 | Scene budget and the **reserve** (the 4 legacy scene rows that were never spent now fund Editing and Promotion) |
| 3 | Wallet before/after; optional co-director note |
| 4 | Sign: one transactional use-case; walks the avatar out of the office |

**Data in/out:** Writes (single Room transaction): Movie(state=READY), CastCredit×n, SceneCost schedule (5×a,b,c), reserve, ledger CAST −₹2.6 Cr, news item.  
**Game time:** No time cost; starts the film's production clock stamp (devDay)  
**Next:** U03 → U09 Storyboard

#### U09 · Storyboard Room (Scene Cards per Stage)

`Unity 3D` · Room/surface: **Storyboard Room** · [HTML wireframe](wireframes/html/U09.html)

![U09 Storyboard Room (Scene Cards per Stage)](wireframes/png/U09.png)

**Purpose.** Implements the "Approach V2" beat cards in 3D: one card per beat, dealt per genre, with beat-fit and continuity shown as simple hints.

| # | Element / interaction |
|---|---|
| 1 | Five pinned beat panels (Intro, First Half, Interval, Second Half, Climax); tap to focus |
| 2 | Chosen card per beat with fit pips and arrows showing story continuity |
| 3 | Three dealt cards for the focused beat with risk and cost modifier (safe −10 %, bold +15 %) |
| 4 | Contextual explanation (why these cards) |
| 5 | Live story-score hint (never the final score) |
| 6 | Next: location scout |

**Data in/out:** Writes: StageCardChoice(movieId, stage, cardId). Reads: scene-card catalogue, genre tags.  
**Game time:** No time cost  
**Next:** U10 Location Scout

#### U10 · Location Scout (Environment Select)

`Unity 3D` · Room/surface: **Storyboard Room** · [HTML wireframe](wireframes/html/U10.html)

![U10 Location Scout (Environment Select)](wireframes/png/U10.png)

**Purpose.** Selects the environment for each stage from the 120-preset catalogue; 3–6 recommendations are shown, never the full list at once.

| # | Element / interaction |
|---|---|
| 1 | Recommended environments filtered by genre + stage + card tags; "Random" and full-catalogue escape hatches |
| 2 | 3D live preview of the environment with the stage's characters |
| 3 | Variant selectors (time, weather, lighting, crowd, dressing) — data-driven, no extra authored scenes |
| 4 | Camera presets available in this set |
| 5 | Lock the location; repeat per stage (or "Apply to all") |

**Data in/out:** Writes: StageSetup(movieId, stage, environmentId, variants). Locations cost nothing (prior design rule).  
**Game time:** No time cost  
**Next:** U11 Shooting Floor

### C · Shoot

#### U11 · Shooting Floor — Stage Select (Clapperboard)

`Unity 3D` · Room/surface: **Shooting Floor** · [HTML wireframe](wireframes/html/U11.html)

![U11 Shooting Floor — Stage Select (Clapperboard)](wireframes/png/U11.png)

**Purpose.** Progress board for the five legacy scene groups, shown as a giant clapperboard. When all five are ✓ a "Wrap party" cutscene plays and the film moves to Editing.

| # | Element / interaction |
|---|---|
| 1 | Clapperboard header (cast call sheet appears on tap) |
| 2 | Five stage tiles: status ✓ / ● / ○, best rating so far, takes used, cost of next take |
| 3 | Context line: card, environment, variants, take costs a/b/c (legacy 1× / 2× / 3.5×) |
| 4 | Go to set (walk-in transition) and shoot-mode switch (Classic / Direct / Auto-Direct) |
| 5 | Running scene spend and game day |

**Data in/out:** Reads: Movie, StageSetup, SceneTake best. Money shown is read-only; take cost is debited when the take is committed.  
**Game time:** Each take ≈ 1 game day of real play  
**Next:** U12 Direct · U14 Classic/Auto → U15 Editing

#### U12 · Shoot — Direct Mode (Live Take, Moving Characters)

`Unity 3D` · Room/surface: **Shooting Floor · Set** · [HTML wireframe](wireframes/html/U12.html)

![U12 Shoot — Direct Mode (Live Take, Moving Characters)](wireframes/png/U12.png)

**Purpose.** The core interactive scene. Characters move dynamically on authored choreography (walk-in, circle, clash, fall, rise); the player live-cuts cameras and hits marks.

| # | Element / interaction |
|---|---|
| 1 | Beat progress; each beat has a mark window and a "best camera" set |
| 2 | Four live-cut camera buttons (preview thumbs); cutting to a fitting camera at the right beat scores camera points |
| 3 | Hero and villain follow different paths (gold / red dashed trails) generated from the choreography + seeded variation; extras wander and react |
| 4 | Timing meter: sweet-spot zone, ◆ = mark pulses; ACTION must land in the zone |
| 5 | Pause / Auto-Direct / Exit (exit keeps committed state, uncommitted take is discarded) |
| 6 | ACTION: commits the key moment (haptic + flash) |
| 7 | Entry path of the secondary character (door) — shows entrances are animated, not static |

**Data in/out:** Sends: START_SHOOTING(sceneId, env, cast, cams, seed). Receives: TAKE_COMPLETED(cameraCuts[], marks[], timingAccuracy). Kotlin scores and debits.  
**Game time:** One take ≈ 40–70 s real time ≈ 1 game day  
**Next:** U13 Take Result

#### U13 · Take Result — Dailies (Print / Reshoot)

`Unity 3D` · Room/surface: **Shooting Floor · Screening corner** · [HTML wireframe](wireframes/html/U13.html)

![U13 Take Result — Dailies (Print / Reshoot)](wireframes/png/U13.png)

**Purpose.** Shows the validated take score with an understandable breakdown, then the Print or Reshoot decision. Score is shown only after Kotlin commits it.

| # | Element / interaction |
|---|---|
| 1 | Final rating 1–10 (same scale as legacy) and the five weighted components |
| 2 | Editor one-liner (data-driven hint to improve next take) |
| 3 | Cost lines with exact reshoot price (1× → 2× → 3.5×); 5 s undo window after confirm |
| 4 | Print (keeps best) or Reshoot (new seed, new choreography variation) |
| 5 | Best-of-takes reminder (legacy rule) |

**Data in/out:** Receives validated TakeResult from Kotlin; writes SceneTake, ledger SHOOT −cost, advances stage when printed.  
**Game time:** Reading = 0 days; reshoot = +1 game day of play  
**Next:** U11 (next stage) or U12 (reshoot)

#### U14 · Shoot — Classic and Auto-Direct Variants

`Unity 3D` · Room/surface: **Shooting Floor · Set** · [HTML wireframe](wireframes/html/U14.html)

![U14 Shoot — Classic and Auto-Direct Variants](wireframes/png/U14.png)

**Purpose.** The two non-interactive alternatives, kept so parity, accessibility and quick play are preserved. Both still use the 3D set and moving characters as presentation.

| # | Element / interaction |
|---|---|
| 1 | Classic: one Shoot button, claps, number roll — exact legacy distribution (parity tests) |
| 2 | Auto-Direct: choreography auto-plays; timing/camera resolved by the player's rolling skill average + luck |
| 3 | Classic action button |
| 4 | Auto-Direct progress; can be cancelled before commit |

**Data in/out:** Classic uses GameRng (seeded per movie); Auto-Direct passes mode=AUTO to the bridge.  
**Game time:** 1 take ≈ 20–30 s ≈ 0.4 day  
**Next:** U13 Take Result

#### D01 · Choreography Plan — "Interval Confrontation" (top-down)

`Design diagram` · Room/surface: **Authoring spec** · [HTML wireframe](wireframes/html/D01.html)

![D01 Choreography Plan — "Interval Confrontation" (top-down)](wireframes/png/D01.png)

**Purpose.** Design diagram (not a player screen) that shows how a scene is authored so characters move dynamically: waypoints, clips, marks, camera positions and per-beat best cameras.

| # | Element / interaction |
|---|---|
| 1 | Authoring data attached to every scene card (waypoints, clips, marks, best cameras, seed variation) |
| 2 | Beat timeline (entry → circle → clash → resolve) = 30 s of authored action |
| 3 | Character paths: Hero (gold) and Villain (red) with timestamps and a mark point |
| 4 | Extras / crowd rules |

**Data in/out:** Stored as JSON/ScriptableObject in content/scenes/*.json (see §8 of the document).  
**Game time:** Authoring-time only  
**Next:** —

### D · Post-production

#### U15 · Editing Room — Cut

`Unity 3D` · Room/surface: **Editing Room** · [HTML wireframe](wireframes/html/U15.html)

![U15 Editing Room — Cut](wireframes/png/U15.png)

**Purpose.** Players "enter the editing room" (3D walk-in) and assemble the final cut from the best takes of the five stages.

| # | Element / interaction |
|---|---|
| 1 | Timeline of five reels sized by runtime; each reel shows its best-take colour |
| 2 | Trim handles: drag to hit the target runtime (mini-game, 2–3 drags) |
| 3 | Runtime meter vs sweet spot + cut-quality score C (0–1) |
| 4 | Pace preset per reel (Tight / Balanced / Indulgent: runtime vs impact trade-off) |
| 5 | Preview monitor with the real printed takes playing back |
| 6 | Editor crew member contributes a small bonus to C |

**Data in/out:** Writes: PostProduction.cut(C, runtime, paces). Reads: SceneTake best, editor CrewState.  
**Game time:** ≈ 1 game day  
**Next:** U16 Sound Booth

#### U16 · Editing Room — Sound Booth (BGM & Music)

`Unity 3D` · Room/surface: **Editing Room** · [HTML wireframe](wireframes/html/U16.html)

![U16 Editing Room — Sound Booth (BGM & Music)](wireframes/png/U16.png)

**Purpose.** BGM/music selection: one track per stage plus a title song. Mood match against the stage card and the music director's skill produce the Music Fit.

| # | Element / interaction |
|---|---|
| 1 | Mood filter and track list with preview playback |
| 2 | Six lanes (5 stages + title song); drag a track onto a lane |
| 3 | Mixing console (levels per lane, dialogue duck); cosmetic but audible |
| 4 | Music Fit score M (0–1): mood vs scene mood, director rating, genre fit |
| 5 | Preview full mix against the cut |

**Data in/out:** Writes: PostProduction.sound(M, trackIds[6], levels). Reads: music catalogue, music director CrewState. Tracks must be licensed/original.  
**Game time:** ≈ 1 game day  
**Next:** U17 VFX Bay

#### U17 · Editing Room — VFX Bay

`Unity 3D` · Room/surface: **Editing Room** · [HTML wireframe](wireframes/html/U17.html)

![U17 Editing Room — VFX Bay](wireframes/png/U17.png)

**Purpose.** VFX purchase and assignment: weather, impact, slow-mo, sci-fi/fantasy packs, with a live preview on the real take.

| # | Element / interaction |
|---|---|
| 1 | Pack grid with tier (Basic/Pro/Premium) and price; higher tiers unlock with studio level and the VFX Unit upgrade |
| 2 | Live preview of the pack on the chosen stage clip |
| 3 | Assignment per stage; Climax weighs most; budget meter vs reserve |
| 4 | Forward to screening |

**Data in/out:** Writes: PostProduction.vfx(V, packs per stage), ledger VFX −cost. Particle caps by quality tier.  
**Game time:** ≈ 1 game day  
**Next:** U18 Screening

#### U18 · Editing Room — Screening & Final Cut Lock

`Unity 3D` · Room/surface: **Editing Room · Screening** · [HTML wireframe](wireframes/html/U18.html)

![U18 Editing Room — Screening & Final Cut Lock](wireframes/png/U18.png)

**Purpose.** Test screening with a live audience reaction graph; combines Cut/Music/VFX into the post-production modifier and locks the cut. Replaces the legacy "shoot-out" trigger.

| # | Element / interaction |
|---|---|
| 1 | Audience reaction curve (Audience Test, G3) shows where to improve before locking |
| 2 | Component recap and the polish modifier P = −0.10 + 0.30·E applied to the 0–5 rating; projected verdict band (±1 tier) |
| 3 | Lock Final Cut: idempotent `finalizeShoot()` (verdict, crew re-pricing, box-office model, release plan) |
| 4 | Audience silhouettes react (laugh/cheer) in 3D |

**Data in/out:** Writes: PostProduction.locked, Movie.rateAvgFinal; runs engine finalizeShoot() once (guarded by state).  
**Game time:** ≈ 1 game day  
**Next:** U19 Verdict Reveal

#### U19 · Verdict Reveal (Wrap & Reveal)

`Unity 3D` · Room/surface: **Premiere Hall (curtain)** · [HTML wireframe](wireframes/html/U19.html)

![U19 Verdict Reveal (Wrap & Reveal)](wireframes/png/U19.png)

**Purpose.** The dramatic reveal after Final Cut Lock: star count, stamped verdict, opening centres and crew re-pricing. Skippable, ≤ 3 s of reveal.

| # | Element / interaction |
|---|---|
| 1 | Animated star fill to the final 0–5 rating (legacy rateavg + polish) |
| 2 | Verdict stamp (10 tiers, DISASTER … INDUSTRY HIT) with haptics |
| 3 | Opening centres from the actual-spend bracket (legacy table) |
| 4 | Crew value deltas (point table from legacy; fixes configurable) |
| 5 | Forward to promotions, or open the film report natively |

**Data in/out:** Displays engine output; reads Movie.result, rel_cent, crew deltas. News item "Shooting completed" generated.  
**Game time:** 0 days  
**Next:** U20 Marketing Room · N04 Film Report

### E · Market & release

#### U20 · Marketing Room (Promotion Hub)

`Unity 3D` · Room/surface: **Marketing Room** · [HTML wireframe](wireframes/html/U20.html)

![U20 Marketing Room (Promotion Hub)](wireframes/png/U20.png)

**Purpose.** Hub for the three promotion channels (Web, TV, Posters) with the Buzz thermometer and release countdown.

| # | Element / interaction |
|---|---|
| 1 | Web station (laptop): trailer and social campaigns |
| 2 | TV station: spots, interviews, song promos |
| 3 | Poster wall: poster composer + city hoardings |
| 4 | Buzz thermometer (0–100) with predicted effect on opening |
| 5 | Countdown to the scheduled release date (game calendar) |
| 6 | Campaign slots and the reserve still available |

**Data in/out:** Reads: PromoCampaign[], Buzz, reserve. Writes: none (stations write).  
**Game time:** Campaigns run in game days; hub = 0  
**Next:** U21 · U22 · U23 → U24

#### U21 · Promotions — Web Campaign

`Unity 3D` · Room/surface: **Marketing Room · Web station** · [HTML wireframe](wireframes/html/U21.html)

![U21 Promotions — Web Campaign](wireframes/png/U21.png)

**Purpose.** Web/social promotion: build a trailer from the film's own best takes, choose platforms, launch a timed campaign.

| # | Element / interaction |
|---|---|
| 1 | Trailer builder: pick three shots (uses real stage ratings); quality decides viral chance |
| 2 | Platform tags, duration (days), cost (% of budget), expected Buzz |
| 3 | Campaign slot and channel level |
| 4 | Launch: debits ledger PROMO and starts a campaign that runs in game days (also offline) |

**Data in/out:** Writes: PromoCampaign(channel=WEB, startDay, endDay, buzzPlanned), ledger PROMO.  
**Game time:** Campaign 3–7 game days (3–7 real minutes), no player waiting required  
**Next:** U20

#### U22 · Promotions — TV Campaign

`Unity 3D` · Room/surface: **Marketing Room · TV station** · [HTML wireframe](wireframes/html/U22.html)

![U22 Promotions — TV Campaign](wireframes/png/U22.png)

**Purpose.** TV promotion in a 3D studio: book weekly time slots and content (ads, interviews, song promos). Biggest Buzz, highest cost.

| # | Element / interaction |
|---|---|
| 1 | Slot grid (time-of-day × weekday in the game calendar); prime time reaches more |
| 2 | Content picks reuse game data (cast, song, making-of) |
| 3 | Reach/cost/Buzz preview with channel synergy |
| 4 | Book: ledger PROMO + timed campaign |

**Data in/out:** Writes: PromoCampaign(channel=TV, slots[]), ledger PROMO.  
**Game time:** Campaign 5–10 game days  
**Next:** U20

#### U23 · Promotions — Posters & Hoardings

`Unity 3D` · Room/surface: **Marketing Room · Poster wall** · [HTML wireframe](wireframes/html/U23.html)

![U23 Promotions — Posters & Hoardings](wireframes/png/U23.png)

**Purpose.** Poster studio and city hoardings. The poster is composed in Unity (RenderTexture → PNG) with the legacy randomised look; hoardings are the promotion effect.

| # | Element / interaction |
|---|---|
| 1 | Three randomised layouts (background, fonts, cut-outs as in legacy poster-v2) |
| 2 | Main poster preview (1000×1500 export, share/save) |
| 3 | Language and text blocks (legacy fields) |
| 4 | City hoardings coverage using the 18 large-theatre cities |
| 5 | Print & post: ledger PROMO, saves PosterAsset(main) |

**Data in/out:** Writes: PosterAsset(main, layoutSeed), PromoCampaign(channel=POSTER), ledger PROMO. Gallery is native (N12).  
**Game time:** Hoardings run until release + 7 days  
**Next:** U20 → U24

#### U24 · Premiere Hall — Release Planner

`Unity 3D` · Room/surface: **Premiere Hall** · [HTML wireframe](wireframes/html/U24.html)

![U24 Premiere Hall — Release Planner](wireframes/png/U24.png)

**Purpose.** Chooses the release date from the game calendar and the number of centres; merges legacy "release / add centres" with release slots (G6).

| # | Element / interaction |
|---|---|
| 1 | Calendar wall: festivals (opening boost), AI rival releases (clash penalty), your selected day |
| 2 | Centre planner: base from spend bracket + Buzz bonus + manual add/pull-out; cost and wallet-after |
| 3 | Projection: expected verdict, run length in game days and real time |
| 4 | Distributors placeholder (legacy tab) unlocks as a real mechanic at Lv 10 (G10) |
| 5 | Schedule (date in future) or Release now |

**Data in/out:** Writes: ReleasePlan(plannedDay, centres, extra), ledger CENTRES −cost; state SCHEDULED.  
**Game time:** Scheduling lead time 0–28 game days  
**Next:** U25 Premiere Night on the release day

#### U25 · Premiere Night (Release Cinematic)

`Unity 3D` · Room/surface: **Premiere Hall · Red carpet** · [HTML wireframe](wireframes/html/U25.html)

![U25 Premiere Night (Release Cinematic)](wireframes/png/U25.png)

**Purpose.** Short celebratory cutscene on the actual release day: the producer and the film's cast walk the red carpet; the marquee lights up with the title.

| # | Element / interaction |
|---|---|
| 1 | Marquee uses the film title and banner colour |
| 2 | Producer and cast (the same 3D characters used in shooting) arrive in order of billing |
| 3 | Skip button (≤ 6 s total), never blocks the clock |
| 4 | Camera flashes / crowd VFX (instanced) |

**Data in/out:** Triggers: state SCHEDULED → RUNNING (once); plays only if app is in foreground on release day, otherwise summarised in "While you were away".  
**Game time:** 0 days  
**Next:** U26 Box Office Live

#### U26 · Box Office Live (Theatre District)

`Unity 3D` · Room/surface: **Box Office Tower** · [HTML wireframe](wireframes/html/U26.html)

![U26 Box Office Live (Theatre District)](wireframes/png/U26.png)

**Purpose.** The live run as a 3D city skyline: each lit window is a theatre centre; the marquee shows title and milestone; counters tick in real time (1 min = 1 day).

| # | Element / interaction |
|---|---|
| 1 | Collection odometer in Indian grouping; today's collection and next weekly settlement |
| 2 | Centres counter + decay sparkline (windows go dark as centres drop) |
| 3 | Day counter (target max days) and elapsed real clock |
| 4 | Actions: native analytics, Promote tap (G7), Fast-forward ticket, Force out |
| 5 | Marquee/poster swaps at 25/50/75/100/150/175 days |

**Data in/out:** Reads: RunState(day) from Kotlin (interpolated legacy buckets); weekly settlement events. Writes: none.  
**Game time:** Run lasts 7–600 game days = 7 min – 10 h real, runs while app is closed  
**Next:** U27 Vault (weekly) · U28 milestone

#### U27 · Revenue Vault (Revenue Generation)

`Unity 3D` · Room/surface: **Revenue Vault** · [HTML wireframe](wireframes/html/U27.html)

![U27 Revenue Vault (Revenue Generation)](wireframes/png/U27.png)

**Purpose.** Where money is generated and credited. Weekly settlements (every 7 game days = 7 real minutes) replace the legacy single credit at run end; ancillary rights add small extra streams.

| # | Element / interaction |
|---|---|
| 1 | Settlement table by week: idempotent ledger keys COLLECT:{movie}:{week} |
| 2 | Revenue streams: theatrical (legacy), music rights, TV/OTT rights (caps keep the economy near legacy) |
| 3 | Payout mode: Weekly (default) or At end (legacy parity) |
| 4 | Coin-pile animation and collect (auto when entering after time away) |

**Data in/out:** Writes: ledger entries via engine; RevenueSettlement rows. Offline catch-up credits every missed week in order.  
**Game time:** Every 7 game days  
**Next:** U26 · N09 Finance (native ledger)

#### U28 · Milestone Celebration & Force-Out

`Unity 3D` · Room/surface: **Box Office Tower (modals)** · [HTML wireframe](wireframes/html/U28.html)

![U28 Milestone Celebration & Force-Out](wireframes/png/U28.png)

**Purpose.** Two overlays on the live run: the jubilee celebration (25/50/75/100/150/175 days) and the guarded force-out confirmation.

| # | Element / interaction |
|---|---|
| 1 | Milestone banner: poster variant, XP, share |
| 2 | Force-out dialog with exact consequences (what is credited, what is forfeited) |
| 3 | Confirm button; the use-case is idempotent (fixes legacy double-credit) |

**Data in/out:** Milestone: writes XP + PosterAsset(variant). Force-out: engine forceOut(movieId) → settlements + state OUT.  
**Game time:** 0 days  
**Next:** U26 / U27

### F · Progression

#### U29 · Studio Upgrades & Level (Expansion Board)

`Unity 3D` · Room/surface: **Studio Lot · Upgrade board** · [HTML wireframe](wireframes/html/U29.html)

![U29 Studio Upgrades & Level (Expansion Board)](wireframes/png/U29.png)

**Purpose.** The long-term money sink and progression board (G13): upgrades with capped effects, XP level, and what the next level unlocks.

| # | Element / interaction |
|---|---|
| 1 | Six upgrade lines, 5 levels each; effects are capped so the base economy stays comparable |
| 2 | Level, XP, and production-slot status |
| 3 | Preview of the next unlock (channels, locations, tiers) |
| 4 | Upgrade purchase (ledger UPGRADE) |

**Data in/out:** Writes: StudioUpgrade rows, XP; ledger UPGRADE. Static: upgrade catalogue JSON.  
**Game time:** 0 days; some upgrades take build days (e.g. 3 game days)  
**Next:** U02

#### U30 · Pause / Quick Menu

`Unity 3D` · Room/surface: **Overlay (any room)** · [HTML wireframe](wireframes/html/U30.html)

![U30 Pause / Quick Menu](wireframes/png/U30.png)

**Purpose.** Overlay available everywhere. Pausing never stops the world clock (it is wall-clock based); it only pauses animation and timing challenges.

| # | Element / interaction |
|---|---|
| 1 | Resume / return to Lot (uncommitted takes are discarded safely) |
| 2 | Hand-off to native Data Hub, and quick toggles |
| 3 | Reminder of the clock rule |

**Data in/out:** No writes. Sends: OPEN_NATIVE(DATA_HUB), EXIT_ROOM.  
**Game time:** 0 days  
**Next:** Any

### G · Native data hub

#### N02 · Data Hub Home

`Android native` · Room/surface: **Native · Hub** · [HTML wireframe](wireframes/html/N02.html)

![N02 Data Hub Home](wireframes/png/N02.png)

**Purpose.** Landing page of the native data module (opened from the Lot phone, pause menu or a notification). Landscape two-pane layout with navigation rail.

| # | Element / interaction |
|---|---|
| 1 | Wallet and net worth (Σ ledger) |
| 2 | Studio level/XP |
| 3 | Hit ratio donut (legacy: rating > 3 ÷ released) |
| 4 | World clock and time rule |
| 5 | Pipeline table with next action (deep-links back to the exact Unity room) |
| 6 | "While you were away" summary generated from the engine catch-up |

**Data in/out:** Reads: Room (Movie, Ledger, Studio). Sends: ENTER_ROOM deep links.  
**Game time:** n/a (clock runs)  
**Next:** N03–N19 · back to U02

#### N03 · Film Library

`Android native` · Room/surface: **Native · Library** · [HTML wireframe](wireframes/html/N03.html)

![N03 Film Library](wireframes/png/N03.png)

**Purpose.** All films in all states with filter, sort and search (replaces mydata / myreleaseddata / readyfor* lists).

| # | Element / interaction |
|---|---|
| 1 | State filter segments and sort/search |
| 2 | Table: state, verdict, budget, collection, P/L; row = film |
| 3 | Preview pane with poster and deep links (report / walk to the room) |

**Data in/out:** Reads: Room (Movie, ReleasePlan, Ledger).  
**Game time:** n/a  
**Next:** N04 Film Report

#### N04 · Film Report (Graphs)

`Android native` · Room/surface: **Native · Library** · [HTML wireframe](wireframes/html/N04.html)

![N04 Film Report (Graphs)](wireframes/png/N04.png)

**Purpose.** Full report for one film with graphs (replaces movie.php): result, curves, cost breakdown, credits and the production timeline in game days.

| # | Element / interaction |
|---|---|
| 1 | Poster, verdict, stars, review triplet r1–r3 |
| 2 | Cumulative collection curve (from bucket model, to max day) |
| 3 | Stacked cost breakdown: cast, shoot, post, promo, centres |
| 4 | Credits with re-pricing deltas |
| 5 | Production timeline (days per phase) |

**Data in/out:** Reads: Movie, ReleasePlan.bucketsJson, SceneTake, PostProduction, PromoCampaign, Ledger.  
**Game time:** n/a  
**Next:** N05 Run Analytics

#### N05 · Run Analytics

`Android native` · Room/surface: **Native · Library** · [HTML wireframe](wireframes/html/N05.html)

![N05 Run Analytics](wireframes/png/N05.png)

**Purpose.** Box-office analytics for a running or finished film (opened from U26).

| # | Element / interaction |
|---|---|
| 1 | Daily collection from interpolated buckets |
| 2 | Centres step chart (legacy milestone drops) |
| 3 | Weekly settlement bars (each = one ledger entry) |
| 4 | Buzz curve and hype-gap indicator |

**Data in/out:** Reads: engine runState(day) snapshots + Ledger.  
**Game time:** Live: refreshes every game day (60 s)  
**Next:** U26

#### N06 · Talent Catalogue

`Android native` · Room/surface: **Native · Talent** · [HTML wireframe](wireframes/html/N06.html)

![N06 Talent Catalogue](wireframes/png/N06.png)

**Purpose.** Data-heavy browser for all seven roles + producers (replaces list*.php). Also opened from the Casting Hall to sort/filter and return picked IDs.

| # | Element / interaction |
|---|---|
| 1 | Role tabs (8 lists) |
| 2 | Availability filter (Pending/Flop/All per legacy), grade chips, search, sort |
| 3 | Sortable table with rating, rate, P/L (computed live), films, hits, trend arrow |

**Data in/out:** Reads: CrewSeed + CrewState. Returns CAST_SELECTED to Unity when opened from U05.  
**Game time:** n/a  
**Next:** N07 Talent Profile

#### N07 · Talent Profile

`Android native` · Room/surface: **Native · Talent** · [HTML wireframe](wireframes/html/N07.html)

![N07 Talent Profile](wireframes/png/N07.png)

**Purpose.** One person's career: rate trend, result distribution, hit ratio, filmography (replaces actor.php, director.php …).

| # | Element / interaction |
|---|---|
| 1 | Portrait (fictional) and grade |
| 2 | Rate trend chart |
| 3 | Result donut and hit ratio |
| 4 | Filmography with per-film rating change |

**Data in/out:** Reads: CrewState history, CastCredit, Movie.  
**Game time:** n/a  
**Next:** N06

#### N08 · Studio Stats (Graphs)

`Android native` · Room/surface: **Native · Stats** · [HTML wireframe](wireframes/html/N08.html)

![N08 Studio Stats (Graphs)](wireframes/png/N08.png)

**Purpose.** Producer-level KPIs and charts (replaces mydata/proddata/userdashboardAjax).

| # | Element / interaction |
|---|---|
| 1 | KPI tiles |
| 2 | Verdict distribution (10 tiers) |
| 3 | Profit per film |
| 4 | Genre breakdown |

**Data in/out:** Reads: Movie aggregates (Room queries).  
**Game time:** n/a  
**Next:** N13 Leaderboards

#### N09 · Finance — Ledger & P/L (Graphs)

`Android native` · Room/surface: **Native · Finance** · [HTML wireframe](wireframes/html/N09.html)

![N09 Finance — Ledger & P/L (Graphs)](wireframes/png/N09.png)

**Purpose.** Auditable money view: every wallet change is a ledger entry (balance = Σ). Replaces the legacy opaque balance.

| # | Element / interaction |
|---|---|
| 1 | Balance chart over game days |
| 2 | Income by stream (theatrical vs ancillary vs rewards) |
| 3 | Filterable ledger table with idempotency key and CSV export |

**Data in/out:** Reads: LedgerEntry, RevenueSettlement.  
**Game time:** n/a  
**Next:** —

#### N10 · News Feed

`Android native` · Room/surface: **Native · More** · [HTML wireframe](wireframes/html/N10.html)

![N10 News Feed](wireframes/png/N10.png)

**Purpose.** Local generated news (replaces global tolly_news) with deep links to films, talent and slots; capped at 200 items.

| # | Element / interaction |
|---|---|
| 1 | News card: day stamp, headline, icon by type (release, award, rival, rate change) |
| 2 | Deep-link actions |

**Data in/out:** Reads: NewsItem. Written by engine events.  
**Game time:** n/a  
**Next:** —

#### N11 · Theatre Explorer

`Android native` · Room/surface: **Native · More** · [HTML wireframe](wireframes/html/N11.html)

![N11 Theatre Explorer](wireframes/png/N11.png)

**Purpose.** Browse 1,346 theatres by city and see which theatres a film runs in at each milestone (replaces thInfo.php).

| # | Element / interaction |
|---|---|
| 1 | City list with counts |
| 2 | Theatre table with membership in the selected milestone list (nested subsets) |
| 3 | Milestone filter |

**Data in/out:** Reads: Theatre assets + deterministic regeneration from ReleasePlan.theatreSeed.  
**Game time:** n/a  
**Next:** —

#### N12 · Poster Gallery

`Android native` · Room/surface: **Native · Library** · [HTML wireframe](wireframes/html/N12.html)

![N12 Poster Gallery](wireframes/png/N12.png)

**Purpose.** Saved posters and milestone variants; share via Android share sheet (replaces share.php).

| # | Element / interaction |
|---|---|
| 1 | Grid of main + milestone posters |
| 2 | Share / save / regenerate (re-opens U23 for a new look) |

**Data in/out:** Reads: PosterAsset (PNG in app-private storage via FileProvider).  
**Game time:** n/a  
**Next:** U23

#### N13 · Leaderboards & Achievements

`Android native` · Room/surface: **Native · Stats** · [HTML wireframe](wireframes/html/N13.html)

![N13 Leaderboards & Achievements](wireframes/png/N13.png)

**Purpose.** Cross-player comparison replaces alldata/allcollections. Scores come only from the engine (never from UI values).

| # | Element / interaction |
|---|---|
| 1 | Play Games leaderboards (weekly/all-time/best film) |
| 2 | Achievement list with progress mirrored to PGS |

**Data in/out:** Reads/writes PGS; local fallback "Industry Records" when guest.  
**Game time:** n/a  
**Next:** —

#### N14 · Rewards

`Android native` · Room/surface: **Native · More** · [HTML wireframe](wireframes/html/N14.html)

![N14 Rewards](wireframes/png/N14.png)

**Purpose.** Replaces earn.php (unlimited ₹1 L–1 Cr per click) with capped, auditable rewards; also issues Fast-forward tickets for the 1 min/day pacing.

| # | Element / interaction |
|---|---|
| 1 | 7-day streak calendar |
| 2 | Share-card bonus with cooldown |
| 3 | Fast-forward tickets (free daily, optional rewarded video) |

**Data in/out:** Writes: RewardClaim (idempotent by day), ledger REWARD.  
**Game time:** Cooldowns in game days  
**Next:** —

#### N15 · Producer Profile

`Android native` · Room/surface: **Native · More** · [HTML wireframe](wireframes/html/N15.html)

![N15 Producer Profile](wireframes/png/N15.png)

**Purpose.** Studio banner text and avatar (replaces myprofile.php).

| # | Element / interaction |
|---|---|
| 1 | Avatar preview (re-selects the 3D avatar used in transitions) |
| 2 | Banner text and lifetime summary |

**Data in/out:** Writes: StudioProfile, AvatarProfile.  
**Game time:** n/a  
**Next:** —

#### N16 · Settings

`Android native` · Room/surface: **Native · More** · [HTML wireframe](wireframes/html/N16.html)

![N16 Settings](wireframes/png/N16.png)

**Purpose.** All preferences; the clock rule itself is not configurable (design constant) so that leaderboards stay comparable.

| # | Element / interaction |
|---|---|
| 1 | Shooting mode, timing window, haptics, reduce-motion |
| 2 | Time info, payout mode, notification toggles |
| 3 | Graphics tier, FPS, audio mix |
| 4 | Guided walk, language |

**Data in/out:** Writes: DataStore; pushes SETTINGS_CHANGED to Unity.  
**Game time:** n/a  
**Next:** —

#### N17 · Sync & Backup (with Conflict Resolver)

`Android native` · Room/surface: **Native · More** · [HTML wireframe](wireframes/html/N17.html)

![N17 Sync & Backup (with Conflict Resolver)](wireframes/png/N17.png)

**Purpose.** Storage layers L1–L4 from the base design, surfaced to the player, plus the conflict dialog.

| # | Element / interaction |
|---|---|
| 1 | Status for Play Games, Saved Games, Auto Backup, export/import and snapshot size |
| 2 | Conflict resolver: merge ledger by id, movies by rev, or choose a side; previous cloud slot kept |

**Data in/out:** Reads/writes: SaveMetadata, PGS Saved Games, SAF file.  
**Game time:** n/a  
**Next:** —

#### N18 · Notifications & Home Widget

`Android native` · Room/surface: **Android system surfaces** · [HTML wireframe](wireframes/html/N18.html)

![N18 Notifications & Home Widget](wireframes/png/N18.png)

**Purpose.** Out-of-game touchpoints: WorkManager notifications (weekly settlement, milestones, run end, festival slots) and a Glance widget. Time-driven because the world clock runs while the app is closed.

| # | Element / interaction |
|---|---|
| 1 | Notification types; tapping deep-links to the exact room via ENTER_ROOM |
| 2 | Box-Office widget (latest running film) |

**Data in/out:** Reads: engine run state computed on demand from timestamps.  
**Game time:** Triggers at day boundaries (every 60 s of game time, batched)  
**Next:** U26 / U27

#### N19 · About, Credits, Privacy & Diagnostics

`Android native` · Room/surface: **Native · More** · [HTML wireframe](wireframes/html/N19.html)

![N19 About, Credits, Privacy & Diagnostics](wireframes/png/N19.png)

**Purpose.** Compliance surface: version, licences and asset credits, privacy and data deletion; debug-only diagnostics.

| # | Element / interaction |
|---|---|
| 1 | Version, parity hash, third-party licences |
| 2 | Privacy links and data deletion |
| 3 | Developer diagnostics (build-flavour gated) |

**Data in/out:** Reads: build config. Delete writes: wipes Room + DataStore.  
**Game time:** n/a  
**Next:** —

---

## 10. Shooting design — dynamic characters 🔵

### 10.1 Scene runtime model

A **scene card** (Approach V2 card, per stage and genre) + an **environment** (120 presets) + a **choreography** (authored movement) + a **camera plan** = one *take*. Unity assembles it; Kotlin scores it.

```mermaid
sequenceDiagram
  participant P as Player
  participant U as Unity (set)
  participant K as Kotlin core
  K->>U: START_SHOOTING(scene, env, variants, cast, seed, mode)
  U->>U: spawn cast at markers, play establishing shot
  loop beats 1..N (≈ 30–45 s)
    U->>U: characters walk / circle / clash along choreography
    P->>U: live-cut camera, hit MARK pulses
  end
  P->>U: ACTION (key moment)
  U->>K: TAKE_COMPLETED(cameraCuts[], marks[], actionAccuracy, durationMs, sessionId)
  K->>K: validate, score, debit cost once (idempotent)
  K->>U: TAKE_SCORED(rating, breakdown, cost, isBest)
  U->>P: Dailies (U13): Print / Reshoot
```

### 10.2 Animation library (≈ 70 shared clips, retargeted)

| Group | Clips |
|---|---|
| Locomotion | idle ×3, walk, walk-confident, run, sprint, turn-L/R, stop, sneak, limp |
| Social | talk ×4, listen ×2, argue, laugh, cry, surprise, shy, point, wave, hug, bow, shake-hands |
| Action (stylised, non-graphic) | face-off, circle, punch ×3, block ×2, shove, stumble, fall, rise, dodge, slow-mo hero walk, mass-pose |
| Emotion | angry, sad, triumphant, tense, relieved |
| Romance/Musical | dance loops ×6, twirl, lift (safe), serenade, rooftop-sit |
| Group | crowd cheer ×3, clap, gasp, background walk ×3, queue |
| Rig extras | sit/stand, lean on wall, door open, phone use |

IK: foot placement, hand-on-prop, head/eye look-at (target = other character or camera).

### 10.3 Making characters *move dynamically*

- **Choreography = data** (waypoints + clips + marks per role, see D01): hero enters through the door, villain emerges from behind crates, they circle, clash, one falls and rises, the key hit lands on a **mark**.
- **Navigation:** NavMesh agents follow the waypoints; steering avoids crates/props; speed profiles per clip; foot-sync via root-motion blending.
- **Per-take variation (seeded):** ±0.4 m positions, ±0.3 s timing, alternate clip variants, extras re-roll. A reshoot gets a **new seed**, so every take looks different; the same seed replays identically for the dailies.
- **Reactive extras:** crowd characters react on mark pulses (gasp/cheer); they never block the camera (visibility check).
- **Genre examples:** Action = chase, clash, fall/rise; Romance = walk-and-talk along a lake path (tracking cam); Comedy = wedding-hall chaos with moving extras; Horror = slow follow through a corridor; Musical = dance formation changes on beats; Sports = run-up, bowl, shot.
- **Safe content:** stylised, no blood/gore; weapon-free by default; age-rating questionnaire reflects this.

### 10.4 Player inputs and scoring (Kotlin)

| Input | How it is captured | Output to Kotlin |
|---|---|---|
| **Live camera cut** | 4 buttons (WIDE, MEDIUM, CLOSE-UP, LOW; more per scene); each beat has a *best* and *acceptable* set | `cameraCuts[{t, camera}]` |
| **Marks** | 3–4 ◆ pulses per take; score falls linearly to 0 at ±0.25 s (window × Easy 1.4 / Normal 1.0 / Pro 0.7) | `marks[{id, dt}]` |
| **ACTION** | One tap at the key moment | `actionDt` (seconds from perfect; Kotlin turns it into accuracy using the window) |

```
timingScore      = 0.5 · max(0, 1 − |actionDt|/0.30 s) + 0.5 · Σ max(0, 1 − |dt|/0.25 s)·w / Σ w
cameraScore      = Σ w_b · match(cut_b, bestSet_b) / Σ w_b            match = 1 best · 0.6 acceptable · 0.2 other
crewFitScore     = mean of beat→role fits (base doc §5.3) + chemistry + genre strength   (no double counting)
performanceScore = 0.5·cardFit(beat) + 0.3·continuity(prev card→card) + 0.2·genreFit        (Approach V2 story score)
investmentScore  = clamp(spend_this_stage / recommended, 0, 1)
luckScore        = seeded U[0,1]

raw         = 0.40·timing + 0.25·crewFit + 0.15·camera + 0.10·performance + 0.05·investment + 0.05·luck
sceneRating = clamp(1 + 9·raw, 1, 10)      // 1 decimal, same scale as legacy rolls
```

*Calibration targets (base doc §5.3): an average competent player ≈ legacy "re-shoot S1/S3/S5" (mean rateavg ≈ 3.3, ~25 % hit-or-better); a skilled, well-cast player ≈ 4.1+.* Takes use best-of per stage; reshoot costs 2× then 3.5× (legacy a/b/c). **Efficient-shoot bonus** (+0.1 rateavg cap if all five stages are printed on take 1) counters "always reshoot".

### 10.5 Scene data schema (extends the merged edition §17.1)

```json
{
  "sceneId": "action_interval_003", "stage": "INTERVAL", "genreTags": ["ACTION","CRIME"],
  "environmentTags": ["WAREHOUSE","DOCK"], "defaultEnvironmentId": "action_warehouse_02",
  "roles": ["HERO","VILLAIN"], "extras": {"min": 2, "max": 6},
  "choreography": {
    "durationSec": 30,
    "tracks": {
      "HERO":    [{"t":0,"wp":"doorA","clip":"WALK_CONFIDENT"},{"t":3,"wp":"m1","clip":"FACE_OFF"},{"t":8,"wp":"circle1","clip":"CIRCLE"},{"t":18,"wp":"m3","clip":"PUNCH_A"},{"t":22,"wp":"m3","clip":"RISE"}],
      "VILLAIN": [{"t":1.5,"wp":"crateB","clip":"STEP_OUT"},{"t":8,"wp":"circle2","clip":"CIRCLE"},{"t":18,"wp":"m3","clip":"STUMBLE"}]
    },
    "marks": [{"id":"m1","t":3.0},{"id":"m2","t":12.0},{"id":"m3","t":22.0},{"id":"m4","t":28.0}],
    "beats": [{"t":0,"best":["LOW_ANGLE","TRACKING"],"ok":["WIDE"]},{"t":8,"best":["MEDIUM"],"ok":["WIDE","OVER_SHOULDER"]},{"t":18,"best":["CLOSE_UP"],"ok":["MEDIUM"]}]
  },
  "timingProfile": "ACTION_STANDARD", "difficulty": 0.45, "variationSeedSalt": 7
}
```

Content validators (§19) must fail the build when a waypoint is off-NavMesh, a clip is missing, a mark has no beat, or a camera in `best/ok` is not in the environment's camera set.

---

## 11. Post-production: editing room, BGM/music, VFX 🔵

The player *walks into the editing room* (§8) and works through four stations (U15–U18). Result: a polish modifier `P` on the 0–5 rating.

| Station | Mini-game | Score | Formula (baseline) |
|---|---|---|---|
| **Cut (U15)** | Drag 5 trim handles to hit the runtime sweet-spot; choose Tight/Balanced/Indulgent pace per reel | **C** 0–1 | `C = clamp(0.55·runtimeFit + 0.30·paceFit + 0.15·editorSkill, 0, 1)`; `runtimeFit = 1 − min(1, |runtime − target| / 25 min)`; pace trades runtime vs impact; editor rating adds ≤ +0.04 |
| **Sound (U16)** | Drop one BGM per stage + a title song on 6 lanes; set levels | **M** 0–1 | `M = 0.40·moodMatch + 0.25·musicDirectorSkill + 0.20·genreFit + 0.15·titleSongBonus` |
| **VFX (U17)** | Buy/assign packs to stages (Climax weighs most) | **V** 0–1 | `V = 0.50·packFit + 0.30·climaxEmphasis + 0.20·tierQuality`, penalty for mismatched packs |
| **Screening (U18)** | Watch audience-reaction curve, then **Lock** | — | `E = 0.5C + 0.3M + 0.2V`; **`P = −0.10 + 0.30·E`** (range −0.10…+0.20); `rating = clamp(rateavg + P, 0, 5)` |

Costs come from the **reserve** (§13.1): cut free; sound 1 unit; VFX 1 unit (packs ₹5 L–₹45 L). Locking is irreversible and runs `finalizeShoot()` once (verdict thresholds, crew re-pricing and box-office model all use the polished rating). The audience-reaction graph is the Audience Test (G3) and the only place the projected verdict band (±1 tier) is shown.

### 11.1 BGM / music catalogue

- **Film music library (player-selected):** 10 moods (Emotional, Mass/Heroic, Romantic, Comedy, Suspense, Devotional, Folk, Dance/Item, Patriotic, Sad) × 4 tracks = **40 BGM**, plus **12 title songs** (one per genre family). All **original or licensed**; stems (drums/bass/melody/strings) allow adaptive intensity in the shooting preview.
- **Game audio (non-player):** adaptive room music, UI SFX, Foley (footsteps by surface), ambience, crowd, coin/cash.

| Room | BGM / ambience | Notes |
|---|---|---|
| Lot | Warm studio theme + evening street ambience | Day/night variants on the 60 s cycle |
| Office | Soft jazz/lo-fi | Pen, paper SFX |
| Casting | Suspense-light strings, spotlight hum | Applause on hire |
| Storyboard | Light percussion loop | Pin/card SFX |
| Set (shooting) | Genre stems layered by beat intensity | Clapper, camera whirr |
| Editing | Rhythmic loop | Scrub/click foley |
| Marketing | Upbeat pop | Notification pings |
| Premiere | Orchestral fanfare | Crowd + flashes |
| Box Office | Subtle city night + ticker | Rises at milestones |
| Vault | Coin chimes, vault door | Cash register motif |

Volume buses: Music / SFX / Ambience / Dialogue (no voice in v1). Sound-off play must remain fully usable (visual cues + haptics).

### 11.2 VFX catalogue (Unity VFX Graph / Shuriken)

| Family | Packs | Tier |
|---|---|---|
| Weather | Rain & fog, snow, dust storm | Basic |
| Action | Impact sparks, debris, slow-mo streaks, muzzle-free flash | Basic/Pro |
| Cinematic | Lens flare, glow, film grain, colour grade, speed ramps | Pro |
| Fantasy | Magic orbs, portals, glow trails | Pro |
| Sci-fi | Hologram UI, lasers (stylised), sparks | Pro |
| Spectacle | Explosion pack, fireworks | Premium |
| Game-feel (not purchasable) | Star burst, coin shower, confetti, red-carpet flashes, door light spill | — |

Particle caps per tier: Low ≤ 300, Medium ≤ 800, High ≤ 1,500 live particles; GPU-instanced; no full-screen overdraw stacking on Low.

---

## 12. Promotions: Web, TV, Posters 🔵

Promotion builds **Buzz** (0–100) before release; it affects opening centres and week-1 rate but cannot rescue a bad film (hype-gap penalty).

| Channel | Unlock | Cost (% budget) | Duration | Buzz cap | Interaction (Unity) |
|---|---|---|---|---|---|
| **Web** (U21) | Lv 1 | 0.3–2 % | 3–7 d | 25 | Build a trailer from your best takes; platform tags; viral roll `P(viral)= clamp((trailerQuality−5)/5·0.6, 0.05, 0.6)` |
| **Posters & hoardings** (U23) | Lv 2 | 0.5–3 % | until release+7 d | 25 | Compose poster (3 random looks), choose cities from the 18 large-theatre cities |
| **TV** (U22) | Lv 3 | 1–6 % | 5–10 d | 40 | Book weekly slots (prime = 3× reach); content: ad, interview, song promo (uses Music Fit) |

```
Buzz   = min(100, (web + tv + poster) · synergy)         synergy = 1.00 (1 channel) · 1.10 (2) · 1.20 (3)
centres' = min(4000, round((base + manual) · (1 + 0.05·Buzz/100)))
week1Rate' = week1Rate · (1 + 0.03·Buzz/100)
hypeGap  = max(0, Buzz − 20·rating)                         // rating on 0–5 → 0–100
week2Centres' = week2Centres · (1 − 0.10·hypeGap/100)
```

- Campaign slots studio-wide = 2 + Marketing-Dept level; campaigns debit the ledger as `PROMO` and run on the clock (passive, T2).
- Buzz is **frozen at release day**; it is shown on N05.
- A film may be released without promotion (Buzz 0); the premiere still happens.
- Anti-spam: each channel has diminishing returns (second campaign in the same channel ×0.5).

---

## 13. Release, box office and revenue generation 🔵

### 13.1 Budget structure (parity-preserving reserve)

Legacy: `unit = (budget − castCost)/9`; five stage rows are used, **four rows (6–9) are never spent**. v2: `reserve = 4 × unit` funds **Editing/Sound (1 u), VFX (1 u), Marketing (2 u)**. Spending beyond the reserve is allowed (wallet permitting) with diminishing returns. **Opening centres still derive from production spend** (`cast + shooting`, legacy bracket table), *not* from post/promo spend.

### 13.2 Release planning (U24)

`centresFinal = min(4000, round((rel_cent + addCentres)·(1 + 0.05·Buzz/100)))` — `addCentres ∈ [−500, +1500]`, **₹4,00,000 per added centre**; pull-out refunds ≤ 50 % (replaces the legacy refund quirk, G9). Festival window: collection factor ×1.10; rival clash ×0.85–0.95. Release may be **now** or **scheduled** up to 28 game days ahead; the film waits in `SCHEDULED` and the premiere fires when the clock reaches the day.

### 13.3 The run (U26)

All legacy tier tables (10 verdicts, 18 milestones, bucket divisors, `rand` ranges) are **extracted mechanically** into `box_office_tiers.json`; the quirks (week-1 ×0 term, d25÷11, jump at day 175, INDUSTRY HIT typo, reversed ranges) ship as toggles (`parity: true` reproduces them). `runState(day)` is a pure function of `(model, day)`; only `dayLengthMs` changes (60 000).

### 13.4 Revenue streams and settlement (U27)

| Stream | Amount | When | Notes |
|---|---|---|---|
| **Theatrical** (legacy `total_coll`) | Σ weekly deltas of the interpolated curve | Every 7th game day after release; remainder on the last day | Ledger key `COLLECT:{movie}:{week}` (idempotent); "At end" mode credits once (legacy) |
| **Music rights** 🔵 | `round(budget · 0.03 · (0.5 + M))` (1.5 %–4.5 % of budget) | Release + 14 d | Needs a locked Sound score `M` |
| **TV/OTT rights** 🔵 (Lv 5 Rights desk) | `totalColl · r(verdict)`; r = 0.02 DISASTER/UTTER FLOP · 0.03 FLOP · 0.04 BELOW AVG · 0.05 AVERAGE · 0.06 ABOVE AVG · 0.07 HIT · 0.08 SUPER HIT · 0.09 BLOCKBUSTER · 0.10 INDUSTRY HIT | At run end (×0.98 if forced out) | |
| **Rewards** | Daily/streak/share (capped) | Claim | N14 |
| **Cap** | Non-theatrical ≤ 18 % of theatrical per film | | Keeps legacy economy comparable |

Weekly credit: `credit_k = coll(7k) − coll(7(k−1))`. **Offline catch-up:** on launch, for each RUNNING film, compute `lastSettledWeek..currentWeek`, write missing ledger entries in order inside one Room transaction, then end the run if `day ≥ maxDays`. **Force-out** (U28) is guarded `RUNNING → OUT` once; it settles through the current week only.

### 13.5 Revenue visuals

Vault coin piles scale with the credited amount (log scale); Box Office windows light/dark with centres; marquee shows milestones (25/50/75/100/150/175 d jubilee) with poster variants and XP.

---

## 14. Progression 🔵

### 14.1 XP and levels

`XP(film) = verdictXP + profitXP + firstTimeBonus` with `profitXP = round(10·log10(max(0, profit in ₹ Cr) + 1))`.

| Verdict | XP | | Verdict | XP |
|---|---|---|---|---|
| DISASTER | 10 | | ABOVE AVERAGE | 150 |
| UTTER FLOP | 20 | | HIT | 250 |
| FLOP | 40 | | SUPER HIT | 400 |
| BELOW AVERAGE | 70 | | BLOCKBUSTER | 600 |
| AVERAGE | 100 | | INDUSTRY HIT | 900 |

Milestone XP: 25 d +60, 50 d +100, 100 d +200 (jubilees). Cumulative thresholds: **L2 100 · L3 300 · L4 600 · L5 1,000 · L6 1,500 · L7 2,200 · L8 3,200 · L9 4,600 · L10 6,500 · L11 9,000 · L12 12,500**.

### 14.2 Unlocks

| Lv | Unlocks |
|---|---|
| 1 | Web promo, 3 genres (Drama, Action, Comedy), 20 locations, Classic/Auto/Direct, 1 production slot |
| 2 | Posters & hoardings, screen tests, +3 genres, +20 locations |
| 3 | TV promo, **2nd production slot**, audience test discount |
| 4 | Studio upgrades (Script Room, Sound Stage), festival slots |
| 5 | **Rights desk (TV/OTT)**, VFX Pro tier, +20 locations |
| 6 | **3rd production slot**, rival-clash intel, awards night |
| 8 | VFX Premium, +20 locations, Cinemachine special cameras (Dutch, Over-shoulder packs) |
| 10 | **4th slot**, Distributors (G10), all 120 locations |
| 12 | Studio legacy: re-releases, trophy room |

### 14.3 Upgrades (U29) — capped effects

Script Room (reshoot cost −2 %/lv, max −10 %) · Sound Stage (timing window +1.2 %/lv) · VFX Unit (tier unlock) · Marketing Dept (+1 campaign slot at Lv 3/5; Buzz efficiency +1 %/lv) · Screening Room (audience test cost) · Casting Agency (screen-test slots). Costs ₹0.6–2.0 Cr at level 1, ×1.8 per level.

### 14.4 Retention loops

Daily bonus/streak (N14) · Fast-forward tickets · Daily Challenge (G14: "HIT under ₹10 Cr with B-grade crew") · Achievements (PGS) · festival calendar countdowns · rival studios · jubilee celebrations · "While you were away" Vault return.

### 14.5 Onboarding

First 3 films run in **Guided mode** (auto-walk, highlighted next door, tooltip diegetic prompts, Auto-Direct suggested for film 1). Starting wallet ₹5 Cr (legacy); first film is a micro-budget (₹1–4 Cr) with a recommended crew list.

---

## 15. Economy constants and worked example

### 15.1 Constants

| Constant | Value | Source |
|---|---|---|
| Starting balance | ₹5 Cr | 🟢 legacy default |
| Day length | 60 s | 🔵 (legacy 10 s) |
| Scene cost unit | `(budget − cast)/9`; a 1×, b 2×, c 3.5× (±10 %) | 🟢 |
| Reserve | 4 units | 🔵 (legacy dead rows) |
| Centre cost | ₹4,00,000; range −500…+1500; max 4000 | 🟢 (pull-out refund ≤ 50 % 🔵) |
| Opening centres | bracket table by production spend | 🟢 |
| Post-production modifier | `P = −0.10 + 0.30E` | 🔵 |
| Buzz | cap 100; +5 % centres, +3 % week-1 rate at Buzz 100 | 🔵 calibrated v1 (P4) |
| Settlement | weekly | 🔵 |
| Non-theatrical cap | 18 % | 🔵 |
| Slots | 1/2/3/4 at Lv 1/3/6/10 | 🔵 |

All 🔵 constants live in `economy.json`; the **economy simulator** (§20, P1-6) must show that over 100 k simulated careers the verdict distribution and profit per budget band stay within ±10 % of Classic-mode baselines before values are frozen.

### 15.2 Worked example — "Nela Raju" (illustrative)

| Step | Game day | Numbers |
|---|---|---|
| Budget / cast | D128 | Budget ₹4.00 Cr, cast ₹2.60 Cr → `unit = 1.40/9 = ₹0.156 Cr` |
| Stage costs (first takes) | D130–D135 | 5 × ₹0.156 = ₹0.78 Cr → production spend **₹3.38 Cr** (no reshoots) |
| Opening bracket | — | 3–5 Cr → `rel_cent ∈ [125, 280]` → roll **212** |
| Scores | — | stage bests 7.8, 6.9, 8.2, 7.1, 7.6 → `rateavg = (37.6/5)/2 = 3.76` |
| Post | D136–D138 | `C 0.74, M 0.68, V 0.61 → E 0.70 → P +0.11` → **3.87 → HIT** (3.65–4.0) |
| Reserve | — | `4u = ₹0.62 Cr`: sound 0.16, VFX 0.28 (two packs), marketing ₹0.18 Cr |
| Week-1 gross (legacy HIT formula, mean) | Release D152 | `rel × U(45 000, 75 000) × 5 = 212 × 60 000 × 5 = ₹6.36 Cr`; with Buzz 46: ×1.046 = ₹6.65 Cr |
| Real time | | Develop→release ≈ 24 min of play; run 120–175 d ≈ 2–3 h passive |

*(Stage bests in the example differ slightly from the wireframe dailies; values are illustrative. Centre bracket and week-1 constants are the legacy HIT-tier values documented in the base design.)*

### 15.3 Calibration results (Phase 4 — `docs/parity/economy-report.md`, decisions D13–D16)

Skill profiles are modelling assumptions; the rules below were tuned so the *rules* are balanced, and are re-checked with real play-test data in Phase 8.

| Item | Result | Status |
|---|---|---|
| **D13 timing difficulty** | One global shift of **−0.15** on mean timing accuracy hits both targets: competent 3.38 (target 3.3), skilled 4.04 (target 4.1). Design the sweet-spot so a competent player averages ≈ 0.57 and a skilled player ≈ 0.73. | applied as target |
| **D15 Auto-Direct accuracy** | Fixed **0.58** (`scoring.autoDirectTimingAccuracy`) → mean 3.15, between Classic first takes (2.89) and Classic with paid re-shoots (3.33). Without it Auto-Direct would average 2.7 and bankrupt casual players. | applied |
| **Promotion** | Original Buzz coefficients (+15 % centres, +10 % week-1) returned 5–7× the spend — a no-brainer. Calibrated to **+5 % / +3 %**: Web ≈ 2.3×, all channels ≈ 1.6×, maxed ≈ 1.4×; promoting a FLOP at Buzz 70 now *loses* money. | applied (`economy.json`) |
| **Rights** | Music + TV/OTT ≈ 8–10 % of theatrical (cap 18 % never hit). | unchanged |
| **Careers** (full engine, 50 h) | Level 3 ≈ 2 h, level 6 ≈ 3–3.5 h, level 10 ≈ 6–8 h of wall time. Wealth saturates (≈ ₹900–1,000 Cr) because opening-centre brackets cap and ROI falls with budget (legacy). | **D16 — your call:** scale XP thresholds ×2 for slower progression? |
| **D14 variance** | After calibration a skilled, well-cast player gets a hit in ≈ 99.6 % of films (luck weight is only 5 %). | **D14 — your call:** luck 0.10 / timing 0.35? |

---

## 16. Native Android module (data, graphs, reports) 🔵

### 16.1 Data storage

| Layer | Content | Notes |
|---|---|---|
| **Room (source of truth)** | `StudioProfile, AvatarProfile, LedgerEntry, Movie, CastCredit, StageSetup, SceneTake, PostProduction, PromoCampaign, ReleasePlan, RevenueSettlement, RightsDeal, StudioUpgrade, XpEvent, CrewState, NewsItem, PosterAsset, Achievement, RewardClaim, RivalRelease, ClockAnchor, SaveMetadata` | Money as `Long` rupees; balance = Σ ledger |
| **Assets (static)** | `crew.json` (≈ 415), `theatres.json` (1,346), `environments.json` (120), `sceneCards.json`, `music.json`, `vfx.json`, `box_office_tiers.json`, `economy.json` | Built from legacy SQL by tools |
| **DataStore** | Settings, flags | |
| **Snapshot v4** | Base-doc snapshot + `post`, `promo`, `settlements`, `upgrades`, `xp`, `clock` | ≈ 0.4 KB/finished film; far below the 3 MB Saved Games cap |
| **Sync layers** | Auto Backup · Play Games Saved Games · export file | Ledger merge by id; movies by `rev` (base doc §6.7) |
| **Poster/cache** | App-private PNG | Not synced |

### 16.2 Graphs and reports

| Chart | Screen | Data | Type |
|---|---|---|---|
| Cumulative collection curve | N04 | bucket model | line/area |
| Daily collection | N05 | `runState` per day | area |
| Centres by milestone | N05 | milestones | step |
| Weekly settlements | N05 | `RevenueSettlement` | bars |
| Buzz vs time | N05 | campaigns | line |
| Cost breakdown (cast/shoot/post/promo/centres) | N04 | ledger by type | stacked bar |
| Production timeline | N04 | phase days | segmented bar |
| Verdict distribution | N08 | `Movie.result` | bars |
| Profit per film | N08 | `Movie.profit` | bars |
| Hit ratio | N02/N08 | `rating > 3` ÷ released | donut/line |
| Genre performance | N08 | by genre | bars |
| Balance over days | N09 | ledger | area |
| Income by stream | N09 | ledger by type | bars |
| Talent rate trend / results | N07 | `CrewState` history | line/donut |
| XP/level | N02/N15 | `XpEvent` | meter |

Reports: Film report (N04), Run analytics (N05), Studio stats (N08), Ledger CSV export (N09). Every chart is computed from Room only (no network).

### 16.3 Notifications and widget

WorkManager schedules (best-effort) at day boundaries: weekly settlement, milestone, run end, promo end, scheduled-release day, festival window opens; each deep-links with `ENTER_ROOM`. The Glance widget shows the latest running film (day, collection, centres, next settlement).

---

## 17. Unity ↔ Kotlin protocol 🔵

Transport: JNI (`GameCoreBridge.send(json): json`) plus callbacks via `UnitySendMessage`; every message carries `protocolVersion`, `requestId`, `sessionId`, `movieId`. Unknown fields ignored; unknown versions fail safe; duplicate `requestId` returns the cached response.

| Message (Unity→Kotlin) | Purpose | Reply (Kotlin→Unity) |
|---|---|---|
| `GET_SNAPSHOT` | Lot HUD data (wallet, day, pipeline, level) | `SNAPSHOT` |
| `ENTER_ROOM / EXIT_ROOM` | Navigation guard + room params | `ROOM_PARAMS` |
| `CAST_QUERY / HIRE / UNHIRE` | Casting with limits/availability/funds | `CAST_STATE` |
| `CREATE_FILM / SIGN_CONTRACT` | Develop | `FILM_STATE` |
| `SET_STORYBOARD / SET_LOCATION` | Pre-production | `SETUP_STATE` |
| `START_SHOOTING` → `TAKE_COMPLETED` | Take | `TAKE_SCORED` |
| `PRINT_TAKE / RESHOOT` | Best-of, debit once | `STAGE_STATE` |
| `SUBMIT_CUT / SUBMIT_SOUND / SUBMIT_VFX` | Post | `POST_STATE` |
| `LOCK_FINAL_CUT` | `finalizeShoot()` | `VERDICT` |
| `BOOK_PROMO / PREVIEW_PROMO` | Promotion | `PROMO_STATE` |
| `SCHEDULE_RELEASE / RELEASE_NOW` | Release | `RELEASE_STATE` |
| `GET_RUN_STATE` | Box office tick (1/s UI, 1/day logic) | `RUN_STATE` |
| `COLLECT / FORCE_OUT` | Settlement | `SETTLEMENT` |
| `BUY_UPGRADE` | Progression | `UPGRADE_STATE` |
| `OPEN_NATIVE(screenId, args)` | Launch Data Hub screen | — |
| Kotlin→Unity `CLOCK_SYNC`, `WHILE_AWAY(summary)`, `SETTINGS_CHANGED` | Push events | — |

```json
{ "protocolVersion": 2, "type": "TAKE_COMPLETED", "requestId": "req-2041", "sessionId": "shoot-77", "movieId": "movie-204",
  "sceneId": "action_interval_003", "stage": "INTERVAL", "attempt": 1, "seed": 99123,
  "cameraCuts": [{"t": 0.0, "camera": "LOW_ANGLE"}, {"t": 8.2, "camera": "MEDIUM"}, {"t": 18.1, "camera": "CLOSE_UP"}],
  "marks": [{"id": "m1", "dt": 0.12}, {"id": "m2", "dt": -0.31}, {"id": "m3", "dt": 0.05}, {"id": "m4", "dt": 0.2}],
  "actionDt": 0.04, "durationMs": 41800, "completed": true }
```
```json
{ "protocolVersion": 2, "type": "TAKE_SCORED", "requestId": "req-2041", "sceneRating": 8.2, "isBest": true, "cost": 15600000,
  "breakdown": {"timing": 0.86, "cast": 0.78, "camera": 0.70, "story": 0.64, "investment": 0.50, "luck": 0.55}, "walletAfter": 123400000 }
```

Rules: Kotlin validates every ID/range/monotonic time; money values are `Long` rupees; Unity must never display a score before `TAKE_SCORED`; all mutating calls are idempotent.

---

## 18. Content and asset production

### 18.1 Characters
See §3.2. Production options (decision D1): **(a) license a production-quality modular stylised-realistic character system / asset-store packs and extend them** (fastest, recommended), **(b) commission a 3D art studio**, **(c) build in-house** (slowest). Whatever the source, deliverables are: 6 base bodies, ≥ 40 hairs, ≥ 120 outfit pieces, 12 blendshapes, LOD0–2, shared humanoid rig, appearance-recipe generator for the 415-person catalogue, 20 hand-tuned star characters. *(Verify licence terms of any pack for commercial mobile use and for redistribution in a game.)*

### 18.2 Environments
The **120 presets in 12 genres** are defined in the merged edition §16.2 and are reused unchanged (IDs language-neutral). Built from **12 modular kits**: Indian city/street, village/rural, home/apartment, office/institutional, hospital/school, industrial/warehouse, transport/airport, beach/lake/park/garden, forest/mountain/cave/desert, palace/fort/temple/period, stadium/stage/auditorium, sci-fi/fantasy. Each preset = kit + prop set + lighting/weather/time variants + camera anchors; one baked lightmap set per **kit variant**, not per preset. Genre packs are PAD packs; unlock progressive by level (§14.2).

### 18.3 Rooms (game architecture sets)
Studio Lot, Office, Casting Hall, Technical wall, Contract desk, Storyboard Room, Location Scout, Shooting Floor (clapperboard), Editing Room, Sound Booth, VFX Bay, Screening Room, Marketing Room (3 stations), Premiere Hall + red carpet, Box Office Tower, Revenue Vault, Upgrade board. All use the same lighting/material library for coherence with the reference style (§3).

### 18.4 Localisation and text
English baseline, Telugu next; IDs neutral; poster language independent; financial strings reviewed by a human.

---

## 19. Quality, accessibility and policy

### 19.1 Tests

| Area | Tests |
|---|---|
| Domain (Kotlin) | Formula parity vs extracted legacy tiers (distributions, ±2 % p10/p90), ledger conservation, state-machine monotonicity, idempotency of `finalizeShoot/collect/forceOut`, weekly settlement + offline catch-up, clock integrity, scoring bounds, reserve maths, Buzz/hype-gap, rights caps |
| Economy simulator | 100 k careers per mode; verdict/profit within ±10 % of Classic baseline |
| Unity | EditMode: content validators (waypoints on NavMesh, clips exist, cameras valid, env tags); PlayMode: each room loads/unloads, door airlock under slow load, bridge idempotency, take replay determinism by seed |
| Device | Low/Medium/High matrix, 4/6/8 GB RAM, notch/punch-hole/gesture nav, thermal soak 20 min, memory after 20 room cycles (no growth > 5 %), cold start ≤ 4 s to Lot |
| Frame budget | Lot, Set and Premiere hold the tier targets in §3.3 |

### 19.2 Accessibility
Adjustable timing windows, Auto-Direct, large camera/action targets, non-colour-only timing cue, haptics optional, reduce-motion, subtitles for any VO, TalkBack on native screens, readable contrast on diegetic text.

### 19.3 Policy and legal
Fictional characters by default (real likenesses need rights; *not legal advice*); licensed/original music only; no gambling; virtual currency only; Data Safety form (PGS only); ads (if any) never interrupt shooting; PAD for large assets; privacy policy URL; content rating (stylised non-graphic action).

---

## 20. Implementation plan — what Claude can build and what needs you

### 20.1 Legend and environment facts

| Tag | Meaning |
|---|---|
| 🤖 **Claude** | Claude writes, runs and tests it in this repository without you. |
| 🤝 **Claude + you** | Claude writes it; **you must run/see/approve something** (usually open Unity, play on a device, review). |
| 👤 **You / others** | Cannot be done by Claude: accounts, licences, art, audio, devices, legal. |

**Checked on this machine (2026-12-24):** JDK 21 ✔, Android Studio + Android SDK ✔, Python 3 ✔, Chrome ✔ (wireframes already built with it). **Unity Editor ✘ (not installed)**, Gradle/Kotlin CLI ✘ (use Android Studio's Gradle or a generated wrapper — downloading it needs your OK). Consequences: Kotlin core and tools can be built and **unit-tested by Claude here**; **Unity C#, scenes, prefabs and shaders can be written by Claude but cannot be compiled or played until you install Unity** — those tasks are tagged 🤝.

### 20.2 Repository layout (new, inside `v2-app/`)

```text
v2-app/
├── Android Final Design.md            (this document)
├── wireframes/ (html, png, index.html) ✔ done
├── tools/wireframes/                   ✔ done (build.py + screens)
├── tools/legacy-extractor/             Python: PHP/SQL → JSON (crew, theatres, tiers, brackets)
├── tools/economy-simulator/            Python/Kotlin: Monte-Carlo, calibration reports
├── tools/content-validator/            JSON schema + cross-reference checks
├── content/                            crew, theatres, environments(120), sceneCards, choreography, music, vfx, economy, tiers
├── android-core/                       Kotlin multi-module: engine, clock, ledger, data (Room), sync, bridge
├── android-hub/                        Compose Data Hub activities N01–N19
├── unity-project/                      Assets/{Scenes,Scripts,Content,Addressables...}, editor generators
└── docs/                               decisions log, milestone reports
```

### 20.3 Milestones

| M | Name | Deliverables | Exit criteria | Owner mix |
|---|---|---|---|---|
| **M0** | Decisions + spike | Owner answers D1–D6 (§21); **S1**: Unity-as-host + Kotlin AAR + native Activity round-trip on a real phone; **S2**: stylised-realistic character + one lit room on a mid-range phone at 30 FPS | S1 and S2 pass; Unity version pinned | 👤 decisions, 🤝 spikes (Claude writes the bridge/AAR/scripts; you build & run) |
| **M1** | Engine parity | Legacy extractor → `box_office_tiers.json`, brackets, crew/theatres JSON; Kotlin `engine` (formulas, verdicts, crew re-pricing, theatre allocator, run playback) with parity toggles; Monte-Carlo parity report | Distribution tests green; parity report committed | 🤖 |
| **M2** | Clock, ledger, persistence | `GameClock` (60 s/day, integrity), ledger, Room schema, state machine, weekly settlement + offline catch-up, XP/levels, snapshot v4, export/import, **economy simulator** | Property tests green (conservation, idempotency, monotonic state) | 🤖 |
| **M3** | Content pipeline | 120 environments JSON, scene cards + choreography JSON for the first genres, music/VFX catalogues, validators, ScriptableObject generator (editor script) | `content-validator` passes; Unity importer written | 🤖 (JSON/tools) + 🤝 (importer needs Unity) |
| **M4** | Bridge + vertical slice | C# bridge client + Kotlin host, Appendix-D prototype (Action · Warehouse · Hero/Villain · one scene · 4 cameras · marks) | Take scored by Kotlin; reshoot charges once; re-entry works | 🤝 |
| **M5** | World + develop rooms | Studio Lot, door airlock, avatar select, Office, Casting Hall (U05–U07), Contract, Storyboard, Scout | Walk-in/out in 3 rooms; load never blocks; 30 FPS Medium | 🤝 (scripts, prefabs, scene generators) + 👤 art |
| **M6** | Shooting complete | 5 stages, Classic/Direct/Auto, choreography runtime, dailies, wrap | A full film shot in all modes | 🤝 + 👤 animation/assets |
| **M7** | Post-production | Cut/Sound/VFX/Screening + lock + reveal | Polish modifier verified by simulator | 🤝 + 👤 audio/VFX assets |
| **M8** | Market + release + run + vault | Web/TV/Posters, premiere, box office, vault, milestones, force-out | Offline run (app closed 2 h) settles correctly | 🤝 |
| **M9** | Native Data Hub | N01–N19 in Compose, charts, ledger/CSV, talent, theatres, posters, rewards, settings | Every chart matches engine values (golden tests) | 🤖 (compile/test/preview here) + 🤝 (device look) |
| **M10** | Sync + notifications | Auto Backup rules, Play Games Saved Games, conflict merge, WorkManager, Glance widget | Two-device conflict test | 🤝 + 👤 Play Games project |
| **M11** | Art integration + tiers | Replace placeholders, lightmaps, LODs, quality tiers, PAD packs, device profiling | Budgets in §3.3 met | 👤 art/devices + 🤝 |
| **M12** | QA + release | Closed test, policy forms, store listing, signing | Play review passed | 👤 + 🤝 |

### 20.4 Work packages (what Claude does now vs later)

| ID | Package | Tag | Claude's part | Needs from you |
|---|---|---|---|---|
| P1-1 | PHP/SQL → JSON extractor (crew, theatres, brackets, tiers; quirk flags) | 🤖 | Write, run, diff against source | — |
| P1-2 | Kotlin `engine` (all formulas, RNG interface, verdicts, re-pricing) | 🤖 | Write + JUnit parity tests (JDK 21 present) | Approve quirk fixes (D5) |
| P1-3 | Tier extraction for **all 10** verdicts, distribution diffs | 🤖 | Script + report | — |
| P1-4 | Clock, ledger, state machine, settlement, catch-up | 🤖 | Write + property tests | — |
| P1-5 | Room schema + migrations + snapshot/export/import | 🤖 | Write; instrumented tests need an emulator (Android Studio present) | Start an emulator for DB tests (🤝) |
| P1-6 | Economy simulator + calibration of §15 constants | 🤖 | Run 100 k careers, propose constants | Approve tuned constants |
| P2-1 | Content JSON: 120 environments, scene cards, choreography for first genres, music/VFX metadata | 🤖 | Generate, validate | Review names/themes (🤝); real **audio files** (👤) |
| P2-2 | Content validators | 🤖 | Write + run | — |
| P3-1 | Unity bridge (C#) + Kotlin host (AAR) | 🤝 | Write all code + docs | **Install Unity Hub + Editor (pinned LTS)**, open project, build to phone |
| P3-2 | Unity editor generators (scenes/prefabs/ScriptableObjects from JSON) | 🤝 | Write editor scripts | Press "Generate" in Unity; report errors |
| P3-3 | Door-airlock, Lot, room loader, avatar scripts | 🤝 | Write scripts, prefab specs | Play-test, tweak feel |
| P3-4 | Shooting runtime (choreography, cameras, marks, UI Toolkit/uGUI) | 🤝 | Write C# + EditMode tests | Run PlayMode tests; feedback on feel |
| P3-5 | Editing/Sound/VFX/Marketing/Premiere/Vault scenes | 🤝 | Write logic + UI | Art/audio assets; play-test |
| P4-1 | Compose Data Hub N01–N19, charts, deep links | 🤖 | Write, compile with Android Studio SDK, Compose previews, unit tests | Look at it on device/emulator (🤝 for polish) |
| P4-2 | Play Games sign-in/Saved Games, leaderboards, achievements | 🤝 | Write integration | Create Play Console + Play Games project; add SHA-1; test accounts |
| P4-3 | WorkManager, notifications, Glance widget | 🤖 | Write + tests | Device check |
| P5-1 | **3D art**: characters, outfits, faces, animation clips, 12 environment kits, props, UI art | 👤 | Specs, naming, import settings, validators, review checklists | Licence/commission/produce (D1); deliver FBX/textures |
| P5-2 | **Audio**: BGM (40) + title songs (12) + SFX + ambience | 👤 | Metadata schema, wiring, loudness checks | Source/licence/compose |
| P5-3 | VFX art (particle prefabs, shaders) | 🤝 | Write shader/graph scripts, particle presets | Tweak visuals in Editor |
| P5-4 | Quality tiers, LODs, lightmap bake settings, PAD configuration | 🤝 | Config + scripts | Bake in Editor; measure on devices |
| P6-1 | Signing, Play Console listing, privacy policy, Data Safety, content rating | 👤 | Draft text, checklists | Accounts, forms, submission |
| P6-2 | Closed testing, device matrix, playtests | 👤 | Triage tooling, bug fixes | Testers/devices |
| P6-3 | Legal review (likeness, music, fonts) | 👤 | Asset inventory & credits generator | Counsel / licences |

### 20.5 Inputs required from you (decisions & deliverables)

| ID | Needed before | Decision / deliverable | Options | **Default if you don't decide** |
|---|---|---|---|---|
| D1 | M5 | Character & environment art source | license packs / commission studio / in-house | License packs + extend |
| D2 | M0 | Install **Unity Hub + Editor** on your Mac (needs your Unity account/licence) | — | Required for any 🤝 Unity task |
| D3 | M0 | Fictional names vs licensed likenesses | fictional / licensed | Fictional |
| D4 | M2 | Default shoot mode for new players | Direct / Auto first / Classic | Auto-Direct for film 1, then Direct |
| D5 | M1 | Which legacy quirks to fix (Appendix of base doc §2.9) | port as-is / fix | Fix all except actor/actress multipliers (keep configurable) |
| D6 | M2 | Fast-forward tickets & optional rewarded video | none / free daily only / daily + rewarded ads | Free daily only (no ads in v1) |
| D7 | M4 | Min device & target FPS | per §3.3 | Medium tier 30 FPS |
| D8 | M5 | Progressive vs full unlock of 120 locations | progressive / all | Progressive (§14.2) |
| D9 | M8 | Revenue payout default | weekly / at end | Weekly |
| D10 | M10 | Google accounts: Play Console + Play Games project | — | Required to test sync |
| D11 | M11 | Music/SFX source | compose / license library / commission | License library |
| D12 | M12 | Telugu UI in 1.0? | yes / English-only | English first, Telugu in 1.1 |

### 20.6 What Claude cannot do (so you can plan)

1. **Create final 3D art, rigs, animation clips or audio** — Claude can spec, name, validate and wire them, not model/animate/compose them.
2. **Run or visually verify Unity** until Unity is installed — scenes/prefabs/shaders/lighting bakes need the Editor.
3. **Judge game feel or visual fidelity** on a phone — you must play-test and send feedback (screenshots/notes), then Claude iterates.
4. **Create accounts or licences** (Unity, Play Console, Play Games, asset-store purchases, music licences) or submit to the store.
5. **Replace real-device performance testing** (thermals, memory, FPS) — Claude can add profiling hooks and read your exported logs.
6. Legal sign-off.

### 20.7 Working agreement

Claude delivers **one milestone per branch/PR**, always including: code, tests run (with output), updated docs, and a short "what you need to do now" list. Anything marked 🤝 ends with an explicit checklist ("open Unity → menu *HitandFut ▸ Generate Content* → press Play in scene X → expect Y"). Decisions are logged in `docs/decisions.md`. Work starts with **M1/M2 (fully autonomous)** while you install Unity and answer D1–D4.

### 20.8 Roadmap

```mermaid
gantt
  dateFormat  YYYY-MM-DD
  title Calendar view (small team + licensed art) — planning figures
  axisFormat  %b
  section Foundations
  M0 Decisions + spikes         :m0, 2027-01-04, 4w
  M1 Engine parity              :m1, 2027-01-04, 5w
  M2 Clock/ledger/persistence   :m2, after m1, 4w
  M3 Content pipeline           :m3, after m1, 4w
  section Unity game
  M4 Bridge + vertical slice    :m4, after m0, 6w
  M5 World + develop rooms      :m5, after m4, 8w
  M6 Shooting complete          :m6, after m5, 8w
  M7 Post-production            :m7, after m6, 5w
  M8 Market, release, vault     :m8, after m7, 6w
  section Native + services
  M9 Data Hub                   :m9, after m2, 10w
  M10 Sync + notifications      :m10, after m9, 5w
  section Finish
  M11 Art integration + tiers   :m11, after m6, 14w
  M12 QA + release              :m12, after m8, 8w
```

Roughly **10–11 months** for a small team with licensed art. If you work solo with Claude, **M1–M3, M9 and the tools finish fast** (autonomous); the schedule is then bounded by **Unity play-testing loops and art/audio sourcing**, not by code.

---

## 21. Risks and open decisions

| Risk | Impact | Mitigation |
|---|---|---|
| Stylised-realistic art cost/size | Budget, install size | Licensed kits, modular characters, PAD, tiers (§3) |
| Unity-as-host + Kotlin AAR + native Activities unproven | Blocks everything | Spike S1 first; fallback Unity-as-a-Library |
| Mid-range device performance with detailed characters | Bad frame rate | Tiering, LODs, baked lighting, ≤ 3 hero characters per shot, early device profiling |
| 1 min/day makes runs long | Impatience | Passive runs, weekly settlement, tickets, notifications |
| Economy drift from new systems (post, promo, rights) | Balance | Reserve funding, caps, simulator gate |
| Likeness/music rights | Store rejection | Fictional characters; licensed/original audio |
| Play Games dependency | Sync failure | Guest play, Auto Backup, export |
| Scope (31 Unity rooms) | Schedule | Vertical slice first; rooms share kits and UI components |

Open decisions are D1–D12 in §20.5 with defaults.

---

## 22. Definition of Done

- [ ] All 20 legacy features (F1–F20) mapped to screens (Appendix A) and implemented.
- [ ] 1 min = 1 game day everywhere; weekly settlement + offline catch-up correct; no double credit.
- [ ] Player avatar visibly walks into and out of every room (U03 spec) with no black loading screens.
- [ ] Shooting uses moving characters, live camera cuts, marks; Kotlin owns all scoring and money.
- [ ] Editing, BGM, VFX, promotions (Web/TV/Posters), release, revenue vault functional.
- [ ] Classic mode reproduces legacy distributions within tolerance; Direct/Auto calibrated.
- [ ] Quality tiers meet §3.3 on the device matrix; install-size target met.
- [ ] Native Data Hub screens N01–N19 with charts and CSV export.
- [ ] Save/restore, export/import, optional cloud sync verified.
- [ ] All art, audio, fonts and names are licensed or original.

---

## Appendix A — Legacy feature parity (F1–F20) → v2 screens

| Legacy | Feature | v2 |
|---|---|---|
| F1 | Register/login/forgot/activate | N01 consent + optional Play Games; U01 profile |
| F2 | Dashboard | U02 Lot pins + N02 Data Hub |
| F3 | Make a movie | U04–U08 (wizard in 3D rooms) + N06 for list browsing |
| F4 | Ready for shoot | U02 pins, U11 stage select, N03 |
| F5 | Shooting | U11–U14, D01 |
| F6 | Shoot-out | U18 lock + U19 reveal |
| F7 | Release / add centres / distribute | U24 (+ G10 distributors at Lv 10) |
| F8 | Box-office run, force-out | U26, U28 |
| F9 | Movie report | N04, N05 |
| F10 | Posters | U23, N12 |
| F11 | Catalogs & profiles | N06, N07 (+ U05–U07 selection) |
| F12 | Catalog CRUD/uploads | Build-time content pipeline only |
| F13 | My statistics | N08 |
| F14 | Global statistics | N13 |
| F15 | News | N10 |
| F16 | Earn | N14 |
| F17 | Profile | U01, N15 |
| F18 | Theatre explorer | N11 |
| F19 | Crew P/L job | computed live (N06/N07) |
| F20 | Ops (backup/cron/health) | Auto Backup, Saved Games, export (N17), WorkManager (N18) |

## Appendix B — Regenerating the wireframes

```bash
cd v2-app/tools/wireframes
python3 build.py --catalogue ../../wireframes/SCREENS.md   # HTML + PNG + gallery + catalogue (needs Google Chrome for PNGs)
python3 build.py --no-png                                    # HTML only
```

The screen specs in §9 are generated from `screens_unity1.py`, `screens_unity2.py`, `screens_native.py` (single source for the wireframes and the element tables).

## Appendix C — Glossary

**Airlock** door-hidden scene load · **Beat** one of 5 story stages · **Buzz** pre-release hype 0–100 · **Centre** theatre screen count · **Final Cut Lock** irreversible end of post, runs the shoot-out · **Hype gap** Buzz above film quality · **Reserve** four legacy unused scene-cost units repurposed for post/promo · **Take** one shot of a stage · **Tier** quality tier Low/Medium/High.

*End of document.*
