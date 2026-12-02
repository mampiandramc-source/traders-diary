package com.miandra.tradersdiary;

import android.app.Activity;
import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Bundle;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

public class MainActivity extends Activity {
    private static final int BACKGROUND = Color.rgb(17, 19, 22);
    private SplashView splashView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(BACKGROUND);
        getWindow().setNavigationBarColor(BACKGROUND);
        splashView = new SplashView();
        setContentView(splashView);

        splashView.postDelayed(() -> {
            splashView.showLogo = false;
            splashView.invalidate();
        }, 4000);
    }

    private final class SplashView extends View {
        private final Bitmap logo;
        private final Paint logoPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint shinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF logoBounds = new RectF();
        private float shinePosition = -0.9f;
        private boolean showLogo = true;

        SplashView() {
            super(MainActivity.this);
            setBackgroundColor(BACKGROUND);
            logo = BitmapFactory.decodeResource(getResources(), R.drawable.traders_diary_logo);
            ValueAnimator animator = ValueAnimator.ofFloat(-0.9f, 1.9f);
            animator.setStartDelay(450);
            animator.setDuration(1450);
            animator.setInterpolator(new DecelerateInterpolator());
            animator.addUpdateListener(animation -> {
                shinePosition = (float) animation.getAnimatedValue();
                invalidate();
            });
            animator.start();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (!showLogo || logo == null) return;

            float side = Math.min(getWidth() * 0.78f, getHeight() * 0.78f);
            float left = (getWidth() - side) / 2f;
            float top = (getHeight() - side) / 2f;
            logoBounds.set(left, top, left + side, top + side);

            canvas.drawBitmap(logo, null, logoBounds, logoPaint);

            float centerX = left + ((shinePosition + 1f) / 2f) * side;
            shinePaint.setShader(new LinearGradient(
                centerX - side * 0.22f, top,
                centerX + side * 0.22f, top + side,
                new int[] { Color.TRANSPARENT, 0x46FFFFFF, Color.TRANSPARENT },
                new float[] { 0f, 0.5f, 1f },
                Shader.TileMode.CLAMP
            ));
            shinePaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP));
            canvas.drawBitmap(logo, null, logoBounds, shinePaint);
            shinePaint.setXfermode(null);
            shinePaint.setShader(null);
        }
    }
}
