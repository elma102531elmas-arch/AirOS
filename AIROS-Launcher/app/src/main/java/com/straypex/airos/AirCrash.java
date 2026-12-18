package com.straypex.airos;

import android.content.Context;
import android.util.Log;

/** Air OS bir hatayla kapanırsa hatayı saklar; sonraki açılışta gösterilir. */
final class AirCrash implements Thread.UncaughtExceptionHandler {

    final Context c;
    final Thread.UncaughtExceptionHandler prev;

    private AirCrash(Context c, Thread.UncaughtExceptionHandler prev) {
        this.c = c.getApplicationContext();
        this.prev = prev;
    }

    static void install(Context c) {
        Thread.UncaughtExceptionHandler h = Thread.getDefaultUncaughtExceptionHandler();
        if (h instanceof AirCrash) return;
        Thread.setDefaultUncaughtExceptionHandler(new AirCrash(c, h));
    }

    @Override
    public void uncaughtException(Thread t, Throwable e) {
        try {
            String s = "Air OS " + BuildConfigLite.version(c) + "\n" + Log.getStackTraceString(e);
            c.getSharedPreferences("airos", Context.MODE_PRIVATE).edit().putString("crash", s).commit();
        } catch (Throwable ignored) { }
        if (prev != null) prev.uncaughtException(t, e);
    }

    static final class BuildConfigLite {
        static String version(Context c) {
            try {
                return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
            } catch (Exception e) {
                return "?";
            }
        }
    }
}
