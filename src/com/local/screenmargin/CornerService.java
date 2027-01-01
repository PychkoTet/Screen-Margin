package com.local.screenmargin;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws four black, smoothed corners over the picture, above the status and
 * navigation bars. An accessibility service is used only because its overlay
 * may cover the system bars; it reads nothing from the screen.
 */
public class CornerService extends AccessibilityService
        implements SharedPreferences.OnSharedPreferenceChangeListener {
    private final List<View> corners = new ArrayList<>();
    private SharedPreferences prefs;

    @Override
    protected void onServiceConnected() {
        prefs = getSharedPreferences("margin", MODE_PRIVATE);
        prefs.registerOnSharedPreferenceChangeListener(this);
        draw();
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences p, String key) {
        if ("r".equals(key)) {
            draw();
        }
    }

    private void draw() {
        remove();
        int r = prefs.getInt("r", 0);
        if (r <= 0) {
            return;
        }
        int[] gravity = {Gravity.TOP | Gravity.LEFT, Gravity.TOP | Gravity.RIGHT,
                Gravity.BOTTOM | Gravity.RIGHT, Gravity.BOTTOM | Gravity.LEFT};
        WindowManager wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        for (int i = 0; i < 4; i++) {
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(r, r,
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                            | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT);
            lp.gravity = gravity[i];
            if (Build.VERSION.SDK_INT >= 30) {
                lp.setFitInsetsTypes(0);
                lp.layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
            } else {
                lp.layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            }
            View v = new Corner(this, i * 90);
            wm.addView(v, lp);
            corners.add(v);
        }
    }

    private void remove() {
        WindowManager wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        for (View v : corners) {
            wm.removeView(v);
        }
        corners.clear();
    }

    @Override
    public void onDestroy() {
        if (prefs != null) {
            prefs.unregisterOnSharedPreferenceChangeListener(this);
        }
        remove();
        super.onDestroy();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
    }

    @Override
    public void onInterrupt() {
    }

    /** One corner: a black square minus a quarter circle, turned into place. */
    private static final class Corner extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int angle;

        Corner(Context c, int angle) {
            super(c);
            this.angle = angle;
            paint.setColor(Color.BLACK);
        }

        @Override
        protected void onDraw(Canvas c) {
            float r = getWidth();
            Path p = new Path();
            p.moveTo(0, 0);
            p.lineTo(r, 0);
            p.arcTo(new RectF(0, 0, 2 * r, 2 * r), 270, -90);
            p.close();
            c.rotate(angle, r / 2, r / 2);
            c.drawPath(p, paint);
        }
    }
}
