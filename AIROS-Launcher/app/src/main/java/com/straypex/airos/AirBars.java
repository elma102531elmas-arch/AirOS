package com.straypex.airos;

import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.FrameLayout;

/**
 * Air OS'un sistem çubukları: telefonun tamamında çalışır (Erişilebilirlik ile).
 *  - Üst şerit: durum çubuğundan aşağı çekince Xiaomi paneli yerine Air Bildirimler / Kontrol Merkezi açılır.
 *  - Alt çubuk: Air gezinme çubuğu (geri / ana ekran / son uygulamalar) ya da Air çizgisi.
 * Oyun ve video gibi tam ekran uygulamalarda kendini gizler.
 */
class AirBars {

    final AccessibilityService svc;
    final WindowManager wm;
    final SharedPreferences sp;
    final Handler ui = new Handler(Looper.getMainLooper());
    final float den;

    View probe;
    TopStrip top;
    NavView nav;
    PanelHost host;
    Panels panels;

    boolean statusVis = true, navVis = true;
    int statusH, navB, navL, navR;
    boolean locked;
    long replaceUntil;

    /** Sistem paneli (Xiaomi / Android) parmağı bizden çaldıysa onu kapat; yerine Air paneli açık. */
    void dismissShade() {
        if (android.os.SystemClock.uptimeMillis() > replaceUntil) return;
        if (Build.VERSION.SDK_INT >= 31) svc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE);
        else svc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK);
    }

    AirBars(AccessibilityService s) {
        svc = s;
        wm = (WindowManager) s.getSystemService(Context.WINDOW_SERVICE);
        sp = s.getSharedPreferences("airos", Context.MODE_PRIVATE);
        den = s.getResources().getDisplayMetrics().density;
        statusH = sysDimen("status_bar_height", dp(28));
        navB = sysDimen("navigation_bar_height", dp(48));
    }

    int dp(float v) {
        return Math.round(v * den);
    }

    int gestureH() {
        int h = sysDimen("navigation_bar_gesture_height", 0);
        if (h <= 0) h = sysDimen("navigation_bar_height", dp(24));
        return Math.min(h, dp(28));
    }

    int sysDimen(String name, int def) {
        int id = svc.getResources().getIdentifier(name, "dimen", "android");
        return id > 0 ? svc.getResources().getDimensionPixelSize(id) : def;
    }

    boolean topOn() {
        return sp.getBoolean("airTop", true);
    }

    boolean navOn() {
        return sp.getBoolean("airNav", true);
    }

    WindowManager.LayoutParams lp(int type, int w, int h, int flags, int gravity) {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(w, h, type,
                flags | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        p.gravity = gravity;
        if (Build.VERSION.SDK_INT >= 28)
            p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        if (Build.VERSION.SDK_INT >= 30) p.setFitInsetsTypes(0);
        p.setTitle("AirOS");
        return p;
    }

    static final int ACC = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY;

    void start() {
        update();
    }

    /** Ekrandaki sistem pencerelerine bakar: durum çubuğu ve gezinme çubuğu görünüyor mu, nerede? */
    void scan(java.util.List<android.view.accessibility.AccessibilityWindowInfo> wins) {
        if (wins == null || wins.isEmpty()) return;
        android.graphics.Rect scr = new android.graphics.Rect();
        if (Build.VERSION.SDK_INT >= 30) scr.set(wm.getCurrentWindowMetrics().getBounds());
        else {
            android.graphics.Point pt = new android.graphics.Point();
            wm.getDefaultDisplay().getRealSize(pt);
            scr.set(0, 0, pt.x, pt.y);
        }
        int W = scr.width(), H = scr.height();
        boolean sv = false, nv = false, full = false;
        int nb = 0, nl = 0, nr = 0;
        android.graphics.Rect b = new android.graphics.Rect();
        for (android.view.accessibility.AccessibilityWindowInfo w : wins) {
            if (w.getType() != android.view.accessibility.AccessibilityWindowInfo.TYPE_SYSTEM) continue;
            w.getBoundsInScreen(b);
            int bw = b.width(), bh = b.height();
            if (bw <= 0 || bh <= 0) continue;
            if (bw >= W * 0.9f && bh >= H * 0.85f) {
                full = true; // sistem paneli / kilit ekranı açık
                continue;
            }
            if (b.top <= 0 && bw >= W * 0.9f && bh <= Math.max(statusH * 1.6f, dp(60))) {
                sv = true;
                if (bh > dp(12)) statusH = bh;
            } else if (b.bottom >= H && bw >= W * 0.9f && bh <= dp(80) && b.top > H / 2) {
                nv = true;
                nb = bh >= dp(10) ? bh : (navB > 0 ? navB : bh);
            } else if (bh >= H * 0.9f && bw <= dp(80)) {
                nv = true;
                int t = bw >= dp(10) ? bw : Math.max(navL, navR);
                if (b.left <= 0) nl = t;
                else if (b.right >= W) nr = t;
            }
        }
        boolean gesture = Settings.Secure.getInt(svc.getContentResolver(), "navigation_mode", 0) == 2;
        if (gesture && !nv) {
            nv = sv;
            nb = gestureH();
        }
        if (full && !locked && android.os.SystemClock.uptimeMillis() < replaceUntil) dismissShade();
        // kendi panelimiz açıkken, parmak şeritteyken ya da sistem paneli açıkken durum çubuğu kararını değiştirme
        if (host != null || full || (top != null && top.pulling)) sv = statusVis;
        if (host != null || full) {
            nv = navVis;
            nb = navB;
            nl = navL;
            nr = navR;
        }
        if (sv != statusVis || nv != navVis || nb != navB || nl != navL || nr != navR) {
            statusVis = sv;
            navVis = nv;
            navB = nb;
            navL = nl;
            navR = nr;
            update();
        }
    }

    void stop() {
        closePanelNow();
        rm(top);
        rm(nav);
        rm(probe);
        top = null;
        nav = null;
        probe = null;
    }

    void rm(View v) {
        if (v == null) return;
        try {
            wm.removeViewImmediate(v);
        } catch (Exception ignored) { }
    }

    void setLocked(boolean l) {
        locked = l;
        if (l) closePanelNow();
        update();
    }

    void refreshLock() {
        KeyguardManager km = (KeyguardManager) svc.getSystemService(Context.KEYGUARD_SERVICE);
        boolean l = km != null && km.isKeyguardLocked();
        if (l != locked) setLocked(l);
    }

    void onConfig() {
        statusH = sysDimen("status_bar_height", statusH);
        if (nav != null) {
            rm(nav);
            nav = null;
        }
        update();
    }

    boolean night() {
        return (svc.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    /** Pencereleri duruma göre ekler, günceller ya da gizler. */
    void update() {
        android.util.Log.i("AirBars", "update statusVis=" + statusVis + " navVis=" + navVis + " statusH=" + statusH + " navB=" + navB + " L=" + navL + " R=" + navR + " locked=" + locked);
        // üst şerit
        boolean wantTop = topOn() && statusVis && !locked;
        if (wantTop) {
            if (top == null) {
                top = new TopStrip(svc);
                try {
                    wm.addView(top, lp(ACC, -1, statusH - 1, 0, Gravity.TOP | Gravity.LEFT));
                } catch (Exception e) {
                    android.util.Log.w("AirBars", "top", e);
                    top = null;
                }
            } else {
                WindowManager.LayoutParams p = (WindowManager.LayoutParams) top.getLayoutParams();
                if (p != null && p.height != statusH - 1) {
                    p.height = statusH - 1;
                    try { wm.updateViewLayout(top, p); } catch (Exception ignored) { }
                }
                top.setVisibility(View.VISIBLE);
            }
        } else if (top != null) {
            rm(top);
            top = null;
        }

        // alt gezinme çubuğu
        boolean side = navB == 0 && (navL > 0 || navR > 0);
        int thick = side ? Math.max(navL, navR) : navB;
        boolean wantNav = navOn() && navVis && !locked && thick > 0;
        if (wantNav) {
            boolean buttons = thick >= dp(36);
            int gravity = side ? (navR > 0 ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP : Gravity.BOTTOM | Gravity.LEFT;
            int w = side ? thick - 1 : -1, h = side ? -1 : thick - 1;
            if (nav != null && (nav.buttons != buttons || nav.vertical != side || nav.thick != thick)) {
                rm(nav);
                nav = null;
            }
            if (nav == null) {
                nav = new NavView(svc, buttons, side, thick);
                int flags = buttons ? 0 : WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
                try {
                    wm.addView(nav, lp(ACC, w, h, flags, gravity));
                } catch (Exception e) {
                    android.util.Log.w("AirBars", "nav", e);
                    nav = null;
                }
            } else {
                nav.dark = night();
                nav.invalidate();
            }
        } else if (nav != null) {
            rm(nav);
            nav = null;
        }
    }

    // ================================================================ üst şerit → Air paneli

    void beginPull(int type, float screenW) {
        MainActivity m = MainActivity.inst;
        if (m == null) {
            svc.performGlobalAction(type == Panels.CC ? AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS
                    : AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS);
            return;
        }
        if (host == null) {
            panels = new Panels(m, true);
            host = new PanelHost(m);
            host.addView(panels.layer, new FrameLayout.LayoutParams(-1, -1));
            panels.onHidden = this::closePanelNow;
            m.ovPanels = panels;
            try {
                wm.addView(host, lp(ACC, -1, -1, 0, Gravity.TOP | Gravity.LEFT));
            } catch (Exception e) {
                host = null;
                panels = null;
                m.ovPanels = null;
                return;
            }
        }
        android.util.Log.i("AirBars", "beginPull type=" + type);
        if (panels.anim != null) panels.anim.cancel();
        panels.forceW = (int) screenW;
        panels.prepare(type);
        panels.set(0f);
    }

    void closePanelNow() {
        android.util.Log.i("AirBars", "closePanel host=" + (host != null));
        final View h = host;
        host = null;
        MainActivity m = MainActivity.inst;
        if (m != null && m.ovPanels == panels) m.ovPanels = null;
        panels = null;
        if (h != null) ui.post(() -> rm(h));
    }

    class TopStrip extends View {
        float x0, y0;
        boolean pulling;
        int type;
        VelocityTracker vt;
        final int slop;

        TopStrip(Context c) {
            super(c);
            slop = ViewConfiguration.get(c).getScaledTouchSlop();
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (vt == null) vt = VelocityTracker.obtain();
            vt.addMovement(e);
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    x0 = e.getRawX();
                    y0 = e.getRawY();
                    pulling = false;
                    android.util.Log.i("AirBars", "strip down x=" + x0);
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    float dy = e.getRawY() - y0;
                    if (!pulling && dy > slop) {
                        float sw = svc.getResources().getDisplayMetrics().widthPixels;
                        type = x0 < sw / 2f ? Panels.NOTIF : Panels.CC;
                        pulling = true;
                        beginPull(type, sw);
                    }
                    if (pulling && panels != null) panels.set(Math.max(0f, Math.min(1f, dy / dp(300))));
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL: {
                    if (!pulling && e.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                        // sistem parmağı aldı (Xiaomi / Android paneli açılmaya başladı): Air paneli aç, sistemi kapat
                        float sw = svc.getResources().getDisplayMetrics().widthPixels;
                        type = x0 < sw / 2f ? Panels.NOTIF : Panels.CC;
                        replaceUntil = android.os.SystemClock.uptimeMillis() + 3000;
                        android.util.Log.i("AirBars", "pilfer -> air panel type=" + type);
                        beginPull(type, sw);
                        if (panels != null) panels.animateTo(1f, 0f);
                        if (Build.VERSION.SDK_INT >= 31) {
                            ui.postDelayed(AirBars.this::dismissShade, 200);
                            ui.postDelayed(AirBars.this::dismissShade, 650);
                            ui.postDelayed(AirBars.this::dismissShade, 1300);
                        }
                        vt.recycle();
                        vt = null;
                        return true;
                    }
                    if (pulling && panels != null) {
                        vt.computeCurrentVelocity(1000);
                        float v = vt.getYVelocity();
                        float t = v > 700 ? 1f : v < -700 ? 0f : panels.prog > 0.3f ? 1f : 0f;
                        panels.animateTo(t, v);
                    } else if (!pulling && e.getActionMasked() == MotionEvent.ACTION_UP
                            && e.getEventTime() - e.getDownTime() < 300) {
                        // kısa dokunuş: durum çubuğuna dokunmak gibi, bir şey yapma
                        performClick();
                    }
                    pulling = false;
                    vt.recycle();
                    vt = null;
                    return true;
                }
            }
            return true;
        }

        @Override
        public boolean performClick() {
            return super.performClick();
        }
    }

    /** Açık paneli yukarı kaydırarak kapatma. */
    class PanelHost extends FrameLayout {
        float y0, x0, p0;
        boolean drag;
        VelocityTracker vt;
        final int slop;

        PanelHost(Context c) {
            super(c);
            slop = ViewConfiguration.get(c).getScaledTouchSlop();
        }

        @Override
        public boolean onInterceptTouchEvent(MotionEvent e) {
            if (panels == null) return false;
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    x0 = e.getX();
                    y0 = e.getY();
                    drag = false;
                    if (vt != null) vt.recycle();
                    vt = VelocityTracker.obtain();
                    vt.addMovement(e);
                    return false;
                case MotionEvent.ACTION_MOVE:
                    if (vt != null) vt.addMovement(e);
                    float dy = e.getY() - y0, dx = e.getX() - x0;
                    if (dy < -slop && Math.abs(dy) > Math.abs(dx) && panels.canCloseFrom(y0)) {
                        drag = true;
                        p0 = panels.prog;
                        if (panels.anim != null) panels.anim.cancel();
                        return true;
                    }
                    return false;
            }
            return false;
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (panels == null || !drag) return super.onTouchEvent(e);
            if (vt != null) vt.addMovement(e);
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_MOVE:
                    panels.set(Math.max(0f, Math.min(1f, p0 + (e.getY() - y0) / dp(320))));
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    float v = 0;
                    if (vt != null) {
                        vt.computeCurrentVelocity(1000);
                        v = vt.getYVelocity();
                    }
                    float t = v < -700 ? 0f : v > 700 ? 1f : panels.prog > 0.72f ? 1f : 0f;
                    panels.animateTo(t, v);
                    drag = false;
                    return true;
            }
            return true;
        }
    }

    // ================================================================ Air gezinme çubuğu

    class NavView extends View {
        final boolean buttons, vertical;
        final int thick;
        boolean dark;
        int pressed = -1;
        float pressA;
        final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG), glass = new Paint(Paint.ANTI_ALIAS_FLAG),
                rim = new Paint(Paint.ANTI_ALIAS_FLAG), hi = new Paint(Paint.ANTI_ALIAS_FLAG),
                gl = new Paint(Paint.ANTI_ALIAS_FLAG), pr = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF cap = new RectF();
        final Path path = new Path();
        final float[] cx = new float[3];

        NavView(Context c, boolean buttons, boolean vertical, int thick) {
            super(c);
            this.buttons = buttons;
            this.vertical = vertical;
            this.thick = thick;
            dark = night();
            rim.setStyle(Paint.Style.STROKE);
            rim.setStrokeWidth(Math.max(1f, den * 1.1f));
            gl.setStyle(Paint.Style.STROKE);
            gl.setStrokeCap(Paint.Cap.ROUND);
            gl.setStrokeJoin(Paint.Join.ROUND);
            gl.setStrokeWidth(den * 2.2f);
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            if (w == 0 || h == 0) return;
            if (!buttons) {
                // Air çizgisi: sıvı cam kapsül
                float pw = dp(128), ph = dp(6.5f);
                cap.set((w - pw) / 2f, (h - ph) / 2f, (w + pw) / 2f, (h + ph) / 2f);
                glass.setShader(new LinearGradient(0, cap.top, 0, cap.bottom, 0xF2FFFFFF, 0xD9E9ECF5, Shader.TileMode.CLAMP));
                c.drawRoundRect(cap, ph / 2, ph / 2, glass);
                rim.setShader(null);
                rim.setColor(0x47000000);
                c.drawRoundRect(cap, ph / 2, ph / 2, rim);
                return;
            }
            bg.setColor(dark ? 0xFF000000 : 0xFFF4F4F7);
            c.drawRect(0, 0, w, h, bg);
            float major = vertical ? h : w, minor = vertical ? w : h;
            float len = Math.min(major * 0.8f, dp(300));
            float th = Math.max(dp(30), minor - dp(10));
            float r = th / 2f;
            if (vertical) cap.set((w - th) / 2f, (h - len) / 2f, (w + th) / 2f, (h + len) / 2f);
            else cap.set((w - len) / 2f, (h - th) / 2f, (w + len) / 2f, (h + th) / 2f);
            // cam kapsül
            glass.setShader(new LinearGradient(cap.left, cap.top, cap.left, cap.bottom,
                    dark ? new int[]{0x33FFFFFF, 0x14FFFFFF} : new int[]{0xFFFFFFFF, 0xFFE9EAF0}, null, Shader.TileMode.CLAMP));
            c.drawRoundRect(cap, r, r, glass);
            hi.setShader(new LinearGradient(cap.left, cap.top, cap.left, cap.top + th * 0.55f,
                    dark ? 0x2EFFFFFF : 0x80FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
            c.drawRoundRect(cap, r, r, hi);
            rim.setShader(new LinearGradient(cap.left, cap.top, cap.right, cap.bottom,
                    dark ? new int[]{0x8CFFFFFF, 0x14FFFFFF, 0x4DFFFFFF} : new int[]{0x33000000, 0x0F000000, 0x26000000},
                    null, Shader.TileMode.CLAMP));
            c.drawRoundRect(cap, r, r, rim);
            // tuşlar
            int col = dark ? 0xFFFFFFFF : 0xFF1C1C1E;
            gl.setColor(col);
            float s = Math.min(th * 0.42f, dp(17));
            for (int i = 0; i < 3; i++) {
                float t = (i * 2 + 1) / 6f;
                float px = vertical ? cap.centerX() : cap.left + len * t;
                float py = vertical ? cap.bottom - len * t : cap.centerY();
                cx[i] = vertical ? py : px;
                if (pressed == i && pressA > 0f) {
                    pr.setColor(dark ? 0x33FFFFFF : 0x1A000000);
                    pr.setAlpha((int) (pr.getAlpha() * pressA));
                    c.drawCircle(px, py, th * 0.46f, pr);
                }
                if (i == 0) {
                    path.reset();
                    path.moveTo(px + s * 0.45f, py - s * 0.55f);
                    path.lineTo(px - s * 0.5f, py);
                    path.lineTo(px + s * 0.45f, py + s * 0.55f);
                    path.close();
                    c.drawPath(path, gl);
                } else if (i == 1) {
                    c.drawCircle(px, py, s * 0.55f, gl);
                } else {
                    float q = s * 0.48f;
                    c.drawRoundRect(px - q, py - q, px + q, py + q, q * 0.4f, q * 0.4f, gl);
                }
            }
        }

        int hit(float x, float y) {
            float p = vertical ? y : x;
            int best = -1;
            float bd = Float.MAX_VALUE;
            for (int i = 0; i < 3; i++) {
                float d = Math.abs(p - cx[i]);
                if (d < bd) {
                    bd = d;
                    best = i;
                }
            }
            return best;
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            if (!buttons) return false;
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    pressed = hit(e.getX(), e.getY());
                    pressA = 1f;
                    performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                    invalidate();
                    return true;
                case MotionEvent.ACTION_UP:
                    int i = pressed;
                    if (i >= 0 && hit(e.getX(), e.getY()) == i) {
                        int act = i == 0 ? AccessibilityService.GLOBAL_ACTION_BACK
                                : i == 1 ? AccessibilityService.GLOBAL_ACTION_HOME : AccessibilityService.GLOBAL_ACTION_RECENTS;
                        svc.performGlobalAction(act);
                    }
                    fade();
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    fade();
                    return true;
            }
            return true;
        }

        void fade() {
            final long t0 = System.currentTimeMillis();
            Runnable r = new Runnable() {
                @Override
                public void run() {
                    pressA = 1f - (System.currentTimeMillis() - t0) / 220f;
                    if (pressA <= 0f) {
                        pressA = 0f;
                        pressed = -1;
                    } else postOnAnimation(this);
                    invalidate();
                }
            };
            postOnAnimation(r);
        }
    }
}
