package io.github.fzer0x.televipx.features.media;


import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Configs.ConfigManager;
import io.github.fzer0x.televipx.base.BaseMethodHook;
import io.github.fzer0x.televipx.base.MethodHookParam;
import io.github.fzer0x.televipx.features.FeatureModule;
import io.github.fzer0x.televipx.hooks.HMethod;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.virtuals.messenger.MessageObject;
import io.github.fzer0x.televipx.xposed.XposedRuntime;

public class VoiceToMusicHook implements FeatureModule {

    public static final String OWNER = "VoiceToMusicHook";
    public static final VoiceToMusicHook INSTANCE = new VoiceToMusicHook();
    public static volatile boolean isEnable = false;
    private static volatile boolean stop = false;

    public static void syncState() {
        INSTANCE.syncState(ConfigManager.enableVoiceMessageSaving != null && ConfigManager.enableVoiceMessageSaving.isEnable());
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
            stop = false;
        }
    }

    public static void init() {
        try {
            if (!isEnable) {
                isEnable = true;

                HMethod.hookMethod(ClassLoad.getClass(ClassNames.MESSAGE_OBJECT), Obfuscate.getMethodName("MessageObject", "isVoice"), new BaseMethodHook("media:MessageObject#isVoice") {
                    @Override
                    protected void beforeMethod(MethodHookParam param) {
                        if (!stop) param.setResult(false);
                    }
                    @Override
                    protected void afterMethod(MethodHookParam param) {
                        stop = false;
                    }
                });
                HMethod.hookMethod(ClassLoad.getClass(ClassNames.MESSAGE_OBJECT), Obfuscate.getMethodName("MessageObject", "isMusic"), new BaseMethodHook("media:MessageObject#isMusic") {
                    @Override
                    protected void beforeMethod(MethodHookParam param) {
                        MessageObject messageObject = new MessageObject(param.thisObject);
                        stop = true;
                        if (messageObject.isVoice()) param.setResult(true);
                    }
                });
            }
        } catch (Throwable t) {
            Logger.e(t);
        }
    }

}
