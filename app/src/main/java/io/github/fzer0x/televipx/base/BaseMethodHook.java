package io.github.fzer0x.televipx.base;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import io.github.libxposed.api.XposedInterface;
import io.github.fzer0x.televipx.logging.Logger;

/**
 * Base hook adapter built directly on libxposed API 102 {@link XposedInterface.Hooker}.
 */
public abstract class BaseMethodHook implements XposedInterface.Hooker {

    private final int priority;
    private final XposedInterface.ExceptionMode exceptionMode;
    private final String hookId;

    protected BaseMethodHook() {
        this(XposedInterface.PRIORITY_DEFAULT, XposedInterface.ExceptionMode.PROTECTIVE, null);
    }

    protected BaseMethodHook(@NonNull String hookId) {
        this(XposedInterface.PRIORITY_DEFAULT, XposedInterface.ExceptionMode.PROTECTIVE, hookId);
    }

    protected BaseMethodHook(int priority) {
        this(priority, XposedInterface.ExceptionMode.PROTECTIVE, null);
    }

    protected BaseMethodHook(int priority, @NonNull XposedInterface.ExceptionMode exceptionMode, @Nullable String hookId) {
        this.priority = priority;
        this.exceptionMode = exceptionMode;
        this.hookId = hookId;
    }

    public int getPriority() {
        return priority;
    }

    @NonNull
    public XposedInterface.ExceptionMode getExceptionMode() {
        return exceptionMode;
    }

    @Nullable
    public String getHookId() {
        return hookId;
    }

    protected void beforeMethod(MethodHookParam param) throws Throwable {}

    protected void afterMethod(MethodHookParam param) throws Throwable {}

    protected void onError(Throwable throwable) {
        Logger.e(throwable);
    }

    @Override
    public Object intercept(@NonNull XposedInterface.Chain chain) throws Throwable {
        MethodHookParam param = new MethodHookParam(chain);

        try {
            beforeMethod(param);
        } catch (Throwable e) {
            onError(e);
        }

        if (!param.returnEarly) {
            try {
                Object result = param.args.length == 0
                        ? chain.proceed()
                        : chain.proceed(param.args);
                param.setInternalResult(result);
            } catch (Throwable t) {
                param.setInternalThrowable(t);
            }
        }

        try {
            afterMethod(param);
        } catch (Throwable e) {
            onError(e);
        }

        if (param.hasThrowable()) {
            throw param.getThrowable();
        }
        return param.getResult();
    }
}
