#!/usr/bin/env python3
"""Erzeugt manifest.json für die App-Hüllen (apps/*).

Das Manifest listet alle Web-Dateien, die die Apps offline brauchen, mit
sha256 und Größe. Die Apps vergleichen beim Start ihr lokales Manifest mit dem
auf GitHub Pages und laden nur geänderte Dateien nach.

Aufruf (im Repo-Wurzelordner):   python3 tools/make_manifest.py
Prüfen, ob es aktuell ist:       python3 tools/make_manifest.py --check

Nach JEDER Änderung an Web-Dateien (index.html, anleitung.html, *.js, fonts/…)
ausführen und manifest.json mit committen.
"""
import hashlib, json, os, sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
# Was zur Web-App gehört: Dateien im Wurzelordner mit diesen Endungen + Ordner fonts/
EXT = ('.html', '.js', '.css', '.woff2', '.png', '.svg', '.ico', '.webp', '.json', '.mp3', '.ogg', '.wav')
DIRS = ('fonts',)
SKIP = {'manifest.json'}
# Mindestversion der App-Hülle, die dieses Web-Paket versteht. Nur erhöhen, wenn
# die Web-App eine neue Funktion der Hülle voraussetzt.
MIN_SHELL = 1


def collect():
    out = []
    for name in sorted(os.listdir(ROOT)):
        p = os.path.join(ROOT, name)
        if os.path.isfile(p) and name.endswith(EXT) and name not in SKIP and not name.startswith('.'):
            out.append(name)
    for d in DIRS:
        base = os.path.join(ROOT, d)
        if not os.path.isdir(base):
            continue
        for dp, _, fns in os.walk(base):
            for fn in sorted(fns):
                if fn.startswith('.'):
                    continue
                rel = os.path.relpath(os.path.join(dp, fn), ROOT).replace(os.sep, '/')
                out.append(rel)
    return sorted(out)


def build():
    files = []
    for rel in collect():
        with open(os.path.join(ROOT, rel), 'rb') as f:
            data = f.read()
        files.append({'path': rel, 'sha256': hashlib.sha256(data).hexdigest(), 'size': len(data)})
    # Version = Hash über alle Dateihashes: ändert sich genau dann, wenn sich Inhalt ändert
    h = hashlib.sha256()
    for f in files:
        h.update((f['path'] + ':' + f['sha256'] + '\n').encode())
    return {
        'app': 'ObstacleRacer',
        'format': 1,
        'version': h.hexdigest()[:12],
        'minShell': MIN_SHELL,
        'entry': 'index.html',
        'files': files,
    }


def compat_warnings():
    """Ältere Fernseher (Samsung Tizen 5/6 = Chromium 63–76) kennen kein ?? / ?. und in CSS kein inset sowie
    clamp()/min()/max() ohne Ersatzwert. Ein einziges ?? macht dort das ganze Skript kaputt (schwarzes Bild)."""
    import re
    warn = []
    for name in sorted(os.listdir(ROOT)):
        if not name.endswith(('.html', '.js')) or name == 'manifest.json':
            continue
        with open(os.path.join(ROOT, name), encoding='utf-8') as f:
            lines = f.read().split('\n')
        for i, ln in enumerate(lines, 1):
            if len(ln) > 3000:
                continue   # minifizierte Bibliotheken: einmal mit esbuild --target=chrome63 umgerechnet
            code = re.sub(r"'(?:[^'\\]|\\.)*'|\"(?:[^\"\\]|\\.)*\"", "''", ln)   # Zeichenketten ausblenden
            code = re.sub(r'//.*$', '', code)
            if re.search(r'\?\?|\?\.[A-Za-z_$\[(]', code):
                warn.append('%s:%d: ?? oder ?. (erst ab Chromium 80)' % (name, i))
            if re.search(r'(?<![\w-])inset\s*:', ln):
                warn.append('%s:%d: CSS inset (erst ab Chromium 87) – top/right/bottom/left nehmen' % (name, i))
    return warn


def main():
    for w in compat_warnings():
        print('WARNUNG Kompatibilität:', w)
    m = build()
    text = json.dumps(m, indent=1, ensure_ascii=False) + '\n'
    path = os.path.join(ROOT, 'manifest.json')
    if '--check' in sys.argv:
        try:
            with open(path, encoding='utf-8') as f:
                old = f.read()
        except FileNotFoundError:
            old = ''
        if old != text:
            print('manifest.json ist NICHT aktuell – bitte python3 tools/make_manifest.py ausführen')
            sys.exit(1)
        print('manifest.json ist aktuell (Version %s)' % m['version'])
        return
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        f.write(text)
    print('manifest.json geschrieben: Version %s, %d Dateien, %d Bytes' % (
        m['version'], len(m['files']), sum(f['size'] for f in m['files'])))


if __name__ == '__main__':
    main()
