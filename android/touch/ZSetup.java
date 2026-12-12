package com.personal.zalia;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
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

    TextView status;
    TextView pick, link, exit;
    boolean busy;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        byte[] patch = null;
        String want = ZData.wantVersion(this);
        try { patch = readAll(getAssets().open("z2e/patch.bin")); } catch (Exception e) { patch = null; }
        buildUi();
        if (ZData.ready(this)) {
            done();
            return;
        }
        if (ZData.zip(this).exists() && ZData.kept(this).exists() && patch != null) {
            say("Updating the game data for this version. This takes a minute, once.");
            work(null, patch, want);
        } else {
            say("This app needs your own copy of Zelda II Enhanced (ZALiA) version 1.7.12 for Windows.\n\n"
              + "1. Download the free zip from HoverBat's page (the button below opens it).\n"
              + "2. Come back here and choose that zip. You do not need to unzip it.\n\n"
              + "The game is then set up on this device. That takes about a minute and is only needed once.");
        }
    }

    // Colours in the spirit of the game's own menus: black screen, white frame and text, red cursor.
    static final int C_BG = Color.BLACK, C_TEXT = Color.rgb(252, 252, 252), C_DIM = Color.rgb(116, 116, 116),
                     C_SEL = Color.rgb(252, 152, 56), C_TITLE = Color.rgb(216, 40, 0);

    void retro(TextView t, int sp, int color) {
        t.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setPaintFlags(t.getPaintFlags() & ~Paint.ANTI_ALIAS_FLAG);
        t.setLineSpacing(dp(4), 1f);
    }

    GradientDrawable frame() {
        GradientDrawable g = new GradientDrawable();
        g.setColor(C_BG);
        g.setStroke(dp(3), C_TEXT);
        return g;
    }

    void buildUi() {
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(C_BG);
        int pad = dp(14);
        root.setPadding(pad, pad, pad, pad);

        // An outer and an inner white line, like the game's menu frames.
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackground(frame());
        outer.setPadding(dp(7), dp(7), dp(7), dp(7));
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(frame());
        box.setPadding(dp(22), dp(14), dp(22), dp(14));
        outer.addView(box, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));
        root.addView(outer, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));

        TextView title = new TextView(this);
        title.setText("- Z2E PLUS -");
        retro(title, 24, C_TITLE);
        title.setGravity(Gravity.CENTER);
        box.addView(title);

        status = new TextView(this);
        retro(status, 14, C_TEXT);
        status.setPadding(0, dp(12), 0, dp(12));
        ScrollView sc = new ScrollView(this);
        sc.addView(status);
        box.addView(sc, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.VERTICAL);
        pick = button(bar, "CHOOSE THE ZALIA ZIP");
        link = button(bar, "OPEN HOVERBAT'S PAGE");
        exit = button(bar, "EXIT");
        box.addView(bar);
        setContentView(root);

        pick.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { choose(); } });
        link.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(ITCH))); }
            catch (Exception e) { say("No browser found. The address is " + ITCH); }
        } });
        exit.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { close(); } });
        pick.requestFocus();
    }

    /** A menu row: plain text, with the game's style of cursor in front of the row that has the focus. */
    TextView button(LinearLayout bar, String text) {
        final TextView b = new TextView(this);
        b.setTag(text);
        retro(b, 17, C_TEXT);
        b.setFocusable(true);
        b.setFocusableInTouchMode(false);
        b.setClickable(true);
        b.setPadding(dp(8), dp(7), dp(8), dp(7));
        b.setOnFocusChangeListener(new View.OnFocusChangeListener() { public void onFocusChange(View v, boolean f) { paint(b); } });
        bar.addView(b, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        paint(b);
        return b;
    }

    void paint(TextView b) {
        boolean f = b.isFocused() && b.isEnabled();
        b.setText((f ? "> " : "  ") + b.getTag());
        b.setTextColor(!b.isEnabled() ? C_DIM : f ? C_SEL : C_TEXT);
    }

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }

    void say(final String s) {
        runOnUiThread(new Runnable() { public void run() { if (status != null) status.setText(s.toUpperCase(java.util.Locale.US)); } });
    }

    void enable(final boolean on) {
        runOnUiThread(new Runnable() { public void run() {
            pick.setEnabled(on); link.setEnabled(on);
            pick.setFocusable(on); link.setFocusable(on);
            if (on) pick.requestFocus(); else exit.requestFocus();
            paint(pick); paint(link); paint(exit);
        } });
    }

    void choose() {
        if (getFilesDir().getUsableSpace() < NEED) {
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
        enable(false);
        new Thread(new Runnable() { public void run() {
            final StringBuilder lines = new StringBuilder();
            ZBuild.Log log = new ZBuild.Log() { public void log(String s) { lines.append(s).append('\n'); say(lines.toString()); } };
            try {
                ZData.verFile(ZSetup.this).delete();
                if (uri == null) {
                    ZBuild.update(ZData.zip(ZSetup.this), ZData.kept(ZSetup.this), patch, ZData.zip(ZSetup.this), log);
                } else {
                    InputStream in = getContentResolver().openInputStream(uri);
                    try { ZBuild.build(in, patch, ZData.zip(ZSetup.this), ZData.kept(ZSetup.this), log); }
                    finally { in.close(); }
                }
                FileOutputStream v = new FileOutputStream(ZData.verFile(ZSetup.this));
                v.write(version.getBytes("UTF-8"));
                v.close();
                done();
            } catch (ZBuild.UserError e) {
                say(e.getMessage());
                busy = false;
                enable(true);
            } catch (Throwable t) {
                say("Setting up the game failed:\n" + t + "\n\nPlease choose the ZALiA 1.7.12 zip again.");
                busy = false;
                enable(true);
            }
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
            pick.setVisibility(View.GONE);
            link.setVisibility(View.GONE);
            exit.setTag("CLOSE INSTALLER");
            exit.setEnabled(true);
            exit.requestFocus();
            paint(exit);
            status.setText("INSTALL COMPLETE.\n\nPLEASE CLOSE THE APP AND RESTART TO PLAY.");
        } });
    }

    void close() {
        try { finishAndRemoveTask(); } catch (Throwable t) { finish(); }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (isFinishing() && !busy) Runtime.getRuntime().exit(0); // the setup process is not needed any more
    }

    @Override
    public void onBackPressed() {
        if (!busy) super.onBackPressed();
    }
}
