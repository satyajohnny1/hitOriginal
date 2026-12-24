#!/usr/bin/env python3
"""Legacy extractor: reads the reference PHP/SQL in `old/` and writes machine-readable game data into `v2-app/content/`.

Nothing is hand-copied: every number comes from parsing the source. Re-running is deterministic.
Usage:  python3 extract.py            (writes content/*.json, docs/parity/extraction-report.md)
Private (not committed) output: tools/legacy-extractor/private/real-names.json  (real -> derived name mapping, decision A3)
"""
import re, json, os, sys, hashlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]          # repo root
OLD = ROOT / 'old'
OUT = ROOT / 'v2-app' / 'content'
REPORT = ROOT / 'v2-app' / 'docs' / 'parity' / 'extraction-report.md'
PRIVATE = Path(__file__).resolve().parent / 'private'
for d in (OUT, REPORT.parent, PRIVATE):
    d.mkdir(parents=True, exist_ok=True)

report = []
def note(s): report.append(s)

def read(p): return (OLD / p).read_text(encoding='utf-8', errors='replace')

def num(s):
    f = float(s)
    return int(f) if f == int(f) and '.' not in s else f

# ------------------------------------------------------------------ SQL seed
def parse_tuples(block):
    """Parse SQL VALUES tuples: (1, 'a''b', 3.5, NULL), ..."""
    rows, i, n = [], 0, len(block)
    while i < n:
        if block[i] != '(':
            i += 1; continue
        i += 1; row = []; cur = ''; inq = False; was_str = False
        while i < n:
            ch = block[i]
            if inq:
                if ch == '\\' and i + 1 < n: cur += block[i + 1]; i += 2; continue
                if ch == "'" and i + 1 < n and block[i + 1] == "'": cur += "'"; i += 2; continue
                if ch == "'": inq = False; i += 1; continue
                cur += ch; i += 1; continue
            if ch == "'": inq = True; was_str = True; i += 1; continue
            if ch in ',)':
                v = cur.strip()
                if was_str: row.append(cur)
                elif v.upper() == 'NULL': row.append(None)
                else:
                    try: row.append(num(v))
                    except ValueError: row.append(v)
                cur = ''; was_str = False
                i += 1
                if ch == ')': break
                continue
            cur += ch; i += 1
        rows.append(row)
    return rows

def sql_inserts(text, table):
    out = []
    for m in re.finditer(r'INSERT INTO `?%s`?[^V]*VALUES(.*?);\s*(?=\n|$)' % re.escape(table), text, re.S):
        out += parse_tuples(m.group(1))
    return out

# ------------------------------------------------------------------ name derivation (decision A3)
SYL = ['ra', 'ma', 'ni', 'sha', 'ka', 'vi', 'na', 'ya', 'ta', 've', 'su', 'dha', 'ha', 'ja', 'pa', 'la', 'mi', 'ri', 'sa', 'gu', 'bha', 'ke', 'ro', 'ti', 'nu', 'da', 'me', 'lo', 'pri', 'kri']
VOW = ['a', 'e', 'i', 'o', 'u', 'a', 'i']
END_V = ['ya', 'ni', 'ka', 'ra', 'vi', 'ta', 'na', 'sha', 'la']                # used when the original token ends with a vowel
END_C = ['sh', 'ram', 'raj', 'nath', 'kar', 'dev', 'n', 't', 'nd', 'mar']       # used when it ends with a consonant

def lev(a, b):
    p = list(range(len(b) + 1))
    for i, ca in enumerate(a, 1):
        c = [i]
        for j, cb in enumerate(b, 1):
            c.append(min(p[j] + 1, c[j - 1] + 1, p[j - 1] + (ca != cb)))
        p = c
    return p[-1]

def derive_token(tok, seed, attempt=0):
    if re.fullmatch(r'(?:[A-Za-z]\.)+', tok) or len(tok) <= 2:
        return tok                                    # initials stay
    h = hashlib.sha256(f'{seed}|{tok}|{attempt}'.encode()).digest()
    target = max(5, len(tok) + (h[0] % 3) - 1)
    vowel_end = tok[-1].lower() in 'aeiou'
    first = tok[0].upper()
    body = first + (VOW[h[1] % len(VOW)] if first.lower() not in 'aeiou' else SYL[h[1] % len(SYL)])
    ends = END_V if vowel_end else END_C
    ending = ends[h[2] % len(ends)]
    k = 3
    while len(body) + len(ending) < target - 1:
        body += SYL[h[k % len(h)] % len(SYL)]; k += 1
    if body[-1] not in 'aeiou':
        body += VOW[h[k % len(h)] % len(VOW)]
    new = body + ending
    return new[0].upper() + new[1:].lower()

def derive_name(real, used):
    for attempt in range(40):
        toks = [t for t in real.strip().split() if t]
        new = ' '.join(derive_token(t, real, attempt) for t in toks)
        far = all(lev(a.lower(), b.lower()) >= max(3, int(len(a) * .5)) for a, b in zip(toks, new.split(' '))
                  if not (re.fullmatch(r'(?:[A-Za-z]\.)+', a) or len(a) <= 2))
        if far and new.lower() != real.lower() and new not in used:
            used.add(new); return new
    raise RuntimeError('cannot derive name for ' + real)

# ------------------------------------------------------------------ crew + theatres
ROLES = [('tolly_director', 'DIRECTOR'), ('tolly_actor', 'ACTOR'), ('tolly_actress', 'ACTRESS'), ('tolly_writer', 'WRITER'),
         ('tolly_music', 'MUSIC'), ('tolly_cine', 'CINE'), ('tolly_editor', 'EDITOR')]
GENRES = ['ACTION', 'DRAMA', 'ROMANCE', 'COMEDY', 'HISTORICAL', 'HORROR', 'SCIFI', 'FANTASY', 'ADVENTURE', 'SPORTS', 'MUSICAL', 'CRIME', 'FAMILY', 'POLITICAL', 'MYSTERY']
BODIES_M, BODIES_F = ['M1', 'M2', 'M3'], ['F1', 'F2', 'F3']

def extract_crew_theatres():
    sql = read('db/Data.sql')
    crew, mapping, used = [], {}, set()
    real_names = set()
    raw = {}
    for table, role in ROLES:
        raw[role] = sql_inserts(sql, table)
        real_names |= {r[1] for r in raw[role]}
    used |= real_names                                   # derived names must differ from every real name
    for table, role in ROLES:
        for r in raw[role]:
            cid, name, rate, grade, pic, status, rating = r[:7]
            display = derive_name(name, used)
            mapping[f'{role}:{cid}'] = {'real': name, 'derived': display}
            h = hashlib.sha256(f'{role}:{cid}'.encode()).digest()
            body = (BODIES_F if role == 'ACTRESS' else BODIES_M if role == 'ACTOR' else BODIES_M + BODIES_F)[h[0] % (3 if role in ('ACTRESS', 'ACTOR') else 6)]
            g = sorted(range(len(GENRES)), key=lambda i: h[i + 2])
            aff = {GENRES[g[0]]: round(.75 + h[20] / 255 * .2, 2), GENRES[g[1]]: round(.6 + h[21] / 255 * .2, 2)}
            crew.append({'id': f'{role.lower()}_{cid}', 'legacyId': cid, 'role': role, 'name': display, 'grade': grade,
                         'baseRate': rate, 'baseRating': rating, 'status': 'available',
                         'appearance': {'body': body, 'skin': h[5] % 8, 'hair': h[6] % 40, 'outfit': h[7] % 120, 'accessory': h[8] % 12},
                         'genreAffinity': aff, 'generated': ['appearance', 'genreAffinity', 'name']})
    th = []
    for r in sql_inserts(sql, 'thearterslist'):
        th.append({'id': r[0], 'code': r[1], 'name': r[2], 'capacity': r[3], 'city': r[4], 'state': r[5]})
    json.dump(mapping, open(PRIVATE / 'real-names.json', 'w'), indent=1, ensure_ascii=False)
    by_role = ', '.join('%s %d' % (role, sum(1 for c in crew if c['role'] == role)) for _, role in ROLES)
    cities = {t['city'] for t in th}
    big = sum(1 for c in cities if sum(1 for t in th if t['city'] == c) > 10)
    note('## Crew and theatres\n- crew: **%d** (%s)\n- theatres: **%d**; cities: %d; cities with > 10 theatres: %d\n- derived names: %d unique, none equal to a real name; mapping kept private (A3)\n' % (len(crew), by_role, len(th), len(cities), big, len(mapping)))
    return crew, th

# ------------------------------------------------------------------ shootout.php parsing
def clean_lines(text):
    out = []
    for l in text.split('\n'):
        l = re.sub(r'//.*$', '', l).strip()
        if l and not l.startswith('echo') and not l.startswith('/*'):
            out.append(l)
    return out

def parse_point_table(src):
    seg = src[src.index('$point = 0;'):src.index('// Calculate The Avergaes')]
    rows = []
    for m in re.finditer(r'\(\(?\s*([\d.]+)\s*(?:>|<=)\s*\$rateavg\)?(?:\s*&&\s*\(\$rateavg\s*<\s*([\d.]+)\))?\)\s*\{\s*\$point = (-?[\d.]+);', seg):
        lo_or_hi, hi, pt = m.group(1), m.group(2), m.group(3)
        rows.append((lo_or_hi, hi, pt))
    table = []
    for lo, hi, pt in rows:
        if hi is None and ('1.25 > ' in seg and lo == '1.25'): table.append({'lo': None, 'hi': 1.25, 'point': num(pt)})
        else: table.append({'lo': num(lo), 'hi': num(hi), 'point': num(pt)})
    m = re.search(r'elseif \(\$rateavg >= ([\d.]+)\) \{\s*\$point = (-?[\d.]+);', seg)
    table.append({'lo': num(m.group(1)), 'hi': None, 'point': num(m.group(2))})
    return table

def parse_verdicts(src):
    seg = src[src.index("$result = 'ok';"):src.index('$hit = $result;')]
    names = re.findall(r"\$result = '([A-Z ]+)';", seg)[:-1]          # last is the unreachable else FLOP
    out = []
    first = re.search(r'\(\(([\d.]+) > \$rateavg\)\)', seg)
    out.append({'name': names[0], 'lo': None, 'hi': num(first.group(1))})
    for m in re.finditer(r'\(\(([\d.]+) <= \$rateavg\) && \(\$rateavg < ([\d.]+)\)\)', seg):
        out.append({'name': names[len(out)], 'lo': num(m.group(1)), 'hi': num(m.group(2))})
    m = re.search(r'elseif \(\$rateavg >= ([\d.]+)\)', seg)
    out.append({'name': names[len(out)], 'lo': num(m.group(1)), 'hi': None})
    assert len(out) == 10 and [o['name'] for o in out][-1] == 'INDUSTRY HIT', out
    return out

def parse_brackets(src):
    seg = src[src.index('EXPECTING RELEASE CENTERS'):src.index('centers ( $rateavg, $rel_cent );')]
    out = []
    for m in re.finditer(r'\(\(?(\d+) (?:>|<=) \$budget\)?(?:\)? && \(\$budget < (\d+)\))?\)\s*\{\s*\$rel_cent = rand \( (\d+), (\d+) \);', seg):
        pass
    toks = re.findall(r'(if|elseif|else)\s*(\(.*?\))?\s*\{\s*\$rel_cent = rand \( (\d+), (\d+) \);', seg, re.S)
    for kind, cond, a, b in toks:
        nums = re.findall(r'\d{4,}', cond or '')
        if kind == 'if': out.append({'spendLt': int(nums[0]), 'min': int(a), 'max': int(b)})
        elif kind == 'elseif' and len(nums) == 2: out.append({'spendGte': int(nums[0]), 'spendLt': int(nums[1]), 'min': int(a), 'max': int(b)})
        elif kind == 'elseif': out.append({'spendGt': int(nums[0]), 'min': int(a), 'max': int(b)})
        else: out.append({'fallback': True, 'min': int(a), 'max': int(b)})
    return out

REPRICE_RE = re.compile(r'\$rem\s*=\s*\(\(\$rem \* (?:\(\$point/(\d+)\)|\$point) \*10\)/100\)\+\$rem;\s*if\(\$rem<100000\)\s*\{\s*\$rem = (\d+);', re.S)
UPDATE_RE = re.compile(r'UPDATE `tolly_(\w+)` SET `\w+_rate`=.*?WHERE\s+`\w+_id`=". \$(\w+);')

def parse_repricing(src):
    seg = src[src.index('SELECT * FROM tolly_ready_for_shoot'):src.index('$crate = $crate / $count')]
    out = []
    pos = 0
    while True:
        m = REPRICE_RE.search(seg, pos)
        if not m: break
        u = UPDATE_RE.search(seg, m.end())
        div = int(m.group(1)) if m.group(1) else 1
        out.append({'table': u.group(1), 'idVar': u.group(2), 'divisor': div, 'multiplier': round(0.1 / div, 6), 'floor': int(m.group(2))})
        pos = u.end()
    return out

def split_tiers(src):
    start = src.index('function centers(')
    end = src.index('// ----------------------- AREA CALCULATIONS')
    body = src[start:end]
    heads = [m for m in re.finditer(r'(?:if|elseif) \(\(?(?:[\d.]+ > \$rateavg|[\d.]+ <= \$rateavg\) && \(\$rateavg < [\d.]+|\$rateavg >= [\d.]+)\)\)?', body)]
    heads = [m for m in re.finditer(r'(?m)^\s*(?:if|\} elseif|elseif) \(\(?.*\$rateavg.*\)\)?\s*(?://.*)?\s*\{?\s*$', body)]
    return body, heads

CENT_RE = re.compile(r'^\$(\w+?)_cent ?= ?(?:(\d+) ?\+ ?)?round ?\( ?\(\(\$(\w+) ?/ ?([\d.]+)\) ?\+ ?\(\$\3 ?/ ?([\d.]+)\)(?: ?\+ ?\(\$\3 ?/ ?([\d.]+)\))? ?\) ?/ ?(\d) ?\)(?: ?- ?(\d+))?;$')
COLL_RE = re.compile(r'^\$(\w+?)_coll = (.+);$')
TERM_RE = re.compile(r'\(?\$(\w+) \* rand \( (\d+), (\d+) \) \* (\d+)\)?')
COND_RE = re.compile(r'^if \(\$(\w+?)_cent (>=|>|<|<=) (\d+)\) \{$')
ASSIGN_RE = re.compile(r'^\$(\w+?)_cent = (?:rand \( (\d+), (\d+) \)|(\d+));$')

def parse_tier_block(lines):
    stmts, quirks, i = [], [], 0
    while i < len(lines):
        l = re.sub(r'\s+', ' ', lines[i])
        m = CENT_RE.match(l)
        if m:
            tgt, pre, base, a, b, c, n, post = m.groups()
            divs = [float(a), float(b)] + ([float(c)] if c else [])
            st = {'op': 'decay', 'target': tgt, 'base': base, 'divisors': divs, 'avgOver': int(n)}
            if pre: st['plus'] = int(pre)
            if post: st['minus'] = int(post)
            stmts.append(st)
        elif COND_RE.match(l):
            cm = COND_RE.match(l); am = ASSIGN_RE.match(re.sub(r'\s+', ' ', lines[i + 1]))
            assert am and lines[i + 2].strip() == '}', (l, lines[i + 1])
            st = {'op': 'override', 'target': cm.group(1), 'cmp': cm.group(2), 'value': int(cm.group(3))}
            if am.group(2): st.update(set={'rand': [int(am.group(2)), int(am.group(3))]})
            else: st.update(set={'const': int(am.group(4))})
            stmts.append(st); i += 2
            if st['set'].get('const') == 0 and st['cmp'] == '>': quirks.append(f"{st['target']} forced to 0 whenever it is > 0 (always zero)")
        elif COLL_RE.match(l) and not l.startswith('$max_coll'):
            tgt, expr = COLL_RE.match(l).groups()
            terms = []
            for t in TERM_RE.finditer(expr):
                var, lo, hi, mult = t.groups()
                terms.append({'factor': var, 'rand': [int(lo), int(hi)], 'days': int(mult)})
                if int(lo) > int(hi): quirks.append(f'{tgt}: rand({lo},{hi}) has min > max (PHP rand() swaps)')
                if var == 'wk1_coll': quirks.append('wk1 term multiplies wk1_coll which is always 0')
            assert terms, l
            stmts.append({'op': 'collection', 'target': tgt, 'terms': terms})
        elif l.startswith('$max_coll'):
            sumvars = [x for x in re.findall(r'\$(\w+?)_coll', l) if x != 'max']
            assert len(sumvars) == 18 and len(set(sumvars)) == 18, ('max_coll must sum 18 buckets', sumvars)
            stmts.append({'op': 'sum', 'target': 'max', 'of': sumvars})
        elif l in ('{', '}') or re.match(r'^\}? ?(else ?)?\{?$', l):
            pass
        else:
            raise ValueError('unparsed tier line: ' + l)
        i += 1
    return stmts, sorted(set(quirks))

def parse_max_days(body):
    seg = body[body.index('// maxdays calculations'):]
    out = []
    for m in re.finditer(r'(?:if|else if) \(\$(\w+?)_cent < 1\) \{\s*\$max_days = rand \( (\d+), (\d+) \);', seg):
        out.append({'whenZero': m.group(1), 'rand': [int(m.group(2)), int(m.group(3))]})
    fm = re.search(r'else \{\s*\$max_days = (\d+);', seg)
    return {'chain': out, 'default': int(fm.group(1))}

def parse_tiers(src, verdicts):
    body = src[src.index('function centers('):src.index('// ----------------------- AREA CALCULATIONS')]
    # tier boundaries: header lines containing $rateavg comparison inside the function after the echo line
    b2 = body[body.index('{'):]
    pat = re.compile(r'(?m)^\s*(?:\}\s*)?(?:elseif|if) \((?:\(1\.5 > \$rateavg\)|\(([\d.]+) <= \$rateavg\) && \(\$rateavg < ([\d.]+)\)|\$rateavg >= ([\d.]+))\)')
    heads = list(pat.finditer(b2))
    assert len(heads) == 10, len(heads)
    tiers = []
    for k, h in enumerate(heads):
        if k + 1 < len(heads): end = heads[k + 1].start()
        else:
            fm = re.search(r'\}\s*else\s*\{\s*\$wk1_cent = round \( \$rel_cent / 4 \);', b2)
            end = fm.start() if fm else b2.index('// maxdays calculations')
        block = b2[h.end():end]
        stmts, quirks = parse_tier_block(clean_lines(block))
        v = verdicts[k]
        ms = ['wk1', 'wk2', 'd25', 'd50', 'd75', 'd100', 'd125', 'd150', 'd175', 'd200', 'd250', 'd300', 'd350', 'd365', 'd400', 'd450', 'd500', 'd600']
        assert sorted(x['target'] for x in stmts if x['op'] == 'decay') == sorted(ms), (v['name'], 'decay chain incomplete')
        assert sorted(x['target'] for x in stmts if x['op'] == 'collection') == sorted(ms), (v['name'], 'collections incomplete')
        tiers.append({'name': v['name'], 'lo': v['lo'], 'hi': v['hi'], 'statements': stmts, 'phpQuirks': quirks})
    return tiers, parse_max_days(b2)

def parse_playback(src):
    segs = []
    pat = re.compile(r'(?:else )?if\s*\(\$day\s*(<=|<)\s*(\d+)\)\s*\{(.*?)(?=\}\s*else|\}\s*$)', re.S)
    body = src[src.index('if($day>=$max_days)'):]
    for m in re.finditer(r'else if\(\$day(<=|<)(\d+)\)\s*\{(.*?)\n\}', body, re.S):
        op, lim, blk = m.groups()
        blk = re.sub(r'\s+', '', blk)
        off = re.search(r'\$day=\$day-(\d+);', blk)
        uncond = re.sub(r'if\(.*?\)\{.*?\}', '', blk)                      # strip conditional blocks
        cents = re.findall(r'\$cent=\$(\w+?)_cen;', uncond)
        coll = re.search(r'\$coll=round\((.*?)\);', blk)
        parts = re.findall(r'\$(\w+?)_coll', coll.group(1)) if coll else []
        unit = re.search(r'\(\$(\w+?)_unit\*\$day\)', coll.group(1)) if coll else None
        sw = re.search(r'if\(\$cday>(\d+)\)\{\$cent=\$(\w+?)_cen;', blk)
        mc = re.search(r'if\(\$(\w+?)_cen<1\)\{\$cent=1;', blk)
        segs.append({'dayLt': int(lim) + (1 if op == '<=' else 0), 'dayOffset': int(off.group(1)) if off else 0, 'centVar': cents[-1],
                     'prefixColl': parts,
                     'unit': unit.group(1) if unit else None,
                     'centSwitchAfterDay': int(sw.group(1)) if sw else None, 'centSwitchVar': sw.group(2) if sw else None,
                     'minCentVar': mc.group(1) if mc else None})
    units = {k: int(v) for k, v in re.findall(r'\$(\w+?)_unit\s*=\s*\$\w+?_coll/(\d+);', src)}
    assert len(units) == 9, units
    return {'segments': segs, 'unitDivisors': units,
            'firstSegment': {'dayLt': 7, 'centVar': 'rel', 'collUnit': 'wk1'},
            'tail': 'for day >= 175 and < maxDays legacy returns total_coll (jump)',
            'end': 'day >= maxDays => status out, credit total once'}

def parse_scene_rules():
    mk = read('makemovieAjax.php'); ra = read('ratingAjax.php')
    rolls = {'a': [10, 100], 'b': [25, 100], 'c': [40, 100], 'divisor': 10}
    assert 'mt_rand(4 * 10, 10 * 10) / 10' in ra and 'mt_rand(25, 100) / 10' in ra and 'mt_rand(1 * 10, 10 * 10) / 10' in ra
    pm = dict((k, v) for k, v in re.findall(r"'(s\d_[abc])' => (\d+)", ra))
    assert '$unit = (($budget-$sofar)/9)' in mk
    jitter = re.search(r'\$s1_a = round\(\$unit\+\(rand\(\(\$unit\*\((\d+)/100\)\), \(\$unit\*\((\d+)/100\)\)\)\)', mk)
    b = re.search(r'\$s1_b = round\((\d+(?:\.\d+)?)\*\$s1_a', mk); c = re.search(r'\$s1_c = round\((\d+(?:\.\d+)?)\*\$s1_a', mk)
    return {'unitDivisor': 9, 'unitFormula': '(budget - castCost) / 9', 'scenesCharged': 5, 'scenesGenerated': 9,
            'aMultiplier': 1.0, 'bMultiplier': float(b.group(1)), 'cMultiplier': float(c.group(1)),
            'jitterPct': [int(jitter.group(1)), int(jitter.group(2))], 'jitterNet': 'plus rand(10..20 %) minus rand(10..20 %)',
            'parityQuirk': 'b and c jitter use scene-1 cost_a for every scene',
            'rolls': rolls, 'progressMap': {k: int(v) for k, v in pm.items()}}

def parse_economy_consts():
    rel = read('release.php')
    assert 'cent*400000' in rel
    rng = re.search(r'name="addcent" id="addcent"', rel) and re.search(r'min="(-?\d+)" max="(\d+)" class="form-control" name="addcent"', rel)
    fc = re.search(r'min="0" max="(\d+)" class="form-control" name="finalCent"', rel)
    earn = re.search(r'rand\((\d+),(\d+)\)', read('earnAjax.php'))
    return {'centreCostRupees': 400000, 'addCentreRange': [int(rng.group(1)), int(rng.group(2))], 'maxCentres': int(fc.group(1)),
            'earnLegacyRange': [int(earn.group(1)), int(earn.group(2))], 'startingBalance': 50000000, 'legacyDayMs': 10000}

def tier_signature(t):
    return json.dumps([t['name'], t['statements']], sort_keys=True)

def extract_shootout():
    src = read('shootout.php')
    verdicts = parse_verdicts(src)
    points = parse_point_table(src)
    brackets = parse_brackets(src)
    rep = parse_repricing(src)
    tiers, maxdays = parse_tiers(src, verdicts)
    # cross-check addcenters.php copy
    add_src = read('addcenters.php')
    diff = []
    try:
        add_v = parse_verdicts(add_src)
        add_tiers, add_md = parse_tiers(add_src, add_v)
        for a, b in zip(tiers, add_tiers):
            if tier_signature(a) != tier_signature(b): diff.append(a['name'])
        md_same = add_md == maxdays
        add_note = f'addcenters.php: parsed OK; tiers differing from shootout.php: {diff or "none"}; max-days chain identical: {md_same}; verdict thresholds identical: {add_v == verdicts}; no bracket table in addcenters.php (centres = request cent + addcent, cost 400000 each)'
    except Exception as e:                                        # noqa
        add_note = f'addcenters.php: could not be parsed with the same rules ({type(e).__name__}: {e})'
    return verdicts, points, brackets, rep, tiers, maxdays, add_note

# ------------------------------------------------------------------ authored catalogues (from design docs)
def extract_environments():
    doc = read('docs/HitandFut_Android_App_Design_Unity_Merged_1.md')
    start = doc.index('#### A. Action'); end = doc.index('### 16.3 Environment variants')
    sec = doc[start:end]
    groups = re.split(r'(?m)^#### [A-L]\. ', sec)[1:]
    gmap = {'Action': ('ACTION', ['CRIME']), 'Drama': ('DRAMA', ['FAMILY']), 'Romance': ('ROMANCE', ['DRAMA']), 'Comedy': ('COMEDY', ['FAMILY']),
            'Historical / Period': ('HISTORICAL', ['DRAMA']), 'Horror': ('HORROR', ['MYSTERY']), 'Science Fiction': ('SCIFI', ['ADVENTURE']),
            'Fantasy': ('FANTASY', ['ADVENTURE']), 'Adventure': ('ADVENTURE', []), 'Sports': ('SPORTS', ['DRAMA']), 'Musical': ('MUSICAL', ['ROMANCE']), 'Crime / Thriller': ('CRIME', ['MYSTERY', 'ACTION'])}
    tier = {'ACTION': 1, 'DRAMA': 1, 'COMEDY': 1, 'ROMANCE': 2, 'ADVENTURE': 2, 'CRIME': 2, 'HISTORICAL': 5, 'SPORTS': 5, 'MUSICAL': 5, 'HORROR': 8, 'SCIFI': 8, 'FANTASY': 8}
    envs = []
    for g in groups:
        title = g.split(' — ')[0].strip()
        gen, extra = gmap[title]
        items = re.findall(r'(?m)^(\d+)\. (.+)$', g)
        for k, (n, name) in enumerate(items):
            slug = re.sub(r'[^a-z0-9]+', '_', name.lower()).strip('_')
            envs.append({'environmentId': f'{gen.lower()}_{slug}', 'index': int(n), 'displayName': name.strip(), 'genreTags': [gen] + extra,
                         'stageTags': ['INTRO', 'FIRST_HALF', 'INTERVAL', 'SECOND_HALF', 'CLIMAX'],
                         'timeVariants': ['DAWN', 'DAY', 'DUSK', 'NIGHT'], 'weatherVariants': ['CLEAR', 'CLOUDY', 'RAIN'],
                         'cameraPresetIds': ['WIDE', 'MEDIUM', 'CLOSE_UP', 'LOW_ANGLE'], 'maxVisibleCharacters': 8,
                         'unlockLevel': tier[gen] if k < 7 else 10, 'status': 'planned'})
    assert len(envs) == 120, len(envs)
    return envs

BEATS = ['INTRO', 'FIRST_HALF', 'INTERVAL', 'SECOND_HALF', 'CLIMAX']
def scene_cards():
    cards = [('ACTION', 'Action', 'bold'), ('EMOTION', 'Emotion', 'safe'), ('COMEDY', 'Comedy', 'safe'), ('ROMANCE', 'Romance', 'balanced'), ('TWIST', 'Twist', 'balanced'),
             ('REVENGE', 'Revenge', 'bold'), ('MYSTERY', 'Mystery', 'balanced'), ('MASS_MOMENT', 'Mass Moment', 'bold'), ('SACRIFICE', 'Sacrifice', 'balanced'), ('VICTORY', 'Victory', 'safe')]
    fit = {  # beat fit 0..1 (Approach V2: intro=setup/emotion/family/discovery, first half=development/romance/fun/conflict, interval=twist/reveal/shock/betrayal, second half=struggle/chase/emotion/comeback, climax=fight/sacrifice/victory/payoff)
        'ACTION':      [.60, .60, .65, .80, .85], 'EMOTION':  [.90, .65, .50, .85, .80], 'COMEDY':   [.70, .85, .45, .45, .25],
        'ROMANCE':     [.55, .90, .45, .55, .40], 'TWIST':    [.35, .50, .95, .60, .55], 'REVENGE':  [.25, .55, .75, .90, .80],
        'MYSTERY':     [.80, .65, .85, .55, .45], 'MASS_MOMENT': [.65, .60, .65, .75, .95], 'SACRIFICE': [.25, .35, .55, .75, .95], 'VICTORY':   [.15, .25, .35, .60, .95]}
    risk = {'safe': {'costMod': -0.10, 'variance': 0.7}, 'balanced': {'costMod': 0.0, 'variance': 1.0}, 'bold': {'costMod': 0.15, 'variance': 1.4}}
    good_flows = [['EMOTION', 'ROMANCE', 'TWIST', 'REVENGE', 'SACRIFICE'], ['EMOTION', 'COMEDY', 'TWIST', 'ACTION', 'VICTORY'], ['MYSTERY', 'ROMANCE', 'TWIST', 'ACTION', 'MASS_MOMENT'], ['EMOTION', 'ROMANCE', 'TWIST', 'REVENGE', 'VICTORY']]
    gfit = {c[0]: {} for c in cards}
    boost = {'ACTION': ['ACTION', 'MASS_MOMENT', 'REVENGE', 'VICTORY'], 'DRAMA': ['EMOTION', 'SACRIFICE', 'TWIST'], 'ROMANCE': ['ROMANCE', 'EMOTION', 'COMEDY'], 'COMEDY': ['COMEDY', 'ROMANCE', 'TWIST'],
             'HISTORICAL': ['VICTORY', 'SACRIFICE', 'REVENGE'], 'HORROR': ['MYSTERY', 'TWIST', 'REVENGE'], 'SCIFI': ['MYSTERY', 'TWIST', 'ACTION'], 'FANTASY': ['VICTORY', 'MYSTERY', 'SACRIFICE'],
             'ADVENTURE': ['ACTION', 'MYSTERY', 'VICTORY'], 'SPORTS': ['VICTORY', 'MASS_MOMENT', 'EMOTION'], 'MUSICAL': ['ROMANCE', 'EMOTION', 'COMEDY'], 'CRIME': ['MYSTERY', 'TWIST', 'REVENGE'],
             'FAMILY': ['EMOTION', 'COMEDY', 'SACRIFICE'], 'POLITICAL': ['REVENGE', 'TWIST', 'MASS_MOMENT'], 'MYSTERY': ['MYSTERY', 'TWIST', 'EMOTION']}
    for g, bs in boost.items():
        for c in gfit: gfit[c][g] = 0.9 if c in bs else 0.55
    return {'status': 'PROPOSED baseline (tune in P4)', 'beats': BEATS,
            'cards': [{'id': i, 'name': n, 'risk': r, 'beatFit': dict(zip(BEATS, fit[i]))} for i, n, r in cards],
            'riskProfiles': risk, 'goodFlows': good_flows, 'genreFit': gfit}

def music_vfx():
    moods = ['EMOTIONAL', 'MASS', 'ROMANTIC', 'COMEDY', 'SUSPENSE', 'DEVOTIONAL', 'FOLK', 'DANCE', 'PATRIOTIC', 'SAD']
    tracks = [{'trackId': f'bgm_{m.lower()}_{i}', 'mood': m, 'title': f'{m.title()} {i}', 'stems': ['drums', 'bass', 'melody', 'strings'], 'file': None, 'licence': 'TBD', 'status': 'placeholder'} for m in moods for i in range(1, 5)]
    titles = [{'trackId': f'title_{g.lower()}', 'genreFamily': g, 'title': f'Title Song ({g.title()})', 'file': None, 'licence': 'TBD', 'status': 'placeholder'} for g in GENRES[:12]]
    vfx = [('rain_fog', 'Rain & Fog', 'BASIC', 500000, ['HORROR', 'ROMANCE', 'CRIME']), ('impact_sparks', 'Impact Sparks', 'BASIC', 800000, ['ACTION', 'CRIME']), ('slowmo_flare', 'Slow-mo + Lens flare', 'PRO', 2000000, ['ACTION', 'SPORTS']),
           ('magic_orbs', 'Magic Orbs', 'PRO', 1800000, ['FANTASY']), ('hologram_ui', 'Hologram UI', 'PRO', 2200000, ['SCIFI']), ('explosion', 'Explosion Pack', 'PREMIUM', 4500000, ['ACTION', 'ADVENTURE']),
           ('snow_dust', 'Snow & Dust Storm', 'BASIC', 600000, ['ADVENTURE']), ('fireworks', 'Fireworks', 'PREMIUM', 3500000, ['MUSICAL', 'ROMANCE']), ('film_grain_grade', 'Film grain + colour grade', 'PRO', 1500000, ['DRAMA', 'HISTORICAL'])]
    return {'moods': moods, 'bgm': tracks, 'titleSongs': titles}, {'packs': [{'id': i, 'name': n, 'tier': t, 'costRupees': c, 'genreFit': g, 'status': 'planned'} for i, n, t, c, g in vfx],
                                                                   'particleCaps': {'LOW': 300, 'MEDIUM': 800, 'HIGH': 1500}}

def economy(consts):
    return {'status': 'CALIBRATED v1 in P4 (promo Buzz coefficients, auto-direct accuracy); pending owner approval. See docs/parity/economy-report.md', 'legacy': consts,
            'time': {'gameDayMs': 60000, 'daysPerYear': 365, 'festivals': {'SANKRANTI': ['01-12', '01-16'], 'UGADI': ['03-28', '04-02'], 'SUMMER': ['05-01', '05-31'], 'DASARA': ['10-01', '10-08'], 'DIWALI': ['10-28', '11-02'], 'XMAS_NEWYEAR': ['12-24', '01-01']},
                     'festivalCollectionFactor': 1.10, 'rivalClashFactor': [0.85, 0.95], 'offlineClockClampDays': 30 * 1440},
            'scoring': {'weights': {'timing': .40, 'crewFit': .25, 'camera': .15, 'performance': .10, 'investment': .05, 'luck': .05}, 'sceneRatingFormula': '1 + 9 * raw clamp 1..10',
                        'timing': {'action': .5, 'marks': .5}, 'cameraMatch': {'best': 1.0, 'ok': 0.6, 'other': 0.2}, 'performance': {'cardFit': .5, 'continuity': .3, 'genreFit': .2},
                        'efficientShootBonusRateavg': 0.1, 'autoDirectTimingAccuracy': 0.58,
                        'windows': {'markSec': 0.25, 'actionSec': 0.30, 'difficultyScale': {'EASY': 1.4, 'NORMAL': 1.0, 'PRO': 0.7}, 'soundStagePerLevel': 0.012},
                        'auto': {'timingSd': 0.10, 'camera': 0.55, 'cameraSd': 0.10},
                        'crewFit': {'role': 0.5, 'genre': 0.3, 'chemistry': 0.2, 'defaultGenreAffinity': 0.4,
                                    'beatRoles': {'INTRO': ['WRITER', 'DIRECTOR'], 'FIRST_HALF': ['ACTOR', 'ACTRESS'], 'INTERVAL': ['EDITOR', 'DIRECTOR'], 'SECOND_HALF': ['CINE', 'MUSIC'], 'CLIMAX': ['MUSIC', 'ACTOR', 'DIRECTOR']},
                        'chemistryRules': {'base': 0.5, 'perHit': 0.15, 'perOther': 0.05, 'perFlop': -0.05, 'min': 0.2, 'max': 1.0}},
                        'investment': {'denominatorTimesCostA': 2.0}},
            'post': {'E': {'cut': .5, 'sound': .3, 'vfx': .2}, 'P': {'base': -0.10, 'slope': 0.30}, 'cut': {'runtimeFit': .55, 'paceFit': .30, 'editorSkill': .15, 'runtimeToleranceMin': 25},
                     'sound': {'mood': .40, 'director': .25, 'genre': .20, 'titleSong': .15}, 'vfx': {'packFit': .5, 'climax': .3, 'tier': .2}},
            'promo': {'channels': {'WEB': {'unlock': 1, 'cap': 25, 'costPct': [0.3, 2], 'days': [3, 7]}, 'POSTER': {'unlock': 2, 'cap': 25, 'costPct': [0.5, 3], 'days': [7, 7]}, 'TV': {'unlock': 3, 'cap': 40, 'costPct': [1, 6], 'days': [5, 10]}},
                      'synergy': {'1': 1.0, '2': 1.10, '3': 1.20}, 'centresPerBuzz': 0.05, 'week1RatePerBuzz': 0.03, 'hypeGapWeek2Penalty': 0.10, 'hypeGapRatingScale': 20, 'repeatDiminish': 0.5,
                      'campaignSlotsBase': 2},
            'revenue': {'payout': 'WEEKLY', 'musicRights': {'budgetPct': 0.03, 'base': 0.5, 'delayDays': 14}, 'tvOttRights': {'DISASTER': .02, 'UTTER FLOP': .02, 'FLOP': .03, 'BELOW AVERAGE': .04, 'AVERAGE': .05, 'ABOVE AVERAGE': .06, 'HIT': .07, 'SUPER HIT': .08, 'BLOCKBUSTER': .09, 'INDUSTRY HIT': .10},
                        'forceOutRightsFactor': 0.98, 'nonTheatricalCap': 0.18, 'pullOutRefundMax': 0.5},
            'progression': {'verdictXp': {'DISASTER': 10, 'UTTER FLOP': 20, 'FLOP': 40, 'BELOW AVERAGE': 70, 'AVERAGE': 100, 'ABOVE AVERAGE': 150, 'HIT': 250, 'SUPER HIT': 400, 'BLOCKBUSTER': 600, 'INDUSTRY HIT': 900},
                            'jubileeXp': {'25': 60, '50': 100, '100': 200}, 'levelThresholds': [0, 100, 300, 600, 1000, 1500, 2200, 3200, 4600, 6500, 9000, 12500],
                            'productionSlots': {'1': 1, '3': 2, '6': 3, '10': 4}},
            'upgrades': {'SCRIPT_ROOM': {'maxLevel': 5, 'effect': 'reshootCost -2%/lv'}, 'SOUND_STAGE': {'maxLevel': 5, 'effect': 'timingWindow +1.2%/lv'}, 'VFX_UNIT': {'maxLevel': 5, 'effect': 'tier unlock'},
                         'MARKETING_DEPT': {'maxLevel': 5, 'effect': 'slot +1 at lv3/5, buzz +1%/lv'}, 'SCREENING_ROOM': {'maxLevel': 5, 'effect': 'audience test cost'}, 'CASTING_AGENCY': {'maxLevel': 5, 'effect': 'screen tests'},
                         'baseCostRange': [600000, 2000000], 'costGrowth': 1.8},
            'reserve': {'units': 4, 'split': {'editSound': 1, 'vfx': 1, 'marketing': 2}}}

def main():
    crew, theatres = extract_crew_theatres()
    src = read('shootout.php')
    verdicts, points, brackets, rep, tiers, maxdays, add_note = extract_shootout()
    playback = parse_playback(read('runningAjax.php'))
    scene = parse_scene_rules()
    consts = parse_economy_consts()
    envs = extract_environments()
    music, vfx = music_vfx()
    W = lambda name, obj: json.dump(obj, open(OUT / name, 'w'), indent=1, ensure_ascii=False)
    W('crew.json', {'source': 'old/db/Data.sql; names derived (decision A3)', 'crew': crew})
    W('theatres.json', {'source': 'old/db/Data.sql', 'theatres': theatres})
    W('verdicts.json', {'source': 'old/shootout.php', 'rateavgFormula': '(sum(best of 5 scenes) / 5) / 2, 2 decimals', 'verdicts': verdicts, 'crewPoint': points,
                        'crewPointNote': 'gap 3.0..3.25 falls to default 0; 3.25..3.5 is -1 (legacy quirk)'})
    W('repricing.json', {'source': 'old/shootout.php', 'formula': 'rate = rate * (1 + point * multiplier); floor per slot; rating = min(rating,16 if >15.9) + point, floor 0', 'slots': rep,
                         'ratingCap': {'ifAbove': 15.9, 'setTo': 16}})
    bq = []
    for x, y in zip(brackets, brackets[1:]):
        if 'spendLt' in x and 'spendGt' in y and x['spendLt'] == y['spendGt']:
            bq.append('spend exactly %d matches no bracket and falls to the fallback rand(%d,%d)' % (x['spendLt'], brackets[-1]['min'], brackets[-1]['max']))
    W('opening_centres.json', {'source': 'old/shootout.php', 'basis': 'actual spend (sofar) in rupees', 'brackets': brackets, 'phpQuirks': bq})
    W('box_office_tiers.json', {'source': 'old/shootout.php function centers()', 'milestones': ['wk1', 'wk2', 'd25', 'd50', 'd75', 'd100', 'd125', 'd150', 'd175', 'd200', 'd250', 'd300', 'd350', 'd365', 'd400', 'd450', 'd500', 'd600'],
                                'randSemantics': 'PHP rand(a,b): uniform integer in [min(a,b), max(a,b)]', 'roundSemantics': 'PHP round(): half away from zero', 'maxDays': maxdays, 'tiers': tiers})
    W('run_playback.json', {'source': 'old/runningAjax.php', **playback})
    W('scene_rules.json', {'source': 'old/makemovieAjax.php + old/ratingAjax.php', **scene})
    W('environments.json', {'source': 'merged design §16.2', 'environments': envs})
    W('genres.json', {'genres': GENRES, 'primarySelectable': GENRES})
    W('sceneCards.json', scene_cards())
    W('music.json', music); W('vfx.json', vfx)
    W('economy.json', economy(consts))
    q = {t['name']: t['phpQuirks'] for t in tiers if t['phpQuirks']}
    mult = ', '.join('%s:%s=%s' % (r['table'], r['idVar'], r['multiplier']) for r in rep)
    note('## Verdicts / points / brackets\n- verdict tiers: %d; crew-point rows: %d; opening-centre brackets: %d (fallback present: %s)\n- re-pricing slots: %d; multipliers: %s\n' % (len(verdicts), len(points), len(brackets), any('fallback' in x for x in brackets), len(rep), mult))
    tl = '\n'.join('- **%s** [%s, %s): %d statements; quirks: %d' % (t['name'], t['lo'], t['hi'], len(t['statements']), len(t['phpQuirks'])) for t in tiers)
    note('## Box-office tiers\n%s\n- max-days chain: %d rules, default %s\n' % (tl, len(maxdays['chain']), maxdays['default']))
    note('### Legacy quirks found per tier (kept as `parity` toggles)\n' + '\n'.join('- %s: %s' % (k, '; '.join(v)) for k, v in q.items()) + '\n')
    note('## Cross-check\n- %s\n' % add_note)
    note('## Other\n- run playback segments: %d; unit divisors: %s\n- scene rules: unit /%s, b x%s, c x%s\n- legacy constants: %s\n- environments: %d; scene cards: 10; BGM tracks: %d; title songs: %d; VFX packs: %d\n' % (len(playback['segments']), playback['unitDivisors'], scene['unitDivisor'], scene['bMultiplier'], scene['cMultiplier'], consts, len(envs), len(music['bgm']), len(music['titleSongs']), len(vfx['packs'])))
    REPORT.write_text('# Legacy extraction report\n\nGenerated by `tools/legacy-extractor/extract.py` (deterministic).\n\n' + '\n'.join(report))
    print('\n'.join(report))

if __name__ == '__main__':
    main()
