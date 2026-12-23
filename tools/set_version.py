"""Sets the version that Android shows in App info, in the installer APK.

usage: python tools/set_version.py IN.APK OUT.APK NAME CODE
  NAME  the release number without the v, e.g. 0.3.0
  CODE  a whole number, higher than in every earlier release (v0.1.0 and v0.2.0 both have 1)

It also adds the INTERNET permission when the manifest lacks it: the update check on launch
(ZUpdate.java) needs it.

Run it on the APK that already holds patch.bin. The result is unsigned: align and sign it afterwards.
"""
import os
import sys
import zipfile
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'patcher'))
from axml import set_version  # the PC patcher uses the same code


if __name__ == '__main__':
    src, dst, name, code = sys.argv[1:5]
    with zipfile.ZipFile(src) as i, zipfile.ZipFile(dst, 'w') as o:
        for e in i.infolist():
            d = i.read(e)
            if e.filename == 'AndroidManifest.xml':
                d = set_version(d, name, int(code))
            z = zipfile.ZipInfo(e.filename, e.date_time)
            z.compress_type, z.external_attr = e.compress_type, e.external_attr
            o.writestr(z, d)
    print('version', name, 'code', code, '->', dst)