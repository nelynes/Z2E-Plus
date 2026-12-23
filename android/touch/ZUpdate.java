package com.personal.zalia;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Looks for a newer Z2E Plus on the project's GitHub releases page: once when the game starts,
 * and again when asked on the side panel's About tab. Releases and pre-releases both count.
 *
 * Nothing is downloaded or installed here. The Download button opens the release's APK in the
 * browser, and Android installs it the usual way. Without a connection the check fails quietly.
 */
public class ZUpdate {
    static final String RELEASES = "https://github.com/nelynes/Z2E-Plus/releases";
    static final String API = "https://api.github.com/repos/nelynes/Z2E-Plus/releases?per_page=30";
    static final int IDLE = 0, CHECKING = 1, CURRENT = 2, AVAILABLE = 3, FAILED = 4;

    static volatile int state = IDLE;
    static volatile String version = "";      // the newest one found, without the v
    static volatile String url = RELEASES;    // what the Download button opens
    static volatile boolean pre;              // the newest one is a pre-release
    /** Test aid, see ZPanel: the check behaves as if version 0.0.0 was installed. */
    static volatile boolean pretendOld;
    static boolean told;

    /** The version Android shows in App info, e.g. 0.4.0. */
    static String installed(Context c) {
        try {
            PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return pi.versionName == null ? "?" : pi.versionName;
        } catch (Throwable t) { return "?"; }
    }

    static int build(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionCode; }
        catch (Throwable t) { return 0; }
    }

    /** The numbers of a version or tag: "v0.3.0" gives 0, 3, 0. Null when there are none. */
    static int[] numbers(String s) {
        if (s == null) return null;
        Matcher m = Pattern.compile("\\d+(\\.\\d+)*").matcher(s);
        if (!m.find()) return null;
        String[] parts = m.group().split("\\.");
        int[] n = new int[parts.length];
        try { for (int i = 0; i < n.length; i++) n[i] = Integer.parseInt(parts[i]); }
        catch (NumberFormatException e) { return null; }
        return n;
    }

    /** True for a test build, whose version has text after its numbers: "0.5.0-test3".
     *  A test build is older than the release with the same numbers, so it is told about it. */
    static boolean isTest(String s) {
        if (s == null) return false;
        Matcher m = Pattern.compile("\\d+(\\.\\d+)*").matcher(s);
        return m.find() && s.substring(m.end()).trim().startsWith("-");
    }

    /** Above zero when a is the newer version. */
    static int compare(int[] a, int[] b) {
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int x = i < a.length ? a[i] : 0, y = i < b.length ? b[i] : 0;
            if (x != y) return x < y ? -1 : 1;
        }
        return 0;
    }

    static boolean safe(String u) { return u != null && u.startsWith("https://github.com/"); }

    /** Starts a check in the background. notify: tell the player with a short message when there is an update. */
    static void check(final Activity a, final boolean notify) {
        if (a == null || state == CHECKING) return;
        state = CHECKING;
        final Context c = a.getApplicationContext();
        new Thread(new Runnable() {
            public void run() {
                int result = FAILED;
                try {
                    String name = installed(c);
                    int[] have = pretendOld ? new int[] {0} : numbers(name);
                    boolean test = !pretendOld && isTest(name);
                    JSONArray list = new JSONArray(fetch());
                    int[] best = null;
                    JSONObject bestRel = null;
                    for (int i = 0; i < list.length(); i++) {
                        JSONObject r = list.getJSONObject(i);
                        if (r.optBoolean("draft")) continue;
                        int[] n = numbers(r.optString("tag_name"));
                        if (n == null) continue;
                        if (best == null || compare(n, best) > 0) { best = n; bestRel = r; }
                    }
                    if (have != null && best != null && (compare(best, have) > 0 || (test && compare(best, have) == 0))) {
                        String u = null;
                        JSONArray assets = bestRel.optJSONArray("assets");
                        for (int i = 0; assets != null && i < assets.length(); i++) {
                            JSONObject as = assets.getJSONObject(i);
                            if (as.optString("name").toLowerCase(java.util.Locale.US).endsWith(".apk")) {
                                u = as.optString("browser_download_url");
                                break;
                            }
                        }
                        if (!safe(u)) u = bestRel.optString("html_url");
                        if (!safe(u)) u = RELEASES;
                        StringBuilder v = new StringBuilder();
                        for (int i = 0; i < best.length; i++) v.append(i > 0 ? "." : "").append(best[i]);
                        version = v.toString();
                        url = u;
                        pre = bestRel.optBoolean("prerelease");
                        result = AVAILABLE;
                    } else if (have != null) {
                        result = CURRENT;
                    }
                } catch (Throwable t) {
                    result = FAILED;    // offline, or GitHub did not answer as expected
                }
                state = result;
                final boolean tell = notify && result == AVAILABLE && !told;
                try {
                    a.runOnUiThread(new Runnable() {
                        public void run() {
                            try {
                                if (ZPanel.open != null) ZPanel.open.view.invalidate();
                                if (tell && !a.isFinishing()) {
                                    told = true;
                                    Toast.makeText(a, "Z2E Plus " + version + " is available. Press Back and open About to get it.",
                                                   Toast.LENGTH_LONG).show();
                                }
                            } catch (Throwable t) { }
                        }
                    });
                } catch (Throwable t) { }
            }
        }, "z2e-update").start();
    }

    static String fetch() throws Exception {
        HttpURLConnection con = (HttpURLConnection) new URL(API).openConnection();
        try {
            con.setConnectTimeout(6000);
            con.setReadTimeout(8000);
            con.setRequestProperty("Accept", "application/vnd.github+json");
            con.setRequestProperty("User-Agent", "Z2E-Plus-app");
            if (con.getResponseCode() != 200) throw new java.io.IOException("HTTP " + con.getResponseCode());
            InputStream in = con.getInputStream();
            ByteArrayOutputStream bo = new ByteArrayOutputStream(1 << 16);
            byte[] buf = new byte[8192];
            for (int n; (n = in.read(buf)) > 0;) {
                bo.write(buf, 0, n);
                if (bo.size() > (4 << 20)) throw new java.io.IOException("answer too long");
            }
            in.close();
            return bo.toString("UTF-8");
        } finally { con.disconnect(); }
    }

    /** One line for the About tab. */
    static String status() {
        switch (state) {
            case CHECKING:  return "Checking for updates...";
            case CURRENT:   return "You have the latest version.";
            case AVAILABLE: return "Version " + version + " is available" + (pre ? " (pre-release)." : ".");
            case FAILED:    return "Could not check for updates.";
            default:        return "";
        }
    }

    /** Opens the update's APK, or its release page, in the browser. False when nothing could open it. */
    static boolean download(Activity a) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(safe(url) ? url : RELEASES));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            a.startActivity(i);
            return true;
        } catch (Throwable t) { return false; }
    }
}
