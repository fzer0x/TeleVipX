package io.github.fzer0x.televipx.virtuals.ActionBar;

import android.text.TextPaint;

import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class Theme {

    public static TextPaint getTextPaint()
    {
        return (TextPaint) ReflectHelper.getStaticObjectField(ClassLoad.getClass(ClassNames.THEME), Obfuscate.getFieldName("Theme", "chat_timePaint"));
    }

    public static boolean isLight(){
        return !((boolean)ReflectHelper.callStaticMethod(ClassLoad.getClass(ClassNames.THEME), Obfuscate.getMethodName("Theme", "isCurrentThemeDark")));
    }
}
