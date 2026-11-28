package com.fingerfx.app;

import android.content.Context;
import android.os.VibrationEffect;
import android.os.Vibrator;
import java.util.Random;

/** "fx" holds the applied settings, "draft" holds what is being edited in the app. */
class Prefs {
    final Store s;
    private final Context context;

    Prefs(Context c) { this(c, "fx"); }
    Prefs(Context c, String name) {
        context = c;
        s = new Store(c, name);
    }

    private Store diag() { return new Store(context, "diag"); }

    boolean enabled()  { return s.getBoolean("enabled", true); }
    boolean random()   { return s.getBoolean("random", false); }
    boolean left()     { return s.getBoolean("left", false); }
    boolean fingerprintOnly() { return s.getBoolean("fponly", false); }
    boolean haptic()   { return s.getBoolean("haptic", false); }
    int effect()       { return Math.max(0, Math.min(s.getInt("effect", 0), Effects.NAMES.length - 1)); }
    int color()        { return s.getInt("color", 0); }
    int position()     { return s.getInt("pos", 38); }       // % from the top
    int size()         { return s.getInt("size", 100); }     // %
    int duration()     { return s.getInt("dur", 1300); }     // ms

    void put(String k, boolean v) { s.put(k, v); }
    void put(String k, int v)     { s.put(k, v); }

    /** Replace every value here with the values from another store. */
    void copyFrom(Prefs other) { s.copyFrom(other.s); }

    boolean sameAs(Prefs o) {
        return fingerprintOnly() == o.fingerprintOnly() && enabled() == o.enabled() && random() == o.random() && left() == o.left() && haptic() == o.haptic()
                && effect() == o.effect() && color() == o.color() && position() == o.position()
                && size() == o.size() && duration() == o.duration();
    }

    void unlockSeen()      { diag().put("unlock", System.currentTimeMillis()); }
    long lastUnlock()      { return diag().getLong("unlock", 0); }
    void log(String msg)   { diag().put("msg", msg); }
    String lastMessage()   { return diag().get("msg", "-"); }

    void crash(String why) { diag().put("crash", why); }
    String lastCrash()     { return diag().get("crash", "none"); }

    void report(String r)  { diag().put("report", r); }
    String lastReport()    { return diag().get("report", "empty. Turn on Fingerprint only, Apply, then unlock with your PIN."); }

    int pickEffect() { return random() ? new Random().nextInt(Effects.NAMES.length) : effect(); }

    void vibrate(Context c) {
        if (!haptic()) return;
        Vibrator v = c.getSystemService(Vibrator.class);
        if (v != null && v.hasVibrator())
            v.vibrate(VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE));
    }
}
