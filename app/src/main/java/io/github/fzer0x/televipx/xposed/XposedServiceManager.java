package io.github.fzer0x.televipx.xposed;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.atomic.AtomicBoolean;

import io.github.libxposed.service.XposedService;
import io.github.libxposed.service.XposedServiceHelper;

/**
 * Singleton manager for {@link XposedService} (libxposed-service 102.0.0).
 * Ensures {@link XposedServiceHelper#registerListener} is invoked at most once.
 */
public final class XposedServiceManager {

    public interface ServiceStateListener {
        void onServiceChanged(@Nullable XposedService service);
    }

    private static final AtomicBoolean registered = new AtomicBoolean(false);
    private static final Set<ServiceStateListener> listeners = new CopyOnWriteArraySet<>();
    private static volatile XposedService activeService;

    private XposedServiceManager() {}

    public static void ensureRegistered() {
        if (registered.compareAndSet(false, true)) {
            XposedServiceHelper.registerListener(new XposedServiceHelper.OnServiceListener() {
                @Override
                public void onServiceBind(@NonNull XposedService service) {
                    activeService = service;
                    notifyListeners(service);
                }

                @Override
                public void onServiceDied(@NonNull XposedService service) {
                    if (activeService == service) {
                        activeService = null;
                        notifyListeners(null);
                    }
                }
            });
        }
    }

    @Nullable
    public static XposedService getService() {
        return activeService;
    }

    public static void addListener(@NonNull ServiceStateListener listener) {
        ensureRegistered();
        listeners.add(listener);
        listener.onServiceChanged(activeService);
    }

    public static void removeListener(@NonNull ServiceStateListener listener) {
        listeners.remove(listener);
    }

    private static void notifyListeners(@Nullable XposedService service) {
        for (ServiceStateListener listener : listeners) {
            listener.onServiceChanged(service);
        }
    }
}
