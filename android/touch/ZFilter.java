package com.personal.zalia;

import android.content.Context;
import android.opengl.EGL14;
import android.opengl.EGLContext;
import android.opengl.GLES20;
import android.os.SystemClock;
import android.util.Log;
import java.io.File;
import java.io.FileInputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/**
 * Screen filters drawn by the app, not by the game.
 *
 * The runner draws a frame into the window's back buffer, and Android shows it when
 * DemoRenderer.onDrawFrame returns. frame() is called in between, on the GL thread: it copies
 * the finished picture into a texture and draws it back through a shader. The GL context is
 * the runner's own, so everything frame() changes is put back before it returns.
 *
 * The game's picture is 270 lines high, centred, with square pixels. Where it is on the screen
 * depends on Picture Width and Integer Scale, so the game writes that into ZALiA_view.txt
 * (zx_view_tell.gml) and ZShot's file watcher hands it to view(). Until then the picture is
 * taken to fill the height of the screen. The shaders read the middle of each game pixel, so
 * the game's Smooth Pixels setting can be on or off.
 */
public class ZFilter {
    static final String TAG = "z2efilter", KEY = "screen_filter";
    static final String VIEW = "ZALiA_view.txt";
    public static final int OFF = 0, SCAN = 1, CRT = 2, LCD = 3;
    public static final String[] NAME = {"OFF", "SCANLINES", "CRT", "LCD"};
    static final float LINES = 270f;   // the height of the game's picture

    static volatile int mode = -1;     // -1: not read from the settings yet
    static volatile boolean broken;    // a GL error turned the filters off until the app restarts
    static volatile String why = "";   // what went wrong, for the side panel

    static volatile boolean hidden;    // switched off for now with the game's screen filter hotkey
    static volatile int[] view;        // from the game: x, y (from the top), width, height, window width, window height

    // GL thread only
    static EGLContext ctx;
    static int tex, vbo, texW, texH;
    static final int A_POS = 0;
    static final int DOWN = 4, BLUR = 5, PROGS = 6;   // the helper passes of CRT
    static final int[] prog = new int[PROGS], uTex = new int[PROGS], uSize = new int[PROGS], uScale = new int[PROGS],
                       uRect = new int[PROGS], uGame = new int[PROGS], uGlow = new int[PROGS], uStep = new int[PROGS],
                       uSweep = new int[PROGS];
    static final long SWEEP_MS = 7000;   // CRT: how long the band of light takes to roll down once
    static final int[] small = new int[3], fbo = new int[3];   // CRT: the picture at game size, and two for the glow
    static int smallW, smallH;
    static final int[] iv = new int[4];
    static final boolean[] bv = new boolean[4];
    static final int[] w1 = new int[1], h1 = new int[1];

    static final String VERT =
        "attribute vec2 aPos;\n" +
        "varying vec2 vUv;\n" +
        "void main(){ vUv = aPos*0.5+0.5; gl_Position = vec4(aPos,0.0,1.0); }\n";

    /** Shared by the filters. px() reads one game pixel, counted from the bottom left of the picture. */
    static final String HEAD =
        "#ifdef GL_FRAGMENT_PRECISION_HIGH\n" +
        "precision highp float;\n" +
        "#else\n" +
        "precision mediump float;\n" +
        "#endif\n" +
        "uniform sampler2D uTex;\n" +
        "uniform vec2 uSize;\n" +     // the screen, in pixels
        "uniform float uScale;\n" +   // screen pixels for one game pixel
        "uniform vec4 uRect;\n" +     // the picture on the screen: left, bottom, width, height
        "varying vec2 vUv;\n" +
        "vec3 px(vec2 g){\n" +
        "  vec3 c = texture2D(uTex, ((g+0.5)*uScale + uRect.xy)/uSize).rgb;\n" +
        "  return c*c;\n" +           // to linear light, roughly
        "}\n" +
        "float inside(vec2 p){\n" +   // 0 on the borders around the picture
        "  vec2 a = step(vec2(0.0), p)*step(p, uRect.zw);\n" +
        "  return a.x*a.y;\n" +
        "}\n";

    /** Only scanlines: each of the 270 lines gets darker towards its top and bottom edge. */
    static final String FRAG_SCAN = HEAD +
        "void main(){\n" +
        "  float y = (vUv.y*uSize.y - uRect.y)/uScale;\n" +
        "  float k = clamp((uScale - 1.5)/1.5, 0.0, 1.0);\n" +
        "  float d = abs(fract(y) - 0.5)*2.0;\n" +
        "  gl_FragColor = vec4(texture2D(uTex, vUv).rgb*(1.0 - 0.35*k*smoothstep(0.3, 1.0, d)), 1.0);\n" +
        "}\n";

    /** A handheld's LCD: a dark line one screen pixel wide along the left and bottom of each game
     *  pixel, and a faint red, green and blue part across it. The line is shared between two
     *  screen pixels where it falls between them, so every game pixel is equally bright at any
     *  scale. Both fade out where game pixels are too small on the screen to hold them. */
    static final String FRAG_LCD = HEAD +
        "void main(){\n" +
        "  vec2 p = vUv*uSize - uRect.xy;\n" +
        "  vec2 g = p/uScale;\n" +
        "  vec2 f = fract(g);\n" +
        "  vec3 c = px(floor(g));\n" +
        "  float k = clamp((uScale - 1.5)/1.5, 0.0, 1.0);\n" +
        "  vec2 e = f*uScale;\n" +
        "  vec2 l = max(1.0 - abs(e - 0.5), 0.0) + max(1.0 - abs(e - uScale - 0.5), 0.0);\n" +
        "  float line = 1.0 - (1.0 - min(l.x, 1.0))*(1.0 - min(l.y, 1.0));\n" +
        "  c *= 1.0 - 0.42*k*line;\n" +
        "  c *= 1.0 + 0.16*k*cos(6.2832*(f.x - vec3(0.25, 0.5833, 0.9167)));\n" +
        "  c *= (1.0 + 0.2*k)*inside(p);\n" +
        "  gl_FragColor = vec4(sqrt(min(c, vec3(1.0))), 1.0);\n" +
        "}\n";

    /** CRT, pass 1: the picture at its real size, one dot for each game pixel. */
    static final String FRAG_DOWN = HEAD +
        "uniform vec2 uGame;\n" +
        "void main(){ gl_FragColor = vec4(sqrt(px(floor(vUv*uGame))), 1.0); }\n";

    /** CRT, passes 2 and 3: a wide blur, across and then down, for the glow of the tube. */
    static final String FRAG_BLUR = HEAD +
        "uniform vec2 uStep;\n" +
        "vec3 at(float n){ vec3 c = texture2D(uTex, vUv + uStep*n).rgb; return c*c; }\n" +
        "void main(){\n" +
        "  vec3 c = at(0.0)*0.2 + (at(-1.0)+at(1.0))*0.17 + (at(-2.0)+at(2.0))*0.12\n" +
        "         + (at(-3.0)+at(3.0))*0.07 + (at(-4.0)+at(4.0))*0.04;\n" +
        "  gl_FragColor = vec4(sqrt(c), 1.0);\n" +
        "}\n";

    /** CRT, last pass: an old television. The picture bulges a little, with rounded corners. Each of
     *  the 270 lines is a beam that gets wider where it is bright, seen through a slot mask, with
     *  the glow on top, a soft band of light rolling slowly down and a little less light towards the corners. The middle of each edge of the
     *  picture stays where it is, so nothing is cut off but the very tips of the corners. */
    static final String FRAG_CRT = HEAD +
        "uniform vec2 uGame;\n" +
        "uniform sampler2D uGlow;\n" +
        "uniform float uSweep;\n" +   // where the band of light is: 0 above the picture, 1 below it
        "vec3 dot1(vec2 i){ vec3 c = texture2D(uTex, (i+0.5)/uGame).rgb; return c*c; }\n" +
        "vec3 row(float x, float y){\n" +
        "  float i = floor(x);\n" +
        "  return mix(dot1(vec2(i,y)), dot1(vec2(i+1.0,y)), smoothstep(0.2, 0.8, x-i));\n" +
        "}\n" +
        "float beam(float d, vec3 c){\n" +
        "  return exp(-d*d*mix(12.0, 5.5, max(c.r, max(c.g, c.b))));\n" +
        "}\n" +
        "void main(){\n" +
        "  vec2 s = floor(vUv*uSize);\n" +
        "  vec2 q = (vUv*uSize - uRect.xy)/uRect.zw*2.0 - 1.0;\n" +
        "  q *= 1.0 + q.yx*q.yx*vec2(0.022, 0.032);\n" +
        "  vec2 uv = q*0.5 + 0.5;\n" +
        "  vec2 g = uv*uGame - 0.5;\n" +
        "  float y = floor(g.y), f = g.y - y;\n" +
        "  vec3 a = row(g.x, y), b = row(g.x, y+1.0);\n" +
        "  float k = clamp((uScale - 1.5)/2.0, 0.0, 1.0);\n" +   // small screens cannot hold bent lines: softer there
        "  vec3 flat1 = mix(a, b, smoothstep(0.2, 0.8, f));\n" +
        "  vec3 c = mix(flat1*0.72, a*beam(f, a) + b*beam(1.0-f, b), 0.8*k);\n" +
        "  float col = floor(s.x/3.0);\n" +
        "  float m = s.x - col*3.0;\n" +
        "  vec3 mask = vec3(0.72);\n" +
        "  if (m < 0.5) mask.r = 1.0; else if (m < 1.5) mask.g = 1.0; else mask.b = 1.0;\n" +
        "  float slot = mod(s.y + mod(col, 2.0)*2.0, 4.0) < 0.5 ? 0.8 : 1.0;\n" +
        "  c *= mix(vec3(0.8133), mask*mix(1.0, slot, k), 0.5 + 0.5*k)*1.75;\n" +
        "  vec3 glow = texture2D(uGlow, uv).rgb;\n" +
        "  c += glow*glow*0.16;\n" +
        "  float band = (1.0 - uv.y) - (uSweep*1.6 - 0.3);\n" +
        "  c *= 1.0 + 0.22*exp(-band*band*90.0);\n" +
        "  vec2 v = q*q;\n" +
        "  c *= 1.0 - 0.14*(v.x + v.y);\n" +
        "  vec2 e = max(abs(q)*uRect.zw*0.5 - uRect.zw*0.5 + uRect.w*0.03, 0.0);\n" +   // how far into the rounded edge
        "  c *= 1.0 - smoothstep(uRect.w*0.03 - 1.5, uRect.w*0.03, length(e));\n" +
        "  gl_FragColor = vec4(sqrt(min(c, vec3(1.0))), 1.0);\n" +
        "}\n";

    public static int mode(Context c) {
        if (mode < 0) {
            try { mode = c.getSharedPreferences(ZTouch.PREFS, 0).getInt(KEY, OFF); } catch (Throwable t) { mode = OFF; }
            if (mode < 0 || mode >= NAME.length) mode = OFF;
        }
        return mode;
    }

    public static void setMode(Context c, int m) {
        mode = m;
        try { c.getSharedPreferences(ZTouch.PREFS, 0).edit().putInt(KEY, m).apply(); } catch (Throwable t) { }
    }

    /** Reads what the game wrote: filters on (1) or off (0) with the hotkey, then the six numbers
     *  of view. Called from the file watcher's thread. */
    static void fromFile(File f) {
        try {
            byte[] b = new byte[200];
            int n;
            FileInputStream in = new FileInputStream(f);
            try { n = in.read(b); } finally { in.close(); }
            if (n <= 0) return;
            String[] s = new String(b, 0, n, "US-ASCII").trim().split("\\s+");
            if (s.length < 7) return;
            int[] v = new int[6];
            for (int i = 0; i < 6; i++) v[i] = Integer.parseInt(s[i + 1]);
            hidden = s[0].equals("0");
            if (v[2] > 0 && v[3] > 0 && v[4] > 0 && v[5] > 0) view = v;
        } catch (Throwable t) { Log.w(TAG, "view file", t); }
    }

    /** Called from DemoRenderer.onDrawFrame after the runner has drawn, on the GL thread. */
    public static void frame() {
        int m = mode;
        if (m <= OFF || hidden || broken) return;
        try {
            draw(m);
        } catch (Throwable t) {
            broken = true;
            why = String.valueOf(t.getMessage());
            Log.w(TAG, "filter turned off", t);
        }
    }

    static void draw(int m) {
        EGLContext now = EGL14.eglGetCurrentContext();
        if (now == null || now.equals(EGL14.EGL_NO_CONTEXT)) return;
        EGL14.eglQuerySurface(EGL14.eglGetCurrentDisplay(), EGL14.eglGetCurrentSurface(EGL14.EGL_DRAW), EGL14.EGL_WIDTH, w1, 0);
        EGL14.eglQuerySurface(EGL14.eglGetCurrentDisplay(), EGL14.eglGetCurrentSurface(EGL14.EGL_DRAW), EGL14.EGL_HEIGHT, h1, 0);
        int w = w1[0], h = h1[0];
        if (w < 16 || h < 16) return;
        for (int i = 0; i < 8 && GLES20.glGetError() != GLES20.GL_NO_ERROR; i++) { }   // the runner's own errors are not ours

        // ---- what the runner had set
        GLES20.glGetIntegerv(GLES20.GL_CURRENT_PROGRAM, iv, 0);          int sProg = iv[0];
        GLES20.glGetIntegerv(GLES20.GL_ACTIVE_TEXTURE, iv, 0);           int sUnit = iv[0];
        GLES20.glGetIntegerv(GLES20.GL_ARRAY_BUFFER_BINDING, iv, 0);     int sVbo = iv[0];
        GLES20.glGetIntegerv(GLES20.GL_FRAMEBUFFER_BINDING, iv, 0);      int sFbo = iv[0];
        GLES20.glGetIntegerv(GLES20.GL_VIEWPORT, iv, 0);
        int vx = iv[0], vy = iv[1], vw = iv[2], vh = iv[3];
        boolean sBlend = GLES20.glIsEnabled(GLES20.GL_BLEND), sDepth = GLES20.glIsEnabled(GLES20.GL_DEPTH_TEST),
                sScis = GLES20.glIsEnabled(GLES20.GL_SCISSOR_TEST), sCull = GLES20.glIsEnabled(GLES20.GL_CULL_FACE),
                sSten = GLES20.glIsEnabled(GLES20.GL_STENCIL_TEST);
        GLES20.glGetBooleanv(GLES20.GL_COLOR_WRITEMASK, bv, 0);
        boolean mr = bv[0], mg = bv[1], mb = bv[2], ma = bv[3];
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        GLES20.glGetIntegerv(GLES20.GL_TEXTURE_BINDING_2D, iv, 0);       int sTex = iv[0];

        if (!now.equals(ctx)) init(now);   // first frame, or the context was made again after a pause
        if (prog[m] == 0) link(m);
        if (m == CRT && prog[DOWN] == 0) { link(DOWN); link(BLUR); }
        GLES20.glGetVertexAttribiv(A_POS, GLES20.GL_VERTEX_ATTRIB_ARRAY_ENABLED, iv, 0);
        boolean sArr = iv[0] != 0;

        // ---- the picture, then the picture again through the shader
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex);
        if (w != texW || h != texH) {
            GLES20.glCopyTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGB, 0, 0, w, h, 0);
            texW = w; texH = h;
        } else {
            GLES20.glCopyTexSubImage2D(GLES20.GL_TEXTURE_2D, 0, 0, 0, 0, 0, w, h);
        }
        GLES20.glDisable(GLES20.GL_BLEND);
        GLES20.glDisable(GLES20.GL_DEPTH_TEST);
        GLES20.glDisable(GLES20.GL_SCISSOR_TEST);
        GLES20.glDisable(GLES20.GL_CULL_FACE);
        GLES20.glDisable(GLES20.GL_STENCIL_TEST);
        GLES20.glColorMask(true, true, true, true);
        GLES20.glViewport(0, 0, w, h);
        float scale, rx, ry, rw, rh;      // the picture on the screen, from the bottom left
        int[] v = view;
        if (v != null) {
            float fx = w / (float) v[4], fy = h / (float) v[5];
            scale = v[3] * fy / LINES;
            rx = v[0] * fx; ry = h - (v[1] + v[3]) * fy; rw = v[2] * fx; rh = v[3] * fy;
        } else {
            scale = h / LINES;
            float half = (float) Math.ceil(w * 0.5f / scale) * scale;
            rx = w * 0.5f - half; ry = 0; rw = half * 2; rh = h;
        }
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo);
        GLES20.glEnableVertexAttribArray(A_POS);
        GLES20.glVertexAttribPointer(A_POS, 2, GLES20.GL_FLOAT, false, 0, 0);
        if (m == CRT) {
            int gw = Math.max(1, Math.round(rw / scale)), gh = (int) LINES, bw = gw / 2 + 1, bh = gh / 2 + 1;
            if (gw != smallW || gh != smallH) targets(gw, gh, bw, bh);
            pass(DOWN, 0, gw, gh, tex, w, h, scale, rx, ry, rw, rh, 0, 0);
            pass(BLUR, 1, bw, bh, small[0], w, h, scale, rx, ry, rw, rh, 2f / gw, 0);
            pass(BLUR, 2, bw, bh, small[1], w, h, scale, rx, ry, rw, rh, 0, 2f / gh);
            GLES20.glActiveTexture(GLES20.GL_TEXTURE1);
            GLES20.glGetIntegerv(GLES20.GL_TEXTURE_BINDING_2D, iv, 0);
            int sTex1 = iv[0];
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, small[2]);
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
            pass(CRT, -1, w, h, small[0], w, h, scale, rx, ry, rw, rh, 0, 0);
            GLES20.glActiveTexture(GLES20.GL_TEXTURE1);
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, sTex1);
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        } else {
            pass(m, -1, w, h, tex, w, h, scale, rx, ry, rw, rh, 0, 0);
        }

        // ---- back to what the runner had set
        if (!sArr) GLES20.glDisableVertexAttribArray(A_POS);
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, sVbo);
        GLES20.glUseProgram(sProg);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, sTex);
        GLES20.glActiveTexture(sUnit);
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, sFbo);
        GLES20.glViewport(vx, vy, vw, vh);
        GLES20.glColorMask(mr, mg, mb, ma);
        set(GLES20.GL_BLEND, sBlend);
        set(GLES20.GL_DEPTH_TEST, sDepth);
        set(GLES20.GL_SCISSOR_TEST, sScis);
        set(GLES20.GL_CULL_FACE, sCull);
        set(GLES20.GL_STENCIL_TEST, sSten);
        int err = GLES20.glGetError();
        if (err != GLES20.GL_NO_ERROR) throw new RuntimeException("GL error 0x" + Integer.toHexString(err));
    }

    /** Draws the quad with one shader, to the texture small[to], or to the screen when to is -1. */
    static void pass(int m, int to, int tw, int th, int from, int w, int h, float scale,
                     float rx, float ry, float rw, float rh, float sx, float sy) {
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, to < 0 ? 0 : fbo[to]);
        GLES20.glViewport(0, 0, tw, th);
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, from);
        GLES20.glUseProgram(prog[m]);
        GLES20.glUniform1i(uTex[m], 0);
        GLES20.glUniform2f(uSize[m], w, h);
        GLES20.glUniform1f(uScale[m], scale);
        GLES20.glUniform4f(uRect[m], rx, ry, rw, rh);
        GLES20.glUniform2f(uGame[m], Math.round(rw / scale), LINES);   // a location of -1 is ignored
        GLES20.glUniform1i(uGlow[m], 1);
        GLES20.glUniform2f(uStep[m], sx, sy);
        GLES20.glUniform1f(uSweep[m], (SystemClock.uptimeMillis() % SWEEP_MS) / (float) SWEEP_MS);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
    }

    /** The small textures CRT draws into. Made again when the picture width changes. */
    static void targets(int gw, int gh, int bw, int bh) {
        if (small[0] == 0) {
            GLES20.glGenTextures(3, small, 0);
            GLES20.glGenFramebuffers(3, fbo, 0);
        }
        for (int i = 0; i < 3; i++) {
            texture(small[i], GLES20.GL_LINEAR);
            GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, i == 0 ? gw : bw, i == 0 ? gh : bh, 0,
                                GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, null);
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fbo[i]);
            GLES20.glFramebufferTexture2D(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_TEXTURE_2D, small[i], 0);
            int st = GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER);
            if (st != GLES20.GL_FRAMEBUFFER_COMPLETE) throw new RuntimeException("framebuffer 0x" + Integer.toHexString(st));
        }
        smallW = gw; smallH = gh;
    }

    static void texture(int t, int filter) {
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, t);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, filter);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, filter);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
    }

    static void set(int cap, boolean on) {
        if (on) GLES20.glEnable(cap); else GLES20.glDisable(cap);
    }

    static final String[] FRAG = {null, FRAG_SCAN, FRAG_CRT, FRAG_LCD, FRAG_DOWN, FRAG_BLUR};

    /** Makes the shader of one filter, the first time it is used. */
    static void link(int m) {
        int vs = shader(GLES20.GL_VERTEX_SHADER, VERT), fs = shader(GLES20.GL_FRAGMENT_SHADER, FRAG[m]);
        int p = GLES20.glCreateProgram();
        GLES20.glAttachShader(p, vs);
        GLES20.glAttachShader(p, fs);
        GLES20.glBindAttribLocation(p, A_POS, "aPos");
        GLES20.glLinkProgram(p);
        GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, iv, 0);
        if (iv[0] == 0) throw new RuntimeException("link: " + GLES20.glGetProgramInfoLog(p));
        uTex[m] = GLES20.glGetUniformLocation(p, "uTex");
        uSize[m] = GLES20.glGetUniformLocation(p, "uSize");
        uScale[m] = GLES20.glGetUniformLocation(p, "uScale");
        uRect[m] = GLES20.glGetUniformLocation(p, "uRect");
        uGame[m] = GLES20.glGetUniformLocation(p, "uGame");
        uGlow[m] = GLES20.glGetUniformLocation(p, "uGlow");
        uStep[m] = GLES20.glGetUniformLocation(p, "uStep");
        uSweep[m] = GLES20.glGetUniformLocation(p, "uSweep");
        prog[m] = p;
    }

    /** Makes the texture and the quad. The caller has saved the runner's bindings. */
    static void init(EGLContext now) {
        while (GLES20.glGetError() != GLES20.GL_NO_ERROR) { }   // errors that are not ours
        for (int i = 0; i < prog.length; i++) prog[i] = 0;   // a new context has none of the old shaders
        small[0] = smallW = smallH = 0;

        GLES20.glGenTextures(1, iv, 0);
        tex = iv[0];
        texture(tex, GLES20.GL_NEAREST);
        texW = texH = 0;

        FloatBuffer quad = ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asFloatBuffer();
        quad.put(new float[] {-1, -1, 1, -1, -1, 1, 1, 1}).position(0);
        GLES20.glGenBuffers(1, iv, 0);
        vbo = iv[0];
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo);
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, 32, quad, GLES20.GL_STATIC_DRAW);
        ctx = now;
    }

    static int shader(int type, String src) {
        int s = GLES20.glCreateShader(type);
        GLES20.glShaderSource(s, src);
        GLES20.glCompileShader(s);
        GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, iv, 0);
        if (iv[0] == 0) throw new RuntimeException("compile: " + GLES20.glGetShaderInfoLog(s));
        return s;
    }
}
