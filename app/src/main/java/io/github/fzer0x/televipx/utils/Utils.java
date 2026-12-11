package io.github.fzer0x.televipx.utils;

import android.app.Activity;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

public class Utils {
    public static volatile String pkgName = null;
    public static volatile String modulePath = null;
    public static volatile String hostApkPath = null;
    public static volatile String[] hostSplitApkPaths = null;
    public static volatile String hostDataDir = null;
    public static volatile ClassLoader classLoader = null;
    public static final String issue = "Your Telegram client may be an incompatible version with TeleVip. Please download the latest version that is compatible with TeleVip.";

    private static volatile WeakReference<Activity> currentActivity;

    public static void setCurrentActivity(Activity activity) {
        currentActivity = activity != null ? new WeakReference<>(activity) : null;
    }

    public static Activity getCurrentActivity() {
        WeakReference<Activity> ref = currentActivity;
        Activity cached = ref != null ? ref.get() : null;
        if (cached != null && !cached.isDestroyed() && !cached.isFinishing()) {
            return cached;
        }
        return recoverCurrentActivity();
    }

    /**
     * Recovers the active host Activity via ActivityThread#mActivities.
     * Essential after libxposed API 102 Hot Reload where LaunchActivity#onCreate
     * has already executed in an earlier generation.
     */
    public static Activity recoverCurrentActivity() {
        try {
            Class<?> activityThreadClass = Class.forName("android.app.ActivityThread");
            Method currentActivityThreadMethod = activityThreadClass.getDeclaredMethod("currentActivityThread");
            currentActivityThreadMethod.setAccessible(true);
            Object activityThread = currentActivityThreadMethod.invoke(null);
            if (activityThread == null) return null;

            Field activitiesField = activityThreadClass.getDeclaredField("mActivities");
            activitiesField.setAccessible(true);
            Object rawMap = activitiesField.get(activityThread);
            if (!(rawMap instanceof Map<?, ?>)) return null;

            Activity resumedLaunch = null;
            Activity resumedAny = null;
            Activity aliveLaunch = null;
            Activity aliveAny = null;

            for (Object record : ((Map<?, ?>) rawMap).values()) {
                if (record == null) continue;
                Class<?> recordClass = record.getClass();
                Field activityField = recordClass.getDeclaredField("activity");
                activityField.setAccessible(true);
                Object actObj = activityField.get(record);
                if (!(actObj instanceof Activity)) continue;

                Activity act = (Activity) actObj;
                if (act.isDestroyed() || act.isFinishing()) continue;

                boolean paused = false;
                try {
                    Field pausedField = recordClass.getDeclaredField("paused");
                    pausedField.setAccessible(true);
                    paused = pausedField.getBoolean(record);
                } catch (Throwable ignored) {}

                boolean isLaunch = act.getClass().getName().contains("LaunchActivity");
                if (!paused) {
                    if (isLaunch) {
                        resumedLaunch = act;
                        break;
                    }
                    if (resumedAny == null) resumedAny = act;
                } else {
                    if (isLaunch && aliveLaunch == null) aliveLaunch = act;
                    if (aliveAny == null) aliveAny = act;
                }
            }

            Activity recovered = resumedLaunch != null ? resumedLaunch
                    : (resumedAny != null ? resumedAny
                    : (aliveLaunch != null ? aliveLaunch : aliveAny));
            if (recovered != null) {
                setCurrentActivity(recovered);
            }
            return recovered;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static String getFieldAsString(Object value) {

        if (value == null) {
            return null;
        }

        if (value instanceof CharSequence) {
            return value.toString();
        }

        return String.valueOf(value);
    }

}
