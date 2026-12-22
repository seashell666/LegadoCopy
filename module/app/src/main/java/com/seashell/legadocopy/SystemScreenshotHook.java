package com.seashell.legadocopy;

import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.util.SparseLongArray;
import android.view.KeyEvent;

import java.util.List;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

/** Runs in system_server. Replaces only the power + volume-down screenshot chord. */
final class SystemScreenshotHook {
    private static Context systemContext;
    private static volatile boolean readerActive;
    private static volatile long readerStateAt;
    private static boolean receiverRegistered;
    private static boolean chordPowerDown;
    private static boolean chordVolumeDown;
    private static boolean copyChordActive;
    private static long powerDownAt;
    private static long volumeDownAt;
    private static long lastChordToggleAt;

    private SystemScreenshotHook() {}

    static void install(final XC_LoadPackage.LoadPackageParam lpparam) {
        final Class<?> pwm = XposedHelpers.findClass(
                "com.android.server.policy.PhoneWindowManager", lpparam.classLoader);

        XposedBridge.hookAllMethods(pwm, "init", new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                for (Object arg : param.args) {
                    if (arg instanceof Context) {
                        systemContext = (Context) arg;
                        registerReaderStateReceiver();
                        break;
                    }
                }
            }
        });

        XposedHelpers.findAndHookMethod(pwm, "interceptScreenshotChord",
                int.class, int.class, long.class, new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        final int type = (int) param.args[0];
                        final int source = (int) param.args[1];
                        CopyModule.log("screenshot chord type=" + type + ", source=" + source +
                                ", readerActive=" + readerActive + ", stateAge=" +
                                (System.currentTimeMillis() - readerStateAt));
                        if (type != 1 || source != 1 || !canHandleInReader()) return;

                        // The key-combination rule has already marked the power key as handled.
                        // Cancel any older pending screenshot and do not enqueue a new one.
                        try {
                            XposedHelpers.callMethod(param.thisObject, "cancelPendingScreenshotChordAction");
                        } catch (Throwable ignored) {}
                        param.setResult(null);

                        // The lower-level combination hook may already have toggled.
                        if (System.currentTimeMillis() - lastChordToggleAt > 750L) {
                            requestToggleFromSystem();
                        }
                    }
                });
        final Class<?> combinations = XposedHelpers.findClass(
                "com.android.server.policy.KeyCombinationManager", lpparam.classLoader);
        XposedHelpers.findAndHookMethod(combinations, "interceptKey",
                KeyEvent.class, boolean.class, new XC_MethodHook() {
                    @Override
                    protected void beforeHookedMethod(MethodHookParam param) {
                        KeyEvent event = (KeyEvent) param.args[0];
                        int keyCode = event.getKeyCode();
                        if (keyCode != KeyEvent.KEYCODE_POWER && keyCode != KeyEvent.KEYCODE_VOLUME_DOWN ||
                                event.getAction() != KeyEvent.ACTION_DOWN) return;
                        if (!copyChordActive && !canHandleInReader()) return;
                        if (keyCode == KeyEvent.KEYCODE_POWER) {
                            if (!chordPowerDown) powerDownAt = event.getEventTime();
                            chordPowerDown = true;
                        } else {
                            if (!chordVolumeDown) volumeDownAt = event.getEventTime();
                            chordVolumeDown = true;
                        }
                        if (copyChordActive) {
                            param.setResult(true);
                        } else if (chordPowerDown && chordVolumeDown &&
                                Math.abs(powerDownAt - volumeDownAt) <= 300L) {
                            // Skip MIUI's original rule before it can enqueue a screenshot.
                            copyChordActive = true;
                            CopyModule.log("copy combination detected");
                            requestToggleFromSystem();
                            param.setResult(true);
                        }
                    }

                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        KeyEvent event = (KeyEvent) param.args[0];
                        int keyCode = event.getKeyCode();
                        if (keyCode != KeyEvent.KEYCODE_POWER && keyCode != KeyEvent.KEYCODE_VOLUME_DOWN ||
                                event.getAction() != KeyEvent.ACTION_UP) return;
                        if (!copyChordActive) {
                            chordPowerDown = false;
                            chordVolumeDown = false;
                            return;
                        }
                        // Let the original manager clear its pending state, but consume the key-up.
                        if (keyCode == KeyEvent.KEYCODE_POWER) chordPowerDown = false;
                        else chordVolumeDown = false;
                        param.setResult(true);
                        if (!chordPowerDown && !chordVolumeDown) {
                            copyChordActive = false;
                            CopyModule.log("copy combination released");
                        }
                    }
                });
        XposedHelpers.findAndHookMethod(combinations, "isKeyConsumed",
                KeyEvent.class, new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        KeyEvent event = (KeyEvent) param.args[0];
                        int keyCode = event.getKeyCode();
                        if (copyChordActive && (keyCode == KeyEvent.KEYCODE_POWER ||
                                keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)) {
                            param.setResult(true);
                        }
                    }
                });
        XposedHelpers.findAndHookMethod(combinations, "isPowerKeyIntercepted", new XC_MethodHook() {
            @Override
            protected void afterHookedMethod(MethodHookParam param) {
                if (copyChordActive) param.setResult(true);
            }
        });
        XposedHelpers.findAndHookMethod(combinations, "getKeyInterceptTimeout",
                int.class, new XC_MethodHook() {
                    @Override
                    protected void afterHookedMethod(MethodHookParam param) {
                        int keyCode = (int) param.args[0];
                        if ((keyCode != KeyEvent.KEYCODE_POWER && keyCode != KeyEvent.KEYCODE_VOLUME_DOWN) ||
                                ((long) param.getResult()) != 0L || !canHandleInReader()) return;
                        try {
                            SparseLongArray downTimes = (SparseLongArray) XposedHelpers.getObjectField(
                                    param.thisObject, "mDownTimes");
                            long downAt = downTimes.get(keyCode);
                            if (downAt > 0L) param.setResult(downAt + 150L);
                        } catch (Throwable ignored) {}
                    }
                });
        CopyModule.log("system screenshot hook installed");
    }

    private static void requestToggleFromSystem() {
        if (systemContext == null) return;
        lastChordToggleAt = System.currentTimeMillis();
        Intent toggle = new Intent(CopyModule.ACTION_TOGGLE);
        toggle.setPackage(CopyModule.TARGET_PACKAGE);
        toggle.addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
        try {
            systemContext.sendBroadcast(toggle);
        } catch (Throwable t) {
            CopyModule.error("send toggle failed", t);
        }
    }

    private static boolean canHandleInReader() {
        if (!readerActive || systemContext == null) return false;
        // A dead app must not leave the shortcut captured forever.
        if (System.currentTimeMillis() - readerStateAt > 15000L) return false;
        try {
            ActivityManager am = (ActivityManager) systemContext.getSystemService(Context.ACTIVITY_SERVICE);
            List<ActivityManager.RunningTaskInfo> tasks = am.getRunningTasks(1);
            if (tasks != null && !tasks.isEmpty() && tasks.get(0).topActivity != null) {
                return CopyModule.TARGET_PACKAGE.equals(tasks.get(0).topActivity.getPackageName());
            }
        } catch (Throwable ignored) {
            // The state broadcast is still a valid fallback on Android versions restricting getRunningTasks.
        }
        return true;
    }

    private static void registerReaderStateReceiver() {
        if (receiverRegistered || systemContext == null) return;
        receiverRegistered = true;
        BroadcastReceiver receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                boolean active = intent.getBooleanExtra("active", false);
                if (active != readerActive) CopyModule.log("system reader active=" + active);
                readerActive = active;
                readerStateAt = System.currentTimeMillis();
            }
        };
        IntentFilter filter = new IntentFilter(CopyModule.ACTION_READER_STATE);
        if (Build.VERSION.SDK_INT >= 33) {
            systemContext.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED);
        } else {
            systemContext.registerReceiver(receiver, filter);
        }
        CopyModule.log("system reader-state receiver registered");
    }
}
