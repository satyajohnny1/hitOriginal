#!/usr/bin/env python3
"""Adds the local HitandFut package to a Unity project's Packages/manifest.json (run after creating the project in Unity Hub).
Usage: python3 add-unity-package.py [path-to-unity-project]   (default: v2-app/unity-project)"""
import json, sys
from pathlib import Path
root = Path(__file__).resolve().parents[1]
proj = Path(sys.argv[1]) if len(sys.argv) > 1 else root / 'unity-project'
manifest = proj / 'Packages' / 'manifest.json'
if not manifest.exists():
    sys.exit(f'{manifest} not found. Create the project in Unity Hub first (Universal 3D template, location v2-app, name unity-project).')
pkg = (root / 'unity-packages' / 'com.hitandfut.core').resolve()
rel = Path(__import__('os').path.relpath(pkg, manifest.parent))           # relative to the Packages folder, as Unity expects for file: references
data = json.loads(manifest.read_text())
data.setdefault('dependencies', {})['com.hitandfut.core'] = f'file:{rel.as_posix()}'
data.setdefault('testables', [])
if 'com.hitandfut.core' not in data['testables']: data['testables'].append('com.hitandfut.core')      # lets the Test Runner see the package tests
manifest.write_text(json.dumps(data, indent=2) + '\n')
print('added com.hitandfut.core ->', data['dependencies']['com.hitandfut.core'])
