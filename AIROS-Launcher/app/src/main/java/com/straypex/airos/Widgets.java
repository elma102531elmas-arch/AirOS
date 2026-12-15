package com.straypex.airos;

import android.Manifest;
import android.app.AlertDialog;
import android.content.ContentUris;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.provider.CalendarContract;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Ana ekran widget'ları: hava durumu ve takvim (fotoğraftaki gibi). */
class Widgets {

    static final int REQ_CAL = 21;
    final MainActivity m;
    TextView wCity, wTemp, wDesc, wHiLo;
    Glyph wIcon;
    LinearLayout calEvents;
    TextView calDay, calNum;
    boolean fetching;

    Widgets(MainActivity m) {
        this.m = m;
    }

    int fg() {
        return m.light ? 0xFF1C1C1E : Color.WHITE;
    }

    int fg2() {
        return m.light ? 0x99000000 : 0xCCFFFFFF;
    }

    // ------------------------------------------------------------ hava durumu

    View weather() {
        Glass.Panel p = new Glass.Panel(m, m.dp(26));
        p.dark = m.light ? 0 : 0x14000000;
        LinearLayout col = new LinearLayout(m);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(m.dp(16), m.dp(14), m.dp(12), m.dp(12));
        LinearLayout top = m.hrow();
        wCity = m.text("", 15, true);
        wCity.setTextColor(fg());
        wCity.setSingleLine(true);
        top.addView(wCity);
        Glyph ar = new Glyph(m, "arrow", fg(), 0);
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(m.dp(11), m.dp(11));
        al.leftMargin = m.dp(5);
        top.addView(ar, al);
        col.addView(top);
        wTemp = m.text("--°", 40, false);
        wTemp.setTypeface(android.graphics.Typeface.create("sans-serif-light", android.graphics.Typeface.NORMAL));
        wTemp.setTextColor(fg());
        wTemp.setIncludeFontPadding(false);
        col.addView(wTemp);
        wIcon = new Glyph(m, "wcloud", fg(), 0);
        col.addView(wIcon, new LinearLayout.LayoutParams(m.dp(30), m.dp(30)));
        wDesc = m.text("", 13, true);
        wDesc.setTextColor(fg());
        wDesc.setSingleLine(true);
        wDesc.setPadding(0, m.dp(2), 0, 0);
        col.addView(wDesc);
        wHiLo = m.text("", 12, false);
        wHiLo.setTextColor(fg2());
        col.addView(wHiLo);
        p.addView(col, new FrameLayout.LayoutParams(-1, -1));
        p.setStateListAnimator(m.pressAnim(0.96f));
        p.setOnClickListener(x -> cityDialog());
        m.pagePanels.add(p);
        showWeather();
        refreshWeather(false);
        return p;
    }

    void showWeather() {
        if (wCity == null) return;
        wCity.setText(m.sp.getString("w_city", "İstanbul"));
        String js = m.sp.getString("w_json", null);
        if (js == null) {
            wTemp.setText("--°");
            wDesc.setText("Yükleniyor…");
            wHiLo.setText("");
            return;
        }
        try {
            JSONObject o = new JSONObject(js);
            JSONObject cur = o.getJSONObject("current");
            JSONObject d = o.getJSONObject("daily");
            int code = cur.optInt("weather_code");
            boolean day = cur.optInt("is_day", 1) == 1;
            wTemp.setText(Math.round(cur.optDouble("temperature_2m")) + "°");
            wDesc.setText(desc(code));
            wIcon.setVisibility(View.VISIBLE);
            wIconSet(icon(code, day));
            wHiLo.setText("↑ " + Math.round(d.getJSONArray("temperature_2m_max").optDouble(0)) + "°   ↓ "
                    + Math.round(d.getJSONArray("temperature_2m_min").optDouble(0)) + "°");
        } catch (Exception e) {
            wDesc.setText("Hava durumu yok");
        }
    }

    void wIconSet(String name) {
        if (wIcon == null || name.equals(wIcon.name)) return;
        Glyph n = new Glyph(m, name, fg(), 0);
        ViewGroupSwap.swap(wIcon, n);
        wIcon = n;
    }

    static String desc(int c) {
        if (c == 0) return "Açık";
        if (c == 1) return "Az Bulutlu";
        if (c == 2) return "Parçalı Bulutlu";
        if (c == 3) return "Kapalı";
        if (c == 45 || c == 48) return "Sisli";
        if (c >= 51 && c <= 57) return "Çisenti";
        if (c >= 61 && c <= 67) return "Yağmurlu";
        if (c >= 71 && c <= 77) return "Karlı";
        if (c >= 80 && c <= 82) return "Sağanak";
        if (c == 85 || c == 86) return "Kar Sağanağı";
        if (c >= 95) return "Gök Gürültülü";
        return "Bulutlu";
    }

    static String icon(int c, boolean day) {
        if (c == 0) return day ? "wsun" : "moon";
        if (c == 1 || c == 2) return day ? "wpart" : "wmoon";
        if (c == 3) return "wcloud";
        if (c == 45 || c == 48) return "wfog";
        if ((c >= 51 && c <= 67) || (c >= 80 && c <= 82)) return "wrain";
        if ((c >= 71 && c <= 77) || c == 85 || c == 86) return "wsnow";
        if (c >= 95) return "wstorm";
        return "wcloud";
    }

    void refreshWeather(boolean force) {
        long age = System.currentTimeMillis() - m.sp.getLong("w_time", 0);
        if (fetching || (!force && age < 30 * 60 * 1000L && m.sp.getString("w_json", null) != null)) return;
        fetching = true;
        final String lat = m.sp.getString("w_lat", "41.01"), lon = m.sp.getString("w_lon", "28.98");
        m.bg.execute(() -> {
            try {
                String js = get("https://api.open-meteo.com/v1/forecast?latitude=" + lat + "&longitude=" + lon
                        + "&current=temperature_2m,weather_code,is_day&daily=temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=1");
                new JSONObject(js).getJSONObject("current");
                m.sp.edit().putString("w_json", js).putLong("w_time", System.currentTimeMillis()).apply();
            } catch (Exception ignored) { }
            m.ui.post(() -> {
                fetching = false;
                showWeather();
            });
        });
    }

    static String get(String u) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(8000);
        BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = r.readLine()) != null) sb.append(line);
        r.close();
        c.disconnect();
        return sb.toString();
    }

    void cityDialog() {
        final EditText e = new EditText(m);
        e.setSingleLine(true);
        e.setHint("Şehir adı");
        e.setText(m.sp.getString("w_city", "İstanbul"));
        e.setSelectAllOnFocus(true);
        FrameLayout f = new FrameLayout(m);
        f.setPadding(m.dp(22), m.dp(8), m.dp(22), 0);
        f.addView(e);
        new AlertDialog.Builder(m, m.dialogTheme())
                .setTitle("Hava durumu şehri")
                .setView(f)
                .setPositiveButton("Kaydet", (d, w) -> setCity(e.getText().toString().trim()))
                .setNegativeButton("İptal", null)
                .show();
    }

    void setCity(final String name) {
        if (name.isEmpty()) return;
        m.bg.execute(() -> {
            try {
                String js = get("https://geocoding-api.open-meteo.com/v1/search?count=1&language=tr&name=" + URLEncoder.encode(name, "UTF-8"));
                JSONArray res = new JSONObject(js).getJSONArray("results");
                JSONObject o = res.getJSONObject(0);
                m.sp.edit().putString("w_city", o.optString("name", name))
                        .putString("w_lat", String.valueOf(o.getDouble("latitude")))
                        .putString("w_lon", String.valueOf(o.getDouble("longitude")))
                        .remove("w_json").apply();
                m.ui.post(() -> {
                    showWeather();
                    refreshWeather(true);
                    m.refreshSettings();
                });
            } catch (Exception e) {
                m.ui.post(() -> m.toast("Şehir bulunamadı"));
            }
        });
    }

    // ------------------------------------------------------------ takvim

    View calendar() {
        Glass.Panel p = new Glass.Panel(m, m.dp(26));
        p.dark = m.light ? 0 : 0x14000000;
        LinearLayout col = new LinearLayout(m);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(m.dp(16), m.dp(14), m.dp(12), m.dp(12));
        calDay = m.text("", 15, true);
        calDay.setTextColor(fg());
        col.addView(calDay);
        calNum = m.text("", 40, false);
        calNum.setTypeface(android.graphics.Typeface.create("sans-serif-light", android.graphics.Typeface.NORMAL));
        calNum.setTextColor(fg());
        calNum.setIncludeFontPadding(false);
        col.addView(calNum);
        calEvents = new LinearLayout(m);
        calEvents.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams el = new LinearLayout.LayoutParams(-1, -2);
        el.topMargin = m.dp(6);
        col.addView(calEvents, el);
        p.addView(col, new FrameLayout.LayoutParams(-1, -1));
        p.setStateListAnimator(m.pressAnim(0.96f));
        p.setOnClickListener(x -> {
            if (!calAllowed()) m.requestPermissions(new String[]{Manifest.permission.READ_CALENDAR}, REQ_CAL);
            else {
                Uri u = CalendarContract.CONTENT_URI.buildUpon().appendPath("time").appendPath(String.valueOf(System.currentTimeMillis())).build();
                m.safeStart(new Intent(Intent.ACTION_VIEW, u));
            }
        });
        m.pagePanels.add(p);
        showCalendar();
        return p;
    }

    boolean calAllowed() {
        return m.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED;
    }

    void showCalendar() {
        if (calDay == null) return;
        Date now = new Date();
        String day = new SimpleDateFormat("EEEE", m.TR).format(now);
        calDay.setText(day.substring(0, 1).toUpperCase(m.TR) + day.substring(1));
        calNum.setText(new SimpleDateFormat("d", m.TR).format(now));
        calEvents.removeAllViews();
        if (!calAllowed()) {
            eventRow("Takvime izin ver", "", 0xFF0A84FF);
            return;
        }
        ArrayList<String[]> ev = events();
        if (ev.isEmpty()) {
            TextView t = m.text("Bugün etkinlik yok", 12, false);
            t.setTextColor(fg2());
            calEvents.addView(t);
        }
        for (String[] e : ev) eventRow(e[0], e[1], Integer.parseInt(e[2]));
    }

    void eventRow(String title, String time, int color) {
        LinearLayout r = m.hrow();
        GradientDrawable bgd = new GradientDrawable();
        bgd.setColor(m.light ? 0x14000000 : 0x1FFFFFFF);
        bgd.setCornerRadius(m.dp(8));
        r.setBackground(bgd);
        r.setPadding(0, 0, m.dp(8), 0);
        View bar = new View(m);
        GradientDrawable bd = new GradientDrawable();
        bd.setColor(color);
        bd.setCornerRadius(m.dp(2));
        bar.setBackground(bd);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(m.dp(3), m.dp(18));
        bl.leftMargin = m.dp(5);
        bl.rightMargin = m.dp(6);
        r.addView(bar, bl);
        TextView t = m.text(title, 12, true);
        t.setTextColor(fg());
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        if (!time.isEmpty()) {
            TextView tm = m.text(time, 11, false);
            tm.setTextColor(fg2());
            r.addView(tm);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, m.dp(28));
        lp.bottomMargin = m.dp(5);
        calEvents.addView(r, lp);
    }

    ArrayList<String[]> events() {
        ArrayList<String[]> out = new ArrayList<>();
        Cursor c = null;
        try {
            long now = System.currentTimeMillis();
            Calendar end = Calendar.getInstance();
            end.set(Calendar.HOUR_OF_DAY, 23);
            end.set(Calendar.MINUTE, 59);
            Uri.Builder b = CalendarContract.Instances.CONTENT_URI.buildUpon();
            ContentUris.appendId(b, now - 3600000L);
            ContentUris.appendId(b, end.getTimeInMillis());
            c = m.getContentResolver().query(b.build(),
                    new String[]{CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN,
                            CalendarContract.Instances.ALL_DAY, CalendarContract.Instances.DISPLAY_COLOR},
                    null, null, CalendarContract.Instances.BEGIN + " ASC");
            SimpleDateFormat hf = new SimpleDateFormat("HH:mm", Locale.getDefault());
            while (c != null && c.moveToNext() && out.size() < 2) {
                String t = c.getString(0);
                long begin = c.getLong(1);
                boolean all = c.getInt(2) == 1;
                int col = c.isNull(3) ? 0xFF0A84FF : (c.getInt(3) | 0xFF000000);
                out.add(new String[]{TextUtils.isEmpty(t) ? "Etkinlik" : t, all ? "Tüm gün" : hf.format(new Date(begin)), String.valueOf(col)});
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        return out;
    }

    /** Glyph'i yerinde değiştirmek için küçük yardımcı. */
    static class ViewGroupSwap {
        static void swap(Glyph old, Glyph neu) {
            android.view.ViewGroup p = (android.view.ViewGroup) old.getParent();
            if (p == null) return;
            int i = p.indexOfChild(old);
            android.view.ViewGroup.LayoutParams lp = old.getLayoutParams();
            p.removeView(old);
            p.addView(neu, i, lp);
        }
    }
}
