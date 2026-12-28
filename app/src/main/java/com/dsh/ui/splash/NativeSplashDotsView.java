package com.dsh.ui.splash;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.LinearInterpolator;

import com.dsh.R;

/**
 * Remastered native splash loading view.
 * Renders an ambient accent-tinted radial glow, a glassmorphic rounded logo badge,
 * the DeepSeek wordmark, and a smooth animated accent progress pill.
 */
public class NativeSplashDotsView extends View {

    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint badgeFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint badgeStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint logoPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private ValueAnimator entranceAnimator;
    private ValueAnimator pulseAnimator;
    private ValueAnimator progressAnimator;

    private float density;
    private float badgeSizePx;
    private float badgeRadiusPx;
    private float logoSizePx;
    private float trackWidthPx;
    private float trackHeightPx;
    private float glowRadiusPx;

    private Bitmap logoBitmap;
    private float entranceProgress = 0f;
    private float pulsePhase = 0.5f;
    private float progressPhase = 0f;

    private boolean isDark = true;
    private int accentColor = 0xFF4D6BFE;
    private boolean smoothAnimations = true;

    public NativeSplashDotsView(Context context) {
        super(context);
        init();
    }

    public NativeSplashDotsView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public NativeSplashDotsView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        density = getResources().getDisplayMetrics().density;
        badgeSizePx = 76f * density;
        badgeRadiusPx = 22f * density;
        logoSizePx = 44f * density;
        trackWidthPx = 184f * density;
        trackHeightPx = 4.5f * density;
        glowRadiusPx = 112f * density;

        badgeStrokePaint.setStyle(Paint.Style.STROKE);
        badgeStrokePaint.setStrokeWidth(1.1f * density);

        titlePaint.setTextAlign(Paint.Align.CENTER);
        titlePaint.setTextSize(22f * density);
        titlePaint.setLetterSpacing(-0.02f);
        titlePaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));

        updateStylePaints();

        try {
            logoBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.splash_logo);
        } catch (Throwable ignored) {
        }
    }

    public void setDotColor(int color) {
        isDark = (color == Color.WHITE);
        updateStylePaints();
        invalidate();
    }

    public void setDark(boolean dark) {
        isDark = dark;
        updateStylePaints();
        invalidate();
    }

    public void setAccentColor(int color) {
        accentColor = color;
        updateStylePaints();
        invalidate();
    }

    public void setSmoothAnimations(boolean enabled) {
        smoothAnimations = enabled;
        if (getVisibility() == VISIBLE && isAttachedToWindow()) {
            startAnimation();
        }
        invalidate();
    }

    private void updateStylePaints() {
        int r = Color.red(accentColor);
        int g = Color.green(accentColor);
        int b = Color.blue(accentColor);

        if (isDark) {
            badgeFillPaint.setColor(Color.argb(38, Math.min(255, r + 40), Math.min(255, g + 40), Math.min(255, b + 40)));
            badgeStrokePaint.setColor(Color.argb(72, 255, 255, 255));
            titlePaint.setColor(0xFFF3F4F6);
            trackPaint.setColor(Color.argb(38, 255, 255, 255));
        } else {
            badgeFillPaint.setColor(Color.argb(26, r, g, b));
            badgeStrokePaint.setColor(Color.argb(46, r, g, b));
            titlePaint.setColor(0xFF0F1115);
            trackPaint.setColor(Color.argb(28, 15, 17, 21));
        }

        int brightAccent = blendWithWhite(accentColor, isDark ? 0.22f : 0.0f);
        logoPaint.setColorFilter(new PorterDuffColorFilter(brightAccent, PorterDuff.Mode.SRC_IN));
    }

    private static int blendWithWhite(int color, float ratio) {
        int r = Math.round(Color.red(color) + (255 - Color.red(color)) * ratio);
        int g = Math.round(Color.green(color) + (255 - Color.green(color)) * ratio);
        int b = Math.round(Color.blue(color) + (255 - Color.blue(color)) * ratio);
        return Color.rgb(Math.min(255, r), Math.min(255, g), Math.min(255, b));
    }

    public void startAnimation() {
        stopAnimation();

        if (!smoothAnimations) {
            entranceProgress = 1f;
            pulsePhase = 0.7f;
            progressPhase = 0.35f;
            invalidate();
            return;
        }

        entranceAnimator = ValueAnimator.ofFloat(0f, 1f);
        entranceAnimator.setDuration(480);
        entranceAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        entranceAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                entranceProgress = (float) animation.getAnimatedValue();
                invalidate();
            }
        });

        pulseAnimator = ValueAnimator.ofFloat(0f, 1f);
        pulseAnimator.setDuration(2400);
        pulseAnimator.setRepeatCount(ValueAnimator.INFINITE);
        pulseAnimator.setRepeatMode(ValueAnimator.REVERSE);
        pulseAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        pulseAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                pulsePhase = (float) animation.getAnimatedValue();
                invalidate();
            }
        });

        progressAnimator = ValueAnimator.ofFloat(0f, 1f);
        progressAnimator.setDuration(1550);
        progressAnimator.setRepeatCount(ValueAnimator.INFINITE);
        progressAnimator.setInterpolator(new LinearInterpolator());
        progressAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                progressPhase = (float) animation.getAnimatedValue();
                invalidate();
            }
        });

        entranceAnimator.start();
        pulseAnimator.start();
        progressAnimator.start();
    }

    public void stopAnimation() {
        if (entranceAnimator != null) {
            entranceAnimator.cancel();
            entranceAnimator = null;
        }
        if (pulseAnimator != null) {
            pulseAnimator.cancel();
            pulseAnimator = null;
        }
        if (progressAnimator != null) {
            progressAnimator.cancel();
            progressAnimator = null;
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (getVisibility() == VISIBLE) {
            startAnimation();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        stopAnimation();
    }

    @Override
    protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        if (visibility == VISIBLE) {
            startAnimation();
        } else {
            stopAnimation();
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int desiredWidth = (int) Math.ceil(Math.max(glowRadiusPx * 2f, trackWidthPx + 48f * density));
        int desiredHeight = (int) Math.ceil(228f * density);
        setMeasuredDimension(
                resolveSize(desiredWidth, widthMeasureSpec),
                resolveSize(desiredHeight, heightMeasureSpec)
        );
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float cx = getWidth() / 2f;
        float badgeCy = 84f * density;
        float alphaFactor = Math.max(0f, Math.min(1f, entranceProgress));
        float scaleFactor = 0.94f + 0.06f * alphaFactor;

        canvas.save();
        canvas.scale(scaleFactor, scaleFactor, cx, badgeCy);

        // 1. Soft radial accent ambient glow behind badge
        int r = Color.red(accentColor);
        int g = Color.green(accentColor);
        int b = Color.blue(accentColor);
        float glowAlpha = (isDark ? (0.18f + 0.10f * pulsePhase) : (0.11f + 0.06f * pulsePhase)) * alphaFactor;
        float dynamicGlowRadius = glowRadiusPx * (0.95f + 0.07f * pulsePhase);
        glowPaint.setShader(new RadialGradient(
                cx, badgeCy, dynamicGlowRadius,
                new int[] {
                        Color.argb(Math.round(255 * glowAlpha), r, g, b),
                        Color.argb(Math.round(255 * glowAlpha * 0.35f), r, g, b),
                        Color.argb(0, r, g, b)
                },
                new float[] { 0f, 0.55f, 1f },
                Shader.TileMode.CLAMP
        ));
        canvas.drawCircle(cx, badgeCy, dynamicGlowRadius, glowPaint);

        // 2. Glassmorphic rounded badge
        float halfBadge = badgeSizePx / 2f;
        RectF badgeRect = new RectF(cx - halfBadge, badgeCy - halfBadge, cx + halfBadge, badgeCy + halfBadge);
        int fillBaseAlpha = isDark ? 42 : 28;
        int strokeBaseAlpha = isDark ? 72 : 48;
        badgeFillPaint.setAlpha(Math.round(fillBaseAlpha * alphaFactor));
        badgeStrokePaint.setAlpha(Math.round(strokeBaseAlpha * alphaFactor));
        canvas.drawRoundRect(badgeRect, badgeRadiusPx, badgeRadiusPx, badgeFillPaint);
        canvas.drawRoundRect(badgeRect, badgeRadiusPx, badgeRadiusPx, badgeStrokePaint);

        // 3. Breathing DeepSeek logo emblem
        if (logoBitmap != null && !logoBitmap.isRecycled()) {
            float breathScale = 0.97f + 0.045f * pulsePhase;
            float halfLogo = (logoSizePx * breathScale) / 2f;
            RectF logoRect = new RectF(cx - halfLogo, badgeCy - halfLogo, cx + halfLogo, badgeCy + halfLogo);
            float logoAlpha = alphaFactor * (0.86f + 0.14f * pulsePhase);
            logoPaint.setAlpha(Math.round(255 * logoAlpha));
            canvas.drawBitmap(logoBitmap, null, logoRect, logoPaint);
        }

        canvas.restore();

        // 4. Wordmark
        float titleY = badgeCy + halfBadge + 38f * density;
        titlePaint.setAlpha(Math.round(255 * alphaFactor));
        canvas.drawText("DeepSeek", cx, titleY, titlePaint);

        // 5. Indeterminate glowing progress pill
        float trackTop = titleY + 26f * density;
        float trackLeft = cx - trackWidthPx / 2f;
        float trackRight = cx + trackWidthPx / 2f;
        float trackRadius = trackHeightPx / 2f;
        RectF trackRect = new RectF(trackLeft, trackTop, trackRight, trackTop + trackHeightPx);
        trackPaint.setAlpha(Math.round((isDark ? 38 : 26) * alphaFactor));
        canvas.drawRoundRect(trackRect, trackRadius, trackRadius, trackPaint);

        // Smooth eased gliding bar clipped inside the rounded track
        float segWidth = trackWidthPx * 0.40f;
        float eased = (float) (0.5 - 0.5 * Math.cos(progressPhase * Math.PI * 2.0));
        float travel = trackWidthPx - segWidth;
        float barLeft = trackLeft + travel * eased;
        float barRight = barLeft + segWidth;

        int accentBright = blendWithWhite(accentColor, 0.34f);
        progressPaint.setShader(new LinearGradient(
                barLeft, trackTop, barRight, trackTop,
                new int[] { accentColor, accentBright, accentColor },
                new float[] { 0f, 0.5f, 1f },
                Shader.TileMode.CLAMP
        ));
        progressPaint.setAlpha(Math.round(255 * alphaFactor));
        RectF barRect = new RectF(barLeft, trackTop, barRight, trackTop + trackHeightPx);
        canvas.drawRoundRect(barRect, trackRadius, trackRadius, progressPaint);
    }
}
