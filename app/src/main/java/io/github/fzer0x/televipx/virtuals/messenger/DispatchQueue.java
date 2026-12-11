package io.github.fzer0x.televipx.virtuals.messenger;

import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class DispatchQueue {

    Object dispatchQueue;

    public DispatchQueue(Object obj){
        dispatchQueue = obj;
    }

    public void postRunnable(Runnable runnable) {
        ReflectHelper.callMethod(dispatchQueue, Obfuscate.getMethodName("DispatchQueue", "postRunnable"), runnable);
    }

}
