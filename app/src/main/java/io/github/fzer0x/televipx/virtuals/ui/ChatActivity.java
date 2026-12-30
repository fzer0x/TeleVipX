package io.github.fzer0x.televipx.virtuals.ui;

import android.os.Bundle;
import android.view.View;

import java.lang.reflect.Field;

import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.virtuals.ActionBar.ActionBarMenuItem;
import io.github.fzer0x.televipx.virtuals.messenger.MessageObject;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class ChatActivity {

    private static final long ENCRYPTED_DIALOG_FLAG = 0x4000000000000000L;

    final Object chatActivity;

    public ChatActivity(Object obj){
        chatActivity = obj;
    }

    public MessageObject getSelectedObject(){
        return new MessageObject(ReflectHelper.getObjectField(chatActivity, Obfuscate.getFieldName("ChatActivity","selectedObject")));
    }

    public ActionBarMenuItem getHeaderItem(){
        Object item = ReflectHelper.getObjectField(chatActivity, Obfuscate.getFieldName("ChatActivity", "headerItem"));
        if (item != null) {
            Class<?> abMenuItemCls = io.github.fzer0x.televipx.Class.ClassLoad.getClass(
                    "org.telegram.ui.ActionBar.ActionBarMenuItem",
                    io.github.fzer0x.televipx.utils.Utils.classLoader,
                    false
            );
            if (abMenuItemCls != null && !abMenuItemCls.isInstance(item)) {
                return new ActionBarMenuItem(null);
            }
        }
        return new ActionBarMenuItem(item);
    }
    public View getPinnedMessageView(){
        return (View) ReflectHelper.getObjectField(chatActivity, Obfuscate.getFieldName("ChatActivity", "pinnedMessageView"));
    }

    public void scrollToMessageId(int id, int fromMessageId, boolean select, int loadIndex, boolean forceScroll, int forcePinnedMessageId){
        ReflectHelper.callMethod(chatActivity, Obfuscate.getMethodName("ChatActivity", "scrollToMessageId"), id, fromMessageId, select, loadIndex, forceScroll, forcePinnedMessageId);
    }

    public BaseFragment getBaseFragment() {
        return new BaseFragment(chatActivity);
    }

    public long getDialogId() {
        if (chatActivity == null) return 0L;
        try {
            Object res = ReflectHelper.callMethod(chatActivity, Obfuscate.getMethodName("ChatActivity", "getDialogId"));
            if (res instanceof Long && (Long) res != 0L) return (Long) res;
        } catch (Throwable ignored) {}
        try {
            long id = ReflectHelper.getLongField(chatActivity, Obfuscate.getFieldName("ChatActivity", "dialog_id"));
            if (id != 0L) return id;
        } catch (Throwable ignored) {}
        try {
            Object user = ReflectHelper.getObjectField(chatActivity, Obfuscate.getFieldName("ChatActivity", "currentUser"));
            if (user != null) {
                long id = ReflectHelper.getLongField(user, "id");
                if (id != 0L) return id;
            }
        } catch (Throwable ignored) {}
        try {
            Object chat = ReflectHelper.getObjectField(chatActivity, Obfuscate.getFieldName("ChatActivity", "currentChat"));
            if (chat != null) {
                long id = ReflectHelper.getLongField(chat, "id");
                if (id != 0L) return -Math.abs(id);
            }
        } catch (Throwable ignored) {}

        // Obfuscation-safe fallback 1: BaseFragment Bundle arguments ("user_id", "chat_id", "enc_id", "dialog_id")
        long fromArgs = getDialogIdFromArguments();
        if (fromArgs != 0L) return fromArgs;

        // Obfuscation-safe fallback 2: Runtime type scan for TLRPC$User / TLRPC$Chat / TLRPC$EncryptedChat fields
        long fromPeerFields = getDialogIdFromPeerFields();
        if (fromPeerFields != 0L) return fromPeerFields;

        return 0L;
    }

    private long getDialogIdFromArguments() {
        try {
            Object res = ReflectHelper.callMethod(chatActivity, "getArguments");
            if (res instanceof Bundle) {
                long id = extractDialogIdFromBundle((Bundle) res);
                if (id != 0L) return id;
            }
        } catch (Throwable ignored) {}

        // Scan superclass hierarchy first (BaseFragment declares `protected Bundle arguments`)
        Class<?> cur = chatActivity.getClass().getSuperclass();
        long id = scanClassHierarchyForBundleDialogId(cur);
        if (id != 0L) return id;

        // Also check ChatActivity's own declared Bundle fields if needed
        return scanDeclaredBundles(chatActivity.getClass());
    }

    private long scanClassHierarchyForBundleDialogId(Class<?> startClass) {
        Class<?> cur = startClass;
        while (cur != null && cur != Object.class) {
            long id = scanDeclaredBundles(cur);
            if (id != 0L) return id;
            cur = cur.getSuperclass();
        }
        return 0L;
    }

    private long scanDeclaredBundles(Class<?> clazz) {
        if (clazz == null) return 0L;
        try {
            for (Field f : clazz.getDeclaredFields()) {
                if (Bundle.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    Object val = f.get(chatActivity);
                    if (val instanceof Bundle) {
                        long id = extractDialogIdFromBundle((Bundle) val);
                        if (id != 0L) return id;
                    }
                }
            }
        } catch (Throwable ignored) {}
        return 0L;
    }

    public static long extractDialogIdFromBundle(Bundle bundle) {
        if (bundle == null) return 0L;
        long dialogId = readBundleLong(bundle, "dialog_id");
        if (dialogId != 0L) return dialogId;

        long userId = readBundleLong(bundle, "user_id");
        if (userId != 0L) return userId;

        long chatId = readBundleLong(bundle, "chat_id");
        if (chatId != 0L) return -Math.abs(chatId);

        long encId = readBundleLong(bundle, "enc_id");
        if (encId != 0L) return ENCRYPTED_DIALOG_FLAG | (encId & 0x00000000ffffffffL);

        return 0L;
    }

    private static long readBundleLong(Bundle bundle, String key) {
        if (bundle == null || !bundle.containsKey(key)) return 0L;
        Object val = bundle.get(key);
        if (val instanceof Number) {
            return ((Number) val).longValue();
        }
        return 0L;
    }

    private long getDialogIdFromPeerFields() {
        try {
            for (Field f : chatActivity.getClass().getDeclaredFields()) {
                String typeName = f.getType().getName();
                if ("org.telegram.tgnet.TLRPC$User".equals(typeName)) {
                    f.setAccessible(true);
                    Object user = f.get(chatActivity);
                    if (user != null) {
                        long id = ReflectHelper.getLongField(user, "id");
                        if (id != 0L) return id;
                    }
                } else if ("org.telegram.tgnet.TLRPC$Chat".equals(typeName)) {
                    f.setAccessible(true);
                    Object chat = f.get(chatActivity);
                    if (chat != null) {
                        long id = ReflectHelper.getLongField(chat, "id");
                        if (id != 0L) return -Math.abs(id);
                    }
                } else if ("org.telegram.tgnet.TLRPC$EncryptedChat".equals(typeName)) {
                    f.setAccessible(true);
                    Object encChat = f.get(chatActivity);
                    if (encChat != null) {
                        long id = ReflectHelper.getIntField(encChat, "id");
                        if (id != 0L) return ENCRYPTED_DIALOG_FLAG | (id & 0x00000000ffffffffL);
                    }
                }
            }
        } catch (Throwable ignored) {}
        return 0L;
    }

}
