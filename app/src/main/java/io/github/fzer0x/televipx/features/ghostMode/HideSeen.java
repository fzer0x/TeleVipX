package io.github.fzer0x.televipx.features.ghostMode;

import io.github.fzer0x.televipx.Callback.IntCallback;
import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Clients.ClientManager;
import io.github.fzer0x.televipx.Configs.ConfigManager;
import io.github.fzer0x.televipx.application.AndroidUtilities;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.virtuals.SQLite.SQLiteCursor;
import io.github.fzer0x.televipx.virtuals.messenger.MessagesController;
import io.github.fzer0x.televipx.virtuals.messenger.MessagesStorage;
import io.github.fzer0x.televipx.virtuals.messenger.Utilities;
import io.github.fzer0x.televipx.virtuals.tgnet.ConnectionsManager;
import io.github.fzer0x.televipx.virtuals.tgnet.RequestDelegate;
import io.github.fzer0x.televipx.virtuals.tgnet.TLRPC;

import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class HideSeen {

    private static final long INTERNAL_REQUEST_TTL_MS = 30_000L;
    private static final IdentityHashMap<Object, Long> internalReadRequests = new IdentityHashMap<>();

    public static void registerInternalReadRequest(Object req) {
        if (req == null) return;
        long now = System.currentTimeMillis();
        synchronized (internalReadRequests) {
            pruneExpiredInternalRequestsLocked(now);
            internalReadRequests.put(req, now + INTERNAL_REQUEST_TTL_MS);
        }
    }

    public static boolean consumeInternalReadRequest(Object req) {
        if (req == null) return false;
        long now = System.currentTimeMillis();
        synchronized (internalReadRequests) {
            Long expiry = internalReadRequests.remove(req);
            pruneExpiredInternalRequestsLocked(now);
            return expiry != null && expiry >= now;
        }
    }

    private static void pruneExpiredInternalRequestsLocked(long now) {
        if (internalReadRequests.isEmpty()) return;
        Iterator<Map.Entry<Object, Long>> it = internalReadRequests.entrySet().iterator();
        while (it.hasNext()) {
            if (it.next().getValue() < now) {
                it.remove();
            }
        }
    }


    public static Object TLChannels_readHistory;
    public static Object TLMessages_readHistory;

    public static void sendFakeReadResponse(Object onCompleteOrig) {
        try {
            TLRPC.TL_messages_affectedMessages fakeRes = new TLRPC.TL_messages_affectedMessages();
            fakeRes.setPts(-1);
            fakeRes.setPtsCount(0);
            RequestDelegate onComplete = new RequestDelegate(onCompleteOrig);
            Utilities.getStageQueue().postRunnable(() -> {
                try {
                    if (onComplete.requestDelegate != null) {
                        onComplete.run(fakeRes.getTL_messages_affectedMessages(), null);
                    }
                } catch (Throwable e) {
                    Logger.e(e);
                }
            });
        } catch (Throwable e) {
            Logger.e(e);
        }
    }

    public static boolean isTLMessagesReadHistoryRequest(Object object) {
        if (!ClientManager.isTgnetObfuscated()) {
            return object.getClass().getName().contains("TL_messages_readHistory");
        } else {
            return object.getClass().getName().equals(Obfuscate.getClassName(ClassNames.TL_MESSAGES_READ_HISTORY));
        }
    }

    public static boolean isTLChannelsReadHistoryRequest(Object object) {
        if (!ClientManager.isTgnetObfuscated()) {
            return object.getClass().getName().contains("TL_channels_readHistory");
        } else {
            return object.getClass().getName().equals(Obfuscate.getClassName(ClassNames.TL_CHANNELS_READ_HISTORY));
        }
    }

    public static boolean isReadMessageContentsRequest(Object object) {
        if (object == null) return false;
        if (!ClientManager.isTgnetObfuscated()) {
            String className = object.getClass().getName();
            return className.contains("TL_messages_readMessageContents")
                    || className.contains("TL_channels_readMessageContents");
        } else {
            Class<?> objectClass = object.getClass();
            return objectClass.equals(ClassLoad.getClass(
                    Obfuscate.getClassName(ClassNames.TL_MESSAGES_READ_MESSAGE_CONTENTS)))
                    || objectClass.equals(ClassLoad.getClass(
                    Obfuscate.getClassName(ClassNames.TL_CHANNELS_READ_MESSAGE_CONTENTS)));
        }
    }

    public static boolean isReadMessageRequest(Object object) {
        return isReadMessageRequest(object, false);
    }

    public static boolean isReadMessageRequest(Object object, boolean forceAll) {
        boolean privateHide = forceAll || (ConfigManager.hideSeenPrivateChat != null && ConfigManager.hideSeenPrivateChat.isEnable());
        boolean channelHide = forceAll || (ConfigManager.hideSeenChannel != null && ConfigManager.hideSeenChannel.isEnable());

        boolean readHistory;
        boolean readDiscussion;
        boolean encryptedHistory;
        boolean readMessageContents;
        boolean channelReadMessageContents;
        boolean channelReadHistory;

        if (!ClientManager.isTgnetObfuscated()) {
            String className = object.getClass().getName();

            readHistory = className.contains("TL_messages_readHistory");
            readDiscussion = className.contains("TL_messages_readDiscussion");
            encryptedHistory = className.contains("TL_messages_readEncryptedHistory");
            readMessageContents = className.contains("TL_messages_readMessageContents");
            channelReadMessageContents = className.contains("TL_channels_readMessageContents");
            channelReadHistory = className.contains("TL_channels_readHistory");
        } else {
            Class<?> objectClass = object.getClass();

            readHistory = objectClass.equals(ClassLoad.getClass(
                    Obfuscate.getClassName(ClassNames.TL_MESSAGES_READ_HISTORY)));

            readDiscussion = objectClass.equals(ClassLoad.getClass(
                    Obfuscate.getClassName(ClassNames.TL_MESSAGES_READ_DISCUSSION)));

            encryptedHistory = objectClass.equals(ClassLoad.getClass(
                    Obfuscate.getClassName(ClassNames.TL_MESSAGES_READ_ENCRYPTED_HISTORY)));

            readMessageContents = objectClass.equals(ClassLoad.getClass(
                    Obfuscate.getClassName(ClassNames.TL_MESSAGES_READ_MESSAGE_CONTENTS)));

            channelReadMessageContents = objectClass.equals(ClassLoad.getClass(
                    Obfuscate.getClassName(ClassNames.TL_CHANNELS_READ_MESSAGE_CONTENTS)));

            channelReadHistory = objectClass.equals(ClassLoad.getClass(
                    Obfuscate.getClassName(ClassNames.TL_CHANNELS_READ_HISTORY)));
        }

        if (!(readHistory || readDiscussion ||
                (privateHide && encryptedHistory) ||
                (privateHide && readMessageContents) ||
                (channelHide && channelReadMessageContents) ||
                (channelHide && channelReadHistory))) {
            return false;
        }

        if (privateHide && channelHide) {
            return true;
        }

        if (readHistory || readDiscussion) {
            String objectName;
            if (!ClientManager.isTgnetObfuscated()){
                objectName = object.getClass().getSimpleName();
            } else {
                if (readHistory)
                    objectName = "TLRPC$TL_messages_readHistory";
                else
                    objectName = "TLRPC$TL_messages_readDiscussion";
            }
            TLRPC.InputPeer inputPeer = new TLRPC.InputPeer(
                    ReflectHelper.getObjectField(object, Obfuscate.getFieldName(objectName,"peer")));

            boolean isChannelOrGroup =
                    inputPeer.getChannel_id() > 0 ||
                            inputPeer.getChat_id() > 0;

            if (privateHide && !channelHide) {
                return !isChannelOrGroup;
            }

            if (channelHide && !privateHide) {
                return isChannelOrGroup;
            }

            return false;
        }

        return true;
    }

    public static void saveReadHistory(Object object) {
        if (HideSeen.TLChannels_readHistory == null && HideSeen.isTLChannelsReadHistoryRequest(object)) {
            HideSeen.TLChannels_readHistory = object;
        } else if (HideSeen.TLMessages_readHistory == null && HideSeen.isTLMessagesReadHistoryRequest(object)) {
            HideSeen.TLMessages_readHistory = object;
        }
    }

    public static void handleReadAfterSend(Object object) {
        try {
            if (ConfigManager.hideSeen.isEnable() && ConfigManager.markReadAfterSend.isEnable()) {
                TLRPC.InputPeer peer = extractPeerFromSendObject(object);

                if (peer != null && peer.getInputPeer() != null) {
                    Long dialogId = getDialogId(peer);
                    MessagesStorage messagesStorage = MessagesStorage.getMessagesStorage();
                    getDialogMaxMessageId(messagesStorage, dialogId, (param -> markReadOnServer(param, peer)));
                }
            }
        } catch (Throwable e) {
            Logger.e(e);
        }
    }

    /**
     * Explicitly marks a single dialog as read on Telegram's server, bypassing Ghost Mode
     * via {@link #registerInternalReadRequest(Object)} without disabling Ghost Mode globally.
     */
    public static void markDialogReadNow(long dialogId, Runnable onSuccess, Runnable onFailure) {
        if (dialogId == 0L) {
            if (onFailure != null) AndroidUtilities.runOnUIThread(onFailure);
            return;
        }
        try {
            TLRPC.InputPeer peer = MessagesController.getMessagesController().getInputPeer(dialogId);
            if (peer == null || peer.getInputPeer() == null) {
                if (onFailure != null) AndroidUtilities.runOnUIThread(onFailure);
                return;
            }
            MessagesStorage messagesStorage = MessagesStorage.getMessagesStorage();
            getDialogMaxMessageId(messagesStorage, dialogId, maxId -> {
                if (maxId > 0) {
                    markReadOnServer(maxId, peer);
                    if (onSuccess != null) onSuccess.run();
                } else {
                    if (onFailure != null) onFailure.run();
                }
            });
        } catch (Throwable e) {
            Logger.e(e);
            if (onFailure != null) AndroidUtilities.runOnUIThread(onFailure);
        }
    }

    public static void getDialogMaxMessageId(MessagesStorage messagesStorage, long dialog_id, IntCallback callback) {
        messagesStorage.getStorageQueue().postRunnable(() -> {
            SQLiteCursor cursor = null;
            int[] max = new int[1];
            try {
                cursor = messagesStorage.getDatabase().queryFinalized("SELECT MAX(mid) FROM messages_v2 WHERE uid = " + dialog_id, new Object[]{});
                if (cursor.next()) {
                    max[0] = cursor.intValue(0);
                }
            } catch (Throwable e) {
                Logger.e(e);
            } finally {
                if (cursor != null) {
                    cursor.dispose();
                }
            }
            AndroidUtilities.runOnUIThread(() -> callback.run(max[0]));
        });
    }

    public static void markReadOnServer(int messageId, TLRPC.InputPeer peer) {
        try {
            Object req;
            boolean inputPeerChannel;

            if (ClientManager.isTgnetObfuscated()){
                inputPeerChannel = peer.getInputPeer().getClass().getName().equals(Obfuscate.getClassName(ClassNames.TL_INPUT_PEER_CHANNEL));
            } else {
                inputPeerChannel = peer.getInputPeer().getClass().getName().contains("TL_inputPeerChannel");
            }

            if (inputPeerChannel) {
                TLRPC.TL_channels_readHistory request;
                if (!ClientManager.is(ClientManager.Client.Nagram)) {
                    request = new TLRPC.TL_channels_readHistory();
                    request.setChannel(MessagesController.getInputChannel(peer));
                } else {
                    request = new TLRPC.TL_channels_readHistory(TLChannels_readHistory);
                    request.setChannel(MessagesController.getInputChannel(getDialogId(peer)));
                }
                request.setMax_id(messageId);
                req = request.getTL_channels_readHistory();
            } else {
                TLRPC.TL_messages_readHistory request;
                if (!ClientManager.is(ClientManager.Client.Nagram)) {
                    request = new TLRPC.TL_messages_readHistory();
                } else {
                    request = new TLRPC.TL_messages_readHistory(TLMessages_readHistory);
                }
                request.setPeer(peer);
                request.setMax_id(messageId);
                req = request.getTL_messages_readHistory();
            }

            registerInternalReadRequest(req);
            try {
                ConnectionsManager.getConnectionsManager().sendRequest(req, RequestDelegate.run((response, error) -> {
                    if (error == null) {
                        if (ClassLoad.getClass(ClassNames.TL_MESSAGES_AFFECTED).isInstance(response)) {
                            TLRPC.TL_messages_affectedMessages res = new TLRPC.TL_messages_affectedMessages(response);
                            if (!ClientManager.is(ClientManager.Client.Nagram)) {
                                MessagesController.getMessagesController().processNewDifferenceParams(-1, res.getPts(), -1, res.getPtsCount());
                            } else {
                                MessagesController.getMessagesController().processNewDifferenceParams(res.getPts(), -1, res.getPtsCount());
                            }
                        }

                    }
                }));
            } catch (Throwable sendError) {
                // Only remove on synchronous send failure; async dispatch consumes it in GhostMode
                synchronized (internalReadRequests) {
                    internalReadRequests.remove(req);
                }
                throw sendError;
            }
        } catch (Throwable e) {
            Logger.e(e);
        }
    }

    private static TLRPC.InputPeer extractPeerFromSendObject(Object object) {
        if (!ClientManager.isTgnetObfuscated()) {
        String className = object.getClass().getName();
        if (className.contains("TL_messages_sendMessage") ||
                className.contains("TL_messages_sendMedia") ||
                className.contains("TL_messages_sendReaction") ||
                className.contains("TL_messages_sendPaidReaction") ||
                className.contains("TL_messages_sendMultiMedia"))
            return new TLRPC.InputPeer(getPeer(object));
        } else {
            Class<?> objectClass = object.getClass();
            if (objectClass.equals(ClassLoad.getClass(Obfuscate.getClassName(ClassNames.TL_MESSAGES_SEND_MESSAGE))) ||
                    objectClass.equals(ClassLoad.getClass(Obfuscate.getClassName(ClassNames.TL_MESSAGES_SEND_MEDIA))) ||
                    objectClass.equals(ClassLoad.getClass(Obfuscate.getClassName(ClassNames.TL_MESSAGES_SEND_REACTION))) ||
                    objectClass.equals(ClassLoad.getClass(Obfuscate.getClassName(ClassNames.TL_MESSAGES_SEND_PAID_REACTION))) ||
                    objectClass.equals(ClassLoad.getClass(Obfuscate.getClassName(ClassNames.TL_MESSAGES_SEND_MULTI_MEDIA))))
                return new TLRPC.InputPeer(getPeer(object));
        }
        return null;
    }

    private static Object getPeer(Object msg) {
        Class<?> objectClass = msg.getClass();
        String msgName = null;
        if (ClientManager.isTgnetObfuscated()) {
            if (objectClass.equals(ClassLoad.getClass(Obfuscate.getClassName(ClassNames.TL_MESSAGES_SEND_MESSAGE))))
                msgName = "TLRPC$TL_messages_sendMessage";
            if (objectClass.equals(ClassLoad.getClass(Obfuscate.getClassName(ClassNames.TL_MESSAGES_SEND_MEDIA))))
                msgName = "TLRPC$TL_messages_sendMedia";
            if (objectClass.equals(ClassLoad.getClass(Obfuscate.getClassName(ClassNames.TL_MESSAGES_SEND_REACTION))))
                msgName = "TLRPC$TL_messages_sendReaction";
            if (objectClass.equals(ClassLoad.getClass(Obfuscate.getClassName(ClassNames.TL_MESSAGES_SEND_PAID_REACTION))))
                msgName = "TLRPC$TL_messages_sendPaidReaction";
            if (objectClass.equals(ClassLoad.getClass(Obfuscate.getClassName(ClassNames.TL_MESSAGES_SEND_MULTI_MEDIA))))
                msgName = "TLRPC$TL_messages_sendMultiMedia";
            return ReflectHelper.getObjectField(msg, Obfuscate.getFieldName(msgName, "peer"));
        } else {
            return ReflectHelper.getObjectField(msg, "peer");
        }
    }

    public static Long getDialogId(TLRPC.InputPeer peer) {
        long dialogId;
        if (peer.getChat_id() != 0) {
            dialogId = -peer.getChat_id();
        } else if (peer.getChannel_id() != 0) {
            dialogId = -peer.getChannel_id();
        } else {
            dialogId = peer.getUser_id();
        }

        return dialogId;
    }

}
