package io.github.fzer0x.televipx.virtuals.messenger;

import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.virtuals.tgnet.TLRPC;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class MessageObject {

    private final Object messageObject;

    public MessageObject(Object obj){
        this.messageObject = obj;
    }

    public TLRPC.Message getMessageOwner(){
        return new TLRPC.Message(ReflectHelper.getObjectField(messageObject, Obfuscate.getFieldName("MessageObject","messageOwner")));
    }

    public long getDialogId() {
        return (long) ReflectHelper.callMethod(messageObject, Obfuscate.getMethodName("MessageObject", "getDialogId"));
    }

    public boolean isVoice() {
        return (boolean) ReflectHelper.callMethod(messageObject, Obfuscate.getMethodName("MessageObject", "isVoice"));
    }

    public static long getDialogId(TLRPC.Message message) {
        Class<?> cls = ClassLoad.getClass(ClassNames.MESSAGE_OBJECT);
        String mapped = Obfuscate.getMethodName("MessageObject", "getDialogIdMsg");
        if (!mapped.equals("getDialogIdMsg")) {
            return (long) ReflectHelper.callStaticMethod(cls, mapped, message.get_Message());
        }
        return (long) ReflectHelper.callStaticMethod(cls, Obfuscate.getMethodName("MessageObject", "getDialogId"), message.get_Message());
    }

    public Object getMessageObject(){
        return messageObject;
    }

}
