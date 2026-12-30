package io.github.fzer0x.televipx.features.messages;

import android.util.SparseArray;

import io.github.libxposed.api.XposedInterface;
import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Clients.ClientManager;
import io.github.fzer0x.televipx.Configs.ConfigManager;
import io.github.fzer0x.televipx.base.BaseMethodHook;
import io.github.fzer0x.televipx.base.MethodHookParam;
import io.github.fzer0x.televipx.features.FeatureModule;
import io.github.fzer0x.televipx.features.privacy.PerChatPrivacyManager;
import io.github.fzer0x.televipx.hooks.HMethod;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.messages.MessageStorage;
import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.virtuals.androidx.LongSparseArray;
import io.github.fzer0x.televipx.virtuals.messenger.MessageObject;
import io.github.fzer0x.televipx.virtuals.messenger.MessagesController;
import io.github.fzer0x.televipx.virtuals.messenger.MessagesStorage;
import io.github.fzer0x.televipx.virtuals.messenger.NotificationCenter;
import io.github.fzer0x.televipx.virtuals.tgnet.TLRPC;
import io.github.fzer0x.televipx.xposed.XposedRuntime;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ShowDeletedMessages implements FeatureModule {

    public static final String OWNER = "ShowDeletedMessages";
    public static final ShowDeletedMessages INSTANCE = new ShowDeletedMessages();
    public static final int FLAG_DELETED = 1 << 31;

    private static final long SELF_DELETE_TTL_MS = 10_000L;
    private static final int MAX_DELETED_TIMESTAMPS = 2_000;
    private static final ConcurrentHashMap<MessageKey, Long> selfDeletedMsgKeys = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<MessageKey, Long> deletedTimestamps = new ConcurrentHashMap<>();

    public static final class MessageKey {
        public final long channelScope;
        public final int msgId;

        public MessageKey(long channelScope, int msgId) {
            this.channelScope = channelScope != 0L ? Math.abs(channelScope) : 0L;
            this.msgId = msgId;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof MessageKey)) return false;
            MessageKey that = (MessageKey) o;
            return channelScope == that.channelScope && msgId == that.msgId;
        }

        @Override
        public int hashCode() {
            return 31 * Long.hashCode(channelScope) + msgId;
        }
    }

    public static volatile boolean isEnable = false;

    public static void syncState() {
        INSTANCE.syncState(isFeatureActive());
        MessageTimeModifier.syncState();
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
            selfDeletedMsgKeys.clear();
        }
    }

    private static boolean isGlobalFeatureActive() {
        return ConfigManager.showDeletedMessages != null && ConfigManager.showDeletedMessages.isEnable();
    }

    private static boolean isFeatureActive() {
        return isGlobalFeatureActive() || PerChatPrivacyManager.hasAnyForcedAntiDelete();
    }

    private static boolean isAntiDeleteActiveForDialog(long dialogId) {
        if (dialogId == 0L) return isGlobalFeatureActive();
        return PerChatPrivacyManager.isAntiDeleteEffective(
                PerChatPrivacyManager.getCurrentAccountIdSafe(),
                dialogId,
                isGlobalFeatureActive()
        );
    }

    public static void recordSelfDeletedIds(long channelScope, Object maybeList) {
        if (!(maybeList instanceof Collection<?>)) return;
        long now = System.currentTimeMillis();
        pruneExpiredSelfDeletes(now);
        long expiry = now + SELF_DELETE_TTL_MS;
        for (Object item : (Collection<?>) maybeList) {
            if (item instanceof Integer) {
                selfDeletedMsgKeys.put(new MessageKey(channelScope, (Integer) item), expiry);
            }
        }
    }

    public static boolean isSelfDeletedBatch(long channelScope, Object maybeList) {
        if (!(maybeList instanceof Collection<?>)) return false;
        Collection<?> col = (Collection<?>) maybeList;
        if (col.isEmpty() || selfDeletedMsgKeys.isEmpty()) return false;
        long now = System.currentTimeMillis();
        for (Object item : col) {
            if (item instanceof Integer) {
                Long expiry = selfDeletedMsgKeys.get(new MessageKey(channelScope, (Integer) item));
                if (expiry != null && expiry >= now) {
                    return true;
                }
            }
        }
        return false;
    }

    public static void recordDeletedTimestamp(long channelScope, int msgId) {
        if (msgId <= 0) return;
        if (deletedTimestamps.size() >= MAX_DELETED_TIMESTAMPS) {
            deletedTimestamps.clear();
        }
        deletedTimestamps.put(new MessageKey(channelScope, msgId), System.currentTimeMillis());
    }

    public static long getDeletedTimestamp(long dialogId, int msgId) {
        if (msgId <= 0) return 0L;
        if (dialogId < 0L) {
            Long ts = deletedTimestamps.get(new MessageKey(-dialogId, msgId));
            if (ts != null) return ts;
        }
        Long ts = deletedTimestamps.get(new MessageKey(0L, msgId));
        return ts != null ? ts : 0L;
    }

    public static String formatDeletedTime(long timestampMs) {
        if (timestampMs <= 0L) return null;
        return new java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).format(new java.util.Date(timestampMs));
    }

    public static void clearSelfDeletedIds() {
        selfDeletedMsgKeys.clear();
    }

    private static void pruneExpiredSelfDeletes(long now) {
        if (selfDeletedMsgKeys.isEmpty()) return;
        Iterator<Map.Entry<MessageKey, Long>> it = selfDeletedMsgKeys.entrySet().iterator();
        while (it.hasNext()) {
            if (it.next().getValue() < now) {
                it.remove();
            }
        }
    }

    public static void markMessagesDeletedForController(MessagesStorage messagesStorage, long dialogId, ArrayList<Integer> delMsg) {
        MessageStorage.markMessagesDeleted(messagesStorage, dialogId, delMsg);
    }

    private static void processDeletedMessage(MessagesController messagesController, Object item, boolean updateDeleteChannelMessages, boolean updateDeleteMessages) {

        if (updateDeleteChannelMessages) {
            TLRPC.TL_updateDeleteChannelMessages channelMessages = new TLRPC.TL_updateDeleteChannelMessages(item);
            long chId = channelMessages.getChannelID();
            for (int delId : channelMessages.getMessages()) {
                recordDeletedTimestamp(chId, delId);
            }

            LongSparseArray dialogMessage = messagesController.getDialogMessage();

            ArrayList<Object> dialogMessages = dialogMessage.get(-chId);
            if (dialogMessages != null) {
                for (final Object msgObj : dialogMessages) {
                    TLRPC.Message owner = new MessageObject(msgObj).getMessageOwner();
                    if (channelMessages.getMessages().contains(owner.getId())) {
                        owner.setFlags(owner.getFlags() | FLAG_DELETED);
                    }
                }
            }

            markMessagesDeletedForController(messagesController.getMessagesStorage(), -chId, channelMessages.getMessages());
        }

        if (updateDeleteMessages) {
            ArrayList<Integer> messages = new TLRPC.TL_updateDeleteMessages(item).getMessages();
            SparseArray<Object> dialogMessages = messagesController.getDialogMessagesByIds();
            for (int id : messages) {
                recordDeletedTimestamp(0L, id);
                Object msgObj = dialogMessages.get(id);
                if (msgObj == null) {
                    continue;
                }
                TLRPC.Message owner = new MessageObject(msgObj).getMessageOwner();
                owner.setFlags(owner.getFlags() | FLAG_DELETED);
            }
            markMessagesDeletedForController(messagesController.getMessagesStorage(), 0, messages);
        }
    }

    public static void initProcessUpdateArray() {
        try {
            HMethod.hookMethod(
                    ClassLoad.getClass(ClassNames.MESSAGES_CONTROLLER),
                    Obfuscate.getMethodName("MessagesController", "processUpdateArray"),
                    ArgsResolver.merge("processUpdateArray", new Class[]{ArrayList.class, ArrayList.class, ArrayList.class, boolean.class, int.class},
                            new BaseMethodHook(XposedInterface.PRIORITY_DEFAULT, XposedInterface.ExceptionMode.PROTECTIVE, "deleted:MessagesController#processUpdateArray") {
                                @Override
                                @SuppressWarnings("unchecked")
                                protected void beforeMethod(MethodHookParam param) {
                                    if (!isFeatureActive()) return;
                                    try {
                                        ArrayList<Object> updates = (ArrayList<Object>) param.args[0];
                                        if (updates == null || updates.isEmpty()) {
                                            return;
                                        }
                                        MessagesController messagesController = new MessagesController(param.thisObject);

                                        ArrayList<Object> result = new ArrayList<>();

                                        for (Object update : updates) {
                                            if (update == null) continue;
                                            String name = update.getClass().getName();

                                            boolean updateDeleteChannelMessages;
                                            boolean updateDeleteMessages;

                                            if (!ClientManager.isTgnetObfuscated()) {
                                                updateDeleteChannelMessages = name.contains("TL_updateDeleteChannelMessages");
                                                updateDeleteMessages = name.contains("TL_updateDeleteMessages");
                                            } else {
                                                updateDeleteChannelMessages = update.getClass().equals(ClassLoad.getClass(ClassNames.TL_UPDATE_DELETE_CHANNEL_MESSAGES));
                                                updateDeleteMessages = update.getClass().equals(ClassLoad.getClass(ClassNames.TL_UPDATE_DELETE_MESSAGES));
                                            }

                                            if (updateDeleteChannelMessages) {
                                                TLRPC.TL_updateDeleteChannelMessages chDel = new TLRPC.TL_updateDeleteChannelMessages(update);
                                                long chDialogId = -Math.abs(chDel.getChannelID());
                                                if (isAntiDeleteActiveForDialog(chDialogId)) {
                                                    processDeletedMessage(messagesController, update, true, false);
                                                    continue;
                                                }
                                            } else if (updateDeleteMessages) {
                                                if (isGlobalFeatureActive()) {
                                                    processDeletedMessage(messagesController, update, false, true);
                                                    continue;
                                                }
                                            }

                                            result.add(update);
                                        }

                                        param.args[0] = result;

                                    } catch (Throwable e) {
                                        Logger.e(e);
                                    }
                                }
                            }));
        } catch (Throwable e) {
            Logger.e(e);
        }
    }

    public static void init() {
        try {
            if (!isEnable) {
                isEnable = true;

                HMethod.hookMethod(
                        ClassLoad.getClass(ClassNames.MESSAGES_STORAGE),
                        Obfuscate.getMethodName("MessagesStorage", "markMessagesAsDeleted"),
                        ArgsResolver.merge("markMessagesAsDeleted", new Class[]{long.class, java.util.ArrayList.class, boolean.class, boolean.class, int.class, int.class},
                                new BaseMethodHook(XposedInterface.PRIORITY_DEFAULT, XposedInterface.ExceptionMode.PROTECTIVE, "deleted:MessagesStorage#markMessagesAsDeleted") {
                                    @Override
                                    protected void beforeMethod(MethodHookParam param) {
                                        if (!isFeatureActive()) return;
                                        long channelScope = (param.args.length > 0 && param.args[0] instanceof Long)
                                                ? (Long) param.args[0]
                                                : 0L;
                                        long dialogId = channelScope != 0L ? -Math.abs(channelScope) : 0L;
                                        if (isAntiDeleteActiveForDialog(dialogId) && !isSelfDeletedBatch(channelScope, param.args[1])) {
                                            param.setResult(null);
                                        }
                                    }
                                }
                        ));

                HMethod.hookMethod(
                        ClassLoad.getClass(ClassNames.NOTIFICATIONS_CONTROLLER),
                        Obfuscate.getMethodName("NotificationsController", "removeDeletedMessagesFromNotifications"),
                        ArgsResolver.merge("removeDeletedMessagesFromNotifications", new Class[]{ClassLoad.getClass(ClassNames.LONG_SPARES_ARRAY), boolean.class},
                                new BaseMethodHook(XposedInterface.PRIORITY_DEFAULT, XposedInterface.ExceptionMode.PROTECTIVE, "deleted:NotificationsController#removeDeletedMessagesFromNotifications") {
                                    @Override
                                    protected void beforeMethod(MethodHookParam param) {
                                        if (isFeatureActive()) {
                                            param.setResult(null);
                                        }
                                    }
                                }));

                Class<?> mcClass = ClassLoad.getClass(ClassNames.MESSAGES_CONTROLLER);
                String delMsgMethod = Obfuscate.getMethodName("MessagesController", "deleteMessages");
                Class<?> encChatClass = ClassLoad.getClass(ClassNames.TLRPC_ENCRYPTED_CHAT);
                Class<?> tlMethodClass = ClassLoad.getClass(ClassNames.TL_METHOD, io.github.fzer0x.televipx.utils.Utils.classLoader, false);
                Class<?> reqParamClass = ClassLoad.getClass(ClassNames.TL_OBJECT);
                if (mcClass != null && tlMethodClass != null && io.github.fzer0x.televipx.xposed.ReflectHelper.findMethodExactIfExists(
                        mcClass, delMsgMethod,
                        java.util.ArrayList.class, java.util.ArrayList.class, encChatClass,
                        long.class, boolean.class, int.class, boolean.class, long.class,
                        tlMethodClass, int.class, boolean.class, int.class) != null) {
                    reqParamClass = tlMethodClass;
                }
                HMethod.hookMethod(
                        mcClass,
                        delMsgMethod,
                        ArgsResolver.merge("deleteMessages", new Class[]{java.util.ArrayList.class,
                                        java.util.ArrayList.class,
                                        encChatClass,
                                        long.class,
                                        boolean.class,
                                        int.class,
                                        boolean.class,
                                        long.class,
                                        reqParamClass,
                                        int.class,
                                        boolean.class,
                                        int.class},
                                new BaseMethodHook(XposedInterface.PRIORITY_DEFAULT, XposedInterface.ExceptionMode.PROTECTIVE, "deleted:MessagesController#deleteMessages") {
                                    @Override
                                    protected void beforeMethod(MethodHookParam param) {
                                        if (isFeatureActive()) {
                                            long channelScope = (param.args.length > 3 && param.args[3] instanceof Long)
                                                    ? (Long) param.args[3]
                                                    : 0L;
                                            recordSelfDeletedIds(channelScope, param.args[0]);
                                        }
                                    }
                                }
                        ));

                HMethod.hookMethod(
                        ClassLoad.getClass(ClassNames.NOTIFICATION_CENTER),
                        Obfuscate.getMethodName("NotificationCenter", "postNotificationName"),
                        ArgsResolver.merge("postNotificationName", new Class[]{int.class, Object[].class},
                                new BaseMethodHook(XposedInterface.PRIORITY_DEFAULT, XposedInterface.ExceptionMode.PROTECTIVE, "deleted:NotificationCenter#postNotificationName") {
                                    @Override
                                    protected void beforeMethod(MethodHookParam param) {
                                        if (!isFeatureActive()) return;
                                        int id = (int) param.args[0];
                                        if (id == NotificationCenter.getMessagesDeleted()) {
                                            Object[] notifArgs = (param.args.length > 1 && param.args[1] instanceof Object[])
                                                    ? (Object[]) param.args[1]
                                                    : null;
                                            Object deletedIds = (notifArgs != null && notifArgs.length > 0) ? notifArgs[0] : null;
                                            long channelScope = (notifArgs != null && notifArgs.length > 1 && notifArgs[1] instanceof Long)
                                                    ? (Long) notifArgs[1]
                                                    : 0L;
                                            long dialogId = channelScope != 0L ? -Math.abs(channelScope) : 0L;
                                            if (isAntiDeleteActiveForDialog(dialogId) && !isSelfDeletedBatch(channelScope, deletedIds)) {
                                                param.setResult(null);
                                            }
                                        }
                                    }
                                }));

                ShowDeletedMessages.initProcessUpdateArray();
            }
        } catch (Throwable e) {
            Logger.e(e);
        }

        if (isFeatureActive() && !MessageTimeModifier.loaded)
            MessageTimeModifier.init();

    }

}