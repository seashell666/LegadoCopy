package com.seashell.legadocopy;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class CopyModule implements IXposedHookLoadPackage {
    public static final String MODULE_PACKAGE = "com.seashell.legadocopy";
    public static final String TARGET_PACKAGE = "io.github.autsunset.legadovox";
    public static final String SYSTEMUI_PACKAGE = "com.android.systemui";
    public static final String ACTION_READER_STATE = MODULE_PACKAGE + ".READER_STATE";
    public static final String ACTION_TOGGLE = MODULE_PACKAGE + ".TOGGLE";
    public static final String ACTION_COPY_MODE_STATE = MODULE_PACKAGE + ".COPY_MODE_STATE";
    public static final String TAG = "LegadoCopy";

    @Override
    public void handleLoadPackage(final XC_LoadPackage.LoadPackageParam lpparam) {
        try {
            if ("android".equals(lpparam.packageName)) {
                SystemScreenshotHook.install(lpparam);
            } else if (TARGET_PACKAGE.equals(lpparam.packageName)) {
                ReaderHook.install(lpparam);
            } else if (SYSTEMUI_PACKAGE.equals(lpparam.packageName)) {
                MiuiStatusBarHook.install(lpparam);
            }
        } catch (Throwable t) {
            XposedBridge.log(TAG + ": install failed: " + android.util.Log.getStackTraceString(t));
        }
    }

    public static void log(String message) {
        android.util.Log.i(TAG, message);
        XposedBridge.log(TAG + ": " + message);
    }

    public static void error(String message, Throwable t) {
        android.util.Log.e(TAG, message, t);
        XposedBridge.log(TAG + ": " + message + "\n" + android.util.Log.getStackTraceString(t));
    }
}
