package io.github.fzer0x.televipx.virtuals.messenger.browser;

import android.content.Context;

import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class Browser {

    public static void openUrl(Context context, String url){
        ReflectHelper.callStaticMethod(
                ClassLoad.getClass(ClassNames.BROWSER),
                Obfuscate.getMethodName("Browser", "openUrl"), context, url
        );
    }

}
