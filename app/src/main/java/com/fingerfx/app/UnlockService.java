package com.fingerfx.app;

import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

/** خدمة تبقى شغالة بالخلفية وتستقبل حدث فتح القفل */
public class UnlockService extends AccessibilityService {
    private WindowManager wm;
    private EffectView view;
    private boolean registered;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private long lastPlay;
    private final CredentialDetector credentials = new CredentialDetector();
    private static boolean crashLogger;

    // Backup detector: after the screen turns on, watch for the lock screen to go away,
    // in case USER_PRESENT arrives late or not at all.
    private final Runnable poll = new Runnable() {
        @Override public void run() {
            KeyguardManager km = getSystemService(KeyguardManager.class);
            if (!km.isKeyguardLocked()) { unlocked(); return; }
            if (new Prefs(UnlockService.this).fingerprintOnly()) credentials.scan(UnlockService.this);
            if (getSystemService(PowerManager.class).isInteractive()) handler.postDelayed(this, 150);
        }
    };

    private void unlocked() {
        handler.removeCallbacks(poll);
        long now = SystemClock.elapsedRealtime();
        if (lastPlay != 0 && now - lastPlay < 2500) return;   // both detectors fired
        lastPlay = now;
        Prefs p = new Prefs(this);
        p.unlockSeen();
        boolean typed = credentials.seen, readable = credentials.readable;
        if (p.fingerprintOnly()) p.report(credentials.report());
        credentials.reset();
        if (p.fingerprintOnly()) {
            if (typed) { p.log("Skipped: PIN/pattern screen was shown"); return; }
            play();
            if (!readable) p.log("Played, but the lock screen could not be read");
        } else play();
    }

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            String action = i.getAction();
            if (Intent.ACTION_USER_PRESENT.equals(action)) unlocked();
            else if (Intent.ACTION_SCREEN_ON.equals(action)) {
                handler.removeCallbacks(poll);
                if (getSystemService(KeyguardManager.class).isKeyguardLocked()) handler.post(poll);
            } else if (Intent.ACTION_SCREEN_OFF.equals(action)) {
                handler.removeCallbacks(poll);
                lastPlay = 0;
                credentials.reset();
                remove();
            }
        }
    };

    @Override protected void onServiceConnected() {
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        logCrashes();
        KeepAliveService.start(this);
        if (registered) return;
        IntentFilter f = new IntentFilter(Intent.ACTION_USER_PRESENT);
        f.addAction(Intent.ACTION_SCREEN_OFF);
        f.addAction(Intent.ACTION_SCREEN_ON);
        // بث من النظام فقط
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, f, Context.RECEIVER_EXPORTED);
        else registerReceiver(receiver, f);
        registered = true;
    }

    /** Records why the service process died, so it shows up in the app's settings page. */
    private void logCrashes() {
        if (crashLogger) return;
        crashLogger = true;
        final Context app = getApplicationContext();
        final Thread.UncaughtExceptionHandler next = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            new Prefs(app).crash(error.toString());
            if (next != null) next.uncaughtException(thread, error);
        });
    }

    private void play() {
        Prefs p = new Prefs(this);
        if (!p.enabled()) return;
        remove();
        view = new EffectView(this, p, p.pickEffect(), this::remove);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                        | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                PixelFormat.TRANSLUCENT);
        lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        if (Build.VERSION.SDK_INT >= 30) lp.setFitInsetsTypes(0);
        try {
            wm.addView(view, lp);
            p.vibrate(this);
            p.log("OK");
        } catch (RuntimeException e) {
            p.log("Overlay failed: " + e.getMessage());
            view = null;
        }
    }

    private void remove() {
        if (view == null) return;
        EffectView old = view;
        view = null;
        try { wm.removeView(old); } catch (RuntimeException ignored) { }
    }

    @Override public void onDestroy() {
        handler.removeCallbacks(poll);
        stopService(new Intent(this, KeepAliveService.class));
        remove();
        if (registered) unregisterReceiver(receiver);
        registered = false;
        super.onDestroy();
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e.getEventType() == AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED && e.isPassword()
                && "com.android.systemui".contentEquals(String.valueOf(e.getPackageName()))
                && getSystemService(KeyguardManager.class).isKeyguardLocked()
                && new Prefs(this).fingerprintOnly()) credentials.typed();
    }
    @Override public void onInterrupt() { }
}
