package com.personal.zalia;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Reads Link's poses for the controller setup out of the player's own copy of the game.
 * The app carries none of the game's art, so nothing here is available before the game is installed.
 */
class ZSprite {
    static final int IDLE = 0, JUMP = 1, ATTACK = 2;
    static final int SIZE = 64;     // a frame is 64x64, Link's feet are on row 47
    static final int FEET = 48;

    // The sheet has 16 poses to a row, and its rows are the parts that are drawn over each other.
    private static final String SHEET = "spr_PCSkin_KazunobuShimizu_Link01";
    private static final int[] COLUMN = {0, 4, 6};      // in the air the game shows the crouch going up and this one coming down
    private static final int[] ROWS = {0, 2, 4};        // first shield, body, first sword

    /** The three poses as ARGB pixels, SIZE x SIZE each. */
    static int[][] load(File dataWin) throws Exception {
        FileInputStream in = new FileInputStream(dataWin);
        byte[] d;
        try { d = ZBuild.readAll(in, new byte[1 << 16]); } finally { in.close(); }
        ByteBuffer b = ByteBuffer.wrap(d).order(ByteOrder.LITTLE_ENDIAN);
        int sprt = -1, txtr = -1;
        for (int p = 8; p < d.length; p += 8 + b.getInt(p + 4)) {
            String name = new String(d, p, 4, "US-ASCII");
            if (name.equals("SPRT")) sprt = p + 8;
            if (name.equals("TXTR")) txtr = p + 8;
        }
        if (sprt < 0 || txtr < 0) throw new IOException("unexpected data.win layout");
        int sheet = -1;
        for (int i = 0, n = b.getInt(sprt); i < n && sheet < 0; i++) {
            int s = b.getInt(sprt + 4 + 4 * i);
            if (isName(d, b.getInt(s), SHEET)) sheet = s;
        }
        if (sheet < 0) throw new IOException("sprite not found");

        int[][] out = new int[COLUMN.length][SIZE * SIZE];
        byte[] page = null;
        int pageNo = -1;
        int[] wh = new int[2];
        for (int pose = 0; pose < COLUMN.length; pose++) {
            for (int row : ROWS) {
                // Texture item: x, y, width, height, place in the frame x, y, ..., page
                int t = b.getInt(sheet + 60 + 4 * (row * 16 + COLUMN[pose]));
                int x = b.getShort(t), y = b.getShort(t + 2), w = b.getShort(t + 4), h = b.getShort(t + 6);
                int fx = b.getShort(t + 8), fy = b.getShort(t + 10), pg = b.getShort(t + 20);
                if (pg != pageNo) {
                    page = null;
                    page = ZBuild.pngDecode(d, b.getInt(b.getInt(txtr + 4 + 4 * pg) + 4), wh);
                    pageNo = pg;
                }
                for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) {
                    int q = ((y + j) * wh[0] + x + i) * 4;
                    if (page[q + 3] != 0) out[pose][(fy + j) * SIZE + fx + i] = color(page[q], page[q + 1], page[q + 2]);
                }
            }
        }
        return out;
    }

    /** The sheet is white, red and blue; the game swaps in the colors of the tunic. This is the green one. */
    private static int color(byte r, byte g, byte b) {
        if (g != 0) return 0xFFFCBCB0;
        return r != 0 ? 0xFF4CDC48 : 0xFF887000;
    }

    static boolean isName(byte[] d, int at, String s) {
        for (int i = 0; i < s.length(); i++) if (d[at + i] != s.charAt(i)) return false;
        return d[at + s.length()] == 0;
    }
}
