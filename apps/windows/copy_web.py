#!/usr/bin/env python3
"""Kopiert die Web-App laut manifest.json (Repo-Wurzel) in den angegebenen Ordner (web/ im App-Bundle).
   Mit --zip <datei>: stattdessen als ZIP (für die Windows-exe, die sie einbettet)."""
import json, os, shutil, sys
root = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
m = json.load(open(os.path.join(root, 'manifest.json'), encoding='utf-8'))
if sys.argv[1] == '--zip':
    import zipfile
    out = sys.argv[2]; os.makedirs(os.path.dirname(os.path.abspath(out)), exist_ok=True)
    with zipfile.ZipFile(out, 'w', zipfile.ZIP_DEFLATED) as z:
        for f in m['files']: z.write(os.path.join(root, *f['path'].split('/')), f['path'])
        z.write(os.path.join(root, 'manifest.json'), 'manifest.json')
    print('web.zip <- Web-Version', m['version'], '(%d Dateien)' % len(m['files']))
    sys.exit(0)
dst = sys.argv[1]
shutil.rmtree(dst, ignore_errors=True)
for f in m['files']:
    p = os.path.join(dst, *f['path'].split('/'))
    os.makedirs(os.path.dirname(p), exist_ok=True)
    shutil.copyfile(os.path.join(root, *f['path'].split('/')), p)
shutil.copyfile(os.path.join(root, 'manifest.json'), os.path.join(dst, 'manifest.json'))
print('web/ <- Web-Version', m['version'], '(%d Dateien)' % len(m['files']))
