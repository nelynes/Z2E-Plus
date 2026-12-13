"""Draws the README pictures in the installer's style: the same 5x7 pixel font
(read from android/touch/ZSetup.java), black ground, square white frames, no
gradients or rounded corners. Run from the repository root:
    python tools/make_art.py
"""
import re
from PIL import Image, ImageDraw

SRC = open('android/touch/ZSetup.java', encoding='utf-8').read()
G = re.search(r'GLYPHS = "((?:[^"\\]|\\.)*)"', SRC).group(1).replace('\\"', '"').replace('\\\\', '\\')
FONT = {G[i]: [int(G[i + 1 + r * 2:i + 3 + r * 2], 16) for r in range(7)] for i in range(0, len(G), 15)}

BLACK, WHITE, DIM = (0, 0, 0), (252, 252, 252), (116, 116, 116)
RED, ORANGE, BLUE = (216, 40, 0), (252, 152, 56), (60, 188, 252)


def width(text, dot):
    return len(text) * 7 * dot - 2 * dot


def text(d, x, y, s, dot, col, shadow=None):
    if shadow:
        text(d, x + dot, y + dot, s, dot, shadow)
    for ch in s.upper():
        rows = FONT.get(ch)
        if rows:
            for r in range(7):
                for c in range(5):
                    if rows[r] & (16 >> c):
                        d.rectangle([x + c * dot, y + r * dot, x + (c + 2) * dot - 1, y + (r + 1) * dot - 1], fill=col)
        x += 7 * dot


def center(d, w, y, s, dot, col, shadow=None):
    text(d, (w - width(s, dot)) // 2, y, s, dot, col, shadow)


def frame(d, x0, y0, x1, y1, t, col):
    """The game's double line frame: outer line, a gap, inner line."""
    for k in range(2):
        o = k * 2 * t
        d.rectangle([x0 + o, y0 + o, x1 - o, y0 + o + t - 1], fill=col)
        d.rectangle([x0 + o, y1 - o - t + 1, x1 - o, y1 - o], fill=col)
        d.rectangle([x0 + o, y0 + o, x0 + o + t - 1, y1 - o], fill=col)
        d.rectangle([x1 - o - t + 1, y0 + o, x1 - o, y1 - o], fill=col)


def banner():
    W, H = 1280, 300
    im = Image.new('RGB', (W, H), BLACK)
    d = ImageDraw.Draw(im)
    frame(d, 8, 8, W - 9, H - 9, 4, WHITE)
    center(d, W, 58, '- Z2E PLUS -', 12, RED, shadow=(90, 16, 0))
    center(d, W, 172, 'ZELDA II ENHANCED, ON ANDROID', 4, WHITE)
    center(d, W, 228, 'TOUCH  -  CONTROLLERS  -  SAVE STATES  -  ANY SCREEN', 2, ORANGE)
    im.save('docs/img/banner.png', optimize=True)


def features():
    rows = [
        ('TOUCH CONTROLS', 'MOVE, RESIZE AND FADE EVERY BUTTON'),
        ('CONTROLLERS', 'FULL GAMEPAD SUPPORT, HOTKEY COMBOS'),
        ('SAVE STATES', 'SAVE AND LOAD ANYWHERE'),
        ('QUICK SPELL', 'CAST YOUR FAVOURITE SPELL WITH R1'),
        ('ANY SCREEN', '16:9, 4:3 AND SQUARE, MENUS FITTED'),
        ('YOUR RULES', 'TUNE DAMAGE, MAGIC, LIVES AND MORE'),
    ]
    W, dot = 1280, 3
    H = 86 + len(rows) * 52 + 30
    im = Image.new('RGB', (W, H), BLACK)
    d = ImageDraw.Draw(im)
    frame(d, 8, 8, W - 9, H - 9, 4, WHITE)
    center(d, W, 38, 'WHAT YOU GET', 4, RED)
    y = 100
    for name, what in rows:
        text(d, 70, y, '>', dot, ORANGE)
        text(d, 112, y, name, dot, ORANGE)
        assert 460 + width(what, dot) < W - 40, what
        text(d, 460, y, what, dot, WHITE)
        y += 52
    im.save('docs/img/features.png', optimize=True)


def installer():
    """A picture of the setup screen the app shows on first start."""
    W, H = 1280, 640
    im = Image.new('RGB', (W, H), BLACK)
    d = ImageDraw.Draw(im)
    frame(d, 14, 14, W - 15, H - 15, 4, WHITE)
    center(d, W, 54, '- Z2E PLUS -', 7, RED)
    lines = ["THIS APP NEEDS YOUR OWN COPY OF ZELDA II ENHANCED",
             "(ZALIA) VERSION 1.7.12 FOR WINDOWS.", "",
             "1. DOWNLOAD THE FREE ZIP FROM HOVERBAT'S PAGE",
             "   (THE BUTTON BELOW OPENS IT).",
             "2. COME BACK HERE AND CHOOSE THAT ZIP.",
             "   YOU DO NOT NEED TO UNZIP IT."]
    y = 150
    for l in lines:
        text(d, 80, y, l, 3, WHITE)
        y += 38
    bw, gap, x = 350, 30, (W - 3 * 350 - 2 * 30) // 2
    for i, (t, c) in enumerate([("CHOOSE THE ZALIA ZIP", ORANGE), ("OPEN HOVERBAT'S PAGE", WHITE), ("EXIT", WHITE)]):
        x0 = x + i * (bw + gap)
        frame(d, x0, 480, x0 + bw, 576, 4, c)
        text(d, x0 + (bw - width(t, 2)) // 2, 521, t, 2, c)
    im.save('docs/img/installer.png', optimize=True)


def social():
    """GitHub's social preview: 1280x640, with the important part inside a 40 px safe margin."""
    W, H = 1280, 640
    im = Image.new('RGB', (W, H), BLACK)
    d = ImageDraw.Draw(im)
    frame(d, 24, 24, W - 25, H - 25, 5, WHITE)
    center(d, W, 120, 'Z2E PLUS', 14, RED, shadow=(90, 16, 0))
    center(d, W, 262, 'ZELDA II ENHANCED', 6, WHITE)
    center(d, W, 330, 'ON ANDROID', 6, WHITE)
    tags = ['TOUCH', 'CONTROLLERS', 'SAVE STATES', 'ANY SCREEN']
    bw, gap, y0, y1 = 264, 10, 440, 520  # keep inside GitHub's 80 px safe area
    x = (W - 4 * bw - 3 * gap) // 2
    for i, t in enumerate(tags):
        x0 = x + i * (bw + gap)
        frame(d, x0, y0, x0 + bw, y1, 4, ORANGE)
        text(d, x0 + (bw - width(t, 3)) // 2, (y0 + y1) // 2 - 10, t, 3, ORANGE)
    im.save('docs/img/social.png', optimize=True)


if __name__ == '__main__':
    social()
    banner()
    features()
    installer()
