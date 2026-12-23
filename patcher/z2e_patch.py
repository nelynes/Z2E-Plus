"""Z2E Plus Android patcher.

Turns HoverBat's Zelda II Enhanced (ZALiA 1.7.12, Windows release from
https://hoverbat.itch.io/ziiaol) into an Android app with the Z2E Plus changes.

usage: python z2e_patch.py [GAME] [-o OUT.apk]
  GAME  the ZALiA 1.7.12 Windows zip, or the folder it was unzipped to.
        Without it a small window opens to choose it.
"""
import argparse, hashlib, io, json, os, sys, threading, urllib.request, zipfile

HERE = os.path.dirname(os.path.abspath(getattr(sys, '_MEIPASS', '') and sys.executable or __file__))
BUNDLE = getattr(sys, '_MEIPASS', os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, BUNDLE)
import bsdiff4
from PIL import Image
import gmdata, textures, audio, apksign, axml

PATCH_DIR = next(p for p in (os.path.join(BUNDLE, 'patch'), os.path.join(BUNDLE, '..', 'patch')) if os.path.isdir(p))
DOWNLOADS = {
    'wrapper': ('AM2RWrapper.apk',
                'https://gitlab.com/am2r-community-developers/AM2R-Autopatcher-Android/-/raw/main/data/android/AM2RWrapper.apk'),
    'runner': ('zelda2enhanced.zip',
               'https://github.com/JeodC/RHH-Ports/releases/download/ports-latest/zelda2enhanced.zip'),
}
SKIP = ('data.win', 'options.ini')


def md5(b):
    return hashlib.md5(b).hexdigest()


class Game:
    """The player's ZALiA files, from a zip or a folder."""

    def __init__(self, path):
        self.files = {}
        if os.path.isdir(path):
            root = self._find_root_dir(path)
            for r, ds, fs in os.walk(root):
                for f in fs:
                    full = os.path.join(r, f)
                    self.files[os.path.relpath(full, root).replace(os.sep, '/')] = full
            self.read = lambda n: open(self.files[n], 'rb').read()
        else:
            z = zipfile.ZipFile(path)
            names = [n for n in z.namelist() if not n.endswith('/')]
            dw = [n for n in names if n.split('/')[-1] == 'data.win']
            if not dw:
                raise SystemExit('No data.win in that zip. Is it the ZALiA Windows release?')
            pre = dw[0][:-len('data.win')]
            for n in names:
                if n.startswith(pre):
                    self.files[n[len(pre):]] = n
            self.read = lambda n: z.read(self.files[n])

    @staticmethod
    def _find_root_dir(path):
        for r, ds, fs in os.walk(path):
            if 'data.win' in fs:
                return r
        raise SystemExit('No data.win in that folder. Is it the ZALiA Windows release?')


def fetch(kind, expect_md5, log):
    name, url = DOWNLOADS[kind]
    cache = os.path.join(HERE, 'downloads')
    os.makedirs(cache, exist_ok=True)
    path = os.path.join(cache, name)
    if not (os.path.exists(path) and md5(open(path, 'rb').read()) == expect_md5):
        log('Downloading %s...' % name)
        req = urllib.request.Request(url, headers={'User-Agent': 'z2e-plus-patcher'})
        data = urllib.request.urlopen(req, timeout=120).read()
        if md5(data) != expect_md5:
            raise SystemExit('%s from %s is not the expected file (it may have been updated). '
                             'Please check for a newer patcher.' % (name, url))
        open(path, 'wb').write(data)
    return open(path, 'rb').read()


def build(game_path, out_path, log=print):
    info = json.load(open(os.path.join(PATCH_DIR, 'patch.json')))
    log('Z2E Plus patch %s' % info['version'])
    g = Game(game_path)
    for f, h in info['inputs'].items():
        if f not in g.files:
            raise SystemExit('%s is missing from the game files.' % f)
    off_raw = g.read('data.win')
    if md5(off_raw) != info['inputs']['data.win']:
        raise SystemExit('This is not ZALiA 1.7.12 (data.win does not match). '
                         'Please download version 1.7.12 for Windows from hoverbat.itch.io/ziiaol.')
    off = gmdata.Data(off_raw)

    log('Patching the game code...')
    prefix = bsdiff4.patch(off.prefix(), open(os.path.join(PATCH_DIR, 'data_prefix.bsdiff'), 'rb').read())
    if md5(prefix) != info['prefix_md5']:
        raise SystemExit('Patching the game code failed.')

    log('Rebuilding the texture pages from your copy...')
    plan = json.load(open(os.path.join(PATCH_DIR, 'textures.json')))
    art = {}
    for pg in plan:
        for it in pg['items']:
            if 'art' in it and it['art'] not in art:
                art[it['art']] = Image.open(os.path.join(PATCH_DIR, 'art', it['art'])).convert('RGBA')
    pages = textures.build(plan, off.pages(), art)
    data_win = gmdata.build(prefix, pages, info['txtr_unknown'], off.audo())

    ag1 = g.read('audiogroup1.dat')
    if md5(ag1) != info['inputs']['audiogroup1.dat']:
        raise SystemExit('audiogroup1.dat does not match ZALiA 1.7.12.')
    data_win, ag1 = audio.shrink(data_win, ag1, 1, log)

    wrapper = zipfile.ZipFile(io.BytesIO(fetch('wrapper', info['wrapper_md5'], log)))
    runner_zip = zipfile.ZipFile(io.BytesIO(fetch('runner', info['runner_md5'], log)))
    runner = zipfile.ZipFile(io.BytesIO(runner_zip.read('zelda2enhanced/zelda2enhanced.port')))

    log('Putting the app together...')
    entries = []
    for e in info['apk']:
        if 'from' in e:
            src = wrapper if e['from'][0] == 'wrapper' else runner
            data = src.read(e['from'][1])
        elif 'diff' in e:
            data = bsdiff4.patch(wrapper.read(e['diff'][1]), open(os.path.join(PATCH_DIR, e['diff'][2]), 'rb').read())
        else:
            data = open(os.path.join(PATCH_DIR, e['file']), 'rb').read()
        if md5(data) != e['md5']:
            raise SystemExit('Building %s failed.' % e['name'])
        # its own package name, so it installs next to other builds of the game.
        # Since 0.4 the base APK already has it, and there is nothing to rename.
        pkg = info.get('package')
        if e['name'] == 'AndroidManifest.xml' and pkg and pkg[0].encode('utf-16le') in data:
            data = axml.replace_string(data, pkg[0], pkg[1])
        if e['name'] == 'classes.dex' and pkg and pkg[0].encode() in data:
            data = axml.dex_replace(data, pkg[0], pkg[1])
        if e['name'] == 'AndroidManifest.xml' and info.get('app'):
            # the version App info shows, and the INTERNET permission for the update check
            data = axml.set_version(data, info['app'][0], info['app'][1])
        entries.append((e['name'], data, e['compress']))
    entries.append(('assets/game.droid', data_win, True))
    for name in sorted(g.files):
        low = name.lower()
        if name in SKIP or low.endswith(('.exe', '.dll')):
            continue
        data = ag1 if name == 'audiogroup1.dat' else g.read(name)
        entries.append(('assets/' + name, data, True))

    key_path = os.path.join(HERE, 'z2e_signing_key.pem')
    key, cert = apksign.load_or_make_key(key_path)
    log('Signing...')
    apksign.make_apk(out_path, entries, key, cert)
    log('Done: %s (%.0f MB)' % (out_path, os.path.getsize(out_path) / 1e6))
    log('Keep z2e_signing_key.pem: later versions made with it install over this one and keep your saves.')


def gui():
    import tkinter as tk
    from tkinter import filedialog, scrolledtext
    root = tk.Tk()
    root.title('Z2E Plus Android patcher')
    txt = scrolledtext.ScrolledText(root, width=80, height=18)
    txt.pack(padx=8, pady=8)

    def log(m):
        root.after(0, lambda: (txt.insert('end', m + '\n'), txt.see('end')))

    def run(path):
        out = os.path.join(HERE, 'Z2E-Plus.apk')
        try:
            build(path, out, log)
        except SystemExit as e:
            log('Error: %s' % e)
        except Exception as e:
            log('Error: %r' % e)

    def pick(folder):
        p = filedialog.askdirectory() if folder else filedialog.askopenfilename(filetypes=[('ZALiA zip', '*.zip')])
        if p:
            threading.Thread(target=run, args=(p,), daemon=True).start()
    bar = tk.Frame(root)
    bar.pack(pady=(0, 8))
    tk.Button(bar, text='Choose the ZALiA 1.7.12 zip...', command=lambda: pick(False)).pack(side='left', padx=4)
    tk.Button(bar, text='...or its unzipped folder', command=lambda: pick(True)).pack(side='left', padx=4)
    log('Download ZALiA 1.7.12 for Windows from https://hoverbat.itch.io/ziiaol, then choose it here.')
    root.mainloop()


if __name__ == '__main__':
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('game', nargs='?')
    ap.add_argument('-o', '--out', default=os.path.join(HERE, 'Z2E-Plus.apk'))
    a = ap.parse_args()
    if a.game:
        build(a.game, a.out)
    else:
        gui()
