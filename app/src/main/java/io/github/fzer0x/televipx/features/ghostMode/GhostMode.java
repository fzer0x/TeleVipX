package io.github.fzer0x.televipx.features.ghostMode;

import java.util.concurrent.ConcurrentHashMap;

import io.github.libxposed.api.XposedInterface;
import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Clients.ClientManager;
import io.github.fzer0x.televipx.Configs.ConfigManager;
import io.github.fzer0x.televipx.base.BaseMethodHook;
import io.github.fzer0x.televipx.base.MethodHookParam;
import io.github.fzer0x.televipx.features.FeatureModule;
import io.github.fzer0x.televipx.features.other.RemovesContentSaving;
import io.github.fzer0x.televipx.features.privacy.PerChatPrivacyManager;
import io.github.fzer0x.televipx.hooks.HMethod;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;

import io.github.fzer0x.televipx.xposed.ReflectHelper;
import io.github.fzer0x.televipx.xposed.XposedRuntime;

public class GhostMode implements FeatureModule {

    public static final String OWNER = "GhostMode";
    public static final GhostMode INSTANCE = new GhostMode();
    public static volatile boolean isEnable = false;

    private static final ConcurrentHashMap<Class<?>, Boolean> sponsoredClassCache = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Class<?>, Boolean> screenshotNotifClassCache = new ConcurrentHashMap<>();

    public static boolean shouldBeActive() {
        return ConfigManager.isGhostMode()
                || GhostSchedule.isEnabled()
                || PerChatPrivacyManager.hasAnyForcedGhost()
                || (ConfigManager.blockSponsoredMessages != null && ConfigManager.blockSponsoredMessages.isEnable())
                || RemovesContentSaving.shouldStripSecureFlag();
    }

    public static void syncState() {
        INSTANCE.syncState(shouldBeActive());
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
            if (!shouldBeActive()) {
                INSTANCE.disable();
                return;
            }
            if (!isEnable) {
                isEnable = true;
                Class<?> cmClass = ClassLoad.getClass(ClassNames.CONNECTIONS_MANAGER);
                if (cmClass != null) {
                    String sendReqMethod = Obfuscate.getMethodName("ConnectionsManager", "sendRequestInternal");
                    Class<?> reqDelegate = ClassLoad.getClass(ClassNames.REQUEST_DELEGATE);
                    Class<?> reqDelegateTs = ClassLoad.getClass(ClassNames.REQUEST_DELEGATE_TIMESTAMP);
                    Class<?> quickAck = ClassLoad.getClass(ClassNames.QUICK_ACK_DELEGATE);
                    Class<?> writeToSock = ClassLoad.getClass(ClassNames.WRITE_TO_SOCKET_DELEGATE);
                    Class<?> tlMethodClass = ClassLoad.getClass(ClassNames.TL_METHOD, io.github.fzer0x.televipx.utils.Utils.classLoader, false);
                    Class<?> firstParamClass = ClassLoad.getClass(ClassNames.TL_OBJECT);
                    if (tlMethodClass != null && ReflectHelper.findMethodExactIfExists(cmClass, sendReqMethod,
                            tlMethodClass, reqDelegate, reqDelegateTs, quickAck, writeToSock,
                            int.class, int.class, int.class, boolean.class, int.class) != null) {
                        firstParamClass = tlMethodClass;
                    }
                    HMethod.hookMethod(cmClass, sendReqMethod, ArgsResolver.merge("sendRequestInternal", new Class[]{firstParamClass, reqDelegate, reqDelegateTs, quickAck, writeToSock, int.class, int.class, int.class, boolean.class, int.class}, new BaseMethodHook(XposedInterface.PRIORITY_DEFAULT, XposedInterface.ExceptionMode.PROTECTIVE, "ghost:ConnectionsManager#sendRequestInternal") {
                        @Override
                        protected void beforeMethod(MethodHookParam param) {
                            try {
                                Object object = param.args[0];
                                if (object == null) return;

                                if (ConfigManager.blockSponsoredMessages != null
                                        && ConfigManager.blockSponsoredMessages.isEnable()
                                        && isSponsoredRequest(object)) {
                                    param.setResult(null);
                                    return;
                                }

                                if (RemovesContentSaving.shouldStripSecureFlag()
                                        && isScreenshotNotificationRequest(object)) {
                                    param.setResult(null);
                                    return;
                                }

                                if (HideSeen.consumeInternalReadRequest(object)) {
                                    return;
                                }

                                boolean scheduledGhost = GhostSchedule.isScheduleActiveNow();
                                if (ConfigManager.isGhostMode() || scheduledGhost || PerChatPrivacyManager.hasAnyForcedGhost()) {
                                    long reqDialogId = GhostModeExceptions.extractDialogIdFromRequest(object);
                                    boolean forcedForChat = reqDialogId != 0L
                                            && PerChatPrivacyManager.getProfile(
                                                    PerChatPrivacyManager.getCurrentAccountIdSafe(), reqDialogId
                                            ).ghostPolicy == PerChatPrivacyManager.Policy.FORCE_ON;

                                    if (ClientManager.is(ClientManager.Client.Nagram)) {
                                        HideSeen.saveReadHistory(object);
                                    }
                                    if (ConfigManager.hideOnline.isEnable() || scheduledGhost) {
                                        if (isOnlineRequest(object))
                                            ReflectHelper.setBooleanField(object, Obfuscate.getFieldName("TL_account$updateStatus", "offline"), true);
                                    }

                                    boolean hideVoiceRead = ConfigManager.hideReadMessageContents != null
                                            && ConfigManager.hideReadMessageContents.isEnable();
                                    if ((hideVoiceRead || forcedForChat || scheduledGhost)
                                            && HideSeen.isReadMessageContentsRequest(object)
                                            && !GhostModeExceptions.isExemptRequest(object)) {
                                        HideSeen.sendFakeReadResponse(param.args[1]);
                                        param.setResult(null);
                                        return;
                                    }

                                    if ((ConfigManager.hideSeen.isEnable() || forcedForChat || scheduledGhost)
                                            && HideSeen.isReadMessageRequest(object, forcedForChat || scheduledGhost)
                                            && !GhostModeExceptions.isExemptRequest(object)) {
                                        HideSeen.sendFakeReadResponse(param.args[1]);
                                        param.setResult(null);
                                        return;
                                    }

                                    if ((ConfigManager.hideTyping.isEnable() || forcedForChat || scheduledGhost)
                                            && HideTyping.isTypingRequest(object)
                                            && !GhostModeExceptions.isExemptRequest(object)) {
                                        param.setResult(null);
                                        return;
                                    }

                                    if ((ConfigManager.hideStoryView.isEnable() || scheduledGhost)
                                            && HideStoryRead.isReadStoriesRequest(object)) {
                                        param.setResult(null);
                                        return;
                                    }

                                    HideSeen.handleReadAfterSend(object);
                                }
                            } catch (Throwable e) {
                                Logger.e(e);
                            }
                        }
                    }));
                }
            }
        } catch (Throwable t) {
            Logger.e(t);
        }
    }

    public static boolean isOnlineRequest(Object object) {
        if (!ClientManager.isTgnetObfuscated()) {
            return object.getClass().getName().contains("TL_account$updateStatus");
        } else {
            return object.getClass().equals(ClassLoad.getClass(ClassNames.TL_ACCOUNT_UPDATE_STATUS));
        }
    }

    public static boolean isSponsoredRequest(Object object) {
        Class<?> cls = object.getClass();
        Boolean cached = sponsoredClassCache.get(cls);
        if (cached != null) return cached;

        boolean match;
        String name = cls.getName();
        if (name.contains("getSponsoredMessages")
                || name.contains("viewSponsoredMessage")
                || name.contains("getSponsoredPeers")
                || name.contains("clickSponsoredMessage")
                || name.contains("reportSponsoredMessage")) {
            match = true;
        } else if (ClientManager.isTgnetObfuscated()) {
            match = cls.equals(ClassLoad.getClass(ClassNames.TL_MESSAGES_GET_SPONSORED_MESSAGES))
                    || cls.equals(ClassLoad.getClass(ClassNames.TL_MESSAGES_VIEW_SPONSORED_MESSAGE))
                    || cls.equals(ClassLoad.getClass(ClassNames.TL_CONTACTS_GET_SPONSORED_PEERS));
        } else {
            match = false;
        }
        sponsoredClassCache.put(cls, match);
        return match;
    }

    public static boolean isScreenshotNotificationRequest(Object object) {
        Class<?> cls = object.getClass();
        Boolean cached = screenshotNotifClassCache.get(cls);
        if (cached != null) return cached;

        boolean match;
        String name = cls.getName();
        if (name.contains("sendScreenshotNotification")) {
            match = true;
        } else if (ClientManager.isTgnetObfuscated()) {
            match = cls.equals(ClassLoad.getClass(ClassNames.TL_MESSAGES_SEND_SCREENSHOT_NOTIFICATION));
        } else {
            match = false;
        }
        screenshotNotifClassCache.put(cls, match);
        return match;
    }

}
