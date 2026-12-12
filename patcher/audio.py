"""Converts the game's WAV music in audiogroup1.dat to Ogg Vorbis, which roughly halves the app.

Uses ffmpeg when it is on the PATH, otherwise the 'soundfile' package. When neither
works the audio is left as it is: the game runs the same, the app is just bigger.
"""
import io, os, shutil, struct, subprocess, tempfile
from concurrent.futures import ThreadPoolExecutor


def _chunks(d):
    p = 8
    ch = {}
    while p < len(d):
        n = d[p:p + 4].decode()
        size = struct.unpack_from('<I', d, p + 4)[0]
        ch[n] = (p + 8, size)
        p += 8 + size
    return ch


def _encoder():
    ff = shutil.which('ffmpeg')
    if ff:
        def enc(wav):
            with tempfile.TemporaryDirectory() as t:
                i, o = os.path.join(t, 'in.wav'), os.path.join(t, 'out.ogg')
                open(i, 'wb').write(wav)
                r = subprocess.run([ff, '-v', 'error', '-y', '-i', i, '-map_metadata', '-1',
                                    '-c:a', 'libvorbis', '-q:a', '4', o], capture_output=True)
                return open(o, 'rb').read() if r.returncode == 0 else None
        return enc, 'ffmpeg'
    try:
        import soundfile as sf
        if 'OGG' not in sf.available_formats():
            return None, None
    except Exception:
        return None, None

    def enc(wav):
        data, rate = sf.read(io.BytesIO(wav), always_2d=True)
        buf = io.BytesIO()
        buf.name = 'x.ogg'
        sf.write(buf, data, rate, format='OGG', subtype='VORBIS')
        return buf.getvalue()
    return enc, 'soundfile'


def shrink(data_win, group_file, group=1, log=print):
    """Returns (new data.win, new audiogroup bytes). Both unchanged if no encoder is found."""
    enc, how = _encoder()
    if not enc:
        log('No Ogg encoder found (install ffmpeg, or pip install soundfile). Keeping the WAV audio.')
        return data_win, group_file
    dw = bytearray(data_win)
    dch = _chunks(dw)

    def s(ptr):
        n = struct.unpack_from('<I', dw, ptr - 4)[0]
        return dw[ptr:ptr + n].decode('utf8', 'replace')
    so, _ = dch['SOND']
    snd = {}
    for k in range(struct.unpack_from('<I', dw, so)[0]):
        e = struct.unpack_from('<I', dw, so + 4 + 4 * k)[0]
        name, flags, typ, fil, eff, vol, pit, grp, aid = struct.unpack_from('<IIIIIffii', dw, e)
        snd[(grp, aid)] = (e, flags)
    d = group_file
    ch = _chunks(d)
    ao, _ = ch['AUDO']
    n = struct.unpack_from('<I', d, ao)[0]
    entries = []
    for k in range(n):
        e = struct.unpack_from('<I', d, ao + 4 + 4 * k)[0]
        L = struct.unpack_from('<I', d, e)[0]
        entries.append(d[e + 4:e + 4 + L])
    todo = [k for k, x in enumerate(entries) if x[:4] == b'RIFF' and (group, k) in snd and snd[(group, k)][1] & 3 == 1]
    log('Converting %d music tracks to Ogg with %s...' % (len(todo), how))
    new = list(entries)
    with ThreadPoolExecutor(max(1, min(4, os.cpu_count() or 1))) as ex:
        for k, nd in zip(todo, ex.map(lambda k: enc(entries[k]), todo)):
            if not nd:
                continue
            e, flags = snd[(group, k)]
            struct.pack_into('<I', dw, e + 4, (flags & ~3) | 2)
            new[k] = nd
    body = bytearray(struct.pack('<I', n))
    tab = len(body)
    body += b'\0' * (4 * n)
    for k, x in enumerate(new):
        while len(body) % 4:
            body += b'\0'
        struct.pack_into('<I', body, tab + 4 * k, ao + len(body))
        body += struct.pack('<I', len(x)) + x
    while len(body) % 4:
        body += b'\0'
    assert ao == 16 and len(ch) == 1
    return bytes(dw), b'FORM' + struct.pack('<I', len(body) + 8) + b'AUDO' + struct.pack('<I', len(body)) + body
