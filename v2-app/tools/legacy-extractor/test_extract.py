"""Spot-checks extracted values against numbers read directly from the PHP source (independent of the parser)."""
import json, unittest, re
from pathlib import Path
ROOT = Path(__file__).resolve().parents[3]; C = ROOT / 'v2-app' / 'content'; OLD = ROOT / 'old'
J = lambda n: json.load(open(C / n))

class Extracted(unittest.TestCase):
    def test_counts(self):
        self.assertEqual(len(J('crew.json')['crew']), 415)
        self.assertEqual(len(J('theatres.json')['theatres']), 1346)
    def test_every_tier_has_18_milestones(self):
        for t in J('box_office_tiers.json')['tiers']:
            self.assertEqual(sum(1 for s in t['statements'] if s['op'] == 'decay'), 18, t['name'])
    def test_hit_week1_term(self):
        hit = next(t for t in J('box_office_tiers.json')['tiers'] if t['name'] == 'HIT')
        wk1 = next(s for s in hit['statements'] if s['op'] == 'collection' and s['target'] == 'wk1')
        self.assertEqual([(x['factor'], x['rand'], x['days']) for x in wk1['terms']], [('wk1_coll', [43000, 65000], 2), ('rel_cent', [45000, 75000], 5)])
    def test_industry_hit_plus_one_decay_parsed(self):
        ih = next(t for t in J('box_office_tiers.json')['tiers'] if t['name'] == 'INDUSTRY HIT')
        d200 = next(s for s in ih['statements'] if s['op'] == 'decay' and s['target'] == 'd200')
        self.assertEqual((d200['plus'], d200['divisors'], d200['base']), (1, [2.0, 3.0], 'd175_cent'))
    def test_point_table(self):
        pts = {(r['lo'], r['hi']): r['point'] for r in J('verdicts.json')['crewPoint']}
        self.assertEqual(pts[(3.25, 3.5)], -1); self.assertEqual(pts[(4.5, None)], 5); self.assertEqual(pts[(None, 1.25)], -5)
        self.assertNotIn((3, 3.25), pts)                          # legacy gap
    def test_brackets(self):
        b = J('opening_centres.json')['brackets']
        self.assertEqual((b[2]['spendGte'], b[2]['spendLt'], b[2]['min'], b[2]['max']), (30000000, 50000000, 125, 280))
        self.assertEqual(sum(1 for x in b if x.get('fallback')), 1)
    def test_repricing(self):
        r = {(s['table'], s['idVar']): s for s in J('repricing.json')['slots']}
        self.assertAlmostEqual(r[('actor', 'aid')]['multiplier'], 0.1); self.assertAlmostEqual(r[('actor', 'a2')]['multiplier'], 0.05)
        self.assertEqual(r[('writer', 'w2')]['floor'], 70000); self.assertEqual(r[('actor', 'aid')]['floor'], 100000)
    def test_scene_and_economy(self):
        s = J('scene_rules.json'); self.assertEqual((s['bMultiplier'], s['cMultiplier'], s['unitDivisor']), (2.0, 3.5, 9))
        self.assertEqual(J('economy.json')['legacy']['centreCostRupees'], 400000)
    def test_playback(self):
        p = J('run_playback.json'); self.assertEqual(p['unitDivisors']['d25'], 11); self.assertEqual(len(p['segments']), 10)
    def test_no_real_name_mapping_in_content(self):
        txt = (C / 'crew.json').read_text()
        self.assertNotIn('poster/', txt)

if __name__ == '__main__':
    unittest.main()
