package com.straypex.airos;

import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Environment;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.webkit.CookieManager;
import android.webkit.URLUtil;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;

/** AIROS Web: kendi tarayıcımız (gizli mod, yer imleri, geçmiş, arama motoru seçimi). */
class Browser {

    static final String[] ENG_N = {"DuckDuckGo", "Google", "Bing", "Brave", "Yandex"};
    static final String[] ENG_U = {
            "https://duckduckgo.com/?q=",
            "https://www.google.com/search?q=",
            "https://www.bing.com/search?q=",
            "https://search.brave.com/search?q=",
            "https://yandex.com.tr/search/?text="};
    static final String DESKTOP_UA = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Safari/537.36";
    static final String[][] FAVS = {
            {"YouTube", "https://m.youtube.com", "#FF0033"},
            {"Roblox", "https://www.roblox.com", "#3A3A3C"},
            {"Minecraft", "https://www.minecraft.net", "#3C8527"},
            {"Wikipedia", "https://tr.wikipedia.org", "#636366"},
            {"GitHub", "https://github.com", "#24292F"},
            {"Twitch", "https://www.twitch.tv", "#9146FF"},
            {"Reddit", "https://www.reddit.com", "#FF4500"},
            {"Instagram", "https://www.instagram.com", "#E1306C"}};

    final MainActivity m;
    WebView web;
    boolean incog, desktop;
    FrameLayout box, content;
    LinearLayout col;
    EditText bar;
    GradientDrawable fieldBg;
    TextView modePill;
    View progress;
    Glyph searchG, reloadG, backG, fwdG, homeG, maskG, dotsG;
    ScrollView startPage;

    static final int REQ_FILE = 4242;
    static final String EMU_BASE = "https://emu.airos/";
    android.webkit.ValueCallback<Uri[]> fileCb;
    View customView;
    WebChromeClient.CustomViewCallback customCb;

    Browser(MainActivity m) {
        this.m = m;
    }

    void pauseWeb() {
        if (web != null) web.onPause();
    }

    void resumeWeb() {
        if (web != null) web.onResume();
    }

    void onFile(int res, Intent data) {
        if (fileCb == null) return;
        Uri[] r = null;
        if (res == android.app.Activity.RESULT_OK && data != null) {
            if (data.getClipData() != null) {
                int n = data.getClipData().getItemCount();
                r = new Uri[n];
                for (int i = 0; i < n; i++) r[i] = data.getClipData().getItemAt(i).getUri();
            } else if (data.getData() != null) r = new Uri[]{data.getData()};
        }
        fileCb.onReceiveValue(r);
        fileCb = null;
    }

    boolean exitFullscreen() {
        if (customView == null) return false;
        if (customCb != null) customCb.onCustomViewHidden();
        hideCustom();
        return true;
    }

    void hideCustom() {
        if (customView == null) return;
        if (customView.getParent() instanceof android.view.ViewGroup)
            ((android.view.ViewGroup) customView.getParent()).removeView(customView);
        customView = null;
        customCb = null;
        if (android.os.Build.VERSION.SDK_INT >= 30 && m.getWindow().getInsetsController() != null)
            m.getWindow().getInsetsController().show(android.view.WindowInsets.Type.systemBars());
        m.setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
    }

    boolean isEmu() {
        return web != null && web.getUrl() != null && web.getUrl().startsWith(EMU_BASE);
    }

    /** Air Emülatör: kendi oyun dosyanı (ROM) seçip tarayıcının içinde oynarsın. */
    void openEmu() {
        if (web == null) return;
        hideStart();
        bar.setText("Air Emülatör");
        bar.clearFocus();
        m.hideKb();
        web.loadDataWithBaseURL(EMU_BASE, Emu.HTML, "text/html", "utf-8", null);
    }

    boolean dark() {
        return incog || !m.light;
    }

    View build(boolean incognito, String url) {
        incog = incognito;
        box = new FrameLayout(m);
        col = new LinearLayout(m);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0, m.insT, 0, Math.max(m.insB, m.insIme));

        LinearLayout top = m.hrow();
        top.setPadding(m.dp(12), m.dp(8), m.dp(12), m.dp(8));
        LinearLayout field = m.hrow();
        fieldBg = new GradientDrawable();
        fieldBg.setCornerRadius(m.dp(14));
        field.setBackground(fieldBg);
        field.setPadding(m.dp(12), 0, m.dp(4), 0);
        searchG = new Glyph(m, "search", Color.GRAY, 0);
        field.addView(searchG, new LinearLayout.LayoutParams(m.dp(17), m.dp(17)));
        modePill = m.text("Gizli", 12, true);
        modePill.setTextColor(Color.WHITE);
        GradientDrawable pd = new GradientDrawable();
        pd.setColor(0xFF6E4BD8);
        pd.setCornerRadius(m.dp(8));
        modePill.setBackground(pd);
        modePill.setPadding(m.dp(7), m.dp(2), m.dp(7), m.dp(2));
        LinearLayout.LayoutParams mpl = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mpl.leftMargin = m.dp(8);
        field.addView(modePill, mpl);
        bar = new EditText(m);
        bar.setBackground(null);
        bar.setSingleLine(true);
        bar.setTextSize(16);
        bar.setHint("Ara veya adres yaz");
        bar.setSelectAllOnFocus(true);
        bar.setImeOptions(EditorInfo.IME_ACTION_GO | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        bar.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI);
        bar.setPadding(m.dp(8), 0, m.dp(4), 0);
        bar.setOnEditorActionListener((v, action, ev) -> {
            boolean enter = ev != null && ev.getKeyCode() == KeyEvent.KEYCODE_ENTER && ev.getAction() == KeyEvent.ACTION_DOWN;
            if (action == EditorInfo.IME_ACTION_GO || enter) {
                go(bar.getText().toString());
                return true;
            }
            return false;
        });
        field.addView(bar, new LinearLayout.LayoutParams(0, m.dp(44), 1f));
        reloadG = new Glyph(m, "reload", MainActivity.ACCENT, 0);
        FrameLayout rc = cell(reloadG, m.dp(19));
        rc.setOnClickListener(x -> {
            if (web != null && startPage.getVisibility() != View.VISIBLE) web.reload();
        });
        field.addView(rc, new LinearLayout.LayoutParams(m.dp(40), m.dp(44)));
        top.addView(field, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(top);

        progress = new View(m);
        progress.setBackgroundColor(MainActivity.ACCENT);
        progress.setPivotX(0f);
        progress.setScaleX(0f);
        progress.setAlpha(0f);
        col.addView(progress, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, m.dp(2)));

        content = new FrameLayout(m);
        web = newWeb();
        content.addView(web, new FrameLayout.LayoutParams(-1, -1));
        startPage = new ScrollView(m);
        startPage.setVerticalScrollBarEnabled(false);
        content.addView(startPage, new FrameLayout.LayoutParams(-1, -1));
        col.addView(content, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout bot = m.hrow();
        bot.setPadding(m.dp(6), m.dp(4), m.dp(6), m.dp(4));
        backG = tool(bot, "back", x -> {
            if (startPage.getVisibility() == View.VISIBLE) {
                if (web.getUrl() != null) hideStart();
            } else if (web.canGoBack()) web.goBack();
            else showStart();
        });
        fwdG = tool(bot, "fwd", x -> {
            if (startPage.getVisibility() == View.VISIBLE && web.getUrl() != null) hideStart();
            else if (web.canGoForward()) web.goForward();
        });
        homeG = tool(bot, "home", x -> showStart());
        maskG = tool(bot, "mask", x -> toggleIncog());
        dotsG = tool(bot, "dots", x -> menu());
        col.addView(bot);
        box.addView(col, new FrameLayout.LayoutParams(-1, -1));

        applyColors();
        showStart();
        if (url != null) go(url);
        return box;
    }

    FrameLayout cell(Glyph g, int size) {
        FrameLayout f = new FrameLayout(m);
        f.addView(g, new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
        f.setStateListAnimator(m.pressAnim(0.85f));
        return f;
    }

    Glyph tool(LinearLayout bot, String name, View.OnClickListener l) {
        Glyph g = new Glyph(m, name, MainActivity.ACCENT, 0);
        FrameLayout c = cell(g, m.dp(24));
        c.setOnClickListener(l);
        bot.addView(c, new LinearLayout.LayoutParams(0, m.dp(46), 1f));
        return g;
    }

    WebView newWeb() {
        WebView w = new WebView(m);
        WebSettings s = w.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(!incog);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setCacheMode(incog ? WebSettings.LOAD_NO_CACHE : WebSettings.LOAD_DEFAULT);
        if (desktop) s.setUserAgentString(DESKTOP_UA);
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(!incog);
        cm.setAcceptThirdPartyCookies(w, false);
        w.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                return external(req.getUrl());
            }

            @Override
            public void onPageStarted(WebView v, String url, Bitmap fav) {
                if (!bar.hasFocus()) bar.setText(url != null && url.startsWith(EMU_BASE) ? "Air Emülatör" : url);
                updateNav();
            }

            @Override
            public void onPageFinished(WebView v, String url) {
                updateNav();
                if (!incog && url != null && url.startsWith("http") && !url.startsWith(EMU_BASE)) addTo("web_hist", v.getTitle(), url, 150);
            }
        });
        w.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView v, int p) {
                progress.setAlpha(p >= 100 ? 0f : 1f);
                progress.setScaleX(p / 100f);
            }

            @Override
            public boolean onConsoleMessage(android.webkit.ConsoleMessage cm) {
                android.util.Log.i("AirWeb", cm.message() + " @" + cm.lineNumber());
                return true;
            }

            @Override
            public boolean onShowFileChooser(WebView v, android.webkit.ValueCallback<Uri[]> cb, FileChooserParams params) {
                if (fileCb != null) fileCb.onReceiveValue(null);
                fileCb = cb;
                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                i.addCategory(Intent.CATEGORY_OPENABLE);
                i.setType("*/*");
                if (params != null && params.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE)
                    i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                try {
                    m.startActivityForResult(i, REQ_FILE);
                    return true;
                } catch (Exception e) {
                    fileCb = null;
                    m.toast("Dosya seçici açılamadı");
                    return false;
                }
            }

            @Override
            public void onShowCustomView(View view, CustomViewCallback cb) {
                if (customView != null) {
                    cb.onCustomViewHidden();
                    return;
                }
                customView = view;
                customCb = cb;
                view.setBackgroundColor(Color.BLACK);
                m.root.addView(view, new FrameLayout.LayoutParams(-1, -1));
                if (android.os.Build.VERSION.SDK_INT >= 30 && m.getWindow().getInsetsController() != null) {
                    m.getWindow().getInsetsController().setSystemBarsBehavior(android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                    m.getWindow().getInsetsController().hide(android.view.WindowInsets.Type.systemBars());
                }
                m.setRequestedOrientation(isEmu() ? android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        : android.content.pm.ActivityInfo.SCREEN_ORIENTATION_FULL_USER);
            }

            @Override
            public void onHideCustomView() {
                hideCustom();
            }
        });
        w.setDownloadListener((url, ua, cd, mime, len) -> {
            try {
                String fn = URLUtil.guessFileName(url, cd, mime);
                DownloadManager.Request rq = new DownloadManager.Request(Uri.parse(url));
                rq.setMimeType(mime);
                rq.setTitle(fn);
                rq.addRequestHeader("User-Agent", ua);
                String ck = CookieManager.getInstance().getCookie(url);
                if (ck != null) rq.addRequestHeader("cookie", ck);
                rq.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                rq.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fn);
                ((DownloadManager) m.getSystemService(Context.DOWNLOAD_SERVICE)).enqueue(rq);
                m.toast("İndiriliyor: " + fn);
            } catch (Exception e) {
                m.toast("İndirilemedi");
            }
        });
        w.setBackgroundColor(incog ? 0xFF17122B : Color.WHITE);
        return w;
    }

    boolean external(Uri u) {
        String sc = u.getScheme();
        if (sc == null) return false;
        sc = sc.toLowerCase();
        if (sc.equals("http") || sc.equals("https") || sc.equals("about") || sc.equals("data")
                || sc.equals("blob") || sc.equals("javascript") || sc.equals("file")) return false;
        try {
            Intent i;
            if (sc.equals("intent")) {
                i = Intent.parseUri(u.toString(), Intent.URI_INTENT_SCHEME);
                if (i.resolveActivity(m.getPackageManager()) == null) {
                    String fb = i.getStringExtra("browser_fallback_url");
                    if (fb != null) web.loadUrl(fb);
                    return true;
                }
            } else {
                i = new Intent(Intent.ACTION_VIEW, u);
            }
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            m.startActivity(i);
        } catch (Exception e) {
            m.toast("Bu bağlantıyı açacak uygulama yok");
        }
        return true;
    }

    int engine() {
        return Math.max(0, Math.min(ENG_N.length - 1, m.sp.getInt("web_engine", 0)));
    }

    void go(String q) {
        q = q == null ? "" : q.trim();
        if (q.isEmpty()) return;
        String url;
        if (q.matches("^[a-zA-Z][a-zA-Z0-9+.-]*://.*")) url = q;
        else if (!q.contains(" ") && q.contains(".") && !q.endsWith(".")) url = "https://" + q;
        else {
            try {
                url = ENG_U[engine()] + URLEncoder.encode(q, "UTF-8");
            } catch (Exception e) {
                url = ENG_U[engine()] + q;
            }
        }
        hideStart();
        bar.setText(url);
        bar.clearFocus();
        m.hideKb();
        web.loadUrl(url);
    }

    void showStart() {
        bar.setText("");
        buildStart();
        startPage.setVisibility(View.VISIBLE);
        startPage.scrollTo(0, 0);
        progress.setAlpha(0f);
        updateNav();
    }

    void hideStart() {
        startPage.setVisibility(View.GONE);
        if (web.getUrl() != null) bar.setText(web.getUrl());
        updateNav();
    }

    void updateNav() {
        if (web == null || backG == null) return;
        boolean onStart = startPage.getVisibility() == View.VISIBLE;
        backG.setAlpha(!onStart || web.getUrl() != null ? 1f : 0.3f);
        fwdG.setAlpha(onStart ? (web.getUrl() != null ? 1f : 0.3f) : (web.canGoForward() ? 1f : 0.3f));
    }

    void applyColors() {
        boolean d = dark();
        int bg = incog ? 0xFF17122B : m.light ? 0xFFF7F7FA : 0xFF0D1018;
        col.setBackgroundColor(bg);
        fieldBg.setColor(incog ? 0x33FFFFFF : m.light ? 0x14000000 : 0x26FFFFFF);
        bar.setTextColor(d ? Color.WHITE : Color.BLACK);
        bar.setHintTextColor(d ? 0x80FFFFFF : 0x80000000);
        modePill.setVisibility(incog ? View.VISIBLE : View.GONE);
        int tc = incog ? 0xFFC9B8FF : MainActivity.ACCENT;
        searchG.color = d ? 0x99FFFFFF : 0x80000000;
        for (Glyph g : new Glyph[]{reloadG, backG, fwdG, homeG, maskG, dotsG}) {
            g.color = tc;
            g.invalidate();
        }
        searchG.invalidate();
        m.setLightBars(!d);
    }

    void buildStart() {
        boolean d = dark();
        int fg = d ? Color.WHITE : Color.BLACK, fg2 = d ? 0x99FFFFFF : 0x8C000000;
        int card = incog ? 0x1AFFFFFF : m.light ? 0xFFFFFFFF : 0x1FFFFFFF;
        startPage.removeAllViews();
        startPage.setBackgroundColor(incog ? 0xFF17122B : m.light ? 0xFFF7F7FA : 0xFF0D1018);
        LinearLayout c = new LinearLayout(m);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(m.dp(22), m.dp(26), m.dp(22), m.dp(30));

        if (incog) {
            Glyph g = new Glyph(m, "mask", 0xFFC9B8FF, 0);
            c.addView(g, new LinearLayout.LayoutParams(m.dp(54), m.dp(54)));
        }
        TextView t = m.text(incog ? "Gizli Mod" : "Air Web", 34, true);
        t.setTextColor(fg);
        c.addView(t);
        TextView s = m.text(incog
                ? "Bu modda gezdiğin sayfalar geçmişe yazılmaz, çerez ve site verisi kaydedilmez. Normal moda dönünce bu sekme tamamen silinir."
                : "Arama motoru", 14, false);
        s.setTextColor(fg2);
        s.setPadding(0, m.dp(6), 0, m.dp(8));
        c.addView(s);
        if (!incog) {
            android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(m);
            hs.setHorizontalScrollBarEnabled(false);
            hs.addView(m.seg(ENG_N, engine(), k -> {
                m.sp.edit().putInt("web_engine", k).apply();
                m.toast("Arama motoru: " + ENG_N[k]);
            }));
            LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(-1, -2);
            hl.bottomMargin = m.dp(10);
            c.addView(hs, hl);
        }

        if (!incog) {
            LinearLayout emu = m.hrow();
            emu.setPadding(m.dp(16), m.dp(14), m.dp(16), m.dp(14));
            GradientDrawable eg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF0A84FF, 0xFF5E5CE6});
            eg.setCornerRadius(m.dp(20));
            emu.setBackground(eg);
            Glyph pg = new Glyph(m, "pad", Color.WHITE, 0);
            emu.addView(pg, new LinearLayout.LayoutParams(m.dp(34), m.dp(34)));
            LinearLayout et = new LinearLayout(m);
            et.setOrientation(LinearLayout.VERTICAL);
            et.setPadding(m.dp(14), 0, 0, 0);
            TextView e1 = m.text("Air Emülatör", 17, true);
            e1.setTextColor(Color.WHITE);
            et.addView(e1);
            TextView e2 = m.text("NES, SNES, GBA, N64, DS, PS1 oyunlarını burada oyna", 12.5f, false);
            e2.setTextColor(0xD9FFFFFF);
            et.addView(e2);
            emu.addView(et, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            TextView ar = m.text("›", 26, false);
            ar.setTextColor(Color.WHITE);
            emu.addView(ar);
            emu.setStateListAnimator(m.pressAnim(0.96f));
            emu.setOnClickListener(x -> openEmu());
            LinearLayout.LayoutParams el = new LinearLayout.LayoutParams(-1, LinearLayout.LayoutParams.WRAP_CONTENT);
            el.topMargin = m.dp(8);
            c.addView(emu, el);
        }

        label(c, "Favoriler", fg);
        LinearLayout row = null;
        for (int i = 0; i < FAVS.length; i++) {
            if (i % 4 == 0) {
                row = m.hrow();
                row.setPadding(0, m.dp(6), 0, m.dp(6));
                c.addView(row);
            }
            final String[] f = FAVS[i];
            LinearLayout tile = new LinearLayout(m);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER_HORIZONTAL);
            TextView ic = m.text(f[0].substring(0, 1), 24, true);
            ic.setTextColor(Color.WHITE);
            ic.setGravity(Gravity.CENTER);
            GradientDrawable gd = new GradientDrawable();
            gd.setColor(Color.parseColor(f[2]));
            gd.setCornerRadius(m.dp(16));
            ic.setBackground(gd);
            tile.addView(ic, new LinearLayout.LayoutParams(m.dp(58), m.dp(58)));
            TextView nm = m.text(f[0], 12, false);
            nm.setTextColor(fg);
            nm.setSingleLine(true);
            nm.setPadding(0, m.dp(6), 0, 0);
            tile.addView(nm);
            tile.setStateListAnimator(m.pressAnim(0.9f));
            tile.setOnClickListener(x -> go(f[1]));
            row.addView(tile, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        }

        if (!incog) {
            JSONArray bm = list("web_bm");
            if (bm.length() > 0) {
                label(c, "Yer imleri", fg);
                links(c, bm, 6, fg, fg2, card);
            }
            JSONArray h = list("web_hist");
            if (h.length() > 0) {
                label(c, "Son ziyaretler", fg);
                links(c, h, 5, fg, fg2, card);
            }
        }
        startPage.addView(c);
    }

    void label(LinearLayout c, String s, int fg) {
        TextView t = m.text(s, 20, true);
        t.setTextColor(fg);
        t.setPadding(0, m.dp(18), 0, m.dp(8));
        c.addView(t);
    }

    void links(LinearLayout c, JSONArray arr, int max, int fg, int fg2, int card) {
        LinearLayout g = new LinearLayout(m);
        g.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(card);
        gd.setCornerRadius(m.dp(16));
        g.setBackground(gd);
        for (int i = 0; i < Math.min(max, arr.length()); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            final String u = o.optString("u");
            LinearLayout r = new LinearLayout(m);
            r.setOrientation(LinearLayout.VERTICAL);
            r.setPadding(m.dp(16), m.dp(11), m.dp(16), m.dp(11));
            TextView a = m.text(TextUtils.isEmpty(o.optString("t")) ? u : o.optString("t"), 15, false);
            a.setTextColor(fg);
            a.setSingleLine(true);
            a.setEllipsize(TextUtils.TruncateAt.END);
            TextView b = m.text(host(u), 12, false);
            b.setTextColor(fg2);
            b.setSingleLine(true);
            r.addView(a);
            r.addView(b);
            r.setOnClickListener(x -> go(u));
            g.addView(r);
        }
        c.addView(g);
    }

    static String host(String u) {
        try {
            String h = Uri.parse(u).getHost();
            return h == null ? u : h.replaceFirst("^www\\.", "");
        } catch (Exception e) {
            return u;
        }
    }

    JSONArray list(String key) {
        try {
            return new JSONArray(m.sp.getString(key, "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    void addTo(String key, String title, String url, int cap) {
        JSONArray old = list(key), n = new JSONArray();
        try {
            JSONObject o = new JSONObject();
            o.put("t", title == null ? "" : title);
            o.put("u", url);
            n.put(o);
            for (int i = 0; i < old.length() && n.length() < cap; i++) {
                JSONObject x = old.optJSONObject(i);
                if (x != null && !url.equals(x.optString("u"))) n.put(x);
            }
        } catch (Exception ignored) { }
        m.sp.edit().putString(key, n.toString()).apply();
    }

    void toggleIncog() {
        incog = !incog;
        if (web != null) {
            content.removeView(web);
            web.stopLoading();
            web.clearCache(true);
            web.clearHistory();
            web.clearFormData();
            web.destroy();
        }
        web = newWeb();
        content.addView(web, 0, new FrameLayout.LayoutParams(-1, -1));
        applyColors();
        showStart();
        m.toast(incog ? "Gizli mod açık · geçmiş ve çerezler kaydedilmez" : "Normal moda dönüldü, gizli sekme silindi");
    }

    void menu() {
        final boolean onPage = startPage.getVisibility() != View.VISIBLE && web.getUrl() != null;
        String[] items = {
                incog ? "Normal moda dön" : "Gizli sekme aç",
                "Yer imlerine ekle",
                "Yer imleri",
                "Geçmiş",
                "Arama motoru: " + ENG_N[engine()],
                "Kapat"};
        new AlertDialog.Builder(m, dialogTheme())
                .setItems(items, (dlg, which) -> {
                    switch (which) {
                        case 0: toggleIncog(); break;
                        case 1:
                            if (!onPage) { m.toast("Önce bir sayfa aç"); break; }
                            if (incog) { m.toast("Gizli modda yer imi kaydedilmez"); break; }
                            addTo("web_bm", web.getTitle(), web.getUrl(), 100);
                            m.toast("Yer imlerine eklendi");
                            break;
                        case 2: pick("web_bm", "Yer imleri"); break;
                        case 3: pick("web_hist", "Geçmiş"); break;
                        case 4: engines(); break;
                        case 5: m.closeInternal(); break;
                    }
                }).show();
    }

    int dialogTheme() {
        return dark() ? android.R.style.Theme_DeviceDefault_Dialog_Alert : android.R.style.Theme_DeviceDefault_Light_Dialog_Alert;
    }

    void pick(String key, String title) {
        final JSONArray arr = list(key);
        if (arr.length() == 0) {
            m.toast(title + " boş");
            return;
        }
        String[] names = new String[arr.length()];
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            String t = o == null ? "" : o.optString("t");
            names[i] = (TextUtils.isEmpty(t) ? host(o == null ? "" : o.optString("u")) : t);
        }
        new AlertDialog.Builder(m, dialogTheme()).setTitle(title)
                .setItems(names, (dlg, which) -> {
                    JSONObject o = arr.optJSONObject(which);
                    if (o != null) go(o.optString("u"));
                }).setNegativeButton("Kapat", null).show();
    }

    void engines() {
        new AlertDialog.Builder(m, dialogTheme()).setTitle("Arama motoru")
                .setSingleChoiceItems(ENG_N, engine(), (dlg, which) -> {
                    m.sp.edit().putInt("web_engine", which).apply();
                    dlg.dismiss();
                    if (startPage.getVisibility() == View.VISIBLE) buildStart();
                    m.toast("Arama motoru: " + ENG_N[which]);
                }).show();
    }

    /** true: geri işlendi; false: tarayıcı kapanmalı */
    boolean back() {
        if (startPage.getVisibility() == View.VISIBLE) return false;
        if (web.canGoBack()) web.goBack();
        else showStart();
        return true;
    }

    void destroy() {
        hideCustom();
        if (web != null) {
            web.stopLoading();
            if (incog) {
                web.clearCache(true);
                web.clearHistory();
            }
            web.destroy();
            web = null;
        }
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().flush();
    }
}
