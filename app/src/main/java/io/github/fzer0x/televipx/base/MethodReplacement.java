package io.github.fzer0x.televipx.base;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import io.github.libxposed.api.XposedInterface;

/**
 * Replacement hook built on libxposed API 102 {@link XposedInterface.Hooker}.
 * Skips calling {@link XposedInterface.Chain#proceed()} and returns the result of {@link #replaceHookedMethod}.
 */
public abstract class MethodReplacement extends BaseMethodHook {

    protected MethodReplacement() {
        super();
    }

    protected MethodReplacement(@NonNull String hookId) {
        super(hookId);
    }

    protected MethodReplacement(int priority) {
        super(priority);
    }

    @Nullable
    protected abstract Object replaceHookedMethod(MethodHookParam param) throws Throwable;

    @Override
    public final Object intercept(@NonNull XposedInterface.Chain chain) throws Throwable {
        MethodHookParam param = new MethodHookParam(chain);
        try {
            return replaceHookedMethod(param);
        } catch (Throwable t) {
            onError(t);
            return param.args.length == 0 ? chain.proceed() : chain.proceed(param.args);
        }
    }
}
