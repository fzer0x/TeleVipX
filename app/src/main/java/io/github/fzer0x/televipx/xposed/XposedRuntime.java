package io.github.fzer0x.televipx.xposed;

import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.os.ParcelFileDescriptor;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.FileNotFoundException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import io.github.libxposed.api.XposedInterface;
import io.github.libxposed.api.XposedModule;

/**
 * Central runtime bridge for libxposed API 102.
 * Manages the attached {@link XposedModule}, named hook handles, atomic hot-reload
 * hook replacement, invokers, deoptimization, remote preferences/files, and logging.
 */
public final class XposedRuntime {

    private static final String DEFAULT_TAG = "TeleVip";

    private static volatile XposedModule module;
    private static volatile String processName = "";
    private static volatile boolean systemServer = false;
    private static volatile int generation = 1;

    public static final class FeatureHookStats {
        private final AtomicInteger succeeded = new AtomicInteger(0);
        private final AtomicInteger failed = new AtomicInteger(0);
        private volatile String lastError;

        public int getSucceeded() {
            return succeeded.get();
        }

        public int getFailed() {
            return failed.get();
        }

        public int getTotal() {
            return succeeded.get() + failed.get();
        }

        @Nullable
        public String getLastError() {
            return lastError;
        }
    }

    private static final Map<String, XposedInterface.HookHandle> activeHandles = new ConcurrentHashMap<>();
    private static final Map<String, String> hookOwners = new ConcurrentHashMap<>();
    private static final Map<String, FeatureHookStats> featureStats = new ConcurrentHashMap<>();
    private static final Map<String, XposedInterface.HookHandle> pendingOldHandlesById = new ConcurrentHashMap<>();
    private static final List<XposedInterface.HookHandle> pendingOldHandlesUnnamed =
            Collections.synchronizedList(new ArrayList<>());
    private static final Map<String, AtomicInteger> idCounters = new ConcurrentHashMap<>();

    private XposedRuntime() {}

    public static void attach(@NonNull XposedModule mod, @Nullable String procName, boolean isSysServer, int gen) {
        module = mod;
        processName = procName != null ? procName : "";
        systemServer = isSysServer;
        generation = Math.max(1, gen);
        idCounters.clear();
    }

    @Nullable
    public static XposedModule getModule() {
        return module;
    }

    public static boolean isAttached() {
        return module != null;
    }

    public static int getApiVersion() {
        XposedModule m = module;
        return m != null ? m.getApiVersion() : 0;
    }

    public static boolean isApi102OrHigher() {
        return getApiVersion() >= XposedInterface.API_102;
    }

    @NonNull
    public static String getFrameworkName() {
        XposedModule m = module;
        return m != null ? m.getFrameworkName() : "Not Attached";
    }

    @NonNull
    public static String getFrameworkVersion() {
        XposedModule m = module;
        return m != null ? m.getFrameworkVersion() : "N/A";
    }

    public static long getFrameworkVersionCode() {
        XposedModule m = module;
        return m != null ? m.getFrameworkVersionCode() : 0L;
    }

    public static long getFrameworkProperties() {
        XposedModule m = module;
        return m != null ? m.getFrameworkProperties() : 0L;
    }

    public static boolean hasRemoteCapability() {
        return (getFrameworkProperties() & XposedInterface.PROP_CAP_REMOTE) != 0;
    }

    public static boolean hasSystemCapability() {
        return (getFrameworkProperties() & XposedInterface.PROP_CAP_SYSTEM) != 0;
    }

    public static boolean hasApiProtection() {
        return (getFrameworkProperties() & XposedInterface.PROP_RT_API_PROTECTION) != 0;
    }

    @NonNull
    public static String getProcessName() {
        return processName;
    }

    public static boolean isSystemServer() {
        return systemServer;
    }

    public static int getGeneration() {
        return generation;
    }

    public static int getActiveHookCount() {
        return activeHandles.size();
    }

    @Nullable
    public static ApplicationInfo getModuleApplicationInfo() {
        XposedModule m = module;
        return m != null ? m.getModuleApplicationInfo() : null;
    }

    public static void detach() {
        XposedModule m = module;
        if (m != null && m.getApiVersion() >= XposedInterface.API_102) {
            m.detach();
        }
    }

    /**
     * Stages old hook handles received in {@code onHotReloaded} so that subsequent
     * {@link #hook} calls with matching IDs atomically replace them via {@link XposedInterface.HookHandle#replaceHook}.
     */
    public static void beginHotReload(@NonNull List<XposedInterface.HookHandle> oldHandles) {
        activeHandles.clear();
        hookOwners.clear();
        featureStats.clear();
        pendingOldHandlesById.clear();
        pendingOldHandlesUnnamed.clear();
        idCounters.clear();
        for (XposedInterface.HookHandle handle : oldHandles) {
            String id = null;
            if (isApi102OrHigher()) {
                try {
                    id = handle.getId();
                } catch (Throwable ignored) {}
            }
            if (id != null && !id.isEmpty()) {
                pendingOldHandlesById.put(id, handle);
            } else {
                pendingOldHandlesUnnamed.add(handle);
            }
        }
    }

    /**
     * Unhooks any old handles that were not replaced during hot reload.
     */
    public static int finishHotReload() {
        int unhooked = 0;
        for (XposedInterface.HookHandle stale : pendingOldHandlesById.values()) {
            try {
                stale.unhook();
                unhooked++;
            } catch (Throwable ignored) {}
        }
        pendingOldHandlesById.clear();

        synchronized (pendingOldHandlesUnnamed) {
            for (XposedInterface.HookHandle stale : pendingOldHandlesUnnamed) {
                try {
                    stale.unhook();
                    unhooked++;
                } catch (Throwable ignored) {}
            }
            pendingOldHandlesUnnamed.clear();
        }
        return unhooked;
    }

    /**
     * Clears tracked handle references on the old generation right before hot reload.
     */
    public static void clearLocalStateForReload() {
        activeHandles.clear();
        hookOwners.clear();
        featureStats.clear();
        pendingOldHandlesById.clear();
        pendingOldHandlesUnnamed.clear();
        idCounters.clear();
    }

    public static void unhookAll() {
        for (XposedInterface.HookHandle handle : activeHandles.values()) {
            try {
                handle.unhook();
            } catch (Throwable ignored) {}
        }
        activeHandles.clear();
        hookOwners.clear();
    }

    public static int unhookByOwner(@NonNull String owner) {
        int removed = 0;
        for (Map.Entry<String, String> entry : new ArrayList<>(hookOwners.entrySet())) {
            if (owner.equals(entry.getValue())) {
                String hookId = entry.getKey();
                XposedInterface.HookHandle handle = activeHandles.remove(hookId);
                hookOwners.remove(hookId);
                if (handle != null) {
                    try {
                        handle.unhook();
                        removed++;
                    } catch (Throwable ignored) {}
                }
            }
        }
        featureStats.remove(owner);
        return removed;
    }

    @NonNull
    public static String extractOwnerName(@Nullable Object hooker) {
        if (hooker == null) return "Unknown";
        Class<?> cls = hooker.getClass();
        while (cls.getEnclosingClass() != null) {
            cls = cls.getEnclosingClass();
        }
        String simple = cls.getSimpleName();
        if (simple.isEmpty()) {
            String full = cls.getName();
            int dot = full.lastIndexOf('.');
            simple = dot >= 0 ? full.substring(dot + 1) : full;
            int dollar = simple.indexOf('$');
            if (dollar > 0) simple = simple.substring(0, dollar);
        }
        return simple;
    }

    public static void recordHookFailure(@NonNull String owner, @Nullable String reason) {
        FeatureHookStats stats = featureStats.computeIfAbsent(owner, k -> new FeatureHookStats());
        stats.failed.incrementAndGet();
        if (reason != null && !reason.isEmpty()) {
            stats.lastError = reason;
        }
    }

    private static void recordHookSuccess(@NonNull String owner, @NonNull String hookId) {
        hookOwners.put(hookId, owner);
        featureStats.computeIfAbsent(owner, k -> new FeatureHookStats()).succeeded.incrementAndGet();
    }

    @Nullable
    public static FeatureHookStats getFeatureHookStats(@NonNull String owner) {
        return featureStats.get(owner);
    }

    public static int getFailedHookCount() {
        int total = 0;
        for (FeatureHookStats stats : featureStats.values()) {
            total += stats.getFailed();
        }
        return total;
    }

    @NonNull
    public static String buildHookId(@NonNull Executable executable, @Nullable String tag) {
        StringBuilder sb = new StringBuilder();
        sb.append(executable.getDeclaringClass().getName())
                .append('#')
                .append(executable.getName())
                .append('(');
        Class<?>[] params = executable.getParameterTypes();
        for (int i = 0; i < params.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(params[i].getName());
        }
        sb.append(')');
        if (tag != null && !tag.isEmpty()) {
            sb.append('@').append(tag);
        }
        String base = sb.toString();
        int idx = idCounters.computeIfAbsent(base, k -> new AtomicInteger(0)).getAndIncrement();
        return idx == 0 ? base : base + ":" + idx;
    }

    @Nullable
    public static XposedInterface.HookHandle hook(
            @NonNull Executable executable,
            @NonNull XposedInterface.Hooker hooker
    ) {
        return hook(executable, null, XposedInterface.PRIORITY_DEFAULT, XposedInterface.ExceptionMode.PROTECTIVE, hooker);
    }

    @Nullable
    public static XposedInterface.HookHandle hook(
            @NonNull Executable executable,
            @Nullable String explicitId,
            int priority,
            @NonNull XposedInterface.ExceptionMode exceptionMode,
            @NonNull XposedInterface.Hooker hooker
    ) {
        XposedModule m = module;
        if (m == null) {
            Log.e(DEFAULT_TAG, "Cannot hook " + executable + ": XposedModule not attached");
            return null;
        }

        String owner = extractOwnerName(hooker);
        String hookId = (explicitId != null && !explicitId.isEmpty())
                ? explicitId
                : buildHookId(executable, owner);

        // API 102 atomic replacement of matching old handle during hot reload
        if (isApi102OrHigher()) {
            XposedInterface.HookHandle oldHandle = pendingOldHandlesById.remove(hookId);
            if (oldHandle != null) {
                if (executable.equals(oldHandle.getExecutable())) {
                    try {
                        XposedInterface.HookHandle replaced = oldHandle.replaceHook(hooker);
                        activeHandles.put(hookId, replaced);
                        recordHookSuccess(owner, hookId);
                        return replaced;
                    } catch (Throwable t) {
                        log(Log.WARN, DEFAULT_TAG, "replaceHook failed for active/old " + hookId + ", falling back to fresh hook", t);
                    }
                } else {
                    try {
                        oldHandle.unhook();
                    } catch (Throwable ignored) {}
                }
            }
        }

        // Prevent duplicate handles if the same hookId is re-installed in the same generation
        XposedInterface.HookHandle existing = activeHandles.remove(hookId);
        if (existing != null) {
            if (isApi102OrHigher() && executable.equals(existing.getExecutable())) {
                try {
                    XposedInterface.HookHandle replaced = existing.replaceHook(hooker);
                    activeHandles.put(hookId, replaced);
                    recordHookSuccess(owner, hookId);
                    return replaced;
                } catch (Throwable t) {
                    log(Log.WARN, DEFAULT_TAG, "replaceHook failed for active " + hookId + ", unhooking and re-installing", t);
                }
            }
            try {
                existing.unhook();
            } catch (Throwable ignored) {}
        }

        XposedInterface.HookBuilder builder = m.hook(executable)
                .setPriority(priority)
                .setExceptionMode(exceptionMode);
        if (isApi102OrHigher()) {
            builder.setId(hookId);
        }
        XposedInterface.HookHandle handle = builder.intercept(hooker);
        activeHandles.put(hookId, handle);
        recordHookSuccess(owner, hookId);
        return handle;
    }

    @Nullable
    public static XposedInterface.HookHandle hookClassInitializer(
            @NonNull Class<?> clazz,
            @NonNull XposedInterface.Hooker hooker
    ) {
        XposedModule m = module;
        if (m == null) return null;
        String owner = extractOwnerName(hooker);
        String hookId = clazz.getName() + "#<clinit>@" + owner;
        XposedInterface.HookBuilder builder = m.hookClassInitializer(clazz)
                .setExceptionMode(XposedInterface.ExceptionMode.PROTECTIVE);
        if (isApi102OrHigher()) {
            builder.setId(hookId);
        }
        XposedInterface.HookHandle handle = builder.intercept(hooker);
        activeHandles.put(hookId, handle);
        recordHookSuccess(owner, hookId);
        return handle;
    }

    public static boolean deoptimize(@NonNull Executable executable) {
        XposedModule m = module;
        return m != null && m.deoptimize(executable);
    }

    @Nullable
    public static XposedInterface.Invoker<?, Method> getInvoker(@NonNull Method method) {
        XposedModule m = module;
        return m != null ? m.getInvoker(method) : null;
    }

    @Nullable
    public static <T> XposedInterface.CtorInvoker<T> getInvoker(@NonNull Constructor<T> constructor) {
        XposedModule m = module;
        return m != null ? m.getInvoker(constructor) : null;
    }

    @Nullable
    public static SharedPreferences getRemotePreferences(@NonNull String group) {
        XposedModule m = module;
        if (m == null || !hasRemoteCapability()) return null;
        try {
            return m.getRemotePreferences(group);
        } catch (UnsupportedOperationException e) {
            return null;
        }
    }

    @NonNull
    public static String[] listRemoteFiles() {
        XposedModule m = module;
        if (m == null || !hasRemoteCapability()) return new String[0];
        try {
            return m.listRemoteFiles();
        } catch (UnsupportedOperationException e) {
            return new String[0];
        }
    }

    @Nullable
    public static ParcelFileDescriptor openRemoteFile(@NonNull String name) throws FileNotFoundException {
        XposedModule m = module;
        if (m == null || !hasRemoteCapability()) return null;
        try {
            return m.openRemoteFile(name);
        } catch (UnsupportedOperationException e) {
            return null;
        }
    }

    public static void log(int priority, @Nullable String tag, @NonNull String msg) {
        XposedModule m = module;
        if (m != null) {
            m.log(priority, tag != null ? tag : DEFAULT_TAG, msg);
        } else {
            Log.println(priority, tag != null ? tag : DEFAULT_TAG, msg);
        }
    }

    public static void log(int priority, @Nullable String tag, @NonNull String msg, @Nullable Throwable tr) {
        XposedModule m = module;
        if (m != null) {
            m.log(priority, tag != null ? tag : DEFAULT_TAG, msg, tr);
        } else {
            Log.println(priority, tag != null ? tag : DEFAULT_TAG, msg + (tr != null ? "\n" + Log.getStackTraceString(tr) : ""));
        }
    }
}
