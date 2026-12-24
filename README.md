# HitandFut v2

Offline Android game (Unity 3D world + native Android data hub) — the rebuild of the legacy PHP/MySQL *HitandFut* web game.

This branch (`v2-app`) contains **only v2 work** plus a small `old/` folder of legacy reference code.

| Path | What |
|---|---|
| [`v2-app/Android Final Design.md`](v2-app/Android%20Final%20Design.md) | Final design: game flow, time system (1 min = 1 game day), economy, architecture, 51 wireframes |
| [`v2-app/Implementation Plan.md`](v2-app/Implementation%20Plan.md) | Phase-by-phase plan (P0–P14), what Claude builds vs what needs the owner, open doubts |
| [`v2-app/wireframes/`](v2-app/wireframes/index.html) | HTML + PNG wireframes (gallery in `index.html`) |
| `v2-app/tools/wireframes/` | Wireframe generator (`python3 build.py`) |
| `old/` | **Read-only legacy reference** (PHP economy/flow logic, schema, seed data, original design docs). Input for the Phase 1 extractor; not part of the app |

Planned (created phase by phase, see the plan): `v2-app/android-core`, `v2-app/android-hub`, `v2-app/unity-project`, `v2-app/content`, `v2-app/tools/*`.

The full legacy web game is untouched on the `master` branch.
