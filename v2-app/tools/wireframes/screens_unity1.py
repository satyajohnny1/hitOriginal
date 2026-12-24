from lib import *
from reg import reg


def scene(inner):
    return svg(VIG + defs() + inner)


# ------------------------------------------------------------------ U00 Boot
b = scene(rect(0, 0, 800, 360, '#07090f') + defs() + spot(400, 150, 330, 170) + clapper(330, 70, 2.4) +
          txt(400, 215, 'HIT & FUT', 30, '#f6b93b', 'middle', 800) + txt(400, 236, 'The Producer Tycoon', 12, '#93a1b3', 'middle'))
b += at(250, 270, '<div class="meter" style="width:300px"><i class="g" style="width:62%"></i></div>'
        '<div class="mut" style="text-align:center;margin-top:5px">Loading Studio Lot… 62% · restoring save (Day 128)</div>')
b += at(250, 318, '<div class="mut" style="width:300px;text-align:center">Tip: 1 real minute = 1 game day. Your films keep earning while you are away.</div>')
b += co(1, 395, 90) + co(2, 548, 268) + co(3, 548, 318)
reg('U00', 'Boot & Loading', 'U', 'Splash', 'A · Boot & onboarding',
    'Cold start: Unity player boots, the Kotlin game-core loads the save, the clock is reconciled, the Studio Lot is pre-loaded behind the splash.',
    ['Animated clapperboard logo (first render of the 3D world)', 'Progress bar fed by real init steps (core init → save restore → clock catch-up → Lot Addressables)', 'Rotating tip line (includes the time rule)'],
    [(395, 90), (548, 268), (548, 318)],
    'Reads: save metadata, last wall-clock anchor. Writes: nothing.', '0 days (≤ 4 s target)', 'U02 Studio Lot (returning) · N01 Consent (first run)', b)

# ------------------------------------------------------------------ U01 Producer setup (avatar)
b = scene(room_back(horizon=215, checker=True) + spot(270, 290, 150, 40) + spot(110, 290, 80, 24) + spot(430, 290, 80, 24) +
          person(110, 285, 1.3, '#4b8bd6', 'stand') + person(270, 300, 2.1, '#f6b93b', 'walk') + person(430, 285, 1.3, '#d65b8b', 'stand') +
          txt(60, 220, '◀', 22, '#fff') + txt(480, 220, '▶', 22, '#fff'))
b += hud('Create your producer', back=False)
b += at(540, 44, '<div class="card" style="width:252px"><h4>PRODUCER</h4>'
        '<div class="mut">Your name</div><div class="card" style="padding:4px 6px;margin:2px 0 5px">Sri Krishna</div>'
        '<div class="mut">Studio banner</div><div class="card" style="padding:4px 6px;margin:2px 0 5px">Sri Vigneswara Arts</div>'
        '<div class="mut">Outfit</div>' + tags(['Classic', 'Modern', 'Royal'], ('Classic',)) +
        '<div class="mut" style="margin-top:4px">Banner colour</div><div class="row"><span style="width:18px;height:18px;border-radius:50%;background:#f6b93b"></span>'
        '<span style="width:18px;height:18px;border-radius:50%;background:#2dd4bf"></span><span style="width:18px;height:18px;border-radius:50%;background:#ef5350"></span>'
        '<span style="width:18px;height:18px;border-radius:50%;background:#a78bfa"></span></div></div>')
b += at(540, 262, '<div class="card" style="width:252px">Starting wallet <b class="gold">₹ 5.00 Cr</b> · Day 1 · Year 1</div>')
b += at(560, 306, '<span class="btn big">Enter the Studio ›</span>')
b += co(1, 255, 150) + co(2, 548, 62) + co(3, 548, 160) + co(4, 548, 304)
reg('U01', 'Producer Setup (Avatar Selection)', 'U', 'Dressing room', 'A · Boot & onboarding',
    'First character-selection moment: the player picks the 3D producer avatar who will physically walk through every room.',
    ['Swipeable 3D avatar carousel (6 base rigs × outfits); the chosen avatar is used in every door transition', 'Name and studio banner (the only typing in the game besides title/logline)', 'Outfit and banner colour (cosmetic; banner colour tints posters and the Lot signboard)', 'Starting wallet and clock start (Day 1)'],
    [(255, 150), (548, 62), (548, 160), (548, 304)],
    'Writes: StudioProfile, AvatarProfile, initial ledger entry (STARTING_FUND ₹5 Cr), clock epoch.', '0 days (setup is free)', 'U02 Studio Lot (guided tour on)', b)

# ------------------------------------------------------------------ U02 Studio Lot
sky = rect(0, 0, 800, 215, 'url(#gSky)') + circ(640, 62, 18, '#ffd166') + path('M40,150 Q400,-40 760,150', '#ffd16688', 1.5, '3 5', False) + circ(110, 110, 7, '#e8eefc', op=.8)
blds = ''
names = ['OFFICE', 'CASTING', 'STORY', 'SET', 'EDIT', 'MARKET', 'PREMIERE', 'VAULT']
cols = ['#5b6b86', '#6b5b86', '#865b6b', '#5b866b', '#6b7a96', '#96806b', '#7a5b96', '#867a5b']
for i, n in enumerate(names):
    x = 14 + i * 96
    h = 100 + (i % 3) * 14
    blds += rect(x, 215 - h, 86, h, cols[i], '#0006', 0) + rect(x + 6, 215 - h + 8, 16, 12, '#ffe9a8', op=.6) + rect(x + 30, 215 - h + 8, 16, 12, '#ffe9a8', op=.5) + rect(x + 54, 215 - h + 8, 16, 12, '#ffe9a8', op=.4)
    blds += door(x + 22, 165, 40, 50, open_=False, glow=(n == 'EDIT'), label=n)
ground = rect(0, 215, 800, 145, 'url(#gFloor)') + poly('300,215 500,215 640,360 160,360', '#3b4254', op=.9) + line(400, 215, 400, 360, '#f6b93b', 2, '10 12', .5)
cast = person(250, 322, 1.35, '#d65b8b', 'walk') + person(300, 330, 1.45, '#4b8bd6', 'walk') + person(380, 340, 1.8, '#f6b93b', 'walk')
b = scene(defs() + sky + blds + ground + cast)
b += hud('Studio Lot', back=False, extra='<span class="pill">☰</span>')
b += at(300, 40, '<span class="pill gold">▶ Next: Editing Room — Final Cut (door glowing)</span>')
b += at(10, 258, '<div class="col"><span class="pill">🎬 Nela Raju · Shooting 3/5</span><span class="pill">📣 Veera Simha · Promo day 4/14</span><span class="pill">🎟 Raja Nila · Run day 42</span></div>')
b += at(690, 300, '<div class="col"><span class="btn g">📱 Data Hub</span><span class="btn g">⬆ Upgrades</span></div>')
b += at(668, 38, '<span class="pill">Lv 4 · 60%</span>')
b += co(1, 395, 148) + co(2, 296, 36) + co(3, 8, 254) + co(4, 686, 296) + co(5, 640, 44) + co(6, 372, 300)
reg('U02', 'Studio Lot (Hub World)', 'U', 'Studio Lot', 'A · Boot & onboarding',
    'The always-loaded 3D hub. Every room is a door on this street; the sky runs a full day/night cycle once per real minute (= one game day).',
    ['Eight room doors (Office, Casting, Storyboard, Set, Edit, Marketing, Premiere, Vault); the next logical step glows', 'Guided hint: pill that names the next action for the oldest film that needs the player', 'Pipeline pins: one chip per film (stage / promo day / run day); tap = walk to that room', 'Native hand-off buttons: Data Hub (N02) and Studio Upgrades (U29)', 'Studio level + XP and day/night sun arc', 'Producer avatar with the hired cast trailing behind'],
    [(395, 148), (296, 36), (8, 254), (686, 296), (640, 44), (372, 300)],
    'Reads: pipeline snapshot, clock, wallet, level. Sends: ENTER_ROOM(roomId). Never writes.', 'Clock runs (1 min = 1 day); sky cycle = 60 s', 'U03 → any room · N02 Data Hub', b)

# ------------------------------------------------------------------ U03 Door transition storyboard
def mini(inner, cap, t):
    return (f'<div style="width:190px"><svg width="190" height="215" viewBox="0 0 190 215" style="border:1px solid #2c3644;border-radius:8px;background:#0e131b">{defs()}{inner}</svg>'
            f'<div class="b" style="margin-top:3px">{cap}</div><div class="mut">{t}</div></div>')

p1 = (rect(0, 120, 190, 95, '#1b2030') + door(120, 60, 44, 60, glow=True, label='EDIT') + door(20, 70, 36, 50, label='SET') +
      path('M40,200 Q90,170 130,128', '#f6b93b', 2, '4 4') + person(40, 205, 1.1, '#f6b93b', 'walk'))
p2 = (rect(0, 120, 190, 95, '#1b2030') + door(55, 30, 80, 100, open_=True) + poly('55,130 135,130 190,215 0,215', '#fff3c4', op=.18) + person(95, 200, 1.5, '#f6b93b', 'stand'))
p3 = (rect(0, 0, 190, 215, '#232b3a') + rect(0, 120, 190, 95, '#171b25') + rect(20, 30, 150, 80, '#334', '#aab', 1) + monitor(40, 50, 40, 26) + monitor(100, 50, 40, 26) +
      person(60, 190, 1.4, '#f6b93b', 'walk') + txt(95, 20, 'room scene loaded additively', 8, '#2dd4bf', 'middle') + path('M60,190 Q100,160 140,150', '#f6b93b', 2, '4 4'))
p4 = (rect(0, 120, 190, 95, '#1b2030') + door(20, 50, 44, 66, open_=True) + door(125, 55, 44, 60, glow=True, label='MARKET') +
      person(75, 195, 1.2, '#f6b93b', 'walk') + path('M80,185 Q110,160 140,120', '#f6b93b', 2, '4 4'))
b = ('<div style="position:absolute;inset:0;background:#0a0e14;padding:10px 6px"><div class="row" style="align-items:flex-start;gap:8px;justify-content:center">' +
     mini(p1, '① Auto-walk to door', '0.0 – 1.2 s · NavMesh path · follow-cam') + mini(p2, '② Door opens, light spills', '1.2 – 2.0 s · airlock hides the load') +
     mini(p3, '③ Cut into room (room ready)', '2.0 – 3.2 s · HUD fades in') + mini(p4, '④ Exit: walk out, next door glows', 'on Confirm · 2.5 s · tap = skip 0.6 s') + '</div></div>')
b += co(1, 12, 30) + co(2, 210, 30) + co(3, 408, 30) + co(4, 606, 30)
reg('U03', '3D Door Transition (Walk In / Walk Out)', 'U', 'Every room', 'A · Boot & onboarding',
    'The signature transition. The producer avatar is seen walking to a door, entering the room, and walking out when the task is confirmed. A door "airlock" hides additive scene loading.',
    ['Auto-walk along a NavMesh path, third-person follow camera; cast entourage follows at 1.2 m', 'Door-open animation + light spill; room scene loads additively behind the door (airlock)', 'Camera cut/dolly into the room; room HUD fades in; ambient track crossfades', 'Exit: avatar walks back out; the next required door glows; Guided mode can auto-continue'],
    [(12, 30), (210, 30), (408, 30), (606, 30)],
    'Bridge: ENTER_ROOM / ROOM_READY / EXIT_ROOM. No state written until the room confirms.', 'Walk-in ≈ 3.2 s, walk-out ≈ 2.5 s; skip = 0.6 s (does not change game time)', 'Any room', b)

# ------------------------------------------------------------------ U04 Office / New Film
b = scene(room_back(horizon=200) + rect(30, 40, 120, 80, '#223', '#aab', 1) + rect(40, 50, 100, 60, '#2b3a55') + txt(90, 85, 'WINDOW · LOT', 8, '#93a1b3', 'middle') +
          poly('50,250 250,250 290,300 20,300', '#6b4a2b') + rect(40, 232, 220, 20, '#8a6238') + person(150, 232, 1.4, '#f6b93b', 'sit') +
          rect(600, 60, 40, 60, '#352', '#aab', 1) + rect(650, 60, 40, 60, '#523', '#aab', 1) + rect(700, 60, 40, 60, '#325', '#aab', 1))
b += hud('Producer\'s Office · New Film')
b += at(270, 40, '<div class="card" style="width:316px"><h4>NEW FILM</h4><div class="mut">Title</div><div class="card" style="padding:4px 6px;margin:2px 0 4px">Nela Raju</div>'
        '<div class="mut">Primary genre</div>' + tags(['Action', 'Drama', 'Romance', 'Comedy', 'Historical', 'Horror', 'Sci-Fi', 'Fantasy', 'Family', '+6'], ('Action',)) +
        '<div class="mut" style="margin-top:3px">Tone (optional)</div>' + tags(['Mass', 'Emotional', 'Dark'], ('Mass',)) +
        '<div class="mut" style="margin-top:3px">Budget <b class="gold">₹ 4.0 Cr</b> <span class="mut">(max = wallet)</span></div><div class="meter" style="margin:3px 0"><i class="g" style="width:40%"></i></div>'
        '<div class="mut">Logline (optional, 140 chars, flavour only)</div><div class="card" style="padding:4px 6px;margin-top:2px">A porter fights a land mafia…</div></div>')
b += at(600, 150, '<div class="card" style="width:190px"><h4>CHECKS</h4>✔ Wallet ₹12.4 Cr ≥ budget<br>✔ Free production slot (1/1)<br>ℹ Cast cost is paid on signing</div>')
b += at(610, 300, '<span class="btn">Casting Hall ›</span>') + at(500, 300, '<span class="btn g">Cancel</span>')
b += co(1, 276, 58) + co(2, 276, 94) + co(3, 276, 160) + co(4, 276, 214) + co(5, 596, 148) + co(6, 604, 296)
reg('U04', "Producer's Office — New Film", 'U', 'Office', 'B · Develop',
    'Creates the film shell: title, genre, budget. Replaces the legacy "basics" tab and adds genre as a first-class attribute.',
    ['Title field (only mandatory typing)', 'Primary genre (15) + optional secondary tags; drives suggested scene cards and environments', 'Tone tags (Mass / Emotional / Dark …) bias scene-card fit', 'Budget slider in ₹ Cr, capped by wallet (Indian grouping on long-press)', 'Optional logline (140 chars, no scoring; shown on posters/news)', 'Checks panel (funds, free production slot) and the single forward action'],
    [(276, 58), (276, 94), (276, 160), (276, 214), (596, 148), (604, 296)],
    'Writes (on Next): Movie(state=DEVELOPING, genre, tags, budget). No money moves yet.', 'Clock runs; no time cost', 'U05 Casting Hall', b)

# ------------------------------------------------------------------ U05 Casting lead audition
b = scene(room_back(horizon=225, wall='#0d1119', checker=True) + spot(300, 300, 190, 50) +
          person(110, 290, .95, '#7aa2d6') + person(195, 300, 1.3, '#d6a27a') + person(300, 322, 2.2, '#f6b93b', 'point') + person(420, 300, 1.3, '#a07ad6') + person(500, 290, .95, '#7ad6a2') +
          txt(150, 200, '◀', 22, '#fff') + txt(430, 200, '▶', 22, '#fff'))
b += hud('Casting Hall · Director')
b += at(150, 38, '<div class="row">' + tags(['Director', 'Hero', 'Heroine', 'Writer', 'Music', 'Cine', 'Editor'], ('Director',)) + '</div>', extra='left:150px')
b += at(560, 40, '<div class="card" style="width:232px"><h4>RAGHAV VARMA · Grade A</h4><span class="gold">★★★★☆</span> <span class="mut">rating 14.5 ▲</span><br>'
        'Rate <b>₹ 12.0 Cr</b> · P/L <b class="grn">+80 Cr</b><br>Films 6 · Hits 3 · <span class="grn">Available</span><br>' + tags(['Action ★★★', 'Drama ★★'], ()) +
        '<div class="mut" style="margin-top:3px">Genre fit (Action): <b class="grn">Strong</b></div></div>')
b += at(560, 190, '<div class="col"><span class="btn">Hire as primary ★</span><span class="btn g">Screen test (10 s)</span><span class="btn g">📱 Browse full list (Android)</span></div>')
b += at(10, 318, '<span class="pill">Hired 1/3 · Cast cost so far ₹ 1.2 Cr / budget ₹ 4.0 Cr</span>')
b += co(1, 140, 36) + co(2, 270, 130) + co(3, 554, 38) + co(4, 554, 188) + co(5, 554, 250) + co(6, 4, 314)
reg('U05', 'Casting Hall — Lead Audition (Character Selection)', 'U', 'Casting Hall', 'B · Develop',
    'Primary character-selection scene. Candidates walk onto the audition stage one by one; the player swipes the 3D carousel and hires.',
    ['Role tabs for all seven roles (legacy limits: up to 3 director/actor/actress/writer/music, 1 cine, 1 editor)', 'Centre candidate performs an idle/pose loop; neighbours are lower-LOD; swipe or ◀ ▶', 'Info plate: grade, rating trend, rate, P/L, films/hits, availability, genre strength', '"Hire as primary ★" makes the explicit primary (fixes legacy last-checked quirk)', 'Screen test: 10 s clip that reveals chemistry hints (unlocks at Lv 2)', 'Running cast-cost vs budget; hand-off to the native catalogue for sort/filter-heavy browsing'],
    [(140, 36), (270, 130), (554, 38), (554, 188), (554, 250), (4, 314)],
    'Reads: CrewSeed + CrewState (rate, rating), availability rules. Sends: CAST_BROWSE_REQUEST / HIRE_CONFIRM. Kotlin validates limits and funds.', 'No time cost (clock runs)', 'U06 · U07 · U08', b)

# ------------------------------------------------------------------ U06 Chemistry
heart = '<path d="M390,190 C375,165 340,185 390,225 C440,185 405,165 390,190 Z" fill="#ef5350"/>'
b = scene(room_back(horizon=225, wall='#0d1119', checker=True) + spot(390, 300, 230, 50) + person(300, 320, 2.1, '#4b8bd6', 'stand') + person(480, 320, 2.1, '#d65b8b', 'stand') +
          heart + path('M330,170 Q390,120 450,170', '#ef5350', 2, '3 4', False))
b += hud('Casting Hall · Lead Pair')
b += at(8, 44, '<div class="card" style="width:170px"><h4>HERO · Arjun K.</h4>Rate ₹ 18 Cr · ★★★★☆<br>Action ★★★ · Romance ★★<br><span class="grn">Available</span></div>')
b += at(622, 44, '<div class="card" style="width:170px"><h4>HEROINE · Meera S.</h4>Rate ₹ 6 Cr · ★★★★☆<br>Romance ★★★ · Drama ★★<br><span class="grn">Available</span></div>')
b += at(290, 40, '<div class="card" style="width:220px;text-align:center"><h4>CHEMISTRY</h4><div class="meter"><i style="width:78%"></i></div><b class="grn">78 · Proven pair (2 films)</b></div>')
b += at(300, 316, '<span class="btn">Hire both ›</span> <span class="btn g">Swap heroine</span>')
b += co(1, 2, 42) + co(2, 286, 38) + co(3, 618, 42) + co(4, 296, 312)
reg('U06', 'Casting Hall — Lead Pair & Chemistry', 'U', 'Casting Hall', 'B · Develop',
    'Hero and heroine stand together so the player sees chemistry as a visible, understandable bonus (not hidden maths).',
    ['Hero card (rate, rating, genre strengths, availability)', 'Chemistry meter from past pairings + genre match; feeds crewFit in scene scoring', 'Heroine card', 'Hire pair / swap one member without leaving the scene'],
    [(2, 42), (286, 38), (618, 42), (296, 312)],
    'Reads: pairing history (CrewState.pairs), genre tags. Chemistry shown = value Kotlin uses (no hidden modifier).', 'No time cost', 'U07 Technical crew', b)

# ------------------------------------------------------------------ U07 Tech crew wall
frames = ''
labels = [('MUSIC', ['Ravi Teja M.', 'S. Karthik', 'Lakshmi P.']), ('CINE', ['A. Naidu', 'Pranav R.', 'Kiran B.']), ('EDITOR', ['M. Prasad', 'Sowmya T.', 'Venu G.']), ('WRITER', ['Satish V.', 'Hari K.', 'Divya N.'])]
for c, (lab, ns) in enumerate(labels):
    x0 = 24 + c * 190
    frames += txt(x0 + 75, 62, lab, 11, '#f6b93b', 'middle', 700)
    for r, n in enumerate(ns):
        y0 = 72 + r * 78
        sel = (c, r) in ((0, 0), (1, 1), (2, 0))
        frames += rect(x0, y0, 150, 68, '#1b2230', '#f6b93b' if sel else '#556', 2 if sel else 1, 5) + circ(x0 + 24, y0 + 28, 13, '#e8c9a6') + poly(f'{x0+6},{y0+66} {x0+42},{y0+66} {x0+36},{y0+44} {x0+12},{y0+44}', '#4b6a9b')
        frames += txt(x0 + 46, y0 + 22, n, 10, '#fff', 'start', 700) + txt(x0 + 46, y0 + 36, '★★★☆☆  ₹ %.1f Cr' % (0.8 + c + r * .6), 9, '#93a1b3') + txt(x0 + 46, y0 + 52, '✔ selected' if sel else 'tap to hire', 9, '#4ade80' if sel else '#93a1b3')
b = scene(rect(0, 0, 800, 360, '#141a24') + frames)
b += hud('Casting Hall · Technical Crew')
b += at(8, 318, '<div class="card" style="width:300px"><div class="row"><span>Cast cost ₹ 2.6 Cr</span><span class="mut">of ₹ 4.0 Cr</span></div>' + meter(65, 'g') + '</div>')
b += at(620, 318, '<span class="btn">Review contract ›</span>')
b += co(1, 24, 44) + co(2, 168, 66) + co(3, 8, 312) + co(4, 614, 312)
reg('U07', 'Casting Hall — Technical Crew Wall', 'U', 'Casting Hall', 'B · Develop',
    'Music director, cinematographer, editor and writer are picked from a framed "wall of portraits" (denser roles use this view instead of the audition stage).',
    ['Column per role with three suggested portraits (filter by genre fit); scroll for more', 'Selected frames glow gold; selection limits enforced by Kotlin', 'Budget bar: cast cost vs budget (remaining for scenes + reserve)', 'Forward to contract'],
    [(24, 44), (168, 66), (8, 312), (614, 312)],
    'Same bridge messages as U05. Technical crew skills feed Editing (editor), Sound (music) and Shoot (cine).', 'No time cost', 'U08 Contract', b)

# ------------------------------------------------------------------ U08 Contract
b = scene(rect(0, 0, 800, 360, '#2a1f14') + rect(0, 0, 800, 360, 'url(#vg)') + '<g transform="rotate(-2 400 180)">' + rect(150, 40, 360, 290, '#f3ead7', '#b7a98a', 2, 3) + '</g>')
b = b.replace('</svg>', txt(180, 70, 'PRODUCTION CONTRACT — "NELA RAJU"', 12, '#222', 'start', 700) +
              txt(180, 92, 'Director …………………………… ₹ 1.2 Cr', 10, '#333') + txt(180, 108, 'Hero + Heroine ………………… ₹ 1.1 Cr', 10, '#333') + txt(180, 124, 'Music · Cine · Editor · Writer … ₹ 0.3 Cr', 10, '#333') +
              txt(180, 150, 'Cast & crew (paid now) ……… ₹ 2.6 Cr', 11, '#111', 'start', 700) + txt(180, 168, 'Scene budget (5 stages ≈ 0.8 Cr)', 10, '#333') + txt(180, 184, 'Post & promo reserve (4 units ≈ 0.6 Cr)', 10, '#333') +
              path('M180,250 Q220,220 250,255 T330,250', '#1b4f9c', 2, '', False) + txt(180, 276, 'Producer signature', 9, '#666') + '</svg>')
b += hud('Contract Signing')
b += at(540, 44, '<div class="card" style="width:250px"><h4>BEFORE YOU SIGN</h4>Wallet now <b>₹ 12.4 Cr</b><br>Pay today <b class="red">− ₹ 2.6 Cr</b><br>Wallet after <b class="gold">₹ 9.8 Cr</b><hr style="border:0;border-top:1px solid #345;margin:4px 0">Primary: Raghav V. · Arjun K. · Meera S.<br>Notes / co-director <div class="card" style="padding:3px 6px;margin-top:2px">— optional —</div></div>')
b += at(540, 290, '<span class="btn big">✍ Sign & Start Pre-production</span>')
b += co(1, 156, 44) + co(2, 156, 140) + co(3, 534, 42) + co(4, 534, 288)
reg('U08', 'Contract Signing ("Make Sure")', 'U', 'Office', 'B · Develop',
    'Final confirmation of cast, crew and costs. Cast cost is debited here (legacy: at creation).',
    ['Itemised contract: cast & crew lines (tap to expand all credits)', 'Scene budget and the **reserve** (the 4 legacy scene rows that were never spent now fund Editing and Promotion)', 'Wallet before/after; optional co-director note', 'Sign: one transactional use-case; walks the avatar out of the office'],
    [(156, 44), (156, 140), (534, 42), (534, 288)],
    'Writes (single Room transaction): Movie(state=READY), CastCredit×n, SceneCost schedule (5×a,b,c), reserve, ledger CAST −₹2.6 Cr, news item.', 'No time cost; starts the film\'s production clock stamp (devDay)', 'U03 → U09 Storyboard', b)

# ------------------------------------------------------------------ U09 Storyboard
panels = ''
beats = [('INTRO', 'Family', '#4b8bd6'), ('FIRST HALF', 'Romance', '#d65b8b'), ('INTERVAL', 'Twist', '#a78bfa'), ('2ND HALF', 'Revenge', '#ef5350'), ('CLIMAX', 'Sacrifice', '#f6b93b')]
for i, (bn, cn, cc) in enumerate(beats):
    x = 16 + i * 152
    panels += rect(x, 48, 140, 120, '#1a2230', cc if i == 2 else '#556', 3 if i == 2 else 1, 6) + txt(x + 70, 66, bn, 10, '#93a1b3', 'middle', 700) + rect(x + 20, 76, 100, 54, cc, rx=5, op=.35) + txt(x + 70, 108, cn, 13, '#fff', 'middle', 800)
    panels += txt(x + 70, 150, 'fit ' + ('●●●○' if i != 3 else '●●○○'), 10, '#4ade80' if i != 3 else '#f6b93b', 'middle') + (path(f'M{x+142},108 L{x+150},108', '#f6b93b', 2, '', True) if i < 4 else '')
deal = ''
for j, (cn, risk) in enumerate([('TWIST', 'safe'), ('CHASE', 'bold'), ('SHOCK', 'balanced')]):
    deal += rect(250 + j * 100, 212, 88, 112, '#222b3c', '#f6b93b' if j == 0 else '#667', 2 if j == 0 else 1, 7) + txt(294 + j * 100, 250, cn, 13, '#fff', 'middle', 800) + txt(294 + j * 100, 272, risk, 10, '#93a1b3', 'middle') + txt(294 + j * 100, 300, '−10% cost' if j == 0 else ('+15% cost' if j == 1 else '±0'), 9, '#4ade80' if j == 0 else '#f6b93b', 'middle')
b = scene(rect(0, 0, 800, 360, '#171c26') + panels + deal)
b += hud('Storyboard Room')
b += at(10, 200, '<div class="card" style="width:222px"><h4>INTERVAL — pick 1 of 3</h4>Cards dealt for <b>Action · Mass</b>.<br>Best at Interval: <b>Twist</b>, Reveal, Betrayal.<br>Continuity: Romance → Twist <b class="grn">good</b></div>')
b += at(560, 216, '<div class="card" style="width:230px"><h4>STORY SCORE</h4>Beat fit 82 · Continuity 75 · Genre 90<br>' + meter(82) + '<span class="mut">Shown as a hint; the real value is computed by Kotlin.</span></div>')
b += at(620, 316, '<span class="btn">Scout locations ›</span>')
b += co(1, 16, 30) + co(2, 140, 42) + co(3, 252, 196) + co(4, 6, 198) + co(5, 556, 214) + co(6, 614, 312)
reg('U09', 'Storyboard Room (Scene Cards per Stage)', 'U', 'Storyboard Room', 'B · Develop',
    'Implements the "Approach V2" beat cards in 3D: one card per beat, dealt per genre, with beat-fit and continuity shown as simple hints.',
    ['Five pinned beat panels (Intro, First Half, Interval, Second Half, Climax); tap to focus', 'Chosen card per beat with fit pips and arrows showing story continuity', 'Three dealt cards for the focused beat with risk and cost modifier (safe −10 %, bold +15 %)', 'Contextual explanation (why these cards)', 'Live story-score hint (never the final score)', 'Next: location scout'],
    [(16, 30), (140, 42), (252, 196), (6, 198), (556, 214), (614, 312)],
    'Writes: StageCardChoice(movieId, stage, cardId). Reads: scene-card catalogue, genre tags.', 'No time cost', 'U10 Location Scout', b)

# ------------------------------------------------------------------ U10 Location scout
prev = (rect(196, 44, 392, 214, '#1b2230', '#556', 1, 6) + rect(196, 150, 392, 108, '#2a2f3b') + rect(220, 70, 120, 80, '#2d3646', '#aab', 1) + door(450, 90, 50, 60) + crate(260, 170, 28) + crate(292, 178, 24) + crate(520, 176, 26) +
        poly('300,44 360,44 400,200 250,200', '#fff6c8', op=.12) + person(380, 250, 1.1, '#f6b93b') + person(430, 246, 1.1, '#ef5350'))
b = scene(rect(0, 0, 800, 360, '#141922') + prev)
b += hud('Location Scout · Interval')
b += at(8, 40, '<div class="card" style="width:178px"><h4>RECOMMENDED (5)</h4><b class="gold">▶ Industrial Warehouse</b><br>Shipping dock<br>Factory floor<br>Parking garage<br>Construction site<hr style="border:0;border-top:1px solid #345;margin:4px 0"><span class="btn s g">🎲 Random</span> <span class="btn s g">All 120…</span></div>')
b += at(600, 40, '<div class="card" style="width:192px"><h4>VARIANTS</h4><span class="mut">Time</span> ' + tags(['Dawn', 'Day', 'Dusk', 'Night'], ('Night',)) + '<br><span class="mut">Weather</span> ' + tags(['Clear', 'Rain'], ('Rain',)) +
        '<br><span class="mut">Light</span> ' + tags(['Neutral', 'Dramatic'], ('Dramatic',)) + '<br><span class="mut">Crowd</span> ' + tags(['None', 'Small'], ('Small',)) + '</div>')
b += at(600, 180, '<div class="card" style="width:192px"><h4>CAMERAS IN THIS SET</h4>' + tags(['WIDE', 'MEDIUM', 'CLOSE-UP', 'LOW ANGLE', 'TRACKING']) + '</div>')
b += at(600, 300, '<span class="btn">Lock location ✓</span>')
b += co(1, 4, 38) + co(2, 200, 48) + co(3, 596, 38) + co(4, 596, 178) + co(5, 596, 296)
reg('U10', 'Location Scout (Environment Select)', 'U', 'Storyboard Room', 'B · Develop',
    'Selects the environment for each stage from the 120-preset catalogue; 3–6 recommendations are shown, never the full list at once.',
    ['Recommended environments filtered by genre + stage + card tags; "Random" and full-catalogue escape hatches', '3D live preview of the environment with the stage\'s characters', 'Variant selectors (time, weather, lighting, crowd, dressing) — data-driven, no extra authored scenes', 'Camera presets available in this set', 'Lock the location; repeat per stage (or "Apply to all")'],
    [(4, 38), (200, 48), (596, 38), (596, 178), (596, 296)],
    'Writes: StageSetup(movieId, stage, environmentId, variants). Locations cost nothing (prior design rule).', 'No time cost', 'U11 Shooting Floor', b)

# ------------------------------------------------------------------ U11 Shooting floor stage select
clap = rect(130, 56, 540, 40, '#111', '#fff', 2) + ''.join(poly(f'{140+i*60},58 {170+i*60},58 {150+i*60},94 {120+i*60},94', '#fff') for i in range(1, 9)) + rect(130, 98, 540, 150, '#1b1f27', '#fff', 2)
for i, (n, st, r) in enumerate([('INTRO', '✓', '7.8'), ('FIRST HALF', '✓', '6.9'), ('INTERVAL', '●', '—'), ('2ND HALF', '○', '—'), ('CLIMAX', '○', '—')]):
    x = 140 + i * 106
    col = '#4ade80' if st == '✓' else ('#f6b93b' if st == '●' else '#556')
    clap += rect(x, 108, 98, 128, '#232b3a', col, 2 if st == '●' else 1, 6) + txt(x + 49, 128, n, 9, '#93a1b3', 'middle', 700) + txt(x + 49, 164, st, 28, col, 'middle', 800) + txt(x + 49, 190, 'best ' + r, 10, '#fff', 'middle') + txt(x + 49, 208, 'takes ' + ('1' if st == '✓' else '0'), 9, '#93a1b3', 'middle') + txt(x + 49, 224, '₹ 0.16 Cr', 9, '#f6b93b', 'middle')
b = scene(rect(0, 0, 800, 360, '#10141c') + clap + person(60, 300, 1.2, '#f6b93b', 'stand') + person(100, 306, 1.1, '#4b8bd6') + person(140, 300, 1.1, '#d65b8b'))
b += hud('Shooting Floor · Nela Raju')
b += at(200, 262, '<div class="card" style="width:400px;text-align:center">Stage 3 · <b>Interval — Twist</b> · Industrial Warehouse (night, rain)<br>Take 1 ₹0.16 Cr · Reshoot ₹0.31 Cr · 2nd reshoot ₹0.54 Cr</div>')
b += at(610, 276, '<div class="col"><span class="btn big">Go to set ›</span><span class="btn g">Mode: Direct ▾</span></div>')
b += at(8, 316, '<span class="pill">Scenes spent ₹ 0.31 Cr · Day 133</span>')
b += co(1, 132, 40) + co(2, 232, 106) + co(3, 196, 258) + co(4, 604, 274) + co(5, 6, 312)
reg('U11', 'Shooting Floor — Stage Select (Clapperboard)', 'U', 'Shooting Floor', 'C · Shoot',
    'Progress board for the five legacy scene groups, shown as a giant clapperboard. When all five are ✓ a "Wrap party" cutscene plays and the film moves to Editing.',
    ['Clapperboard header (cast call sheet appears on tap)', 'Five stage tiles: status ✓ / ● / ○, best rating so far, takes used, cost of next take', 'Context line: card, environment, variants, take costs a/b/c (legacy 1× / 2× / 3.5×)', 'Go to set (walk-in transition) and shoot-mode switch (Classic / Direct / Auto-Direct)', 'Running scene spend and game day'],
    [(132, 40), (232, 106), (196, 258), (604, 274), (6, 312)],
    'Reads: Movie, StageSetup, SceneTake best. Money shown is read-only; take cost is debited when the take is committed.', 'Each take ≈ 1 game day of real play', 'U12 Direct · U14 Classic/Auto → U15 Editing', b)

# ------------------------------------------------------------------ U12 Direct mode (live)
set_ = (room_back(horizon=200, wall='#1e2430') + rect(560, 70, 60, 130, '#0c0f16', '#aab', 2) + crate(70, 190, 34) + crate(104, 200, 28) + crate(660, 196, 34) +
        poly('300,0 340,0 430,215 220,215', '#fff6c8', op=.1) + camera_prop(60, 285, 1.0, True) + camera_prop(740, 300, .9) +
        path('M590,205 Q520,260 440,285', '#f6b93b', 2, '5 4') + path('M300,230 Q340,275 380,292', '#ef5350', 2, '5 4') +
        person(150, 255, .8, '#777') + person(690, 262, .8, '#777') + person(300, 300, 1.7, '#f6b93b', 'fight') + person(440, 292, 1.7, '#ef5350', 'fight'))
b = scene(set_)
b += hud('Interval · Warehouse (night)', extra='<span class="pill red">● REC</span><span class="pill">Take 1/3</span><span class="pill gold">₹ 0.16 Cr</span>')
b += at(240, 40, '<div class="card" style="width:230px;text-align:center"><b>Beat 2/4 · Confrontation</b> ' + meter(48, 'g') + '</div>')
cams = ''
for i, (n, sel) in enumerate([('WIDE', 0), ('MEDIUM', 0), ('CLOSE-UP', 1), ('LOW', 0)]):
    cams += f'<div style="width:84px;height:46px;border:2px solid {"#f6b93b" if sel else "#667"};border-radius:6px;background:#1b2230;text-align:center;padding-top:14px;font-weight:700">{n}</div>'
b += at(706, 40, '<div class="col" style="gap:4px">' + cams + '</div>')
b += at(12, 292, '<span class="btn g">⏸</span> <span class="btn g">Auto-Direct</span> <span class="btn g">✕</span>')
b += at(120, 322, '<div style="width:480px;height:14px;border-radius:7px;background:rgba(255,255,255,.18);position:relative"><div style="position:absolute;left:52%;width:14%;top:0;bottom:0;background:rgba(74,222,128,.7);border-radius:7px"></div>'
        '<div style="position:absolute;left:34%;top:-3px;width:4px;height:20px;background:#fff"></div><div style="position:absolute;left:22%;top:-12px;font-size:10px">◆</div><div style="position:absolute;left:58%;top:-12px;font-size:10px">◆</div><div style="position:absolute;left:86%;top:-12px;font-size:10px">◆</div></div>')
b += at(620, 290, '<span class="btn big" style="padding:12px 20px">ACTION</span>')
b += at(330, 150, '<span class="pill grn">MARK! tap now ▸</span>')
b += co(1, 236, 38) + co(2, 700, 38) + co(3, 292, 258) + co(4, 114, 316) + co(5, 614, 288) + co(6, 6, 288) + co(7, 560, 205)
reg('U12', 'Shoot — Direct Mode (Live Take, Moving Characters)', 'U', 'Shooting Floor · Set', 'C · Shoot',
    'The core interactive scene. Characters move dynamically on authored choreography (walk-in, circle, clash, fall, rise); the player live-cuts cameras and hits marks.',
    ['Beat progress; each beat has a mark window and a "best camera" set', 'Four live-cut camera buttons (preview thumbs); cutting to a fitting camera at the right beat scores camera points', 'Hero and villain follow different paths (gold / red dashed trails) generated from the choreography + seeded variation; extras wander and react', 'Timing meter: sweet-spot zone, ◆ = mark pulses; ACTION must land in the zone', 'Pause / Auto-Direct / Exit (exit keeps committed state, uncommitted take is discarded)', 'ACTION: commits the key moment (haptic + flash)', 'Entry path of the secondary character (door) — shows entrances are animated, not static'],
    [(236, 38), (700, 38), (292, 258), (114, 316), (6, 288), (614, 288), (560, 205)],
    'Sends: START_SHOOTING(sceneId, env, cast, cams, seed). Receives: TAKE_COMPLETED(cameraCuts[], marks[], timingAccuracy). Kotlin scores and debits.', 'One take ≈ 40–70 s real time ≈ 1 game day', 'U13 Take Result', b)

# ------------------------------------------------------------------ D01 Choreography top-down
topdown = (rect(0, 0, 800, 360, '#0c1117') + rect(60, 40, 520, 230, '#1b222d', '#3a4659', 2) + ''.join(line(60 + i * 52, 40, 60 + i * 52, 270, '#2a3342', 1) for i in range(1, 10)) +
           rect(70, 120, 40, 40, '#8b5a2b', '#3a2410') + rect(520, 170, 40, 50, '#8b5a2b', '#3a2410') + rect(300, 40, 70, 10, '#cdb88a') + txt(335, 36, 'DOOR A', 8, '#cdb88a', 'middle') +
           circ(335, 80, 12, '#f6b93b') + txt(335, 84, 'H', 11, '#111', 'middle', 800) + circ(470, 110, 12, '#ef5350') + txt(470, 114, 'V', 11, '#111', 'middle', 800) +
           path('M335,92 Q340,150 300,190 T360,215', '#f6b93b', 2, '5 4') + path('M470,122 Q430,170 400,190 T380,225', '#ef5350', 2, '5 4') +
           circ(300, 190, 5, '#fff') + txt(280, 188, '② 8s', 9, '#fff', 'end') + circ(360, 215, 5, '#fff') + txt(372, 218, '③ 18s ◆ MARK', 9, '#fff') + circ(335, 80, 4, '#fff') + txt(346, 70, '① 0–3s walk-in', 9, '#fff') +
           poly('90,255 120,200 150,260', '#2dd4bf', op=.25) + txt(90, 272, 'WIDE', 9, '#2dd4bf') + poly('560,255 540,200 590,240', '#60a5fa', op=.25) + txt(560, 272, 'MEDIUM', 9, '#60a5fa') +
           poly('330,300 310,262 360,262', '#a78bfa', op=.3) + txt(330, 314, 'LOW ANGLE', 9, '#a78bfa', 'middle'))
tl = ''
for i, (n, w, c) in enumerate([('0–3 Entry', 70, '#4b8bd6'), ('3–8 Circle', 110, '#a78bfa'), ('8–18 Clash', 220, '#ef5350'), ('18–30 Resolve', 260, '#4ade80')]):
    x = 70 + sum([70, 110, 220, 260][:i])
    tl += rect(x, 326, w - 3, 20, c, rx=3, op=.8) + txt(x + w / 2, 340, n, 9, '#fff', 'middle', 700)
b = scene(topdown + tl) + at(600, 44, '<div class="card" style="width:190px"><h4>CHOREOGRAPHY DATA</h4>Waypoints: per-role list<br>Clips: WALK_IN · CIRCLE · PUNCH · BLOCK · FALL · RISE<br>Marks: t = 3.0, 12.0, 22.0, 28.0 s<br>Best cams: LOW (entry), MEDIUM (clash), CLOSE (resolve)<br>Variation: ±0.4 m, ±0.3 s from seed</div>')
b += at(600, 200, '<div class="card" style="width:190px"><h4>AI EXTRAS</h4>Crowd reacts on marks; max 8 visible characters on Low tier; far extras = billboards.</div>')
b += co(1, 566, 42) + co(2, 548, 322) + co(3, 292, 18) + co(4, 596, 198)
reg('D01', 'Choreography Plan — "Interval Confrontation" (top-down)', 'D', 'Authoring spec', 'C · Shoot',
    'Design diagram (not a player screen) that shows how a scene is authored so characters move dynamically: waypoints, clips, marks, camera positions and per-beat best cameras.',
    ['Authoring data attached to every scene card (waypoints, clips, marks, best cameras, seed variation)', 'Beat timeline (entry → circle → clash → resolve) = 30 s of authored action', 'Character paths: Hero (gold) and Villain (red) with timestamps and a mark point', 'Extras / crowd rules'],
    [(566, 42), (548, 322), (292, 18), (596, 198)],
    'Stored as JSON/ScriptableObject in content/scenes/*.json (see §8 of the document).', 'Authoring-time only', '—', b)

# ------------------------------------------------------------------ U13 Take result
b = scene(rect(0, 0, 800, 360, '#10151d') + rect(14, 44, 220, 130, '#1b2230', '#556', 1, 6) + rect(14, 150, 220, 24, '#2a2f3b') + person(90, 150, .9, '#f6b93b', 'fight') + person(150, 148, .9, '#ef5350', 'fight') + txt(124, 190, 'replay · tap to scrub', 9, '#93a1b3', 'middle'))
b += hud('Dailies · Interval take 1')
b += at(250, 44, '<div class="card" style="width:300px"><div class="row"><span style="font-size:34px;font-weight:800" class="gold">8.2</span><span class="mut">/ 10 &nbsp;·&nbsp; ★★★★☆ &nbsp; Best so far</span></div>'
        '<div class="mut" style="margin:3px 0">Timing 86 %</div>' + meter(86) + '<div class="mut">Cast fit 78 %</div>' + meter(78) + '<div class="mut">Camera match 70 %</div>' + meter(70) +
        '<div class="mut">Story fit 64 %</div>' + meter(64, 'v') + '<div class="mut">Investment 50 % · Luck +5</div>' + meter(50, 'g') + '</div>')
b += at(570, 44, '<div class="card" style="width:220px"><h4>EDITOR SAYS</h4>"The low-angle on the fall sold it. Hit the mark earlier and it\'s a 9."</div>')
b += at(570, 120, '<div class="card" style="width:220px">Take cost <b>₹ 0.16 Cr</b><br>Reshoot <b class="gold">₹ 0.31 Cr</b> (take 2 of 3)<br>Scenes spent ₹ 0.47 Cr</div>')
b += at(570, 216, '<div class="col"><span class="btn big">Print take ✓</span><span class="btn g">Reshoot ₹ 0.31 Cr</span></div>')
b += at(14, 210, '<div class="card" style="width:220px"><h4>BEST-OF RULE</h4>Stage rating = best of takes (legacy rule unchanged). Take 3 is the last allowed.</div>')
b += co(1, 244, 42) + co(2, 566, 42) + co(3, 566, 118) + co(4, 566, 214) + co(5, 8, 208)
reg('U13', 'Take Result — Dailies (Print / Reshoot)', 'U', 'Shooting Floor · Screening corner', 'C · Shoot',
    'Shows the validated take score with an understandable breakdown, then the Print or Reshoot decision. Score is shown only after Kotlin commits it.',
    ['Final rating 1–10 (same scale as legacy) and the five weighted components', 'Editor one-liner (data-driven hint to improve next take)', 'Cost lines with exact reshoot price (1× → 2× → 3.5×); 5 s undo window after confirm', 'Print (keeps best) or Reshoot (new seed, new choreography variation)', 'Best-of-takes reminder (legacy rule)'],
    [(244, 42), (566, 42), (566, 118), (566, 214), (8, 208)],
    'Receives validated TakeResult from Kotlin; writes SceneTake, ledger SHOOT −cost, advances stage when printed.', 'Reading = 0 days; reshoot = +1 game day of play', 'U11 (next stage) or U12 (reshoot)', b)

# ------------------------------------------------------------------ U14 Classic & Auto-Direct
b = scene(rect(0, 0, 800, 360, '#10151d') + line(400, 40, 400, 330, '#2c3644', 2) + clapper(150, 110, 1.8) + txt(190, 250, '7.4', 40, '#f6b93b', 'middle', 800) +
          person(560, 250, 1.3, '#f6b93b', 'walk') + person(630, 250, 1.3, '#ef5350', 'walk') + path('M520,200 Q600,160 700,200', '#2dd4bf', 2, '4 4'))
b += hud('Classic & Auto-Direct')
b += at(12, 40, '<span class="tag on">Classic</span> <span class="mut">exact legacy random roll (a 1–10 · b 2.5–10 · c 4–10)</span>')
b += at(410, 40, '<span class="tag on">Auto-Direct</span> <span class="mut">scene auto-plays; Kotlin resolves with your skill average</span>')
b += at(110, 290, '<span class="btn big">Shoot</span>') + at(520, 290, '<div class="meter" style="width:200px"><i style="width:70%"></i></div><div class="mut" style="margin-top:3px;text-align:center">Auto-directing… 70 %</div>')
b += at(60, 320, '<span class="mut">Same dailies and Print/Reshoot flow afterwards (U13)</span>')
b += co(1, 6, 38) + co(2, 404, 38) + co(3, 104, 286) + co(4, 514, 286)
reg('U14', 'Shoot — Classic and Auto-Direct Variants', 'U', 'Shooting Floor · Set', 'C · Shoot',
    'The two non-interactive alternatives, kept so parity, accessibility and quick play are preserved. Both still use the 3D set and moving characters as presentation.',
    ['Classic: one Shoot button, claps, number roll — exact legacy distribution (parity tests)', 'Auto-Direct: choreography auto-plays; timing/camera resolved by the player\'s rolling skill average + luck', 'Classic action button', 'Auto-Direct progress; can be cancelled before commit'],
    [(6, 38), (404, 38), (104, 286), (514, 286)],
    'Classic uses GameRng (seeded per movie); Auto-Direct passes mode=AUTO to the bridge.', '1 take ≈ 20–30 s ≈ 0.4 day', 'U13 Take Result', b)
