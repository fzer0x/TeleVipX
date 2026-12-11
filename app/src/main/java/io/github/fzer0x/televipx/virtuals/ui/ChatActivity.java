package io.github.fzer0x.televipx.virtuals.ui;

import android.view.View;

import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.virtuals.ActionBar.ActionBarMenuItem;
import io.github.fzer0x.televipx.virtuals.messenger.MessageObject;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class ChatActivity {

    final Object chatActivity;

    public ChatActivity(Object obj){
        chatActivity = obj;
    }

    public MessageObject getSelectedObject(){
        return new MessageObject(ReflectHelper.getObjectField(chatActivity, Obfuscate.getFieldName("ChatActivity","selectedObject")));
    }

    public ActionBarMenuItem getHeaderItem(){
        return new ActionBarMenuItem(ReflectHelper.getObjectField(chatActivity, Obfuscate.getFieldName("ChatActivity", "headerItem")));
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
        try {
            Object res = ReflectHelper.callMethod(chatActivity, Obfuscate.getMethodName("ChatActivity", "getDialogId"));
            if (res instanceof Long) return (Long) res;
        } catch (Throwable ignored) {}
        try {
            return ReflectHelper.getLongField(chatActivity, Obfuscate.getFieldName("ChatActivity", "dialog_id"));
        } catch (Throwable ignored) {}
        try {
            Object user = ReflectHelper.getObjectField(chatActivity, Obfuscate.getFieldName("ChatActivity", "currentUser"));
            if (user != null) {
                return ReflectHelper.getLongField(user, "id");
            }
        } catch (Throwable ignored) {}
        try {
            Object chat = ReflectHelper.getObjectField(chatActivity, Obfuscate.getFieldName("ChatActivity", "currentChat"));
            if (chat != null) {
                return -Math.abs(ReflectHelper.getLongField(chat, "id"));
            }
        } catch (Throwable ignored) {}
        return 0L;
    }

}
