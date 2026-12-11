package io.github.fzer0x.televipx.features.ghostMode;

import java.lang.ref.WeakReference;

import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Configs.ConfigManager;
import io.github.fzer0x.televipx.base.BaseMethodHook;
import io.github.fzer0x.televipx.base.MethodHookParam;
import io.github.fzer0x.televipx.features.FeatureModule;
import io.github.fzer0x.televipx.hooks.HMethod;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.virtuals.messenger.UserConfig;
import io.github.fzer0x.televipx.virtuals.tgnet.TLRPC;
import io.github.fzer0x.televipx.xposed.ReflectHelper;
import io.github.fzer0x.televipx.xposed.XposedRuntime;

public class HidePhone implements FeatureModule {

    public static final String OWNER = "HidePhone";
    public static final HidePhone INSTANCE = new HidePhone();
    public static volatile boolean isEnable = false;

    private static volatile WeakReference<Object> lastClearedUser;

    public static void syncState() {
        INSTANCE.syncState(ConfigManager.hidePhone != null && ConfigManager.hidePhone.isEnable());
    }

    @Override
    public String getOwnerKey() {
        return OWNER;
    }

    @Override
    public boolean isEnabled() {
        return isEnable;
    }

    @Override
    public void enable() {
        init();
    }

    @Override
    public void disable() {
        if (isEnable) {
            XposedRuntime.unhookByOwner(OWNER);
            isEnable = false;
            lastClearedUser = null;
        }
    }

    private static void clearPhoneIfNeeded(Object rawUser) {
        if (rawUser == null) return;
        WeakReference<Object> ref = lastClearedUser;
        if (ref != null && ref.get() == rawUser) {
            return;
        }
        try {
            TLRPC.User user = new TLRPC.User(rawUser);
            if (user.getPhone() != null) {
                user.setPhone(null);
            }
            lastClearedUser = new WeakReference<>(rawUser);
        } catch (Throwable ignored) {}
    }

    public static void init() {
        try {
            if (!isEnable) {
                isEnable = true;

                // Clear currently loaded user immediately
                try {
                    UserConfig current = UserConfig.getUserConfig();
                    if (current != null && current.get_UserConfig() != null) {
                        clearPhoneIfNeeded(current.getCurrentUser().getUser());
                    }
                } catch (Throwable ignored) {}

                Class<?> userConfigClass = ClassLoad.getClass(ClassNames.USER_CONFIG);
                if (userConfigClass != null) {
                    // Hook UserConfig#setCurrentUser(TLRPC$User) if resolvable so new/refreshed users are cleared once
                    Class<?> tlUserClass = ClassLoad.getClass(ClassNames.TLRPC_USER);
                    String setCurrentUserMethod = Obfuscate.getMethodName("UserConfig", "setCurrentUser");
                    if (tlUserClass != null && setCurrentUserMethod != null) {
                        try {
                            ReflectHelper.findMethodExact(userConfigClass, setCurrentUserMethod, tlUserClass);
                            HMethod.hookMethod(userConfigClass, setCurrentUserMethod, tlUserClass, new BaseMethodHook("ghost:HidePhone#setCurrentUser") {
                                @Override
                                protected void beforeMethod(MethodHookParam param) {
                                    if (ConfigManager.hidePhone != null && ConfigManager.hidePhone.isEnable() && param.args.length > 0) {
                                        lastClearedUser = null;
                                        clearPhoneIfNeeded(param.args[0]);
                                    }
                                }
                            });
                        } catch (Throwable ignored) {}
                    }

                    // Lightweight O(1) pointer-guarded fallback on getCurrentUser() (avoids hot getClientUserId() path)
                    HMethod.hookMethod(userConfigClass, Obfuscate.getMethodName("UserConfig", "getCurrentUser"), new BaseMethodHook("ghost:HidePhone#getCurrentUser") {
                        @Override
                        protected void afterMethod(MethodHookParam param) {
                            if (ConfigManager.hidePhone != null && ConfigManager.hidePhone.isEnable()) {
                                clearPhoneIfNeeded(param.getResult());
                            }
                        }
                    });
                }
            }
        } catch (Throwable t) {
            Logger.e(t);
        }
    }

}
