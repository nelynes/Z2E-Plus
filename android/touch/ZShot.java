package com.personal.zalia;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.net.Uri;
import android.os.Build;
import android.os.FileObserver;
import android.provider.MediaStore;
import android.widget.Toast;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;

/** Moves screenshots the game saves (ZALiA_shot_*.png in its save folder)
 *  into the device's Pictures folder, in an album named "Zelda II Enhanced". */
public class ZShot {
    static final String PREFIX = "ZALiA_shot_";
    static final String QUIT = "ZALiA_quit.txt";
    static final ArrayList<FileObserver> watchers = new ArrayList<FileObserver>();
    static Activity act;

    public static void start(Activity a) {
        try {
            act = a;
            watch(a.getFilesDir());
            watch(a.getExternalFilesDir(null));
        } catch (Throwable t) { }
    }

    static void watch(final File dir) {
        if (dir == null) return;
        String[] old = dir.list();
        if (old != null) for (String n : old) {
            if (isShot(n)) export(new File(dir, n));
            if (QUIT.equals(n)) new File(dir, n).delete(); // left over from an earlier run
        }
        FileObserver o = new FileObserver(dir.getPath(), FileObserver.CLOSE_WRITE | FileObserver.MOVED_TO) {
            @Override
            public void onEvent(int event, String name) {
                if (isShot(name)) export(new File(dir, name));
                if (QUIT.equals(name)) quit(new File(dir, name));
                if (ZFilter.VIEW.equals(name)) ZFilter.fromFile(new File(dir, name));
                if (ZRumble.FILE.equals(name)) ZRumble.fromFile(act, new File(dir, name));
            }
        };
        o.startWatching();
        watchers.add(o);
    }

    /** The game writes this file when the close-game hotkey is used. */
    static void quit(File f) {
        try { f.delete(); } catch (Throwable t) { }
        try {
            act.runOnUiThread(new Runnable() {
                public void run() {
                    try { act.finishAndRemoveTask(); } catch (Throwable t) { }
                    new android.os.Handler().postDelayed(new Runnable() {
                        public void run() { System.exit(0); }
                    }, 400);
                }
            });
        } catch (Throwable t) { System.exit(0); }
    }

    static boolean isShot(String n) {
        return n != null && n.startsWith(PREFIX) && n.endsWith(".png");
    }

    static synchronized void export(File f) {
        boolean ok = false;
        try {
            if (!f.exists() || f.length() == 0) return;
            if (Build.VERSION.SDK_INT >= 29) {
                ContentResolver cr = act.getContentResolver();
                ContentValues cv = new ContentValues();
                cv.put("_display_name", f.getName());
                cv.put("mime_type", "image/png");
                cv.put("relative_path", "Pictures/Zelda II Enhanced");
                Uri uri = cr.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
                if (uri != null) {
                    InputStream in = new FileInputStream(f);
                    OutputStream out = cr.openOutputStream(uri);
                    byte[] buf = new byte[65536];
                    int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                    out.close();
                    in.close();
                    f.delete();
                    ok = true;
                }
            }
        } catch (Throwable t) { }
        final String msg = ok ? "Screenshot saved to Pictures/Zelda II Enhanced" : "Screenshot could not be saved to Pictures";
        try {
            act.runOnUiThread(new Runnable() {
                public void run() {
                    try { Toast.makeText(act, msg, Toast.LENGTH_SHORT).show(); } catch (Throwable t) { }
                }
            });
        } catch (Throwable t) { }
    }
}
