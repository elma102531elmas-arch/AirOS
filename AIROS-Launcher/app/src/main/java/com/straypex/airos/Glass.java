package com.straypex.airos;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.BlurMaskFilter;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import android.view.ViewParent;
import android.widget.FrameLayout;

/** Liquid glass: arkadaki duvar kâğıdının bulanık, doygun hali + parlak kenar. */
final class Glass {

    static Bitmap blur;          // küçültülmüş + bulanık duvar kâğıdı
    static float scale = 1f;     // blur genişliği / duvar kâğıdı genişliği
    static float offX = 0f;      // duvar kâğıdının ekrandaki yatay kayması (paralaks)
    static int tintAlpha = 34;   // beyaz cam tabakası
    static int version = 0;
    static View origin;          // koordinat kökü (Root)

    private Glass() { }

    static Bitmap boxBlur(Bitmap src, int r) {
        int w = src.getWidth(), h = src.getHeight();
        int[] a = new int[w * h], b = new int[w * h];
        src.getPixels(a, 0, w, 0, 0, w, h);
        r = Math.max(1, r);
        for (int p = 0; p < 3; p++) {
            pass(a, b, w, h, r, true);
            pass(b, a, w, h, r, false);
        }
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        out.setPixels(a, 0, w, 0, 0, w, h);
        return out;
    }

    private static void pass(int[] in, int[] out, int w, int h, int r, boolean horiz) {
        int len = horiz ? w : h, lines = horiz ? h : w, div = 2 * r + 1;
        for (int line = 0; line < lines; line++) {
            int sa = 0, sr = 0, sg = 0, sb = 0;
            for (int i = -r; i <= r; i++) {
                int px = in[idx(line, clamp(i, len), w, horiz)];
                sa += px >>> 24; sr += (px >> 16) & 255; sg += (px >> 8) & 255; sb += px & 255;
            }
            for (int i = 0; i < len; i++) {
                out[idx(line, i, w, horiz)] = ((sa / div) << 24) | ((sr / div) << 16) | ((sg / div) << 8) | (sb / div);
                int po = in[idx(line, clamp(i - r, len), w, horiz)];
                int pi = in[idx(line, clamp(i + r + 1, len), w, horiz)];
                sa += (pi >>> 24) - (po >>> 24);
                sr += ((pi >> 16) & 255) - ((po >> 16) & 255);
                sg += ((pi >> 8) & 255) - ((po >> 8) & 255);
                sb += (pi & 255) - (po & 255);
            }
        }
    }

    private static int clamp(int i, int len) { return i < 0 ? 0 : (i >= len ? len - 1 : i); }

    private static int idx(int line, int i, int w, boolean horiz) { return horiz ? line * w + i : i * w + line; }

    /** Cam panel. İçine normal view'lar eklenebilir. */
    static class Panel extends FrameLayout {
        float radius;
        int dark = 0x1A000000;
        boolean rim = true;

        private final Paint gp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint fp = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint hp = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint rp = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rf = new RectF(), rr = new RectF();
        private final Matrix m = new Matrix();
        private final int[] a = new int[2], o = new int[2];
        private BitmapShader shader, lensShader;
        private int ver = -1;
        private final Paint lp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint cut = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ip = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Matrix lm = new Matrix();
        private final RectF inner = new RectF(), ir = new RectF();
        private final float den;
        private float edge;

        Panel(Context c, float radius) {
            super(c);
            this.radius = radius;
            setWillNotDraw(false);
            float d = c.getResources().getDisplayMetrics().density;
            den = d;
            cut.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_OUT));
            ip.setStyle(Paint.Style.STROKE);
            ip.setStrokeWidth(Math.max(1f, d * 1.4f));
            rp.setStyle(Paint.Style.STROKE);
            rp.setStrokeWidth(Math.max(1f, d * 1.1f));
            ColorMatrix cm = new ColorMatrix();
            cm.setSaturation(1.6f);
            gp.setColorFilter(new ColorMatrixColorFilter(cm));
            ColorMatrix lc = new ColorMatrix();
            lc.setSaturation(1.9f);
            ColorMatrix br = new ColorMatrix(new float[]{1.08f, 0, 0, 0, 6, 0, 1.08f, 0, 0, 6, 0, 0, 1.08f, 0, 6, 0, 0, 0, 1, 0});
            lc.postConcat(br);
            lp.setColorFilter(new ColorMatrixColorFilter(lc));
        }

        @Override
        protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            rf.set(0, 0, w, h);
            float hw = rp.getStrokeWidth() / 2f;
            rr.set(hw, hw, w - hw, h - hw);
            rp.setShader(new LinearGradient(0, 0, w * 0.6f, Math.max(1, h),
                    new int[]{0xB3FFFFFF, 0x1AFFFFFF, 0x0DFFFFFF, 0x59FFFFFF},
                    new float[]{0f, 0.35f, 0.7f, 1f}, Shader.TileMode.CLAMP));
            hp.setShader(new LinearGradient(0, 0, 0, Math.max(1f, h * 0.55f),
                    0x2EFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
            // kenar kırılması bandı
            edge = Math.min(den * 16f, Math.min(w, h) * 0.2f);
            inner.set(edge, edge, w - edge, h - edge);
            cut.setMaskFilter(edge > 1f ? new BlurMaskFilter(edge * 0.75f, BlurMaskFilter.Blur.NORMAL) : null);
            // sol üstte yumuşak parlama
            sp.setShader(new RadialGradient(w * 0.18f, h * 0.05f, Math.max(1f, Math.max(w, h) * 0.75f),
                    new int[]{0x2BFFFFFF, 0x0AFFFFFF, 0x00FFFFFF}, new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
            // iç kenar ışığı (üst parlak, alt hafif)
            float iw = ip.getStrokeWidth();
            ir.set(iw * 1.6f, iw * 1.6f, w - iw * 1.6f, h - iw * 1.6f);
            ip.setShader(new LinearGradient(0, 0, 0, Math.max(1, h),
                    new int[]{0x40FFFFFF, 0x00FFFFFF, 0x00FFFFFF, 0x1FFFFFFF},
                    new float[]{0f, 0.25f, 0.75f, 1f}, Shader.TileMode.CLAMP));
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            if (w == 0 || h == 0) return;
            float r = Math.min(radius, Math.min(w, h) / 2f);
            Bitmap b = blur;
            if (b != null && origin != null) {
                if (ver != version || shader == null) {
                    shader = new BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
                    gp.setShader(shader);
                    lensShader = new BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
                    lp.setShader(lensShader);
                    ver = version;
                }
                getLocationInWindow(a);
                origin.getLocationInWindow(o);
                float x = a[0] - o[0], y = a[1] - o[1];
                float sx = 1f, sy = 1f;
                View v = this;
                while (v != null && v != origin) {
                    sx *= v.getScaleX();
                    sy *= v.getScaleY();
                    ViewParent p = v.getParent();
                    v = p instanceof View ? (View) p : null;
                }
                if (sx < 0.01f) sx = 0.01f;
                if (sy < 0.01f) sy = 0.01f;
                m.reset();
                m.postScale(1f / scale, 1f / scale);
                m.postTranslate(offX - x, -y);
                m.postScale(1f / sx, 1f / sy);
                shader.setLocalMatrix(m);
                c.drawRoundRect(rf, r, r, gp);
                if (rim && edge > den * 4f && getAlpha() > 0.02f) {
                    // liquid glass: kenarlarda arka plan büyüyüp kırılıyor
                    lm.set(m);
                    lm.postScale(1.14f, 1.14f, w / 2f, h / 2f);
                    lensShader.setLocalMatrix(lm);
                    int sc = c.saveLayer(rf, null);
                    c.drawRoundRect(rf, r, r, lp);
                    float ri = Math.max(0f, r - edge);
                    c.drawRoundRect(inner, ri, ri, cut);
                    c.restoreToCount(sc);
                }
            } else {
                fp.setColor(0x66202838);
                c.drawRoundRect(rf, r, r, fp);
            }
            fp.setColor(dark);
            c.drawRoundRect(rf, r, r, fp);
            fp.setColor((tintAlpha << 24) | 0x00FFFFFF);
            c.drawRoundRect(rf, r, r, fp);
            c.drawRoundRect(rf, r, r, hp);
            if (rim) {
                c.drawRoundRect(rf, r, r, sp);
                float r2 = Math.max(0f, r - ip.getStrokeWidth() * 1.6f);
                c.drawRoundRect(ir, r2, r2, ip);
                c.drawRoundRect(rr, r, r, rp);
            }
        }
    }
}
