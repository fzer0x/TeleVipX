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

    public SparseArray<Object> getDialogMessagesByIds() {
        return (SparseArray<Object>) ReflectHelper.getObjectField(messagesController, Obfuscate.getFieldName("MessagesController", "dialogMessagesByIds"));
    }

    public LongSparseArray getDialogMessage() {
        return  new LongSparseArray(ReflectHelper.getObjectField(messagesController, Obfuscate.getFieldName("MessagesController", "dialogMessage")));
    }

    public static SharedPreferences getGlobalMainSettings() {
        return (SharedPreferences) ReflectHelper.callStaticMethod(ClassLoad.getClass(ClassNames.MESSAGES_CONTROLLER), Obfuscate.getMethodName("MessagesController", "getGlobalMainSettings"));
    }

    public static Object getInputChannel(long id) {
        return ReflectHelper.callStaticMethod(ClassLoad.getClass(ClassNames.MESSAGES_CONTROLLER), Obfuscate.getMethodName("MessagesController", "getInputChannel"), id);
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
