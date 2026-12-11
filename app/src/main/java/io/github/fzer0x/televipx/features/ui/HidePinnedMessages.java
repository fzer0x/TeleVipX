package io.github.fzer0x.televipx.features.ui;

import android.view.View;

import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Configs.ConfigManager;
import io.github.fzer0x.televipx.base.BaseMethodHook;
import io.github.fzer0x.televipx.base.MethodHookParam;
import io.github.fzer0x.televipx.features.FeatureModule;
import io.github.fzer0x.televipx.hooks.HMethod;
import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.virtuals.ui.ChatActivity;
import io.github.fzer0x.televipx.xposed.XposedRuntime;

public class HidePinnedMessages implements FeatureModule {
    public static final String OWNER = "HidePinnedMessages";
    public static final HidePinnedMessages INSTANCE = new HidePinnedMessages();
    public static volatile boolean isEnable = false;

    public static void syncState() {
        INSTANCE.syncState(ConfigManager.hidePinnedMessages != null && ConfigManager.hidePinnedMessages.isEnable());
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

    private static BaseMethodHook createHideHook(String hookId) {
        return new BaseMethodHook(hookId) {
            @Override
            protected void afterMethod(MethodHookParam param) {
                if (ConfigManager.hidePinnedMessages.isEnable()) {
                    View button = new ChatActivity(param.thisObject).getPinnedMessageView();
                    if (button != null && button.getVisibility() != View.GONE)
                        button.setVisibility(View.GONE);
                }
            }
        };
    }

    public static void init() {
        try {
            if (!isEnable) {
                isEnable = true;
                if (ClassLoad.getClass(ClassNames.CHAT_ACTIVITY) != null) {
                    if (io.github.fzer0x.televipx.obfuscate.ObfuscationManager.isOfficialObfuscated()) {
                        HMethod.hookMethod(ClassLoad.getClass(ClassNames.CHAT_ACTIVITY),
                                Obfuscate.getMethodName("ChatActivity", "createView"),
                                android.content.Context.class, createHideHook("ui:ChatActivity#createView:pinned"));
                        HMethod.hookMethod(ClassLoad.getClass(ClassNames.CHAT_ACTIVITY),
                                Obfuscate.getMethodName("ChatActivity", "updatePinnedMessageView"),
                                int.class, int.class, boolean.class, createHideHook("ui:ChatActivity#updatePinnedMessageView"));
                    } else {
                        HMethod.hookMethod(ClassLoad.getClass(ClassNames.CHAT_ACTIVITY),
                                Obfuscate.getMethodName("ChatActivity", "createPinnedMessageView"),
                                createHideHook("ui:ChatActivity#createPinnedMessageView"));
                        HMethod.hookMethod(ClassLoad.getClass(ClassNames.CHAT_ACTIVITY),
                                Obfuscate.getMethodName("ChatActivity", "updatePinnedMessageView"),
                                boolean.class, int.class, createHideHook("ui:ChatActivity#updatePinnedMessageView"));
                    }
                }
            }
        } catch (Throwable e){
            Logger.e(e);
        }
    }

}
