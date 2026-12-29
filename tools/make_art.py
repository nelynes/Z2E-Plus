"""Draws the pictures for the README, the GitHub social preview and the release.

The scenes are drawn on a 320 wide pixel grid and enlarged 4 times. The spell icons and the
shield come from mod/, docs/img/src/link.png is Link's standing sprite from the game, and the
small text uses the installer's 5x7 font (read from android/touch/ZSetup.java).
Run from the repository root:
    python tools/make_art.py
"""
import re
from PIL import Image, ImageDraw

SRC = open('android/touch/ZSetup.java', encoding='utf-8').read()
G = re.search(r'GLYPHS = "((?:[^"\\]|\\.)*)"', SRC).group(1).replace('\\"', '"').replace('\\\\', '\\')
FONT = {G[i]: [int(G[i + 1 + r * 2:i + 3 + r * 2], 16) for r in range(7)] for i in range(0, len(G), 15)}

BLACK, WHITE, DIM = (0, 0, 0), (252, 252, 252), (116, 116, 116)
RED, ORANGE, BLUE = (216, 40, 0), (252, 152, 56), (60, 188, 252)
FONT['&'] = [0b01100, 0b10010, 0b10100, 0b01000, 0b10101, 0b10010, 0b01101]  # not in the app's font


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


# heavy letterforms, 10 wide 13 high
LETTERS = {
'Z':["##########","##########","##########",".......###","......###.",".....###..","....###...","...###....","..###.....",".###......","##########","##########","##########"],
'2':[".########.","##########","###....###",".......###",".......###","......####","...######.","..#####...",".####.....","####......","##########","##########","##########"],
'E':["##########","##########","##########","###.......","###.......","########..","########..","########..","###.......","###.......","##########","##########","##########"],
'P':["#########.","##########","###....###","###.....##","###.....##","###....###","##########","#########.","###.......","###.......","###.......","###.......","###......."],
'L':["###.......","###.......","###.......","###.......","###.......","###.......","###.......","###.......","###.......","###.......","##########","##########","##########"],
'U':["###....###","###....###","###....###","###....###","###....###","###....###","###....###","###....###","###....###","###....###","##########","##########",".########."],
'S':[".#########","##########","###.......","###.......","###.......","#########.","##########",".#########",".......###",".......###",".......###","##########","#########."],
'1':["..####..",".#####..","######..","..####..","..####..","..####..","..####..","..####..","..####..","..####..","########","########","########"],
'0':[".########.","##########","###....###","###....###","###....###","###....###","###....###","###....###","###....###","###....###","##########","##########",".########."],
'.':["...","...","...","...","...","...","...","...","...","...","###","###","###"],
' ':["....."]*13,
}

W = 320                         # the pixel grid
BLACK, SKY = (0, 0, 0), (92, 148, 252)
LOGO_RED, GOLD = (216, 40, 0), (252, 184, 0)
ROCK, ROCK_DARK = (124, 124, 188), (92, 92, 156)
GRASS, HILL = (0, 168, 0), (0, 120, 60)
BRICK, SEAM = (200, 76, 12), (112, 40, 0)


def small(im, x, y, s, col, shadow=None):
    """The 5x7 font at one grid pixel per dot, with an optional shadow one pixel below."""
    if shadow:
        small(im, x + 1, y + 1, s, shadow)
    for ch in s.upper():
        rows = FONT.get(ch)
        for r in range(7 if rows else 0):
            for c in range(5):
                if rows[r] & (16 >> c):
                    im.putpixel((x + c, y + r), col)
        x += 6


def small_width(s):
    return len(s) * 6 - 1


def logo(im, y, s, k, col):
    """Big flat letters with a black shadow, k grid pixels per dot, centered."""
    x = (im.width - k * (sum(len(LETTERS[c][0]) + 2 for c in s) - 2)) // 2
    d = ImageDraw.Draw(im)
    for off, fill in ((k, BLACK), (0, col)):
        cx = x + off
        for c in s:
            for r, row in enumerate(LETTERS[c]):
                for i, ch in enumerate(row):
                    if ch == '#':
                        d.rectangle([cx + i * k, y + off + r * k, cx + i * k + k - 1, y + off + r * k + k - 1], fill=fill)
            cx += (len(LETTERS[c][0]) + 2) * k


def art(path):
    return Image.open(path).convert('RGBA')


def stamp(im, s, x, y):
    im.paste(s, (x, y), s)


def mountain(im, x, top, base, flat):
    """A stepped mountain: lit on the left, dark on the right."""
    d = ImageDraw.Draw(im)
    for y in range(top, base, 2):
        w = flat + (y - top)
        d.rectangle([x - w, y, x + w, y + 1], fill=ROCK)
        d.rectangle([x + flat // 2 + (y - top) // 6 * 2, y, x + w, y + 1], fill=ROCK_DARK)


def hill(im, x, base, w, h):
    d = ImageDraw.Draw(im)
    for i in range(h):
        inset = [10, 6, 4, 2, 1, 1][i] if i < 6 else 0
        d.rectangle([x + inset, base - h + i, x + w - inset, base - h + i], fill=HILL)


def cloud(im, x, y):
    d = ImageDraw.Draw(im)
    for a, b, w, h in ((8, 0, 10, 3), (4, 3, 22, 3), (0, 6, 32, 4)):
        d.rectangle([x + a, y + b, x + a + w - 1, y + b + h - 1], fill=WHITE)


def temple(im, x, y):
    d = ImageDraw.Draw(im)
    wall, lit, door = (188, 188, 188), WHITE, BLACK
    box = lambda a, b, w, h, c: d.rectangle([x + a, y + b, x + a + w - 1, y + b + h - 1], fill=c)
    for i in range(6):
        box(22 - i * 3, i - 26, 6 + i * 6, 1, wall if i else lit)
    box(3, -20, 44, 3, wall)
    box(3, -20, 44, 1, lit)
    for i in range(6):
        box(6 + i * 7, -17, 3, 13, wall)
        box(6 + i * 7, -17, 1, 13, lit)
    box(18, -13, 14, 9, wall)
    box(20, -13, 10, 9, door)
    for i in range(4):
        box(2 - i * 2, i - 4, 46 + i * 4, 1, wall if i % 2 else lit)


def scene(h, gy, clouds):
    """A flat sky, mountains, hills, and the ground from row gy on."""
    im = Image.new('RGB', (W, h), SKY)
    for c in clouds:
        cloud(im, *c)
    for x, top, flat in ((12, 22, 4), (98, 26, 6), (188, 16, 4), (300, 24, 6)):
        mountain(im, x, gy - top, gy, flat)
    for x, w, t in ((62, 44, 9), (132, 30, 6), (196, 52, 9)):
        hill(im, x, gy, w, t)
    temple(im, 254, gy)
    d = ImageDraw.Draw(im)
    d.rectangle([0, gy, W, h], fill=BRICK)
    for y in range(gy + 3, h):
        for x in range(W):
            if (y - gy - 3) % 8 == 7 or (x + 8 * ((y - gy - 3) // 8 % 2)) % 16 == 0:
                im.putpixel((x, y), SEAM)
    d.rectangle([0, gy, W, gy + 2], fill=GRASS)
    link = art('docs/img/src/link.png')
    stamp(im, link, 36, gy + 1 - link.height)
    stamp(im, art('mod/spell_icons/3_fairy.png'), 224, gy - 27)
    return im


def tagline(im, y):
    s = 'ZELDA II ENHANCED, ON ANDROID'
    small(im, (W - small_width(s)) // 2, y, s, WHITE, BLACK)


def save(im, name):
    im.resize((im.width * 4, im.height * 4), 0).save('docs/img/' + name, optimize=True)


def banner():
    im = scene(108, 92, [(-10, 42), (299, 14)])
    logo(im, 8, 'Z2E PLUS', 3, LOGO_RED)
    tagline(im, 55)
    save(im, 'banner.png')


def social():
    """GitHub's social preview, 1280x640. It may crop the edges, so the words stay well inside."""
    im = scene(160, 138, [(22, 12), (240, 8), (270, 92), (18, 90)])
    logo(im, 32, 'Z2E PLUS', 3, LOGO_RED)
    tagline(im, 84)
    save(im, 'social.png')


def release(version):
    """The picture at the top of the release page, 1280x720."""
    im = scene(180, 158, [(28, 74), (250, 86), (274, 4)])
    logo(im, 16, 'Z2E PLUS', 3, LOGO_RED)
    logo(im, 65, version, 3, GOLD)
    tagline(im, 114)
    save(im, 'release_%s.png' % version)


def pad_icon(d, x, y):
    d.rectangle([x + 1, y + 6, x + 22, y + 17], fill=(188, 188, 188))
    d.rectangle([x, y + 9, x + 23, y + 19], fill=(188, 188, 188))
    d.rectangle([x + 9, y + 17, x + 14, y + 19], fill=BLACK)
    d.rectangle([x + 4, y + 10, x + 10, y + 12], fill=BLACK)
    d.rectangle([x + 6, y + 8, x + 8, y + 14], fill=BLACK)
    d.rectangle([x + 15, y + 11, x + 17, y + 13], fill=GOLD)
    d.rectangle([x + 19, y + 9, x + 21, y + 11], fill=LOGO_RED)


def screens_icon(d, x, y):
    for x0, y0, x1, y1, c in ((0, 2, 23, 15, SKY), (4, 8, 18, 19, GRASS), (0, 11, 10, 21, LOGO_RED)):
        d.rectangle([x + x0, y + y0, x + x1, y + y1], fill=WHITE)
        d.rectangle([x + x0 + 1, y + y0 + 1, x + x1 - 1, y + y1 - 1], fill=c)


def tv_icon(d, x, y):
    d.line([x + 7, y + 1, x + 11, y + 5], fill=WHITE)
    d.line([x + 16, y + 1, x + 12, y + 5], fill=WHITE)
    d.rectangle([x, y + 6, x + 23, y + 22], fill=BRICK)
    d.rectangle([x + 2, y + 8, x + 17, y + 20], fill=(0, 88, 248))
    for r in range(9, 21, 2):
        d.line([x + 2, y + r, x + 17, y + r], fill=SKY)
    d.rectangle([x + 20, y + 9, x + 21, y + 10], fill=WHITE)
    d.rectangle([x + 20, y + 13, x + 21, y + 14], fill=WHITE)


def features():
    spell = lambda n: art('mod/spell_icons/%s.png' % n)
    shield = art('mod/hud_icons/shield.png').resize((24, 24), 0)
    cards = [
        ('TOUCH OR GAMEPAD', 'WITH HOTKEY COMBOS', pad_icon), ('ANY (MOST) SCREENS', '16:9, 4:3 OR SQUARE', screens_icon),
        ('SAVE STATES-ISH', 'ONE FOR EACH FILE', spell('2_heal')), ('QUICK SPELL', 'CAST IT WITH R1', spell('7_thunder')),
        ('DIFFICULTY &', 'ACCESSIBILITY OPTIONS', spell('0_protect')), ('REDUX RULES', 'FROM ZELDA II REDUX', shield),
        ('HARDCORE MODE', 'ONE RUN, NO CONTINUE', spell('4_fire')), ('SCREEN FILTERS', 'SCANLINES, CRT, LCD', tv_icon),
    ]
    w = 336                     # a little wider than the scenes, for the longest line
    im = Image.new('RGB', (w, 24 + 4 * 34 + 4), BLACK)
    d = ImageDraw.Draw(im)
    d.rectangle([3, 12, w - 4, im.height - 4], outline=WHITE, width=2)
    s = 'WHAT PLUS ADDS'
    x = (w - small_width(s)) // 2
    d.rectangle([x - 6, 9, x + small_width(s) + 5, 16], fill=BLACK)
    small(im, x, 9, s, GOLD)
    for i, (name, what, icon) in enumerate(cards):
        x, y = 10 + i % 2 * 164, 24 + i // 2 * 34
        if callable(icon):
            icon(d, x + 3, y + 3)
        else:
            stamp(im, icon, x + 3, y + 3)
        assert small_width(what) <= 127, what
        small(im, x + 30, y + 6, name, WHITE)
        small(im, x + 30, y + 18, what, WHITE if name.endswith('&') else (152, 184, 252))
    save(im, 'features.png')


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


if __name__ == '__main__':
    banner()
    social()
    release('1.0')
    features()
    installer()
