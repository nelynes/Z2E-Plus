package com.personal.zalia;

import android.app.Activity;
import android.media.AudioManager;
import android.media.MediaPlayer;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Music for the screens after a first install: the game's own file select track, from the game data
 * that was just made out of the player's copy. The app carries no music itself.
 */
class ZMusic {
    private static final String TRACK = "mus_Broomietunes_FileSelect01";   // the game's default for that screen
    private MediaPlayer player;

    /** Gets the track ready. Slow, so not on the main thread. Null when it cannot be played: the setup is then silent. */
    static ZMusic load(Activity a) {
        File f = new File(a.getCacheDir(), "setup_music.tmp");
        MediaPlayer p = null;
        try {
            extract(ZData.kept(a), ZData.zip(a), f);
            p = new MediaPlayer();
            p.setAudioStreamType(AudioManager.STREAM_MUSIC);
            FileInputStream in = new FileInputStream(f);
            try { p.setDataSource(in.getFD(), 0, f.length()); } finally { in.close(); }
            p.setLooping(true);
            p.prepare();
            ZMusic m = new ZMusic();
            m.player = p;
            return m;
        } catch (Throwable t) {
            if (p != null) p.release();
            return null;
        } finally {
            f.delete();     // the player keeps its own handle on it
        }
    }

    void play()  { try { player.start(); } catch (Throwable t) { } }
    void pause() { try { if (player.isPlaying()) player.pause(); } catch (Throwable t) { } }
    void stop()  { try { player.release(); } catch (Throwable t) { } }

    /** Copies the track out of the music file inside game.zip (see ZAudio for its layout). */
    static void extract(File dataWin, File gameZip, File out) throws IOException {
        byte[] buf = new byte[1 << 16];
        int id = soundId(dataWin, buf);
        ZipFile z = new ZipFile(gameZip);
        try {
            ZipEntry e = z.getEntry("assets/audiogroup1.dat");
            if (e == null) throw new IOException("no music file");
            DataInputStream in = new DataInputStream(z.getInputStream(e));
            byte[] head = new byte[ZAudio.HEAD];
            in.readFully(head);
            int n = ByteBuffer.wrap(head).order(ByteOrder.LITTLE_ENDIAN).getInt(16);
            if (id >= n || n > 100000) throw new IOException("track not in the music file");
            byte[] tab = new byte[4 * n];
            in.readFully(tab);
            long at = ByteBuffer.wrap(tab).order(ByteOrder.LITTLE_ENDIAN).getInt(4 * id) & 0xFFFFFFFFL;
            copy(in, null, at - ZAudio.HEAD - tab.length, buf);
            byte[] l = new byte[4];
            in.readFully(l);
            long len = ByteBuffer.wrap(l).order(ByteOrder.LITTLE_ENDIAN).getInt() & 0xFFFFFFFFL;
            FileOutputStream o = new FileOutputStream(out);
            try { copy(in, o, len, buf); } finally { o.close(); }
        } finally { z.close(); }
    }

    /** The track's number in audiogroup1.dat, from the sound list in the game code. */
    private static int soundId(File dataWin, byte[] buf) throws IOException {
        FileInputStream in = new FileInputStream(dataWin);
        byte[] d;
        try { d = ZBuild.readAll(in, buf); } finally { in.close(); }
        ByteBuffer b = ByteBuffer.wrap(d).order(ByteOrder.LITTLE_ENDIAN);
        for (int p = 8; p + 8 <= d.length; p += 8 + b.getInt(p + 4)) {
            if (b.getInt(p) != 0x444E4F53) continue;    // "SOND"
            for (int i = 0, n = b.getInt(p + 8); i < n; i++) {
                int e = b.getInt(p + 12 + 4 * i);
                if (ZSprite.isName(d, b.getInt(e), TRACK) && b.getInt(e + 28) == 1) return b.getInt(e + 32);
            }
            break;
        }
        throw new IOException("track not found");
    }

    /** Moves n bytes from in to out. out null: skips them. */
    private static void copy(InputStream in, FileOutputStream out, long n, byte[] buf) throws IOException {
        if (n < 0) throw new IOException("unexpected music file layout");
        while (n > 0) {
            int r = in.read(buf, 0, (int) Math.min(buf.length, n));
            if (r < 0) throw new EOFException();
            if (out != null) out.write(buf, 0, r);
            n -= r;
        }
    }
}
