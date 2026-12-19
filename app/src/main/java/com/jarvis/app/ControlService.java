package com.jarvis.app;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Toast;

import java.util.List;

public class ControlService extends AccessibilityService {

    static ControlService inst;
    final Handler h = new Handler(Looper.getMainLooper());

    @Override
    protected void onServiceConnected() {
        inst = this;
        Toast.makeText(this, "Jarvis control ON", Toast.LENGTH_SHORT).show();
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
    @Override public void onInterrupt() {}

    @Override
    public boolean onUnbind(Intent i) {
        inst = null;
        return super.onUnbind(i);
    }

    // ---------- Click ----------
    void clickWithRetry(String text, int tries) {
        if (clickText(text)) return;
        if (tries > 0) {
            h.postDelayed(() -> clickWithRetry(text, tries - 1), 1000);
        } else {
            Toast.makeText(this, "Nahi mila: " + text, Toast.LENGTH_SHORT).show();
        }
    }

    boolean clickText(String text) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;
        List<AccessibilityNodeInfo> list = root.findAccessibilityNodeInfosByText(text);
        for (AccessibilityNodeInfo n : list) {
            if (clickNode(n)) return true;
        }
        return false;
    }

    boolean clickNode(AccessibilityNodeInfo n) {
        AccessibilityNodeInfo x = n;
        while (x != null && !x.isClickable()) x = x.getParent();
        if (x != null && x.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true;
        Rect r = new Rect();
        n.getBoundsInScreen(r);
        if (r.width() > 0 && r.height() > 0) {
            tap(r.centerX(), r.centerY());
            return true;
        }
        return false;
    }

    void tap(float x, float y) {
        Path p = new Path();
        p.moveTo(x, y);
        dispatchGesture(new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(p, 0, 60)).build(), null, null);
    }

    // ---------- Switch (Bluetooth / WiFi) ----------
    void toggleSwitch(boolean on, int tries) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        AccessibilityNodeInfo sw = root == null ? null : findSwitch(root);
        if (sw == null) {
            if (tries > 0) h.postDelayed(() -> toggleSwitch(on, tries - 1), 1000);
            else Toast.makeText(this, "Switch nahi mila", Toast.LENGTH_SHORT).show();
            return;
        }
        if (sw.isChecked() != on) {
            clickNode(sw);
        } else {
            Toast.makeText(this, "Pehle se " + (on ? "ON" : "OFF") + " hai", Toast.LENGTH_SHORT).show();
        }
    }

    AccessibilityNodeInfo findSwitch(AccessibilityNodeInfo n) {
        if (n == null) return null;
        CharSequence cn = n.getClassName();
        if (cn != null && cn.toString().contains("Switch") && n.isCheckable()) return n;
        for (int i = 0; i < n.getChildCount(); i++) {
            AccessibilityNodeInfo r = findSwitch(n.getChild(i));
            if (r != null) return r;
        }
        return null;
    }

    // ---------- Type ----------
    AccessibilityNodeInfo findEditable(AccessibilityNodeInfo n) {
        if (n == null) return null;
        if (n.isEditable()) return n;
        for (int i = 0; i < n.getChildCount(); i++) {
            AccessibilityNodeInfo r = findEditable(n.getChild(i));
            if (r != null) return r;
        }
        return null;
    }

    boolean typeText(String s) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;
        AccessibilityNodeInfo f = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (f == null || !f.isEditable()) f = findEditable(root);
        if (f == null) return false;
        f.performAction(AccessibilityNodeInfo.ACTION_FOCUS);
        Bundle b = new Bundle();
        b.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, s);
        return f.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, b);
    }

    void pressEnter() {
        if (Build.VERSION.SDK_INT < 30) {
            Toast.makeText(this, "Enter ke liye Android 11+ chahiye", Toast.LENGTH_SHORT).show();
            return;
        }
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;
        AccessibilityNodeInfo f = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (f == null) f = findEditable(root);
        if (f != null) {
            f.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.getId());
        }
    }

    // ---------- Scroll / Swipe ----------
    void swipe(float x1, float y1, float x2, float y2) {
        Path p = new Path();
        p.moveTo(x1, y1);
        p.lineTo(x2, y2);
        dispatchGesture(new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(p, 0, 300)).build(), null, null);
    }

    void scroll(boolean down) {
        DisplayMetrics d = getResources().getDisplayMetrics();
        float w = d.widthPixels, hh = d.heightPixels;
        if (down) swipe(w / 2, hh * 0.75f, w / 2, hh * 0.25f);
        else swipe(w / 2, hh * 0.25f, w / 2, hh * 0.75f);
    }

    void swipeSide(boolean left) {
        DisplayMetrics d = getResources().getDisplayMetrics();
        float w = d.widthPixels, hh = d.heightPixels;
        if (left) swipe(w * 0.8f, hh / 2, w * 0.2f, hh / 2);
        else swipe(w * 0.2f, hh / 2, w * 0.8f, hh / 2);
    }
}
