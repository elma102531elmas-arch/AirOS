package com.straypex.airos;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** 24x24 birimlik basit çizgi simgeler (ayarlar satırları ve tarayıcı çubuğu için). */
class Glyph extends View {

    final String name;
    int color;
    int bg; // 0 = arka plan yok
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path path = new Path();
    final RectF r = new RectF();

    Glyph(Context c, String name, int color, int bg) {
        super(c);
        this.name = name;
        this.color = color;
        this.bg = bg;
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        if (w == 0) return;
        if (bg != 0) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(bg);
            r.set(0, 0, w, h);
            c.drawRoundRect(r, w * 0.26f, w * 0.26f, p);
        }
        float pad = bg != 0 ? w * 0.18f : 0f;
        float s = (Math.min(w, h) - pad * 2) / 24f;
        c.save();
        c.translate((w - 24 * s) / 2f, (h - 24 * s) / 2f);
        c.scale(s, s);
        p.setColor(color);
        p.setStrokeWidth(2f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        drawGlyph(c);
        c.restore();
    }

    private void stroke() { p.setStyle(Paint.Style.STROKE); }

    private void fill() { p.setStyle(Paint.Style.FILL); }

    private void arc(Canvas c, float cx, float cy, float rad, float start, float sweep) {
        r.set(cx - rad, cy - rad, cx + rad, cy + rad);
        c.drawArc(r, start, sweep, false, p);
    }

    private void poly(Canvas c, float... pts) {
        path.reset();
        path.moveTo(pts[0], pts[1]);
        for (int i = 2; i < pts.length; i += 2) path.lineTo(pts[i], pts[i + 1]);
        c.drawPath(path, p);
    }

    private void cloud(Canvas c, float dx, float dy) {
        path.reset();
        path.addCircle(8 + dx, 13.5f + dy, 4, Path.Direction.CW);
        path.addCircle(13 + dx, 10.5f + dy, 5.2f, Path.Direction.CW);
        path.addCircle(17.3f + dx, 13.8f + dy, 3.7f, Path.Direction.CW);
        r.set(8 + dx, 12 + dy, 17.3f + dx, 17.5f + dy);
        path.addRect(r, Path.Direction.CW);
        c.drawPath(path, p);
    }

    private void moon(Canvas c, float cx, float cy, float rad) {
        Path a = new Path(), b = new Path();
        a.addCircle(cx, cy, rad, Path.Direction.CW);
        b.addCircle(cx + rad * 0.55f, cy - rad * 0.35f, rad * 0.85f, Path.Direction.CW);
        a.op(b, Path.Op.DIFFERENCE);
        c.drawPath(a, p);
    }

    private void drawGlyph(Canvas c) {
        switch (name) {
            case "wifi":
                stroke();
                arc(c, 12, 20, 15, 225, 90);
                arc(c, 12, 20, 10, 225, 90);
                arc(c, 12, 20, 5, 225, 90);
                fill();
                c.drawCircle(12, 19.5f, 1.6f, p);
                break;
            case "bt":
                stroke();
                poly(c, 6.5f, 7, 17, 16.5f, 12, 21, 12, 3, 17, 7.5f, 6.5f, 17);
                break;
            case "plane":
                fill();
                path.reset();
                path.moveTo(12, 2);
                path.lineTo(13.2f, 3);
                path.lineTo(13.2f, 9.5f);
                path.lineTo(21, 14);
                path.lineTo(21, 16);
                path.lineTo(13.2f, 13.6f);
                path.lineTo(13.2f, 19);
                path.lineTo(15.5f, 20.6f);
                path.lineTo(15.5f, 22);
                path.lineTo(12, 21);
                path.lineTo(8.5f, 22);
                path.lineTo(8.5f, 20.6f);
                path.lineTo(10.8f, 19);
                path.lineTo(10.8f, 13.6f);
                path.lineTo(3, 16);
                path.lineTo(3, 14);
                path.lineTo(10.8f, 9.5f);
                path.lineTo(10.8f, 3);
                path.close();
                c.drawPath(path, p);
                break;
            case "cell":
                fill();
                for (int i = 0; i < 4; i++) {
                    r.set(3 + i * 5, 16 - i * 4, 6.5f + i * 5, 20);
                    c.drawRoundRect(r, 1, 1, p);
                }
                break;
            case "bell":
                fill();
                path.reset();
                path.moveTo(5, 17);
                path.lineTo(19, 17);
                path.lineTo(17.5f, 15);
                path.lineTo(17.5f, 10.5f);
                r.set(6.5f, 4.5f, 17.5f, 15.5f);
                path.arcTo(r, 0, -180, false);
                path.lineTo(6.5f, 15);
                path.close();
                c.drawPath(path, p);
                c.drawCircle(12, 19.5f, 1.8f, p);
                break;
            case "sound":
                fill();
                poly(c, 3, 9, 7, 9, 12, 5, 12, 19, 7, 15, 3, 15);
                stroke();
                arc(c, 13, 12, 4, -50, 100);
                arc(c, 13, 12, 8, -50, 100);
                break;
            case "sun":
                stroke();
                c.drawCircle(12, 12, 4, p);
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI / 4 * i;
                    c.drawLine((float) (12 + Math.cos(a) * 7), (float) (12 + Math.sin(a) * 7),
                            (float) (12 + Math.cos(a) * 9.5), (float) (12 + Math.sin(a) * 9.5), p);
                }
                break;
            case "theme":
                stroke();
                c.drawCircle(12, 12, 8.5f, p);
                fill();
                r.set(3.5f, 3.5f, 20.5f, 20.5f);
                c.drawArc(r, 90, 180, true, p);
                break;
            case "battery":
                stroke();
                r.set(2.5f, 7, 19.5f, 17);
                c.drawRoundRect(r, 2.5f, 2.5f, p);
                fill();
                r.set(20.5f, 10, 22, 14);
                c.drawRoundRect(r, 0.8f, 0.8f, p);
                r.set(5, 9.5f, 13, 14.5f);
                c.drawRoundRect(r, 1, 1, p);
                break;
            case "lock":
                fill();
                r.set(5, 11, 19, 21);
                c.drawRoundRect(r, 2.5f, 2.5f, p);
                stroke();
                path.reset();
                path.moveTo(8, 11);
                path.lineTo(8, 8);
                r.set(8, 4, 16, 12);
                path.arcTo(r, 180, 180, false);
                path.lineTo(16, 11);
                c.drawPath(path, p);
                break;
            case "pin":
                fill();
                path.reset();
                path.addCircle(12, 9.5f, 6, Path.Direction.CW);
                c.drawPath(path, p);
                poly(c, 7, 12, 12, 21.5f, 17, 12);
                path.reset();
                path.moveTo(7, 12);
                path.lineTo(12, 21.5f);
                path.lineTo(17, 12);
                path.close();
                c.drawPath(path, p);
                break;
            case "apps":
                fill();
                for (int i = 0; i < 2; i++)
                    for (int j = 0; j < 2; j++) {
                        r.set(3.5f + i * 9.5f, 3.5f + j * 9.5f, 11 + i * 9.5f, 11 + j * 9.5f);
                        c.drawRoundRect(r, 2.2f, 2.2f, p);
                    }
                break;
            case "disk":
                fill();
                for (int i = 0; i < 3; i++) {
                    r.set(4, 3.5f + i * 6, 20, 8.5f + i * 6);
                    c.drawRoundRect(r, 2, 2, p);
                }
                break;
            case "person":
                fill();
                c.drawCircle(12, 4.5f, 2.3f, p);
                stroke();
                c.drawLine(4.5f, 9, 19.5f, 9, p);
                c.drawLine(12, 9, 12, 15, p);
                c.drawLine(12, 15, 8, 21, p);
                c.drawLine(12, 15, 16, 21, p);
                break;
            case "globe":
                stroke();
                c.drawCircle(12, 12, 9, p);
                r.set(8, 3, 16, 21);
                c.drawOval(r, p);
                c.drawLine(3, 12, 21, 12, p);
                break;
            case "clock":
                stroke();
                c.drawCircle(12, 12, 9, p);
                poly(c, 12, 7, 12, 12, 15.5f, 14);
                break;
            case "info":
                stroke();
                c.drawCircle(12, 12, 9, p);
                c.drawLine(12, 11, 12, 16.5f, p);
                fill();
                c.drawCircle(12, 7.8f, 1.3f, p);
                break;
            case "gear":
                stroke();
                p.setStrokeWidth(2.4f);
                c.drawCircle(12, 12, 5.2f, p);
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI / 4 * i;
                    c.drawLine((float) (12 + Math.cos(a) * 7.2), (float) (12 + Math.sin(a) * 7.2),
                            (float) (12 + Math.cos(a) * 9.6), (float) (12 + Math.sin(a) * 9.6), p);
                }
                break;
            case "photo":
                stroke();
                r.set(3, 5, 21, 19);
                c.drawRoundRect(r, 2.5f, 2.5f, p);
                poly(c, 5, 17, 10, 11, 13.5f, 14.5f, 15.5f, 12.5f, 19, 16.5f);
                fill();
                c.drawCircle(16, 9, 1.6f, p);
                break;
            case "grid":
                fill();
                for (int i = 0; i < 3; i++)
                    for (int j = 0; j < 3; j++) c.drawCircle(6 + i * 6, 6 + j * 6, 1.9f, p);
                break;
            case "shape":
                stroke();
                r.set(4, 4, 20, 20);
                c.drawRoundRect(r, 6, 6, p);
                break;
            case "nav":
                stroke();
                poly(c, 7, 8, 3.5f, 12, 7, 16);
                c.drawCircle(12, 12, 3, p);
                r.set(17.5f, 9, 21, 15);
                c.drawRect(r, p);
                break;
            case "drop":
                fill();
                path.reset();
                path.moveTo(12, 2.5f);
                path.cubicTo(12, 2.5f, 5, 10.5f, 5, 14.5f);
                r.set(5, 7.5f, 19, 21.5f);
                path.arcTo(r, 180, -180, false);
                path.cubicTo(19, 10.5f, 12, 2.5f, 12, 2.5f);
                path.close();
                c.drawPath(path, p);
                break;
            case "eye":
                stroke();
                path.reset();
                path.moveTo(2.5f, 12);
                path.quadTo(12, 3, 21.5f, 12);
                path.quadTo(12, 21, 2.5f, 12);
                c.drawPath(path, p);
                c.drawCircle(12, 12, 3, p);
                c.drawLine(4, 20, 20, 4, p);
                break;
            case "star":
                fill();
                path.reset();
                for (int i = 0; i < 10; i++) {
                    double a = -Math.PI / 2 + Math.PI / 5 * i;
                    float rr = i % 2 == 0 ? 9.5f : 4f;
                    float x = (float) (12 + Math.cos(a) * rr), y = (float) (12.5 + Math.sin(a) * rr);
                    if (i == 0) path.moveTo(x, y);
                    else path.lineTo(x, y);
                }
                path.close();
                c.drawPath(path, p);
                break;
            case "starline":
                stroke();
                path.reset();
                for (int i = 0; i < 10; i++) {
                    double a = -Math.PI / 2 + Math.PI / 5 * i;
                    float rr = i % 2 == 0 ? 9.5f : 4f;
                    float x = (float) (12 + Math.cos(a) * rr), y = (float) (12.5 + Math.sin(a) * rr);
                    if (i == 0) path.moveTo(x, y);
                    else path.lineTo(x, y);
                }
                path.close();
                c.drawPath(path, p);
                break;
            case "compass":
                stroke();
                c.drawCircle(12, 12, 9.5f, p);
                fill();
                poly(c, 15.5f, 8.5f, 13.2f, 13.2f, 8.5f, 15.5f, 10.8f, 10.8f);
                break;
            case "back":
                stroke();
                p.setStrokeWidth(2.4f);
                poly(c, 15, 4, 7, 12, 15, 20);
                break;
            case "fwd":
                stroke();
                p.setStrokeWidth(2.4f);
                poly(c, 9, 4, 17, 12, 9, 20);
                break;
            case "home":
                stroke();
                poly(c, 3.5f, 11, 12, 3.5f, 20.5f, 11);
                poly(c, 6, 9.5f, 6, 20, 18, 20, 18, 9.5f);
                break;
            case "dots":
                fill();
                c.drawCircle(5, 12, 2, p);
                c.drawCircle(12, 12, 2, p);
                c.drawCircle(19, 12, 2, p);
                break;
            case "reload":
                stroke();
                arc(c, 12, 12, 7.5f, -60, 300);
                fill();
                poly(c, 15.5f, 2.5f, 20.5f, 6.5f, 14.5f, 8.5f);
                break;
            case "x":
                stroke();
                c.drawLine(6, 6, 18, 18, p);
                c.drawLine(18, 6, 6, 18, p);
                break;
            case "mask":
                fill();
                path.reset();
                path.moveTo(2.5f, 10);
                path.quadTo(12, 7, 21.5f, 10);
                path.quadTo(21, 16.5f, 16, 16.5f);
                path.quadTo(13.5f, 16.5f, 12, 14);
                path.quadTo(10.5f, 16.5f, 8, 16.5f);
                path.quadTo(3, 16.5f, 2.5f, 10);
                path.close();
                c.drawPath(path, p);
                break;
            case "share":
                stroke();
                poly(c, 12, 3, 12, 15);
                poly(c, 8, 7, 12, 3, 16, 7);
                poly(c, 8, 10, 5, 10, 5, 21, 19, 21, 19, 10, 16, 10);
                break;
            case "search":
                stroke();
                c.drawCircle(10.5f, 10.5f, 6.5f, p);
                c.drawLine(15.5f, 15.5f, 20.5f, 20.5f, p);
                break;
            case "flash":
                fill();
                poly(c, 8, 2.5f, 16, 2.5f, 16, 6, 8, 6);
                path.reset();
                path.moveTo(8, 6.5f);
                path.lineTo(16, 6.5f);
                path.lineTo(14.5f, 11);
                path.lineTo(14.5f, 21.5f);
                path.lineTo(9.5f, 21.5f);
                path.lineTo(9.5f, 11);
                path.close();
                c.drawPath(path, p);
                break;
            case "moon":
                fill();
                moon(c, 12, 12, 8.5f);
                break;
            case "pad":
                fill();
                r.set(2.5f, 7, 21.5f, 18);
                c.drawRoundRect(r, 5.5f, 5.5f, p);
                p.setColor(bg != 0 ? bg : 0xFF1E4DFF);
                r.set(6, 11.4f, 10.5f, 13.6f);
                c.drawRect(r, p);
                r.set(7.15f, 10.25f, 9.35f, 14.75f);
                c.drawRect(r, p);
                c.drawCircle(15.5f, 11.3f, 1.2f, p);
                c.drawCircle(17.8f, 13.6f, 1.2f, p);
                p.setColor(color);
                break;
            case "arrow":
                fill();
                poly(c, 20, 4, 4, 11, 11, 13, 13, 20);
                path.reset();
                path.moveTo(20, 4);
                path.lineTo(4, 11);
                path.lineTo(11, 13);
                path.lineTo(13, 20);
                path.close();
                c.drawPath(path, p);
                break;
            case "wsun":
                fill();
                c.drawCircle(12, 12, 5, p);
                stroke();
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI / 4 * i;
                    c.drawLine((float) (12 + Math.cos(a) * 7.5), (float) (12 + Math.sin(a) * 7.5),
                            (float) (12 + Math.cos(a) * 10), (float) (12 + Math.sin(a) * 10), p);
                }
                break;
            case "wcloud":
                fill();
                cloud(c, 0, 1);
                break;
            case "wpart":
                fill();
                c.drawCircle(8.5f, 8.5f, 4, p);
                stroke();
                for (int i = 0; i < 6; i++) {
                    double a = Math.PI + Math.PI / 5 * i - 0.3;
                    c.drawLine((float) (8.5 + Math.cos(a) * 5.6), (float) (8.5 + Math.sin(a) * 5.6),
                            (float) (8.5 + Math.cos(a) * 7.6), (float) (8.5 + Math.sin(a) * 7.6), p);
                }
                fill();
                cloud(c, 1.5f, 2.5f);
                break;
            case "wmoon":
                fill();
                moon(c, 9, 8.5f, 5.5f);
                cloud(c, 1.5f, 2.5f);
                break;
            case "wrain":
                fill();
                cloud(c, 0, -2);
                stroke();
                c.drawLine(8, 18.5f, 7, 21.5f, p);
                c.drawLine(12, 18.5f, 11, 21.5f, p);
                c.drawLine(16, 18.5f, 15, 21.5f, p);
                break;
            case "wsnow":
                fill();
                cloud(c, 0, -2);
                c.drawCircle(8, 20, 1.3f, p);
                c.drawCircle(12, 21.5f, 1.3f, p);
                c.drawCircle(16, 20, 1.3f, p);
                break;
            case "wstorm":
                fill();
                cloud(c, 0, -2);
                poly(c, 13, 16.5f, 9.5f, 20, 12, 20, 10.5f, 23.5f, 15, 19, 12.5f, 19);
                path.reset();
                path.moveTo(13, 16.5f);
                path.lineTo(9.5f, 20);
                path.lineTo(12, 20);
                path.lineTo(10.5f, 23.5f);
                path.lineTo(15, 19);
                path.lineTo(12.5f, 19);
                path.close();
                c.drawPath(path, p);
                break;
            case "wfog":
                stroke();
                c.drawLine(4, 8, 20, 8, p);
                c.drawLine(3, 12, 21, 12, p);
                c.drawLine(5, 16, 19, 16, p);
                break;
            case "play":
                fill();
                path.reset();
                path.moveTo(7, 4.5f);
                path.lineTo(20, 12);
                path.lineTo(7, 19.5f);
                path.close();
                c.drawPath(path, p);
                break;
            case "pause":
                fill();
                r.set(6, 4.5f, 10, 19.5f);
                c.drawRoundRect(r, 1.2f, 1.2f, p);
                r.set(14, 4.5f, 18, 19.5f);
                c.drawRoundRect(r, 1.2f, 1.2f, p);
                break;
            case "next":
                fill();
                path.reset();
                path.moveTo(3, 6);
                path.lineTo(12, 12);
                path.lineTo(3, 18);
                path.close();
                path.moveTo(12, 6);
                path.lineTo(21, 12);
                path.lineTo(12, 18);
                path.close();
                c.drawPath(path, p);
                break;
            case "prev":
                fill();
                path.reset();
                path.moveTo(21, 6);
                path.lineTo(12, 12);
                path.lineTo(21, 18);
                path.close();
                path.moveTo(12, 6);
                path.lineTo(3, 12);
                path.lineTo(12, 18);
                path.close();
                c.drawPath(path, p);
                break;
            case "split":
                stroke();
                r.set(4, 3, 20, 10.5f);
                c.drawRoundRect(r, 2, 2, p);
                r.set(4, 13.5f, 20, 21);
                c.drawRoundRect(r, 2, 2, p);
                break;
            case "camera":
                fill();
                r.set(2.5f, 7, 21.5f, 19.5f);
                c.drawRoundRect(r, 3, 3, p);
                r.set(8, 4.5f, 16, 8);
                c.drawRoundRect(r, 1.5f, 1.5f, p);
                p.setColor(bg != 0 ? bg : 0xFF333333);
                c.drawCircle(12, 13, 3.6f, p);
                p.setColor(color);
                c.drawCircle(12, 13, 2.2f, p);
                break;
            case "calc":
                stroke();
                r.set(5, 2.5f, 19, 21.5f);
                c.drawRoundRect(r, 2.5f, 2.5f, p);
                c.drawLine(8, 7, 16, 7, p);
                fill();
                for (int i = 0; i < 3; i++)
                    for (int j = 0; j < 3; j++) c.drawCircle(8.5f + i * 3.5f, 11.5f + j * 3.3f, 0.95f, p);
                break;
            case "note":
                stroke();
                r.set(5, 3, 19, 21);
                c.drawRoundRect(r, 2.5f, 2.5f, p);
                c.drawLine(8, 8.5f, 16, 8.5f, p);
                c.drawLine(8, 12.5f, 16, 12.5f, p);
                c.drawLine(8, 16.5f, 13, 16.5f, p);
                break;
            case "rotate":
                stroke();
                r.set(6, 2.5f, 18, 21.5f);
                c.drawRoundRect(r, 2.5f, 2.5f, p);
                arc(c, 12, 12, 9.5f, 200, 60);
                arc(c, 12, 12, 9.5f, 20, 60);
                break;
            case "aim":
                stroke();
                c.drawCircle(12, 12, 7.5f, p);
                c.drawLine(12, 1.5f, 12, 7, p);
                c.drawLine(12, 17, 12, 22.5f, p);
                c.drawLine(1.5f, 12, 7, 12, p);
                c.drawLine(17, 12, 22.5f, 12, p);
                fill();
                c.drawCircle(12, 12, 1.6f, p);
                break;
            case "gauge":
                stroke();
                arc(c, 12, 15, 9.5f, 180, 180);
                c.drawLine(2.5f, 15, 2.5f, 18, p);
                c.drawLine(21.5f, 15, 21.5f, 18, p);
                c.drawLine(12, 15, 17, 9, p);
                fill();
                c.drawCircle(12, 15, 2, p);
                break;
            case "bolt":
                fill();
                poly(c, 13.5f, 2, 4.5f, 13.5f, 11, 13.5f, 10, 22, 19.5f, 10, 13, 10, 13.5f, 2);
                break;
            default:
                fill();
                c.drawCircle(12, 12, 4, p);
        }
    }
}
