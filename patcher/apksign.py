"""Zip alignment and APK signing (JAR v1 and APK Signature Scheme v2), in plain Python.

Needs the 'cryptography' package. The key is a self-made RSA key kept next to the
patcher, so later updates can be installed over an earlier install without losing saves.
"""
import base64, datetime, hashlib, io, os, struct, zipfile
from cryptography import x509
from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import rsa, padding
from cryptography.hazmat.primitives.serialization import pkcs7
from cryptography.x509.oid import NameOID

DATE = (1981, 1, 1, 1, 1, 0)


def load_or_make_key(path):
    if os.path.exists(path):
        pem = open(path, 'rb').read()
        key = serialization.load_pem_private_key(pem, None)
        cert = x509.load_pem_x509_certificate(pem[pem.index(b'-----BEGIN CERTIFICATE-----'):])
        return key, cert
    key = rsa.generate_private_key(public_exponent=65537, key_size=2048)
    name = x509.Name([x509.NameAttribute(NameOID.COMMON_NAME, 'Z2E Android patcher')])
    now = datetime.datetime(2026, 1, 1)
    cert = (x509.CertificateBuilder().subject_name(name).issuer_name(name)
            .public_key(key.public_key()).serial_number(x509.random_serial_number())
            .not_valid_before(now).not_valid_after(now + datetime.timedelta(days=365 * 50))
            .sign(key, hashes.SHA256()))
    with open(path, 'wb') as f:
        f.write(key.private_bytes(serialization.Encoding.PEM, serialization.PrivateFormat.PKCS8,
                                  serialization.NoEncryption()))
        f.write(cert.public_bytes(serialization.Encoding.PEM))
    return key, cert


def _wrap(line):
    """JAR manifest lines are at most 72 bytes; longer ones continue after a space."""
    b = line.encode()
    if len(b) <= 72:
        return line + '\r\n'
    out = [b[:72]]
    b = b[72:]
    while b:
        out.append(b' ' + b[:71])
        b = b[71:]
    return '\r\n'.join(x.decode() for x in out) + '\r\n'


def _b64(d):
    return base64.b64encode(d).decode()


def _v1_files(entries, key, cert):
    """entries: list of (name, bytes). Returns the three META-INF files."""
    mf = ['Manifest-Version: 1.0', 'Created-By: z2e-android-patcher', '', '']
    mf = '\r\n'.join(mf[:2]) + '\r\n\r\n'
    sections = []
    for name, data in entries:
        sec = _wrap('Name: ' + name) + 'SHA-256-Digest: %s\r\n\r\n' % _b64(hashlib.sha256(data).digest())
        sections.append((name, sec))
        mf += sec
    mfb = mf.encode()
    sf = ('Signature-Version: 1.0\r\nCreated-By: z2e-android-patcher\r\n'
          'SHA-256-Digest-Manifest: %s\r\nX-Android-APK-Signed: 2\r\n\r\n' % _b64(hashlib.sha256(mfb).digest()))
    for name, sec in sections:
        sf += _wrap('Name: ' + name) + 'SHA-256-Digest: %s\r\n\r\n' % _b64(hashlib.sha256(sec.encode()).digest())
    sfb = sf.encode()
    rsa_sig = (pkcs7.PKCS7SignatureBuilder().set_data(sfb).add_signer(cert, key, hashes.SHA256())
               .sign(serialization.Encoding.DER, [pkcs7.PKCS7Options.DetachedSignature,
                                                  pkcs7.PKCS7Options.NoAttributes]))
    return [('META-INF/MANIFEST.MF', mfb), ('META-INF/CERT.SF', sfb), ('META-INF/CERT.RSA', rsa_sig)]


def write_aligned_zip(path, entries):
    """entries: list of (name, bytes, compress). Stored entries are 4-byte aligned (.so: 4096)."""
    with zipfile.ZipFile(path, 'w') as z:
        for name, data, comp in entries:
            zi = zipfile.ZipInfo(name, date_time=DATE)
            zi.compress_type = zipfile.ZIP_DEFLATED if comp else zipfile.ZIP_STORED
            zi.external_attr = 0o644 << 16
            if not comp:
                align = 4096 if name.endswith('.so') else 4
                start = z.fp.tell() + 30 + len(name.encode())
                zi.extra = b'\0' * ((-start) % align)
            z.writestr(zi, data, compresslevel=6 if comp else None)


def _lp(b):
    return struct.pack('<I', len(b)) + b


def _chunks_digest(parts):
    digests = []
    for part in parts:
        for i in range(0, len(part), 1 << 20):
            c = part[i:i + (1 << 20)]
            digests.append(hashlib.sha256(b'\xa5' + struct.pack('<I', len(c)) + c).digest())
    return hashlib.sha256(b'\x5a' + struct.pack('<I', len(digests)) + b''.join(digests)).digest()


def v2_sign(path, key, cert):
    d = open(path, 'rb').read()
    eocd = d.rfind(b'PK\x05\x06')
    cd_off = struct.unpack_from('<I', d, eocd + 16)[0]
    contents, cd, eo = d[:cd_off], d[cd_off:eocd], d[eocd:]
    digest = _chunks_digest([contents, cd, eo])
    ALG = 0x0103  # RSASSA-PKCS1-v1_5 with SHA2-256
    der = cert.public_bytes(serialization.Encoding.DER)
    signed = _lp(_lp(struct.pack('<I', ALG) + _lp(digest))) + _lp(_lp(der)) + _lp(b'')
    sig = key.sign(signed, padding.PKCS1v15(), hashes.SHA256())
    pub = key.public_key().public_bytes(serialization.Encoding.DER,
                                        serialization.PublicFormat.SubjectPublicKeyInfo)
    signer = _lp(signed) + _lp(_lp(struct.pack('<I', ALG) + _lp(sig))) + _lp(pub)
    value = _lp(_lp(signer))
    pair = struct.pack('<Q', 4 + len(value)) + struct.pack('<I', 0x7109871a) + value
    size = len(pair) + 8 + 16
    block = struct.pack('<Q', size) + pair + struct.pack('<Q', size) + b'APK Sig Block 42'
    eo = bytearray(eo)
    struct.pack_into('<I', eo, 16, cd_off + len(block))
    with open(path, 'wb') as f:
        f.write(contents + block + cd + bytes(eo))


def make_apk(path, entries, key, cert):
    """entries: list of (name, bytes, compress). Writes a signed, aligned APK."""
    v1 = _v1_files([(n, b) for n, b, c in entries], key, cert)
    write_aligned_zip(path, list(entries) + [(n, b, True) for n, b in v1])
    v2_sign(path, key, cert)
