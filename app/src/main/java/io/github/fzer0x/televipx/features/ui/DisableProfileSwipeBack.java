package io.github.fzer0x.televipx.features.ui;

import android.view.MotionEvent;

import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Configs.ConfigManager;
import io.github.fzer0x.televipx.base.BaseMethodHook;
import io.github.fzer0x.televipx.base.MethodHookParam;
import io.github.fzer0x.televipx.features.FeatureModule;
import io.github.fzer0x.televipx.hooks.HMethod;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.xposed.XposedRuntime;

public class DisableProfileSwipeBack implements FeatureModule {
    public static final String OWNER = "DisableProfileSwipeBack";
    public static final DisableProfileSwipeBack INSTANCE = new DisableProfileSwipeBack();
    public static volatile boolean isEnable = false;

    public static void syncState() {
        INSTANCE.syncState(ConfigManager.disableProfileSwipeBack != null && ConfigManager.disableProfileSwipeBack.isEnable());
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
        }
    }

    public static void init() {
        try {
            if (!isEnable) {
                isEnable = true;

                if (ClassLoad.getClass(ClassNames.PROFILE_ACTIVITY) != null) {

                    HMethod.hookMethod(ClassLoad.getClass(ClassNames.PROFILE_ACTIVITY), Obfuscate.getMethodName("ProfileActivity", "isSwipeBackEnabled"), ArgsResolver.merge("isSwipeBackEnabled", new Class[]{MotionEvent.class}, new BaseMethodHook("ui:ProfileActivity#isSwipeBackEnabled") {
                        @Override
                        protected void beforeMethod(MethodHookParam param) {
                            if (ConfigManager.disableProfileSwipeBack.isEnable()) {
                                param.setResult(false);
                            }
                        }
                    }));
                }
            }
        } catch (Throwable e){
            Logger.e(e);
        }
    }

}
