package com.personal.zalia;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.HapticFeedbackConstants;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import com.yoyogames.runner.RunnerJNILib;

/** Optional on-screen controls. Sends keyboard keys the game already understands.
 *  Shown when the screen is touched, hidden as soon as a controller is used.
 *  A MENU button (top left) pauses the game and offers a layout editor, an off switch
 *  and the way into the side panel (ZPanel), which the Back button also opens. */
public class ZTouch extends View {
    // key bits: up, down, left, right, jump(A), attack(B), start, select, options, quick spell(R1)
    // then the extra buttons: save state, load state, screenshot, screen filter, FPS counter, fast-forward
    // (keys 1 to 6, read in zx_hotkeys_update), and the side panel, which is not a key
    static final int UP = 0, DOWN = 1, LEFT = 2, RIGHT = 3, JUMP = 4, ATTACK = 5, START = 6, SELECT = 7, OPTS = 8, QSPELL = 9,
                     X_SAVE = 10, X_LOAD = 11, X_SHOT = 12, X_FILTER = 13, X_FPS = 14, X_FAST = 15, N = 16, PANEL = 16;
    // Android keycode and Windows virtual key sent to the runner for each key bit
    static final int[] KEYCODE = {19, 20, 21, 22, 62, 113, 66, 100, 43, 45, 8, 9, 10, 11, 12, 13};
    static final int[] VK      = {0x26, 0x28, 0x25, 0x27, 0x20, 0x11, 0x0D, 0x54, 0x4F, 0x51, 0x31, 0x32, 0x33, 0x34, 0x35, 0x36};
    // held down while the touch menu or the layout editor is open: the game pauses (key X)
    static final int PAUSE_KEYCODE = 52, PAUSE_VK = 0x58;
    static final int SRC = 0x501;

    // movable controls
    static final int C_DPAD = 0, C_A = 1, C_B = 2, C_R1 = 3, C_SELECT = 4, C_START = 5, C_OPTS = 6, NC = 14;
    // Controls from C_EXTRA on are the extra buttons: off until the player adds them in the layout editor.
    static final int C_EXTRA = 7, NX = NC - C_EXTRA;
    static final String[] LABEL = {"", "A", "B", "R1", "SELECT", "START", "OPTIONS", "SAVE", "LOAD", "SHOT", "FILTER", "FPS", "FAST", "PANEL"};
    static final String[] EXTRA_NAME = {"Save state", "Load state", "Screenshot", "Screen filter on/off", "FPS counter", "Fast-forward on/off", "Side panel"};
    static final int[] KEYBIT = {-1, JUMP, ATTACK, QSPELL, SELECT, START, OPTS, X_SAVE, X_LOAD, X_SHOT, X_FILTER, X_FPS, X_FAST, PANEL};
    static final float SC_MIN = 0.5f, SC_MAX = 2.5f;

    static final int PLAY = 0, MENU = 1, EDIT = 2, EXTRAS = 3;
    static final long HOLD_MS = 5000;
    static final String PREFS = "zalia_touch";

    static ZTouch inst;
    static volatile boolean shown;

    int mode = PLAY;
    boolean disabled;          // "Disable touch controls" is on
    boolean pauseSent;
    int held = 0;
    float w, h, u;
    final float[] fx = new float[NC], fy = new float[NC], sc = new float[NC];   // layout: centre (fraction of the screen) and scale
    final float[] dfx = new float[NC], dfy = new float[NC];                    // default centres
    final boolean[] en = new boolean[NC];                                      // extra buttons: added to the layout
    float dpR, br, r1r, smW, smH;                                              // base sizes at scale 1

    // layout editor
    int sel = -1;
    boolean dragging, pinching;
    float dragDX, dragDY, pinchD0, pinchS0;
    int pendingBtn = -1;
    final RectF rReset = new RectF(), rSave = new RectF(), rCancel = new RectF(), rSlider = new RectF(), rVib = new RectF(), rExtra = new RectF();
    // list of extra buttons, opened from the layout editor
    final RectF rXPanel = new RectF(), rXDone = new RectF();
    final RectF[] rXRow = new RectF[NX];
    int xDown = -1;
    boolean panelLatch;        // the PANEL button was used: it does nothing more until every finger is up
    boolean sliding;
    // look and feel, saved with the layout
    static final float OP_MIN = 0.25f, OP_MAX = 1.6f;
    float opacity = 1f;        // multiplies the controls' transparency
    boolean vibrate = true;    // short vibration when a button is pressed
    // menu
    final RectF rMenuBtn = new RectF(), rPanel = new RectF(), rEdit = new RectF(), rOff = new RectF(), rMore = new RectF(), rClose = new RectF();
    int menuDown = -1;
    // hold to re-enable
    long holdStart;
    boolean holding;
    float holdX, holdY;

    final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF rect = new RectF();

    final Runnable holdDone = new Runnable() {
        public void run() {
            if (!holding || !disabled) return;
            holding = false;
            disabled = false;
            shown = true;
            savePrefs();
            toast("Touch controls enabled");
            invalidate();
        }
    };

    public ZTouch(Context c) {
        super(c);
        line.setStyle(Paint.Style.STROKE);
        line.setColor(0xB0FFFFFF);
        text.setColor(0xC0FFFFFF);
        text.setTextAlign(Paint.Align.CENTER);
        text.setFakeBoldText(true);
        for (int i = 0; i < NC; i++) { fx[i] = -1; sc[i] = 1; en[i] = i < C_EXTRA; }
        for (int i = 0; i < NX; i++) rXRow[i] = new RectF();
        loadPrefs();
    }

    public static void attach(Activity a) {
        try {
            inst = new ZTouch(a);
            shown = !hasPad();
            a.addContentView(inst, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } catch (Throwable t) { inst = null; }
        ZShot.start(a);
        ZFilter.mode(a);   // read the setting before the first frame
        ZUpdate.check(a, true);
    }

    static boolean hasPad() {
        try {
            for (int id : InputDevice.getDeviceIds()) {
                InputDevice d = InputDevice.getDevice(id);
                if (d == null || d.isVirtual()) continue;
                int s = d.getSources();
                if ((s & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
                 || (s & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK) return true;
            }
        } catch (Throwable t) { }
        return false;
    }

    static void hide() {
        final ZTouch t = inst;
        if (t == null || !shown) return;
        shown = false;
        t.post(new Runnable() {
            public void run() {
                if (t.mode == EDIT || t.mode == EXTRAS) t.loadPrefs();   // unsaved layout changes are dropped
                t.mode = PLAY;
                t.sel = -1;
                t.release();
                t.pause(false);
                t.invalidate();
            }
        });
    }

    /** Called for every key event, before the controller code sees it.
     *  A controller button hides the touch controls, and a Start button the controller code
     *  would miss is passed to the game as Enter, the same key the touch START sends.
     *  The Back button opens the side panel. */
    public static void padKey(KeyEvent e) {
        if (e == null) return;
        if (KEY_TEST) keyTest(e);
        if (e.getKeyCode() == KeyEvent.KEYCODE_BACK) { backKey(e); return; }
        startAlias(e);
        if (!shown) return;
        int s = e.getSource();
        if ((s & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
         || (s & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
         || KeyEvent.isGamepadButton(e.getKeyCode())) hide();
    }

    /**
     * The Back button opens the side panel when it is let go. On a few controllers the button
     * that should be Select reports itself as Back: a Back press from a controller that has no
     * Select of its own is left to the game.
     */
    static void backKey(KeyEvent e) {
        if (e.getAction() != KeyEvent.ACTION_UP || e.isCanceled()) return;
        try {
            if ((e.getSource() & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD) {
                InputDevice d = e.getDevice();
                if (d != null && !d.hasKeys(KeyEvent.KEYCODE_BUTTON_SELECT)[0]) return;
            }
        } catch (Throwable t) { }
        openPanel();
    }

    static void openPanel() {
        Activity a = ZShot.act;
        final ZTouch t = inst;
        if (a == null && t != null && t.getContext() instanceof Activity) a = (Activity) t.getContext();
        if (t != null) t.post(new Runnable() { public void run() { t.release(); } });
        ZPanel.toggle(a);
    }

    // ------------------------------------------------------------------ Start on other handhelds
    /** Test builds: show the key code of each controller button the first time it is pressed. */
    static final boolean KEY_TEST = false;
    static final java.util.HashSet<String> seen = new java.util.HashSet<String>();
    static boolean startDown;

    /**
     * A controller's Start is also sent as the Enter key, which the game reads as Start too.
     * The runner does not pass every pad's BUTTON_START on to the game, and some handhelds send
     * Start as MENU or MODE. The game ORs Enter with the pad's Start into one held button, so a
     * pad whose Start already works still gives a single press.
     */
    static void startAlias(KeyEvent e) {
        int code = e.getKeyCode(), act = e.getAction();
        if (act != KeyEvent.ACTION_DOWN && act != KeyEvent.ACTION_UP) return;
        boolean alias;
        if (code == KeyEvent.KEYCODE_MENU || code == KeyEvent.KEYCODE_BUTTON_MODE) {
            alias = fromController(e);
        } else if (code == KeyEvent.KEYCODE_BUTTON_START) {
            alias = true;     // some pads (the Konkr Pocket Advance's, named as an Xbox 360 pad) send it and the runner drops it
        } else {
            return;
        }
        if (!alias) return;
        boolean down = act == KeyEvent.ACTION_DOWN;
        if (down == startDown) return;                    // key repeats
        startDown = down;
        try { RunnerJNILib.KeyEvent(down ? 0 : 1, KEYCODE[START], VK[START], SRC); } catch (Throwable t) { }
    }

    /** Start on a controller, also from the handhelds that send it as MENU or MODE. */
    static boolean isStart(KeyEvent e) {
        int code = e.getKeyCode();
        return code == KeyEvent.KEYCODE_BUTTON_START
            || (code == KeyEvent.KEYCODE_MENU || code == KeyEvent.KEYCODE_BUTTON_MODE) && fromController(e);
    }

    static int padSources(int id) {
        InputDevice d = id < 0 ? null : InputDevice.getDevice(id);
        return d == null ? 0 : d.getSources();
    }

    /** The same test the controller code uses to accept a device as a gamepad. */
    static boolean gamepadDevice(int s) {
        return (s & 0x10) == 0x10 || (s & 0x401) == 0x401 || (s & 0x201) == 0x201;
    }

    /** A built-in or plugged-in controller, as opposed to the phone's own MENU key. */
    static boolean fromController(KeyEvent e) {
        int s = e.getSource() | padSources(e.getDeviceId());
        if (gamepadDevice(s)) return true;
        InputDevice d = InputDevice.getDevice(e.getDeviceId());
        return d != null && !d.isVirtual() && d.getKeyboardType() != InputDevice.KEYBOARD_TYPE_ALPHABETIC
            && (s & InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD && hasPad();
    }

    static void keyTest(KeyEvent e) {
        if (e.getAction() != KeyEvent.ACTION_DOWN || e.getRepeatCount() != 0) return;
        final int code = e.getKeyCode(), id = e.getDeviceId(), src = e.getSource();
        InputDevice d = InputDevice.getDevice(id);
        final String name = d == null ? "?" : d.getName();
        if (!seen.add(code + "/" + name)) return;
        final String msg = KeyEvent.keyCodeToString(code).replace("KEYCODE_", "") + " (" + code + ")"
            + "\n" + name + ", source 0x" + Integer.toHexString(src)
            + (code == KeyEvent.KEYCODE_BUTTON_START ? ", also sent as Enter" : "");
        android.util.Log.i("ZKEY", msg.replace('\n', ' '));
        final ZTouch t = inst;
        if (t != null) t.post(new Runnable() { public void run() { t.toast(msg); } });
    }

    /** Called for every generic motion event: moving a stick hides the touch controls. */
    public static void padMotion(MotionEvent e) {
        if (e == null || !shown) return;
        if ((e.getSource() & InputDevice.SOURCE_JOYSTICK) != InputDevice.SOURCE_JOYSTICK) return;
        float m = Math.max(Math.max(Math.abs(e.getAxisValue(MotionEvent.AXIS_X)), Math.abs(e.getAxisValue(MotionEvent.AXIS_Y))),
                           Math.max(Math.abs(e.getAxisValue(MotionEvent.AXIS_HAT_X)), Math.abs(e.getAxisValue(MotionEvent.AXIS_HAT_Y))));
        if (m > 0.5f) hide();
    }

    // ------------------------------------------------------------------ layout
    @Override
    protected void onSizeChanged(int nw, int nh, int ow, int oh) {
        w = nw; h = nh;
        if (w <= 0 || h <= 0) return;
        u = Math.min(w, h);
        dpR = u * 0.17f;
        br = u * 0.085f;
        r1r = u * 0.065f;
        smW = u * 0.17f; smH = u * 0.075f;
        def(C_DPAD, dpR * 1.35f, h - dpR * 1.35f);
        def(C_A, w - u * 0.13f, h - u * 0.33f);
        def(C_B, w - u * 0.33f, h - u * 0.19f);
        def(C_R1, w - u * 0.31f, h - u * 0.48f);
        def(C_SELECT, w * 0.5f - u * 0.13f, h - u * 0.07f);
        def(C_START, w * 0.5f + u * 0.13f, h - u * 0.07f);
        def(C_OPTS, w - u * 0.12f, u * 0.08f);
        for (int i = 0; i < NX; i++)   // extra buttons start in rows of three above SELECT and START
            def(C_EXTRA + i, w * 0.5f + (i % 3 - 1) * u * 0.19f, h - u * (0.37f - 0.1f * (i / 3)));
        for (int i = 0; i < NC; i++) if (fx[i] < 0) { fx[i] = dfx[i]; fy[i] = dfy[i]; }
        line.setStrokeWidth(Math.max(2f, u * 0.006f));
        text.setTextSize(u * 0.05f);

        rMenuBtn.set(u * 0.025f, u * 0.025f, u * 0.025f + u * 0.15f, u * 0.025f + u * 0.07f);
        float pw = Math.min(w * 0.8f, u * 1.1f), row = u * 0.13f, pad = u * 0.03f;
        float ph = pad + u * 0.09f + row + (row + u * 0.07f) + row + row + pad;
        float px = (w - pw) / 2, py = (h - ph) / 2;
        rPanel.set(px, py, px + pw, py + ph);
        float y = py + pad + u * 0.09f;
        rEdit.set(px + pad, y, px + pw - pad, y + row - pad * 0.5f);              y += row;
        rOff.set(px + pad, y, px + pw - pad, y + row + u * 0.07f - pad * 0.5f);  y += row + u * 0.07f;
        rMore.set(px + pad, y, px + pw - pad, y + row - pad * 0.5f);              y += row;
        rClose.set(px + pad, y, px + pw - pad, y + row - pad * 0.5f);
        float bh = u * 0.1f, gap = u * 0.03f, by = u * 0.03f;
        float bw = Math.min(u * 0.38f, (w - 4 * gap) / 3);
        float x0 = w / 2 - bw * 1.5f - gap;
        rReset.set(x0, by, x0 + bw, by + bh);
        rCancel.set(x0 + bw + gap, by, x0 + 2 * bw + gap, by + bh);
        rSave.set(x0 + 2 * (bw + gap), by, x0 + 3 * bw + 2 * gap, by + bh);
        float y2 = by + bh + gap;
        rSlider.set(x0, y2, x0 + 2 * bw + gap, y2 + bh);
        rVib.set(x0 + 2 * (bw + gap), y2, x0 + 3 * bw + 2 * gap, y2 + bh);
        float y3 = y2 + bh + gap;
        rExtra.set(x0 + bw + gap, y3, x0 + 2 * bw + gap, y3 + bh);

        float xw = Math.min(w * 0.8f, u * 1.0f), xrow = Math.min(u * 0.1f, (h * 0.94f - u * 0.1f - 2 * pad) / (NX + 1));
        float xh = pad + u * 0.1f + (NX + 1) * xrow + pad;
        float xx = (w - xw) / 2, xy = (h - xh) / 2;
        rXPanel.set(xx, xy, xx + xw, xy + xh);
        float yy = xy + pad + u * 0.1f;
        for (int i = 0; i < NX; i++, yy += xrow) rXRow[i].set(xx + pad, yy, xx + xw - pad, yy + xrow - pad * 0.4f);
        rXDone.set(xx + pad, yy, xx + xw - pad, yy + xrow - pad * 0.4f);
    }

    void def(int i, float x, float y) { dfx[i] = x / w; dfy[i] = y / h; }

    float cx(int i) { return fx[i] * w; }
    float cy(int i) { return fy[i] * h; }

    /** Half width and half height of a control, for the layout editor. */
    float hw(int i) {
        if (i == C_DPAD) return dpR * sc[i];
        if (i == C_A || i == C_B) return br * sc[i];
        if (i == C_R1) return r1r * sc[i];
        return smW * 0.5f * sc[i];
    }
    float hh(int i) {
        if (i <= C_R1) return hw(i);
        return smH * 0.5f * sc[i];
    }

    void loadPrefs() {
        try {
            SharedPreferences p = getContext().getSharedPreferences(PREFS, 0);
            disabled = p.getBoolean("off", false);
            opacity = Math.max(OP_MIN, Math.min(OP_MAX, p.getFloat("op", 1f)));
            vibrate = p.getBoolean("vib", true);
            for (int i = 0; i < NC; i++) {
                fx[i] = p.getFloat("x" + i, dfx[i] > 0 ? dfx[i] : -1);
                fy[i] = p.getFloat("y" + i, dfy[i]);
                sc[i] = Math.max(SC_MIN, Math.min(SC_MAX, p.getFloat("s" + i, 1f)));
                en[i] = i < C_EXTRA || p.getBoolean("e" + i, false);
            }
        } catch (Throwable t) { }
    }

    void savePrefs() {
        try {
            SharedPreferences.Editor e = getContext().getSharedPreferences(PREFS, 0).edit();
            e.putBoolean("off", disabled);
            e.apply();
        } catch (Throwable t) { }
    }

    void saveLayout() {
        try {
            SharedPreferences.Editor e = getContext().getSharedPreferences(PREFS, 0).edit();
            for (int i = 0; i < NC; i++) { e.putFloat("x" + i, fx[i]); e.putFloat("y" + i, fy[i]); e.putFloat("s" + i, sc[i]); }
            for (int i = C_EXTRA; i < NC; i++) e.putBoolean("e" + i, en[i]);
            e.putFloat("op", opacity);
            e.putBoolean("vib", vibrate);
            e.apply();
        } catch (Throwable t) { }
    }

    void toast(String s) {
        try { Toast.makeText(getContext(), s, Toast.LENGTH_LONG).show(); } catch (Throwable t) { }
    }

    // ------------------------------------------------------------------ drawing
    boolean on(int b) { return (held & (1 << b)) != 0; }

    @Override
    protected void onDraw(Canvas c) {
        if (disabled) { drawHold(c); return; }
        if (!shown) return;
        if (mode == MENU) c.drawColor(0x90000000);
        if (mode == EDIT || mode == EXTRAS) c.drawColor(0x60000000);

        line.setColor(al(0xB0FFFFFF));
        text.setColor(al(0xC0FFFFFF));
        for (int i = 0; i < NC; i++) drawControl(c, i);
        line.setColor(0xB0FFFFFF);
        text.setColor(0xC0FFFFFF);

        if (mode == PLAY) {
            box(c, rMenuBtn, "MENU", 0.6f, false);
        } else if (mode == EXTRAS) {
            drawExtras(c);
        } else if (mode == EDIT) {
            for (int i = 0; i < NC; i++) {
                if (!en[i]) continue;
                float m = u * 0.012f;
                rect.set(cx(i) - hw(i) - m, cy(i) - hh(i) - m, cx(i) + hw(i) + m, cy(i) + hh(i) + m);
                line.setColor(i == sel ? 0xFFFFE040 : 0x80FFFFFF);
                c.drawRect(rect, line);
            }
            line.setColor(0xB0FFFFFF);
            box(c, rReset, "RESET DEFAULTS", 0.7f, pendingBtn == 0);
            box(c, rCancel, "CANCEL", 0.7f, pendingBtn == 2);
            box(c, rSave, "SAVE LAYOUT", 0.7f, pendingBtn == 1);
            box(c, rVib, vibrate ? "VIBRATION: ON" : "VIBRATION: OFF", 0.6f, pendingBtn == 3);
            box(c, rExtra, "EXTRA BUTTONS", 0.7f, pendingBtn == 4);
            // opacity slider
            float rad = u * 0.025f;
            fill.setColor(0x50FFFFFF);
            c.drawRoundRect(rSlider, rad, rad, fill);
            c.drawRoundRect(rSlider, rad, rad, line);
            float tx0 = rSlider.left + rSlider.width() * 0.38f, tx1 = rSlider.right - rSlider.height() * 0.5f;
            float ty = rSlider.centerY();
            label(c, "OPACITY", (rSlider.left + tx0) / 2, ty, 0.6f);
            c.drawLine(tx0, ty, tx1, ty, line);
            fill.setColor(0xFFFFFFFF);
            c.drawCircle(tx0 + (tx1 - tx0) * (opacity - OP_MIN) / (OP_MAX - OP_MIN), ty, rSlider.height() * 0.28f, fill);
            float ts = text.getTextSize();
            text.setTextSize(ts * 0.6f);
            c.drawText("Drag a control to move it. Pinch with two fingers to resize it.", w / 2, rExtra.bottom + u * 0.06f, text);
            text.setTextSize(ts);
        } else {
            drawMenu(c);
        }
    }

    /** A colour with its transparency scaled by the opacity setting. */
    int al(int argb) {
        int a = Math.min(255, Math.round((argb >>> 24) * opacity));
        return (a << 24) | (argb & 0xFFFFFF);
    }

    void drawControl(Canvas c, int i) {
        if (!en[i]) return;
        float x = cx(i), y = cy(i), s = sc[i];
        if (i == C_DPAD) {
            float r = dpR * s;
            fill.setColor(al(0x30FFFFFF));
            c.drawCircle(x, y, r, fill);
            c.drawCircle(x, y, r, line);
            float a = r * 0.33f;
            arm(c, x, y - r * 0.62f, a, on(UP));
            arm(c, x, y + r * 0.62f, a, on(DOWN));
            arm(c, x - r * 0.62f, y, a, on(LEFT));
            arm(c, x + r * 0.62f, y, a, on(RIGHT));
        } else if (i <= C_R1) {
            float r = hw(i);
            fill.setColor(on(KEYBIT[i]) ? al(0xA0FFFFFF) : al(0x40FFFFFF));
            c.drawCircle(x, y, r, fill);
            c.drawCircle(x, y, r, line);
            label(c, LABEL[i], x, y, s * (i == C_R1 ? 0.8f : 1f));
        } else {
            float a = hw(i), b = hh(i);
            fill.setColor(KEYBIT[i] < N && on(KEYBIT[i]) ? al(0xA0FFFFFF) : al(0x40FFFFFF));
            rect.set(x - a, y - b, x + a, y + b);
            c.drawRoundRect(rect, b, b, fill);
            c.drawRoundRect(rect, b, b, line);
            label(c, LABEL[i], x, y, s * 0.6f);
        }
    }

    void label(Canvas c, String t, float x, float y, float k) {
        float ts = text.getTextSize();
        text.setTextSize(ts * k);
        c.drawText(t, x, y - (text.descent() + text.ascent()) / 2, text);
        text.setTextSize(ts);
    }

    void arm(Canvas c, float x, float y, float s, boolean p) {
        fill.setColor(p ? al(0xA0FFFFFF) : al(0x40FFFFFF));
        rect.set(x - s, y - s, x + s, y + s);
        c.drawRoundRect(rect, s * 0.3f, s * 0.3f, fill);
    }

    void box(Canvas c, RectF r, String t, float k, boolean p) {
        float rad = Math.min(r.height() / 2, u * 0.025f);
        fill.setColor(p ? 0xA0FFFFFF : 0x50FFFFFF);
        c.drawRoundRect(r, rad, rad, fill);
        c.drawRoundRect(r, rad, rad, line);
        label(c, t, r.centerX(), r.centerY(), k);
    }

    void drawMenu(Canvas c) {
        float rad = u * 0.03f;
        fill.setColor(0xE0101830);
        c.drawRoundRect(rPanel, rad, rad, fill);
        c.drawRoundRect(rPanel, rad, rad, line);
        label(c, "TOUCH CONTROLS", rPanel.centerX(), rPanel.top + u * 0.07f, 0.9f);
        box(c, rEdit, "Edit controls", 0.8f, menuDown == 0);
        // the off switch has a line of help text under its name
        fill.setColor(menuDown == 1 ? 0xA0FFFFFF : 0x50FFFFFF);
        c.drawRoundRect(rOff, u * 0.025f, u * 0.025f, fill);
        c.drawRoundRect(rOff, u * 0.025f, u * 0.025f, line);
        label(c, "Disable touch controls", rOff.centerX(), rOff.top + rOff.height() * 0.33f, 0.8f);
        label(c, "To re-enable in the future, touch the screen and hold for 5 seconds", rOff.centerX(), rOff.top + rOff.height() * 0.72f, 0.5f);
        box(c, rMore, "Saves and app options", 0.8f, menuDown == 4);
        box(c, rClose, "Close", 0.8f, menuDown == 2);
    }

    /** The list of extra buttons: each row adds one to the layout or takes it away. */
    void drawExtras(Canvas c) {
        float rad = u * 0.03f;
        fill.setColor(0xE0101830);
        c.drawRoundRect(rXPanel, rad, rad, fill);
        c.drawRoundRect(rXPanel, rad, rad, line);
        label(c, "EXTRA BUTTONS", rXPanel.centerX(), rXPanel.top + u * 0.075f, 0.9f);
        for (int i = 0; i < NX; i++) {
            RectF r = rXRow[i];
            boolean on = en[C_EXTRA + i];
            float rr = Math.min(r.height() / 2, u * 0.025f);
            fill.setColor(xDown == i ? 0xA0FFFFFF : on ? 0x70FFE040 : 0x40FFFFFF);
            c.drawRoundRect(r, rr, rr, fill);
            c.drawRoundRect(r, rr, rr, line);
            text.setTextAlign(Paint.Align.LEFT);
            label(c, EXTRA_NAME[i], r.left + u * 0.04f, r.centerY(), 0.7f);
            text.setTextAlign(Paint.Align.RIGHT);
            label(c, on ? "ON" : "OFF", r.right - u * 0.04f, r.centerY(), 0.7f);
            text.setTextAlign(Paint.Align.CENTER);
        }
        box(c, rXDone, "Done", 0.8f, xDown == NX);
    }

    /** While the controls are disabled: after a second of holding, show how long is left. */
    void drawHold(Canvas c) {
        if (!holding) return;
        long t = System.currentTimeMillis() - holdStart;
        if (t >= 1000) {
            float r = u * 0.09f;
            float p = Math.min(1f, t / (float) HOLD_MS);
            rect.set(holdX - r, holdY - r, holdX + r, holdY + r);
            fill.setColor(0x60000000);
            c.drawCircle(holdX, holdY, r, fill);
            float sw = line.getStrokeWidth();
            line.setStrokeWidth(sw * 3);
            c.drawArc(rect, -90, 360 * p, false, line);
            line.setStrokeWidth(sw);
            float ty = holdY - r - u * 0.04f;
            if (ty < u * 0.06f) ty = holdY + r + u * 0.07f;
            label(c, "Keep holding to enable touch controls", Math.max(u * 0.6f, Math.min(w - u * 0.6f, holdX)), ty, 0.6f);
        }
        postInvalidateDelayed(40);
    }

    // ------------------------------------------------------------------ touch
    /** Key bits pressed by a finger at x,y during play. */
    int hit(float x, float y) {
        int m = 0;
        for (int i = C_SELECT; i < NC; i++)
            if (en[i] && Math.abs(x - cx(i)) <= hw(i) * 1.2f && Math.abs(y - cy(i)) <= hh(i) * 2f) return 1 << KEYBIT[i];
        for (int i = C_A; i <= C_R1; i++) {
            float rr = hw(i) * 1.35f;
            if (sq(x - cx(i)) + sq(y - cy(i)) < rr * rr) m |= 1 << KEYBIT[i];
        }
        if (m != 0) return m;
        float r = dpR * sc[C_DPAD];
        float dx = x - cx(C_DPAD), dy = y - cy(C_DPAD);
        float d = (float) Math.sqrt(dx * dx + dy * dy);
        if (d < r * 0.2f || d > r * 2.2f) return 0;
        if (dx / d > 0.38f) m |= 1 << RIGHT;
        if (dx / d < -0.38f) m |= 1 << LEFT;
        if (dy / d > 0.38f) m |= 1 << DOWN;
        if (dy / d < -0.38f) m |= 1 << UP;
        return m;
    }

    static float sq(float v) { return v * v; }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int act = e.getActionMasked();
        if (disabled) { touchDisabled(e, act); return true; }
        if (!shown) {
            if (act == MotionEvent.ACTION_DOWN) { shown = true; invalidate(); }
            return true;
        }
        if (mode == MENU) { touchMenu(e, act); return true; }
        if (mode == EDIT) { touchEdit(e, act); return true; }
        if (mode == EXTRAS) { touchExtras(e, act); return true; }

        if (act == MotionEvent.ACTION_DOWN && rMenuBtn.contains(e.getX(), e.getY())) {
            release();
            mode = MENU;
            menuDown = -1;
            pause(true);
            performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            invalidate();
            return true;
        }
        int m = 0;
        if (act != MotionEvent.ACTION_UP && act != MotionEvent.ACTION_CANCEL) {
            int skip = act == MotionEvent.ACTION_POINTER_UP ? e.getActionIndex() : -1;
            for (int i = 0; i < e.getPointerCount(); i++)
                if (i != skip) m |= hit(e.getX(i), e.getY(i));
        } else {
            panelLatch = false;
        }
        if (panelLatch) m &= ~(1 << PANEL);
        set(m);
        return true;
    }

    /** Disabled: nothing happens, except that holding a finger down for 5 seconds turns the controls back on. */
    void touchDisabled(MotionEvent e, int act) {
        if (act == MotionEvent.ACTION_DOWN) {
            holding = true;
            holdStart = System.currentTimeMillis();
            holdX = e.getX(); holdY = e.getY();
            removeCallbacks(holdDone);
            postDelayed(holdDone, HOLD_MS);
            invalidate();
        } else if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
            holding = false;
            removeCallbacks(holdDone);
            invalidate();
        }
    }

    int menuItem(float x, float y) {
        if (rEdit.contains(x, y)) return 0;
        if (rOff.contains(x, y)) return 1;
        if (rMore.contains(x, y)) return 4;
        if (rClose.contains(x, y)) return 2;
        if (!rPanel.contains(x, y)) return 3;   // outside the panel: close
        return -1;
    }

    void touchMenu(MotionEvent e, int act) {
        if (act == MotionEvent.ACTION_DOWN) {
            menuDown = menuItem(e.getX(), e.getY());
        } else if (act == MotionEvent.ACTION_UP) {
            int it = menuItem(e.getX(), e.getY());
            if (it == menuDown) {
                if (it == 0) {
                    mode = EDIT; sel = -1; dragging = false; pinching = false; sliding = false; pendingBtn = -1;
                } else if (it == 1) {
                    disabled = true;
                    holding = false;
                    savePrefs();
                    mode = PLAY;
                    pause(false);
                    toast("Touch controls disabled. To re-enable, touch the screen and hold for 5 seconds.");
                } else if (it == 2 || it == 3) {
                    mode = PLAY;
                    pause(false);
                } else if (it == 4) {
                    mode = PLAY;      // the side panel pauses the game by itself
                    pause(false);
                    openPanel();
                }
            }
            menuDown = -1;
        } else if (act == MotionEvent.ACTION_CANCEL) {
            menuDown = -1;
        }
        invalidate();
    }

    int controlAt(float x, float y) {
        int best = -1;
        float bd = Float.MAX_VALUE;
        for (int i = 0; i < NC; i++) {
            if (!en[i]) continue;
            float m = u * 0.03f;
            if (Math.abs(x - cx(i)) > hw(i) + m || Math.abs(y - cy(i)) > hh(i) + m) continue;
            float d = sq(x - cx(i)) + sq(y - cy(i));
            if (d < bd) { bd = d; best = i; }
        }
        return best;
    }

    static float dist(MotionEvent e) {
        float dx = e.getX(0) - e.getX(1), dy = e.getY(0) - e.getY(1);
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    void touchEdit(MotionEvent e, int act) {
        if (act == MotionEvent.ACTION_DOWN) {
            float x = e.getX(), y = e.getY();
            pendingBtn = rReset.contains(x, y) ? 0 : rSave.contains(x, y) ? 1 : rCancel.contains(x, y) ? 2 : rVib.contains(x, y) ? 3 : rExtra.contains(x, y) ? 4 : -1;
            dragging = false; pinching = false;
            sliding = pendingBtn < 0 && rSlider.contains(x, y);
            if (sliding) slide(x);
            if (pendingBtn < 0 && !sliding) {
                int i = controlAt(x, y);
                if (i >= 0) {
                    sel = i;
                    dragging = true;
                    dragDX = cx(i) - x; dragDY = cy(i) - y;
                }
            }
        } else if (act == MotionEvent.ACTION_POINTER_DOWN) {
            if (sel >= 0 && pendingBtn < 0 && !sliding && e.getPointerCount() == 2) {
                pinching = true; dragging = false;
                pinchD0 = Math.max(1f, dist(e));
                pinchS0 = sc[sel];
            }
        } else if (act == MotionEvent.ACTION_MOVE) {
            if (sliding) {
                slide(e.getX());
            } else if (pinching && e.getPointerCount() >= 2) {
                sc[sel] = Math.max(SC_MIN, Math.min(SC_MAX, pinchS0 * dist(e) / pinchD0));
            } else if (dragging && sel >= 0) {
                fx[sel] = Math.max(0.02f, Math.min(0.98f, (e.getX() + dragDX) / w));
                fy[sel] = Math.max(0.02f, Math.min(0.98f, (e.getY() + dragDY) / h));
            }
        } else if (act == MotionEvent.ACTION_POINTER_UP) {
            pinching = false; dragging = false;   // lift all fingers before the next drag
        } else if (act == MotionEvent.ACTION_UP) {
            float x = e.getX(), y = e.getY();
            if (pendingBtn == 0 && rReset.contains(x, y)) {
                for (int i = 0; i < NC; i++) { fx[i] = dfx[i]; fy[i] = dfy[i]; sc[i] = 1f; en[i] = i < C_EXTRA; }
                opacity = 1f;
                sel = -1;
                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            } else if (pendingBtn == 1 && rSave.contains(x, y)) {
                saveLayout();
                mode = PLAY; sel = -1;
                pause(false);
                toast("Layout saved");
            } else if (pendingBtn == 2 && rCancel.contains(x, y)) {
                loadPrefs();   // back to the last saved layout
                mode = PLAY; sel = -1;
                pause(false);
            } else if (pendingBtn == 3 && rVib.contains(x, y)) {
                vibrate = !vibrate;
                if (vibrate) performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            } else if (pendingBtn == 4 && rExtra.contains(x, y)) {
                mode = EXTRAS; sel = -1; xDown = -1;
            }
            pendingBtn = -1; dragging = false; pinching = false; sliding = false;
        } else if (act == MotionEvent.ACTION_CANCEL) {
            pendingBtn = -1; dragging = false; pinching = false; sliding = false;
        }
        invalidate();
    }

    int extraItem(float x, float y) {
        for (int i = 0; i < NX; i++) if (rXRow[i].contains(x, y)) return i;
        if (rXDone.contains(x, y) || !rXPanel.contains(x, y)) return NX;   // Done, or a tap outside the list
        return -1;
    }

    /** Changes made here are kept by SAVE LAYOUT and dropped by CANCEL, like the rest of the layout. */
    void touchExtras(MotionEvent e, int act) {
        if (act == MotionEvent.ACTION_DOWN) {
            xDown = extraItem(e.getX(), e.getY());
        } else if (act == MotionEvent.ACTION_UP) {
            int it = extraItem(e.getX(), e.getY());
            if (it == xDown && it >= 0) {
                if (it == NX) mode = EDIT;
                else en[C_EXTRA + it] = !en[C_EXTRA + it];
            }
            xDown = -1;
        } else if (act == MotionEvent.ACTION_CANCEL) {
            xDown = -1;
        }
        invalidate();
    }

    void slide(float x) {
        float tx0 = rSlider.left + rSlider.width() * 0.38f, tx1 = rSlider.right - rSlider.height() * 0.5f;
        float v = Math.max(0f, Math.min(1f, (x - tx0) / Math.max(1f, tx1 - tx0)));
        opacity = OP_MIN + v * (OP_MAX - OP_MIN);
    }

    // ------------------------------------------------------------------ keys
    /** Holds a key down while the menu or the editor is open, which pauses the game. */
    void pause(boolean on) {
        if (on == pauseSent) return;
        pauseSent = on;
        try { RunnerJNILib.KeyEvent(on ? 0 : 1, PAUSE_KEYCODE, PAUSE_VK, SRC); } catch (Throwable t) { }
    }

    void release() { set(0); }

    void set(int m) {
        int ch = m ^ held;
        if (ch == 0) return;
        if ((ch & m & (1 << PANEL)) != 0) {   // the PANEL button: not a key, it opens the side panel
            panelLatch = true;
            openPanel();
        }
        boolean pressed = false;
        for (int b = 0; b < N; b++) {
            if ((ch & (1 << b)) == 0) continue;
            boolean down = (m & (1 << b)) != 0;
            pressed |= down;
            try { RunnerJNILib.KeyEvent(down ? 0 : 1, KEYCODE[b], VK[b], SRC); } catch (Throwable t) { }
        }
        held = m;
        if (pressed && vibrate) performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        invalidate();
    }
}
