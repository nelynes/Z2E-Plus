"""Reads and rebuilds GameMaker: Studio 1.4 data.win files, as far as this patcher needs."""
import struct


def u32(d, o):
    return struct.unpack_from('<I', d, o)[0]


class Data:
    def __init__(self, data):
        self.d = d = bytes(data)
        if d[:4] != b'FORM':
            raise ValueError('not a GameMaker data file')
        self.ch = {}
        self.order = []
        p = 8
        while p < len(d):
            name = d[p:p + 4].decode('ascii')
            size = u32(d, p + 4)
            self.ch[name] = (p, size)  # p = chunk header offset
            self.order.append(name)
            p += 8 + size

    def body(self, name):
        p, size = self.ch[name]
        return p + 8, size

    def s(self, ptr):
        if not ptr:
            return None
        return self.d[ptr:ptr + u32(self.d, ptr - 4)].decode('utf8', 'replace')

    def lst(self, name):
        o, _ = self.body(name)
        return [u32(self.d, o + 4 + 4 * i) for i in range(u32(self.d, o))]

    def tpag(self, ptr):
        v = struct.unpack_from('<11H', self.d, ptr)
        return dict(zip(('x', 'y', 'w', 'h', 'tx', 'ty', 'tw', 'th', 'bw', 'bh', 'page'), v))

    def textures_by_name(self):
        """{'kind:name': [tpag pointers]} for sprites and backgrounds."""
        out = {}
        for e in self.lst('SPRT'):
            o = e + 4 * 14
            out['spr:' + self.s(u32(self.d, e))] = [u32(self.d, o + 4 + 4 * i) for i in range(u32(self.d, o))]
        for e in self.lst('BGND'):
            out['bg:' + self.s(u32(self.d, e))] = [u32(self.d, e + 16)]
        return out

    def pages(self):
        """PNG bytes of every texture page."""
        out = []
        entries = self.lst('TXTR')
        for i, e in enumerate(entries):
            start = u32(self.d, e + 4)
            out.append(self.d[start:png_end(self.d, start)])
        return out

    def audo(self):
        out = []
        for e in self.lst('AUDO'):
            n = u32(self.d, e)
            out.append(self.d[e + 4:e + 4 + n])
        return out

    def prefix(self):
        """Everything before the TXTR chunk, without the FORM size."""
        p, _ = self.ch['TXTR']
        assert self.order[-2:] == ['TXTR', 'AUDO'], self.order[-3:]
        return self.d[8:p]


def png_end(d, start):
    p = start + 8
    while True:
        n = struct.unpack_from('>I', d, p)[0]
        t = d[p + 4:p + 8]
        p += 12 + n
        if t == b'IEND':
            return p


def _pad(buf, align):
    while len(buf) % align:
        buf.append(0)


def build(prefix, pages, txtr_unknown, audo_entries):
    """FORM + prefix + TXTR + AUDO, laid out the way GameMaker 1.4 writes them."""
    out = bytearray(b'FORM\0\0\0\0')
    out += prefix
    # TXTR
    tpos = len(out)
    out += b'TXTR\0\0\0\0'
    n = len(pages)
    out += struct.pack('<I', n)
    tab = len(out)
    out += b'\0' * (4 * n)
    ent = []
    for i in range(n):
        ent.append(len(out))
        out += struct.pack('<II', txtr_unknown[i], 0)
    for i, png in enumerate(pages):
        _pad(out, 128)
        struct.pack_into('<I', out, tab + 4 * i, ent[i])
        struct.pack_into('<I', out, ent[i] + 4, len(out))
        out += png
    _pad(out, 16)
    struct.pack_into('<I', out, tpos + 4, len(out) - tpos - 8)
    # AUDO
    apos = len(out)
    out += b'AUDO\0\0\0\0'
    n = len(audo_entries)
    out += struct.pack('<I', n)
    tab = len(out)
    out += b'\0' * (4 * n)
    for i, a in enumerate(audo_entries):
        _pad(out, 4)
        struct.pack_into('<I', out, tab + 4 * i, len(out))
        out += struct.pack('<I', len(a)) + a
    struct.pack_into('<I', out, apos + 4, len(out) - apos - 8)
    struct.pack_into('<I', out, 4, len(out) - 8)
    return bytes(out)


def txtr_unknowns(dat):
    return [u32(dat.d, e) for e in dat.lst('TXTR')]
