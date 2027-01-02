#!/usr/bin/env python3
"""Erzeugt App-Symbole und TV-Banner für alle App-Hüllen (braucht Pillow).

Aufruf im Repo-Wurzelordner:  python3 tools/make_icons.py
Ergebnis wird committet; nur neu erzeugen, wenn sich das Aussehen ändern soll.
"""
import os
from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
FONT = os.path.join(ROOT, 'fonts', 'bangers-latin.woff2')
YEL, RED, INK, WHITE, ASPH, GRASS = (255, 210, 63), (232, 49, 47), (17, 17, 17), (255, 255, 255), (58, 58, 64), (63, 160, 80)


def text(d, xy, s, size, fill, stroke, shadow=None, anchor='mm'):
    f = ImageFont.truetype(FONT, size)
    if shadow:
        off, col = shadow
        d.text((xy[0] + off, xy[1] + off), s, font=f, fill=col, anchor=anchor, stroke_width=stroke, stroke_fill=col)
    d.text(xy, s, font=f, fill=fill, anchor=anchor, stroke_width=stroke, stroke_fill=INK)


def track(d, box, w):
    """Stück Rennstrecke: Asphaltbogen mit rot-weißem Curb."""
    x0, y0, x1, y1 = box
    d.ellipse(box, outline=INK, width=w + 8)
    # Curb als gestrichelter Bogen
    steps = 28
    for i in range(steps):
        a0, a1 = i * 360 / steps, (i + 1) * 360 / steps
        d.arc(box, a0, a1, fill=RED if i % 2 else WHITE, width=w + 2)
    inner = (x0 + w * .22, y0 + w * .22, x1 - w * .22, y1 - w * .22)
    d.ellipse(inner, outline=ASPH, width=int(w * .78))
    # Mittellinie
    mid = (x0 + w * .5, y0 + w * .5, x1 - w * .5, y1 - w * .5)
    for i in range(0, 360, 20):
        d.arc(mid, i, i + 9, fill=YEL, width=max(2, w // 12))


def art(d, S, ox=0, oy=0):
    """Symbolinhalt (Strecke, Auto, Schriftzug) in ein Quadrat der Kantenlänge S ab (ox, oy)."""
    m = S * .13
    track(d, (ox + m, oy + m * 1.15, ox + S - m, oy + S - m * .85), int(S * .11))
    # Auto von oben: Räder, gelbe Karosserie, dunkle Scheibe, rote Streifen
    cx, cy, L, B, lw = ox + S * .5, oy + S * .47, S * .36, S * .19, int(S * .02)
    for wx in (cx - L * .3, cx + L * .28):
        for wy in (cy - B * .56, cy + B * .56):
            d.rounded_rectangle((wx - L * .11, wy - B * .16, wx + L * .11, wy + B * .16), B * .08, fill=(95, 95, 105), outline=INK, width=lw // 2)
    d.rounded_rectangle((cx - L / 2, cy - B / 2, cx + L / 2, cy + B / 2), B * .38, fill=YEL, outline=INK, width=lw)
    d.rectangle((cx - L / 2 + lw, cy - B * .09, cx + L / 2 - lw, cy + B * .09), fill=RED)
    d.rounded_rectangle((cx + L * .02, cy - B * .34, cx + L * .22, cy + B * .34), B * .12, fill=(40, 60, 90), outline=INK, width=lw)
    text(d, (ox + S * .5, oy + S * .82), 'RACER', int(S * .2), YEL, int(S * .018), (int(S * .02), RED))


BG = (10, 10, 12)


def icon(size, shape='round', scale=1.0):
    """shape: 'round' = abgerundetes Quadrat mit Transparenz (Windows, altes Android),
    'square' = volles Quadrat ohne Transparenz (Samsung-TV-Kachel, iOS maskiert selbst),
    'fg' = nur Inhalt auf transparentem Grund (Vordergrund eines adaptiven Android-Symbols).
    scale: Anteil der Fläche, den der Inhalt einnimmt (zentriert)."""
    S = 4 * size   # überabtasten, dann verkleinern = glatte Kanten
    im = Image.new('RGBA', (S, S), (0, 0, 0, 0) if shape != 'square' else BG + (255,))
    d = ImageDraw.Draw(im)
    if shape == 'round':
        d.rounded_rectangle((0, 0, S - 1, S - 1), S * .2, fill=BG)
    C = S * scale
    art(d, C, (S - C) / 2, (S - C) / 2)
    im = im.resize((size, size), Image.LANCZOS)
    return im.convert('RGB') if shape == 'square' else im


def banner(w, h):
    S = 4
    im = Image.new('RGB', (w * S, h * S), (10, 10, 12))
    d = ImageDraw.Draw(im)
    W, H = w * S, h * S
    track(d, (W * .68, -H * .25, W * 1.25, H * .9), int(H * .12))
    text(d, (W * .05, H * .36), 'OBSTACLE', int(H * .3), YEL, int(H * .02), (int(H * .025), RED), anchor='lm')
    text(d, (W * .05, H * .7), 'RACER', int(H * .36), YEL, int(H * .022), (int(H * .03), RED), anchor='lm')
    return im.resize((w, h), Image.LANCZOS)


def save(im, *parts):
    p = os.path.join(ROOT, *parts)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    im.save(p)
    print('  ', os.path.relpath(p, ROOT))


def main():
    dens = {'mdpi': 48, 'hdpi': 72, 'xhdpi': 96, 'xxhdpi': 144, 'xxxhdpi': 192}
    for app in ('android-tv', 'android-phone'):
        for k, px in dens.items():
            save(icon(px), 'apps', app, 'res', 'mipmap-' + k, 'ic_launcher.png')          # Android < 8
            # Android 8+: adaptives Symbol. Ebene 108 dp, davon sichtbar bis 72 dp, sicher im Kreis von 66 dp.
            # Inhalt auf 70 % der Ebene (Ring + Schriftzug bleiben im 66-dp-Kreis) → füllt das sichtbare Symbol fast ganz, die Form (Kreis, Squircle …) macht der Launcher.
            save(icon(px * 108 // 48, 'fg', .7), 'apps', app, 'res', 'mipmap-' + k, 'ic_launcher_fg.png')
        for name in ('ic_launcher.xml', 'ic_launcher_round.xml'):
            p = os.path.join(ROOT, 'apps', app, 'res', 'mipmap-anydpi-v26', name)
            os.makedirs(os.path.dirname(p), exist_ok=True)
            open(p, 'w').write('<?xml version="1.0" encoding="utf-8"?>\n<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
                               '    <background android:drawable="@color/ic_bg"/>\n    <foreground android:drawable="@mipmap/ic_launcher_fg"/>\n</adaptive-icon>\n')
            print('  ', os.path.relpath(p, ROOT))
        p = os.path.join(ROOT, 'apps', app, 'res', 'values', 'ic_colors.xml')
        os.makedirs(os.path.dirname(p), exist_ok=True)
        open(p, 'w').write('<?xml version="1.0" encoding="utf-8"?>\n<resources>\n    <color name="ic_bg">#0A0A0C</color>\n</resources>\n')
        print('  ', os.path.relpath(p, ROOT))
    save(banner(320, 180), 'apps', 'android-tv', 'res', 'drawable-xhdpi', 'banner.png')
    save(icon(1024, 'square', .92), 'apps', 'ios', 'ObstacleRacer', 'Assets.xcassets', 'AppIcon.appiconset', 'icon-1024.png')   # iOS rundet selbst ab
    ico = icon(256)
    p = os.path.join(ROOT, 'apps', 'windows', 'app.ico')
    os.makedirs(os.path.dirname(p), exist_ok=True)
    ico.save(p, sizes=[(16, 16), (24, 24), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)])
    print('  ', os.path.relpath(p, ROOT))
    save(icon(512), 'apps', 'icon-preview.png')
    save(icon(512, 'square', .96), 'apps', 'samsung-tv', 'icon.png')   # Samsung/Tizen: eckige Kachel, volles Quadrat ohne Transparenz


if __name__ == '__main__':
    main()
