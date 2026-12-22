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

/** Hook mapping for the obfuscated Legado Vox 1.2.0 (10023) installed on the phone. */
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
            if (attached) MAIN.postDelayed(this, 5000L);
        }
    };

    static void install(final XC_LoadPackage.LoadPackageParam lpparam) {
        appClassLoader = lpparam.classLoader;
        final Class<?> controllerClass = XposedHelpers.findClass("bx.sb", appClassLoader);
        final Class<?> sessionClass = XposedHelpers.findClass("bx.u00", appClassLoader);
        final Class<?> windowClass = XposedHelpers.findClass("mt.t", appClassLoader);
        final Class<?> backgroundClass = XposedHelpers.findClass("bx.i00", appClassLoader);
        final Class<?> attachLambdaClass = XposedHelpers.findClass("bx.sa", appClassLoader);
        final Class<?> disposeLambdaClass = XposedHelpers.findClass("a2.u0", appClassLoader);
        final Class<?> routeDisposeClass = XposedHelpers.findClass("vy.x2", appClassLoader);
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

        // a2.u0(case 7) is renderer disposal; vy.x2 is the whole reader route disposal.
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
        XposedHelpers.findAndHookMethod(routeDisposeClass, "a", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                try {
                    Object owner = XposedHelpers.getObjectField(param.thisObject, "e");
                    if (owner == controller) MAIN.post(ReaderHook::detach);
                } catch (Throwable ignored) {}
            }
        });

        // sb.a0() is toggleMenu. The overlay itself handles all touches while copying.
        XposedHelpers.findAndHookMethod(controllerClass, "a0", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (overlay != null) param.setResult(null);
            }
        });

        // sb.h0(mt.t) publishes a new ReaderPageWindow.
        XposedHelpers.findAndHookMethod(controllerClass, "h0", windowClass, new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                if (controller != param.thisObject) return;
                pageWindow = param.args[0];
                if (pendingEnterKey != null) {
                    if (CopyOverlay.pageHasLineKey(pageWindow, textElementClass, pendingEnterKey)) {
                        pendingEnterKey = null;
                        if (overlay == null) {
                            CopyModule.log("copy mode enter: reader reached last copy page");
                            enterOverlay(pageWindow);
                        }
                    } else {
                        CopyModule.log("jumped reader page does not contain last copy line");
                    }
                    return;
                }
                if (overlay != null && !turning) overlay.onExternalWindow(pageWindow);
            }
        });
        // u00.e(bx.i00) publishes ReaderBackgroundState.
        XposedHelpers.findAndHookMethod(sessionClass, "e", backgroundClass, new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                if (session == param.thisObject) {
                    background = param.args[0];
                    if (overlay != null) overlay.setReaderBackground(background);
                }
            }
        });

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
                    if (overlay != null) overlay.onHostResume();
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
                }
            }
        });
        XposedHelpers.findAndHookMethod(Activity.class, "onDestroy", new XC_MethodHook() {
            @Override
            protected void beforeHookedMethod(MethodHookParam param) {
                if (activity == param.thisObject) detach();
            }
        });
        CopyModule.log("reader hooks installed for obfuscated 1.2.0");
    }

    private static void attach(Object newController) {
        try {
            controller = newController;
            session = XposedHelpers.getObjectField(controller, "c");
            activity = (Activity) XposedHelpers.getObjectField(controller, "a");
            Object uiState = XposedHelpers.getObjectField(session, "Z");
            pageWindow = XposedHelpers.getObjectField(uiState, "a");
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
        pendingEnterKey = null;
        closeOverlay();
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

    private static void toggleCopyMode() {
        if (!attached || activity == null) return;
        if (overlay != null) {
            closeOverlay();
            return;
        }
        if (pendingEnterKey != null) {
            pendingEnterKey = null;
            CopyModule.log("copy mode enter cancelled");
            return;
        }
        if (pageWindow == null) {
            CopyModule.log("copy mode ignored: no page window");
            return;
        }
        String lastKey = "";
        try {
            lastKey = CopyStore.open(activity).lastLineKey;
        } catch (Throwable t) {
            CopyModule.error("read copy store failed", t);
        }
        if (lastKey != null && !lastKey.isEmpty()
                && !CopyOverlay.pageHasLineKey(pageWindow, textElementClass, lastKey)) {
            int[] position = CopyOverlay.parseLineKey(lastKey);
            if (position != null) {
                // The reader is on another page: jump back to the last copy position in
                // the book and enter copy mode as soon as that page is published.
                pendingEnterKey = lastKey;
                CopyModule.log("copy mode enter: jumping reader to last position " +
                        position[0] + ":" + position[1]);
                jumpToPosition(position[0], position[1]);
                MAIN.postDelayed(() -> {
                    if (pendingEnterKey != null) {
                        CopyModule.log("copy jump timed out, entering on current page");
                        pendingEnterKey = null;
                        if (overlay == null && attached && pageWindow != null) enterOverlay(pageWindow);
                    }
                }, 2000L);
                return;
            }
        }
        enterOverlay(pageWindow);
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
            CopyModule.log("copy mode entered");
        } catch (Throwable t) {
            overlay = null;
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
            Object yx = XposedHelpers.getObjectField(controller, "b");
            Class<?> qjClass = XposedHelpers.findClass("bx.qj", appClassLoader);
            Object event = qjClass.getConstructor(int.class, int.class, boolean.class)
                    .newInstance(chapterIndex, chapterPos, false);
            XposedHelpers.callMethod(yx, "L", event);
            CopyModule.log("requested reader jump chapter=" + chapterIndex + ", pos=" + chapterPos);
        } catch (Throwable t) {
            CopyModule.error("reader jump failed", t);
        }
    }

    private static void closeOverlay() {
        if (overlay == null) return;
        pendingEnterKey = null;
        CopyOverlay old = overlay;
        overlay = null;
        try { old.ensureReaderPage(); } catch (Throwable t) { CopyModule.error("sync reader page on exit failed", t); }
        old.close();
        if (activity != null) {
            ViewGroup content = activity.findViewById(android.R.id.content);
            content.removeView(old);
        }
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
