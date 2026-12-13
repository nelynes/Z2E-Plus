package com.personal.zalia;

import java.io.File;
import java.io.InputStream;

/**
 * Ogg Vorbis encoder for the first-time setup: libz2eogg.so (Xiph's libogg and libvorbis,
 * see android/native). Android itself can only play this format, not make it.
 */
class ZOgg implements ZAudio.Encoder {
    static final float QUALITY = 0.4f; // the same as oggenc -q 4, about 128 kbit/s in stereo

    /** Null when the library does not load; the music then stays uncompressed. */
    static ZOgg load() {
        try {
            System.loadLibrary("z2eogg");
            return new ZOgg();
        } catch (Throwable t) {
            return null;
        }
    }

    static native long open(String path, int channels, int rate, float quality);
    static native boolean write(long h, byte[] pcm, int bytes);
    static native boolean close(long h);

    @Override
    public boolean encode(InputStream pcm, long bytes, int channels, int rate, File out) {
        long h = 0;
        boolean ok = false;
        try {
            h = open(out.getPath(), channels, rate, QUALITY);
            if (h == 0) return false;
            byte[] buf = new byte[1 << 14]; // a multiple of every sample size
            ok = true;
            while (ok && bytes > 0) {
                int want = (int) Math.min(buf.length, bytes), got = 0;
                for (int n; got < want && (n = pcm.read(buf, got, want - got)) > 0;) got += n;
                ok = got == want && write(h, buf, got);
                bytes -= got;
            }
        } catch (Throwable t) {
            ok = false;
        } finally {
            if (h != 0 && !close(h)) ok = false;
        }
        return ok;
    }
}
