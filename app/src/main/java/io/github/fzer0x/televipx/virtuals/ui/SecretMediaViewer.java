package io.github.fzer0x.televipx.virtuals.ui;

import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Configs.ConfigManager;
import io.github.fzer0x.televipx.base.BaseMethodHook;
import io.github.fzer0x.televipx.base.MethodHookParam;
import io.github.fzer0x.televipx.features.media.SecretMediaSave;
import io.github.fzer0x.televipx.features.privacy.PerChatPrivacyManager;
import io.github.fzer0x.televipx.hooks.HMethod;
import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.virtuals.messenger.FileLoader;
import io.github.fzer0x.televipx.virtuals.messenger.MessageObject;
import io.github.fzer0x.televipx.virtuals.messenger.UserConfig;
import io.github.fzer0x.televipx.virtuals.tgnet.TLRPC;
import io.github.fzer0x.televipx.xposed.XposedRuntime;

import java.io.File;

public class SecretMediaViewer {

    public static final String OWNER = "SecretMediaViewer";
    private static volatile boolean isEnable = false;

    public static boolean shouldBeActive() {
        return (ConfigManager.secretMediaSave != null && ConfigManager.secretMediaSave.isEnable())
                || (ConfigManager.preventMedia != null && ConfigManager.preventMedia.isEnable())
                || PerChatPrivacyManager.hasAnyAutoSaveSecretMedia();
    }

    public static void syncState() {
        if (shouldBeActive()) {
            openMedia();
        } else {
            disable();
        }
    }

    public static void disable() {
        if (isEnable) {
            XposedRuntime.unhookByOwner(OWNER);
            isEnable = false;
        }
    }

    public static void openMedia() {
        try {
            if (!isEnable) {
                isEnable = true;

                Class<?> smvClass = ClassLoad.getClass(ClassNames.SECRET_MEDIA_VIEWER);
                if (smvClass == null) return;

                String openMediaName = Obfuscate.getMethodName("SecretMediaViewer", "openMedia");
                BaseMethodHook openMediaHook = new BaseMethodHook("media:SecretMediaViewer#openMedia") {
                    @Override
                    protected void beforeMethod(MethodHookParam param) {
                        boolean secretMediaSave = ConfigManager.secretMediaSave != null && ConfigManager.secretMediaSave.isEnable();
                        boolean perChatAutoSave = false;
                        if (param.args.length >= 1 && param.args[0] != null) {
                            try {
                                long dlgId = new MessageObject(param.args[0]).getDialogId();
                                perChatAutoSave = PerChatPrivacyManager.isAutoSaveSecretMedia(
                                        PerChatPrivacyManager.getCurrentAccountIdSafe(), dlgId
                                );
                            } catch (Throwable ignored) {}
                        }
                        boolean effectiveSecretSave = secretMediaSave || perChatAutoSave;
                        if (ConfigManager.preventMedia != null && ConfigManager.preventMedia.isEnable() && !effectiveSecretSave) {
                            if (param.args.length > 2) param.args[2] = null;
                            if (param.args.length > 3) param.args[3] = null;

                            MessageObject messageObject = new MessageObject(param.args[0]);
                            if (messageObject.getMessageObject() != null) {
                                TLRPC.Message messageOwner = messageObject.getMessageOwner();
                                if (messageOwner.get_Message() != null) {
                                    messageOwner.setTtl(0);
                                }
                            }
                        }

                        if (effectiveSecretSave && param.args.length >= 2 && param.args[0] != null) {
                            MessageObject messageObject = new MessageObject(param.args[0]);
                            PhotoViewer.PhotoViewerProvider provider = new PhotoViewer.PhotoViewerProvider(param.args[1]);
                            final PhotoViewer.PlaceProviderObject object = provider.getPlaceForPhoto(messageObject, null, 0, true, false);
                            if (object.getImageReceiver().imageReceiver != null) {
                                FileLoader fileLoader = FileLoader.getInstance(UserConfig.getSelectedAccount());
                                File image = fileLoader.getLocalFile(object.getImageReceiver().getImageLocation());
                                if (image != null) {
                                    SecretMediaSave.putCachedMediaPath(messageObject.getMessageOwner().getId(), image);
                                }
                                PhotoViewer.getInstance().openPhoto(messageObject, messageObject.getDialogId(), 0L, 0L, provider, false);
                                param.setResult(null);
                            }
                        }
                    }
                };

                if (io.github.fzer0x.televipx.obfuscate.ObfuscationManager.isOfficialObfuscated()) {
                    for (java.lang.reflect.Method m : smvClass.getDeclaredMethods()) {
                        if (m.getName().equals(openMediaName) && m.getParameterTypes().length == 4) {
                            HMethod.hookMethod(m, openMediaHook);
                            break;
                        }
                    }
                } else {
                    HMethod.hookMethod(smvClass, openMediaName, ArgsResolver.merge("openMedia", new Class[]{ClassLoad.getClass(ClassNames.MESSAGE_OBJECT), ClassLoad.getClass(ClassNames.PHOTO_VIEWER_PROVIDER), java.lang.Runnable.class, java.lang.Runnable.class}, openMediaHook));
                }
            }
        } catch (Throwable e) {
            Logger.e(e);
        }
    }

}