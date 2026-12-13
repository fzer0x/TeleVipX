package io.github.fzer0x.televipx;


import android.app.Activity;
import android.content.pm.ApplicationInfo;
import android.os.Bundle;
import android.util.Log;

import androidx.annotation.NonNull;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModule;
import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Clients.ClientManager;
import io.github.fzer0x.televipx.base.BaseMethodHook;
import io.github.fzer0x.televipx.base.MethodHookParam;
import io.github.fzer0x.televipx.hooks.HMethod;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.obfuscate.ObfuscationManager;
import io.github.fzer0x.televipx.utils.JsonAssetReader;
import io.github.fzer0x.televipx.utils.Utils;
import io.github.fzer0x.televipx.xposed.ReflectHelper;
import io.github.fzer0x.televipx.xposed.XposedRuntime;

public class MainHook extends XposedModule {

    private static final String TAG = "TeleVip";
    private static final String HOOK_ID_LAUNCH_ON_CREATE = "main:LaunchActivity#onCreate(Bundle)";
    private static final String HOOK_ID_LAUNCH_ON_RESUME = "main:LaunchActivity#onResume()";

    private static final String STATE_PKG_NAME = "pkgName";
    private static final String STATE_HOST_APK_PATH = "hostApkPath";
    private static final String STATE_HOST_SPLIT_APK_PATHS = "hostSplitApkPaths";
    private static final String STATE_HOST_DATA_DIR = "hostDataDir";
    private static final String STATE_GENERATION = "generation";
    private static final String STATE_WAS_STARTED = "wasStarted";

    private volatile boolean isStart = false;

    @Override
    public void onModuleLoaded(@NonNull ModuleLoadedParam param) {
        XposedRuntime.attach(this, param.getProcessName(), param.isSystemServer(), 1);
        Utils.modulePath = getModuleApplicationInfo().sourceDir;

        // API 102: immediately detach from system_server since TeleVip only targets Telegram clients
        if (param.isSystemServer()) {
            detach();
            return;
        }

        XposedRuntime.log(
                Log.INFO,
                TAG,
                "Loaded TeleVip X on " + getFrameworkName() + " " + getFrameworkVersion()
                        + " (API " + getApiVersion() + ", process=" + param.getProcessName() + ")"
        );
    }

    @Override
    public void onPackageReady(@NonNull PackageReadyParam param) {
        String pkgName = param.getPackageName();
        ClassLoader classLoader = param.getClassLoader();

        if (!ClientManager.containsPackage(pkgName, classLoader)) {
            // API 102: stop receiving further lifecycle callbacks in non-Telegram processes
            if (param.isFirstPackage()) {
                detach();
            }
            return;
        }

        Utils.classLoader = classLoader;
        Utils.pkgName = pkgName;
        ApplicationInfo appInfo = param.getApplicationInfo();
        Utils.hostApkPath = appInfo.sourceDir;
        Utils.hostSplitApkPaths = appInfo.splitSourceDirs;
        Utils.hostDataDir = appInfo.dataDir;

        // Pre-warm R8/DexKit mapping on a background thread while Telegram initializes Application
        ObfuscationManager.prewarmAsync();

        installLaunchActivityHook();
    }

    @Override
    public boolean onHotReloading(@NonNull HotReloadingParam param) {
        XposedRuntime.log(
                Log.INFO,
                TAG,
                "Hot reloading TeleVip X (generation " + XposedRuntime.getGeneration()
                        + ", pkg=" + Utils.pkgName + ")"
        );

        // Save strictly classloader-neutral state for the incoming generation
        HashMap<String, Object> state = new HashMap<>();
        state.put(STATE_PKG_NAME, Utils.pkgName);
        state.put(STATE_HOST_APK_PATH, Utils.hostApkPath);
        state.put(STATE_HOST_SPLIT_APK_PATHS, Utils.hostSplitApkPaths);
        state.put(STATE_HOST_DATA_DIR, Utils.hostDataDir);
        state.put(STATE_GENERATION, XposedRuntime.getGeneration());
        state.put(STATE_WAS_STARTED, isStart);
        param.setSavedInstanceState(state);

        // Release module-owned caches so the old generation can be garbage-collected cleanly
        Utils.setCurrentActivity(null);
        JsonAssetReader.clearCache();
        XposedRuntime.clearLocalStateForReload();
        ReflectHelper.clearCaches();
        return true;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void onHotReloaded(@NonNull HotReloadedParam param) {
        int nextGeneration = 2;
        boolean wasStarted = false;

        Object rawState = param.getSavedInstanceState();
        if (rawState instanceof Map<?, ?>) {
            Map<String, Object> state = (Map<String, Object>) rawState;
            Object pkg = state.get(STATE_PKG_NAME);
            if (pkg instanceof String) Utils.pkgName = (String) pkg;
            Object apk = state.get(STATE_HOST_APK_PATH);
            if (apk instanceof String) Utils.hostApkPath = (String) apk;
            Object splitApks = state.get(STATE_HOST_SPLIT_APK_PATHS);
            if (splitApks instanceof String[]) Utils.hostSplitApkPaths = (String[]) splitApks;
            Object dataDir = state.get(STATE_HOST_DATA_DIR);
            if (dataDir instanceof String) Utils.hostDataDir = (String) dataDir;
            Object gen = state.get(STATE_GENERATION);
            if (gen instanceof Integer) nextGeneration = ((Integer) gen) + 1;
            Object started = state.get(STATE_WAS_STARTED);
            if (started instanceof Boolean) wasStarted = (Boolean) started;
        }

        XposedRuntime.attach(this, param.getProcessName(), param.isSystemServer(), nextGeneration);
        Utils.modulePath = getModuleApplicationInfo().sourceDir;

        List<XposedInterface.HookHandle> oldHandles = param.getOldHookHandles();
        XposedRuntime.beginHotReload(oldHandles);

        // Recover host app ClassLoader from the previously hooked target executables
        ClassLoader hostClassLoader = recoverHostClassLoader(oldHandles);
        if (hostClassLoader != null) {
            Utils.classLoader = hostClassLoader;
        }

        if (Utils.classLoader != null && Utils.pkgName != null) {
            // Recover live host Activity before starting hooks so UI/Context callers never see null
            Utils.recoverCurrentActivity();
            installLaunchActivityHook();
            if (wasStarted) {
                TeleVip.startHook();
                isStart = true;
            }
        }

        int unhooked = XposedRuntime.finishHotReload();
        Logger.l("Hot reload complete -> gen=" + nextGeneration
                + ", activeHooks=" + XposedRuntime.getActiveHookCount()
                + ", cleanedStaleHooks=" + unhooked);
    }

    private void installLaunchActivityHook() {
        Class<?> launchActivityClass = ClassLoad.getClass(ClassNames.LAUNCH_ACTIVITY);
        if (launchActivityClass == null) {
            Logger.w("MainHook: LaunchActivity class not found for " + Utils.pkgName);
            return;
        }

        HMethod.hookMethod(
                launchActivityClass,
                "onCreate",
                Bundle.class,
                new BaseMethodHook(XposedInterface.PRIORITY_DEFAULT, XposedInterface.ExceptionMode.PROTECTIVE, HOOK_ID_LAUNCH_ON_CREATE) {
                    @Override
                    protected void beforeMethod(MethodHookParam param) {
                        Utils.setCurrentActivity((Activity) param.thisObject);
                        if (!isStart) {
                            TeleVip.startHook();
                            isStart = true;
                        }
                    }
                }
        );

        HMethod.hookMethod(
                launchActivityClass,
                "onResume",
                new BaseMethodHook(XposedInterface.PRIORITY_DEFAULT, XposedInterface.ExceptionMode.PROTECTIVE, HOOK_ID_LAUNCH_ON_RESUME) {
                    @Override
                    protected void afterMethod(MethodHookParam param) {
                        if (param.thisObject instanceof Activity) {
                            Utils.setCurrentActivity((Activity) param.thisObject);
                        }
                    }
                }
        );
    }

    private ClassLoader recoverHostClassLoader(@NonNull List<XposedInterface.HookHandle> oldHandles) {
        ClassLoader moduleCl = MainHook.class.getClassLoader();
        for (XposedInterface.HookHandle handle : oldHandles) {
            try {
                Class<?> declaring = handle.getExecutable().getDeclaringClass();
                ClassLoader cl = declaring.getClassLoader();
                if (cl == null || cl == moduleCl) continue;
                String clName = cl.getClass().getName();
                if (clName.contains("InMemoryDexClassLoader")) continue;
                if (declaring.getName().contains("LaunchActivity") || declaring.getName().startsWith("org.telegram.")) {
                    return cl;
                }
            } catch (Throwable ignored) {}
        }
        for (XposedInterface.HookHandle handle : oldHandles) {
            try {
                ClassLoader cl = handle.getExecutable().getDeclaringClass().getClassLoader();
                if (cl != null && cl != moduleCl && !cl.getClass().getName().contains("InMemoryDexClassLoader")) {
                    return cl;
                }
            } catch (Throwable ignored) {}
        }
        return null;
    }
}
