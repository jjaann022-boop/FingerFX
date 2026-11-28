package com.fingerfx.app;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;

/** Still frame of an effect for the gallery cards. */
class ThumbView extends View {
    private int id, color = -1;
    private Effects fx;

    ThumbView(Context c) { super(c); }

    void set(int effect, int newColor) {
        if (newColor != color) { color = newColor; fx = null; }
        id = effect;
        invalidate();
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) { fx = null; }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        if (fx == null) fx = new Effects(color, w / 240f);
        c.save();
        c.clipRect(0, 0, w, h);
        fx.draw(c, id, .42f, w, h / 2f, 180, w, h);
        c.restore();
    }
}
