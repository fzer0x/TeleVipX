package io.github.fzer0x.televipx.application;

import android.os.Handler;

import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.utils.Utils;

public class AndroidUtilities {

    public static float density = 1;

    public static volatile Handler applicationHandler;

    public static void runOnUIThread(Runnable runnable) {
        if (applicationHandler == null) {
            return;
        }
        applicationHandler.post(runnable);

    }

    public static void init() {
        try {
            android.content.Context appCtx = ApplicationLoaderHook.getApplicationContext();
            if (appCtx != null) {
                applicationHandler = new Handler(appCtx.getMainLooper());
            }
            android.content.Context resCtx = Utils.getCurrentActivity();
            if (resCtx == null) resCtx = appCtx;
            if (resCtx != null && resCtx.getResources() != null) {
                density = resCtx.getResources().getDisplayMetrics().density;
            }
        } catch (Throwable e) {
            Logger.e(e);
        }
    }

    public static int dp(float value) {
        if (value == 0) {
            return 0;
        }
        return (int) Math.ceil(density * value);
    }

}
