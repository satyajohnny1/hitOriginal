# Phase 5 spikes — checklists

Pass/fail is decided by the files the app writes; just send them to Claude. Find them on the phone with
`adb pull /sdcard/Android/data/com.hitandfut.producer/files/<file>` (USB debugging on).

## S1 — Unity ⇄ Kotlin ⇄ native screen (decides the "Unity is the host" architecture)
1. Unity: **HitandFut ▸ Spikes ▸ Create S1 scene**. Press Play in the Editor, tap **RUN S1** → every line should say PASS (this exercises the real Kotlin rules locally).
2. Plug in the phone ▸ File ▸ Build Profiles ▸ Android ▸ add the S1 scene ▸ **Build And Run**.
3. On the phone tap **RUN S1**. Expect PASS lines for HELLO, GET_SNAPSHOT, CREATE_FILM replay, CAST_QUERY, error mapping, then the **native placeholder screen** opens showing the game state; tap **Back to Studio**.
4. Kill the app and reopen: tap **Snapshot** — the spike film must still exist (save/restore through Kotlin).
5. Send `spike-s1.txt`.

**Pass:** all PASS, native screen opens and returns, state survives a restart. **Fail →** switch to Unity-as-a-Library (adds ≈ 1 week; Claude will propose the change).

## S2 — look and speed of the target visuals (decides art tiers)
Needs: a **stylised-realistic character prefab** (any licensed sample, rigged, ~15–20 k tris). Without it the scene uses capsules (checks lighting/post-FX only).
1. Select the character prefab in the Project window ▸ **HitandFut ▸ Spikes ▸ Set S2 character prefab from selection**.
2. **HitandFut ▸ Spikes ▸ Create S2 scene** (warm key light, fill lights, checker floor, bloom + vignette, 3 characters, PerfProbe).
3. Build And Run on your phone. Leave it for ~65 s; the overlay shows FPS and memory, then writes `spike-s2-medium.json`.
4. Send the JSON and a **screenshot** of the scene on the phone.

**Pass (Medium tier, Design §3.3):** `avgFps ≥ 30`, `p95Ms ≤ 40`, `allocatedGrowthMB` small, and the screenshot looks like the reference style to you. **Fail →** Claude proposes tier/budget changes (lower tris, baked lighting, fewer lights) and re-runs.
