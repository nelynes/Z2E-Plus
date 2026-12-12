package com.personal.zalia;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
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
    Button pick, link, exit;
    boolean busy;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        byte[] patch = null;
        String want = "";
        boolean dev = ZData.inApk(this);
        if (!dev) {
            try {
                patch = readAll(getAssets().open("z2e/patch.bin"));
                want = ZBuild.patchVersion(patch);
            } catch (Exception e) {
                want = "?";
            }
        }
        if (dev || (ZData.zip(this).exists() && want.equals(readVer()))) {
            startGame();
            return;
        }
        buildUi();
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

    void buildUi() {
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(12, 16, 40));
        int pad = dp(24);
        root.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText("Z2E Plus");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        root.addView(title);

        status = new TextView(this);
        status.setTextColor(Color.rgb(210, 220, 255));
        status.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        status.setPadding(0, dp(12), 0, dp(12));
        ScrollView sc = new ScrollView(this);
        sc.addView(status);
        root.addView(sc, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER);
        pick = button(bar, "Choose the ZALiA zip");
        link = button(bar, "Open HoverBat's page");
        exit = button(bar, "Exit");
        root.addView(bar);
        setContentView(root);

        pick.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { choose(); } });
        link.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(ITCH))); }
            catch (Exception e) { say("No browser found. The address is " + ITCH); }
        } });
        exit.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { finish(); } });
        pick.requestFocus();
    }

    Button button(LinearLayout bar, String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setFocusable(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(6), 0, dp(6), 0);
        bar.addView(b, lp);
        return b;
    }

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }

    void say(final String s) {
        runOnUiThread(new Runnable() { public void run() { if (status != null) status.setText(s); } });
    }

    void enable(final boolean on) {
        runOnUiThread(new Runnable() { public void run() {
            pick.setEnabled(on); link.setEnabled(on);
            if (on) pick.requestFocus();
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
                runOnUiThread(new Runnable() { public void run() { restart(); } });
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

    /** After a setup the app is started again from scratch, so the game opens exactly as on any later launch.
     *  Going from this screen straight into the game left some of its graphics missing until the next start. */
    void restart() {
        try {
            Intent i = Intent.makeRestartActivityTask(new android.content.ComponentName(this, ZSetup.class));
            startActivity(i);
            Runtime.getRuntime().exit(0);
        } catch (Exception e) {
            startGame();
        }
    }

    void startGame() {
        try {
            Intent i = new Intent(this, Class.forName("com.companyname.AM2RWrapper.RunnerActivity"));
            startActivity(i);
        } catch (Exception e) {
            if (status != null) say("Could not start the game: " + e);
        }
        finish();
    }

    @Override
    public void onBackPressed() {
        if (!busy) super.onBackPressed();
    }
}
