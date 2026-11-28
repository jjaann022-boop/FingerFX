package com.fingerfx.app;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.util.ArrayDeque;
import java.util.regex.Pattern;

/**
 * Android does not tell apps how the phone was unlocked. This looks for a visible
 * PIN / pattern / password screen while locked. It checks only view ids and the
 * "is password field" flag; no text is read, stored or sent.
 */
class CredentialDetector {
    private static final Pattern IDS = Pattern.compile(
            ".*:id/.*(pin_?view|pin_?entry|pin_?pad|password_?(entry|view|edit)|pattern_?view|lockpattern"
            + "|keyguard_(sec_)?(pin|password|pattern)|num_?pad|key_enter).*", Pattern.CASE_INSENSITIVE);

    boolean seen, readable;

    void reset() { seen = false; readable = false; }

    void scan(AccessibilityService service) {
        if (seen) return;
        try {
            for (AccessibilityWindowInfo window : service.getWindows()) check(window.getRoot());
            if (!seen) check(service.getRootInActiveWindow());
        } catch (RuntimeException ignored) { }   // windows can vanish while being read
    }

    private void check(AccessibilityNodeInfo root) {
        if (seen || root == null || root.getPackageName() == null) return;
        String owner = root.getPackageName().toString();
        // only the system lock screen, never other apps
        if (!owner.equals("com.android.systemui") && !owner.contains("keyguard")) return;
        readable = true;
        ArrayDeque<AccessibilityNodeInfo> queue = new ArrayDeque<>();
        queue.add(root);
        for (int count = 0; !queue.isEmpty() && count < 700; count++) {
            AccessibilityNodeInfo node = queue.poll();
            if (node.isVisibleToUser()) {
                String id = node.getViewIdResourceName();
                if (node.isPassword() || (id != null && IDS.matcher(id).matches())) {
                    seen = true;
                    return;
                }
            }
            for (int i = 0; i < node.getChildCount(); i++) {
                AccessibilityNodeInfo child = node.getChild(i);
                if (child != null) queue.add(child);
            }
        }
    }
}
