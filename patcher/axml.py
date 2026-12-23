"""Edits of a binary AndroidManifest.xml: its own package name, the version shown in App info,
and the INTERNET permission the update check needs."""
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


VERSION_CODE, VERSION_NAME, NAME = 0x0101021b, 0x0101021c, 0x01010003
INTERNET = 'android.permission.INTERNET'


def set_version(d, name, code):
    """d: binary AndroidManifest.xml. The new name goes into the string pool, which is rebuilt.
    Also adds the INTERNET permission when the manifest lacks it."""
    pool = 8
    typ, head, size = struct.unpack_from('<HHI', d, pool)
    assert typ == 1, 'no string pool'
    count, styles, flags, start, _ = struct.unpack_from('<5I', d, pool + 8)
    assert not flags & 0x100 and not styles, 'only UTF-16 pools without styles are supported'
    offs = struct.unpack_from('<%dI' % count, d, pool + head)
    strs = []
    for o in offs:
        p = pool + start + o
        n = struct.unpack_from('<H', d, p)[0]
        assert n < 0x8000
        strs.append(d[p + 2:p + 2 + n * 2])
    body = bytearray(d[pool + size:])
    ids, p, done = [], 0, set()
    while p < len(body):
        typ, head, size = struct.unpack_from('<HHI', body, p)
        if typ == 0x180:    # resource ids of the first strings
            ids = struct.unpack_from('<%dI' % ((size - head) // 4), body, p + head)
        if typ == 0x102:    # start of an element
            at, asize, n = struct.unpack_from('<HHH', body, p + head + 8)
            for i in range(n):
                a = p + head + at + i * asize
                key = struct.unpack_from('<I', body, a + 4)[0]
                rid = ids[key] if key < len(ids) else 0
                if rid == VERSION_CODE:
                    struct.pack_into('<I', body, a + 16, code)
                    done.add(rid)
                if rid == VERSION_NAME:
                    struct.pack_into('<I', body, a + 8, count)
                    struct.pack_into('<I', body, a + 16, count)
                    done.add(rid)
        p += size
    assert len(done) == 2, 'versionCode or versionName not found'
    strs.append(name.encode('utf-16-le'))
    body = add_permission(body, strs, ids, INTERNET)
    data, offs = bytearray(), []
    for s in strs:
        offs.append(len(data))
        data += struct.pack('<H', len(s) // 2) + s + b'\0\0'
    data += b'\0' * (-len(data) % 4)
    start = 28 + 4 * len(strs)
    new = struct.pack('<HHI5I', 1, 28, start + len(data), len(strs), 0, flags & ~1, start, 0)
    new += struct.pack('<%dI' % len(offs), *offs) + data
    out = bytearray(d[:8]) + new + body
    struct.pack_into('<I', out, 4, len(out))
    return bytes(out)


def add_permission(body, strs, ids, perm):
    """Adds <uses-permission android:name=perm/> after the first one there is, as a copy of it.
    strs grows by the new name. Returns the body unchanged when the permission is already asked for."""
    text = [s.decode('utf-16-le') for s in strs]
    p, first = 0, None
    while p < len(body):
        typ, head, size = struct.unpack_from('<HHI', body, p)
        if typ == 0x102 and text[struct.unpack_from('<I', body, p + head + 4)[0]] == 'uses-permission':
            at, asize, n = struct.unpack_from('<HHH', body, p + head + 8)
            where = None
            for i in range(n):
                a = p + head + at + i * asize
                key, raw = struct.unpack_from('<II', body, a + 4)
                if (ids[key] if key < len(ids) else 0) == NAME:
                    if raw < len(text) and text[raw] == perm:
                        return body
                    where = a - p
            etyp, ehead, esize = struct.unpack_from('<HHI', body, p + size)
            assert where is not None and etyp == 0x103, 'unexpected uses-permission element'
            first = first or (p, size + esize, where)
        p += size
    assert first, 'no uses-permission element to copy'
    p, n, where = first
    new = bytearray(body[p:p + n])
    assert new[where + 15] == 3, 'permission name is not a string'
    struct.pack_into('<I', new, where + 8, len(strs))
    struct.pack_into('<I', new, where + 16, len(strs))
    strs.append(perm.encode('utf-16-le'))
    return body[:p + n] + new + body[p + n:]

