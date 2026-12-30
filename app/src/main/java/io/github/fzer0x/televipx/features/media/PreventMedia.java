package io.github.fzer0x.televipx.features.media;

import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Configs.ConfigManager;
import io.github.fzer0x.televipx.base.BaseMethodHook;
import io.github.fzer0x.televipx.base.MethodHookParam;
import io.github.fzer0x.televipx.features.FeatureModule;
import io.github.fzer0x.televipx.hooks.HMethod;
import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.virtuals.ui.SecretMediaViewer;

import io.github.fzer0x.televipx.xposed.ReflectHelper;
import io.github.fzer0x.televipx.xposed.XposedRuntime;

public class PreventMedia implements FeatureModule {

    public static final String OWNER = "PreventMedia";
    public static final PreventMedia INSTANCE = new PreventMedia();
    public static volatile boolean isEnable = false;

    public static void syncState() {
        INSTANCE.syncState(ConfigManager.preventMedia != null && ConfigManager.preventMedia.isEnable());
        SecretMediaViewer.syncState();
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

                Class<?> chatActivityClass = ClassLoad.getClass(ClassNames.CHAT_ACTIVITY);
                Class<?> msgObjClass = ClassLoad.getClass(ClassNames.MESSAGE_OBJECT);
                if (chatActivityClass != null && msgObjClass != null) {
                    String readMethod = Obfuscate.getMethodName("ChatActivity", "sendSecretMessageRead");
                    if (ReflectHelper.findMethodExactIfExists(chatActivityClass, readMethod, msgObjClass, boolean.class) != null) {
                        HMethod.hookMethod(chatActivityClass, readMethod, ArgsResolver.merge("sendSecretMessageRead", new Class[]{msgObjClass, boolean.class}, new BaseMethodHook("media:ChatActivity#sendSecretMessageRead") {
                            @Override
                            protected void beforeMethod(MethodHookParam param) {
                                if (ConfigManager.preventMedia.isEnable()) param.setResult(null);
                            }
                        }));
                    }
                    String deleteMethod = Obfuscate.getMethodName("ChatActivity", "sendSecretMediaDelete");
                    if (ReflectHelper.findMethodExactIfExists(chatActivityClass, deleteMethod, msgObjClass) != null) {
                        HMethod.hookMethod(chatActivityClass, deleteMethod, ArgsResolver.merge("sendSecretMediaDelete", new Class[]{msgObjClass}, new BaseMethodHook("media:ChatActivity#sendSecretMediaDelete") {
                            @Override
                            protected void beforeMethod(MethodHookParam param) {
                                if (ConfigManager.preventMedia.isEnable()) param.setResult(null);
                            }
                        }));
                    }
                }

                if (ClassLoad.getClass(ClassNames.SECRET_MEDIA_VIEWER) != null) {
                    SecretMediaViewer.openMedia();
                    HMethod.hookMethod(ClassLoad.getClass(ClassNames.SECRET_MEDIA_VIEWER), Obfuscate.getMethodName("SecretMediaViewer", "closePhoto"), ArgsResolver.merge("closePhoto", new Class[]{boolean.class, boolean.class}, new BaseMethodHook("media:SecretMediaViewer#closePhoto") {
                        @Override
                        protected void beforeMethod(MethodHookParam param) {
                            if (ConfigManager.preventMedia.isEnable()) {
                                Object thisObject = param.thisObject;
                                ReflectHelper.setObjectField(thisObject, Obfuscate.getFieldName("SecretMediaViewer", "onClose"), null);
                            }
                        }
                    }));
                }
            }
        } catch (Throwable t){
            Logger.e(t);
        }
    }

}
