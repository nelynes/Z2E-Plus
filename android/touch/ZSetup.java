package com.personal.zalia;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;

/**
 * The app's first screen. When the game data is ready it starts the game at once.
 * Otherwise it asks for the player's ZALiA 1.7.12 zip and builds the data from it.
 */
public class ZSetup extends Activity {
    static final String ITCH = "https://hoverbat.itch.io/ziiaol";
    static final int PICK = 71;
    static final long NEED = 450L << 20;

    PixelText status;
    PixelText pick, link, exit;
    LinearLayout buttons;
    PixelBar bar;
    boolean busy;
    boolean restoring;   // opened from the side panel to restore a save backup

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        byte[] patch = null;
        String want = ZData.wantVersion(this);
        try { patch = readAll(getAssets().open("z2e/patch.bin")); } catch (Exception e) { patch = null; }
        buildUi();
        setVolumeControlStream(android.media.AudioManager.STREAM_MUSIC);
        if (getIntent() != null && getIntent().getBooleanExtra(ZPanel.EXTRA_RESTORE, false)) {
            restoreUi();
            return;
        }
        if (ZData.ready(this)) {
            done();
            return;
        }
        if (ZData.zip(this).exists() && ZData.kept(this).exists() && patch != null) {
            say("Updating the game data for this version. This is only needed once and can take a few minutes.");
            work(null, patch, want);
        } else {
            say("This app needs your own copy of Zelda II Enhanced (ZALiA) version 1.7.12 for Windows.\n\n"
              + "1. Download the free zip from HoverBat's page (the button below opens it).\n"
              + "2. Come back here and choose that zip. You do not need to unzip it.\n\n"
              + "The game is then set up on this device. That takes a few minutes and is only needed once.");
        }
    }

    // Colours in the spirit of the game's own menus: black screen, white frame and text, red cursor.
    static final int C_BG = Color.BLACK, C_TEXT = Color.rgb(252, 252, 252), C_DIM = Color.rgb(116, 116, 116),
                     C_SEL = Color.rgb(252, 152, 56), C_TITLE = Color.rgb(216, 40, 0);

    GradientDrawable frame() {
        GradientDrawable g = new GradientDrawable();
        g.setColor(C_BG);
        g.setStroke(dp(3), C_TEXT);
        return g;
    }

    void buildUi() {
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        android.util.DisplayMetrics m = getResources().getDisplayMetrics();
        float shortSide = Math.min(m.widthPixels, m.heightPixels) / m.density;
        k = Math.max(0.6f, Math.min(1f, shortSide / 480f));
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(C_BG);
        int pad = dk(14);
        root.setPadding(pad, pad, pad, pad);

        // An outer and an inner white line, like the game's menu frames.
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackground(frame());
        outer.setPadding(dk(7), dk(7), dk(7), dk(7));
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(frame());
        box.setPadding(dk(22), dk(16), dk(22), dk(16));
        outer.addView(box, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));
        root.addView(outer, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));

        PixelText title = new PixelText(this, Math.max(dp(3), dk(4)), C_TITLE, true, false);
        title.setText("- Z2E PLUS -");
        box.addView(title, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        status = new PixelText(this, dp(2), C_TEXT, false, false);
        status.setPadding(0, dk(14), 0, dk(14));
        final ScrollView sc = new ScrollView(this);
        sc.addView(status, new ScrollView.LayoutParams(ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        // The text gets smaller until it fits the space above the buttons. Only if it still
        // does not fit at the smallest size does it scroll.
        sc.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                final int fh = b - t;
                if (fh > 0 && fh != status.fitH) sc.post(new Runnable() { public void run() { status.fitH = fh; status.requestLayout(); } });
            }
        });
        LinearLayout middle = new LinearLayout(this);
        middle.setOrientation(LinearLayout.HORIZONTAL);
        middle.addView(sc, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        art = new PixelArt(this);
        art.setVisibility(View.GONE);
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(m.widthPixels * 19 / 100, LinearLayout.LayoutParams.MATCH_PARENT);
        al.setMargins(dk(10), dk(6), dk(6), dk(12));
        middle.addView(art, al);
        box.addView(middle, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // The progress bar takes the place of the buttons while the game is being set up.
        bar = new PixelBar(this, dp(2));
        bar.setVisibility(View.GONE);
        box.addView(bar, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, btnH()));

        buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.CENTER);
        pick = button(buttons, "CHOOSE THE ZALIA ZIP");
        link = button(buttons, "HOVERBAT'S PAGE");
        exit = button(buttons, "EXIT");
        PixelText[] group = {pick, link, exit};
        for (PixelText g : group) g.group = group;   // the three labels share one size
        box.addView(buttons, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        setContentView(root);

        pick.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { choose(); } });
        link.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(ITCH))); }
            catch (Exception e) { say("No browser found. The address is " + ITCH); }
        } });
        exit.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { close(); } });
    }

    /** Button row height: 64 dp, never under 48 dp so it stays easy to tap. */
    int btnH() { return Math.max(dp(48), dk(64)); }

    /** A framed button, sized for a thumb. */
    PixelText button(LinearLayout bar, String text) {
        PixelText b = new PixelText(this, dp(2), C_TEXT, true, true);
        b.setText(text);
        b.setPadding(dk(8), dk(8), dk(8), dk(8));
        b.setMinimumHeight(btnH());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, btnH(), 1f);
        lp.setMargins(dk(6), 0, dk(6), 0);
        bar.addView(b, lp);
        return b;
    }

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }

    /** Frame, padding and button sizes shrink on short screens (3:2, 4:3), down to 60%. */
    float k = 1f;
    int dk(int v) { return Math.max(1, (int) (v * k * getResources().getDisplayMetrics().density + 0.5f)); }

    void say(final String s) {
        runOnUiThread(new Runnable() { public void run() { if (status != null) status.setText(s); } });
    }

    /** Swaps the buttons for the progress bar while the setup runs. */
    void working(final boolean on) {
        runOnUiThread(new Runnable() { public void run() {
            if (on) bar.set(0);
            bar.setVisibility(on ? View.VISIBLE : View.GONE);
            buttons.setVisibility(on ? View.GONE : View.VISIBLE);
        } });
    }

    void choose() {
        if (!restoring && getFilesDir().getUsableSpace() < NEED) {
            say("Not enough free space. The game needs about 450 MB on this device.");
            return;
        }
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        try {
            startActivityForResult(i, PICK);
        } catch (Exception e) {
            try {
                Intent g = new Intent(Intent.ACTION_GET_CONTENT);
                g.addCategory(Intent.CATEGORY_OPENABLE);
                g.setType("*/*");
                startActivityForResult(g, PICK);
            } catch (Exception e2) {
                say("No file picker was found on this device.");
            }
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != PICK || res != RESULT_OK || data == null || data.getData() == null || busy) return;
        if (restoring) { restore(data.getData()); return; }
        try {
            byte[] patch = readAll(getAssets().open("z2e/patch.bin"));
            work(data.getData(), patch, ZBuild.patchVersion(patch));
        } catch (Exception e) {
            say("This app is missing its patch file: " + e);
        }
    }

    /** uri null: update from the files kept on the device. */
    void work(final Uri uri, final byte[] patch, final String version) {
        busy = true;
        working(true);
        new Thread(new Runnable() { public void run() {
            final boolean fresh = uri != null && ZPadSetup.newPlayer(ZSetup.this);
            final String intro = (uri == null ? "Updating the game data for this version." : "Setting up the game.")
                + " This is only needed once and can take a few minutes. Please keep this screen open.\n\n";
            ZBuild.Log log = new ZBuild.Log() {
                String last = "";
                public void log(String s) { if (!s.equals(last)) { last = s; say(intro + s); } }
                public void progress(final int p) { runOnUiThread(new Runnable() { public void run() { bar.set(p); } }); }
            };
            try {
                ZData.verFile(ZSetup.this).delete();
                if (uri == null) {
                    ZBuild.update(ZData.zip(ZSetup.this), ZData.kept(ZSetup.this), patch, ZData.zip(ZSetup.this), ZOgg.load(), log);
                } else {
                    InputStream in = getContentResolver().openInputStream(uri);
                    try { ZBuild.build(in, patch, ZData.zip(ZSetup.this), ZData.kept(ZSetup.this), ZOgg.load(), log); }
                    finally { in.close(); }
                }
                FileOutputStream v = new FileOutputStream(ZData.verFile(ZSetup.this));
                v.write(version.getBytes("UTF-8"));
                v.close();
                if (uri != null) startMusic(ZMusic.load(ZSetup.this));
                if (fresh && ZPadSetup.present()) {
                    // Without the pictures the setup works just the same.
                    try { poses = ZSprite.load(ZData.kept(ZSetup.this)); } catch (Throwable t) { poses = null; }
                    padOffer();
                } else done();
            } catch (ZBuild.UserError e) {
                say(e.getMessage());
                busy = false;
                working(false);
            } catch (Throwable t) {
                say("Setting up the game failed:\n" + t + "\n\nPlease choose the ZALiA 1.7.12 zip again.");
                busy = false;
                working(false);
            }
        } }).start();
    }

    // ------------------------------------------------------------------ controller setup
    /**
     * After a first install on a device with a controller: the player presses the buttons they want
     * for confirm, cancel, jump and attack. It can be skipped, and Options > Controls in the game
     * changes everything later. Devices with only a touch screen never see it.
     */
    static final int PAD_OFF = -2, PAD_OFFER = -1, PAD_TRY = 4;   // 0 to 3: asking for that button
    static final String[] PAD_ASK = {
        "PRESS THE BUTTON FOR CONFIRM.\n\nIt picks things in menus.",
        "PRESS THE BUTTON FOR CANCEL.\n\nIt goes back in menus.",
        "PRESS THE BUTTON FOR JUMP.\n\nIt can be the same as confirm or cancel.",
        "PRESS THE BUTTON FOR ATTACK.\n\nIt also talks to people."};
    static final String[] PAD_NAME = {"CONFIRM", "CANCEL", "JUMP", "ATTACK"};
    int padStep = PAD_OFF;
    int padHeld;                       // a face button that is down and has done its job
    final int[] padPick = new int[4];
    int[][] poses;                     // Link, from the player's own game (see ZSprite), or null
    PixelArt art;

    void padOffer() {
        runOnUiThread(new Runnable() { public void run() {
            busy = false;
            padStep = PAD_OFFER;
            bar.setVisibility(View.GONE);
            buttons.setVisibility(View.VISIBLE);
            link.setVisibility(View.GONE);
            pick.setVisibility(View.VISIBLE);
            pick.setText("SET UP BUTTONS");
            pick.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { padMain(); } });
            exit.setText("SKIP");
            exit.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { padSkip(); } });
            padShow("");
        } });
    }

    /** Shows the current step with its picture. extra: a line under it. */
    void padShow(String extra) {
        padShow(extra, padStep == ZPadSetup.JUMP ? ZSprite.JUMP : padStep == ZPadSetup.ATTACK ? ZSprite.ATTACK : ZSprite.IDLE);
    }

    void padShow(String extra, int pose) {
        if (padStep == ZPadSetup.CONFIRM) art.button(true);
        else if (padStep == ZPadSetup.CANCEL) art.button(false);
        else if (padStep > ZPadSetup.CANCEL && poses != null) art.link(poses[pose], pose == ZSprite.JUMP);
        else art.setVisibility(View.GONE);
        String s;
        if (padStep == PAD_OFFER) {
            s = "THE GAME IS INSTALLED.\n\nThis device has a controller. Do you want to choose your buttons for confirm, cancel, jump and attack?\n\n"
              + "Press A, B, X or Y to begin, or START to skip and use the standard buttons.";
        } else if (padStep == PAD_TRY) {
            s = "ALL SET. TRY YOUR BUTTONS.\n\nPress START to finish or SELECT to start over.";
        } else {
            s = (padStep + 1) + " OF 4\n\n" + PAD_ASK[padStep];
        }
        status.setText(extra.length() > 0 ? s + "\n\n" + extra : s);
        if (padStep >= 0) {
            pick.setText(padStep == PAD_TRY ? "FINISH" : "START OVER");
            exit.setText(padStep == PAD_TRY ? "START OVER" : "SKIP");
        }
    }

    void padStart() {
        padStep = ZPadSetup.CONFIRM;
        java.util.Arrays.fill(padPick, 0);
        pick.clearFocus();
        exit.clearFocus();
        padShow("");
    }

    /** The left button: begin, start over, or finish. */
    void padMain() {
        if (padStep == PAD_TRY) padFinish(); else padStart();
    }

    /** The right button: skip, or start over on the last screen. */
    void padSkip() {
        if (padStep == PAD_TRY) { padStart(); return; }
        padEnd();
        done();
    }

    void padFinish() {
        String error = null;
        try { ZPadSetup.store(this, padPick); } catch (Throwable t) { error = "Your buttons could not be saved. Set them in the game under Options > Controls."; }
        padEnd();
        done();
        if (error != null) say("INSTALL COMPLETE.\n\n" + error + "\n\nPLEASE CLOSE THE APP AND RESTART TO PLAY.");
    }

    void padEnd() {
        padStep = PAD_OFF;
        art.setVisibility(View.GONE);
        poses = null;
        exit.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { close(); } });
    }

    /** A face button went down on one of the setup's screens. */
    void padPress(int n) {
        if (padStep == PAD_OFFER) { padStart(); return; }
        if (padStep == PAD_TRY) {
            // One button can be one of confirm and cancel, and also one of jump and attack.
            String is = "";
            int menu = -1, action = -1;
            for (int i = 0; i < padPick.length; i++) if (n == padPick[i]) {
                is += (is.length() > 0 ? " AND " : "") + PAD_NAME[i];
                if (i <= ZPadSetup.CANCEL) menu = i; else action = i;
            }
            if (is.length() > 0) {
                padShow("THAT IS " + is + ".", action == ZPadSetup.JUMP ? ZSprite.JUMP : action == ZPadSetup.ATTACK ? ZSprite.ATTACK : ZSprite.IDLE);
                if (menu >= 0) {
                    if (action >= 0 && poses != null) art.badge(menu == ZPadSetup.CONFIRM);
                    else art.button(menu == ZPadSetup.CONFIRM);
                }
                return;
            }
            padShow("THAT BUTTON IS NOT USED.");
            return;
        }
        // The pairs must differ: confirm and cancel, jump and attack.
        if (padStep == ZPadSetup.CANCEL && n == padPick[ZPadSetup.CONFIRM] || padStep == ZPadSetup.ATTACK && n == padPick[ZPadSetup.JUMP]) {
            padShow("THAT BUTTON IS ALREADY " + PAD_NAME[padStep - 1] + ". PRESS A DIFFERENT ONE.");
            return;
        }
        padPick[padStep++] = n;
        padShow(PAD_NAME[padStep - 1] + " IS SET.");
    }

    @Override
    public boolean dispatchKeyEvent(android.view.KeyEvent e) {
        int code = e.getKeyCode(), n = ZPadSetup.number(code);
        boolean down = e.getAction() == android.view.KeyEvent.ACTION_DOWN;
        if (n > 0 && (padStep != PAD_OFF || padHeld == code)) {
            // Taken here for the whole press, so Android does not also turn A into a tap and B into Back.
            if (down && e.getRepeatCount() == 0 && padStep != PAD_OFF) { padHeld = code; padPress(n); }
            else if (!down && padHeld == code) padHeld = 0;
            return true;
        }
        if (padStep != PAD_OFF) {
            if (ZTouch.isStart(e)) {
                if (down && e.getRepeatCount() == 0) {
                    if (padStep == PAD_OFFER) padSkip();
                    else if (padStep == PAD_TRY) padFinish();
                }
                return true;
            }
            if (code == android.view.KeyEvent.KEYCODE_BUTTON_SELECT && padStep == PAD_TRY) {
                if (down && e.getRepeatCount() == 0) padStart();
                return true;
            }
            if (down && e.getRepeatCount() == 0 && padStep >= 0 && android.view.KeyEvent.isGamepadButton(code)) {
                padShow("PLEASE USE ONE OF THE FOUR MAIN BUTTONS.");
                return true;
            }
        }
        return super.dispatchKeyEvent(e);
    }

    // ------------------------------------------------------------------ restore saves
    /**
     * The side panel's Restore Saves opens this screen with the game closed. It asks for a
     * backup made by Back Up Saves and puts its saves in place of the ones on the device.
     */
    void restoreUi() {
        restoring = true;
        pick.setText("CHOOSE THE BACKUP FILE");
        link.setVisibility(View.GONE);
        exit.setText("CANCEL");
        say("RESTORE SAVES\n\n"
          + "Choose a Z2E Plus save backup. Backups are named Z2E-Plus-saves-....zip and are saved in Download/" + ZSaves.FOLDER + ".\n\n"
          + "The saves on this device are replaced by the ones in the backup. Nothing changes until you choose a file.");
    }

    void restore(final Uri uri) {
        busy = true;
        buttons.setVisibility(View.INVISIBLE);
        say("Restoring...");
        new Thread(new Runnable() { public void run() {
            String msg;
            boolean ok = false;
            try {
                InputStream in = getContentResolver().openInputStream(uri);
                int n;
                try { n = ZSaves.restore(ZSetup.this, in); } finally { try { in.close(); } catch (Exception e) { } }
                msg = "RESTORE COMPLETE.\n\n" + n + (n == 1 ? " FILE" : " FILES") + " RESTORED.\n\nPLEASE CLOSE THE APP AND RESTART TO PLAY.";
                ok = true;
            } catch (ZSaves.UserError e) {
                msg = e.getMessage();
            } catch (Throwable t) {
                msg = "Restoring failed:\n" + t + "\n\nYour saves were not changed. Please choose the backup file again.";
            }
            final String m = msg;
            final boolean done = ok;
            runOnUiThread(new Runnable() { public void run() {
                busy = false;
                buttons.setVisibility(View.VISIBLE);
                if (done) {
                    pick.setVisibility(View.GONE);
                    exit.setText("CLOSE");
                }
                status.setText(m);
            } });
        } }).start();
    }

    String readVer() {
        try { return new String(readAll(new FileInputStream(ZData.verFile(this))), "UTF-8"); }
        catch (Exception e) { return null; }
    }

    static byte[] readAll(InputStream in) throws Exception {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] buf = new byte[1 << 16];
        for (int n; (n = in.read(buf)) > 0;) o.write(buf, 0, n);
        in.close();
        return o.toByteArray();
    }

    /**
     * Setup is finished. The player closes this screen and opens the app again themselves:
     * the game only starts cleanly when it is opened from the home screen. Started from here,
     * right after a setup, some of its graphics came out missing on that one run.
     */
    void done() {
        runOnUiThread(new Runnable() { public void run() {
            busy = false;
            bar.setVisibility(View.GONE);
            buttons.setVisibility(View.VISIBLE);
            pick.setVisibility(View.GONE);
            link.setVisibility(View.GONE);
            exit.setText("CLOSE INSTALLER");
            exit.setEnabled(true);
            status.setText("INSTALL COMPLETE.\n\nPLEASE CLOSE THE APP AND RESTART TO PLAY.");
        } });
    }

    void close() {
        try { finishAndRemoveTask(); } catch (Throwable t) { finish(); }
    }

    ZMusic music;                      // plays from the end of a first install until the installer closes
    boolean shown;

    void startMusic(final ZMusic m) {
        runOnUiThread(new Runnable() { public void run() {
            if (m == null) return;
            if (isFinishing() || isDestroyed()) { m.stop(); return; }
            music = m;
            if (shown) m.play();
        } });
    }

    @Override
    protected void onResume() {
        super.onResume();
        shown = true;
        if (music != null) music.play();
    }

    @Override
    protected void onPause() {
        shown = false;
        if (music != null) music.pause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (music != null) { music.stop(); music = null; }
        if (isFinishing() && !busy) Runtime.getRuntime().exit(0); // the setup process is not needed any more
    }

    @Override
    public void onBackPressed() {
        if (busy) return;
        if (padStep >= 0) { padOffer(); return; }   // back to the question
        super.onBackPressed();
    }

    /** The picture next to the text of the controller setup: a round button, or Link on a strip of ground. */
    static class PixelArt extends View {
        static final int CLEAR = 0, WHITE = 0xFFFCFCFC, GROUND = 0xFF747474, D = 24;    // D: the button's width in dots
        static final int ARROW = 0xFFFC9838, TICK = 90, TICKS = 8;      // milliseconds a step, steps a round
        static final int HOP = 14;           // how far off the ground a jump is
        static final String[] OK = {"0110.1001", "1001.1010", "1001.1100", "1001.1100", "1001.1010", "0110.1001"};
        static final String[] X = {"1100011", "1110111", "0111110", "0011100", "0111110", "1110111", "1100011"};
        final Paint paint = new Paint();
        int[] px;                            // the picture, w dots wide
        int w, h;
        int[] badge;                         // a small OK or X button next to Link, or null
        boolean jumping;                     // moving marks around Link show that he is in the air

        PixelArt(android.content.Context c) { super(c); }

        void show(int[] px, int w) {
            this.px = px; this.w = w; h = px.length / w;
            jumping = false;
            badge = null;
            setVisibility(View.VISIBLE);
            invalidate();
        }

        /** A green button that says OK, or a red one with an X. */
        void button(boolean ok) { show(face(ok), D); }

        /** The same button, small, next to Link: for a button that does both. */
        void badge(boolean ok) { badge = face(ok); invalidate(); }

        private static int[] face(boolean ok) {
            int face = ok ? 0xFF00A800 : 0xFFD82800, light = ok ? 0xFF4CDC48 : 0xFFFC7460, dark = ok ? 0xFF005800 : 0xFF7C0800;
            int[] p = new int[D * D];
            for (int y = 0; y < D; y++) for (int x = 0; x < D; x++) {
                float dx = x - (D - 1) / 2f, dy = y - (D - 1) / 2f, r = dx * dx + dy * dy;
                if (r > 12 * 12) continue;
                p[y * D + x] = r > 10.8f * 10.8f ? WHITE : r > 9.4f * 9.4f ? (dx + dy < 0 ? light : dark) : face;
            }
            String[] sign = ok ? OK : X;
            int left = (D - sign[0].length()) / 2, top = (D - sign.length) / 2;
            for (int y = 0; y < sign.length; y++) for (int x = 0; x < sign[y].length(); x++)
                if (sign[y].charAt(x) == '1') p[(top + y) * D + left + x] = WHITE;
            return p;
        }

        /** One of ZSprite's poses, cut to the part of the frame that is used. */
        void link(int[] pose, boolean jump) {
            int x0 = 20, y0 = 14 - HOP, W = 40, H = ZSprite.FEET - y0 + 2;
            int[] p = new int[W * H];
            for (int y = 0; y < ZSprite.FEET; y++) for (int x = 0; x < W; x++) {
                int c = pose[y * ZSprite.SIZE + x0 + x], ty = y - y0 - (jump ? HOP : 0);
                if (c != CLEAR && ty >= 0) p[ty * W + x] = c;
            }
            for (int i = 0; i < 2 * W; i++) if (i < W || i % 4 < 2) p[(H - 2) * W + i] = GROUND;
            show(p, W);
            jumping = jump;
        }

        @Override
        protected void onDraw(Canvas cv) {
            if (px == null) return;
            int d = Math.max(1, Math.min(getWidth() / w, getHeight() / h));
            int left = (getWidth() - w * d) / 2, top = (getHeight() - h * d) / 2;
            picture(cv, px, w, left, top, d);
            // The badge takes 16 of Link's dots: above him, or under the arrow when he jumps.
            if (badge != null) picture(cv, badge, D, left + 23 * d, top + (jumping ? 28 * d : 0), Math.max(1, d * 2 / 3));
            if (!jumping) return;
            int t = (int) (android.os.SystemClock.uptimeMillis() / TICK % TICKS), ground = h - 2;
            // An arrow that bounces upwards.
            int ay = 12 - (t < 4 ? t : TICKS - t);
            paint.setColor(ARROW);
            for (int i = 0; i < 5; i++) dots(cv, left, top, d, 33 - i, ay + i, 2 * i + 1, 1);
            dots(cv, left, top, d, 32, ay + 5, 3, 6);
            // Lines that rush down from his feet to the ground.
            paint.setColor(WHITE);
            for (int i = 0; i < 3; i++) dots(cv, left, top, d, 6 + 5 * i, ground - HOP + 2 + (t + 3 * i) % TICKS, 1, 4);
            // Dust that spreads over the ground from where he took off.
            paint.setColor(GROUND);
            if (t < 6) {
                dots(cv, left, top, d, 4 - t / 2, ground - 2 - t / 3, 2, 2);
                dots(cv, left, top, d, 17 + t / 2, ground - 2 - t / 3, 2, 2);
            }
            if (getVisibility() == VISIBLE) postInvalidateDelayed(TICK);
        }

        private void picture(Canvas cv, int[] px, int w, int left, int top, int d) {
            for (int y = 0; y < px.length / w; y++) for (int x = 0, e; x < w; x = e) {
                int c = px[y * w + x];
                for (e = x + 1; e < w && px[y * w + e] == c; e++) { }
                if (c == CLEAR) continue;
                paint.setColor(c);
                dots(cv, left, top, d, x, y, e - x, 1);
            }
        }

        private void dots(Canvas cv, int left, int top, int d, int x, int y, int w, int h) {
            cv.drawRect(left + x * d, top + y * d, left + (x + w) * d, top + (y + h) * d, paint);
        }
    }

    /**
     * Progress bar made of blocks, in the same style as the buttons, with the percentage next to it.
     * The block being worked on blinks, so the screen never looks stuck during a long track.
     */
    static class PixelBar extends View {
        static final int BLOCKS = 25, BLINK = 350; // milliseconds
        final int dot;
        final Paint paint = new Paint();
        int permille;

        PixelBar(android.content.Context c, int dot) { super(c); this.dot = Math.max(1, dot); }

        void set(int p) {
            permille = Math.max(0, Math.min(1000, p));
            setContentDescription(permille / 10 + "%");
            invalidate();
        }

        @Override
        protected void onDraw(Canvas cv) {
            String label = permille / 10 + "%";
            int room = 4 * PixelText.ADV * dot + 2 * dot;      // space for "100%"
            int h = Math.min(getHeight(), 14 * dot), top = (getHeight() - h) / 2;
            int step = Math.max(2 * dot, (getWidth() - room - 6 * dot) / BLOCKS);
            int w = step * BLOCKS + 5 * dot, left = Math.max(0, (getWidth() - room - w) / 2);
            paint.setColor(C_TEXT);
            cv.drawRect(left, top, left + w, top + dot, paint);
            cv.drawRect(left, top + h - dot, left + w, top + h, paint);
            cv.drawRect(left, top, left + dot, top + h, paint);
            cv.drawRect(left + w - dot, top, left + w, top + h, paint);
            int full = permille * BLOCKS / 1000;
            boolean lit = (android.os.SystemClock.uptimeMillis() / BLINK) % 2 == 0;
            for (int i = 0; i < BLOCKS && i <= full; i++) {
                if (i == full && !lit) break;
                paint.setColor(i == full ? C_DIM : C_SEL);
                int x = left + 3 * dot + i * step;
                cv.drawRect(x, top + 3 * dot, x + step - dot, top + h - 3 * dot, paint);
            }
            paint.setColor(C_TEXT);
            PixelText.line(cv, paint, label, left + w + 3 * dot, top + (h - 7 * dot) / 2, dot);
            if (getVisibility() == VISIBLE) postInvalidateDelayed(BLINK);
        }
    }

    /**
     * Text drawn with a small pixel font made for this screen (5x7 dots, struck twice for weight),
     * so the installer reads like the game without carrying any of the game's own art.
     * With 'button' set it draws a frame around itself and lights up while pressed or focused.
     */
    static class PixelText extends View {
        static final String GLYPHS = "A0E11111F111111B1E11111E11111EC0E11101010110ED1E11111111111EE1F10101E10101FF1F10101E101010G0E11101711110FH1111111F111111I0E04040404040EJ0702020202120CK11121418141211L1010101010101FM111B1515111111N11191513111111O0E11111111110EP1E11111E101010Q0E11111115120DR1E11111E141211S0F10100E01011ET1F040404040404U1111111111110EV11111111110A04W11111115151B11X11110A040A1111Y11110A04040404Z1F01020408101F00E11131519110E1040C040404040E20E11010204081F31E01010E01011E402060A121F020251F101E0101110E60608101E11110E71F01020408080880E11110E11110E90E11110F01020C.00000000000C0C,000000000C0408'04040800000000-0000001F000000:000C0C000C0C00!04040404040004?0E110102040004/01010204081010(02040808080402)08040202020408%191A0204080B13>08040201020408<02040810080402+0004041F040400=00001F001F0000_0000000000001F\"0A0A0000000000$040F140E051E04[0E08080808080E]0E02020202020E#0A0A1F0A1F0A0A*00150E1F0E1500@0E11171517100E;000C0C000C0408";
        static final int[][] FONT = new int[128][];
        static {
            for (int i = 0; i + 15 <= GLYPHS.length(); i += 15) {
                int[] rows = new int[7];
                for (int r = 0; r < 7; r++) rows[r] = Integer.parseInt(GLYPHS.substring(i + 1 + r * 2, i + 3 + r * 2), 16);
                FONT[GLYPHS.charAt(i)] = rows;
            }
        }
        static final int ADV = 7, LINE = 10;   // dots per character cell and per line

        String text = "";
        int color, dot;
        boolean center, button;
        int fitH;              // text: the height it should fit in (0: any)
        int useDot;            // text: the size picked for that height
        PixelText[] group;     // buttons: labels drawn at the same size
        final Paint paint = new Paint();
        java.util.ArrayList<String> lines = new java.util.ArrayList<String>();

        PixelText(android.content.Context c, int dot, int color, boolean center, boolean button) {
            super(c);
            this.dot = Math.max(1, dot); this.color = color; this.center = center; this.button = button;
            if (button) { setClickable(true); setFocusable(true); }
        }

        void setText(String s) {
            text = s == null ? "" : s.toUpperCase(java.util.Locale.US);
            requestLayout();
            invalidate();
        }

        void wrap(int width, int dot) {
            lines.clear();
            int max = Math.max(4, width / (ADV * dot));
            for (String para : text.split("\n", -1)) {
                String line = "";
                for (String word : para.split(" ")) {
                    while (word.length() > max) {           // a word longer than a line is cut
                        if (line.length() > 0) { lines.add(line); line = ""; }
                        lines.add(word.substring(0, max));
                        word = word.substring(max);
                    }
                    if (line.length() == 0) line = word;
                    else if (line.length() + 1 + word.length() <= max) line += " " + word;
                    else { lines.add(line); line = word; }
                }
                lines.add(line);
            }
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            int padW = getPaddingLeft() + getPaddingRight(), padH = getPaddingTop() + getPaddingBottom();
            int mode = MeasureSpec.getMode(wSpec), avail = MeasureSpec.getSize(wSpec);
            int natural = 0;
            for (String p : text.split("\n", -1)) natural = Math.max(natural, p.length() * ADV * dot);
            int w = mode == MeasureSpec.EXACTLY ? avail : mode == MeasureSpec.AT_MOST ? Math.min(avail, natural + padW) : natural + padW;
            useDot = dot;
            if (!button && fitH > 0) {
                int min = Math.max(1, Math.round(dot * 0.6f));
                for (; useDot > min; useDot--) {
                    wrap(Math.max(1, w - padW), useDot);
                    if (lines.size() * LINE * useDot + padH <= fitH) break;
                }
            }
            wrap(Math.max(1, w - padW), useDot);
            int h = lines.size() * LINE * useDot + padH;
            if (MeasureSpec.getMode(hSpec) == MeasureSpec.EXACTLY) h = MeasureSpec.getSize(hSpec);
            setMeasuredDimension(w, h);
        }

        @Override
        protected void drawableStateChanged() {
            super.drawableStateChanged();
            invalidate();
        }

        @Override
        protected void onDraw(Canvas cv) {
            int col = color;
            if (button) col = !isEnabled() ? C_DIM : (isPressed() || isFocused()) ? C_SEL : color;
            paint.setColor(col);
            int w = getWidth(), h = getHeight();
            if (button) {
                int t = dot;                                // frame: an outer line, a gap, an inner line
                for (int k = 0; k < 2; k++) {
                    int o = k * 2 * t;
                    cv.drawRect(o, o, w - o, o + t, paint);
                    cv.drawRect(o, h - o - t, w - o, h - o, paint);
                    cv.drawRect(o, o, o + t, h - o, paint);
                    cv.drawRect(w - o - t, o, w - o, h - o, paint);
                }
            }
            int inner = w - getPaddingLeft() - getPaddingRight();
            int dot = button ? labelDot() : useDot > 0 ? useDot : this.dot;
            wrap(inner, dot);
            int textH = lines.size() * LINE * dot;
            int y = button ? (h - textH) / 2 + dot : getPaddingTop();
            for (String line : lines) {
                int x = getPaddingLeft();
                if (center) x += Math.max(0, (inner - line.length() * ADV * dot) / 2);
                line(cv, paint, line, x, y, dot);
                y += LINE * dot;
            }
        }

        /** The largest size at which this button's label sits inside its frame. */
        int fitDot() {
            int inner = getWidth() - getPaddingLeft() - getPaddingRight();
            int room = getHeight() - getPaddingTop() - getPaddingBottom();
            int d = dot;
            for (; d > 1; d--) {
                wrap(inner, d);
                int widest = 0;
                for (String l : lines) widest = Math.max(widest, l.length() * ADV * d);
                if (widest <= inner && lines.size() * LINE * d <= room) break;
            }
            return d;
        }

        /** Buttons in a group use the smallest of their sizes, so the row looks even. */
        int labelDot() {
            int d = fitDot();
            if (group != null)
                for (PixelText g : group)
                    if (g != this && g.getVisibility() == VISIBLE && g.getWidth() > 0) d = Math.min(d, g.fitDot());
            return d;
        }

        static void line(Canvas cv, Paint paint, String line, int x, int y, int dot) {
            for (int i = 0; i < line.length(); i++, x += ADV * dot) {
                char ch = line.charAt(i);
                int[] rows = ch < 128 ? FONT[ch] : null;
                if (rows == null) continue;
                for (int r = 0; r < 7; r++) {
                    int bits = rows[r];
                    for (int c = 0; c < 5; c++) {
                        if ((bits & (16 >> c)) == 0) continue;
                        cv.drawRect(x + c * dot, y + r * dot, x + (c + 2) * dot, y + (r + 1) * dot, paint);
                    }
                }
            }
        }
    }
}
