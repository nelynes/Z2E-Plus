package com.personal.zalia;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Save backup and restore.
 *
 * A backup is a zip of everything the game has written next to its data: the save files,
 * the preferences, and the Z2E Plus extras (save states, per-file settings, Hardcore
 * records, Hall of Fame). The game data itself, screenshots and anything large stay out.
 * The zip carries a marker entry so that restore only accepts a file made here.
 */
public class ZSaves {
    static final String MARKER = "z2eplus_backup.txt";
    static final String FOLDER = "Z2E Plus";
    static final String BEFORE = "saves_before_restore.zip";
    static final long MAX_FILE = 8L << 20, MAX_ZIP = 64L << 20;
    static final int MAX_FILES = 2000;
    static final String[] EXT = {".txt", ".ini", ".json", ".sav", ".dat"};

    /** A problem the player can read and act on. */
    public static class UserError extends Exception {
        public UserError(String m) { super(m); }
    }

    /** The folders the runner may keep saves in, with the name each has inside a backup. */
    static Map<String, File> dirs(Context c) {
        LinkedHashMap<String, File> m = new LinkedHashMap<String, File>();
        try { File f = c.getFilesDir(); if (f != null) m.put("files", f); } catch (Throwable t) { }
        try { File f = c.getExternalFilesDir(null); if (f != null) m.put("ext", f); } catch (Throwable t) { }
        return m;
    }

    /** True for a file name that can be part of a backup. */
    static boolean saveName(String n) {
        if (n == null || n.length() == 0 || n.length() > 120) return false;
        for (int i = 0; i < n.length(); i++) {
            char ch = n.charAt(i);
            boolean ok = (ch >= 'A' && ch <= 'Z') || (ch >= 'a' && ch <= 'z') || (ch >= '0' && ch <= '9')
                      || ch == '_' || ch == '-' || ch == '.' || ch == ' ';
            if (!ok) return false;
        }
        if (n.startsWith(".") || n.equals(MARKER)) return false;
        if (n.equals(ZShot.QUIT) || n.equals(ZRumble.FILE) || n.equals(ZFilter.VIEW) || n.startsWith(ZShot.PREFIX) || n.equals("game.ver")) return false;
        String low = n.toLowerCase(Locale.US);
        for (String e : EXT) if (low.endsWith(e)) return true;
        return false;
    }

    static ArrayList<File> saves(File dir) {
        ArrayList<File> out = new ArrayList<File>();
        File[] all = dir.listFiles();
        if (all != null) for (File f : all)
            if (f.isFile() && saveName(f.getName()) && f.length() <= MAX_FILE) out.add(f);
        return out;
    }

    static int count(Context c) {
        int n = 0;
        for (File d : dirs(c).values()) n += saves(d).size();
        return n;
    }

    /** All saves as one zip, or null when there are none. */
    static byte[] pack(Context c) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ZipOutputStream zip = new ZipOutputStream(bytes);
        int n = 0;
        for (Map.Entry<String, File> d : dirs(c).entrySet()) {
            for (File f : saves(d.getValue())) {
                byte[] data = read(new FileInputStream(f), MAX_FILE);
                zip.putNextEntry(new ZipEntry(d.getKey() + "/" + f.getName()));
                zip.write(data);
                zip.closeEntry();
                n++;
            }
        }
        if (n == 0) return null;
        zip.putNextEntry(new ZipEntry(MARKER));
        String info = "Z2E Plus save backup\nversion=" + ZData.wantVersion(c) + "\nfiles=" + n
                    + "\nmade=" + new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date()) + "\n";
        zip.write(info.getBytes("UTF-8"));
        zip.closeEntry();
        zip.close();
        return bytes.toByteArray();
    }

    /**
     * Writes a backup where the player can reach it and returns a line that says where it went:
     * the Download folder on Android 10 and later, the app's own shared folder before that.
     */
    public static String backup(Context c) throws Exception {
        byte[] zip = pack(c);
        if (zip == null) throw new UserError("There are no saves to back up yet.");
        String name = "Z2E-Plus-saves-" + new SimpleDateFormat("yyyy-MM-dd-HHmmss", Locale.US).format(new Date()) + ".zip";
        if (Build.VERSION.SDK_INT >= 29) {
            ContentResolver cr = c.getContentResolver();
            ContentValues cv = new ContentValues();
            cv.put("_display_name", name);
            cv.put("mime_type", "application/zip");
            cv.put("relative_path", "Download/" + FOLDER);
            Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
            if (uri == null) throw new UserError("The Download folder could not be opened.");
            OutputStream out = cr.openOutputStream(uri);
            try { out.write(zip); } finally { out.close(); }
            return "Backup saved in your Download folder, under " + FOLDER + ".";
        }
        File dir = new File(c.getExternalFilesDir(null), "backups");
        dir.mkdirs();
        File f = new File(dir, name);
        FileOutputStream out = new FileOutputStream(f);
        try { out.write(zip); } finally { out.close(); }
        return "Backup saved to\n" + f.getAbsolutePath();
    }

    /**
     * Replaces the saves on this device with the ones in a backup. The game must not be running.
     * Nothing is touched unless the whole backup reads cleanly, and the saves that were here
     * are kept once more in the app's storage as saves_before_restore.zip.
     * Returns the number of files restored.
     */
    public static int restore(Context c, InputStream in) throws Exception {
        LinkedHashMap<String, byte[]> files = new LinkedHashMap<String, byte[]>();
        boolean marked = false;
        long total = 0;
        ZipInputStream zip = new ZipInputStream(in);
        try {
            for (ZipEntry e; (e = zip.getNextEntry()) != null;) {
                if (e.isDirectory()) continue;
                String n = e.getName();
                if (n.equals(MARKER)) { marked = true; continue; }
                int slash = n.indexOf('/');
                if (slash <= 0 || n.indexOf('/', slash + 1) >= 0) continue;
                String where = n.substring(0, slash);
                if (!(where.equals("files") || where.equals("ext")) || !saveName(n.substring(slash + 1))) continue;
                byte[] data = read(zip, MAX_FILE);
                total += data.length;
                if (total > MAX_ZIP || files.size() >= MAX_FILES) throw new UserError("This file is too large to be a Z2E Plus save backup.");
                files.put(n, data);
            }
        } catch (UserError e) {
            throw e;
        } catch (Exception e) {
            throw new UserError("This file could not be read. Please choose a Z2E Plus save backup (Z2E-Plus-saves-....zip).");
        } finally {
            try { zip.close(); } catch (Exception e) { }
        }
        if (!marked || files.isEmpty())
            throw new UserError("This is not a Z2E Plus save backup. Please choose a file named Z2E-Plus-saves-....zip.");

        Map<String, File> dirs = dirs(c);
        try {
            byte[] old = pack(c);
            if (old != null) {
                FileOutputStream out = new FileOutputStream(new File(c.getFilesDir(), BEFORE));
                try { out.write(old); } finally { out.close(); }
            }
        } catch (Throwable t) { }

        for (File d : dirs.values()) for (File f : saves(d)) f.delete();
        int n = 0;
        for (Map.Entry<String, byte[]> e : files.entrySet()) {
            int slash = e.getKey().indexOf('/');
            File d = dirs.get(e.getKey().substring(0, slash));
            if (d == null) d = c.getFilesDir();   // a backup from a device with a second save folder
            File tmp = new File(d, e.getKey().substring(slash + 1) + ".tmp");
            FileOutputStream out = new FileOutputStream(tmp);
            try { out.write(e.getValue()); } finally { out.close(); }
            File f = new File(d, e.getKey().substring(slash + 1));
            f.delete();
            if (!tmp.renameTo(f)) throw new UserError("A save file could not be written. Please try again.");
            n++;
        }
        return n;
    }

    static byte[] read(InputStream in, long max) throws Exception {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] buf = new byte[1 << 16];
        long total = 0;
        try {
            for (int n; (n = in.read(buf)) > 0;) {
                total += n;
                if (total > max) throw new UserError("This file is too large to be a Z2E Plus save backup.");
                o.write(buf, 0, n);
            }
        } finally {
            if (!(in instanceof ZipInputStream)) in.close();
        }
        return o.toByteArray();
    }
}
