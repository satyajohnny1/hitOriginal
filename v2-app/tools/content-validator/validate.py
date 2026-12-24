#!/usr/bin/env python3
"""Validates v2-app/content/*.json: structure, uniqueness, cross-references. Exit code 1 on any error."""
import json, sys, re
from pathlib import Path
C = Path(__file__).resolve().parents[2] / 'content'
errors = []
def err(m): errors.append(m)
def load(n): return json.load(open(C / n))

crew = load('crew.json')['crew']; theatres = load('theatres.json')['theatres']
ids = [c['id'] for c in crew]
if len(ids) != len(set(ids)): err('duplicate crew ids')
if len({c['name'] for c in crew}) != len(crew): err('duplicate derived crew names')
for c in crew:
    if c['role'] not in ('DIRECTOR', 'ACTOR', 'ACTRESS', 'WRITER', 'MUSIC', 'CINE', 'EDITOR'): err(f'bad role {c["id"]}')
    if c['baseRate'] <= 0: err(f'bad rate {c["id"]}')
    if 'pic' in c or 'photo' in c: err(f'{c["id"]}: legacy photo path must not be shipped')
if len({t['id'] for t in theatres}) != len(theatres): err('duplicate theatre ids')
if any(t['capacity'] <= 0 for t in theatres): err('theatre capacity <= 0')

v = load('verdicts.json')['verdicts']
for a, b in zip(v, v[1:]):
    if a['hi'] != b['lo']: err(f'verdict gap {a["name"]}->{b["name"]}')
tiers = load('box_office_tiers.json'); ms = tiers['milestones']
if len(tiers['tiers']) != 10: err('need 10 tiers')
for t, vv in zip(tiers['tiers'], v):
    if (t['name'], t['lo'], t['hi']) != (vv['name'], vv['lo'], vv['hi']): err(f'tier {t["name"]} range differs from verdict table')
    if sorted(s['target'] for s in t['statements'] if s['op'] == 'decay') != sorted(ms): err(f'{t["name"]}: decay chain incomplete')
    if sorted(s['target'] for s in t['statements'] if s['op'] == 'collection') != sorted(ms): err(f'{t["name"]}: collections incomplete')
br = load('opening_centres.json')['brackets']
sp = [b for b in br if 'spendLt' in b or 'spendGte' in b]
for a, b in zip(br, br[1:]):
    if 'spendGte' in b and a.get('spendLt') != b['spendGte']: err(f'bracket gap {a} {b}')
    if 'spendGt' in b and a.get('spendLt') == b['spendGt'] and not load('opening_centres.json')['phpQuirks']: err('undocumented bracket gap')
if len(load('repricing.json')['slots']) != 17: err('repricing slots != 17')

envs = load('environments.json')['environments']
if len(envs) != 120 or len({e['environmentId'] for e in envs}) != 120: err('environments must be 120 unique')
per = {}
for e in envs: per[e['genreTags'][0]] = per.get(e['genreTags'][0], 0) + 1
if sorted(per.values()) != [10] * 12: err(f'environments per genre not 12x10: {per}')
genres = set(load('genres.json')['genres'])
for e in envs:
    if not set(e['genreTags']) <= genres: err(f'{e["environmentId"]}: unknown genre tag')

sc = load('sceneCards.json')
for c in sc['cards']:
    if set(c['beatFit']) != set(sc['beats']) or not all(0 <= x <= 1 for x in c['beatFit'].values()): err(f'card {c["id"]} beatFit invalid')
for flow in sc['goodFlows']:
    if len(flow) != 5 or any(x not in {c['id'] for c in sc['cards']} for x in flow): err(f'bad flow {flow}')

eco = load('economy.json')
if abs(sum(eco['scoring']['weights'].values()) - 1.0) > 1e-9: err('scoring weights must sum to 1')
if abs(sum(eco['post']['E'].values()) - 1.0) > 1e-9: err('post E weights must sum to 1')
if len(eco['progression']['levelThresholds']) != 12: err('12 level thresholds expected')
m = load('music.json')
if len(m['bgm']) != 40 or len(m['titleSongs']) != 12: err('music catalogue size')

# ---- scenes / choreography (Direct-mode shooting)
sc = load('scenes.json'); clips = set(load('animations.json')['all']); cams = set(sc['cameras'])
if len(sc['scenes']) != 50 or len({x['sceneId'] for x in sc['scenes']}) != 50: err('need 50 unique scenes (10 cards x 5 stages)')
if {(x['cardId'], x['stage']) for x in sc['scenes']} != {(c['id'], st) for c in load('sceneCards.json')['cards'] for st in sc['stages']}: err('every card x stage needs exactly one scene')
for x in sc['scenes']:
    ch = x['choreography']; d = ch['durationSec']; sid = x['sceneId']
    if not ch['marks'] or any(not (0 < m['t'] < d) for m in ch['marks']) or [m['t'] for m in ch['marks']] != sorted(m['t'] for m in ch['marks']): err(f'{sid}: marks must be sorted and inside the duration')
    if len({m['id'] for m in ch['marks']}) != len(ch['marks']): err(f'{sid}: duplicate mark ids')
    bt = [b['t'] for b in ch['beats']]
    if bt[0] != 0 or bt != sorted(bt) or bt[-1] >= d: err(f'{sid}: beats must start at 0, be sorted and end inside the duration')
    for b in ch['beats']:
        if not b['best'] or not set(b['best'] + b['ok']) <= cams or set(b['best']) & set(b['ok']): err(f'{sid}: bad camera sets in beat {b}')
    for r, tr in ch['tracks'].items():
        if r not in x['roles']: err(f'{sid}: track for unknown role {r}')
        if [k['t'] for k in tr] != sorted(k['t'] for k in tr) or any(k['clip'] not in clips for k in tr): err(f'{sid}: unsorted track or unknown clip for {r}')
    for m in ch['marks']:
        if not any(abs(m['t'] - k['t']) <= 12 for tr in ch['tracks'].values() for k in tr): err(f'{sid}: mark {m["id"]} has no nearby choreography key')

if errors:
    print('VALIDATION FAILED:'); [print(' -', e) for e in errors]; sys.exit(1)
print(f'content OK: {len(sc["scenes"])} scenes, {len(crew)} crew, {len(theatres)} theatres, {len(tiers["tiers"])} tiers, {len(envs)} environments')
