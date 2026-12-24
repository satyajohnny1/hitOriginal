# HitandFut — Android App Design

> **Purpose.** Primary technical and UI/UX reference for rebuilding the existing PHP/MySQL web game *HitandFut* ("Hit & Flop" — a Tollywood movie-producer tycoon game) as a native Android app.
> **Hard constraints from the product owner:** (1) every existing feature is retained; (2) **zero infrastructure cost** — the app is ~99% local, and the remaining ~1% is Google-provided storage for save data and progress; (3) no application database server.
> **Document date:** 2026-12-24 · **Source analysed:** this repository, `master` @ `ddef77d` (plus uncommitted ops-tooling edits that do not affect gameplay).

---

## 0. How to read this document

| Marker | Meaning |
|---|---|
| 🟢 **EXISTING** | Behaviour I verified by reading the PHP source or SQL in this repo. File references are given. |
| 🔵 **PROPOSED** | A new idea / change for the Android version. Never assume it exists today. |
| ⚠️ **QUIRK / DEFECT** | Existing behaviour that looks unintended. Listed so it is *consciously* ported or fixed, not accidentally copied. |
| ❓ **OPEN** | A decision the product owner must make. |

**Verification boundary.** Everything marked EXISTING was read in source. Things I did *not* fully read are called out explicitly (e.g. of the 10 box-office tiers, the first six were read in full, HIT partially, and the top three only through their week-1/week-2 lines; all ten are identified by line range in Appendix A so they can be extracted mechanically and diffed). No production database was available — schema facts come from `db/migrations/createTables.sql` and the PHP queries, which means columns that exist only in production (see §3.6 `pl` columns) are flagged rather than assumed.

**Credentials.** Several legacy files (`config.php`, `connect.php`) and the seed `Data.sql` contain hard-coded database credentials and plaintext user passwords. They are intentionally **not reproduced** here; see §2.9 for the remediation note.

---

## 1. Executive summary

**What the game is today.** A producer logs in, spends virtual rupees (starting balance ₹5 Cr by schema default) to assemble a film — director(s), actor(s), actress(es), writer(s), music director(s), cinematographer, editor — then "shoots" five scene groups by pressing buttons that roll a **random 1–10 quality score** (re-shoots cost more). The five best scores average into a 0–5 star rating, which maps to a verdict (DISASTER … INDUSTRY HIT), a number of theatres, and a day-by-day box-office run that plays out in real time (10 s = 1 day). The producer can pay to add theatres, watches the run, and collects the money. Posters are generated server-side with GD.

**Three findings that shape the Android design**

1. **The shooting step is pure luck, and crew choice does not affect it.** Scene quality is `rand()`; cast/crew ratings are *outputs* (they change after release) but never *inputs* to quality. Budget affects theatre count, not quality. (Verified: `ratingAjax.php`, `shootout.php`.) This is the biggest gameplay opportunity (§5).
2. **The world is shared and global.** Crew rates/ratings are mutated by every player's results, news is global, and crew "availability" is computed across all players' movies in a 100-movie window. A local app cannot share that — it becomes a **per-save world state** (§3.7, §6.6).
3. **All "live" logic is deterministic arithmetic over a few tables.** There is no external API in the gameplay path. The whole game can run offline in a pure-Kotlin engine; the only thing a backend ever did for gameplay was persist state.

**Storage decision (answering "how do other games do this on Google Play at zero cost?").**
Mainstream mobile games with no backend use a **layered, Google-hosted persistence stack**, all free to the developer:

| Layer | What it is | Role here | Limits (verified in Google docs) |
|---|---|---|---|
| **L0 – Local Room/SQLite** | On-device DB | Source of truth; 100% of gameplay reads/writes | Device storage |
| **L1 – Android Auto Backup** | OS backs app data up to the user's own Google Drive | Silent restore on a new phone / reinstall | 25 MB per app per user, ~nightly, no charge, doesn't count toward user's Drive quota |
| **L2 – Play Games Services *Saved Games*** | Google-hosted per-player save slot(s) | Explicit cross-device sync + "progress" | 3 MB data blob + 800 KB cover image per saved game; no charge |
| **L3 – PGS Leaderboards & Achievements** | Google-hosted | Replaces the old cross-player pages (`alldata`, `allcollections`, producer list) | Free |
| **L4 – Export/Import file** | User-owned file via Storage Access Framework | Last-resort manual backup, migration from web | User storage |

There is **no custom server, no Firebase project, no SQL host, no auth system**. Identity = the player's Google Play Games profile. Detailed design in §6.5–6.7.

**Scope of proposed gameplay change.** The existing random mode is preserved as **"Classic"**; a skill-based **"Direct the Scene"** mode (timing meter + scene cards + crew synergy) is proposed as the default for mobile, calibrated so the overall win-rate/economy stays comparable (§5, §8).

---

## 2. Existing system analysis 🟢

### 2.1 Product concept

- Brand: **HitandFut** ("Hit and Flop"). Setting: Telugu cinema (Tollywood); currency in ₹ with Indian grouping — **1 lakh = 10⁵, 1 crore (Cr) = 10⁷**. UI strings are English; Telugu/Hindi appear only on generated posters (`poster/telugu/`, `hindi/`).
- Player = a *producer* with a studio **banner** name (`tolly_user.banner`) and a rupee **balance** (`tolly_user.bal`, default ₹5 Cr = 50,000,000).
- Goal (implicit): grow balance by making profitable films; stats pages track hit ratio, P/L, per-crew results.

### 2.2 Technology and repository layout

| Area | Implementation |
|---|---|
| Language/runtime | PHP (mysqli; `declare(strict_types=1)` in newer files; PHP 8 syntax such as `match`, `str_contains`) |
| Database | MySQL/MariaDB (InnoDB, mostly `utf8`/`utf8mb4`) |
| Front end | Server-rendered PHP pages + jQuery + Bootstrap 3 admin template ("FlatLab"/"Modern" style — see README), DataTables, toastr, FlipClock, Odometer, rrssb share buttons |
| Sessions | Custom DB-backed session handler (`session_init.php`, table `db_sessions`, 72 h lifetime) |
| Migrations | Phinx (`phinx.php`, `db/migrations/*.php` wrap `createTables.sql`, `add_indexes.sql`, `Data.sql`). The README says migrations auto-run from `db.php` and cache in `db/migrations/.migrated`, but the current `db.php` contains **only** the connection code and no other PHP file references Phinx — so the auto-run claim is **not verified** in this checkout (migrations may be run by the deploy pipeline instead). |
| Config | `.env` / `.env.dev` loaded by `env.php` → `db.php` |
| Email | SendGrid (Composer), plus SMTP/Resend/MailerSend options in `email_config.php` / `smtp_helper.php` |
| Posters | PHP GD (`poster/poster-v2.php`, `serve.php`, `regenallposters.php`), fonts/backgrounds/actor cut-outs in `poster/` |
| Hosting/deploy | README: `hitapp.wasmer.app`; GitHub-Actions FTP / DeployHQ; external cron pings (`cron.php`, `health.php`) |
| Dependencies | `composer.json`: `sendgrid/sendgrid ^8`, `robmorgan/phinx ^0.16`, `symfony/yaml ^7.4` |

Top-level file families (full index in Appendix C):

```
Auth ............ index.php login.php register.php *Ajax.php forgot.php activation.php session_init.php sessionCheck.php
Game pipeline ... makemovie.php makemovie2.php makemovieAjax.php  readyforshoot.php  shooting.php ratingAjax.php shootingAjax.php
                  shootout.php  readyforrelease.php release.php addcenters.php released.php  readyforrun.php running.php runningAjax.php forceout.php  movie.php
Catalogs ........ listactors|listactress|listdirectors|listwriters|listmisic|listcine|listeditors|listproducers.php  actor|actress|director|writer|music|cine|editor.php  listAjax.php
Stats/social .... userdashboard.php mydata.php myreleaseddata.php proddata.php alldata.php allcollections.php news.php earn.php share.php thInfo.php
Posters ......... poster/*  hindi/*  (movie.php / running.php trigger generation)
Admin/ops ....... bkp.php cron.php cron_helper.php email_config.php smtp_helper.php health.php tools/* actordata.php actorupload.php get/*
Legacy/dead ..... index_old.php index_good.php makemovieII.php config.php connect.php finance.php distribute.php (template stubs) a.php test.php ...
```

### 2.3 Actors / roles

| Role | Evidence | Capabilities |
|---|---|---|
| Producer (`utype='user'`) | `tolly_user.utype` default `'user'` | Full gameplay |
| Admin (`utype='admin'`) | Seed users are `admin`; `sidemenu.php` has an admin block guarded by `'adminXXX'` (effectively disabled) | Catalog CRUD via `listAjax.php`, uploads via `actorupload.php`, ops tooling (backup, cron, email, health) |

> ⚠️ In practice every seeded account is `admin`, and the gate in `sidemenu.php` can never match, so authorization is effectively "any logged-in user".

### 2.4 Feature inventory

| ID | Feature | Primary files | Tables touched |
|---|---|---|---|
| F1 | Register / Login / Logout / Forgot / Activate | `register.php`, `registerAjax.php`, `login.php`, `loginAjax.php`, `logoutAjax.php`, `forgot.php`, `activation.php` | `tolly_user`, `db_sessions` |
| F2 | Producer dashboard | `userdashboard.php`, `userdashboardAjax.php`, `navbar.php`, `sidemenu.php` | `tolly_ready_for_shoot`, `tolly_news` |
| F3 | **Make a movie** (wizard: basics → director → actors → actresses → writers → music/cine/editor → confirm) | `makemovie.php`, `makemovie2.php`, `filterAjax.php`, `filterAjax2.php`, `makemovieAjax.php` | `tolly_ready_for_shoot` (+RW), `tolly_user`, `tolly_s1..s9`, `tolly_news`, all crew tables (R) |
| F4 | Ready-for-shoot queue | `readyforshoot.php` | `tolly_ready_for_shoot` |
| F5 | **Shooting** (5 scene groups, shoot/re-shoot) | `shooting.php`, `ratingAjax.php`, `shootingAjax.php` | `tolly_s1..s5`, `tolly_ready_for_shoot`, `tolly_user` |
| F6 | **Shoot-out** (verdict, crew re-pricing, box-office model, theatre allocation) | `shootout.php` | `tolly_s1..s5`, all crew tables (W), `tolly_ready_for_shoot`, `tolly_release` (W), `centers` (W), `thearterslist` (R), `tolly_news` |
| F7 | Ready-for-release queue; **Release** (direct or add centres); Distribute tab | `readyforrelease.php`, `release.php`, `released.php`, `addcenters.php` | `tolly_release`, `tolly_ready_for_shoot`, `tolly_user`, `tolly_news`, `centers` |
| F8 | **Box-office run** (live collections/centres/clock), force-out | `readyforrun.php`, `running.php`, `runningAjax.php`, `forceout.php` | `tolly_release`, `tolly_ready_for_shoot`, `tolly_user` |
| F9 | Movie report page | `movie.php` | `tolly_release`, `tolly_ready_for_shoot` |
| F10 | Poster generation (main + 50/75/100/150/175-day variants) | `poster/poster-v2.php`, `poster/serve.php`, `poster/regenallposters.php` | `tolly_release.poster`, `tolly_ready_for_shoot` |
| F11 | Catalog browse + profile pages (7 crew types + producers) | `list*.php`, `actor|actress|director|writer|music|cine|editor.php` | crew tables, `tolly_ready_for_shoot` |
| F12 | Catalog / user CRUD (inline add/edit) and image upload | `listAjax.php`, `actorupload.php`, `actordata.php`, `get/*` | crew tables, `tolly_user` |
| F13 | My statistics (released movies, result breakdown, hit ratio, last ratings) | `mydata.php`, `myreleaseddata.php`, `proddata.php` | `tolly_ready_for_shoot`, `tolly_release` |
| F14 | Global statistics (all producers' released films / collections) | `alldata.php`, `allcollections.php` | `tolly_ready_for_shoot`, `tolly_release` |
| F15 | News feed | `news.php`, dashboard widget | `tolly_news` |
| F16 | Earn money by sharing | `earn.php`, `earnAjax.php`, `share.php` | `tolly_user` |
| F17 | Producer profile (banner text, picture) | `myprofile.php`, `myprofileAjax.php`, `myuploadAjax.php` | `tolly_user` |
| F18 | Theatre explorer / centre lists per movie | `thInfo.php` | `thearterslist`, `centers`, `tolly_release` |
| F19 | Crew P/L recompute job | `pf.php` | crew tables (`pl` column), `tolly_ready_for_shoot` |
| F20 | Ops: DB backup (SQL dump, email), scheduler, email config, health dashboard | `bkp.php`, `cron.php`, `cron_helper.php`, `email_config.php`, `smtp_helper.php`, `health.php`, `tools/*` | `tolly_cron_config`, `tolly_email_config` |

Navigation entry points listed in `sidemenu.php` that point at **files that do not exist**: `introduce.php`, `relese.php`, `mydistributeddata.php`, `myfinancedata.php`. `finance.php` and `distribute.php` are untouched DataTables demo templates (no game queries). The *Distribute* tab in `release.php` is a placeholder that reads: "We Dont Have Enough Distributers to Release the Movie, So go with Own Release." These are **not features** and need no Android parity (but see §8 for an optional real "Distributors" mechanic).

### 2.5 Movie lifecycle (state machine) 🟢

Status lives in `tolly_ready_for_shoot.status`; the sub-stage while shooting lives in `.s` (`s1_a` … ) and `.progress` (0–100).

```mermaid
stateDiagram-v2
    [*] --> ready: makemovieAjax.php - INSERT, progress 30, balance minus cast cost
    ready --> ready: ratingAjax.php - each shoot or re-shoot (stage, progress, balance minus cost)
    ready --> shootout: shootout.php - verdict, theatres, box-office model, crew re-priced
    shootout --> shootout: addcenters.php - pay 4,00,000 per centre, model re-run
    shootout --> running: released.php - rel_date set, news item
    running --> out: runningAjax.php (day at or past max_days, once) or forceout.php
    out --> [*]: collection credited to balance
```

Dashboard buckets use the same names: `ready`, `shootout`, `running`, `out` (`userdashboard.php:74,114,155`; `mydata.php:140`).

### 2.6 Feature flows

#### F1 — Authentication 🟢
1. `register.php` → POST `registerAjax.php` (`username`, `password`, `email`, `banner`). If email exists → message; else `INSERT tolly_user(... status='active', pic='pic/u1.jpg')`. Starting `bal` comes from the column default (50,000,000).
2. `login.php` → POST `loginAjax.php`: `SELECT ... WHERE email=? AND password=?` (string-interpolated, plaintext compare). On success writes `$_SESSION['s_uid','s_user','s_email','s_pic','s_banner','s_type']` and forces `status='active'` (activation e-mail step was disabled).
3. Every page starts with `sessionCheck.php` → redirect to `login.php` if no `s_uid`. Balance is refreshed per request by `balance.php` into `$_SESSION['s_bal']`.
4. `forgot.php` e-mails the stored password via a mail endpoint (hard-coded legacy hostnames). `activation.php` sets `status='active'` from a link (unused after step 2).
5. `logoutAjax.php` destroys the session.

**Android:** no server accounts. Identity = Play Games player (§6.5). Forgot-password and activation have no equivalent (nothing to forget).

#### F2 — Dashboard 🟢
Four panels from `userdashboard.php`: up to 5 movies each in `ready`, `shootout`, `running` (ordered by `dt`), the 10 latest `tolly_news`, a result-count chart (`userdashboardAjax.php`: `GROUP BY result` for `status='out'`), a **hit ratio** (movies with `rating > 3` ÷ released) and the last 5 ratings.

#### F3 — Make a movie 🟢 (`makemovie.php`, `makemovie2.php`, `makemovieAjax.php`)

**Step 1 — Basics (`#tab1`).** Inputs: *Title*, *Budget in crore* (`inC`, `max` = current balance in Cr; rupee value = Cr × 10,000,000 shown read-only).
**Steps 2–5 — Crew (`makemovie.php`).** Tabs *Director, Actors, Actress, Writer, Make Sure*. Each tab is a DataTable of candidates with columns *name, Rem(uneration in Cr), Rating, P/L, #Movies* and checkboxes.
- Up to **3 per role** — the JS limit toast was verified for directors, actors and musicians (`Maximum 3 Directors/Actors/Musicians Only`); actress and writer limits were not individually inspected, but the schema carries 3 slots for each (`d2,d3,a2,a3,ac2,ac3,w2,w3,m2,m3`). Cinematographer and editor are **single** (`cid`, `eid` only).
- Running total **"so far"** = Σ remuneration of everything chosen. Submit is blocked with toasts if: balance < budget or < so-far; so-far > budget ("Allocate Sufficient Budget"); any required role empty; title/budget empty.
- ⚠️ *Primary slot quirk:* the JS builds `"id!id!id"` by **prepending** each checked box, so the primary (`did/aid/acid/wid/mid`) is the **last checked in table order**, secondaries follow. Android should make "primary" an explicit star toggle.

**Availability filter 🟢 (important mechanic).** On load, each page computes `MAX(rid)` over `tolly_ready_for_shoot`, defines a **window of 100 rids** (`floor(max/100)*100 … ceil(max/100)*100`), then for every crew member looks at movies in that window with `status='out'` and their `result`:
- no such movie → `pending` (**available**)
- all results ∈ {FLOP, BELOW AVERAGE, AVERAGE} → `FLOP`
- otherwise → `active` (**already worked a non-flop this window → hidden**)

Only `pending` rows are rendered server-side (`makemovie.php:225,328,435,539`; `makemovie2.php:190,282,372`); the dropdown (*Pending / All / Flop Only*) fetches other sets from `filterAjax.php` / `filterAjax2.php`. Effect: a crew member who delivered a hit is "booked out" until the next 100-rid window; flop-only crew can be re-hired.
> ⚠️ `DISASTER` and `UTTER FLOP` are *not* in the flop list, so a crew member whose only film was a disaster is labelled `active`, not `FLOP`.

**Step 6 — Music, cinematography, editor (`makemovie2.php`)** — same pattern (music ≤ 3). Also a free-text **notes / co-director** field (`_codir_names`, default `-- NOTES--`). Final submit is a GET form to `makemovieAjax.php`.

**Persist (`makemovieAjax.php`)** 🟢
1. Reads everything from `$_GET` (budget, so-far, ids, names, notes).
2. `grade`: intended A–E by budget. ⚠️ the conditions are impossible (`250000000>$budget && $budget>400000000`), so the result is **`X` if budget > 400,000,001 else `E`** for every film.
3. `INSERT tolly_ready_for_shoot` with `status='ready'`, `progress=30`, `pic='pic'`, `dt=CURDATE()`.
4. `bal -= sofar` (**cast cost is paid at creation**).
5. Scene budget: `unit = (budget − sofar) / 9`. For each of **9 scene rows** (`tolly_s1 … tolly_s9`): `a = unit + rand(10–20 %) − rand(10–20 %)` (net ±~10 %), `b ≈ 2×a ± jitter`, `c ≈ 3.5×a ± jitter` (jitter terms use `s1_a` for all rows). The a/b/c numbers are the **costs** of shoot / re-shoot / second re-shoot.
6. Re-selects the new row by `uid + title` to learn `rid` (⚠️ duplicate titles collide).
7. Inserts a `tolly_news` item ("New Movie is announced!! …") and redirects to `readyforshoot.php`.

#### F4 — Ready for shoot 🟢
Card list of the user's `status='ready'` movies (title, cast, director, budget, so-far, progress bar) with a **Shoot** link → `shooting.php?rid=`.

#### F5 — Shooting 🟢 (`shooting.php`, `ratingAjax.php`, `shootingAjax.php`)
Five scene groups are rendered and wired in the UI (although nine cost rows exist):

| # | UI label | Attempts exposed in UI |
|---|---|---|
| 1 | Intro Scenes | Shoot (a), **ReShoot** (b) |
| 2 | First Half Scenes | Shoot (a) only |
| 3 | INTERVAL Scenes | Shoot (a), **ReShoot** (b) |
| 4 | 2nd Half Scenes | Shoot (a) only |
| 5 | CLYMAX Scenes | Shoot (a), **CLYMAX Reshoot** (b) |

(Verified by button ids in `shooting.php`: `s1_a/b`, `s2_a`, `s3_a/b`, `s4_a`, `s5_a/b`. A third attempt `c` exists in `ratingAjax.php` and the DB but **no button reaches it**. Scenes 6–9 exist in the DB and in `ratingAjax.php`'s progress map but have no UI.)

Flow per click → `ratingAjax.php?rid&now=sN_x&sN_x_cost=…`:
- **Rating roll:** `a ~ U[1.0, 10.0]` · `b ~ U[2.5, 10.0]` · `c ~ U[4.0, 10.0]` (0.1 steps, `mt_rand`).
- **Best-of:** `sN_best = max(this roll, previous attempts)`.
- **Charge:** `bal -= cost`, `sofar += cost` (⚠️ **cost is taken from the query string** the client sends, not from the DB).
- **Advance:** `tolly_ready_for_shoot.s` ← next sub-stage (`sN_b`, `sN_c` or `s(N+1)_a`); `progress` from a fixed map (s1: 40/40/20, s2: 50, s3: 60/60/65, s4: 65/65/70, s5: 70/70/75 …, 9: 90–95).
- All three writes happen in one DB transaction (`db_transaction` in `db_helper.php` — the only file using prepared statements).
- `shootingAjax.php?rid&s=sN` returns `{a,b,c}` flags (which attempts already have a rate) so the UI can **resume** mid-shoot on reload.
- Last button *Shooting Completed* → `shootout.php?rid=&uid=`.

#### F6 — Shoot-out 🟢 (`shootout.php`, ~1550 lines — the heart of the economy)
Order of operations:

1. **Best scene scores.** For scenes 1–5 take `max(a,b,c)` → store in `sN_best`; `ratesum = Σ best` (0–50).
2. **Star rating:** `rateavg = (ratesum / 5) / 2` → 0.0–5.0.
3. **Crew "point"** from `rateavg`:

   | rateavg | point | | rateavg | point |
   |---|---|---|---|---|
   | < 1.25 | −5 | | 3.25 – 3.50 | **−1** ⚠️ |
   | 1.25 – 2.0 | −4 | | 3.50 – 3.75 | +1 |
   | 2.0 – 2.5 | −3 | | 3.75 – 4.0 | +2.5 |
   | 2.5 – 2.85 | −2.5 | | 4.0 – 4.5 | +3.5 |
   | 2.85 – 3.0 | −2 | | ≥ 4.5 | +5 |
   | 3.0 – 3.25 | 0 (gap in code) | | | |

   ⚠️ A film that earns "ABOVE AVERAGE" (3.25–3.65) still *lowers* crew value for 3.25–3.5.
4. **Crew re-pricing (writes to the *global* crew tables).** For every credited person (primary + 2nd + 3rd of each role, plus cine and editor):
   `rate' = rate × (1 + point × m)` where the per-role multiplier `m` ranges from 0.0125 to 0.10 (full table in Appendix A.3); floor ₹1,00,000 (₹70,000 for some secondary writers/directors ⚠️); `rating' = rating + point` (a cap of 16 is applied **before** adding the point, so ratings can exceed 16 ⚠️).
5. **Verdict (`result`)**:

   | rateavg | result | rateavg | result |
   |---|---|---|---|
   | < 1.5 | DISASTER | 3.25 – 3.65 | ABOVE AVERAGE |
   | 1.5 – 1.75 | UTTER FLOP | 3.65 – 4.0 | HIT |
   | 1.75 – 2.75 | FLOP | 4.0 – 4.2 | SUPER HIT |
   | 2.75 – 3.0 | BELOW AVERAGE | 4.2 – 4.4 | BLOCKBUSTER |
   | 3.0 – 3.25 | AVERAGE | ≥ 4.4 | INDUSTRY HIT |

6. **Opening theatre count `rel_cent`** by **actual spend `sofar`** (not declared budget):

   | Spend (₹) | Cr | rel_cent = rand(lo, hi) |
   |---|---|---|
   | < 1 Cr | | 40 – 120 |
   | 1 – 3 Cr | | 70 – 185 |
   | 3 – 5 Cr | | 125 – 280 |
   | 5 – 8 Cr | | 150 – 350 |
   | 8 – 12 Cr | | 200 – 420 |
   | 12 – 15 Cr | | 300 – 490 |
   | 15 – 20 Cr | | 400 – 800 |
   | 20 – 30 Cr | | 500 – 900 |
   | 30 – 40 Cr | | 800 – 1200 |
   | 40 – 50 Cr | | 800 – 1400 |
   | 50 – 60 Cr | | 1200 – 1500 |
   | 60 – 75 Cr | | 1500 – 2000 |
   | 75 – 90 Cr | | 2000 – 2500 |
   | 90 – 110 Cr | | 2500 – 3300 |
   | 110 – 125 Cr | | 3200 – 3800 |
   | 125 – 150 Cr | | 3400 – 4000 |
   | > 150 Cr | | 3800 – 4000 |

   (`shootout.php:647-682`; ⚠️ exactly ₹150 Cr falls through to a `rand(200,2500)` else-branch.)
7. **Box-office model** `centers($rateavg, $rel_cent)` — one branch per verdict tier (`shootout.php:696-1262`). Shape (identical across tiers, constants differ):
   - **Theatre count at milestones** decays by dividing the previous milestone: `wk1 → wk2 → d25 → d50 → d75 → d100 → d125 → d150 → d175 → d200 → d250 → d300 → d350 → d365 → d400 → d450 → d500 → d600`. Each is `round((prev/x₁ + prev/x₂ [+ prev/x₃]) / 2or3)`; hit tiers use divisors near 1.1–1.8 (slow decay), flop tiers 4–19 (collapse).
   - **Collection per bucket** = `centres × rand(lo,hi) × days-in-bucket` (7 for weeks, 25 for most later buckets, 50/15/100 for the long tail).
   - `max_coll` = Σ buckets; `profit = max_coll − sofar`.
   - **`max_days`**: first milestone whose centre count is `< 1` picks a random day inside that bucket (e.g. no 2nd-week theatres → `rand(7,14)`); if none collapse → fixed `25` (⚠️ an apparent fallthrough).
8. **Persist:** `tolly_ready_for_shoot` ← `status='shootout'`, `collection`, `profit`, `result`, `progress=100`, `rating`. **`INSERT tolly_release`** with all buckets, `r1/r2/r3` review ratings (quarter-star roundings of `rateavg`), `max_days`, plus equal "area" splits `a1..a6` (= ÷6; written only, never read elsewhere). News item "Shooting Completed!!".
9. **Theatre allocation** (`shootout.php:1361-1533`). From `thearterslist`: for each city with **> 10 theatres** (18 cities in the seed) pick `ceil(count/6)+1` random theatre ids; add **all** theatres of the smaller cities; shuffle. The 25-day list is the first `d25_cent` ids of that pool (clamped to the pool size); then each later list is a **nested random subset** of the previous one, sized by that milestone's centre count (50 → 75 → 100 → 150 → 175 → 200 → 250 → 300). They are stored as **comma-separated id lists** in `centers` (one row per movie). `maxlist` holds **a single theatre id** (the first id of the smallest non-empty list — "the theatre that ran longest"). Consequence: later milestones always run in a subset of the earlier theatres.
10. Redirect → `readyforrelease.php`.

> ⚠️ `shootout.php` has **no status guard** — calling it again re-applies crew re-pricing. ⚠️ The week-1 term `$wk1_coll * rand(...)` multiplies a variable that is always `0`, so only the `rel_cent × rand` term contributes (and in the DISASTER tier week-1 collection is **0**). ⚠️ INDUSTRY HIT uses `rand(890000,100000)` (looks like a typo; yields ~10× the neighbouring tier's per-centre rate). ⚠️ Several `rand(lo,hi)` calls have lo > hi (e.g. `rand(400,300)`); PHP tolerates this.

#### F7 — Release 🟢
- `readyforrelease.php` lists `status='shootout'` with **Release** → `release.php?rid=`.
- `release.php` shows title, cast, spend and **"Releasing in N Centers"** with two choices:
  - **Direct Release** → `released.php`: `status='running'` on both rows, `rel_date = now (America/New_York, 12-hour `h` format ⚠️)`, news item "New Release", redirect to `readyforrun.php`.
  - **Add centres** form: `addcent ∈ [−500, 1500]` × **₹4,00,000 per centre** (the heading says 3,00,000 ⚠️; code uses 400000 at `release.php:245`); final centres capped at 4000 in the UI. Submits (GET) to `addcenters.php` with `cent`, `addcent`, `addsofar`, `nwbudget`.
- `addcenters.php` (a near-copy of `shootout.php` using `db_helper.php` transaction): **deletes** the `tolly_release` row, `bal -= addsofar`, sets `sofar = nwbudget`, recomputes scene bests and the whole box-office model with `rel_cent += addcent`, reinserts `tolly_release`.
  > ⚠️ `addsofar` and `nwbudget` are client-supplied; a negative `addcent` (allowed down to −500) **refunds** money. Re-running also re-applies crew re-pricing (same code path as shootout).
- *Distribute* tab: placeholder only (§2.4).

#### F8 — Box-office run 🟢 (`running.php`, `runningAjax.php`, `forceout.php`)
- `readyforrun.php` lists `status='running'` movies → **Box Office** → `running.php?rid=`.
- Client clock: `elapsed seconds = now − rel_date`; page toast states **"10 Seconds EQUALS 1 Day"**; `day = floor(elapsed/10)` (`running.php:566,756`). A FlipClock shows elapsed time; an Odometer shows collection; a flip counter shows days.
- Every **6 s** (`running.php:875`) the page calls `runningAjax.php?rid&day=`:
  - `unit_bucket = bucket_coll / (7|7|11|25|25|…)` (⚠️ 25-day bucket divides by **11**).
  - Piecewise-linear interpolation: days 0–6 in `rel_cen` centres, 7–13 in `1w_cen`, 14–20 `2w_cen`, then 25/50/75/100/125/150/175-day buckets; centres shown step down at fixed days.
  - For `day ≥ 175` and `< max_days` it returns `max_coll` outright (⚠️ jump; per-bucket data beyond 175 d isn't stored).
  - When `day ≥ max_days`: set both rows `status='out'`, **credit `bal += total_coll` exactly once** (guarded by `stat=='running'`), return `status:-1` → page toasts and redirects to `movie.php`.
- Poster milestone images swap at day > 50/75/100/150/175 (`pos_*` divs) and are generated on demand (F10).
- **Force out** (`forceout.php?id=`): sets `out` and credits `total_coll` immediately. ⚠️ **no status check** — repeated calls double-credit; also exits the run early with full collection.

#### F9 — Movie report 🟢
`movie.php` reads `tolly_release` + `tolly_ready_for_shoot` (all crew names incl. 2nd/3rd, result, rating, collection, profit, centre milestones, `r1–r3` review stars), shows posters, and a share bar (`share.php`, rrssb).

#### F10 — Poster generation 🟢
`poster/poster-v2.php` (GD, 1000×1500 JPEG):
- Inputs (GET): banner `b`, producer `p`, director `d`, actors `a/a2/a3`, actress `ac…`, cine `c`, editor `e`, music `m`, writer `w`, title `tit`, counts `fif/hun/fiv/t5/sev/onf` (centres at 50/100/175/25/75/150 days), `rid`, co-director notes.
- Randomised look: background `bg/bg{1–35}.jpg`, body font `fonts/{1–30}.ttf`, title font `fonts/{14–122}.ttf`.
- Hero cut-outs `poster/actors/<cleanedlowercasename>.png` at x-positions depending on 1/2/3 heroes; "HIT" badge (`actors/hit.png`); text blocks (cast line, title with underline, director, producer, crew line, co-director note).
- Milestone variants overlay a big "N days" label on the base poster. `serve.php?rid&type=main|50|75|100|150|175` rebuilds parameters from the DB and serves/caches in `poster/done/` (git-ignored). `tolly_release.poster` (`'no'|'yes'`) records that the main poster exists. `regenallposters.php` regenerates all.
- Asset inventory: **90** actor PNGs (19 MB), **38** backgrounds (4.7 MB), **123** fonts incl. 17 Telugu (16 MB) → **≈ 52 MB**.

#### F11–F12 — Catalogs 🟢
Eight list pages show *name, remuneration (Cr), rating, grade, #movies, P/L* (`LEFT JOIN` over `UNION ALL` of the primary/2nd/3rd columns for `status='out'` movies). Profile pages (`actor.php?id=` etc.) show the person, filmography, a result-count pie and hit ratio. `listproducers.php` lists producers (`tolly_user`). `listAjax.php` provides inline **add/edit** for catalog rows and users (string-built SQL); `actorupload.php` bulk-uploads images and inserts rows.

#### F13–F14 — Statistics 🟢
`mydata.php` / `myreleaseddata.php` / `proddata.php`: the user's `out` movies, `GROUP BY result` with count / Σ sofar / Σ collection, hit ratio, last 5 ratings. `alldata.php` / `allcollections.php`: **all producers'** `out` movies.

#### F15 — News 🟢
Global append-only feed (`tolly_news`: `news` HTML, `heading`, `pic`). Written on: new movie, shoot completed, release. Read: latest 10 on dashboard; full list in `news.php`.

#### F16 — Earn 🟢
`earn.php` shows three images with share buttons. **Any click** inside a `.share` container POSTs `earnAjax.php`: `bal += rand(100000, 10000000)` (₹1 lakh – ₹1 Cr). Banner text promises "Earn upto 10 CRORES". ⚠️ No cooldown, cap, or proof of sharing.

#### F17 — Profile 🟢
`myprofile.php` edits banner text; `myuploadAjax.php` uploads a banner/logo image; both `UPDATE tolly_user`.

#### F18 — Theatre explorer 🟢
`thInfo.php` lets the user browse `thearterslist` (id, code `TH2018…`, name, capacity, city, state) and see, for a movie `rid`, which theatres are in each milestone list from `centers`.

#### F19 — `pf.php` 🟢
Loops over every crew table and runs `UPDATE … SET pl = (SELECT ROUND((SUM(collection)-SUM(budget))/1e7,2) …)`. ⚠️ Targets a **`pl` column that does not exist in the migrations** (`createTables.sql`), so production schema has drifted or the script is stale. The list pages compute P/L on the fly instead.

#### F20 — Operations (no Android equivalent needed) 🟢
- `bkp.php`: SQL dump of all tables, email as attachment, UI for scheduler. `cron.php` + `cron_helper.php` (`CronParser`) run when an external pinger hits `/cron.php`; config in `tolly_cron_config`, mail in `tolly_email_config` (self-healing `CREATE TABLE IF NOT EXISTS`).
- `health.php` (HTML + `?format=json`): environment, MySQL latency, mail-provider config, SMTP handshake, backup storage.
- All of this exists *because there is a server*. With a local-first app it is replaced by §6.7.

### 2.7 Economy & balance summary 🟢

| Quantity | Value / rule |
|---|---|
| Starting balance | ₹5 Cr (column default); seed accounts ₹200 Cr |
| Cast cost | Σ crew `*_rate`, paid at movie creation |
| Scene cost | `(budget − cast)/9` per scene row ±10 %; re-shoot ≈ 2×, 2nd re-shoot ≈ 3.5× |
| Extra theatre | ₹4,00,000 each (−500…+1500) |
| Revenue | `total_coll` credited **once** when the run ends (or at force-out) |
| Free money | `earnAjax.php`: ₹1 lakh – ₹1 Cr per click, unlimited |
| Hit ratio (stats) | `rating > 3` ÷ released |
| Time scale | 10 s real time = 1 film day; longest runs ~500 days ≈ 83 min |

### 2.8 Baseline outcome distribution of the current random shooting 🟢 (computed)

Monte-Carlo (200 000 films, the exact roll ranges above, `rateavg = mean(best)/2`, verdict thresholds from `shootout.php`). *Best-of expected scene score:* **a only 5.49 → a+b 7.30 → a+b+c 8.22**.

| Verdict | A only (no re-shoots) | **Max the UI allows** (re-shoot S1, S3, S5 once) | Hypothetical a+b+c on all 5 |
|---|---|---|---|
| DISASTER | 1.5 % | 0.0 % | 0.0 % |
| UTTER FLOP | 2.9 % | 0.1 % | 0.0 % |
| FLOP | **45.3 %** | 14.1 % | 0.0 % |
| BELOW AVERAGE | 16.1 % | 13.6 % | 0.1 % |
| AVERAGE | 13.8 % | 17.9 % | 0.5 % |
| ABOVE AVERAGE | 14.0 % | 29.4 % | 7.1 % |
| HIT | 4.9 % | 16.9 % | 26.3 % |
| SUPER HIT | 1.0 % | 4.8 % | 24.1 % |
| BLOCKBUSTER | 0.4 % | 2.2 % | 23.0 % |
| INDUSTRY HIT | 0.1 % | 1.0 % | 19.0 % |
| *mean rateavg* | 2.75 | **3.29** | 4.11 |

Reading: today, **money is the only lever** (buy re-shoots) and the *optimal* strategy is always "re-shoot everything you can", producing only ~25 % hit-or-better. Because crew quality never enters the roll, players have no reason to prefer a ₹40 Cr director to a ₹1 Cr one *for quality*; the only reasons are theatre count (via spend) and flavour.

### 2.9 Defects & quirks inventory ⚠️ (do **not** port blindly)

| # | Where | Issue | Android action |
|---|---|---|---|
| 1 | `makemovieAjax.php` | Grade formula unreachable → always `E`/`X` | Define grade properly (A–E by budget bands) or drop |
| 2 | everywhere except `ratingAjax.php`/`addcenters.php` | SQL built by string concatenation (injection) | N/A on-device; use Room parameters |
| 3 | `tolly_user.password` | Plaintext passwords; e-mailed on "forgot" | Do **not** migrate credentials |
| 4 | `ratingAjax.php`, `makemovieAjax.php`, `addcenters.php` | Client supplies costs/amounts | Engine computes all money; UI sends intents only |
| 5 | `released.php`, `forceout.php`, `addcenters.php` | State changes on GET | Use-case methods with state guards |
| 6 | `forceout.php` | No status guard → repeated credit | Guard: only `RUNNING → OUT`, once |
| 7 | `addcenters.php` | Negative centres refund; client-sent amounts | Decide intended rule (§8 G9) |
| 8 | `earnAjax.php` | Unlimited free money | Replace with capped daily reward |
| 9 | `shootout.php` | No status guard, re-applies crew changes | Idempotent `finalizeShoot()` |
| 10 | `shootout.php` | `$wk1_coll * rand` always 0; INDUSTRY HIT rand typo; reversed/typo ranges; `d25` divisor 11; jump at day 175 | Port as **config**, then fix intentionally with Monte-Carlo checks |
| 11 | `shootout.php` | Crew point table gaps / negative at 3.25–3.5; rating cap-then-add; actress ×0.1 vs actor ×1 multiplier | Decide intended values (Appendix A.3) |
| 12 | `makemovie*.php` | `DISASTER`/`UTTER FLOP` not counted as flop for availability | Fix in engine |
| 13 | `release.php` | Heading says ₹3,00,000/centre, code uses ₹4,00,000 | Single constant |
| 14 | `released.php`, `running.php` | 12-hour `h` format + fixed `America/New_York` | Use epoch millis (UTC) |
| 15 | `session_init.php` | Cookie `secure=false`, `httponly=false` | N/A |
| 16 | `config.php`, `connect.php` | Hard-coded DB host/user/password committed to git | **Rotate those credentials**, delete files, purge history if the DB is still live |
| 17 | `sidemenu.php` | Admin gate `'adminXXX'` never matches; dead links | N/A |
| 18 | `pf.php` | Writes non-migrated `pl` columns | Compute P/L on the fly |
| 19 | schema | `tolly_s6…s9` rows created per movie but never used by UI | Model 5 scenes (§6.6) |
| 20 | `makemovieAjax.php` | `rid` looked up by `uid+title` | Use generated IDs |

---

## 3. Database & data storage (existing) 🟢

### 3.1 Entity-relationship diagram (logical — no foreign keys are declared)

```mermaid
erDiagram
    tolly_user ||--o{ tolly_ready_for_shoot : "uid"
    tolly_ready_for_shoot ||--o| tolly_release : "rid"
    tolly_ready_for_shoot ||--o| centers : "rid"
    tolly_ready_for_shoot ||--|{ tolly_s1_to_s9 : "sid = rid, uid"
    tolly_ready_for_shoot }o--o{ tolly_director : "did, d2, d3"
    tolly_ready_for_shoot }o--o{ tolly_actor : "aid, a2, a3"
    tolly_ready_for_shoot }o--o{ tolly_actress : "acid, ac2, ac3"
    tolly_ready_for_shoot }o--o{ tolly_writer : "wid, w2, w3"
    tolly_ready_for_shoot }o--o{ tolly_music : "mid, m2, m3"
    tolly_ready_for_shoot }o--|| tolly_cine : "cid"
    tolly_ready_for_shoot }o--|| tolly_editor : "eid"
    centers }o--o{ thearterslist : "CSV id lists"
    tolly_news
    db_sessions
```

### 3.2 Table dictionary

> Types are as declared in `db/migrations/createTables.sql`. "Role" says what the Android version should do with it.

#### `tolly_user` — producers
| Column | Type | Notes |
|---|---|---|
| `uid` | int unsigned PK AI | |
| `username` | varchar(50) | display name |
| `password` | varchar(50) | ⚠️ plaintext |
| `email` | varchar(50) | login id |
| `status` | varchar(50) | `active` (forced) |
| `pic` | varchar(50) = `pic/u1.jpg` | avatar |
| `bal` | double unsigned = **50,000,000** | wallet (₹) |
| `banner` | varchar(250) | studio / banner name |
| `utype` | varchar(50) = `user` | `user`/`admin` |
→ **Android:** `StudioProfile` (no password/email).

#### Crew catalogs (7 tables, identical shape)
`tolly_director`, `tolly_actor`, `tolly_actress`, `tolly_writer`, `tolly_music`, `tolly_cine`, `tolly_editor`:

| Column pattern | Type | Notes |
|---|---|---|
| `<role>_id` | int PK AI | |
| `<role>_name` | varchar(250) | |
| `<role>_rate` | double | **remuneration** (₹), **mutated after every film** |
| `<role>_grade` | varchar(50) | `A`/`B`/`C` in seed |
| `<role>_pic` | varchar(50–250) = `pic/u1.jpg` | |
| `<role>_status` | varchar(250) | `available` / `AVL` |
| `<role>_rating` | double (some unsigned) = 0 | accumulates `point` per film (⚠️ unsigned columns + negative points) |

→ **Android:** immutable seed `CrewMember` + per-save mutable `CrewState(rate, rating, filmsCount, plTotal)`.

#### `tolly_ready_for_shoot` — the movie (≈ 60 columns; denormalised)
| Group | Columns |
|---|---|
| Identity | `rid` PK AI, `uid`, `title` varchar(250), `dt` date, `pic`, `notes` varchar(250) (co-director text) |
| Crew ids | `did, aid, acid, wid, mid, eid, cid` + secondaries `d2,d3,a2,a3,ac2,ac3,w2,w3,m2,m3` (int, default 0) |
| Crew names (denormalised) | `dname, aname, acname, wriname, musname, ediname, cinename` varchar(200–250) + `*_name` for each secondary (varchar(50)) |
| Money | `budget`, `sofar` (spent so far), `collection`, `profit` (double) |
| State | `status` (`ready/shootout/running/out`), `s` (varchar, default `s1_a`), `progress` (int), `grade`, `result` (varchar(200) default `'0'`), `rating` (double) |
Indexes: `(uid,status,dt)`, `(uid,rid)`.
→ **Android:** `Movie` + `CastCredit` (normalised) + `SceneTake`.

#### `tolly_s1 … tolly_s9` — per-scene shooting rows (9 identical tables)
`sid` (= movie `rid`, PK in practice), `uid`, `sN_a_cost, sN_b_cost, sN_c_cost` (double), `sN_a_rate, sN_b_rate, sN_c_rate` (double, nullable until rolled), `sN_status` varchar(50), `sN_best` (double). Index `(uid, sid)`.
→ **Android:** one `SceneTake`/`SceneState` table with `(movieId, sceneNo 1..5, attempt a|b|c, cost, rating)`.

#### `tolly_release` — result + box-office model + run state (PK `rid`)
- Identity/state: `uid`, `rid`, `status`, `rel_date` datetime, `poster` (`no|yes`), `notes`, `r1,r2,r3` review ratings.
- Centres: `rel_cen`, `a1_cen…a5_cen` (area split), `1w_cen, 2w_cen, 25d_cen, 50d_cen, 75d_cen, 100d_cen, 125d_cen, 150d_cen, 175d_cen, 200d_cen, 250d_cen, 300d_cen, 350d_cen, 400d_cen`, `max_days`, `max_cent` (varchar).
- Collections (double): `1w_coll, 2w_coll, 25d_coll … 175d_coll, total_coll`, area splits `a1…a6`.
- Unused text: `50cen`, `100cen`, `175cen` (longtext).
→ **Android:** `ReleasePlan` + embedded `BoxOfficeCurve` JSON (all 18 buckets, not truncated at 175 d).

#### `centers` — theatres per movie (`rid` PK)
`25list, 50list, 75list, 100list, 150list, 175list, 200list, 250list, 300list` (longtext, comma-separated `thearterslist.id`s, each a subset of the previous) and `maxlist` (in practice a single id).
→ **Android:** do **not** store lists; store `theatreSeed` and regenerate (§6.6).

#### `thearterslist` — static reference (1,346 rows in `Data.sql`)
`id` PK, `th_id` varchar(50) (`TH2018…`), `name` varchar(200), `capacity` int (46–1,329; mean ≈ 443), `city` varchar(50) (**530 distinct**; 18 cities have > 10 theatres, e.g. Hyderabad 61, Vijayawada 61, VIZAG 53, Guntur 47), `state` (all `Andhra`).

#### `tolly_news` — global feed
`nid` PK AI, `news` longtext (HTML with links), `heading` mediumtext, `pic` mediumtext. ⚠️ No timestamp or user column.

#### Runtime-created tables
- `db_sessions(sess_id PK, sess_data MEDIUMBLOB, sess_time, sess_lifetime)` — session handler.
- `tolly_cron_config(id, cron_expression='0 5 * * 1', is_active, last_run, next_run)`.
- `tolly_email_config(id, email_provider, … SMTP/Resend/MailerSend settings…, from_email, recipient_emails)` (secrets; not reproduced).
→ **Android:** none (ops-only).

### 3.3 Enumerations and encodings
| Field | Values |
|---|---|
| `status` | `ready` → `shootout` → `running` → `out` |
| `s` / `sN_status` | `s1_a, s1_b, s1_c, s2_a … s9_c, s10_a` (next-attempt pointer; `s10_a` = after scene 9) |
| `result` | DISASTER, UTTER FLOP, FLOP, BELOW AVERAGE, AVERAGE, ABOVE AVERAGE, HIT, SUPER HIT, BLOCKBUSTER, INDUSTRY HIT |
| `grade` (crew) | `A`, `B`, `C` |
| `grade` (movie) | `E`/`X` in practice (⚠️ §2.9 #1) |
| Multi-pick encoding in the web wizard | `"id!id!id"` / `"name!name!name"` strings split in JS |
| Crew pick payload | `"<id>#<name>$<rate>^<pic>"` checkbox value (parsed by `substr` arithmetic ⚠️ fragile) |

### 3.4 Read / write matrix (who changes what)

| Operation | `tolly_user` | `ready_for_shoot` | `s1..s9` | `release` | `centers` | crew tables | `news` |
|---|---|---|---|---|---|---|---|
| Register/Profile | W | | | | | | |
| Make movie | W (bal−) | **C** | **C ×9** | | | R | W |
| Shoot / re-shoot | W (bal−) | W (s, progress, sofar) | W | | | | |
| Shoot-out | | W (status, result, rating, collection, profit) | W (best) | **C** | **C** | **W (rate, rating)** | W |
| Add centres | W (bal∓) | W (sofar) | W (best) | **D+C** | | **W again** | |
| Release | | W (status) | | W (rel_date,status) | | | W |
| Box-office poll | W (bal+ once at end) | W (status) | | W (status) | | | |
| Force out | W (bal+) | W | | W | | | |
| Earn | W (bal+) | | | | | | |
| Lists/Stats | | R | | R | R | R | R |

### 3.5 Seed data profile (from `Data.sql`, counted programmatically)

| Table | Rows | Rate range (₹) | Grades |
|---|---|---|---|
| tolly_director | 105 | 5 lakh – 40 Cr | A29 / B53 / C23 |
| tolly_actor | 87 | 50 lakh – 150 Cr | A19 / B43 / C25 |
| tolly_actress | 67 | 80 lakh – 20 Cr | A15 / B32 / C20 |
| tolly_writer | 54 | 10 lakh – 80 Cr | A18 / B27 / C9 |
| tolly_music | 38 | 1 lakh – 20 Cr | A12 / B6 / C20 |
| tolly_cine | 45 | 50 lakh – 15 Cr | A13 / B17 / C15 |
| tolly_editor | 19 | 50 lakh – 3 Cr | A6 / B10 / C3 |
| thearterslist | 1,346 | | |
| tolly_user | 18 seeded accounts | | |

Total catalog ≈ **415 people** + 1,346 theatres → **< 300 KB of JSON**. Trivially bundled.

### 3.6 How data is stored vs. how the Android app should store it
Existing: a **single shared MySQL DB**, rows keyed by `uid`, crew tables **shared by all users**. This is the root of the web game's "world" feel (and of its fairness quirks). The Android conversion must decide per table whether it is **static content**, **per-save world state**, or **per-save progress** — summarised in §6.6.

---

## 4. Technical architecture (existing) 🟢

```mermaid
flowchart LR
  B["Browser (jQuery + Bootstrap)"] -->|"pages and Ajax endpoints"| P["PHP scripts (logic inline per page)"]
  P -->|mysqli| M[("MySQL")]
  P -->|GD| I["poster cache (jpeg)"]
  P -->|"SendGrid or SMTP"| E["Email"]
  X["External cron / health pinger"] -->|"cron.php, health.php"| P
  P -->|"session handler"| M
```

- **Pattern:** transaction-script PHP — each page mixes query, business rules and HTML. Business logic is therefore *duplicated* (`shootout.php` ≈ `addcenters.php`; five copies of the scene-click handlers in `shooting.php`).
- **API style:** ad-hoc endpoints returning JSON (`loginAjax`, `registerAjax`, `ratingAjax`, `shootingAjax`, `runningAjax`, `earnAjax`, `userdashboardAjax`, `filterAjax*`) or redirects. State-changing GETs are common.
- **State:** server session + DB; the browser holds transient wizard state in hidden inputs.
- **Real-time:** polling (`setInterval` 6 s) — no websockets.
- **Integrations:** e-mail only. No payments, no analytics SDK (an `analyticstracking.php` snippet exists), no third-party game services.
- **Schema management:** Phinx migrations auto-applied from `db.php`; `CREATE TABLE IF NOT EXISTS` self-healing in ops scripts.
- **Security posture:** see §2.9.
- **Docs already in repo:** `README.md` (ops + page map), `Designdocument.md` (overview), `Optimization-Plan.md`, `Approch V2.md` (a **proposal**, not implemented — verified by absence of any `premise/scene card` code; reused in §5 and §8).

---

## 5. Shooting mechanics — analysis & proposals

### 5.1 Why the current feel is weak 🟢 (evidence in §2.8)
1. **No agency:** one button → a random number. Reshoot is "pay to reroll".
2. **Dominant strategy:** always reshoot; cheaper crew never hurts quality.
3. **Crew choice is cosmetic** for quality; the nice, tactile *casting* phase has no payoff in *shooting*.
4. **Hidden structure:** UI exposes 5 scene groups but only S1/S3/S5 allow a re-shoot; a third attempt exists in the backend but not UI; four extra scene rows are dead.
5. **Low feedback:** result is a toast with a number.
6. **Mobile fit:** many small buttons across five stacked panels.

### 5.2 Design goals 🔵
Keep it **one-thumb, ≤ 90 s per film, no typing**, preserve the economy (spend → theatres, rating → verdict), preserve **Classic** mode exactly, and make **both skill and preparation matter** without making outcomes deterministic.

### 5.3 Proposed mode: **"Direct the Scene"** 🔵
Five beats retained (names from the UI; `Approch V2.md` uses the same beat idea): **Intro · First Half · Interval · Second Half · Climax**.

Per beat — three quick steps:

1. **Pick a Scene Card** (tap one of 3 dealt from the deck for that beat). Each card shows an icon, a *style* (Action, Emotion, Comedy, Romance, Twist, Mass Moment, Sacrifice, Revenge, Mystery, Victory — the set suggested in `Approch V2.md`), a risk pip (safe / balanced / bold) and its cost modifier (safe −10 %, bold +15 %). Cards that suit the beat score higher (e.g. *Twist* at Interval, *Sacrifice/Victory* at Climax).
2. **"Action!" take** — a one-tap **timing meter**: a marker sweeps; tap inside the sweet-spot. Sweet-spot width grows with *Director rating × crew fit*; sweep speed grows with card *boldness*. Result: `tap ∈ [0,1]`.
3. **Dailies:** the take's stars are revealed with a tiny animation and an editor's one-liner. Choose **Print it** (keep) or **Reshoot** (cost per existing a→b→c schedule, ~2× / 3.5×). *Best-of* rule is unchanged, so the economics of re-shooting stay familiar. Third attempt `c` is finally reachable (**new**).

**Scene score (1–10), tunable:**

```
raw   = 0.40·tap + 0.25·fit + 0.20·luck + 0.15·invest      // each ∈ [0,1]
score = round(1 + 9·raw, 1)                                  // 1.0 … 10.0, same scale as today
fit   = mean( crewFit(role→beat), cardFit(card→beat), continuity(prev card→card) )
luck  = U[0,1]                                               // keeps a thrill of randomness
invest= clamp(spend_this_beat / recommended_for_beat, 0, 1)
```

*Crew fit mapping (proposal, tune in playtests):*
| Beat | Roles that count |
|---|---|
| Intro | Writer, Director |
| First Half | Actor, Actress (chemistry = both ratings) |
| Interval | Editor, Director |
| Second Half | Cinematographer, Music |
| Climax | Music, lead Actor, Director |

`crewFit = clamp(avg normalised rating of those roles, 0, 1)`; normalisation uses seed `grade` (A/B/C) plus the *live* `rating` that already evolves after each film — so **the existing re-pricing loop finally has gameplay meaning**: building a rising star pays off.

**Balance guard:** conversion `rateavg = mean(5 best)/2` and all verdict/box-office tables stay **identical**. Calibrate so that an *average competent player* lands where the Classic "re-shoot S1/S3/S5" strategy does (mean ≈ 3.3; ~25 % hit-or-better) and a *skilled, well-cast* player can reach ≈ 4.1+ — verified with the engine's Monte-Carlo harness (§10.3).

**Modes:** `Classic` (exact current RNG, no cards/meter) · `Direct` (default) · `Auto-Direct` (one tap per beat resolves `tap` with the player's *average historic* skill + luck — for casual / accessibility).

### 5.4 Additional shooting ideas (small, optional) 🔵
- **Audience Test screening** (after beat 3, small fee): shows a projected verdict *band* and lets the player swap one remaining card.
- **Push your luck:** "Wrap now?" streak bonus — finishing all five on first take gives a small *Efficient Shoot* bonus (+0.1 rateavg cap) to counter the "always reshoot" dominance.
- **Weather/Set events** (rare, 1 per film): a random event card with a safe or risky answer; adds story and replay value.
- **Story line (optional flavour):** the 200–500-char premise from `Approch V2.md` is *not* required on mobile; instead pick one **Genre tag** (Action/Family/Romance/…) that biases card fit. Keeps typing at zero.

---

## 6. Android architecture 🔵

### 6.1 Principles
1. **Local-first / offline-first.** Every gameplay path works in airplane mode.
2. **Engine is pure Kotlin** — deterministic given an injected RNG; no Android imports; unit-testable.
3. **One writer to state** (use-cases in domain layer); UI never computes money.
4. **Zero custom infra.** Google-provided services only (§6.5).
5. **Content as data.** Crew, theatres and all box-office tier constants live in JSON assets, not code.
6. **Idempotent transitions.** Each lifecycle transition checks the current state (fixes §2.9 #6, #9).

### 6.2 Technology stack (verify latest stable versions at implementation time)
| Concern | Choice |
|---|---|
| Language | Kotlin (coroutines + Flow) |
| UI | Jetpack Compose + Material 3, edge-to-edge, adaptive layouts (phone / foldable / tablet) |
| Navigation | Navigation Compose (type-safe routes) |
| DI | Hilt |
| Persistence | **Room** (SQLite) + **DataStore** for settings |
| Serialization | kotlinx.serialization (JSON; gzip for snapshots) |
| Background | WorkManager (milestone notifications, debounced cloud-save) |
| Images | Coil; poster rendering with `android.graphics.Canvas` |
| Google services | **Play Games Services v2** (sign-in, Saved Games, Leaderboards, Achievements); *(optional later)* Play Billing, AdMob |
| Assets | Play Asset Delivery (install-time pack for posters/fonts) |
| Testing | JUnit5, Turbine, Compose UI tests, Paparazzi/Roborazzi screenshots, Macrobenchmark |
| Min / target | minSdk 26; targetSdk = current Play requirement |

### 6.3 Layering & modules

```mermaid
flowchart TB
  subgraph app[":app (Compose UI, navigation, DI)"]
    UI[Screens + ViewModels]
  end
  subgraph domain[":domain (pure Kotlin)"]
    UC["Use-cases: CreateMovie, ShootScene, FinalizeShoot, Release, AddCenters, AdvanceRun, Collect, Earn"]
    ENG[":engine - economy, verdicts, box-office tiers, theatre allocation, RNG interface"]
  end
  subgraph data[":data"]
    ROOM[("Room")]
    ASSET["Seed JSON assets"]
    SYNC["Sync: Auto Backup, PGS Saved Games, Export/Import"]
  end
  UI --> UC --> ENG
  UC --> ROOM
  ROOM --- SYNC
  ASSET --> ROOM
```

Modules: `:app`, `:core-ui` (design system), `:domain`, `:engine`, `:data`, `:sync`, `:poster` (renderer), `:feature-*` (studio, shoot, release, talent, stats, settings) — start single-module-per-layer; split features when build times demand.

**Engine surface (sketch):**
```kotlin
interface GameRng { fun nextInt(lo: Int, hi: Int): Int; fun nextTenths(lo: Double, hi: Double): Double }

data class ShootOutcome(val rateAvg: Double, val verdict: Verdict, val point: Double)
data class ReleaseModel(val relCenters: Int, val buckets: List<Bucket>, val maxDays: Int, val totalColl: Long)

object Economy {
  fun sceneCosts(budget: Long, castCost: Long, rng: GameRng): List<SceneCost>      // 5 scenes × (a,b,c)
  fun rollClassic(attempt: Attempt, rng: GameRng): Double                          // a:1–10 b:2.5–10 c:4–10
  fun rateAvg(bestScores: List<Double>): Double = bestScores.sum() / bestScores.size / 2
  fun verdict(rateAvg: Double): Verdict
  fun crewPoint(rateAvg: Double): Double
  fun openingCenters(spend: Long, rng: GameRng): Int
  fun boxOffice(rateAvg: Double, relCenters: Int, rng: GameRng, cfg: TierConfig): ReleaseModel
  fun runState(model: ReleaseModel, day: Int): RunState                             // coll, centres, finished
}
```
`TierConfig` is loaded from `assets/box_office_tiers.json` (one object per verdict: divisors, per-bucket `rand` ranges and day multipliers) so the 10 PHP branches become **data** (§10.2).

### 6.4 Timing model (box-office run) 🔵
- Persist `releasedAtEpochMs` (UTC). `day = floor((now − releasedAt) / dayLengthMs)` with default `dayLengthMs = 10 000` (**parity with web**). Computed on demand — works across process death, no timers needed.
- Foreground: tick UI every 1 s; background: schedule **milestone notifications** ("Your film crossed ₹100 Cr", "Running in 312 centres") and a run-end notification with WorkManager (best-effort timing is fine; the true state is recomputed from timestamps whenever the app opens).
- Offline catch-up: on app open, apply `runState(day)` and, if `day ≥ maxDays`, credit once (guarded by `status==RUNNING`).
- Clock-change cheat: store `SystemClock.elapsedRealtime` anchor alongside wall time; if wall-clock jumps backwards/forwards beyond tolerance, use the more conservative of the two. (Local game — accept residual cheating.)
- ❓ Proposed optional **speed setting** (1×/2×/5×) for impatient players; default 1×.

### 6.5 Identity & cloud services (zero infra) 🔵
- **Sign-in:** Play Games Services v2 automatic sign-in on first launch. **Game is fully playable signed-out** (guest); sync, leaderboards and achievements simply light up after sign-in. Google's docs state that progress is *not* saved/restored for guest accounts — so the UI nudges sign-in after the first completed film.
- **Why this is "how other games do it":** no custom backend; the platform stores the save keyed to the player's Google account; Google does not charge developers for Saved Games data.
- **Costs:** Google Play developer registration (one-time fee — confirm current amount in Play Console); no per-user/per-GB cost for the services used. Everything else is device-side.

### 6.6 Local data model (Room) — mapping from MySQL

| New entity | Replaces | Static / World / Progress | Notes |
|---|---|---|---|
| `CrewSeed` (assets) | 7 crew tables (static columns) | **Static** | id, role, name, baseRate, grade, photoRes, genre tags (new, optional) |
| `CrewState` | `*_rate`, `*_rating` mutations | **World (per save)** | `crewId PK, rate, rating, filmCount, plTotal` — written only when it differs from seed |
| `Theatre` (assets) | `thearterslist` | **Static** | id, code, name, capacity, city, state (keep; later fictionalise if needed) |
| `StudioProfile` | `tolly_user` | Progress | uuid, displayName, banner, avatar, **no password** |
| `LedgerEntry` | `tolly_user.bal` | Progress | `txId (uuid), ts, type, amount, movieId?` — **balance = Σ amount** (see §6.7) |
| `Movie` | `tolly_ready_for_shoot` | Progress | uuid PK; title, genre?, budget, castCost, spent, grade, state (`READY, SHOOTING, SHOT, RUNNING, OUT`), result, rateAvg, createdAt, rngSeed |
| `CastCredit` | id/name columns | Progress | `movieId, role, crewId, isPrimary, order` (replaces `d2/d3/…` and denormalised names) |
| `SceneTake` | `tolly_s1..s9` | Progress | `movieId, scene 1..5, attempt a/b/c, cost, rating, tapScore?, cardId?` |
| `ReleasePlan` | `tolly_release` + `centers` | Progress | `movieId, relCenters, extraCenters, releasedAt, maxDays, totalColl, bucketsJson, theatreSeed, posterState`, `status` |
| `NewsItem` | `tolly_news` | World | generated locally; capped (e.g. 200) |
| `Achievement/Stat` | derived queries | Progress | counters mirrored to PGS |
| `Setting` (DataStore) | — | Local | mode (Classic/Direct), day length, language, sound |

**Theatres without id-lists.** Instead of persisting `centers.*list` (up to thousands of ids per milestone), store `theatreSeed` and **recompute** the same lists deterministically (`shuffle(seed)`), preserving the web algorithm: cities with > 10 theatres contribute `ceil(n/6)+1` each, small cities contribute all, the 25-day list is the first `d25` ids and every later milestone is a nested subset sized by its centre count. Saves ~tens of KB per film in the cloud snapshot.

**Availability window.** Replace the global "100 rids" window with *the player's own last-100-films window* or a **cool-down** (`crew.availableAfterFilm = lastFilmNo + N`) — same effect (hits get booked out) without a shared DB. Fix the DISASTER/UTTER FLOP classification (§2.9 #12).

**World "other producers".** The web game shows other producers' films in `alldata`/`allcollections` and shared crew P/L. Android: (a) crew state is the player's own world; (b) cross-player comparison moves to **PGS Leaderboards** (§6.7); (c) optionally add **AI rival studios** that simulate releases locally to keep the news feed and market lively (§8 G11).

### 6.7 Persistence, backup and sync design (the "1%") 🔵

#### 6.7.1 Layers and responsibilities

| Layer | Trigger | Content | Failure behaviour |
|---|---|---|---|
| **L0 Room** | Every state change (transactional) | Everything | Source of truth |
| **L1 Auto Backup** | OS-scheduled (conditions per docs: device idle, ≥ 24 h since last, Wi-Fi unless user opts in; roughly nightly) | Room DB + DataStore (exclude poster cache) | Silent restore at install on same Google account |
| **L2 PGS Saved Games** | After lifecycle events (movie created, shoot finalized, released, run finished, big purchase) debounced ≥ 30 s; on app background; on manual "Sync now" | **One compressed JSON snapshot** (§6.7.2) | Retry with back-off; queue until online. Reads/writes work offline and sync later (per Google docs) |
| **L3 PGS Leaderboards/Achievements** | On milestone events | Scores only | Fire-and-forget; resubmit idempotently |
| **L4 Export/Import** | User action | Same JSON snapshot as a `.hitandfut` file via Storage Access Framework (user picks Drive/Files) | Always available; also the **web → Android migration path** (§9.3) |

Google's documented limits drive the design: **Saved Games blob ≤ 3 MB, cover image ≤ 800 KB; Auto Backup ≤ 25 MB per app**. The snapshot is therefore built to stay far below 3 MB.

#### 6.7.2 Snapshot content and size budget
```jsonc
{
  "schema": 3,                    // snapshot format version (migrations on load)
  "saveRev": 128,                 // monotonic per device lineage
  "deviceId": "a1b2…",            // random install id
  "updatedAt": 1766534400000,
  "studio": { "name": "…", "banner": "…", "avatar": "…" },
  "ledger": [ { "id": "uuid", "ts": 0, "t": "CAST|SHOOT|CENTERS|COLLECT|REWARD", "amt": -45000000, "m": "movieUuid" } ],
  "ledgerCheckpoint": { "upToTs": 0, "balance": 0 },      // compaction (older entries folded)
  "crewState": [ { "id": 12, "rate": 64000000, "rating": 7.5, "films": 3, "pl": 120000000 } ],
  "movies": [ { "id": "uuid", "title": "…", "state": "OUT", "cast": [[role, crewId, primary?]…],
                "scenes": [[sceneNo, attempt, rating, cost]…], "rateAvg": 3.82, "result": "HIT",
                "rel": { "at": 0, "centers": 512, "extra": 40, "maxDays": 118, "total": 812000000, "seed": 99123 },
                "rev": 7 } ],
  "stats": { "released": 12, "hits": 5 },
  "settings": { "mode": "DIRECT" }
}
```
Size estimate (my own arithmetic, validate with real data): a finished movie ≈ 0.4 KB JSON, ≈ 0.15 KB gzipped (box-office buckets are recomputable from `seed`+`rateAvg` *or* stored as ~36 numbers if reproducibility across engine versions matters). 1,000 films ≈ 0.4 MB raw — **~7× headroom under the 3 MB cap** even before gzip. Compaction: once `OUT` and older than N films, drop scene detail and keep summary rows only.

#### 6.7.3 Conflict resolution (two devices, offline edits) 🔵
The ledger design makes the dangerous field — **money** — conflict-free:
- **Ledger = append-only set keyed by `txId`**. Merge = *union by id*; balance = Σ. Two devices that each earned or spent while offline both keep their transactions. Checkpoint compaction folds entries older than the agreed checkpoint.
- **Movies**: key = uuid; take the version with higher `rev` (state machine only moves forward, so `OUT > RUNNING > SHOT > …`); if equal `rev` but different content, prefer the more advanced state, then later `updatedAt`.
- **Crew state**: per `crewId` take the entry with higher `films`, then later timestamp.
- **Settings**: last-writer-wins.
- If automatic merge cannot be proven safe (schema mismatch, tampering), show Google's recommended **"Keep this device / Use cloud save"** chooser with last-modified, play time and film count — the metadata fields Saved Games already carries (description, last modified, played time).
- **Always keep the previous cloud snapshot** as a second named slot (`studio_prev`) before overwriting.

#### 6.7.4 What is *not* stored in the cloud
Poster images (regenerable from the movie record + seed), theatre lists (regenerable), news (regenerable), caches, static catalogs.

#### 6.7.5 Alternatives considered
| Option | Verdict |
|---|---|
| Firebase Firestore/RTDB (free tier) | Works but adds a project, rules, quota monitoring and a second identity system; breaks "zero infra". Keep as a future option for real multiplayer only. |
| Own MySQL/REST | Violates the constraint. |
| Google Drive App Data folder (REST) | Also free, but you re-implement what Saved Games already provides (conflicts, metadata UI). Fallback if PGS ever limits us. |
| Only local + Auto Backup | Cheapest, but no explicit cross-device sync or reinstall control; keep as the **minimum viable** tier. |

### 6.8 Poster generation on Android 🔵
Re-implement `poster-v2.php` with `Canvas`/`Bitmap` (1000×1500, same layout rules): background from 38 candidates, title font from a curated set, up to 3 hero cut-outs (`clean(name).png`), "HIT" badge, text blocks, milestone variants (25/50/75/100/150/175 days). Save to app-private storage; share via `FileProvider` + share-sheet (replaces `share.php` links). **Assets:** convert PNG/JPG → WebP and subset fonts; ship in a **Play Asset Delivery install-time pack** (≈ 52 MB today; target ≈ 20 MB). Hero cut-outs are drawn only for **actors** (`a`, `a2`, `a3` in `poster-v2.php`); the 90 PNGs roughly match the 87 seeded actors (the mapping was not checked name-by-name, and one file is the "HIT" badge). Provide a generic silhouette fallback for any actor without a matching cut-out, since the PHP code expects the file to exist.

### 6.9 Notifications, widgets, platform features 🔵
Milestone/run-end notifications; a home-screen *Box Office* widget (Glance); App Shortcuts ("New film", "Resume shoot"); share cards; Android 13+ per-app language (English / Telugu).

### 6.10 Security & integrity 🔵
Local game → treat cheating as low-impact; mitigate only what touches shared surfaces: leaderboard submissions come exclusively from the engine (never from UI values); signed release builds; R8/obfuscation; optional Play Integrity check before accepting leaderboard scores (free quota). No secrets in the APK (none are needed — no backend).

### 6.11 Observability 🔵
Crashlytics-free option: Play Console **Android vitals** + ANR/crash reports (no SDK). Optional privacy-respecting analytics later; if added, update the Data Safety form.

### 6.12 Policy / legal checklist ❗
- **Real people's names, likenesses and posters.** The catalog uses real Telugu film personalities and photos. Publishing that in a commercial game risks violating **Play's impersonation/IP policies and publicity rights**. ❓ Decide before store submission: (a) licensed/permission; (b) fictionalised names & AI-generated avatars (recommended); (c) "real-name pack" distributed outside Play. *(Not legal advice.)*
- Theatre names are public business names; consider keeping only city/capacity.
- Play requirements: privacy policy URL, Data Safety form (PGS sign-in), target-API compliance, content rating questionnaire (virtual money, no real-money gambling; remove "earn real-looking rewards" language).

---

## 7. Feature parity map (nothing dropped) 🔵

| Web feature | Android equivalent | Change |
|---|---|---|
| F1 Register/Login/Forgot/Activate | Play Games sign-in (optional) + local studio profile | Server accounts removed; nothing to reset |
| F2 Dashboard | **Home** tab (pipeline cards, wallet, news ticker, charts) | Same widgets, touch-first |
| F3 Make movie (7 role pickers, budget, notes) | **New Film wizard** (5 steps, sticky budget bar, search/filter, explicit primary) | Same rules (≤3 per role, availability filter, cost checks) |
| F4 Ready for shoot | **Studio → Pre-production** list | Same |
| F5 Shooting | **Shoot** screen: *Classic* (exact) or *Direct the Scene* | New default, Classic retained |
| F6 Shoot-out | **Wrap & Reveal** animation + report | Same math, idempotent |
| F7 Release (direct / add centres / distribute) | **Release Planner**: centre slider (cost shown), Direct release; *Distributors* placeholder → optional G10 | Fix refund quirk (decision) |
| F8 Box-office run, force out | **Box Office Live** (counter, flip clock, centres, day), *Force out* with confirmation & guard | Same 10 s = 1 day, offline catch-up |
| F9 Movie report | **Film Detail** | Same + share |
| F10 Posters | In-app generator + gallery + share | Same layout, local |
| F11 Catalog lists/profiles | **Talent** tab (8 lists + profile) | Same columns, search/sort/filter |
| F12 Catalog/user CRUD, uploads | Dev/Admin screen **hidden** behind debug build; content ships via app updates | Admin site role removed |
| F13 My stats | **Stats → My Studio** | Same |
| F14 Global stats | **Leaderboards** (PGS) + *Industry Records* from local world | Cross-player comparison via Google |
| F15 News | **News** feed generated locally | Same events + flavour |
| F16 Earn by sharing | **Rewards**: share-card bonus (capped) + daily bonus | Cap added |
| F17 Profile/banner | **Profile**: banner text, avatar picker/crop | Same |
| F18 Theatre explorer | **Theatres** browser, per-film centre lists | Lists regenerated from seed |
| F19 P/L job | Computed live | No job |
| F20 Backup/cron/health/email | Auto Backup, Saved Games, Export/Import, vitals | Server ops removed |

---

## 8. Gameplay improvement catalog 🔵 (all additive; Classic mode and every existing rule remain)

| ID | Idea | Why | Effort | Priority |
|---|---|---|---|---|
| G1 | **Direct the Scene** (cards + timing meter + crew fit) — §5.3 | Agency; casting matters | M–L | Must |
| G2 | **Auto-Direct / Classic** toggles | Accessibility, parity | S | Must |
| G3 | **Efficient Shoot bonus**, **Audience Test** | Counter "always reshoot" | S | Should |
| G4 | **Rising stars & slumps**: new faces cheap with high variance; rating trend arrows | Uses existing rate/rating dynamics | S | Should |
| G5 | **Genre & chemistry**: optional tags per crew; pairing bonuses (e.g. proven director–actor pairs) | Strategy depth | M | Should |
| G6 | **Release date slots**: festival windows (Sankranti, Dasara, Diwali, Summer) boost openings but crowd rivals | Risk/reward in release choice | M | Could |
| G7 | **Promotion tap**: during the run, tap "Promote" (cooldown) for a small day-bump funded by spend | Active box-office watching | S | Could |
| G8 | **Daily rewards & streaks** replacing unlimited share-to-earn; rewarded-video optional | Healthy economy | S | Should |
| G9 | **Centre rule clarity**: define reducing centres as *negotiated pull-out* with ≤ 50 % refund (replaces the −500 refund quirk) | Fix exploit, keep feature | S | Should |
| G10 | **Distributors**: real "Distribute" tab — sell territories for upfront cash vs. share | Gives the stub a purpose | L | Could |
| G11 | **AI rival studios** and *box-office clash* news | World feels alive offline | M | Could |
| G12 | **Awards night / year-end recap**, trophies on talent pages | Retention | M | Could |
| G13 | **Studio upgrades** (script room −reshoot cost, VFX unit +climax cap…) | Long-term sink | M | Could |
| G14 | **Daily Challenge** ("hit under ₹10 Cr with only B-grade crew") + leaderboard | Replayability | M | Should |
| G15 | **Collections/achievements** (first Industry Hit, 10 hits, ₹1000 Cr lifetime) → PGS | Goals | S | Should |
| G16 | **Quick Run mode** (skip animation, instant box-office) | Short sessions | S | Should |

Design rule: every new mechanic must be **opt-in or bounded** (default off or capped) so the original economy remains intact and test-comparable with the web build.

---

## 9. UI/UX design 🔵

### 9.1 Design principles
Portrait-first, one-thumb reach (primary actions in the bottom 40 %), big numbers with ₹ / lakh / Cr formatting (Indian grouping), **no typing except the film title** (pickers, chips, steppers), motion that *celebrates* reveals (verdict, opening-day) but is skippable, dark theme default (cinema feel) with Material You light option, 48 dp targets, TalkBack labels on every crew card and meter (meter has a haptic/audio cue + "Auto-Direct" alternative), English + Telugu.

### 9.2 Information architecture

```mermaid
flowchart TD
  S["Splash and sign-in nudge"] --> H["Home"]
  H -->|FAB| W["New Film Wizard"]
  H --> P["Studio (pipeline)"]
  H --> T["Talent"]
  H --> ST["Stats"]
  H --> M["More"]
  P --> RS["Pre-production list"] --> SH["Shoot"]
  SH --> WR["Wrap and Reveal"] --> RL["Release Planner"] --> BO["Box Office Live"] --> FD["Film Detail"]
  P --> FL["Film Library"]
  FD --> PO["Poster Studio"]
  T --> TL["Talent list"] --> TP["Talent profile"]
  ST --> MS["My Studio"]
  ST --> LB["Leaderboards"]
  ST --> AC["Achievements"]
  M --> N["News"]
  M --> E["Rewards"]
  M --> TH["Theatres"]
  M --> PR["Profile"]
  M --> SE["Settings: Sync, Backup, Mode, Language"]
```

**Bottom navigation (5):** *Home · Studio · Talent · Stats · More*. Global top bar: **wallet chip** (₹ Cr) + sync status dot (green synced / amber pending / grey guest).

### 9.3 User journeys

**First run → first release**
```mermaid
journey
  title First session
  section Onboarding
    Open app, see wallet ₹5 Cr: 5: Player
    Skim 3-card tutorial (casting → shoot → box office): 4: Player
  section Make a film
    Name film, choose budget: 4: Player
    Pick director / cast / crew (search, chips): 3: Player
    Confirm cost summary: 4: Player
  section Shoot
    Direct 5 beats (cards + meter): 5: Player
    Reveal verdict with animation: 5: Player
  section Release
    Choose centres, release: 4: Player
    Watch live box-office: 5: Player
    Collect, see poster, share: 5: Player
```

**Core loop:** Home → New Film → Cast → Shoot → Reveal → Release → Run (can leave app; notification) → Collect → Poster/Share → next film. **Return after idle:** Home shows "While you were away" (run progress, centres, collection, news) → collect.

### 9.4 Screen inventory

| # | Screen | Replaces | Key components |
|---|---|---|---|
| 1 | Splash / Sign-in nudge | login/register | Play Games button, "Play as guest" |
| 2 | Home | userdashboard | Wallet, 3 pipeline carousels, news ticker, hit-ratio donut |
| 3 | New Film – Basics | makemovie tab1 | Title, budget slider (Cr), live balance check |
| 4 | New Film – Pick crew (×7 roles) | makemovie tabs | Bottom-sheet list, search, filter chips (Available/Flop/All), grade chip, rating stars, rate, P/L, ★ primary, max-3 counter |
| 5 | New Film – Review ("Make Sure") | tab7 | Cost breakdown, remaining budget, notes field, confirm |
| 6 | Pre-production list | readyforshoot | Film cards + progress |
| 7 | Shoot (Direct / Classic) | shooting | Beat stepper, cards, meter, dailies, cost bar |
| 8 | Wrap & Reveal | shootout | Star-count animation, verdict, crew re-pricing summary |
| 9 | Release Planner | release/addcenters | Centre slider with cost, projected centre range, Release button |
| 10 | Box Office Live | running | Day counter, flip clock, collection odometer, centres, milestone poster |
| 11 | Film Detail | movie | Full report, review stars, charts, poster, share |
| 12 | Poster Studio | poster/* | Preview, regenerate (new random look), milestone variants, share |
| 13 | Film Library | mydata/myreleaseddata | Sort/filter, result chips |
| 14 | Talent list | list*.php | Tabs per role, search/sort |
| 15 | Talent profile | actor.php etc. | Filmography, result pie, hit ratio, rate trend |
| 16 | Stats – My Studio | mydata/proddata | KPIs, charts |
| 17 | Leaderboards / Achievements | alldata/allcollections | PGS UIs + local records |
| 18 | News | news | Cards with deep-links |
| 19 | Rewards | earn | Daily bonus, share-card bonus (capped) |
| 20 | Theatres | thInfo | City search, per-film centre lists |
| 21 | Profile | myprofile | Banner text, avatar |
| 22 | Settings | — | Mode (Classic/Direct/Auto), day length, language, Sync status, Backup/Export/Import, About/Privacy |

### 9.5 Wireframes (low-fidelity)

**2 · Home**
```
┌───────────────────────────────┐
│ ☰ Hit&Fut        ₹ 12.4 Cr ● │  ← wallet chip + sync dot
├───────────────────────────────┤
│ While you were away           │
│ ┌───────────────────────────┐ │
│ │ ▶ "Nela Raju"  Day 42     │ │
│ │ ₹ 38.2 Cr · 412 centres   │ │
│ │            [ Collect ]    │ │
│ └───────────────────────────┘ │
│ Pipeline                      │
│ [Pre-prod 2] [Shot 1] [Run 1] │  ← horizontal cards
│ ◀ film cards …            ▶  │
│ Hit ratio    ◔ 42%   Last 5  ★│
│ News ▸ "X announces …"        │
├───────────────────────────────┤
│  🏠   🎬    🎭    📊    ⋯    │
│ Home Studio Talent Stats More │
└───────────────────────────────┘
             ( + New film )  ← FAB
```

**4 · Crew picker (bottom sheet)**
```
┌───────────────────────────────┐
│ ‹ Director (1–3)       2/3 ✓ │
│ 🔍 Search…                    │
│ (Available)(Flop)(All) (A)(B)(C)│
├───────────────────────────────┤
│ ◉ S.S. Rajamouli   A  ★★★★☆  │
│    ₹ 40.0 Cr   P/L +120 Cr  ☆│  ← ☆ = make primary
│ ○ Trivikram        A  ★★★★☆  │
│    ₹ 25.0 Cr   P/L  +60 Cr   │
│ …                             │
├───────────────────────────────┤
│ Cast cost ₹ 65 Cr / Budget 90 │
│ [████████░░] ₹25 Cr left      │
│            [ Next: Actors › ] │
└───────────────────────────────┘
```

**5 · Review ("Make Sure")**
```
┌───────────────────────────────┐
│ ‹ Review "Nela Raju"          │
│ Budget            ₹ 90.0 Cr   │
│ Cast & crew       ₹ 65.0 Cr ▾ │
│   Director  …………………  40.0   │
│   Actor ×2  …………………  18.0   │
│   …                           │
│ For scenes (5)    ₹ 25.0 Cr   │
│ Wallet after      ₹ 7.4 Cr    │
│ Notes / co-director [_______] │
│ ⚠ none  ✓ funds OK            │
│        [ Start pre-production ]│
└───────────────────────────────┘
```

**7 · Shoot — Direct the Scene (beat 3 of 5)**
```
┌───────────────────────────────┐
│ ● ● ◉ ○ ○   INTERVAL          │  ← beat stepper
│ Cost ₹5.2 Cr   Best so far ★—│
├───────────────────────────────┤
│ Pick a scene card             │
│ ┌─────┐ ┌─────┐ ┌─────┐       │
│ │TWIST│ │CHASE│ │ SHOCK│      │
│ │ safe│ │ bold│ │ bal. │      │
│ └─────┘ └─────┘ └─────┘       │
├───────────────────────────────┤
│  Action!                      │
│  ░░░░░░▓▓▓▓░░░░░░  ◄marker►   │  ← timing meter, sweet-spot ▓
│        [   TAP   ]            │
├───────────────────────────────┤
│ Dailies: ★★★★☆ 7.8  "Sharp!"  │
│ [ Print it ✓ ]  [ Reshoot ₹10.4 Cr ] │
└───────────────────────────────┘
```
*(Classic mode: the middle section is replaced by a single **Shoot** button and the dailies line.)*

**8 · Wrap & Reveal**
```
┌───────────────────────────────┐
│     ★ ★ ★ ★ ☆   3.82          │
│        ＨＩＴ !                │  ← animated stamp
│ Opening in 512 centres        │
│ Crew value ▲ Director +3.5…   │
│ [ View report ]  [ Release › ]│
└───────────────────────────────┘
```

**9 · Release Planner**
```
┌───────────────────────────────┐
│ Releasing in 512 centres      │
│ Add centres:  −   +40   +     │
│ ◄━━━━━●━━━━━━►  (−500…+1500)  │
│ Cost ₹ 1.6 Cr   Total 552     │
│ Wallet after ₹ 5.8 Cr         │
│ [ Distribute (soon) ]         │
│ [        RELEASE        ]     │
└───────────────────────────────┘
```

**10 · Box Office Live**
```
┌───────────────────────────────┐
│ "Nela Raju"       DAY  042    │
│ ⏱ 00:07:00 elapsed            │
│   ₹  38,24,50,000             │  ← odometer
│  Centres 412   ▼ from 512     │
│ ▁▂▄▆█▇▆▅▄▃ collection curve   │
│ [ Promote ⚡ ]   [ Force out ] │
│ poster:  ▒▒▒ 50-day variant   │
└───────────────────────────────┘
```

**14–15 · Talent**
```
Talent: [Dir][Actor][Actress][Writer][Music][Cine][Editor][Producers]
🔍  sort ▾ rating
┌───────────────────────────────┐
│ (photo) Name       A  ★★★★☆   │
│         ₹ 12.0 Cr ▲  P/L +80  │
│         Films 6 · Hits 3      │
└───────────────────────────────┘
```

**22 · Settings → Sync & Backup**
```
Sync & Backup
 Google Play Games   ● Signed in (name)
 Cloud save          ● Up to date · 2 min ago     [Sync now]
 Device backup       Auto Backup: On (nightly)
 Export save file    [Export]   Import  [Import]
 Conflicts           Ask me / Auto-merge ▾
```

### 9.6 Interaction details worth specifying
- **Money formatting:** always `₹ x.xx Cr` / `x.xx lakh`; long-press shows full rupee value with Indian digit grouping (`38,24,50,000`).
- **Disabled-state reasons:** if a pick would exceed funds/budget, show an inline reason (replaces web toasts).
- **Undo window (5 s)** after Print/Reshoot confirmations that spend money.
- **Reveal pacing:** ≤ 3 s, skippable; haptic on verdict.
- **Landscape/tablet:** two-pane (list | detail); crew picker as side panel.
- **Empty states:** every pipeline column has a friendly CTA.

---

## 10. Migration strategy (PHP → Android)

### 10.1 Principles
Port **behaviour, not code**. The PHP is the specification *and* the test oracle until the Kotlin engine matches it.

### 10.2 Data extraction (one-off scripts, kept in `tools/android-export/`)
1. `Data.sql` → `assets/crew.json`, `assets/theatres.json` (415 people, 1,346 theatres; drop passwords/users).
2. Photos: **the seed's photo paths do not resolve in this repo.** 205 of the 415 crew rows carry a specific path such as `poster/<Name>.png`, the other 210 use the `pic/u1.jpg` placeholder, and the repo's `pic/` holds only 9 files while the real cut-outs live in `poster/actors/<lowercasename>.png` (actors only). So the mapping must be **built, not copied**: normalise names (`clean(strtolower(name))`, as `poster-v2.php` does), match against `poster/actors/*.png`, convert to WebP with stable ids, emit `crew_photo_map.json`, and flag every person without art (❓ source for the missing photos — they may exist only on the production server).
3. Poster resources: backgrounds, fonts (subset), "HIT" badge → PAD pack.
4. Box-office constants: extract the 10 tier branches of `shootout.php:696-1262` into `box_office_tiers.json` **mechanically** (regex over `$wkN_cent`, `$dN_cent`, `$*_coll` lines); this document read the first six tiers in full and the rest only partially (Appendix A.4), so the extractor must be diffed against the file for all ten. Keep a field `"phpQuirk": true` on each rule that reproduces a defect from §2.9 so it can be toggled.

### 10.3 Parity testing
- **Golden distributions, not golden numbers** (PHP `rand` ≠ Kotlin RNG): run 100 k simulations of `centers()` per tier from both PHP (CLI harness that includes only the function) and Kotlin; assert per-bucket mean and p10/p90 within ±2 %.
- Deterministic unit tests for pure functions: `rateAvg`, `verdict`, `crewPoint`, theatre count bracket, `runState(day)` interpolation (golden table from PHP with fixed inputs), allocation set-size rules.
- Keep **"web-parity" flag** that reproduces quirks (week-1 `×0`, 25-day divisor 11, jump at 175 d, point table gaps) for A/B comparison; ship with fixes **on** only after the product owner approves each behaviour change (§2.9).
- Property tests: money conservation (Σ ledger = wallet), state-machine monotonicity, idempotency of `finalizeShoot()` and `collect()`.

### 10.4 Player data migration (optional, zero infra)
No credentials are migrated. For existing web players who want their films: add a **read-only `export.php`** (logged-in user → JSON of `tolly_user.banner/bal`, their `tolly_ready_for_shoot` + `tolly_release`) producing the same snapshot schema as §6.7.2; the app **imports the file** (SAF) or a pasted code. Crew world state starts from seed (the shared global mutations are not attributable to one player).

### 10.5 Cut-over
Web stays untouched and independent. Android launches as a new product; no dual-write. If both are kept, label the Android economy "single-player".

---

## 11. Implementation roadmap

Estimates assume **1–2 Android developers + 1 designer (part-time)**; treat as planning figures, re-baseline after Phase 1.

| Phase | Weeks | Deliverables | Exit criteria |
|---|---|---|---|
| **0 Discovery & decisions** | 1 | Resolve ❓ (names/IP, Direct-mode scope, quirk decisions §2.9); design system; Play Console + PGS project set up | Signed-off scope |
| **1 Engine & data** | 3 | `:engine` (all formulas, tiers as JSON), seed assets, theatre allocator, Room schema, ledger | Parity tests green (§10.3) |
| **2 Core loop (Classic)** | 4 | Home, wizard (7 roles), pre-production, Classic shoot, wrap/reveal, release/add centres, box-office live, collect | A full film can be made offline end-to-end |
| **3 Catalog, stats, content** | 3 | Talent lists/profiles, library & stats, news generator, theatres browser, profile, posters + share | All web features F1–F19 have a screen |
| **4 Persistence & Google** | 2 | Auto Backup rules, PGS sign-in, Saved Games sync + merge, export/import, leaderboards/achievements | Sync across two devices incl. conflict test |
| **5 Direct the Scene + economy tuning** | 3 | Cards, meter, crew fit, Auto-Direct; Monte-Carlo calibration; daily rewards | Distribution targets in §5.3 met |
| **6 Polish & launch** | 3 | Accessibility, Telugu strings, performance (Macrobenchmark), policy forms, closed testing → production | Play review passed |
| **Later** | — | G6, G10–G13 (release slots, distributors, rivals, awards, upgrades) | — |

**Definition of Done (per feature):** works in airplane mode; state transition is idempotent; money changes only through the ledger; covered by unit tests; has empty/error states; TalkBack pass; no network call other than PGS.

### 11.1 Risks
| Risk | Impact | Mitigation |
|---|---|---|
| Real-name/likeness policy rejection | Launch blocker | Decide naming strategy in Phase 0 (§6.12) |
| Box-office tiers mis-extracted | Wrong economy | Mechanical extraction + distribution tests; owner review of quirks |
| Cheating via clock/save edit | Leaderboard integrity | Submit only engine values; optional Play Integrity; accept for local play |
| 3 MB snapshot cap | Sync failure for very large saves | Compaction + gzip; monitor size; move cold history to Auto Backup/Export only |
| PGS availability/sign-in friction | Lost cloud saves | Guest play + L1/L4 safety nets + prompts |
| Asset size (~52 MB) | Install friction | WebP, font subsetting, PAD |
| Tuning Direct mode | Players find it too easy/hard | Auto-Direct, remote-free tunables shipped in app updates; analytics-free telemetry via playtests |

### 11.2 Open questions ❓
1. Fictionalise names/faces, license them, or ship a "real-names" build elsewhere? (§6.12)
2. Is **Direct the Scene** the default for new players, or an unlockable after N Classic films?
3. Reduce-centres rule (G9): refund %, or disallow?
4. Keep unlimited-ish *Earn*? Proposed: capped daily + share bonus.
5. Multiple local studios per device (profile switcher) — needed?
6. Monetisation (none / rewarded video / cosmetic poster packs)? Affects the Data Safety form but not the architecture.
7. Telugu UI strings and Telugu poster text — in scope for 1.0?
8. Should crew world-state differences (rate/rating changes) be **per-save** (proposed) or reset each season?

---

## Appendix A — Formulas and constants (for the engine)

### A.1 Scene rolls and costs
```
roll(a) = U{1.0..10.0 step 0.1}      roll(b) = U{2.5..10.0}      roll(c) = U{4.0..10.0}
best(scene) = max over attempts made
unit = (budget − castCost) / 9
cost_a(k) = round(unit + rand(0.10u..0.20u) − rand(0.10u..0.20u))
cost_b(k) = round(2·cost_a(k)   + rand(0.10..0.20 × 2·cost_a(1))   − rand(0.10..0.20 × 2·cost_a(1)))
cost_c(k) = round(3.5·cost_a(k) + rand(0.10..0.20 × 3.5·cost_a(1)) − rand(0.10..0.20 × 3.5·cost_a(1)))
(PHP uses scene-1's cost_a inside the jitter of b and c for every scene k — keep that in parity mode, then decide whether to use cost_a(k).)
```
Web UI uses scenes 1–5 only (9 are generated).

### A.2 Rating → verdict → points
See §2.6 F6 tables. `rateavg = (Σ best₁..₅ / 5) / 2` (two decimals).

### A.3 Crew re-pricing multipliers (from `shootout.php`)
`rate' = rate × (1 + p·m)` where `p = point` and `m` is: primary actor **0.10** · primary director **0.10** · primary actress **0.01** · primary writer 0.0125 (point/80) · primary music 0.0143 (point/70) · primary cine 0.0143 · primary editor 0.0125 · 2nd actor 0.05 · 3rd actor 0.0333 · 2nd/3rd actress, writer, music, director **0.0125**. Floor `rate' ≥ 100,000` (some secondary writer/director branches use 70,000). `rating' = rating + point` (after capping `rating` at 16 when `> 15.9`).
> The actress-vs-actor tenfold difference and the multiplier spread look unintended; ❓ confirm intended values before porting.

### A.4 Opening theatres, milestones and buckets
Bracket table in §2.6 F6 step 6. Milestone sequence: `wk1, wk2, d25, d50, d75, d100, d125, d150, d175, d200, d250, d300, d350, d365, d400, d450, d500, d600`.
Per-tier constants live at `shootout.php`:

| Tier | Branch lines (approx.) | wk1 centres (÷ divisors of `rel_cent`) | wk2 centres |
|---|---|---|---|
| DISASTER | 696–755 | 8.5 / 8.4 / 7.75 (avg of 3) | wk1 ÷ 9.5, ÷ 3.25 (avg 2) |
| UTTER FLOP | 756–812 | 5.5 / 4.4 / 2.75 | ÷ 5.5, ÷ 3.25 |
| FLOP | 813–871 | 4.5 / 4.4 / 2.75 | ÷ 8.5, ÷ 3.25 |
| BELOW AVERAGE | 872–928 | 2.5 / 2.4 / 2.75 | ÷ 2.5, ÷ 2.25 |
| AVERAGE | 929–985 | 2.25 / 2.0 / 2.25 | ÷ 3.95, ÷ 2.0 |
| ABOVE AVERAGE | 986–1040 | 2.25 / 1.75 / 1.85 | ÷ 1.75, ÷ 1.65 |
| HIT | 1041–1097 | 1.25 / 1.35 / 1.65 | ÷ 1.25, ÷ 1.35 |
| SUPER HIT | 1098–1153 | 1.15 / 1.20 / 1.35 | ÷ 1.10 / 1.20 / 1.30 |
| BLOCKBUSTER | 1154–~1209 | 1.15 / 1.20 / 1.35 | ÷ 1.10 / 1.20 / 1.30 |
| INDUSTRY HIT | ~1210–1262 | 1.1 / 1.20 / 1.25 | ÷ 1.1 / 1.20 / 1.2 |

Week-1 / week-2 collection constants (per-centre per-day `rand`, × days):
| Tier | wk1 | wk2 |
|---|---|---|
| DISASTER | `wk1_coll(=0) × rand(20000,60000) × 7` | `wk2_cent × rand(10000,36000) × 7` |
| UTTER FLOP | `… × rand(20000,90000) × 6 + rel × rand(25000,85000) × 1` | `× rand(10000,20000) × 7` |
| FLOP | `… × rand(20000,50000) × 4 + rel × rand(25000,45000) × 3` | `× rand(15000,20000) × 7` |
| BELOW AVG | `… × rand(30000,45000) × 5 + rel × rand(45000,75000) × 2` | `× rand(20000,45000) × 7` |
| AVERAGE | `… × rand(30000,45000) × 3 + rel × rand(35000,75000) × 4` | `× rand(25000,41000) × 7` |
| ABOVE AVG | `… × rand(30000,60000) × 2 + rel × rand(35000,75000) × 5` | `× rand(25000,40000) × 7` |
| HIT | `… × rand(43000,65000) × 2 + rel × rand(45000,75000) × 5` | `× rand(28000,42000) × 7` |
| SUPER HIT | `… × rand(45000,68000) × 5 + rel × rand(45000,60000) × 2` | `× rand(30000,57000) × 7` |
| BLOCKBUSTER | `… × rand(50000,80000) × 5 + rel × rand(60000,95000) × 2` | `× rand(45000,60000) × 7` |
| INDUSTRY HIT | `… × rand(890000,100000) × 5 + rel × rand(90000,1000000) × 2` ⚠️ | `× rand(70000,85000) × 7` |

(The first term uses a variable that is always 0 in every tier — §2.9 #10.) Later-bucket (25-day onward) divisors and `rand` ranges were read in full for DISASTER → ABOVE AVERAGE and for HIT's centre divisors only; SUPER HIT, BLOCKBUSTER and INDUSTRY HIT were checked only through their week-1/week-2 lines. All ten must be extracted by script and diffed against the file (§10.2) — do not hand-copy.

### A.5 Run playback (`runningAjax.php`)
```
unit_wk1 = wk1_coll/7   unit_wk2 = wk2_coll/7   unit_d25 = d25_coll/11 ⚠️   unit_dK = dK_coll/25 (K=50..175)
day <7   : centres=rel_cen        coll = unit_wk1·day
day 7–13 : centres=1w_cen         coll = wk1 + unit_wk2·(day−7)
day 14–20: centres=2w_cen         coll = wk1+wk2 + unit_d25·(day−14)
day 21–27: centres=25d_cen (≥1)   (same formula as above, ⚠️ uses day−14)
day 28–50: centres=25d→50d_cen (switch at 35)      coll = … + unit_d50·(day−25)
… similar steps to 175; day ≥175 and < max_days: coll = total_coll ⚠️
day ≥ max_days: status=out, credit total_coll once
```

### A.6 Cost constants
`CENTRE_COST = 400,000` · centre range `−500…+1500` · max centres 4000 · earn reward `rand(100000, 10000000)` · day length 10 s · poll 6 s · session 72 h (web only).

---

## Appendix B — MySQL → Room entity sketch

```kotlin
@Entity data class LedgerEntry(@PrimaryKey val id: String, val ts: Long, val type: String, val amount: Long, val movieId: String?)
@Entity data class CrewState(@PrimaryKey val crewId: Int, val rate: Long, val rating: Double, val films: Int, val plTotal: Long)
@Entity data class Movie(@PrimaryKey val id: String, val title: String, val budget: Long, val castCost: Long, val spent: Long,
                         val state: String, val result: String?, val rateAvg: Double?, val createdAt: Long, val rngSeed: Long, val rev: Int)
@Entity(primaryKeys = ["movieId","role","slot"]) data class CastCredit(val movieId: String, val role: String, val slot: Int, val crewId: Int)
@Entity(primaryKeys = ["movieId","scene","attempt"]) data class SceneTake(val movieId: String, val scene: Int, val attempt: String,
                         val cost: Long, val rating: Double?, val tap: Double?, val cardId: String?)
@Entity data class ReleasePlan(@PrimaryKey val movieId: String, val relCenters: Int, val extraCenters: Int, val releasedAt: Long?,
                         val maxDays: Int, val totalColl: Long, val bucketsJson: String, val theatreSeed: Long, val posterState: String)
@Entity data class NewsItem(@PrimaryKey(autoGenerate = true) val id: Long = 0, val ts: Long, val heading: String, val body: String, val movieId: String?)
```
Money as **`Long` rupees** (not `Double`) — the web uses `double`; rounding differences must be covered by parity tests (the web rounds with `round()` at credit time).

---

## Appendix C — Source index (what each file is, for future readers)

| File(s) | Role |
|---|---|
| `db.php`, `env.php`, `.env*`, `phinx.php` | DB bootstrap, env loader, migrations config |
| `session_init.php`, `sessionCheck.php`, `balance.php`, `db_helper.php` | Session handler, auth gate, wallet refresh, prepared-statement/transaction helpers |
| `register*.php`, `login*.php`, `forgot*.php`, `activation.php`, `logoutAjax.php` | Auth |
| `makemovie.php`, `makemovie2.php`, `makemovieAjax.php`, `filterAjax*.php` | Movie wizard + availability filters (`makemovieII.php` is an older copy) |
| `readyforshoot.php`, `shooting.php`, `ratingAjax.php`, `shootingAjax.php`, `shootout.php` | Shoot pipeline |
| `readyforrelease.php`, `release.php`, `released.php`, `addcenters.php` | Release pipeline |
| `readyforrun.php`, `running.php`, `runningAjax.php`, `forceout.php`, `movie.php`, `thInfo.php` | Run, report, theatres |
| `poster/*`, `hindi/*` | Poster generation |
| `list*.php`, `actor|actress|director|writer|music|cine|editor.php`, `listAjax.php`, `actorupload.php`, `actordata.php`, `get/*` | Catalogs and admin CRUD |
| `userdashboard*.php`, `mydata.php`, `myreleaseddata.php`, `proddata.php`, `alldata.php`, `allcollections.php`, `news.php`, `earn*.php`, `share*.php`, `myprofile*.php`, `myuploadAjax.php`, `pf.php` | Dashboard, stats, news, earn, profile, P/L job |
| `bkp.php`, `cron*.php`, `email_config.php`, `smtp_helper.php`, `health.php`, `tools/*` | Operations |
| `index_old.php`, `index_good.php`, `config.php`, `connect.php`, `finance.php`, `distribute.php`, `a.php`, `test.php`, `ravi.php`, `ink_*.php` … | Legacy / templates / scratch |
| `README.md`, `Designdocument.md`, `Optimization-Plan.md`, `Approch V2.md`, `Documentation.docx`, `Notes.txt` | Existing docs (`Approch V2.md` = proposal, unimplemented) |

---

*End of document.*


---

# MERGED EDITION — UNITY 3D SHOOTING & 100+ GENRE ENVIRONMENTS

> **Merged design revision:** 2026-12-24  
> **Product:** HitandFut — Hit & Flop, the Tollywood Movie Producer Tycoon  
> **Purpose of this revision:** Merge the verified existing Android design with the owner's latest direction: add a simple, lightweight Unity 3D movie-shooting experience, cinematic preset camera angles, and 100+ shooting environments grouped by genre.  
> **Precedence:** This section extends the verified legacy-game analysis above. Where this section explicitly defines Unity integration, shooting presentation, scene content, or environment architecture, it supersedes earlier suggestions that shooting remain entirely native 2D/Kotlin. Existing business rules and feature parity remain the baseline unless marked PROPOSED or OPEN.

## 12. Product vision and non-negotiable principles

HitandFut is a mobile movie-producer tycoon game set in the Telugu film industry. The player starts as a producer with a studio banner and a virtual rupee balance, assembles a film, hires talent, directs five groups of scenes, receives a theatrical verdict, distributes the film, follows its box-office run, collects revenue, and grows a production house.

The Unity addition is a **playable cinematic shooting layer**, not a move to an open-world action game.

### 12.1 Experience principles

1. **Simple 3D, not photorealism.** Use clean low-poly / stylised cartoon models, readable silhouettes, modest textures, simple materials and controlled lighting.
2. **Cinematic camera gameplay.** The player switches between predefined camera angles. No free camera orbit is required in the first release.
3. **No joystick or manual character locomotion.** Characters follow authored animation clips and simple timeline sequences. Player interaction is through scene choices, camera selection and action timing.
4. **The tycoon game remains the main game.** Casting, budgeting, production, release, box office, talent careers, studio growth and statistics remain meaningful even when the player chooses Auto-Direct or Classic mode.
5. **One content system, many combinations.** Environments, props, lighting, weather, characters, animation clips and camera presets are data-driven and reusable.
6. **Offline-first and zero custom backend cost.** Unity must not introduce a required game server. Core simulation, assets, saves and box-office calculations remain local.
7. **Android performance before visual complexity.** Test on mid-range Android devices early. Prefer baked lighting, simple shaders, pooled props, LODs and compressed textures.
8. **Preserve existing gameplay.** Classic shooting remains available for players who prefer the current random-roll flow. Unity Direct mode is additive.

### 12.2 Feature labels

- **EXISTING:** verified in the original PHP/MySQL game or the source design.
- **PROPOSED:** new Android/Unity feature in this merged design.
- **OPEN:** owner decision or value requiring confirmation.
- **IMPLEMENTATION NOTE:** technical guidance, not a player-facing feature.

## 13. Final recommended Android + Unity architecture

### 13.1 High-level architecture

Use a native Android application as the main shell and gameplay host, with Unity embedded only for the 3D shooting experience.

- **Android / Kotlin:** navigation, account/guest profile, wallet, local game engine, movie wizard, talent catalog, news, reports, posters, box office, statistics, settings, rewards, save/sync and Google Play integrations.
- **Unity as a Library:** 3D shooting stage, characters, animation playback, environment rendering, camera switching, action timing interaction and end-of-take presentation.
- **Shared contract:** versioned JSON messages or a strongly typed bridge between Kotlin and Unity. Kotlin remains authoritative for money, movie state, scene score acceptance and save transactions.
- **Local database:** Room / SQLite is the source of truth. Unity does not own the producer wallet or the canonical movie state.
- **Cloud save:** optional Google Play Games Services Saved Games and Android Auto Backup, as already specified in the base design. No custom application server.

```mermaid
flowchart TD
    A[Android App - Kotlin] --> B[Game Domain Engine]
    A --> C[Room / SQLite]
    A --> D[Unity as a Library]
    D --> E[Scene Runtime]
    E --> F[Environment Loader]
    E --> G[Character and Animation System]
    E --> H[Cinematic Camera Director]
    E --> I[Action Timing UI]
    D <-->|Versioned JSON bridge| A
    B --> C
    B -->|Scene setup request| D
    D -->|Take result and player choices| B
    C --> J[Save / Restore]
    J --> K[Android Auto Backup]
    J --> L[Play Games Saved Games]
```

### 13.2 Authority and responsibility

| Responsibility | Owner | Rule |
|---|---|---|
| Producer wallet and ledger | Kotlin | Unity must never directly debit or credit money |
| Movie lifecycle | Kotlin | State transitions are transactional and idempotent |
| Crew selection and cost | Kotlin | Unity receives read-only cast/crew presentation data |
| Scene selection | Kotlin | Unity receives the selected scene and its content IDs |
| Character animation playback | Unity | Presentation only |
| Environment and props | Unity | Loaded from local asset catalog |
| Camera switching | Unity | Returns selected camera ID to Kotlin |
| Timing challenge | Unity UI or shared bridge | Returns normalized timing input; Kotlin calculates final score |
| Final scene rating | Kotlin | Deterministic, testable domain logic |
| Reshoot cost and best take | Kotlin | Existing economy rules remain authoritative |
| Shoot-out and verdict | Kotlin | Existing rating-to-verdict calculation remains authoritative |
| Release and box office | Kotlin | Existing business logic remains authoritative |
| Save / restore | Kotlin | Unity runtime state is not the save-game source of truth |

### 13.3 Unity integration options

**Recommended:** Unity as a Library, embedded in the Android app, launched for the shooting flow and returned to the native app after each shooting session.

Implementation requirements:
- Pin a Unity LTS version after a compatibility spike; do not upgrade the engine mid-production without a regression pass.
- Use URP with a mobile renderer configuration.
- Keep Unity scene content in Addressables or a similarly controlled local asset catalogue.
- Avoid requiring remote Addressables downloads for core gameplay. All required launch content ships in the app or a Play Asset Delivery pack.
- Define a single Unity entry scene, for example `ShootingBootstrap`, which loads the requested environment and shooting setup.
- Keep Android back navigation, pause/resume, memory warnings, audio focus and Unity shutdown/re-entry behaviour explicit.
- Measure APK/AAB size, install size, cold start, memory and frame time on physical devices before committing to the integration.
- Confirm current Unity as a Library licensing, Android Gradle Plugin, Play target API and Play Asset Delivery compatibility during Phase 0.

**Fallback:** If Unity as a Library creates unacceptable binary size or lifecycle complexity, evaluate a separate Unity activity/module. Do not silently migrate the whole app UI to Unity.

### 13.4 Unity ↔ Kotlin message contract

All messages must carry `protocolVersion`, `requestId`, `movieId` and `sessionId` where applicable. Unknown fields should be ignored; unknown protocol versions should fail safely.

Example Kotlin-to-Unity request:

```json
{
  "protocolVersion": 1,
  "type": "START_SHOOTING",
  "requestId": "req-1001",
  "sessionId": "shoot-session-77",
  "movieId": "movie-204",
  "genre": "ACTION",
  "stage": "INTERVAL",
  "sceneId": "action_interval_003",
  "environmentId": "action_warehouse_02",
  "cast": [
    {"slot": "HERO", "characterId": "hero_04", "costumeId": "formal_02"},
    {"slot": "VILLAIN", "characterId": "villain_02", "costumeId": "dark_01"}
  ],
  "cameraPresetIds": ["WIDE", "MEDIUM", "CLOSE_UP", "LOW_ANGLE"],
  "mode": "DIRECT"
}
```

Example Unity-to-Kotlin result:

```json
{
  "protocolVersion": 1,
  "type": "TAKE_COMPLETED",
  "requestId": "req-1001",
  "sessionId": "shoot-session-77",
  "movieId": "movie-204",
  "sceneId": "action_interval_003",
  "selectedCameraId": "LOW_ANGLE",
  "timingAccuracy": 0.86,
  "playerAction": "PERFECT",
  "durationMs": 42000,
  "completed": true
}
```

The result is an input to Kotlin's scoring engine, not a final authoritative rating. Validate all IDs and ranges before accepting it. Duplicate callbacks must not create duplicate spending or duplicate takes.

## 14. Core movie-production lifecycle

The full existing lifecycle remains:

1. Producer profile and studio banner.
2. Home dashboard and wallet.
3. New Film wizard.
4. Select director, actors, actresses, writers and technical crew.
5. Confirm production budget and cost.
6. Pre-production / Ready for Shoot.
7. Shoot five scene groups.
8. Wrap & Reveal / Shoot-out.
9. Ready for Release.
10. Release directly or add theatres/centres.
11. Box-office run.
12. Force-out if permitted, or natural end.
13. Collect final collection.
14. Movie report, poster gallery, share and statistics update.
15. Talent rates/ratings and producer statistics update according to the game rules.

### 14.1 New Film wizard

Preserve the existing wizard and its selection limits/rules:
- Movie title and budget.
- Director selection.
- Actor selection.
- Actress selection.
- Writer selection.
- Music director selection.
- Cinematographer selection.
- Editor selection.
- Confirmation and cost summary.

Proposed improvements:
- Genre selection becomes a first-class movie attribute.
- Optional subgenre and tone tags: e.g. Action → Mass Action / Crime Action; Romance → Youth / Family Romance.
- Select a target audience and certificate/tone only if these can be balanced without overcomplicating the economy.
- Genre influences suggested scene cards and environment recommendations, not a forced linear path.
- Show selected crew chemistry and genre fit as understandable hints. Do not hide important gameplay modifiers.

### 14.2 Genre selection

Initial genre catalogue:
- Action
- Drama
- Romance
- Comedy
- Historical / Period
- Horror
- Science Fiction
- Fantasy
- Adventure
- Sports
- Musical
- Crime / Thriller
- Family
- Political
- Mystery

A film may have one primary genre and optional secondary tags. The primary genre selects the default environment pool; secondary tags broaden the pool with controlled relevance.

### 14.3 Five shooting stages

The five existing scene groups are retained and become five cinematic chapters:

| Existing stage | Player-facing chapter | Typical dramatic purpose |
|---|---|---|
| Scene Group 1 | Intro Scenes | Establish hero, heroine, world, conflict or hook |
| Scene Group 2 | First Half Scenes | Character development, comedy, romance, investigation, action |
| Scene Group 3 | Interval Scenes | Major reveal, confrontation, twist or cliffhanger |
| Scene Group 4 | Second Half Scenes | Escalation, emotional stakes, revenge, mystery resolution |
| Scene Group 5 | Climax Scenes | Final conflict, resolution, victory, tragedy or emotional payoff |

Each stage contains a small set of scene cards. A scene card defines:
- scene ID and title;
- eligible genres and stage;
- required and optional character roles;
- environment tags;
- animation sequence;
- props;
- lighting / time-of-day / weather presets;
- available camera presets;
- timing challenge profile;
- crew synergy tags;
- base difficulty and score weights.

Do not make every film use the same five literal scenes. Reuse the stage structure but choose different scene cards based on genre, cast and player selection.

## 15. Unity shooting gameplay

### 15.1 Player flow

1. Kotlin opens the shooting session and sends the selected movie, genre, stage and scene setup.
2. Unity loads the environment, characters, props, lighting and camera rig.
3. A short establishing shot introduces the location.
4. Characters play a pre-authored animation sequence automatically.
5. The player switches between available camera angles.
6. The player taps **ACTION** when the timing indicator reaches the target zone, or selects Auto-Direct.
7. Unity sends the selected camera and timing result to Kotlin.
8. Kotlin calculates the take score and shooting cost.
9. Unity presents a short take-result overlay or returns to the native take summary.
10. Player chooses **Print Take** or **Reshoot**.
11. The best take is retained according to the existing best-score rule; each reshoot applies the configured increased cost.
12. On completion of all five stages, Kotlin opens Wrap & Reveal.

### 15.2 Simple controls

- **Camera buttons:** Wide, Medium, Close-up, Low Angle. Additional angles may be unlocked per scene.
- **ACTION:** starts or triggers the key action moment.
- **Pause / Resume:** pauses animation and timing.
- **Auto-Direct:** plays the scene and resolves the take using the auto mode rules.
- **Print Take:** accepts the current take.
- **Reshoot:** starts another attempt after displaying the cost.
- **Exit:** asks for confirmation and returns to the current stage without losing committed progress.

No joystick, free movement, manual character positioning, real-time combat controls or open-world navigation in the first version.

### 15.3 Camera system

Use Cinemachine virtual cameras or the equivalent camera system available in the selected Unity version. Camera changes should be smooth but brief; do not add elaborate transitions that delay gameplay.

| Camera | Use |
|---|---|
| WIDE | Establish location and full character blocking |
| MEDIUM | Two-person dialogue and interaction |
| CLOSE_UP | Emotion, reaction, dramatic reveal |
| LOW_ANGLE | Hero entry, villain introduction, power moment |
| OVER_SHOULDER | Conversation, confrontation, investigation |
| TRACKING | Entry, walk-in or short chase |
| HIGH_ANGLE | Crowd, location scale or vulnerable character |
| DUTCH / TILT | Selective thriller or psychological beat |

For the initial MVP, implement four: WIDE, MEDIUM, CLOSE_UP and LOW_ANGLE. Other cameras are optional per scene and should be introduced only after the core loop is stable.

Camera selection may provide a small scene-specific bonus when it matches the scene's intended visual language. It must not overpower timing, crew fit or the base scene quality.

### 15.4 Animation library

Use a compact reusable animation library:
- idle / standing;
- walk-in / hero entry;
- turn / look;
- talk / dialogue;
- listen / reaction;
- point / gesture;
- argue;
- laugh;
- cry / emotional reaction;
- surprise;
- threaten;
- punch / block / fall (stylised, non-graphic);
- run;
- celebrate;
- dance loop;
- sit / stand;
- group crowd cheer / react.

Animations should be retargetable across compatible characters. Use simple Animator Controllers and animation layers only where required. Avoid unique bespoke motion capture for every scene.

### 15.5 Character presentation

- Stylised low-poly / cartoon 3D people with readable faces and silhouettes.
- Reusable base body rigs and compatible animation rigs.
- Hair, costumes and accessories should be modular where practical.
- Character selection is driven by the existing actor/actress/crew catalogue IDs.
- Use fictional or properly licensed likenesses. Do not assume permission to reproduce real actors' faces, names, voices or trademarks.
- Crowd characters should use a small set of low-cost variations and instanced/reused animations.
- Limit visible characters per shot on low-end devices; use billboard or simplified crowd groups for distant extras.

### 15.6 Scene scoring

The existing Classic mode must preserve the original random-roll behaviour and its parity tests.

For Direct mode, use a transparent normalized scoring model. Proposed starting formula:

```text
timingScore       = normalized timing accuracy (0.0–1.0)
crewFitScore      = genre + role + chemistry fit (0.0–1.0)
cameraScore       = scene-specific camera match (0.0–1.0)
performanceScore  = animation/scene execution modifier (0.0–1.0)
investmentScore   = optional production support modifier (0.0–1.0)
luckScore         = deterministic seeded variance (0.0–1.0)

rawScore =
    0.40 * timingScore
  + 0.25 * crewFitScore
  + 0.15 * cameraScore
  + 0.10 * performanceScore
  + 0.05 * investmentScore
  + 0.05 * luckScore

sceneRating = clamp(1.0 + 9.0 * rawScore, 1.0, 10.0)
```

This is a **proposed tuning baseline**, not an existing formula. Use playtesting and simulation to calibrate it against Classic mode so Direct mode does not inflate ratings, profits or crew values. Store a random seed per movie/take so a saved/replayed take cannot reroll for free.

Crew fit should consider:
- actor role suitability;
- genre experience;
- director genre strength;
- writer genre strength;
- chemistry tags for paired leads;
- technical crew contribution where appropriate.

Avoid double-counting the same crew bonus across multiple scoring inputs. Show a short breakdown after a take, for example: Timing 86%, Camera Good, Cast Fit Strong, Final Take 8.2/10.

### 15.7 Classic and Auto-Direct modes

| Mode | Behaviour | Intended player |
|---|---|---|
| Classic | Preserves the existing random 1–10 take roll and reshoot flow | Existing players and parity |
| Direct the Scene | Camera selection + timing interaction + crew/scene fit | Players who want active shooting |
| Auto-Direct | Scene auto-plays and Kotlin resolves score without timing interaction | Casual / accessibility / fast play |

Mode selection belongs in Settings and can also be selected per movie if desired. Do not force a player to use Unity interaction for every film.

## 16. Environment catalogue — 100+ locations by genre

### 16.1 Content target

Create at least **100 distinct selectable environment presets** across genres. The target is not 100 completely unique high-poly worlds. Build a small set of modular base kits and combine them with different props, dressing, lighting, weather, time of day and camera blocking.

Initial catalogue below contains 120 environment presets: 12 genres × 10 presets. It is a content plan, not a claim that these assets already exist.

### 16.2 Environment catalogue

#### A. Action — 10
1. Modern city street
2. Industrial warehouse
3. Factory floor
4. Shipping dock / container yard
5. Police station exterior
6. Prison corridor / yard
7. Highway roadside
8. Underground parking garage
9. Construction site
10. Abandoned commercial building

#### B. Drama — 10
11. Traditional family home
12. Modern apartment living room
13. Hospital ward
14. School classroom
15. College corridor
16. Courtroom
17. Railway platform
18. Government office
19. Village home courtyard
20. Farmhouse veranda

#### C. Romance — 10
21. Seaside beach
22. Hill-station viewpoint
23. Flower garden
24. College campus lawn
25. Rooftop at sunset
26. Café interior
27. Lakeside walkway
28. Rainy city street
29. Palace garden
30. City park

#### D. Comedy — 10
31. Wedding function hall
32. Busy local market
33. Small restaurant
34. Bus stop
35. Hotel lobby
36. Apartment corridor
37. Office floor
38. Village square
39. Community function stage
40. Small police outpost

#### E. Historical / Period — 10
41. Royal palace courtyard
42. Fort entrance
43. Ancient village street
44. Royal court hall
45. Historical battlefield
46. Temple complex
47. Ancient market
48. Stone prison dungeon
49. Royal garden
50. Military encampment

#### F. Horror — 10
51. Haunted mansion exterior
52. Abandoned hospital corridor
53. Cemetery
54. Foggy forest path
55. Old bungalow interior
56. Underground tunnel
57. Deserted village lane
58. Abandoned school
59. Basement room
60. Ruined temple

#### G. Science Fiction — 10
61. Space station corridor
62. Spaceship bridge
63. Futuristic city street
64. Alien planet surface
65. Research laboratory
66. Robot assembly facility
67. Underground science bunker
68. Mission control room
69. Space colony habitat
70. Futuristic arena

#### H. Fantasy — 10
71. Magical forest clearing
72. Castle throne room
73. Dragon cave
74. Enchanted lake
75. Mountain kingdom gate
76. Wizard tower interior
77. Mystical temple
78. Underground fantasy hall
79. Waterfall valley
80. Fantasy battlefield

#### I. Adventure — 10
81. Dense jungle trail
82. Desert dunes
83. Mountain pass
84. Waterfall basin
85. Natural cave
86. Tropical island beach
87. Riverbank
88. Snowy mountain camp
89. Archaeological ruins
90. Remote forest village

#### J. Sports — 10
91. Cricket stadium
92. Football ground
93. Boxing ring
94. Racing circuit
95. Indoor badminton court
96. Kabaddi arena
97. Training gym
98. Swimming pool arena
99. Sports press conference room
100. Stadium dressing room

#### K. Musical — 10
101. Concert stage
102. Dance studio
103. Music festival ground
104. Theatre auditorium
105. Rehearsal room
106. Rooftop music performance
107. Temple festival stage
108. Nightclub dance floor
109. Recording studio
110. College cultural stage

#### L. Crime / Thriller — 10
111. Detective office
112. Interrogation room
113. Police control room
114. City alley at night
115. Bank lobby
116. Newsroom
117. Underground passage
118. Luxury hotel corridor
119. Airport terminal
120. Secure evidence room

### 16.3 Environment variants

Each environment preset may expose variants through data, rather than duplicating a full scene:
- Time: dawn, day, sunset, night.
- Weather: clear, cloudy, rain, fog, storm (only where visually appropriate).
- Lighting mood: neutral, warm, cool, dramatic, horror, neon.
- Dressing: clean, busy, damaged, festive, abandoned, period.
- Crowd level: none, small group, medium crowd, distant crowd.
- Prop set: minimal, standard, rich, genre-specific.
- Camera blocking: dialogue, entry, confrontation, group, action.

A location with 4 time-of-day variants and 3 dressing variants can produce multiple visual combinations from one base environment. Do not count every cosmetic combination as a separate authored environment in the 100-location target.

### 16.4 Environment data model

Each environment should be a data asset, such as a Unity ScriptableObject or JSON catalogue entry:

```json
{
  "environmentId": "action_warehouse_02",
  "displayName": "Industrial Warehouse",
  "genreTags": ["ACTION", "CRIME", "THRILLER"],
  "stageTags": ["FIRST_HALF", "INTERVAL", "SECOND_HALF", "CLIMAX"],
  "sceneTags": ["CONFRONTATION", "CHASE", "REVEAL"],
  "scenePrefab": "ENV_Action_Warehouse_B",
  "lightingPresets": ["DAY", "NIGHT", "DRAMATIC"],
  "weatherPresets": ["CLEAR", "RAIN"],
  "propSetIds": ["WAREHOUSE_BASIC", "WAREHOUSE_CRATES"],
  "cameraPresetIds": ["WIDE", "MEDIUM", "CLOSE_UP", "LOW_ANGLE", "TRACKING"],
  "maxVisibleCharacters": 8,
  "qualityTier": "MOBILE"
}
```

### 16.5 Environment selection rules

- Filter by primary genre first.
- Include secondary genre tags as a smaller recommendation pool.
- Filter by current shooting stage and scene-card tags.
- Ensure required roles and props are available.
- Recommend 3–6 locations per scene rather than displaying 100 options at once.
- Allow a **Random Location** option.
- Allow players to revisit unlocked locations.
- Initially unlock a starter selection; unlock additional environments through movie progress, achievements or studio milestones if the owner chooses.
- Do not charge virtual money for a location unless a clear gameplay/economy reason is approved.
- Never make a purchased location required to complete a movie.

### 16.6 Environment asset reuse

Build reusable modular kits:
- Indian city / street kit;
- village / rural kit;
- home / apartment kit;
- office / institutional kit;
- hospital / school kit;
- industrial / warehouse kit;
- transport / station / airport kit;
- beach / lake / park / garden kit;
- forest / mountain / cave / desert kit;
- palace / fort / temple / period kit;
- stadium / stage / auditorium kit;
- sci-fi / fantasy kit.

Use modular walls, floors, doors, windows, road segments, furniture, foliage, signs without real-world trademarks, lighting props and set dressing. Reuse meshes with material and prop variations.

## 17. Scene and content authoring pipeline

### 17.1 Scene definition

A scene card is a data object, not a hard-coded Unity scene. Unity loads a base environment prefab and assembles the scene from the card.

Example:

```json
{
  "sceneId": "romance_firsthalf_004",
  "title": "A Quiet Conversation",
  "genreTags": ["ROMANCE", "DRAMA"],
  "stage": "FIRST_HALF",
  "requiredRoles": ["HERO", "HEROINE"],
  "optionalRoles": [],
  "environmentTags": ["GARDEN", "LAKESIDE"],
  "defaultEnvironmentId": "romance_lakeside_01",
  "animationSequence": [
    {"character": "HERO", "clip": "WALK_IN", "start": 0.0},
    {"character": "HEROINE", "clip": "TURN_AND_SMILE", "start": 1.2},
    {"character": "HERO", "clip": "TALK", "start": 2.0},
    {"character": "HEROINE", "clip": "LISTEN", "start": 4.0}
  ],
  "cameraSequence": ["WIDE", "MEDIUM", "CLOSE_UP"],
  "timingProfile": "DIALOGUE_STANDARD",
  "difficulty": 0.45
}
```

### 17.2 Authoring workflow

1. Create or select a modular environment kit.
2. Build a reusable environment prefab.
3. Add collision only where needed for character placement; no complex physics simulation.
4. Place character spawn markers and look-at targets.
5. Add lighting and weather presets.
6. Add camera anchors for supported camera presets.
7. Create the animation sequence.
8. Author the scene card and tag it.
9. Test all required character combinations.
10. Test on low-, mid- and high-tier Android devices.
11. Add the content to the local catalogue and run automated validation.

### 17.3 Content validation

Build editor checks to flag:
- missing prefab or asset reference;
- missing camera anchor;
- missing required animation clip;
- unsupported genre or stage tag;
- character role not present;
- invalid timing profile;
- texture or mesh over budget;
- excessive lights or visible characters;
- scene card with no valid environment;
- duplicate environment or scene IDs.

## 18. Android UI and navigation

Retain the five-tab navigation from the base design:

**Home · Studio · Talent · Stats · More**

Global top bar:
- studio banner / profile;
- wallet chip with Indian rupee formatting;
- save/sync indicator;
- notifications/news badge where needed.

### 18.1 Screen inventory — merged

| # | Screen | Main responsibilities |
|---|---|---|
| 1 | Splash / Sign-in Nudge | Guest play, optional Play Games sign-in |
| 2 | Onboarding | Explain produce → cast → shoot → release → collect |
| 3 | Home Dashboard | Wallet, pipeline, news, hit ratio, active runs |
| 4 | New Film — Basics | Title, primary genre, optional subgenre, budget |
| 5 | New Film — Director | Search, filter, select director(s) |
| 6 | New Film — Actors | Actor selection and role slots |
| 7 | New Film — Actresses | Actress selection |
| 8 | New Film — Writers | Writer selection |
| 9 | New Film — Technical Crew | Music, cinematography, editing |
| 10 | New Film — Review | Cost breakdown, remaining balance, confirm |
| 11 | Pre-production Queue | Ready-for-shoot films and progress |
| 12 | Shooting Stage Select | Five stages, scene cards and progress |
| 13 | Location Select | 3–6 recommended environments, genre filters |
| 14 | Unity Shooting View | 3D scene, camera buttons, action, pause |
| 15 | Take Result | Rating breakdown, Print Take, Reshoot |
| 16 | Wrap & Reveal | Average stars, verdict, crew re-pricing |
| 17 | Release Planner | Direct release, centre allocation, cost |
| 18 | Box Office Live | Day, centres, collections, milestones |
| 19 | Force Out Confirmation | Confirm early end, show consequences |
| 20 | Film Detail / Report | Result, revenue, costs, rating, cast |
| 21 | Poster Studio | Generate, regenerate, milestone variants, share |
| 22 | Film Library | All films, states, sorting and filtering |
| 23 | Talent Catalogue | Seven crew categories and producer list |
| 24 | Talent Profile | Filmography, hit ratio, ratings, rate and P/L |
| 25 | My Studio Stats | Released films, verdict distribution, hit ratio |
| 26 | Industry Records | Local world records and optional PGS leaderboards |
| 27 | News Feed | Local generated industry news and deep links |
| 28 | Rewards | Daily bonus and capped share reward |
| 29 | Theatre Explorer | Centres and per-film theatre details |
| 30 | Producer Profile | Banner, profile image/avatar |
| 31 | Settings | Shoot mode, day length, language, sync, backup |
| 32 | Content / Credits | Asset credits, licenses, privacy and version |
| 33 | Developer Diagnostics | Build-only content validation and logs |

### 18.2 Shooting UI layout

Landscape is recommended for the Unity shooting experience.

```text
┌───────────────────────────────────────────────────────────┐
│ MOVIE TITLE     INTERVAL SCENES       TAKE 1/3     ₹ COST │
├───────────────────────────────────────────────────────────┤
│                                                           │
│                 UNITY 3D SHOOTING VIEW                    │
│                                                           │
│                                                           │
│                                                           │
│                                                           │
├───────────────────────────────────────────────────────────┤
│ [WIDE] [MEDIUM] [CLOSE-UP] [LOW ANGLE]     [ ACTION ]     │
│ Timing meter:  ────────●────── PERFECT ZONE                │
├───────────────────────────────────────────────────────────┤
│ [PAUSE] [AUTO-DIRECT]                         [EXIT]       │
└───────────────────────────────────────────────────────────┘
```

Use safe areas and responsive anchors for different aspect ratios. Do not put essential buttons under Android gesture navigation or camera cut-outs.

### 18.3 Take result UI

Show:
- Scene title and environment.
- Take number.
- Final rating out of 10.
- Timing / crew fit / camera feedback.
- Shooting cost.
- Best take so far.
- **Print Take** and **Reshoot** actions.
- Remaining stage count and movie budget.

Never display a final take score before Kotlin has validated and committed the result.

## 19. Existing feature parity checklist

The Unity work must not displace the existing tycoon systems.

| ID | Existing feature | Android implementation |
|---|---|---|
| F1 | Register / login / logout / forgot / activation | Guest profile plus optional Play Games identity; no legacy plaintext password model |
| F2 | Producer dashboard | Home with wallet, pipeline, news and stats |
| F3 | Make a movie | New Film wizard with all crew roles |
| F4 | Ready for shoot | Pre-production queue |
| F5 | Shooting five scene groups | Classic, Direct and Auto-Direct modes; Unity for Direct presentation |
| F6 | Shoot-out | Wrap & Reveal, existing verdict calculation |
| F7 | Ready for release / release / add centres | Release Planner and theatre allocation |
| F8 | Box-office run / force out | Live run, offline catch-up, confirmation and guard |
| F9 | Movie report | Film Detail |
| F10 | Posters and milestone variants | Local Poster Studio and share |
| F11 | Crew and producer catalogues | Talent tab and profiles |
| F12 | Catalog CRUD and image uploads | Build-time content pipeline; hidden developer/admin tooling only if required |
| F13 | Personal statistics | My Studio stats |
| F14 | Global statistics | Play Games leaderboards / local industry records |
| F15 | News feed | Local generated news |
| F16 | Earn by sharing | Daily bonus and capped share-card reward |
| F17 | Producer profile | Profile and banner |
| F18 | Theatre explorer | Theatre browser and per-film centres |
| F19 | Crew P/L recomputation | Computed in local engine |
| F20 | Backup / cron / health / email operations | Auto Backup, Saved Games, Export/Import and local diagnostics |

The old web server's operational tooling, SMTP settings, database backup scripts and admin pages are not copied into the mobile app. They are replaced by the local-first Android design described above.

## 20. Game economy and business rules

### 20.1 Wallet and ledger

- Store money as `Long` rupees, not floating-point values.
- Display Indian grouping and crore/lakh abbreviations.
- Every debit/credit is a ledger entry with unique ID, timestamp, transaction type, amount and optional movie ID.
- Never update balance without a corresponding ledger transaction.
- Use Room transactions for wallet + movie state changes.
- Prevent duplicate reward claims and duplicate box-office collection credits.
- Show a cost confirmation before reshoots, extra theatres or other significant spending.

### 20.2 Existing baseline values

- Starting balance: ₹5 Cr according to the source schema default.
- Add-theatre cost: ₹4,00,000 per centre in the legacy design.
- Centre range: −500 to +1,500, maximum 4,000, per source appendix.
- Box-office simulation day length: 10 seconds per day in the existing web game.
- Polling interval in the old web implementation: 6 seconds; native app should use local scheduled simulation rather than continuous network polling.

These values are legacy baselines and must be verified against the full source extraction and owner-approved tuning before release.

### 20.3 Movie score and verdict

- Five best scene-group ratings contribute to the movie average.
- Existing legacy conversion: `rateavg = (sum(best scene ratings) / 5) / 2`, yielding a 0–5 scale.
- Preserve the ten verdict tiers: DISASTER, UTTER FLOP, FLOP, BELOW AVERAGE, AVERAGE, ABOVE AVERAGE, HIT, SUPER HIT, BLOCKBUSTER, INDUSTRY HIT.
- Extract all thresholds and box-office bucket constants mechanically from the legacy source; do not manually retype partially verified values.
- Use deterministic seeded randomness for local simulations and save the seed with the movie.

### 20.4 Crew economy

- Crew rates and ratings change based on film results according to the legacy rules.
- In the local-first version, crew state becomes per-save / per-studio rather than globally shared across all web players.
- Profiles should show rating, rate, number of films, profit/loss contribution and trend.
- Keep all legacy multiplier quirks explicitly configurable until owner approval. Do not silently change the actress/actor multiplier differences or rating caps.

## 21. Local data model

Use Room / SQLite for canonical gameplay data. Unity receives presentation snapshots only.

Suggested entities:
- `ProducerProfile`
- `Wallet`
- `LedgerEntry`
- `Movie`
- `MovieGenre`
- `CastCredit`
- `CrewProfile`
- `CrewState`
- `SceneDefinition`
- `SceneTake`
- `EnvironmentDefinition`
- `MovieShootingProgress`
- `ReleasePlan`
- `TheatreCentre`
- `BoxOfficeBucket`
- `NewsItem`
- `PosterAsset`
- `Achievement`
- `RewardClaim`
- `SaveMetadata`

### 21.1 Additional Unity-related records

```kotlin
@Entity
data class ShootingSession(
    @PrimaryKey val sessionId: String,
    val movieId: String,
    val stageId: String,
    val sceneId: String,
    val environmentId: String,
    val mode: String,
    val protocolVersion: Int,
    val status: String,
    val createdAt: Long,
    val completedAt: Long?
)

@Entity
data class SceneTake(
    @PrimaryKey val takeId: String,
    val movieId: String,
    val stageId: String,
    val sceneId: String,
    val attemptNumber: Int,
    val environmentId: String,
    val selectedCameraId: String?,
    val timingAccuracy: Double?,
    val finalRating: Double,
    val cost: Long,
    val rngSeed: Long,
    val isBestTake: Boolean,
    val createdAt: Long
)
```

Use schema migrations. Do not store Unity runtime objects, GameObjects or transient animation state in Room.

## 22. Save, backup and offline behaviour

The app must remain playable without a custom server.

- Room is the immediate source of truth.
- Android Auto Backup supports device restore within platform limits.
- Google Play Games Saved Games is optional cross-device sync.
- Export/Import is the player-controlled backup route.
- Guest play must work without forcing sign-in.
- Sync conflicts need an explicit policy: compare save revision and timestamp, preserve a recoverable copy before overwrite, and never merge wallet ledger entries by blindly adding balances.
- Save after every important transaction: film creation, each committed take, wrap, release, box-office milestone, force-out and collection.
- On app resume, calculate elapsed box-office progress locally and commit idempotently.
- If Unity closes unexpectedly, reopen the last committed shooting stage. An uncommitted take may be discarded or recovered as a pending session, but must not charge twice.

## 23. Android performance and visual budget

The target is a stable, lightweight game on a broad range of Android phones.

### 23.1 Visual direction

- Stylised low-poly 3D, slightly cartoon-like.
- Simple materials and limited texture sets.
- Strong readable lighting, not photorealistic global illumination.
- Baked lighting where practical; one main real-time light where required.
- Simple shadows with controlled distance and resolution.
- Small particle effects only where they improve the shot.
- No high-detail facial rigs, hair simulation, cloth simulation or complex destruction in the MVP.

### 23.2 Performance practices

- URP mobile renderer.
- GPU instancing for repeated props and crowd elements.
- Object pooling for reusable scene objects.
- LODs for characters and environment props.
- Occlusion culling for larger sets where it helps.
- Compressed textures and appropriate mipmaps.
- Avoid excessive transparent materials and overdraw.
- Limit real-time lights and shadow-casting objects.
- Load only the active environment and scene assets.
- Unload unused scenes and release asset references after shooting.
- Use Addressables / asset bundles carefully; keep required content available offline.
- Profile CPU, GPU, memory, loading time, battery and thermal behaviour on physical devices.

### 23.3 Initial target budget (PROPOSED)

These are engineering targets to validate, not guaranteed device limits:
- 30 FPS stable on baseline supported devices; 60 FPS option on capable devices.
- 4–8 visible characters for ordinary scenes; larger crowds use simplified distant representations.
- 1 primary real-time light; baked/static lighting for the rest.
- Keep scene draw calls and material count low; establish exact budgets after first-device profiling.
- Avoid loading all 120 environments into memory. Load only the selected environment and its dependencies.
- Use texture atlases and shared materials across environment kits.
- Offer Low / Medium / High graphics settings where meaningful.

## 24. Audio, language, accessibility and presentation

### 24.1 Audio

- Separate music, ambience, dialogue and effects volume controls.
- Use licensed, original or public-domain audio only.
- Keep the shooting loop usable with sound off.
- Audio should not be required to hit the timing challenge; use visual timing feedback and optional vibration.
- Do not bundle copyrighted film songs, dialogue, actor voices or movie themes without appropriate rights.

### 24.2 Language

- English is the baseline UI language.
- Add Telugu and other Indian-language UI through reviewed translation resources.
- Keep genre, scene, camera and environment IDs language-neutral; translate display names separately.
- Avoid machine-translating important financial or gameplay instructions without review.
- Poster language options should be independent from the app UI language.

### 24.3 Accessibility

- Adjustable timing window / difficulty.
- Auto-Direct option.
- Large camera/action controls.
- High-contrast timing indicator; do not rely only on colour.
- Pause and resume.
- Haptics optional.
- Screen-reader labels for native Android screens.
- Reduce motion option for camera transitions.

## 25. Monetisation and rewards

The existing design's zero-custom-server constraint remains. Monetisation is an owner decision and must not undermine offline play.

Potential options, subject to explicit approval:
- Rewarded ad for an optional bonus, with daily caps.
- Rewarded ad for an optional extra reshoot only if it does not distort movie results.
- Cosmetic poster themes or studio cosmetics.
- No forced ad during a scene, camera switch or timing interaction.
- Never make a required environment or a core gameplay action inaccessible because an ad failed to load.
- Maintain a clear distinction between virtual rupees and real-money purchases.
- Follow current Google Play and AdMob policies, consent and data disclosure requirements.

## 26. Testing and quality strategy

### 26.1 Domain engine tests

- Starting balance and ledger integrity.
- Movie creation and all crew cost calculations.
- Crew selection limits and availability filters.
- Classic scene rating parity against extracted legacy behaviour.
- Direct-mode score determinism and bounds.
- Reshoot cost escalation and best-take retention.
- Five-stage completion and wrap idempotency.
- Rating-to-verdict threshold tests.
- All ten verdict tiers and box-office buckets.
- Theatre allocation and extra-centre cost.
- Day progression, offline catch-up and force-out.
- Final collection credited exactly once.
- Crew re-pricing and P/L.
- Poster milestone generation state.
- Save migration, export/import and sync conflict handling.

### 26.2 Unity tests

- Every environment loads without missing assets.
- Every scene card resolves a valid environment and camera.
- Every required character role can be spawned.
- Animation clips exist and play.
- Camera switching works on all supported aspect ratios.
- Pause/resume and Android lifecycle work.
- Unity can be entered and exited repeatedly without leaks or stale state.
- Unity result callback is validated and accepted only once.
- Low-memory interruption returns to a safe native state.
- Low / Medium / High quality settings behave as expected.

### 26.3 Device matrix

Test on:
- low-end supported Android device;
- mid-range device;
- high-end device;
- different aspect ratios;
- 4 GB and 6 GB RAM classes where available;
- Android versions within the app's declared support range;
- devices with notch / punch-hole / gesture navigation.

### 26.4 Playtest metrics

Use opt-in, privacy-reviewed analytics only if approved. At minimum, during internal testing record:
- time to first movie;
- percentage completing each of five stages;
- Direct vs Classic vs Auto-Direct usage;
- average reshoots per stage;
- average time per shooting stage;
- Unity load failures / crash rate;
- frame-time and memory distribution;
- verdict and profit distribution by mode;
- environment selection frequency.

Do not collect personal data unnecessarily. A fully offline diagnostic log can be exported by the user for bug reports.

## 27. Development roadmap

### Phase 0 — Source parity and technical spike
- Extract every existing movie, crew, score, theatre and box-office rule from PHP.
- Build automated parity fixtures from known legacy inputs and outputs.
- Confirm Unity as a Library compatibility with the chosen Android toolchain.
- Build a tiny Kotlin screen that opens one Unity scene and returns to Kotlin.
- Test lifecycle, memory, app bundle size and device performance.
- Decide licensed / fictional character naming and likeness policy.

**Exit criteria:** one Unity scene opens and closes reliably on target Android devices; no custom backend is required.

### Phase 1 — One-scene vertical slice
- One low-poly environment.
- Hero and one supporting character.
- Four camera presets.
- Four to six animation clips.
- One scene card and one timing challenge.
- Kotlin-authoritative score and ledger.
- Print Take / Reshoot.
- Classic and Auto-Direct paths still work.

**Exit criteria:** a player can complete one scene, close/reopen the app and continue without duplicate charges or lost committed progress.

### Phase 2 — Five-stage shooting system
- Implement all five stage chapters.
- Add scene-card selection.
- Add scene result summary and best-take logic.
- Add initial genre tags and crew-fit calculation.
- Complete native shooting queue and wrap/reveal flow.

**Exit criteria:** one complete film can be shot in all modes.

### Phase 3 — Environment kit production
- Build the first 10 modular environment kits.
- Produce the initial 100+ preset catalogue through reusable variations.
- Add environment filters, recommendations and random location.
- Add environment content validation tools.

**Exit criteria:** every published environment preset loads, has valid tags and is usable by at least one scene card.

### Phase 4 — Full tycoon parity
- Complete film creation, talent catalogues, stats, news, theatres, posters, rewards and profile.
- Implement release planner and box-office simulation.
- Validate all verdict tiers and collection formulas.
- Implement backup/export/import and optional Play Games sync.

**Exit criteria:** all retained legacy features pass the parity checklist.

### Phase 5 — Polish and Android optimisation
- Tune Direct mode against Classic mode.
- Improve camera transitions, animation timing and take feedback.
- Profile all environment kits.
- Test memory, battery, lifecycle and device compatibility.
- Accessibility, language and audio pass.

### Phase 6 — Release
- Internal test → closed test → staged production.
- Validate app signing, target API, data safety, privacy policy, asset licenses and ad disclosures.
- Monitor crash-free sessions and player feedback.
- Ship environment and scene content expansions in app updates.

## 28. Project folder structure

Suggested repository layout:

```text
HitandFut/
├── android-app/
│   ├── app/
│   ├── core/
│   │   ├── domain/
│   │   ├── economy/
│   │   ├── movie/
│   │   ├── shooting/
│   │   ├── boxoffice/
│   │   └── persistence/
│   ├── feature/
│   │   ├── home/
│   │   ├── studio/
│   │   ├── talent/
│   │   ├── stats/
│   │   ├── news/
│   │   ├── release/
│   │   └── settings/
│   └── unity-bridge/
├── unity-project/
│   ├── Assets/
│   │   ├── Scenes/
│   │   │   └── ShootingBootstrap.unity
│   │   ├── Scripts/
│   │   │   ├── Bootstrap/
│   │   │   ├── Bridge/
│   │   │   ├── Camera/
│   │   │   ├── Characters/
│   │   │   ├── Animation/
│   │   │   ├── Environments/
│   │   │   ├── SceneRuntime/
│   │   │   └── UI/
│   │   ├── EnvironmentKits/
│   │   ├── Characters/
│   │   ├── Animations/
│   │   ├── Props/
│   │   ├── Materials/
│   │   ├── LightingPresets/
│   │   ├── SceneCards/
│   │   └── AddressableAssetsData/
│   └── ProjectSettings/
├── content/
│   ├── genres/
│   ├── environments/
│   ├── scenes/
│   ├── crew/
│   ├── localization/
│   └── posters/
├── tools/
│   ├── legacy-parity-extractor/
│   ├── content-validator/
│   └── economy-simulator/
└── docs/
    ├── Android-App-Design.md
    ├── Unity-Content-Pipeline.md
    └── Legacy-Parity-Checklist.md
```

## 29. Proposed Unity runtime components

| Component | Responsibility |
|---|---|
| `ShootingBootstrap` | Receives launch request and initializes the Unity shooting session |
| `AndroidBridge` | Sends and receives versioned messages |
| `ShootingSessionController` | Owns the active presentation session |
| `EnvironmentLoader` | Loads and unloads environment prefabs |
| `EnvironmentVariantController` | Applies time, weather, lighting and dressing variants |
| `SceneCardLoader` | Resolves scene data and required assets |
| `CharacterSpawner` | Spawns selected cast characters into role markers |
| `CharacterAppearanceController` | Applies costume and appearance presets |
| `AnimationSequencePlayer` | Plays authored animation timelines |
| `CameraDirector` | Controls camera presets and transitions |
| `ActionTimingController` | Displays timing interaction and returns normalized accuracy |
| `ShootingHUDController` | Shows camera/action/pause controls |
| `TakePresentationController` | Displays end-of-take presentation |
| `PerformanceQualityController` | Applies graphics settings and device quality tier |
| `ShootingCleanupController` | Releases assets and returns control to Android |

Kotlin-side components:
- `MovieRepository`
- `ShootingRepository`
- `ShootingSessionUseCase`
- `SceneScoringEngine`
- `ReshootCostPolicy`
- `WalletRepository`
- `LedgerRepository`
- `BoxOfficeSimulationEngine`
- `SaveSyncCoordinator`
- `UnitySessionLauncher`
- `UnityMessageValidator`

## 30. Risks and mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| Unity integration increases app size | Larger download / install friction | Unity only for shooting; shared kits; asset packs; profile size early |
| Unity lifecycle instability | Lost sessions / crashes | Single entry scene, bridge protocol, lifecycle tests, Kotlin-owned save state |
| 100+ environments become expensive | Asset production burden | Modular kits and data-driven variants |
| Too many visible characters | Poor mobile performance | Character caps, simplified crowds, LODs |
| Direct mode changes game economy | Easier/harder progression | Calibrate against Classic with simulation and playtests |
| Camera changes interrupt action | Poor pacing | Short transitions and fixed camera anchors |
| Real-person likeness rights | Legal / store risk | Fictional or licensed characters and assets |
| Save tampering | Leaderboard integrity | Treat local play as casual; validate submitted records where applicable |
| Cloud sync conflicts | Lost progress | Revisioned snapshots and recoverable backups |
| Incomplete legacy formulas | Incorrect verdict / revenue | Mechanical extraction and parity tests before porting |
| Ads disrupt shooting | Poor user experience | Never interrupt an active scene or timing challenge |

## 31. Decisions and assumptions register

| Topic | Current design position | Status |
|---|---|---|
| Main Android UI | Native Kotlin | Recommended architecture |
| 3D shooting | Unity embedded for shooting only | Proposed |
| Visual style | Simple low-poly / cartoon 3D | Owner direction |
| Camera | Cinematic preset switching | Owner direction |
| Manual movement | No joystick / no free movement | Current design constraint |
| Environment target | 100+ presets, 12 genres in this plan | Proposed content target |
| Initial camera set | Wide, Medium, Close-up, Low Angle | Proposed MVP |
| Shooting stages | Existing five stages | Existing |
| Shooting modes | Classic, Direct, Auto-Direct | Proposed; Classic retained |
| Scoring authority | Kotlin | Architecture requirement |
| Backend | No custom game backend | Existing hard constraint |
| Save source of truth | Room / SQLite | Existing design |
| Cross-device save | Optional Google Play Games Saved Games | Existing design |
| Monetisation | Not fixed by this design | Open |
| Real actor likenesses | Require rights; fictional/licensed default | Required compliance approach |
| Unity engine version | Select after compatibility spike | Open implementation detail |
| Final performance budgets | Set after device profiling | Open implementation detail |

## 32. Definition of Done

The merged Android + Unity design is considered implemented when:

- [ ] All existing core producer features are present.
- [ ] All seven crew roles can be selected and managed.
- [ ] All five shooting stages work.
- [ ] Classic mode preserves verified legacy scoring behaviour.
- [ ] Direct mode supports camera switching and timing input.
- [ ] Auto-Direct works without entering interactive timing.
- [ ] Kotlin validates all Unity callbacks and owns scoring and money.
- [ ] Reshoots preserve best-take logic and charge exactly once.
- [ ] At least 100 environment presets are catalogued and validated.
- [ ] Every environment has genre/stage/scene tags and valid assets.
- [ ] Release, theatres, box-office run, force-out and collection work offline.
- [ ] Posters, news, statistics, rewards and talent profiles work.
- [ ] Save/restore, export/import and optional cloud sync work.
- [ ] Unity entry/exit, pause/resume and low-memory behaviour pass device tests.
- [ ] App performance and install size meet owner-approved targets.
- [ ] All included assets, audio, names and likenesses have appropriate usage rights.

---

## Appendix D — Recommended first playable prototype

Do not build all 120 environments before proving the shooting loop. The first prototype should contain:

- One genre: Action.
- One environment: Industrial Warehouse.
- Two characters: Hero and Villain.
- One scene: Interval confrontation.
- Four camera presets: Wide, Medium, Close-up, Low Angle.
- Six animations: Idle, Walk-in, Talk, Threaten, Punch/Block (stylised), Reaction.
- One timing challenge.
- One result panel with score breakdown.
- Print Take and Reshoot.
- Kotlin wallet and ledger integration.
- Classic and Auto-Direct fallback.
- Android pause/resume and Unity re-entry test.

After this vertical slice is stable, reuse the same runtime to add the remaining scene cards and environment kits. This avoids creating 100 disconnected Unity scenes and keeps the content pipeline maintainable.

## Appendix E — Owner approval items before full production

1. Confirm Unity is used only for the shooting experience while the rest of the app remains native Android.
2. Confirm whether all 100+ environment presets should be unlocked from the start or unlocked progressively.
3. Confirm whether Direct the Scene is the default mode or an optional mode alongside Classic.
4. Approve fictional/licensed character identity strategy.
5. Approve monetisation rules separately from the core design.
6. Approve final Unity version and minimum Android device/performance target after the technical spike.

*End of merged Unity design edition.*
