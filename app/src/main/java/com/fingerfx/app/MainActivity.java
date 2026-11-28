package com.fingerfx.app;

import android.Manifest;
import android.app.Activity;
import android.app.ActivityManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.format.DateFormat;
import android.view.*;
import android.widget.*;

public class MainActivity extends Activity {
    private static final int BG = 0xFF090B12, CARD = 0xFF141824, LINE = 0xFF252B3D,
            TEXT = 0xFFF4F6FB, MUTED = 0xFF8D95AB, ACCENT = 0xFF6C7CFF, ACCENT2 = 0xFF29D3F2,
            GOOD = 0xFF39E58C, BAD = 0xFFFF6B7A;

    private Prefs applied, draft;
    private FrameLayout root;
    private TextView statusTitle, statusSub, selectedName, applyButton, diagText, batteryButton;
    private View statusDot, effectsPage, settingsPage;
    private TextView[] tabs = new TextView[2], chips;
    private GridView grid;
    private BaseAdapter adapter;
    private int category;   // 0 = All
    private EffectView preview;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        applied = new Prefs(this);
        draft = new Prefs(this, "draft");
        draft.copyFrom(applied);

        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);

        LinearLayout screen = column();
        screen.setOnApplyWindowInsetsListener((v, in) -> {
            v.setPadding(in.getSystemWindowInsetLeft(), in.getSystemWindowInsetTop(),
                    in.getSystemWindowInsetRight(), in.getSystemWindowInsetBottom());
            return in;
        });

        LinearLayout header = column();
        header.setPadding(dp(18), dp(14), dp(18), 0);
        header.addView(label("FingerFX", 28, TEXT, true));
        header.addView(label(Effects.NAMES.length + " unlock effects for your side sensor", 13, MUTED, false));
        header.addView(statusCard(), margins(-1, -2, 0, 14, 0, 12));
        header.addView(tabBar(), margins(-1, dp(44), 0, 0, 0, 6));
        screen.addView(header);

        FrameLayout pages = new FrameLayout(this);
        effectsPage = effectsPage();
        settingsPage = settingsPage();
        pages.addView(effectsPage);
        pages.addView(settingsPage);
        screen.addView(pages, new LinearLayout.LayoutParams(-1, 0, 1));
        screen.addView(bottomBar());

        root.addView(screen);
        setContentView(root);
        selectTab(0);
        refreshSelection();

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            { askingPermission = true; requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1); }
    }

    private boolean askingPermission;

    @Override protected void onUserLeaveHint() {
        super.onUserLeaveHint();
        if (!askingPermission) finishAndRemoveTask();
    }

    @Override public void onRequestPermissionsResult(int code, String[] names, int[] results) {
        askingPermission = false;
    }

    @Override protected void onResume() {
        super.onResume();
        boolean allowed = serviceAllowed();
        boolean live = allowed && serviceRunning();
        statusDot.setBackground(round(live ? GOOD : BAD, 20, 0));
        statusTitle.setText(live ? "Service running" : allowed ? "Service stopped by the system" : "Service is off");
        statusSub.setText(live ? "Works with the app closed"
                : allowed ? "Tap here, turn FingerFX off, then on again"
                : "Tap to enable. Effects only preview in-app until then");
        if (live) KeepAliveService.start(this);

        PowerManager pm = getSystemService(PowerManager.class);
        batteryButton.setText(pm.isIgnoringBatteryOptimizations(getPackageName())
                ? "Battery: unrestricted ✓" : "Allow background activity");
        long t = applied.lastUnlock();
        diagText.setText("Last unlock detected: " + (t == 0 ? "never" : DateFormat.format("MMM d, HH:mm:ss", t))
                + "\nLast result: " + applied.lastMessage() + "\nLast error: " + applied.lastCrash());
    }

    @SuppressWarnings("deprecation")   // still reports this app's own services, in any process
    private boolean serviceRunning() {
        ActivityManager am = getSystemService(ActivityManager.class);
        for (ActivityManager.RunningServiceInfo info : am.getRunningServices(200))
            if (UnlockService.class.getName().equals(info.service.getClassName())) return true;
        return false;
    }

    private boolean serviceAllowed() {
        String s = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (s == null) return false;
        ComponentName me = new ComponentName(this, UnlockService.class);
        for (String part : s.split(":"))
            if (me.equals(ComponentName.unflattenFromString(part))) return true;
        return false;
    }

    // ---------- sections ----------
    private View statusCard() {
        LinearLayout card = new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(16), dp(12), dp(16), dp(12));
        card.setBackground(pressable(CARD, 18, LINE));
        statusDot = new View(this);
        card.addView(statusDot, new LinearLayout.LayoutParams(dp(10), dp(10)));
        LinearLayout texts = column();
        statusTitle = label("", 15, TEXT, true);
        statusSub = label("", 12, MUTED, false);
        texts.addView(statusTitle);
        texts.addView(statusSub);
        card.addView(texts, margins(0, -2, 14, 0, 8, 0));
        ((LinearLayout.LayoutParams) texts.getLayoutParams()).weight = 1;
        card.addView(label("›", 24, MUTED, false));
        card.setOnClickListener(v -> open(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        return card;
    }

    private View tabBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setPadding(dp(4), dp(4), dp(4), dp(4));
        bar.setBackground(round(CARD, 22, 0));
        String[] names = {"Effects", "Settings"};
        for (int i = 0; i < 2; i++) {
            final int n = i;
            tabs[i] = label(names[i], 14, TEXT, true);
            tabs[i].setGravity(Gravity.CENTER);
            tabs[i].setOnClickListener(v -> selectTab(n));
            bar.addView(tabs[i], new LinearLayout.LayoutParams(0, -1, 1));
        }
        return bar;
    }

    private void selectTab(int n) {
        for (int i = 0; i < 2; i++) {
            tabs[i].setBackground(i == n ? round(ACCENT, 18, 0) : null);
            tabs[i].setTextColor(i == n ? Color.WHITE : MUTED);
        }
        effectsPage.setVisibility(n == 0 ? View.VISIBLE : View.GONE);
        settingsPage.setVisibility(n == 1 ? View.VISIBLE : View.GONE);
    }

    private View effectsPage() {
        LinearLayout page = column();
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setPadding(dp(14), dp(6), dp(14), dp(10));
        chips = new TextView[Effects.CATEGORIES.length + 1];
        for (int i = 0; i < chips.length; i++) {
            final int n = i;
            chips[i] = label(i == 0 ? "All" : Effects.CATEGORIES[i - 1], 13, TEXT, false);
            chips[i].setPadding(dp(16), dp(8), dp(16), dp(8));
            chips[i].setOnClickListener(v -> selectCategory(n));
            row.addView(chips[i], margins(-2, -2, 4, 0, 4, 0));
        }
        scroll.addView(row);
        page.addView(scroll);

        grid = new GridView(this);
        grid.setNumColumns(3);
        grid.setHorizontalSpacing(dp(10));
        grid.setVerticalSpacing(dp(10));
        grid.setPadding(dp(18), 0, dp(18), dp(12));
        grid.setClipToPadding(false);
        grid.setSelector(android.R.color.transparent);
        adapter = new BaseAdapter() {
            @Override public int getCount() {
                return category == 0 ? Effects.NAMES.length : Effects.CATEGORY_ITEMS[category - 1].length;
            }
            @Override public Object getItem(int p) { return effectAt(p); }
            @Override public long getItemId(int p) { return effectAt(p); }
            @Override public View getView(int p, View reuse, ViewGroup parent) {
                LinearLayout card = (LinearLayout) reuse;
                if (card == null) {
                    card = column();
                    card.setPadding(dp(2), dp(2), dp(2), dp(2));
                    ThumbView thumb = new ThumbView(MainActivity.this);
                    thumb.setBackground(round(0xFF030408, 14, 0));
                    thumb.setClipToOutline(true);
                    card.addView(thumb, new LinearLayout.LayoutParams(-1, dp(118)));
                    TextView name = label("", 11, TEXT, false);
                    name.setGravity(Gravity.CENTER);
                    name.setSingleLine(true);
                    name.setPadding(dp(4), dp(7), dp(4), dp(7));
                    card.addView(name);
                }
                int id = effectAt(p);
                boolean on = id == draft.effect();
                card.setBackground(round(CARD, 16, on ? ACCENT2 : LINE));
                ((ThumbView) card.getChildAt(0)).set(id, draft.color());
                TextView name = (TextView) card.getChildAt(1);
                name.setText(Effects.NAMES[id]);
                name.setTextColor(on ? ACCENT2 : TEXT);
                return card;
            }
        };
        grid.setAdapter(adapter);
        grid.setOnItemClickListener((a, v, position, id) -> {
            draft.put("effect", (int) id);
            draft.put("random", false);
            randomSwitch.setChecked(false);
            refreshSelection();
            show((int) id);
        });
        page.addView(grid, new LinearLayout.LayoutParams(-1, 0, 1));
        selectCategory(0);
        return page;
    }

    private int effectAt(int p) { return category == 0 ? p : Effects.CATEGORY_ITEMS[category - 1][p]; }

    private void selectCategory(int n) {
        category = n;
        for (int i = 0; i < chips.length; i++) {
            chips[i].setBackground(round(i == n ? ACCENT : CARD, 20, i == n ? 0 : LINE));
            chips[i].setTextColor(i == n ? Color.WHITE : MUTED);
        }
        if (adapter != null) { adapter.notifyDataSetChanged(); grid.setSelection(0); }
    }

    private Switch randomSwitch;

    private View settingsPage() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = column();
        page.setPadding(dp(18), dp(6), dp(18), dp(18));

        LinearLayout general = section(page, "General");
        toggle(general, "Effect on unlock", "enabled", draft.enabled());
        randomSwitch = toggle(general, "Random effect every time", "random", draft.random());
        toggle(general, "Haptic tap", "haptic", draft.haptic());
        toggle(general, "Fingerprint only (beta)", "fponly", draft.fingerprintOnly());
        general.addView(label("Skips the effect when the PIN, pattern or password screen appeared before unlocking. "
                + "Face unlock still shows it.", 12, MUTED, false));

        LinearLayout color = section(page, "Color");
        LinearLayout dots = new LinearLayout(this);
        View[] swatches = new View[Effects.COLOR_NAMES.length];
        Runnable paint = () -> {
            for (int i = 0; i < swatches.length; i++) {
                GradientDrawable g = round(Effects.swatch(i), 40, 0);
                if (i == swatches.length - 1) {
                    g.setOrientation(GradientDrawable.Orientation.TL_BR);
                    g.setColors(new int[]{0xFF33E0FF, 0xFFFF4FD8, 0xFFFFD23D});
                }
                g.setStroke(dp(3), i == draft.color() ? Color.WHITE : CARD);
                swatches[i].setBackground(g);
            }
        };
        for (int i = 0; i < swatches.length; i++) {
            final int n = i;
            FrameLayout cell = new FrameLayout(this);
            swatches[i] = new View(this);
            swatches[i].setContentDescription(Effects.COLOR_NAMES[i]);
            swatches[i].setOnClickListener(v -> {
                draft.put("color", n);
                paint.run();
                refreshSelection();
                show(draft.effect());
            });
            cell.addView(swatches[i], new FrameLayout.LayoutParams(dp(32), dp(32), Gravity.CENTER));
            dots.addView(cell, new LinearLayout.LayoutParams(0, dp(44), 1));
        }
        paint.run();
        color.addView(dots);

        LinearLayout sensor = section(page, "Sensor position");
        toggle(sensor, "Sensor on the left side", "left", draft.left());
        slider(sensor, "Height from top", "%", "pos", 5, 95, draft.position());

        LinearLayout look = section(page, "Animation");
        slider(look, "Size", "%", "size", 50, 180, draft.size());
        slider(look, "Duration", " ms", "dur", 500, 3000, draft.duration());

        LinearLayout bg = section(page, "Background");
        bg.addView(label("Samsung may stop apps in the background. Allow unrestricted battery use, "
                + "and remove FingerFX from sleeping apps.", 12, MUTED, false));
        batteryButton = outlined("Allow background activity");
        batteryButton.setOnClickListener(v -> {
            PowerManager pm = getSystemService(PowerManager.class);
            if (pm.isIgnoringBatteryOptimizations(getPackageName()))
                open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
            else open(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName())));
        });
        bg.addView(batteryButton, margins(-1, -2, 0, 10, 0, 10));
        diagText = label("", 12, MUTED, false);
        bg.addView(diagText);

        TextView copy = outlined("Copy lock screen report");
        copy.setOnClickListener(v -> {
            getSystemService(ClipboardManager.class).setPrimaryClip(
                    ClipData.newPlainText("FingerFX report", Build.MODEL + ", Android " + Build.VERSION.RELEASE
                            + "\n" + applied.lastReport()));
            Toast.makeText(this, "Report copied", Toast.LENGTH_SHORT).show();
        });
        bg.addView(copy, margins(-1, -2, 0, 10, 0, 0));

        scroll.addView(page);
        return scroll;
    }

    private View bottomBar() {
        LinearLayout bar = column();
        bar.setPadding(dp(18), dp(10), dp(18), dp(12));
        bar.setBackgroundColor(CARD);
        selectedName = label("", 13, MUTED, false);
        bar.addView(selectedName, margins(-1, -2, 2, 0, 0, 8));
        LinearLayout row = new LinearLayout(this);
        TextView test = outlined("Preview");
        test.setOnClickListener(v -> show(draft.pickEffect()));
        row.addView(test, new LinearLayout.LayoutParams(0, dp(50), 1));
        applyButton = label("Apply", 16, Color.WHITE, true);
        applyButton.setGravity(Gravity.CENTER);
        applyButton.setOnClickListener(v -> {
            applied.copyFrom(draft);
            refreshSelection();
            boolean ready = serviceAllowed();
            Toast.makeText(getApplicationContext(), ready ? "Applied. Lock and unlock to see it"
                    : "Saved. Now enable the service at the top", Toast.LENGTH_LONG).show();
            if (ready) finishAndRemoveTask();   // close cleanly, nothing left to swipe away
        });
        row.addView(applyButton, margins(0, dp(50), 10, 0, 0, 0));
        ((LinearLayout.LayoutParams) applyButton.getLayoutParams()).weight = 1.6f;
        bar.addView(row);
        return bar;
    }

    private void refreshSelection() {
        if (selectedName == null) return;
        selectedName.setText("Selected: " + (draft.random() ? "Random" : Effects.NAMES[draft.effect()])
                + "  •  " + Effects.COLOR_NAMES[draft.color()]);
        boolean saved = draft.sameAs(applied);
        applyButton.setText(saved ? "Applied ✓" : "Apply");
        GradientDrawable g = round(saved ? LINE : ACCENT, 16, 0);
        if (!saved) {
            g.setOrientation(GradientDrawable.Orientation.LEFT_RIGHT);
            g.setColors(new int[]{ACCENT, 0xFF1FA9E0});
        }
        applyButton.setBackground(g);
        if (adapter != null) adapter.notifyDataSetChanged();
    }

    private void show(int effect) {
        if (preview != null) root.removeView(preview);
        final EffectView[] v = new EffectView[1];
        v[0] = new EffectView(this, draft, effect, () -> root.removeView(v[0]));
        preview = v[0];
        preview.setBackgroundColor(0xB3000000);
        root.addView(preview, new FrameLayout.LayoutParams(-1, -1));
        draft.vibrate(this);
    }

    private void open(Intent i) {
        try { startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NO_USER_ACTION)); }
        catch (RuntimeException e) { Toast.makeText(this, "Open this from system Settings", Toast.LENGTH_LONG).show(); }
    }

    // ---------- widgets ----------
    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout.LayoutParams margins(int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    private GradientDrawable round(int fill, int radius, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radius));
        if (stroke != 0) g.setStroke(dp(stroke == ACCENT2 ? 2 : 1), stroke);
        return g;
    }

    private RippleDrawable pressable(int fill, int radius, int stroke) {
        return new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), round(fill, radius, stroke), null);
    }

    private TextView label(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }

    private TextView outlined(String s) {
        TextView t = label(s, 15, TEXT, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(12), dp(12), dp(12), dp(12));
        t.setBackground(pressable(CARD, 16, LINE));
        return t;
    }

    private LinearLayout section(LinearLayout page, String title) {
        page.addView(label(title, 13, ACCENT2, true), margins(-2, -2, 4, 10, 0, 6));
        LinearLayout card = column();
        card.setPadding(dp(16), dp(10), dp(16), dp(12));
        card.setBackground(round(CARD, 18, LINE));
        page.addView(card, margins(-1, -2, 0, 0, 0, 4));
        return card;
    }

    private Switch toggle(ViewGroup parent, String text, String key, boolean value) {
        Switch s = new Switch(this);
        s.setText(text);
        s.setTextColor(TEXT);
        s.setTextSize(15);
        s.setChecked(value);
        s.setPadding(0, dp(9), 0, dp(9));
        int[][] states = {{android.R.attr.state_checked}, {}};
        s.setThumbTintList(new ColorStateList(states, new int[]{ACCENT2, MUTED}));
        s.setTrackTintList(new ColorStateList(states, new int[]{ACCENT, LINE}));
        s.setOnCheckedChangeListener((v, on) -> { draft.put(key, on); refreshSelection(); });
        parent.addView(s);
        return s;
    }

    private void slider(ViewGroup parent, String text, String unit, String key, int min, int max, int value) {
        TextView t = label(text + "   " + value + unit, 14, TEXT, false);
        t.setPadding(0, dp(8), 0, dp(4));
        SeekBar bar = new SeekBar(this);
        bar.setMax(max - min);
        bar.setProgress(value - min);
        bar.setThumbTintList(ColorStateList.valueOf(ACCENT2));
        bar.setProgressTintList(ColorStateList.valueOf(ACCENT));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int v, boolean user) {
                if (!user) return;
                draft.put(key, min + v);
                t.setText(text + "   " + (min + v) + unit);
                refreshSelection();
            }
            @Override public void onStartTrackingTouch(SeekBar s) { }
            @Override public void onStopTrackingTouch(SeekBar s) { show(draft.effect()); }
        });
        parent.addView(t);
        parent.addView(bar);
    }
}
