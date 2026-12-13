package com.personal.zalia;

import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Makes the game's music file smaller: the tracks stored as plain WAV become Ogg Vorbis,
 * the format the rest of the music already uses. 304 MB turns into about 152 MB.
 * A track that cannot be converted stays as it was.
 *
 * Plain Java only. The encoder itself is ZOgg on the device, and a stand-in in PC tests.
 *
 * audiogroup1.dat: "FORM" size "AUDO" size, count, one offset for each sound (from the
 * start of the file), then the sounds: length and data, each starting on a multiple of 4.
 */
class ZAudio {
    /** Turns 16-bit little endian PCM into an Ogg Vorbis file. */
    interface Encoder {
        /** True when 'out' holds the whole track. Must not throw. */
        boolean encode(InputStream pcm, long bytes, int channels, int rate, File out);
    }

    static final int HEAD = 20; // up to and including the count

    /**
     * Reads the whole music file from 'in' and writes it to 'out', smaller.
     * isOgg[k] tells afterwards whether sound k is an Ogg file. enc may be null: nothing is converted.
     */
    static boolean[] convert(InputStream in, File out, File tmpDir, Encoder enc, ZBuild.Work work) throws IOException {
        File wav = new File(tmpDir, "track.wav.tmp"), ogg = new File(tmpDir, "track.ogg.tmp");
        byte[] buf = new byte[1 << 16];
        DataInputStream di = new DataInputStream(in);
        Counter o = new Counter(new BufferedOutputStream(new FileOutputStream(out), 1 << 16));
        try {
            byte[] head = new byte[HEAD];
            di.readFully(head);
            ByteBuffer hb = ByteBuffer.wrap(head).order(ByteOrder.LITTLE_ENDIAN);
            int n = hb.getInt(16);
            if (hb.getInt(0) != 0x4D524F46 || hb.getInt(8) != 0x4F445541 || n < 0 || n > 100000) // "FORM", "AUDO"
                throw new IOException("unexpected music file layout");
            byte[] tab = new byte[4 * n];
            di.readFully(tab);
            ByteBuffer from = ByteBuffer.wrap(tab).order(ByteOrder.LITTLE_ENDIAN);
            ByteBuffer to = ByteBuffer.allocate(4 * n).order(ByteOrder.LITTLE_ENDIAN);
            o.write(head);
            o.write(tab);      // both are filled in at the end
            long pos = HEAD + 4L * n;
            boolean[] isOgg = new boolean[n];
            for (int k = 0; k < n; k++) {
                long at = from.getInt(4 * k) & 0xFFFFFFFFL;
                if (at < pos) throw new IOException("unexpected music file order");
                skip(di, at - pos, buf);
                byte[] l4 = new byte[4];
                di.readFully(l4);
                long len = ByteBuffer.wrap(l4).order(ByteOrder.LITTLE_ENDIAN).getInt() & 0xFFFFFFFFL;
                byte[] first = new byte[(int) Math.min(4, len)];
                di.readFully(first);
                String magic = new String(first, "US-ASCII");
                long rest = len - first.length;
                while (o.count % 4 != 0) o.write(0);
                to.putInt(4 * k, (int) o.count);
                isOgg[k] = magic.equals("OggS");
                if (enc != null && magic.equals("RIFF")) {
                    OutputStream w = new BufferedOutputStream(new FileOutputStream(wav), 1 << 16);
                    try { w.write(first); copy(di, w, rest, buf); } finally { w.close(); }
                    isOgg[k] = encode(wav, ogg, enc, work);
                    File use = isOgg[k] ? ogg : wav;
                    o.i32((int) use.length());
                    FileInputStream fi = new FileInputStream(use);
                    try { copy(fi, o, use.length(), buf); } finally { fi.close(); }
                } else {
                    o.i32((int) len);
                    o.write(first);
                    copy(di, o, rest, buf);
                }
                pos = at + 4 + len;
                work.add(len);
            }
            while (di.read(buf) > 0) { } // to the end, so the caller's checksum covers the whole file
            while (o.count % 4 != 0) o.write(0);
            long size = o.count;
            o.close();
            RandomAccessFile r = new RandomAccessFile(out, "rw");
            try {
                hb.putInt(4, (int) (size - 8));
                hb.putInt(12, (int) (size - 16));
                r.write(head);
                r.write(to.array());
            } finally { r.close(); }
            return isOgg;
        } finally {
            try { o.close(); } catch (IOException x) { }
            wav.delete();
            ogg.delete();
        }
    }

    /** Marks the converted sounds in the game code: 0x65 (plain, kept in the file) becomes 0x66 (compressed). */
    static void markOgg(byte[] game, boolean[] isOgg) throws IOException {
        ByteBuffer b = ByteBuffer.wrap(game).order(ByteOrder.LITTLE_ENDIAN);
        for (int p = 8; p + 8 <= game.length; p += 8 + b.getInt(p + 4)) {
            if (b.getInt(p) != 0x444E4F53) continue; // "SOND"
            int n = b.getInt(p + 8);
            for (int i = 0; i < n; i++) {
                int e = b.getInt(p + 12 + 4 * i);
                int flags = b.getInt(e + 4), group = b.getInt(e + 28), id = b.getInt(e + 32);
                if (group == 1 && id >= 0 && id < isOgg.length && isOgg[id] && (flags & 3) == 1)
                    b.putInt(e + 4, (flags & ~3) | 2);
            }
            return;
        }
        throw new IOException("unexpected game code layout");
    }

    /** True when 'ogg' holds the whole of 'wav'. */
    static boolean encode(File wav, File ogg, Encoder enc, final ZBuild.Work work) {
        try {
            ogg.delete();
            int channels, rate;
            long at, size;
            RandomAccessFile r = new RandomAccessFile(wav, "r");
            try {
                long[] f = wavInfo(r);
                if (f == null) return false;
                channels = (int) f[0]; rate = (int) f[1]; at = f[2]; size = f[3];
            } finally { r.close(); }
            InputStream in = new FilterInputStream(new FileInputStream(wav)) {
                @Override public int read(byte[] b, int off, int len) throws IOException {
                    int n = super.read(b, off, len);
                    if (n > 0) work.add((long) n * ZBuild.Work.ENCODE); // encoding is what takes the time
                    return n;
                }
            };
            boolean ok;
            try {
                skip(in, at, new byte[1 << 12]);
                ok = enc.encode(in, size, channels, rate, ogg);
            } finally { in.close(); }
            return ok && ogg.length() < wav.length() && oggSamples(ogg) == size / (2 * channels);
        } catch (IOException e) {
            return false;
        }
    }

    /** channels, rate, where the samples start, their size in bytes. Null when it is not plain 16-bit audio. */
    static long[] wavInfo(RandomAccessFile r) throws IOException {
        long end = r.length(), p = 12;
        int channels = 0, rate = 0;
        byte[] h = new byte[24];
        ByteBuffer b = ByteBuffer.wrap(h).order(ByteOrder.LITTLE_ENDIAN);
        while (p + 8 <= end) {
            r.seek(p);
            r.readFully(h, 0, 8);
            int id = b.getInt(0);
            long size = b.getInt(4) & 0xFFFFFFFFL;
            if (id == 0x20746D66) { // "fmt "
                if (size < 16) return null;
                r.readFully(h, 8, 16);
                channels = b.getShort(10); rate = b.getInt(12);
                if (b.getShort(8) != 1 || b.getShort(22) != 16 || channels < 1 || channels > 2) return null;
            } else if (id == 0x61746164) { // "data"
                size = Math.min(size, end - p - 8);
                size -= size % (2 * Math.max(1, channels));
                return channels == 0 || size == 0 ? null : new long[]{channels, rate, p + 8, size};
            }
            p += 8 + size + (size & 1);
        }
        return null;
    }

    /** Length of an Ogg Vorbis file in samples, from its last page. -1 when it is cut short or not Ogg. */
    static long oggSamples(File f) throws IOException {
        RandomAccessFile r = new RandomAccessFile(f, "r");
        try {
            int n = (int) Math.min(r.length(), 1 << 17);
            byte[] t = new byte[n];
            r.seek(r.length() - n);
            r.readFully(t);
            for (int i = n - 27; i >= 0; i--) {
                if (t[i] != 'O' || t[i + 1] != 'g' || t[i + 2] != 'g' || t[i + 3] != 'S' || t[i + 4] != 0) continue;
                if ((t[i + 5] & 4) == 0) return -1; // not marked as the last page
                return ByteBuffer.wrap(t).order(ByteOrder.LITTLE_ENDIAN).getLong(i + 6);
            }
            return -1;
        } finally { r.close(); }
    }

    static void copy(InputStream in, OutputStream out, long n, byte[] buf) throws IOException {
        while (n > 0) {
            int k = in.read(buf, 0, (int) Math.min(buf.length, n));
            if (k <= 0) throw new EOFException("the music file ends too early");
            out.write(buf, 0, k);
            n -= k;
        }
    }

    static void skip(InputStream in, long n, byte[] buf) throws IOException {
        while (n > 0) {
            int k = in.read(buf, 0, (int) Math.min(buf.length, n));
            if (k <= 0) throw new EOFException("the music file ends too early");
            n -= k;
        }
    }

    static class Counter extends OutputStream {
        final OutputStream o; long count;
        Counter(OutputStream o) { this.o = o; }
        @Override public void write(int b) throws IOException { o.write(b); count++; }
        @Override public void write(byte[] b, int off, int len) throws IOException { o.write(b, off, len); count += len; }
        void i32(int v) throws IOException { write(v); write(v >> 8); write(v >> 16); write(v >>> 24); }
        @Override public void flush() throws IOException { o.flush(); }
        @Override public void close() throws IOException { o.close(); }
    }
}
