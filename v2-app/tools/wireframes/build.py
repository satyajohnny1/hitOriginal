#!/usr/bin/env python3
"""Builds HTML + PNG wireframes (and optional markdown catalogue) for HitandFut v2.

Usage:  python3 build.py [--no-png] [--catalogue out.md]
Needs Google Chrome (macOS path below) only for PNG rendering.
"""
import os, sys, subprocess, json
from concurrent.futures import ThreadPoolExecutor

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import lib
from reg import S
import screens_unity1, screens_unity2, screens_native  # noqa: F401  (register screens)

OUT = os.path.abspath(os.path.join(HERE, '..', '..', 'wireframes'))
CHROME = os.environ.get('CHROME', '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome')

def order_key(s):
    return ({'U': 0, 'D': 1, 'N': 2}[s['kind']], s['id'])

def main():
    no_png = '--no-png' in sys.argv
    cat = sys.argv[sys.argv.index('--catalogue') + 1] if '--catalogue' in sys.argv else None
    os.makedirs(f'{OUT}/html', exist_ok=True); os.makedirs(f'{OUT}/png', exist_ok=True); os.makedirs(f'{OUT}/assets', exist_ok=True)
    open(f'{OUT}/assets/wire.css', 'w').write(lib.CSS)
    screens = sorted(S, key=order_key)
    # callout markers
    for s in screens:
        mk = ''.join(lib.co(i + 1, x, y) for i, (x, y) in enumerate(s['notes']))
        # screens already embed their own markers; avoid duplicates by stripping to a single generated set
        import re
        s['body'] = re.sub(r'<i class="co"[^>]*>\d+</i>', '', s['body']) + mk
    for i, s in enumerate(screens):
        prev = screens[i - 1]['id'] if i else None
        nxt = screens[i + 1]['id'] if i + 1 < len(screens) else None
        open(f'{OUT}/html/{s["id"]}.html', 'w').write(lib.page(s, prev, nxt))
    # index
    groups = {}
    for s in screens:
        groups.setdefault(s['group'], []).append(s)
    h = ['<!doctype html><html><head><meta charset="utf-8"><title>HitandFut v2 wireframes</title><meta name="viewport" content="width=device-width">'
         '<style>body{background:#0b0f14;color:#e9eef5;font:14px system-ui;margin:0;padding:24px;max-width:1280px;margin:auto}h1{margin:0 0 4px}h2{margin:28px 0 8px;color:#f6b93b;font-size:16px}'
         '.g{display:grid;grid-template-columns:repeat(auto-fill,minmax(300px,1fr));gap:14px}.c{background:#151b23;border:1px solid #2c3644;border-radius:10px;overflow:hidden}.c img{width:100%;display:block}'
         '.c div{padding:6px 10px;font-size:12px;color:#93a1b3}.c a{color:#e9eef5;text-decoration:none}.u{color:#fb923c}.n{color:#4ade80}.d{color:#a78bfa}</style></head><body>'
         '<h1>HitandFut v2 — wireframes</h1><p style="color:#93a1b3">Landscape 800×360 · <span class="u">orange = Unity 3D</span> · <span class="n">green = Android native</span> · <span class="d">purple = design diagram</span>. Click a card for the HTML wireframe.</p>']
    for g, items in groups.items():
        h.append(f'<h2>{g}</h2><div class="g">')
        for s in items:
            c = {'U': 'u', 'N': 'n', 'D': 'd'}[s['kind']]
            h.append(f'<div class="c"><a href="html/{s["id"]}.html"><img src="png/{s["id"]}.png" loading="lazy" alt="{s["id"]}"></a><div><a href="html/{s["id"]}.html"><b class="{c}">{s["id"]}</b> {s["title"]}</a></div></div>')
        h.append('</div>')
    h.append('</body></html>')
    open(f'{OUT}/index.html', 'w').write(''.join(h))
    json.dump([{k: v for k, v in s.items() if k != 'body'} for s in screens], open(f'{OUT}/screens.json', 'w'), indent=1, ensure_ascii=False)

    if not no_png:
        def shot(s):
            png = f'{OUT}/png/{s["id"]}.png'
            r = subprocess.run([CHROME, '--headless=new', '--disable-gpu', '--hide-scrollbars', '--force-device-scale-factor=2', '--window-size=800,390',
                                f'--screenshot={png}', f'file://{OUT}/html/{s["id"]}.html'], capture_output=True, text=True, timeout=90)
            return s['id'], os.path.exists(png), r.stderr[-200:]
        with ThreadPoolExecutor(4) as ex:
            for sid, ok, err in ex.map(shot, screens):
                if not ok:
                    print('FAILED', sid, err)

    u = sum(1 for s in screens if s['kind'] == 'U'); n = sum(1 for s in screens if s['kind'] == 'N'); d = sum(1 for s in screens if s['kind'] == 'D')
    print(f'screens: unity={u} native={n} diagram={d} → unity share of player screens {u / (u + n):.1%}')

    if cat:
        L = []
        for g, items in groups.items():
            L.append(f'### {g}\n')
            for s in items:
                kind = {'U': 'Unity 3D', 'N': 'Android native', 'D': 'Design diagram'}[s['kind']]
                L.append(f'#### {s["id"]} · {s["title"]}\n')
                L.append(f'`{kind}` · Room/surface: **{s["room"]}** · [HTML wireframe](wireframes/html/{s["id"]}.html)\n')
                L.append(f'![{s["id"]} {s["title"]}](wireframes/png/{s["id"]}.png)\n')
                L.append(f'**Purpose.** {s["purpose"]}\n')
                L.append('| # | Element / interaction |\n|---|---|')
                for i, e in enumerate(s['elements']):
                    L.append(f'| {i + 1} | {e} |')
                L.append('')
                L.append(f'**Data in/out:** {s["data"]}  \n**Game time:** {s["time"]}  \n**Next:** {s["nxt"]}\n')
        open(cat, 'w').write('\n'.join(L))

if __name__ == '__main__':
    main()
