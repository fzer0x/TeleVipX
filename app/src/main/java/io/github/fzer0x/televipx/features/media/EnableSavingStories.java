package io.github.fzer0x.televipx.features.media;

import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Configs.ConfigManager;
import io.github.fzer0x.televipx.base.BaseMethodHook;
import io.github.fzer0x.televipx.base.MethodHookParam;
import io.github.fzer0x.televipx.features.FeatureModule;
import io.github.fzer0x.televipx.features.ghostMode.GhostMode;
import io.github.fzer0x.televipx.hooks.HMethod;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.xposed.XposedRuntime;

public class EnableSavingStories implements FeatureModule {

    public static final String OWNER = "EnableSavingStories";
    public static final EnableSavingStories INSTANCE = new EnableSavingStories();
    public static volatile boolean isEnable = false;

    public static void syncState() {
        INSTANCE.syncState(ConfigManager.enableSavingStories != null && ConfigManager.enableSavingStories.isEnable());
        GhostMode.syncState();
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

                if (ClassLoad.getClass(ClassNames.STORY_ITEM_HOLDER) != null) {
                    HMethod.hookMethod(ClassLoad.getClass(ClassNames.STORY_ITEM_HOLDER), Obfuscate.getMethodName("PeerStoriesView$StoryItemHolder", "allowScreenshots"),
                            new BaseMethodHook("media:StoryItemHolder#allowScreenshots") {
                                @Override
                                protected void beforeMethod(MethodHookParam param) {
                                    if (ConfigManager.enableSavingStories.isEnable())
                                        param.setResult(true);
                                }
                            });
                }
            }
        } catch (Throwable t){
            Logger.e(t);
        }
    }
}
