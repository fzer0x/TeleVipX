package io.github.fzer0x.televipx.virtuals.messenger;

import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class NotificationCenter {


    private static int messagesDeleted = -1;
    private static int tlSchemeParseException = -1;


    public static int getMessagesDeleted() {
        if (messagesDeleted == -1) {
            messagesDeleted = ReflectHelper.getStaticIntField(ClassLoad.getClass(ClassNames.NOTIFICATION_CENTER), Obfuscate.getFieldName("NotificationCenter", "messagesDeleted"));
        }
        return messagesDeleted;
    }

    public static int getTlSchemeParseException() {
        if (tlSchemeParseException == -1) {
            tlSchemeParseException = ReflectHelper.getStaticIntField(ClassLoad.getClass(ClassNames.NOTIFICATION_CENTER), Obfuscate.getFieldName("NotificationCenter", "tlSchemeParseException"));
        }
        return tlSchemeParseException;
    }
}
