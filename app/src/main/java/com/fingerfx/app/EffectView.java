package com.fingerfx.app;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.view.Surface;
import android.view.View;
import android.view.animation.LinearInterpolator;

class EffectView extends View {
    private final Prefs prefs;
    private final Effects fx;
    private final int id;
    private final Runnable done;
    private ValueAnimator anim;
    private float t;

    EffectView(Context c, Prefs p, int effect, Runnable onDone) {
        super(c);
        prefs = p; id = effect; done = onDone;
        fx = new Effects(p.color(), c.getResources().getDisplayMetrics().density * p.size() / 100f);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(prefs.duration());
        anim.setInterpolator(new LinearInterpolator());
        anim.addUpdateListener(a -> { t = (float) a.getAnimatedValue(); invalidate(); });
        anim.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator a) { post(done); }
        });
        anim.start();
    }

    @Override protected void onDetachedFromWindow() {
        if (anim != null) { anim.removeAllListeners(); anim.cancel(); }
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), p = prefs.position() / 100f;
        // موضع المستشعر الفعلي على جسم الجوال، حتى لو الشاشة مقلوبة بالعرض
        int rot = getDisplay() == null ? Surface.ROTATION_0 : getDisplay().getRotation();
        float u = prefs.left() ? 0f : 1f, v = p;   // إحداثيات بالوضع الطولي
        float x, y, angle;                          // angle: اتجاه داخل الشاشة
        if (rot == Surface.ROTATION_90)       { x = v * w;       y = (1 - u) * h; angle = u == 1 ? 90 : -90; }
        else if (rot == Surface.ROTATION_270) { x = (1 - v) * w; y = u * h;       angle = u == 1 ? -90 : 90; }
        else if (rot == Surface.ROTATION_180) { x = (1 - u) * w; y = (1 - v) * h; angle = u == 1 ? 0 : 180; }
        else                                  { x = u * w;       y = v * h;       angle = u == 1 ? 180 : 0; }
        int saved = c.save();
        try { fx.draw(c, id, t, x, y, angle, w, h); }
        catch (RuntimeException e) { prefs.crash("Effect " + (id + 1) + ": " + e); }
        finally { c.restoreToCount(saved); }
        if (fx.shaderError != null) { prefs.crash("Shader: " + fx.shaderError); fx.shaderError = null; }
    }
}
