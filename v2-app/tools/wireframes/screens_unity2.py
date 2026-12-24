from lib import *
from reg import reg


def scene(inner):
    return svg(VIG + defs() + inner)


# ------------------------------------------------------------------ U15 Editing - Cut
reels = ''
spec = [('INTRO', 80, '#4b8bd6', 'Balanced'), ('1ST HALF', 150, '#d65b8b', 'Tight'), ('INTERVAL', 110, '#a78bfa', 'Balanced'), ('2ND HALF', 140, '#ef5350', 'Indulgent'), ('CLIMAX', 130, '#f6b93b', 'Balanced')]
x = 90
for n, w, c, p in spec:
    reels += rect(x, 238, w - 4, 44, c, '#fff', 1, 5, .85) + txt(x + w / 2 - 2, 256, n, 9, '#fff', 'middle', 700) + txt(x + w / 2 - 2, 272, p, 9, '#fff', 'middle') + rect(x + w - 8, 234, 6, 52, '#fff', rx=2)
    x += w
b = scene(rect(0, 0, 800, 360, '#141922') + rect(0, 0, 800, 200, 'url(#gWall)') + monitor(40, 50, 120, 80, '#0f2230') + monitor(180, 50, 120, 80, '#0f2230') + rect(320, 40, 280, 160, '#0a0d12', '#aab', 2, 4) +
          person(420, 150, .9, '#f6b93b', 'fight') + person(470, 148, .9, '#ef5350', 'fight') + rect(0, 210, 800, 150, '#10141b') + line(90, 226, 700, 226, '#556', 1) + reels)
b += hud('Editing Room · Cut')
b += at(615, 44, '<div class="card" style="width:178px"><h4>RUNTIME</h4><b class="gold" style="font-size:16px">2 h 18 m</b><br><span class="mut">sweet spot 2 h 10 – 2 h 25</span>' + meter(72) + '<h4 style="margin-top:4px">CUT QUALITY</h4><b>0.74</b> ' + meter(74, 'g') + '</div>')
b += at(615, 170, '<div class="card" style="width:178px"><span class="mut">Pace (selected reel)</span><br>' + tags(['Tight', 'Balanced', 'Indulgent'], ('Balanced',)) + '</div>')
b += at(8, 320, '<span class="pill">Editor: M. Prasad ★★★☆ (+0.04 to cut)</span>') + at(620, 318, '<span class="btn">Sound Booth ›</span>')
b += co(1, 90, 214) + co(2, 696, 232) + co(3, 610, 42) + co(4, 610, 168) + co(5, 316, 36) + co(6, 4, 316)
reg('U15', 'Editing Room — Cut', 'U', 'Editing Room', 'D · Post-production',
    'Players "enter the editing room" (3D walk-in) and assemble the final cut from the best takes of the five stages.',
    ['Timeline of five reels sized by runtime; each reel shows its best-take colour', 'Trim handles: drag to hit the target runtime (mini-game, 2–3 drags)', 'Runtime meter vs sweet spot + cut-quality score C (0–1)', 'Pace preset per reel (Tight / Balanced / Indulgent: runtime vs impact trade-off)', 'Preview monitor with the real printed takes playing back', 'Editor crew member contributes a small bonus to C'],
    [(90, 214), (696, 232), (610, 42), (610, 168), (316, 36), (4, 316)],
    'Writes: PostProduction.cut(C, runtime, paces). Reads: SceneTake best, editor CrewState.', '≈ 1 game day', 'U16 Sound Booth', b)

# ------------------------------------------------------------------ U16 Sound booth
faders = ''.join(rect(330 + i * 28, 224, 12, 60, '#222', '#aab', 1, 3) + rect(327 + i * 28, 240 - (i % 4) * 9, 18, 8, '#f6b93b', rx=2) for i in range(12))
lanes = ''
for i, (n, c, t) in enumerate([('Intro', '#4b8bd6', 'Dawn Theme'), ('1st half', '#d65b8b', 'Love Waltz'), ('Interval', '#a78bfa', 'Tension Drums'), ('2nd half', '#ef5350', 'Rage Beat'), ('Climax', '#f6b93b', 'Victory Anthem'), ('Title song', '#2dd4bf', 'Nela Raju Title')]):
    lanes += txt(190, 66 + i * 24, n, 9, '#93a1b3', 'end') + rect(196, 54 + i * 24, 170 + (i * 13) % 60, 18, c, rx=4, op=.8) + txt(204, 66 + i * 24, t, 9, '#111', 'start', 700)
b = scene(rect(0, 0, 800, 360, '#121722') + rect(310, 214, 360, 90, '#1b2230', '#556', 2, 6) + faders + lanes + circ(700, 150, 34, '#e8c9a6', op=.9) + poly('668,200 732,200 722,170 678,170', '#4b6a9b'))
b += hud('Editing Room · Sound Booth')
b += at(8, 40, '<div class="card" style="width:128px"><h4>BGM LIBRARY</h4>' + tags(['Emotional', 'Mass', 'Romantic', 'Suspense', 'Folk', 'Sad'], ('Mass',)) + '<div style="margin-top:4px">▶ Victory Anthem<br>▶ Hero Rise<br>▶ Thunder March</div></div>')
b += at(560, 40, '<div class="card" style="width:232px"><h4>MUSIC FIT</h4><b class="gold">0.68</b> ' + meter(68, 'v') + '<span class="mut">Mood match 0.7 · Director skill 0.6 · Genre 0.7</span><br><span class="mut">Music director:</span> Ravi Teja M. ★★★★</div>')
b += at(8, 300, '<span class="btn g">▶ Preview mix</span>') + at(620, 318, '<span class="btn">VFX Bay ›</span>')
b += co(1, 4, 38) + co(2, 190, 38) + co(3, 306, 210) + co(4, 556, 38) + co(5, 4, 296)
reg('U16', 'Editing Room — Sound Booth (BGM & Music)', 'U', 'Editing Room', 'D · Post-production',
    'BGM/music selection: one track per stage plus a title song. Mood match against the stage card and the music director\'s skill produce the Music Fit.',
    ['Mood filter and track list with preview playback', 'Six lanes (5 stages + title song); drag a track onto a lane', 'Mixing console (levels per lane, dialogue duck); cosmetic but audible', 'Music Fit score M (0–1): mood vs scene mood, director rating, genre fit', 'Preview full mix against the cut'],
    [(4, 38), (190, 38), (306, 210), (556, 38), (4, 296)],
    'Writes: PostProduction.sound(M, trackIds[6], levels). Reads: music catalogue, music director CrewState. Tracks must be licensed/original.', '≈ 1 game day', 'U17 VFX Bay', b)

# ------------------------------------------------------------------ U17 VFX bay
sparks = ''.join(line(430 + i * 7, 150, 430 + i * 12 - 30, 80 + (i * 17) % 60, '#ffd166', 1.5, '', .8) for i in range(14)) + ''.join(line(520 + i * 5, 60, 516 + i * 5, 90, '#9bd', 1, '', .6) for i in range(16))
b = scene(rect(0, 0, 800, 360, '#121722') + rect(250, 40, 290, 160, '#0a0d12', '#aab', 2, 4) + sparks + person(380, 180, 1.0, '#f6b93b', 'fight') + person(440, 176, 1.0, '#ef5350', 'fight'))
b += hud('Editing Room · VFX Bay')
packs = [('Rain & Fog', 'Basic', '₹ 5 L'), ('Impact Sparks', 'Basic', '₹ 8 L'), ('Slow-mo + Lens flare', 'Pro', '₹ 20 L'), ('Magic Orbs', 'Pro', '₹ 18 L'), ('Hologram UI', 'Pro', '₹ 22 L'), ('Explosion Pack', 'Premium', '₹ 45 L')]
grid = ''.join(f'<div class="card" style="width:112px;margin:0 4px 4px 0;display:inline-block;{"border-color:#f6b93b" if i in (1, 2) else ""}"><b>{n}</b><br><span class="mut">{t}</span> · <span class="gold">{c}</span></div>' for i, (n, t, c) in enumerate(packs))
b += at(8, 40, '<div style="width:236px"><div class="card" style="margin-bottom:4px"><h4>VFX PACKS</h4></div>' + grid + '</div>')
b += at(555, 40, '<div class="card" style="width:238px"><h4>ASSIGN TO STAGES</h4>Intro — none<br>1st half — none<br>Interval — Impact Sparks<br>2nd half — none<br>Climax — Slow-mo + Lens flare<hr style="border:0;border-top:1px solid #345;margin:4px 0"><b>VFX Fit 0.61</b> ' + meter(61, 'v') + '<span class="mut">Cost ₹ 28 L of reserve ₹ 60 L</span></div>')
b += at(620, 318, '<span class="btn">Screening ›</span>')
b += co(1, 4, 38) + co(2, 246, 36) + co(3, 548, 38) + co(4, 614, 314)
reg('U17', 'Editing Room — VFX Bay', 'U', 'Editing Room', 'D · Post-production',
    'VFX purchase and assignment: weather, impact, slow-mo, sci-fi/fantasy packs, with a live preview on the real take.',
    ['Pack grid with tier (Basic/Pro/Premium) and price; higher tiers unlock with studio level and the VFX Unit upgrade', 'Live preview of the pack on the chosen stage clip', 'Assignment per stage; Climax weighs most; budget meter vs reserve', 'Forward to screening'],
    [(4, 38), (246, 36), (548, 38), (614, 314)],
    'Writes: PostProduction.vfx(V, packs per stage), ledger VFX −cost. Particle caps by quality tier.', '≈ 1 game day', 'U18 Screening', b)

# ------------------------------------------------------------------ U18 Screening & final cut lock
aud = ''.join(circ(150 + c * 30, 190 + r * 36, 10, '#2a3042') + poly(f'{138+c*30},{204+r*36} {162+c*30},{204+r*36} {160+c*30},{192+r*36} {140+c*30},{192+r*36}', '#2a3042') for r in range(3) for c in range(11))
b = scene(rect(0, 0, 800, 360, '#0d1018') + rect(140, 36, 340, 120, '#0a0d12', '#aab', 2, 3) + person(260, 140, .8, '#f6b93b', 'fight') + person(320, 138, .8, '#ef5350', 'fight') + aud)
b += hud('Editing Room · Screening')
b += at(500, 40, '<div class="card" style="width:292px"><h4>AUDIENCE REACTION (live)</h4>' + linechart(270, 60, [.3, .4, .35, .5, .45, .6, .8, .7, .85, .9], '#4ade80') +
        '<div class="mut">Boring dip at 52 min · big spike at the interval twist</div></div>')
b += at(500, 150, '<div class="card" style="width:292px"><h4>FINAL CUT</h4>Cut C 0.74 · Music M 0.68 · VFX V 0.61<br>E = 0.5C + 0.3M + 0.2V = <b>0.70</b> → polish <b class="grn">+0.11 ★</b><br>Projected band: <b class="gold">HIT ↔ SUPER HIT</b> (±1 tier)</div>')
b += at(500, 250, '<span class="btn big">🔒 Lock Final Cut</span>') + at(500, 300, '<span class="mut">Locking runs the shoot-out once; cannot be undone.</span>')
b += co(1, 494, 38) + co(2, 494, 148) + co(3, 494, 248) + co(4, 140, 240)
reg('U18', 'Editing Room — Screening & Final Cut Lock', 'U', 'Editing Room · Screening', 'D · Post-production',
    'Test screening with a live audience reaction graph; combines Cut/Music/VFX into the post-production modifier and locks the cut. Replaces the legacy "shoot-out" trigger.',
    ['Audience reaction curve (Audience Test, G3) shows where to improve before locking', 'Component recap and the polish modifier P = −0.10 + 0.30·E applied to the 0–5 rating; projected verdict band (±1 tier)', 'Lock Final Cut: idempotent `finalizeShoot()` (verdict, crew re-pricing, box-office model, release plan)', 'Audience silhouettes react (laugh/cheer) in 3D'],
    [(494, 38), (494, 148), (494, 248), (140, 240)],
    'Writes: PostProduction.locked, Movie.rateAvgFinal; runs engine finalizeShoot() once (guarded by state).', '≈ 1 game day', 'U19 Verdict Reveal', b)

# ------------------------------------------------------------------ U19 Verdict reveal
b = scene(rect(0, 0, 800, 360, '#1a0f12') + poly('0,0 250,0 150,360 0,360', '#7a1620') + poly('800,0 550,0 650,360 800,360', '#7a1620') + spot(400, 170, 260, 150) +
          txt(400, 120, '★ ★ ★ ★ ☆', 34, '#f6b93b', 'middle', 800) + txt(400, 150, '3.82', 16, '#fff', 'middle', 700) +
          '<g transform="rotate(-8 400 215)">' + rect(300, 175, 200, 56, 'none', '#ef5350', 4, 6) + txt(400, 214, 'HIT', 38, '#ef5350', 'middle', 900) + '</g>')
b += hud('Verdict Reveal', back=False)
b += at(10, 56, '<div class="card" style="width:210px"><h4>OPENING</h4>Releasing in <b>212 centres</b> (₹3.4 Cr spend)</div>')
b += at(582, 56, '<div class="card" style="width:210px"><h4>CREW VALUE</h4>Director · Hero · Heroine<br><b class="grn">▲ +3.5 each</b> <span class="mut">(re-priced)</span></div>')
b += at(300, 300, '<span class="btn">Marketing Room ›</span> <span class="btn g">Film report (Android)</span>')
b += co(1, 396, 86) + co(2, 304, 168) + co(3, 4, 54) + co(4, 576, 54) + co(5, 294, 296)
reg('U19', 'Verdict Reveal (Wrap & Reveal)', 'U', 'Premiere Hall (curtain)', 'D · Post-production',
    'The dramatic reveal after Final Cut Lock: star count, stamped verdict, opening centres and crew re-pricing. Skippable, ≤ 3 s of reveal.',
    ['Animated star fill to the final 0–5 rating (legacy rateavg + polish)', 'Verdict stamp (10 tiers, DISASTER … INDUSTRY HIT) with haptics', 'Opening centres from the actual-spend bracket (legacy table)', 'Crew value deltas (point table from legacy; fixes configurable)', 'Forward to promotions, or open the film report natively'],
    [(396, 86), (304, 168), (4, 54), (576, 54), (294, 296)],
    'Displays engine output; reads Movie.result, rel_cent, crew deltas. News item "Shooting completed" generated.', '0 days', 'U20 Marketing Room · N04 Film Report', b)

# ------------------------------------------------------------------ U20 Marketing room
b = scene(rect(0, 0, 800, 360, '#141922') + rect(0, 0, 800, 215, 'url(#gWall)') + rect(0, 215, 800, 145, 'url(#gFloor)') +
          rect(30, 110, 170, 100, '#1b2230', '#aab', 2, 4) + rect(40, 120, 150, 70, '#0f2230') + txt(115, 160, 'trailer.mp4', 11, '#2dd4bf', 'middle') + txt(115, 230, 'WEB', 11, '#f6b93b', 'middle', 700) +
          rect(290, 90, 200, 120, '#111', '#aab', 3, 6) + rect(300, 100, 180, 100, '#10303b') + txt(390, 155, 'PRIME TIME', 12, '#fff', 'middle', 700) + txt(390, 230, 'TV', 11, '#f6b93b', 'middle', 700) +
          rect(540, 70, 130, 140, '#1b2230', '#aab', 2) + ''.join(poster_thumb(1, 1) for _ in range(0)) + rect(550, 80, 50, 70, '#7c2d12') + rect(610, 80, 50, 70, '#1d4ed8') + rect(550, 156, 110, 44, '#065f46') + txt(605, 230, 'POSTERS', 11, '#f6b93b', 'middle', 700) +
          person(420, 320, 1.5, '#f6b93b', 'walk'))
b += hud('Marketing Room · Veera Simha')
b += at(8, 40, '<span class="pill gold">Release Fri Mar 28 · T−20 days</span>')
b += at(690, 52, '<div class="card" style="width:100px;text-align:center"><h4>BUZZ</h4><div style="height:130px;width:22px;margin:0 auto;border:1px solid #889;border-radius:11px;position:relative;background:rgba(255,255,255,.08)"><div style="position:absolute;bottom:0;left:0;right:0;height:46%;background:linear-gradient(#f6b93b,#ef5350);border-radius:11px"></div></div><b class="gold">46</b>/100</div>')
b += at(8, 300, '<span class="pill">Slots 1/3 busy</span> <span class="pill">Reserve left ₹ 0.32 Cr</span>')
b += at(580, 318, '<span class="btn">Premiere Hall ›</span>')
b += co(1, 24, 104) + co(2, 286, 84) + co(3, 536, 66) + co(4, 686, 48) + co(5, 4, 38) + co(6, 4, 296)
reg('U20', 'Marketing Room (Promotion Hub)', 'U', 'Marketing Room', 'E · Market & release',
    'Hub for the three promotion channels (Web, TV, Posters) with the Buzz thermometer and release countdown.',
    ['Web station (laptop): trailer and social campaigns', 'TV station: spots, interviews, song promos', 'Poster wall: poster composer + city hoardings', 'Buzz thermometer (0–100) with predicted effect on opening', 'Countdown to the scheduled release date (game calendar)', 'Campaign slots and the reserve still available'],
    [(24, 104), (286, 84), (536, 66), (686, 48), (4, 38), (4, 296)],
    'Reads: PromoCampaign[], Buzz, reserve. Writes: none (stations write).', 'Campaigns run in game days; hub = 0', 'U21 · U22 · U23 → U24', b)

# ------------------------------------------------------------------ U21 Promo web
b = scene(rect(0, 0, 800, 360, '#0c1118') + rect(60, 36, 480, 270, '#0b0f14', '#aab', 3, 10) + rect(70, 46, 460, 250, '#122033'))
b += hud('Promotions · Web')
b += at(80, 54, '<div class="card" style="width:440px"><h4>TRAILER BUILDER — pick 3 shots from your best takes</h4><div class="row">' +
        ''.join(f'<div style="width:100px;height:56px;border:2px solid {"#f6b93b" if i < 3 else "#556"};border-radius:6px;background:#1b2230;text-align:center;padding-top:20px">{n}</div>' for i, n in enumerate(['Intro 7.8', 'Interval 8.2', 'Climax —', 'Half 6.9']))
        + '</div><div class="mut" style="margin-top:3px">Trailer quality = avg of chosen stage ratings (7.9) → <b class="grn">viral chance 38 %</b></div></div>')
b += at(80, 168, '<div class="card" style="width:440px"><h4>PLATFORMS</h4>' + tags(['Teaser video', 'Social posts', 'Influencers', 'Fan clubs'], ('Teaser video', 'Social posts')) + '<br>Duration <b>5 days</b> · Cost <b class="gold">₹ 12 L</b> (0.3 % budget)<br>Buzz <b class="grn">+14 (up to +25 if viral)</b></div>')
b += at(560, 40, '<div class="card" style="width:232px"><h4>CAMPAIGN SLOT</h4>Slot 2 of 3 · Lv 1 channel<br><span class="mut">Web is cheap, wide and slow: best early.</span></div>')
b += at(560, 280, '<span class="btn big">Launch campaign</span>')
b += co(1, 74, 50) + co(2, 74, 164) + co(3, 554, 38) + co(4, 554, 278)
reg('U21', 'Promotions — Web Campaign', 'U', 'Marketing Room · Web station', 'E · Market & release',
    'Web/social promotion: build a trailer from the film\'s own best takes, choose platforms, launch a timed campaign.',
    ['Trailer builder: pick three shots (uses real stage ratings); quality decides viral chance', 'Platform tags, duration (days), cost (% of budget), expected Buzz', 'Campaign slot and channel level', 'Launch: debits ledger PROMO and starts a campaign that runs in game days (also offline)'],
    [(74, 50), (74, 164), (554, 38), (554, 278)],
    'Writes: PromoCampaign(channel=WEB, startDay, endDay, buzzPlanned), ledger PROMO.', 'Campaign 3–7 game days (3–7 real minutes), no player waiting required', 'U20', b)

# ------------------------------------------------------------------ U22 Promo TV
grid = '<table style="font-size:10px;border-collapse:collapse"><tr><th></th>' + ''.join(f'<th style="padding:2px 7px">{d}</th>' for d in ['Mon', 'Tue', 'Wed', 'Thu', 'Fri']) + '</tr>'
for r, row in enumerate(['Morning', 'Prime', 'Late']):
    grid += f'<tr><td class="mut" style="padding:2px 6px">{row}</td>' + ''.join(f'<td style="border:1px solid #345;padding:3px 6px;text-align:center;{"background:#f6b93b;color:#111;font-weight:700" if (r, c) in ((1, 1), (1, 3)) else ""}">{"₹%dL" % (6 + r * 8)}</td>' for c in range(5)) + '</tr>'
grid += '</table>'
b = scene(rect(0, 0, 800, 360, '#101722') + rect(40, 30, 440, 290, '#0b0f14', '#aab', 4, 12) + rect(52, 42, 416, 266, '#10303b') + person(120, 300, 1.4, '#d65b8b', 'sit') + person(240, 300, 1.4, '#4b8bd6', 'sit'))
b += hud('Promotions · TV')
b += at(60, 54, '<div class="card" style="width:396px"><h4>BOOK SLOTS (this week)</h4>' + grid + '<div class="mut" style="margin-top:2px">Prime-time slots reach 3× audience</div></div>')
b += at(60, 190, '<div class="card" style="width:396px"><h4>CONTENT</h4>' + tags(['Ad spot', 'Cast interview', 'Song promo', 'Making-of'], ('Cast interview', 'Song promo')) + '<br><span class="mut">Interview uses hired cast; song promo uses Music Fit M (0.68).</span></div>')
b += at(500, 40, '<div class="card" style="width:292px"><h4>REACH & COST</h4>2 prime slots · 2 content types<br>Cost <b class="gold">₹ 38 L</b> (1 % budget) · Buzz <b class="grn">+22</b><br>Synergy bonus with Web: <b class="grn">+10 %</b><br>Unlocks at Lv 3</div>')
b += at(500, 280, '<span class="btn big">Book campaign</span>')
b += co(1, 54, 38) + co(2, 54, 186) + co(3, 494, 38) + co(4, 494, 278)
reg('U22', 'Promotions — TV Campaign', 'U', 'Marketing Room · TV station', 'E · Market & release',
    'TV promotion in a 3D studio: book weekly time slots and content (ads, interviews, song promos). Biggest Buzz, highest cost.',
    ['Slot grid (time-of-day × weekday in the game calendar); prime time reaches more', 'Content picks reuse game data (cast, song, making-of)', 'Reach/cost/Buzz preview with channel synergy', 'Book: ledger PROMO + timed campaign'],
    [(54, 38), (54, 186), (494, 38), (494, 278)],
    'Writes: PromoCampaign(channel=TV, slots[]), ledger PROMO.', 'Campaign 5–10 game days', 'U20', b)

# ------------------------------------------------------------------ U23 Posters
b = scene(rect(0, 0, 800, 360, '#141922') + '<g transform="translate(300,36)">' + '</g>')
b += hud('Promotions · Posters')
b += at(14, 40, '<div class="card" style="width:96px"><h4>LAYOUTS</h4>' + poster_thumb(70, 105, 'NELA RAJU', '#7c2d12', '#f59e0b') + '<div class="mut">Random look ↻</div></div>')
b += at(124, 40, '<div style="border:2px solid #f6b93b;border-radius:6px;background:#10151c;padding:3px">' + poster_thumb(190, 285, 'NELA RAJU', '#1e3a8a', '#38bdf8', 'HIT') + '</div>')
b += at(332, 40, '<div class="card" style="width:210px"><h4>TEXT & LANGUAGE</h4>' + tags(['English', 'Telugu', 'Hindi'], ('Telugu',)) + '<br>Banner · Cast · Director · Crew lines auto-filled<br><span class="mut">Milestone variants (25–175 d) unlock during the run.</span></div>')
b += at(332, 150, '<div class="card" style="width:210px"><h4>BEST ACTOR CUT-OUTS</h4>Hero · Heroine · Villain (generic silhouette if none)</div>')
b += at(556, 40, '<div class="card" style="width:236px"><h4>CITY HOARDINGS</h4>Hyderabad ▮▮▮▮<br>Vijayawada ▮▮▮<br>Vizag ▮▮▮<br>Guntur ▮▮<br>+14 cities<br><span class="mut">1 hoarding = ₹ 1.5 L · coverage 11 / 18 cities</span></div>')
b += at(556, 188, '<div class="card" style="width:236px"><h4>EFFECT</h4>Cost <b class="gold">₹ 24 L</b> · Buzz <b class="grn">+15</b> · lasts to release + 7 d</div>')
b += at(556, 280, '<span class="btn big">Print & post</span>')
b += co(1, 8, 38) + co(2, 118, 38) + co(3, 326, 38) + co(4, 550, 38) + co(5, 550, 278)
reg('U23', 'Promotions — Posters & Hoardings', 'U', 'Marketing Room · Poster wall', 'E · Market & release',
    'Poster studio and city hoardings. The poster is composed in Unity (RenderTexture → PNG) with the legacy randomised look; hoardings are the promotion effect.',
    ['Three randomised layouts (background, fonts, cut-outs as in legacy poster-v2)', 'Main poster preview (1000×1500 export, share/save)', 'Language and text blocks (legacy fields)', 'City hoardings coverage using the 18 large-theatre cities', 'Print & post: ledger PROMO, saves PosterAsset(main)'],
    [(8, 38), (118, 38), (326, 38), (550, 38), (550, 278)],
    'Writes: PosterAsset(main, layoutSeed), PromoCampaign(channel=POSTER), ledger PROMO. Gallery is native (N12).', 'Hoardings run until release + 7 days', 'U20 → U24', b)

# ------------------------------------------------------------------ U24 Premiere Hall / Release planner
cal = '<table style="font-size:9px;border-collapse:collapse;text-align:center"><tr>' + ''.join(f'<th class="mut" style="padding:2px 5px">{d}</th>' for d in 'MTWTFSS') + '</tr>'
n = 1
for r in range(4):
    cal += '<tr>'
    for c in range(7):
        st = ''
        if n == 28:
            st = 'background:#f6b93b;color:#111;font-weight:800'
        elif n in (14, 15, 16):
            st = 'background:#7c3aed'
        elif n in (21,):
            st = 'background:#ef4444'
        cal += f'<td style="padding:3px 5px;border:1px solid #2c3644;{st}">{n}</td>'
        n += 1
    cal += '</tr>'
cal += '</table>'
b = scene(rect(0, 0, 800, 360, '#141922') + rect(0, 0, 800, 200, 'url(#gWall)') + rect(0, 200, 800, 160, 'url(#gFloor)'))
b += hud('Premiere Hall · Release Planner')
b += at(8, 40, '<div class="card" style="width:262px"><h4>RELEASE DATE · March, Year 1</h4>' + cal + '<div style="margin-top:3px"><span class="tag" style="background:#7c3aed">Festival (+10 % opening)</span><span class="tag" style="background:#ef4444">Rival clash</span><span class="tag on">Your slot</span></div></div>')
b += at(284, 40, '<div class="card" style="width:262px"><h4>CENTRES</h4>Base (from spend) <b>240</b><br>Buzz 46 bonus <b class="grn">+17 (+7 %)</b><br>Add / pull-out: <b>+10</b> ' + meter(52, 'g') + '<span class="mut">−500 … +1500 · ₹ 4 L each (pull-out refunds ≤ 50 %)</span><br>Total <b>267</b> · Cost <b class="gold">₹ 0.4 Cr</b><br>Wallet after ₹ 12.0 Cr</div>')
b += at(284, 190, '<div class="card" style="width:262px"><h4>PROJECTION</h4>Verdict HIT · Max run ≈ 120–175 days<br>Run ends ≈ Day 305 (≈ 2 h 50 m real)</div>')
b += at(560, 40, '<div class="card" style="width:232px"><h4>DISTRIBUTORS <span class="mut">(Lv 10)</span></h4>Sell territories for upfront cash — <i>locked</i></div>')
b += at(560, 240, '<div class="col"><span class="btn">Schedule · Fri Mar 28</span><span class="btn g">Release now (no festival)</span></div>')
b += co(1, 2, 38) + co(2, 278, 38) + co(3, 278, 188) + co(4, 554, 38) + co(5, 554, 238)
reg('U24', 'Premiere Hall — Release Planner', 'U', 'Premiere Hall', 'E · Market & release',
    'Chooses the release date from the game calendar and the number of centres; merges legacy "release / add centres" with release slots (G6).',
    ['Calendar wall: festivals (opening boost), AI rival releases (clash penalty), your selected day', 'Centre planner: base from spend bracket + Buzz bonus + manual add/pull-out; cost and wallet-after', 'Projection: expected verdict, run length in game days and real time', 'Distributors placeholder (legacy tab) unlocks as a real mechanic at Lv 10 (G10)', 'Schedule (date in future) or Release now'],
    [(2, 38), (278, 38), (278, 188), (554, 38), (554, 238)],
    'Writes: ReleasePlan(plannedDay, centres, extra), ledger CENTRES −cost; state SCHEDULED.', 'Scheduling lead time 0–28 game days', 'U25 Premiere Night on the release day', b)

# ------------------------------------------------------------------ U25 Premiere night
b = scene(rect(0, 0, 800, 360, '#06080d') + rect(200, 10, 400, 60, '#1a1f2b', '#f6b93b', 3, 6) + ''.join(circ(210 + i * 20, 14, 3, '#fff6c8') for i in range(20)) + txt(400, 50, 'VEERA SIMHA · TODAY', 22, '#f6b93b', 'middle', 800) +
          poly('330,90 470,90 690,360 110,360', '#8b1a1a') + line(330, 90, 110, 360, '#f6b93b', 3) + line(470, 90, 690, 360, '#f6b93b', 3) +
          ''.join(circ(60 + i * 28, 290 + (i % 3) * 14, 9, '#222') for i in range(5)) + ''.join(circ(600 + i * 28, 290 + (i % 3) * 14, 9, '#222') for i in range(5)) +
          ''.join(f'<path d="M{x},{y} l4,10 l10,2 l-8,6 l2,10 l-8,-6 l-8,6 l2,-10 l-8,-6 l10,-2 z" fill="#fff" opacity=".8"/>' for x, y in [(90, 250), (700, 240), (140, 300), (650, 300)]) +
          person(400, 150, .7, '#f6b93b', 'walk') + person(370, 210, 1.1, '#4b8bd6', 'walk') + person(430, 212, 1.1, '#d65b8b', 'walk') + person(400, 300, 1.8, '#f6b93b', 'walk'))
b += at(8, 6, '<span class="pill">Day 1 · Release</span>') + at(700, 6, '<span class="pill">Skip ▸▸</span>')
b += at(250, 322, '<span class="pill gold">Opening in 267 centres · Buzz 46 → +7 % centres, +4.6 % week-1 rate</span>')
b += co(1, 400, 8) + co(2, 392, 316) + co(3, 694, 4) + co(4, 76, 238)
reg('U25', 'Premiere Night (Release Cinematic)', 'U', 'Premiere Hall · Red carpet', 'E · Market & release',
    'Short celebratory cutscene on the actual release day: the producer and the film\'s cast walk the red carpet; the marquee lights up with the title.',
    ['Marquee uses the film title and banner colour', 'Producer and cast (the same 3D characters used in shooting) arrive in order of billing', 'Skip button (≤ 6 s total), never blocks the clock', 'Camera flashes / crowd VFX (instanced)'],
    [(400, 8), (392, 316), (694, 4), (76, 238)],
    'Triggers: state SCHEDULED → RUNNING (once); plays only if app is in foreground on release day, otherwise summarised in "While you were away".', '0 days', 'U26 Box Office Live', b)

# ------------------------------------------------------------------ U26 Box office live
sk = ''
for i in range(16):
    h = 60 + (i * 37) % 90
    sk += rect(i * 50, 230 - h, 44, h, '#1a2132') + ''.join(rect(i * 50 + 6 + (k % 3) * 13, 230 - h + 8 + (k // 3) * 14, 8, 8, '#ffd166', op=.85 if (i + k) % 3 else .15) for k in range(min(12, h // 10)))
b = scene(rect(0, 0, 800, 360, 'url(#gNight)') + sk + rect(0, 230, 800, 130, '#10141c') + rect(250, 190, 300, 90, '#1a1f2b', '#f6b93b', 3, 6) + txt(400, 224, 'RAJA NILA', 22, '#f6b93b', 'middle', 800) + txt(400, 248, 'HOUSEFULL · DAY 42', 11, '#fff', 'middle') + person(120, 330, 1.3, '#f6b93b', 'stand'))
b += hud('Box Office Live · Raja Nila')
b += at(10, 40, '<div class="card" style="width:230px"><h4>COLLECTION</h4><span style="font-size:22px;font-weight:800" class="gold">₹ 38,24,50,000</span><br><span class="mut">Today +₹ 62 L · Week 6 settles in 3 d</span></div>')
b += at(10, 130, '<div class="card" style="width:230px"><h4>CENTRES</h4><b style="font-size:16px">296</b> <span class="red">▼ from 380</span><br>' + linechart(200, 36, [.2, .5, .9, 1, .95, .85, .75, .68], '#2dd4bf') + '</div>')
b += at(580, 40, '<div class="card" style="width:210px"><h4>CLOCK</h4><b style="font-size:18px">DAY 042</b> <span class="mut">/ ≈ 120</span><br>00:42:10 elapsed · Silver jubilee in 0 d ✔</div>')
b += at(580, 130, '<div class="col"><span class="btn t">📊 Analytics (Android)</span><span class="btn g">⚡ Promote (cooldown 5 d)</span><span class="btn g">⏩ Fast-forward ticket ×1</span><span class="btn r">Force out…</span></div>')
b += co(1, 4, 38) + co(2, 4, 128) + co(3, 574, 38) + co(4, 574, 128) + co(5, 396, 188)
reg('U26', 'Box Office Live (Theatre District)', 'U', 'Box Office Tower', 'E · Market & release',
    'The live run as a 3D city skyline: each lit window is a theatre centre; the marquee shows title and milestone; counters tick in real time (1 min = 1 day).',
    ['Collection odometer in Indian grouping; today\'s collection and next weekly settlement', 'Centres counter + decay sparkline (windows go dark as centres drop)', 'Day counter (target max days) and elapsed real clock', 'Actions: native analytics, Promote tap (G7), Fast-forward ticket, Force out', 'Marquee/poster swaps at 25/50/75/100/150/175 days'],
    [(4, 38), (4, 128), (574, 38), (574, 128), (396, 188)],
    'Reads: RunState(day) from Kotlin (interpolated legacy buckets); weekly settlement events. Writes: none.', 'Run lasts 7–600 game days = 7 min – 10 h real, runs while app is closed', 'U27 Vault (weekly) · U28 milestone', b)

# ------------------------------------------------------------------ U27 Revenue vault
coins = ''.join(rect(520 + (i % 4) * 54, 270 - (i // 4) * 12 - (i % 4) * 4, 44, 10, '#f6b93b', '#a37a0a', 1, 5) for i in range(18)) + ''.join(circ(90 + i * 26, 300 + (i % 2) * 8, 10, '#f6b93b', '#a37a0a') for i in range(6))
b = scene(rect(0, 0, 800, 360, '#0e1118') + circ(400, 140, 100, '#2a2f3a', '#aab') + circ(400, 140, 80, '#10141b', '#667') + coins + person(330, 330, 1.3, '#f6b93b', 'cheer'))
b += hud('Revenue Vault')
b += at(8, 40, '<div class="card" style="width:300px"><h4>WEEKLY SETTLEMENTS</h4><table style="font-size:10px;width:100%"><tr class="mut"><td>Wk</td><td>Gross</td><td>Credited</td></tr>'
        '<tr><td>1</td><td>₹ 9.1 Cr</td><td class="grn">✔ Day 7</td></tr><tr><td>2</td><td>₹ 7.4 Cr</td><td class="grn">✔ Day 14</td></tr><tr><td>…</td><td>…</td><td>…</td></tr><tr><td>6</td><td>₹ 3.2 Cr</td><td class="gold">in 3 d</td></tr></table></div>')
b += at(500, 40, '<div class="card" style="width:292px"><h4>REVENUE STREAMS</h4>🎞 Theatrical <b>₹ 38.2 Cr</b> (legacy total)<br>🎵 Music rights <b>₹ 1.1 Cr</b> (day 14)<br>📺 TV/OTT rights <b class="mut">on run end (≈ 8 %)</b><br>' + meter(86) + '<span class="mut">Non-theatrical capped at 18 % of theatrical</span></div>')
b += at(8, 190, '<div class="card" style="width:300px"><h4>MODE</h4>Payout: <span class="tag on">Weekly</span><span class="tag">At end (legacy)</span></div>')
b += at(560, 290, '<span class="btn big">Collect all (auto)</span>')
b += co(1, 2, 38) + co(2, 494, 38) + co(3, 2, 188) + co(4, 554, 288)
reg('U27', 'Revenue Vault (Revenue Generation)', 'U', 'Revenue Vault', 'E · Market & release',
    'Where money is generated and credited. Weekly settlements (every 7 game days = 7 real minutes) replace the legacy single credit at run end; ancillary rights add small extra streams.',
    ['Settlement table by week: idempotent ledger keys COLLECT:{movie}:{week}', 'Revenue streams: theatrical (legacy), music rights, TV/OTT rights (caps keep the economy near legacy)', 'Payout mode: Weekly (default) or At end (legacy parity)', 'Coin-pile animation and collect (auto when entering after time away)'],
    [(2, 38), (494, 38), (2, 188), (554, 288)],
    'Writes: ledger entries via engine; RevenueSettlement rows. Offline catch-up credits every missed week in order.', 'Every 7 game days', 'U26 · N09 Finance (native ledger)', b)

# ------------------------------------------------------------------ U28 Milestones & Force-out
conf = ''.join(rect(30 + (i * 53) % 350, 20 + (i * 71) % 250, 6, 10, ['#f6b93b', '#ef5350', '#2dd4bf', '#a78bfa'][i % 4], rx=1, op=.9) for i in range(28))
b = scene(rect(0, 0, 800, 360, '#0c1017') + conf + rect(0, 0, 800, 360, '#000', op=.35))
b += at(40, 70, '<div class="card" style="width:330px;text-align:center;border-color:#f6b93b"><h4>🏆 SILVER JUBILEE — 25 DAYS</h4>' + poster_thumb(80, 120, 'RAJA NILA', '#1e3a8a', '#38bdf8', '25 d') + '<br><b>Poster variant unlocked · +60 XP</b><br><span class="mut">Fans cheer in 296 centres</span><br><span class="btn s">Share poster</span></div>')
b += at(420, 70, '<div class="card" style="width:340px;border-color:#ef5350"><h4 style="color:#ef5350">FORCE OUT — END THE RUN NOW?</h4>Day 42 of ≈ 120<br>Credited now: <b>₹ 38.2 Cr</b> (already settled through week 5)<br>Forfeited projection: <b class="red">≈ ₹ 21 Cr</b><br>TV/OTT rights ×0.98 when forced out<br><br><span class="btn g">Keep running</span> <span class="btn r">Force out</span><br><span class="mut">Guarded: RUNNING → OUT once.</span></div>')
b += co(1, 34, 68) + co(2, 414, 68) + co(3, 520, 218)
reg('U28', 'Milestone Celebration & Force-Out', 'U', 'Box Office Tower (modals)', 'E · Market & release',
    'Two overlays on the live run: the jubilee celebration (25/50/75/100/150/175 days) and the guarded force-out confirmation.',
    ['Milestone banner: poster variant, XP, share', 'Force-out dialog with exact consequences (what is credited, what is forfeited)', 'Confirm button; the use-case is idempotent (fixes legacy double-credit)'],
    [(34, 68), (414, 68), (520, 218)],
    'Milestone: writes XP + PosterAsset(variant). Force-out: engine forceOut(movieId) → settlements + state OUT.', '0 days', 'U26 / U27', b)

# ------------------------------------------------------------------ U29 Upgrades
grid = ''.join(line(i * 40, 0, i * 40, 360, '#4a78b8', 1, '', .25) for i in range(21)) + ''.join(line(0, i * 40, 800, i * 40, '#4a78b8', 1, '', .25) for i in range(10))
b = scene(rect(0, 0, 800, 360, '#0d2a52') + grid)
b += hud('Studio Upgrades · Level 4')
ups = [('Script Room', 'Lv 2/5', 'Reshoot cost −10 %', '₹ 1.2 Cr'), ('Sound Stage', 'Lv 1/5', 'Timing window +6 %', '₹ 0.8 Cr'), ('VFX Unit', 'Lv 0/5', 'Unlock Pro packs', '₹ 2.0 Cr'), ('Marketing Dept', 'Lv 1/5', 'Buzz efficiency +5 %', '₹ 1.0 Cr'), ('Screening Room', 'Lv 0/5', 'Audience test cheaper', '₹ 0.6 Cr'), ('Casting Agency', 'Lv 1/5', 'Screen test slots +1', '₹ 1.5 Cr')]
b += at(8, 40, '<div style="width:560px;display:flex;flex-wrap:wrap;gap:6px">' + ''.join(f'<div class="card" style="width:178px"><b>{n}</b> <span class="mut">{lv}</span><br>{e}<br><span class="gold">{c}</span> <span class="btn s">Upgrade</span></div>' for n, lv, e, c in ups) + '</div>')
b += at(584, 40, '<div class="card" style="width:208px"><h4>STUDIO LEVEL</h4><b style="font-size:16px">Level 4</b> ' + meter(60, 'g') + '<span class="mut">840 / 1,000 XP</span><hr style="border:0;border-top:1px solid #345;margin:4px 0"><h4>PRODUCTION SLOTS</h4>■ ■ □ □ (2 of 4)<br><span class="mut">Level 6 → slot 3, Level 10 → slot 4</span></div>')
b += at(584, 196, '<div class="card" style="width:208px"><h4>NEXT UNLOCK · LV 5</h4>Rights desk (TV/OTT) · VFX Pro tier · 20 new locations</div>')
b += co(1, 2, 38) + co(2, 578, 38) + co(3, 578, 194) + co(4, 12, 210)
reg('U29', 'Studio Upgrades & Level (Expansion Board)', 'U', 'Studio Lot · Upgrade board', 'F · Progression',
    'The long-term money sink and progression board (G13): upgrades with capped effects, XP level, and what the next level unlocks.',
    ['Six upgrade lines, 5 levels each; effects are capped so the base economy stays comparable', 'Level, XP, and production-slot status', 'Preview of the next unlock (channels, locations, tiers)', 'Upgrade purchase (ledger UPGRADE)'],
    [(2, 38), (578, 38), (578, 194), (12, 210)],
    'Writes: StudioUpgrade rows, XP; ledger UPGRADE. Static: upgrade catalogue JSON.', '0 days; some upgrades take build days (e.g. 3 game days)', 'U02', b)

# ------------------------------------------------------------------ U30 Pause menu
b = scene(rect(0, 0, 800, 360, '#181d27') + rect(0, 0, 800, 360, '#000', op=.55) + person(120, 300, 1.8, '#f6b93b', 'stand') + person(660, 300, 1.4, '#4b8bd6', 'stand'))
b += at(290, 40, '<div class="card" style="width:220px"><h4 style="text-align:center">PAUSED</h4><div class="col" style="align-items:stretch"><span class="btn">▶ Resume</span><span class="btn g">📱 Data Hub</span><span class="btn g">⚙ Quick settings (sound · quality)</span><span class="btn g">🧭 Guided mode: ON</span><span class="btn g">⌂ Back to Studio Lot</span></div><div class="mut" style="text-align:center;margin-top:4px">Game clock keeps running (1 min = 1 day)</div></div>')
b += co(1, 284, 38) + co(2, 284, 80) + co(3, 284, 180)
reg('U30', 'Pause / Quick Menu', 'U', 'Overlay (any room)', 'F · Progression',
    'Overlay available everywhere. Pausing never stops the world clock (it is wall-clock based); it only pauses animation and timing challenges.',
    ['Resume / return to Lot (uncommitted takes are discarded safely)', 'Hand-off to native Data Hub, and quick toggles', 'Reminder of the clock rule'],
    [(284, 38), (284, 80), (284, 180)],
    'No writes. Sends: OPEN_NATIVE(DATA_HUB), EXIT_ROOM.', '0 days', 'Any', b)
