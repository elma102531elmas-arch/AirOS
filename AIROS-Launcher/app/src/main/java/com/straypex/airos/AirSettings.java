package com.straypex.airos;

import android.Manifest;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.bluetooth.BluetoothAdapter;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Environment;
import android.os.PowerManager;
import android.os.StatFs;
import android.provider.ContactsContract;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Locale;

/** Air OS Ayarlar: her şey uygulamanın içinde, iPhone gibi alt sayfalarla. */
class AirSettings {

    static final int REQ_CONTACTS = 31;
    final MainActivity m;
    final ArrayList<String> stack = new ArrayList<>();
    String torchId;
    boolean torch;

    AirSettings(MainActivity m) {
        this.m = m;
        try {
            CameraManager cm = (CameraManager) m.getSystemService(Context.CAMERA_SERVICE);
            for (String id : cm.getCameraIdList()) {
                Boolean f = cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                if (f != null && f) {
                    torchId = id;
                    break;
                }
            }
            cm.registerTorchCallback(new CameraManager.TorchCallback() {
                @Override
                public void onTorchModeChanged(String id, boolean enabled) {
                    if (id.equals(torchId)) torch = enabled;
                }
            }, m.ui);
        } catch (Exception ignored) { }
    }

    // ------------------------------------------------------------ gezinme

    String page() {
        return stack.isEmpty() ? "main" : stack.get(stack.size() - 1);
    }

    void push(String p) {
        stack.add(p);
        m.refreshSettings();
        toTop();
        slide(1);
    }

    boolean pop() {
        if (stack.isEmpty()) return false;
        stack.remove(stack.size() - 1);
        m.refreshSettings();
        toTop();
        slide(-1);
        return true;
    }

    void toTop() {
        if (m.settingsScroll != null) m.settingsScroll.post(() -> m.settingsScroll.scrollTo(0, 0));
    }

    void slide(int dir) {
        View v = m.settingsCol;
        if (v == null) return;
        v.setTranslationX(dir * m.dp(60));
        v.setAlpha(0f);
        v.animate().translationX(0f).alpha(1f).setDuration(280)
                .setInterpolator(new PathInterpolator(0.2f, 0.9f, 0.2f, 1f)).start();
    }

    static String title(String p) {
        switch (p) {
            case "display": return "Ekran ve Parlaklık";
            case "sound": return "Ses ve Titreşim";
            case "battery": return "Pil";
            case "storage": return "Depolama";
            case "apps": return "Uygulamalar";
            case "about": return "Hakkında";
            case "wall": return "Duvar Kâğıdı";
            case "lock": return "Kilit Ekranı";
            case "home": return "Ana Ekran";
            case "nav": return "Gezinme";
            case "profile": return "Profil";
            default: return "Ayarlar";
        }
    }

    void fill(LinearLayout c) {
        String p = page();
        header(c, p);
        switch (p) {
            case "display": display(c); break;
            case "sound": sound(c); break;
            case "battery": battery(c); break;
            case "storage": storage(c); break;
            case "apps": apps(c); break;
            case "about": about(c); break;
            case "wall": wall(c); break;
            case "lock": lock(c); break;
            case "home": home(c); break;
            case "nav": nav(c); break;
            case "profile": profile(c); break;
            default: main(c);
        }
        TextView foot = m.text("Air OS 1.0", 13, false);
        foot.setTextColor(m.FG3);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, m.dp(26), 0, 0);
        c.addView(foot, new LinearLayout.LayoutParams(-1, -2));
    }

    void header(LinearLayout c, String p) {
        if (p.equals("main")) {
            LinearLayout hdr = m.hrow();
            hdr.addView(m.text("Ayarlar", 32, true), new LinearLayout.LayoutParams(0, -2, 1f));
            TextView done = m.text("Bitti", 17, true);
            done.setTextColor(MainActivity.ACCENT);
            done.setPadding(m.dp(14), m.dp(8), m.dp(6), m.dp(8));
            done.setOnClickListener(x -> m.closeSettings());
            hdr.addView(done);
            c.addView(hdr);
            return;
        }
        String parent = stack.size() >= 2 ? title(stack.get(stack.size() - 2)) : "Ayarlar";
        TextView back = m.text("‹ " + parent, 17, false);
        back.setTextColor(MainActivity.ACCENT);
        back.setPadding(0, m.dp(8), m.dp(12), m.dp(8));
        back.setOnClickListener(x -> pop());
        c.addView(back, new LinearLayout.LayoutParams(-2, -2));
        TextView t = m.text(title(p), 30, true);
        t.setPadding(0, m.dp(4), 0, m.dp(6));
        c.addView(t);
    }

    LinearLayout groupTop(LinearLayout c, int top) {
        LinearLayout g = m.group(c);
        ((LinearLayout.LayoutParams) g.getLayoutParams()).topMargin = m.dp(top);
        return g;
    }

    TextView value(String s) {
        TextView t = m.text(s, 16, false);
        t.setTextColor(m.FG2);
        return t;
    }

    // ------------------------------------------------------------ ana sayfa

    void main(LinearLayout c) {
        // profil kartı
        LinearLayout pg = groupTop(c, 14);
        LinearLayout pr = m.hrow();
        pr.setPadding(m.dp(14), m.dp(14), m.dp(14), m.dp(14));
        String[] prof = profile();
        pr.addView(avatar(prof, 62), new LinearLayout.LayoutParams(m.dp(62), m.dp(62)));
        LinearLayout pc = new LinearLayout(m);
        pc.setOrientation(LinearLayout.VERTICAL);
        pc.setPadding(m.dp(14), 0, 0, 0);
        pc.addView(m.text(prof[0], 21, true));
        TextView ps = m.text(Build.MANUFACTURER.substring(0, 1).toUpperCase(Locale.ROOT) + Build.MANUFACTURER.substring(1)
                + " " + Build.MODEL + " · " + osName(), 13, false);
        ps.setTextColor(m.FG2);
        pc.addView(ps);
        pr.addView(pc, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView arr = m.text("›", 22, false);
        arr.setTextColor(m.FG3);
        pr.addView(arr);
        pr.setOnClickListener(x -> push("profile"));
        pg.addView(pr);

        // bağlantılar: doğrudan buradan açılıp kapanır
        LinearLayout g = groupTop(c, 22);
        g.addView(m.iconRowView("wifi", 0xFF007AFF, "Wi-Fi", m.sw(wifiOn(), this::setWifi)));
        m.dividerI(g);
        g.addView(m.iconRowView("bt", 0xFF007AFF, "Bluetooth", m.sw(btOn(), this::setBt)));
        m.dividerI(g);
        g.addView(m.iconRow("cell", 0xFF34C759, "Mobil veri", cellular() ? "Bağlı" : "", () -> panel("android.settings.panel.action.INTERNET_CONNECTIVITY")));
        m.dividerI(g);
        if (torchId != null) {
            g.addView(m.iconRowView("flash", 0xFFFF9500, "Fener", m.sw(torch, this::setTorch)));
            m.dividerI(g);
        }
        g.addView(m.iconRowView("moon", 0xFF5856D6, "Rahatsız Etmeyin", m.sw(dndOn(), this::setDnd)));

        g = groupTop(c, 22);
        g.addView(m.iconRow("sound", 0xFFFF2D55, "Ses ve Titreşim", "", () -> push("sound")));
        m.dividerI(g);
        g.addView(m.iconRow("sun", 0xFF007AFF, "Ekran ve Parlaklık", "", () -> push("display")));
        m.dividerI(g);
        g.addView(m.iconRow("battery", 0xFF34C759, "Pil", "%" + batteryLevel(), () -> push("battery")));

        g = groupTop(c, 22);
        g.addView(m.iconRow("apps", 0xFF5856D6, "Uygulamalar", "", () -> push("apps")));
        m.dividerI(g);
        g.addView(m.iconRow("disk", 0xFF8E8E93, "Depolama", gb(freeBytes()) + " boş", () -> push("storage")));
        m.dividerI(g);
        g.addView(m.iconRow("info", 0xFF8E8E93, "Hakkında", "", () -> push("about")));

        m.section(c, "AIR OS");
        g = m.group(c);
        g.addView(m.iconRow("photo", 0xFF0A84FF, "Duvar Kâğıdı", "", () -> push("wall")));
        m.dividerI(g);
        g.addView(m.iconRow("lock", 0xFF1C1C1E, "Kilit Ekranı", "", () -> push("lock")));
        m.dividerI(g);
        g.addView(m.iconRow("grid", 0xFF34C759, "Ana Ekran", "", () -> push("home")));
        m.dividerI(g);
        g.addView(m.iconRow("nav", 0xFF8E8E93, "Gezinme", "", () -> push("nav")));
        m.dividerI(g);
        g.addView(m.iconRow("bell", 0xFFFF3B30, "Bildirim erişimi", AirNotifService.enabled(m) ? "Açık" : "Kapalı",
                () -> m.safeStart(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))));
        m.dividerI(g);
        g.addView(m.iconRow("split", 0xFF5856D6, "Kilit tuşu izni", AirAccess.inst != null ? "Açık" : "Kapalı",
                () -> m.safeStart(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))));
        m.dividerI(g);
        g.addView(m.iconRowView("theme", 0xFF1C1C1E, "Görünüm", m.seg(new String[]{"Koyu", "Açık"}, m.theme == 1 ? 0 : 1, k -> setTheme(k == 0 ? 1 : 0))));

        m.section(c, "SİSTEM");
        g = m.group(c);
        g.addView(m.iconRow("info", 0xFF007AFF, "Air OS uygulama bilgisi", "İzinler",
                () -> m.safeStart(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + m.getPackageName())))));
        m.dividerI(g);
        g.addView(m.iconRow("gear", 0xFF8E8E93, "Android Ayarları", "", () -> m.safeStart(new Intent(Settings.ACTION_SETTINGS))));
        m.dividerI(g);
        g.addView(m.iconRow("home", 0xFFFF9500, "Ana ekran uygulaması", "Air OS'tan çık", () -> m.sys(Settings.ACTION_HOME_SETTINGS)));
    }

    void setTheme(int t) {
        m.theme = t;
        m.sp.edit().putInt("theme", t).apply();
        m.applyTheme();
        m.buildHome();
        m.refreshSettings();
    }

    // ------------------------------------------------------------ profil

    String[] profile() {
        String name = null, photo = null;
        if (m.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
            Cursor cur = null;
            try {
                cur = m.getContentResolver().query(ContactsContract.Profile.CONTENT_URI,
                        new String[]{ContactsContract.Profile.DISPLAY_NAME, ContactsContract.Profile.PHOTO_URI}, null, null, null);
                if (cur != null && cur.moveToFirst()) {
                    name = cur.getString(0);
                    photo = cur.getString(1);
                }
            } catch (Exception ignored) {
            } finally {
                if (cur != null) cur.close();
            }
        }
        ContentResolver cr = m.getContentResolver();
        if (TextUtils.isEmpty(name)) try { name = Settings.Global.getString(cr, "device_name"); } catch (Exception ignored) { }
        if (TextUtils.isEmpty(name)) try { name = Settings.Secure.getString(cr, "bluetooth_name"); } catch (Exception ignored) { }
        if (TextUtils.isEmpty(name)) name = Build.MODEL;
        return new String[]{name, photo};
    }

    View avatar(String[] prof, int size) {
        if (prof[1] != null) {
            ImageView iv = new ImageView(m);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            try { iv.setImageURI(Uri.parse(prof[1])); } catch (Exception ignored) { }
            m.roundClip(iv, m.dp(size) / 2f);
            return iv;
        }
        TextView av = m.text(prof[0].substring(0, 1).toUpperCase(m.TR), size * 0.42f, true);
        av.setTextColor(Color.WHITE);
        av.setGravity(Gravity.CENTER);
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF5AA0FF, 0xFF1E4DFF});
        d.setShape(GradientDrawable.OVAL);
        av.setBackground(d);
        return av;
    }

    void profile(LinearLayout c) {
        String[] prof = profile();
        LinearLayout box = new LinearLayout(m);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(0, m.dp(10), 0, m.dp(6));
        box.addView(avatar(prof, 96), new LinearLayout.LayoutParams(m.dp(96), m.dp(96)));
        TextView n = m.text(prof[0], 24, true);
        n.setPadding(0, m.dp(10), 0, 0);
        box.addView(n);
        TextView d = m.text(Build.MANUFACTURER.toUpperCase(Locale.ROOT) + " " + Build.MODEL, 14, false);
        d.setTextColor(m.FG2);
        box.addView(d);
        c.addView(box);
        LinearLayout g = groupTop(c, 18);
        boolean has = m.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED;
        if (!has) {
            g.addView(m.linkRow("Telefonun profilini kullan", "İzin ver",
                    () -> m.requestPermissions(new String[]{Manifest.permission.READ_CONTACTS}, REQ_CONTACTS)));
            g.addView(m.note("Adın ve fotoğrafın telefondaki \"Ben\" kartından otomatik gelir."));
        } else {
            g.addView(m.row("Ad ve fotoğraf", value("Telefon profilinden")));
        }
        m.divider(g);
        g.addView(m.row("Cihaz", value(Build.MODEL)));
        m.divider(g);
        g.addView(m.row("Sistem", value(osName())));
        g = groupTop(c, 22);
        g.addView(m.linkRow("Hesaplar (" + brandAccount() + ", Google…)", "", () -> m.sys(Settings.ACTION_SYNC_SETTINGS)));
    }

    static String brandAccount() {
        String b = Build.MANUFACTURER.toLowerCase(Locale.ROOT);
        if (b.contains("xiaomi") || b.contains("poco") || b.contains("redmi")) return "Xiaomi";
        if (b.contains("samsung")) return "Samsung";
        if (b.contains("oppo") || b.contains("realme") || b.contains("oneplus")) return "HeyTap";
        return "Telefon";
    }

    static String prop(String k) {
        try {
            Object v = Class.forName("android.os.SystemProperties").getMethod("get", String.class).invoke(null, k);
            return v == null ? "" : v.toString();
        } catch (Exception e) {
            return "";
        }
    }

    static String osName() {
        String hy = prop("ro.mi.os.version.name");
        if (!hy.isEmpty()) return "HyperOS " + hy.replace("OS", "").trim();
        String miui = prop("ro.miui.ui.version.name");
        if (!miui.isEmpty()) return "MIUI " + miui.replace("V", "");
        return "Android " + Build.VERSION.RELEASE;
    }

    // ------------------------------------------------------------ bağlantılar

    WifiManager wifi() {
        return (WifiManager) m.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
    }

    boolean wifiOn() {
        try { return wifi().isWifiEnabled(); } catch (Exception e) { return false; }
    }

    @SuppressWarnings("deprecation")
    void setWifi(boolean on) {
        boolean ok = false;
        try { ok = wifi().setWifiEnabled(on); } catch (Exception ignored) { }
        if (!ok) panel("android.settings.panel.action.WIFI");
        m.ui.postDelayed(m::refreshSettings, 1800);
    }

    @SuppressWarnings("deprecation")
    boolean btOn() {
        BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
        try { return a != null && a.isEnabled(); } catch (Exception e) { return false; }
    }

    @SuppressWarnings("deprecation")
    void setBt(boolean on) {
        BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
        if (a == null) {
            m.toast("Bluetooth yok");
            return;
        }
        boolean ok = false;
        try { ok = on ? a.enable() : a.disable(); } catch (Exception ignored) { }
        if (!ok && on) m.safeStart(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE));
        m.ui.postDelayed(m::refreshSettings, 1800);
    }

    boolean cellular() {
        try {
            ConnectivityManager cm = (ConnectivityManager) m.getSystemService(Context.CONNECTIVITY_SERVICE);
            Network n = cm.getActiveNetwork();
            NetworkCapabilities nc = n == null ? null : cm.getNetworkCapabilities(n);
            return nc != null && nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR);
        } catch (Exception e) {
            return false;
        }
    }

    void panel(String action) {
        if (Build.VERSION.SDK_INT >= 29) {
            try {
                m.startActivity(new Intent(action));
                return;
            } catch (Exception ignored) { }
        }
        m.sys(Settings.ACTION_WIRELESS_SETTINGS);
    }

    void setTorch(boolean on) {
        try {
            ((CameraManager) m.getSystemService(Context.CAMERA_SERVICE)).setTorchMode(torchId, on);
            torch = on;
        } catch (Exception e) {
            m.toast("Fener açılamadı");
        }
    }

    NotificationManager nm() {
        return (NotificationManager) m.getSystemService(Context.NOTIFICATION_SERVICE);
    }

    boolean dndOn() {
        try { return nm().getCurrentInterruptionFilter() > NotificationManager.INTERRUPTION_FILTER_ALL; } catch (Exception e) { return false; }
    }

    boolean dndAllowed() {
        try { return nm().isNotificationPolicyAccessGranted(); } catch (Exception e) { return false; }
    }

    void askDnd() {
        m.safeStart(new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS));
        m.toast("Listeden Air OS'a izin ver, sonra geri dön");
    }

    void setDnd(boolean on) {
        if (!dndAllowed()) {
            askDnd();
            return;
        }
        nm().setInterruptionFilter(on ? NotificationManager.INTERRUPTION_FILTER_PRIORITY : NotificationManager.INTERRUPTION_FILTER_ALL);
    }

    // ------------------------------------------------------------ ekran

    boolean canWrite() {
        return Settings.System.canWrite(m);
    }

    void askWrite() {
        try {
            m.startActivity(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + m.getPackageName())));
        } catch (Exception e) {
            m.sys(Settings.ACTION_MANAGE_WRITE_SETTINGS);
        }
        m.toast("Air OS'a izin ver, sonra geri dön");
    }

    int getSys(String k, int d) {
        try { return Settings.System.getInt(m.getContentResolver(), k); } catch (Exception e) { return d; }
    }

    void putSys(String k, int v) {
        if (!canWrite()) {
            askWrite();
            return;
        }
        try { Settings.System.putInt(m.getContentResolver(), k, v); } catch (Exception e) { m.toast("Değiştirilemedi"); }
    }

    void display(LinearLayout c) {
        if (!canWrite()) {
            LinearLayout g = groupTop(c, 10);
            g.addView(m.linkRow("Ekran ayarlarına izin ver", "Bir kez", this::askWrite));
            g.addView(m.note("Parlaklık, döndürme ve ekran zaman aşımını Air OS'tan değiştirmek için bir kere izin vermen gerekir."));
        }
        LinearLayout g = groupTop(c, 18);
        int cur = getSys(Settings.System.SCREEN_BRIGHTNESS, 128);
        int max = cur > 255 ? 2047 : 255;
        g.addView(m.sliderRow("Parlaklık", 1, max, cur, v -> {
            if (getSys(Settings.System.SCREEN_BRIGHTNESS_MODE, 0) == 1) putSys(Settings.System.SCREEN_BRIGHTNESS_MODE, 0);
            putSys(Settings.System.SCREEN_BRIGHTNESS, v);
        }, null));
        m.divider(g);
        g.addView(m.row("Otomatik parlaklık", m.sw(getSys(Settings.System.SCREEN_BRIGHTNESS_MODE, 0) == 1,
                on -> putSys(Settings.System.SCREEN_BRIGHTNESS_MODE, on ? 1 : 0))));
        m.divider(g);
        g.addView(m.row("Otomatik döndürme", m.sw(getSys(Settings.System.ACCELEROMETER_ROTATION, 0) == 1,
                on -> putSys(Settings.System.ACCELEROMETER_ROTATION, on ? 1 : 0))));
        m.section(c, "EKRAN ZAMAN AŞIMI");
        g = m.group(c);
        final int[] ms = {30000, 60000, 120000, 300000, 600000};
        int t = getSys(Settings.System.SCREEN_OFF_TIMEOUT, 60000), sel = 0;
        for (int i = 0; i < ms.length; i++) if (Math.abs(ms[i] - t) < Math.abs(ms[sel] - t)) sel = i;
        LinearLayout sr = m.hrow();
        sr.setGravity(Gravity.CENTER);
        sr.setPadding(m.dp(10), m.dp(12), m.dp(10), m.dp(12));
        sr.addView(m.seg(new String[]{"30 sn", "1 dk", "2 dk", "5 dk", "10 dk"}, sel, k -> putSys(Settings.System.SCREEN_OFF_TIMEOUT, ms[k])));
        g.addView(sr);
    }

    // ------------------------------------------------------------ ses

    void sound(LinearLayout c) {
        final AudioManager am = (AudioManager) m.getSystemService(Context.AUDIO_SERVICE);
        LinearLayout g = groupTop(c, 14);
        int[] st = {AudioManager.STREAM_MUSIC, AudioManager.STREAM_RING, AudioManager.STREAM_NOTIFICATION, AudioManager.STREAM_ALARM};
        String[] nm = {"Medya", "Zil sesi", "Bildirim", "Alarm"};
        for (int i = 0; i < st.length; i++) {
            final int s = st[i];
            if (i > 0) m.divider(g);
            g.addView(m.sliderRow(nm[i], 0, am.getStreamMaxVolume(s), am.getStreamVolume(s), v -> {
                try { am.setStreamVolume(s, v, 0); } catch (Exception e) { m.toast("Rahatsız Etmeyin açıkken değiştirilemiyor"); }
            }, null));
        }
        m.section(c, "MOD");
        g = m.group(c);
        int rm = am.getRingerMode();
        int sel = rm == AudioManager.RINGER_MODE_NORMAL ? 0 : rm == AudioManager.RINGER_MODE_VIBRATE ? 1 : 2;
        LinearLayout sr = m.hrow();
        sr.setGravity(Gravity.CENTER);
        sr.setPadding(m.dp(10), m.dp(12), m.dp(10), m.dp(12));
        sr.addView(m.seg(new String[]{"Normal", "Titreşim", "Sessiz"}, sel, k -> {
            int mode = k == 0 ? AudioManager.RINGER_MODE_NORMAL : k == 1 ? AudioManager.RINGER_MODE_VIBRATE : AudioManager.RINGER_MODE_SILENT;
            try {
                am.setRingerMode(mode);
            } catch (Exception e) {
                askDnd();
            }
        }));
        g.addView(sr);
    }

    // ------------------------------------------------------------ pil

    Intent batt() {
        return m.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
    }

    int batteryLevel() {
        try {
            Intent b = batt();
            int l = b.getIntExtra(BatteryManager.EXTRA_LEVEL, 0), s = b.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            return Math.round(l * 100f / Math.max(1, s));
        } catch (Exception e) {
            return 0;
        }
    }

    View bar(float frac, int color) {
        LinearLayout b = new LinearLayout(m);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(m.light ? 0x14000000 : 0x26FFFFFF);
        bg.setCornerRadius(m.dp(7));
        b.setBackground(bg);
        View fill = new View(m);
        GradientDrawable fd = new GradientDrawable();
        fd.setColor(color);
        fd.setCornerRadius(m.dp(7));
        fill.setBackground(fd);
        b.addView(fill, new LinearLayout.LayoutParams(0, -1, Math.max(0.02f, frac)));
        b.addView(new View(m), new LinearLayout.LayoutParams(0, -1, Math.max(0.0001f, 1f - frac)));
        return b;
    }

    View bigStat(String big, String small, float frac, int color) {
        LinearLayout col = new LinearLayout(m);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(m.dp(16), m.dp(16), m.dp(16), m.dp(16));
        TextView t = m.text(big, 40, false);
        t.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        col.addView(t);
        TextView s = m.text(small, 14, false);
        s.setTextColor(m.FG2);
        s.setPadding(0, 0, 0, m.dp(12));
        col.addView(s);
        col.addView(bar(frac, color), new LinearLayout.LayoutParams(-1, m.dp(14)));
        return col;
    }

    void battery(LinearLayout c) {
        Intent b = batt();
        int lvl = batteryLevel();
        int status = b == null ? 0 : b.getIntExtra(BatteryManager.EXTRA_STATUS, 0);
        boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL;
        LinearLayout g = groupTop(c, 14);
        g.addView(bigStat("%" + lvl, charging ? "Şarj oluyor" : "Pil kullanılıyor", lvl / 100f,
                lvl <= 20 ? 0xFFFF3B30 : 0xFF34C759));
        g = groupTop(c, 22);
        float temp = b == null ? 0 : b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f;
        int volt = b == null ? 0 : b.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0);
        int health = b == null ? 0 : b.getIntExtra(BatteryManager.EXTRA_HEALTH, 0);
        g.addView(m.row("Sıcaklık", value(String.format(m.TR, "%.1f °C", temp))));
        m.divider(g);
        g.addView(m.row("Voltaj", value(String.format(m.TR, "%.2f V", volt / 1000f))));
        m.divider(g);
        g.addView(m.row("Sağlık", value(health == BatteryManager.BATTERY_HEALTH_GOOD ? "İyi"
                : health == BatteryManager.BATTERY_HEALTH_OVERHEAT ? "Aşırı ısınma" : health == 0 ? "-" : "Kontrol et")));
        m.divider(g);
        boolean saver = false;
        try { saver = ((PowerManager) m.getSystemService(Context.POWER_SERVICE)).isPowerSaveMode(); } catch (Exception ignored) { }
        g.addView(m.row("Pil tasarrufu", value(saver ? "Açık" : "Kapalı")));
    }

    // ------------------------------------------------------------ depolama

    long totalBytes() {
        try { return new StatFs(Environment.getDataDirectory().getPath()).getTotalBytes(); } catch (Exception e) { return 0; }
    }

    long freeBytes() {
        try { return new StatFs(Environment.getDataDirectory().getPath()).getAvailableBytes(); } catch (Exception e) { return 0; }
    }

    String gb(long b) {
        return String.format(m.TR, "%.1f GB", b / 1e9);
    }

    long[] ram() {
        try {
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            ((ActivityManager) m.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(mi);
            return new long[]{mi.totalMem, mi.availMem};
        } catch (Exception e) {
            return new long[]{0, 0};
        }
    }

    void storage(LinearLayout c) {
        long t = totalBytes(), f = freeBytes();
        LinearLayout g = groupTop(c, 14);
        g.addView(bigStat(gb(t - f), gb(t) + " içinden kullanılıyor · " + gb(f) + " boş", t == 0 ? 0 : (t - f) / (float) t, 0xFF0A84FF));
        long[] r = ram();
        g = groupTop(c, 22);
        g.addView(bigStat(gb(r[0] - r[1]), "RAM · " + gb(r[0]) + " içinden kullanılıyor", r[0] == 0 ? 0 : (r[0] - r[1]) / (float) r[0], 0xFF5856D6));
    }

    // ------------------------------------------------------------ uygulamalar

    void apps(LinearLayout c) {
        ArrayList<MainActivity.AppItem> list = new ArrayList<>();
        for (MainActivity.AppItem a : m.apps) if (a.internal == null) list.add(a);
        TextView cnt = m.text(list.size() + " uygulama", 14, false);
        cnt.setTextColor(m.FG2);
        c.addView(cnt);
        LinearLayout g = groupTop(c, 12);
        for (int i = 0; i < list.size(); i++) {
            final MainActivity.AppItem a = list.get(i);
            if (i > 0) m.dividerI(g);
            LinearLayout r = m.hrow();
            r.setMinimumHeight(m.dp(52));
            r.setPadding(m.dp(14), m.dp(6), m.dp(12), m.dp(6));
            ImageView iv = new ImageView(m);
            iv.setImageBitmap(a.bmp);
            LinearLayout.LayoutParams il = new LinearLayout.LayoutParams(m.dp(32), m.dp(32));
            il.rightMargin = m.dp(12);
            r.addView(iv, il);
            r.addView(m.text(a.label, 16, false), new LinearLayout.LayoutParams(0, -2, 1f));
            TextView ar = m.text("›", 16, false);
            ar.setTextColor(m.FG3);
            r.addView(ar);
            r.setOnClickListener(x -> new AlertDialog.Builder(m, m.dialogTheme())
                    .setTitle(a.label)
                    .setItems(new String[]{"Aç", "Uygulama bilgisi", "Kaldır"}, (d, w) -> {
                        if (w == 0) m.launch(a, x);
                        else if (w == 1) {
                            try { m.la.startAppDetailsActivity(a.cn, a.user, null, null); } catch (Exception ignored) { }
                        } else m.safeStart(new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + a.pkg)));
                    }).show());
            g.addView(r);
        }
    }

    // ------------------------------------------------------------ hakkında

    void about(LinearLayout c) {
        LinearLayout box = new LinearLayout(m);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(0, m.dp(6), 0, m.dp(8));
        ImageView logo = new ImageView(m);
        logo.setImageResource(R.drawable.air_logo);
        logo.setAdjustViewBounds(true);
        FrameLayout lf = new FrameLayout(m);
        GradientDrawable lg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xFF06143A, 0xFF020818});
        lg.setCornerRadius(m.dp(24));
        lf.setBackground(lg);
        lf.setPadding(m.dp(30), m.dp(16), m.dp(30), m.dp(16));
        lf.addView(logo, new FrameLayout.LayoutParams(m.dp(150), -2));
        box.addView(lf);
        c.addView(box);
        long[] r = ram();
        LinearLayout g = groupTop(c, 16);
        String dn = profile()[0];
        String[][] rows = {
                {"Cihaz adı", dn},
                {"Model", Build.MODEL},
                {"Üretici", Build.MANUFACTURER.toUpperCase(Locale.ROOT)},
                {"Android sürümü", Build.VERSION.RELEASE},
                {"Arayüz", osName()},
                {"Güvenlik yaması", Build.VERSION.SECURITY_PATCH},
                {"İşlemci", Build.VERSION.SDK_INT >= 31 ? Build.SOC_MODEL : Build.HARDWARE},
                {"RAM", gb(r[0])},
                {"Depolama", gb(totalBytes())},
                {"Air OS", "1.0"}};
        for (int i = 0; i < rows.length; i++) {
            if (i > 0) m.divider(g);
            g.addView(m.row(rows[i][0], value(rows[i][1])));
        }
    }

    // ------------------------------------------------------------ Air OS özelleştirme

    void wall(LinearLayout c) {
        LinearLayout g = groupTop(c, 10);
        g.addView(m.row("Kaynak", m.seg(new String[]{"Telefonun", "Air OS"}, m.wallSource, k -> {
            m.wallSource = k;
            m.sp.edit().putInt("wallSrc", k).apply();
            m.applyWallSource();
            m.loadWallpaper();
            if (m.iconStyle == Icons.AIROS) m.ui.postDelayed(m::loadApps, 600);
            m.refreshSettings();
        })));
        g.addView(m.note(m.wallSource == 0
                ? "Telefonun kendi duvar kâğıdı kullanılır. Aşağıdan seçtiğin resim telefonun duvar kâğıdı olur."
                : "Air OS kendi duvar kâğıdını çizer, telefonun duvar kâğıdı değişmez."));
        g.addView(m.wallStrip(false));
        if (m.wallSource == 0 && !m.realBlur) {
            m.divider(g);
            g.addView(m.linkRow("Gerçek cam bulanıklığı", "İzin ver", m::askWallPerm));
        }
    }

    void lock(LinearLayout c) {
        LinearLayout g = groupTop(c, 10);
        LinearLayout lr = m.hrow();
        lr.setPadding(m.dp(14), m.dp(14), m.dp(14), m.dp(6));
        lr.addView(m.lockPreviewView(), new LinearLayout.LayoutParams(m.dp(96), m.dp(170)));
        LinearLayout lc = new LinearLayout(m);
        lc.setOrientation(LinearLayout.VERTICAL);
        lc.setPadding(m.dp(16), 0, 0, 0);
        TextView info = m.text("Kilit ekranın için duvar kâğıdı seç ve uygula.", 14, false);
        info.setTextColor(m.FG2);
        lc.addView(info);
        TextView apply = m.pill("Kilit ekranına uygula", MainActivity.ACCENT, Color.WHITE);
        apply.setOnClickListener(x -> m.applyLock());
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-1, -2);
        alp.topMargin = m.dp(14);
        lc.addView(apply, alp);
        lr.addView(lc, new LinearLayout.LayoutParams(0, -2, 1f));
        g.addView(lr);
        g.addView(m.wallStrip(true));
    }

    void home(LinearLayout c) {
        LinearLayout g = groupTop(c, 10);
        g.addView(m.row("Sıralama", m.seg(new String[]{"A-Z", "Z-A", "Sık", "Yeni"}, m.sortMode, k -> {
            m.sortMode = k;
            m.sp.edit().putInt("sort", k).apply();
            m.buildHome();
        })));
        m.divider(g);
        g.addView(m.row("Düzen", m.seg(new String[]{"Tek liste", "Kategoriler"}, m.layoutMode, k -> {
            m.layoutMode = k;
            m.sp.edit().putInt("layout", k).apply();
            m.pager.page = 0;
            m.buildHome();
        })));
        g.addView(m.note("Kategoriler: uygulamalar türüne göre ayrı sayfalara ayrılır. Oyunlar her zaman Oyunlar klasöründe durur."));
        g = groupTop(c, 22);
        g.addView(m.row("Widget'lar", m.sw(m.widget, on -> {
            m.widget = on;
            m.sp.edit().putBoolean("widget", on).apply();
            m.buildHome();
        })));
        m.divider(g);
        g.addView(m.linkRow("Hava durumu şehri", m.sp.getString("w_city", "İstanbul"), () -> m.widgets.cityDialog()));
        g = groupTop(c, 22);
        g.addView(m.row("Simge stili", m.seg(new String[]{"Orijinal", "Air", "Renkli"}, m.iconStyle, k -> {
            m.iconStyle = k;
            m.sp.edit().putInt("iconStyle", k).apply();
            m.loadApps();
        })));
    }

    void nav(LinearLayout c) {
        LinearLayout g = groupTop(c, 10);
        boolean acc = AirAccess.inst != null;
        g.addView(m.row("Air gezinme çubuğu", m.sw(m.sp.getBoolean("airNav", true), on -> {
            m.sp.edit().putBoolean("airNav", on).apply();
            AirAccess.refreshBars();
        })));
        g.addView(m.row("Üstten Air paneli", m.sw(m.sp.getBoolean("airTop", true), on -> {
            m.sp.edit().putBoolean("airTop", on).apply();
            AirAccess.refreshBars();
        })));
        g.addView(m.note(acc
                ? "Telefonun her yerinde Xiaomi çubukları yerine Air OS'unkiler çalışır. Üstten aşağı çek: sol taraf Bildirimler, sağ taraf Kontrol Merkezi."
                : "Bunun için Erişilebilirlik'te \"Air OS\"u bir kere açman gerekiyor."));
        if (!acc) g.addView(m.iconRow("gear", 0xFF0A84FF, "Erişilebilirliği aç", "", () -> m.safeStart(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))));

        LinearLayout g2 = groupTop(c, 18);
        int nm = m.navMode();
        g2.addView(m.row("Telefonun gezinmesi", m.seg(new String[]{"3 Tuş", "Hareket"}, nm == 2 ? 1 : 0, m::openNavSettings)));
        g2.addView(m.note((nm == 2 ? "Şu an: hareket. Air çizgisi gösterilir." : "Şu an: tuşlar. Air tuşları gösterilir.")
                + " Air tuşları için 3 Tuş en iyisi."));
    }
}
