package io.github.fzer0x.televipx.features.other;

import android.app.Activity;
import android.content.SharedPreferences;

import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Configs.ConfigManager;
import io.github.fzer0x.televipx.application.ApplicationLoaderHook;
import io.github.fzer0x.televipx.features.FeatureModule;
import io.github.fzer0x.televipx.hooks.HMethod;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;

import io.github.fzer0x.televipx.base.MethodHookParam;
import io.github.fzer0x.televipx.base.MethodReplacement;
import io.github.fzer0x.televipx.xposed.XposedRuntime;

public class HideUpdateApp implements FeatureModule {

    public static final String OWNER = "HideUpdateApp";
    public static final HideUpdateApp INSTANCE = new HideUpdateApp();
    public static volatile boolean isEnable = false;

    public static void syncState() {
        INSTANCE.syncState(ConfigManager.hideUpdateApp != null && ConfigManager.hideUpdateApp.isEnable());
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

                SharedPreferences preferences = ApplicationLoaderHook.getApplicationContext().getSharedPreferences("mainconfig", Activity.MODE_PRIVATE);
                preferences.edit().remove("appUpdate").apply();
                preferences.edit().remove("appUpdateCheckTime").apply();
                preferences.edit().remove("appUpdateBuild").apply();

                if (ClassLoad.getClass(ClassNames.SHARED_CONFIG) != null) {

                    if (!io.github.fzer0x.televipx.obfuscate.ObfuscationManager.isOfficialObfuscated()) {
                        HMethod.hookMethod(
                                ClassLoad.getClass(ClassNames.SHARED_CONFIG),
                                Obfuscate.getMethodName("SharedConfig", "setNewAppVersionAvailable"),
                                ArgsResolver.merge("setNewAppVersionAvailable", new Class[]{ClassLoad.getClass(ClassNames.TL_HELP_APP_UPDATE)}, new MethodReplacement("other:SharedConfig#setNewAppVersionAvailable") {
                                    @Override
                                    protected Object replaceHookedMethod(MethodHookParam param) {
                                        return false;
                                    }
                                }));
                    }

                    HMethod.hookMethod(
                            ClassLoad.getClass(ClassNames.SHARED_CONFIG),
                            Obfuscate.getMethodName("SharedConfig", "isAppUpdateAvailable"), new MethodReplacement("other:SharedConfig#isAppUpdateAvailable") {
                                @Override
                                protected Object replaceHookedMethod(MethodHookParam param) {
                                    return false;
                                }
                            });
                }
            }
        } catch (Throwable t){
            Logger.e(t);
        }
    }
}
