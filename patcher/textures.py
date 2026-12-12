"""Rebuilds the Android build's texture pages from the player's own copy of the game.

The patch only says where each picture goes. The pixels come from the texture pages
of the player's data.win, so no game art is shipped. Pictures that are new in this
mod (spell icons, half heart) are shipped as small PNGs of our own.
"""
import io
from PIL import Image

BORDER = 2


def plan(official, ours):
    """Made on the developer side: one entry per texture item of our build."""
    a = official.textures_by_name()
    b = ours.textures_by_name()
    pages = []
    for png in ours.pages():
        w, h = Image.open(io.BytesIO(png)).size
        pages.append({'w': w, 'h': h, 'items': []})
    new_art = []
    seen = set()
    for key, ptrs in b.items():
        for i, ptr in enumerate(ptrs):
            if ptr in seen:
                continue
            seen.add(ptr)
            t = ours.tpag(ptr)
            item = {'x': t['x'], 'y': t['y'], 'w': t['w'], 'h': t['h']}
            if key in a and i < len(a[key]):
                s = official.tpag(a[key][i])
                if (s['w'], s['h']) != (t['w'], t['h']):
                    raise ValueError('size changed: %s %d' % (key, i))
                item['from'] = [s['page'], s['x'], s['y']]
            else:
                item['art'] = '%s_%d.png' % (key.split(':', 1)[1], i)
                new_art.append((item['art'], t))
            pages[t['page']]['items'].append(item)
    return pages, new_art


def crop(page_png, t):
    """Developer side: cut a new picture, with its border, out of our own page."""
    im = Image.open(io.BytesIO(page_png)).convert('RGBA')
    return im.crop((t['x'] - BORDER, t['y'] - BORDER, t['x'] + t['w'] + BORDER, t['y'] + t['h'] + BORDER))


def build(pages_plan, official_pngs, art):
    """Player side: returns the PNG bytes of every page."""
    src = [Image.open(io.BytesIO(p)).convert('RGBA') for p in official_pngs]
    out = []
    for pg in pages_plan:
        im = Image.new('RGBA', (pg['w'], pg['h']), (0, 0, 0, 0))
        for pass_border in (BORDER, 0):  # borders first, so no border covers a picture
            for it in pg['items']:
                x, y, w, h = it['x'], it['y'], it['w'], it['h']
                if 'from' in it:
                    p, sx, sy = it['from']
                    piece = src[p].crop((sx - pass_border, sy - pass_border, sx + w + pass_border, sy + h + pass_border))
                else:
                    a = art[it['art']]
                    d = BORDER - pass_border
                    piece = a.crop((d, d, a.size[0] - d, a.size[1] - d))
                im.paste(piece, (x - pass_border, y - pass_border))
        buf = io.BytesIO()
        im.save(buf, 'PNG', optimize=False, compress_level=6)
        out.append(buf.getvalue())
    return out
