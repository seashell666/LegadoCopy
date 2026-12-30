package com.seashell.legadocopy;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;

/**
 * v0.9.0 液态玻璃清空按钮 —— 按贝壳 2026-12-31 补充要求重做：
 *  「要的是水滴流动态的玻璃感觉，静止时是一块干净清透的水玻璃，不要底下模糊高斯玻璃那种五颜六色的变化；
 *   只有在动的时候（进入出现、手指按住/拖动）才有水花、水波流动。」
 *
 * 四套风格对应四个开源仓库的水玻璃审美，由 Vox 私有目录 legado_copy/glass_style（1..4）切换：
 *  1 = 音璃（WhiteMoon319/Yinli，miuix/Kyant0）：奶雾水膜玻璃 + 双峰 Bloom 边；按下来自指尖的柔白水波。
 *  2 = 黑盒（sjtt2/HeyBox-LiquidGlass，QWEA0）：清透水珠玻璃 + SDF 折光厚边/色散缘；按压时水珠鼓起、棱边泛彩水波。
 *  3 = 微信（liuran001/WeChat-LiquidGlass，KernelSU）：清晶玻璃 + 40% 奶白洗色 + 细锐白 Bloom 边；按压中心径向光晕水波。
 *  4 = Doula（io.github.jhihhe.doula liquidtab）：暖奶油景深玻璃 + 双光源珍珠描边；按压时暖金水波。
 *
 * 静止时零重绘（不跑 30fps、不耗电）；进入约 0.85 秒的水珠落定水波结束后停 tick，手指按下/拖动时恢复，
 * 松手约 0.2 秒内波纹收掉后再次停 tick。淡出 GONE 由外层 ViewPropertyAnimator 负责，不占 tick。
 */
final class LiquidGlassButton extends TextView {
    private static final long FRAME_MS = 33L;
    private static final long ENTRY_MS = 850L;
    private static final long RIPPLE_MS = 680L;

    static final int STYLE_YINLI = 1;
    static final int STYLE_HEYBOX = 2;
    static final int STYLE_WECHAT = 3;
    static final int STYLE_DOULA = 4;
    private static final int DEFAULT_STYLE = STYLE_YINLI;

    private final int style;
    private final Paint bodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint innerLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint topSheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bottomShadePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint innerGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rippleWhitePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rippleDarkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glintSoftPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glintSharpPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glintWarmPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rippleWarmPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pressWashPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Path pillPath = new Path();
    private final RectF pillRect = new RectF();
    private final RectF ovalRect = new RectF();
    private final RectF rimRect = new RectF();
    private final RectF innerRect = new RectF();
    private final Matrix shaderMatrix = new Matrix();

    private float viewWidth;
    private float viewHeight;
    private float radius;
    private long motionStart = -1L;
    private long rippleStart = 0L;
    private long impactStart = 0L;
    private boolean ticking;
    private boolean touchActive;
    private float touchX;
    private float touchY;
    private float followX;
    private float pressProgress;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!isAttachedToWindow() || getVisibility() != VISIBLE) {
                ticking = false;
                return;
            }
            long now = SystemClock.uptimeMillis();
            boolean need = entryProgress(now) < 1f;
            float target = touchActive ? 1f : 0f;
            pressProgress += (target - pressProgress) * 0.30f;
            if (Math.abs(target - pressProgress) > 0.015f) {
                need = true;
            } else {
                pressProgress = target;
            }
            float dx = touchX - followX;
            followX += dx * 0.38f;
            if (touchActive && Math.abs(dx) > 0.5f) need = true;
            if (touchActive || (now - impactStart) < 620L) need = true;
            invalidate();
            if (need) {
                postDelayed(this, FRAME_MS);
            } else {
                ticking = false;
            }
        }
    };

    LiquidGlassButton(Context context) {
        super(context);
        style = readStyle(context);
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
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), view.getHeight() / 2f);
                }
            }
        });
        // Clean custom rims; no default grey elevation halo.
        setElevation(0f);

        // Soft ring for ripples: transparent center -> bright band -> transparent.
        rippleWhitePaint.setShader(new RadialGradient(0f, 0f, 1f,
                new int[]{0x00FFFFFF, 0x00FFFFFF, 0xFFFFFFFF, 0x80FFFFFF, 0x00FFFFFF},
                new float[]{0f, 0.70f, 0.82f, 0.89f, 1f}, Shader.TileMode.CLAMP));
        rippleDarkPaint.setShader(new RadialGradient(0f, 0f, 1f,
                new int[]{0x009C4A62, 0x009C4A62, 0xAA9C4A62, 0x339C4A62, 0x009C4A62},
                new float[]{0f, 0.72f, 0.84f, 0.92f, 1f}, Shader.TileMode.CLAMP));
        rippleWarmPaint.setShader(new RadialGradient(0f, 0f, 1f,
                new int[]{0x00FFEDD9, 0x00FFEDD9, 0xFFFFF4E4, 0x80FFD8B8, 0x00FFD8B8},
                new float[]{0f, 0.70f, 0.82f, 0.89f, 1f}, Shader.TileMode.CLAMP));
        glintSoftPaint.setShader(new RadialGradient(0f, 0f, 1f,
                new int[]{0x99FFFFFF, 0x38FFFFFF, 0x00FFFFFF}, new float[]{0f, 0.48f, 1f},
                Shader.TileMode.CLAMP));
        glintSharpPaint.setShader(new RadialGradient(0f, 0f, 1f,
                new int[]{0xF2FFFFFF, 0x80FFFFFF, 0x00FFFFFF}, new float[]{0f, 0.40f, 1f},
                Shader.TileMode.CLAMP));
        glintWarmPaint.setShader(new RadialGradient(0f, 0f, 1f,
                new int[]{0xB8FFF8EA, 0x3DFFF0D8, 0x00FFF0D8}, new float[]{0f, 0.48f, 1f},
                Shader.TileMode.CLAMP));
        pressWashPaint.setColor(0x1FFFFFFF);
        rimPaint.setStyle(Paint.Style.STROKE);
        innerLinePaint.setStyle(Paint.Style.STROKE);
        CopyModule.log("liquid glass button style=" + style + " (" + styleName(style) + ")");
    }

    private static String styleName(int s) {
        switch (s) {
            case STYLE_YINLI: return "yinli-milk-film";
            case STYLE_HEYBOX: return "heybox-waterdrop";
            case STYLE_WECHAT: return "wechat-crystal";
            default: return "doula-warm-cream";
        }
    }

    private static int readStyle(Context context) {
        BufferedReader reader = null;
        try {
            File f = new File(context.getFilesDir(), "legado_copy/glass_style");
            if (f.isFile() && f.canRead()) {
                reader = new BufferedReader(new FileReader(f));
                String line = reader.readLine();
                if (line != null) {
                    int v = Integer.parseInt(line.trim());
                    if (v >= STYLE_YINLI && v <= STYLE_DOULA) return v;
                }
            }
        } catch (Throwable ignored) {
        } finally {
            if (reader != null) {
                try { reader.close(); } catch (Throwable ignored) {}
            }
        }
        return DEFAULT_STYLE;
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
        setupPaints(w, h);
        invalidateOutline();
    }

    private void setupPaints(int w, int h) {
        // Clean translucent water-glass body: a subtle same-hue top-to-bottom light falloff, no rainbow.
        int[] body;
        switch (style) {
            case STYLE_YINLI:
                body = new int[]{0xB8FFF8F9, 0xA6FFEFF3, 0x96FFE6EC};
                break;
            case STYLE_HEYBOX:
                // Clear water drop: almost transparent, page pink shows through.
                body = new int[]{0x4DFFFFFF, 0x38FFF7F9, 0x2AFFEEF1};
                break;
            case STYLE_WECHAT:
                body = new int[]{0x8CF6F4FA, 0x7AF2F2F7, 0x6EEFEBF4};
                break;
            default: // STYLE_DOULA
                body = new int[]{0xA6FFF4E7, 0x94FFECD9, 0x85FFE4CF};
                break;
        }
        bodyPaint.setShader(new LinearGradient(0, 0, 0, h, body, new float[]{0f, 0.52f, 1f},
                Shader.TileMode.CLAMP));

        float rimW = dp(style == STYLE_HEYBOX ? 1.25f : 1.05f);
        rimPaint.setStrokeWidth(rimW);
        rimRect.set(rimW / 2f, rimW / 2f, w - rimW / 2f, h - rimW / 2f);
        if (style == STYLE_YINLI) {
            rimPaint.setShader(new LinearGradient(0, 0, w * 0.4f, h,
                    new int[]{0xF2FFFFFF, 0x80FFFFFF, 0x55FFFFFF, 0xB8FFFFFF},
                    new float[]{0f, 0.36f, 0.68f, 1f}, Shader.TileMode.CLAMP));
        } else if (style == STYLE_HEYBOX) {
            rimPaint.setShader(new LinearGradient(0, 0, w, h,
                    new int[]{0xF2FFFFFF, 0x80FFFFFF, 0x3DFFFFFF, 0xCCFFFFFF},
                    new float[]{0f, 0.30f, 0.62f, 1f}, Shader.TileMode.CLAMP));
        } else if (style == STYLE_WECHAT) {
            rimPaint.setShader(new LinearGradient(0, 0, w, h,
                    new int[]{0xF2FFFFFF, 0x66FFFFFF, 0xB3FFFFFF},
                    new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        } else {
            rimPaint.setShader(new LinearGradient(0, 0, w, h,
                    new int[]{0xF2FFFBF2, 0x66FFF4E4, 0xB3FFE1C2},
                    new float[]{0f, 0.46f, 1f}, Shader.TileMode.CLAMP));
        }

        float innerInset = dp(style == STYLE_HEYBOX ? 2.3f : 1.9f);
        innerLinePaint.setStrokeWidth(dp(0.9f));
        innerRect.set(innerInset, innerInset, w - innerInset, h - innerInset);
        if (style == STYLE_YINLI) {
            // subtle rose contour + white inner top light makes milk glass hold its shape without grey shadow
            innerLinePaint.setShader(new LinearGradient(0, 0, 0, h,
                    new int[]{0x59FFFFFF, 0x149C6274, 0x2E9C6274},
                    new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP));
        } else if (style == STYLE_HEYBOX) {
            innerLinePaint.setShader(new LinearGradient(0, 0, 0, h,
                    new int[]{0x80FFFFFF, 0x1A9C4F66, 0x4D9C4F66},
                    new float[]{0f, 0.48f, 1f}, Shader.TileMode.CLAMP));
        } else if (style == STYLE_WECHAT) {
            innerLinePaint.setShader(new LinearGradient(0, 0, 0, h,
                    new int[]{0x66FFFFFF, 0x00FFFFFF, 0x269C6274},
                    new float[]{0f, 0.50f, 1f}, Shader.TileMode.CLAMP));
        } else {
            innerLinePaint.setShader(new LinearGradient(0, 0, 0, h,
                    new int[]{0x80FFFDF6, 0x00FFFFFF, 0x33A9694E},
                    new float[]{0f, 0.48f, 1f}, Shader.TileMode.CLAMP));
        }

        // Inner top light and bottom shade (same hue, quiet).
        if (style == STYLE_DOULA) {
            topSheenPaint.setShader(new LinearGradient(0, 0, 0, h * 0.46f,
                    new int[]{0x4DFFFBF2, 0x00FFFBF2}, null, Shader.TileMode.CLAMP));
            bottomShadePaint.setShader(new LinearGradient(0, h * 0.46f, 0, h,
                    new int[]{0x00A9694E, 0x33A9694E}, null, Shader.TileMode.CLAMP));
        } else if (style == STYLE_YINLI) {
            topSheenPaint.setShader(new LinearGradient(0, 0, 0, h * 0.44f,
                    new int[]{0x59FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
            bottomShadePaint.setShader(new LinearGradient(0, h * 0.52f, 0, h,
                    new int[]{0x009C6274, 0x249C6274}, null, Shader.TileMode.CLAMP));
        } else if (style == STYLE_HEYBOX) {
            topSheenPaint.setShader(new LinearGradient(0, 0, 0, h * 0.36f,
                    new int[]{0x40FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
            bottomShadePaint.setShader(new LinearGradient(0, h * 0.55f, 0, h,
                    new int[]{0x009C4F66, 0x309C4F66}, null, Shader.TileMode.CLAMP));
        } else { // WECHAT
            topSheenPaint.setShader(new LinearGradient(0, 0, 0, h * 0.36f,
                    new int[]{0x33FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
            bottomShadePaint.setShader(new LinearGradient(0, h * 0.60f, 0, h,
                    new int[]{0x009C6274, 0x1A9C6274}, null, Shader.TileMode.CLAMP));
        }
    }

    // ------------------------------------------------------------------------------------
    // Motion lifecycle: only tick while entry ripple or press/ripple decay is active.
    // ------------------------------------------------------------------------------------
    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (motionStart < 0) motionStart = SystemClock.uptimeMillis();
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
        if (visibility == VISIBLE) {
            if (motionStart < 0) motionStart = SystemClock.uptimeMillis();
            startTicking();
        } else {
            stopTicking();
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            touchActive = true;
            touchX = event.getX();
            touchY = event.getY();
            followX = touchX;
            rippleStart = SystemClock.uptimeMillis();
            impactStart = rippleStart;
            startTicking();
            invalidate();
        } else if (action == MotionEvent.ACTION_MOVE) {
            touchX = event.getX();
            touchY = event.getY();
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            touchActive = false;
            touchX = event.getX();
            startTicking();
        }
        return super.onTouchEvent(event);
    }

    private void startTicking() {
        if (getVisibility() != VISIBLE || !isAttachedToWindow()) return;
        if (!ticking) {
            ticking = true;
            postDelayed(tick, FRAME_MS);
        }
        invalidate();
    }

    private void stopTicking() {
        ticking = false;
        removeCallbacks(tick);
    }

    private float entryProgress(long now) {
        if (motionStart < 0) return 1f;
        float p = (now - motionStart) / (float) ENTRY_MS;
        return Math.max(0f, Math.min(1f, p));
    }

    // ------------------------------------------------------------------------------------
    // Draw: calm clean glass at rest; ripples only while entering or touching.
    // ------------------------------------------------------------------------------------
    @Override
    protected void onDraw(Canvas canvas) {
        if (viewWidth <= 0f || viewHeight <= 0f) {
            super.onDraw(canvas);
            return;
        }
        final long now = SystemClock.uptimeMillis();
        final float w = viewWidth;
        final float h = viewHeight;
        final float entry = entryProgress(now);
        final float press = pressProgress;

        // Water-drop settle on entry + gentle bulge while pressed.
        float sx = 1f;
        float sy = 1f;
        if (entry < 1f) {
            float e = 1f - (1f - entry) * (1f - entry) * (1f - entry);
            sx *= 0.985f + 0.015f * e;
            sy *= 0.88f + 0.12f * e + 0.028f * (float) Math.sin(entry * Math.PI * 3f) * (1f - entry);
        }
        sx *= 1f + 0.007f * press;
        sy *= 1f + 0.024f * press;
        // Touch impact: the water body squashes and rebounds once (only on DOWN).
        float imp = (now - impactStart) / 1000f;
        if (imp >= 0f && imp < 0.60f) {
            float wob = (float) (Math.exp(-imp * 7.0) * Math.sin(imp * 27.0));
            sx *= 1f + 0.010f * wob;
            sy *= 1f - 0.032f * wob;
        }
        canvas.save();
        canvas.scale(sx, sy, w / 2f, h / 2f);

        // 1. Clean translucent glass body.
        canvas.drawRoundRect(pillRect, radius, radius, bodyPaint);

        // 2. Inner light, static glints, motion-only ripples.
        canvas.save();
        canvas.clipPath(pillPath);
        canvas.drawRect(0f, 0f, w, h * 0.46f, topSheenPaint);
        canvas.drawRect(0f, h * 0.46f, w, h, bottomShadePaint);

        drawStaticGlints(canvas, w, h, press);
        drawRipples(canvas, now, entry, press, w, h);

        if (press > 0.01f) {
            pressWashPaint.setAlpha(Math.round(0x1F * press));
            canvas.drawRoundRect(pillRect, radius, radius, pressWashPaint);
        }
        canvas.restore();

        // 3. Inner contour line + outer rim (style-specific pearl/dual-light bloom).
        float innerR = innerRect.height() / 2f;
        canvas.drawRoundRect(innerRect, innerR, innerR, innerLinePaint);
        float rimR = radius - rimPaint.getStrokeWidth() / 2f;
        canvas.drawRoundRect(rimRect, rimR, rimR, rimPaint);
        drawRimBloom(canvas, w, h, press);

        canvas.restore();
        super.onDraw(canvas);
    }

    private void drawStaticGlints(Canvas canvas, float w, float h, float press) {
        float follow = press;
        float tx = touchActive || press > 0.01f ? followX : w * 0.5f;
        if (style == STYLE_YINLI) {
            // Milky soft sheen near top; slides gently toward finger while held.
            float gx = w * 0.40f + (tx - w * 0.40f) * 0.55f * follow;
            drawRadial(canvas, glintSoftPaint, gx, h * 0.10f, w * 0.30f, h * 0.58f, 1f);
            drawRadial(canvas, glintSoftPaint, w * 0.72f, h * 0.86f, w * 0.18f, h * 0.36f, 0.35f);
        } else if (style == STYLE_HEYBOX) {
            // Clear water drop: one crisp static glint at the left shoulder, one long top sheen.
            float g1x = w * 0.062f + (tx - w * 0.062f) * 0.35f * follow;
            drawRadial(canvas, glintSharpPaint, g1x, h * 0.28f, h * 0.16f, h * 0.16f, 1f);
            drawRadial(canvas, glintSoftPaint, w * 0.40f + (tx - w * 0.40f) * 0.35f * follow,
                    h * 0.06f, w * 0.22f, h * 0.23f, 0.80f);
            // bottom caustic crescent (subtle static)
            drawRadial(canvas, glintSoftPaint, w * 0.62f, h * 0.98f, w * 0.10f, h * 0.28f, 0.45f);
        } else if (style == STYLE_WECHAT) {
            float gx = w * 0.36f + (tx - w * 0.36f) * 0.60f * follow;
            drawRadial(canvas, glintSoftPaint, gx, h * 0.32f, w * 0.20f, h * 0.72f, 0.72f);
            // crisp top sheen thread
            drawRadial(canvas, glintSharpPaint, w * 0.46f, h * 0.03f, w * 0.16f, h * 0.11f, 0.55f);
        } else { // DOULA
            float gx = w * 0.24f + (tx - w * 0.24f) * 0.50f * follow;
            drawRadial(canvas, glintWarmPaint, gx, h * 0.24f, w * 0.18f, h * 0.46f, 1f);
        }
    }

    private void drawRipples(Canvas canvas, long now, float entry, float press, float w, float h) {
        // 1) Entry splash: two ripples from the middle, then gone for good.
        if (entry < 1f) {
            float[] offsets = {0f, -0.30f};
            for (float off : offsets) {
                float p = entry + off;
                if (p <= 0f || p >= 1f) continue;
                float a = (1f - p) * (1f - p) * 0.62f;
                float rx = h * (0.40f + p * 3.3f);
                float ry = h * (0.30f + p * 1.15f);
                drawWaterRing(canvas, w * 0.5f, h * 0.52f, rx, ry, a);
            }
            drawRadial(canvas, glintSoftPaint, w * 0.5f, h * 0.5f,
                    h * (1.0f + entry * 1.8f), h * (0.5f + entry * 0.7f), (1f - entry) * 0.55f);
        }
        // 2) Press / drag splash: three rings stream out from the finger while held,
        // the whole water bulge glides with the finger (followX) and fades on release.
        if (press > 0.02f && touchX >= 0f) {
            long elapsed = now - rippleStart;
            float phase = (elapsed % RIPPLE_MS) / (float) RIPPLE_MS;
            for (int k = 0; k < 3; k++) {
                float p = (phase + k * 0.3333f) % 1f;
                float a = press * (1f - p) * (1f - p) * 0.95f;
                float rx = h * (0.30f + p * 3.05f);
                float ry = h * (0.22f + p * 1.00f);
                drawWaterRing(canvas, followX, clampY(touchY, h), rx, ry, a);
            }
            float cy = clampY(touchY, h);
            // Droplet bulge highlight + sharp crest that travels with the finger.
            drawRadial(canvas, style == STYLE_DOULA ? glintWarmPaint : glintSoftPaint,
                    followX, cy - h * 0.10f, h * 1.05f, h * 0.42f, 0.55f * press);
            drawRadial(canvas, style == STYLE_DOULA ? glintWarmPaint : glintSharpPaint,
                    followX, cy - h * 0.18f, h * 0.36f, h * 0.17f,
                    press * (0.72f + 0.16f * (float) Math.sin(elapsed * 0.017f)));
            // Thin bright lip at the top rim directly over the drop.
            drawRadial(canvas, style == STYLE_DOULA ? glintWarmPaint : glintSharpPaint,
                    followX, 0f, h * 0.42f, h * 0.16f, 0.70f * press);
        }
    }

    private float clampY(float y, float h) {
        if (y < h * 0.25f) return h * 0.35f;
        if (y > h * 0.75f) return h * 0.65f;
        return y;
    }

    private void drawWaterRing(Canvas canvas, float cx, float cy, float rx, float ry, float alpha) {
        if (alpha <= 0.005f) return;
        // Refraction trough slightly lower/outside, then bright water crest.
        Paint dark = rippleDarkPaint;
        dark.setAlpha(Math.round(82f * Math.min(1f, alpha)));
        drawEllipseRadial(canvas, dark, cx, cy + Math.max(1.5f, dp(0.6f)), rx * 1.02f, ry * 1.02f);
        Paint bright = style == STYLE_DOULA ? rippleWarmPaint : rippleWhitePaint;
        bright.setAlpha(Math.round(238f * Math.min(1f, alpha)));
        drawEllipseRadial(canvas, bright, cx, cy, rx, ry);
    }

    private void drawRimBloom(Canvas canvas, float w, float h, float press) {
        // Extra concentrated light on the rim, clipped to the capsule.
        canvas.save();
        canvas.clipPath(pillPath);
        if (style == STYLE_YINLI) {
            // miuix dual-peak: bright primary bloom near top centre, weaker one at bottom centre.
            drawRadial(canvas, glintSoftPaint, w * 0.5f, -h * 0.22f, w * 0.19f, h * 0.60f, 0.95f + 0.2f * press);
            drawRadial(canvas, glintSoftPaint, w * 0.5f, h * 1.22f, w * 0.17f, h * 0.52f, 0.42f + 0.2f * press);
        } else if (style == STYLE_HEYBOX) {
            // Water drop thick edges: bright caustic arcs just inside left/right tips.
            drawRadial(canvas, glintSharpPaint, h * 0.11f, h * 0.42f, h * 0.50f, h * 0.48f, 0.42f + 0.25f * press);
            drawRadial(canvas, glintSoftPaint, w - h * 0.12f, h * 0.58f, h * 0.55f, h * 0.44f, 0.42f + 0.25f * press);
        } else if (style == STYLE_WECHAT) {
            // KernelSU: pure uniform bloom stroke already drawn; add subtle top-left bloom.
            drawRadial(canvas, glintSoftPaint, w * 0.20f, -h * 0.10f, w * 0.18f, h * 0.46f, 0.55f + 0.2f * press);
        } else {
            // Doula dual-light: top-left key light, bottom-right warm counter light.
            drawRadial(canvas, glintWarmPaint, w * 0.10f, -h * 0.05f, w * 0.16f, h * 0.55f, 0.78f + 0.15f * press);
            drawRadial(canvas, glintWarmPaint, w * 0.90f, h * 1.05f, w * 0.15f, h * 0.50f, 0.52f + 0.15f * press);
        }
        canvas.restore();
    }

    private void drawRadial(Canvas canvas, Paint paint, float cx, float cy, float rx, float ry,
                            float alpha) {
        if (alpha <= 0.01f) return;
        shaderMatrix.reset();
        shaderMatrix.postScale(rx, ry);
        shaderMatrix.postTranslate(cx, cy);
        paint.getShader().setLocalMatrix(shaderMatrix);
        int saveAlpha = paint.getAlpha();
        paint.setAlpha(Math.max(0, Math.min(255, Math.round(255f * alpha))));
        ovalRect.set(cx - rx, cy - ry, cx + rx, cy + ry);
        canvas.drawOval(ovalRect, paint);
        paint.setAlpha(saveAlpha);
    }

    private void drawEllipseRadial(Canvas canvas, Paint paint, float cx, float cy, float rx, float ry) {
        shaderMatrix.reset();
        shaderMatrix.postScale(rx, ry);
        shaderMatrix.postTranslate(cx, cy);
        paint.getShader().setLocalMatrix(shaderMatrix);
        ovalRect.set(cx - rx, cy - ry, cx + rx, cy + ry);
        canvas.drawOval(ovalRect, paint);
    }
}
