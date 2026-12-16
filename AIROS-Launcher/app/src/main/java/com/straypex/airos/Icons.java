package com.straypex.airos;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;

/** Simge stilleri: 0 Orijinal, 1 iOS (squircle), 2 AIROS (duvar kâğıdı renginde cam). */
final class Icons {

    static final int ORIGINAL = 0, IOS = 1, AIROS = 2;

    private Icons() { }

    static Path squircle(float x, float y, float s) {
        Path p = new Path();
        int n = 96;
        float r = s / 2f, cx = x + r, cy = y + r;
        for (int i = 0; i < n; i++) {
            double t = 2 * Math.PI * i / n;
            double ct = Math.cos(t), st = Math.sin(t);
            float px = (float) (cx + r * Math.signum(ct) * Math.pow(Math.abs(ct), 0.4));
            float py = (float) (cy + r * Math.signum(st) * Math.pow(Math.abs(st), 0.4));
            if (i == 0) p.moveTo(px, py);
            else p.lineTo(px, py);
        }
        p.close();
        return p;
    }

    static Bitmap make(Drawable d, int s, int style, int c1, int c2) {
        s = Math.max(8, s);
        float pad = s * 0.07f, box = s - 2 * pad;
        Bitmap layer = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(layer);
        if (style == ORIGINAL || d == null) {
            if (d != null) inset(c, d, pad, box, 1f);
            return withShadow(layer, s);
        }
        AdaptiveIconDrawable aid = d instanceof AdaptiveIconDrawable ? (AdaptiveIconDrawable) d : null;
        if (style == IOS) {
            if (aid != null) {
                drawLayer(c, aid.getBackground(), pad, box);
                drawLayer(c, aid.getForeground(), pad, box);
            } else {
                solid(c, pad, box, Color.WHITE);
                inset(c, d, pad, box, 0.72f);
            }
            gloss(c, pad, box);
            mask(c, s, pad, box);
            rim(c, pad, box);
        } else {
            gradientBg(c, pad, box, c1, c2);
            Drawable mono = null;
            if (aid != null && Build.VERSION.SDK_INT >= 33) mono = aid.getMonochrome();
            if (mono != null) {
                mono = mono.mutate();
                mono.setTint(Color.WHITE);
                drawLayer(c, mono, pad, box);
            } else if (aid != null) {
                drawLayer(c, aid.getForeground(), pad, box);
            } else {
                inset(c, d, pad, box, 0.62f);
            }
            gloss(c, pad, box);
            mask(c, s, pad, box);
            rim(c, pad, box);
        }
        return withShadow(layer, s);
    }

    /** Hazır bir resimden simge (Air Web için). */
    static Bitmap fromBitmap(Bitmap src, int s) {
        s = Math.max(8, s);
        float pad = s * 0.07f, box = s - 2 * pad;
        Bitmap layer = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(layer);
        c.drawBitmap(src, null, new RectF(pad, pad, pad + box, pad + box), new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG));
        mask(c, s, pad, box);
        return withShadow(layer, s);
    }

    /** AIROS'un kendi uygulamalarının simgeleri. */
    static Bitmap internal(String id, int s, int style, int c1, int c2) {
        s = Math.max(8, s);
        float pad = s * 0.07f, box = s - 2 * pad;
        Bitmap layer = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(layer);
        boolean airos = style == AIROS;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float cx = pad + box / 2f, cy = pad + box / 2f;
        switch (id) {
            case "settings": {
                if (airos) gradientBg(c, pad, box, c1, c2);
                else gradient(c, pad, box, 0xFF3B82FF, 0xFF1239A8);
                p.setColor(Color.WHITE);
                float rr = box * 0.24f, tw = box * 0.095f, tl = box * 0.36f;
                for (int k = 0; k < 8; k++) {
                    c.save();
                    c.rotate(k * 45f, cx, cy);
                    c.drawRoundRect(new RectF(cx - tw / 2f, cy - tl, cx + tw / 2f, cy - rr + tw), tw * 0.3f, tw * 0.3f, p);
                    c.restore();
                }
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(box * 0.1f);
                c.drawCircle(cx, cy, rr, p);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(cx, cy, box * 0.065f, p);
                break;
            }
            case "notes": {
                if (airos) gradientBg(c, pad, box, c1, c2);
                else solid(c, pad, box, Color.WHITE);
                p.setColor(airos ? 0x59FFFFFF : 0xFFFFCC00);
                c.drawRect(pad, pad, pad + box, pad + box * 0.3f, p);
                p.setColor(airos ? 0xE6FFFFFF : 0xFFC7C7CC);
                p.setStrokeWidth(box * 0.04f);
                p.setStrokeCap(Paint.Cap.ROUND);
                float[] ys = {0.48f, 0.62f, 0.76f};
                for (float y : ys) c.drawLine(pad + box * 0.18f, pad + box * y, pad + box * 0.82f, pad + box * y, p);
                break;
            }
            case "games": {
                if (airos) gradientBg(c, pad, box, c1, c2);
                else gradient(c, pad, box, 0xFF5B95FF, 0xFF1F49E0);
                p.setColor(Color.WHITE);
                RectF body = new RectF(pad + box * 0.14f, pad + box * 0.32f, pad + box * 0.86f, pad + box * 0.72f);
                c.drawRoundRect(body, box * 0.2f, box * 0.2f, p);
                p.setColor(airos ? c2 : 0xFF2A5BF0);
                float u = box / 24f;
                c.drawRect(pad + 6 * u, pad + 11.4f * u, pad + 10.5f * u, pad + 13.6f * u, p);
                c.drawRect(pad + 7.15f * u, pad + 10.25f * u, pad + 9.35f * u, pad + 14.75f * u, p);
                c.drawCircle(pad + 15.5f * u, pad + 11.3f * u, 1.2f * u, p);
                c.drawCircle(pad + 17.8f * u, pad + 13.6f * u, 1.2f * u, p);
                break;
            }
            case "web": {
                if (airos) gradientBg(c, pad, box, c1, c2);
                else solid(c, pad, box, Color.WHITE);
                float rr = box * 0.37f;
                if (!airos) {
                    p.setShader(new LinearGradient(cx, cy - rr, cx, cy + rr, 0xFF3FA9FF, 0xFF0A5BD8, Shader.TileMode.CLAMP));
                    c.drawCircle(cx, cy, rr, p);
                    p.setShader(null);
                } else {
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(box * 0.05f);
                    p.setColor(Color.WHITE);
                    c.drawCircle(cx, cy, rr, p);
                    p.setStyle(Paint.Style.FILL);
                }
                p.setColor(airos ? 0x80FFFFFF : 0xB3FFFFFF);
                for (int k = 0; k < 12; k++) {
                    double ang = Math.PI / 6 * k;
                    c.drawCircle((float) (cx + Math.cos(ang) * rr * 0.8), (float) (cy + Math.sin(ang) * rr * 0.8), box * 0.012f, p);
                }
                Path nd = new Path();
                float nl = rr * 0.78f, nw = rr * 0.17f;
                c.save();
                c.rotate(45, cx, cy);
                nd.moveTo(cx, cy - nl);
                nd.lineTo(cx + nw, cy);
                nd.lineTo(cx - nw, cy);
                nd.close();
                p.setColor(airos ? Color.WHITE : 0xFFFF3B30);
                c.drawPath(nd, p);
                nd.reset();
                nd.moveTo(cx, cy + nl);
                nd.lineTo(cx + nw, cy);
                nd.lineTo(cx - nw, cy);
                nd.close();
                p.setColor(airos ? 0x99FFFFFF : Color.WHITE);
                c.drawPath(nd, p);
                c.restore();
                break;
            }
            default: {
                if (airos) gradientBg(c, pad, box, c1, c2);
                else gradient(c, pad, box, 0xFF3A3A3C, 0xFF151517);
                float r = box * 0.135f;
                float[][] pos = {{0.32f, 0.32f}, {0.68f, 0.32f}, {0.32f, 0.68f}, {0.68f, 0.68f}};
                int[] cols = airos
                        ? new int[]{0xE6FFFFFF, 0x99FFFFFF, 0x99FFFFFF, 0xFFFF9F0A}
                        : new int[]{0xFFA5A5A5, 0xFF636366, 0xFF636366, 0xFFFF9F0A};
                for (int k = 0; k < 4; k++) {
                    p.setColor(cols[k]);
                    c.drawCircle(pad + box * pos[k][0], pad + box * pos[k][1], r, p);
                }
            }
        }
        gloss(c, pad, box);
        mask(c, s, pad, box);
        rim(c, pad, box);
        return withShadow(layer, s);
    }

    private static void drawLayer(Canvas c, Drawable l, float pad, float box) {
        if (l == null) return;
        float ext = box * 0.25f;
        l.setBounds(Math.round(pad - ext), Math.round(pad - ext), Math.round(pad + box + ext), Math.round(pad + box + ext));
        l.draw(c);
    }

    private static void inset(Canvas c, Drawable d, float pad, float box, float f) {
        float sz = box * f, o = pad + (box - sz) / 2f;
        d.setBounds(Math.round(o), Math.round(o), Math.round(o + sz), Math.round(o + sz));
        d.draw(c);
    }

    private static void solid(Canvas c, float pad, float box, int col) {
        Paint p = new Paint();
        p.setColor(col);
        c.drawRect(pad, pad, pad + box, pad + box, p);
    }

    private static void gradient(Canvas c, float pad, float box, int c1, int c2) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        p.setShader(new LinearGradient(pad, pad, pad, pad + box, c1, c2, Shader.TileMode.CLAMP));
        c.drawRect(pad, pad, pad + box, pad + box, p);
    }

    private static void gradientBg(Canvas c, float pad, float box, int c1, int c2) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        p.setShader(new LinearGradient(pad, pad, pad + box, pad + box, c1, c2, Shader.TileMode.CLAMP));
        c.drawRect(pad, pad, pad + box, pad + box, p);
    }

    private static void gloss(Canvas c, float pad, float box) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0, pad, 0, pad + box * 0.55f, 0x38FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawRect(pad, pad, pad + box, pad + box, p);
    }

    private static void mask(Canvas c, int s, float pad, float box) {
        Bitmap m = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas mc = new Canvas(m);
        Paint f = new Paint(Paint.ANTI_ALIAS_FLAG);
        f.setColor(Color.BLACK);
        mc.drawPath(squircle(pad, pad, box), f);
        Paint p = new Paint();
        p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        c.drawBitmap(m, 0, 0, p);
        m.recycle();
    }

    private static void rim(Canvas c, float pad, float box) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f, box * 0.022f));
        p.setShader(new LinearGradient(pad, pad, pad + box * 0.6f, pad + box,
                new int[]{0xA6FFFFFF, 0x14FFFFFF, 0x47FFFFFF}, null, Shader.TileMode.CLAMP));
        float h = p.getStrokeWidth() / 2f;
        c.drawPath(squircle(pad + h, pad + h, box - 2 * h), p);
    }

    private static Bitmap withShadow(Bitmap raw, int s) {
        Bitmap out = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        Paint bp = new Paint();
        bp.setMaskFilter(new BlurMaskFilter(Math.max(1f, s * 0.035f), BlurMaskFilter.Blur.NORMAL));
        int[] off = new int[2];
        Bitmap shadow = raw.extractAlpha(bp, off);
        Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
        sp.setColor(0x59000000);
        c.drawBitmap(shadow, off[0], off[1] + s * 0.03f, sp);
        c.drawBitmap(raw, 0, 0, null);
        shadow.recycle();
        raw.recycle();
        return out;
    }
}
