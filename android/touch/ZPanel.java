package com.personal.zalia;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Handler;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import java.util.ArrayList;

/**
 * The side panel: the home of everything that belongs to the Android app more than to the game.
 * The Back button slides it in from the right. It works with a controller (up, down, A, and B or
 * Back to close) and by touch (tap an item, tap outside to close).
 *
 * The panel is a window of its own, so the game loses focus while it is open: the runner pauses
 * by itself and no button press reaches the game.
 */
public class ZPanel extends Dialog {
    /** Extra on the intent that opens ZSetup as the restore screen. */
    static final String EXTRA_RESTORE = "z2e_restore";

    static final int MAIN = 0, CONFIRM_RESTORE = 1;
    static final int BACKUP = 0, RESTORE = 1, EXIT = 2, DO_RESTORE = 3, CANCEL = 4, RUMBLE = 5, DOWNLOAD = 6, CHECK = 7, FILTER = 8;
    static final int OPTIONS = 0, ABOUT = 1;
    static final String[] TAB = {"OPTIONS", "ABOUT"};
    static final int SLIDE_MS = 180;

    /** Exit icon, 11 by 11 dots: a doorway with an arrow walking out of it. */
    static final String[] ICON_EXIT = {
        "#######....",
        "#.....#....",
        "#.....#.#..",
        "#.......##.",
        "#...######.",
        "#...#######",
        "#...######.",
        "#.......##.",
        "#.....#.#..",
        "#.....#....",
        "#######....",
    };

    static ZPanel open;

    final Activity act;
    final PanelView view;
    final Handler ui = new Handler();
    int page = MAIN;
    int tab = OPTIONS;           // the tabs of the main page
    int versionTaps;             // see tapVersion()
    int sel = 0;
    boolean busy, closing;
    String note = "";
    float shownPart;             // 0 hidden, 1 fully slid in
    int axisDir;                 // last direction read from a stick or hat
    final int[] menuKeys;        // confirm and cancel, see ZPadSetup

    /** Opens the panel, or closes it when it is open. */
    public static void toggle(final Activity a) {
        if (a == null) return;
        a.runOnUiThread(new Runnable() {
            public void run() {
                try {
                    if (open != null) { open.slideOut(); return; }
                    if (a.isFinishing()) return;
                    open = new ZPanel(a);
                    open.start();
                } catch (Throwable t) { open = null; }
            }
        });
    }

    static boolean isOpen() { return open != null; }

    ZPanel(Activity a) {
        super(a, android.R.style.Theme_Translucent_NoTitleBar_Fullscreen);
        act = a;
        menuKeys = ZPadSetup.menuKeys(a);
        view = new PanelView(a);
        setContentView(view);
        setCancelable(false);    // Back and B are handled here, so that closing can slide
    }

    void start() {
        Window w = getWindow();
        w.setBackgroundDrawable(new ColorDrawable(0));
        w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        w.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                 | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams lp = w.getAttributes();
            lp.layoutInDisplayCutoutMode = 1;   // short edges: the same as the game's window
            w.setAttributes(lp);
        }
        // Shown unfocusable first: a new focusable window would bring the system bars back.
        w.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
        int vis = 0;
        try { vis = act.getWindow().getDecorView().getSystemUiVisibility(); } catch (Throwable t) { }
        w.getDecorView().setSystemUiVisibility(vis);
        show();
        w.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
        view.setFocusableInTouchMode(true);
        view.requestFocus();
        slide(1f, null);
    }

    void slide(float to, final Runnable after) {
        ValueAnimator va = ValueAnimator.ofFloat(shownPart, to);
        va.setDuration(SLIDE_MS);
        va.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator a) {
                shownPart = (Float) a.getAnimatedValue();
                view.invalidate();
            }
        });
        va.start();
        if (after != null) ui.postDelayed(after, SLIDE_MS + 30);
    }

    void slideOut() {
        if (closing || busy) return;
        closing = true;
        slide(0f, new Runnable() { public void run() { shut(); } });
    }

    void shut() {
        if (open == this) open = null;
        try { dismiss(); } catch (Throwable t) { }
    }

    // ------------------------------------------------------------------ items
    int[] items() {
        if (page != MAIN) return new int[] {DO_RESTORE, CANCEL};
        if (tab == ABOUT)
            return ZUpdate.state == ZUpdate.AVAILABLE ? new int[] {DOWNLOAD, EXIT} : new int[] {CHECK, EXIT};
        return ZRumble.available(act) ? new int[] {BACKUP, RESTORE, RUMBLE, FILTER, EXIT} : new int[] {BACKUP, RESTORE, FILTER, EXIT};
    }

    String label(int item) {
        switch (item) {
            case RUMBLE:     return "RUMBLE: " + ZRumble.NAME[ZRumble.level(act)];
            case FILTER:     return "FILTER: " + (ZFilter.broken ? "N/A" : ZFilter.NAME[ZFilter.mode(act)]);
            case BACKUP:     return "BACK UP SAVES";
            case RESTORE:    return "RESTORE SAVES";
            case EXIT:       return "EXIT Z2E PLUS";
            case DOWNLOAD:   return "DOWNLOAD UPDATE";
            case CHECK:      return "CHECK FOR UPDATES";
            case DO_RESTORE: return "RESTORE";
            default:         return "CANCEL";
        }
    }

    void go(int to) {
        page = to;
        sel = to == CONFIRM_RESTORE ? 1 : 0;   // Cancel is the safe choice
        view.invalidate();
    }

    void activate(int item) {
        if (busy || closing) return;
        if (item == BACKUP) backup();
        else if (item == RESTORE) {
            note = "";
            go(CONFIRM_RESTORE);
        }
        else if (item == CANCEL) go(MAIN);
        else if (item == DO_RESTORE) restore();
        else if (item == EXIT) exit();
        else if (item == CHECK) {
            note = "";
            ZUpdate.check(act, false);
            view.invalidate();
        }
        else if (item == DOWNLOAD) {
            note = ZUpdate.download(act) ? "Opening your browser. Open the file when it is downloaded to install it. Your saves are kept."
                                         : "No browser could be opened. Get the update from github.com/nelynes/Z2E-Plus";
            view.invalidate();
        }
        else if (item == FILTER) {
            if (!ZFilter.broken) ZFilter.setMode(act, (ZFilter.mode(act) + 1) % ZFilter.NAME.length);
            if (ZFilter.broken) { note = "The screen filter stopped: " + ZFilter.why + "\nIt is off until the app is restarted."; view.invalidate(); return; }
            note = ZFilter.mode(act) == ZFilter.OFF ? ""
                 : ZFilter.hidden ? "Filters are switched off right now. Press the hotkey + A to see it."
                 : "Hotkey + A switches it off and on.";
            view.invalidate();
        }
        else if (item == RUMBLE) {
            ZRumble.setLevel(act, (ZRumble.level(act) + 1) % 3);
            view.invalidate();
        }
    }

    void backup() {
        busy = true;
        note = "Backing up...";
        view.invalidate();
        final Context c = act.getApplicationContext();
        new Thread(new Runnable() {
            public void run() {
                String msg;
                try {
                    msg = ZSaves.backup(c);
                } catch (ZSaves.UserError e) {
                    msg = e.getMessage();
                } catch (Throwable t) {
                    msg = "The backup could not be saved:\n" + t;
                }
                final String m = msg;
                ui.post(new Runnable() {
                    public void run() {
                        busy = false;
                        note = m;
                        view.invalidate();
                    }
                });
            }
        }).start();
    }

    /**
     * Restore happens on the setup screen, in its own process, with the game closed:
     * the game reads its saves when it starts and would write its own over the restored ones.
     */
    void restore() {
        try {
            Intent i = new Intent(act, ZSetup.class);
            i.putExtra(EXTRA_RESTORE, true);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            act.startActivity(i);
        } catch (Throwable t) {
            note = "The restore screen could not be opened.";
            go(MAIN);
            return;
        }
        Runtime.getRuntime().exit(0);
    }

    void exit() {
        closing = true;
        try { dismiss(); } catch (Throwable t) { }
        try { act.finishAndRemoveTask(); } catch (Throwable t) { }
        ui.postDelayed(new Runnable() { public void run() { System.exit(0); } }, 400);
    }

    // ------------------------------------------------------------------ controller
    void move(int d) {
        if (busy || closing) return;
        int n = items().length;
        sel = (sel + d + n) % n;
        view.invalidate();
    }

    void setTab(int to) {
        if (busy || closing || page != MAIN) return;
        to = (to + TAB.length) % TAB.length;
        if (to == tab) return;
        tab = to;
        sel = 0;
        note = "";
        view.invalidate();
    }

    /**
     * Test aid: five taps on the version line of the About tab make the update check behave as if
     * version 0.0.0 was installed, until the app is closed. That shows the update notice and the
     * Download button on a build that is newer than every release.
     */
    void tapVersion() {
        if (++versionTaps < 5 || ZUpdate.pretendOld) return;
        ZUpdate.pretendOld = true;
        note = "Test: checking as if an old version was installed.";
        ZUpdate.check(act, false);
        view.invalidate();
    }

    /** The text of the About tab. Its first line is the one tapVersion() listens on. */
    String about() {
        String s = "Version " + ZUpdate.installed(act) + " build " + ZUpdate.build(act) + "\n"
                 + "Patch " + ZData.wantVersion(act) + "\n\n"
                 + "For Zelda II Enhanced 1.7.12 by HoverBat";
        String st = ZUpdate.status();
        return st.length() > 0 ? s + "\n\n" + st : s;
    }

    void back() {
        if (page != MAIN) go(MAIN); else slideOut();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        int k = e.getKeyCode();
        if (k == KeyEvent.KEYCODE_VOLUME_UP || k == KeyEvent.KEYCODE_VOLUME_DOWN || k == KeyEvent.KEYCODE_VOLUME_MUTE)
            return super.dispatchKeyEvent(e);
        boolean down = e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0;
        boolean up = e.getAction() == KeyEvent.ACTION_UP && !e.isCanceled();
        // The confirm and cancel buttons picked for the game's menus work here too.
        int n = ZPadSetup.number(k);
        if (n > 0) k = k == menuKeys[0] ? KeyEvent.KEYCODE_BUTTON_A : k == menuKeys[1] ? KeyEvent.KEYCODE_BUTTON_B : KeyEvent.KEYCODE_BUTTON_X;
        switch (k) {
            case KeyEvent.KEYCODE_DPAD_UP:    if (down) move(-1); break;
            case KeyEvent.KEYCODE_DPAD_DOWN:  if (down) move(1); break;
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_BUTTON_L1:  if (down) setTab(tab - 1); break;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
            case KeyEvent.KEYCODE_BUTTON_R1:  if (down) setTab(tab + 1); break;
            case KeyEvent.KEYCODE_BUTTON_A:
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
                if (up) activate(items()[sel]);
                break;
            case KeyEvent.KEYCODE_BACK:
            case KeyEvent.KEYCODE_BUTTON_B:
            case KeyEvent.KEYCODE_ESCAPE:
                if (up) back();
                break;
        }
        return true;
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent e) {
        if ((e.getSource() & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK && e.getAction() == MotionEvent.ACTION_MOVE) {
            float y = e.getAxisValue(MotionEvent.AXIS_HAT_Y);
            if (Math.abs(y) < 0.5f) y = e.getAxisValue(MotionEvent.AXIS_Y);
            int dir = y > 0.6f ? 1 : y < -0.6f ? -1 : 0;
            float x = e.getAxisValue(MotionEvent.AXIS_HAT_X);
            if (Math.abs(x) < 0.5f) x = e.getAxisValue(MotionEvent.AXIS_X);
            if (dir == 0) dir = x > 0.6f ? 2 : x < -0.6f ? -2 : 0;
            if (dir != axisDir) {
                axisDir = dir;
                if (dir == 1 || dir == -1) move(dir);
                else if (dir != 0) setTab(tab + dir / 2);
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ view
    /** Draws the whole panel with the installer's pixel font, in the installer's colours. */
    class PanelView extends View {
        final Paint p = new Paint();
        int dot = 1, pw, left, w, h;
        final ArrayList<int[]> boxes = new ArrayList<int[]>();   // item, top, bottom
        int pressed = -1;
        int tabTop, tabBottom, aboutTop, aboutBottom;            // touch areas: the tab row, and the version line

        PanelView(Context c) { super(c); }

        ArrayList<String> wrap(String text, int chars) {
            ArrayList<String> lines = new ArrayList<String>();
            for (String para : text.toUpperCase(java.util.Locale.US).split("\n", -1)) {
                String line = "";
                for (String word : para.split(" ")) {
                    while (word.length() > chars) {
                        if (line.length() > 0) { lines.add(line); line = ""; }
                        lines.add(word.substring(0, chars));
                        word = word.substring(chars);
                    }
                    if (line.length() == 0) line = word;
                    else if (line.length() + 1 + word.length() <= chars) line += " " + word;
                    else { lines.add(line); line = word; }
                }
                lines.add(line);
            }
            return lines;
        }

        void text(Canvas cv, String s, int x, int y, int d, int color) {
            p.setColor(color);
            ZSetup.PixelText.line(cv, p, s, x, y, d);
        }

        void centred(Canvas cv, String s, int cx, int y, int d, int color) {
            text(cv, s, cx - s.length() * ZSetup.PixelText.ADV * d / 2, y, d, color);
        }

        void icon(Canvas cv, String[] rows, int x, int y, int d, int color) {
            p.setColor(color);
            for (int r = 0; r < rows.length; r++)
                for (int c = 0; c < rows[r].length(); c++)
                    if (rows[r].charAt(c) == '#') cv.drawRect(x + c * d, y + r * d, x + (c + 1) * d, y + (r + 1) * d, p);
        }

        /** Two white lines with a gap, like the game's menu frames. */
        void frame(Canvas cv, int l, int t, int r, int b, int color) {
            p.setColor(color);
            for (int k = 0; k < 2; k++) {
                int o = k * 2 * dot;
                cv.drawRect(l + o, t + o, r - o, t + o + dot, p);
                cv.drawRect(l + o, b - o - dot, r - o, b - o, p);
                cv.drawRect(l + o, t + o, l + o + dot, b - o, p);
                cv.drawRect(r - o - dot, t + o, r - o, b - o, p);
            }
        }

        @Override
        protected void onDraw(Canvas cv) {
            w = getWidth(); h = getHeight();
            if (w <= 0 || h <= 0) return;
            // A dot is about one game pixel. The panel is 180 dots wide and wants 150 dots of height.
            dot = Math.max(1, Math.min(Math.round(h / 270f), Math.min(h / 150, (int) (w * 0.9f) / 180)));
            pw = Math.min(w, 180 * dot);
            left = w - Math.round(pw * shownPart);
            cv.drawColor(((int) (0x90 * shownPart)) << 24);

            p.setColor(ZSetup.C_BG);
            cv.drawRect(left, 0, left + pw, h, p);
            frame(cv, left + 2 * dot, 2 * dot, left + pw - 2 * dot, h - 2 * dot, ZSetup.C_TEXT);

            int pad = 12 * dot, x0 = left + pad, x1 = left + pw - pad, cx = left + pw / 2;
            int chars = (x1 - x0) / (ZSetup.PixelText.ADV * dot);
            int y = 12 * dot;
            centred(cv, "Z2E PLUS", cx, y, dot * 2, ZSetup.C_TITLE);
            y += 26 * dot;

            tabTop = tabBottom = aboutTop = aboutBottom = -1;
            if (page == MAIN) {
                // The tabs: the open one is orange with a line under it. A red ! marks a waiting update.
                tabTop = y - 5 * dot;
                int half = (x1 - x0) / 2;
                for (int i = 0; i < TAB.length; i++) {
                    int tcx = x0 + half * i + half / 2;
                    String s = TAB[i];
                    int color = i == tab ? ZSetup.C_SEL : ZSetup.C_DIM;
                    centred(cv, s, tcx, y, dot, color);
                    int tw = s.length() * ZSetup.PixelText.ADV * dot;
                    if (i == ABOUT && ZUpdate.state == ZUpdate.AVAILABLE)
                        text(cv, "!", tcx + tw / 2 + 2 * dot, y, dot, ZSetup.C_TITLE);
                    if (i == tab) {
                        p.setColor(color);
                        cv.drawRect(tcx - tw / 2, y + 9 * dot, tcx + tw / 2 - dot, y + 10 * dot, p);
                    }
                }
                y += 18 * dot;
                tabBottom = y - 4 * dot;
            }

            int[] it = items();
            boolean tight = h / dot < 262;          // a dot is a whole number of pixels, so some screens have fewer than 270 of them
            int bh = (tight ? 18 : 22) * dot, gap = (tight ? 4 : 6) * dot;
            boxes.clear();
            if (page == CONFIRM_RESTORE) {
                String msg = "Restoring closes the game and replaces the saves on this device with the ones in a backup file.\n\n"
                           + "Progress since your last save is lost.";
                for (String line : wrap(msg, chars)) {
                    text(cv, line, x0, y, dot, ZSetup.C_TEXT);
                    y += ZSetup.PixelText.LINE * dot;
                }
                y += gap;
            }
            if (page == MAIN && tab == ABOUT) {
                aboutTop = y - 2 * dot;
                aboutBottom = y + ZSetup.PixelText.LINE * dot;
                for (String line : wrap(about(), chars)) {
                    text(cv, line, x0, y, dot, ZSetup.C_TEXT);
                    y += ZSetup.PixelText.LINE * dot;
                }
                y += gap;
            }
            int bottomTop = h - 14 * dot - bh;      // the last main item sits at the very bottom
            for (int i = 0; i < it.length; i++) {
                int top = (page == MAIN && it[i] == EXIT) ? bottomTop : y;
                boolean on = (i == sel || i == pressed) && !busy;
                int color = busy ? ZSetup.C_DIM : on ? ZSetup.C_SEL : ZSetup.C_TEXT;
                frame(cv, x0, top, x1, top + bh, color);
                String s = label(it[i]);
                int d = dot;
                while (d > 1 && s.length() * ZSetup.PixelText.ADV * d > x1 - x0 - 30 * dot) d--;   // room for the arrow
                if (it[i] == EXIT) {
                    // icon, a gap, then the label, centred together
                    int iw = ICON_EXIT[0].length() * d, ih = ICON_EXIT.length * d, igap = 5 * d;
                    int sx = cx - (iw + igap + s.length() * ZSetup.PixelText.ADV * d) / 2;
                    icon(cv, ICON_EXIT, sx, top + (bh - ih) / 2, d, ZSetup.C_TITLE);   // always red
                    text(cv, s, sx + iw + igap, top + (bh - 7 * d) / 2, d, color);
                } else {
                    centred(cv, s, cx, top + (bh - 7 * d) / 2, d, color);
                }
                if (i == sel && !busy) text(cv, ">", x0 + 6 * dot, top + (bh - 7 * dot) / 2, dot, ZSetup.C_TITLE);
                boxes.add(new int[] {i, top, top + bh});
                if (top == y) y += bh + gap;
            }
            if (page == MAIN && note.length() > 0) {
                // in smaller letters where it would not fit above the last button
                int nd = dot, room = bottomTop - gap - y;
                ArrayList<String> lines = wrap(note, chars);
                while (nd > (dot + 1) / 2 && (lines.size() * ZSetup.PixelText.LINE - 2) * nd > room) {
                    nd--;
                    lines = wrap(note, (x1 - x0) / (ZSetup.PixelText.ADV * nd));
                }
                for (String line : lines) {
                    if (y + 8 * nd > bottomTop - gap) break;
                    text(cv, line, x0, y, nd, ZSetup.C_DIM);
                    y += ZSetup.PixelText.LINE * nd;
                }
            }
        }

        int itemAt(float x, float y) {
            if (x < left + 12 * dot || x > left + pw - 12 * dot) return -1;
            for (int[] b : boxes) if (y >= b[1] && y <= b[2]) return b[0];
            return -1;
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            int a = e.getActionMasked();
            float x = e.getX(), y = e.getY();
            if (a == MotionEvent.ACTION_DOWN) {
                pressed = itemAt(x, y);
                if (pressed < 0 && x < left) pressed = -2;      // outside the panel
                if (pressed == -1 && x >= left && y >= tabTop && y <= tabBottom) pressed = -3;       // a tab
                if (pressed == -1 && x >= left && y >= aboutTop && y <= aboutBottom) pressed = -4;   // the version line
                if (pressed >= 0 && !busy) sel = pressed;
            } else if (a == MotionEvent.ACTION_UP) {
                int was = pressed;
                pressed = -1;
                if (was == -2 && x < left) back();
                else if (was == -3 && y >= tabTop && y <= tabBottom) setTab(x < left + pw / 2 ? OPTIONS : ABOUT);
                else if (was == -4 && y >= aboutTop && y <= aboutBottom) tapVersion();
                else if (was >= 0 && itemAt(x, y) == was && was < items().length) activate(items()[was]);
            } else if (a == MotionEvent.ACTION_CANCEL) {
                pressed = -1;
            }
            invalidate();
            return true;
        }
    }
}
