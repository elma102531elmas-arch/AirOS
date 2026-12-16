package com.straypex.airos;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.view.accessibility.AccessibilityEvent;

/** Bölünmüş ekran ve ekran kilidi için erişilebilirlik servisi. */
public class AirAccess extends AccessibilityService {

    static volatile AirAccess inst;

    @Override
    protected void onServiceConnected() {
        inst = this;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) { }

    @Override
    public void onInterrupt() { }

    @Override
    public boolean onUnbind(Intent intent) {
        inst = null;
        return super.onUnbind(intent);
    }

    static boolean act(int action) {
        AirAccess a = inst;
        return a != null && a.performGlobalAction(action);
    }
}
