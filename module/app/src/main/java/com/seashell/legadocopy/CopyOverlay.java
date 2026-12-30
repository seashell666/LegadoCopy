package com.seashell.legadocopy;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.animation.LinearInterpolator;
import android.view.inputmethod.BaseInputConnection;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputConnectionWrapper;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import de.robv.android.xposed.XposedHelpers;

/** A reader-page overlay. Original glyph coordinates are reused for vertical copying alignment. */
final class CopyOverlay extends FrameLayout {
    private static final int CHINA_RED = 0xFFE60012;
    /** v0.9.0 抄书配色：葡萄紫 #6F2DA8（v0.10.0 起用于「下一个待抄的原文」高亮；v0.9.0 曾用于抄错字）。 */
    private static final int SOURCE_PURPLE = 0xFF6F2DA8;
    /**
     * v0.10.0 preview (贝壳 2026-12-31): 火红候选 4 款，用于原文与抄对的字；抄错字回到原墨色黑，
     * 下一个待抄的原文单字高亮为葡萄紫。预览期通过 files/legado_copy/red_style 里 1..4 切换，
     * 缺省候选 1；贝壳选定后写成固定常量并删掉预览切换。
     */
    private static final int[] FIRE_RED_CANDIDATES = {
            0xFFCE3524, // 1 焰舌·朱砂
            0xFFC23D1F, // 2 炉心·焰橘
            0xFFC63226, // 3 炬火·正红
            0xFFB3342A  // 4 余烬·深赤
    };
    private static final String[] FIRE_RED_NAMES = {
            "焰舌·朱砂", "炉心·焰橘", "炬火·正红", "余烬·深赤"
    };
    /**
     * Copy-mode paper pink (v0.8.0): the reader's own #FFCDCC is a saturated coral pink that
     * fights with the 葡萄紫 source text. While copy mode is active the page body gets its own
     * softer, lighter pink instead (the reader header above the body keeps the app's color).
     * v0.8.1 previews 4 candidates for 贝壳 to pick; v0.8.4 final = 候选3 荔枝雾粉 #F8E3E6
     * (lowest chroma, least color-adaptation burden for long copy sessions).
     */
    private static final int COPY_BG_PINK = 0xFFF8E3E6;
    /** Height of the old-pink -> COPY_BG_PINK transition right under the reader header. */
    private static final float COPY_BG_FADE_PX = 160f;
    /** Soft "breathing" caret: full cycle length in milliseconds (2000ms = 30 breaths per minute). */
    private static final long CURSOR_BREATH_MS = 2000L;
    /**
     * The caret alpha is stepped at ~20fps instead of every display frame: any per-frame
     * animation of this window replaying at 60fps cost ~30% CPU on the phone, while 40 steps
     * per 2.0s breath still look smooth for a soft fade.
     */
    private static final long CURSOR_FRAME_MS = 50L;
    /** 【清空】按钮（v0.9.1，贝壳 2026-12-31 改）：回到 v0.2.0 最初的大小与位置（右上角 11sp 小胶囊），
     *  文案「清空」，整体初始 alpha 0.5（半透明、不刻意注意几乎察觉不到）；进入抄书后保持 7.7 秒，
     *  再用 0.3 秒迅速淡出至透明并隐藏。 */
    private static final long CLEAR_BUTTON_HOLD_MS = 7700L;
    private static final long CLEAR_BUTTON_FADE_MS = 300L;
    private static final float CLEAR_BUTTON_INITIAL_ALPHA = 0.5f;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private final Activity activity;
    private final Object controller;
    private final CopyStore store;
    private final Class<?> textElementClass;
    private final CopyCanvas canvasView;
    private final HiddenEditText editor;
    private final boolean paperTinted;
    private final Map<String, Typeface> typefaces = new HashMap<>();

    private Object pageWindow;
    private Object background;
    private Object originalPage;
    private String originalPageSignature = "";
    private List<SourceLine> sourceLines = new ArrayList<>();
    private List<CopyPage> copyPages = new ArrayList<>();
    private int copyPageIndex;
    private SourceLine activeLine;
    private boolean reviewMode;
    /** Grapheme length of the active line's last committed (non-composing) text. */
    private int committedLength;
    private boolean suppressText;
    private int lastEditStart;
    private int lastEditBefore;
    private int lastEditCount;
    private boolean advancePosted;
    private String pendingOverflow = "";
    private int advanceRequestId;
    private boolean imeComposing;
    private boolean closed;
    private float downX, downY;
    private int pendingPageRequest = 0;
    private boolean pendingFirstLine = true;
    private int keyboardBottom;
    private int statusBarTop;
    private int fireRedColor = FIRE_RED_CANDIDATES[0];
    private int fireRedStyle = 1;
    private TextView clearButton;
    private CaretView caretView;
    private final Runnable clearButtonFadeOut = this::runClearButtonFadeOut;

    CopyOverlay(Activity activity, Object controller, Object pageWindow, Object background) {
        super(activity);
        this.activity = activity;
        this.controller = controller;
        this.pageWindow = pageWindow;
        this.background = background;
        this.store = CopyStore.open(activity);
        this.textElementClass = XposedHelpers.findClass("mt.i", activity.getClassLoader());
        loadFireRedPreview();

        setClickable(true);
        setFocusable(false);
        setElevation(100000f);
        setWillNotDraw(false);

        canvasView = new CopyCanvas(activity);
        // Cache the text page as a hardware layer: while only the caret breathes, the whole
        // page is a cached texture instead of being replayed/rasterised 60 times a second.
        canvasView.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        addView(canvasView, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        editor = new HiddenEditText(activity);
        editor.setAlpha(0f);
        editor.setTextColor(Color.TRANSPARENT);
        editor.setBackgroundColor(Color.TRANSPARENT);
        editor.setTextSize(1f);
        editor.setSingleLine(true);
        editor.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        editor.setImeOptions(EditorInfo.IME_ACTION_NEXT | EditorInfo.IME_FLAG_NO_FULLSCREEN);
        LayoutParams editParams = new LayoutParams(4, 4);
        editParams.gravity = Gravity.TOP | Gravity.START;
        addView(editor, editParams);

        editor.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                lastEditStart = start;
                lastEditBefore = before;
                lastEditCount = count;
            }
            @Override public void afterTextChanged(Editable s) {
                onEditorTextChanged(s);
            }
        });
        editor.setOnEditorActionListener((v, actionId, event) -> {
            CopyModule.log("IME onEditorAction=" + actionId + ", event=" + keyName(event));
            manualNextLine();
            return true;
        });
        editor.setOnKeyListener((v, keyCode, event) -> {
            CopyModule.log("IME view key=" + KeyEvent.keyCodeToString(keyCode) + ", action=" + event.getAction());
            if (keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER) {
                if (event.getAction() == KeyEvent.ACTION_DOWN) manualNextLine();
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_DEL) {
                if (event.getAction() == KeyEvent.ACTION_DOWN && canDeleteToPreviousLine()) {
                    previousLine();
                    return true;
                }
                return false;
            }
            return false;
        });

        editor.setOnFocusChangeListener((v, hasFocus) -> canvasView.invalidate());
        caretView = new CaretView(activity);
        caretView.setVisibility(INVISIBLE);
        addView(caretView, new LayoutParams(CaretView.BOX_WIDTH, CaretView.BOX_HEIGHT));

        addClearButton();
        setOnApplyWindowInsetsListener((v, insets) -> {
            int bottom;
            if (Build.VERSION.SDK_INT >= 30) {
                bottom = insets.isVisible(WindowInsets.Type.ime())
                        ? insets.getInsets(WindowInsets.Type.ime()).bottom : 0;
                statusBarTop = insets.getInsets(WindowInsets.Type.statusBars()).top;
            } else {
                bottom = insets.getSystemWindowInsetBottom();
                statusBarTop = insets.getSystemWindowInsetTop();
            }
            boolean keyboardChanged = bottom != keyboardBottom;
            keyboardBottom = bottom;
            // v0.8.5: clear button is pinned to the physical screen bottom; the keyboard may cover it.
            updateClearButtonPosition();
            if (keyboardChanged && originalPage != null) MAIN.post(this::relayoutForKeyboard);
            return insets;
        });
        paperTinted = ReaderHook.applyPaperTint(COPY_BG_PINK);
        setPageWindow(pageWindow, 0, true, null);
        startBackgroundSample();
    }

    private int dp(int value) {
        return Math.max(1, Math.round(value * getResources().getDisplayMetrics().density));
    }

    /** v0.10.0 preview: files/legado_copy/red_style (1..4) picks the fire-red candidate; absent = 1. */
    private void loadFireRedPreview() {
        int style = 1;
        try {
            File f = new File(new File(activity.getFilesDir(), "legado_copy"), "red_style");
            if (f.isFile()) {
                String raw = new String(java.nio.file.Files.readAllBytes(f.toPath()), java.nio.charset.StandardCharsets.UTF_8).trim();
                int parsed = Integer.parseInt(raw);
                if (parsed >= 1 && parsed <= FIRE_RED_CANDIDATES.length) style = parsed;
            }
        } catch (Throwable ignored) {}
        fireRedStyle = style;
        fireRedColor = FIRE_RED_CANDIDATES[style - 1];
        CopyModule.log("copy fire red style=" + style + "/" + FIRE_RED_CANDIDATES.length
                + " (" + FIRE_RED_NAMES[style - 1] + ") color=#" + String.format("%06X", fireRedColor & 0xFFFFFF));
    }

    private void addClearButton() {
        // v0.9.1: 回到 v0.2.0 最初的小胶囊样式 / 11sp 字号 / 右上角位置；文案改「清空」。
        TextView button = new TextView(activity);
        button.setText("清空");
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        button.setTextColor(0xE6222222);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(10), dp(4), dp(10), dp(4));
        button.setIncludeFontPadding(false);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(dp(13));
        bg.setColor(0x59FFFFFF);
        bg.setStroke(Math.max(1, dp(1) / 2), 0x4D222222);
        button.setBackground(bg);
        button.setFocusable(false);
        button.setFocusableInTouchMode(false);
        button.setClickable(true);
        button.setOnClickListener(v -> {
            CopyModule.log("clear button clicked");
            confirmClearRecord();
        });
        clearButton = button;
        LayoutParams params = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        params.gravity = Gravity.TOP | Gravity.END;
        params.topMargin = dp(34);
        params.rightMargin = dp(8);
        addView(button, params);
    }

    private void updateClearButtonPosition() {
        if (clearButton == null) return;
        LayoutParams params = (LayoutParams) clearButton.getLayoutParams();
        int top = Math.max(statusBarTop, 0) + dp(8);
        if (params.topMargin != top) {
            params.topMargin = top;
            clearButton.setLayoutParams(params);
        }
    }

    private void confirmClearRecord() {
        if (closed) return;
        new AlertDialog.Builder(activity)
                .setTitle("清空抄书记录")
                .setMessage("清空后，这本书将从第一页第一行重新开始抄。")
                .setPositiveButton("清空并从头开始", (dialog, which) -> clearAndRestart())
                .setNegativeButton("取消", (dialog, which) -> showKeyboard())
                .setOnCancelListener(dialog -> showKeyboard())
                .show();
    }

    private void clearAndRestart() {
        if (closed) return;
        cancelPendingAdvance();
        activeLine = null;
        store.clear();
        store.saveNow();
        CopyModule.log("copy record cleared by user");
        closed = true;
        if (caretView != null) caretView.stop();
        hideKeyboard();
        MAIN.removeCallbacksAndMessages(null);
        ReaderHook.restartFromBookStart(this);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        requestApplyInsets();
        startClearButtonFade();
    }

    /** 进入抄书状态后：按钮保持完整显示 7.7 秒，再用 0.3 秒快速淡出并隐藏。 */
    private void startClearButtonFade() {
        if (clearButton == null) return;
        MAIN.removeCallbacks(clearButtonFadeOut);
        clearButton.animate().cancel();
        clearButton.setVisibility(VISIBLE);
        // v0.9.1: 初始整体透明度减半（0.5），静静待在角落里不抢注意力。
        clearButton.setAlpha(CLEAR_BUTTON_INITIAL_ALPHA);
        CopyModule.log("clear button fade scheduled: hold=" + CLEAR_BUTTON_HOLD_MS
                + "ms, fade=" + CLEAR_BUTTON_FADE_MS + "ms, alpha=" + CLEAR_BUTTON_INITIAL_ALPHA);
        MAIN.postDelayed(clearButtonFadeOut, CLEAR_BUTTON_HOLD_MS);
    }

    private void runClearButtonFadeOut() {
        if (closed || clearButton == null) return;
        CopyModule.log("clear button quick fade start, duration=" + CLEAR_BUTTON_FADE_MS + "ms");
        clearButton.animate()
                .alpha(0f)
                .setDuration(CLEAR_BUTTON_FADE_MS)
                .setInterpolator(new LinearInterpolator())
                .withEndAction(() -> {
                    if (clearButton == null) return;
                    clearButton.setVisibility(GONE);
                    CopyModule.log("clear button faded out and hidden");
                })
                .start();
    }

    private void relayoutForKeyboard() {
        if (closed || originalPage == null) return;
        String key = activeLine == null ? store.lastLineKey : activeLine.key;
        // Re-pagination must not move the caret the user placed: remember its grapheme slot first.
        int caretGrapheme = caretGraphemeIndex();
        setPageWindow(pageWindow, copyPageIndex, true, key);
        if (activeLine != null && caretGrapheme >= 0) {
            moveCursorToGrapheme(caretGrapheme);
            canvasView.invalidate();
        }
        CopyModule.log("keyboard height=" + keyboardBottom + ", subPages=" + copyPages.size());
    }

    private int caretGraphemeIndex() {
        if (activeLine == null) return -1;
        Editable text = editor.getText();
        if (text == null) return -1;
        int sel = editor.getSelectionStart();
        if (sel < 0) return -1;
        return Character.codePointCount(text, 0, Math.min(sel, text.length()));
    }

    void setReaderBackground(Object value) {
        background = value;
        sampledBackground = null;
        sampledSourceColor = 0;
        startBackgroundSample();
        canvasView.invalidate();
    }

    private void startBackgroundSample() {
        if (backgroundSampling || Build.VERSION.SDK_INT < 26 || background == null) return;
        try {
            Object field = XposedHelpers.getObjectField(background, "a");
            if (!(field instanceof ColorDrawable)) return;
            int color = ((ColorDrawable) field).getColor();
            if (Color.alpha(color) == 255) {
                sampledBackground = color;
                sampledSourceColor = color;
                return;
            }
            if (sampledSourceColor == color && sampledBackground != null) return;
            sampledSourceColor = color;
            final int sourceColor = color;
            int width = getWidth() > 0 ? getWidth() : activity.getResources().getDisplayMetrics().widthPixels;
            int height = getHeight() > 0 ? getHeight() : activity.getResources().getDisplayMetrics().heightPixels;
            int left = Math.max(0, width - 8);
            int top = Math.max(0, height / 2 - 4);
            final android.graphics.Bitmap bitmap = android.graphics.Bitmap.createBitmap(8, 8,
                    android.graphics.Bitmap.Config.ARGB_8888);
            backgroundSampling = true;
            canvasView.invalidate();
            android.view.PixelCopy.request(activity.getWindow(), new android.graphics.Rect(left, top, left + 8, top + 8),
                    bitmap, new android.view.PixelCopy.OnPixelCopyFinishedListener() {
                        @Override
                        public void onPixelCopyFinished(int copyResult) {
                            Integer result = null;
                            try {
                                if (copyResult == android.view.PixelCopy.SUCCESS) {
                                    int[] pixels = new int[64];
                                    bitmap.getPixels(pixels, 0, 8, 0, 0, 8, 8);
                                    int pixel = pixels[32];
                                    if (Color.alpha(pixel) == 255 && (pixel & 0x00FFFFFF) != (sourceColor & 0x00FFFFFF)) {
                                        result = 0xFF000000 | (pixel & 0x00FFFFFF);
                                    }
                                }
                            } finally {
                                bitmap.recycle();
                            }
                            final Integer sampled = result;
                            MAIN.post(() -> {
                                backgroundSampling = false;
                                if (!closed && sampled != null && background != null) {
                                    sampledBackground = sampled;
                                    CopyModule.log("sampled reader background=0x" + Integer.toHexString(sampled));
                                    canvasView.invalidate();
                                }
                            });
                        }
                    }, MAIN);
        } catch (Throwable t) {
            backgroundSampling = false;
            CopyModule.error("background sample failed", t);
        }
    }

    void onExternalWindow(Object newWindow) {
        if (closed || newWindow == null) return;
        try {
            Object newPage = XposedHelpers.getObjectField(newWindow, "b");
            if (newWindow == pageWindow || (originalPage != null &&
                    originalPageSignature.equals(pageSignature(newPage)))) {
                pageWindow = newWindow;
                return;
            }
        } catch (Throwable ignored) {}
        if (activeLine != null && !pageHasLineKey(newWindow, textElementClass, activeLine.key)) {
            // The reader moved to a page that has no copy input. Keep the copy layout
            // untouched; exit will pull the reader back to the active copy line.
            CopyModule.log("ignored external reader page without active copy line");
            return;
        }
        String activeKey = activeLine == null ? store.lastLineKey : activeLine.key;
        pageWindow = newWindow;
        setPageWindow(newWindow, copyPageIndex, true, activeKey);
    }

    void onHostPause() {
        if (closed) return;
        store.saveNow();
    }

    void onHostResume() {
        if (closed || activeLine == null) return;
        // An IME composition never survives leaving and re-entering the app; stale flags
        // would otherwise swallow input handling after returning.
        imeComposing = false;
        showKeyboard();
        canvasView.invalidate();
    }

    /** On exit make sure the reader underneath is showing the page of the active copy line. */
    void ensureReaderPage() {
        if (closed || activeLine == null) return;
        Object readerWindow = ReaderHook.currentPageWindow();
        if (readerWindow == null || !pageHasLineKey(readerWindow, textElementClass, activeLine.key)) {
            CopyModule.log("exit: restoring reader page to copy line " +
                    activeLine.chapterIndex + ":" + activeLine.chapterPos);
            ReaderHook.jumpToPosition(activeLine.chapterIndex, activeLine.chapterPos);
        }
    }

    private void setPageWindow(Object window, int requestedPage, boolean firstLine, String preferredKey) {
        pageWindow = window;
        originalPage = XposedHelpers.getObjectField(window, "b");
        originalPageSignature = pageSignature(originalPage);
        sourceLines = extractLines(originalPage, textElementClass, true);
        for (SourceLine line : sourceLines) line.input = store.get(line.key);
        paginate();
        CopyModule.log("copy layout: sourceLines=" + sourceLines.size() + ", subPages=" + copyPages.size());
        if (copyPages.isEmpty()) {
            copyPageIndex = 0;
            activeLine = null;
            setEditorText("");
            canvasView.invalidate();
            return;
        }

        int targetPage = requestedPage < 0 ? copyPages.size() - 1 : Math.min(requestedPage, copyPages.size() - 1);
        if (targetPage < 0) targetPage = 0;
        String wantedKey = preferredKey != null && !preferredKey.isEmpty() ? preferredKey : store.lastLineKey;
        SourceLine target = null;
        if (wantedKey != null && !wantedKey.isEmpty()) {
            for (int i = 0; i < copyPages.size() && target == null; i++) {
                for (PlacedLine placed : copyPages.get(i).lines) {
                    if (placed.line.key.equals(wantedKey)) {
                        targetPage = i;
                        target = placed.line;
                        break;
                    }
                }
            }
        }
        copyPageIndex = Math.max(0, targetPage);

        if (target == null) {
            List<PlacedLine> placed = currentPlacedLines();
            if (!placed.isEmpty()) {
                target = firstLine ? placed.get(0).line : placed.get(placed.size() - 1).line;
                if (firstLine) {
                    for (PlacedLine item : placed) {
                        if (!isFull(item.line)) {
                            target = item.line;
                            break;
                        }
                    }
                }
            }
        }
        setActiveLine(target, target != null && isFull(target));
        canvasView.invalidate();
    }

    private String pageSignature(Object page) {
        StringBuilder builder = new StringBuilder();
        builder.append(String.valueOf(XposedHelpers.getObjectField(page, "a")));
        builder.append('|').append(floatField(page, "d"));
        builder.append('|').append(floatField(page, "e"));
        builder.append('|').append(floatField(page, "f"));
        builder.append('|').append(floatField(page, "g"));
        List<?> elements = (List<?>) XposedHelpers.getObjectField(page, "h");
        for (Object element : elements) {
            builder.append('|').append(XposedHelpers.getObjectField(element, "c"));
        }
        return builder.toString();
    }

    private static List<SourceLine> extractLines(Object page, Class<?> textElementClass, boolean logLines) {
        List<SourceLine> result = new ArrayList<>();
        if (page == null) return result;
        try {
            List<?> elements = (List<?>) XposedHelpers.getObjectField(page, "h");
            List<Glyph> glyphs = new ArrayList<>();
            for (Object element : elements) {
                if (!textElementClass.isInstance(element)) continue;
                Glyph glyph = new Glyph(element);
                if (!glyph.value.isEmpty()) glyphs.add(glyph);
            }
            glyphs.sort(Comparator.comparingDouble((Glyph g) -> g.baseline).thenComparingDouble(g -> g.left));
            List<Glyph> row = new ArrayList<>();
            float rowBaseline = 0f;
            for (Glyph glyph : glyphs) {
                if (!row.isEmpty() && Math.abs(glyph.baseline - rowBaseline) > 2f) {
                    addSourceLine(result, row, page);
                    row = new ArrayList<>();
                }
                if (row.isEmpty()) rowBaseline = glyph.baseline;
                row.add(glyph);
            }
            if (!row.isEmpty()) addSourceLine(result, row, page);
            for (int i = 0; i < result.size(); i++) {
                SourceLine line = result.get(i);
                float advance = i + 1 < result.size() ? result.get(i + 1).baseline - line.baseline : 0f;
                if (advance <= 1f) advance = line.bottom - line.top;
                if (advance <= 1f && i > 0) advance = result.get(i - 1).advance;
                line.advance = Math.max(advance, 8f);
                if (logLines) {
                    CopyModule.log("source[" + i + "] baseline=" + line.baseline + ", advance=" +
                            line.advance + ", text=" + line.text.substring(0, Math.min(50, line.text.length())));
                }
            }
        } catch (Throwable t) {
            CopyModule.error("extract reader lines failed", t);
        }
        return result;
    }

    private static void addSourceLine(List<SourceLine> output, List<Glyph> row, Object page) {
        row.sort(Comparator.comparingDouble(g -> g.left));
        SourceLine line = new SourceLine(page, row);
        if (line.requiredCount() > 0) output.add(line);
    }

    static boolean pageHasLineKey(Object window, Class<?> textElementClass, String key) {
        if (window == null || key == null || key.isEmpty()) return false;
        try {
            Object page = XposedHelpers.getObjectField(window, "b");
            for (SourceLine line : extractLines(page, textElementClass, false)) {
                if (key.equals(line.key)) return true;
            }
        } catch (Throwable t) {
            CopyModule.error("check page line key failed", t);
        }
        return false;
    }

    static int[] parseLineKey(String key) {
        if (key == null) return null;
        String[] parts = key.split(":");
        if (parts.length < 2) return null;
        try {
            return new int[]{Integer.parseInt(parts[0]), Integer.parseInt(parts[1])};
        } catch (Throwable t) {
            return null;
        }
    }

    private void paginate() {
        copyPages = new ArrayList<>();
        if (sourceLines.isEmpty() || originalPage == null) return;
        float contentTop = floatField(originalPage, "f");
        float contentBottom = floatField(originalPage, "g");
        if (contentBottom <= contentTop) {
            contentTop = 0f;
            contentBottom = floatField(originalPage, "e");
        }
        if (keyboardBottom > 0 && getHeight() > 0) {
            float pageHeight = floatField(originalPage, "e");
            float scaleY = pageHeight > 0 ? getHeight() / pageHeight : 1f;
            float visibleBottom = (getHeight() - keyboardBottom) / (scaleY == 0f ? 1f : scaleY);
            contentBottom = Math.min(contentBottom, visibleBottom - 12f);
        }
        CopyPage page = new CopyPage();
        float y = contentTop;
        float contentHeight = contentBottom - contentTop;
        float maxPair = contentHeight > 0f ? contentHeight / 2f - 0.5f : Float.MAX_VALUE;
        for (SourceLine line : sourceLines) {
            // Source line -> its own input line keeps one `advance`; input line -> NEXT source line
            // is 2x that, so each source+input pair reads as one block with a wide breath below it.
            // Two pairs must still fit on a copy page: everything is scaled down proportionally,
            // keeping the same 1 : 2 ratio.
            float intra = line.advance;
            float pairHeight = intra * 3.0f;
            if (pairHeight > maxPair) {
                float k = maxPair / pairHeight;
                intra *= k;
                pairHeight = maxPair;
            }
            if (!page.lines.isEmpty() && y + pairHeight > contentBottom) {
                copyPages.add(page);
                page = new CopyPage();
                y = contentTop;
            }
            PlacedLine placed = new PlacedLine();
            placed.line = line;
            placed.originalBaseline = y + (line.baseline - line.top);
            placed.inputBaseline = placed.originalBaseline + intra;
            placed.inputTop = y + intra;
            placed.inputBottom = y + pairHeight;
            page.lines.add(placed);
            y += pairHeight;
        }
        if (!page.lines.isEmpty()) copyPages.add(page);
        StringBuilder pageSizes = new StringBuilder();
        for (CopyPage p : copyPages) pageSizes.append(pageSizes.length() == 0 ? "" : ",").append(p.lines.size());
        CopyModule.log("copy paginate: top=" + contentTop + ", bottom=" + contentBottom
                + ", height=" + contentHeight + ", pages=" + pageSizes);
    }

    private List<PlacedLine> currentPlacedLines() {
        if (copyPageIndex < 0 || copyPageIndex >= copyPages.size()) return Collections.emptyList();
        return copyPages.get(copyPageIndex).lines;
    }

    private void setActiveLine(SourceLine line, boolean review) {
        activeLine = line;
        reviewMode = review;
        if (line != null) {
            boolean changed = !line.key.equals(store.lastLineKey);
            store.lastLineKey = line.key;
            if (changed) store.saveAsync();
            CopyModule.log("active line required=" + line.requiredCount() + ", review=" + review +
                    ", text=" + line.text.substring(0, Math.min(60, line.text.length())));
            setEditorText(line.input);
        } else {
            setEditorText("");
        }
        canvasView.invalidate();
    }

    private void setEditorText(String value) {
        suppressText = true;
        try {
            editor.setText(value == null ? "" : value);
            editor.setSelection(editor.getText().length());
            committedLength = graphemeCount(editor.getText().toString());
        } finally {
            suppressText = false;
        }
    }

    private void onEditorTextChanged(Editable editable) {
        if (suppressText || activeLine == null || closed) return;
        boolean composing = isComposing();
        String value = editable.toString();
        int required = activeLine.requiredCount();
        // Was the line already full before this edit? Use the last committed (non-composing)
        // length: IME composing text would otherwise inflate editable.length() and make a
        // normal "fill the last slot" edit look like typing on an already-full line.
        boolean wasFullBefore = committedLength >= required;
        boolean advanceByExtra = false;
        String overflow = "";
        boolean overflowAtTail = false;
        if (!composing && graphemeCount(value) > required) {
            int keepEnd = utf16OffsetForGrapheme(value, required);
            overflow = value.substring(keepEnd);
            int caret = editor.getSelectionStart();
            if (caret < 0) caret = editable.length();
            // Typed at the tail (IMEs commit a whole phrase at once): the surplus belongs to the
            // next line. Typed inside the line (repairing a missing char): the displaced tail is
            // simply dropped so the line ends up complete and correct.
            overflowAtTail = lastEditStart + lastEditCount >= keepEnd;
            suppressText = true;
            try {
                if (editable.length() > keepEnd) editable.delete(keepEnd, editable.length());
                editor.setSelection(Math.min(caret, editable.length()));
            } finally {
                suppressText = false;
            }
            value = editable.toString();
        }
        activeLine.input = value;
        store.put(activeLine.key, value);
        store.saveAsync();
        canvasView.invalidate();
        if (composing) return;

        // v0.8.0: "review" only means "we landed on a line that was already full, so don't jump
        // just because it is full". Once the user deletes anything (line is no longer full) the
        // line is back to normal typing: refilling it auto-advances and carries the overflow.
        if (reviewMode && !isFull(activeLine)) {
            reviewMode = false;
            CopyModule.log("review cleared: line no longer full");
        }

        if (!overflow.isEmpty() && overflowAtTail) {
            if (wasFullBefore) {
                // A finished line (even one with mistakes, re-entered via backspace) only
                // gets extra input when the user wants to move on: treat it like "next",
                // drop the surplus symbol instead of carrying it into the next line.
                advanceByExtra = true;
                pendingOverflow = "";
                CopyModule.log("full line extra input -> advance, dropped " + overflow.length() + " char(s)");
            } else {
                // IMEs often commit a whole phrase (candidate + punctuation) in one call.
                // Anything past this line's last slot is carried to the next line instead
                // of being silently truncated.
                pendingOverflow = pendingOverflow + overflow;
                CopyModule.log("line overflow: kept=" + required + ", carry=" + overflow.length());
            }
        } else if (!overflow.isEmpty()) {
            CopyModule.log("mid-line insert dropped displaced tail " + overflow.length() + " char(s)");
            pendingOverflow = "";
        }
        if (isFull(activeLine) && !advancePosted) {
            if (!reviewMode || !wasFullBefore || isAllCorrect(activeLine) || advanceByExtra) {
                advancePosted = true;
                final int requestId = ++advanceRequestId;
                MAIN.post(() -> {
                    if (requestId != advanceRequestId) return;
                    advancePosted = false;
                    if (closed) return;
                    String carry = pendingOverflow;
                    pendingOverflow = "";
                    advanceLine(carry);
                });
            } else {
                pendingOverflow = "";
            }
        }
        committedLength = graphemeCount(value);
    }

    void manualNextLine() {
        if (activeLine == null) return;
        CopyModule.log("manual next line");
        cancelPendingAdvance();
        advanceLine("");
    }

    private void cancelPendingAdvance() {
        advanceRequestId++;
        advancePosted = false;
        pendingOverflow = "";
    }

    private void advanceLine(String carry) {
        SourceLine before = activeLine;
        List<PlacedLine> lines = currentPlacedLines();
        if (lines.isEmpty()) {
            nextCopyPage();
        } else {
            int index = indexOfActive(lines);
            if (index >= 0 && index + 1 < lines.size()) {
                SourceLine next = lines.get(index + 1).line;
                setActiveLine(next, isFull(next));
                showKeyboard();
            } else {
                nextCopyPage();
            }
        }
        if (activeLine != null && activeLine != before && carry != null && !carry.isEmpty()) {
            CopyModule.log("carry " + carry.length() + " chars to next line");
            applyCarry(carry);
        }
    }

    private void applyCarry(String carry) {
        if (closed || activeLine == null) return;
        Editable text = editor.getText();
        if (text == null) return;
        // Appending through the editor re-enters onEditorTextChanged so the carry is
        // validated against the new line, split again if needed and stored normally.
        text.append(carry);
        Editable updated = editor.getText();
        if (updated != null) editor.setSelection(updated.length());
    }

    private boolean isComposing() {
        if (imeComposing) return true;
        Editable text = editor.getText();
        if (text == null) return false;
        int start = BaseInputConnection.getComposingSpanStart(text);
        int end = BaseInputConnection.getComposingSpanEnd(text);
        return start >= 0 && end >= 0 && start != end;
    }

    private boolean canDeleteToPreviousLine() {
        Editable text = editor.getText();
        return !isComposing() && (text == null || text.length() == 0) && editor.getSelectionStart() == 0;
    }

    private void previousLine() {
        cancelPendingAdvance();
        List<PlacedLine> lines = currentPlacedLines();
        if (lines.isEmpty()) {
            if (copyPageIndex > 0) previousCopyPage();
            return;
        }
        int index = indexOfActive(lines);
        if (index > 0) {
            SourceLine previous = lines.get(index - 1).line;
            setActiveLine(previous, true);
            showKeyboard();
        } else if (copyPageIndex > 0) {
            previousCopyPage();
        } else {
            // Backspace on the very first line must not silently flip the book
            // backwards; page navigation stays on the dedicated page keys/swipes.
            CopyModule.log("already at first copy line");
        }
    }

    private int indexOfActive(List<PlacedLine> lines) {
        for (int i = 0; i < lines.size(); i++) if (lines.get(i).line == activeLine) return i;
        return -1;
    }

    private void nextCopyPage() {
        cancelPendingAdvance();
        if (copyPageIndex + 1 < copyPages.size()) {
            copyPageIndex++;
            List<PlacedLine> lines = currentPlacedLines();
            setActiveLine(lines.isEmpty() ? null : lines.get(0).line, false);
            showKeyboard();
            canvasView.invalidate();
        } else {
            turnOriginal(true);
        }
    }

    private void previousCopyPage() {
        cancelPendingAdvance();
        if (copyPageIndex > 0) {
            copyPageIndex--;
            List<PlacedLine> lines = currentPlacedLines();
            SourceLine target = lines.isEmpty() ? null : lines.get(lines.size() - 1).line;
            setActiveLine(target, true);
            showKeyboard();
            canvasView.invalidate();
        } else {
            turnOriginal(false);
        }
    }

    private void turnOriginal(boolean next) {
        cancelPendingAdvance();
        pendingPageRequest = next ? 0 : -1;
        pendingFirstLine = next;
        Object result = ReaderHook.turnOriginalPage(next);
        if (result == null) {
            Toast.makeText(activity, next ? "没有下一页" : "没有上一页", Toast.LENGTH_SHORT).show();
            return;
        }
        pageWindow = result;
        setPageWindow(result, pendingPageRequest, pendingFirstLine, null);
        showKeyboard();
    }

    boolean isPageKey(int keyCode) {
        return keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN ||
                keyCode == KeyEvent.KEYCODE_PAGE_UP || keyCode == KeyEvent.KEYCODE_PAGE_DOWN ||
                keyCode == KeyEvent.KEYCODE_DPAD_UP || keyCode == KeyEvent.KEYCODE_DPAD_DOWN ||
                keyCode == KeyEvent.KEYCODE_DPAD_LEFT || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT;
    }

    boolean handleKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            hideKeyboard();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER) {
            manualNextLine();
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_DEL) {
            if (!canDeleteToPreviousLine()) return false;
            previousLine();
            return true;
        }
        if (!isPageKey(keyCode)) return false;
        switch (keyCode) {
            case KeyEvent.KEYCODE_VOLUME_UP:
            case KeyEvent.KEYCODE_PAGE_UP:
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_LEFT:
                previousCopyPage();
                break;
            default:
                nextCopyPage();
                break;
        }
        return true;
    }

    void showKeyboard() {
        if (closed || activeLine == null) return;
        editor.requestFocus();
        MAIN.postDelayed(() -> {
            if (closed) return;
            try {
                InputMethodManager imm = (InputMethodManager) activity.getSystemService(Context.INPUT_METHOD_SERVICE);
                imm.showSoftInput(editor, InputMethodManager.SHOW_IMPLICIT);
            } catch (Throwable ignored) {}
        }, 120L);
    }

    private void hideKeyboard() {
        try {
            InputMethodManager imm = (InputMethodManager) activity.getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(editor.getWindowToken(), 0);
        } catch (Throwable ignored) {}
        editor.clearFocus();
    }

    void close() {
        if (closed) return;
        closed = true;
        MAIN.removeCallbacks(clearButtonFadeOut);
        if (clearButton != null) clearButton.animate().cancel();
        if (caretView != null) caretView.stop();
        store.saveNow();
        hideKeyboard();
        MAIN.removeCallbacksAndMessages(null);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent event) {
        // Let the clear-record button receive its own taps; every other touch belongs
        // to the copy surface (swipe = page, tap on an input row = select it).
        if (clearButton != null && isPointInView(clearButton, event.getX(), event.getY())) {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                CopyModule.log("overlay touch on clear button x=" + event.getX() + ", y=" + event.getY());
            }
            return false;
        }
        return true;
    }

    private boolean isPointInView(View view, float x, float y) {
        if (view == null || view.getVisibility() != View.VISIBLE) return false;
        int[] child = new int[2];
        int[] self = new int[2];
        view.getLocationInWindow(child);
        getLocationInWindow(self);
        float left = child[0] - self[0];
        float top = child[1] - self[1];
        return x >= left && x <= left + view.getWidth() && y >= top && y <= top + view.getHeight();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = event.getX();
                downY = event.getY();
                return true;
            case MotionEvent.ACTION_UP:
                float dx = event.getX() - downX;
                float dy = event.getY() - downY;
                if (Math.abs(dx) > 60f && Math.abs(dx) > Math.abs(dy) * 1.3f) {
                    if (dx < 0) nextCopyPage(); else previousCopyPage();
                } else {
                    selectInputAt(event.getX(), event.getY());
                }
                return true;
            default:
                return true;
        }
    }

    private void selectInputAt(float x, float y) {
        if (originalPage == null) return;
        float pageWidth = floatField(originalPage, "d");
        float pageHeight = floatField(originalPage, "e");
        float scaleX = pageWidth > 0 ? getWidth() / pageWidth : 1f;
        float scaleY = pageHeight > 0 ? getHeight() / pageHeight : 1f;
        float pageX = x / (scaleX == 0f ? 1f : scaleX);
        float pageY = y / (scaleY == 0f ? 1f : scaleY);
        for (PlacedLine placed : currentPlacedLines()) {
            if (pageY >= placed.inputTop && pageY <= placed.inputBottom) {
                cancelPendingAdvance();
                if (placed.line != activeLine) {
                    setActiveLine(placed.line, isFull(placed.line));
                }
                showKeyboard();
                int cp = cursorIndexForX(placed, pageX);
                moveCursorToGrapheme(cp);
                CopyModule.log("caret placed at " + cp + "/" + placed.line.requiredCount() +
                        " (tap x=" + Math.round(pageX) + ")");
                canvasView.invalidate();
                return;
            }
        }
    }

    /** Nearest caret slot for a tap: left half of a glyph puts the caret before it, right half after. */
    private int cursorIndexForX(PlacedLine placed, float pageX) {
        List<Glyph> slots = placed.line.requiredGlyphs();
        for (int i = 0; i < slots.size(); i++) {
            Glyph glyph = slots.get(i);
            if (pageX < (glyph.left + glyph.right) / 2f) return i;
        }
        return slots.size();
    }

    private void moveCursorToGrapheme(int cp) {
        Editable text = editor.getText();
        if (text == null) return;
        int offset = utf16OffsetForGrapheme(text.toString(), Math.max(0, cp));
        editor.setSelection(Math.min(offset, text.length()));
    }

    private final class CopyCanvas extends View {
        CopyCanvas(Context context) { super(context); }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (backgroundSampling) return;
            drawReaderBackground(canvas);
            if (originalPage == null) {
                applyCaret(null, 1f, 1f);
                return;
            }
            float pageWidth = floatField(originalPage, "d");
            float pageHeight = floatField(originalPage, "e");
            float sx = pageWidth > 0 ? getWidth() / pageWidth : 1f;
            float sy = pageHeight > 0 ? getHeight() / pageHeight : 1f;
            if (sx == 0f) sx = 1f;
            if (sy == 0f) sy = 1f;
            canvas.save();
            canvas.scale(sx, sy);
            CaretSpec caret = null;
            for (PlacedLine placed : currentPlacedLines()) {
                drawLinePair(canvas, placed);
                if (placed.line == activeLine && editor.hasFocus()) caret = caretSpec(placed);
            }
            canvas.restore();
            // The breathing caret is drawn by its own tiny view; only its box is redrawn per frame.
            applyCaret(caret, sx, sy);
        }
    }

    /**
     * Breathing caret in its own small view. Alpha/scaleX are stepped at ~20fps from the main
     * handler: a 60fps animation (canvas redraw or view property animation) made the whole
     * window replay 60 times a second and cost ~30% CPU on the phone.
     */
    private final class CaretView extends View {
        static final int BOX_WIDTH = 96;
        static final int BOX_HEIGHT = 720;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float halfHeight;
        private float baseWidth;
        private boolean breathing;

        private final Runnable breathTick = new Runnable() {
            @Override
            public void run() {
                if (!breathing) return;
                long now = SystemClock.uptimeMillis();
                float phase = (now % CURSOR_BREATH_MS) / (float) CURSOR_BREATH_MS;
                float breath = 0.5f - 0.5f * (float) Math.cos(phase * Math.PI * 2f);
                setAlpha(0.40f + 0.60f * breath);
                setScaleX(0.86f + 0.14f * breath);
                MAIN.postDelayed(this, CURSOR_FRAME_MS);
            }
        };

        CaretView(Context context) {
            super(context);
            setClickable(false);
            setFocusable(false);
            paint.setColor(CHINA_RED);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setAlpha(255);
        }

        void place(float centerX, float centerY, float half, float width) {
            halfHeight = half;
            baseWidth = width;
            setX(centerX - BOX_WIDTH / 2f);
            setY(centerY - BOX_HEIGHT / 2f);
            if (getVisibility() != VISIBLE) setVisibility(VISIBLE);
            invalidate();
            if (!breathing) {
                breathing = true;
                MAIN.removeCallbacks(breathTick);
                MAIN.post(breathTick);
            }
        }

        void stop() {
            breathing = false;
            MAIN.removeCallbacks(breathTick);
            setAlpha(1f);
            if (getVisibility() != INVISIBLE) setVisibility(INVISIBLE);
        }

        @Override
        protected void onDetachedFromWindow() {
            stop();
            super.onDetachedFromWindow();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            // Alpha (0.40-1.00) and width (x0.86-1.00) are set by breathTick.
            float clampedHalf = Math.min(halfHeight, BOX_HEIGHT / 2f - baseWidth / 2f - 2f);
            paint.setStrokeWidth(baseWidth);
            float cx = BOX_WIDTH / 2f;
            float cy = BOX_HEIGHT / 2f;
            canvas.drawLine(cx, cy - clampedHalf, cx, cy + clampedHalf, paint);
        }
    }

    private boolean backgroundLogged;
    private Integer sampledBackground;
    private int sampledSourceColor;
    private boolean backgroundSampling;

    private void drawReaderBackground(Canvas canvas) {
        Drawable drawable = null;
        int meanColor = 0;
        if (background != null) {
            try {
                drawable = (Drawable) XposedHelpers.getObjectField(background, "a");
                meanColor = intField(background, "b");
            } catch (Throwable ignored) {}
        }
        if (!backgroundLogged && background != null) {
            backgroundLogged = true;
            int drawableColor = drawable instanceof ColorDrawable
                    ? ((ColorDrawable) drawable).getColor() : 0;
            CopyModule.log("reader background: mean=0x" + Integer.toHexString(meanColor)
                    + ", drawable=" + (drawable == null ? "null" : drawable.getClass().getName())
                    + ", drawableColor=0x" + Integer.toHexString(drawableColor)
                    + ", base=0x" + Integer.toHexString(windowBaseColor())
                    + ", paperTinted=" + paperTinted);
        }
        if (meanColor == 0) meanColor = 0xFFF7F3EE;
        canvas.save();
        float clipTop = 0f;
        if (originalPage != null) {
            // Keep the app's chapter header visible. Only the original body area needs
            // an opaque underlay; covering the whole window would erase that header.
            float bodyTop = floatField(originalPage, "f");
            if (!sourceLines.isEmpty()) bodyTop = Math.min(bodyTop, sourceLines.get(0).top);
            float pageHeight = floatField(originalPage, "e");
            float scaleY = pageHeight > 0 ? getHeight() / pageHeight : 1f;
            clipTop = Math.max(0f, bodyTop * scaleY - 2f);
            canvas.clipRect(0, clipTop, getWidth(), getHeight());
        }
        if (COPY_BG_PINK != 0 && paperTinted) {
            // v0.8.1: Vox itself now paints the whole screen with this same color (temporary
            // in-memory bgStr/bgType override), so the body underlay can be one flat color —
            // header strip above the clip stays transparent and shows Vox's matching pink.
            canvas.drawColor(COPY_BG_PINK);
        } else if (COPY_BG_PINK != 0) {
            // Fallback if the reader config override could not be applied: fade from the
            // sampled header pink into the copy pink to avoid a hard seam.
            int seamColor = sampledBackground != null
                    ? sampledBackground
                    : (drawable instanceof ColorDrawable
                            ? compositeOverBase(((ColorDrawable) drawable).getColor(), windowBaseColor())
                            : (0xFF000000 | (meanColor & 0x00FFFFFF)));
            float fadeEnd = clipTop + COPY_BG_FADE_PX;
            if (clipTop > 0f && fadeEnd < getHeight()) {
                Paint fade = new Paint();
                fade.setShader(new LinearGradient(0, clipTop, 0, fadeEnd,
                        seamColor, COPY_BG_PINK, Shader.TileMode.CLAMP));
                canvas.drawRect(0, clipTop, getWidth(), getHeight(), fade);
                fade.setShader(null);
            } else {
                canvas.drawColor(COPY_BG_PINK);
            }
        } else if (drawable instanceof ColorDrawable) {
            if (sampledBackground != null) {
                canvas.drawColor(sampledBackground);
            } else {
                // Fallback when PixelCopy is unavailable: the reader stores page colors with
                // alpha and composites them over the window base.
                canvas.drawColor(compositeOverBase(((ColorDrawable) drawable).getColor(), windowBaseColor()));
            }
        } else {
            canvas.drawColor(0xFF000000 | (meanColor & 0x00FFFFFF));
            if (drawable != null) {
                Drawable.ConstantState state = drawable.getConstantState();
                if (state != null) drawable = state.newDrawable(activity.getResources());
                drawable.setBounds(0, 0, getWidth(), getHeight());
                drawable.draw(canvas);
            }
        }
        canvas.restore();
    }

    private int windowBaseColor() {
        int base = 0xFFFFFFFF;
        try {
            android.util.TypedValue value = new android.util.TypedValue();
            if (activity.getTheme().resolveAttribute(android.R.attr.windowBackground, value, true)
                    && value.type >= android.util.TypedValue.TYPE_FIRST_COLOR_INT
                    && value.type <= android.util.TypedValue.TYPE_LAST_COLOR_INT) {
                if (Color.alpha(value.data) == 255) base = value.data;
            }
        } catch (Throwable ignored) {}
        try {
            Drawable windowBackground = activity.getWindow().getDecorView().getBackground();
            if (windowBackground instanceof ColorDrawable) {
                int color = ((ColorDrawable) windowBackground).getColor();
                if (Color.alpha(color) == 255) base = color;
            }
        } catch (Throwable ignored) {}
        return base;
    }

    private static int compositeOverBase(int color, int base) {
        int alpha = Color.alpha(color);
        if (alpha == 255) return color;
        if (alpha == 0) return base;
        float a = alpha / 255f;
        int r = Math.round(Color.red(color) * a + Color.red(base) * (1f - a));
        int g = Math.round(Color.green(color) * a + Color.green(base) * (1f - a));
        int b = Math.round(Color.blue(color) * a + Color.blue(base) * (1f - a));
        return Color.rgb(r, g, b);
    }

    private void drawLinePair(Canvas canvas, PlacedLine placed) {
        SourceLine line = placed.line;
        List<String> input = graphemes(line.input);
        List<Glyph> slots = line.requiredGlyphs();
        // v0.10.0: 下一个待抄的原文单字（活动行光标所在槽）高亮为葡萄紫；其余原文用火红候选色。
        int nextSlot = placed.line == activeLine ? caretGraphemeIndex() : -1;
        for (int gi = 0; gi < line.glyphs.size(); gi++) {
            Glyph glyph = line.glyphs.get(gi);
            // Once a slot is copied correctly its original glyph above disappears (the column
            // stays empty); wrong or missing slots keep the original as a reference.
            int slot = gi - line.requiredStart;
            if (slot >= 0 && slot < slots.size() && slot < input.size()
                    && !isWrong(glyph.value, input.get(slot))) continue;
            boolean nextTarget = slot >= 0 && slot < slots.size() && slot == nextSlot;
            Paint paint = paintOriginal(glyph.style, nextTarget);
            canvas.drawText(glyph.value, glyph.left + glyph.glyphOffsetX,
                    placed.originalBaseline + (glyph.baseline - line.baseline), paint);
        }
        for (int i = 0; i < input.size() && i < slots.size(); i++) {
            Glyph glyph = slots.get(i);
            String typed = input.get(i);
            boolean wrong = isWrong(glyph.value, typed);
            Paint paint = paintTyped(glyph.style, wrong);
            /* Draw at the exact origin the reader uses for the original glyph so that a
               correctly typed character lands on the same column; centering by ink width
               shifted glyphs a few px and made narrow punctuation slots look off. */
            float x = glyph.left + glyph.glyphOffsetX;
            canvas.drawText(typed, x, placed.inputBaseline + (glyph.baseline - line.baseline), paint);
        }
    }

    private static final class CaretSpec {
        float x;
        float yCenter;
        float halfHeight;
        float baseWidth;
    }

    /** Caret geometry for the active pair, in page coordinates (same space as the glyphs). */
    private CaretSpec caretSpec(PlacedLine placed) {
        List<Glyph> slots = placed.line.requiredGlyphs();
        if (slots.isEmpty()) return null;
        Editable text = editor.getText();
        String content = text == null ? "" : text.toString();
        int sel = Math.max(0, editor.getSelectionStart());
        int cp = Character.codePointCount(content, 0, Math.min(sel, content.length()));
        cp = Math.max(0, Math.min(cp, slots.size()));
        float x;
        if (cp <= 0) x = slots.get(0).left;
        else if (cp >= slots.size()) x = slots.get(slots.size() - 1).right;
        else x = slots.get(cp).left;

        // Centre on this line's own text envelope (union of its glyphs' bounds, same box the
        // original line occupies), so the caret sits at the visual middle of the row's ink.
        float textSize = 0f;
        for (Glyph glyph : slots) {
            try { textSize = floatField(glyph.style, "b"); break; } catch (Throwable ignored) {}
        }
        if (textSize <= 0f) textSize = 42f;
        SourceLine line = placed.line;
        float envelopeTop = line.top - line.baseline;
        float envelopeBottom = line.bottom - line.baseline;
        CaretSpec spec = new CaretSpec();
        spec.x = x;
        spec.yCenter = placed.inputBaseline + (envelopeTop + envelopeBottom) / 2f;
        // Keep the caret short: height = 1.0 x textSize, reaching only a little past the ink.
        spec.halfHeight = textSize * 0.5f;
        spec.baseWidth = Math.max(2f, textSize * 0.10f);
        return spec;
    }

    private void applyCaret(CaretSpec spec, float sx, float sy) {
        if (caretView == null) return;
        if (spec == null) {
            caretView.stop();
            return;
        }
        caretView.place(spec.x * sx, spec.yCenter * sy, spec.halfHeight * sy, spec.baseWidth * sx);
    }

    /** v0.10.0: source text = fire-red candidate; the next glyph to copy = 葡萄紫 #6F2DA8. */
    private Paint paintOriginal(Object style, boolean nextTarget) {
        Paint paint = basePaint(style);
        paint.setColor(nextTarget ? SOURCE_PURPLE : fireRedColor);
        paint.setAlpha(255);
        return paint;
    }

    /** v0.10.0: correctly copied glyph = fire-red candidate; wrong glyph = original ink black. */
    private Paint paintTyped(Object style, boolean wrong) {
        Paint paint = basePaint(style);
        if (wrong) return paint;
        paint.setColor(fireRedColor);
        paint.setAlpha(255);
        return paint;
    }

    private Paint basePaint(Object style) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        int color = 0xFF222222;
        float textSize = 42f;
        String fontPath = "";
        String fontFamily = "sans-serif";
        int fontWeight = 400;
        boolean italic = false;
        try {
            color = intField(style, "a");
            textSize = floatField(style, "b");
            fontPath = (String) XposedHelpers.getObjectField(style, "c");
            fontFamily = (String) XposedHelpers.getObjectField(style, "m");
            fontWeight = intField(style, "d");
            italic = booleanField(style, "e");
            if (Color.alpha(color) == 0) {
                Object fallback = XposedHelpers.getObjectField(style, "v");
                if (fallback instanceof Number && ((Number) fallback).intValue() != 0) {
                    color = ((Number) fallback).intValue();
                }
            }
        } catch (Throwable ignored) {}
        paint.setColor(color);
        paint.setAlpha(Color.alpha(color));
        paint.setTextSize(textSize);
        paint.setTypeface(typefaceFor(fontPath, fontFamily, fontWeight, italic));
        return paint;
    }

    private Typeface typefaceFor(String path, String family, int weight, boolean italic) {
        String key = path + "|" + family + "|" + weight + "|" + italic;
        Typeface cached = typefaces.get(key);
        if (cached != null) return cached;
        Typeface result;
        try {
            if (path != null && !path.isEmpty() && new File(path).isFile()) {
                Typeface base = Typeface.createFromFile(path);
                result = Typeface.create(base, weight, italic);
            } else {
                Typeface base = Typeface.create(family == null ? "sans-serif" : family, Typeface.NORMAL);
                result = Typeface.create(base, weight, italic);
            }
        } catch (Throwable t) {
            result = Typeface.create(Typeface.DEFAULT, weight, italic);
        }
        typefaces.put(key, result);
        return result;
    }

    private boolean isFull(SourceLine line) {
        return line != null && graphemes(line.input).size() >= line.requiredCount();
    }

    private boolean isAllCorrect(SourceLine line) {
        if (!isFull(line)) return false;
        List<String> input = graphemes(line.input);
        List<Glyph> slots = line.requiredGlyphs();
        for (int i = 0; i < slots.size(); i++) {
            if (isWrong(slots.get(i).value, input.get(i))) return false;
        }
        return true;
    }

    private static boolean isWrong(String expected, String actual) {
        // Only commas and periods are strict punctuation. Other punctuation accepts any glyph.
        if (!expected.equals("，") && !expected.equals("。") &&
                !expected.equals(",") && !expected.equals(".") && isPunctuation(expected)) {
            return false;
        }
        return !expected.equals(actual);
    }

    private static boolean isPunctuation(String value) {
        if (value == null || value.isEmpty()) return false;
        int cp = value.codePointAt(0);
        switch (Character.getType(cp)) {
            case Character.CONNECTOR_PUNCTUATION:
            case Character.DASH_PUNCTUATION:
            case Character.START_PUNCTUATION:
            case Character.END_PUNCTUATION:
            case Character.INITIAL_QUOTE_PUNCTUATION:
            case Character.FINAL_QUOTE_PUNCTUATION:
            case Character.OTHER_PUNCTUATION:
                return true;
            default:
                return false;
        }
    }

    private static boolean isWhitespace(String value) {
        if (value == null || value.isEmpty()) return true;
        for (int offset = 0; offset < value.length();) {
            int cp = value.codePointAt(offset);
            if (!Character.isWhitespace(cp) && !Character.isSpaceChar(cp)) return false;
            offset += Character.charCount(cp);
        }
        return true;
    }

    private static int graphemeCount(CharSequence value) {
        if (value == null) return 0;
        int count = 0;
        int offset = 0;
        int length = value.length();
        while (offset < length) {
            offset += Character.charCount(Character.codePointAt(value, offset));
            count++;
        }
        return count;
    }

    private static int utf16OffsetForGrapheme(String value, int index) {
        if (value == null) return 0;
        int offset = 0;
        for (int i = 0; i < index && offset < value.length(); i++) {
            offset += Character.charCount(value.codePointAt(offset));
        }
        return Math.min(offset, value.length());
    }

    static List<String> graphemes(String value) {
        List<String> result = new ArrayList<>();
        if (value == null) return result;
        for (int offset = 0; offset < value.length();) {
            int cp = value.codePointAt(offset);
            int count = Character.charCount(cp);
            result.add(value.substring(offset, offset + count));
            offset += count;
        }
        return result;
    }

    private static String truncateGraphemes(String value, int count) {
        if (count <= 0) return "";
        int offset = 0;
        for (int i = 0; i < count && offset < value.length(); i++) {
            offset += Character.charCount(value.codePointAt(offset));
        }
        return value.substring(0, Math.min(offset, value.length()));
    }

    private static Object call(Object target, String method) {
        return XposedHelpers.callMethod(target, method);
    }

    private static float floatField(Object target, String fieldName) {
        Object value = XposedHelpers.getObjectField(target, fieldName);
        return value instanceof Number ? ((Number) value).floatValue() : 0f;
    }

    private static int intField(Object target, String fieldName) {
        Object value = XposedHelpers.getObjectField(target, fieldName);
        return value instanceof Number ? ((Number) value).intValue() : 0;
    }

    private static boolean booleanField(Object target, String fieldName) {
        Object value = XposedHelpers.getObjectField(target, fieldName);
        return value instanceof Boolean && (Boolean) value;
    }

    private static float floatCall(Object target, String method) {
        Object value = call(target, method);
        return value instanceof Number ? ((Number) value).floatValue() : 0f;
    }

    private static int intCall(Object target, String method) {
        Object value = call(target, method);
        return value instanceof Number ? ((Number) value).intValue() : 0;
    }

    private static boolean booleanCall(Object target, String method) {
        Object value = call(target, method);
        return value instanceof Boolean && (Boolean) value;
    }

    private static String keyName(KeyEvent event) {
        return event == null ? "null" : KeyEvent.keyCodeToString(event.getKeyCode()) + "/" + event.getAction();
    }

    private final class HiddenEditText extends EditText {
        HiddenEditText(Context context) { super(context); }

        @Override
        protected void onSelectionChanged(int selStart, int selEnd) {
            super.onSelectionChanged(selStart, selEnd);
            if (canvasView != null) canvasView.invalidate();
        }

        @Override
        public InputConnection onCreateInputConnection(EditorInfo outAttrs) {
            InputConnection base = super.onCreateInputConnection(outAttrs);
            return base == null ? null : new CopyInputConnection(base, true);
        }

        @Override
        public boolean onKeyPreIme(int keyCode, KeyEvent event) {
            CopyModule.log("IME onKeyPreIme=" + KeyEvent.keyCodeToString(keyCode) + "/" + event.getAction());
            if (keyCode == KeyEvent.KEYCODE_BACK) {
                if (event.getAction() == KeyEvent.ACTION_DOWN) hideKeyboard();
                return true;
            }
            return super.onKeyPreIme(keyCode, event);
        }
    }

    private final class CopyInputConnection extends InputConnectionWrapper {
        CopyInputConnection(InputConnection target, boolean mutable) { super(target, mutable); }

        @Override
        public boolean sendKeyEvent(KeyEvent event) {
            CopyModule.log("IME IC sendKeyEvent=" + keyName(event));
            int key = event.getKeyCode();
            if (key == KeyEvent.KEYCODE_ENTER || key == KeyEvent.KEYCODE_NUMPAD_ENTER) {
                if (event.getAction() == KeyEvent.ACTION_DOWN) manualNextLine();
                return true;
            }
            if (key == KeyEvent.KEYCODE_DEL) {
                if (canDeleteToPreviousLine()) {
                    if (event.getAction() == KeyEvent.ACTION_DOWN) previousLine();
                    return true;
                }
                return super.sendKeyEvent(event);
            }
            return super.sendKeyEvent(event);
        }

        @Override
        public boolean setComposingText(CharSequence text, int newCursorPosition) {
            imeComposing = text != null && text.length() > 0;
            return super.setComposingText(text, newCursorPosition);
        }

        @Override
        public boolean setComposingRegion(int start, int end) {
            imeComposing = end > start;
            return super.setComposingRegion(start, end);
        }

        @Override
        public boolean finishComposingText() {
            imeComposing = false;
            return super.finishComposingText();
        }

        @Override
        public boolean commitText(CharSequence text, int newCursorPosition) {
            imeComposing = false;
            CopyModule.log("IME IC commitText length=" + (text == null ? -1 : text.length()));
            if (text != null && text.toString().contains("\n")) {
                manualNextLine();
                return true;
            }
            return super.commitText(text, newCursorPosition);
        }

        @Override
        public boolean deleteSurroundingText(int beforeLength, int afterLength) {
            CopyModule.log("IME IC deleteSurroundingText=" + beforeLength + "/" + afterLength +
                    ", selection=" + editor.getSelectionStart() + ", composing=" + isComposing());
            if (beforeLength > 0 && canDeleteToPreviousLine()) {
                previousLine();
                return true;
            }
            return super.deleteSurroundingText(beforeLength, afterLength);
        }

        @Override
        public boolean deleteSurroundingTextInCodePoints(int beforeLength, int afterLength) {
            CopyModule.log("IME IC deleteCodePoints=" + beforeLength + "/" + afterLength +
                    ", selection=" + editor.getSelectionStart() + ", composing=" + isComposing());
            if (beforeLength > 0 && canDeleteToPreviousLine()) {
                previousLine();
                return true;
            }
            return super.deleteSurroundingTextInCodePoints(beforeLength, afterLength);
        }

        @Override
        public boolean performEditorAction(int editorAction) {
            CopyModule.log("IME IC performEditorAction=" + editorAction);
            manualNextLine();
            return true;
        }
    }

    private static final class Glyph {
        final Object style;
        final String value;
        final float left, right, top, bottom, baseline, glyphOffsetX;
        final int chapterPosition;

        Glyph(Object element) {
            Object bounds = XposedHelpers.getObjectField(element, "a");
            value = (String) XposedHelpers.getObjectField(element, "c");
            style = XposedHelpers.getObjectField(element, "d");
            left = floatField(bounds, "a");
            right = floatField(bounds, "c");
            top = floatField(bounds, "b");
            bottom = floatField(bounds, "d");
            baseline = floatField(element, "b");
            glyphOffsetX = floatField(element, "p");
            chapterPosition = intField(element, "i");
        }

        float width() { return right - left; }
    }

    private static final class SourceLine {
        final List<Glyph> glyphs;
        final String text;
        final String key;
        final float top, bottom, baseline;
        final int requiredStart, requiredEnd;
        final int chapterIndex, chapterPos;
        float advance;
        String input = "";

        SourceLine(Object originalPage, List<Glyph> source) {
            glyphs = new ArrayList<>(source);
            float minTop = Float.MAX_VALUE, maxBottom = -Float.MAX_VALUE;
            for (Glyph glyph : glyphs) {
                minTop = Math.min(minTop, glyph.top);
                maxBottom = Math.max(maxBottom, glyph.bottom);
            }
            top = minTop;
            bottom = maxBottom;
            baseline = glyphs.get(0).baseline;
            StringBuilder textBuilder = new StringBuilder();
            for (Glyph glyph : glyphs) textBuilder.append(glyph.value);
            text = textBuilder.toString();
            int start = 0;
            int end = glyphs.size() - 1;
            while (start <= end && isWhitespace(glyphs.get(start).value)) start++;
            while (end >= start && isWhitespace(glyphs.get(end).value)) end--;
            requiredStart = start;
            requiredEnd = end;
            int index = 0;
            try {
                Object id = XposedHelpers.getObjectField(originalPage, "a");
                index = intField(id, "a");
            } catch (Throwable ignored) {}
            chapterIndex = index;
            chapterPos = requiredCount() > 0 ? glyphs.get(start).chapterPosition : glyphs.get(0).chapterPosition;
            key = CopyStore.lineKey(chapterIndex, chapterPos, text);
        }

        int requiredCount() { return Math.max(0, requiredEnd - requiredStart + 1); }
        List<Glyph> requiredGlyphs() { return glyphs.subList(requiredStart, requiredEnd + 1); }
    }

    private static final class PlacedLine {
        SourceLine line;
        float originalBaseline;
        float inputBaseline;
        float inputTop;
        float inputBottom;
    }

    private static final class CopyPage {
        final List<PlacedLine> lines = new ArrayList<>();
    }
}
