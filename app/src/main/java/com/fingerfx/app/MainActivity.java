package com.fingerfx.app;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.util.function.IntConsumer;

public class MainActivity extends Activity {
    private Prefs prefs;
    private FrameLayout root;
    private TextView status, current;
    private ArrayAdapter<String> adapter;
    private EffectView preview;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = new Prefs(this);
        root = new FrameLayout(this);
        root.setFitsSystemWindows(false);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.VERTICAL);
        head.setPadding(dp(16), dp(40), dp(16), dp(8));

        status = text("", 16);
        head.addView(status);
        button(head, "تفعيل الخدمة من إعدادات إمكانية الوصول", () ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        toggle(head, "تشغيل التأثير عند فتح القفل", "enabled", prefs.enabled());
        toggle(head, "تأثير عشوائي كل مرة", "random", prefs.random());
        toggle(head, "المستشعر على الجانب الأيسر", "left", prefs.left());
        toggle(head, "اهتزاز خفيف", "haptic", prefs.haptic());

        slider(head, "ارتفاع المستشعر من الأعلى %", "pos", 5, 95, prefs.position());
        slider(head, "حجم التأثير %", "size", 50, 180, prefs.size());
        slider(head, "المدة (جزء من الألف من الثانية)", "dur", 500, 3000, prefs.duration());

        head.addView(text("اللون", 14));
        Spinner colors = new Spinner(this);
        colors.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, Effects.COLOR_NAMES));
        colors.setSelection(prefs.color());
        colors.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> a, View v, int i, long id) {
                if (i != prefs.color()) { prefs.put("color", i); show(prefs.effect()); }
            }
            @Override public void onNothingSelected(AdapterView<?> a) { }
        });
        head.addView(colors);
        button(head, "▶ تجربة التأثير", () -> show(prefs.effect()));
        current = text("", 15);
        head.addView(current);

        ListView list = new ListView(this);
        list.addHeaderView(head, null, false);
        String[] items = new String[Effects.NAMES.length];
        for (int i = 0; i < items.length; i++) items[i] = (i + 1) + ". " + Effects.NAMES[i];
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, items);
        list.setAdapter(adapter);
        list.setOnItemClickListener((a, v, position, id) -> {
            if (id < 0) return;
            prefs.put("effect", (int) id);
            updateCurrent();
            show((int) id);
        });

        root.addView(list);
        root.setBackgroundColor(Color.rgb(11, 16, 32));
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        setContentView(root);
        updateCurrent();
    }

    @Override protected void onResume() {
        super.onResume();
        boolean on = serviceOn();
        status.setText(on ? "✅ الخدمة مفعّلة: يمكنك إغلاق التطبيق" : "❌ الخدمة غير مفعّلة");
        status.setTextColor(on ? 0xFF3DFF9A : 0xFFFF6B6B);
    }

    private boolean serviceOn() {
        String s = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (s == null) return false;
        ComponentName me = new ComponentName(this, UnlockService.class);
        for (String part : s.split(":"))
            if (me.equals(ComponentName.unflattenFromString(part))) return true;
        return false;
    }

    private void updateCurrent() { current.setText("المختار: " + Effects.NAMES[Math.max(0, Math.min(prefs.effect(), Effects.NAMES.length - 1))]); }

    private void show(int effect) {
        if (preview != null) root.removeView(preview);
        final EffectView[] v = new EffectView[1];
        v[0] = new EffectView(this, prefs, effect, () -> root.removeView(v[0]));
        preview = v[0];
        root.addView(preview, new FrameLayout.LayoutParams(-1, -1));
        prefs.vibrate(this);
    }

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private TextView text(String s, int size) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(Color.WHITE);
        t.setGravity(Gravity.START); t.setPadding(0, dp(8), 0, dp(4));
        return t;
    }

    private void button(ViewGroup parent, String label, Runnable action) {
        Button b = new Button(this);
        b.setText(label); b.setOnClickListener(v -> action.run());
        parent.addView(b);
    }

    private void toggle(ViewGroup parent, String label, String key, boolean value) {
        Switch s = new Switch(this);
        s.setText(label); s.setChecked(value); s.setPadding(0, dp(6), 0, dp(6));
        s.setOnCheckedChangeListener((v, on) -> prefs.put(key, on));
        parent.addView(s);
    }

    private void slider(ViewGroup parent, String label, String key, int min, int max, int value) {
        TextView t = text(label + ": " + value, 14);
        SeekBar bar = new SeekBar(this);
        bar.setMax(max - min); bar.setProgress(value - min);
        IntConsumer save = v -> { prefs.put(key, v); t.setText(label + ": " + v); };
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int v, boolean user) { if (user) save.accept(min + v); }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) { show(prefs.effect()); }
        });
        parent.addView(t);
        parent.addView(bar);
    }
}
