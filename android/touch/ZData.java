package com.personal.zalia;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;

/**
 * Where the runner reads the game data from.
 *
 * A development build carries the game inside the APK (assets/game.droid). The
 * shareable build does not: ZSetup makes game.zip in the app's private storage from
 * the player's own copy of ZALiA, and the runner is pointed at that zip.
 * path() is called from DemoRenderer.onSurfaceCreated() with the APK's path.
 */
public class ZData {
    public static File zip(Context c)      { return new File(c.getFilesDir(), "game.zip"); }
    public static File kept(Context c)     { return new File(c.getFilesDir(), "official.win"); }
    public static File verFile(Context c)  { return new File(c.getFilesDir(), "game.ver"); }

    public static boolean inApk(Context c) {
        try {
            InputStream in = c.getAssets().open("game.droid");
            in.close();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** The version of the patch this app carries, or "?" when it cannot be read. */
    public static String wantVersion(Context c) {
        try {
            DataInputStream in = new DataInputStream(c.getAssets().open("z2e/patch.bin"));
            try {
                byte[] magic = new byte[4];
                in.readFully(magic);
                return in.readUTF();
            } finally { in.close(); }
        } catch (Exception e) {
            return "?";
        }
    }

    public static String haveVersion(Context c) {
        try {
            File f = verFile(c);
            byte[] b = new byte[(int) f.length()];
            DataInputStream in = new DataInputStream(new FileInputStream(f));
            try { in.readFully(b); } finally { in.close(); }
            return new String(b, "UTF-8");
        } catch (Exception e) {
            return null;
        }
    }

    /** True when the game can start: a development build, or the game data is set up for this version. */
    public static boolean ready(Context c) {
        return inApk(c) || (zip(c).exists() && wantVersion(c).equals(haveVersion(c)));
    }

    /**
     * Called first thing in RunnerActivity.onCreate(). When the game data is not set up yet,
     * the setup screen is opened in its own process and this one ends at once, before the
     * runner starts. The game itself is always launched directly, never through another
     * screen: going through one left some of its start-up graphics missing.
     */
    public static void gate(Activity a) {
        try {
            if (ready(a)) return;
            Intent i = new Intent(a, ZSetup.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            a.startActivity(i);
        } catch (Throwable t) {
            Log.e("yoyo", "ZData gate", t);
            return;
        }
        Runtime.getRuntime().exit(0);
    }

    public static String path(Context c, String apk) {
        try {
            if (!inApk(c)) {
                File z = zip(c);
                if (z.exists()) {
                    Log.e("yoyo", "ZData: (info) game data at " + z.getAbsolutePath());
                    return z.getAbsolutePath();
                }
                Log.e("yoyo", "ZData: no game data yet");
            }
        } catch (Throwable t) {
            Log.e("yoyo", "ZData", t);
        }
        return apk;
    }
}
