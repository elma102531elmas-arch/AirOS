package com.straypex.airos;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

/** Air OS bildirim merkezi ve müzik kontrolü için bildirim erişimi. */
public class AirNotifService extends NotificationListenerService {

    static volatile AirNotifService inst;
    static volatile Runnable onChange;
    static final Handler H = new Handler(Looper.getMainLooper());

    @Override
    public void onListenerConnected() {
        inst = this;
        fire();
    }

    @Override
    public void onListenerDisconnected() {
        inst = null;
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        fire();
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        fire();
    }

    static void fire() {
        Runnable r = onChange;
        if (r != null) {
            H.removeCallbacks(r);
            H.postDelayed(r, 120);
        }
    }

    static boolean enabled(Context c) {
        String s = Settings.Secure.getString(c.getContentResolver(), "enabled_notification_listeners");
        return s != null && s.contains(c.getPackageName());
    }
}
