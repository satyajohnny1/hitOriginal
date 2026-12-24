"""Shared CSS + SVG/HTML building blocks for the HitandFut v2 wireframes.
All screens are 800x360 (landscape, ~20:9). Unity screens are drawn as SVG "3D" scenes with HTML HUD on top;
native screens use a Material-style shell with a navigation rail.
"""

CSS = """
:root{--ink:#0b0f14;--panel:#151b23;--panel2:#1d2530;--line:#2c3644;--txt:#e9eef5;--mut:#93a1b3;
--gold:#f6b93b;--teal:#2dd4bf;--red:#ef5350;--grn:#4ade80;--blue:#60a5fa;--vio:#a78bfa;--org:#fb923c;--pink:#f472b6}
*{box-sizing:border-box;margin:0;padding:0}
body{background:#05070a;font:11px/1.25 system-ui,-apple-system,"Segoe UI",Roboto,sans-serif;color:var(--txt);width:800px}
.bar{height:30px;display:flex;align-items:center;justify-content:space-between;padding:0 10px;background:#10151c;border-bottom:1px solid var(--line);font-size:12px}
.bar b{color:#fff;margin-right:4px}.bar em{color:var(--mut);font-style:normal}
.chip{padding:2px 8px;border-radius:9px;font-weight:700;font-size:10px;letter-spacing:.3px}
.chip.u{background:var(--org);color:#1a0d00}.chip.n{background:var(--grn);color:#052e16}.chip.d{background:var(--vio);color:#14072e}
.screen{position:relative;width:800px;height:360px;overflow:hidden;background:#111}
.screen svg.vp{position:absolute;left:0;top:0;width:800px;height:360px}
.abs{position:absolute}
.row{display:flex;gap:6px;align-items:center}.col{display:flex;flex-direction:column;gap:5px}
.hud{position:absolute;display:flex;gap:6px;align-items:center}
.pill{background:rgba(8,12,18,.74);border:1px solid rgba(255,255,255,.2);border-radius:14px;padding:3px 9px;white-space:nowrap;font-size:11px}
.pill.gold{color:var(--gold);font-weight:700}.pill.grn{color:var(--grn)}.pill.red{color:var(--red)}
.btn{background:var(--gold);color:#1b1200;border-radius:8px;padding:6px 12px;font-weight:800;text-align:center;border:0;white-space:nowrap;font-size:11px}
.btn.g{background:rgba(255,255,255,.14);color:var(--txt);border:1px solid rgba(255,255,255,.34);font-weight:600}
.btn.r{background:var(--red);color:#fff}.btn.t{background:var(--teal);color:#032a25}.btn.s{padding:3px 8px;font-size:10px;border-radius:6px}
.btn.big{padding:10px 18px;font-size:14px;border-radius:10px}
.card{background:rgba(12,17,24,.84);border:1px solid rgba(255,255,255,.18);border-radius:9px;padding:6px 8px}
.card h4{font-size:11px;color:var(--gold);margin-bottom:3px;letter-spacing:.3px}
.tag{display:inline-block;padding:1px 7px;border-radius:9px;border:1px solid rgba(255,255,255,.3);margin:1px 2px 1px 0;font-size:10px;background:rgba(255,255,255,.06)}
.tag.on{background:var(--gold);color:#1b1200;border-color:var(--gold);font-weight:700}
.tag.ok{border-color:var(--grn);color:var(--grn)}.tag.bad{border-color:var(--red);color:var(--red)}
.mut{color:var(--mut)}.gold{color:var(--gold)}.grn{color:var(--grn)}.red{color:var(--red)}.teal{color:var(--teal)}.b{font-weight:700}
.meter{height:8px;border-radius:5px;background:rgba(255,255,255,.14);overflow:hidden;position:relative}
.meter>i{display:block;height:100%;background:var(--teal)}.meter>i.g{background:var(--gold)}.meter>i.r{background:var(--red)}.meter>i.v{background:var(--vio)}
.co{position:absolute;width:15px;height:15px;border-radius:50%;background:#ff2d55;color:#fff;font:700 9px/15px system-ui;text-align:center;font-style:normal;box-shadow:0 0 0 2px rgba(0,0,0,.55);z-index:50}
.nav{padding:8px 10px;font-size:12px;background:#10151c;color:var(--mut)}.nav a{color:var(--teal);margin-right:10px}
/* native shell */
.nat{background:#10151b}
.nat .rail{position:absolute;left:0;top:0;bottom:0;width:62px;background:#161d26;border-right:1px solid var(--line);display:flex;flex-direction:column;align-items:center;gap:7px;padding-top:8px}
.nat .ri{width:46px;text-align:center;padding:4px 0;border-radius:12px;font-size:9px;color:var(--mut)}
.nat .ri span{display:block;font-size:15px}.nat .ri.on{background:#27405a;color:#fff}
.nat .appbar{position:absolute;left:62px;right:0;top:0;height:34px;background:#161d26;border-bottom:1px solid var(--line);display:flex;align-items:center;justify-content:space-between;padding:0 12px}
.nat .appbar b{font-size:13px}.nat .main{position:absolute;left:70px;right:8px;top:42px;bottom:6px}
.nat .nc{background:#1a222c;border:1px solid var(--line);border-radius:12px;padding:8px 10px}
.nat .nc h4{font-size:10px;color:var(--mut);text-transform:uppercase;letter-spacing:.5px;margin-bottom:4px;font-weight:600}
.nat table{width:100%;border-collapse:collapse;font-size:10px}.nat th{color:var(--mut);text-align:left;font-weight:600;padding:3px 4px;border-bottom:1px solid var(--line)}
.nat td{padding:3px 4px;border-bottom:1px solid #222c38}.nat tr.sel td{background:#20344a}
.nat .big{font-size:20px;font-weight:700}.nat .kpi{text-align:left}.nat .kpi small{display:block;color:var(--mut);font-size:9px}
.nat .fab{position:absolute;right:12px;bottom:10px;background:#3b82f6;color:#fff;border-radius:14px;padding:8px 14px;font-weight:700}
.nat .sw{display:inline-block;width:26px;height:14px;border-radius:8px;background:#3b82f6;position:relative;vertical-align:middle}
.nat .sw:after{content:"";position:absolute;right:2px;top:2px;width:10px;height:10px;border-radius:50%;background:#fff}
.nat .sw.off{background:#4b5563}.nat .sw.off:after{right:auto;left:2px}
.nat .seg{display:inline-flex;border:1px solid var(--line);border-radius:8px;overflow:hidden}.nat .seg span{padding:3px 9px;border-right:1px solid var(--line)}.nat .seg span.on{background:#27405a;color:#fff}
.nat .seg span:last-child{border-right:0}
"""

# ---------------------------------------------------------------- SVG primitives
def svg(inner, w=800, h=360):
    return f'<svg class="vp" viewBox="0 0 {w} {h}" xmlns="http://www.w3.org/2000/svg">{inner}</svg>'

def defs():
    return ('<defs>'
            '<linearGradient id="gSky" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#1b2a49"/><stop offset="1" stop-color="#e58a4f"/></linearGradient>'
            '<linearGradient id="gNight" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#0a1020"/><stop offset="1" stop-color="#26334f"/></linearGradient>'
            '<linearGradient id="gWall" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#3a4457"/><stop offset="1" stop-color="#232b3a"/></linearGradient>'
            '<linearGradient id="gFloor" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#2d3342"/><stop offset="1" stop-color="#171b25"/></linearGradient>'
            '<radialGradient id="gSpot" cx=".5" cy=".5" r=".5"><stop offset="0" stop-color="#fff6c8" stop-opacity=".85"/><stop offset="1" stop-color="#fff6c8" stop-opacity="0"/></radialGradient>'
            '<radialGradient id="gWarm" cx=".5" cy=".3" r=".7"><stop offset="0" stop-color="#ffb765" stop-opacity=".45"/><stop offset="1" stop-color="#ffb765" stop-opacity="0"/></radialGradient>'
            '<filter id="dof" x="-5%" y="-5%" width="110%" height="110%"><feGaussianBlur stdDeviation="1.6"/></filter><filter id="bokeh"><feGaussianBlur stdDeviation="3"/></filter>'
            '<marker id="ar" markerWidth="8" markerHeight="8" refX="6" refY="4" orient="auto"><path d="M0,0 L8,4 L0,8 z" fill="#f6b93b"/></marker>'
            '</defs>')

def rect(x, y, w, h, fill='#333', stroke='none', rx=0, op=1, sw=1):
    return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{rx}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}" opacity="{op}"/>'

def poly(pts, fill='#333', stroke='none', op=1):
    return f'<polygon points="{pts}" fill="{fill}" stroke="{stroke}" opacity="{op}"/>'

def circ(x, y, r, fill='#fff', stroke='none', op=1):
    return f'<circle cx="{x}" cy="{y}" r="{r}" fill="{fill}" stroke="{stroke}" opacity="{op}"/>'

def txt(x, y, s, size=11, fill='#e9eef5', anchor='start', weight=400):
    return f'<text x="{x}" y="{y}" font-size="{size}" fill="{fill}" text-anchor="{anchor}" font-weight="{weight}" font-family="system-ui,sans-serif">{s}</text>'

def line(x1, y1, x2, y2, stroke='#fff', sw=1, dash='', op=1):
    d = f' stroke-dasharray="{dash}"' if dash else ''
    return f'<line x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}" stroke="{stroke}" stroke-width="{sw}"{d} opacity="{op}"/>'

def path(d, stroke='#f6b93b', sw=2, dash='5 4', arrow=True, fill='none', op=1):
    m = ' marker-end="url(#ar)"' if arrow else ''
    return f'<path d="{d}" stroke="{stroke}" stroke-width="{sw}" stroke-dasharray="{dash}" fill="{fill}" opacity="{op}"{m}/>'

_PID = [0]

def _shade(h, f):
    h = h.lstrip('#')
    if len(h) == 3:
        h = ''.join(ch * 2 for ch in h)
    r, g, b = int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16)
    def c(v):
        return max(0, min(255, int(v * f if f <= 1 else v + (255 - v) * (f - 1))))
    return '#%02x%02x%02x' % (c(r), c(g), c(b))

_HAIR = ['#1b130d', '#2b1b10', '#3b2a1a', '#14100e', '#4a2f1b']
_SKIN = ['#e8c4a0', '#d9a87c', '#c68e63', '#a8704b', '#8d5a3b']

def person(x, y, s=1.0, c='#f6b93b', pose='stand', label='', skin=None):
    """Stylised-realistic humanoid (feet at x,y). Shaded clothing, tapered limbs, hair styles, face details."""
    _PID[0] += 1
    k = _PID[0]
    seed = sum(ord(ch) for ch in c) + int(x) // 7
    skin = skin if skin and skin != '#e8c9a6' else _SKIN[seed % 5]
    hair = _HAIR[seed % 5]
    style = seed % 4  # 0 short, 1 long, 2 ponytail, 3 quiff
    trou = '#1f2937' if seed % 2 else '#2b2f3a'
    feet = {'stand': ((-5, 0), (5, 0)), 'walk': ((-9, 1), (9, -1)), 'run': ((-13, 2), (13, -3)), 'sit': ((-13, -10), (13, -10)),
            'fight': ((-11, 0), (11, 0)), 'fall': ((-15, -2), (15, 1)), 'point': ((-5, 0), (5, 0)), 'cheer': ((-6, 0), (6, 0))}.get(pose, ((-5, 0), (5, 0)))
    hands = {'stand': ((-13, -24), (13, -24)), 'walk': ((-14, -28), (14, -21)), 'run': ((-16, -31), (16, -19)), 'sit': ((-13, -26), (13, -26)),
             'fight': ((19, -42), (-9, -33)), 'fall': ((-18, -22), (18, -36)), 'point': ((24, -48), (-13, -24)), 'cheer': ((-15, -60), (15, -60))}.get(pose, ((-13, -24), (13, -24)))
    sh, shd, shl = c, _shade(c, .62), _shade(c, 1.25)
    g = f'<g transform="translate({x},{y}) scale({s})">'
    g += (f'<defs><linearGradient id="sh{k}" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="{shl}"/><stop offset=".55" stop-color="{sh}"/><stop offset="1" stop-color="{shd}"/></linearGradient>'
          f'<linearGradient id="sk{k}" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="{_shade(skin, 1.12)}"/><stop offset="1" stop-color="{_shade(skin, .78)}"/></linearGradient>'
          f'<linearGradient id="tr{k}" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="{_shade(trou, 1.5)}"/><stop offset="1" stop-color="{_shade(trou, .7)}"/></linearGradient></defs>')
    g += '<ellipse cx="0" cy="2" rx="17" ry="4.2" fill="#000" opacity=".38"/>'
    # back arm
    b = hands[1]
    g += f'<line x1="8" y1="-41" x2="{b[0]}" y2="{b[1]}" stroke="{shd}" stroke-width="5.4" stroke-linecap="round"/><circle cx="{b[0]}" cy="{b[1]}" r="2.8" fill="{_shade(skin, .85)}"/>'
    # legs + shoes
    for i, f in enumerate(feet):
        kx = (-3 if i == 0 else 3) * 1.0 + f[0] * .45
        ky = -13 + f[1] * .3
        g += f'<path d="M{-3 if i == 0 else 3},-26 Q{kx},{ky} {f[0]},{f[1] - 2}" stroke="url(#tr{k})" stroke-width="7" fill="none" stroke-linecap="round"/>'
        g += f'<ellipse cx="{f[0] + (2 if i else -2)}" cy="{f[1] + 1}" rx="5.6" ry="2.6" fill="#0d0d10"/>'
    # torso
    g += f'<path d="M-11,-41 Q0,-47 11,-41 L9.5,-23 Q0,-20 -9.5,-23 Z" fill="url(#sh{k})"/>'
    g += f'<path d="M-9.5,-23 Q0,-20 9.5,-23 L9.2,-26 Q0,-23.5 -9.2,-26 Z" fill="#101218" opacity=".85"/>'
    g += f'<path d="M-3.5,-45 L0,-37 L3.5,-45 Z" fill="{_shade(skin, .9)}"/>' if seed % 3 else f'<path d="M-4,-45 L0,-39 L4,-45 Z" fill="#fff" opacity=".9"/>'
    g += f'<path d="M10.5,-41 L9,-24" stroke="#fff" stroke-opacity=".22" stroke-width="1.2" fill="none"/>'
    # front arm
    a = hands[0]
    g += f'<line x1="-8" y1="-41" x2="{a[0]}" y2="{a[1]}" stroke="url(#sh{k})" stroke-width="5.6" stroke-linecap="round"/><circle cx="{a[0]}" cy="{a[1]}" r="2.9" fill="{skin}"/>'
    # neck + head
    g += f'<rect x="-2.6" y="-47" width="5.2" height="6" rx="2" fill="url(#sk{k})"/>'
    if style == 1:
        g += f'<path d="M-8,-56 Q-11,-44 -8,-37 L-3,-40 L-4,-55 Z M8,-56 Q11,-44 8,-37 L3,-40 L4,-55 Z" fill="{hair}"/>'
    if style == 2:
        g += f'<path d="M6,-61 Q16,-58 13,-46 Q11,-52 5,-56 Z" fill="{hair}"/>'
    g += f'<ellipse cx="0" cy="-54" rx="7.4" ry="8.4" fill="url(#sk{k})"/><ellipse cx="-7.3" cy="-53.5" rx="1.3" ry="2" fill="{_shade(skin, .9)}"/><ellipse cx="7.3" cy="-53.5" rx="1.3" ry="2" fill="{_shade(skin, .8)}"/>'
    hp = {0: 'M-7.8,-55 Q-8.5,-66 0,-66 Q8.5,-66 7.8,-55 Q5,-60.5 0,-60 Q-5,-60.5 -7.8,-55 Z',
          1: 'M-8,-55 Q-9,-67 0,-67 Q9,-67 8,-55 Q3,-62 -3,-60 Q-6,-59 -8,-55 Z',
          2: 'M-7.8,-55 Q-8,-66 0,-66 Q8,-66 7.8,-55 Q2,-61 -7.8,-55 Z',
          3: 'M-8,-55 Q-9,-68 2,-68 Q10,-67 8,-55 Q6,-62 0,-61 Q-5,-61 -8,-55 Z'}[style]
    g += f'<path d="{hp}" fill="{hair}"/><path d="M-4,-64 Q0,-66 4,-64" stroke="#fff" stroke-opacity=".25" fill="none"/>'
    g += ('<ellipse cx="-2.9" cy="-54" rx="1" ry="1.2" fill="#14110f"/><ellipse cx="2.9" cy="-54" rx="1" ry="1.2" fill="#14110f"/>'
          f'<path d="M-4.4,-56.3 L-1.6,-56.6 M1.6,-56.6 L4.4,-56.3" stroke="{hair}" stroke-width=".9"/><path d="M0,-53 L-.8,-50.6 L.8,-50.6" stroke="{_shade(skin, .6)}" stroke-width=".7" fill="none"/>'
          '<path d="M-2.4,-48.6 Q0,-47 2.4,-48.6" stroke="#7a2f2f" stroke-width=".9" fill="none"/><ellipse cx="-4.6" cy="-50.6" rx="1.6" ry="1" fill="#ff8a8a" opacity=".22"/><ellipse cx="4.6" cy="-50.6" rx="1.6" ry="1" fill="#ff8a8a" opacity=".22"/>')
    if label:
        g += txt(0, 16, label, 9, '#fff', 'middle', 600)
    return g + '</g>'


def door(x, y, w=40, h=70, open_=False, glow=False, label='', color='#7a5c3a'):
    s = ''
    if glow:
        s += rect(x - 6, y - 6, w + 12, h + 12, '#f6b93b', rx=6, op=.35)
    s += rect(x, y, w, h, '#0c0f16', '#cdb88a', 2)
    if open_:
        s += poly(f'{x},{y} {x + w * .55},{y + 6} {x + w * .55},{y + h - 4} {x},{y + h}', color)
        s += poly(f'{x + w * .55},{y + 6} {x + w},{y + 14} {x + w},{y + h - 8} {x + w * .55},{y + h - 4}', '#fff3c4', op=.55)
    else:
        s += rect(x + 3, y + 3, w - 6, h - 3, color) + circ(x + w - 9, y + h / 2, 2.5, '#e8d9a8')
    if label:
        s += rect(x - 4, y - 16, w + 8, 12, '#10151c', '#cdb88a', 2) + txt(x + w / 2, y - 7, label, 8, '#f6e7b5', 'middle', 700)
    return s

def camera_prop(x, y, s=1, rec=False):
    g = f'<g transform="translate({x},{y}) scale({s})">'
    g += line(0, 0, -14, 28, '#888', 2) + line(0, 0, 14, 28, '#888', 2) + line(0, 0, 0, 30, '#888', 2)
    g += rect(-14, -22, 28, 16, '#2b2f3a', '#aab', 1, 4) + rect(14, -18, 12, 8, '#444', '#aab', 1, 2)
    g += rect(-12, -30, 14, 8, '#2b2f3a', '#aab', 1, 2)
    if rec:
        g += circ(-8, -16, 2.5, '#ff3b30')
    return g + '</g>'

def clapper(x, y, s=1):
    return (f'<g transform="translate({x},{y}) scale({s})">' + rect(0, 8, 44, 28, '#1b1f27', '#fff', 1.5) +
            poly('0,0 44,-6 44,6 0,12', '#fff') + poly('6,2 14,0.6 8,10 0,11', '#111') + poly('22,-1 30,-2 24,8 16,9', '#111') +
            txt(6, 24, 'SCENE 3', 7, '#fff') + '</g>')

def monitor(x, y, w=60, h=38, fill='#102a3a', glow='#2dd4bf'):
    return rect(x, y, w, h, fill, '#aab', 1.5, 3) + rect(x + 3, y + 3, w - 6, h - 6, glow, rx=2, op=.25) + rect(x + w / 2 - 6, y + h, 12, 5, '#666')

def crate(x, y, s=24, c='#8b5a2b'):
    return rect(x, y, s, s, c, '#3a2410', 1) + line(x, y, x + s, y + s, '#3a2410') + line(x + s, y, x, y + s, '#3a2410')

def room_back(wall='url(#gWall)', floor='url(#gFloor)', horizon=205, vignette=True, checker=False):
    s = defs() + '<g filter="url(#dof)">' + rect(0, 0, 800, horizon, wall) + rect(0, horizon, 800, 360 - horizon, floor)
    if checker:
        n = 7
        ys = [horizon + (360 - horizon) * (i / n) ** 1.7 for i in range(n + 1)]
        for i in range(n):
            for cidx in range(-9, 9):
                def xx(y, cc):
                    return 400 + cc * (6 + (y - horizon) / (360 - horizon) * 120)
                if (i + cidx) % 2 == 0:
                    s += poly(f'{xx(ys[i], cidx):.0f},{ys[i]:.0f} {xx(ys[i], cidx + 1):.0f},{ys[i]:.0f} {xx(ys[i + 1], cidx + 1):.0f},{ys[i + 1]:.0f} {xx(ys[i + 1], cidx):.0f},{ys[i + 1]:.0f}', '#ffffff', op=.07)
    else:
        for i in range(-6, 14):
            s += line(400 + (i - 4) * 14, horizon, 400 + (i - 4) * 120, 360, '#ffffff', 1, op=.06)
        for yy in (horizon + 22, horizon + 55, horizon + 100):
            s += line(0, yy, 800, yy, '#ffffff', 1, op=.05)
    s += '</g>'
    s += '<g filter="url(#bokeh)" opacity=".7">' + ''.join(circ(60 + i * 95, 40 + (i * 37) % 70, 9 + i % 3 * 3, ['#ffd08a', '#ff9f6b', '#9ad0ff'][i % 3], op=.55) for i in range(9)) + '</g>'
    s += '<rect width="800" height="360" fill="url(#gWarm)"/>'
    if vignette:
        s += '<rect width="800" height="360" fill="url(#vg)" />'
    return s

VIG = '<defs><radialGradient id="vg" cx=".5" cy=".5" r=".75"><stop offset=".6" stop-color="#000" stop-opacity="0"/><stop offset="1" stop-color="#000" stop-opacity=".55"/></radialGradient></defs>'

def spot(x, y, rx=110, ry=60):
    return f'<ellipse cx="{x}" cy="{y}" rx="{rx}" ry="{ry}" fill="url(#gSpot)"/>'

# ---------------------------------------------------------------- HTML overlays
def co(n, x, y):
    return f'<i class="co" style="left:{x}px;top:{y}px">{n}</i>'

def hud(title, back=True, extra=''):
    b = '‹ ' if back else ''
    return (f'<div class="hud" style="left:8px;top:6px"><span class="pill">{b}{title}</span>{extra}</div>'
            '<div class="hud" style="right:8px;top:6px"><span class="pill">📅 Day 128 · Mar 8</span><span class="pill gold">₹ 12.4 Cr</span></div>')

def at(x, y, html, w=None, extra=''):
    ww = f'width:{w}px;' if w else ''
    return f'<div class="abs" style="left:{x}px;top:{y}px;{ww}{extra}">{html}</div>'

def stars(n, total=5):
    return '★' * n + '☆' * (total - n)

def meter(pct, cls='', w=''):
    ww = f' style="width:{w}px"' if w else ''
    return f'<div class="meter"{ww}><i class="{cls}" style="width:{pct}%"></i></div>'

def tags(items, on=()):
    return ''.join(f'<span class="tag{" on" if i in on else ""}">{i}</span>' for i in items)

# ---------------------------------------------------------------- native shell + charts
RAIL = [('hub', '🏠', 'Hub'), ('lib', '🎞', 'Library'), ('tal', '🎭', 'Talent'), ('sta', '📊', 'Stats'), ('fin', '💰', 'Finance'), ('more', '⋯', 'More')]

def native(title, active, content, actions='', fab=''):
    r = ''.join(f'<div class="ri{" on" if k == active else ""}"><span>{ic}</span>{lb}</div>' for k, ic, lb in RAIL)
    r += '<div class="ri" style="margin-top:auto;margin-bottom:8px;color:#fb923c"><span>🎮</span>To Studio</div>'
    return (f'<div class="rail">{r}</div><div class="appbar"><b>{title}</b><span class="row">{actions}'
            '<span class="pill">📅 Day 128</span><span class="pill gold">₹ 12.4 Cr</span></span></div>'
            f'<div class="main">{content}</div>{fab}')

def linechart(w, h, ys, color='#2dd4bf', fill=True, grid=3, extra=''):
    n = len(ys)
    pts = [(i * (w - 8) / (n - 1) + 4, h - 4 - y * (h - 10)) for i, y in enumerate(ys)]
    d = 'M' + ' L'.join(f'{x:.1f},{y:.1f}' for x, y in pts)
    s = f'<svg width="{w}" height="{h}" viewBox="0 0 {w} {h}">'
    for g in range(grid + 1):
        yy = 4 + g * (h - 10) / grid
        s += f'<line x1="0" x2="{w}" y1="{yy:.1f}" y2="{yy:.1f}" stroke="#2c3644" stroke-width="1"/>'
    if fill:
        s += f'<path d="{d} L{pts[-1][0]:.1f},{h-4} L{pts[0][0]:.1f},{h-4} Z" fill="{color}" opacity=".22"/>'
    s += f'<path d="{d}" stroke="{color}" stroke-width="2" fill="none"/>' + extra + '</svg>'
    return s

def stepchart(w, h, ys, color='#a78bfa'):
    n = len(ys)
    d = ''
    for i, y in enumerate(ys):
        x = i * (w - 8) / n + 4
        x2 = (i + 1) * (w - 8) / n + 4
        yy = h - 4 - y * (h - 10)
        d += f'{"M" if i == 0 else "L"}{x:.1f},{yy:.1f} L{x2:.1f},{yy:.1f} '
    return f'<svg width="{w}" height="{h}"><path d="{d}" stroke="{color}" stroke-width="2" fill="none"/></svg>'

def bars(w, h, vals, colors=None, labels=None, gap=4):
    n = len(vals)
    bw = (w - gap * (n + 1)) / n
    s = f'<svg width="{w}" height="{h + (12 if labels else 0)}">'
    for i, v in enumerate(vals):
        c = colors[i] if colors else '#60a5fa'
        x = gap + i * (bw + gap)
        bh = max(2, v * (h - 4))
        s += f'<rect x="{x:.1f}" y="{h - bh:.1f}" width="{bw:.1f}" height="{bh:.1f}" rx="2" fill="{c}"/>'
        if labels:
            s += f'<text x="{x + bw / 2:.1f}" y="{h + 10}" font-size="8" fill="#93a1b3" text-anchor="middle">{labels[i]}</text>'
    return s + '</svg>'

def donut(size, parts, center=''):
    import math
    r = size / 2 - 6
    cx = cy = size / 2
    tot = sum(v for v, _ in parts)
    a0 = -math.pi / 2
    s = f'<svg width="{size}" height="{size}">'
    for v, c in parts:
        a1 = a0 + 2 * math.pi * v / tot
        large = 1 if a1 - a0 > math.pi else 0
        x0, y0, x1, y1 = cx + r * math.cos(a0), cy + r * math.sin(a0), cx + r * math.cos(a1), cy + r * math.sin(a1)
        s += f'<path d="M{x0:.1f},{y0:.1f} A{r},{r} 0 {large} 1 {x1:.1f},{y1:.1f}" stroke="{c}" stroke-width="9" fill="none"/>'
        a0 = a1
    s += f'<text x="{cx}" y="{cy + 4}" font-size="11" font-weight="700" fill="#fff" text-anchor="middle">{center}</text></svg>'
    return s

def poster_thumb(w, h, title='NELA RAJU', c1='#7c2d12', c2='#f59e0b', badge=''):
    return (f'<svg width="{w}" height="{h}" viewBox="0 0 100 150"><defs><linearGradient id="pg{c1[1:]}" x1="0" y1="0" x2="0" y2="1">'
            f'<stop offset="0" stop-color="{c2}"/><stop offset="1" stop-color="{c1}"/></linearGradient></defs>'
            f'<rect width="100" height="150" rx="4" fill="url(#pg{c1[1:]})"/><circle cx="50" cy="52" r="16" fill="#e8c9a6" opacity=".9"/>'
            f'<polygon points="30,100 70,100 62,62 38,62" fill="#111" opacity=".75"/><text x="50" y="122" font-size="11" font-weight="800" fill="#fff" text-anchor="middle">{title}</text>'
            f'<text x="50" y="136" font-size="6" fill="#fff" text-anchor="middle" opacity=".8">A SRI STUDIOS PRODUCTION</text>'
            + (f'<rect x="62" y="6" width="32" height="12" rx="3" fill="#ef4444"/><text x="78" y="15" font-size="8" font-weight="800" fill="#fff" text-anchor="middle">{badge}</text>' if badge else '') + '</svg>')

# ---------------------------------------------------------------- page template
def page(s, prev=None, nxt=None):
    cls = {'U': ('u', 'UNITY 3D'), 'N': ('n', 'ANDROID NATIVE'), 'D': ('d', 'DESIGN DIAGRAM')}[s['kind']]
    shell = 'screen nat' if s['kind'] == 'N' else 'screen'
    nav = '<a href="../index.html">Index</a>'
    if prev:
        nav += f'<a href="{prev}.html">‹ prev</a>'
    if nxt:
        nav += f'<a href="{nxt}.html">next ›</a>'
    return (f'<!doctype html><html><head><meta charset="utf-8"><meta name="viewport" content="width=800">'
            f'<title>{s["id"]} {s["title"]}</title><link rel="stylesheet" href="../assets/wire.css"></head><body>'
            f'<div class="bar"><span><b>{s["id"]}</b> {s["title"]} <em>· {s["room"]}</em></span><span class="chip {cls[0]}">{cls[1]}</span></div>'
            f'<div class="{shell}">{s["body"]}</div><div class="nav">{nav}</div></body></html>')
