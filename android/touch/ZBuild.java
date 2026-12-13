package com.personal.zalia;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
import java.util.zip.Inflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Builds the game data the Android runner loads, from the player's own copy of
 * ZALiA 1.7.12 (Windows zip) and the Z2E Plus patch that ships in this app.
 *
 * Plain Java only (no Android classes), so it can be tested on a PC.
 * The patch file is made by tools/make_patch.py; see there for its layout.
 */
public class ZBuild {
    public interface Log {
        void log(String s);
        /** How far the setup is, 0 to 1000. Never goes back. */
        void progress(int permille);
    }

    /**
     * Counts the work done, so the progress bar moves evenly. A unit is about the time it takes
     * to copy one byte; the weights come from timing a setup.
     */
    static class Work {
        static final int ENCODE = 8;                      // encoding a byte of plain music
        static final long CODE = 500L << 20;              // patching the code and rebuilding the graphics
        static final long FILES = 60L << 20;              // the level files, about 700 of them
        static final long FILE = FILES / 700;
        static final long MUSIC = 304L << 20, WAV = 168L << 20; // the official music file, and the plain tracks in it
        final Log log; final long total; long done; int shown = -1;

        Work(Log log, boolean encodes) {
            this.log = log;
            total = CODE + FILES + MUSIC + (encodes ? WAV * ENCODE : 0);
        }
        void add(long units) {
            done += units;
            int p = (int) Math.min(990, done * 1000 / total); // the last step is done() below
            if (p > shown) { shown = p; log.progress(p); }
        }
        void done() { log.progress(1000); }
    }

    /** A problem the player can act on; its message is shown as it is. */
    public static class UserError extends Exception {
        public UserError(String m) { super(m); }
    }

    static final String[] TOP = {"data.win", "audiogroup1.dat", "audiogroup2.dat", "other/", "ow_tile_data/", "rm_tile_data/"};
    static final int BORDER = 2;

    // ------------------------------------------------------------------ patch file
    static class Patch {
        String version;
        byte[] md5Data, md5Audio1, md5Prefix;
        byte[] zdiff;
        int[] pageW, pageH, pageUnknown;
        short[][] items; // per page, 7 for each item: x,y,w,h,srcPage(-1: art),a,b  (a,b: source x,y or art index,0)
        byte[][] art;    // PNG files
    }

    static Patch readPatch(byte[] bin) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(bin));
        if (in.readInt() != 0x5A324531) throw new IOException("bad patch file"); // "Z2E1"
        Patch p = new Patch();
        p.version = in.readUTF();
        p.md5Data = new byte[16]; in.readFully(p.md5Data);
        p.md5Audio1 = new byte[16]; in.readFully(p.md5Audio1);
        p.md5Prefix = new byte[16]; in.readFully(p.md5Prefix);
        p.zdiff = new byte[in.readInt()]; in.readFully(p.zdiff);
        int pages = in.readInt();
        p.pageW = new int[pages]; p.pageH = new int[pages]; p.pageUnknown = new int[pages];
        p.items = new short[pages][];
        for (int i = 0; i < pages; i++) {
            p.pageW[i] = in.readInt(); p.pageH[i] = in.readInt(); p.pageUnknown[i] = in.readInt();
            int n = in.readInt();
            p.items[i] = new short[n * 7];
            for (int k = 0; k < n * 7; k++) p.items[i][k] = in.readShort();
        }
        p.art = new byte[in.readInt()][];
        for (int i = 0; i < p.art.length; i++) { p.art[i] = new byte[in.readInt()]; in.readFully(p.art[i]); }
        return p;
    }

    public static String patchVersion(byte[] bin) throws IOException { return readPatch(bin).version; }

    // ------------------------------------------------------------------ first setup
    /**
     * Reads the ZALiA zip from 'official' and writes the runner's data zip to 'out'.
     * keepData (may be null) receives a copy of the player's data.win, so a later
     * version of the app can re-patch without asking for the zip again.
     * enc makes the music smaller (see ZAudio). With null the music stays as it is.
     * Throws UserError when the zip is not ZALiA 1.7.12.
     */
    public static void build(InputStream official, byte[] patchBin, File out, File keepData, ZAudio.Encoder enc, Log log) throws Exception {
        Patch patch = readPatch(patchBin);
        File tmp = new File(out.getPath() + ".tmp");
        File music = new File(out.getPath() + ".music.tmp");
        Work work = new Work(log, enc != null);
        work.add(0);
        boolean ok = false;
        ZipOutputStream zo = new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(tmp), 1 << 16));
        try {
            zo.setLevel(1);
            ZipInputStream zi = new ZipInputStream(official);
            byte[] buf = new byte[1 << 16];
            byte[] game = null;
            boolean[] isOgg = null;
            for (ZipEntry e; (e = zi.getNextEntry()) != null;) {
                if (e.isDirectory()) continue;
                String rel = relative(e.getName());
                if (rel == null) continue;
                if (rel.equals("data.win")) {
                    log.log("Reading the game code...");
                    byte[] data = readAll(zi, buf);
                    if (!Arrays.equals(md5(data), patch.md5Data))
                        throw new UserError("This is not ZALiA 1.7.12 for Windows. Please download that version from hoverbat.itch.io/ziiaol");
                    game = patchData(data, patch, log, work); // written last: the music decides its sound flags
                    if (keepData != null) { FileOutputStream k = new FileOutputStream(keepData); k.write(data); k.close(); }
                    continue;
                }
                if (rel.equals("audiogroup1.dat")) {
                    log.log("Converting the music. This is the longest step...");
                    MessageDigest md = MessageDigest.getInstance("MD5");
                    isOgg = addMusic(new DigestInputStream(zi, md), zo, music, enc, buf, work);
                    if (!Arrays.equals(md.digest(), patch.md5Audio1))
                        throw new UserError("The music file in that zip does not match ZALiA 1.7.12.");
                    continue;
                }
                log.log("Copying level data...");
                zo.putNextEntry(new ZipEntry("assets/" + rel));
                for (int n; (n = zi.read(buf)) > 0;) zo.write(buf, 0, n);
                zo.closeEntry();
                work.add(Work.FILE);
            }
            if (game == null || isOgg == null)
                throw new UserError("That file is not the ZALiA 1.7.12 Windows zip. Please choose the zip downloaded from hoverbat.itch.io/ziiaol");
            addGame(game, isOgg, zo);
            zo.close();
            if (out.exists()) out.delete();
            if (!tmp.renameTo(out)) throw new IOException("could not save the game data");
            ok = true;
            work.done();
        } finally {
            music.delete();
            if (!ok) { try { zo.close(); } catch (Exception x) { } tmp.delete(); }
        }
    }

    /** Writes the music to the zip, converted. The file 'music' is scratch space. Returns which sounds are Ogg files. */
    static boolean[] addMusic(InputStream in, ZipOutputStream zo, File music, ZAudio.Encoder enc, byte[] buf, Work work) throws IOException {
        boolean[] isOgg = ZAudio.convert(in, music, music.getAbsoluteFile().getParentFile(), enc, work);
        zo.putNextEntry(new ZipEntry("assets/audiogroup1.dat"));
        FileInputStream fi = new FileInputStream(music);
        try { ZAudio.copy(fi, zo, music.length(), buf); } finally { fi.close(); }
        zo.closeEntry();
        music.delete();
        return isOgg;
    }

    static void addGame(byte[] game, boolean[] isOgg, ZipOutputStream zo) throws IOException {
        ZAudio.markOgg(game, isOgg);
        zo.putNextEntry(new ZipEntry("assets/game.droid"));
        zo.write(game);
        zo.closeEntry();
    }

    // ------------------------------------------------------------------ after an app update
    /**
     * Makes a new data zip from the old one and the kept copy of the player's
     * data.win, with the new patch. No need to choose the ZALiA zip again.
     * Music from an older version that is not converted yet is converted here too.
     */
    public static void update(File oldZip, File keptData, byte[] patchBin, File out, ZAudio.Encoder enc, Log log) throws Exception {
        Patch patch = readPatch(patchBin);
        byte[] buf = new byte[1 << 16];
        FileInputStream fi = new FileInputStream(keptData);
        byte[] data = readAll(fi, buf);
        fi.close();
        if (!Arrays.equals(md5(data), patch.md5Data))
            throw new UserError("The saved game files do not match. Please choose the ZALiA zip again.");
        // An install from before the music was converted has a much bigger data zip.
        Work work = new Work(log, enc != null && oldZip.length() > (250L << 20));
        work.add(0);
        byte[] game = patchData(data, patch, log, work);
        File tmp = new File(out.getPath() + ".tmp");
        File music = new File(out.getPath() + ".music.tmp");
        boolean[] isOgg = null;
        boolean ok = false;
        ZipFile zf = new ZipFile(oldZip);
        ZipOutputStream zo = new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(tmp), 1 << 16));
        try {
            zo.setLevel(1);
            log.log("Copying the music and level data...");
            for (Enumeration<? extends ZipEntry> en = zf.entries(); en.hasMoreElements();) {
                ZipEntry e = en.nextElement();
                if (e.isDirectory() || e.getName().equals("assets/game.droid")) continue;
                InputStream is = zf.getInputStream(e);
                if (e.getName().equals("assets/audiogroup1.dat")) {
                    isOgg = addMusic(is, zo, music, enc, buf, work);
                    is.close();
                    continue;
                }
                zo.putNextEntry(new ZipEntry(e.getName()));
                for (int n; (n = is.read(buf)) > 0;) zo.write(buf, 0, n);
                is.close();
                zo.closeEntry();
                work.add(Work.FILE);
            }
            if (isOgg == null) throw new UserError("The saved game files are not complete. Please choose the ZALiA zip again.");
            addGame(game, isOgg, zo);
            zo.close();
            zf.close();
            if (out.exists()) out.delete();
            if (!tmp.renameTo(out)) throw new IOException("could not save the game data");
            ok = true;
            work.done();
        } finally {
            music.delete();
            if (!ok) { try { zo.close(); } catch (Exception x) { } try { zf.close(); } catch (Exception x) { } tmp.delete(); }
        }
    }

    /** Path below the game's folder, or null for files the app does not use. */
    static String relative(String name) {
        name = name.replace('\\', '/');
        String low = name.toLowerCase();
        if (low.endsWith(".exe") || low.endsWith(".dll") || low.endsWith("options.ini")) return null;
        int best = -1;
        for (String t : TOP) {
            int i = name.startsWith(t) ? 0 : name.indexOf("/" + t);
            if (i < 0) continue;
            if (!name.startsWith(t)) i++;
            if (!t.endsWith("/") && i + t.length() != name.length()) continue;
            if (best < 0 || i < best) best = i;
        }
        return best < 0 ? null : name.substring(best);
    }

    static byte[] readAll(InputStream in, byte[] buf) throws IOException {
        ByteArrayOutputStream bo = new ByteArrayOutputStream(8 << 20);
        for (int n; (n = in.read(buf)) > 0;) bo.write(buf, 0, n);
        return bo.toByteArray();
    }

    static byte[] md5(byte[] d) throws Exception { return MessageDigest.getInstance("MD5").digest(d); }

    // ------------------------------------------------------------------ data.win
    static byte[] patchData(byte[] d, Patch patch, Log log, Work work) throws Exception {
        ByteBuffer b = ByteBuffer.wrap(d).order(ByteOrder.LITTLE_ENDIAN);
        int txtr = -1, audo = -1;
        for (int p = 8; p < d.length;) {
            String name = new String(d, p, 4, "US-ASCII");
            int size = b.getInt(p + 4);
            if (name.equals("TXTR")) txtr = p;
            if (name.equals("AUDO")) audo = p;
            p += 8 + size;
        }
        if (txtr < 0 || audo < txtr) throw new IOException("unexpected data.win layout");

        log.log("Patching the game code...");
        byte[] prefix = applyDiff(d, 8, txtr - 8, patch.zdiff);
        if (!Arrays.equals(md5(prefix), patch.md5Prefix)) throw new IOException("patching the game code failed");

        log.log("Rebuilding the graphics...");
        work.add(Work.CODE / 8);
        int n = b.getInt(txtr + 8);
        byte[][] src = new byte[n][];
        int[] srcW = new int[n], srcH = new int[n];
        for (int i = 0; i < n; i++) {
            int png = b.getInt(b.getInt(txtr + 12 + 4 * i) + 4);
            int[] wh = new int[2];
            src[i] = pngDecode(d, png, wh);
            srcW[i] = wh[0]; srcH[i] = wh[1];
            work.add(Work.CODE * 3 / 8 / n);
        }
        byte[][] art = new byte[patch.art.length][];
        int[] artW = new int[art.length], artH = new int[art.length];
        for (int i = 0; i < art.length; i++) {
            int[] wh = new int[2];
            art[i] = pngDecode(patch.art[i], 0, wh);
            artW[i] = wh[0]; artH[i] = wh[1];
        }
        byte[][] pages = new byte[patch.pageW.length][];
        for (int pg = 0; pg < pages.length; pg++) {
            int W = patch.pageW[pg], H = patch.pageH[pg];
            byte[] dst = new byte[W * H * 4];
            short[] it = patch.items[pg];
            for (int border = BORDER; border >= 0; border -= BORDER) { // borders first, so none covers a picture
                for (int k = 0; k < it.length; k += 7) {
                    int x = it[k], y = it[k + 1], w = it[k + 2], h = it[k + 3], sp = it[k + 4];
                    if (sp >= 0) {
                        blit(src[sp], srcW[sp], srcH[sp], it[k + 5] - border, it[k + 6] - border,
                             dst, W, H, x - border, y - border, w + 2 * border, h + 2 * border);
                    } else {
                        int a = it[k + 5], o = BORDER - border; // our pictures are stored with their border
                        blit(art[a], artW[a], artH[a], o, o, dst, W, H, x - border, y - border, w + 2 * border, h + 2 * border);
                    }
                }
            }
            pages[pg] = pngEncode(dst, W, H);
            work.add(Work.CODE / 2 / pages.length);
        }
        src = null;

        // FORM + patched prefix + TXTR + AUDO, laid out the way GameMaker 1.4 writes them.
        // The sounds kept inside data.win stay the player's own.
        int an = b.getInt(audo + 8);
        ByteArrayOutputStream o = new ByteArrayOutputStream(prefix.length + (2 << 20));
        Out out = new Out(o);
        out.raw("FORM"); out.i32(0);
        out.bytes(prefix, 0, prefix.length);
        int tpos = out.pos;
        out.raw("TXTR"); out.i32(0);
        out.i32(pages.length);
        int tab = out.pos;
        for (int i = 0; i < pages.length; i++) out.i32(0);
        int[] ent = new int[pages.length], pngAt = new int[pages.length];
        for (int i = 0; i < pages.length; i++) { ent[i] = out.pos; out.i32(patch.pageUnknown[i]); out.i32(0); }
        for (int i = 0; i < pages.length; i++) { out.pad(128); pngAt[i] = out.pos; out.bytes(pages[i], 0, pages[i].length); }
        out.pad(16);
        int tend = out.pos;
        int apos = out.pos;
        out.raw("AUDO"); out.i32(0);
        out.i32(an);
        int atab = out.pos;
        for (int i = 0; i < an; i++) out.i32(0);
        int[] aAt = new int[an];
        for (int i = 0; i < an; i++) {
            out.pad(4);
            aAt[i] = out.pos;
            int e = b.getInt(audo + 12 + 4 * i);
            int len = b.getInt(e);
            out.i32(len);
            out.bytes(d, e + 4, len);
        }
        byte[] r = o.toByteArray();
        ByteBuffer rb = ByteBuffer.wrap(r).order(ByteOrder.LITTLE_ENDIAN);
        rb.putInt(4, r.length - 8);
        rb.putInt(tpos + 4, tend - tpos - 8);
        for (int i = 0; i < pages.length; i++) { rb.putInt(tab + 4 * i, ent[i]); rb.putInt(ent[i] + 4, pngAt[i]); }
        rb.putInt(apos + 4, r.length - apos - 8);
        for (int i = 0; i < an; i++) rb.putInt(atab + 4 * i, aAt[i]);
        return r;
    }

    static class Out {
        final ByteArrayOutputStream o; int pos;
        Out(ByteArrayOutputStream o) { this.o = o; }
        void raw(String s) { for (int i = 0; i < s.length(); i++) o.write(s.charAt(i)); pos += s.length(); }
        void i32(int v) { o.write(v); o.write(v >> 8); o.write(v >> 16); o.write(v >>> 24); pos += 4; }
        void bytes(byte[] b, int off, int len) { o.write(b, off, len); pos += len; }
        void pad(int a) { while (pos % a != 0) { o.write(0); pos++; } }
    }

    /** Copies a rectangle of RGBA pixels. Anything outside the source counts as transparent. */
    static void blit(byte[] s, int sw, int sh, int sx, int sy, byte[] d, int dw, int dh, int dx, int dy, int w, int h) {
        for (int j = 0; j < h; j++) {
            int yy = sy + j, ty = dy + j;
            if (ty < 0 || ty >= dh) continue;
            for (int i = 0; i < w; i++) {
                int tx = dx + i;
                if (tx < 0 || tx >= dw) continue;
                int xx = sx + i, t = (ty * dw + tx) * 4;
                if (xx < 0 || xx >= sw || yy < 0 || yy >= sh) { d[t] = d[t + 1] = d[t + 2] = d[t + 3] = 0; continue; }
                int q = (yy * sw + xx) * 4;
                d[t] = s[q]; d[t + 1] = s[q + 1]; d[t + 2] = s[q + 2]; d[t + 3] = s[q + 3];
            }
        }
    }

    // ------------------------------------------------------------------ binary diff
    /** zlib-packed bsdiff: "ZDF1", new length, then control, diff and extra blocks (raw size, packed size, data). */
    static byte[] applyDiff(byte[] src, int off, int len, byte[] z) throws Exception {
        ByteBuffer zb = ByteBuffer.wrap(z).order(ByteOrder.LITTLE_ENDIAN);
        if (zb.getInt() != 0x3146445A) throw new IOException("bad diff"); // "ZDF1"
        int newLen = zb.getInt();
        byte[][] blk = new byte[3][];
        for (int i = 0; i < 3; i++) {
            int rawLen = zb.getInt(), packed = zb.getInt();
            Inflater inf = new Inflater();
            inf.setInput(z, zb.position(), packed);
            blk[i] = new byte[rawLen];
            int got = 0;
            while (got < rawLen) {
                int n = inf.inflate(blk[i], got, rawLen - got);
                if (n <= 0) throw new IOException("bad diff data");
                got += n;
            }
            inf.end();
            zb.position(zb.position() + packed);
        }
        ByteBuffer ctl = ByteBuffer.wrap(blk[0]).order(ByteOrder.LITTLE_ENDIAN);
        byte[] diff = blk[1], extra = blk[2], out = new byte[newLen];
        int np = 0, op = 0, dp = 0, ep = 0;
        while (ctl.hasRemaining()) {
            int x = (int) ctl.getLong(), y = (int) ctl.getLong(), zz = (int) ctl.getLong();
            if (np + x + y > newLen || op + x > len) throw new IOException("diff does not fit");
            for (int i = 0; i < x; i++) out[np + i] = (byte) (diff[dp + i] + src[off + op + i]);
            np += x; op += x; dp += x;
            System.arraycopy(extra, ep, out, np, y);
            np += y; ep += y;
            op += zz;
        }
        if (np != newLen) throw new IOException("diff did not fill the output");
        return out;
    }

    // ------------------------------------------------------------------ PNG (8-bit RGBA only)
    // Done by hand: Android's Bitmap premultiplies alpha, which would change pixels.
    static byte[] pngDecode(byte[] d, int p, int[] wh) throws Exception {
        ByteBuffer b = ByteBuffer.wrap(d); // big endian
        p += 8;
        int w = 0, h = 0;
        ByteArrayOutputStream idat = new ByteArrayOutputStream();
        while (true) {
            int n = b.getInt(p);
            String t = new String(d, p + 4, 4, "US-ASCII");
            if (t.equals("IHDR")) {
                w = b.getInt(p + 8); h = b.getInt(p + 12);
                if (d[p + 16] != 8 || d[p + 17] != 6 || d[p + 20] != 0) throw new IOException("unexpected PNG type");
            } else if (t.equals("IDAT")) {
                idat.write(d, p + 8, n);
            } else if (t.equals("IEND")) {
                break;
            }
            p += 12 + n;
        }
        int stride = w * 4;
        byte[] raw = new byte[(stride + 1) * h];
        Inflater inf = new Inflater();
        inf.setInput(idat.toByteArray());
        int got = 0;
        while (got < raw.length) {
            int n = inf.inflate(raw, got, raw.length - got);
            if (n <= 0) throw new IOException("bad PNG data");
            got += n;
        }
        inf.end();
        byte[] out = new byte[stride * h];
        for (int y = 0; y < h; y++) {
            int f = raw[y * (stride + 1)], r = y * (stride + 1) + 1, o = y * stride, up = o - stride;
            for (int i = 0; i < stride; i++) {
                int a = i >= 4 ? out[o + i - 4] & 255 : 0;
                int bb = y > 0 ? out[up + i] & 255 : 0;
                int c = (i >= 4 && y > 0) ? out[up + i - 4] & 255 : 0;
                int v = raw[r + i] & 255;
                switch (f) {
                    case 1: v += a; break;
                    case 2: v += bb; break;
                    case 3: v += (a + bb) >> 1; break;
                    case 4: {
                        int pp = a + bb - c, pa = Math.abs(pp - a), pb = Math.abs(pp - bb), pc = Math.abs(pp - c);
                        v += (pa <= pb && pa <= pc) ? a : (pb <= pc ? bb : c);
                        break;
                    }
                    default: break;
                }
                out[o + i] = (byte) v;
            }
        }
        wh[0] = w; wh[1] = h;
        return out;
    }

    static byte[] pngEncode(byte[] rgba, int w, int h) throws IOException {
        int stride = w * 4;
        Deflater def = new Deflater(6);
        ByteArrayOutputStream z = new ByteArrayOutputStream(1 << 20);
        byte[] buf = new byte[1 << 16], zero = new byte[1];
        for (int y = 0; y < h; y++) {
            def.setInput(zero, 0, 1); // filter type 0 for every row
            drain(def, z, buf);
            def.setInput(rgba, y * stride, stride);
            drain(def, z, buf);
        }
        def.finish();
        drain(def, z, buf);
        def.end();
        ByteArrayOutputStream o = new ByteArrayOutputStream(z.size() + 64);
        o.write(new byte[]{(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10});
        ByteBuffer ih = ByteBuffer.allocate(13);
        ih.putInt(w).putInt(h).put((byte) 8).put((byte) 6).put((byte) 0).put((byte) 0).put((byte) 0);
        chunk(o, "IHDR", ih.array());
        chunk(o, "IDAT", z.toByteArray());
        chunk(o, "IEND", new byte[0]);
        return o.toByteArray();
    }

    static void drain(Deflater def, OutputStream z, byte[] buf) throws IOException {
        while (true) {
            int n = def.deflate(buf);
            if (n > 0) z.write(buf, 0, n);
            if (def.finished() || (n == 0 && def.needsInput())) break;
        }
    }

    static void chunk(OutputStream o, String type, byte[] data) throws IOException {
        byte[] t = type.getBytes("US-ASCII");
        CRC32 crc = new CRC32();
        crc.update(t); crc.update(data);
        o.write(ByteBuffer.allocate(4).putInt(data.length).array());
        o.write(t); o.write(data);
        o.write(ByteBuffer.allocate(4).putInt((int) crc.getValue()).array());
    }

    /** PC test: java com.personal.zalia.ZBuild official.zip patch.bin out.zip [update] */
    public static void main(String[] a) throws Exception {
        byte[] patch = java.nio.file.Files.readAllBytes(new File(a[1]).toPath());
        Log log = new Log() { public void log(String s) { System.out.println(s); } public void progress(int p) { } };
        File kept = new File(a[2] + ".official.win");
        if (a.length > 3) update(new File(a[2]), kept, patch, new File(a[2]), null, log);
        else build(new FileInputStream(a[0]), patch, new File(a[2]), kept, null, log);
    }
}
