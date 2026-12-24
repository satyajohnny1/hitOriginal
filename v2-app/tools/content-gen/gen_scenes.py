#!/usr/bin/env python3
"""Generates content/animations.json and content/scenes.json (one scene per scene-card × stage = 50) from compact choreography templates.
Waypoint names (entryA, centre, markA …) are markers every environment prefab must provide; Unity resolves them per environment.
Re-run after editing the templates; the content validator checks the result."""
import json
from pathlib import Path
C = Path(__file__).resolve().parents[2] / 'content'

CLIPS = {
 'locomotion': ['IDLE_A', 'IDLE_B', 'IDLE_C', 'WALK', 'WALK_CONFIDENT', 'RUN', 'SPRINT', 'TURN_L', 'TURN_R', 'STOP', 'SNEAK', 'LIMP'],
 'social': ['TALK_A', 'TALK_B', 'TALK_C', 'TALK_D', 'LISTEN_A', 'LISTEN_B', 'ARGUE', 'LAUGH', 'CRY', 'SURPRISE', 'SHY', 'POINT', 'WAVE', 'HUG', 'BOW', 'SHAKE_HANDS'],
 'action': ['FACE_OFF', 'CIRCLE', 'PUNCH_A', 'PUNCH_B', 'PUNCH_C', 'BLOCK_A', 'BLOCK_B', 'SHOVE', 'STUMBLE', 'FALL', 'RISE', 'DODGE', 'HERO_SLOWWALK', 'MASS_POSE', 'STEP_OUT'],
 'emotion': ['ANGRY', 'SAD', 'TRIUMPHANT', 'TENSE', 'RELIEVED'],
 'romance_musical': ['DANCE_A', 'DANCE_B', 'DANCE_C', 'DANCE_D', 'DANCE_E', 'DANCE_F', 'TWIRL', 'LIFT_SAFE', 'SERENADE', 'ROOFTOP_SIT'],
 'group': ['CROWD_CHEER_A', 'CROWD_CHEER_B', 'CROWD_CHEER_C', 'CLAP', 'GASP', 'BG_WALK_A', 'BG_WALK_B', 'BG_WALK_C', 'QUEUE'],
 'rig': ['SIT', 'STAND', 'LEAN_WALL', 'DOOR_OPEN', 'PHONE_USE']}
STAGES = ['INTRO', 'FIRST_HALF', 'INTERVAL', 'SECOND_HALF', 'CLIMAX']
DIFF = dict(zip(STAGES, [0.35, 0.45, 0.50, 0.55, 0.65]))
CAMS = ['WIDE', 'MEDIUM', 'CLOSE_UP', 'LOW_ANGLE', 'OVER_SHOULDER', 'TRACKING', 'HIGH_ANGLE', 'DUTCH']

# card -> (title, roles, duration, tracks{role:[(t,waypoint,clip)]}, marks[(t,weight)], beats[(t,[best],[ok])])
T = {
 'ACTION': ('Confrontation', ['HERO', 'VILLAIN'], 30,
   {'HERO': [(0, 'entryA', 'WALK_CONFIDENT'), (3, 'markA', 'FACE_OFF'), (8, 'circle1', 'CIRCLE'), (18, 'centre', 'PUNCH_A'), (22, 'centre', 'RISE')], 'VILLAIN': [(1.5, 'entryB', 'STEP_OUT'), (8, 'circle2', 'CIRCLE'), (18, 'centre', 'STUMBLE'), (24, 'cover', 'FALL')]},
   [(3, 1), (12, 1), (22, 1.5), (28, 1)], [(0, ['LOW_ANGLE', 'TRACKING'], ['WIDE']), (8, ['MEDIUM'], ['WIDE', 'OVER_SHOULDER']), (18, ['CLOSE_UP'], ['MEDIUM']), (26, ['WIDE'], ['MEDIUM'])]),
 'EMOTION': ('Heart to heart', ['HERO', 'HEROINE'], 28,
   {'HERO': [(0, 'entryA', 'WALK'), (4, 'markA', 'TALK_A'), (14, 'markA', 'LISTEN_A'), (22, 'markA', 'SAD')], 'HEROINE': [(0, 'markB', 'IDLE_A'), (4, 'markB', 'LISTEN_B'), (14, 'markB', 'CRY'), (22, 'markB', 'HUG')]},
   [(4, 1), (14, 1.5), (21, 1)], [(0, ['WIDE'], ['MEDIUM']), (6, ['OVER_SHOULDER'], ['MEDIUM']), (14, ['CLOSE_UP'], ['MEDIUM']), (22, ['CLOSE_UP'], ['MEDIUM', 'WIDE'])]),
 'COMEDY': ('Chaos', ['HERO', 'EXTRA'], 26,
   {'HERO': [(0, 'entryA', 'RUN'), (5, 'centre', 'SURPRISE'), (12, 'markA', 'ARGUE'), (20, 'exit', 'LAUGH')], 'EXTRA': [(2, 'entryB', 'BG_WALK_A'), (9, 'centre', 'GASP'), (16, 'markB', 'CROWD_CHEER_A')]},
   [(3, 1), (9, 1), (16, 1), (22, 1)], [(0, ['WIDE'], ['MEDIUM']), (8, ['MEDIUM'], ['WIDE']), (15, ['WIDE'], ['TRACKING']), (21, ['MEDIUM'], ['CLOSE_UP'])]),
 'ROMANCE': ('Walk and talk', ['HERO', 'HEROINE'], 32,
   {'HERO': [(0, 'entryA', 'WALK'), (10, 'markA', 'TALK_B'), (22, 'markB', 'SHY')], 'HEROINE': [(0, 'entryA', 'WALK'), (10, 'markA', 'LISTEN_A'), (22, 'markB', 'TWIRL')]},
   [(5, 1), (15, 1), (26, 1.5)], [(0, ['TRACKING'], ['WIDE']), (10, ['MEDIUM'], ['TRACKING']), (22, ['CLOSE_UP'], ['MEDIUM']), (29, ['WIDE'], ['MEDIUM'])]),
 'TWIST': ('The reveal', ['HERO', 'VILLAIN'], 24,
   {'HERO': [(0, 'entryA', 'SNEAK'), (8, 'markA', 'TENSE'), (14, 'markA', 'SURPRISE')], 'VILLAIN': [(6, 'entryB', 'WALK_CONFIDENT'), (12, 'centre', 'POINT'), (18, 'centre', 'TRIUMPHANT')]},
   [(6, 1), (12, 2), (18, 1)], [(0, ['MEDIUM'], ['WIDE']), (10, ['CLOSE_UP'], ['MEDIUM']), (15, ['LOW_ANGLE'], ['CLOSE_UP']), (20, ['WIDE'], ['MEDIUM'])]),
 'REVENGE': ('Settling scores', ['HERO', 'VILLAIN'], 30,
   {'HERO': [(0, 'entryA', 'HERO_SLOWWALK'), (6, 'markA', 'ANGRY'), (16, 'centre', 'PUNCH_B'), (24, 'centre', 'TRIUMPHANT')], 'VILLAIN': [(2, 'entryB', 'STEP_OUT'), (10, 'circle2', 'CIRCLE'), (16, 'centre', 'BLOCK_A'), (22, 'cover', 'FALL')]},
   [(5, 1), (13, 1), (22, 1.5), (27, 1)], [(0, ['LOW_ANGLE'], ['TRACKING']), (8, ['MEDIUM'], ['OVER_SHOULDER']), (16, ['CLOSE_UP'], ['MEDIUM']), (24, ['WIDE'], ['LOW_ANGLE'])]),
 'MYSTERY': ('Following the clue', ['HERO', 'EXTRA'], 28,
   {'HERO': [(0, 'entryA', 'SNEAK'), (8, 'markA', 'TENSE'), (16, 'markB', 'SURPRISE'), (22, 'exit', 'RUN')], 'EXTRA': [(10, 'markB', 'IDLE_B'), (18, 'cover', 'STEP_OUT')]},
   [(4, 1), (12, 1), (20, 1.5)], [(0, ['TRACKING'], ['WIDE']), (8, ['OVER_SHOULDER'], ['MEDIUM']), (16, ['CLOSE_UP'], ['MEDIUM']), (22, ['HIGH_ANGLE'], ['WIDE'])]),
 'MASS_MOMENT': ('Hero entry', ['HERO', 'EXTRA'], 26,
   {'HERO': [(0, 'entryA', 'HERO_SLOWWALK'), (10, 'centre', 'MASS_POSE'), (18, 'centre', 'TRIUMPHANT')], 'EXTRA': [(0, 'markB', 'CROWD_CHEER_B'), (10, 'markB', 'CROWD_CHEER_C'), (18, 'markB', 'CLAP')]},
   [(4, 1), (10, 1.5), (18, 1), (24, 1)], [(0, ['LOW_ANGLE'], ['TRACKING']), (8, ['TRACKING'], ['LOW_ANGLE']), (14, ['WIDE'], ['LOW_ANGLE']), (20, ['LOW_ANGLE'], ['MEDIUM'])]),
 'SACRIFICE': ('The last stand', ['HERO', 'HEROINE'], 30,
   {'HERO': [(0, 'entryA', 'WALK'), (8, 'markA', 'TALK_C'), (18, 'markA', 'BOW'), (24, 'exit', 'WALK')], 'HEROINE': [(0, 'markB', 'SAD'), (8, 'markB', 'LISTEN_A'), (18, 'markB', 'CRY')]},
   [(5, 1), (15, 1.5), (25, 1)], [(0, ['MEDIUM'], ['WIDE']), (10, ['CLOSE_UP'], ['MEDIUM']), (18, ['CLOSE_UP'], ['OVER_SHOULDER']), (25, ['WIDE'], ['MEDIUM'])]),
 'VICTORY': ('Triumph', ['HERO', 'EXTRA'], 28,
   {'HERO': [(0, 'entryA', 'RUN'), (10, 'centre', 'TRIUMPHANT'), (20, 'centre', 'MASS_POSE')], 'EXTRA': [(4, 'markB', 'CROWD_CHEER_A'), (12, 'markB', 'CROWD_CHEER_B'), (20, 'markB', 'CLAP')]},
   [(3, 1), (12, 1.5), (22, 1)], [(0, ['WIDE'], ['TRACKING']), (8, ['LOW_ANGLE'], ['MEDIUM']), (16, ['TRACKING'], ['WIDE']), (22, ['WIDE'], ['LOW_ANGLE'])]),
}

def main():
    anim = {'groups': CLIPS, 'all': sorted({c for v in CLIPS.values() for c in v}), 'note': 'Unity maps each id to a retargetable humanoid clip'}
    (C / 'animations.json').write_text(json.dumps(anim, indent=1))
    cards = [c['id'] for c in json.loads((C / 'sceneCards.json').read_text())['cards']]
    assert set(cards) == set(T), (cards, list(T))
    scenes = []
    for card in cards:
        title, roles, dur, tracks, marks, beats = T[card]
        for st in STAGES:
            scenes.append({'sceneId': f'{card.lower()}_{st.lower()}_01', 'title': title, 'cardId': card, 'stage': st, 'roles': roles, 'difficulty': DIFF[st],
                           'choreography': {'durationSec': dur,
                                            'tracks': {r: [{'t': t, 'wp': wp, 'clip': cl} for t, wp, cl in tr] for r, tr in tracks.items()},
                                            'marks': [{'id': f'm{i + 1}', 't': t, 'w': w} for i, (t, w) in enumerate(marks)],
                                            'beats': [{'t': t, 'best': b, 'ok': o} for t, b, o in beats]}})
    (C / 'scenes.json').write_text(json.dumps({'status': 'PROPOSED baseline; waypoints are markers every environment prefab provides', 'cameras': CAMS, 'stages': STAGES, 'scenes': scenes}, indent=1))
    print(len(scenes), 'scenes,', len(anim['all']), 'clips')

if __name__ == '__main__':
    main()
