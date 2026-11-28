package com.fingerfx.app;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import java.util.ArrayDeque;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * Android does not tell apps how the phone was unlocked. This looks for a visible
 * PIN / pattern / password screen while locked: known view ids, password fields,
 * or a pad of single-digit keys. Key labels are only compared in memory. The report
 * holds view ids and counts, never screen text.
 */
class CredentialDetector {
    private static final Pattern IDS = Pattern.compile(
            ".*:id/.*(pin_?view|pin_?entry|pin_?pad|password_?(entry|view|edit)|pattern_?view|lockpattern"
            + "|keyguard_(sec_)?(pin|password|pattern)|num_?pad|key_enter).*", Pattern.CASE_INSENSITIVE);

    boolean seen, readable;

    private final TreeSet<String> ids = new TreeSet<>();
    private int scans, maxDigits, nodes;
    private String reason = "none";

    void reset() {
        seen = false; readable = false;
        ids.clear(); scans = 0; maxDigits = 0; nodes = 0; reason = "none";
    }

    private void found(String why) { seen = true; reason = why; }

    /** A password field on the lock screen reported typing. */
    void typed() { found("text typed in password field"); }

    String report() {
        StringBuilder s = new StringBuilder("detected: " + reason + "\nscans: " + scans + ", readable: " + readable
                + ", max views: " + nodes + ", max digit keys: " + maxDigits + "\nids:");
        for (String id : ids) s.append("\n").append(id);
        return s.toString();
    }

    /** "5" or "5 JKL" gives 5; clocks, dates and ordinary text give -1. */
    private static int keyDigit(CharSequence label) {
        if (label == null || label.length() == 0 || label.length() > 8) return -1;
        if (!Character.isDigit(label.charAt(0))) return -1;
        for (int i = 1; i < label.length(); i++) {
            char ch = label.charAt(i);
            if (Character.isDigit(ch) || ch == ':' || ch == '%' || ch == '/' || ch == '.') return -1;
        }
        return Character.digit(label.charAt(0), 10);
    }

    void scan(AccessibilityService service) {
        if (seen) return;
        scans++;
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
        int digits = 0, count;   // digits: bit mask of distinct digit keys
        for (count = 0; !queue.isEmpty() && count < 900; count++) {
            AccessibilityNodeInfo node = queue.poll();
            if (node.isVisibleToUser()) {
                String id = node.getViewIdResourceName();
                if (id != null && ids.size() < 150) ids.add(id.substring(id.indexOf('/') + 1));
                if (node.isPassword()) found("password field");
                else if (id != null && IDS.matcher(id).matches()) found("id " + id.substring(id.indexOf('/') + 1));
                int digit = keyDigit(node.getContentDescription());
                if (digit < 0) digit = keyDigit(node.getText());
                if (digit >= 0) digits |= 1 << digit;
            }
            for (int i = 0; i < node.getChildCount(); i++) {
                AccessibilityNodeInfo child = node.getChild(i);
                if (child != null) queue.add(child);
            }
        }
        nodes = Math.max(nodes, count);
        maxDigits = Math.max(maxDigits, Integer.bitCount(digits));
        if (!seen && Integer.bitCount(digits) >= 8) found("digit pad");
    }
}
