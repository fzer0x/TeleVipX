package io.github.fzer0x.televipx.virtuals.messenger;

import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.virtuals.SQLite.SQLiteDatabase;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class MessagesStorage {

    Object messagesStorage;

    public MessagesStorage(Object obj) {
        messagesStorage = obj;
    }

    public SQLiteDatabase getDatabase() {
        try {
            return new SQLiteDatabase(ReflectHelper.callMethod(messagesStorage, Obfuscate.getMethodName("MessagesStorage", "getDatabase")));
        } catch (Throwable ignored) {
            return new SQLiteDatabase(ReflectHelper.getObjectField(messagesStorage, Obfuscate.getFieldName("MessagesStorage", "database")));
        }
    }

    public DispatchQueue getStorageQueue() {
        try {
            return new DispatchQueue(ReflectHelper.callMethod(messagesStorage, Obfuscate.getMethodName("MessagesStorage", "getStorageQueue")));
        } catch (Throwable ignored) {
            return new DispatchQueue(ReflectHelper.getObjectField(messagesStorage, Obfuscate.getFieldName("MessagesStorage", "storageQueue")));
        }
    }

    public int getLastPtsValue() {
        return (int) ReflectHelper.callMethod(messagesStorage, Obfuscate.getMethodName("MessagesStorage", "getLastPtsValue"));
    }

    public static MessagesStorage getInstance(int num) {
        return new MessagesStorage(ReflectHelper.callStaticMethod(ClassLoad.getClass(ClassNames.MESSAGES_STORAGE), Obfuscate.getMethodName("MessagesStorage", "getInstance"), num));
    }

    public static MessagesStorage getMessagesStorage() {
        return getInstance(UserConfig.getSelectedAccount());
    }

}
