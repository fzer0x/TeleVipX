package io.github.fzer0x.televipx.application;

import android.content.Context;

import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class ApplicationLoaderHook {

    private static Context applicationContext;

    public static Context getApplicationContext() {
        if (applicationContext == null) {
            applicationContext = (Context) ReflectHelper.getStaticObjectField(
                    ClassLoad.getClass(ClassNames.APPLICATION_LOADER),
                    Obfuscate.getFieldName("ApplicationLoader", "applicationContext")
            );
        }
        return applicationContext;
    }
}