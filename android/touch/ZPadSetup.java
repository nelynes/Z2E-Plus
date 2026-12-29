package com.personal.zalia;

import android.content.Context;
import android.os.Build;
import android.view.InputDevice;
import android.view.KeyEvent;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

/**
 * The controller buttons a new player picks on the setup screen: confirm, cancel, jump and attack.
 *
 * They are kept in a small text file in the game's save folder, which the game reads when it starts
 * (mod/new_scripts/zx_pad_load.gml). Line 1 is the choice made here, line 2 the confirm and cancel
 * buttons in use, which the game's Controls menu can change. Buttons are the runner's four face
 * buttons, 1 to 4, and it tells those apart by their Android key code alone. So the setup asks for a
 * press instead of a name: what is printed on the button, and where it sits, does not matter.
 */
public class ZPadSetup {
    static final String FILE = "ZALiA_zx_pad.txt";
    static final int CONFIRM = 0, CANCEL = 1, JUMP = 2, ATTACK = 3;
    static final int[] KEYS = {KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BUTTON_X, KeyEvent.KEYCODE_BUTTON_Y};

    /** 1 to 4 for a face button's key code, 0 for any other key. */
    static int number(int keyCode) {
        for (int i = 0; i < KEYS.length; i++) if (KEYS[i] == keyCode) return i + 1;
        return 0;
    }

    /**
     * True when a controller with at least A and B is built in or connected. The buttons are checked
     * too: some phones list their fingerprint reader as a gamepad.
     */
    static boolean present() {
        try {
            for (int id : InputDevice.getDeviceIds()) {
                InputDevice d = InputDevice.getDevice(id);
                if (d == null || d.isVirtual() || !ZTouch.gamepadDevice(d.getSources())) continue;
                if (Build.VERSION.SDK_INT < 19) return true;
                boolean[] has = d.hasKeys(KEYS[0], KEYS[1]);
                if (has[0] && has[1]) return true;
            }
        } catch (Throwable t) { }
        return false;
    }

    /** True when the game has no saves or settings yet, so nothing of the player's can be changed. */
    static boolean newPlayer(Context c) {
        for (File d : ZSaves.dirs(c).values()) if (!ZSaves.saves(d).isEmpty()) return false;
        return true;
    }

    /** pick: button numbers for CONFIRM, CANCEL, JUMP and ATTACK. */
    static void store(Context c, int[] pick) throws Exception {
        String s = "" + pick[CONFIRM] + pick[CANCEL] + pick[JUMP] + pick[ATTACK] + "\r\n" + pick[CONFIRM] + pick[CANCEL];
        FileOutputStream o = new FileOutputStream(new File(c.getFilesDir(), FILE));
        try { o.write(s.getBytes("US-ASCII")); } finally { o.close(); }
    }

    /** The key codes for confirm and cancel in use. A and B when nothing was picked. */
    static int[] menuKeys(Context c) {
        int[] k = {KEYS[0], KEYS[1]};
        try {
            File f = new File(c.getFilesDir(), FILE);
            if (!f.exists()) return k;
            String[] line = new String(ZSetup.readAll(new FileInputStream(f)), "US-ASCII").trim().split("\\s+");
            String two = line.length > 1 ? line[1] : line[0];
            int a = two.charAt(0) - '1', b = two.charAt(1) - '1';
            if (a >= 0 && a < 4 && b >= 0 && b < 4 && a != b) { k[0] = KEYS[a]; k[1] = KEYS[b]; }
        } catch (Throwable t) { }
        return k;
    }
}
