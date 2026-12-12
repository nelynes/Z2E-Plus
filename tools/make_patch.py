"""Developer side: turns a GameMaker build of the mod into the patch files in patch/.

usage: python tools/make_patch.py --official DIR --build DATA.WIN --base BASE.APK
                                  --touch classes2.dex --wrapper AM2RWrapper.apk
                                  --runner zelda2enhanced.zip [--out patch]

--official  Hoverbat's ZALiA 1.7.12 Windows release, unzipped
--build     data.win from the GameMaker Zip build of the patched source (before audio shrink)
--base      the base APK (runner, Java layer, manifest) the build is packed into
--touch     classes2.dex with the touch controls
--wrapper   AM2RWrapper.apk, source of the YoYo Java runner files
--runner    PortMaster's zelda2enhanced.zip, source of the arm64 libyoyo.so
"""
import argparse, hashlib, io, json, os, sys, zipfile
import bsdiff4
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'patcher'))
import gmdata, textures

ap = argparse.ArgumentParser()
for a in ('official', 'build', 'base', 'touch', 'wrapper', 'runner'):
    ap.add_argument('--' + a, required=True)
ap.add_argument('--out', default=os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'patch'))
ap.add_argument('--version', default='dev')
A = ap.parse_args()


def md5(b):
    return hashlib.md5(b).hexdigest()


os.makedirs(os.path.join(A.out, 'art'), exist_ok=True)
os.makedirs(os.path.join(A.out, 'apk'), exist_ok=True)
off_raw = open(os.path.join(A.official, 'data.win'), 'rb').read()
off = gmdata.Data(off_raw)
our = gmdata.Data(open(A.build, 'rb').read())
info = {'version': A.version, 'inputs': {}, 'apk': [],
        'package': ['com.personal.zalia17', 'com.personal.z2eplus']}
for f in ('data.win', 'audiogroup1.dat', 'audiogroup2.dat'):
    info['inputs'][f] = md5(open(os.path.join(A.official, f), 'rb').read())

# game code, strings, sprite tables: a binary diff of everything before the texture pages
patch = bsdiff4.diff(off.prefix(), our.prefix())
open(os.path.join(A.out, 'data_prefix.bsdiff'), 'wb').write(patch)
info['prefix_md5'] = md5(our.prefix())
print('data.win diff: %d bytes' % len(patch))

# texture pages: where every picture goes, pixels come from the player's copy
plan, new_art = textures.plan(off, our)
pages = our.pages()
for name, t in new_art:
    textures.crop(pages[t['page']], t).save(os.path.join(A.out, 'art', name))
info['txtr_unknown'] = gmdata.txtr_unknowns(our)
json.dump(plan, open(os.path.join(A.out, 'textures.json'), 'w'), separators=(',', ':'))
print('texture items: %d, new pictures: %d' % (sum(len(p['items']) for p in plan), len(new_art)))

# the one sound kept inside data.win must be the player's own
assert [md5(x) for x in our.audo()] == [md5(x) for x in off.audo()], 'data.win AUDO differs'

# APK files: taken from the wrapper or runner when identical, diffed against the
# wrapper file of the same name, or shipped when they are ours
W = zipfile.ZipFile(A.wrapper)
R = zipfile.ZipFile(io.BytesIO(zipfile.ZipFile(A.runner).read('zelda2enhanced/zelda2enhanced.port')))
info['wrapper_md5'] = md5(open(A.wrapper, 'rb').read())
info['runner_md5'] = md5(open(A.runner, 'rb').read())
wh = {md5(W.read(n)): n for n in W.namelist()}
rh = {md5(R.read(n)): n for n in R.namelist()}
B = zipfile.ZipFile(A.base)
files = [(i.filename, B.read(i.filename), i.compress_type != 0) for i in B.infolist() if not i.filename.startswith('META-INF/')]
files.append(('classes2.dex', open(A.touch, 'rb').read(), False))
for name, data, comp in files:
    h = md5(data)
    e = {'name': name, 'compress': comp, 'md5': h}
    if h in wh:
        e['from'] = ['wrapper', wh[h]]
    elif h in rh:
        e['from'] = ['runner', rh[h]]
    elif name in W.namelist():
        fn = 'apk/' + name.replace('/', '__') + '.bsdiff'
        open(os.path.join(A.out, fn), 'wb').write(bsdiff4.diff(W.read(name), data))
        e['diff'] = ['wrapper', name, fn]
    else:
        fn = 'apk/' + name.replace('/', '__')
        open(os.path.join(A.out, fn), 'wb').write(data)
        e['file'] = fn
    info['apk'].append(e)
json.dump(info, open(os.path.join(A.out, 'patch.json'), 'w'), indent=1)
print('done:', os.path.abspath(A.out))
