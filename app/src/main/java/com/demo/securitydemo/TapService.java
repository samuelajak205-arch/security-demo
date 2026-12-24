package com.demo.securitydemo;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.view.accessibility.AccessibilityEvent;

public class TapService extends AccessibilityService {
    public static TapService instance;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
    }

    public static void tap(float x, float y) {
        if (instance == null) return;
        Path p = new Path();
        p.moveTo(x, y);
        GestureDescription.StrokeDescription stroke =
                new GestureDescription.StrokeDescription(p, 0, 50);
        GestureDescription gd = new GestureDescription.Builder()
                .addStroke(stroke).build();
        instance.dispatchGesture(gd, null, null);
    }

    public static void swipe(float x1, float y1, float x2, float y2) {
        if (instance == null) return;
        Path p = new Path();
        p.moveTo(x1, y1);
        p.lineTo(x2, y2);
        GestureDescription.StrokeDescription stroke =
                new GestureDescription.StrokeDescription(p, 0, 300);
        GestureDescription gd = new GestureDescription.Builder()
                .addStroke(stroke).build();
        instance.dispatchGesture(gd, null, null);
    }

    public static void global(int action) {
        if (instance != null) instance.performGlobalAction(action);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {}

    @Override
    public void onInterrupt() {}
}
