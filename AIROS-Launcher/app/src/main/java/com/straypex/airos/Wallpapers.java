package com.straypex.airos;

import android.graphics.Bitmap;
import android.graphics.BlurMaskFilter;
import android.graphics.LinearGradient;
import android.graphics.Path;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;

/** Dahili, çözünürlükten bağımsız duvar kâğıtları. */
final class Wallpapers {

    static final String[] NAMES = {"Straypex Blue", "Gün Batımı", "Aurora", "Gece", "Nebula", "Bulut", "Şafak", "Air", "Air Mor"};
    /** Ayarlarda gösterim sırası */
    static final int[] ORDER = {7, 8, 5, 6, 0, 1, 2, 3, 4};

    static final int[][] C = {
            {0xFF040A22, 0xFF1E5BFF, 0xFF00B8FF, 0xFF5B3CFF},
            {0xFF1A0612, 0xFFFF5E62, 0xFFFF9A56, 0xFFA52A6A},
            {0xFF021312, 0xFF00D9A0, 0xFF0096FF, 0xFF5EE86B},
            {0xFF030407, 0xFF1F2740, 0xFF3A4570, 0xFF151B2E},
            {0xFF0C041D, 0xFFA24BFF, 0xFFFF4BD8, 0xFF3B5BFF},
            {0xFFC9D8F2, 0xFF6FA2FF, 0xFFF59BC6, 0xFF9C8CFF},
            {0xFFF2D9C9, 0xFFFF9E6E, 0xFFFF7FA8, 0xFF8FB0FF},
            {0xFF030A1E, 0xFF3B7BFF, 0xFF6A5BFF, 0xFF1E4DFF},
            {0xFF0B0420, 0xFF8A5BFF, 0xFFC86BFF, 0xFF4B3BFF}
    };

    private Wallpapers() { }

    static Bitmap make(int i, int w, int h) {
        if (i < 0 || i >= C.length) i = 0;
        if (i == 7) return air(w, h, false);
        if (i == 8) return air(w, h, true);
        return makeColors(C[i], w, h);
    }

    /** k = {zemin, renk1, renk2, renk3} */
    static Bitmap makeColors(int[] k, int w, int h) {
        w = Math.max(1, w);
        h = Math.max(1, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(k[0]);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        float m = Math.max(w, h);
        blob(c, p, w * 0.1f, h * 0.18f, m * 0.62f, k[1]);
        blob(c, p, w * 0.95f, h * 0.52f, m * 0.55f, k[2]);
        blob(c, p, w * 0.3f, h * 0.98f, m * 0.6f, k[3]);
        blob(c, p, w * 0.6f, h * 0.32f, m * 0.3f, (k[2] & 0x00FFFFFF) | 0x66000000);
        return b;
    }

    private static void blob(Canvas c, Paint p, float x, float y, float r, int col) {
        int a = (col >>> 24) == 0xFF ? 0xD9 : (col >>> 24);
        int base = col & 0x00FFFFFF;
        p.setShader(new RadialGradient(x, y, Math.max(1f, r),
                new int[]{(a << 24) | base, ((a / 3) << 24) | base, base},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r, p);
    }

    /** Air OS duvar kâğıdı: koyu lacivert zemin üzerinde parlak cam dalgalar. */
    static Bitmap air(int w, int h, boolean purple) {
        w = Math.max(1, w);
        h = Math.max(1, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        int deep = purple ? 0xFF0A0420 : 0xFF020818;
        int mid = purple ? 0xFF1B0B4A : 0xFF081C52;
        int glow = purple ? 0xFF7A4BFF : 0xFF2F6BFF;
        int glow2 = purple ? 0xFFC77DFF : 0xFF6FA8FF;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        p.setShader(new LinearGradient(0, 0, 0, h, new int[]{mid, deep, mid}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(new RadialGradient(w * 0.5f, h * 0.45f, w * 0.9f, new int[]{0x33000000 | (glow & 0xFFFFFF), 0x00000000}, null, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        ribbon(c, w, h, new float[]{-0.2f, 0.05f, 0.35f, -0.05f, 0.55f, 0.35f, 1.2f, 0.42f}, 0.16f, glow, glow2);
        ribbon(c, w, h, new float[]{1.2f, 0.12f, 0.75f, 0.0f, 0.62f, 0.32f, 1.1f, 0.30f}, 0.10f, glow, glow2);
        ribbon(c, w, h, new float[]{-0.2f, 0.80f, 0.25f, 0.55f, 0.55f, 1.05f, 1.2f, 0.68f}, 0.18f, glow, glow2);
        ribbon(c, w, h, new float[]{-0.1f, 0.62f, 0.2f, 0.40f, 0.35f, 0.75f, 0.9f, 1.15f}, 0.08f, glow2, glow);
        return b;
    }

    /** pts: başlangıç, kontrol1, kontrol2, bitiş (0..1 oranlı); th: şerit kalınlığı (yüksekliğin oranı) */
    private static void ribbon(Canvas c, int w, int h, float[] pts, float th, int col1, int col2) {
        float x0 = pts[0] * w, y0 = pts[1] * h, x1 = pts[2] * w, y1 = pts[3] * h;
        float x2 = pts[4] * w, y2 = pts[5] * h, x3 = pts[6] * w, y3 = pts[7] * h, t = th * h;
        Path band = new Path();
        band.moveTo(x0, y0);
        band.cubicTo(x1, y1, x2, y2, x3, y3);
        band.lineTo(x3, y3 + t);
        band.cubicTo(x2, y2 + t * 1.4f, x1, y1 + t * 0.6f, x0, y0 + t);
        band.close();
        Paint f = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        f.setShader(new LinearGradient(0, Math.min(y0, y3), 0, Math.max(y0, y3) + t,
                new int[]{0x8C000000 | (col1 & 0xFFFFFF), 0x40000000 | (col2 & 0xFFFFFF), 0x08000000 | (col1 & 0xFFFFFF)},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        c.drawPath(band, f);
        Path edge = new Path();
        edge.moveTo(x0, y0);
        edge.cubicTo(x1, y1, x2, y2, x3, y3);
        Paint g = new Paint(Paint.ANTI_ALIAS_FLAG);
        g.setStyle(Paint.Style.STROKE);
        g.setStrokeCap(Paint.Cap.ROUND);
        g.setColor(0x99000000 | (col2 & 0xFFFFFF));
        g.setStrokeWidth(Math.max(2f, w * 0.018f));
        g.setMaskFilter(new BlurMaskFilter(Math.max(2f, w * 0.03f), BlurMaskFilter.Blur.NORMAL));
        c.drawPath(edge, g);
        g.setMaskFilter(null);
        g.setColor(0xE6EAF2FF);
        g.setStrokeWidth(Math.max(1.5f, w * 0.004f));
        c.drawPath(edge, g);
    }
}
