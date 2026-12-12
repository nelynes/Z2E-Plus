package com.personal.zalia;

import android.content.Context;
import android.util.Log;
import java.io.File;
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
