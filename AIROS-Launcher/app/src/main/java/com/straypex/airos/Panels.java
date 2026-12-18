package com.straypex.airos;

import android.accessibilityservice.AccessibilityService;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Notification;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.Settings;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextClock;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.function.DoubleConsumer;

/** Air OS'un kendi aşağı çekilen panelleri: solda Bildirimler, sağda Kontrol Merkezi. */
class Panels {

    static final int NOTIF = 1, CC = 2;
    final MainActivity m;
    final FrameLayout layer, content;
    final Glass.Panel bg;
    ScrollView notifScroll;
    int type;
    float prog;
    ValueAnimator anim;
    MediaController media;
    MediaController.Callback mediaCb;

    final boolean overlay;
    Runnable onHidden;
    int forceW;

    Panels(MainActivity m) {
        this(m, false);
    }

    /** overlay = true: başka uygulamaların üstünde, Air OS'un kendi penceresinde açılır. */
    Panels(MainActivity m, boolean overlay) {
        this.m = m;
        this.overlay = overlay;
        layer = new FrameLayout(m);
        layer.setVisibility(View.INVISIBLE);
        layer.setClickable(true);
        bg = new Glass.Panel(m, 0);
        bg.rim = false;
        layer.addView(bg, new FrameLayout.LayoutParams(-1, -1));
        content = new FrameLayout(m);
        layer.addView(content, new FrameLayout.LayoutParams(-1, -1));
        layer.setOnClickListener(x -> close());
    }

    void notifChanged() {
        if (prog > 0.01f && type == NOTIF) buildNotif();
    }

    boolean isOpen() {
        return prog > 0.01f;
    }

    int tile() {
        return m.light ? 0xA6FFFFFF : 0x38FFFFFF;
    }

    int fg() {
        return m.light ? 0xFF1C1C1E : Color.WHITE;
    }

    int fg2() {
        return m.light ? 0x99000000 : 0xB3FFFFFF;
    }

    void prepare(int t) {
        type = t;
        bg.dark = overlay ? (m.light ? 0xB3F2F2F7 : 0xC7060810) : (m.light ? 0x33FFFFFF : 0x80000000);
        bg.invalidate();
        if (t == NOTIF) buildNotif();
        else buildCC();
    }

    void set(float p) {
        if (overlay && (p == 0f || p == 1f)) android.util.Log.i("AirBars", "panel set " + p + " vis=" + layer.isAttachedToWindow());
        prog = p;
        layer.setVisibility(p > 0.001f ? View.VISIBLE : View.INVISIBLE);
        bg.setAlpha(Math.min(1f, p * 1.3f));
        content.setAlpha(Math.max(0f, Math.min(1f, p * 1.6f - 0.1f)));
        content.setTranslationY(-(1f - p) * m.dp(150));
        if (overlay) return;
        float s = 1f - 0.05f * p;
        m.homeLayer.setScaleX(s);
        m.homeLayer.setScaleY(s);
        m.homeLayer.setAlpha(1f - 0.75f * p);
    }

    void animateTo(final float target, float velocity) {
        if (anim != null) anim.cancel();
        anim = ValueAnimator.ofFloat(prog, target);
        anim.setDuration(target > prog ? 560 : 340);
        anim.setInterpolator(target > prog ? new Spring(0.82, 9.5) : new PathInterpolator(0.3f, 0f, 0.2f, 1f));
        anim.addUpdateListener(a -> set((float) a.getAnimatedValue()));
        anim.addListener(new AnimatorListenerAdapter() {
            boolean canceled;

            @Override
            public void onAnimationCancel(Animator a) {
                canceled = true;
            }

            @Override
            public void onAnimationEnd(Animator a) {
                if (canceled) return;
                if (target == 0f) cleanup();
            }
        });
        anim.start();
        if (!overlay) m.setLightBars(m.light && target > 0f);
    }

    void close() {
        animateTo(0f, 0f);
    }

    void closeNow() {
        if (anim != null) anim.cancel();
        set(0f);
        cleanup();
    }

    void cleanup() {
        content.removeAllViews();
        notifScroll = null;
        if (media != null && mediaCb != null) {
            try { media.unregisterCallback(mediaCb); } catch (Exception ignored) { }
        }
        media = null;
        layer.setVisibility(View.INVISIBLE);
        if (overlay) {
            if (onHidden != null) onHidden.run();
            return;
        }
        m.homeLayer.setScaleX(1f);
        m.homeLayer.setScaleY(1f);
        m.homeLayer.setAlpha(1f);
        m.setLightBars(false);
        m.invalidateGlass();
    }

    boolean canCloseFrom(float y0) {
        if (type == CC) return true;
        return notifScroll == null || !notifScroll.canScrollVertically(1) || y0 > (layer.getHeight() > 0 ? layer.getHeight() : m.root.getHeight()) * 0.78f;
    }

    // ================================================================ bildirimler

    void buildNotif() {
        content.removeAllViews();
        LinearLayout col = new LinearLayout(m);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(m.dp(14), m.insT + m.dp(16), m.dp(14), 0);

        TextClock t = new TextClock(m);
        t.setFormat24Hour("HH:mm");
        t.setFormat12Hour("h:mm");
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 64);
        t.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        t.setTextColor(fg());
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        col.addView(t, new LinearLayout.LayoutParams(-1, -2));
        TextClock d = new TextClock(m);
        d.setFormat24Hour("d MMMM EEEE");
        d.setFormat12Hour("d MMMM EEEE");
        d.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        d.setTextColor(fg2());
        d.setGravity(Gravity.CENTER);
        col.addView(d, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout hdr = m.hrow();
        hdr.setPadding(m.dp(6), m.dp(26), m.dp(4), m.dp(10));
        TextView ht = m.text("Bildirimler", 22, true);
        ht.setTextColor(fg());
        hdr.addView(ht, new LinearLayout.LayoutParams(0, -2, 1f));
        col.addView(hdr);

        notifScroll = new ScrollView(m);
        notifScroll.setVerticalScrollBarEnabled(false);
        notifScroll.setClipToPadding(false);
        LinearLayout list = new LinearLayout(m);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, 0, 0, m.insB + m.dp(40));
        notifScroll.addView(list);
        col.addView(notifScroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        if (!AirNotifService.enabled(m)) {
            list.addView(infoCard("Bildirimlerini burada görmek için Air OS'a bildirim erişimi ver.", "İzin ver",
                    () -> m.safeStart(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))));
        } else if (AirNotifService.inst == null) {
            try {
                android.service.notification.NotificationListenerService.requestRebind(new ComponentName(m, AirNotifService.class));
            } catch (Exception ignored) { }
            list.addView(empty("Bağlanıyor…"));
        } else {
            StatusBarNotification[] arr;
            try { arr = AirNotifService.inst.getActiveNotifications(); } catch (Exception e) { arr = null; }
            int n = 0;
            if (arr != null) {
                Arrays.sort(arr, (a, b) -> Long.compare(b.getPostTime(), a.getPostTime()));
                for (StatusBarNotification s : arr) {
                    if (s.getPackageName().equals(m.getPackageName())) continue;
                    Notification no = s.getNotification();
                    if ((no.flags & Notification.FLAG_GROUP_SUMMARY) != 0) continue;
                    Bundle ex = no.extras;
                    CharSequence title = ex.getCharSequence(Notification.EXTRA_TITLE);
                    CharSequence text = ex.getCharSequence(Notification.EXTRA_TEXT);
                    if (TextUtils.isEmpty(title) && TextUtils.isEmpty(text)) continue;
                    list.addView(card(s, title, text));
                    n++;
                }
            }
            if (n == 0) list.addView(empty("Bildirim yok"));
            else {
                TextView clear = m.text("Temizle", 15, true);
                clear.setTextColor(MainActivity.ACCENT);
                clear.setPadding(m.dp(10), m.dp(4), m.dp(10), m.dp(4));
                clear.setOnClickListener(x -> {
                    try { AirNotifService.inst.cancelAllNotifications(); } catch (Exception ignored) { }
                });
                hdr.addView(clear);
            }
        }
        content.addView(col, new FrameLayout.LayoutParams(-1, -1));
    }

    TextView empty(String s) {
        TextView t = m.text(s, 15, false);
        t.setTextColor(fg2());
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, m.dp(40), 0, 0);
        return t;
    }

    View infoCard(String s, String btn, Runnable act) {
        LinearLayout c = new LinearLayout(m);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(round(tile(), 22));
        c.setPadding(m.dp(18), m.dp(16), m.dp(18), m.dp(16));
        TextView t = m.text(s, 15, false);
        t.setTextColor(fg());
        c.addView(t);
        TextView b = m.pill(btn, MainActivity.ACCENT, Color.WHITE);
        b.setOnClickListener(x -> act.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.topMargin = m.dp(12);
        c.addView(b, lp);
        c.setClickable(true);
        return c;
    }

    GradientDrawable round(int color, int rad) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(m.dp(rad));
        return g;
    }

    String when(long t) {
        long d = System.currentTimeMillis() - t;
        if (d < 60000) return "şimdi";
        if (d < 3600000) return (d / 60000) + " dk";
        if (d < 86400000L) return new SimpleDateFormat("HH:mm", m.TR).format(new Date(t));
        return new SimpleDateFormat("d MMM", m.TR).format(new Date(t));
    }

    View card(final StatusBarNotification s, CharSequence title, CharSequence text) {
        final Notification no = s.getNotification();
        LinearLayout c = m.hrow();
        c.setGravity(Gravity.TOP);
        c.setBackground(round(tile(), 22));
        c.setPadding(m.dp(14), m.dp(14), m.dp(14), m.dp(14));
        ImageView ic = new ImageView(m);
        String label = s.getPackageName();
        Bitmap bmp = null;
        for (MainActivity.AppItem a : m.apps) {
            if (s.getPackageName().equals(a.pkg)) {
                bmp = a.bmp;
                label = a.label;
                break;
            }
        }
        if (bmp != null) ic.setImageBitmap(bmp);
        else {
            try {
                PackageManager pm = m.getPackageManager();
                Drawable dr = pm.getApplicationIcon(s.getPackageName());
                ic.setImageDrawable(dr);
                label = String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(s.getPackageName(), 0)));
            } catch (Exception ignored) { }
        }
        LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(m.dp(40), m.dp(40));
        il.rightMargin = m.dp(12);
        c.addView(ic, il);
        LinearLayout col = new LinearLayout(m);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout top = m.hrow();
        TextView an = m.text(label, 12, false);
        an.setTextColor(fg2());
        an.setSingleLine(true);
        top.addView(an, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView tm = m.text(when(s.getPostTime()), 12, false);
        tm.setTextColor(fg2());
        top.addView(tm);
        col.addView(top);
        if (!TextUtils.isEmpty(title)) {
            TextView ti = m.text(title.toString(), 15, true);
            ti.setTextColor(fg());
            ti.setSingleLine(true);
            ti.setEllipsize(TextUtils.TruncateAt.END);
            col.addView(ti);
        }
        if (!TextUtils.isEmpty(text)) {
            TextView tx = m.text(text.toString(), 14, false);
            tx.setTextColor(fg());
            tx.setMaxLines(3);
            tx.setEllipsize(TextUtils.TruncateAt.END);
            col.addView(tx);
        }
        c.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
        c.setOnClickListener(x -> {
            try {
                if (no.contentIntent != null) no.contentIntent.send();
                if ((no.flags & Notification.FLAG_AUTO_CANCEL) != 0 && AirNotifService.inst != null)
                    AirNotifService.inst.cancelNotification(s.getKey());
            } catch (Exception ignored) { }
            closeNow();
        });
        c.setOnTouchListener(new Swiper(c, () -> {
            if (s.isClearable() && AirNotifService.inst != null) AirNotifService.inst.cancelNotification(s.getKey());
        }));
        FrameLayout wrap = new FrameLayout(m);
        wrap.setPadding(0, 0, 0, m.dp(10));
        wrap.addView(c, new FrameLayout.LayoutParams(-1, -2));
        return wrap;
    }

    /** Bildirimi yana kaydırıp silme. */
    class Swiper implements View.OnTouchListener {
        final View v;
        final Runnable onDismiss;
        final int slop = ViewConfiguration.get(m).getScaledTouchSlop();
        float x0, y0;
        boolean drag;

        Swiper(View v, Runnable onDismiss) {
            this.v = v;
            this.onDismiss = onDismiss;
        }

        @Override
        public boolean onTouch(View view, MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    x0 = e.getRawX();
                    y0 = e.getRawY();
                    drag = false;
                    return false;
                case MotionEvent.ACTION_MOVE: {
                    float dx = e.getRawX() - x0, dy = e.getRawY() - y0;
                    if (!drag && Math.abs(dx) > slop && Math.abs(dx) > Math.abs(dy) * 1.3f) {
                        drag = true;
                        v.setPressed(false);
                        v.getParent().requestDisallowInterceptTouchEvent(true);
                    }
                    if (drag) {
                        v.setTranslationX(dx);
                        v.setAlpha(1f - Math.min(0.8f, Math.abs(dx) / v.getWidth()));
                        return true;
                    }
                    return false;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (!drag) return false;
                    float dx = e.getRawX() - x0;
                    if (Math.abs(dx) > v.getWidth() * 0.33f) {
                        v.animate().translationX(Math.signum(dx) * v.getWidth()).alpha(0f).setDuration(200)
                                .withEndAction(() -> {
                                    View parent = (View) v.getParent();
                                    parent.animate().alpha(0f).setDuration(120).withEndAction(() -> {
                                        if (parent.getParent() != null) ((android.view.ViewGroup) parent.getParent()).removeView(parent);
                                    }).start();
                                    onDismiss.run();
                                }).start();
                    } else {
                        v.animate().translationX(0f).alpha(1f).setDuration(320).setInterpolator(new Spring(0.7, 12)).start();
                    }
                    drag = false;
                    return true;
            }
            return false;
        }
    }

    // ================================================================ kontrol merkezi

    void buildCC() {
        content.removeAllViews();
        final AirSettings as = m.airSet;
        int w = forceW > 0 ? forceW : layer.getWidth() > 0 ? layer.getWidth() : m.root.getWidth();
        int pad = m.dp(18), gap = m.dp(12);
        int u = (w - 2 * pad - 3 * gap) / 4;
        int big = 2 * u + gap;

        LinearLayout col = new LinearLayout(m);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(pad, m.insT + m.dp(44), pad, 0);

        // 1. satır: bağlantılar + müzik
        LinearLayout r1 = m.hrow();
        LinearLayout conn = new LinearLayout(m);
        conn.setOrientation(LinearLayout.VERTICAL);
        conn.setGravity(Gravity.CENTER);
        conn.setBackground(round(tile(), 26));
        conn.setClickable(true);
        LinearLayout ca = m.hrow(), cb = m.hrow();
        ca.setGravity(Gravity.CENTER);
        cb.setGravity(Gravity.CENTER);
        boolean wifi = as.wifiOn(), bt = as.btOn(), cell = as.cellular(), dnd = as.dndOn();
        ca.addView(circle("wifi", wifi, 0xFF0A84FF, () -> { as.setWifi(!as.wifiOn()); refreshCC(); }), cl());
        ca.addView(circle("bt", bt, 0xFF0A84FF, () -> { as.setBt(!as.btOn()); refreshCC(); }), cl());
        cb.addView(circle("cell", cell, 0xFF34C759, () -> as.panel("android.settings.panel.action.INTERNET_CONNECTIVITY")), cl());
        cb.addView(circle("moon", dnd, 0xFF5E5CE6, () -> { as.setDnd(!as.dndOn()); refreshCC(); }), cl());
        conn.addView(ca, new LinearLayout.LayoutParams(-1, 0, 1f));
        conn.addView(cb, new LinearLayout.LayoutParams(-1, 0, 1f));
        r1.addView(conn, new LinearLayout.LayoutParams(big, big));
        LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(big, big);
        ml.leftMargin = gap;
        r1.addView(mediaTile(), ml);
        col.addView(r1);

        // 2-3. satır: küçük kutular + dikey kaydırıcılar
        LinearLayout r2 = m.hrow();
        LinearLayout.LayoutParams r2l = new LinearLayout.LayoutParams(-1, -2);
        r2l.topMargin = gap;
        LinearLayout left = new LinearLayout(m);
        left.setOrientation(LinearLayout.VERTICAL);
        LinearLayout la = m.hrow(), lb = m.hrow();
        boolean rot = as.getSys(Settings.System.ACCELEROMETER_ROTATION, 0) == 1;
        la.addView(small("flash", as.torch, 0xFFFF9F0A, () -> { as.setTorch(!as.torch); refreshCC(); }), new LinearLayout.LayoutParams(u, u));
        la.addView(small("rotate", rot, 0xFFFF3B30, () -> {
            as.putSys(Settings.System.ACCELEROMETER_ROTATION, rot ? 0 : 1);
            refreshCC();
        }), sl(u, gap));
        lb.addView(small("theme", !m.light, 0xFF1C1C1E, () -> {
            as.setTheme(m.light ? 1 : 0);
            bg.dark = overlay ? (m.light ? 0xB3F2F2F7 : 0xC7060810) : (m.light ? 0x33FFFFFF : 0x80000000);
            bg.invalidate();
            refreshCC();
        }), new LinearLayout.LayoutParams(u, u));
        lb.addView(small("lock", false, 0, () -> {
            if (!AirAccess.act(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)) m.askAccess();
            else closeNow();
        }), sl(u, gap));
        left.addView(la);
        LinearLayout.LayoutParams lbl = new LinearLayout.LayoutParams(-2, -2);
        lbl.topMargin = gap;
        left.addView(lb, lbl);
        r2.addView(left);

        int bmax = as.getSys(Settings.System.SCREEN_BRIGHTNESS, 128) > 255 ? 2047 : 255;
        float bv = as.getSys(Settings.System.SCREEN_BRIGHTNESS, 128) / (float) bmax;
        r2.addView(new VSlider("sun", bv, v -> {
            if (!as.canWrite()) return;
            if (as.getSys(Settings.System.SCREEN_BRIGHTNESS_MODE, 0) == 1) as.putSys(Settings.System.SCREEN_BRIGHTNESS_MODE, 0);
            as.putSys(Settings.System.SCREEN_BRIGHTNESS, Math.max(1, (int) Math.round(v * bmax)));
        }, () -> {
            if (!as.canWrite()) as.askWrite();
        }), sl2(u, big, gap));
        final AudioManager am = (AudioManager) m.getSystemService(Context.AUDIO_SERVICE);
        final int vmax = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
        r2.addView(new VSlider("sound", am.getStreamVolume(AudioManager.STREAM_MUSIC) / (float) vmax, v -> {
            try { am.setStreamVolume(AudioManager.STREAM_MUSIC, (int) Math.round(v * vmax), 0); } catch (Exception ignored) { }
        }, null), sl2(u, big, gap));
        col.addView(r2, r2l);

        // 4. satır: kısayollar
        LinearLayout r4 = m.hrow();
        LinearLayout.LayoutParams r4l = new LinearLayout.LayoutParams(-1, -2);
        r4l.topMargin = gap;
        r4.addView(small("calc", false, 0, () -> openOwn("calc")), new LinearLayout.LayoutParams(u, u));
        r4.addView(small("note", false, 0, () -> openOwn("notes")), sl(u, gap));
        r4.addView(small("camera", false, 0, () -> {
            closeNow();
            m.safeStart(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA));
        }), sl(u, gap));
        r4.addView(small("compass", false, 0, () -> openOwn("web")), sl(u, gap));
        col.addView(r4, r4l);

        content.addView(col, new FrameLayout.LayoutParams(-1, -1));
    }

    void refreshCC() {
        m.ui.postDelayed(() -> {
            if (prog > 0.01f && type == CC) buildCC();
        }, 700);
    }

    void openOwn(String id) {
        closeNow();
        if (overlay) {
            Intent i = new Intent(m, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            i.putExtra("airOpen", id);
            m.startActivity(i);
            return;
        }
        MainActivity.AppItem a = m.byKey.get("airos:" + id);
        if (a != null) m.openInternal(a, null);
    }

    LinearLayout.LayoutParams cl() {
        return new LinearLayout.LayoutParams(0, -1, 1f);
    }

    LinearLayout.LayoutParams sl(int u, int gap) {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(u, u);
        l.leftMargin = gap;
        return l;
    }

    LinearLayout.LayoutParams sl2(int u, int h, int gap) {
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(u, h);
        l.leftMargin = gap;
        return l;
    }

    View circle(String glyph, boolean on, int onColor, Runnable act) {
        FrameLayout f = new FrameLayout(m);
        FrameLayout c = new FrameLayout(m);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(on ? onColor : (m.light ? 0x26000000 : 0x40FFFFFF));
        c.setBackground(g);
        Glyph gl = new Glyph(m, glyph, Color.WHITE, 0);
        c.addView(gl, new FrameLayout.LayoutParams(m.dp(24), m.dp(24), Gravity.CENTER));
        c.setStateListAnimator(m.pressAnim(0.88f));
        c.setOnClickListener(x -> {
            x.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
            act.run();
        });
        f.addView(c, new FrameLayout.LayoutParams(m.dp(54), m.dp(54), Gravity.CENTER));
        return f;
    }

    View small(String glyph, boolean on, int onColor, Runnable act) {
        FrameLayout f = new FrameLayout(m);
        f.setBackground(round(on ? Color.WHITE : tile(), 22));
        Glyph gl = new Glyph(m, glyph, on ? (onColor != 0 ? onColor : 0xFF1C1C1E) : fg(), 0);
        f.addView(gl, new FrameLayout.LayoutParams(m.dp(26), m.dp(26), Gravity.CENTER));
        f.setStateListAnimator(m.pressAnim(0.9f));
        f.setOnClickListener(x -> {
            x.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
            act.run();
        });
        return f;
    }

    MediaController activeMedia() {
        try {
            MediaSessionManager msm = (MediaSessionManager) m.getSystemService(Context.MEDIA_SESSION_SERVICE);
            List<MediaController> l = msm.getActiveSessions(new ComponentName(m, AirNotifService.class));
            for (MediaController c : l) {
                PlaybackState ps = c.getPlaybackState();
                if (ps != null && ps.getState() == PlaybackState.STATE_PLAYING) return c;
            }
            return l.isEmpty() ? null : l.get(0);
        } catch (Exception e) {
            return null;
        }
    }

    View mediaTile() {
        LinearLayout t = new LinearLayout(m);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setBackground(round(tile(), 26));
        t.setPadding(m.dp(14), m.dp(14), m.dp(14), m.dp(10));
        t.setClickable(true);
        if (!AirNotifService.enabled(m)) {
            Glyph g = new Glyph(m, "play", fg2(), 0);
            t.addView(g, new LinearLayout.LayoutParams(m.dp(26), m.dp(26)));
            TextView tx = m.text("Müzik kontrolü için bildirim erişimi ver", 13, false);
            tx.setTextColor(fg());
            tx.setPadding(0, m.dp(8), 0, 0);
            t.addView(tx);
            t.setOnClickListener(x -> m.safeStart(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")));
            return t;
        }
        if (media != null && mediaCb != null) {
            try { media.unregisterCallback(mediaCb); } catch (Exception ignored) { }
        }
        media = activeMedia();
        if (media == null) {
            t.setGravity(Gravity.CENTER);
            Glyph g = new Glyph(m, "play", fg2(), 0);
            t.addView(g, new LinearLayout.LayoutParams(m.dp(34), m.dp(34)));
            TextView tx = m.text("Çalan bir şey yok", 13, false);
            tx.setTextColor(fg2());
            tx.setPadding(0, m.dp(8), 0, 0);
            t.addView(tx);
            return t;
        }
        MediaMetadata md = media.getMetadata();
        String title = md != null ? md.getString(MediaMetadata.METADATA_KEY_TITLE) : null;
        String artist = md != null ? md.getString(MediaMetadata.METADATA_KEY_ARTIST) : null;
        Bitmap art = null;
        if (md != null) {
            art = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
            if (art == null) art = md.getBitmap(MediaMetadata.METADATA_KEY_ART);
        }
        PlaybackState ps = media.getPlaybackState();
        final boolean playing = ps != null && ps.getState() == PlaybackState.STATE_PLAYING;
        LinearLayout top = m.hrow();
        top.setGravity(Gravity.TOP);
        ImageView iv = new ImageView(m);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        if (art != null) iv.setImageBitmap(art);
        else iv.setBackground(round(0xFF2F6BFF, 10));
        m.roundClip(iv, m.dp(10));
        top.addView(iv, new LinearLayout.LayoutParams(m.dp(48), m.dp(48)));
        t.addView(top);
        TextView ti = m.text(TextUtils.isEmpty(title) ? "Bilinmeyen" : title, 14, true);
        ti.setTextColor(fg());
        ti.setMaxLines(2);
        ti.setEllipsize(TextUtils.TruncateAt.END);
        ti.setPadding(0, m.dp(8), 0, 0);
        t.addView(ti);
        TextView ar = m.text(TextUtils.isEmpty(artist) ? "" : artist, 12, false);
        ar.setTextColor(fg2());
        ar.setSingleLine(true);
        ar.setEllipsize(TextUtils.TruncateAt.END);
        t.addView(ar);
        t.addView(new View(m), new LinearLayout.LayoutParams(1, 0, 1f));
        LinearLayout ctl = m.hrow();
        ctl.setGravity(Gravity.CENTER);
        final MediaController.TransportControls tc = media.getTransportControls();
        ctl.addView(mbtn("prev", tc::skipToPrevious), cl());
        ctl.addView(mbtn(playing ? "pause" : "play", () -> {
            if (playing) tc.pause();
            else tc.play();
        }), cl());
        ctl.addView(mbtn("next", tc::skipToNext), cl());
        t.addView(ctl, new LinearLayout.LayoutParams(-1, m.dp(34)));
        mediaCb = new MediaController.Callback() {
            @Override
            public void onPlaybackStateChanged(PlaybackState state) {
                refreshCC();
            }

            @Override
            public void onMetadataChanged(MediaMetadata metadata) {
                refreshCC();
            }
        };
        try { media.registerCallback(mediaCb, m.ui); } catch (Exception ignored) { }
        return t;
    }

    View mbtn(String glyph, Runnable act) {
        FrameLayout f = new FrameLayout(m);
        Glyph g = new Glyph(m, glyph, fg(), 0);
        f.addView(g, new FrameLayout.LayoutParams(m.dp(22), m.dp(22), Gravity.CENTER));
        f.setStateListAnimator(m.pressAnim(0.8f));
        f.setOnClickListener(x -> act.run());
        return f;
    }

    /** iOS tarzı dikey kaydırıcı (parlaklık / ses). */
    class VSlider extends FrameLayout {
        float v;
        final DoubleConsumer cb;
        final Runnable onDown;
        final Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG), fp = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF rr = new RectF();
        final Path clip = new Path(), fill = new Path();
        final Glyph g;
        float y0, v0;

        VSlider(String glyph, float value, DoubleConsumer cb, Runnable onDown) {
            super(m);
            setWillNotDraw(false);
            this.v = Math.max(0f, Math.min(1f, value));
            this.cb = cb;
            this.onDown = onDown;
            g = new Glyph(m, glyph, 0xFF8E8E93, 0);
            FrameLayout.LayoutParams gl = new FrameLayout.LayoutParams(m.dp(26), m.dp(26), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            gl.bottomMargin = m.dp(18);
            addView(g, gl);
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), r = m.dp(24);
            rr.set(0, 0, w, h);
            bp.setColor(tile());
            c.drawRoundRect(rr, r, r, bp);
            clip.reset();
            clip.addRoundRect(rr, r, r, Path.Direction.CW);
            fill.reset();
            fill.addRect(0, h * (1f - v), w, h, Path.Direction.CW);
            fill.op(clip, Path.Op.INTERSECT);
            fp.setColor(m.light ? 0xFF1C1C1E : 0xF2FFFFFF);
            c.drawPath(fill, fp);
            int gc = v > 0.18f ? (m.light ? Color.WHITE : 0xFF6E6E73) : fg();
            if (g.color != gc) {
                g.color = gc;
                g.invalidate();
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    getParent().requestDisallowInterceptTouchEvent(true);
                    if (onDown != null) onDown.run();
                    y0 = e.getY();
                    v0 = v;
                    animate().scaleX(1.04f).scaleY(1.04f).setDuration(150).start();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    v = Math.max(0f, Math.min(1f, v0 - (e.getY() - y0) / getHeight()));
                    invalidate();
                    if (cb != null) cb.accept(v);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    animate().scaleX(1f).scaleY(1f).setDuration(260).setInterpolator(new Spring(0.6, 14)).start();
                    return true;
            }
            return true;
        }
    }
}
