#!/usr/bin/env python3
"""Kopiert die Web-App laut manifest.json (Repo-Wurzel) in den angegebenen Ordner (web/ im App-Bundle bzw. neben der exe)."""
import json, os, shutil, sys
root = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
dst = sys.argv[1]
m = json.load(open(os.path.join(root, 'manifest.json'), encoding='utf-8'))
shutil.rmtree(dst, ignore_errors=True)
for f in m['files']:
    p = os.path.join(dst, *f['path'].split('/'))
    os.makedirs(os.path.dirname(p), exist_ok=True)
    shutil.copyfile(os.path.join(root, *f['path'].split('/')), p)
shutil.copyfile(os.path.join(root, 'manifest.json'), os.path.join(dst, 'manifest.json'))
print('web/ <- Web-Version', m['version'], '(%d Dateien)' % len(m['files']))
