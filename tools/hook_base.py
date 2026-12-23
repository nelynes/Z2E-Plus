"""Adds the screen filter hook to an APK from before 0.5: the base APK and the installer APK.

usage: python tools/hook_base.py IN.APK OUT.APK

The hook is one line of smali in com/companyname/AM2RWrapper/DemoRenderer.onDrawFrame, right
after the call to RunnerJNILib.Process:

    invoke-static {}, Lcom/personal/zalia/ZFilter;->frame()V

It lets android/touch/ZFilter.java draw over each finished frame. This script makes the same
change to the APK's classes.dex from a bsdiff in android/base/, so apktool is not needed.

Both APKs need it, and their classes.dex differ (the installer's also calls ZData.gate):
  the base APK       give the result to make_patch.py as --base; the PC patcher builds from it
  the installer APK  the app that is released. Its own classes.dex is the one Android runs,
                     so without the hook there the filters are never drawn
Only the 0.4.0 files are accepted. An APK that already has the hook is left as it is.
"""
import hashlib
import os
import sys
import zipfile

import bsdiff4

HERE = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'android', 'base')
# md5 of the 0.4.0 classes.dex: (md5 with the hook, the diff that adds it)
KNOWN = {
    '71d6d0f5ed7dd0c58ee0dc4c82e6cdda': ('01ccf1cfed5ce0bba8aa8ff5445eb2e1', 'classes.dex.filter-hook.bsdiff'),            # base
    '52d9b1a0be583bf13768a36039aa7ed4': ('8564e0ec00daaeefbf7f2549f5248522', 'classes.dex.installer.filter-hook.bsdiff'),  # installer
}


def hook(dex):
    have = hashlib.md5(dex).hexdigest()
    if have in [v[0] for v in KNOWN.values()]:
        return dex
    if have not in KNOWN:
        raise SystemExit('classes.dex is not one of the 0.4.0 files (md5 %s).' % have)
    want, diff = KNOWN[have]
    out = bsdiff4.patch(dex, open(os.path.join(HERE, diff), 'rb').read())
    assert hashlib.md5(out).hexdigest() == want
    return out


if __name__ == '__main__':
    src, dst = sys.argv[1:3]
    with zipfile.ZipFile(src) as i, zipfile.ZipFile(dst, 'w') as o:
        for e in i.infolist():
            d = i.read(e)
            if e.filename == 'classes.dex':
                d = hook(d)
            z = zipfile.ZipInfo(e.filename, e.date_time)
            z.compress_type, z.external_attr = e.compress_type, e.external_attr
            o.writestr(z, d)
    print('filter hook ->', dst)
