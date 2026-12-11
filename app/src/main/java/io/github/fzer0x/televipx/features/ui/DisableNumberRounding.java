package io.github.fzer0x.televipx.features.ui;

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

public class DisableNumberRounding implements FeatureModule {

    public static final String OWNER = "DisableNumberRounding";
    public static final DisableNumberRounding INSTANCE = new DisableNumberRounding();
    public static volatile boolean isEnable = false;

    public static void syncState() {
        INSTANCE.syncState(ConfigManager.disableNumberRounding != null && ConfigManager.disableNumberRounding.isEnable());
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

                if (ClassLoad.getClass(ClassNames.LOCALE_CONTROLLER) != null) {
                    BaseMethodHook hook = new BaseMethodHook("ui:LocaleController#formatShortNumber") {
                        @Override
                        protected void beforeMethod(MethodHookParam param) {
                            if (ConfigManager.disableNumberRounding.isEnable()) {
                                int[] rounded;
                                int number;
                                if (param.args[0] instanceof int[]) {
                                    rounded = (int[]) param.args[0];
                                    number = (int) param.args[1];
                                } else {
                                    number = (int) param.args[0];
                                    rounded = (int[]) param.args[1];
                                }
                                if (rounded != null && rounded.length > 0) {
                                    rounded[0] = number;
                                }
                                param.setResult(String.valueOf(number));
                            }
                        }
                    };
                    if (io.github.fzer0x.televipx.obfuscate.ObfuscationManager.isOfficialObfuscated()) {
                        HMethod.hookMethod(ClassLoad.getClass(ClassNames.LOCALE_CONTROLLER),
                                Obfuscate.getMethodName("LocaleController", "formatShortNumber"),
                                int[].class, int.class, hook);
                    } else {
                        HMethod.hookMethod(ClassLoad.getClass(ClassNames.LOCALE_CONTROLLER),
                                Obfuscate.getMethodName("LocaleController", "formatShortNumber"),
                                ArgsResolver.merge("formatShortNumber", new Class[]{int.class, int[].class}, hook));
                    }
                }
            }
        } catch (Throwable t) {
            Logger.e(t);
        }
    }
}
