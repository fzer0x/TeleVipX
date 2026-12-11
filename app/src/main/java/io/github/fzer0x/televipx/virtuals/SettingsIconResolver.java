package io.github.fzer0x.televipx.virtuals;


import android.content.Context;

import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.application.ApplicationLoaderHook;
import io.github.fzer0x.televipx.utils.Utils;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class SettingsIconResolver {

    private static Integer cachedIcon = null;

    public static int getDrawableId(String name) {
        Class<?> drawableClass = ClassLoad.getClass(ClassNames.DRAWABLE, Utils.classLoader, false);
        if (drawableClass != null) {
            try {
                int id = ReflectHelper.getStaticIntField(drawableClass, name);
                if (id != 0) return id;
            } catch (Throwable ignored) {}
        }
        try {
            Context ctx = ApplicationLoaderHook.getApplicationContext();
            if (ctx != null) {
                return ctx.getResources().getIdentifier(name, "drawable", ctx.getPackageName());
            }
        } catch (Throwable ignored) {}
        return 0;
    }

    public static int getIconSettings() {
        if (cachedIcon != null) return cachedIcon;

        String[] names = {
                "msg_settings",
                "msg_settings_old",
                "msg_settings_ny",
                "msg_settings_14",
                "msg_settings_hw"
        };

        for (String name : names) {
            int drawableResource = getDrawableId(name);
            if (drawableResource != 0) {
                cachedIcon = drawableResource;
                return drawableResource;
            }
        }

        return 0;
    }

}
