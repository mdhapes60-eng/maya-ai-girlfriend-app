package com.nayem.mayaai;
import android.accessibilityservice.AccessibilityService;
import android.os.Build;
import android.view.accessibility.*;
public class MayaAccessibilityService extends AccessibilityService {
    public static MayaAccessibilityService instance;
    @Override public void onServiceConnected() { instance = this; }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
    @Override public void onInterrupt() {}
    public void runGlobal(int code) { if (code == 9 && Build.VERSION.SDK_INT < 28) return; performGlobalAction(code); }
    public String readScreen() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return "No screen text";
        StringBuilder sb = new StringBuilder(); collect(root, sb); return sb.toString();
    }
    private void collect(AccessibilityNodeInfo n, StringBuilder sb) {
        if (n == null || sb.length() > 1500) return;
        if (n.getText() != null) sb.append(n.getText()).append(" | ");
        for (int i = 0; i < n.getChildCount(); i++) collect(n.getChild(i), sb);
    }
}