from lib import *
from reg import reg


def tbl(head, rows, sel=None):
    h = ''.join(f'<th>{x}</th>' for x in head)
    r = ''.join(f'<tr class="{"sel" if i == sel else ""}">' + ''.join(f'<td>{c}</td>' for c in row) + '</tr>' for i, row in enumerate(rows))
    return f'<table><tr>{h}</tr>{r}</table>'


# ------------------------------------------------------------------ N01 consent / sign-in
b = ('<div style="position:absolute;inset:0;background:linear-gradient(#0b1220,#1b2740)"></div>'
     + at(14, 20, '<div class="card" style="width:240px;background:#1f2937;border-radius:16px"><h4>Welcome to Hit & Fut</h4>Offline-first game. No account needed.<br><span class="mut">We store your save on this phone. Optional Google Play Games sync.</span><br><br><span class="btn s">Continue</span></div>')
     + at(274, 20, '<div class="card" style="width:240px;background:#1f2937;border-radius:16px"><h4>Sign in with Play Games?</h4>Cloud save, leaderboards, achievements.<br><span class="mut">Guests can play fully; progress is not restored on a new phone unless signed in.</span><br><br><span class="btn s">Sign in</span> <span class="btn s g">Play as guest</span></div>')
     + at(534, 20, '<div class="card" style="width:250px;background:#1f2937;border-radius:16px"><h4>Allow notifications?</h4>Milestones, weekly settlements, run end, festival slots.<br><span class="mut">Android 13+ runtime permission. Rewarded ads and analytics: none by default.</span><br><br><span class="btn s">Allow</span> <span class="btn s g">Not now</span></div>')
     + at(14, 190, '<div class="card" style="width:770px;background:#1f2937;border-radius:16px"><h4>Consent & Data Safety summary</h4>Data collected: none beyond Play Games sign-in (if used). Optional analytics: <b>off</b>. Real-person likeness: <b>fictional characters</b>. Age rating questionnaire: virtual money only, no real-money gambling.</div>')
     + co(1, 8, 16) + co(2, 268, 16) + co(3, 528, 16) + co(4, 8, 186))
reg('N01', 'Consent, Sign-in & Permissions', 'N', 'First-run dialogs', 'A · Boot & onboarding',
    'Native first-run sequence shown before the Unity world on a fresh install (and from Settings later).',
    ['Welcome and local-first statement', 'Play Games sign-in (optional; guest allowed)', 'Notification permission with purpose text', 'Consent/Data-Safety summary matching the Play Console form'],
    [(8, 16), (268, 16), (528, 16), (8, 186)],
    'Writes: DataStore flags (consentShown, signedIn). No game data.', '0 days', 'U00 → U01', b)

# ------------------------------------------------------------------ N02 data hub home
c = ('<div class="row" style="align-items:stretch">'
     '<div class="nc" style="width:150px"><h4>Wallet</h4><div class="big gold">₹ 12.4 Cr</div><div class="mut">Net worth ₹ 40.1 Cr</div></div>'
     '<div class="nc" style="width:150px"><h4>Studio level</h4><div class="big">Lv 4</div>' + meter(60, 'g') + '<div class="mut">840 / 1,000 XP</div></div>'
     '<div class="nc" style="width:150px"><h4>Hit ratio</h4><div class="row">' + donut(64, [(42, '#4ade80'), (58, '#374151')], '42%') + '</div></div>'
     '<div class="nc" style="width:150px"><h4>Game clock</h4><div class="big">Day 128</div><div class="mut">Mar 8 · Year 1<br>1 min = 1 day</div></div></div>'
     '<div class="row" style="margin-top:6px;align-items:stretch">'
     '<div class="nc" style="width:306px"><h4>Pipeline (2 production slots · 1 running)</h4>' + tbl(['Film', 'Stage', 'Next'], [['Nela Raju', 'Shooting 3/5', 'Set'], ['Veera Simha', 'Promo d4/14', 'Premiere'], ['Raja Nila', 'Run d42', 'Vault wk6 in 3 d']]) + '</div>'
     '<div class="nc" style="width:306px"><h4>While you were away (6 h 12 m = 372 days)</h4>Raja Nila: 6 weeks settled <b class="gold">+₹ 31.2 Cr</b><br>Veera Simha promo ended, Buzz 61<br>Ugadi slot opens in 5 days<br><span class="btn s">Open Vault in game</span></div></div>')
b = native('Data Hub', 'hub', c, fab='<div class="fab">🎮 Back to Studio</div>')
b += co(1, 70, 42) + co(2, 226, 42) + co(3, 382, 42) + co(4, 538, 42) + co(5, 70, 138) + co(6, 382, 138)
reg('N02', 'Data Hub Home', 'N', 'Native · Hub', 'G · Native data hub',
    'Landing page of the native data module (opened from the Lot phone, pause menu or a notification). Landscape two-pane layout with navigation rail.',
    ['Wallet and net worth (Σ ledger)', 'Studio level/XP', 'Hit ratio donut (legacy: rating > 3 ÷ released)', 'World clock and time rule', 'Pipeline table with next action (deep-links back to the exact Unity room)', '"While you were away" summary generated from the engine catch-up'],
    [(70, 42), (226, 42), (382, 42), (538, 42), (70, 138), (382, 138)],
    'Reads: Room (Movie, Ledger, Studio). Sends: ENTER_ROOM deep links.', 'n/a (clock runs)', 'N03–N19 · back to U02', b)

# ------------------------------------------------------------------ N03 film library
c = ('<div class="row"><span class="seg"><span class="on">All</span><span>Ready</span><span>Shot</span><span>Running</span><span>Out</span></span><span class="mut">Sort ▾ Collection</span><span class="pill">🔍 Search</span></div>'
     '<div class="row" style="margin-top:6px;align-items:flex-start"><div class="nc" style="width:490px">' +
     tbl(['', 'Film', 'Genre', 'State', 'Verdict', 'Budget', 'Collection', 'P/L'], [
         ['🎞', 'Raja Nila', 'Drama', 'RUNNING d42', '<span class="grn">SUPER HIT</span>', '₹ 9 Cr', '₹ 38.2 Cr', '<span class="grn">+29 Cr</span>'],
         ['🎞', 'Veera Simha', 'Action', 'SCHEDULED', 'HIT', '₹ 6 Cr', '—', '—'],
         ['🎞', 'Nela Raju', 'Action', 'SHOOTING 3/5', '—', '₹ 4 Cr', '—', '—'],
         ['🎞', 'Prema Katha', 'Romance', 'OUT', '<span class="red">FLOP</span>', '₹ 3 Cr', '₹ 1.9 Cr', '<span class="red">−1.1 Cr</span>'],
         ['🎞', 'Pallavi', 'Family', 'OUT', 'AVERAGE', '₹ 2 Cr', '₹ 2.2 Cr', '+0.2 Cr']], 0) +
     '</div><div class="nc" style="width:230px"><h4>Preview</h4><div class="row">' + poster_thumb(70, 105, 'RAJA NILA', '#14532d', '#86efac', 'SH') + '<div>Day 42 · 296 centres<br>Wk 6 settles in 3 d<br><span class="btn s">Open report</span><br><span class="btn s g">Walk to Box Office</span></div></div></div></div>')
b = native('Film Library', 'lib', c)
b += co(1, 70, 44) + co(2, 118, 66) + co(3, 560, 66)
reg('N03', 'Film Library', 'N', 'Native · Library', 'G · Native data hub',
    'All films in all states with filter, sort and search (replaces mydata / myreleaseddata / readyfor* lists).',
    ['State filter segments and sort/search', 'Table: state, verdict, budget, collection, P/L; row = film', 'Preview pane with poster and deep links (report / walk to the room)'],
    [(70, 44), (118, 66), (560, 66)],
    'Reads: Room (Movie, ReleasePlan, Ledger).', 'n/a', 'N04 Film Report', b)

# ------------------------------------------------------------------ N04 film report
c = ('<div class="row" style="align-items:stretch">'
     '<div class="nc" style="width:150px">' + poster_thumb(90, 135, 'RAJA NILA', '#14532d', '#86efac', 'SH') + '<div><b>SUPER HIT</b> · 4.21 ★<br><span class="mut">Reviews 4.25 / 4.0 / 4.5</span></div></div>'
     '<div class="nc" style="width:300px"><h4>Collection curve (Σ)</h4>' + linechart(280, 90, [.02, .1, .2, .33, .45, .56, .66, .74, .81, .86, .9], '#f6b93b') + '<div class="mut">Day 0 → 120 · total ₹ 62.4 Cr</div></div>'
     '<div class="nc" style="width:260px"><h4>Cost breakdown</h4>' + bars(240, 70, [.55, .25, .1, .05, .05], ['#60a5fa', '#a78bfa', '#f6b93b', '#2dd4bf', '#ef5350'], ['Cast', 'Shoot', 'Post', 'Promo', 'Centres']) + '<div class="mut">Spent ₹ 9.1 Cr · Profit <b class="grn">₹ 53 Cr</b></div></div></div>'
     '<div class="row" style="margin-top:6px;align-items:stretch"><div class="nc" style="width:306px"><h4>Cast & crew credits</h4>Director Raghav V.* · Hero Arjun K.* · Heroine Meera S.*<br>Music Ravi Teja M. · Cine A. Naidu · Editor M. Prasad<br><span class="mut">Rate/rating change: ▲ 3.5 each</span></div>'
     '<div class="nc" style="width:300px"><h4>Production timeline (game days)</h4>' + bars(280, 40, [.12, .25, .1, .5, .15], ['#4b8bd6', '#d65b8b', '#a78bfa', '#f6b93b', '#4ade80'], ['Dev 4', 'Shoot 7', 'Edit 3', 'Promo 14', 'Run 120']) + '</div></div>')
b = native('Film Report · Raja Nila', 'lib', c, actions='<span class="btn s g">Share</span>')
b += co(1, 70, 44) + co(2, 226, 44) + co(3, 534, 44) + co(4, 70, 154) + co(5, 380, 154)
reg('N04', 'Film Report (Graphs)', 'N', 'Native · Library', 'G · Native data hub',
    'Full report for one film with graphs (replaces movie.php): result, curves, cost breakdown, credits and the production timeline in game days.',
    ['Poster, verdict, stars, review triplet r1–r3', 'Cumulative collection curve (from bucket model, to max day)', 'Stacked cost breakdown: cast, shoot, post, promo, centres', 'Credits with re-pricing deltas', 'Production timeline (days per phase)'],
    [(70, 44), (226, 44), (534, 44), (70, 154), (380, 154)],
    'Reads: Movie, ReleasePlan.bucketsJson, SceneTake, PostProduction, PromoCampaign, Ledger.', 'n/a', 'N05 Run Analytics', b)

# ------------------------------------------------------------------ N05 run analytics
c = ('<div class="row" style="align-items:stretch"><div class="nc" style="width:370px"><h4>Daily collection (₹ L) — day 0…120</h4>' + linechart(350, 96, [.3, .6, .9, 1, .8, .6, .55, .5, .42, .36, .3, .22, .18, .12, .1], '#4ade80') + '</div>'
     '<div class="nc" style="width:260px"><h4>Centres by milestone</h4>' + stepchart(240, 96, [1, .9, .7, .55, .45, .3, .2, .1]) + '</div></div>'
     '<div class="row" style="margin-top:6px;align-items:stretch"><div class="nc" style="width:370px"><h4>Weekly settlements (₹ Cr)</h4>' + bars(350, 60, [.95, .8, .62, .5, .42, .34, .27, .2, .15], ['#f6b93b'] * 9, ['W1', 'W2', 'W3', 'W4', 'W5', 'W6', 'W7', 'W8', 'W9']) + '</div>'
     '<div class="nc" style="width:260px"><h4>Buzz vs verdict</h4>' + linechart(240, 60, [.1, .3, .46, .62, .75, .7, .6, .5], '#a78bfa') + '<div class="mut">Hype gap 0 → no week-2 penalty</div></div></div>')
b = native('Run Analytics · Raja Nila', 'lib', c)
b += co(1, 70, 44) + co(2, 450, 44) + co(3, 70, 160) + co(4, 450, 160)
reg('N05', 'Run Analytics', 'N', 'Native · Library', 'G · Native data hub',
    'Box-office analytics for a running or finished film (opened from U26).',
    ['Daily collection from interpolated buckets', 'Centres step chart (legacy milestone drops)', 'Weekly settlement bars (each = one ledger entry)', 'Buzz curve and hype-gap indicator'],
    [(70, 44), (450, 44), (70, 160), (450, 160)],
    'Reads: engine runState(day) snapshots + Ledger.', 'Live: refreshes every game day (60 s)', 'U26', b)

# ------------------------------------------------------------------ N06 talent catalogue
c = ('<div class="row"><span class="seg"><span>Dir</span><span class="on">Actor</span><span>Actress</span><span>Writer</span><span>Music</span><span>Cine</span><span>Editor</span><span>Producers</span></span></div>'
     '<div class="row" style="margin-top:4px"><span class="pill">🔍 Search</span><span class="tag on">Available</span><span class="tag">Flop-only</span><span class="tag">All</span><span class="tag">A</span><span class="tag">B</span><span class="tag">C</span><span class="mut">Sort ▾ rating</span></div>'
     '<div class="nc" style="margin-top:6px">' + tbl(['Name', 'Gr', 'Rating', 'Rate', 'P/L', 'Films', 'Hits', 'Trend'], [
         ['Arjun K.', 'A', '★★★★☆', '₹ 18 Cr', '<span class="grn">+120 Cr</span>', '8', '5', '<span class="grn">▲</span>'],
         ['Vikram R.', 'A', '★★★★☆', '₹ 25 Cr', '<span class="grn">+60 Cr</span>', '9', '4', '▬'],
         ['Surya T.', 'B', '★★★☆☆', '₹ 4 Cr', '<span class="grn">+9 Cr</span>', '3', '1', '<span class="grn">▲</span>'],
         ['Nani P.', 'B', '★★☆☆☆', '₹ 2 Cr', '<span class="red">−3 Cr</span>', '4', '0', '<span class="red">▼</span>'],
         ['Rahul D.', 'C', '★☆☆☆☆', '₹ 0.6 Cr', '+0.2 Cr', '1', '0', '▬']], 0) + '</div>')
b = native('Talent Catalogue', 'tal', c, actions='<span class="btn s g">Pick for film</span>')
b += co(1, 70, 44) + co(2, 70, 70) + co(3, 70, 106)
reg('N06', 'Talent Catalogue', 'N', 'Native · Talent', 'G · Native data hub',
    'Data-heavy browser for all seven roles + producers (replaces list*.php). Also opened from the Casting Hall to sort/filter and return picked IDs.',
    ['Role tabs (8 lists)', 'Availability filter (Pending/Flop/All per legacy), grade chips, search, sort', 'Sortable table with rating, rate, P/L (computed live), films, hits, trend arrow'],
    [(70, 44), (70, 70), (70, 106)],
    'Reads: CrewSeed + CrewState. Returns CAST_SELECTED to Unity when opened from U05.', 'n/a', 'N07 Talent Profile', b)

# ------------------------------------------------------------------ N07 talent profile
c = ('<div class="row" style="align-items:stretch"><div class="nc" style="width:150px"><div style="width:90px;height:90px;border-radius:50%;background:#e8c9a6;margin:0 auto"></div><div class="b" style="text-align:center">Arjun K.</div><div class="mut" style="text-align:center">Actor · Grade A · fictional</div></div>'
     '<div class="nc" style="width:260px"><h4>Rate trend (₹ Cr)</h4>' + linechart(240, 80, [.2, .25, .3, .42, .5, .6, .75], '#60a5fa') + '</div>'
     '<div class="nc" style="width:150px"><h4>Results</h4>' + donut(80, [(5, '#4ade80'), (2, '#f6b93b'), (1, '#ef5350')], '8') + '</div>'
     '<div class="nc" style="width:70px"><h4>Hit %</h4><div class="big">62%</div></div></div>'
     '<div class="nc" style="margin-top:6px"><h4>Filmography</h4>' + tbl(['Film', 'Role', 'Verdict', 'Collection', 'Rating Δ'], [['Raja Nila', 'Hero', 'SUPER HIT', '₹ 62 Cr', '▲ +3.5'], ['Prema Katha', 'Hero', 'FLOP', '₹ 1.9 Cr', '▼ −3']]) + '</div>')
b = native('Talent Profile', 'tal', c)
b += co(1, 70, 44) + co(2, 232, 44) + co(3, 496, 44) + co(4, 70, 168)
reg('N07', 'Talent Profile', 'N', 'Native · Talent', 'G · Native data hub',
    'One person\'s career: rate trend, result distribution, hit ratio, filmography (replaces actor.php, director.php …).',
    ['Portrait (fictional) and grade', 'Rate trend chart', 'Result donut and hit ratio', 'Filmography with per-film rating change'],
    [(70, 44), (232, 44), (496, 44), (70, 168)],
    'Reads: CrewState history, CastCredit, Movie.', 'n/a', 'N06', b)

# ------------------------------------------------------------------ N08 stats
c = ('<div class="row" style="align-items:stretch"><div class="nc kpi" style="width:140px"><small>Released</small><div class="big">12</div></div><div class="nc kpi" style="width:140px"><small>Hit ratio</small><div class="big">42%</div></div>'
     '<div class="nc kpi" style="width:140px"><small>Lifetime profit</small><div class="big grn">₹ 96 Cr</div></div><div class="nc kpi" style="width:140px"><small>Best</small><div class="big">INDUSTRY HIT</div></div></div>'
     '<div class="row" style="margin-top:6px;align-items:stretch"><div class="nc" style="width:306px"><h4>Verdict distribution</h4>' + bars(286, 70, [.1, .15, .5, .3, .4, .5, .35, .2, .1, .05], ['#ef5350'] * 3 + ['#f6b93b'] * 3 + ['#4ade80'] * 4, ['DIS', 'UF', 'FL', 'BA', 'AV', 'AA', 'HIT', 'SH', 'BB', 'IH']) + '</div>'
     '<div class="nc" style="width:306px"><h4>Profit per film (₹ Cr)</h4>' + bars(286, 70, [.3, .5, .2, .6, .8, .4, .9, .7], ['#60a5fa'] * 8, ['1', '2', '3', '4', '5', '6', '7', '8']) + '</div></div>'
     '<div class="nc" style="margin-top:6px"><h4>By genre</h4>Action ▮▮▮▮▮▮ 6 films · Drama ▮▮▮▮ 4 · Romance ▮▮ 2 <span class="mut">(hit % shown on tap)</span></div>')
b = native('Studio Stats', 'sta', c)
b += co(1, 70, 44) + co(2, 70, 130) + co(3, 382, 130) + co(4, 70, 232)
reg('N08', 'Studio Stats (Graphs)', 'N', 'Native · Stats', 'G · Native data hub',
    'Producer-level KPIs and charts (replaces mydata/proddata/userdashboardAjax).',
    ['KPI tiles', 'Verdict distribution (10 tiers)', 'Profit per film', 'Genre breakdown'],
    [(70, 44), (70, 130), (382, 130), (70, 232)],
    'Reads: Movie aggregates (Room queries).', 'n/a', 'N13 Leaderboards', b)

# ------------------------------------------------------------------ N09 finance
c = ('<div class="row" style="align-items:stretch"><div class="nc" style="width:320px"><h4>Balance over game days</h4>' + linechart(300, 80, [.1, .15, .1, .2, .35, .3, .5, .6, .72, .8], '#f6b93b') + '</div>'
     '<div class="nc" style="width:300px"><h4>Income by stream (₹ Cr)</h4>' + bars(280, 80, [.9, .1, .08, .02], ['#f6b93b', '#a78bfa', '#2dd4bf', '#60a5fa'], ['Theatrical', 'Music', 'TV/OTT', 'Rewards']) + '</div></div>'
     '<div class="nc" style="margin-top:6px"><div class="row"><h4 style="margin:0">Ledger</h4><span class="tag on">All</span><span class="tag">Cast</span><span class="tag">Shoot</span><span class="tag">Promo</span><span class="tag">Collect</span><span class="btn s g">Export CSV</span></div>' +
     tbl(['Day', 'Type', 'Film', 'Amount', 'Key'], [['128', 'COLLECT wk6', 'Raja Nila', '<span class="grn">+₹ 3.2 Cr</span>', 'C:raja:6'], ['126', 'PROMO web', 'Veera Simha', '<span class="red">−₹ 12 L</span>', 'P:v:web'], ['121', 'CENTRES', 'Veera Simha', '<span class="red">−₹ 1.6 Cr</span>', 'X:v:1'], ['120', 'REWARD daily', '—', '+₹ 5 L', 'R:d120']]) + '</div>')
b = native('Finance · Ledger & P/L', 'fin', c)
b += co(1, 70, 44) + co(2, 400, 44) + co(3, 70, 150)
reg('N09', 'Finance — Ledger & P/L (Graphs)', 'N', 'Native · Finance', 'G · Native data hub',
    'Auditable money view: every wallet change is a ledger entry (balance = Σ). Replaces the legacy opaque balance.',
    ['Balance chart over game days', 'Income by stream (theatrical vs ancillary vs rewards)', 'Filterable ledger table with idempotency key and CSV export'],
    [(70, 44), (400, 44), (70, 150)],
    'Reads: LedgerEntry, RevenueSettlement.', 'n/a', '—', b)

# ------------------------------------------------------------------ N10 news
items = [('Day 128', 'Raja Nila crosses ₹ 38 Cr in 296 centres', '🏆'), ('Day 120', 'Veera Simha announced for Ugadi release', '📣'), ('Day 112', 'Rival "Maha Yodha" books Dasara slot', '⚔'), ('Day 101', 'Raghav V. rate up 3.5 % after HIT', '📈')]
c = '<div class="col">' + ''.join(f'<div class="nc row"><span style="font-size:18px">{i}</span><div><b>{t}</b><br><span class="mut">{d}</span></div><span class="btn s g" style="margin-left:auto">Open</span></div>' for d, t, i in items) + '</div>'
b = native('News Feed', 'more', c) + co(1, 70, 44) + co(2, 650, 44)
reg('N10', 'News Feed', 'N', 'Native · More', 'G · Native data hub',
    'Local generated news (replaces global tolly_news) with deep links to films, talent and slots; capped at 200 items.',
    ['News card: day stamp, headline, icon by type (release, award, rival, rate change)', 'Deep-link actions'],
    [(70, 44), (650, 44)],
    'Reads: NewsItem. Written by engine events.', 'n/a', '—', b)

# ------------------------------------------------------------------ N11 theatres
c = ('<div class="row" style="align-items:stretch"><div class="nc" style="width:200px"><h4>Cities (530)</h4>🔍<br>Hyderabad 61<br><b class="gold">Vijayawada 61</b><br>Vizag 53<br>Guntur 47<br>…</div>'
     '<div class="nc" style="width:420px"><h4>Vijayawada · 61 theatres · film: Raja Nila (25-day list: 28)</h4>' + tbl(['Code', 'Theatre', 'Capacity', 'In list'], [['TH2018…', 'Sri Lakshmi', '620', '✔ 100 d'], ['TH2018…', 'Raj Yuvraj', '440', '✔ 50 d'], ['TH2018…', 'Gandhi Nagar', '310', '✔ 25 d'], ['TH2018…', 'Apsara', '280', '—']]) + '<div class="mut">Lists regenerated from theatreSeed</div></div></div>'
     '<div class="nc" style="margin-top:6px"><h4>Milestone filter</h4>' + tags(['25 d', '50 d', '75 d', '100 d', '150 d', '175 d'], ('25 d',)) + '</div>')
b = native('Theatre Explorer', 'more', c) + co(1, 70, 44) + co(2, 280, 44) + co(3, 70, 202)
reg('N11', 'Theatre Explorer', 'N', 'Native · More', 'G · Native data hub',
    'Browse 1,346 theatres by city and see which theatres a film runs in at each milestone (replaces thInfo.php).',
    ['City list with counts', 'Theatre table with membership in the selected milestone list (nested subsets)', 'Milestone filter'],
    [(70, 44), (280, 44), (70, 202)],
    'Reads: Theatre assets + deterministic regeneration from ReleasePlan.theatreSeed.', 'n/a', '—', b)

# ------------------------------------------------------------------ N12 poster gallery
c = ('<div class="row" style="align-items:flex-start">' + ''.join(f'<div class="nc" style="width:122px;text-align:center">{poster_thumb(80, 120, t, c1, c2, bg)}<div class="mut">{lab}</div></div>' for t, c1, c2, bg, lab in [
    ('RAJA NILA', '#14532d', '#86efac', 'SH', 'Main'), ('RAJA NILA', '#1e3a8a', '#38bdf8', '25 d', '25 days'), ('RAJA NILA', '#7c2d12', '#f59e0b', '50 d', '50 days'), ('NELA RAJU', '#4c1d95', '#a78bfa', '', 'Main'), ('PALLAVI', '#831843', '#f9a8d4', '', 'Main')]) + '</div>'
     '<div class="row" style="margin-top:6px"><span class="btn s">Share</span><span class="btn s g">Save to Photos</span><span class="btn s g">Regenerate look</span></div>')
b = native('Poster Gallery', 'lib', c) + co(1, 70, 44) + co(2, 70, 218)
reg('N12', 'Poster Gallery', 'N', 'Native · Library', 'G · Native data hub',
    'Saved posters and milestone variants; share via Android share sheet (replaces share.php).',
    ['Grid of main + milestone posters', 'Share / save / regenerate (re-opens U23 for a new look)'],
    [(70, 44), (70, 218)],
    'Reads: PosterAsset (PNG in app-private storage via FileProvider).', 'n/a', 'U23', b)

# ------------------------------------------------------------------ N13 leaderboards & achievements
c = ('<div class="row" style="align-items:stretch"><div class="nc" style="width:300px"><h4>Leaderboards (Play Games)</h4>' + tbl(['#', 'Player', 'Lifetime collection'], [['1', 'Ravi_M', '₹ 4,210 Cr'], ['2', 'FilmFan', '₹ 3,880 Cr'], ['34', '<b>You</b>', '₹ 96 Cr']], 2) + '<div class="mut">Weekly · All-time · Best single film</div></div>'
     '<div class="nc" style="width:320px"><h4>Achievements 14/40</h4>' + ''.join(f'<div class="row"><span>{i}</span><span>{n}</span><span style="margin-left:auto" class="mut">{p}</span></div>' for i, n, p in [('🏆', 'First Industry Hit', '0/1'), ('🎬', '10 films released', '6/10'), ('💰', '₹ 1000 Cr lifetime', '96/1000'), ('🎭', 'Proven pair ×3', '2/3')]) + '</div></div>')
b = native('Leaderboards & Achievements', 'sta', c) + co(1, 70, 44) + co(2, 372, 44)
reg('N13', 'Leaderboards & Achievements', 'N', 'Native · Stats', 'G · Native data hub',
    'Cross-player comparison replaces alldata/allcollections. Scores come only from the engine (never from UI values).',
    ['Play Games leaderboards (weekly/all-time/best film)', 'Achievement list with progress mirrored to PGS'],
    [(70, 44), (372, 44)],
    'Reads/writes PGS; local fallback "Industry Records" when guest.', 'n/a', '—', b)

# ------------------------------------------------------------------ N14 rewards
days = ''.join(f'<div class="nc" style="width:70px;text-align:center;{"border-color:#f6b93b" if i == 3 else ""}"><span class="mut">Day {i+1}</span><br>₹ {5*(i+1)} L<br>{"✔" if i < 3 else ("●" if i == 3 else "○")}</div>' for i in range(7))
c = ('<div class="nc"><h4>Daily bonus (streak 4)</h4><div class="row">' + days + '</div></div>'
     '<div class="row" style="margin-top:6px;align-items:stretch"><div class="nc" style="width:306px"><h4>Share-card bonus (replaces unlimited earn)</h4>Share a poster card → <b>₹ 10 L</b>, max 1 / 3 game days<br><span class="btn s">Share</span></div>'
     '<div class="nc" style="width:306px"><h4>Fast-forward tickets</h4>🎟 ×1 skips up to 7 days of one film\'s run<br>1 free per day · more via optional rewarded video<br><span class="btn s g">Watch video (optional)</span></div></div>')
b = native('Rewards', 'more', c) + co(1, 70, 44) + co(2, 70, 130) + co(3, 382, 130)
reg('N14', 'Rewards', 'N', 'Native · More', 'G · Native data hub',
    'Replaces earn.php (unlimited ₹1 L–1 Cr per click) with capped, auditable rewards; also issues Fast-forward tickets for the 1 min/day pacing.',
    ['7-day streak calendar', 'Share-card bonus with cooldown', 'Fast-forward tickets (free daily, optional rewarded video)'],
    [(70, 44), (70, 130), (382, 130)],
    'Writes: RewardClaim (idempotent by day), ledger REWARD.', 'Cooldowns in game days', '—', b)

# ------------------------------------------------------------------ N15 profile
c = ('<div class="row" style="align-items:stretch"><div class="nc" style="width:200px;text-align:center"><div style="width:70px;height:90px;background:#4b8bd6;border-radius:35px 35px 6px 6px;margin:0 auto"></div><b>Sri Krishna</b><br><span class="mut">Avatar: Classic · Banner: gold</span><br><span class="btn s g">Change avatar</span></div>'
     '<div class="nc" style="width:420px"><h4>Studio</h4>Banner text <div class="card" style="padding:3px 6px">Sri Vigneswara Arts</div><br>Level 4 · 840 XP · Member since Day 1<br>Films 12 · Hits 5 · Lifetime ₹ 96 Cr<br><span class="btn s">Save</span></div></div>')
b = native('Producer Profile', 'more', c) + co(1, 70, 44) + co(2, 280, 44)
reg('N15', 'Producer Profile', 'N', 'Native · More', 'G · Native data hub',
    'Studio banner text and avatar (replaces myprofile.php).',
    ['Avatar preview (re-selects the 3D avatar used in transitions)', 'Banner text and lifetime summary'],
    [(70, 44), (280, 44)],
    'Writes: StudioProfile, AvatarProfile.', 'n/a', '—', b)

# ------------------------------------------------------------------ N16 settings
c = ('<div class="row" style="align-items:flex-start"><div class="col" style="width:306px"><div class="nc"><h4>Shooting</h4>Mode <span class="seg"><span>Classic</span><span class="on">Direct</span><span>Auto</span></span><br>Timing window <span class="seg"><span>Easy</span><span class="on">Normal</span><span>Pro</span></span><br>Haptics <span class="sw"></span> · Reduce motion <span class="sw off"></span></div>'
     '<div class="nc"><h4>Time</h4>Clock: <b>1 min = 1 game day</b> (fixed)<br>Payout <span class="seg"><span class="on">Weekly</span><span>At end</span></span><br>Notifications: milestones <span class="sw"></span> settlements <span class="sw"></span></div></div>'
     '<div class="col" style="width:306px"><div class="nc"><h4>Graphics & audio</h4>Quality <span class="seg"><span>Low</span><span class="on">Med</span><span>High</span></span> FPS <span class="seg"><span class="on">30</span><span>60</span></span><br>Music ▬▬▬▬▬ · SFX ▬▬▬▬ · Ambience ▬▬▬</div>'
     '<div class="nc"><h4>General</h4>Guided auto-walk <span class="sw"></span><br>Language <span class="seg"><span class="on">English</span><span>తెలుగు</span></span><br>Poster language independent</div></div></div>')
b = native('Settings', 'more', c) + co(1, 70, 44) + co(2, 70, 148) + co(3, 382, 44) + co(4, 382, 148)
reg('N16', 'Settings', 'N', 'Native · More', 'G · Native data hub',
    'All preferences; the clock rule itself is not configurable (design constant) so that leaderboards stay comparable.',
    ['Shooting mode, timing window, haptics, reduce-motion', 'Time info, payout mode, notification toggles', 'Graphics tier, FPS, audio mix', 'Guided walk, language'],
    [(70, 44), (70, 148), (382, 44), (382, 148)],
    'Writes: DataStore; pushes SETTINGS_CHANGED to Unity.', 'n/a', '—', b)

# ------------------------------------------------------------------ N17 sync & backup
c = ('<div class="row" style="align-items:flex-start"><div class="nc" style="width:360px"><h4>Sync & Backup</h4>Google Play Games <b class="grn">● Signed in</b><br>Cloud save <b class="grn">● Up to date · 2 min ago</b> <span class="btn s">Sync now</span><br>Device backup: Auto Backup ON (nightly)<br>Export save file <span class="btn s g">Export</span> Import <span class="btn s g">Import</span><br>Conflicts: <span class="seg"><span class="on">Ask me</span><span>Auto-merge</span></span><br><span class="mut">Snapshot 0.4 MB of 3 MB cloud limit</span></div>'
     '<div class="nc" style="width:260px;border-color:#f59e0b"><h4>Conflict found</h4>This device: <b>Day 128 · 12 films</b><br>Cloud: <b>Day 119 · 11 films</b><br><span class="mut">Ledger entries merge by id (no money lost)</span><br><span class="btn s">Merge</span> <span class="btn s g">Use cloud</span> <span class="btn s g">Keep device</span></div></div>')
b = native('Sync & Backup', 'more', c) + co(1, 70, 44) + co(2, 440, 44)
reg('N17', 'Sync & Backup (with Conflict Resolver)', 'N', 'Native · More', 'G · Native data hub',
    'Storage layers L1–L4 from the base design, surfaced to the player, plus the conflict dialog.',
    ['Status for Play Games, Saved Games, Auto Backup, export/import and snapshot size', 'Conflict resolver: merge ledger by id, movies by rev, or choose a side; previous cloud slot kept'],
    [(70, 44), (440, 44)],
    'Reads/writes: SaveMetadata, PGS Saved Games, SAF file.', 'n/a', '—', b)

# ------------------------------------------------------------------ N18 notifications & widget
c = ('<div class="row" style="align-items:flex-start"><div class="col" style="width:370px">'
     '<div class="nc"><b>Hit & Fut</b> · now<br>🏆 Raja Nila: Week 6 settled <b class="gold">+₹ 3.2 Cr</b></div>'
     '<div class="nc"><b>Hit & Fut</b> · 2 h<br>📣 Veera Simha premieres tomorrow (Fri Mar 28)</div>'
     '<div class="nc"><b>Hit & Fut</b> · 5 h<br>🎟 Silver jubilee reached — poster unlocked</div></div>'
     '<div class="nc" style="width:230px;border-radius:22px"><h4>Home-screen widget (Glance)</h4><b>Raja Nila</b> · Day 42<br><span class="gold" style="font-size:16px;font-weight:800">₹ 38.24 Cr</span><br><span class="mut">296 centres · wk6 in 3 d</span><br>' + linechart(200, 30, [.2, .5, .7, .85, .95], '#4ade80') + '</div></div>')
b = native('Notifications & Widget', 'more', c) + co(1, 70, 44) + co(2, 450, 44)
reg('N18', 'Notifications & Home Widget', 'N', 'Android system surfaces', 'G · Native data hub',
    'Out-of-game touchpoints: WorkManager notifications (weekly settlement, milestones, run end, festival slots) and a Glance widget. Time-driven because the world clock runs while the app is closed.',
    ['Notification types; tapping deep-links to the exact room via ENTER_ROOM', 'Box-Office widget (latest running film)'],
    [(70, 44), (450, 44)],
    'Reads: engine run state computed on demand from timestamps.', 'Triggers at day boundaries (every 60 s of game time, batched)', 'U26 / U27', b)

# ------------------------------------------------------------------ N19 about
c = ('<div class="row" style="align-items:flex-start"><div class="nc" style="width:306px"><h4>About</h4>Hit & Fut v2.0 · build 1<br>Engine parity: legacy-web ✔ (config hash a1b2…)<br>Unity LTS pinned · Kotlin core 1.x<br><span class="btn s g">Licenses</span> <span class="btn s g">Credits</span></div>'
     '<div class="nc" style="width:306px"><h4>Privacy & data</h4>Local-first; no custom server<br>Play Games only if signed in<br><span class="btn s g">Privacy policy</span> <span class="btn s g">Data Safety</span><br><span class="btn s r">Delete all local data</span></div></div>'
     '<div class="nc" style="margin-top:6px"><h4>Debug build only</h4>Content validator · Economy simulator · Bridge log</div>')
b = native('About, Credits & Privacy', 'more', c) + co(1, 70, 44) + co(2, 382, 44) + co(3, 70, 162)
reg('N19', 'About, Credits, Privacy & Diagnostics', 'N', 'Native · More', 'G · Native data hub',
    'Compliance surface: version, licences and asset credits, privacy and data deletion; debug-only diagnostics.',
    ['Version, parity hash, third-party licences', 'Privacy links and data deletion', 'Developer diagnostics (build-flavour gated)'],
    [(70, 44), (382, 44), (70, 162)],
    'Reads: build config. Delete writes: wipes Room + DataStore.', 'n/a', '—', b)
