package io.github.fzer0x.televipx.xposed;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import io.github.libxposed.api.XposedInterface;

/**
 * Pure Java reflection + libxposed {@link XposedInterface.Invoker} helper replacing legacy
 * {@code de.robv.android.xposed.XposedHelpers} (which is forbidden for modules targeting API 102+).
 */
public final class ReflectHelper {

    private static final Map<String, Field> fieldCache = new ConcurrentHashMap<>();
    private static final Map<String, Method> methodCache = new ConcurrentHashMap<>();
    private static final Map<String, Constructor<?>> constructorCache = new ConcurrentHashMap<>();
    private static final Map<Method, XposedInterface.Invoker<?, Method>> invokerCache = new ConcurrentHashMap<>();
    private static final Map<Constructor<?>, XposedInterface.CtorInvoker<?>> ctorInvokerCache = new ConcurrentHashMap<>();

    private ReflectHelper() {}

    public static void clearCaches() {
        fieldCache.clear();
        methodCache.clear();
        constructorCache.clear();
        invokerCache.clear();
        ctorInvokerCache.clear();
    }

    @Nullable
    public static Class<?> findClassIfExists(@NonNull String className, @Nullable ClassLoader classLoader) {
        try {
            if (classLoader == null) {
                return Class.forName(className);
            }
            return Class.forName(className, false, classLoader);
        } catch (ClassNotFoundException | LinkageError e) {
            return null;
        }
    }

    @NonNull
    public static Field findField(@NonNull Class<?> clazz, @NonNull String fieldName) {
        String key = clazz.getName() + "#" + fieldName + "@" + System.identityHashCode(clazz.getClassLoader());
        Field cached = fieldCache.get(key);
        if (cached != null) return cached;

        Class<?> current = clazz;
        while (current != null) {
            try {
                Field f = current.getDeclaredField(fieldName);
                f.setAccessible(true);
                fieldCache.put(key, f);
                return f;
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        throw new NoSuchFieldError(clazz.getName() + "#" + fieldName);
    }

    @Nullable
    public static Object getObjectField(@NonNull Object obj, @NonNull String fieldName) {
        try {
            return findField(obj.getClass(), fieldName).get(obj);
        } catch (IllegalAccessException e) {
            throw new IllegalAccessError(e.getMessage());
        }
    }

    public static void setObjectField(@NonNull Object obj, @NonNull String fieldName, @Nullable Object value) {
        try {
            findField(obj.getClass(), fieldName).set(obj, value);
        } catch (IllegalAccessException e) {
            throw new IllegalAccessError(e.getMessage());
        }
    }

    public static int getIntField(@NonNull Object obj, @NonNull String fieldName) {
        try {
            return findField(obj.getClass(), fieldName).getInt(obj);
        } catch (IllegalAccessException e) {
            throw new IllegalAccessError(e.getMessage());
        }
    }

    public static void setIntField(@NonNull Object obj, @NonNull String fieldName, int value) {
        try {
            findField(obj.getClass(), fieldName).setInt(obj, value);
        } catch (IllegalAccessException e) {
            throw new IllegalAccessError(e.getMessage());
        }
    }

    public static long getLongField(@NonNull Object obj, @NonNull String fieldName) {
        try {
            return findField(obj.getClass(), fieldName).getLong(obj);
        } catch (IllegalAccessException e) {
            throw new IllegalAccessError(e.getMessage());
        }
    }

    public static boolean getBooleanField(@NonNull Object obj, @NonNull String fieldName) {
        try {
            return findField(obj.getClass(), fieldName).getBoolean(obj);
        } catch (IllegalAccessException e) {
            throw new IllegalAccessError(e.getMessage());
        }
    }

    public static void setBooleanField(@NonNull Object obj, @NonNull String fieldName, boolean value) {
        try {
            findField(obj.getClass(), fieldName).setBoolean(obj, value);
        } catch (IllegalAccessException e) {
            throw new IllegalAccessError(e.getMessage());
        }
    }

    public static void setByteField(@NonNull Object obj, @NonNull String fieldName, byte value) {
        try {
            findField(obj.getClass(), fieldName).setByte(obj, value);
        } catch (IllegalAccessException e) {
            throw new IllegalAccessError(e.getMessage());
        }
    }

    @Nullable
    public static Object getStaticObjectField(@NonNull Class<?> clazz, @NonNull String fieldName) {
        try {
            return findField(clazz, fieldName).get(null);
        } catch (IllegalAccessException e) {
            throw new IllegalAccessError(e.getMessage());
        }
    }

    public static int getStaticIntField(@NonNull Class<?> clazz, @NonNull String fieldName) {
        try {
            return findField(clazz, fieldName).getInt(null);
        } catch (IllegalAccessException e) {
            throw new IllegalAccessError(e.getMessage());
        }
    }

    public static boolean getStaticBooleanField(@NonNull Class<?> clazz, @NonNull String fieldName) {
        try {
            return findField(clazz, fieldName).getBoolean(null);
        } catch (IllegalAccessException e) {
            throw new IllegalAccessError(e.getMessage());
        }
    }

    @Nullable
    public static Method findMethodExactIfExists(@NonNull Class<?> clazz, @NonNull String methodName, @NonNull Class<?>... parameterTypes) {
        try {
            return findMethodExact(clazz, methodName, parameterTypes);
        } catch (NoSuchMethodError ignored) {
            return null;
        }
    }

    @NonNull
    public static Method findMethodExact(@NonNull Class<?> clazz, @NonNull String methodName, @NonNull Class<?>... parameterTypes) {
        String key = buildSignatureKey(clazz, methodName, parameterTypes);
        Method cached = methodCache.get(key);
        if (cached != null) return cached;

        Class<?> current = clazz;
        while (current != null) {
            try {
                Method m = current.getDeclaredMethod(methodName, parameterTypes);
                m.setAccessible(true);
                methodCache.put(key, m);
                return m;
            } catch (NoSuchMethodException ignored) {
                current = current.getSuperclass();
            }
        }
        throw new NoSuchMethodError(clazz.getName() + "#" + methodName + Arrays.toString(parameterTypes));
    }

    @NonNull
    public static Constructor<?> findConstructorExact(@NonNull Class<?> clazz, @NonNull Class<?>... parameterTypes) {
        String key = buildSignatureKey(clazz, "<init>", parameterTypes);
        Constructor<?> cached = constructorCache.get(key);
        if (cached != null) return cached;

        try {
            Constructor<?> c = clazz.getDeclaredConstructor(parameterTypes);
            c.setAccessible(true);
            constructorCache.put(key, c);
            return c;
        } catch (NoSuchMethodException e) {
            throw new NoSuchMethodError(clazz.getName() + "#<init>" + Arrays.toString(parameterTypes));
        }
    }

    @Nullable
    public static Object callMethod(@NonNull Object obj, @NonNull String methodName, Object... args) {
        Method method = findMethodBestMatch(obj.getClass(), methodName, getParameterTypes(args));
        return invokeMethod(method, obj, args);
    }

    @Nullable
    public static Object callMethod(@NonNull Object obj, @NonNull String methodName, Class<?>[] parameterTypes, Object... args) {
        Method method = findMethodBestMatch(obj.getClass(), methodName, parameterTypes);
        return invokeMethod(method, obj, args);
    }

    @Nullable
    public static Object callStaticMethod(@NonNull Class<?> clazz, @NonNull String methodName, Object... args) {
        Method method = findMethodBestMatch(clazz, methodName, getParameterTypes(args));
        return invokeMethod(method, null, args);
    }

    @Nullable
    public static Object callStaticMethod(@NonNull Class<?> clazz, @NonNull String methodName, Class<?>[] parameterTypes, Object... args) {
        Method method = findMethodBestMatch(clazz, methodName, parameterTypes);
        return invokeMethod(method, null, args);
    }

    @NonNull
    public static Object newInstance(@NonNull Class<?> clazz, Object... args) {
        Constructor<?> ctor = findConstructorBestMatch(clazz, getParameterTypes(args));
        return invokeConstructor(ctor, args);
    }

    @NonNull
    public static Object newInstance(@NonNull Class<?> clazz, Class<?>[] parameterTypes, Object... args) {
        Constructor<?> ctor = findConstructorBestMatch(clazz, parameterTypes);
        return invokeConstructor(ctor, args);
    }

    /**
     * Instantiates {@code clazz} via its no-arg constructor, falling back to
     * {@code sun.misc.Unsafe.allocateInstance} when R8 has inlined and stripped
     * {@code <init>()} from a subclass (e.g. R8-shrunk {@code TLObject} subclasses).
     */
    @NonNull
    public static Object newInstanceOrAllocate(@NonNull Class<?> clazz) {
        try {
            return newInstance(clazz);
        } catch (NoSuchMethodError e) {
            try {
                Class<?> unsafeClass = Class.forName("sun.misc.Unsafe");
                Field theUnsafe = unsafeClass.getDeclaredField("theUnsafe");
                theUnsafe.setAccessible(true);
                Object unsafe = theUnsafe.get(null);
                Method allocateInstance = unsafeClass.getMethod("allocateInstance", Class.class);
                Object allocated = allocateInstance.invoke(unsafe, clazz);
                if (allocated != null) {
                    return allocated;
                }
            } catch (Throwable ignored) {
                // Fall through and rethrow original NoSuchMethodError
            }
            throw e;
        }
    }

    @Nullable
    private static Object invokeMethod(@NonNull Method method, @Nullable Object receiver, Object[] args) {
        try {
            XposedInterface.Invoker<?, Method> invoker = invokerCache.get(method);
            if (invoker == null && XposedRuntime.isAttached()) {
                invoker = XposedRuntime.getInvoker(method);
                if (invoker != null) {
                    invokerCache.put(method, invoker);
                }
            }
            if (invoker != null) {
                return invoker.invoke(receiver, args);
            }
            method.setAccessible(true);
            return method.invoke(receiver, args);
        } catch (IllegalAccessException e) {
            throw new IllegalAccessError(e.getMessage());
        } catch (InvocationTargetException e) {
            throw new InvocationTargetError(e.getCause());
        }
    }

    @NonNull
    private static Object invokeConstructor(@NonNull Constructor<?> ctor, Object[] args) {
        try {
            XposedInterface.CtorInvoker<?> invoker = ctorInvokerCache.get(ctor);
            if (invoker == null && XposedRuntime.isAttached()) {
                invoker = XposedRuntime.getInvoker(ctor);
                if (invoker != null) {
                    ctorInvokerCache.put(ctor, invoker);
                }
            }
            if (invoker != null) {
                return invoker.newInstance(args);
            }
            ctor.setAccessible(true);
            return ctor.newInstance(args);
        } catch (IllegalAccessException e) {
            throw new IllegalAccessError(e.getMessage());
        } catch (InstantiationException e) {
            throw new InstantiationError(e.getMessage());
        } catch (InvocationTargetException e) {
            throw new InvocationTargetError(e.getCause());
        }
    }

    @NonNull
    private static Class<?>[] getParameterTypes(Object... args) {
        if (args == null || args.length == 0) return new Class<?>[0];
        Class<?>[] types = new Class<?>[args.length];
        for (int i = 0; i < args.length; i++) {
            types[i] = args[i] != null ? args[i].getClass() : null;
        }
        return types;
    }

    @NonNull
    public static Method findMethodBestMatch(@NonNull Class<?> clazz, @NonNull String methodName, @NonNull Class<?>... argTypes) {
        String key = buildSignatureKey(clazz, methodName, argTypes);
        Method cached = methodCache.get(key);
        if (cached != null) return cached;

        Method bestMatch = null;
        int bestScore = Integer.MAX_VALUE;

        Class<?> current = clazz;
        while (current != null) {
            for (Method m : current.getDeclaredMethods()) {
                if (!m.getName().equals(methodName)) continue;
                int score = matchParameterTypes(m.getParameterTypes(), argTypes);
                if (score < bestScore) {
                    bestScore = score;
                    bestMatch = m;
                    if (score == 0) break;
                }
            }
            if (bestScore == 0) break;
            current = current.getSuperclass();
        }

        if (bestMatch == null) {
            // Also check public interface methods
            for (Method m : clazz.getMethods()) {
                if (!m.getName().equals(methodName)) continue;
                int score = matchParameterTypes(m.getParameterTypes(), argTypes);
                if (score < bestScore) {
                    bestScore = score;
                    bestMatch = m;
                    if (score == 0) break;
                }
            }
        }

        if (bestMatch == null) {
            throw new NoSuchMethodError(clazz.getName() + "#" + methodName + Arrays.toString(argTypes));
        }

        bestMatch.setAccessible(true);
        methodCache.put(key, bestMatch);
        return bestMatch;
    }

    @NonNull
    public static Constructor<?> findConstructorBestMatch(@NonNull Class<?> clazz, @NonNull Class<?>... argTypes) {
        String key = buildSignatureKey(clazz, "<init>", argTypes);
        Constructor<?> cached = constructorCache.get(key);
        if (cached != null) return cached;

        Constructor<?> bestMatch = null;
        int bestScore = Integer.MAX_VALUE;

        for (Constructor<?> c : clazz.getDeclaredConstructors()) {
            int score = matchParameterTypes(c.getParameterTypes(), argTypes);
            if (score < bestScore) {
                bestScore = score;
                bestMatch = c;
                if (score == 0) break;
            }
        }

        if (bestMatch == null) {
            throw new NoSuchMethodError(clazz.getName() + "#<init>" + Arrays.toString(argTypes));
        }

        bestMatch.setAccessible(true);
        constructorCache.put(key, bestMatch);
        return bestMatch;
    }

    /**
     * Returns 0 for exact match, positive score for compatible match, Integer.MAX_VALUE for incompatible.
     */
    private static int matchParameterTypes(Class<?>[] paramTypes, Class<?>[] argTypes) {
        if (paramTypes.length != argTypes.length) return Integer.MAX_VALUE;
        int score = 0;
        for (int i = 0; i < paramTypes.length; i++) {
            Class<?> param = paramTypes[i];
            Class<?> arg = argTypes[i];
            if (arg == null) {
                if (param.isPrimitive()) return Integer.MAX_VALUE;
                score += 1;
            } else if (param.equals(arg)) {
                // exact match
            } else if (isPrimitiveWrapperMatch(param, arg)) {
                score += 1;
            } else if (param.isAssignableFrom(arg)) {
                score += 2;
            } else if (isWideningPrimitiveMatch(param, arg)) {
                score += 3;
            } else {
                return Integer.MAX_VALUE;
            }
        }
        return score;
    }

    private static boolean isPrimitiveWrapperMatch(Class<?> a, Class<?> b) {
        return (a == boolean.class && b == Boolean.class) || (a == Boolean.class && b == boolean.class)
                || (a == byte.class && b == Byte.class) || (a == Byte.class && b == byte.class)
                || (a == char.class && b == Character.class) || (a == Character.class && b == char.class)
                || (a == short.class && b == Short.class) || (a == Short.class && b == short.class)
                || (a == int.class && b == Integer.class) || (a == Integer.class && b == int.class)
                || (a == long.class && b == Long.class) || (a == Long.class && b == long.class)
                || (a == float.class && b == Float.class) || (a == Float.class && b == float.class)
                || (a == double.class && b == Double.class) || (a == Double.class && b == double.class);
    }

    private static boolean isWideningPrimitiveMatch(Class<?> param, Class<?> arg) {
        Class<?> p = unwrap(param);
        Class<?> a = unwrap(arg);
        if (p == null || a == null) return false;
        if (p == short.class) return a == byte.class;
        if (p == int.class) return a == byte.class || a == short.class || a == char.class;
        if (p == long.class) return a == byte.class || a == short.class || a == char.class || a == int.class;
        if (p == float.class) return a == byte.class || a == short.class || a == char.class || a == int.class || a == long.class;
        if (p == double.class) return a == byte.class || a == short.class || a == char.class || a == int.class || a == long.class || a == float.class;
        return false;
    }

    @Nullable
    private static Class<?> unwrap(Class<?> c) {
        if (c.isPrimitive()) return c;
        if (c == Byte.class) return byte.class;
        if (c == Short.class) return short.class;
        if (c == Character.class) return char.class;
        if (c == Integer.class) return int.class;
        if (c == Long.class) return long.class;
        if (c == Float.class) return float.class;
        if (c == Double.class) return double.class;
        return null;
    }

    private static String buildSignatureKey(Class<?> clazz, String name, Class<?>[] types) {
        int clHash = System.identityHashCode(clazz.getClassLoader());
        if (types.length == 0) {
            return clazz.getName() + "#" + name + "()@" + clHash;
        }
        StringBuilder sb = new StringBuilder(64);
        sb.append(clazz.getName()).append('#').append(name).append('(');
        for (int i = 0; i < types.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(types[i] != null ? types[i].getName() : "null");
        }
        sb.append(")@").append(clHash);
        return sb.toString();
    }

    public static final class InvocationTargetError extends Error {
        public InvocationTargetError(Throwable cause) {
            super(cause);
        }
    }
}
