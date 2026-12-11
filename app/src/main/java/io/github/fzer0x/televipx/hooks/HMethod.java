package io.github.fzer0x.televipx.hooks;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.lang.reflect.Constructor;
import java.lang.reflect.Executable;
import java.lang.reflect.Method;

import io.github.libxposed.api.XposedInterface;
import io.github.fzer0x.televipx.Clients.ClientManager;
import io.github.fzer0x.televipx.base.BaseMethodHook;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.xposed.ReflectHelper;
import io.github.fzer0x.televipx.xposed.XposedRuntime;

public class HMethod {

    @Nullable
    public static XposedInterface.HookHandle hookMethod(Class<?> cls, String name, Object... args) {
        return hookMethodInternal(cls, name, false, args);
    }

    /**
     * Hooks the target method and requests ART deoptimization via libxposed API 102,
     * preventing small/final boolean getters from being bypassed due to JIT/AOT inlining.
     */
    @Nullable
    public static XposedInterface.HookHandle hookMethodAndDeoptimize(Class<?> cls, String name, Object... args) {
        return hookMethodInternal(cls, name, true, args);
    }

    @Nullable
    private static XposedInterface.HookHandle hookMethodInternal(Class<?> cls, String name, boolean deopt, Object... args) {
        BaseMethodHook callback = null;
        try {
            if (args != null && args.length > 0 && args[args.length - 1] instanceof BaseMethodHook) {
                callback = (BaseMethodHook) args[args.length - 1];
            }
            if (cls == null || name == null || args == null || args.length == 0) {
                if (callback != null) {
                    XposedRuntime.recordHookFailure(XposedRuntime.extractOwnerName(callback),
                            cls == null ? "Target class null for #" + name : "Invalid hook arguments");
                }
                return null;
            }
            callback = extractCallback(args);
            Class<?>[] paramTypes = extractParameterTypes(args, cls.getClassLoader());
            Method method = ReflectHelper.findMethodExact(cls, name, paramTypes);
            XposedInterface.HookHandle handle = hookExecutable(method, callback);
            if (handle != null && deopt) {
                deoptimize(method);
            }
            return handle;
        } catch (Throwable t) {
            if (callback != null) {
                XposedRuntime.recordHookFailure(XposedRuntime.extractOwnerName(callback), t.getClass().getSimpleName() + ": " + t.getMessage());
            }
            Logger.e(t);
            return null;
        }
    }

    public static void hookMethod(Class<?> cls, String className, String[] names, Object... args) {
        BaseMethodHook callback = null;
        try {
            if (args != null && args.length > 0 && args[args.length - 1] instanceof BaseMethodHook) {
                callback = (BaseMethodHook) args[args.length - 1];
            }
            if (cls == null || names == null || args == null || args.length == 0) {
                if (callback != null) {
                    XposedRuntime.recordHookFailure(XposedRuntime.extractOwnerName(callback), "Target class null for " + className);
                }
                return;
            }
            callback = extractCallback(args);
            Class<?>[] paramTypes = extractParameterTypes(args, cls.getClassLoader());
            for (String name : names) {
                if (ClientManager.is(ClientManager.Client.Nagram) && name.equals("formatPmEditedDate")) continue;
                try {
                    Method method = ReflectHelper.findMethodExact(cls, Obfuscate.getMethodName(className, name), paramTypes);
                    String baseId = callback.getHookId();
                    String perMethodId = (baseId != null && !baseId.isEmpty()) ? baseId + ":" + name : null;
                    hookExecutable(method, callback, perMethodId);
                } catch (Throwable inner) {
                    XposedRuntime.recordHookFailure(XposedRuntime.extractOwnerName(callback), className + "#" + name + ": " + inner.getClass().getSimpleName());
                    Logger.e(inner);
                }
            }
        } catch (Throwable t) {
            if (callback != null) {
                XposedRuntime.recordHookFailure(XposedRuntime.extractOwnerName(callback), t.getClass().getSimpleName() + ": " + t.getMessage());
            }
            Logger.e(t);
        }
    }

    @Nullable
    public static XposedInterface.HookHandle hookMethod(Method method, BaseMethodHook callback) {
        try {
            if (method != null && callback != null) {
                return hookExecutable(method, callback);
            }
            if (callback != null) {
                XposedRuntime.recordHookFailure(XposedRuntime.extractOwnerName(callback), "Target Method is null");
            }
        } catch (Throwable t) {
            if (callback != null) {
                XposedRuntime.recordHookFailure(XposedRuntime.extractOwnerName(callback), t.getClass().getSimpleName() + ": " + t.getMessage());
            }
            Logger.e(t);
        }
        return null;
    }

    @Nullable
    public static XposedInterface.HookHandle hookConstructor(Class<?> cls, Object... args) {
        BaseMethodHook callback = null;
        try {
            if (args != null && args.length > 0 && args[args.length - 1] instanceof BaseMethodHook) {
                callback = (BaseMethodHook) args[args.length - 1];
            }
            if (cls == null || args == null || args.length == 0) {
                if (callback != null) {
                    XposedRuntime.recordHookFailure(XposedRuntime.extractOwnerName(callback), "Target class null for <init>");
                }
                return null;
            }
            callback = extractCallback(args);
            Class<?>[] paramTypes = extractParameterTypes(args, cls.getClassLoader());
            Constructor<?> ctor = ReflectHelper.findConstructorExact(cls, paramTypes);
            return hookExecutable(ctor, callback);
        } catch (Throwable t) {
            if (callback != null) {
                XposedRuntime.recordHookFailure(XposedRuntime.extractOwnerName(callback), t.getClass().getSimpleName() + ": " + t.getMessage());
            }
            Logger.e(t);
            return null;
        }
    }

    @Nullable
    public static XposedInterface.HookHandle hookClassInitializer(Class<?> cls, BaseMethodHook callback) {
        try {
            if (cls != null && callback != null) {
                return XposedRuntime.hookClassInitializer(cls, callback);
            }
            if (callback != null) {
                XposedRuntime.recordHookFailure(XposedRuntime.extractOwnerName(callback), "Target class null for <clinit>");
            }
        } catch (Throwable t) {
            if (callback != null) {
                XposedRuntime.recordHookFailure(XposedRuntime.extractOwnerName(callback), t.getClass().getSimpleName() + ": " + t.getMessage());
            }
            Logger.e(t);
        }
        return null;
    }

    public static boolean deoptimize(Executable executable) {
        try {
            return executable != null && XposedRuntime.deoptimize(executable);
        } catch (Throwable t) {
            Logger.e(t);
            return false;
        }
    }

    @Nullable
    private static XposedInterface.HookHandle hookExecutable(@NonNull Executable executable, @NonNull BaseMethodHook callback) {
        return hookExecutable(executable, callback, callback.getHookId());
    }

    @Nullable
    private static XposedInterface.HookHandle hookExecutable(@NonNull Executable executable, @NonNull BaseMethodHook callback, @Nullable String hookIdOverride) {
        XposedInterface.HookHandle handle = XposedRuntime.hook(
                executable,
                hookIdOverride,
                callback.getPriority(),
                callback.getExceptionMode(),
                callback
        );
        if (handle == null) {
            XposedRuntime.recordHookFailure(XposedRuntime.extractOwnerName(callback), "XposedRuntime.hook returned null for " + executable.getName());
        }
        return handle;
    }

    @NonNull
    private static BaseMethodHook extractCallback(Object[] args) {
        Object last = args[args.length - 1];
        if (!(last instanceof BaseMethodHook)) {
            throw new IllegalArgumentException("Last argument must be a BaseMethodHook");
        }
        return (BaseMethodHook) last;
    }

    @NonNull
    private static Class<?>[] extractParameterTypes(Object[] args, @Nullable ClassLoader cl) {
        int count = args.length - 1;
        Class<?>[] types = new Class<?>[count];
        for (int i = 0; i < count; i++) {
            Object arg = args[i];
            if (arg instanceof Class<?>) {
                types[i] = (Class<?>) arg;
            } else if (arg instanceof String) {
                Class<?> resolved = ReflectHelper.findClassIfExists((String) arg, cl);
                if (resolved == null) {
                    throw new IllegalArgumentException("Class not found: " + arg);
                }
                types[i] = resolved;
            } else {
                throw new IllegalArgumentException("Invalid parameter type at index " + i + ": " + arg);
            }
        }
        return types;
    }
}
