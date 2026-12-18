package com.personal.zalia;

import android.content.Context;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import java.io.File;
import java.io.FileInputStream;

/**
 * Rumble. The game writes the kind of event into ZALiA_rumble.txt (zx_rumble.gml), ZShot's
 * file watcher sees the write, and this class plays a vibration for it on the device's own motor.
 * The strength is a side panel setting: Off, Light or Strong.
 */
public class ZRumble {
    static final String FILE = "ZALiA_rumble.txt";
    static final String KEY = "rumble";
    static final int OFF = 0, LIGHT = 1, STRONG = 2;
    static final String[] NAME = {"OFF", "LIGHT", "STRONG"};
    // per kind: 0 sword strike, 1 enemy defeated, 2 Link hurt, 3 boss defeated
    static final int[] MS        = {12, 28, 70, 450};
    static final int[] AMP_LIGHT = {50, 80, 140, 160};
    static final int[] AMP_STRONG = {110, 170, 255, 255};

    static int level = -1;
    static Vibrator vib;

    static int level(Context c) {
        if (level < 0) {
            try { level = c.getSharedPreferences(ZTouch.PREFS, 0).getInt(KEY, LIGHT); } catch (Throwable t) { level = LIGHT; }
            if (level < OFF || level > STRONG) level = LIGHT;
        }
        return level;
    }

    static void setLevel(Context c, int v) {
        level = v;
        try { c.getSharedPreferences(ZTouch.PREFS, 0).edit().putInt(KEY, v).apply(); } catch (Throwable t) { }
        if (v != OFF) play(c, 2);   // a sample of the new strength
    }

    /** False on a device with no vibration motor: the side panel then leaves the setting out. */
    static boolean available(Context c) {
        try {
            if (vib == null) vib = (Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE);
            return vib != null && vib.hasVibrator();
        } catch (Throwable t) { return false; }
    }

    /** Called from the file watcher's thread. */
    static void fromFile(Context c, File f) {
        if (level(c) == OFF) return;
        int kind = 0;
        try {
            FileInputStream in = new FileInputStream(f);
            try { int ch = in.read(); if (ch >= '0' && ch <= '9') kind = ch - '0'; } finally { in.close(); }
        } catch (Throwable t) { return; }
        play(c, kind);
    }

    @SuppressWarnings("deprecation")
    static void play(Context c, int kind) {
        try {
            if (!available(c)) return;
            if (kind < 0 || kind >= MS.length) kind = 0;
            int strong = level(c) == STRONG ? 1 : 0;
            long ms = MS[kind] + (strong == 1 ? MS[kind] / 3 : 0);
            if (Build.VERSION.SDK_INT >= 26) {
                int amp = vib.hasAmplitudeControl() ? (strong == 1 ? AMP_STRONG[kind] : AMP_LIGHT[kind]) : VibrationEffect.DEFAULT_AMPLITUDE;
                vib.vibrate(VibrationEffect.createOneShot(ms, amp));
            } else {
                vib.vibrate(ms);
            }
        } catch (Throwable t) { }
    }
}
