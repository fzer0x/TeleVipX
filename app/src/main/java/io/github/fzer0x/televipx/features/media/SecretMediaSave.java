package io.github.fzer0x.televipx.features.media;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.view.View;

import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Configs.ConfigManager;
import io.github.fzer0x.televipx.base.BaseMethodHook;
import io.github.fzer0x.televipx.base.MethodHookParam;
import io.github.fzer0x.televipx.features.FeatureModule;
import io.github.fzer0x.televipx.features.ghostMode.GhostMode;
import io.github.fzer0x.televipx.hooks.HMethod;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.virtuals.messenger.MessageObject;
import io.github.fzer0x.televipx.virtuals.tgnet.TLRPC;
import io.github.fzer0x.televipx.virtuals.ui.Cells.ChatMessageCell;
import io.github.fzer0x.televipx.virtuals.ui.PhotoViewer;
import io.github.fzer0x.televipx.virtuals.ui.SecretMediaViewer;
import io.github.fzer0x.televipx.xposed.XposedRuntime;

import java.io.File;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class SecretMediaSave implements FeatureModule {

    public static final String OWNER = "SecretMediaSave";
    public static final SecretMediaSave INSTANCE = new SecretMediaSave();
    public static volatile boolean isEnable = false;

    private static final int MAX_CACHED_MEDIA = 32;
    private static final Map<Long, File> cachedMediaPaths = Collections.synchronizedMap(
            new LinkedHashMap<Long, File>(16, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<Long, File> eldest) {
                    return size() > MAX_CACHED_MEDIA;
                }
            }
    );

    public static void putCachedMediaPath(long messageId, File file) {
        if (messageId != 0L && file != null) {
            cachedMediaPaths.put(messageId, file);
        }
    }

    public static File getCachedMediaPath(long messageId) {
        if (messageId == 0L) return null;
        return cachedMediaPaths.get(messageId);
    }

    public static void clearCachedMediaPaths() {
        cachedMediaPaths.clear();
    }

    public static void syncState() {
        INSTANCE.syncState(ConfigManager.secretMediaSave != null && ConfigManager.secretMediaSave.isEnable());
        SecretMediaViewer.syncState();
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
            clearCachedMediaPaths();
        }
    }

    public static void init() {
        try {
            if (!isEnable) {
                isEnable = true;
                if (ClassLoad.getClass(ClassNames.MESSAGE_OBJECT) != null) {
                    Class<?> msgObjCls = ClassLoad.getClass(ClassNames.MESSAGE_OBJECT);
                    HMethod.hookMethodAndDeoptimize(msgObjCls, Obfuscate.getMethodName("MessageObject", "isSecret"), new BaseMethodHook("media:MessageObject#isSecret") {
                        @Override
                        protected void beforeMethod(MethodHookParam param) {
                            if (ConfigManager.secretMediaSave.isEnable()) param.setResult(false);
                        }
                    });
                    // Also unlock View-Once voice & round video notes when isSecretMedia() is present
                    try {
                        String secretMediaMethod = Obfuscate.getMethodName("MessageObject", "isSecretMedia");
                        if (io.github.fzer0x.televipx.xposed.ReflectHelper.findMethodExact(msgObjCls, secretMediaMethod) != null) {
                            HMethod.hookMethodAndDeoptimize(msgObjCls, secretMediaMethod, new BaseMethodHook("media:MessageObject#isSecretMedia") {
                                @Override
                                protected void beforeMethod(MethodHookParam param) {
                                    if (ConfigManager.secretMediaSave.isEnable()) param.setResult(false);
                                }
                            });
                        }
                    } catch (Throwable ignored) {}
                }
                if (ClassLoad.getClass(ClassNames.CHAT_MESSAGE_CELL_DELEGATE) != null) {
                    HMethod.hookMethod(ClassLoad.getClass(ClassNames.CHAT_MESSAGE_CELL_DELEGATE), Obfuscate.getMethodName("ChatActivity$ChatMessageCellDelegate", "didPressImage"), ArgsResolver.merge("didPressImage", new Class[]{ClassLoad.getClass(ClassNames.CHAT_MESSAGE_CELL), float.class, float.class, boolean.class}, new BaseMethodHook("media:ChatMessageCellDelegate#didPressImage") {
                        @Override
                        protected void beforeMethod(MethodHookParam param) {
                            try {
                                if (ConfigManager.secretMediaSave.isEnable() && param.args[0] != null) {
                                    ChatMessageCell messageCell = new ChatMessageCell(param.args[0]);
                                    if (messageCell.getChatMessageCell() != null) {
                                        MessageObject messageObject = messageCell.getMessageObject();
                                        if (messageObject.getMessageObject() != null) {
                                            TLRPC.Message message = messageObject.getMessageOwner();
                                            if (message.getTtl() > 0) message.setTtl(0);
                                            clearViewOnceMediaTtl(message.get_Message());
                                        }
                                        bindPhotoViewerToActivity(messageCell);
                                    }
                                }
                            } catch (Throwable e) {
                                Logger.e(e);
                            }
                        }
                    }));
                }

                if (ClassLoad.getClass(ClassNames.FILE_LOADER) != null) {
                    HMethod.hookMethod(ClassLoad.getClass(ClassNames.FILE_LOADER), Obfuscate.getMethodName("FileLoader", "getPathToMessage"), ArgsResolver.merge("getPathToMessage", new Class[]{ClassLoad.getClass(ClassNames.MESSAGE)}, new BaseMethodHook("media:FileLoader#getPathToMessage") {
                        @Override
                        protected void beforeMethod(MethodHookParam param) {
                            try {
                                if (ConfigManager.secretMediaSave.isEnable() && param.args[0] != null) {
                                    TLRPC.Message message = new TLRPC.Message(param.args[0]);
                                    File cached = getCachedMediaPath(message.getId());
                                    if (cached != null) {
                                        param.setResult(cached);
                                    }
                                }
                            } catch (Throwable e) {
                                Logger.e(e);
                            }
                        }
                    }));
                }


                if (ConfigManager.secretMediaSave.isEnable()) SecretMediaViewer.openMedia();
            }
        } catch (Throwable e){
            Logger.e(e);
        }
    }

    /**
     * Clears Telegram's View-Once sentinel ({@code ttl_seconds == Integer.MAX_VALUE}) or positive TTL
     * on {@code message.media} so View-Once voice/video notes and secret photos can be replayed and saved.
     */
    private static void clearViewOnceMediaTtl(Object tlMessage) {
        if (tlMessage == null) return;
        try {
            Object media = io.github.fzer0x.televipx.xposed.ReflectHelper.getObjectField(tlMessage, "media");
            if (media == null) return;
            int ttlSeconds = io.github.fzer0x.televipx.xposed.ReflectHelper.getIntField(media, "ttl_seconds");
            if (ttlSeconds > 0) {
                io.github.fzer0x.televipx.xposed.ReflectHelper.setIntField(media, "ttl_seconds", 0);
            }
        } catch (Throwable ignored) {}
    }

    private static void bindPhotoViewerToActivity(ChatMessageCell cell) {
        try {
            if (!(cell.getChatMessageCell() instanceof View)) return;
            View view = (View) cell.getChatMessageCell();
            Context context = view.getContext();
            Activity activity = extractActivityFromContext(context);
            if (activity == null) return;

            PhotoViewer.getInstance().setParentActivity(activity);
        } catch (Throwable ignored) {}
    }

    private static Activity extractActivityFromContext(Context context) {
        while (context instanceof ContextWrapper) {
            if (context instanceof Activity) return (Activity) context;
            context = ((ContextWrapper) context).getBaseContext();
        }
        return null;
    }
}
