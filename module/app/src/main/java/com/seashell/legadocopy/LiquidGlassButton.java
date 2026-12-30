package com.seashell.legadocopy;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.graphics.Outline;
import android.widget.TextView;

/**
 * v0.8.5 「液态玻璃」清空按钮。
 *
 * 画在按钮自身画布上（不依赖底层壁纸模糊，也不开整窗软件层）：
 *  - 半透明奶白玻璃体（上亮下柔、底部带一点荔枝粉折射色）
 *  - 两团在胶囊内缓慢游走的液态高光 / 粉色折射光斑
 *  - 一道沿斜向缓慢扫过的镜面高光带
 *  - 渐变玻璃描边 + 内缘高光 + 轻微外阴影
 * 约 30fps 重绘，只在按钮 VISIBLE 时运行；淡出 GONE 或退出抄书后自动停，避免常驻耗电。
 */
final class LiquidGlassButton extends TextView {
    private static final long FRAME_MS = 33L;

    private final Paint bodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint blobWhitePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint blobPinkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sweepPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint wavePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint innerRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path pillPath = new Path();
    private final Path wavePath = new Path();
    private final RectF pillRect = new RectF();
    private final RectF rimRect = new RectF();
    private final RectF innerRect = new RectF();
    private final Matrix shaderMatrix = new Matrix();
    private final long startUptime = SystemClock.uptimeMillis();

    private float viewWidth;
    private float viewHeight;
    private float radius;
    private float rimWidth;
    private float innerInset;
    private boolean ticking;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!isAttachedToWindow() || getVisibility() != VISIBLE) {
                ticking = false;
                return;
            }
            invalidate();
            postDelayed(this, FRAME_MS);
        }
    };

    LiquidGlassButton(Context context) {
        super(context);
        setBackground(null);
        setIncludeFontPadding(false);
        setGravity(Gravity.CENTER);
        setMinWidth(0);
        setMinHeight(0);
        setClickable(true);
        setFocusable(false);
        setFocusableInTouchMode(false);
        setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                if (view.getWidth() > 0 && view.getHeight() > 0) {
                    float r = view.getHeight() / 2f;
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), r);
                }
            }
        });
        setElevation(dp(5f));

        // Shaders use a tiny local coordinate space; the per-frame Matrix moves/scales them
        // without allocating a new Shader object every frame.
        blobWhitePaint.setShader(new RadialGradient(0f, 0f, 1f,
                new int[]{0xA6FFFFFF, 0x4DFFFFFF, 0x00FFFFFF},
                new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP));
        blobPinkPaint.setShader(new RadialGradient(0f, 0f, 1f,
                new int[]{0x66FFD3DF, 0x26FFFFFF, 0x00FFFFFF},
                new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        sweepPaint.setShader(new LinearGradient(0f, 0f, 1f, 0f,
                new int[]{0x00FFFFFF, 0x30FFFFFF, 0xA6FFFFFF, 0x40FFFFFF, 0x00FFFFFF},
                new float[]{0f, 0.32f, 0.5f, 0.68f, 1f}, Shader.TileMode.CLAMP));
        wavePaint.setStyle(Paint.Style.STROKE);
        wavePaint.setStrokeCap(Paint.Cap.ROUND);
        wavePaint.setColor(0x66FFFFFF);
        wavePaint.setStrokeWidth(dp(1.4f));

        rimPaint.setStyle(Paint.Style.STROKE);
        innerRimPaint.setStyle(Paint.Style.STROKE);
        pressPaint.setColor(0x33FFFFFF);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        viewWidth = w;
        viewHeight = h;
        if (w <= 0 || h <= 0) return;
        radius = h / 2f;
        pillRect.set(0f, 0f, w, h);
        pillPath.reset();
        pillPath.addRoundRect(pillRect, radius, radius, Path.Direction.CW);

        bodyPaint.setShader(new LinearGradient(0f, 0f, 0f, h,
                new int[]{0xD9FFFFFF, 0x94FFFFFF, 0x5EFFFFFF, 0x42FFE1E9},
                new float[]{0f, 0.36f, 0.72f, 1f}, Shader.TileMode.CLAMP));

        rimWidth = dp(1.4f);
        rimPaint.setStrokeWidth(rimWidth);
        rimRect.set(rimWidth / 2f, rimWidth / 2f, w - rimWidth / 2f, h - rimWidth / 2f);
        rimPaint.setShader(new LinearGradient(0f, 0f, w * 0.85f, h,
                new int[]{0xF2FFFFFF, 0x99FFFFFF, 0x55B88E9A, 0x77FFFFFF},
                new float[]{0f, 0.30f, 0.72f, 1f}, Shader.TileMode.CLAMP));

        innerInset = dp(2.6f);
        innerRimPaint.setStrokeWidth(dp(1f));
        innerRect.set(innerInset, innerInset, w - innerInset, h - innerInset);
        innerRimPaint.setShader(new LinearGradient(0f, 0f, 0f, h,
                new int[]{0xCCFFFFFF, 0x00FFFFFF, 0x66FFFFFF},
                new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));

        invalidateOutline();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        startTicking();
    }

    @Override
    protected void onDetachedFromWindow() {
        stopTicking();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        if (visibility == VISIBLE) startTicking();
        else stopTicking();
    }

    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        invalidate();
    }

    private void startTicking() {
        if (ticking || getVisibility() != VISIBLE || !isAttachedToWindow()) return;
        ticking = true;
        postDelayed(tick, FRAME_MS);
    }

    private void stopTicking() {
        ticking = false;
        removeCallbacks(tick);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (viewWidth <= 0f || viewHeight <= 0f) {
            super.onDraw(canvas);
            return;
        }
        float t = (SystemClock.uptimeMillis() - startUptime) / 1000f;
        float w = viewWidth;
        float h = viewHeight;

        // 1. Milky glass body.
        canvas.drawRoundRect(pillRect, radius, radius, bodyPaint);

        // 2. Liquid refraction blobs + moving specular ribbon, clipped to the pill.
        canvas.save();
        canvas.clipPath(pillPath);

        float cx1 = w * (0.23f + 0.10f * (float) Math.sin(t * 0.85f));
        float cy1 = h * (0.34f + 0.22f * (float) Math.cos(t * 0.68f));
        drawBlob(canvas, blobWhitePaint, cx1, cy1, h * 1.35f);

        float cx2 = w * (0.73f + 0.12f * (float) Math.cos(t * 0.72f + 1.1f));
        float cy2 = h * (0.68f + 0.18f * (float) Math.sin(t * 0.60f + 0.7f));
        drawBlob(canvas, blobPinkPaint, cx2, cy2, h * 1.18f);

        // A slow, gently wobbling inner highlight like the surface meniscus of liquid.
        float wy = h * 0.30f + h * 0.09f * (float) Math.sin(t * 0.9f);
        wavePath.reset();
        wavePath.moveTo(w * 0.05f, wy);
        wavePath.cubicTo(w * 0.30f, wy - h * 0.16f * (float) Math.cos(t * 0.75f),
                w * 0.62f, wy + h * 0.16f * (float) Math.sin(t * 0.82f + 0.5f),
                w * 0.95f, wy - h * 0.04f);
        canvas.drawPath(wavePath, wavePaint);

        // Diagonal glossy sweep crossing the capsule roughly every 3.3s.
        float travel = w + h * 3f;
        float pos = (t * 0.30f) % 1f;
        float sweepCx = -h * 1.5f + pos * travel;
        float bandHalf = h * 1.05f;
        shaderMatrix.reset();
        shaderMatrix.postScale(bandHalf, 1f);
        shaderMatrix.postTranslate(sweepCx - bandHalf, 0f);
        sweepPaint.getShader().setLocalMatrix(shaderMatrix);
        canvas.save();
        canvas.rotate(-16f, w / 2f, h / 2f);
        canvas.drawRect(-w, -h, w * 2f, h * 2f, sweepPaint);
        canvas.restore();

        canvas.restore();

        // 3. Glass rim (gradient white -> mauve) + inner top/bottom refraction line.
        canvas.drawRoundRect(rimRect, radius - rimWidth / 2f, radius - rimWidth / 2f, rimPaint);
        canvas.drawRoundRect(innerRect, radius - innerInset, radius - innerInset, innerRimPaint);

        // 4. Touch feedback flash.
        if (isPressed()) canvas.drawRoundRect(pillRect, radius, radius, pressPaint);

        super.onDraw(canvas);
    }

    private void drawBlob(Canvas canvas, Paint paint, float cx, float cy, float r) {
        shaderMatrix.reset();
        shaderMatrix.postScale(r, r);
        shaderMatrix.postTranslate(cx, cy);
        paint.getShader().setLocalMatrix(shaderMatrix);
        canvas.drawCircle(cx, cy, r, paint);
    }
}
