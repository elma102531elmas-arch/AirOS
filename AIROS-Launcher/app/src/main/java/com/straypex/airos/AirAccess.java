package com.straypex.airos;

import android.accessibilityservice.AccessibilityService;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Configuration;
import android.view.accessibility.AccessibilityEvent;

/** Air OS'un telefon genelindeki parçaları: Air çubukları, oyun algılama, kilit ve ekran görüntüsü. */
public class AirAccess extends AccessibilityService {

    static volatile AirAccess inst;
    AirBars bars;

    final BroadcastReceiver scr = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            if (bars == null || i.getAction() == null) return;
            switch (i.getAction()) {
                case Intent.ACTION_SCREEN_OFF:
                    bars.setLocked(true);
                    break;
                case Intent.ACTION_USER_PRESENT:
                    bars.setLocked(false);
                    break;
                default:
                    bars.refreshLock();
            }
        }
    };

    @Override
    protected void onServiceConnected() {
        inst = this;
        android.util.Log.i("AirBars", "service connected");
        AirCrash.install(this);
        bars = new AirBars(this);
        bars.start();
        bars.refreshLock();
        try {
            bars.scan(getWindows());
        } catch (Exception ignored) { }
        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_SCREEN_OFF);
        f.addAction(Intent.ACTION_SCREEN_ON);
        f.addAction(Intent.ACTION_USER_PRESENT);
        try {
            registerReceiver(scr, f);
        } catch (Exception ignored) { }
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) return;
        if (bars != null && (event.getEventType() == AccessibilityEvent.TYPE_WINDOWS_CHANGED
                || event.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED)) {
            try {
                bars.scan(getWindows());
            } catch (Exception ignored) { }
        }
        if (event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        if (bars != null && bars.locked) bars.refreshLock();
        CharSequence p = event.getPackageName();
        if (p != null) GameBoost.onWindow(this, p.toString());
    }

    @Override
    public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        if (bars != null) bars.onConfig();
    }

    @Override
    public void onInterrupt() { }

    @Override
    public boolean onUnbind(Intent intent) {
        inst = null;
        try { unregisterReceiver(scr); } catch (Exception ignored) { }
        if (bars != null) bars.stop();
        bars = null;
        return super.onUnbind(intent);
    }

    /** Ayarlar değişince çubukları yeniden kur. */
    static void refreshBars() {
        AirAccess a = inst;
        if (a != null && a.bars != null) a.bars.update();
    }

    static boolean act(int action) {
        AirAccess a = inst;
        return a != null && a.performGlobalAction(action);
    }
}
