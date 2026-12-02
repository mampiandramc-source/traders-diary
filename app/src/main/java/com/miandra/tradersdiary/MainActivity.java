package com.miandra.tradersdiary;

import android.app.Activity;
import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Bundle;
import android.view.View;
import android.view.animation.LinearInterpolator;

public class MainActivity extends Activity {
    private static final int BG = Color.rgb(10, 17, 22);
    private SplashView splash;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(0);
        splash = new SplashView();
        setContentView(splash);
        splash.postDelayed(() -> splash.finishAnimation(), 4000);
    }

    @Override
    protected void onDestroy() {
        if (splash != null) splash.stopAnimation();
        super.onDestroy();
    }

    private final class SplashView extends View {
        private final Bitmap logo;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint logoPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final RectF logoRect = new RectF();
        private final float density = getResources().getDisplayMetrics().density;
        private ValueAnimator animator;
        private float progress = 0f;
        private boolean finished = false;

        SplashView() {
            super(MainActivity.this);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            logo = BitmapFactory.decodeResource(getResources(), R.drawable.traders_diary_logo);
            setBackgroundColor(BG);
            animator = ValueAnimator.ofFloat(0f, 1f);
            animator.setDuration(2600);
            animator.setRepeatCount(ValueAnimator.INFINITE);
            animator.setInterpolator(new LinearInterpolator());
            animator.addUpdateListener(a -> {
                progress = (float) a.getAnimatedValue();
                invalidate();
            });
            animator.start();
        }

        void finishAnimation() {
            finished = true;
            stopAnimation();
            invalidate();
        }

        void stopAnimation() {
            if (animator != null) {
                animator.cancel();
                animator = null;
            }
        }

        private float dp(float v) { return v * density; }

        @Override
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;

            // Deep blue-black cinematic background.
            p.setShader(new LinearGradient(0, 0, w * .75f, h, 0xFF17232B, BG, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, p);
            p.setShader(null);

            // Large translucent diagonal panels.
            p.setColor(0x182E4655);
            Path panel = new Path();
            panel.moveTo(0, 0); panel.lineTo(w * .43f, 0);
            panel.lineTo(0, h * .36f); panel.close();
            c.drawPath(panel, p);
            p.setColor(0x102B3E4B);
            panel.reset();
            panel.moveTo(w, h); panel.lineTo(w * .58f, h);
            panel.lineTo(w, h * .70f); panel.close();
            c.drawPath(panel, p);

            // Fine diagonal architectural lines with a slow travelling highlight.
            p.setStrokeWidth(dp(1f));
            for (int i = -2; i < 7; i++) {
                float x = i * w * .23f + progress * w * .12f;
                p.setColor(0x243B5968);
                c.drawLine(x, 0, x - h * .48f, h, p);
            }
            p.setColor(0x182D4552);
            c.drawLine(0, h * .38f, w, h * .38f, p);
            c.drawLine(0, h * .62f, w, h * .62f, p);

            // Faint trading chart grid.
            p.setColor(0x172F4853);
            p.setStrokeWidth(dp(1f));
            for (int i = 1; i < 5; i++) {
                float y = h * (.36f + i * .055f);
                c.drawLine(w * .10f, y, w * .90f, y, p);
            }
            for (int i = 1; i < 7; i++) {
                float x = w * (.12f + i * .12f);
                c.drawLine(x, h * .36f, x, h * .64f, p);
            }

            // Very subtle candlestick silhouettes behind the brand.
            float[] heights = {.12f, .18f, .15f, .23f, .20f, .27f, .24f, .31f, .28f, .35f, .32f};
            for (int i = 0; i < heights.length; i++) {
                float x = w * (.17f + i * .066f);
                float base = h * .60f;
                float top = base - h * heights[i];
                p.setColor(i % 3 == 0 ? 0x163A6872 : 0x163D4B5A);
                p.setStrokeWidth(dp(1.2f));
                c.drawLine(x, top - dp(12), x, base + dp(10), p);
                p.setColor(0x1E51616D);
                c.drawRoundRect(x - dp(4), top, x + dp(4), base - dp(5), dp(3), dp(3), p);
            }

            // Soft moving diagonal light streaks.
            if (!finished) {
                for (int i = 0; i < 3; i++) {
                    float shift = (progress + i * .34f) % 1f;
                    float x = shift * (w + h * .55f) - h * .25f;
                    p.setShader(new LinearGradient(x, 0, x - h * .18f, h * .30f,
                            new int[]{0x00000000, 0x183E6070, 0x00000000},
                            null, Shader.TileMode.CLAMP));
                    c.drawRect(x - h * .10f, 0, x + h * .10f, h * .72f, p);
                    p.setShader(null);
                }
            }

            // Brand logo, centered and kept perfectly still.
            if (logo != null) {
                float side = Math.min(w * .88f, h * .48f);
                float left = (w - side) / 2f;
                float top = (h - side) / 2f;
                logoRect.set(left, top, left + side, top + side);
                c.drawBitmap(logo, null, logoRect, logoPaint);
            }

            // Bright blue-white flare travelling below the logo.
            if (!finished) {
                float center = w * (.12f + progress * .76f);
                float y = h * .565f;
                p.setShader(new LinearGradient(center - w * .18f, y, center + w * .18f, y,
                        new int[]{0x00000000, 0x334A9CCB, 0xDDF0FAFF, 0x334A9CCB, 0x00000000},
                        new float[]{0f, .35f, .5f, .65f, 1f}, Shader.TileMode.CLAMP));
                c.drawRect(center - w * .20f, y - dp(1), center + w * .20f, y + dp(1), p);
                p.setShader(null);
                p.setColor(0x884ABCEB);
                p.setShadowLayer(dp(13), 0, 0, 0xFF4ABCEB);
                c.drawCircle(center, y, dp(2.2f), p);
                p.clearShadowLayer();
            }

            // Green upward and red downward market signals.
            float pulse = finished ? .35f : (float)(.55f + .45f * Math.sin(progress * Math.PI * 2));
            drawTriangle(c, w * .88f, h * .375f, dp(8), true, (int)(pulse * 210));
            drawTriangle(c, w * .12f, h * .625f, dp(8), false, (int)(pulse * 210));
        }

        private void drawTriangle(Canvas c, float x, float y, float size, boolean up, int alpha) {
            Path t = new Path();
            if (up) {
                t.moveTo(x, y - size); t.lineTo(x - size, y + size); t.lineTo(x + size, y + size);
            } else {
                t.moveTo(x, y + size); t.lineTo(x - size, y - size); t.lineTo(x + size, y - size);
            }
            t.close();
            int color = up ? Color.rgb(31, 224, 164) : Color.rgb(255, 72, 78);
            p.setColor((Math.max(0, Math.min(255, alpha)) << 24) | (color & 0x00FFFFFF));
            p.setShadowLayer(dp(9), 0, 0, color);
            c.drawPath(t, p);
            p.clearShadowLayer();
        }
    }
}
