package com.fingerfx.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.VibrationEffect;
import android.os.Vibrator;
import java.util.Random;

class Prefs {
    final SharedPreferences s;
    Prefs(Context c) { s = c.getSharedPreferences("fx", Context.MODE_PRIVATE); }

    boolean enabled()  { return s.getBoolean("enabled", true); }
    boolean random()   { return s.getBoolean("random", false); }
    boolean left()     { return s.getBoolean("left", false); }
    boolean haptic()   { return s.getBoolean("haptic", false); }
    int effect()       { return s.getInt("effect", 0); }
    int color()        { return s.getInt("color", 0); }
    int position()     { return s.getInt("pos", 38); }       // % من أعلى الشاشة
    int size()         { return s.getInt("size", 100); }     // %
    int duration()     { return s.getInt("dur", 1300); }     // ms

    void put(String k, boolean v) { s.edit().putBoolean(k, v).apply(); }
    void put(String k, int v)     { s.edit().putInt(k, v).apply(); }

    int pickEffect() {
        int i = random() ? new Random().nextInt(Effects.NAMES.length) : effect();
        return Math.max(0, Math.min(i, Effects.NAMES.length - 1));
    }

    void vibrate(Context c) {
        if (!haptic()) return;
        Vibrator v = c.getSystemService(Vibrator.class);
        if (v != null && v.hasVibrator())
            v.vibrate(VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE));
    }
}
