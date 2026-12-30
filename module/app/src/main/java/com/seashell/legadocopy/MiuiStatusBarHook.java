package com.seashell.legadocopy;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Canvas;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewParent;

import java.lang.ref.WeakReference;
import java.util.Calendar;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/**
 * v0.8.5 MIUI 14 (Android 13) SystemUI hooks:
 * 1. Normal state (not copying): the status-bar clock is shown only 05:00–21:00. During
 *    21:00–05:00 its hour/minute text is not drawn (left side blank), while all right-side
 *    icons stay visible. Only the status-bar MiuiClock is affected; MiuiClock copies in the
 *    QS / notification header and the keyguard clock are left alone.
 * 2. While the copy overlay is active: BOTH sides are blank regardless of time — the clock is
 *    not drawn and the entire right status-bar area (MiuiNotificationStatusContainer
 *    id=system_icon_area: network speed, status icons, battery) is INVISIBLE.
 *    Exiting copy mode restores the right side immediately and the clock follows rule 1 again.
 *
 * The copy-mode state arrives from ReaderHook as an explicit broadcast to com.android.systemui.
 * Hooking SystemUI requires com.android.systemui in the Vector scope for this module.
 */
final class MiuiStatusBarHook {
    private static final String STATUS_BAR_CLASS =
            "com.android.systemui.statusbar.phone.MiuiPhoneStatusBarView";
    private static final String CLOCK_CLASS =
            "com.android.systemui.statusbar.views.MiuiClock";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private static Class<?> statusBarClass;
    private static Class<?> clockClass;
    private static volatile boolean copyModeActive;
    private static boolean receiverRegistered;
    private static WeakReference<View> rightContainer = new WeakReference<>(null);
    private static WeakReference<View> statusBarView = new WeakReference<>(null);
    private static WeakReference<View> clockView = new WeakReference<>(null);
    private static boolean rightHiddenByUs;
    private static int savedRightVisibility = View.VISIBLE;
    private static boolean lastClockHide;
    /** ReaderHook heartbeats every 5s while copy mode is foreground; 15s without one = gone. */
    private static final long COPY_MODE_TIMEOUT_MS = 15000L;
    private static final Runnable copyModeWatchdog = new Runnable() {
        @Override
        public void run() {
            if (!copyModeActive) return;
            copyModeActive = false;
            CopyModule.log("copy mode heartbeat lost, restoring status bar right area");
            applyCopyModeState();
        }
    };

    private static final BroadcastReceiver copyModeReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent == null) return;
            boolean active = intent.getBooleanExtra("active", false);
            MAIN.removeCallbacks(copyModeWatchdog);
            if (active) MAIN.postDelayed(copyModeWatchdog, COPY_MODE_TIMEOUT_MS);
            if (active == copyModeActive) return;
            copyModeActive = active;
            CopyModule.log("systemui copy mode active=" + active);
            if (Looper.myLooper() == Looper.getMainLooper()) {
                applyCopyModeState();
            } else {
                MAIN.post(MiuiStatusBarHook::applyCopyModeState);
            }
        }
    };

    private MiuiStatusBarHook() {}

    static void install(XC_LoadPackage.LoadPackageParam lpparam) {
        try {
            ClassLoader cl = lpparam.classLoader;
            statusBarClass = XposedHelpers.findClass(STATUS_BAR_CLASS, cl);
            clockClass = XposedHelpers.findClass(CLOCK_CLASS, cl);

            // MiuiClock inherits TextView.onDraw without overriding it. Skipping onDraw hides the
            // clock optically without touching visibility/alpha/layout, so SystemUI's own
            // hide/show animations and dark-mode tinting keep working unchanged.
            XposedHelpers.findAndHookMethod("android.widget.TextView", cl, "onDraw", Canvas.class,
                    new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            Object self = param.thisObject;
                            if (self == null || clockClass == null || !clockClass.isInstance(self)) return;
                            if (!(self instanceof View)) return;
                            if (!isStatusBarClock((View) self)) return;
                            if (clockView.get() != self) clockView = new WeakReference<>((View) self);
                            boolean night = isNightClockWindow();
                            boolean hide = copyModeActive || night;
                            if (hide != lastClockHide) {
                                lastClockHide = hide;
                                String why = hide ? (copyModeActive ? " (copy mode)" : " (21:00-05:00 window)") : "";
                                CopyModule.log("status bar clock " + (hide ? "hidden" : "shown") + why);
                            }
                            if (hide) param.setResult(null);
                        }
                    });

            XposedHelpers.findAndHookMethod(statusBarClass, "onFinishInflate", new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    Object self = param.thisObject;
                    if (self instanceof View) onStatusBarInflated((View) self);
                }
            });
            CopyModule.log("MIUI status bar hook installed");
        } catch (Throwable t) {
            CopyModule.error("MIUI status bar hook install failed", t);
        }
    }

    /** True only for the MiuiClock sitting inside the phone status bar (not QS/notification/keyguard). */
    private static boolean isStatusBarClock(View view) {
        ViewParent parent = view.getParent();
        for (int depth = 0; parent != null && depth < 16; depth++) {
            if (parent instanceof View && statusBarClass != null && statusBarClass.isInstance(parent)) {
                return true;
            }
            parent = parent.getParent();
        }
        return false;
    }

    /** [21:00, 05:00) local time: clock hidden; 05:00–21:00 shown. */
    private static boolean isNightClockWindow() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        return hour >= 21 || hour < 5;
    }

    private static void onStatusBarInflated(View bar) {
        try {
            statusBarView = new WeakReference<>(bar);
            Object area = XposedHelpers.getObjectField(bar, "mSystemIconArea");
            if (area instanceof View) {
                View view = (View) area;
                rightContainer = new WeakReference<>(view);
                rightHiddenByUs = false;
                savedRightVisibility = view.getVisibility();
                CopyModule.log("status bar view inflated: right area visibility=" + savedRightVisibility);
                if (copyModeActive) applyCopyModeState();
            }
            registerReceiver(bar.getContext());
        } catch (Throwable t) {
            CopyModule.error("status bar onFinishInflate hook failed", t);
        }
    }

    private static void registerReceiver(Context context) {
        if (receiverRegistered || context == null) return;
        try {
            Context app = context.getApplicationContext();
            if (app == null) app = context;
            IntentFilter filter = new IntentFilter(CopyModule.ACTION_COPY_MODE_STATE);
            if (Build.VERSION.SDK_INT >= 33) {
                app.registerReceiver(copyModeReceiver, filter, Context.RECEIVER_EXPORTED);
            } else {
                app.registerReceiver(copyModeReceiver, filter);
            }
            receiverRegistered = true;
            CopyModule.log("systemui copy-mode receiver registered");
        } catch (Throwable t) {
            CopyModule.error("systemui copy-mode receiver register failed", t);
        }
    }

    private static void applyCopyModeState() {
        View area = rightContainer == null ? null : rightContainer.get();
        if (area != null) {
            if (copyModeActive) {
                if (!rightHiddenByUs) {
                    savedRightVisibility = area.getVisibility();
                    rightHiddenByUs = true;
                    area.setVisibility(View.INVISIBLE);
                    CopyModule.log("status bar right area hidden (saved visibility=" + savedRightVisibility + ")");
                } else if (area.getVisibility() != View.INVISIBLE) {
                    area.setVisibility(View.INVISIBLE);
                }
            } else if (rightHiddenByUs) {
                area.setVisibility(savedRightVisibility);
                rightHiddenByUs = false;
                CopyModule.log("status bar right area restored visibility=" + savedRightVisibility);
            }
        }
        // The clock is hidden optically in TextView.onDraw; force a redraw as soon as copy mode
        // toggles so it disappears/reappears immediately instead of waiting for the next minute.
        View clock = clockView == null ? null : clockView.get();
        if (clock != null) clock.invalidate();
        View bar = statusBarView == null ? null : statusBarView.get();
        if (bar != null) bar.invalidate();
    }
}
