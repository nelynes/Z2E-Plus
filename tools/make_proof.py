"""Makes the APK that proves to Google who owns the release key (Android developer verification).

usage: python tools/make_proof.py IN.APK OUT.APK SNIPPET.TXT
  IN.APK       any released Z2E-Plus.apk: the package name must be the one being registered
  SNIPPET.TXT  a text file with the code the Android Developer Console shows, pasted as it is

The code goes in as assets/adi-registration.properties. The result is unsigned: align it and sign it
with the release key, then upload it to the console. It is only for Google, never for a release.

The game's manifest says it runs from Android 2.3 (API 9), and Google checks the signature for every
version the manifest names. A SHA-256 signature is only valid from API 18, so the console then says the
signature is missing. The proof's manifest therefore says API 21.
"""
import struct
import sys
import zipfile

NAME = 'assets/adi-registration.properties'

MIN_SDK_ATTR = 0x0101020c


def set_min_sdk(xml, sdk):
    """Returns the binary AndroidManifest.xml with android:minSdkVersion set to sdk."""
    xml = bytearray(xml)
    ids, at, done = (), 8, 0
    while at < len(xml):
        kind, _, size = struct.unpack_from('<HHI', xml, at)
        if kind == 0x0180:                          # resource ids of the attribute names
            ids = struct.unpack_from('<%dI' % ((size - 8) // 4), xml, at + 8)
        elif kind == 0x0102:                        # start of an element
            for n in range(struct.unpack_from('<H', xml, at + 28)[0]):
                attr = at + 36 + 20 * n
                name = struct.unpack_from('<I', xml, attr + 4)[0]
                if name < len(ids) and ids[name] == MIN_SDK_ATTR:
                    struct.pack_into('<I', xml, attr + 16, sdk)
                    done += 1
        at += size
    assert done == 1, 'minSdkVersion found %d times' % done
    return bytes(xml)


if __name__ == '__main__':
    src, dst, snippet = sys.argv[1:4]
    code = open(snippet, encoding='utf-8-sig').read().strip()
    assert code, 'the snippet file is empty'
    with zipfile.ZipFile(src) as i, zipfile.ZipFile(dst, 'w') as o:
        for e in i.infolist():
            if e.filename.startswith('META-INF/') or e.filename == NAME:
                continue        # the old signature no longer fits
            z = zipfile.ZipInfo(e.filename, e.date_time)
            z.compress_type, z.external_attr = e.compress_type, e.external_attr
            data = i.read(e)
            o.writestr(z, set_min_sdk(data, 21) if e.filename == 'AndroidManifest.xml' else data)
        o.writestr(NAME, code, zipfile.ZIP_STORED)
    print('proof APK, unsigned ->', dst)
