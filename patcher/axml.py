"""In-place string edit of a binary AndroidManifest.xml (used to give the app its own package name)."""
import struct


def replace_string(m, old, new):
    m = bytearray(m)
    sp = 8
    _, hs, _ = struct.unpack_from('<HHI', m, sp)
    cnt, _, flags, sstart, _ = struct.unpack_from('<IIIII', m, sp + 8)
    if flags & 0x100:
        raise ValueError('UTF-8 string pools are not handled')
    if len(new) > len(old):
        raise ValueError('the new string must not be longer than the old one')
    for i in range(cnt):
        p = sp + sstart + struct.unpack_from('<I', m, sp + hs + 4 * i)[0]
        n = struct.unpack_from('<H', m, p)[0]
        if m[p + 2:p + 2 + 2 * n].decode('utf-16le') == old:
            struct.pack_into('<H', m, p, len(new))
            m[p + 2:p + 2 + 2 * n + 2] = (new.encode('utf-16le') + b'\0\0').ljust(2 * n + 2, b'\0')
            return bytes(m)
    raise ValueError('string not found: ' + old)


def dex_replace(d, old, new):
    """Same-length string swap in a classes.dex, fixing its checksum and signature.
    The new string must sort in the same place as the old one."""
    import hashlib, zlib
    old, new = old.encode(), new.encode()
    if len(old) != len(new):
        raise ValueError('same length only')
    d = bytearray(d)
    key = bytes([len(old)]) + old + b'\0'
    i = d.find(key)
    if i < 0 or d.find(key, i + 1) >= 0:
        raise ValueError('string not found exactly once')
    d[i + 1:i + 1 + len(new)] = new
    d[12:32] = hashlib.sha1(d[32:]).digest()
    d[8:12] = struct.pack('<I', zlib.adler32(bytes(d[12:])) & 0xffffffff)
    return bytes(d)
