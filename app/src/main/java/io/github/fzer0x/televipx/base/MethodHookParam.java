package io.github.fzer0x.televipx.base;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.lang.reflect.Executable;

import io.github.libxposed.api.XposedInterface;

/**
 * Parameter object passed to {@link BaseMethodHook#beforeMethod} and {@link BaseMethodHook#afterMethod},
 * backed by libxposed API 102 {@link XposedInterface.Chain}.
 */
public final class MethodHookParam {

    @NonNull
    public final Executable method;

    @Nullable
    public final Object thisObject;

    @NonNull
    public final Object[] args;

    @NonNull
    public final XposedInterface.Chain chain;

    private Object result;
    private Throwable throwable;
    boolean returnEarly = false;

    MethodHookParam(@NonNull XposedInterface.Chain chain) {
        this.chain = chain;
        this.method = chain.getExecutable();
        this.thisObject = chain.getThisObject();
        this.args = chain.getArgs().toArray(new Object[0]);
    }

    @Nullable
    public Object getResult() {
        return result;
    }

    public void setResult(@Nullable Object result) {
        this.result = result;
        this.throwable = null;
        this.returnEarly = true;
    }

    @Nullable
    public Throwable getThrowable() {
        return throwable;
    }

    public boolean hasThrowable() {
        return throwable != null;
    }

    public void setThrowable(@NonNull Throwable throwable) {
        this.throwable = throwable;
        this.result = null;
        this.returnEarly = true;
    }

    void setInternalResult(@Nullable Object result) {
        this.result = result;
        this.throwable = null;
    }

    void setInternalThrowable(@NonNull Throwable throwable) {
        this.throwable = throwable;
        this.result = null;
    }
}
