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

import java.io.File;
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
    }

    final Locale TR = new Locale("tr", "TR");
    final ArrayList<AppItem> apps = new ArrayList<>();
    final HashMap<String, AppItem> byKey = new HashMap<>();
    final ArrayList<Glass.Panel> glassList = new ArrayList<>();
    final ExecutorService bg = Executors.newSingleThreadExecutor();
    final Handler ui = new Handler(Looper.getMainLooper());
    final Runnable reloadR = this::loadApps;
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
        sp = getSharedPreferences("airos", MODE_PRIVATE);
        la = (LauncherApps) getSystemService(Context.LAUNCHER_APPS_SERVICE);
        um = (UserManager) getSystemService(Context.USER_SERVICE);
        readPrefs();
        parallax = dp(36);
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
        loadApps();
    }

    void readPrefs() {
        dockL = getList("dock");
        hidden = getList("hidden");
        cols = sp.getInt("cols", 4);
        rows = sp.getInt("rows", 6);
        iconDp = sp.getInt("icon", 60);
        sortMode = sp.getInt("sort", 0);
        blurLvl = sp.getInt("blur", 10);
        glassLvl = sp.getInt("glass", 40);
        wall = sp.getInt("wall", 0);
        lockWall = sp.getInt("lockWall", -2);
        lockDim = sp.getInt("lockDim", 15);
        labels = sp.getBoolean("labels", true);
        widget = sp.getBoolean("widget", true);
        lockBlur = sp.getBoolean("lockBlur", false);
        iconPx = dp(iconDp);
        Glass.tintAlpha = glassTint();
    }

    int glassTint() {
        return 8 + glassLvl * 6 / 10;
    }

    @Override
    protected void onResume() {
        super.onResume();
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
        ui.removeCallbacksAndMessages(null);
        try { la.unregisterCallback(cb); } catch (Exception ignored) { }
        bg.shutdown();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        hideKb();
        if (menuOpen) dismissMenu();
        if (settingsOpen) closeSettings();
        else if (sProg > 0f) animateSearch(0f, 0f);
        else pager.setPage(0, true);
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        if (menuOpen) dismissMenu();
        else if (settingsOpen) closeSettings();
        else if (sProg > 0f) animateSearch(0f, 0f);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (res != RESULT_OK || data == null || data.getData() == null) return;
        if (req != REQ_HOME && req != REQ_LOCK) return;
        final Uri uri = data.getData();
        final boolean lock = req == REQ_LOCK;
        final int sw = root.getWidth(), sh = root.getHeight();
        final int tw = lock ? sw : sw + parallax;
        toast("Resim hazırlanıyor…");
        bg.execute(() -> {
            try {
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

        buildSearch();

        menuLayer = new FrameLayout(this);
        menuLayer.setVisibility(View.GONE);
        menuLayer.setClickable(true);
        menuDim = new ColorDrawable(0x59000000);
        menuDim.setAlpha(0);
        menuLayer.setBackground(menuDim);
        menuLayer.setOnClickListener(x -> dismissMenu());
        root.addView(menuLayer, new FrameLayout.LayoutParams(MATCH, MATCH));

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

    void loadWallpaper() {
        int w = root.getWidth(), h = root.getHeight();
        if (w == 0 || h == 0) return;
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
        if (menu != null) menu.invalidate();
        if (sheet != null) sheet.invalidate();
    }

    void onPagerScroll(float pos) {
        int n = pager.getChildCount();
        float frac = n > 1 ? pos / (n - 1) : 0f;
        wallOff = -parallax * Math.max(0f, Math.min(1f, frac));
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
        if (src < 0) {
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
        bg.execute(() -> {
            ArrayList<AppItem> list = new ArrayList<>();
            try {
                for (UserHandle u : la.getProfiles()) {
                    long serial = um.getSerialNumberForUser(u);
                    for (LauncherActivityInfo info : la.getActivityList(null, u)) {
                        ComponentName cn = info.getComponentName();
                        if (cn.getPackageName().equals(me)) continue;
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
                        a.bmp = iconBmp(d, size);
                        list.add(a);
                    }
                }
            } catch (Exception ignored) { }
            Collator col = Collator.getInstance(TR);
            list.sort((x, y) -> col.compare(x.label, y.label));
            ui.post(() -> {
                apps.clear();
                apps.addAll(list);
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

    String norm(String s) {
        String t = s.toLowerCase(TR).replace('ı', 'i');
        return Normalizer.normalize(t, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }

    int cnt(AppItem a) {
        return sp.getInt("c_" + a.key, 0);
    }

    ArrayList<AppItem> gridApps() {
        ArrayList<AppItem> l = new ArrayList<>();
        for (AppItem a : apps) if (!hidden.contains(a.key) && !dockL.contains(a.key)) l.add(a);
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
        int firstCap = widget ? per - cols * 2 : per;
        int pages = list.size() <= firstCap ? 1 : 1 + (int) Math.ceil((list.size() - firstCap) / (double) per);
        int keep = pager.page;
        pager.removeAllViews();
        widgetPanel = null;
        int idx = 0;
        for (int p = 0; p < pages; p++) {
            Pager.CellPage page = new Pager.CellPage(this, cols, rows);
            page.setPadding(dp(6), 0, dp(6), 0);
            int cell = 0;
            if (p == 0 && widget) {
                page.addCell(makeWidget(), 0, cols, 2);
                cell = cols * 2;
            }
            for (; cell < per && idx < list.size(); cell++, idx++) {
                AppItem a = list.get(idx);
                LinearLayout ic = makeIcon();
                bind(ic, a, labels);
                hook(ic, a);
                page.addCell(ic, cell, 1, 1);
            }
            pager.addView(page);
        }
        pager.setPage(Math.min(keep, pages - 1), false);

        dotsRow.removeAllViews();
        for (int i = 0; i < pages; i++) {
            View d = new View(this);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(Color.WHITE);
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
            dockRow.addView(ic, new LinearLayout.LayoutParams(0, MATCH, 1f));
        }
        dock.setVisibility(dockRow.getChildCount() == 0 ? View.GONE : View.VISIBLE);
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
        tc.setTextColor(Color.WHITE);
        tc.setIncludeFontPadding(false);
        TextClock dc = new TextClock(this);
        dc.setFormat24Hour("EEEE, d MMMM");
        dc.setFormat12Hour("EEEE, d MMMM");
        dc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        dc.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        dc.setTextColor(0xD9FFFFFF);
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
        try {
            Rect r = new Rect();
            v.getGlobalVisibleRect(r);
            Bundle o = ActivityOptions.makeScaleUpAnimation(v, 0, 0, v.getWidth(), v.getHeight()).toBundle();
            la.startMainActivity(a.cn, a.user, r, o);
        } catch (Exception e) {
            toast("Açılamadı");
            return;
        }
        launched = true;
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
        glassList.add(field);
        LinearLayout fr = new LinearLayout(this);
        fr.setGravity(Gravity.CENTER_VERTICAL);
        fr.setPadding(dp(16), 0, dp(14), 0);
        ImageView si = new ImageView(this);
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
            Intent i = new Intent(Intent.ACTION_WEB_SEARCH);
            i.putExtra(SearchManager.QUERY, query.trim());
            safeStart(i);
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
        menu.dark = 0x47000000;
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        final boolean docked = dockL.contains(a.key);
        menuItem(col, docked ? "Dock'tan kaldır" : "Dock'a ekle", Color.WHITE, () -> {
            if (docked) dockL.remove(a.key);
            else if (dockL.size() >= MAX_DOCK) { toast("Dock dolu (en fazla " + MAX_DOCK + ")"); return; }
            else dockL.add(a.key);
            putList("dock", dockL);
            buildHome();
        });
        menuItem(col, "Gizle", Color.WHITE, () -> {
            if (!hidden.contains(a.key)) hidden.add(a.key);
            dockL.remove(a.key);
            putList("hidden", hidden);
            putList("dock", dockL);
            buildHome();
            filter();
            toast("Gizlendi · Ayarlar'dan geri alabilirsin");
        });
        menuItem(col, "Uygulama bilgisi", Color.WHITE, () -> {
            try { la.startAppDetailsActivity(a.cn, a.user, null, null); } catch (Exception e) { toast("Açılamadı"); }
        });
        menuItem(col, "Kaldır", RED, () -> safeStart(new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + a.pkg))));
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
        mm.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(360)
                .setInterpolator(new OvershootInterpolator(1.2f))
                .setUpdateListener(x -> mm.invalidate()).start();
        fadeDim(menuDim, 0, 255, 220);
        anchor.animate().scaleX(1.12f).scaleY(1.12f).setDuration(260).setInterpolator(new OvershootInterpolator(2f)).start();
    }

    void menuItem(LinearLayout col, String text, int color, Runnable act) {
        if (col.getChildCount() > 0) {
            View d = new View(this);
            d.setBackgroundColor(0x26FFFFFF);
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
        if (settingsOpen || root.getHeight() == 0) return;
        if (sProg > 0f) animateSearch(0f, 0f);
        if (menuOpen) dismissMenuNow();
        settingsOpen = true;
        settingsLayer.removeAllViews();
        sheet = new Glass.Panel(this, dp(30));
        sheet.dark = 0xA60B0F1C;
        settingsScroll = new ScrollView(this);
        settingsScroll.setVerticalScrollBarEnabled(false);
        settingsCol = new LinearLayout(this);
        settingsCol.setOrientation(LinearLayout.VERTICAL);
        settingsCol.setPadding(dp(16), dp(16), dp(16), insB + dp(60));
        fillSettings(settingsCol);
        settingsScroll.addView(settingsCol, new FrameLayout.LayoutParams(MATCH, WRAP));
        sheet.addView(settingsScroll, new FrameLayout.LayoutParams(MATCH, MATCH));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(MATCH, MATCH);
        lp.topMargin = insT + dp(14);
        lp.bottomMargin = -dp(40);
        settingsLayer.addView(sheet, lp);
        settingsLayer.setVisibility(View.VISIBLE);
        final int h = root.getHeight();
        sheet.setTranslationY(h);
        ValueAnimator va = ValueAnimator.ofFloat(0f, 1f);
        va.setDuration(520);
        va.setInterpolator(new PathInterpolator(0.2f, 1f, 0.3f, 1f));
        va.addUpdateListener(x -> {
            float f = (float) x.getAnimatedValue();
            sheet.setTranslationY((1f - f) * h);
            sheet.invalidate();
            settingsDim.setAlpha((int) (255 * f));
            float s = 1f - 0.06f * f;
            homeLayer.setScaleX(s);
            homeLayer.setScaleY(s);
        });
        va.start();
    }

    void closeSettings() {
        if (!settingsOpen) return;
        settingsOpen = false;
        hideKb();
        final int h = root.getHeight();
        final Glass.Panel sh = sheet;
        final float start = sh != null ? sh.getTranslationY() : 0f;
        ValueAnimator va = ValueAnimator.ofFloat(0f, 1f);
        va.setDuration(380);
        va.setInterpolator(new PathInterpolator(0.4f, 0f, 0.2f, 1f));
        va.addUpdateListener(x -> {
            float f = (float) x.getAnimatedValue();
            if (sh != null) {
                sh.setTranslationY(start + (h - start) * f);
                sh.invalidate();
            }
            settingsDim.setAlpha((int) (255 * (1f - f)));
            float s = 0.94f + 0.06f * f;
            homeLayer.setScaleX(s);
            homeLayer.setScaleY(s);
        });
        va.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator a) {
                if (settingsOpen) return;
                settingsLayer.removeAllViews();
                settingsLayer.setVisibility(View.GONE);
                sheet = null;
                lockPreview = null;
                homeLayer.setScaleX(1f);
                homeLayer.setScaleY(1f);
                invalidateGlass();
            }
        });
        va.start();
    }

    void refreshSettings() {
        if (!settingsOpen || settingsCol == null) return;
        final int y = settingsScroll.getScrollY();
        settingsCol.removeAllViews();
        fillSettings(settingsCol);
        settingsScroll.post(() -> settingsScroll.scrollTo(0, y));
    }

    void fillSettings(LinearLayout c) {
        LinearLayout hdr = hrow();
        TextView title = text("Ayarlar", 32, true);
        hdr.addView(title, new LinearLayout.LayoutParams(0, WRAP, 1f));
        TextView done = text("Bitti", 17, true);
        done.setTextColor(ACCENT);
        done.setPadding(dp(14), dp(8), dp(6), dp(8));
        done.setOnClickListener(x -> closeSettings());
        hdr.addView(done);
        c.addView(hdr);

        // --- duvar kâğıdı
        section(c, "DUVAR KÂĞIDI");
        LinearLayout g = group(c);
        g.addView(wallStrip(false));

        // --- kilit ekranı
        section(c, "KİLİT EKRANI");
        g = group(c);
        LinearLayout lr = hrow();
        lr.setPadding(dp(14), dp(14), dp(14), dp(6));
        lr.addView(lockPreviewView(), new LinearLayout.LayoutParams(dp(96), dp(170)));
        LinearLayout lc = new LinearLayout(this);
        lc.setOrientation(LinearLayout.VERTICAL);
        lc.setPadding(dp(16), 0, 0, 0);
        TextView info = text("Kilit ekranına ayrı duvar kâğıdı seç, bulanıklaştır ya da karart. Sonra uygula.", 14, false);
        info.setTextColor(0xB3FFFFFF);
        lc.addView(info);
        TextView apply = text("Kilit ekranına uygula", 15, true);
        apply.setGravity(Gravity.CENTER);
        GradientDrawable ab = new GradientDrawable();
        ab.setColor(ACCENT);
        ab.setCornerRadius(dp(14));
        apply.setBackground(ab);
        apply.setPadding(dp(12), dp(11), dp(12), dp(11));
        apply.setStateListAnimator(pressAnim(0.95f));
        apply.setOnClickListener(x -> applyLock());
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(MATCH, WRAP);
        alp.topMargin = dp(14);
        lc.addView(apply, alp);
        lr.addView(lc, new LinearLayout.LayoutParams(0, WRAP, 1f));
        g.addView(lr);
        g.addView(wallStrip(true));
        divider(g);
        g.addView(row("Bulanık", sw(lockBlur, on -> {
            lockBlur = on;
            sp.edit().putBoolean("lockBlur", on).apply();
            refreshLockPreview();
        })));
        divider(g);
        g.addView(sliderRow("Karartma", 0, 70, lockDim, val -> {
            lockDim = val;
            sp.edit().putInt("lockDim", val).apply();
            refreshLockPreview();
        }, null));

        // --- ana ekran
        section(c, "ANA EKRAN");
        g = group(c);
        g.addView(row("Sütun", seg(new String[]{"4", "5"}, cols == 5 ? 1 : 0, k -> {
            cols = k == 0 ? 4 : 5;
            sp.edit().putInt("cols", cols).apply();
            buildHome();
        })));
        divider(g);
        g.addView(row("Satır", seg(new String[]{"5", "6", "7"}, Math.max(0, Math.min(2, rows - 5)), k -> {
            rows = k + 5;
            sp.edit().putInt("rows", rows).apply();
            buildHome();
        })));
        divider(g);
        g.addView(row("Sıralama", seg(new String[]{"A-Z", "Z-A", "Sık", "Yeni"}, sortMode, k -> {
            sortMode = k;
            sp.edit().putInt("sort", k).apply();
            buildHome();
        })));
        divider(g);
        g.addView(sliderRow("Simge boyutu", 48, 68, iconDp, null, val -> {
            iconDp = val;
            sp.edit().putInt("icon", val).apply();
            iconPx = dp(val);
            loadApps();
        }));
        divider(g);
        g.addView(row("Simge yazıları", sw(labels, on -> {
            labels = on;
            sp.edit().putBoolean("labels", on).apply();
            buildHome();
        })));
        divider(g);
        g.addView(row("Saat widget'ı", sw(widget, on -> {
            widget = on;
            sp.edit().putBoolean("widget", on).apply();
            buildHome();
        })));

        // --- cam
        section(c, "LIQUID GLASS");
        g = group(c);
        g.addView(sliderRow("Bulanıklık", 2, 20, blurLvl, val -> {
            blurLvl = val;
            sp.edit().putInt("blur", val).apply();
            rebuildBlur();
            invalidateGlass();
        }, null));
        divider(g);
        g.addView(sliderRow("Cam yoğunluğu", 0, 100, glassLvl, val -> {
            glassLvl = val;
            sp.edit().putInt("glass", val).apply();
            Glass.tintAlpha = glassTint();
            invalidateGlass();
        }, null));

        // --- uygulamalar & sistem
        section(c, "UYGULAMALAR");
        g = group(c);
        g.addView(linkRow("Gizli uygulamalar", String.valueOf(hidden.size()), this::showHidden));
        divider(g);
        g.addView(linkRow("Varsayılan ana ekran", "", this::openHomeSettings));
        divider(g);
        g.addView(linkRow("Android ayarları", "", () -> safeStart(new Intent(Settings.ACTION_SETTINGS))));

        TextView foot = text("AIROS 2.0 · Straypex", 13, false);
        foot.setTextColor(0x66FFFFFF);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, dp(26), 0, 0);
        c.addView(foot, new LinearLayout.LayoutParams(MATCH, WRAP));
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
        for (int k = 0; k < Wallpapers.NAMES.length; k++) addTile(r, tiles, vals, k, Wallpapers.NAMES[k], Wallpapers.make(k, tw, th));
        final String file = lock ? "lock.jpg" : "home.jpg";
        addTile(r, tiles, vals, -1, "Galeri", customThumb(file, tw, th));
        markTiles(tiles, vals, lock ? lockWall : wall);
        for (int k = 0; k < tiles.size(); k++) {
            final int val = vals.get(k);
            tiles.get(k).setOnClickListener(x -> {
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
                }
                markTiles(tiles, vals, val);
                refreshLockPreview();
            });
        }
        return hs;
    }

    Bitmap homeThumb(int w, int h) {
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
            f.setBackgroundColor(0x33FFFFFF);
            TextView plus = text("+", 30, false);
            plus.setGravity(Gravity.CENTER);
            f.addView(plus, new FrameLayout.LayoutParams(MATCH, MATCH));
        }
        TextView t = text(label, 10, true);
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
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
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
        t.setTextColor(Color.WHITE);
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
        t.setTextColor(0x8CFFFFFF);
        t.setLetterSpacing(0.04f);
        t.setPadding(dp(16), dp(26), 0, dp(8));
        c.addView(t);
    }

    LinearLayout group(LinearLayout c) {
        LinearLayout g = new LinearLayout(this);
        g.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable d = new GradientDrawable();
        d.setColor(0x1FFFFFFF);
        d.setCornerRadius(dp(18));
        d.setStroke(1, 0x14FFFFFF);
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
        vt.setTextColor(0x80FFFFFF);
        View r = row(label, vt);
        r.setOnClickListener(x -> act.run());
        return r;
    }

    void divider(LinearLayout g) {
        View d = new View(this);
        d.setBackgroundColor(0x1AFFFFFF);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MATCH, Math.max(1, dp(0.5f)));
        lp.leftMargin = dp(16);
        g.addView(d, lp);
    }

    Switch sw(boolean on, Consumer<Boolean> cbk) {
        Switch s = new Switch(this);
        s.setChecked(on);
        s.setThumbTintList(ColorStateList.valueOf(Color.WHITE));
        s.setTrackTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked}, {}}, new int[]{GREEN, 0x55FFFFFF}));
        s.setOnCheckedChangeListener((btn, val) -> {
            btn.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            cbk.accept(val);
        });
        return s;
    }

    LinearLayout seg(String[] opts, int sel, IntConsumer cbk) {
        LinearLayout l = hrow();
        GradientDrawable bgd = new GradientDrawable();
        bgd.setColor(0x26FFFFFF);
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
            d.setColor(0x59FFFFFF);
            d.setCornerRadius(dp(8));
            t.setBackground(d);
            t.setTextColor(Color.WHITE);
        } else {
            t.setBackground(null);
            t.setTextColor(0xB3FFFFFF);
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
        sb.setThumbTintList(ColorStateList.valueOf(Color.WHITE));
        sb.setProgressBackgroundTintList(ColorStateList.valueOf(0x55FFFFFF));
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

    // ================================================================== sistem

    void maybeAskDefault() {
        try {
            Intent h = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
            ResolveInfo r = getPackageManager().resolveActivity(h, PackageManager.MATCH_DEFAULT_ONLY);
            if (r != null && r.activityInfo != null && getPackageName().equals(r.activityInfo.packageName)) return;
        } catch (Exception ignored) { }
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("AIROS hazır")
                .setMessage("Ana ekran tuşuna basınca AIROS açılsın mı?")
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
        if (im != null && search != null) im.hideSoftInputFromWindow(search.getWindowToken(), 0);
        if (search != null && search.hasFocus()) root.requestFocus();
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
                    buildHome();
                });
            }
        }

        @Override
        protected void onDraw(Canvas c) {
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
            return settingsOpen || menuOpen;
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
            if (sProg < 0.01f) {
                if (dy > 0 && y0 < insT + dp(36)) {
                    if (!notif) {
                        notif = true;
                        expandNotifications();
                    }
                    return false;
                }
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

        void begin(float y, int sign) {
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
