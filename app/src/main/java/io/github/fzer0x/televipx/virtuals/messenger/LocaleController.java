package io.github.fzer0x.televipx.virtuals.messenger;

import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;

import java.util.Locale;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class LocaleController {

    Object localeController;

    public LocaleController(){
        localeController = ReflectHelper.callStaticMethod(ClassLoad.getClass(ClassNames.LOCALE_CONTROLLER), Obfuscate.getMethodName("LocaleController", "getInstance"));
    }

    public Locale getCurrentLocale() {
        return (Locale) ReflectHelper.getObjectField(localeController, Obfuscate.getFieldName("LocaleController", "currentLocale"));
    }

    public static boolean isRTL() {
        return (boolean) ReflectHelper.getStaticBooleanField(ClassLoad.getClass(ClassNames.LOCALE_CONTROLLER), Obfuscate.getFieldName("LocaleController", "isRTL"));
    }

}
