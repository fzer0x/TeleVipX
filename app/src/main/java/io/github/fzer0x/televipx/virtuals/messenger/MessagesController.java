package io.github.fzer0x.televipx.virtuals.messenger;

import android.content.SharedPreferences;
import android.util.SparseArray;

import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.virtuals.androidx.LongSparseArray;
import io.github.fzer0x.televipx.virtuals.tgnet.TLRPC;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class MessagesController {
    final Object messagesController;

    public MessagesController(Object instance)
    {
        this.messagesController = instance;
    }

    public void processNewDifferenceParams(int seq, int pts, int date, int pts_count) {
        try {
            ReflectHelper.callMethod(messagesController, Obfuscate.getMethodName("MessagesController", "processNewDifferenceParams"), seq, pts, date, pts_count);
        } catch (Throwable ignored) {
            ReflectHelper.callMethod(messagesController, Obfuscate.getMethodName("MessagesController", "processNewDifferenceParams"), pts, date, pts_count);
        }
    }

    public void processNewDifferenceParams(int pts, int date, int pts_count) {
        //Nagram / R8-inlined seq=-1
        ReflectHelper.callMethod(messagesController, Obfuscate.getMethodName("MessagesController", "processNewDifferenceParams"), pts, date, pts_count);
    }

    public void removePromoDialog() {
        try {
            ReflectHelper.callMethod(messagesController, Obfuscate.getMethodName("MessagesController", "removePromoDialog"));
        } catch (Throwable ignored) {}
    }

    public static Object getInputChannel(TLRPC.InputPeer peer) {
        try {
            return ReflectHelper.callStaticMethod(ClassLoad.getClass(ClassNames.MESSAGES_CONTROLLER), Obfuscate.getMethodName("MessagesController", "getInputChannel"), peer.getInputPeer());
        } catch (Throwable ignored) {
            return getInputChannel(peer.getChannel_id());
        }
    }

    @SuppressWarnings("unchecked")
    public SparseArray<Object> getDialogMessagesByIds() {
        Object val = ReflectHelper.getObjectField(messagesController, Obfuscate.getFieldName("MessagesController", "dialogMessagesByIds"));
        return val instanceof SparseArray ? (SparseArray<Object>) val : null;
    }

    public LongSparseArray getDialogMessage() {
        Object val = ReflectHelper.getObjectField(messagesController, Obfuscate.getFieldName("MessagesController", "dialogMessage"));
        return val != null ? new LongSparseArray(val) : null;
    }

    public static SharedPreferences getGlobalMainSettings() {
        return (SharedPreferences) ReflectHelper.callStaticMethod(ClassLoad.getClass(ClassNames.MESSAGES_CONTROLLER), Obfuscate.getMethodName("MessagesController", "getGlobalMainSettings"));
    }

    public static Object getInputChannel(long id) {
        return ReflectHelper.callStaticMethod(ClassLoad.getClass(ClassNames.MESSAGES_CONTROLLER), Obfuscate.getMethodName("MessagesController", "getInputChannel"), id);
    }

    public TLRPC.InputPeer getInputPeer(long dialogId) {
        try {
            Object raw = ReflectHelper.callMethod(messagesController, Obfuscate.getMethodName("MessagesController", "getInputPeer"), dialogId);
            return raw != null ? new TLRPC.InputPeer(raw) : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * Best-effort lookup of a human-readable chat/user title for UI dialogs (e.g. Per-Chat Privacy Manager).
     * Falls back to {@code null} if obfuscated or not cached in memory.
     */
    public String getDialogDisplayName(long dialogId) {
        if (dialogId == 0L || messagesController == null) return null;
        try {
            if (dialogId > 0L) {
                Object user = ReflectHelper.callMethod(messagesController, Obfuscate.getMethodName("MessagesController", "getUser"), dialogId);
                if (user != null) {
                    Object first = safeField(user, "first_name");
                    Object last = safeField(user, "last_name");
                    Object username = safeField(user, "username");
                    StringBuilder sb = new StringBuilder();
                    if (first instanceof String && !((String) first).isEmpty()) sb.append(first);
                    if (last instanceof String && !((String) last).isEmpty()) {
                        if (sb.length() > 0) sb.append(' ');
                        sb.append(last);
                    }
                    if (sb.length() == 0 && username instanceof String && !((String) username).isEmpty()) {
                        sb.append('@').append(username);
                    }
                    if (sb.length() > 0) return sb.toString();
                }
            } else {
                Object chat = ReflectHelper.callMethod(messagesController, Obfuscate.getMethodName("MessagesController", "getChat"), -dialogId);
                if (chat != null) {
                    Object title = safeField(chat, "title");
                    if (title instanceof String && !((String) title).isEmpty()) {
                        return (String) title;
                    }
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static Object safeField(Object obj, String name) {
        try {
            return ReflectHelper.getObjectField(obj, name);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public MessagesStorage getMessagesStorage() {
        return new MessagesStorage(ReflectHelper.callMethod(messagesController, Obfuscate.getMethodName("MessagesController", "getMessagesStorage")));
    }

    public static MessagesController getInstance(int num){
        return new MessagesController(ReflectHelper.callStaticMethod(ClassLoad.getClass(ClassNames.MESSAGES_CONTROLLER), Obfuscate.getMethodName("MessagesController", "getInstance"), num));
    }

    public static MessagesController getMessagesController() {
        return getInstance(UserConfig.getSelectedAccount());
    }

}
