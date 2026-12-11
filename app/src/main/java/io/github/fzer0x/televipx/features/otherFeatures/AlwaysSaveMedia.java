package io.github.fzer0x.televipx.features.otherFeatures;

import android.view.View;

import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.base.BaseMethodHook;
import io.github.fzer0x.televipx.base.MethodHookParam;
import io.github.fzer0x.televipx.hooks.HMethod;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.virtuals.ui.PhotoViewer;

public class AlwaysSaveMedia {
    public static void init() {
        try {
            if (ClassLoad.getClass(ClassNames.PHOTO_VIEWER) != null) {
                BaseMethodHook hook = new BaseMethodHook("media:PhotoViewer#setIsAboutToSwitchToIndex") {
                    @Override
                    protected void afterMethod(MethodHookParam param) {
                        final PhotoViewer photoViewer = new PhotoViewer(param.thisObject);
                        if (photoViewer.getGalleryButton()!= null) photoViewer.getGalleryButton().setVisibility(View.VISIBLE);
                    }
                };
                if (io.github.fzer0x.televipx.obfuscate.ObfuscationManager.isOfficialObfuscated()) {
                    HMethod.hookMethod(ClassLoad.getClass(ClassNames.PHOTO_VIEWER),
                            Obfuscate.getMethodName("PhotoViewer", "setIsAboutToSwitchToIndex"),
                            boolean.class, boolean.class, boolean.class, int.class, hook);
                } else {
                    HMethod.hookMethod(ClassLoad.getClass(ClassNames.PHOTO_VIEWER),
                            Obfuscate.getMethodName("PhotoViewer", "setIsAboutToSwitchToIndex"),
                            ArgsResolver.merge("setIsAboutToSwitchToIndex", new Class[]{int.class, boolean.class, boolean.class, boolean.class}, hook));
                }
            }
        } catch (Throwable t) {
            Logger.e(t);
        }
    }
}