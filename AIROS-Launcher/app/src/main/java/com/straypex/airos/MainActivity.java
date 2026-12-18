package com.straypex.airos;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.StateListAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.ActivityOptions;
import android.app.AlertDialog;
import android.app.SearchManager;
import android.app.WallpaperManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.LauncherActivityInfo;
import android.content.pm.LauncherApps;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Matrix;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.UserHandle;
import android.os.UserManager;
import android.provider.AlarmClock;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.animation.OvershootInterpolator;
import android.view.animation.PathInterpolator;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextClock;
import android.widget.TextView;
import android.widget.Toast;

import android.content.pm.ActivityInfo;
import android.content.pm.PackageInfo;
import android.widget.Space;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.math.BigDecimal;
import java.math.MathContext;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.Collator;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public class MainActivity extends Activity {

    static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
    static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;
    static final int MAX_DOCK = 4, REQ_HOME = 11, REQ_LOCK = 12;
    static final int ACCENT = 0xFF0A84FF, GREEN = 0xFF34C759, RED = 0xFFFF453A;

    static class AppItem {
        String label, norm, key, pkg;
        ComponentName cn;
        UserHandle user;
        Bitmap bmp;
        long installed;
        String internal;
        int cat = 5;
    }

    static final String[] CATS = {"Oyunlar", "Sosyal", "Medya", "Üretkenlik", "Araçlar", "Diğer"};
    static final String[] GAME_K = {"game", "roblox", "mojang", "minecraft", "supercell", "pubg", "tencent.ig", "activision",
            "epicgames", "gameloft", "miniclip", "rockstar", "com.king.", "nintendo", "riotgames", "brawl", "clash",
            "subway", "kiloo", "garena", "freefire", "mobile.legends", "moonton", "genshin", "hoyoverse", "mihoyo",
            "zynga", "rovio", "ubisoft", "netmarble", "nexon", "outfit7", "voodoo", "ketchapp", "playrix", "stumble",
            "kitkagames", "chess", "sudoku", "puzzle", "valorant", "fortnite", "among", "innersloth", "oyun"};
    static final String[] SOC_K = {"whatsapp", "telegram", "instagram", "discord", "snapchat", "twitter", "facebook",
            "messenger", "orca", "signal", "messaging", "mms", "dialer", "contacts", "messages", "phone", "telefon",
            "kişiler", "mesaj", "reddit", "threads", "linkedin", "viber", "wechat", "bip"};
    static final String[] MED_K = {"youtube", "spotify", "netflix", "music", "müzik", "camera", "kamera", "gallery",
            "galeri", "photos", "fotoğraf", "video", "tiktok", "musically", "twitch", "disney", "primevideo", "vlc",
            "mxtech", "soundcloud", "shazam", "capcut", "lightroom", "snapseed", "exoplayer", "blutv", "exxen", "gain"};
    static final String[] PRO_K = {"docs", "drive", "office", "notion", "mail", "outlook", "calendar", "takvim", "keep",
            "notes", "notlar", "calc", "hesap", "maps", "harita", "translate", "çeviri", "chrome", "browser", "firefox",
            "com.opera", "emmx", "airos.web", "classroom", "zoom", "meet", "teams", "slack", "trello", "pdf", "wps",
            "scanner", "yandex", "duckduckgo"};
    static final String[] TOOL_K = {"settings", "ayarlar", "clock", "saat", "files", "dosya", "vending", "weather",
            "hava", "voice", "assistant", "googlequicksearch", "security", "cleaner", "tmoble", "simtoolkit"};

    static boolean hasAny(String k, String[] words) {
        for (String w : words) if (k.contains(w)) return true;
        return false;
    }

    @SuppressWarnings("deprecation")
    static int categorize(android.content.pm.ApplicationInfo ai, String pkg, String label) {
        String k = (pkg + " " + label).toLowerCase(Locale.ROOT);
        int c = ai != null ? ai.category : -1;
        if (c == android.content.pm.ApplicationInfo.CATEGORY_GAME
                || (ai != null && (ai.flags & android.content.pm.ApplicationInfo.FLAG_IS_GAME) != 0)
                || hasAny(k, GAME_K)) return 0;
        if (c == android.content.pm.ApplicationInfo.CATEGORY_SOCIAL || hasAny(k, SOC_K)) return 1;
        if (c == android.content.pm.ApplicationInfo.CATEGORY_AUDIO || c == android.content.pm.ApplicationInfo.CATEGORY_VIDEO
                || c == android.content.pm.ApplicationInfo.CATEGORY_IMAGE || hasAny(k, MED_K)) return 2;
        if (c == android.content.pm.ApplicationInfo.CATEGORY_PRODUCTIVITY || c == android.content.pm.ApplicationInfo.CATEGORY_NEWS
                || c == android.content.pm.ApplicationInfo.CATEGORY_MAPS || hasAny(k, PRO_K)) return 3;
        if ((ai != null && (ai.flags & android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0) || hasAny(k, TOOL_K)) return 4;
        return 5;
    }

    int layoutMode, wallSource, launchAnim;
    Widgets widgets;
    Panels panels, ovPanels;
    static MainActivity inst;
    Browser webCache;
    View webCacheView;
    AirSettings airSet;
    FrameLayout folderLayer;
    boolean folderOpen, splashShown;
    static final String[] DUP = {"com.miui.calculator", "com.android.calculator2", "com.google.android.calculator",
            "com.sec.android.app.popupcalculator", "com.coloros.calculator", "com.miui.notes", "com.mi.globalbrowser",
            "com.android.browser", "com.miui.browser", "com.heytap.browser", "com.sec.android.app.sbrowser"};

    static boolean isDup(String pkg) {
        for (String d : DUP) if (d.equals(pkg)) return true;
        return false;
    }

    int dialogTheme() {
        return light ? android.R.style.Theme_DeviceDefault_Light_Dialog_Alert : android.R.style.Theme_DeviceDefault_Dialog_Alert;
    }
    boolean parallaxOn, realBlur, permPending;
    LaunchView launchView;
    View launchFrom;
    Object colorsListener;
    final ArrayList<Glass.Panel> pagePanels = new ArrayList<>();

    int iconStyle, theme;
    boolean pendingIncog;
    String pendingUrl;
    boolean navPending, light = true, interceptSettings;
    int FG = 0xFF000000, FG2 = 0x8C000000, FG3 = 0x4D000000, CARD = 0xFFFFFFFF, LINE = 0x1F000000;
    Glass.Panel searchField;
    ImageView searchIcon;
    Browser browser;
    View imeView;
    int imeExtra;
    String appOpen;
    FrameLayout appLayer, notesBox;
    Glass.Panel appPanel;
    View appFrom;
    RectF appRect;
    final HashMap<String, View> sectionViews = new HashMap<>();
    final HashMap<String, View> iconViews = new HashMap<>();
    // hesap makinesi durumu
    String cCur = "0";
    double cAcc = 0;
    char cOp = 0;
    boolean cFresh, cHasAcc;
    TextView cDisp, cAc;
    final HashMap<Character, TextView> cOps = new HashMap<>();

    final Locale TR = new Locale("tr", "TR");
    final ArrayList<AppItem> apps = new ArrayList<>();
    final HashMap<String, AppItem> byKey = new HashMap<>();
    final ArrayList<Glass.Panel> glassList = new ArrayList<>();
    final ExecutorService bg = Executors.newSingleThreadExecutor();
    final Handler ui = new Handler(Looper.getMainLooper());
    final Runnable reloadR = this::loadApps;
    final Runnable wallR = () -> {
        loadWallpaper();
        if (iconStyle == Icons.AIROS) loadApps();
    };
    final Paint wallPaint = new Paint(Paint.FILTER_BITMAP_FLAG);

    SharedPreferences sp;
    LauncherApps la;
    UserManager um;
    LauncherApps.Callback cb;
    ArrayList<String> dockL, hidden;
    int cols, rows, iconDp, sortMode, blurLvl, glassLvl, wall, lockWall, lockDim;
    int iconPx, insT, insB, insIme, parallax, openDir = 1;
    boolean labels, widget, lockBlur, launched, settingsOpen, menuOpen;
    String query = "";

    Root root;
    FrameLayout homeLayer, searchLayer, menuLayer, settingsLayer;
    Pager pager;
    Glass.Panel dots, dock, searchBg, menu, sheet, widgetPanel;
    LinearLayout dotsRow, dockRow, searchCol, settingsCol;
    ScrollView settingsScroll;
    EditText search;
    TextView searchTitle;
    GridView grid;
    AppAdapter adapter;
    ImageView lockPreview;
    ColorDrawable menuDim, settingsDim;
    View menuAnchor;

    Bitmap wallBmp;
    float wallOff = 0f, sProg = 0f;
    ValueAnimator anim;

    // ================================================================== yaşam döngüsü

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        AirCrash.install(this);
        inst = this;
        sp = getSharedPreferences("airos", MODE_PRIVATE);
        la = (LauncherApps) getSystemService(Context.LAUNCHER_APPS_SERVICE);
        um = (UserManager) getSystemService(Context.USER_SERVICE);
        readPrefs();
        parallax = parallaxOn ? dp(36) : 0;
        widgets = new Widgets(this);
        airSet = new AirSettings(this);
        setupWindow();
        buildUi();
        setContentView(root);
        if (Build.VERSION.SDK_INT < 30) {
            root.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
        cb = new LauncherApps.Callback() {
            @Override public void onPackageRemoved(String p, UserHandle u) { reload(); }
            @Override public void onPackageAdded(String p, UserHandle u) { reload(); }
            @Override public void onPackageChanged(String p, UserHandle u) { reload(); }
            @Override public void onPackagesAvailable(String[] p, UserHandle u, boolean r) { reload(); }
            @Override public void onPackagesUnavailable(String[] p, UserHandle u, boolean r) { reload(); }
        };
        la.registerCallback(cb, ui);
        applyWallSource();
        if (Build.VERSION.SDK_INT >= 27) {
            WallpaperManager.OnColorsChangedListener l = (colors, which) -> {
                if (wallSource == 0 && (which & WallpaperManager.FLAG_SYSTEM) != 0) {
                    ui.removeCallbacks(wallR);
                    ui.postDelayed(wallR, 500);
                }
            };
            colorsListener = l;
            try { WallpaperManager.getInstance(this).addOnColorsChangedListener(l, ui); } catch (Exception ignored) { }
        }
        loadApps();
        showBootSplash();
        handleDemo(getIntent());
        final String crash = sp.getString("crash", null);
        if (crash != null) {
            sp.edit().remove("crash").apply();
            ui.postDelayed(() -> showCrash(crash), 3200);
        }
    }

    /** Air OS açılış ekranı: logo + dönen çember. */
    /** Açılış animasyonu: telefon yeniden başlayınca HyperOS animasyonundan sonra bir kere oynar. */
    boolean firstSinceBoot() {
        int bc = Settings.Global.getInt(getContentResolver(), Settings.Global.BOOT_COUNT, -1);
        if (bc < 0) return android.os.SystemClock.elapsedRealtime() < 5 * 60_000L && !splashShown;
        if (sp.getInt("bootSeen", -2) == bc) return false;
        sp.edit().putInt("bootSeen", bc).apply();
        return true;
    }

    void showCrash(final String crash) {
        if (isFinishing()) return;
        new AlertDialog.Builder(this, dialogTheme())
                .setTitle("Air OS bir hatayla kapandı")
                .setMessage("Hatayı kopyalayıp gönderirsen düzeltebilirim.\n\n" + (crash.length() > 900 ? crash.substring(0, 900) + "…" : crash))
                .setPositiveButton("Kopyala", (d, w) -> {
                    android.content.ClipboardManager cb = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    cb.setPrimaryClip(android.content.ClipData.newPlainText("Air OS hata", crash));
                    toast("Hata kopyalandı");
                })
                .setNegativeButton("Kapat", null)
                .show();
    }

    void showBootSplash() {
        if (splashShown || !firstSinceBoot()) return;
        playBoot();
    }

    void playBoot() {
        splashShown = true;
        final BootView bv = new BootView(this);
        bv.setClickable(true);
        root.addView(bv, new FrameLayout.LayoutParams(MATCH, MATCH));
        homeLayer.setScaleX(1.12f);
        homeLayer.setScaleY(1.12f);
        homeLayer.setAlpha(0f);
        ValueAnimator va = ValueAnimator.ofFloat(0f, 1f);
        va.setDuration(2700);
        va.setInterpolator(null);
        va.addUpdateListener(a -> {
            bv.t = (float) a.getAnimatedValue();
            bv.invalidate();
        });
        va.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                bv.animate().alpha(0f).scaleX(1.06f).scaleY(1.06f).setDuration(460)
                        .setInterpolator(new PathInterpolator(0.4f, 0f, 0.2f, 1f))
                        .withEndAction(() -> root.removeView(bv)).start();
                homeLayer.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(620)
                        .setInterpolator(new PathInterpolator(0.2f, 0.9f, 0.25f, 1f))
                        .withEndAction(MainActivity.this::invalidateGlass).start();
            }
        });
        va.start();
    }

    static float clamp01(float v) {
        return v < 0 ? 0 : v > 1 ? 1 : v;
    }

    static float easeOut(float v) {
        v = clamp01(v);
        return 1f - (1f - v) * (1f - v) * (1f - v);
    }

    class BootView extends View {
        float t;
        final Bitmap logo = BitmapFactory.decodeResource(getResources(), R.drawable.air_logo);
        final Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        final Paint gp = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint shp = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint barP = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();

        BootView(Context c) {
            super(c);
            shp.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_ATOP));
        }

        @Override
        protected void onDraw(Canvas c) {
            c.drawColor(Color.BLACK);
            if (logo == null) return;
            float w = getWidth(), h = getHeight();
            float in = easeOut(t / 0.28f);
            float lw = dp(230) * (0.86f + 0.14f * in);
            float lh = lw * logo.getHeight() / logo.getWidth();
            float cx = w / 2f, cy = h / 2f - dp(20);
            r.set(cx - lw / 2, cy - lh / 2, cx + lw / 2, cy + lh / 2);

            // arka parıltı
            float pulse = 0.75f + 0.25f * (float) Math.sin(t * Math.PI * 3);
            float ga = in * pulse * (1f - clamp01((t - 0.85f) / 0.15f) * 0.5f);
            gp.setShader(new android.graphics.RadialGradient(cx, cy, dp(200),
                    new int[]{Color.argb((int) (110 * ga), 40, 110, 255), Color.argb((int) (40 * ga), 90, 70, 255), 0},
                    new float[]{0f, 0.55f, 1f}, android.graphics.Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, dp(200), gp);

            // logo + ışık süpürmesi
            int sc = c.saveLayer(r, null);
            bp.setAlpha((int) (255 * in));
            c.drawBitmap(logo, null, r, bp);
            float sw = clamp01((t - 0.32f) / 0.38f);
            if (sw > 0f && sw < 1f) {
                float x = r.left - lw * 0.4f + (lw * 1.8f) * sw;
                shp.setShader(new android.graphics.LinearGradient(x - dp(60), 0, x + dp(60), dp(40),
                        new int[]{0, 0xCCFFFFFF, 0}, null, android.graphics.Shader.TileMode.CLAMP));
                c.drawRect(r, shp);
            }
            c.restoreToCount(sc);

            // yükleme çubuğu
            float ba = clamp01((t - 0.2f) / 0.2f);
            float bw = dp(130), bh = dp(3.5f), by = r.bottom + dp(64);
            barP.setColor(Color.argb((int) (40 * ba), 255, 255, 255));
            r.set(cx - bw / 2, by, cx + bw / 2, by + bh);
            c.drawRoundRect(r, bh / 2, bh / 2, barP);
            float pr = easeOut(clamp01((t - 0.22f) / 0.74f));
            barP.setColor(Color.argb((int) (230 * ba), 255, 255, 255));
            r.set(cx - bw / 2, by, cx - bw / 2 + bw * pr, by + bh);
            c.drawRoundRect(r, bh / 2, bh / 2, barP);
        }
    }

    /** Ekran görüntüsü otomasyonu için: am start --ei iconStyle 2 --es open notes ... */
    void handleDemo(Intent it) {
        if (it == null) return;
        if (it.hasExtra("iconStyle")) {
            iconStyle = it.getIntExtra("iconStyle", 1);
            sp.edit().putInt("iconStyle", iconStyle).apply();
            loadApps();
        }
        if (it.hasExtra("layout")) {
            layoutMode = it.getIntExtra("layout", 0);
            sp.edit().putInt("layout", layoutMode).apply();
            pager.page = 0;
            buildHome();
        }
        if (it.hasExtra("wallSrc")) {
            wallSource = it.getIntExtra("wallSrc", 0);
            if (it.hasExtra("wall")) wall = it.getIntExtra("wall", 7);
            sp.edit().putInt("wallSrc", wallSource).putInt("wall", wall).apply();
            applyWallSource();
            loadWallpaper();
        }
        if (it.hasExtra("theme")) {
            theme = it.getIntExtra("theme", 0);
            sp.edit().putInt("theme", theme).apply();
            applyTheme();
            buildHome();
        }
        if (it.getBooleanExtra("seedNotes", false)) {
            try {
                JSONArray j = notes();
                long now = System.currentTimeMillis();
                String[] demo = {"Video fikirleri\nMinecraft texture pack incelemesi, Roblox güncelleme videosu",
                        "Alışveriş\nKulaklık, mousepad"};
                for (String t : demo) {
                    JSONObject o = new JSONObject();
                    o.put("t", t);
                    o.put("d", now -= 3600000L * 5);
                    j.put(o);
                }
                saveNotes(j);
            } catch (Exception ignored) { }
        }
        final String o = it.getStringExtra("open");
        final String to = it.getStringExtra("scrollTo");
        final String keys = it.getStringExtra("keys");
        if (o == null) return;
        ui.postDelayed(() -> {
            if (o.equals("settings")) {
                openSettings();
                String pg = it.getStringExtra("page");
                if (pg != null) airSet.push(pg);
                if (to != null) ui.postDelayed(() -> {
                    View v = sectionViews.get(to);
                    if (v == null) for (String key2 : sectionViews.keySet()) if (key2.startsWith(to)) v = sectionViews.get(key2);
                    if (v != null && settingsScroll != null) settingsScroll.smoothScrollTo(0, v.getTop() - dp(8));
                }, 800);
            } else if (o.equals("cc") || o.equals("notif")) {
                panels.prepare(o.equals("cc") ? Panels.CC : Panels.NOTIF);
                panels.animateTo(1f, 0f);
            } else if (o.equals("boot")) {
                playBoot();
            } else if (o.equals("emu")) {
                AppItem wa = byKey.get("airos:web");
                if (wa != null) {
                    openInternal(wa, null);
                    ui.postDelayed(() -> { if (browser != null) browser.openEmu(); }, 900);
                }
            } else if (o.equals("immersive")) {
                if (Build.VERSION.SDK_INT >= 30 && getWindow().getInsetsController() != null) {
                    getWindow().getInsetsController().setSystemBarsBehavior(android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                    getWindow().getInsetsController().hide(android.view.WindowInsets.Type.systemBars());
                    ui.postDelayed(() -> getWindow().getInsetsController().show(android.view.WindowInsets.Type.systemBars()), 6000);
                }
            } else if (o.equals("split")) {
                openSplit();
            } else if (o.equals("gm")) {
                final String gp = it.getStringExtra("gpkg");
                sp.edit().putBoolean("gm_cross", true).putBoolean("gm_hud", true).apply();
                GameBoost.games.add(gp);
                Intent li = getPackageManager().getLaunchIntentForPackage(gp);
                if (li != null) safeStart(li);
                final GameBoost gb = GameBoost.get(this);
                gb.start(gp);
                if (!it.getBooleanExtra("nopanel", false)) {
                    ui.postDelayed(gb::openPanel, 2500);
                    ui.postDelayed(gb::closePanel, 8500);
                }
            } else if (o.equals("nav")) {
                openNavSettings(1);
            } else if (o.equals("syssettings")) {
                AppItem ss = null;
                for (AppItem x : apps) if ("com.android.settings".equals(x.pkg)) ss = x;
                if (ss != null) launch(ss, iconViews.get(ss.key));
            } else if (o.equals("web")) {
                openWeb(it.getStringExtra("url"), it.getBooleanExtra("incog", false));
            } else {
                AppItem a = byKey.get("airos:" + o);
                if (a != null) openInternal(a, iconViews.get(a.key));
                if (keys != null) {
                    for (int k = 0; k < keys.length(); k++) {
                        char ch = keys.charAt(k);
                        final String key = ch == 'x' ? "×" : ch == '/' ? "÷" : ch == '-' ? "−" : ch == '.' ? "," : String.valueOf(ch);
                        ui.postDelayed(() -> cPress(key), 700 + k * 120L);
                    }
                }
            }
        }, 900);
    }

    void readPrefs() {
        dockL = getList("dock");
        hidden = new ArrayList<>();
        cols = 4;
        rows = 6;
        iconDp = 66;
        sortMode = sp.getInt("sort", 0);
        blurLvl = 10;
        glassLvl = 40;
        wall = sp.getInt("wall", 7);
        lockWall = sp.getInt("lockWall", -2);
        lockDim = 0;
        labels = true;
        widget = sp.getBoolean("widget", true);
        lockBlur = false;
        iconStyle = sp.getInt("iconStyle", 1);
        layoutMode = sp.getInt("layout", 0);
        wallSource = sp.getInt("wallSrc", 0);
        launchAnim = 0;
        parallaxOn = false;
        theme = sp.getInt("theme", 1);
        interceptSettings = true;
        iconPx = dp(iconDp);
        applyTheme();
    }

    int glassTint() {
        return light ? 60 + glassLvl * 12 / 10 : 8 + glassLvl * 6 / 10;
    }

    /** Açık (beyaz, iOS gibi) ya da koyu tema renklerini uygular. */
    void applyTheme() {
        light = theme == 0;
        FG = light ? 0xFF000000 : Color.WHITE;
        FG2 = light ? 0x8C000000 : 0x8CFFFFFF;
        FG3 = light ? 0x4D000000 : 0x66FFFFFF;
        CARD = light ? 0xFFFFFFFF : 0x1FFFFFFF;
        LINE = light ? 0x1F000000 : 0x1AFFFFFF;
        Glass.tintAlpha = glassTint();
        if (dock != null) {
            int d = light ? 0 : 0x1A000000;
            dock.dark = d;
            dots.dark = d;
            searchField.dark = light ? 0x0D000000 : d;
            searchBg.dark = light ? 0x14FFFFFF : 0x66000000;
            search.setTextColor(FG);
            search.setHintTextColor(FG2);
            searchTitle.setTextColor(FG);
            if (searchIcon.getDrawable() != null) searchIcon.getDrawable().setTint(FG2);
            adapter.notifyDataSetChanged();
            invalidateGlass();
        }
    }

    void setLightBars(boolean on) {
        if (Build.VERSION.SDK_INT >= 30) {
            android.view.WindowInsetsController c = getWindow().getInsetsController();
            if (c != null) {
                int mask = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                c.setSystemBarsAppearance(on ? mask : 0, mask);
            }
        } else {
            View d = getWindow().getDecorView();
            int f = d.getSystemUiVisibility();
            int mask = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            d.setSystemUiVisibility(on ? (f | mask) : (f & ~mask));
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        removeLaunchView();
        if (panels != null && panels.isOpen()) panels.closeNow();
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] res) {
        super.onRequestPermissionsResult(req, perms, res);
        if (req == Widgets.REQ_CAL) widgets.showCalendar();
        else if (req == 7) loadWallpaper();
        refreshSettings();
    }

    @Override
    protected void onResume() {
        super.onResume();
        GameBoost.get(this).home();
        if ("games".equals(appOpen)) fillGames();
        removeLaunchView();
        if (folderOpen) closeFolder(false);
        widgets.refreshWeather(false);
        widgets.showCalendar();
        if (settingsOpen) refreshSettings();
        if (permPending) {
            permPending = false;
            loadWallpaper();
            refreshSettings();
        }
        if (navPending) {
            navPending = false;
            refreshSettings();
        }
        if (launched) {
            launched = false;
            if (sortMode == 2) buildHome();
            homeLayer.animate().cancel();
            homeLayer.setScaleX(1.08f);
            homeLayer.setScaleY(1.08f);
            homeLayer.setAlpha(0.2f);
            homeLayer.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(420)
                    .setInterpolator(new PathInterpolator(0.2f, 0.9f, 0.25f, 1f))
                    .withEndAction(this::invalidateGlass).start();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (inst == this) inst = null;
        ui.removeCallbacksAndMessages(null);
        try { la.unregisterCallback(cb); } catch (Exception ignored) { }
        if (Build.VERSION.SDK_INT >= 27 && colorsListener != null) {
            try { WallpaperManager.getInstance(this).removeOnColorsChangedListener((WallpaperManager.OnColorsChangedListener) colorsListener); } catch (Exception ignored) { }
        }
        bg.shutdown();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        hideKb();
        if (menuOpen) dismissMenu();
        if (folderOpen) closeFolder(false);
        if (panels.isOpen()) panels.closeNow();
        if (appOpen != null) closeInternal();
        else if (settingsOpen) closeSettings();
        else if (sProg > 0f) animateSearch(0f, 0f);
        else pager.setPage(0, true);
        final String ao = intent.getStringExtra("airOpen");
        if (ao != null) ui.postDelayed(() -> {
            AppItem a = byKey.get("airos:" + ao);
            if (a != null && appOpen == null) openInternal(a, iconViews.get(a.key));
        }, 450);
        handleDemo(intent);
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        if (browser != null && browser.exitFullscreen()) return;
        if (menuOpen) dismissMenu();
        else if (panels.isOpen()) panels.close();
        else if (folderOpen) closeFolder(true);
        else if (settingsOpen && airSet.pop()) { }
        else if (appOpen != null) {
            if ("notes".equals(appOpen) && notesBox != null && notesBox.getTag() != null) showNotesList();
            else if ("web".equals(appOpen) && browser != null && browser.back()) { }
            else closeInternal();
        }
        else if (settingsOpen) closeSettings();
        else if (sProg > 0f) animateSearch(0f, 0f);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == Browser.REQ_FILE) {
            Browser br = browser != null ? browser : webCache;
            if (br != null) br.onFile(res, data);
            return;
        }
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        if (req != REQ_HOME && req != REQ_LOCK) return;
        final Uri uri = data.getData();
        final boolean lock = req == REQ_LOCK;
        final int sw = root.getWidth(), sh = root.getHeight();
        final int tw = lock ? sw : sw + parallax;
        toast("Resim hazırlanıyor…");
        bg.execute(() -> {
            try {
                if (!lock && wallSource == 0) {
                    Bitmap sys = crop(readImage(uri, sw, sh), sw, sh);
                    ui.post(() -> setSystemWall(sys, -1));
                    return;
                }
                Bitmap out = crop(readImage(uri, tw, sh), tw, sh);
                FileOutputStream fo = new FileOutputStream(new File(getFilesDir(), lock ? "lock.jpg" : "home.jpg"));
                out.compress(Bitmap.CompressFormat.JPEG, 92, fo);
                fo.close();
                ui.post(() -> {
                    if (lock) {
                        lockWall = -1;
                        sp.edit().putInt("lockWall", -1).apply();
                    } else {
                        wall = -1;
                        sp.edit().putInt("wall", -1).apply();
                        loadWallpaper();
                        if (iconStyle == Icons.AIROS) loadApps();
                    }
                    refreshSettings();
                });
            } catch (Exception e) {
                ui.post(() -> toast("Resim açılamadı"));
            }
        });
    }

    // ================================================================== pencere & arayüz

    void setupWindow() {
        Window w = getWindow();
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= 29) {
            w.setNavigationBarContrastEnforced(false);
            w.setStatusBarContrastEnforced(false);
        }
        if (Build.VERSION.SDK_INT >= 30) w.setDecorFitsSystemWindows(false);
    }

    @SuppressWarnings("deprecation")
    void buildUi() {
        root = new Root(this);
        root.setFocusable(true);
        root.setFocusableInTouchMode(true);
        Glass.origin = root;

        homeLayer = new FrameLayout(this);
        pager = new Pager(this);
        pager.listener = new Pager.Listener() {
            @Override public void onScroll(float pos) { onPagerScroll(pos); }
            @Override public void onLongPress() {
                root.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                openSettings();
            }
        };
        homeLayer.addView(pager, new FrameLayout.LayoutParams(MATCH, MATCH));

        dots = new Glass.Panel(this, dp(11));
        dotsRow = new LinearLayout(this);
        dotsRow.setGravity(Gravity.CENTER);
        dotsRow.setPadding(dp(9), 0, dp(9), 0);
        dots.addView(dotsRow, new FrameLayout.LayoutParams(WRAP, MATCH, Gravity.CENTER));
        homeLayer.addView(dots, new FrameLayout.LayoutParams(WRAP, dp(22), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));

        dock = new Glass.Panel(this, dp(34));
        dockRow = new LinearLayout(this);
        dockRow.setGravity(Gravity.CENTER_VERTICAL);
        dockRow.setPadding(dp(6), 0, dp(6), 0);
        dock.addView(dockRow, new FrameLayout.LayoutParams(MATCH, MATCH));
        homeLayer.addView(dock, new FrameLayout.LayoutParams(MATCH, dp(90), Gravity.BOTTOM));

        glassList.add(dots);
        glassList.add(dock);
        root.addView(homeLayer, new FrameLayout.LayoutParams(MATCH, MATCH));
        panels = new Panels(this);
        root.addView(panels.layer, new FrameLayout.LayoutParams(MATCH, MATCH));
        AirNotifService.onChange = () -> {
            if (panels != null) panels.notifChanged();
            if (ovPanels != null) ovPanels.notifChanged();
        };

        buildSearch();

        menuLayer = new FrameLayout(this);
        menuLayer.setVisibility(View.GONE);
        menuLayer.setClickable(true);
        menuDim = new ColorDrawable(0x59000000);
        menuDim.setAlpha(0);
        menuLayer.setBackground(menuDim);
        menuLayer.setOnClickListener(x -> dismissMenu());
        root.addView(menuLayer, new FrameLayout.LayoutParams(MATCH, MATCH));

        appLayer = new FrameLayout(this) {
            @Override
            public boolean dispatchTouchEvent(MotionEvent e) {
                // kapanırken dokunuşlar ana ekrana geçsin
                if (appOpen == null) return false;
                return super.dispatchTouchEvent(e);
            }
        };
        appLayer.setVisibility(View.GONE);
        appLayer.setClickable(true);
        root.addView(appLayer, root.indexOfChild(menuLayer), new FrameLayout.LayoutParams(MATCH, MATCH));

        settingsLayer = new FrameLayout(this);
        settingsLayer.setVisibility(View.GONE);
        settingsLayer.setClickable(true);
        settingsDim = new ColorDrawable(0x80000000);
        settingsDim.setAlpha(0);
        settingsLayer.setBackground(settingsDim);
        root.addView(settingsLayer, new FrameLayout.LayoutParams(MATCH, MATCH));

        root.setOnApplyWindowInsetsListener((vw, ins) -> {
            insT = ins.getSystemWindowInsetTop();
            insB = ins.getSystemWindowInsetBottom();
            insIme = 0;
            if (Build.VERSION.SDK_INT >= 30) {
                Insets sys = ins.getInsets(WindowInsets.Type.systemBars());
                Insets ime = ins.getInsets(WindowInsets.Type.ime());
                insT = sys.top;
                insB = sys.bottom;
                insIme = ime.bottom;
            }
            applyInsets();
            return ins;
        });
        applyInsets();
    }

    void applyInsets() {
        layoutHome();
        if (browser != null && browser.col != null)
            browser.col.setPadding(0, insT, 0, Math.max(insB, insIme));
        if (imeView != null)
            imeView.setPadding(imeView.getPaddingLeft(), imeView.getPaddingTop(), imeView.getPaddingRight(), Math.max(insB, insIme) + imeExtra);
        searchCol.setPadding(0, insT + dp(14), 0, 0);
        grid.setPadding(dp(8), dp(4), dp(8), Math.max(insB, insIme) + dp(16));
    }

    void layoutHome() {
        int dockH = iconPx + dp(30);
        FrameLayout.LayoutParams dl = (FrameLayout.LayoutParams) dock.getLayoutParams();
        dl.height = dockH;
        dl.leftMargin = dl.rightMargin = dp(12);
        dl.bottomMargin = insB + dp(10);
        dock.setLayoutParams(dl);
        FrameLayout.LayoutParams tl = (FrameLayout.LayoutParams) dots.getLayoutParams();
        tl.bottomMargin = insB + dp(10) + dockH + dp(12);
        dots.setLayoutParams(tl);
        FrameLayout.LayoutParams pl = (FrameLayout.LayoutParams) pager.getLayoutParams();
        pl.topMargin = insT + dp(10);
        pl.bottomMargin = tl.bottomMargin + dp(22) + dp(8);
        pager.setLayoutParams(pl);
    }

    // ================================================================== duvar kâğıdı & cam

    void applyWallSource() {
        Window win = getWindow();
        if (wallSource == 0) {
            win.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER);
            win.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        } else {
            win.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER);
            win.setBackgroundDrawable(new ColorDrawable(Color.BLACK));
        }
        if (root != null) root.invalidate();
    }

    /** Telefonun duvar kâğıdı: cam bulanıklığı için resmi elde etmeye çalışır. */
    void loadSystemWallpaper(final int w, final int h) {
        bg.execute(() -> {
            WallpaperManager wm = WallpaperManager.getInstance(this);
            Bitmap src = null;
            boolean real = false;
            try {
                if (Build.VERSION.SDK_INT >= 24 && wm.getWallpaperId(WallpaperManager.FLAG_SYSTEM) == sp.getInt("ownWallId", -99)) {
                    src = decodeScaled(new File(getFilesDir(), "home_sys.jpg"), w, h);
                    real = src != null;
                }
            } catch (Exception ignored) { }
            if (src == null) {
                try {
                    Drawable d = wm.getDrawable();
                    if (d != null) {
                        int iw = Math.max(1, d.getIntrinsicWidth()), ih = Math.max(1, d.getIntrinsicHeight());
                        float sc = Math.min(1f, (h * 1.2f) / ih);
                        Bitmap full = Bitmap.createBitmap(Math.max(1, (int) (iw * sc)), Math.max(1, (int) (ih * sc)), Bitmap.Config.ARGB_8888);
                        Canvas c = new Canvas(full);
                        d.setBounds(0, 0, full.getWidth(), full.getHeight());
                        d.draw(c);
                        src = full;
                        real = true;
                    }
                } catch (Throwable ignored) { }
            }
            Bitmap out;
            if (src != null) {
                float s = h / (float) src.getHeight();
                int sw = Math.max(w, Math.round(src.getWidth() * s));
                out = crop(src, sw, h);
            } else {
                int[] k = {0xFF3A4A6B, 0xFF6FA2FF, 0xFFF59BC6, 0xFF9C8CFF};
                if (Build.VERSION.SDK_INT >= 27) {
                    try {
                        android.app.WallpaperColors wc = wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM);
                        if (wc != null) {
                            int p = wc.getPrimaryColor().toArgb();
                            int s2 = wc.getSecondaryColor() != null ? wc.getSecondaryColor().toArgb() : p;
                            int t3 = wc.getTertiaryColor() != null ? wc.getTertiaryColor().toArgb() : s2;
                            k = new int[]{p, s2, t3, p};
                        }
                    } catch (Throwable ignored) { }
                }
                out = Wallpapers.makeColors(k, w, h);
            }
            final Bitmap fo = out;
            final boolean fr = real;
            ui.post(() -> {
                wallBmp = fo;
                realBlur = fr;
                rebuildBlur();
                onPagerScroll(pager.getScrollX() / (float) Math.max(1, pager.getWidth()));
                root.invalidate();
                invalidateGlass();
            });
        });
    }

    void setSystemWall(final Bitmap b, final int choice) {
        toast("Duvar kâğıdı ayarlanıyor…");
        bg.execute(() -> {
            try {
                WallpaperManager wm = WallpaperManager.getInstance(this);
                wm.setBitmap(b, null, true, WallpaperManager.FLAG_SYSTEM);
                FileOutputStream fo = new FileOutputStream(new File(getFilesDir(), "home_sys.jpg"));
                b.compress(Bitmap.CompressFormat.JPEG, 92, fo);
                fo.close();
                int id = Build.VERSION.SDK_INT >= 24 ? wm.getWallpaperId(WallpaperManager.FLAG_SYSTEM) : -1;
                sp.edit().putInt("ownWallId", id).putInt("sysChoice", choice).apply();
                ui.post(() -> {
                    loadWallpaper();
                    if (iconStyle == Icons.AIROS) loadApps();
                    refreshSettings();
                    toast("Telefonun duvar kâğıdı değişti ✓");
                });
            } catch (Exception e) {
                ui.post(() -> toast("Duvar kâğıdı ayarlanamadı"));
            }
        });
    }

    int sysChoice() {
        try {
            if (Build.VERSION.SDK_INT >= 24 && WallpaperManager.getInstance(this).getWallpaperId(WallpaperManager.FLAG_SYSTEM) == sp.getInt("ownWallId", -99))
                return sp.getInt("sysChoice", -3);
        } catch (Exception ignored) { }
        return -3;
    }

    void askWallPerm() {
        permPending = true;
        if (Build.VERSION.SDK_INT >= 33) {
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + getPackageName())));
            } catch (Exception e) {
                safeStart(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
            }
            toast("Air OS için izni aç, sonra geri dön");
        } else {
            requestPermissions(new String[]{android.Manifest.permission.READ_EXTERNAL_STORAGE}, 7);
        }
    }

    void loadWallpaper() {
        int w = root.getWidth(), h = root.getHeight();
        if (w == 0 || h == 0) return;
        if (wallSource == 0) {
            loadSystemWallpaper(w, h);
            return;
        }
        int ww = w + parallax;
        Bitmap b = null;
        if (wall == -1) {
            Bitmap raw = decodeScaled(new File(getFilesDir(), "home.jpg"), ww, h);
            if (raw != null) b = crop(raw, ww, h);
        }
        if (b == null) b = Wallpapers.make(Math.max(0, wall), ww, h);
        wallBmp = b;
        rebuildBlur();
        root.invalidate();
        invalidateGlass();
    }

    void rebuildBlur() {
        if (wallBmp == null) return;
        int bw = Math.max(16, wallBmp.getWidth() / 8), bh = Math.max(16, wallBmp.getHeight() / 8);
        Bitmap small = Bitmap.createScaledBitmap(wallBmp, bw, bh, true);
        Glass.blur = Glass.boxBlur(small, blurLvl);
        Glass.scale = bw / (float) wallBmp.getWidth();
        Glass.version++;
    }

    void invalidateGlass() {
        for (Glass.Panel p : glassList) p.invalidate();
        if (widgetPanel != null) widgetPanel.invalidate();
        for (Glass.Panel pp : pagePanels) pp.invalidate();
        if (menu != null) menu.invalidate();
        if (sheet != null) sheet.invalidate();
    }

    void onPagerScroll(float pos) {
        int n = pager.getChildCount();
        float frac = Math.max(0f, Math.min(1f, n > 1 ? pos / (n - 1) : 0f));
        if (wallSource == 0) {
            float f = parallaxOn ? frac : 0.5f;
            int extra = wallBmp != null ? Math.max(0, wallBmp.getWidth() - root.getWidth()) : 0;
            wallOff = -extra * f;
            try {
                WallpaperManager wm = WallpaperManager.getInstance(this);
                wm.setWallpaperOffsetSteps(n > 1 ? 1f / (n - 1) : 1f, 1f);
                if (root.getWindowToken() != null) wm.setWallpaperOffsets(root.getWindowToken(), f, 0.5f);
            } catch (Exception ignored) { }
        } else {
            wallOff = -parallax * frac;
        }
        Glass.offX = wallOff;
        root.invalidate();
        invalidateGlass();
        for (int i = 0; i < dotsRow.getChildCount(); i++) {
            float d = Math.abs(pos - i);
            dotsRow.getChildAt(i).setAlpha(0.35f + 0.65f * Math.max(0f, 1f - d));
        }
    }

    static Bitmap crop(Bitmap src, int w, int h) {
        Bitmap out = Bitmap.createBitmap(Math.max(1, w), Math.max(1, h), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        float s = Math.max(w / (float) src.getWidth(), h / (float) src.getHeight());
        float dw = src.getWidth() * s, dh = src.getHeight() * s;
        c.drawBitmap(src, null, new RectF((w - dw) / 2f, (h - dh) / 2f, (w + dw) / 2f, (h + dh) / 2f),
                new Paint(Paint.FILTER_BITMAP_FLAG));
        return out;
    }

    static Bitmap decodeScaled(File f, int w, int h) {
        if (!f.exists()) return null;
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getAbsolutePath(), o);
        int s = 1;
        while (o.outWidth / (s * 2) >= w && o.outHeight / (s * 2) >= h) s *= 2;
        BitmapFactory.Options o2 = new BitmapFactory.Options();
        o2.inSampleSize = s;
        return BitmapFactory.decodeFile(f.getAbsolutePath(), o2);
    }

    Bitmap readImage(Uri uri, int w, int h) throws Exception {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        InputStream in = getContentResolver().openInputStream(uri);
        BitmapFactory.decodeStream(in, null, o);
        if (in != null) in.close();
        int s = 1;
        while (o.outWidth / (s * 2) >= w && o.outHeight / (s * 2) >= h) s *= 2;
        BitmapFactory.Options o2 = new BitmapFactory.Options();
        o2.inSampleSize = s;
        in = getContentResolver().openInputStream(uri);
        Bitmap raw = BitmapFactory.decodeStream(in, null, o2);
        if (in != null) in.close();
        if (raw == null) throw new Exception("decode");
        int rot = 0;
        try {
            InputStream ex = getContentResolver().openInputStream(uri);
            if (ex != null) {
                int or = new ExifInterface(ex).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
                ex.close();
                if (or == ExifInterface.ORIENTATION_ROTATE_90) rot = 90;
                else if (or == ExifInterface.ORIENTATION_ROTATE_180) rot = 180;
                else if (or == ExifInterface.ORIENTATION_ROTATE_270) rot = 270;
            }
        } catch (Exception ignored) { }
        if (rot != 0) {
            Matrix mx = new Matrix();
            mx.postRotate(rot);
            raw = Bitmap.createBitmap(raw, 0, 0, raw.getWidth(), raw.getHeight(), mx, true);
        }
        return raw;
    }

    Bitmap composeLock(int w, int h) {
        int src = lockWall == -2 ? wall : lockWall;
        String file = lockWall == -2 ? "home.jpg" : "lock.jpg";
        Bitmap base = null;
        if (lockWall == -2 && wallSource == 0 && wallBmp != null) base = crop(wallBmp, w, h);
        else if (src < 0) {
            Bitmap raw = decodeScaled(new File(getFilesDir(), file), w, h);
            if (raw != null) base = crop(raw, w, h);
        }
        if (base == null) base = Wallpapers.make(Math.max(0, src), w, h);
        if (lockBlur) {
            Bitmap small = Bitmap.createScaledBitmap(base, Math.max(8, w / 10), Math.max(8, h / 10), true);
            base = Glass.boxBlur(small, 3);
        }
        Bitmap out = Bitmap.createBitmap(Math.max(1, w), Math.max(1, h), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        c.drawBitmap(base, null, new Rect(0, 0, w, h), new Paint(Paint.FILTER_BITMAP_FLAG));
        c.drawColor((lockDim * 255 / 100) << 24);
        return out;
    }

    void applyLock() {
        final int w = root.getWidth(), h = root.getHeight();
        toast("Kilit ekranı uygulanıyor…");
        bg.execute(() -> {
            try {
                Bitmap b = composeLock(w, h);
                WallpaperManager.getInstance(this).setBitmap(b, null, true, WallpaperManager.FLAG_LOCK);
                ui.post(() -> toast("Kilit ekranı güncellendi ✓"));
            } catch (Exception e) {
                ui.post(() -> toast("Telefon kilit ekranı değişikliğine izin vermedi"));
            }
        });
    }

    void pickImage(int req) {
        try {
            Intent i = new Intent(Intent.ACTION_GET_CONTENT);
            i.setType("image/*");
            startActivityForResult(Intent.createChooser(i, "Resim seç"), req);
        } catch (Exception e) {
            toast("Galeri açılamadı");
        }
    }

    // ================================================================== uygulamalar

    void reload() {
        ui.removeCallbacks(reloadR);
        ui.postDelayed(reloadR, 400);
    }

    void loadApps() {
        final int size = iconPx;
        final String me = getPackageName();
        final PackageManager pm = getPackageManager();
        final int st = iconStyle;
        final int[] ac = accentPair();
        final UserHandle meUser = android.os.Process.myUserHandle();
        final boolean intercept = interceptSettings;
        final java.util.Set<String> gmAdd = new java.util.HashSet<>(sp.getStringSet("gm_add", new java.util.HashSet<>()));
        final java.util.Set<String> gmRm = new java.util.HashSet<>(sp.getStringSet("gm_rm", new java.util.HashSet<>()));
        bg.execute(() -> {
            ArrayList<AppItem> list = new ArrayList<>();
            try {
                for (UserHandle u : la.getProfiles()) {
                    long serial = um.getSerialNumberForUser(u);
                    for (LauncherActivityInfo info : la.getActivityList(null, u)) {
                        ComponentName cn = info.getComponentName();
                        if (cn.getPackageName().equals(me) || isDup(cn.getPackageName())) continue;
                        AppItem a = new AppItem();
                        a.cn = cn;
                        a.user = u;
                        a.pkg = cn.getPackageName();
                        a.label = String.valueOf(info.getLabel());
                        a.norm = norm(a.label);
                        a.key = cn.flattenToString() + "#" + serial;
                        try { a.installed = pm.getPackageInfo(a.pkg, 0).firstInstallTime; } catch (Exception ignored) { }
                        Drawable d;
                        try { d = info.getBadgedIcon(0); } catch (Exception e) { d = null; }
                        if (d == null) d = pm.getDefaultActivityIcon();
                        a.bmp = Icons.make(d, size, st, ac[0], ac[1]);
                        a.cat = categorize(info.getApplicationInfo(), a.pkg, a.label);
                        if (gmAdd.contains(a.pkg)) a.cat = 0;
                        else if (a.cat == 0 && gmRm.contains(a.pkg)) a.cat = 5;
                        list.add(a);
                    }
                }
            } catch (Exception ignored) { }
            boolean hasSys = false;
            for (AppItem x : list) if ("com.android.settings".equals(x.pkg)) hasSys = true;
            ArrayList<String[]> own = new ArrayList<>();
            if (!hasSys || !intercept) own.add(new String[]{"settings", "Ayarlar"});
            own.add(new String[]{"web", "Air Web"});
            own.add(new String[]{"games", "Oyunlar"});
            own.add(new String[]{"notes", "Notlar"});
            own.add(new String[]{"calc", "Hesap Makinesi"});
            for (String[] ow : own) {
                AppItem a = new AppItem();
                a.internal = ow[0];
                a.label = ow[1];
                a.norm = norm(a.label);
                a.key = "airos:" + ow[0];
                a.pkg = "airos." + ow[0];
                a.user = meUser;
                if (ow[0].equals("web")) {
                    Bitmap wb = BitmapFactory.decodeResource(getResources(), R.drawable.air_web_icon);
                    a.bmp = wb != null ? Icons.fromBitmap(wb, size) : Icons.internal(ow[0], size, st, ac[0], ac[1]);
                } else a.bmp = Icons.internal(ow[0], size, st, ac[0], ac[1]);
                a.cat = categorize(null, a.pkg, a.label);
                list.add(a);
            }
            Collator col = Collator.getInstance(TR);
            list.sort((x, y) -> col.compare(x.label, y.label));
            ui.post(() -> {
                apps.clear();
                apps.addAll(list);
                GameBoost.games.clear();
                GameBoost.launchable.clear();
                for (AppItem x : list) if (x.internal == null) {
                    GameBoost.launchable.add(x.pkg);
                    if (x.cat == 0) GameBoost.games.add(x.pkg);
                }
                GameBoost.saveSets(this);
                if ("games".equals(appOpen)) fillGames();
                byKey.clear();
                for (AppItem a : list) byKey.put(a.key, a);
                if (!sp.getBoolean("init", false)) {
                    defaults();
                    sp.edit().putBoolean("init", true).apply();
                    ui.postDelayed(this::maybeAskDefault, 700);
                }
                filter();
                buildHome();
            });
        });
    }

    static Bitmap iconBmp(Drawable d, int s) {
        s = Math.max(8, s);
        Bitmap raw = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas rc = new Canvas(raw);
        int in = Math.round(s * 0.07f);
        d.setBounds(in, in, s - in, s - in);
        d.draw(rc);
        Bitmap out = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        Paint bp = new Paint();
        bp.setMaskFilter(new BlurMaskFilter(Math.max(1f, s * 0.035f), BlurMaskFilter.Blur.NORMAL));
        int[] off = new int[2];
        Bitmap shadow = raw.extractAlpha(bp, off);
        Paint spaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        spaint.setColor(0x59000000);
        c.drawBitmap(shadow, off[0], off[1] + s * 0.03f, spaint);
        c.drawBitmap(raw, 0, 0, null);
        shadow.recycle();
        raw.recycle();
        return out;
    }

    int[] accentPair() {
        if (wallSource == 1 && wall >= 0 && wall < Wallpapers.C.length) return new int[]{Wallpapers.C[wall][1], Wallpapers.C[wall][2]};
        if (wallBmp != null) {
            Bitmap one = Bitmap.createScaledBitmap(wallBmp, 1, 1, true);
            float[] hsv = new float[3];
            Color.colorToHSV(one.getPixel(0, 0), hsv);
            hsv[1] = Math.min(1f, hsv[1] * 1.3f + 0.15f);
            hsv[2] = 0.85f;
            int a = Color.HSVToColor(hsv);
            hsv[0] = (hsv[0] + 25f) % 360f;
            hsv[2] = 0.45f;
            return new int[]{a, Color.HSVToColor(hsv)};
        }
        return new int[]{Wallpapers.C[0][1], Wallpapers.C[0][2]};
    }

    String norm(String s) {
        String t = s.toLowerCase(TR).replace('ı', 'i');
        return Normalizer.normalize(t, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }

    int cnt(AppItem a) {
        return sp.getInt("c_" + a.key, 0);
    }

    ArrayList<AppItem> gridApps() {
        ArrayList<AppItem> l = new ArrayList<>();
        for (AppItem a : apps)
            if (!hidden.contains(a.key) && !dockL.contains(a.key) && !(a.cat == 0 && a.internal == null)) l.add(a);
        final Collator col = Collator.getInstance(TR);
        switch (sortMode) {
            case 1:
                l.sort((x, y) -> col.compare(y.label, x.label));
                break;
            case 2:
                l.sort((x, y) -> {
                    int d = Integer.compare(cnt(y), cnt(x));
                    return d != 0 ? d : col.compare(x.label, y.label);
                });
                break;
            case 3:
                l.sort((x, y) -> Long.compare(y.installed, x.installed));
                break;
            default:
                l.sort((x, y) -> col.compare(x.label, y.label));
        }
        return l;
    }

    void defaults() {
        PackageManager pm = getPackageManager();
        Intent[] wanted = {
                new Intent(Intent.ACTION_DIAL),
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING),
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER),
                new Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        };
        UserHandle me = android.os.Process.myUserHandle();
        for (Intent it : wanted) {
            if (dockL.size() >= MAX_DOCK) break;
            String p = null;
            try {
                ResolveInfo r = pm.resolveActivity(it, PackageManager.MATCH_DEFAULT_ONLY);
                if (r != null && r.activityInfo != null) p = r.activityInfo.packageName;
            } catch (Exception ignored) { }
            if (p == null) continue;
            for (AppItem a : apps) {
                if (a.pkg.equals(p) && a.user.equals(me) && !dockL.contains(a.key)) {
                    dockL.add(a.key);
                    break;
                }
            }
        }
        if (dockL.isEmpty()) for (int j = 0; j < Math.min(4, apps.size()); j++) dockL.add(apps.get(j).key);
        putList("dock", dockL);
    }

    // ================================================================== ana ekran

    void buildHome() {
        if (root.getWidth() == 0) return;
        layoutHome();
        List<AppItem> list = gridApps();
        int per = cols * rows;
        // sayfa planı: {başlık, uygulamalar}
        ArrayList<String> titles = new ArrayList<>();
        ArrayList<List<AppItem>> chunks = new ArrayList<>();
        boolean first = true;
        if (layoutMode == 1) {
            for (int ci = 0; ci < CATS.length; ci++) {
                ArrayList<AppItem> cl = new ArrayList<>();
                for (AppItem a : list) if (a.cat == ci) cl.add(a);
                int i = 0;
                while (i < cl.size()) {
                    int cap = first && widget ? per - cols * 2 : per;
                    int e = Math.min(cl.size(), i + cap);
                    titles.add(CATS[ci]);
                    chunks.add(cl.subList(i, e));
                    i = e;
                    first = false;
                }
            }
        } else {
            int i = 0;
            do {
                int cap = first && widget ? per - cols * 2 : per;
                int e = Math.min(list.size(), i + cap);
                titles.add(null);
                chunks.add(list.subList(i, e));
                i = e;
                first = false;
            } while (i < list.size());
        }
        if (chunks.isEmpty()) {
            titles.add(null);
            chunks.add(new ArrayList<>());
        }
        int pages = chunks.size();
        int keep = pager.page;
        pager.removeAllViews();
        widgetPanel = null;
        pagePanels.clear();
        iconViews.clear();
        for (int p = 0; p < pages; p++) {
            Pager.CellPage page = new Pager.CellPage(this, cols, rows);
            page.setPadding(dp(6), 0, dp(6), 0);
            int cell = 0;
            if (p == 0 && widget) {
                page.addCell(wrapW(widgets.weather()), 0, 2, 2);
                page.addCell(wrapW(widgets.calendar()), 2, 2, 2);
                cell = cols * 2;
            }
            for (AppItem a : chunks.get(p)) {
                if (cell >= per) break;
                LinearLayout ic = makeIcon();
                bind(ic, a, labels);
                hook(ic, a);
                iconViews.put(a.key, ic);
                page.addCell(ic, cell++, 1, 1);
            }
            String title = titles.get(p);
            if (title == null) {
                pager.addView(page);
            } else {
                LinearLayout wrap = new LinearLayout(this);
                wrap.setOrientation(LinearLayout.VERTICAL);
                Glass.Panel pill = new Glass.Panel(this, dp(16));
                pill.dark = light ? 0 : 0x1A000000;
                TextView tt = text(title, 15, true);
                tt.setTextColor(light ? 0xFF1C1C1E : Color.WHITE);
                tt.setGravity(Gravity.CENTER);
                tt.setPadding(dp(18), 0, dp(18), 0);
                pill.addView(tt, new FrameLayout.LayoutParams(WRAP, MATCH, Gravity.CENTER));
                LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(WRAP, dp(32));
                plp.gravity = Gravity.CENTER_HORIZONTAL;
                plp.bottomMargin = dp(8);
                wrap.addView(pill, plp);
                wrap.addView(page, new LinearLayout.LayoutParams(MATCH, 0, 1f));
                pagePanels.add(pill);
                pager.addView(wrap);
            }
        }
        pager.setPage(Math.min(keep, pages - 1), false);

        dotsRow.removeAllViews();
        for (int i = 0; i < pages; i++) {
            View d = new View(this);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(light ? 0xFF3A3A3C : Color.WHITE);
            d.setBackground(g);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(7), dp(7));
            lp.leftMargin = lp.rightMargin = dp(4);
            dotsRow.addView(d, lp);
        }
        dots.setVisibility(pages > 1 ? View.VISIBLE : View.INVISIBLE);
        onPagerScroll(pager.page);

        dockRow.removeAllViews();
        for (String k : dockL) {
            AppItem a = byKey.get(k);
            if (a == null) continue;
            LinearLayout ic = makeIcon();
            bind(ic, a, false);
            hook(ic, a);
            iconViews.put(a.key, ic);
            dockRow.addView(ic, new LinearLayout.LayoutParams(0, MATCH, 1f));
        }
        dock.setVisibility(dockRow.getChildCount() == 0 ? View.GONE : View.VISIBLE);
    }

    View wrapW(View v) {
        FrameLayout f = new FrameLayout(this);
        f.setPadding(dp(8), dp(4), dp(8), dp(14));
        f.addView(v, new FrameLayout.LayoutParams(MATCH, MATCH));
        return f;
    }

    View makeWidget() {
        FrameLayout wrap = new FrameLayout(this);
        wrap.setPadding(dp(10), dp(6), dp(10), dp(16));
        Glass.Panel p = new Glass.Panel(this, dp(28));
        widgetPanel = p;
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_VERTICAL);
        col.setPadding(dp(22), 0, dp(22), 0);
        TextClock tc = new TextClock(this);
        tc.setFormat24Hour("HH:mm");
        tc.setFormat12Hour("h:mm");
        tc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 54);
        tc.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        tc.setTextColor(light ? 0xFF1C1C1E : Color.WHITE);
        tc.setIncludeFontPadding(false);
        TextClock dc = new TextClock(this);
        dc.setFormat24Hour("EEEE, d MMMM");
        dc.setFormat12Hour("EEEE, d MMMM");
        dc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        dc.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        dc.setTextColor(light ? 0x99000000 : 0xD9FFFFFF);
        dc.setPadding(dp(3), dp(4), 0, 0);
        col.addView(tc);
        col.addView(dc);
        p.addView(col, new FrameLayout.LayoutParams(MATCH, MATCH));
        p.setOnClickListener(x -> safeStart(new Intent(AlarmClock.ACTION_SHOW_ALARMS)));
        p.setOnLongClickListener(x -> {
            x.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            openSettings();
            return true;
        });
        p.setStateListAnimator(pressAnim(0.96f));
        wrap.addView(p, new FrameLayout.LayoutParams(MATCH, MATCH));
        return wrap;
    }

    LinearLayout makeIcon() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        ImageView iv = new ImageView(this);
        l.addView(iv, new LinearLayout.LayoutParams(iconPx, iconPx));
        TextView t = new TextView(this);
        t.setTextColor(Color.WHITE);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(3), dp(4), dp(3), 0);
        shadow(t);
        l.addView(t, new LinearLayout.LayoutParams(MATCH, WRAP));
        l.setStateListAnimator(pressAnim(0.86f));
        return l;
    }

    void bind(LinearLayout l, AppItem a, boolean lbl) {
        ((ImageView) l.getChildAt(0)).setImageBitmap(a.bmp);
        TextView t = (TextView) l.getChildAt(1);
        t.setText(a.label);
        t.setVisibility(lbl ? View.VISIBLE : View.GONE);
    }

    void hook(View v, AppItem a) {
        v.setOnClickListener(x -> launch(a, x));
        v.setOnLongClickListener(x -> {
            showMenu(x, a);
            return true;
        });
    }

    StateListAnimator pressAnim(float to) {
        StateListAnimator s = new StateListAnimator();
        ObjectAnimator down = ObjectAnimator.ofPropertyValuesHolder((Object) null,
                PropertyValuesHolder.ofFloat(View.SCALE_X, to),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, to));
        down.setDuration(140);
        ObjectAnimator up = ObjectAnimator.ofPropertyValuesHolder((Object) null,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f));
        up.setDuration(300);
        up.setInterpolator(new OvershootInterpolator(2.4f));
        s.addState(new int[]{android.R.attr.state_pressed}, down);
        s.addState(new int[0], up);
        return s;
    }

    void launch(AppItem a, View v) {
        if (a.internal == null && interceptSettings && "com.android.settings".equals(a.pkg)) {
            sp.edit().putInt("c_" + a.key, cnt(a) + 1).apply();
            openSettingsFrom(v);
            return;
        }
        if (a.internal != null) {
            sp.edit().putInt("c_" + a.key, cnt(a) + 1).apply();
            openInternal(a, v);
            return;
        }
        RectF ir = launchAnim == 0 ? iconRect(v) : null;
        if (ir != null && a.bmp != null) {
            launchWithLogo(a, v, ir);
            return;
        }
        if (!startApp(a, v, false)) return;
        afterLaunch(a);
    }

    RectF iconRect(View from) {
        if (from == null || !from.isAttachedToWindow()) return null;
        View iv = from instanceof LinearLayout && ((LinearLayout) from).getChildCount() > 0 ? ((LinearLayout) from).getChildAt(0) : from;
        if (!(iv instanceof ImageView)) return null;
        int[] al = new int[2], rl = new int[2];
        iv.getLocationInWindow(al);
        root.getLocationInWindow(rl);
        float x = al[0] - rl[0], y = al[1] - rl[1];
        return new RectF(x, y, x + iv.getWidth() * from.getScaleX(), y + iv.getHeight() * from.getScaleY());
    }

    boolean startApp(AppItem a, View v, boolean fade) {
        try {
            Rect r = new Rect();
            v.getGlobalVisibleRect(r);
            Bundle o = fade
                    ? ActivityOptions.makeCustomAnimation(this, android.R.anim.fade_in, android.R.anim.fade_out).toBundle()
                    : ActivityOptions.makeScaleUpAnimation(v, 0, 0, v.getWidth(), v.getHeight()).toBundle();
            la.startMainActivity(a.cn, a.user, r, o);
            return true;
        } catch (Exception e) {
            toast("Açılamadı");
            removeLaunchView();
            return false;
        }
    }

    /** Simge büyüyüp ekranı kaplar, ortada uygulamanın logosu durur, uygulama üstüne açılır. */
    void launchWithLogo(final AppItem a, final View v, RectF r) {
        removeLaunchView();
        final LaunchView lv = new LaunchView(this);
        lv.from.set(r);
        lv.icon = a.bmp;
        lv.color = iconColor(a.bmp);
        root.addView(lv, new FrameLayout.LayoutParams(MATCH, MATCH));
        launchView = lv;
        launchFrom = v;
        v.setAlpha(0f);
        v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        ValueAnimator va = ValueAnimator.ofFloat(0f, 1f);
        va.setDuration(360);
        va.setInterpolator(new PathInterpolator(0.25f, 0.9f, 0.3f, 1f));
        va.addUpdateListener(x -> {
            lv.t = (float) x.getAnimatedValue();
            lv.invalidate();
        });
        va.start();
        ui.postDelayed(() -> {
            if (launchView != lv) return;
            if (startApp(a, v, true)) afterLaunch(a);
        }, 260);
    }

    void removeLaunchView() {
        if (launchView != null) {
            root.removeView(launchView);
            launchView = null;
        }
        if (launchFrom != null) {
            launchFrom.setAlpha(1f);
            launchFrom = null;
        }
    }

    int iconColor(Bitmap b) {
        Bitmap s = Bitmap.createScaledBitmap(b, 12, 12, true);
        long rr = 0, gg = 0, bb = 0, n = 0;
        for (int y = 0; y < 12; y++)
            for (int x = 0; x < 12; x++) {
                int px = s.getPixel(x, y);
                if ((px >>> 24) < 200) continue;
                rr += (px >> 16) & 255;
                gg += (px >> 8) & 255;
                bb += px & 255;
                n++;
            }
        if (n == 0) return light ? 0xFFF2F2F7 : 0xFF1C1C1E;
        int c = Color.rgb((int) (rr / n), (int) (gg / n), (int) (bb / n));
        float mix = light ? 0.45f : 0.0f;
        int tgt = light ? Color.WHITE : Color.BLACK;
        if (!light) mix = 0.35f;
        int r2 = (int) (Color.red(c) * (1 - mix) + Color.red(tgt) * mix);
        int g2 = (int) (Color.green(c) * (1 - mix) + Color.green(tgt) * mix);
        int b2 = (int) (Color.blue(c) * (1 - mix) + Color.blue(tgt) * mix);
        return Color.rgb(r2, g2, b2);
    }

    class LaunchView extends View {
        final RectF from = new RectF(), cur = new RectF(), ib = new RectF();
        final Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG), ip = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        Bitmap icon;
        int color;
        float t;

        LaunchView(Context c) {
            super(c);
            setClickable(true);
        }

        float lerp(float a, float b, float f) {
            return a + (b - a) * f;
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            cur.set(lerp(from.left, 0, t), lerp(from.top, 0, t), lerp(from.right, w, t), lerp(from.bottom, h, t));
            float rad = lerp(from.width() * 0.24f, dp(38), t);
            bp.setColor(color);
            bp.setAlpha((int) (255 * Math.min(1f, 0.25f + t * 2f)));
            c.drawRoundRect(cur, rad, rad, bp);
            float is = lerp(from.width(), dp(120), t);
            float cx = cur.centerX(), cy = cur.centerY();
            ib.set(cx - is / 2f, cy - is / 2f, cx + is / 2f, cy + is / 2f);
            if (icon != null) c.drawBitmap(icon, null, ib, ip);
        }
    }

    void afterLaunch(AppItem a) {
        launched = true;
        if (a.internal == null && a.cat == 0) GameBoost.get(this).start(a.pkg);
        sp.edit().putInt("c_" + a.key, cnt(a) + 1).apply();
        if (sProg > 0f) {
            ui.postDelayed(() -> {
                if (anim != null) anim.cancel();
                setSearch(0f);
                endSearchLayers();
                resetSearch();
            }, 420);
        }
    }

    // ================================================================== arama / uygulama kitaplığı

    void buildSearch() {
        searchLayer = new FrameLayout(this);
        searchLayer.setVisibility(View.INVISIBLE);
        searchLayer.setClickable(true);

        searchBg = new Glass.Panel(this, 0);
        searchBg.dark = 0x66000000;
        searchBg.rim = false;
        searchBg.setOnClickListener(x -> animateSearch(0f, 0f));
        searchLayer.addView(searchBg, new FrameLayout.LayoutParams(MATCH, MATCH));
        glassList.add(searchBg);

        searchCol = new LinearLayout(this);
        searchCol.setOrientation(LinearLayout.VERTICAL);

        Glass.Panel field = new Glass.Panel(this, dp(24));
        searchField = field;
        glassList.add(field);
        LinearLayout fr = new LinearLayout(this);
        fr.setGravity(Gravity.CENTER_VERTICAL);
        fr.setPadding(dp(16), 0, dp(14), 0);
        ImageView si = new ImageView(this);
        searchIcon = si;
        Drawable sd = getDrawable(android.R.drawable.ic_menu_search);
        if (sd != null) {
            sd = sd.mutate();
            sd.setTint(0xCCFFFFFF);
            si.setImageDrawable(sd);
        }
        fr.addView(si, new LinearLayout.LayoutParams(dp(22), dp(22)));
        search = new EditText(this);
        search.setBackground(null);
        search.setHint("Ara");
        search.setHintTextColor(0x99FFFFFF);
        search.setTextColor(Color.WHITE);
        search.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        search.setSingleLine(true);
        search.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        search.setImeOptions(EditorInfo.IME_ACTION_GO | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        search.setPadding(dp(10), 0, 0, 0);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable e) {
                query = e.toString();
                filter();
            }
        });
        search.setOnEditorActionListener((tv, action, ev) -> {
            boolean enter = ev != null && ev.getKeyCode() == KeyEvent.KEYCODE_ENTER && ev.getAction() == KeyEvent.ACTION_DOWN;
            if (action == EditorInfo.IME_ACTION_GO || enter) {
                goFirst();
                return true;
            }
            return false;
        });
        fr.addView(search, new LinearLayout.LayoutParams(0, MATCH, 1f));
        field.addView(fr, new FrameLayout.LayoutParams(MATCH, MATCH));
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(MATCH, dp(48));
        flp.leftMargin = flp.rightMargin = dp(16);
        searchCol.addView(field, flp);

        searchTitle = new TextView(this);
        searchTitle.setTextColor(Color.WHITE);
        searchTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21);
        searchTitle.setTypeface(Typeface.DEFAULT_BOLD);
        searchTitle.setPadding(dp(22), dp(20), dp(22), dp(8));
        searchCol.addView(searchTitle);

        grid = new GridView(this);
        grid.setNumColumns(4);
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setVerticalSpacing(dp(16));
        grid.setSelector(new ColorDrawable(Color.TRANSPARENT));
        grid.setVerticalScrollBarEnabled(false);
        grid.setClipToPadding(false);
        grid.setCacheColorHint(Color.TRANSPARENT);
        adapter = new AppAdapter();
        grid.setAdapter(adapter);
        grid.setOnItemClickListener((p, v, pos, id) -> launch(adapter.data.get(pos), v));
        grid.setOnItemLongClickListener((p, v, pos, id) -> {
            showMenu(v, adapter.data.get(pos));
            return true;
        });
        grid.setOnScrollListener(new AbsListView.OnScrollListener() {
            @Override public void onScrollStateChanged(AbsListView v, int s) {
                if (s == AbsListView.OnScrollListener.SCROLL_STATE_TOUCH_SCROLL) hideKb();
            }
            @Override public void onScroll(AbsListView v, int a, int b, int c) { }
        });
        searchCol.addView(grid, new LinearLayout.LayoutParams(MATCH, 0, 1f));

        searchLayer.addView(searchCol, new FrameLayout.LayoutParams(MATCH, MATCH));
        root.addView(searchLayer, new FrameLayout.LayoutParams(MATCH, MATCH));
        applyTheme();
    }

    void filter() {
        String q = norm(query.trim());
        ArrayList<AppItem> out = new ArrayList<>();
        String title;
        if (q.isEmpty()) {
            for (AppItem a : apps) if (!hidden.contains(a.key)) out.add(a);
            title = "Tüm Uygulamalar";
        } else {
            ArrayList<AppItem> rest = new ArrayList<>();
            for (AppItem a : apps) {
                if (a.norm.startsWith(q)) out.add(a);
                else if (a.norm.contains(q)) rest.add(a);
            }
            out.addAll(rest);
            title = out.isEmpty() ? "Sonuç yok · Enter ile web'de ara" : "Sonuçlar";
        }
        searchTitle.setText(title);
        adapter.data = out;
        adapter.notifyDataSetChanged();
    }

    void setSearch(float p) {
        sProg = p;
        searchLayer.setVisibility(p > 0.001f ? View.VISIBLE : View.INVISIBLE);
        searchLayer.setAlpha(Math.min(1f, p * 1.4f));
        searchCol.setTranslationY(openDir * (1f - p) * dp(44));
        homeLayer.setAlpha(1f - 0.8f * p);
        float s = 1f - 0.05f * p;
        homeLayer.setScaleX(s);
        homeLayer.setScaleY(s);
    }

    void startSearchLayers() {
        searchLayer.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        homeLayer.setLayerType(View.LAYER_TYPE_HARDWARE, null);
    }

    void endSearchLayers() {
        searchLayer.setLayerType(View.LAYER_TYPE_NONE, null);
        homeLayer.setLayerType(View.LAYER_TYPE_NONE, null);
        invalidateGlass();
    }

    void prepareSearch(int dir) {
        openDir = dir;
        if (query.length() > 0) search.setText("");
        filter();
        grid.setSelection(0);
        searchBg.invalidate();
    }

    void animateSearch(final float target, float velocity) {
        if (anim != null) anim.cancel();
        if (target > 0f && sProg == 0f) prepareSearch(openDir);
        float frac = Math.abs(target - sProg);
        long dur = (long) (240 + 220 * frac);
        if (Math.abs(velocity) > dp(800)) dur = (long) Math.max(180, dur * 0.7f);
        startSearchLayers();
        setSearch(sProg);
        anim = ValueAnimator.ofFloat(sProg, target);
        anim.setDuration(dur);
        anim.setInterpolator(new PathInterpolator(0.2f, 0.9f, 0.25f, 1f));
        anim.addUpdateListener(a -> setSearch((float) a.getAnimatedValue()));
        anim.addListener(new AnimatorListenerAdapter() {
            boolean canceled;
            @Override public void onAnimationCancel(Animator a) { canceled = true; }
            @Override public void onAnimationEnd(Animator a) {
                if (canceled) return;
                endSearchLayers();
                if (target == 0f) resetSearch();
                else if (openDir < 0) showKb();
            }
        });
        anim.start();
    }

    void resetSearch() {
        if (search.getText().length() > 0) search.setText("");
        grid.setSelection(0);
        hideKb();
    }

    void goFirst() {
        if (!adapter.data.isEmpty()) {
            View v = grid.getChildAt(0);
            launch(adapter.data.get(0), v != null ? v : search);
        } else if (!query.trim().isEmpty()) {
            openWeb(query.trim(), false);
        }
    }

    // ================================================================== bağlam menüsü

    void showMenu(View anchor, AppItem a) {
        anchor.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        if (menuOpen) dismissMenuNow();
        hideKb();
        menuOpen = true;
        menuAnchor = anchor;
        menu = new Glass.Panel(this, dp(20));
        menu.dark = light ? 0 : 0x47000000;
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        final boolean docked = dockL.contains(a.key);
        menuItem(col, docked ? "Dock'tan kaldır" : "Dock'a ekle", FG, () -> {
            if (docked) dockL.remove(a.key);
            else if (dockL.size() >= MAX_DOCK) { toast("Dock dolu (en fazla " + MAX_DOCK + ")"); return; }
            else dockL.add(a.key);
            putList("dock", dockL);
            buildHome();
        });
        if (a.internal == null && "com.android.settings".equals(a.pkg)) {
            menuItem(col, "Android Ayarları", FG, () -> safeStart(new Intent(Settings.ACTION_SETTINGS)));
        }
        if ("web".equals(a.internal) || "notes".equals(a.internal)) {
            menuItem(col, "Bölünmüş ekran", FG, () -> openSplit());
        }
        if (a.internal == null) {
            final boolean isG = a.cat == 0;
            menuItem(col, isG ? "Oyunlardan çıkar" : "Oyunlara ekle", FG, () -> setGame(a.pkg, !isG));
            menuItem(col, "Uygulama bilgisi", FG, () -> {
                try { la.startAppDetailsActivity(a.cn, a.user, null, null); } catch (Exception e) { toast("Açılamadı"); }
            });
            menuItem(col, "Kaldır", RED, () -> safeStart(new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + a.pkg))));
        }
        menu.addView(col, new FrameLayout.LayoutParams(MATCH, WRAP));

        int mw = dp(236);
        menu.measure(View.MeasureSpec.makeMeasureSpec(mw, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int mh = menu.getMeasuredHeight();
        int[] al = new int[2], rl = new int[2];
        anchor.getLocationInWindow(al);
        root.getLocationInWindow(rl);
        int ax = al[0] - rl[0], ay = al[1] - rl[1];
        int rw = root.getWidth();
        int mx = Math.max(dp(12), Math.min(rw - mw - dp(12), ax + anchor.getWidth() / 2 - mw / 2));
        int my = ay - mh - dp(8);
        boolean above = my > insT + dp(8);
        if (!above) my = ay + anchor.getHeight() + dp(8);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(mw, mh);
        lp.gravity = Gravity.TOP | Gravity.LEFT;
        lp.leftMargin = mx;
        lp.topMargin = my;
        menuLayer.addView(menu, lp);
        menu.setPivotX(ax + anchor.getWidth() / 2f - mx);
        menu.setPivotY(above ? mh : 0);
        menu.setScaleX(0.5f);
        menu.setScaleY(0.5f);
        menu.setAlpha(0f);
        menuLayer.setVisibility(View.VISIBLE);
        final Glass.Panel mm = menu;
        mm.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(460)
                .setInterpolator(new Spring(0.66, 13))
                .setUpdateListener(x -> mm.invalidate()).start();
        fadeDim(menuDim, 0, 255, 220);
        anchor.animate().scaleX(1.12f).scaleY(1.12f).setDuration(260).setInterpolator(new OvershootInterpolator(2f)).start();
    }

    void menuItem(LinearLayout col, String text, int color, Runnable act) {
        if (col.getChildCount() > 0) {
            View d = new View(this);
            d.setBackgroundColor(LINE);
            col.addView(d, new LinearLayout.LayoutParams(MATCH, Math.max(1, dp(0.6f))));
        }
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(color);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(dp(18), 0, dp(18), 0);
        t.setOnClickListener(x -> {
            dismissMenu();
            act.run();
        });
        col.addView(t, new LinearLayout.LayoutParams(MATCH, dp(48)));
    }

    void fadeDim(final ColorDrawable d, int from, int to, long dur) {
        ValueAnimator va = ValueAnimator.ofInt(from, to);
        va.setDuration(dur);
        va.addUpdateListener(x -> d.setAlpha((int) x.getAnimatedValue()));
        va.start();
    }

    void dismissMenu() {
        if (!menuOpen) return;
        menuOpen = false;
        final Glass.Panel mm = menu;
        if (menuAnchor != null) menuAnchor.animate().scaleX(1f).scaleY(1f).setDuration(220).start();
        fadeDim(menuDim, 255, 0, 200);
        if (mm != null) {
            mm.animate().scaleX(0.85f).scaleY(0.85f).alpha(0f).setDuration(180).setInterpolator(null)
                    .withEndAction(() -> {
                        menuLayer.removeView(mm);
                        if (!menuOpen) menuLayer.setVisibility(View.GONE);
                        if (menu == mm) menu = null;
                    }).start();
        } else {
            menuLayer.setVisibility(View.GONE);
        }
    }

    void dismissMenuNow() {
        menuOpen = false;
        if (menuAnchor != null) {
            menuAnchor.animate().cancel();
            menuAnchor.setScaleX(1f);
            menuAnchor.setScaleY(1f);
        }
        menuLayer.removeAllViews();
        menuLayer.setVisibility(View.GONE);
        menuDim.setAlpha(0);
        menu = null;
    }

    // ================================================================== ayarlar

    void openSettings() {
        openSettingsFrom(null);
    }

    void openSettingsFrom(View from) {
        if (settingsOpen || appOpen != null || root.getWidth() == 0) return;
        airSet.stack.clear();
        AppItem a = new AppItem();
        a.internal = "settings";
        openInternal(a, from);
    }

    void closeSettings() {
        if (settingsOpen) closeInternal();
    }

    View buildSettingsContent() {
        settingsScroll = new ScrollView(this);
        settingsScroll.setVerticalScrollBarEnabled(false);
        settingsCol = new LinearLayout(this);
        settingsCol.setOrientation(LinearLayout.VERTICAL);
        settingsCol.setPadding(dp(16), insT + dp(10), dp(16), insB + dp(60));
        fillSettings(settingsCol);
        settingsScroll.addView(settingsCol, new FrameLayout.LayoutParams(MATCH, WRAP));
        return settingsScroll;
    }

    void refreshSettings() {
        if (!settingsOpen || settingsCol == null) return;
        if (appPanel != null) {
            appPanel.dark = light ? 0xF0F2F2F7 : 0xF00B0F1C;
            appPanel.invalidate();
        }
        setLightBars(light);
        final int y = settingsScroll.getScrollY();
        settingsCol.removeAllViews();
        fillSettings(settingsCol);
        settingsScroll.post(() -> settingsScroll.scrollTo(0, y));
    }

    void fillSettings(LinearLayout c) {
        airSet.fill(c);
    }

    View lockPreviewView() {
        FrameLayout f = new FrameLayout(this);
        roundClip(f, dp(18));
        lockPreview = new ImageView(this);
        lockPreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        f.addView(lockPreview, new FrameLayout.LayoutParams(MATCH, MATCH));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(0, dp(16), 0, 0);
        TextClock d = new TextClock(this);
        d.setFormat24Hour("EEE d MMM");
        d.setFormat12Hour("EEE d MMM");
        d.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9);
        d.setTextColor(0xE6FFFFFF);
        TextClock t = new TextClock(this);
        t.setFormat24Hour("HH:mm");
        t.setFormat12Hour("h:mm");
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 30);
        t.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        t.setTextColor(Color.WHITE);
        t.setIncludeFontPadding(false);
        col.addView(d);
        col.addView(t);
        f.addView(col, new FrameLayout.LayoutParams(MATCH, WRAP));
        GradientDrawable ring = new GradientDrawable();
        ring.setCornerRadius(dp(18));
        ring.setStroke(Math.max(1, dp(1)), 0x40FFFFFF);
        f.setForeground(ring);
        refreshLockPreview();
        return f;
    }

    void refreshLockPreview() {
        if (lockPreview == null) return;
        lockPreview.setImageBitmap(composeLock(dp(96), dp(170)));
    }

    View wallStrip(final boolean lock) {
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout r = hrow();
        r.setPadding(dp(14), dp(14), dp(4), dp(14));
        hs.addView(r);
        final ArrayList<View> tiles = new ArrayList<>();
        final ArrayList<Integer> vals = new ArrayList<>();
        int tw = dp(62), th = dp(110);
        if (lock) addTile(r, tiles, vals, -2, "Aynı", homeThumb(tw, th));
        final boolean sysMode = !lock && wallSource == 0;
        if (sysMode) addTile(r, tiles, vals, -3, "Telefonun", wallBmp != null ? crop(wallBmp, tw, th) : null);
        for (int k : Wallpapers.ORDER) addTile(r, tiles, vals, k, Wallpapers.NAMES[k], Wallpapers.make(k, tw, th));
        final String file = lock ? "lock.jpg" : "home.jpg";
        addTile(r, tiles, vals, -1, "Galeri", customThumb(file, tw, th));
        markTiles(tiles, vals, lock ? lockWall : sysMode ? sysChoice() : wall);
        for (int k = 0; k < tiles.size(); k++) {
            final int val = vals.get(k);
            tiles.get(k).setOnClickListener(x -> {
                if (sysMode) {
                    if (val == -3) return;
                    if (val == -1) {
                        pickImage(REQ_HOME);
                        return;
                    }
                    markTiles(tiles, vals, val);
                    setSystemWall(Wallpapers.make(val, root.getWidth(), root.getHeight()), val);
                    return;
                }
                int cur = lock ? lockWall : wall;
                if (val == -1 && (cur == -1 || !new File(getFilesDir(), file).exists())) {
                    pickImage(lock ? REQ_LOCK : REQ_HOME);
                    return;
                }
                if (lock) {
                    lockWall = val;
                    sp.edit().putInt("lockWall", val).apply();
                } else {
                    wall = val;
                    sp.edit().putInt("wall", val).apply();
                    loadWallpaper();
                    if (iconStyle == Icons.AIROS) loadApps();
                }
                markTiles(tiles, vals, val);
                refreshLockPreview();
            });
        }
        return hs;
    }

    Bitmap homeThumb(int w, int h) {
        if (wallSource == 0 && wallBmp != null) return crop(wallBmp, w, h);
        Bitmap b = wall == -1 ? customThumb("home.jpg", w, h) : null;
        return b != null ? b : Wallpapers.make(Math.max(0, wall), w, h);
    }

    Bitmap customThumb(String name, int w, int h) {
        Bitmap raw = decodeScaled(new File(getFilesDir(), name), w, h);
        return raw == null ? null : crop(raw, w, h);
    }

    void addTile(LinearLayout r, ArrayList<View> tiles, ArrayList<Integer> vals, int val, String label, Bitmap bmp) {
        FrameLayout f = new FrameLayout(this);
        roundClip(f, dp(14));
        if (bmp != null) {
            ImageView iv = new ImageView(this);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            iv.setImageBitmap(bmp);
            f.addView(iv, new FrameLayout.LayoutParams(MATCH, MATCH));
        } else {
            f.setBackgroundColor(light ? 0x14000000 : 0x33FFFFFF);
            TextView plus = text("+", 30, false);
            plus.setTextColor(FG);
            plus.setGravity(Gravity.CENTER);
            f.addView(plus, new FrameLayout.LayoutParams(MATCH, MATCH));
        }
        TextView t = text(label, 10, true);
        t.setTextColor(Color.WHITE);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        shadow(t);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(MATCH, WRAP, Gravity.BOTTOM);
        lp.bottomMargin = dp(6);
        f.addView(t, lp);
        f.setStateListAnimator(pressAnim(0.93f));
        LinearLayout.LayoutParams l2 = new LinearLayout.LayoutParams(dp(62), dp(110));
        l2.rightMargin = dp(10);
        r.addView(f, l2);
        tiles.add(f);
        vals.add(val);
    }

    void markTiles(ArrayList<View> tiles, ArrayList<Integer> vals, int sel) {
        for (int k = 0; k < tiles.size(); k++) {
            if (vals.get(k) == sel) {
                GradientDrawable ring = new GradientDrawable();
                ring.setCornerRadius(dp(14));
                ring.setStroke(dp(3), ACCENT);
                tiles.get(k).setForeground(ring);
            } else {
                tiles.get(k).setForeground(null);
            }
        }
    }

    void roundClip(View v, final float r) {
        v.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), r);
            }
        });
        v.setClipToOutline(true);
    }

    void showHidden() {
        if (hidden.isEmpty()) {
            toast("Gizli uygulama yok");
            return;
        }
        final ArrayList<String> keys = new ArrayList<>(hidden);
        String[] names = new String[keys.size()];
        final boolean[] chk = new boolean[keys.size()];
        for (int k = 0; k < keys.size(); k++) {
            AppItem a = byKey.get(keys.get(k));
            names[k] = a != null ? a.label : keys.get(k);
            chk[k] = true;
        }
        new AlertDialog.Builder(this, light ? android.R.style.Theme_DeviceDefault_Light_Dialog_Alert : android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Gizli uygulamalar")
                .setMultiChoiceItems(names, chk, (d, which, on) -> chk[which] = on)
                .setPositiveButton("Kaydet", (d, which) -> {
                    hidden.clear();
                    for (int k = 0; k < keys.size(); k++) if (chk[k]) hidden.add(keys.get(k));
                    putList("hidden", hidden);
                    buildHome();
                    filter();
                    refreshSettings();
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    // ---- ayar bileşenleri

    TextView text(String s, float size, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(FG);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
        if (bold && size >= 24) t.setTypeface(Typeface.DEFAULT_BOLD);
        else t.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        return t;
    }

    LinearLayout hrow() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    void section(LinearLayout c, String s) {
        TextView t = text(s, 13, false);
        t.setTextColor(FG2);
        t.setLetterSpacing(0.04f);
        t.setPadding(dp(16), dp(26), 0, dp(8));
        c.addView(t);
        sectionViews.put(s, t);
    }

    LinearLayout group(LinearLayout c) {
        LinearLayout g = new LinearLayout(this);
        g.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable d = new GradientDrawable();
        d.setColor(CARD);
        d.setCornerRadius(dp(18));
        if (!light) d.setStroke(1, 0x14FFFFFF);
        g.setBackground(d);
        c.addView(g, new LinearLayout.LayoutParams(MATCH, WRAP));
        return g;
    }

    View row(String label, View right) {
        LinearLayout r = hrow();
        r.setMinimumHeight(dp(52));
        r.setPadding(dp(16), dp(6), dp(12), dp(6));
        r.addView(text(label, 16, false), new LinearLayout.LayoutParams(0, WRAP, 1f));
        if (right != null) r.addView(right);
        return r;
    }

    View linkRow(String label, String value, Runnable act) {
        TextView vt = text((value.isEmpty() ? "" : value + "  ") + "›", 16, false);
        vt.setTextColor(FG3);
        View r = row(label, vt);
        r.setOnClickListener(x -> act.run());
        return r;
    }

    View iconRow(String glyph, int color, String label, String value, Runnable act) {
        TextView vt = text((value == null || value.isEmpty() ? "" : value + "  ") + "›", 16, false);
        vt.setTextColor(FG3);
        View r = iconRowView(glyph, color, label, vt);
        if (act != null) r.setOnClickListener(x -> act.run());
        return r;
    }

    View iconRowView(String glyph, int color, String label, View right) {
        LinearLayout r = hrow();
        r.setMinimumHeight(dp(52));
        r.setPadding(dp(14), dp(6), dp(12), dp(6));
        Glyph g = new Glyph(this, glyph, Color.WHITE, color);
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(dp(30), dp(30));
        gl.rightMargin = dp(14);
        r.addView(g, gl);
        TextView t = text(label, 16, false);
        r.addView(t, new LinearLayout.LayoutParams(0, WRAP, 1f));
        if (right != null) r.addView(right);
        return r;
    }

    void dividerI(LinearLayout g) {
        View d = new View(this);
        d.setBackgroundColor(LINE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, Math.max(1, dp(0.5f)));
        lp.leftMargin = dp(58);
        g.addView(d, lp);
    }

    void sys(String action) {
        try {
            Intent i = new Intent(action);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {
            safeStart(new Intent(Settings.ACTION_SETTINGS));
        }
    }

    void renameDialog() {
        final EditText e = new EditText(this);
        e.setText(sp.getString("name", "Straypex"));
        e.setSingleLine(true);
        e.setSelectAllOnFocus(true);
        FrameLayout f = new FrameLayout(this);
        f.setPadding(dp(22), dp(8), dp(22), 0);
        f.addView(e);
        new AlertDialog.Builder(this, light ? android.R.style.Theme_DeviceDefault_Light_Dialog_Alert : android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Adın")
                .setView(f)
                .setPositiveButton("Kaydet", (d, w) -> {
                    sp.edit().putString("name", e.getText().toString().trim()).apply();
                    refreshSettings();
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    void divider(LinearLayout g) {
        View d = new View(this);
        d.setBackgroundColor(LINE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, Math.max(1, dp(0.5f)));
        lp.leftMargin = dp(16);
        g.addView(d, lp);
    }

    Switch sw(boolean on, Consumer<Boolean> cbk) {
        Switch s = new Switch(this);
        s.setChecked(on);
        s.setThumbTintList(ColorStateList.valueOf(Color.WHITE));
        s.setTrackTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked}, {}}, new int[]{GREEN, light ? 0x29000000 : 0x55FFFFFF}));
        s.setOnCheckedChangeListener((btn, val) -> {
            btn.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            cbk.accept(val);
        });
        return s;
    }

    LinearLayout seg(String[] opts, int sel, IntConsumer cbk) {
        LinearLayout l = hrow();
        GradientDrawable bgd = new GradientDrawable();
        bgd.setColor(light ? 0x14000000 : 0x26FFFFFF);
        bgd.setCornerRadius(dp(10));
        l.setBackground(bgd);
        l.setPadding(dp(2), dp(2), dp(2), dp(2));
        final TextView[] tv = new TextView[opts.length];
        for (int k = 0; k < opts.length; k++) {
            final int idx = k;
            TextView t = text(opts[k], 14, true);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(12), dp(6), dp(12), dp(6));
            tv[k] = t;
            t.setOnClickListener(x -> {
                for (int j = 0; j < tv.length; j++) styleSeg(tv[j], j == idx);
                x.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                cbk.accept(idx);
            });
            styleSeg(t, k == sel);
            l.addView(t);
        }
        return l;
    }

    void styleSeg(TextView t, boolean on) {
        if (on) {
            GradientDrawable d = new GradientDrawable();
            d.setColor(light ? Color.WHITE : 0x59FFFFFF);
            d.setCornerRadius(dp(8));
            if (light) d.setStroke(1, 0x14000000);
            t.setBackground(d);
            t.setTextColor(FG);
        } else {
            t.setBackground(null);
            t.setTextColor(light ? 0x99000000 : 0xB3FFFFFF);
        }
    }

    View sliderRow(String label, int min, int max, int val, IntConsumer live, IntConsumer done) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(12), dp(16), dp(10));
        col.addView(text(label, 16, false));
        SeekBar sb = new SeekBar(this);
        sb.setMin(min);
        sb.setMax(max);
        sb.setProgress(val);
        sb.setProgressTintList(ColorStateList.valueOf(ACCENT));
        sb.setThumbTintList(ColorStateList.valueOf(light ? ACCENT : Color.WHITE));
        sb.setProgressBackgroundTintList(ColorStateList.valueOf(light ? 0x33000000 : 0x55FFFFFF));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean user) {
                if (user && live != null) live.accept(p);
            }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) {
                if (done != null) done.accept(s.getProgress());
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, WRAP);
        lp.topMargin = dp(6);
        col.addView(sb, lp);
        return col;
    }

    // ================================================================== gezinme (3 tuş / hareket)

    TextView note(String s) {
        TextView t = text(s, 13, false);
        t.setTextColor(FG2);
        t.setPadding(dp(16), dp(10), dp(16), dp(12));
        return t;
    }

    int navMode() {
        try {
            return Settings.Secure.getInt(getContentResolver(), "navigation_mode");
        } catch (Exception e) {
            return -1;
        }
    }

    void openNavSettings(int want) {
        navPending = true;
        String best = null;
        int bestScore = 0;
        try {
            PackageInfo pi = getPackageManager().getPackageInfo("com.android.settings", PackageManager.GET_ACTIVITIES);
            if (pi.activities != null) {
                for (ActivityInfo ai : pi.activities) {
                    if (!ai.exported) continue;
                    String n = ai.name.toLowerCase(Locale.ROOT);
                    int sc = 0;
                    if (n.contains("systemnavigation") || n.contains("navigationmode")) sc = 6;
                    else if (n.contains("gesturesettings") && !n.contains("navigation")) sc = 5;
                    else if (n.contains("navigationbar") || n.contains("navbar")) sc = 4;
                    else if (n.contains("navigation") && !n.contains("gesture")) sc = 3;
                    else if (n.contains("gesturenavigation")) sc = 1;
                    if (sc > bestScore) {
                        bestScore = sc;
                        best = ai.name;
                    }
                }
            }
        } catch (Exception ignored) { }
        String hint = want == 1 ? "\"Sistem gezinmesi\" → \"Hareketle gezinme\"yi seç" : "\"Sistem gezinmesi\" → \"3 düğmeli gezinme\"yi seç";
        if (best != null) {
            try {
                Intent i = new Intent();
                i.setClassName("com.android.settings", best);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
                toast(hint);
                return;
            } catch (Exception ignored) { }
        }
        safeStart(new Intent(Settings.ACTION_SETTINGS));
        toast("Sistem → Hareketler → Sistem gezinmesi: " + hint);
    }

    // ================================================================== AIROS'un kendi uygulamaları

    void openInternal(AppItem a, View from) {
        if ("settings".equals(a.internal) && settingsOpen) return;
        if (appOpen != null && (appLayer.getVisibility() != View.VISIBLE || appLayer.getChildCount() == 0)) {
            // takılı kalmış durum: temizle
            appOpen = null;
            settingsOpen = false;
        }
        if (appOpen != null || root.getWidth() == 0) return;
        if (appAnim != null) {
            appAnim.cancel();
            appAnim = null;
        }
        RectF r = null;
        if (from != null && from.isAttachedToWindow()) {
            View iv = from instanceof LinearLayout && ((LinearLayout) from).getChildCount() > 0 ? ((LinearLayout) from).getChildAt(0) : from;
            int[] al = new int[2], rl = new int[2];
            iv.getLocationInWindow(al);
            root.getLocationInWindow(rl);
            float x = al[0] - rl[0], y = al[1] - rl[1];
            r = new RectF(x, y, x + iv.getWidth() * iv.getScaleX(), y + iv.getHeight() * iv.getScaleY());
        }
        if (sProg > 0f) {
            if (anim != null) anim.cancel();
            setSearch(0f);
            endSearchLayers();
            resetSearch();
            from = null;
        }
        if (menuOpen) dismissMenuNow();
        hideKb();
        appOpen = a.internal;
        appFrom = from;
        appRect = r;
        appLayer.removeAllViews();
        appPanel = new Glass.Panel(this, dp(40));
        appPanel.rim = false;
        View content;
        boolean lightBars = light;
        if ("settings".equals(a.internal)) {
            settingsOpen = true;
            appPanel.dark = light ? 0xF0F2F2F7 : 0xF00B0F1C;
            content = buildSettingsContent();
        } else if ("split".equals(a.internal)) {
            appPanel.dark = light ? 0xFFF7F7FA : 0xFF0D1018;
            content = buildSplit();
        } else if ("games".equals(a.internal)) {
            appPanel.dark = light ? 0xF0F2F2F7 : 0xE80B0E18;
            content = buildGames();
        } else if ("notes".equals(a.internal)) {
            appPanel.dark = light ? 0xF0F2F2F7 : 0xE00B0E18;
            content = buildNotes();
        } else if ("web".equals(a.internal)) {
            appPanel.dark = light ? 0xFFF7F7FA : 0xFF0D1018;
            if (webCache != null && webCacheView != null && !pendingIncog) {
                // Air Web kapanmaz: kaldığın sayfa açık kalır
                browser = webCache;
                content = webCacheView;
                if (content.getParent() instanceof ViewGroup) ((ViewGroup) content.getParent()).removeView(content);
                browser.resumeWeb();
                browser.applyColors();
                if (pendingUrl != null) browser.go(pendingUrl);
                lightBars = light;
            } else {
                browser = new Browser(this);
                content = browser.build(pendingIncog, pendingUrl);
                lightBars = light && !pendingIncog;
                if (!pendingIncog) {
                    if (webCache != null) webCache.destroy();
                    webCache = browser;
                    webCacheView = content;
                }
            }
            pendingIncog = false;
            pendingUrl = null;
        } else {
            appPanel.dark = 0xFA000000;
            content = buildCalc();
            lightBars = false;
        }
        setLightBars(lightBars);
        appPanel.addView(content, new FrameLayout.LayoutParams(MATCH, MATCH));
        appLayer.addView(appPanel, new FrameLayout.LayoutParams(MATCH, MATCH));
        appLayer.setVisibility(View.VISIBLE);
        animateApp(true, null);
    }

    void openWeb(String url, boolean incog) {
        AppItem a = byKey.get("airos:web");
        if (a == null) return;
        pendingUrl = url;
        pendingIncog = incog;
        openInternal(a, iconViews.get(a.key));
    }

    /** Air OS bölünmüş ekran: uygulamayı açar, sonra ekranı ikiye böler. Alttaki uygulamayı seçersin. */
    void splitScreen(AppItem a, View v) {
        if (AirAccess.inst == null) {
            askAccess();
            return;
        }
        if (!startApp(a, v, false)) return;
        afterLaunch(a);
        ui.postDelayed(() -> {
            if (!AirAccess.act(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN))
                toast("Bu uygulama bölünmüş ekranı desteklemiyor");
        }, 900);
    }

    /** Air OS bölünmüş ekran: üstte Air Web, altta Notlar; ortadaki çubukla boyut ayarlanır. */
    void openSplit() {
        if (appOpen != null) closeInternal();
        AppItem a = new AppItem();
        a.internal = "split";
        ui.postDelayed(() -> openInternal(a, null), appOpen == null ? 0 : 420);
    }

    View buildSplit() {
        final LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        final FrameLayout top = new FrameLayout(this), bot = new FrameLayout(this);
        browser = new Browser(this);
        top.addView(browser.build(false, null), new FrameLayout.LayoutParams(MATCH, MATCH));
        bot.addView(buildNotes(), new FrameLayout.LayoutParams(MATCH, MATCH));
        final LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(MATCH, 0, 0.55f);
        final LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(MATCH, 0, 0.45f);
        col.addView(top, tl);
        FrameLayout handle = new FrameLayout(this);
        handle.setBackgroundColor(light ? 0xFFE5E5EA : 0xFF000000);
        View pill = new View(this);
        GradientDrawable pd = new GradientDrawable();
        pd.setColor(light ? 0x66000000 : 0x99FFFFFF);
        pd.setCornerRadius(dp(3));
        pill.setBackground(pd);
        handle.addView(pill, new FrameLayout.LayoutParams(dp(48), dp(5), Gravity.CENTER));
        col.addView(handle, new LinearLayout.LayoutParams(MATCH, dp(22)));
        col.addView(bot, bl);
        handle.setOnTouchListener((hv, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                hv.getParent().requestDisallowInterceptTouchEvent(true);
                pill.animate().scaleX(1.3f).setDuration(150).start();
            }
            if (e.getActionMasked() == MotionEvent.ACTION_MOVE) {
                int[] loc = new int[2];
                col.getLocationOnScreen(loc);
                float f = (e.getRawY() - loc[1]) / Math.max(1f, col.getHeight());
                f = Math.max(0.22f, Math.min(0.78f, f));
                tl.weight = f;
                bl.weight = 1f - f;
                top.setLayoutParams(tl);
                bot.setLayoutParams(bl);
            }
            if (e.getActionMasked() == MotionEvent.ACTION_UP || e.getActionMasked() == MotionEvent.ACTION_CANCEL)
                pill.animate().scaleX(1f).setDuration(220).setInterpolator(new Spring(0.6, 14)).start();
            return true;
        });
        return col;
    }

    // ================================================================== Oyunlar (Air Oyun Modu)

    FrameLayout gamesBox;
    TextView[] gStat;
    Runnable gStatL;

    void setGame(String pkg, boolean on) {
        java.util.Set<String> add = new java.util.HashSet<>(sp.getStringSet("gm_add", new java.util.HashSet<>()));
        java.util.Set<String> rm = new java.util.HashSet<>(sp.getStringSet("gm_rm", new java.util.HashSet<>()));
        if (on) { add.add(pkg); rm.remove(pkg); } else { rm.add(pkg); add.remove(pkg); }
        sp.edit().putStringSet("gm_add", add).putStringSet("gm_rm", rm).apply();
        toast(on ? "Oyunlara eklendi" : "Oyunlardan çıkarıldı");
        loadApps();
    }

    View buildGames() {
        gamesBox = new FrameLayout(this);
        fillGames();
        final GameBoost gb = GameBoost.get(this);
        gStatL = this::updateGamesStats;
        gb.addListener(gStatL);
        gb.watch(gamesBox, true);
        return gamesBox;
    }

    void stopGamesStats() {
        GameBoost gb = GameBoost.get(this);
        if (gStatL != null) gb.removeListener(gStatL);
        gStatL = null;
        if (gamesBox != null) gb.watch(gamesBox, false);
        gStat = null;
    }

    void updateGamesStats() {
        if (gStat == null) return;
        GameBoost gb = GameBoost.get(this);
        long[] r = GameBoost.ram(this);
        gStat[0].setText(String.format(TR, "%.1f", r[0] / 1073741824f));
        gStat[1].setText(Math.round(GameBoost.temp(this)) + "°");
        gStat[2].setText(gb.ping >= 0 ? String.valueOf(gb.ping) : "—");
        gStat[3].setText(String.valueOf(Math.round(gb.refreshHz())));
    }

    void fillGames() {
        final FrameLayout box = gamesBox;
        if (box == null) return;
        final GameBoost gb = GameBoost.get(this);
        int sy = box.getChildCount() > 0 && box.getChildAt(0) instanceof ScrollView ? box.getChildAt(0).getScrollY() : 0;
        box.removeAllViews();
        final int ACC = 0xFF0A84FF;
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(18), insT + dp(12), dp(18), insB + dp(36));
        sv.addView(col);
        box.addView(sv, new FrameLayout.LayoutParams(MATCH, MATCH));

        TextView close = text("‹ Kapat", 17, false);
        close.setTextColor(ACC);
        close.setPadding(0, dp(8), dp(12), dp(8));
        close.setOnClickListener(x -> closeInternal());
        col.addView(close, new LinearLayout.LayoutParams(WRAP, WRAP));
        TextView title = text("Oyunlar", 34, true);
        title.setPadding(0, dp(10), 0, 0);
        col.addView(title);
        TextView sub = text("Air Oyun Modu", 15, false);
        sub.setTextColor(FG2);
        col.addView(sub);

        // durum
        LinearLayout stats = hrow();
        stats.setPadding(0, dp(18), 0, 0);
        String[] lab = {"GB boş RAM", "Pil ısısı", "ms ping", "Hz ekran"};
        gStat = new TextView[4];
        for (int i = 0; i < 4; i++) {
            LinearLayout b = new LinearLayout(this);
            b.setOrientation(LinearLayout.VERTICAL);
            b.setGravity(Gravity.CENTER);
            b.setPadding(dp(2), dp(14), dp(2), dp(12));
            GradientDrawable d = new GradientDrawable();
            d.setColor(CARD);
            d.setCornerRadius(dp(18));
            if (!light) d.setStroke(1, 0x14FFFFFF);
            b.setBackground(d);
            gStat[i] = text("—", 21, true);
            gStat[i].setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            b.addView(gStat[i]);
            TextView l = text(lab[i], 11, false);
            l.setTextColor(FG2);
            l.setSingleLine(true);
            b.addView(l);
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(0, WRAP, 1f);
            if (i > 0) bl.leftMargin = dp(8);
            stats.addView(b, bl);
        }
        col.addView(stats);
        updateGamesStats();

        // hızlandır
        final LinearLayout boost = hrow();
        boost.setGravity(Gravity.CENTER);
        GradientDrawable bd = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF0A84FF, 0xFF5E5CE6});
        bd.setCornerRadius(dp(20));
        boost.setBackground(bd);
        boost.setStateListAnimator(pressAnim(0.95f));
        Glyph bolt = new Glyph(this, "bolt", Color.WHITE, 0);
        boost.addView(bolt, new LinearLayout.LayoutParams(dp(24), dp(24)));
        final TextView bt = text("Hızlandır", 18, true);
        bt.setTextColor(Color.WHITE);
        bt.setPadding(dp(8), 0, 0, 0);
        boost.addView(bt);
        boost.setOnClickListener(x -> {
            bt.setText("Hızlandırılıyor…");
            bolt.animate().rotationBy(360).setDuration(700).start();
            gb.boost(msg -> {
                bt.setText("Hazır · " + msg);
                updateGamesStats();
                ui.postDelayed(() -> bt.setText("Hızlandır"), 4000);
            });
        });
        LinearLayout.LayoutParams bol = new LinearLayout.LayoutParams(MATCH, dp(58));
        bol.topMargin = dp(14);
        col.addView(boost, bol);

        // oyunlar
        section(col, "OYUNLARIN");
        LinearLayout g = group(col);
        g.setPadding(dp(6), dp(14), dp(6), dp(6));
        ArrayList<AppItem> games = new ArrayList<>();
        for (AppItem a : apps) if (a.cat == 0 && a.internal == null) games.add(a);
        LinearLayout row = null;
        for (int k = 0; k < games.size(); k++) {
            if (k % 4 == 0) {
                row = hrow();
                row.setGravity(Gravity.TOP);
                g.addView(row, new LinearLayout.LayoutParams(MATCH, WRAP));
            }
            AppItem a = games.get(k);
            LinearLayout ic = makeIcon();
            bind(ic, a, true);
            TextView lt = (TextView) ic.getChildAt(1);
            lt.setShadowLayer(0, 0, 0, 0);
            lt.setTextColor(FG);
            ic.setPadding(0, 0, 0, dp(12));
            hook(ic, a);
            row.addView(ic, new LinearLayout.LayoutParams(0, WRAP, 1f));
        }
        if (row != null) for (int k = games.size() % 4; k > 0 && k < 4; k++) row.addView(new Space(this), new LinearLayout.LayoutParams(0, 1, 1f));
        if (games.isEmpty()) {
            TextView e = text("Henüz oyun yok. Yüklediğin oyunlar burada toplanır.", 15, false);
            e.setTextColor(FG2);
            e.setGravity(Gravity.CENTER);
            e.setPadding(dp(16), dp(18), dp(16), dp(18));
            g.addView(e);
        }
        TextView addG = text("+ Oyun ekle", 16, false);
        addG.setTextColor(ACC);
        addG.setGravity(Gravity.CENTER);
        addG.setPadding(0, dp(10), 0, dp(10));
        addG.setOnClickListener(x -> pickGames());
        g.addView(addG, new LinearLayout.LayoutParams(MATCH, WRAP));

        // oyun içi
        section(col, "OYUN İÇİ");
        g = group(col);
        g.addView(iconRowView("moon", 0xFF5E5CE6, "Sessiz mod", sw(sp.getBoolean("gm_dnd", true), on -> sp.edit().putBoolean("gm_dnd", on).apply())));
        dividerI(g);
        g.addView(iconRowView("bolt", 0xFFFF9F0A, "Otomatik hızlandır", sw(sp.getBoolean("gm_boost", true), on -> sp.edit().putBoolean("gm_boost", on).apply())));
        dividerI(g);
        g.addView(iconRowView("gauge", 0xFF34C759, "FPS ve ping sayacı", sw(sp.getBoolean("gm_hud", true), gb::setHud)));
        dividerI(g);
        g.addView(iconRowView("sun", 0xFFFFCC00, "Parlaklığı sabitle", sw(sp.getBoolean("gm_bright", false), on -> sp.edit().putBoolean("gm_bright", on).apply())));
        dividerI(g);
        g.addView(iconRowView("aim", 0xFFFF3B30, "Nişangah", sw(sp.getBoolean("gm_cross", false), gb::setCross)));

        // nişangah önizleme
        LinearLayout cbox = new LinearLayout(this);
        cbox.setOrientation(LinearLayout.VERTICAL);
        cbox.setPadding(dp(14), dp(4), dp(14), dp(14));
        g.addView(cbox);
        LinearLayout styles = hrow();
        final ArrayList<GameBoost.CrossView> pvs = new ArrayList<>();
        final int ci = sp.getInt("gm_ccolor", 0);
        for (int s2 = 0; s2 < 4; s2++) {
            final int st = s2;
            GameBoost.CrossView pv = new GameBoost.CrossView(this, s2, GameBoost.CROSS_COLORS[ci], sp.getInt("gm_csize", 1));
            pvs.add(pv);
            pv.setOnClickListener(x -> {
                sp.edit().putInt("gm_cstyle", st).apply();
                gb.refreshCross();
                fillGames();
            });
            LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(0, dp(56), 1f);
            if (s2 > 0) pl.leftMargin = dp(8);
            styles.addView(pv, pl);
        }
        int cs = sp.getInt("gm_cstyle", 2);
        for (int k = 0; k < 4; k++) {
            GradientDrawable d = new GradientDrawable();
            d.setColor(0xFF1C1F26);
            d.setCornerRadius(dp(14));
            if (k == cs) d.setStroke(dp(2.5f), ACC);
            pvs.get(k).setBackground(d);
        }
        cbox.addView(styles);
        LinearLayout colors = hrow();
        colors.setPadding(0, dp(12), 0, 0);
        for (int k = 0; k < GameBoost.CROSS_COLORS.length; k++) {
            final int ck = k;
            View d = new View(this);
            GradientDrawable dd = new GradientDrawable();
            dd.setShape(GradientDrawable.OVAL);
            dd.setColor(GameBoost.CROSS_COLORS[k]);
            dd.setStroke(dp(k == ci ? 3 : 1), k == ci ? ACC : (light ? 0x33000000 : 0x33FFFFFF));
            d.setBackground(dd);
            d.setOnClickListener(x -> {
                sp.edit().putInt("gm_ccolor", ck).apply();
                gb.refreshCross();
                fillGames();
            });
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(dp(30), dp(30));
            dl.rightMargin = dp(10);
            colors.addView(d, dl);
        }
        colors.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        colors.addView(seg(new String[]{"S", "M", "L"}, sp.getInt("gm_csize", 1), k -> {
            sp.edit().putInt("gm_csize", k).apply();
            gb.refreshCross();
            fillGames();
        }));
        cbox.addView(colors);

        // izinler
        section(col, "İZİNLER");
        g = group(col);
        g.addView(iconRow("grid", 0xFF0A84FF, "Üstte gösterme", GameBoost.canOverlay(this) ? "Açık" : "Kapalı", () -> {
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
            } catch (Exception e) {
                safeStart(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
            }
        }));
        dividerI(g);
        g.addView(iconRow("pad", 0xFF34C759, "Oyun algılama", AirAccess.inst != null ? "Açık" : "Kapalı",
                () -> safeStart(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))));
        dividerI(g);
        android.app.NotificationManager nm = (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        g.addView(iconRow("moon", 0xFF5E5CE6, "Rahatsız Etmeyin erişimi", nm.isNotificationPolicyAccessGranted() ? "Açık" : "Kapalı",
                () -> safeStart(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))));
        dividerI(g);
        g.addView(iconRow("gauge", 0xFFFF9500, "Gerçek FPS ölçümü", GameBoost.realFpsOk(this) ? "Açık" : "Kapalı", this::fpsHelp));

        TextView hint = text("Oyundayken ekranın sağ kenarındaki çizgiyi içeri kaydır: oyun paneli açılır.", 13, false);
        hint.setTextColor(FG2);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(dp(10), dp(18), dp(10), 0);
        col.addView(hint);
        final int fy = sy;
        if (fy > 0) sv.post(() -> sv.scrollTo(0, fy));
    }

    void fpsHelp() {
        final String cmd = "adb shell pm grant " + getPackageName() + " android.permission.DUMP";
        new AlertDialog.Builder(this, dialogTheme())
                .setTitle("Gerçek FPS ölçümü")
                .setMessage(GameBoost.realFpsOk(this)
                        ? "Açık. Oyun panelinde oyunun gerçek FPS'i gösteriliyor."
                        : "Android, oyunun FPS'ini okumaya normal uygulamalara izin vermiyor. Bir kere bilgisayardan (veya Shizuku / kablosuz hata ayıklama ile) şu komutu çalıştırınca gerçek FPS açılır:\n\n" + cmd
                        + "\n\nİzin yokken panelde ekran yenileme hızı (Hz) gösterilir.")
                .setPositiveButton(GameBoost.realFpsOk(this) ? "Tamam" : "Komutu kopyala", (d, w) -> {
                    if (GameBoost.realFpsOk(this)) return;
                    android.content.ClipboardManager cb = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    cb.setPrimaryClip(android.content.ClipData.newPlainText("adb", cmd));
                    toast("Kopyalandı");
                })
                .setNegativeButton("Kapat", null)
                .show();
    }

    void pickGames() {
        final ArrayList<AppItem> all = new ArrayList<>();
        for (AppItem a : apps) if (a.internal == null) all.add(a);
        String[] names = new String[all.size()];
        final boolean[] chk = new boolean[all.size()];
        for (int i = 0; i < all.size(); i++) {
            names[i] = all.get(i).label;
            chk[i] = all.get(i).cat == 0;
        }
        final boolean[] orig = chk.clone();
        new AlertDialog.Builder(this, dialogTheme())
                .setTitle("Oyunları seç")
                .setMultiChoiceItems(names, chk, (d, w, v) -> chk[w] = v)
                .setPositiveButton("Kaydet", (d, w) -> {
                    java.util.Set<String> add = new java.util.HashSet<>(sp.getStringSet("gm_add", new java.util.HashSet<>()));
                    java.util.Set<String> rm = new java.util.HashSet<>(sp.getStringSet("gm_rm", new java.util.HashSet<>()));
                    for (int i = 0; i < all.size(); i++) {
                        if (chk[i] == orig[i]) continue;
                        String p = all.get(i).pkg;
                        if (chk[i]) { add.add(p); rm.remove(p); } else { rm.add(p); add.remove(p); }
                    }
                    sp.edit().putStringSet("gm_add", add).putStringSet("gm_rm", rm).apply();
                    loadApps();
                })
                .setNegativeButton("Vazgeç", null)
                .show();
    }

    void askAccess() {
        new AlertDialog.Builder(this, dialogTheme())
                .setTitle("Air OS izni")
                .setMessage("Kontrol Merkezi'ndeki kilit tuşu için Erişilebilirlik'te \"Air OS\"u bir kere açman gerekiyor.")
                .setPositiveButton("Aç", (d, w) -> safeStart(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)))
                .setNegativeButton("İptal", null)
                .show();
    }

    /** iOS tarzı klasör: tüm oyunlar burada toplanır. */
    void openFolder(View from) {
        if (folderOpen) return;
        folderOpen = true;
        if (folderLayer == null) {
            folderLayer = new FrameLayout(this);
            root.addView(folderLayer, root.indexOfChild(menuLayer), new FrameLayout.LayoutParams(MATCH, MATCH));
        }
        folderLayer.removeAllViews();
        folderLayer.setVisibility(View.VISIBLE);
        final ColorDrawable dim = new ColorDrawable(0x66000000);
        dim.setAlpha(0);
        folderLayer.setBackground(dim);
        folderLayer.setClickable(true);
        folderLayer.setOnClickListener(x -> closeFolder(true));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView title = text("Oyunlar", 28, true);
        title.setTextColor(Color.WHITE);
        title.setShadowLayer(dp(6), 0, dp(1), 0x66000000);
        title.setPadding(0, 0, 0, dp(16));
        title.setGravity(Gravity.CENTER);
        col.addView(title, new LinearLayout.LayoutParams(MATCH, WRAP));
        Glass.Panel p = new Glass.Panel(this, dp(34));
        p.dark = light ? 0 : 0x1A000000;
        p.setClickable(true);
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(dp(10), dp(18), dp(10), dp(8));
        ArrayList<AppItem> games = new ArrayList<>();
        for (AppItem a : apps) if (a.cat == 0 && a.internal == null) games.add(a);
        LinearLayout row = null;
        for (int k = 0; k < games.size(); k++) {
            if (k % 4 == 0) {
                row = hrow();
                grid.addView(row, new LinearLayout.LayoutParams(MATCH, dp(108)));
            }
            AppItem a = games.get(k);
            LinearLayout ic = makeIcon();
            bind(ic, a, true);
            hook(ic, a);
            row.addView(ic, new LinearLayout.LayoutParams(0, MATCH, 1f));
        }
        if (row != null) for (int k = games.size() % 4; k > 0 && k < 4; k++) row.addView(new Space(this), new LinearLayout.LayoutParams(0, 1, 1f));
        if (games.isEmpty()) {
            TextView e = text("Henüz oyun yok. Yüklediğin oyunlar burada toplanır.", 15, false);
            e.setTextColor(light ? 0x99000000 : 0xCCFFFFFF);
            e.setGravity(Gravity.CENTER);
            e.setPadding(dp(20), dp(30), dp(20), dp(36));
            grid.addView(e);
        }
        android.widget.ScrollView sv = new android.widget.ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(grid);
        p.addView(sv, new FrameLayout.LayoutParams(MATCH, WRAP));
        int fw = root.getWidth() - dp(40);
        col.addView(p, new LinearLayout.LayoutParams(fw, WRAP));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(MATCH, WRAP, Gravity.CENTER);
        folderLayer.addView(col, lp);
        RectF r = iconRect(from);
        col.setPivotX(root.getWidth() / 2f);
        col.setPivotY(dp(160));
        col.setScaleX(0.2f);
        col.setScaleY(0.2f);
        col.setAlpha(0f);
        col.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(520)
                .setInterpolator(new Spring(0.7, 11)).setUpdateListener(x -> p.invalidate()).start();
        fadeDim(dim, 0, 255, 260);
        homeLayer.animate().scaleX(0.94f).scaleY(0.94f).alpha(0.5f).setDuration(300).start();
    }

    void closeFolder(boolean animate) {
        if (!folderOpen) return;
        folderOpen = false;
        homeLayer.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(260).start();
        if (!animate || folderLayer.getChildCount() == 0) {
            folderLayer.removeAllViews();
            folderLayer.setVisibility(View.GONE);
            return;
        }
        View col = folderLayer.getChildAt(0);
        col.animate().scaleX(0.6f).scaleY(0.6f).alpha(0f).setDuration(200).withEndAction(() -> {
            if (folderOpen) return;
            folderLayer.removeAllViews();
            folderLayer.setVisibility(View.GONE);
        }).start();
    }

    void closeInternal() {
        if (appOpen == null) return;
        if ("games".equals(appOpen)) stopGamesStats();
        appOpen = null;
        settingsOpen = false;
        imeView = null;
        hideKb();
        setLightBars(false);
        final Browser br = browser;
        browser = null;
        if (br != null && br == webCache) br.pauseWeb();
        final View from = appFrom;
        final Glass.Panel closing = appPanel;
        animateApp(false, () -> {
            if (appPanel != closing) {
                // bu arada başka bir Air uygulaması açıldı: sadece eskisini kaldır
                if (closing != null && closing.getParent() == appLayer) appLayer.removeView(closing);
                if (br != null && br != webCache) br.destroy();
                return;
            }
            if (webCacheView != null && webCacheView.getParent() instanceof ViewGroup)
                ((ViewGroup) webCacheView.getParent()).removeView(webCacheView);
            appLayer.removeAllViews();
            appLayer.setVisibility(View.GONE);
            appPanel = null;
            notesBox = null;
            lockPreview = null;
            if (br != null && br != webCache) br.destroy();
            if (from != null) from.setAlpha(1f);
            homeLayer.setScaleX(1f);
            homeLayer.setScaleY(1f);
            homeLayer.setAlpha(1f);
            invalidateGlass();
        });
    }

    void animateApp(final boolean open, final Runnable end) {
        final Glass.Panel pnl = appPanel;
        if (pnl == null) return;
        final int w = root.getWidth(), h = root.getHeight();
        final RectF r = appRect;
        final View content = pnl.getChildAt(0);
        final View from = appFrom;
        pnl.setPivotX(0f);
        pnl.setPivotY(0f);
        final float sx0 = r != null ? r.width() / w : 0.86f;
        final float sy0 = r != null ? r.height() / h : 0.86f;
        final float tx0 = r != null ? r.left : w * 0.07f;
        final float ty0 = r != null ? r.top : h * 0.07f;
        final float rad0 = r != null ? (r.width() * 0.24f) / sx0 : dp(40);
        final float rad1 = dp(34);
        ValueAnimator va = ValueAnimator.ofFloat(open ? 0f : 1f, open ? 1f : 0f);
        if (!open) appAnim = va;
        va.setDuration(open ? 460 : 380);
        va.setInterpolator(open ? new Spring(0.84, 10.5) : new PathInterpolator(0.3f, 0f, 0.15f, 1f));
        va.addUpdateListener(x -> {
            float f = (float) x.getAnimatedValue();
            pnl.setScaleX(sx0 + (1f - sx0) * f);
            pnl.setScaleY(sy0 + (1f - sy0) * f);
            pnl.setTranslationX(tx0 * (1f - f));
            pnl.setTranslationY(ty0 * (1f - f));
            pnl.radius = rad0 + (rad1 - rad0) * f;
            if (content != null) content.setAlpha(Math.max(0f, Math.min(1f, (f - 0.3f) / 0.5f)));
            if (r == null) pnl.setAlpha(Math.min(1f, f * 2f));
            pnl.invalidate();
            float hs = 1f - 0.06f * f;
            homeLayer.setScaleX(hs);
            homeLayer.setScaleY(hs);
            homeLayer.setAlpha(1f - 0.35f * f);
            if (from != null) from.setAlpha(f > 0.03f ? 0f : 1f);
        });
        va.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator a) {
                if (appAnim == va) appAnim = null;
                if (end != null) end.run();
            }
        });
        va.start();
    }

    ValueAnimator appAnim;

    TextView pill(String s, int bg, int fg) {
        TextView t = text(s, 15, true);
        t.setTextColor(fg);
        t.setGravity(Gravity.CENTER);
        GradientDrawable d = new GradientDrawable();
        d.setColor(bg);
        d.setCornerRadius(dp(18));
        t.setBackground(d);
        t.setPadding(dp(14), dp(8), dp(14), dp(8));
        t.setStateListAnimator(pressAnim(0.92f));
        return t;
    }

    // ---- Notlar

    static final int NOTE_Y = 0xFFE0A800;

    JSONArray notes() {
        try {
            return new JSONArray(sp.getString("notes", ""));
        } catch (Exception e) {
            JSONArray j = new JSONArray();
            try {
                JSONObject o = new JSONObject();
                o.put("t", "Air OS'a hoş geldin\nBu not Air OS'un kendi Notlar uygulamasında. + ile yeni not ekle, nota dokunup düzenle.");
                o.put("d", System.currentTimeMillis());
                j.put(o);
            } catch (Exception ignored) { }
            return j;
        }
    }

    void saveNotes(JSONArray j) {
        sp.edit().putString("notes", j.toString()).apply();
    }

    View buildNotes() {
        notesBox = new FrameLayout(this);
        showNotesList();
        return notesBox;
    }

    void showNotesList() {
        final FrameLayout box = notesBox;
        if (box == null) return;
        imeView = null;
        hideKb();
        boolean back = box.getTag() != null;
        box.setTag(null);
        box.removeAllViews();
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), insT + dp(12), dp(20), 0);

        LinearLayout top = hrow();
        TextView close = text("‹ Kapat", 17, false);
        close.setTextColor(NOTE_Y);
        close.setPadding(0, dp(8), dp(12), dp(8));
        close.setOnClickListener(x -> closeInternal());
        top.addView(close, new LinearLayout.LayoutParams(0, WRAP, 1f));
        TextView add = pill("+ Yeni", NOTE_Y, Color.BLACK);
        add.setOnClickListener(x -> editNote(-1));
        top.addView(add);
        col.addView(top);

        TextView title = text("Notlar", 34, true);
        title.setPadding(0, dp(10), 0, 0);
        col.addView(title);
        final JSONArray j = notes();
        TextView cnt = text(j.length() + " not", 14, false);
        cnt.setTextColor(FG2);
        cnt.setPadding(0, dp(2), 0, dp(8));
        col.addView(cnt);

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setClipToPadding(false);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, 0, 0, insB + dp(30));
        SimpleDateFormat df = new SimpleDateFormat("d MMM HH:mm", TR);
        for (int k = 0; k < j.length(); k++) {
            JSONObject o = j.optJSONObject(k);
            if (o == null) continue;
            final int idx = k;
            String t = o.optString("t");
            String[] parts = t.split("\n", 2);
            String head = parts[0].trim().isEmpty() ? "Yeni not" : parts[0].trim();
            String rest = parts.length > 1 ? parts[1].replace('\n', ' ').trim() : "Ek metin yok";
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            GradientDrawable cd = new GradientDrawable();
            cd.setColor(CARD);
            cd.setCornerRadius(dp(18));
            if (!light) cd.setStroke(1, 0x14FFFFFF);
            card.setBackground(cd);
            card.setPadding(dp(16), dp(14), dp(16), dp(14));
            TextView h = text(head, 17, true);
            h.setSingleLine(true);
            h.setEllipsize(TextUtils.TruncateAt.END);
            TextView sub = text(df.format(new Date(o.optLong("d"))) + "   " + rest, 14, false);
            sub.setTextColor(FG2);
            sub.setSingleLine(true);
            sub.setEllipsize(TextUtils.TruncateAt.END);
            sub.setPadding(0, dp(4), 0, 0);
            card.addView(h);
            card.addView(sub);
            card.setStateListAnimator(pressAnim(0.97f));
            card.setOnClickListener(x -> editNote(idx));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, WRAP);
            lp.topMargin = dp(10);
            list.addView(card, lp);
        }
        if (j.length() == 0) {
            TextView e = text("Henüz not yok. + Yeni ile başla.", 15, false);
            e.setTextColor(FG2);
            e.setPadding(0, dp(30), 0, 0);
            e.setGravity(Gravity.CENTER);
            list.addView(e, new LinearLayout.LayoutParams(MATCH, WRAP));
        }
        sv.addView(list);
        col.addView(sv, new LinearLayout.LayoutParams(MATCH, 0, 1f));
        box.addView(col, new FrameLayout.LayoutParams(MATCH, MATCH));
        if (back) slideIn(col, -1);
    }

    void slideIn(View v, int dir) {
        v.setTranslationX(dir * dp(60));
        v.setAlpha(0f);
        v.animate().translationX(0f).alpha(1f).setDuration(300)
                .setInterpolator(new PathInterpolator(0.2f, 0.9f, 0.2f, 1f)).start();
    }

    void editNote(int idx0) {
        final FrameLayout box = notesBox;
        if (box == null) return;
        JSONArray arr = notes();
        if (idx0 < 0) {
            JSONArray n = new JSONArray();
            JSONObject o = new JSONObject();
            try {
                o.put("t", "");
                o.put("d", System.currentTimeMillis());
            } catch (Exception ignored) { }
            n.put(o);
            for (int k = 0; k < arr.length(); k++) n.put(arr.opt(k));
            arr = n;
            saveNotes(arr);
        }
        final JSONArray ja = arr;
        final int idx = idx0 < 0 ? 0 : idx0;
        final JSONObject obj = ja.optJSONObject(idx);
        if (obj == null) return;
        box.setTag("edit");
        box.removeAllViews();
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), insT + dp(12), dp(20), insB + dp(10));
        imeView = col;
        imeExtra = dp(10);

        final EditText ed = new EditText(this);
        LinearLayout top = hrow();
        TextView back = text("‹ Notlar", 17, false);
        back.setTextColor(NOTE_Y);
        back.setPadding(0, dp(8), dp(12), dp(8));
        back.setOnClickListener(x -> {
            if (ed.getText().toString().trim().isEmpty()) {
                ja.remove(idx);
                saveNotes(ja);
            }
            showNotesList();
        });
        top.addView(back, new LinearLayout.LayoutParams(0, WRAP, 1f));
        TextView del = pill("Sil", 0x33FF453A, RED);
        del.setOnClickListener(x -> {
            ja.remove(idx);
            saveNotes(ja);
            showNotesList();
        });
        top.addView(del);
        col.addView(top);

        ed.setBackground(null);
        ed.setTextColor(FG);
        ed.setHintTextColor(FG3);
        ed.setHint("İlk satır başlık olur…");
        ed.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        ed.setGravity(Gravity.TOP);
        ed.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        ed.setPadding(0, dp(14), 0, dp(14));
        ed.setText(obj.optString("t"));
        ed.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable e) {
                try {
                    obj.put("t", e.toString());
                    obj.put("d", System.currentTimeMillis());
                } catch (Exception ignored) { }
                saveNotes(ja);
            }
        });
        col.addView(ed, new LinearLayout.LayoutParams(MATCH, 0, 1f));
        box.addView(col, new FrameLayout.LayoutParams(MATCH, MATCH));
        slideIn(col, 1);
        if (idx0 < 0) {
            ed.post(() -> {
                ed.requestFocus();
                InputMethodManager im = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                if (im != null) im.showSoftInput(ed, InputMethodManager.SHOW_IMPLICIT);
            });
        }
    }

    // ---- Hesap Makinesi

    View buildCalc() {
        cCur = "0";
        cAcc = 0;
        cOp = 0;
        cFresh = false;
        cHasAcc = false;
        cOps.clear();
        int w = root.getWidth(), h = root.getHeight();
        int gap = dp(14);
        int size = (w - dp(20) * 2 - gap * 3) / 4;
        size = Math.min(size, (h - insT - insB - dp(230) - gap * 4) / 5);

        FrameLayout box = new FrameLayout(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        col.setPadding(dp(20), insT + dp(60), dp(20), insB + dp(26));

        cDisp = new TextView(this);
        cDisp.setTextColor(Color.WHITE);
        cDisp.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        cDisp.setGravity(Gravity.END | Gravity.BOTTOM);
        cDisp.setSingleLine(true);
        cDisp.setAutoSizeTextTypeUniformWithConfiguration(28, 88, 2, TypedValue.COMPLEX_UNIT_SP);
        cDisp.setPadding(dp(8), 0, dp(8), dp(6));
        col.addView(cDisp, new LinearLayout.LayoutParams(MATCH, dp(112)));

        String[][] rowsK = {{"AC", "±", "%", "÷"}, {"7", "8", "9", "×"}, {"4", "5", "6", "−"}, {"1", "2", "3", "+"}, {"0", ",", "="}};
        for (String[] rk : rowsK) {
            LinearLayout row = hrow();
            for (int k = 0; k < rk.length; k++) {
                String key = rk[k];
                boolean wide = key.equals("0");
                boolean fn = key.equals("AC") || key.equals("±") || key.equals("%");
                boolean op = "÷×−+=".contains(key);
                int bg = fn ? 0xFFA5A5A5 : op ? 0xFFFF9F0A : 0xFF333333;
                int fg = fn ? Color.BLACK : Color.WHITE;
                TextView t = text(key, fn ? 28 : 36, false);
                t.setTextColor(fg);
                t.setGravity(wide ? (Gravity.CENTER_VERTICAL | Gravity.START) : Gravity.CENTER);
                if (wide) t.setPadding(size * 2 / 5, 0, 0, 0);
                GradientDrawable d = new GradientDrawable();
                d.setColor(bg);
                d.setCornerRadius(size / 2f);
                t.setBackground(d);
                t.setStateListAnimator(pressAnim(0.9f));
                t.setOnClickListener(x -> {
                    x.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                    cPress(key);
                });
                if (key.equals("AC")) cAc = t;
                if (op && !key.equals("=")) cOps.put(key.charAt(0), t);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(wide ? size * 2 + gap : size, size);
                if (k < rk.length - 1) lp.rightMargin = gap;
                row.addView(t, lp);
            }
            LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(WRAP, WRAP);
            rl.topMargin = gap;
            col.addView(row, rl);
        }
        box.addView(col, new FrameLayout.LayoutParams(MATCH, MATCH));

        TextView close = text("‹ Kapat", 17, false);
        close.setTextColor(0xFFFF9F0A);
        close.setPadding(dp(20), insT + dp(14), dp(20), dp(10));
        close.setOnClickListener(x -> closeInternal());
        box.addView(close, new FrameLayout.LayoutParams(WRAP, WRAP));
        cUpdate();
        return box;
    }

    double cParse(String s) {
        try {
            return Double.parseDouble(s);
        } catch (Exception e) {
            return 0;
        }
    }

    String cFmt(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return "Hata";
        String s = new BigDecimal(v).round(new MathContext(10)).stripTrailingZeros().toPlainString();
        if (s.replace("-", "").replace(".", "").length() > 12) s = String.format(Locale.US, "%.5e", v);
        return s;
    }

    double cApply(double a, double b, char op) {
        switch (op) {
            case '+': return a + b;
            case '−': return a - b;
            case '×': return a * b;
            case '÷': return b == 0 ? Double.NaN : a / b;
        }
        return b;
    }

    void cPress(String k) {
        if (cDisp == null) return;
        if (cCur.equals("Hata") && !k.equals("AC")) {
            cCur = "0";
            cHasAcc = false;
            cOp = 0;
        }
        switch (k) {
            case "AC":
                if (!cCur.equals("0") && !cFresh) cCur = "0";
                else {
                    cCur = "0";
                    cHasAcc = false;
                    cOp = 0;
                }
                cFresh = false;
                break;
            case "±":
                if (!cCur.equals("0")) cCur = cCur.startsWith("-") ? cCur.substring(1) : "-" + cCur;
                break;
            case "%":
                cCur = cFmt(cParse(cCur) / 100);
                break;
            case "÷": case "×": case "−": case "+": {
                char o = k.charAt(0);
                if (cHasAcc && cOp != 0 && !cFresh) {
                    cAcc = cApply(cAcc, cParse(cCur), cOp);
                    cCur = cFmt(cAcc);
                } else {
                    cAcc = cParse(cCur);
                }
                cHasAcc = true;
                cOp = o;
                cFresh = true;
                break;
            }
            case "=":
                if (cHasAcc && cOp != 0) {
                    cCur = cFmt(cApply(cAcc, cParse(cCur), cOp));
                    cHasAcc = false;
                    cOp = 0;
                    cFresh = true;
                }
                break;
            case ",":
                if (cFresh) {
                    cCur = "0.";
                    cFresh = false;
                } else if (!cCur.contains(".")) cCur += ".";
                break;
            default:
                if (cFresh || cCur.equals("0")) {
                    cCur = k;
                    cFresh = false;
                } else if (cCur.equals("-0")) {
                    cCur = "-" + k;
                } else if (cCur.replace("-", "").replace(".", "").length() < 9) {
                    cCur += k;
                }
        }
        cUpdate();
    }

    void cUpdate() {
        if (cDisp == null) return;
        String s = cCur;
        if (!s.equals("Hata") && !s.contains("e")) {
            boolean neg = s.startsWith("-");
            if (neg) s = s.substring(1);
            int dot = s.indexOf('.');
            String ip = dot >= 0 ? s.substring(0, dot) : s;
            String fp = dot >= 0 ? s.substring(dot + 1) : null;
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < ip.length(); i++) {
                if (i > 0 && (ip.length() - i) % 3 == 0) sb.append('.');
                sb.append(ip.charAt(i));
            }
            s = (neg ? "-" : "") + sb + (fp != null ? "," + fp : "");
        } else {
            s = s.replace('.', ',');
        }
        cDisp.setText(s);
        if (cAc != null) cAc.setText(!cCur.equals("0") && !cFresh ? "C" : "AC");
        for (java.util.Map.Entry<Character, TextView> en : cOps.entrySet()) {
            boolean on = en.getKey() == cOp && cFresh;
            TextView t = en.getValue();
            ((GradientDrawable) t.getBackground()).setColor(on ? Color.WHITE : 0xFFFF9F0A);
            t.setTextColor(on ? 0xFFFF9F0A : Color.WHITE);
        }
    }

    // ================================================================== sistem

    void maybeAskDefault() {
        try {
            Intent h = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
            ResolveInfo r = getPackageManager().resolveActivity(h, PackageManager.MATCH_DEFAULT_ONLY);
            if (r != null && r.activityInfo != null && getPackageName().equals(r.activityInfo.packageName)) return;
        } catch (Exception ignored) { }
        new AlertDialog.Builder(this, light ? android.R.style.Theme_DeviceDefault_Light_Dialog_Alert : android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Air OS hazır")
                .setMessage("Ana ekran tuşuna basınca Air OS açılsın mı?")
                .setPositiveButton("Varsayılan yap", (d, w) -> openHomeSettings())
                .setNegativeButton("Sonra", null)
                .show();
    }

    void openHomeSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
        } catch (Exception e) {
            safeStart(new Intent(Settings.ACTION_SETTINGS));
        }
    }

    void expandNotifications() {
        try {
            Object s = getSystemService("statusbar");
            Class.forName("android.app.StatusBarManager").getMethod("expandNotificationsPanel").invoke(s);
        } catch (Throwable ignored) { }
    }

    int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    void shadow(TextView t) {
        t.setShadowLayer(dp(4), 0, dp(1), 0x99000000);
    }

    void hideKb() {
        InputMethodManager im = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (im != null && root != null) im.hideSoftInputFromWindow(root.getWindowToken(), 0);
        View f = getCurrentFocus();
        if (f != null && f != root && root != null) root.requestFocus();
    }

    void showKb() {
        search.requestFocus();
        InputMethodManager im = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (im != null) im.showSoftInput(search, InputMethodManager.SHOW_IMPLICIT);
    }

    void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    void safeStart(Intent i) {
        try {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {
            toast("Açılamadı");
        }
    }

    ArrayList<String> getList(String k) {
        ArrayList<String> l = new ArrayList<>();
        for (String x : sp.getString(k, "").split("\n")) if (!x.isEmpty()) l.add(x);
        return l;
    }

    void putList(String k, List<String> l) {
        sp.edit().putString(k, TextUtils.join("\n", l)).apply();
    }

    // ================================================================== arama listesi

    class AppAdapter extends BaseAdapter {
        ArrayList<AppItem> data = new ArrayList<>();

        @Override public int getCount() { return data.size(); }
        @Override public Object getItem(int p) { return data.get(p); }
        @Override public long getItemId(int p) { return p; }

        @Override
        public View getView(int p, View cv, ViewGroup parent) {
            LinearLayout l = cv instanceof LinearLayout ? (LinearLayout) cv : makeIcon();
            bind(l, data.get(p), true);
            TextView t = (TextView) l.getChildAt(1);
            t.setTextColor(FG);
            if (light) t.setShadowLayer(0, 0, 0, 0);
            else shadow(t);
            return l;
        }
    }

    // ================================================================== kök görünüm: duvar kâğıdı + dikey kaydırma

    class Root extends FrameLayout {
        final int slop, fling;
        float x0, y0, dragY0, dragP0;
        int dragSign;
        boolean drag, notif;
        VelocityTracker vt;

        Root(Context c) {
            super(c);
            setWillNotDraw(false);
            ViewConfiguration vc = ViewConfiguration.get(c);
            slop = vc.getScaledTouchSlop();
            fling = vc.getScaledMinimumFlingVelocity() * 4;
            setMotionEventSplittingEnabled(false);
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            if (w > 0 && h > 0 && (w != ow || h != oh)) {
                post(() -> {
                    loadWallpaper();
                    if (iconStyle == Icons.AIROS && wall == -1) loadApps();
                    buildHome();
                });
            }
        }

        @Override
        protected void onDraw(Canvas c) {
            if (wallSource == 0) return;
            if (wallBmp != null) c.drawBitmap(wallBmp, wallOff, 0, wallPaint);
            else c.drawColor(Color.BLACK);
        }

        @Override
        public boolean dispatchTouchEvent(MotionEvent e) {
            int a = e.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                if (vt != null) vt.recycle();
                vt = VelocityTracker.obtain();
            }
            if (vt != null) vt.addMovement(e);
            boolean r = super.dispatchTouchEvent(e);
            if ((a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) && vt != null) {
                vt.recycle();
                vt = null;
            }
            return r;
        }

        boolean blocked() {
            return settingsOpen || menuOpen || appOpen != null || folderOpen;
        }

        @Override
        public boolean onInterceptTouchEvent(MotionEvent e) {
            if (blocked()) return false;
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    x0 = e.getX();
                    y0 = e.getY();
                    drag = false;
                    notif = false;
                    return false;
                case MotionEvent.ACTION_MOVE:
                    return check(e);
            }
            return false;
        }

        boolean check(MotionEvent e) {
            if (drag) return true;
            if (anim != null && anim.isRunning()) return false;
            float dy = e.getY() - y0, dx = e.getX() - x0;
            if (Math.abs(dy) < slop * 1.5f || Math.abs(dy) < Math.abs(dx) * 1.3f) return false;
            if (panels.isOpen()) {
                if (dy < 0 && panels.canCloseFrom(y0)) {
                    beginPull(e.getY());
                    return true;
                }
                return false;
            }
            if (sProg < 0.01f) {
                if (dy > 0 && y0 < insT + dp(72)) {
                    panels.prepare(x0 < getWidth() / 2f ? Panels.NOTIF : Panels.CC);
                    beginPull(e.getY());
                    return true;
                }
                if (dy < 0) return false;
                openDir = dy > 0 ? -1 : 1;
                prepareSearch(openDir);
                begin(e.getY(), dy > 0 ? 1 : -1);
                return true;
            }
            if (sProg > 0.99f) {
                boolean atTop = !grid.canScrollVertically(-1);
                if (dy > 0 && atTop) {
                    begin(e.getY(), -1);
                    return true;
                }
                if (dy < 0 && y0 < searchCol.getTop() + grid.getTop()) {
                    begin(e.getY(), 1);
                    return true;
                }
            }
            return false;
        }

        int kind;

        void beginPull(float y) {
            kind = 1;
            drag = true;
            dragY0 = y;
            dragP0 = panels.prog;
            dragSign = 1;
            if (panels.anim != null) panels.anim.cancel();
            hideKb();
            panels.set(panels.prog);
        }

        void begin(float y, int sign) {
            kind = 0;
            drag = true;
            dragY0 = y;
            dragP0 = sProg;
            dragSign = sign;
            if (anim != null) anim.cancel();
            hideKb();
            startSearchLayers();
            setSearch(sProg);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    x0 = e.getX();
                    y0 = e.getY();
                    notif = false;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (!drag) {
                        if (!blocked()) check(e);
                        return true;
                    }
                    if (kind == 1) {
                        float pp = dragP0 + (e.getY() - dragY0) / dp(320);
                        panels.set(Math.max(0f, Math.min(1f, pp)));
                        return true;
                    }
                    float p = dragP0 + dragSign * (e.getY() - dragY0) / dp(260);
                    setSearch(Math.max(0f, Math.min(1f, p)));
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (drag) {
                        float v = 0f;
                        if (vt != null) {
                            vt.computeCurrentVelocity(1000);
                            v = vt.getYVelocity();
                        }
                        drag = false;
                        if (kind == 1) {
                            float tg;
                            if (Math.abs(v) > fling) tg = v > 0 ? 1f : 0f;
                            else tg = panels.prog > (dragP0 < 0.5f ? 0.28f : 0.72f) ? 1f : 0f;
                            panels.animateTo(tg, v);
                            return true;
                        }
                        float proj = dragSign * v;
                        float target;
                        if (Math.abs(v) > fling) target = proj > 0 ? 1f : 0f;
                        else target = sProg > (dragP0 < 0.5f ? 0.3f : 0.7f) ? 1f : 0f;
                        animateSearch(target, v);
                    }
                    return true;
            }
            return true;
        }
    }
}
