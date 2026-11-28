package com.fingerfx.app;

import android.graphics.*;
import android.os.Build;
import java.util.Random;

/**
 * كل تأثير يُرسم بنظام محلي: النقطة (0,0) هي مكان المستشعر على الحافة،
 * والمحور x الموجب يتجه لداخل الشاشة.
 */
class Effects {
    static final String[] NAMES = {
        "Ultrasonic Liquid", "Prism Liquid", "Mercury Liquid", "Lava Liquid", "Liquid Drops", "Side Wave",
        "Water Ripples", "Neon Ring", "Spinning Arcs", "Radar", "Sonar Pulse", "Heartbeat",
        "Soft Aura", "Light Burst", "Sun Rays", "Laser Fan", "Horizon Beam", "Edge Glow",
        "Screen Border", "Aurora", "Sparks", "Fireworks", "Stardust", "Twinkle",
        "Bubbles", "Hearts", "Snowfall", "Light Rain", "Fireflies", "Confetti",
        "Lightning", "Plasma", "Edge Electric", "Vortex", "Galaxy", "Black Hole",
        "Portal", "Comets", "Atom", "Orbits", "DNA Helix", "Honeycomb",
        "Pixels", "Dot Matrix", "Code Rain", "Glitch", "Sound Wave", "Equalizer",
        "Sine Waves", "Glowing Print", "Triangles", "Petals", "Blossom", "Diamond",
        "Flames", "Color Smoke", "Iris", "Star Pulse", "Neural Net", "Cracked Glass",
        "Water Waves", "Glass Ripple",
    };

    static final String[] CATEGORIES = {"Liquid", "Rings", "Light", "Particles", "Energy", "Space", "Digital", "Nature"};
    static final int[][] CATEGORY_ITEMS = {
        {61, 60, 0, 1, 2, 3, 4, 5},
        {6, 7, 8, 9, 10, 11, 53, 57},
        {12, 13, 14, 15, 16, 17, 18, 19},
        {20, 21, 22, 23, 24, 25, 28, 29, 50},
        {30, 31, 32, 46, 47, 48, 49},
        {33, 34, 35, 36, 37, 38, 39},
        {40, 41, 42, 43, 44, 45, 58, 59},
        {26, 27, 51, 52, 54, 55, 56},
    };

    static final String[] COLOR_NAMES = {"Cyan", "Violet", "Gold", "Emerald", "Pink", "Red", "White", "Rainbow"};
    private static final int[][] PALETTES = {
        {0xFF33E0FF, 0xFF4A7BFF, 0xFFB5F5FF}, {0xFFB45CFF, 0xFF6A5CFF, 0xFFFF8AF3},
        {0xFFFFC83D, 0xFFFF8A1F, 0xFFFFF0B0}, {0xFF3DFF9A, 0xFF00C2A8, 0xFFD0FF70},
        {0xFFFF5CA8, 0xFFFF7BD5, 0xFFFFC2DD}, {0xFFFF3B3B, 0xFFFF7A00, 0xFFFFB199},
        {0xFFFFFFFF, 0xFFBFD4FF, 0xFFE8F0FF}, {0xFF33E0FF, 0xFFFF4FD8, 0xFFFFD23D}
    };

    static int swatch(int i) { return PALETTES[i][0]; }

    private final int[] pal;
    private final boolean rainbow;
    private final float d;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private final Random rnd = new Random();
    private Liquid liquid;
    private Water water;
    private GlassRipple glass;
    private boolean shaderFailed;
    String shaderError;

    Effects(int color, float density) {
        int i = Math.max(0, Math.min(color, PALETTES.length - 1));
        pal = PALETTES[i];
        rainbow = i == PALETTES.length - 1;
        d = density;
    }

    // ---------- أدوات ----------
    private static float clamp(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
    private static float out(float v) { v = 1 - clamp(v); return 1 - v * v * v; }
    private static float sin(double a) { return (float) Math.sin(a); }
    private static float cos(double a) { return (float) Math.cos(a); }
    private static int alpha(int c, float a) { return (c & 0xFFFFFF) | ((int) (clamp(a) * 255) << 24); }

    private int col(int i) {
        if (rainbow) return Color.HSVToColor(new float[]{(i * 47) % 360, 0.75f, 1f});
        return pal[Math.abs(i) % pal.length];
    }
    private void fill(int color, float a) {
        p.setShader(null); p.setStyle(Paint.Style.FILL); p.setColor(alpha(color, a));
    }
    private void stroke(int color, float a, float width) {
        p.setShader(null); p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(width * d); p.setColor(alpha(color, a));
    }
    private void glow(Canvas c, float x, float y, float r, int color, float a) {
        if (r < 1 || a <= 0) return;
        p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF);
        p.setShader(new RadialGradient(x, y, r, new int[]{alpha(color, a), alpha(color, a * .45f), alpha(color, 0)},
                new float[]{0f, .45f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, r, p);
        p.setShader(null);
    }
    private void ring(Canvas c, float x, float y, float r, int color, float a, float width) {
        if (r <= 0) return;
        stroke(color, a * .3f, width * 3.5f); c.drawCircle(x, y, r, p);
        stroke(color, a, width); c.drawCircle(x, y, r, p);
    }
    private void line(Canvas c, float x1, float y1, float x2, float y2) { c.drawLine(x1, y1, x2, y2, p); }
    private void arc(Canvas c, float x, float y, float r, float start, float sweep) {
        rect.set(x - r, y - r, x + r, y + r); c.drawArc(rect, start, sweep, false, p);
    }
    private void polygon(Canvas c, float x, float y, float r, int n, float rot, float inner) {
        path.reset();
        int steps = inner < 1 ? n * 2 : n;
        for (int i = 0; i < steps; i++) {
            double a = rot + i * 2 * Math.PI / steps;
            float rr = (inner < 1 && i % 2 == 1) ? r * inner : r;
            if (i == 0) path.moveTo(x + rr * cos(a), y + rr * sin(a));
            else path.lineTo(x + rr * cos(a), y + rr * sin(a));
        }
        path.close(); c.drawPath(path, p);
    }
    private void heart(Canvas c, float x, float y, float s) {
        path.reset(); path.moveTo(x, y + s * .8f);
        path.cubicTo(x - s * 1.5f, y - s * .2f, x - s * .6f, y - s * 1.2f, x, y - s * .35f);
        path.cubicTo(x + s * .6f, y - s * 1.2f, x + s * 1.5f, y - s * .2f, x, y + s * .8f);
        c.drawPath(path, p);
    }
    private void bolt(Canvas c, float x1, float y1, float x2, float y2, float jitter) {
        path.reset(); path.moveTo(x1, y1);
        for (int i = 1; i < 10; i++) {
            float k = i / 10f;
            path.lineTo(x1 + (x2 - x1) * k + (rnd.nextFloat() - .5f) * jitter,
                        y1 + (y2 - y1) * k + (rnd.nextFloat() - .5f) * jitter);
        }
        path.lineTo(x2, y2); c.drawPath(path, p);
    }
    /** كتلة متموجة الحواف */
    private void blob(Canvas c, float x, float y, float r, float phase, float wobble) {
        path.reset();
        for (int i = 0; i <= 72; i++) {
            double a = i * Math.PI / 36;
            float rr = r * (1 + wobble * (sin(a * 3 + phase) * .6f + sin(a * 5 - phase * 1.4) * .4f));
            if (i == 0) path.moveTo(x + rr * cos(a), y + rr * sin(a));
            else path.lineTo(x + rr * cos(a), y + rr * sin(a));
        }
        path.close(); c.drawPath(path, p);
    }

    void draw(Canvas c, int id, float t, float x, float y, float angle, float w, float h) {
        float fade = clamp((1 - t) / .35f) * clamp(t / .06f);
        float e = out(t);
        float R = 190 * d;
        float longSide = Math.max(w, h);

        if (id == 60 && !shaderFailed && Build.VERSION.SDK_INT >= 33 && c.isHardwareAccelerated()) {
            try {
                if (water == null) water = new Water();
                water.draw(c, x, y, R * 1.7f, t, fade, col(0), w, h);
                return;
            } catch (RuntimeException ex) { shaderFailed = true; shaderError = ex.toString(); }
        }

        if (id == 61 && !shaderFailed && Build.VERSION.SDK_INT >= 33 && c.isHardwareAccelerated()) {
            try {
                if (glass == null) glass = new GlassRipple();
                glass.draw(c, x, y, R * 1.35f, t, w, h);
                return;
            } catch (RuntimeException ex) { shaderFailed = true; shaderError = ex.toString(); }
        }

        // السوائل بمظلل AGSL على أندرويد 13 وأحدث
        if (id <= 3 && !shaderFailed) {
            if (Build.VERSION.SDK_INT >= 33 && c.isHardwareAccelerated()) {
                try {
                if (liquid == null) liquid = new Liquid();
                int a = id == 2 ? 0xFFDDE6F0 : id == 3 ? 0xFFFF4A00 : col(0);
                int b = id == 2 ? 0xFF66788F : id == 3 ? 0xFFFFC400 : col(1);
                liquid.draw(c, x, y, R * 1.6f, t, fade, a, b, id == 1, w, h);
                return;
                } catch (RuntimeException ex) { shaderFailed = true; shaderError = ex.toString(); }
            }
        }

        rnd.setSeed(id * 7919L);
        c.save();
        c.translate(x, y);
        c.rotate(angle);

        switch (id) {
        case 0: case 1: case 2: case 3: // بديل للأجهزة الأقدم
            for (int i = 3; i >= 0; i--) {
                fill(id == 2 ? (i % 2 == 0 ? 0xFFDDE6F0 : 0xFF66788F) : id == 3 ? (i % 2 == 0 ? 0xFFFF4A00 : 0xFFFFC400) : col(id == 1 ? i * 2 : i), fade * .3f);
                blob(c, 0, 0, R * out(t * 1.2f - i * .08f), t * 9 + i, .13f);
            } break;
        case 4: // قطرات سائلة
            fill(col(0), fade * .75f); blob(c, 0, 0, 38 * d * sin(Math.PI * Math.min(1, t * 1.1)), t * 12, .15f);
            for (int i = 0; i < 16; i++) {
                float a = (rnd.nextFloat() - .5f) * 2.7f, far = R * (.35f + rnd.nextFloat() * .8f) * e;
                fill(col(i), fade * .8f); blob(c, cos(a) * far, sin(a) * far, (4 + rnd.nextFloat() * 13) * d * (1 - t * .5f), t * 14 + i, .12f);
                stroke(col(i), fade * .3f, 3); line(c, cos(a) * far * .5f, sin(a) * far * .5f, cos(a) * far * .88f, sin(a) * far * .88f);
            } break;
        case 5: // موجة سائلة جانبية
            for (int k = 0; k < 3; k++) {
                path.reset(); path.moveTo(-2, -R * 2);
                for (int i = -40; i <= 40; i++) {
                    float yy = i / 40f * R * 2, bell = (float) Math.exp(-Math.pow(yy / (R * (.35f + e)), 2));
                    float xx = bell * (70 + k * 28) * d * sin(Math.PI * t) * (1 + .22f * sin(yy / (22 * d) - t * 16 + k * 2));
                    path.lineTo(xx, yy);
                }
                path.lineTo(-2, R * 2); path.close(); fill(col(k), fade * .38f); c.drawPath(path, p);
            } break;
        case 6: // تموجات الماء
            for (int i = 0; i < 5; i++) { float k = clamp(t * 1.5f - i * .12f); ring(c, 0, 0, R * 1.3f * out(k), col(i), fade * (1 - k), 2.5f); }
            break;
        case 7: // حلقة نيون
            glow(c, 0, 0, R * .7f * e, col(0), fade * .35f); ring(c, 0, 0, R * e, col(0), fade, 6); ring(c, 0, 0, R * e, 0xFFFFFFFF, fade * .8f, 1.5f);
            break;
        case 8: // حلقات مزدوجة دوارة
            for (int i = 0; i < 4; i++) {
                float r = (35 + i * 32) * d * e; stroke(col(i), fade, 5);
                float s = (i % 2 == 0 ? 1 : -1) * t * 420 + i * 40;
                arc(c, 0, 0, r, s, 110); arc(c, 0, 0, r, s + 180, 110);
            } break;
        case 9: // رادار
            for (int i = 1; i <= 3; i++) { stroke(col(0), fade * .45f, 1.2f); c.drawCircle(0, 0, R * i / 3 * e, p); }
            for (int i = 0; i < 24; i++) { stroke(col(0), fade * (1 - i / 24f), 4); float a = -90 + 360 * t - i * 4; arc(c, 0, 0, R * .6f * e, a, 5);
                double q = Math.toRadians(a); stroke(col(0), fade * (1 - i / 24f) * .6f, 3); line(c, 0, 0, R * e * cos(q), R * e * sin(q)); }
            break;
        case 10: // سونار متقطع
            for (int i = 0; i < 4; i++) { float k = clamp(t * 1.6f - i * .18f); stroke(col(i), fade * (1 - k), 5);
                for (int a = 0; a < 360; a += 20) arc(c, 0, 0, R * 1.3f * k, a + i * 7, 11); }
            break;
        case 11: { // نبض القلب
            float beat = (float) (Math.pow(Math.abs(sin(t * Math.PI * 3)), 6));
            glow(c, 0, 0, R * (.45f + .4f * beat), col(0), fade * .8f);
            stroke(col(2), fade, 3); path.reset(); path.moveTo(0, 0);
            float[] ecg = {0,0, .2f,0, .27f,-.18f, .34f,.12f, .42f,-.75f, .5f,.5f, .58f,0, .7f,-.16f, .8f,0, 1,0};
            for (int i = 0; i < ecg.length; i += 2) if (ecg[i] <= t * 1.5f) path.lineTo(ecg[i] * R * 1.4f, ecg[i+1] * R * .5f);
            c.drawPath(path, p); } break;
        case 12: // هالة ناعمة
            for (int i = 0; i < 3; i++) glow(c, 12 * d * i, 35 * d * (i - 1) * sin(t * 4), R * (1.1f - i * .2f) * e, col(i), fade * .55f);
            break;
        case 13: // انفجار ضوئي
            glow(c, 0, 0, R * 1.7f * e, col(0), fade * (1 - t * .5f)); glow(c, 0, 0, R * .5f * (1 - t), 0xFFFFFFFF, fade);
            for (int i = 0; i < 40; i++) { double a = rnd.nextFloat() * 6.283; float r = R * e * (.6f + rnd.nextFloat()); stroke(col(i), fade, 2);
                line(c, cos(a) * r * .65f, sin(a) * r * .65f, cos(a) * r, sin(a) * r); }
            break;
        case 14: // أشعة شمس
            glow(c, 0, 0, R * .55f, col(2), fade);
            for (int i = 0; i < 28; i++) { fill(col(i % 2), fade * .4f); float a = i * .2244f + t * 1.2f, r = R * e * (i % 2 == 0 ? 1.35f : .9f);
                path.reset(); path.moveTo(0, 0); path.lineTo(cos(a - .04) * r, sin(a - .04) * r); path.lineTo(cos(a + .04) * r, sin(a + .04) * r); path.close(); c.drawPath(path, p); }
            break;
        case 15: // ليزر مروحي
            for (int i = 0; i < 9; i++) { float a = (i - 4) * .3f * e + .12f * sin(t * 12 + i); float r = longSide * out(t * 1.6f - Math.abs(i - 4) * .05f);
                stroke(col(i), fade * .3f, 9); line(c, 0, 0, cos(a) * r, sin(a) * r); stroke(col(i), fade, 2); line(c, 0, 0, cos(a) * r, sin(a) * r); }
            break;
        case 16: // شعاع أفقي
            for (int i = 5; i >= 1; i--) { stroke(col(0), fade * .8f / i, i * i * 1.6f); line(c, 0, 0, longSide * e, 0); }
            glow(c, longSide * e, 0, 60 * d, col(2), fade); glow(c, 0, 0, 100 * d, col(1), fade); break;
        case 17: // ضوء الحافة
            c.save(); c.scale(.22f, 1); glow(c, 0, 0, R * (.5f + 1.8f * e), col(0), fade); c.restore();
            for (int s = -1; s <= 1; s += 2) { glow(c, 0, s * R * 1.8f * e, 32 * d, col(2), fade); stroke(col(1), fade, 4); line(c, 2 * d, 0, 2 * d, s * R * 1.8f * e); }
            break;
        case 18: { // حافة تلف الشاشة (بإحداثيات الشاشة)
            c.restore(); c.save();
            path.reset(); path.addRoundRect(new RectF(3 * d, 3 * d, w - 3 * d, h - 3 * d), 28 * d, 28 * d, Path.Direction.CW);
            PathMeasure m = new PathMeasure(path, true); float len = m.getLength();
            float[] pos = new float[2]; float start = 0, best = Float.MAX_VALUE;
            for (int i = 0; i < 200; i++) { m.getPosTan(len * i / 200f, pos, null); float q = (pos[0]-x)*(pos[0]-x) + (pos[1]-y)*(pos[1]-y); if (q < best) { best = q; start = len * i / 200f; } }
            for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 70; i++) {
                float at = start + s * (len / 2 * e - i * len / 220f); if (s * (at - start) < 0) continue;
                m.getPosTan(((at % len) + len) % len, pos, null); fill(col(i / 12), fade * (1 - i / 70f)); c.drawCircle(pos[0], pos[1], (6 - i / 16f) * d, p); }
            } break;
        case 19: // شفق قطبي
            for (int k = 0; k < 5; k++) { path.reset(); path.moveTo(0, -R * 1.5f);
                for (int i = -20; i <= 20; i++) { float yy = i / 20f * R * 1.5f;
                    path.lineTo((25 + k * 24) * d * e * (1 + .5f * sin(yy / (60 * d) + t * 7 + k)) * (1 - Math.abs(i) / 22f), yy); }
                stroke(col(k), fade * .22f, 26); c.drawPath(path, p); stroke(col(k), fade * .6f, 2); c.drawPath(path, p); }
            break;
        case 20: // شرارات
            glow(c, 0, 0, 70 * d, col(2), fade);
            for (int i = 0; i < 90; i++) { float a = (rnd.nextFloat() - .5f) * 3, v = R * (.4f + rnd.nextFloat() * 1.3f), k = out(t);
                float px = cos(a) * v * k, py = sin(a) * v * k + 90 * d * t * t; stroke(col(i), fade, 2); line(c, px, py, px - cos(a) * 18 * d * (1 - t), py - sin(a) * 18 * d * (1 - t)); }
            break;
        case 21: // ألعاب نارية
            for (int b = 0; b < 4; b++) { float k = clamp((t - b * .14f) / .55f); float cx = (60 + rnd.nextFloat() * 140) * d, cy = (rnd.nextFloat() - .5f) * 340 * d;
                if (k <= 0) continue; for (int i = 0; i < 30; i++) { double a = i * .2094; float r = 85 * d * out(k);
                    fill(col(b), (1 - k)); c.drawCircle(cx + cos(a) * r, cy + sin(a) * r + 30 * d * k * k, 3 * d, p); } }
            break;
        case 22: // غبار النجوم
            for (int i = 0; i < 240; i++) { float a = (rnd.nextFloat() - .5f) * 3.1f, r = R * 1.5f * e * (float) Math.sqrt(rnd.nextFloat());
                fill(col(i), fade * (.5f + .5f * sin(t * 25 + i))); c.drawCircle(cos(a) * r, sin(a) * r, (1 + rnd.nextFloat() * 2) * d, p); }
            break;
        case 23: // نجوم متلألئة
            for (int i = 0; i < 22; i++) { float a = (rnd.nextFloat() - .5f) * 2.8f, r = R * (.2f + rnd.nextFloat()) * e;
                float s = (7 + rnd.nextFloat() * 18) * d * Math.abs(sin(t * 8 + i)); fill(col(i), fade); polygon(c, cos(a) * r, sin(a) * r, s, 4, 0, .22f); }
            break;
        case 24: case 25: case 26: case 29: case 50: case 51: { // جسيمات: فقاعات، قلوب، ثلج، قصاصات، مثلثات، بتلات
            int n = id == 26 ? 55 : id == 29 ? 80 : 30;
            for (int i = 0; i < n; i++) {
                float a = (rnd.nextFloat() - .5f) * 2.8f, v = R * (.3f + rnd.nextFloat() * 1.1f), s = (4 + rnd.nextFloat() * 11) * d;
                float px = cos(a) * v * e, py = sin(a) * v * e;
                c.save(); c.translate(px, py); c.rotate(-angle);   // الجاذبية باتجاه أسفل الشاشة
                if (id == 24) { c.translate(sin(t * 9 + i) * 8 * d, -110 * d * t * t); ring(c, 0, 0, s, col(i), fade, 1.5f); fill(0xFFFFFFFF, fade * .8f); c.drawCircle(-s * .35f, -s * .35f, s * .18f, p); }
                else if (id == 25) { c.translate(0, -90 * d * t * t); fill(col(i), fade); heart(c, 0, 0, s * (.7f + .3f * sin(t * 14 + i))); }
                else if (id == 26) { c.translate(sin(t * 7 + i) * 12 * d, 100 * d * t * t); stroke(0xFFFFFFFF, fade, 1.5f);
                    for (int k = 0; k < 3; k++) { double q = k * 1.047 + t * 3; line(c, -cos(q) * s * .7f, -sin(q) * s * .7f, cos(q) * s * .7f, sin(q) * s * .7f); } }
                else if (id == 29) { c.translate(0, 190 * d * t * t); c.rotate(t * 700 + i * 31); c.scale(1, cos(t * 16 + i)); fill(col(i * 3), fade); c.drawRect(-s * .6f, -s * .35f, s * .6f, s * .35f, p); }
                else if (id == 50) { c.rotate(t * 500 + i * 40); stroke(col(i), fade, 2); polygon(c, 0, 0, s * 1.3f, 3, 0, 1); }
                else { c.translate(sin(t * 6 + i) * 18 * d, 80 * d * t * t); c.rotate(t * 280 + i * 50); fill(col(i % 2 == 0 ? 0 : 2), fade * .85f);
                    path.reset(); path.moveTo(-s, 0); path.quadTo(0, -s, s, 0); path.quadTo(0, s * .55f, -s, 0); c.drawPath(path, p); }
                c.restore();
            } } break;
        case 27: // مطر ضوئي أفقي من الحافة
            for (int i = 0; i < 60; i++) { float yy = (rnd.nextFloat() - .5f) * R * 2.4f, k = clamp(t * 1.7f - rnd.nextFloat() * .6f), xx = R * 1.7f * k;
                stroke(col(i), fade * (1 - k), 2.5f); line(c, Math.max(0, xx - 55 * d), yy, xx, yy); }
            break;
        case 28: // يراعات
            for (int i = 0; i < 28; i++) { float bx = rnd.nextFloat() * R * 1.2f, by = (rnd.nextFloat() - .5f) * R * 2;
                float px = bx * e + sin(t * 7 + i * 2) * 20 * d, py = by * e + cos(t * 6 + i) * 20 * d;
                glow(c, px, py, 17 * d, col(i), fade * (.55f + .45f * sin(t * 18 + i))); }
            break;
        case 30: // برق
            rnd.setSeed((long) (t * 22) + 5); glow(c, 0, 0, 110 * d, col(0), fade);
            for (int i = 0; i < 6; i++) { float a = (i - 2.5f) * .48f, r = R * 1.35f * e; stroke(col(0), fade * .35f, 8);
                long seed = rnd.nextLong(); rnd.setSeed(seed); bolt(c, 0, 0, cos(a) * r, sin(a) * r, 34 * d);
                rnd.setSeed(seed); stroke(0xFFFFFFFF, fade, 1.6f); bolt(c, 0, 0, cos(a) * r, sin(a) * r, 34 * d); }
            break;
        case 31: // بلازما
            for (int i = 0; i < 12; i++) { float a = i * .524f + sin(t * 5 + i), r = R * .8f * e;
                stroke(col(i), fade, 2.5f); path.reset(); path.moveTo(0, 0); path.quadTo(cos(a + sin(t * 17 + i)) * r * .7f, sin(a + sin(t * 17 + i)) * r * .7f, cos(a) * r, sin(a) * r);
                c.drawPath(path, p); glow(c, cos(a) * r, sin(a) * r, 18 * d, col(i), fade); }
            glow(c, 0, 0, 65 * d, col(2), fade); ring(c, 0, 0, R * .8f * e, col(1), fade * .5f, 1.5f); break;
        case 32: // كهرباء الحافة
            rnd.setSeed((long) (t * 28) + 11);
            for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 3; i++) { stroke(col(i), fade * .35f, 7); bolt(c, 6 * d, 0, (6 + i * 9) * d, s * R * 2 * e, 22 * d); stroke(0xFFFFFFFF, fade * .9f, 1); bolt(c, 6 * d, 0, (6 + i * 9) * d, s * R * 2 * e, 22 * d); }
            glow(c, 0, 0, 75 * d, col(0), fade); break;
        case 33: // دوامة
            for (int arm = 0; arm < 4; arm++) for (int i = 0; i < 45; i++) { float k = i / 45f, a = arm * 1.571f + k * 4.5f + t * 8, r = R * k * e;
                fill(col(arm), fade * (1 - k * .7f)); c.drawCircle(cos(a) * r, sin(a) * r, (7 - 5 * k) * d, p); }
            break;
        case 34: // مجرة
            glow(c, 0, 0, R * .45f * e, col(2), fade);
            for (int i = 0; i < 300; i++) { float k = rnd.nextFloat(), a = (i % 2) * 3.1416f + k * 6 + t * 3 + (rnd.nextFloat() - .5f) * .6f, r = R * 1.15f * k * e;
                fill(i % 7 == 0 ? 0xFFFFFFFF : col(i), fade); c.drawCircle(cos(a) * r, sin(a) * r * .65f, (.8f + rnd.nextFloat() * 1.8f) * d, p); }
            break;
        case 35: // ثقب أسود
            for (int i = 0; i < 90; i++) { float a = rnd.nextFloat() * 6.283f + t * 5, r = (35 * d + rnd.nextFloat() * R) * (1 - e * .75f);
                stroke(col(i), fade, 2); arc(c, 0, 0, r, (float) Math.toDegrees(a), 25 + 50 * t); }
            { float r = 52 * d * sin(Math.PI * t); glow(c, 0, 0, r * 2.2f, col(0), fade); fill(0xFF000000, fade); c.drawCircle(0, 0, r, p); ring(c, 0, 0, r, col(2), fade, 2.5f); }
            break;
        case 36: // بوابة بيضوية
            glow(c, 0, 0, R * .8f * e, col(1), fade * .5f);
            for (int i = 0; i < 9; i++) { c.save(); c.scale(.55f, 1); stroke(col(i), fade * .85f, 3);
                float r = (R * (.35f + i * .085f)) * e; arc(c, 0, 0, r, t * (300 + i * 80) + i * 70, 240 - i * 12); c.restore(); }
            break;
        case 37: // مذنبات
            for (int j = 0; j < 7; j++) { float base = (j - 3) * .43f, curve = (rnd.nextFloat() - .5f) * 1.7f, speed = .8f + rnd.nextFloat() * .6f;
                for (int i = 0; i < 22; i++) { float k = clamp(t * 1.45f * speed - i * .018f), a = base + curve * k, r = R * 1.6f * k;
                    fill(col(j), fade * (1 - i / 22f)); c.drawCircle(cos(a) * r, sin(a) * r, (6 - i * .23f) * d, p); } }
            break;
        case 38: // ذرّة
            glow(c, 0, 0, 55 * d, col(2), fade);
            for (int i = 0; i < 3; i++) { c.save(); c.rotate(i * 60 + t * 90); float rx = R * .85f * e, ry = rx * .32f;
                stroke(col(i), fade * .7f, 2); rect.set(-rx, -ry, rx, ry); c.drawOval(rect, p);
                double q = t * 14 + i * 2; glow(c, rx * cos(q), ry * sin(q), 16 * d, col(i), fade); c.restore(); }
            break;
        case 39: // مدارات
            for (int i = 1; i <= 6; i++) { float r = i * 30 * d * e; stroke(col(i), fade * .25f, 1); c.drawCircle(0, 0, r, p);
                double a = t * (13 - i) + i * 1.7; fill(col(i), fade); c.drawCircle(r * cos(a), r * sin(a), (3 + i * .8f) * d, p); }
            break;
        case 40: // حمض نووي
            for (int i = 0; i < 28; i++) { float xx = i * 11 * d; if (xx > R * 1.7f * e) break; float a = i * .45f - t * 11, yy = 42 * d * sin(a);
                stroke(col(2), fade * .35f, 1.5f); line(c, xx, yy, xx, -yy); fill(col(0), fade); c.drawCircle(xx, yy, (3.5f + 2 * cos(a)) * d, p);
                fill(col(1), fade); c.drawCircle(xx, -yy, (3.5f - 2 * cos(a)) * d, p); }
            break;
        case 41: { // خلية نحل
            float s = 24 * d;
            for (int q = 0; q <= 7; q++) for (int r = -9; r <= 9; r++) { float hx = q * s * 1.5f, hy = r * s * 1.732f + (q % 2) * s * .866f;
                float k = 1 - Math.abs((float) Math.hypot(hx, hy) - R * 1.5f * e) / (65 * d); if (k <= 0) continue;
                fill(col(q + r), fade * k * .25f); polygon(c, hx, hy, s * .9f, 6, 0, 1); stroke(col(q + r), fade * k, 2); polygon(c, hx, hy, s * .9f, 6, 0, 1); }
            } break;
        case 42: // مربعات رقمية
            for (int i = 0; i < 70; i++) { float k = clamp(t * 1.5f - rnd.nextFloat() * .5f); float xx = rnd.nextFloat() * R * 1.4f * out(k), yy = (rnd.nextFloat() - .5f) * R * 2 * out(k), s = (4 + rnd.nextFloat() * 14) * d * (1 - k);
                fill(col(i), fade * .85f); c.drawRect(xx - s, yy - s, xx + s, yy + s, p); }
            break;
        case 43: { // مصفوفة نقطية
            float g = 18 * d;
            for (int i = 0; i <= 18; i++) for (int j = -18; j <= 18; j++) { float dist = (float) Math.hypot(i * g, j * g);
                float k = 1 - Math.abs(dist - R * 1.7f * e) / (70 * d); if (k <= 0) continue; fill(col((int) (dist / (60 * d))), fade * k); c.drawCircle(i * g, j * g, 5 * d * k, p); }
            } break;
        case 44: // مطر الشيفرة
            p.setTypeface(Typeface.MONOSPACE);
            for (int row = -11; row <= 11; row++) { float head = R * 2 * clamp(t * 1.6f - rnd.nextFloat() * .55f);
                for (int i = 0; i < 9; i++) { float xx = head - i * 14 * d; if (xx < 0 || head <= 0) continue; fill(i == 0 ? 0xFFFFFFFF : col(0), fade * (1 - i / 9f)); p.setTextSize(13 * d);
                    c.drawText(((row * 31 + i * 7 + (int) (t * 20)) & 1) == 0 ? "0" : "1", xx, row * 17 * d, p); } }
            break;
        case 45: // خلل رقمي
            rnd.setSeed((long) (t * 18) + 3);
            for (int i = 0; i < 38; i++) { float yy = (rnd.nextFloat() - .5f) * R * 2, len = rnd.nextFloat() * R * (1 - Math.abs(yy) / (R * 1.1f)) * 1.5f, th = (1 + rnd.nextFloat() * 9) * d;
                fill(0xFF00FFFF, fade * .55f); c.drawRect(0, yy - 3 * d, len, yy - 3 * d + th, p); fill(0xFFFF00AA, fade * .55f); c.drawRect(0, yy + 3 * d, len * .9f, yy + 3 * d + th, p);
                fill(col(i), fade * .8f); c.drawRect(0, yy, len * .75f, yy + th, p); }
            break;
        case 46: // موجة صوت
            for (int i = -30; i <= 30; i++) { float len = 115 * d * sin(Math.PI * t) * (1 - Math.abs(i) / 32f) * (.3f + .7f * Math.abs(sin(i * .7f + t * 20)));
                stroke(col(Math.abs(i) / 6), fade, 4); line(c, 3 * d, i * 8 * d, 3 * d + len, i * 8 * d); }
            break;
        case 47: // معادل صوتي دائري
            for (int i = 0; i < 48; i++) { double a = -1.57 + i * 3.1416 / 47; float r = 55 * d * e, len = (12 + 80 * Math.abs(sin(i * 1.9f + t * 17))) * d * e;
                stroke(col(i / 6), fade, 4); line(c, cos(a) * r, sin(a) * r, cos(a) * (r + len), sin(a) * (r + len)); }
            glow(c, 0, 0, 55 * d * e, col(0), fade); break;
        case 48: // أمواج جيبية
            for (int k = 0; k < 6; k++) { path.reset(); path.moveTo(0, 0);
                for (int i = 1; i <= 60; i++) { float q = i / 60f; path.lineTo(q * R * 2 * e, sin(q * 10 - t * 14 + k * .8f) * (20 + k * 14) * d * sin(Math.PI * q)); }
                stroke(col(k), fade * .75f, 2.2f); c.drawPath(path, p); }
            break;
        case 49: // بصمة مضيئة
            glow(c, 0, 0, R * .75f, col(1), fade * .35f);
            for (int i = 1; i <= 11; i++) { float r = i * 11 * d, k = clamp(t * 2.4f - i * .09f); stroke(col(i / 4), fade * k, 3);
                for (int s = 0; s < 3; s++) arc(c, 0, 0, r, -90 + s * 63 + rnd.nextFloat() * 15, (36 + rnd.nextFloat() * 18) * k); }
            stroke(0xFFFFFFFF, fade * .9f, 2); { float sx = 125 * d * Math.abs(sin(t * 5)); line(c, sx, -105 * d, sx, 105 * d); }
            break;
        case 52: // زهرة متفتحة
            for (int layer = 2; layer >= 0; layer--) for (int i = 0; i < 10; i++) { c.save(); c.rotate(i * 36 + layer * 18 + t * 50 * (layer - 1));
                float len = (65 + layer * 45) * d * out(t * 1.4f - layer * .12f); path.reset(); path.moveTo(0, 0); path.cubicTo(len * .3f, -len * .33f, len * .85f, -len * .24f, len, 0);
                path.cubicTo(len * .85f, len * .24f, len * .3f, len * .33f, 0, 0); fill(col(layer), fade * .4f); c.drawPath(path, p); stroke(col(layer + 2), fade * .8f, 1.2f); c.drawPath(path, p); c.restore(); }
            break;
        case 53: // ماسة
            for (int i = 0; i < 6; i++) { float k = clamp(t * 1.6f - i * .12f); stroke(col(i), fade * (1 - k * .6f), 3.5f); polygon(c, 0, 0, R * 1.3f * out(k), 4, i % 2 == 0 ? 0 : t, 1); }
            fill(col(2), fade * .7f); polygon(c, 0, 0, 52 * d * sin(Math.PI * t), 4, t * 3, 1); break;
        case 54: // لهب
            for (int i = 0; i < 85; i++) { float life = (rnd.nextFloat() + t * 2.2f) % 1, a = (rnd.nextFloat() - .5f) * 2.3f, r = R * life * e;
                c.save(); c.translate(cos(a) * r, sin(a) * r); c.rotate(-angle);
                glow(c, 0, -80 * d * life * life, (30 - 24 * life) * d, life < .3f ? 0xFFFFE27A : life < .65f ? 0xFFFF8A00 : 0xFFE52B00, fade * (1 - life)); c.restore(); }
            break;
        case 55: // دخان ملون
            for (int i = 0; i < 24; i++) { float a = (rnd.nextFloat() - .5f) * 2.5f, r = R * (.2f + rnd.nextFloat()) * e;
                glow(c, cos(a) * r + sin(t * 4 + i) * 18 * d, sin(a) * r + cos(t * 3 + i) * 18 * d, (28 + 55 * t) * d, col(i), fade * .28f); }
            break;
        case 56: // قزحية العين
            { float r = R * .75f * e; glow(c, 0, 0, r * 1.4f, col(1), fade * .5f);
              for (int i = 0; i < 140; i++) { double a = i * .0449 + sin(t * 3) * .2; stroke(col(i % 3), fade * .8f, 1.3f); float in = r * (.3f + .1f * sin(t * 8)), o = r * (.75f + rnd.nextFloat() * .25f);
                  line(c, cos(a) * in, sin(a) * in, cos(a) * o, sin(a) * o); }
              ring(c, 0, 0, r, col(0), fade, 3); fill(0xFF000000, fade * .85f); c.drawCircle(0, 0, r * (.26f + .08f * sin(t * 8)), p); }
            break;
        case 57: // نجمة خماسية متتالية
            for (int i = 0; i < 7; i++) { float k = clamp(t * 1.6f - i * .1f); stroke(col(i), fade * (1 - k * .7f), 3); polygon(c, 0, 0, R * 1.35f * out(k), 5, k * 2.5f, .45f); }
            break;
        case 58: { // شبكة عصبية
            float[] nx = new float[34], ny = new float[34];
            for (int i = 1; i < 34; i++) { nx[i] = rnd.nextFloat() * R * 1.4f; ny[i] = (rnd.nextFloat() - .5f) * R * 2.2f; }
            float reach = R * 1.8f * e;
            for (int i = 0; i < 34; i++) { if (Math.hypot(nx[i], ny[i]) > reach) continue;
                for (int j = i + 1; j < 34; j++) if (Math.hypot(nx[j], ny[j]) <= reach && Math.hypot(nx[i] - nx[j], ny[i] - ny[j]) < 82 * d) {
                    stroke(col(1), fade * .6f, 1.3f); line(c, nx[i], ny[i], nx[j], ny[j]); float k = (t * 3 + i * .13f) % 1;
                    fill(0xFFFFFFFF, fade); c.drawCircle(nx[i] + (nx[j] - nx[i]) * k, ny[i] + (ny[j] - ny[i]) * k, 2 * d, p); }
                glow(c, nx[i], ny[i], 13 * d, col(i), fade); }
            } break;
        case 59: { // انكسار الزجاج
            float reach = R * 1.5f * out(t * 1.8f); float[] ang = new float[13];
            for (int i = 0; i < 13; i++) ang[i] = -1.57f + i * .2618f + (rnd.nextFloat() - .5f) * .13f;
            stroke(col(2), fade, 1.8f);
            for (int i = 0; i < 13; i++) bolt(c, 0, 0, cos(ang[i]) * reach, sin(ang[i]) * reach, 9 * d);
            for (int ringN = 1; ringN <= 5; ringN++) for (int i = 0; i < 12; i++) { float r = ringN * 45 * d * (.85f + rnd.nextFloat() * .3f); if (r > reach) continue;
                stroke(col(0), fade * .75f, 1.2f); line(c, cos(ang[i]) * r, sin(ang[i]) * r, cos(ang[i + 1]) * r, sin(ang[i + 1]) * r); }
            glow(c, 0, 0, 55 * d, 0xFFFFFFFF, fade * (1 - t)); } break;
        case 60: // أمواج ماء (بديل للأجهزة الأقدم)
            glow(c, 0, 0, R * 1.2f * e, col(0), fade * .25f);
            for (int i = 0; i < 9; i++) { float r = R * 1.6f * e - i * 17 * d; if (r <= 0) break; float a = fade * (1 - i / 9f);
                stroke(col(0), a * .35f, 8); c.drawCircle(0, 0, r, p); stroke(0xFFFFFFFF, a * .75f, 1.6f); c.drawCircle(0, 0, r + 4 * d, p); }
            break;
        case 61: // موجة شفافة (بديل للأجهزة الأقدم)
            for (int i = 0; i < 3; i++) { float k = out(t * 1.2f - i * .13f); if (k <= 0) continue; float r = R * (1.3f - i * .12f) * k, a = clamp((1 - t) / .5f) * (1 - i * .22f);
                stroke(0xFF102040, a * .22f, 7); c.drawCircle(2.5f * d, 3 * d, r, p); stroke(0xFFFFFFFF, a * .7f, 3); c.drawCircle(0, 0, r, p); }
            break;
        default:
            ring(c, 0, 0, R * e, col(0), fade, 4);
        }
        c.restore();
    }
}
