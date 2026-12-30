package com.seashell.legadocopy;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/** Hook mapping for the obfuscated Legado Vox 1.4.0 (10028) installed on the phone. */
final class ReaderHook {
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static Object controller;
    private static Object session;
    private static Activity activity;
    private static Object pageWindow;
    private static Object background;
    private static CopyOverlay overlay;
    private static boolean attached;
    private static boolean foreground = true;
    private static boolean receiverRegistered;
    private static boolean turning;
    private static ClassLoader appClassLoader;
    private static Class<?> textElementClass;
    private static String pendingEnterKey;
    private static boolean pendingEnterFirst;
    private static boolean pendingEnterAny;

    // v0.8.1: while copy mode is up, the reader's own paper color is temporarily switched to
    // COPY_BG_PINK in memory (ReadBookConfig.durConfig.bgStr / bgType), so Vox paints the whole
    // screen — chapter header strip included — with the same pink our body underlay uses.
    private static Object paperConfig;
    private static String paperOldBgStr;
    private static int paperOldBgType;
    private static boolean paperTintActive;
    private static boolean paperTintFailed;

    private ReaderHook() {}

    private static final BroadcastReceiver toggleReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            MAIN.post(ReaderHook::toggleCopyMode);
        }
    };

    private static final Runnable heartbeat = new Runnable() {
        @Override
        public void run() {
            publishReaderState();
            if (overlay != null && foreground) publishCopyMode(true);
            if (attached) MAIN.postDelayed(this, 5000L);
        }
    };

    static void install(final XC_LoadPackage.LoadPackageParam lpparam) {
        appClassLoader = lpparam.classLoader;
        final Class<?> controllerClass = XposedHelpers.findClass("bx.sb", appClassLoader);
        final Class<?> sessionClass = XposedHelpers.findClass("bx.a10", appClassLoader);
        final Class<?> windowClass = XposedHelpers.findClass("mt.t", appClassLoader);
        final Class<?> backgroundClass = XposedHelpers.findClass("bx.p00", appClassLoader);
        final Class<?> attachLambdaClass = XposedHelpers.findClass("bx.sa", appClassLoader);
        final Class<?> disposeLambdaClass = XposedHelpers.findClass("a2.u0", appClassLoader);
        textElementClass = XposedHelpers.findClass("mt.i", appClassLoader);

        // bx.sa(case 2) is onComposeRendererAttached: it publishes surface.attached and registers render.
        XposedHelpers.findAndHookMethod(attachLambdaClass, "invoke", Object.class, new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                try {
                    int kind = ((Number) XposedHelpers.getObjectField(param.thisObject, "i")).intValue();
                    if (kind != 2) return;
                    Object owner = XposedHelpers.getObjectField(param.thisObject, "X");
                    MAIN.post(() -> attach(owner));
                } catch (Throwable t) {
                    CopyModule.error("reader attach callback failed", t);
                }
            }
        });

        // a2.u0(case 7) is the DisposableEffect onDispose (onComposeRendererDetached).
        XposedHelpers.findAndHookMethod(disposeLambdaClass, "a", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                try {
                    int kind = ((Number) XposedHelpers.getObjectField(param.thisObject, "a")).intValue();
                    Object owner = XposedHelpers.getObjectField(param.thisObject, "b");
                    if (kind == 7 && owner == controller) MAIN.post(ReaderHook::detach);
                } catch (Throwable ignored) {}
            }
        });

        // sb.i0(mt.t) publishes a new ReaderPageWindow (1.4.0; 1.2.0 called it h0).
        XC_MethodHook publishHook = new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                onPageWindowPublished(param.thisObject, param.args[0]);
            }
        };
        boolean publishHooked = false;
        for (String name : new String[]{"i0", "h0"}) {
            try {
                XposedHelpers.findAndHookMethod(controllerClass, name, windowClass, publishHook);
                publishHooked = true;
                CopyModule.log("page window hook installed on bx.sb." + name);
                break;
            } catch (Throwable ignored) {}
        }
        if (!publishHooked) {
            CopyModule.error("page window hook not found (bx.sb.i0)", new IllegalStateException("missing"));
        }

        // a10.e(bx.p00) publishes ReaderBackgroundState (submitBackground).
        XposedHelpers.findAndHookMethod(sessionClass, "e", backgroundClass, new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                if (session == null) session = param.thisObject;
                if (session == param.thisObject) {
                    background = param.args[0];
                    if (overlay != null) overlay.setReaderBackground(background);
                }
            }
        });

        // ReadBookViewModel.L(intent): swallow menu toggles while the copy overlay is up.
        // The overlay itself handles all touches; this only guards non-touch toggles.
        try {
            final Class<?> intentClass = XposedHelpers.findClass("bx.gq", appClassLoader);
            final Class<?> toggleMenuClass = XposedHelpers.findClass("bx.yp", appClassLoader);
            XposedHelpers.findAndHookMethod(XposedHelpers.findClass("bx.ay", appClassLoader), "L", intentClass,
                    new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            if (overlay != null && param.args[0] != null &&
                                    toggleMenuClass.isInstance(param.args[0])) {
                                param.setResult(null);
                            }
                        }
                    });
        } catch (Throwable t) {
            CopyModule.error("menu toggle guard not installed", t);
        }

        final Class<?> mainActivity = XposedHelpers.findClass("io.legado.app.ui.main.MainActivity", appClassLoader);
        XposedHelpers.findAndHookMethod(mainActivity, "onKeyDown", int.class, KeyEvent.class,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        if (overlay == null) return;
                        int keyCode = (int) param.args[0];
                        KeyEvent event = (KeyEvent) param.args[1];
                        if (overlay.handleKeyDown(keyCode, event)) param.setResult(true);
                    }
                });
        XposedHelpers.findAndHookMethod(mainActivity, "onKeyUp", int.class, KeyEvent.class,
                new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        if (overlay == null) return;
                        int keyCode = (int) param.args[0];
                        if (overlay.isPageKey(keyCode) || keyCode == KeyEvent.KEYCODE_BACK ||
                                keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER ||
                                keyCode == KeyEvent.KEYCODE_DEL) {
                            param.setResult(true);
                        }
                    }
                });
        XposedHelpers.findAndHookMethod(Activity.class, "onResume", new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                if (activity == param.thisObject) {
                    foreground = true;
                    publishReaderState();
                    if (overlay != null) {
                        publishCopyMode(true);
                        overlay.onHostResume();
                    }
                }
            }
        });
        XposedHelpers.findAndHookMethod(Activity.class, "onPause", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (activity == param.thisObject) {
                    foreground = false;
                    // Copy mode is deliberately NOT closed here: screen-off, charging
                    // popups or another app pausing the reader must not end copying.
                    // Only the power + volume-down chord (or the activity ending) exits.
                    if (overlay != null) overlay.onHostPause();
                    publishReaderState();
                    // Leaving the reader (home, another app, screen off) restores the status bar
                    // right side; onResume puts the blank state back while copy mode is still up.
                    publishCopyMode(false);
                }
            }
        });
        XposedHelpers.findAndHookMethod(Activity.class, "onDestroy", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (activity == param.thisObject) detach();
            }
        });
        CopyModule.log("reader hooks installed for obfuscated 1.4.0");
    }

    private static void attach(Object newController) {
        try {
            controller = newController;
            session = XposedHelpers.getObjectField(controller, "c");
            activity = (Activity) XposedHelpers.getObjectField(controller, "a");
            Object uiState = XposedHelpers.getObjectField(session, "Z");
            Object window = XposedHelpers.getObjectField(uiState, "a");
            // 1.4.0 may publish a "加载数据中…" placeholder before the real page arrives.
            pageWindow = isPlaceholderWindow(window) ? null : window;
            background = XposedHelpers.getObjectField(uiState, "c");
            attached = true;
            foreground = true;
            if (!receiverRegistered) {
                IntentFilter filter = new IntentFilter(CopyModule.ACTION_TOGGLE);
                if (Build.VERSION.SDK_INT >= 33) {
                    activity.registerReceiver(toggleReceiver, filter, Context.RECEIVER_EXPORTED);
                } else {
                    activity.registerReceiver(toggleReceiver, filter);
                }
                receiverRegistered = true;
            }
            MAIN.removeCallbacks(heartbeat);
            MAIN.post(heartbeat);
            CopyModule.log("reader attached, pageWindow=" + (pageWindow != null));
        } catch (Throwable t) {
            CopyModule.error("reader attach failed", t);
        }
    }

    private static void detach() {
        clearPendingEnter();
        closeOverlay();
        restorePaperTint();
        attached = false;
        MAIN.removeCallbacks(heartbeat);
        publishReaderState();
        if (receiverRegistered && activity != null) {
            try { activity.unregisterReceiver(toggleReceiver); } catch (Throwable ignored) {}
        }
        receiverRegistered = false;
        controller = null;
        session = null;
        pageWindow = null;
        background = null;
        CopyModule.log("reader detached");
    }

    private static void publishReaderState() {
        if (activity == null) return;
        Intent state = new Intent(CopyModule.ACTION_READER_STATE);
        state.setPackage("android");
        state.putExtra("active", attached && foreground);
        try { activity.sendBroadcast(state); } catch (Throwable ignored) {}
    }

    /** v0.8.4: tell SystemUI whether the copy overlay is up (hide the whole right status-bar area). */
    private static void publishCopyMode(boolean active) {
        if (activity == null) return;
        Intent state = new Intent(CopyModule.ACTION_COPY_MODE_STATE);
        state.setPackage(CopyModule.SYSTEMUI_PACKAGE);
        state.putExtra("active", active);
        state.addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
        try { activity.sendBroadcast(state); } catch (Throwable ignored) {}
    }

    /** True while the reader is showing its "loading data" placeholder instead of a real page. */
    private static boolean isPlaceholderWindow(Object window) {
        if (window == null) return true;
        try {
            Object page = XposedHelpers.getObjectField(window, "b");
            if (page == null) return true;
            try {
                Object placeholder = XposedHelpers.getObjectField(page, "s");
                if (placeholder instanceof Boolean) return (Boolean) placeholder;
            } catch (Throwable ignored) {
                // 1.2.0 had no isPlaceholder flag; fall back to the loading text.
            }
            Object text = XposedHelpers.getObjectField(page, "c");
            if (text instanceof String) {
                String value = ((String) text).trim();
                if (value.equals("加载数据中…") || value.equals("加载数据中...") || value.equals("正在加载…")) {
                    return true;
                }
                if (activity != null) {
                    try {
                        int id = activity.getResources().getIdentifier(
                                "data_loading", "string", CopyModule.TARGET_PACKAGE);
                        if (id != 0 && value.equals(activity.getString(id).trim())) return true;
                    } catch (Throwable ignored) {}
                }
            }
            return false;
        } catch (Throwable t) {
            return false;
        }
    }

    private static boolean isWindowAtBookStart(Object window) {
        if (window == null) return false;
        try {
            Object page = XposedHelpers.getObjectField(window, "b");
            if (page == null) return false;
            Object id = XposedHelpers.getObjectField(page, "a");
            int chapterIndex = XposedHelpers.getIntField(id, "a");
            int pageIndex = XposedHelpers.getIntField(id, "b");
            return chapterIndex == 0 && pageIndex == 0;
        } catch (Throwable t) {
            return false;
        }
    }

    private static boolean hasPendingEnter() {
        return pendingEnterKey != null || pendingEnterFirst || pendingEnterAny;
    }

    private static void clearPendingEnter() {
        pendingEnterKey = null;
        pendingEnterFirst = false;
        pendingEnterAny = false;
    }

    private static void onPageWindowPublished(Object owner, Object window) {
        if (owner != controller || window == null) return;
        if (isPlaceholderWindow(window)) {
            CopyModule.log("ignored placeholder reader page");
            return;
        }
        pageWindow = window;
        if (pendingEnterFirst) {
            if (isWindowAtBookStart(window)) {
                pendingEnterFirst = false;
                CopyModule.log("copy mode enter: reached book start page");
                if (overlay == null) enterOverlay(window);
            }
            return;
        }
        if (pendingEnterKey != null) {
            if (CopyOverlay.pageHasLineKey(window, textElementClass, pendingEnterKey)) {
                pendingEnterKey = null;
                CopyModule.log("copy mode enter: reader reached last copy page");
                if (overlay == null) enterOverlay(window);
            } else {
                CopyModule.log("jumped reader page does not contain last copy line");
            }
            return;
        }
        if (pendingEnterAny) {
            pendingEnterAny = false;
            CopyModule.log("copy mode enter: reader page ready");
            if (overlay == null) enterOverlay(window);
            return;
        }
        if (overlay != null && !turning) overlay.onExternalWindow(window);
    }

    private static void toggleCopyMode() {
        if (!attached || activity == null) return;
        if (overlay != null) {
            closeOverlay();
            return;
        }
        if (hasPendingEnter()) {
            clearPendingEnter();
            CopyModule.log("copy mode enter cancelled");
            return;
        }
        String lastKey = "";
        try {
            lastKey = CopyStore.open(activity).lastLineKey;
        } catch (Throwable t) {
            CopyModule.error("read copy store failed", t);
        }
        if (pageWindow == null) {
            // The reader is still on its loading placeholder. Wait for the real page;
            // if there is saved progress, jump to it right away.
            if (lastKey != null && !lastKey.isEmpty()) {
                int[] position = CopyOverlay.parseLineKey(lastKey);
                if (position != null) {
                    jumpToLastLine(lastKey, position[0], position[1]);
                    return;
                }
            }
            pendingEnterAny = true;
            CopyModule.log("copy mode enter: waiting for real reader page");
            MAIN.postDelayed(() -> {
                if (pendingEnterAny) {
                    pendingEnterAny = false;
                    CopyModule.log("copy enter timed out: reader has no real page");
                }
            }, 3000L);
            return;
        }
        if (lastKey != null && !lastKey.isEmpty()
                && !CopyOverlay.pageHasLineKey(pageWindow, textElementClass, lastKey)) {
            int[] position = CopyOverlay.parseLineKey(lastKey);
            if (position != null) {
                jumpToLastLine(lastKey, position[0], position[1]);
                return;
            }
        }
        enterOverlay(pageWindow);
    }

    private static void jumpToLastLine(String key, int chapterIndex, int chapterPos) {
        pendingEnterKey = key;
        CopyModule.log("copy mode enter: jumping reader to last position " + chapterIndex + ":" + chapterPos);
        jumpToPosition(chapterIndex, chapterPos);
        MAIN.postDelayed(() -> {
            if (pendingEnterKey != null) {
                CopyModule.log("copy jump timed out, entering on current page");
                pendingEnterKey = null;
                if (overlay == null && attached && pageWindow != null) enterOverlay(pageWindow);
            }
        }, 3500L);
    }

    /** Called by the overlay after the user confirmed clearing this book's copy record. */
    static void restartFromBookStart(CopyOverlay old) {
        if (overlay == old) overlay = null;
        try {
            if (activity != null) {
                ViewGroup content = activity.findViewById(android.R.id.content);
                if (content != null) content.removeView(old);
            }
        } catch (Throwable t) {
            CopyModule.error("remove cleared overlay failed", t);
        }
        if (!attached) {
            publishCopyMode(false);
            return;
        }
        clearPendingEnter();
        pendingEnterFirst = true;
        CopyModule.log("copy record cleared, restarting from book start (chapter 0, pos 0)");
        jumpToPosition(0, 0);
        MAIN.postDelayed(() -> {
            if (pendingEnterFirst && overlay == null && pageWindow != null && isWindowAtBookStart(pageWindow)) {
                pendingEnterFirst = false;
                CopyModule.log("copy mode enter: already at book start page");
                enterOverlay(pageWindow);
            }
        }, 500L);
        MAIN.postDelayed(() -> {
            if (pendingEnterFirst) {
                pendingEnterFirst = false;
                CopyModule.log("book start jump timed out, entering on current page");
                if (overlay == null && attached && pageWindow != null) enterOverlay(pageWindow);
            }
        }, 3000L);
    }

    /** v0.8.1: temporarily tint the reader's own paper color in memory while copy mode is up. */
    static boolean applyPaperTint(int color) {
        if (paperTintActive) return true;
        if (paperTintFailed || controller == null || appClassLoader == null) return false;
        Object durConfig = null;
        String oldStr = null;
        int oldType = 0;
        try {
            Class<?> configClass = XposedHelpers.findClass(
                    "io.legado.app.help.config.ReadBookConfig", appClassLoader);
            Object readBookConfig = XposedHelpers.getStaticObjectField(configClass, "INSTANCE");
            durConfig = XposedHelpers.callMethod(readBookConfig, "getDurConfig");
            oldStr = (String) XposedHelpers.getObjectField(durConfig, "bgStr");
            oldType = XposedHelpers.getIntField(durConfig, "bgType");
            String hex = String.format("#%06X", 0xFFFFFF & color);
            XposedHelpers.setObjectField(durConfig, "bgStr", hex);
            XposedHelpers.setObjectField(durConfig, "bgType", Integer.valueOf(0));
            paperConfig = durConfig;
            paperOldBgStr = oldStr;
            paperOldBgType = oldType;
            paperTintActive = true;
            CopyModule.log("paper tint: reader bgType " + oldType + " -> 0, bgStr " + oldStr + " -> " + hex);
            rebuildStyleConfig("tint");
            return true;
        } catch (Throwable t) {
            paperTintFailed = true;
            paperTintActive = false;
            // Best-effort rollback if only one of the two fields was changed.
            if (durConfig != null) {
                try {
                    if (oldStr != null) XposedHelpers.setObjectField(durConfig, "bgStr", oldStr);
                } catch (Throwable ignored) {}
                try {
                    XposedHelpers.setObjectField(durConfig, "bgType", Integer.valueOf(oldType));
                } catch (Throwable ignored) {}
            }
            paperConfig = null;
            paperOldBgStr = null;
            CopyModule.error("paper tint apply failed; falling back to sampled gradient", t);
            return false;
        }
    }

    static void restorePaperTint() {
        if (!paperTintActive) return;
        paperTintActive = false;
        try {
            if (paperConfig != null) {
                XposedHelpers.setObjectField(paperConfig, "bgStr", paperOldBgStr);
                XposedHelpers.setObjectField(paperConfig, "bgType", Integer.valueOf(paperOldBgType));
            }
            CopyModule.log("paper tint restored: bgType " + paperOldBgType + ", bgStr " + paperOldBgStr);
            if (controller != null && appClassLoader != null) rebuildStyleConfig("restore");
        } catch (Throwable t) {
            CopyModule.error("paper tint restore failed", t);
        } finally {
            paperConfig = null;
            paperOldBgStr = null;
            paperOldBgType = 0;
        }
    }

    private static void rebuildStyleConfig(String why) {
        try {
            Object viewModel = XposedHelpers.getObjectField(controller, "b");
            XposedHelpers.callMethod(viewModel, "R");
            CopyModule.log("paper tint: style config rebuilt (" + why + ")");
        } catch (Throwable t) {
            CopyModule.error("paper tint rebuild failed (" + why + ")", t);
        }
    }

    private static void enterOverlay(Object window) {
        try {
            ViewGroup content = activity.findViewById(android.R.id.content);
            overlay = new CopyOverlay(activity, controller, window, background);
            content.addView(overlay, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            overlay.bringToFront();
            overlay.post(() -> {
                if (overlay != null) overlay.showKeyboard();
            });
            publishCopyMode(true);
            CopyModule.log("copy mode entered");
        } catch (Throwable t) {
            overlay = null;
            publishCopyMode(false);
            restorePaperTint();
            CopyModule.error("enter copy mode failed", t);
        }
    }

    static Object currentPageWindow() {
        return pageWindow;
    }

    /** Opens the reader at a chapter position through Legado's own OpenChapterResult event. */
    static void jumpToPosition(int chapterIndex, int chapterPos) {
        if (controller == null) return;
        try {
            Object viewModel = XposedHelpers.getObjectField(controller, "b");
            Class<?> qjClass = XposedHelpers.findClass("bx.qj", appClassLoader);
            Object event = qjClass.getConstructor(int.class, int.class, boolean.class)
                    .newInstance(chapterIndex, chapterPos, false);
            XposedHelpers.callMethod(viewModel, "L", event);
            CopyModule.log("requested reader jump chapter=" + chapterIndex + ", pos=" + chapterPos);
        } catch (Throwable t) {
            CopyModule.error("reader jump failed", t);
        }
    }

    private static void closeOverlay() {
        if (overlay == null) {
            publishCopyMode(false);
            return;
        }
        clearPendingEnter();
        CopyOverlay old = overlay;
        overlay = null;
        try { old.ensureReaderPage(); } catch (Throwable t) { CopyModule.error("sync reader page on exit failed", t); }
        old.close();
        if (activity != null) {
            ViewGroup content = activity.findViewById(android.R.id.content);
            content.removeView(old);
        }
        restorePaperTint();
        publishCopyMode(false);
        CopyModule.log("copy mode exited");
    }

    static Object turnOriginalPage(boolean next) {
        if (controller == null) return null;
        turning = true;
        try {
            Class<?> directionClass = XposedHelpers.findClass("cx.a", appClassLoader);
            Object direction = XposedHelpers.getStaticObjectField(directionClass, next ? "Y" : "X");
            Object result = XposedHelpers.callMethod(controller, "h", new Object[]{direction, null});
            if (result != null) pageWindow = result;
            return result;
        } catch (Throwable t) {
            CopyModule.error("turn original page failed", t);
            return null;
        } finally {
            turning = false;
        }
    }
}