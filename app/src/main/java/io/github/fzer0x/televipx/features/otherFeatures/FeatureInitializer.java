package io.github.fzer0x.televipx.features.otherFeatures;

import java.lang.reflect.Field;

import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.base.BaseMethodHook;
import io.github.fzer0x.televipx.base.MethodHookParam;
import io.github.fzer0x.televipx.hooks.HMethod;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.utils.Utils;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class FeatureInitializer {

    public static void init() {

        try {
            Class<?> menuClickBase = ClassLoad.getClass(ClassNames.ACTION_BAR_MENU_ON_ITEM_CLICK, Utils.classLoader, false);
            if (FeatureStateManager.isChatEnabled()) {
                String cachedChat = FeatureStateManager.getChatClass();
                if (isValidMenuClickListener(cachedChat, menuClickBase)) {
                    ChatHook.init(cachedChat);
                } else {
                    FeatureStateManager.clearChat();
                }
            }
            if (FeatureStateManager.isProfileEnabled()) {
                String cachedProfile = FeatureStateManager.getProfileClass();
                if (isValidMenuClickListener(cachedProfile, menuClickBase)) {
                    ProfileHook.init(cachedProfile);
                } else {
                    FeatureStateManager.clearProfile();
                }
            }

            // Always hook ActionBar#setActionBarMenuOnItemClick so any newly discovered or updated
            // ChatActivity/ProfileActivity listener class is hooked immediately (even if a stale
            // class name was previously cached in FeatureStateManager).
            Class<?> actionBarClass = ReflectHelper.findClassIfExists(
                    Obfuscate.getClassName("org.telegram.ui.ActionBar.ActionBar"),
                    Utils.classLoader
            );

            HMethod.hookMethod(
                    actionBarClass,
                    Obfuscate.getMethodName("ActionBar", "setActionBarMenuOnItemClick"), ClassLoad.getClass(ClassNames.ACTION_BAR_MENU_ON_ITEM_CLICK),
                    new BaseMethodHook("init:ActionBar#setActionBarMenuOnItemClick") {
                        @Override
                        protected void beforeMethod(MethodHookParam param) {

                            Object clazz = param.args[0];

                            if (clazz == null) return;

                            String name = clazz.getClass().getName();
                            Class<?> chatCls = ClassLoad.getClass(ClassNames.CHAT_ACTIVITY, Utils.classLoader, false);
                            Class<?> profileCls = ClassLoad.getClass(ClassNames.PROFILE_ACTIVITY, Utils.classLoader, false);
                            Object outer = findOuterFragment(clazz, chatCls, profileCls);

                            boolean isChat = name.contains("ChatActivity") || (chatCls != null && chatCls.isInstance(outer));
                            boolean isProfile = name.contains("ProfileActivity") || (profileCls != null && profileCls.isInstance(outer));

                            if (isChat) {
                                if (!name.equals(FeatureStateManager.getChatClass())) {
                                    FeatureStateManager.saveChat(name);
                                }
                                ChatHook.init(name);
                            }

                            if (isProfile) {
                                if (!name.equals(FeatureStateManager.getProfileClass())) {
                                    FeatureStateManager.saveProfile(name);
                                }
                                ProfileHook.init(name);
                            }
                        }
                    });

        } catch (Throwable t) {
            Logger.e(t);
        }
    }

    private static boolean isValidMenuClickListener(String className, Class<?> menuClickBase) {
        if (className == null || className.isEmpty()) return false;
        Class<?> cls = ReflectHelper.findClassIfExists(className, Utils.classLoader);
        if (cls == null) return false;
        if (menuClickBase != null && !menuClickBase.isAssignableFrom(cls)) {
            return false;
        }
        String onItemClick = Obfuscate.getMethodName("ActionBar$ActionBarMenuOnItemClick", "onItemClick");
        return ReflectHelper.findMethodExactIfExists(cls, onItemClick, int.class) != null;
    }

    private static Object findOuterFragment(Object clickListener, Class<?> chatCls, Class<?> profileCls) {
        try {
            Object outer = ReflectHelper.getObjectField(clickListener, Obfuscate.getFieldName("ChatActivity", "this$0"));
            if (outer != null) return outer;
        } catch (Throwable ignored) {}
        try {
            for (Field f : clickListener.getClass().getDeclaredFields()) {
                Class<?> ft = f.getType();
                if ((chatCls != null && chatCls.isAssignableFrom(ft))
                        || (profileCls != null && profileCls.isAssignableFrom(ft))) {
                    f.setAccessible(true);
                    Object val = f.get(clickListener);
                    if (val != null) return val;
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }
}