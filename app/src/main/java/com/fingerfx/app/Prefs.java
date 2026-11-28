package com.fingerfx.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.VibrationEffect;
import android.os.Vibrator;
import java.util.Map;
import java.util.Random;

/** "fx" holds the applied settings, "draft" holds what is being edited in the app. */
class Prefs {
    final SharedPreferences s;
    private final SharedPreferences diag;

    Prefs(Context c) { this(c, "fx"); }
    Prefs(Context c, String name) {
        s = c.getSharedPreferences(name, Context.MODE_PRIVATE);
        diag = c.getSharedPreferences("diag", Context.MODE_PRIVATE);
    }

    boolean enabled()  { return s.getBoolean("enabled", true); }
    boolean random()   { return s.getBoolean("random", false); }
    boolean left()     { return s.getBoolean("left", false); }
    boolean haptic()   { return s.getBoolean("haptic", false); }
    int effect()       { return Math.max(0, Math.min(s.getInt("effect", 0), Effects.NAMES.length - 1)); }
    int color()        { return s.getInt("color", 0); }
    int position()     { return s.getInt("pos", 38); }       // % from the top
    int size()         { return s.getInt("size", 100); }     // %
    int duration()     { return s.getInt("dur", 1300); }     // ms

    void put(String k, boolean v) { s.edit().putBoolean(k, v).apply(); }
    void put(String k, int v)     { s.edit().putInt(k, v).apply(); }

    /** Replace every value here with the values from another store. */
    void copyFrom(Prefs other) {
        SharedPreferences.Editor e = s.edit().clear();
        for (Map.Entry<String, ?> v : other.s.getAll().entrySet()) {
            if (v.getValue() instanceof Boolean) e.putBoolean(v.getKey(), (Boolean) v.getValue());
            else if (v.getValue() instanceof Integer) e.putInt(v.getKey(), (Integer) v.getValue());
        }
        e.apply();
    }

    boolean sameAs(Prefs o) {
        return enabled() == o.enabled() && random() == o.random() && left() == o.left() && haptic() == o.haptic()
                && effect() == o.effect() && color() == o.color() && position() == o.position()
                && size() == o.size() && duration() == o.duration();
    }

    void unlockSeen()      { diag.edit().putLong("unlock", System.currentTimeMillis()).apply(); }
    long lastUnlock()      { return diag.getLong("unlock", 0); }
    void log(String msg)   { diag.edit().putString("msg", msg).apply(); }
    String lastMessage()   { return diag.getString("msg", "-"); }

    int pickEffect() { return random() ? new Random().nextInt(Effects.NAMES.length) : effect(); }

    void vibrate(Context c) {
        if (!haptic()) return;
        Vibrator v = c.getSystemService(Vibrator.class);
        if (v != null && v.hasVibrator())
            v.vibrate(VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE));
    }
}
