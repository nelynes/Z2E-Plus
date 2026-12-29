"""Developer side: turns a GameMaker build of the mod into the patch files in patch/.

usage: python tools/make_patch.py --official DIR --build DATA.WIN --base BASE.APK
                                  --touch classes2.dex --wrapper AM2RWrapper.apk
                                  --runner zelda2enhanced.zip --app 0.5.0 9 [--out patch]

--official  Hoverbat's ZALiA 1.7.12 Windows release, unzipped
--build     data.win from the GameMaker Zip build of the patched source (before audio shrink)
--base      the base APK (runner, Java layer, manifest) the build is packed into
--touch     classes2.dex with the touch controls
--wrapper   AM2RWrapper.apk, source of the YoYo Java runner files
--runner    PortMaster's zelda2enhanced.zip, source of the arm64 libyoyo.so
--app       the release name and versionCode, the same two given to set_version.py for the
            installer APK. The PC patcher puts them in the APKs it makes (App info, update check)
"""
import argparse, hashlib, io, json, os, sys, zipfile
import bsdiff4, bsdiff4.core, struct, zlib
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'patcher'))
import gmdata, textures

ap = argparse.ArgumentParser()
for a in ('official', 'build', 'base', 'touch', 'wrapper', 'runner'):
    ap.add_argument('--' + a, required=True)
ap.add_argument('--out', default=os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'patch'))
ap.add_argument('--version', default='dev')
ap.add_argument('--app', nargs=2, metavar=('NAME', 'CODE'), required=True)
A = ap.parse_args()


def md5(b):
    return hashlib.md5(b).hexdigest()


def dex_classes(d):
    """The names of the classes a dex file defines."""
    strings, types = struct.unpack_from('<I', d, 0x3C)[0], struct.unpack_from('<I', d, 0x44)[0]
    count, defs = struct.unpack_from('<II', d, 0x60)
    out = set()
    for i in range(count):
        t = struct.unpack_from('<I', d, defs + 32 * i)[0]
        p = struct.unpack_from('<I', d, strings + 4 * struct.unpack_from('<I', d, types + 4 * t)[0])[0]
        while d[p] & 0x80:      # the length before the name
            p += 1
        out.add(d[p + 1:d.index(b'\0', p + 1)].decode())
    return out


# Android takes a class from classes.dex and ignores one of the same name in classes2.dex,
# so our new code would call into an old class and crash.
twice = dex_classes(zipfile.ZipFile(A.base).read('classes.dex')) & dex_classes(open(A.touch, 'rb').read())
assert not twice, 'classes in both the base and --touch, rename ours: %s' % ', '.join(sorted(twice))

os.makedirs(os.path.join(A.out, 'art'), exist_ok=True)
os.makedirs(os.path.join(A.out, 'apk'), exist_ok=True)
off_raw = open(os.path.join(A.official, 'data.win'), 'rb').read()
off = gmdata.Data(off_raw)
our = gmdata.Data(open(A.build, 'rb').read())
info = {'version': A.version, 'inputs': {}, 'apk': [],
        'package': ['com.personal.zalia17', 'com.personal.z2eplus'],
        'app': [A.app[0], int(A.app[1])]}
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

# patch.bin: the same patch in one file for the Android app (android/app, ZBuild.java).
# Big-endian, as Java's DataInputStream reads it; the diff inside is little-endian.
#   "Z2E1", version (Java UTF), md5 of official data.win, md5 of audiogroup1.dat, md5 of the patched prefix,
#   diff: size + ("ZDF1", new length, then control / diff / extra blocks, each: raw size, packed size, zlib data)
#   pages: count, then per page w, h, TXTR unknown, item count and 7 shorts per item:
#          x, y, w, h, source page (-1: our own picture), source x (or picture index), source y
#   pictures: count, then size + PNG for each
ctl, dblock, eblock = bsdiff4.core.diff(off.prefix(), our.prefix())
zd = b'ZDF1' + struct.pack('<I', len(our.prefix()))
ctl = b''.join(struct.pack('<q', bsdiff4.core.decode_int64(ctl[i:i + 8])) for i in range(0, len(ctl), 8))
for raw in (ctl, dblock, eblock):
    z = zlib.compress(raw, 9)
    zd += struct.pack('<II', len(raw), len(z)) + z
v = A.version.encode()
pb = b'Z2E1' + struct.pack('>H', len(v)) + v
pb += bytes.fromhex(info['inputs']['data.win']) + bytes.fromhex(info['inputs']['audiogroup1.dat']) + bytes.fromhex(info['prefix_md5'])
pb += struct.pack('>I', len(zd)) + zd
art_names = [n for n, t in new_art]
pb += struct.pack('>I', len(plan))
for i, pg in enumerate(plan):
    pb += struct.pack('>IIII', pg['w'], pg['h'], info['txtr_unknown'][i], len(pg['items']))
    for it in pg['items']:
        if 'from' in it:
            pb += struct.pack('>7h', it['x'], it['y'], it['w'], it['h'], *it['from'])
        else:
            pb += struct.pack('>7h', it['x'], it['y'], it['w'], it['h'], -1, art_names.index(it['art']), 0)
pb += struct.pack('>I', len(art_names))
for n in art_names:
    png = open(os.path.join(A.out, 'art', n), 'rb').read()
    pb += struct.pack('>I', len(png)) + png
open(os.path.join(A.out, 'patch.bin'), 'wb').write(pb)
print('patch.bin: %d bytes' % len(pb))
print('done:', os.path.abspath(A.out))
