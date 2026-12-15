package com.straypex.airos;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;

/** Dahili, çözünürlükten bağımsız duvar kâğıtları. */
final class Wallpapers {

    static final String[] NAMES = {"Straypex Blue", "Gün Batımı", "Aurora", "Gece", "Nebula", "Bulut", "Şafak"};

    static final int[][] C = {
            {0xFF040A22, 0xFF1E5BFF, 0xFF00B8FF, 0xFF5B3CFF},
            {0xFF1A0612, 0xFFFF5E62, 0xFFFF9A56, 0xFFA52A6A},
            {0xFF021312, 0xFF00D9A0, 0xFF0096FF, 0xFF5EE86B},
            {0xFF030407, 0xFF1F2740, 0xFF3A4570, 0xFF151B2E},
            {0xFF0C041D, 0xFFA24BFF, 0xFFFF4BD8, 0xFF3B5BFF},
            {0xFFC9D8F2, 0xFF6FA2FF, 0xFFF59BC6, 0xFF9C8CFF},
            {0xFFF2D9C9, 0xFFFF9E6E, 0xFFFF7FA8, 0xFF8FB0FF}
    };

    private Wallpapers() { }

    static Bitmap make(int i, int w, int h) {
        if (i < 0 || i >= C.length) i = 0;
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
}
