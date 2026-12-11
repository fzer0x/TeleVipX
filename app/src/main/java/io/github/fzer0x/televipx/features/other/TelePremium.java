package io.github.fzer0x.televipx.features.other;

import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Clients.ClientManager;
import io.github.fzer0x.televipx.Configs.ConfigManager;
import io.github.fzer0x.televipx.utils.Utils;
import io.github.fzer0x.televipx.base.BaseMethodHook;
import io.github.fzer0x.televipx.features.FeatureModule;
import io.github.fzer0x.televipx.hooks.HMethod;
import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.logging.Logger;

import io.github.fzer0x.televipx.base.MethodHookParam;
import io.github.fzer0x.televipx.xposed.ReflectHelper;
import io.github.fzer0x.televipx.xposed.XposedRuntime;

public class TelePremium implements FeatureModule {

    public static final String OWNER = "TelePremium";
    public static final TelePremium INSTANCE = new TelePremium();
    public static volatile boolean isEnable = false;

    public static void syncState() {
        INSTANCE.syncState(ConfigManager.telegramPremium != null && ConfigManager.telegramPremium.isEnable());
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

                if (ClassLoad.getClass(ClassNames.USER_CONFIG) != null) {

                    HMethod.hookMethodAndDeoptimize(ClassLoad.getClass(ClassNames.USER_CONFIG), Obfuscate.getMethodName("UserConfig", "isPremium"), new BaseMethodHook("premium:UserConfig#isPremium") {
                        @Override
                        public void beforeMethod(MethodHookParam param) {
                            if (ConfigManager.telegramPremium.isEnable()) param.setResult(true);
                        }
                    });
                }
                if (ClientManager.is(ClientManager.Client.iMe) || ClientManager.is(ClientManager.Client.iMeWeb)) {
                    Class<?> ForkPremiumPreferencClass = ReflectHelper.findClassIfExists("com.iMe.storage.data.locale.prefs.impl.ForkPremiumPreference", Utils.classLoader);
                    if (ForkPremiumPreferencClass != null) {
                        HMethod.hookMethodAndDeoptimize(ForkPremiumPreferencClass, "isPremium", new BaseMethodHook("premium:ForkPremiumPreference#isPremium") {
                            @Override
                            protected void beforeMethod(MethodHookParam param) {
                                if (ConfigManager.telegramPremium.isEnable())
                                    param.setResult(true);
                            }
                        });
                    }
                }
            }
        } catch (Throwable t){
            Logger.e(t);
        }
    }

}
