package com.straypex.airos;

import android.accessibilityservice.AccessibilityService;
import android.app.ActivityManager;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Air OS Oyun Modu: oyun açılınca sessiz mod, hızlandırma, sağ kenardan açılan oyun paneli,
 * nişangah, FPS / ping sayacı. Pencereler "üstte gösterme" izniyle oyunun üstüne çizilir.
 */
class GameBoost {

    static GameBoost inst;
    static final Set<String> games = Collections.synchronizedSet(new HashSet<>());
    static final Set<String> launchable = Collections.synchronizedSet(new HashSet<>());

    static GameBoost get(Context c) {
        if (inst == null) inst = new GameBoost(c.getApplicationContext());
        return inst;
    }

    static final int[] CROSS_COLORS = {0xFF39FF7A, 0xFFFF3B30, 0xFF33E1FF, 0xFFFFFFFF, 0xFFFFD60A};

    final Context c;
    final WindowManager wm;
    final SharedPreferences sp;
    final Handler ui = new Handler(Looper.getMainLooper());
    final float den;

    String game, muted;
    boolean active, dndSet, brightSet;
    int prevFilter = NotificationManager.INTERRUPTION_FILTER_ALL;
    View handle, cross, hud;
    FrameLayout panel;
    LinearLayout card;
    CrossView crossView;
    TextView hudText;
    boolean warnedOverlay;

    // ölçümler
    volatile int fps = -1, ping = -1;
    final ArrayList<Runnable> listeners = new ArrayList<>();
    final Set<Object> watchers = new HashSet<>();
    Thread worker;
    List<String> layers;
    int layerIdx, layerMiss;
    long lastPing;

    GameBoost(Context c) {
        this.c = c;
        wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
        sp = c.getSharedPreferences("airos", Context.MODE_PRIVATE);
        den = c.getResources().getDisplayMetrics().density;
        Set<String> g = sp.getStringSet("gm_games", null);
        if (g != null && games.isEmpty()) games.addAll(g);
        Set<String> l = sp.getStringSet("gm_launch", null);
        if (l != null && launchable.isEmpty()) launchable.addAll(l);
    }

    int dp(float v) {
        return Math.round(v * den);
    }

    boolean pref(String k, boolean d) {
        return sp.getBoolean(k, d);
    }

    static void saveSets(Context c) {
        c.getSharedPreferences("airos", Context.MODE_PRIVATE).edit()
                .putStringSet("gm_games", new HashSet<>(games))
                .putStringSet("gm_launch", new HashSet<>(launchable)).apply();
    }

    static boolean canOverlay(Context c) {
        return Settings.canDrawOverlays(c);
    }

    static boolean realFpsOk(Context c) {
        return c.checkSelfPermission("android.permission.DUMP") == PackageManager.PERMISSION_GRANTED;
    }

    // ================================================================ oyun algılama

    /** Erişilebilirlik servisinden: ön plandaki uygulama değişti. */
    static void onWindow(Context c, String pkg) {
        if (pkg == null || pkg.equals(c.getPackageName())) return;
        GameBoost g = get(c);
        if (games.contains(pkg)) {
            if (!pkg.equals(g.muted)) g.start(pkg);
        } else if (launchable.contains(pkg)) {
            g.muted = null;
            g.leave();
        }
    }

    /** Ana ekrana dönüldü. */
    void home() {
        muted = null;
        leave();
    }

    void start(String pkg) {
        if (active && pkg.equals(game)) {
            ensureOverlays();
            return;
        }
        if (active) leave();
        game = pkg;
        active = true;
        layers = null;
        fps = -1;
        if (pref("gm_dnd", true)) setDnd(true);
        if (pref("gm_bright", false)) lockBright(true);
        if (pref("gm_boost", true)) boost(null);
        watch(this, true);
        ensureOverlays();
    }

    void leave() {
        if (!active) return;
        active = false;
        removeAll();
        if (dndSet) setDnd(false);
        if (brightSet) lockBright(false);
        watch(this, false);
        game = null;
    }

    void mute() {
        muted = game;
        leave();
    }

    void ensureOverlays() {
        if (!canOverlay(c)) {
            if (!warnedOverlay) {
                warnedOverlay = true;
                Toast.makeText(c, "Oyun paneli için Oyunlar → İzinler → Üstte gösterme", Toast.LENGTH_LONG).show();
            }
            return;
        }
        if (handle == null) showHandle();
        if (pref("gm_cross", false) && cross == null) showCross();
        if (pref("gm_hud", true) && hud == null) showHud();
    }

    void removeAll() {
        closePanelNow();
        remove(handle);
        remove(cross);
        remove(hud);
        handle = cross = hud = null;
        crossView = null;
        hudText = null;
    }

    void remove(View v) {
        if (v == null) return;
        try {
            wm.removeViewImmediate(v);
        } catch (Exception ignored) { }
    }

    WindowManager.LayoutParams lp(int w, int h, int flags, int gravity) {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(w, h,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                flags | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        p.gravity = gravity;
        if (Build.VERSION.SDK_INT >= 28)
            p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        if (Build.VERSION.SDK_INT >= 30) p.setFitInsetsTypes(0);
        return p;
    }

    boolean add(View v, WindowManager.LayoutParams p) {
        try {
            wm.addView(v, p);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ================================================================ sağ kenar tutamacı

    void showHandle() {
        View h = new View(c) {
            final Paint pp = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override
            protected void onDraw(Canvas cv) {
                pp.setColor(0x8CFFFFFF);
                float w = dp(4.5f);
                cv.drawRoundRect(getWidth() - w - dp(3), dp(8), getWidth() - dp(3), getHeight() - dp(8), w / 2, w / 2, pp);
            }
        };
        final float[] st = new float[3];
        h.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    st[0] = e.getRawX();
                    st[1] = e.getRawY();
                    st[2] = 0;
                    v.animate().scaleX(1.6f).setDuration(120).start();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (st[2] == 0 && st[0] - e.getRawX() > dp(14)) {
                        st[2] = 1;
                        openPanel();
                    }
                    return true;
                default:
                    v.animate().scaleX(1f).setDuration(220).start();
                    return true;
            }
        });
        h.setPivotX(dp(26));
        WindowManager.LayoutParams p = lp(dp(26), dp(130), 0, Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        if (add(h, p)) handle = h;
    }

    // ================================================================ nişangah

    static class CrossView extends View {
        int style, color, size;
        final Paint pp = new Paint(Paint.ANTI_ALIAS_FLAG);
        final float den;

        CrossView(Context c, int style, int color, int size) {
            super(c);
            this.style = style;
            this.color = color;
            this.size = size;
            den = c.getResources().getDisplayMetrics().density;
        }

        @Override
        protected void onDraw(Canvas cv) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            float k = den * (size == 0 ? 0.75f : size == 2 ? 1.35f : 1f);
            float len = 8 * k, gap = 3.5f * k, th = Math.max(2f, 2f * k);
            for (int pass = 0; pass < 2; pass++) {
                boolean out = pass == 0;
                pp.setColor(out ? 0x99000000 : color);
                float o = out ? den * 0.9f : 0;
                pp.setStrokeCap(Paint.Cap.ROUND);
                if (style == 0) {
                    pp.setStyle(Paint.Style.FILL);
                    cv.drawCircle(cx, cy, 2.6f * k + o, pp);
                } else if (style == 3) {
                    pp.setStyle(Paint.Style.STROKE);
                    pp.setStrokeWidth(th + o * 2);
                    cv.drawCircle(cx, cy, 9 * k, pp);
                    pp.setStyle(Paint.Style.FILL);
                    cv.drawCircle(cx, cy, 1.7f * k + o, pp);
                } else {
                    pp.setStyle(Paint.Style.STROKE);
                    pp.setStrokeWidth(th + o * 2);
                    cv.drawLine(cx - gap - len, cy, cx - gap, cy, pp);
                    cv.drawLine(cx + gap, cy, cx + gap + len, cy, pp);
                    cv.drawLine(cx, cy - gap - len, cx, cy - gap, pp);
                    cv.drawLine(cx, cy + gap, cx, cy + gap + len, pp);
                    if (style == 2) {
                        pp.setStyle(Paint.Style.FILL);
                        cv.drawCircle(cx, cy, 1.5f * k + o, pp);
                    }
                }
            }
        }
    }

    CrossView newCross() {
        int ci = sp.getInt("gm_ccolor", 0);
        return new CrossView(c, sp.getInt("gm_cstyle", 2), CROSS_COLORS[Math.max(0, Math.min(CROSS_COLORS.length - 1, ci))], sp.getInt("gm_csize", 1));
    }

    void showCross() {
        CrossView v = newCross();
        WindowManager.LayoutParams p = lp(dp(72), dp(72), WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE, Gravity.CENTER);
        p.alpha = 0.8f; // Android 12+: dokunuşların oyuna geçmesi için
        if (add(v, p)) {
            cross = v;
            crossView = v;
        }
    }

    void refreshCross() {
        if (crossView != null) {
            CrossView n = newCross();
            crossView.style = n.style;
            crossView.color = n.color;
            crossView.size = n.size;
            crossView.invalidate();
        }
    }

    void setCross(boolean on) {
        sp.edit().putBoolean("gm_cross", on).apply();
        if (!active) return;
        if (on && cross == null && canOverlay(c)) showCross();
        if (!on) {
            remove(cross);
            cross = null;
            crossView = null;
        }
    }

    // ================================================================ FPS / ping göstergesi

    void showHud() {
        TextView t = new TextView(c);
        t.setTextColor(Color.WHITE);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setPadding(dp(10), dp(4), dp(10), dp(4));
        GradientDrawable d = new GradientDrawable();
        d.setColor(0x8C000000);
        d.setCornerRadius(dp(12));
        t.setBackground(d);
        WindowManager.LayoutParams p = lp(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE, Gravity.TOP | Gravity.LEFT);
        p.x = dp(14);
        p.y = dp(10);
        p.alpha = 0.8f;
        hudText = t;
        updateHud();
        if (add(t, p)) hud = t;
        else hudText = null;
    }

    void setHud(boolean on) {
        sp.edit().putBoolean("gm_hud", on).apply();
        if (!active) return;
        if (on && hud == null && canOverlay(c)) showHud();
        if (!on) {
            remove(hud);
            hud = null;
            hudText = null;
        }
    }

    String fpsText() {
        return fps >= 0 ? fps + " FPS" : Math.round(refreshHz()) + " Hz";
    }

    String pingText() {
        return ping >= 0 ? ping + " ms" : "— ms";
    }

    void updateHud() {
        if (hudText == null) return;
        hudText.setText(fpsText() + "   " + pingText());
    }

    float refreshHz() {
        try {
            return wm.getDefaultDisplay().getRefreshRate();
        } catch (Exception e) {
            return 60;
        }
    }

    // ================================================================ ölçüm döngüsü

    void watch(Object who, boolean on) {
        synchronized (watchers) {
            if (on) watchers.add(who);
            else watchers.remove(who);
            if (!watchers.isEmpty() && worker == null) {
                worker = new Thread(this::loop, "air-game");
                worker.start();
            }
        }
    }

    void addListener(Runnable r) {
        listeners.add(r);
    }

    void removeListener(Runnable r) {
        listeners.remove(r);
    }

    void loop() {
        while (true) {
            synchronized (watchers) {
                if (watchers.isEmpty()) {
                    worker = null;
                    return;
                }
            }
            long now = System.currentTimeMillis();
            String g = active ? game : null;
            fps = g != null && realFpsOk(c) ? measureFps(g) : -1;
            if (g != null) android.util.Log.i("AirFps", "fps=" + fps + " layer=" + (layers == null || layers.isEmpty() ? "-" : layers.get(layerIdx % layers.size())));
            if (now - lastPing > 2000) {
                lastPing = now;
                ping = measurePing();
            }
            ui.post(() -> {
                updateHud();
                for (Runnable r : new ArrayList<>(listeners)) r.run();
            });
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    static List<String> exec(String... cmd) {
        ArrayList<String> out = new ArrayList<>();
        Process p = null;
        try {
            p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String l;
            while ((l = r.readLine()) != null) out.add(l);
            p.waitFor();
        } catch (Exception ignored) {
        } finally {
            if (p != null) p.destroy();
        }
        return out;
    }

    /** Gerçek FPS: SurfaceFlinger'dan oyunun son 1 saniyede ekrana verdiği kare sayısı (DUMP izni gerekir). */
    int measureFps(String pkg) {
        if (layers == null || layers.isEmpty()) {
            layers = findLayers(pkg);
            android.util.Log.i("AirFps", "layers " + layers);
            layerIdx = 0;
            layerMiss = 0;
            if (layers.isEmpty()) return -1;
        }
        String name = layers.get(layerIdx % layers.size());
        List<String> out = exec("dumpsys", "SurfaceFlinger", "--latency", name);
        long now = System.nanoTime();
        int n = 0, valid = 0;
        for (int i = 1; i < out.size(); i++) {
            String[] parts = out.get(i).trim().split("\\s+");
            if (parts.length < 3) continue;
            try {
                long t = Long.parseLong(parts[1]);
                if (t <= 0 || t == Long.MAX_VALUE) continue;
                valid++;
                if (now - t < 1_000_000_000L) n++;
            } catch (NumberFormatException ignored) { }
        }
        if (valid == 0) {
            layerMiss++;
            if (layerMiss >= 1) {
                layerMiss = 0;
                layerIdx++;
                if (layerIdx >= layers.size()) layers = null;
            }
            return -1;
        }
        layerMiss = 0;
        return n;
    }

    static List<String> findLayers(String pkg) {
        List<String> all = exec("dumpsys", "SurfaceFlinger", "--list");
        ArrayList<String> c = new ArrayList<>();
        for (String s : all) {
            s = s.trim();
            if (!s.contains(pkg) || s.contains("Permission Denial")) continue;
            if (s.startsWith("ActivityRecord") || s.startsWith("Task") || s.contains("Splash Screen")
                    || s.contains("InputSink") || s.contains("Background for")) continue;
            c.add(s);
        }
        Collections.sort(c, (a, b) -> score(b) - score(a));
        return c;
    }

    static int score(String s) {
        int sc = 0;
        if (s.matches("^[0-9a-f]{5,8} .*")) sc -= 5; // pencere kabı, tampon değil
        if (s.startsWith("SurfaceView")) sc += 6;
        if (s.contains("BLAST")) sc += 3;
        if (s.contains("Background")) sc -= 8;
        if (s.startsWith("ActivityRecord") || s.startsWith("Task")) sc -= 4;
        return sc;
    }

    static final Pattern PING_T = Pattern.compile("time[=<]([0-9.]+)");

    static int measurePing() {
        List<String> out = exec("ping", "-c", "1", "-W", "1", "1.1.1.1");
        for (String l : out) {
            Matcher m = PING_T.matcher(l);
            if (m.find()) {
                try {
                    return Math.round(Float.parseFloat(m.group(1)));
                } catch (Exception ignored) { }
            }
        }
        long t0 = System.nanoTime();
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress("1.1.1.1", 443), 1500);
            return (int) ((System.nanoTime() - t0) / 1_000_000L);
        } catch (Exception e) {
            return -1;
        }
    }

    // ================================================================ cihaz durumu

    static long[] ram(Context c) {
        ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        return new long[]{mi.availMem, mi.totalMem};
    }

    static float temp(Context c) {
        Intent b = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        return b == null ? 0 : b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f;
    }

    static String gb(long b) {
        return String.format(Locale.forLanguageTag("tr"), "%.1f GB", b / 1073741824f);
    }

    /** Arka plandaki uygulamaları kapatır ve boşalan belleği bildirir. */
    void boost(java.util.function.Consumer<String> done) {
        final String keep = game;
        new Thread(() -> {
            long before = ram(c)[0];
            ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
            for (String p : new ArrayList<>(launchable)) {
                if (p.equals(keep) || p.equals(c.getPackageName())) continue;
                try {
                    am.killBackgroundProcesses(p);
                } catch (Exception ignored) { }
            }
            Runtime.getRuntime().gc();
            try {
                Thread.sleep(900);
            } catch (InterruptedException ignored) { }
            long[] after = ram(c);
            long freed = after[0] - before;
            String msg = (freed > 50L * 1048576 ? String.format(Locale.forLanguageTag("tr"), "%d MB boşaldı · ", freed / 1048576) : "")
                    + gb(after[0]) + " boş";
            if (done != null) ui.post(() -> done.accept(msg));
        }).start();
    }

    // ================================================================ sessiz mod / parlaklık

    boolean dndOn() {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        return nm.getCurrentInterruptionFilter() != NotificationManager.INTERRUPTION_FILTER_ALL;
    }

    boolean setDnd(boolean on) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (!nm.isNotificationPolicyAccessGranted()) return false;
        try {
            if (on) {
                int cur = nm.getCurrentInterruptionFilter();
                if (cur == NotificationManager.INTERRUPTION_FILTER_ALL) {
                    prevFilter = cur;
                    nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY);
                    dndSet = true;
                }
            } else {
                nm.setInterruptionFilter(dndSet ? prevFilter : NotificationManager.INTERRUPTION_FILTER_ALL);
                dndSet = false;
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    boolean brightLocked() {
        try {
            return Settings.System.getInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE) == 0;
        } catch (Exception e) {
            return false;
        }
    }

    boolean lockBright(boolean on) {
        if (!Settings.System.canWrite(c)) return false;
        try {
            if (on) {
                if (!brightLocked()) {
                    Settings.System.putInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, 0);
                    brightSet = true;
                }
            } else {
                if (brightSet) Settings.System.putInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, 1);
                brightSet = false;
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ================================================================ oyun paneli

    TextView[] statV;
    Runnable statL;

    void openPanel() {
        if (panel != null || !active) return;
        FrameLayout root = new FrameLayout(c);
        root.setBackgroundColor(0x00000000);
        root.setOnClickListener(v -> closePanel());
        int sw = c.getResources().getDisplayMetrics().widthPixels;
        int w = Math.min(dp(340), (int) (sw * 0.9f));
        LinearLayout cd = new LinearLayout(c);
        cd.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xF0121620);
        bg.setCornerRadius(dp(28));
        bg.setStroke(Math.max(1, dp(0.8f)), 0x26FFFFFF);
        cd.setBackground(bg);
        cd.setClickable(true);
        cd.setElevation(dp(18));
        ScrollView sv = new ScrollView(c);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(18), dp(18), dp(18), dp(18));
        sv.addView(col);
        cd.addView(sv, new LinearLayout.LayoutParams(-1, -1));
        fillPanel(col);
        FrameLayout.LayoutParams cl = new FrameLayout.LayoutParams(w, -1, Gravity.RIGHT);
        cl.setMargins(0, dp(10), dp(10), dp(10));
        root.addView(cd, cl);
        WindowManager.LayoutParams p = lp(-1, -1, WindowManager.LayoutParams.FLAG_DIM_BEHIND, Gravity.TOP | Gravity.LEFT);
        p.dimAmount = 0.35f;
        if (!add(root, p)) return;
        panel = root;
        card = cd;
        if (handle != null) handle.setVisibility(View.INVISIBLE);
        cd.setTranslationX(w + dp(20));
        cd.animate().translationX(0).setDuration(560).setInterpolator(new Spring(0.86, 10)).start();
        statL = this::updateStats;
        addListener(statL);
        updateStats();
    }

    void closePanel() {
        if (panel == null || card == null) return;
        final View pv = panel;
        card.animate().translationX(card.getWidth() + dp(30)).setDuration(260)
                .setInterpolator(new android.view.animation.PathInterpolator(0.4f, 0f, 1f, 1f))
                .withEndAction(() -> {
                    if (panel == pv) closePanelNow();
                }).start();
    }

    void closePanelNow() {
        if (statL != null) removeListener(statL);
        statL = null;
        statV = null;
        remove(panel);
        panel = null;
        card = null;
        if (handle != null) handle.setVisibility(View.VISIBLE);
    }

    TextView tv(String s, float size, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextColor(color);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
        t.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        return t;
    }

    LinearLayout hrow() {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    GradientDrawable round(int color, float r) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(r));
        return d;
    }

    void fillPanel(LinearLayout col) {
        PackageManager pm = c.getPackageManager();
        String label = game;
        Drawable icon = null;
        try {
            ApplicationInfo ai = pm.getApplicationInfo(game, 0);
            label = pm.getApplicationLabel(ai).toString();
            icon = pm.getApplicationIcon(ai);
        } catch (Exception ignored) { }

        LinearLayout top = hrow();
        ImageView iv = new ImageView(c);
        if (icon != null) iv.setImageDrawable(icon);
        iv.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(11));
            }
        });
        iv.setClipToOutline(true);
        top.addView(iv, new LinearLayout.LayoutParams(dp(42), dp(42)));
        LinearLayout tt = new LinearLayout(c);
        tt.setOrientation(LinearLayout.VERTICAL);
        tt.setPadding(dp(12), 0, dp(8), 0);
        TextView name = tv(label, 17, Color.WHITE, true);
        name.setSingleLine(true);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tt.addView(name);
        tt.addView(tv("Air Oyun Modu", 12.5f, 0x99FFFFFF, false));
        top.addView(tt, new LinearLayout.LayoutParams(0, -2, 1f));
        Glyph x = new Glyph(c, "x", 0xCCFFFFFF, 0);
        x.setPadding(dp(4), dp(4), dp(4), dp(4));
        x.setBackground(round(0x1FFFFFFF, 16));
        x.setOnClickListener(v -> closePanel());
        top.addView(x, new LinearLayout.LayoutParams(dp(32), dp(32)));
        col.addView(top);

        // durum kutuları
        LinearLayout stats = hrow();
        stats.setPadding(0, dp(16), 0, dp(4));
        String[] lab = {"FPS", "Ping", "RAM", "Isı"};
        statV = new TextView[4];
        for (int i = 0; i < 4; i++) {
            LinearLayout b = new LinearLayout(c);
            b.setOrientation(LinearLayout.VERTICAL);
            b.setGravity(Gravity.CENTER);
            b.setPadding(0, dp(10), 0, dp(10));
            b.setBackground(round(0x14FFFFFF, 16));
            statV[i] = tv("—", 17, Color.WHITE, true);
            statV[i].setSingleLine(true);
            b.addView(statV[i]);
            TextView l = tv(lab[i], 11, 0x8CFFFFFF, false);
            b.addView(l);
            if (i == 0) l.setTag("fpslab");
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(0, -2, 1f);
            if (i > 0) bl.leftMargin = dp(8);
            stats.addView(b, bl);
        }
        col.addView(stats);

        // kısayollar
        LinearLayout grid = new LinearLayout(c);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(0, dp(12), 0, 0);
        col.addView(grid);
        final Object[][] tiles = {
                {"aim", "Nişangah", (Toggle) () -> pref("gm_cross", false), (Runnable) () -> setCross(!pref("gm_cross", false))},
                {"gauge", "FPS sayacı", (Toggle) () -> pref("gm_hud", true), (Runnable) () -> setHud(!pref("gm_hud", true))},
                {"moon", "Sessiz mod", (Toggle) this::dndOn, (Runnable) () -> {
                    if (!setDnd(!dndOn())) toast("Rahatsız Etmeyin izni gerekli (Oyunlar → İzinler)");
                }},
                {"bolt", "Hızlandır", null, (Runnable) () -> {
                    toast("Hızlandırılıyor…");
                    boost(m -> toast("Hazır · " + m));
                }},
                {"camera", "Ekran görüntüsü", null, (Runnable) () -> {
                    if (AirAccess.inst == null) {
                        toast("Oyun algılama (Erişilebilirlik) iznini aç");
                        return;
                    }
                    closePanelNow();
                    ui.postDelayed(() -> AirAccess.act(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT), 350);
                }},
                {"sun", "Parlaklık kilidi", (Toggle) this::brightLocked, (Runnable) () -> {
                    if (!lockBright(!brightLocked())) toast("Sistem ayarlarını değiştirme izni gerekli");
                }},
        };
        LinearLayout row = null;
        final ArrayList<Runnable> refreshers = new ArrayList<>();
        for (int i = 0; i < tiles.length; i++) {
            if (i % 3 == 0) {
                row = hrow();
                LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2);
                rl.topMargin = i == 0 ? 0 : dp(8);
                grid.addView(row, rl);
            }
            final Object[] t = tiles[i];
            final Toggle tg = (Toggle) t[2];
            LinearLayout tile = new LinearLayout(c);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER);
            tile.setPadding(dp(4), dp(12), dp(4), dp(10));
            final Glyph g = new Glyph(c, (String) t[0], Color.WHITE, 0);
            tile.addView(g, new LinearLayout.LayoutParams(dp(26), dp(26)));
            final TextView l = tv((String) t[1], 11.5f, 0xE6FFFFFF, false);
            l.setGravity(Gravity.CENTER);
            l.setSingleLine(true);
            l.setPadding(0, dp(6), 0, 0);
            tile.addView(l);
            final Runnable rf = () -> {
                boolean on = tg != null && tg.on();
                tile.setBackground(round(on ? 0xFFFFFFFF : 0x1AFFFFFF, 18));
                g.color = on ? 0xFF0A84FF : Color.WHITE;
                g.invalidate();
                l.setTextColor(on ? 0xFF1C1C1E : 0xE6FFFFFF);
            };
            rf.run();
            refreshers.add(rf);
            tile.setOnClickListener(v -> {
                ((Runnable) t[3]).run();
                v.animate().scaleX(0.92f).scaleY(0.92f).setDuration(90).withEndAction(() ->
                        v.animate().scaleX(1f).scaleY(1f).setDuration(320).setInterpolator(new Spring(0.55, 14)).start()).start();
                ui.postDelayed(() -> {
                    for (Runnable r : refreshers) r.run();
                }, 120);
            });
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f);
            if (i % 3 > 0) tl.leftMargin = dp(8);
            row.addView(tile, tl);
        }

        // nişangah ayarları
        TextView ch = tv("NİŞANGAH", 11.5f, 0x8CFFFFFF, true);
        ch.setLetterSpacing(0.06f);
        ch.setPadding(dp(4), dp(18), 0, dp(8));
        col.addView(ch);
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(round(0x14FFFFFF, 18));
        box.setPadding(dp(12), dp(12), dp(12), dp(12));
        col.addView(box);
        LinearLayout styles = hrow();
        final ArrayList<CrossView> previews = new ArrayList<>();
        for (int s = 0; s < 4; s++) {
            final int st = s;
            CrossView pv = new CrossView(c, s, Color.WHITE, 1);
            pv.setBackground(round(0x14FFFFFF, 12));
            pv.setOnClickListener(v -> {
                sp.edit().putInt("gm_cstyle", st).apply();
                refreshCross();
                for (int k = 0; k < previews.size(); k++)
                    previews.get(k).setBackground(round(k == st ? 0x400A84FF : 0x14FFFFFF, 12));
            });
            previews.add(pv);
            LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(0, dp(44), 1f);
            if (s > 0) pl.leftMargin = dp(8);
            styles.addView(pv, pl);
        }
        int cs = sp.getInt("gm_cstyle", 2);
        previews.get(Math.max(0, Math.min(3, cs))).setBackground(round(0x400A84FF, 12));
        box.addView(styles);
        LinearLayout colors = hrow();
        colors.setPadding(0, dp(12), 0, 0);
        final ArrayList<View> dots = new ArrayList<>();
        for (int k = 0; k < CROSS_COLORS.length; k++) {
            final int ck = k;
            View d = new View(c);
            dots.add(d);
            d.setOnClickListener(v -> {
                sp.edit().putInt("gm_ccolor", ck).apply();
                refreshCross();
                paintDots(dots);
            });
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(dp(24), dp(24));
            dl.rightMargin = dp(8);
            colors.addView(d, dl);
        }
        paintDots(dots);
        colors.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 1f));
        final String[] sizes = {"S", "M", "L"};
        final ArrayList<TextView> sz = new ArrayList<>();
        for (int k = 0; k < 3; k++) {
            final int sk = k;
            TextView t = tv(sizes[k], 13, Color.WHITE, true);
            t.setGravity(Gravity.CENTER);
            sz.add(t);
            t.setOnClickListener(v -> {
                sp.edit().putInt("gm_csize", sk).apply();
                refreshCross();
                paintSizes(sz);
            });
            LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(dp(28), dp(26));
            ll.leftMargin = dp(4);
            colors.addView(t, ll);
        }
        paintSizes(sz);
        box.addView(colors);

        TextView exit = tv("Oyun modunu kapat", 15, 0xFFFF453A, true);
        exit.setGravity(Gravity.CENTER);
        exit.setPadding(0, dp(13), 0, dp(13));
        exit.setBackground(round(0x14FFFFFF, 16));
        exit.setOnClickListener(v -> mute());
        LinearLayout.LayoutParams el = new LinearLayout.LayoutParams(-1, -2);
        el.topMargin = dp(16);
        col.addView(exit, el);
    }

    void paintDots(ArrayList<View> dots) {
        int sel = sp.getInt("gm_ccolor", 0);
        for (int k = 0; k < dots.size(); k++) {
            GradientDrawable d = new GradientDrawable();
            d.setShape(GradientDrawable.OVAL);
            d.setColor(CROSS_COLORS[k]);
            d.setStroke(dp(k == sel ? 3 : 1), k == sel ? 0xFF0A84FF : 0x33FFFFFF);
            dots.get(k).setBackground(d);
        }
    }

    void paintSizes(ArrayList<TextView> sz) {
        int sel = sp.getInt("gm_csize", 1);
        for (int k = 0; k < sz.size(); k++) sz.get(k).setBackground(round(k == sel ? 0xFF0A84FF : 0x1AFFFFFF, 9));
    }

    void updateStats() {
        if (statV == null) return;
        statV[0].setText(fps >= 0 ? String.valueOf(fps) : String.valueOf(Math.round(refreshHz())));
        View fl = card == null ? null : card.findViewWithTag("fpslab");
        if (fl instanceof TextView) ((TextView) fl).setText(fps >= 0 ? "FPS" : "Hz");
        statV[1].setText(ping >= 0 ? String.valueOf(ping) : "—");
        long[] r = ram(c);
        statV[2].setText(String.format(Locale.forLanguageTag("tr"), "%.1f", r[0] / 1073741824f));
        statV[3].setText(Math.round(temp(c)) + "°");
    }

    void toast(String s) {
        Toast.makeText(c, s, Toast.LENGTH_SHORT).show();
    }

    interface Toggle {
        boolean on();
    }
}
