package io.github.fzer0x.televipx.virtuals.ui;

import android.view.ViewGroup;

import java.lang.reflect.Field;

import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.virtuals.messenger.UserConfig;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class BaseFragment {

    Object baseFragment;

    public BaseFragment(Object obj){
        baseFragment = obj;
    }

    public UserConfig getUserConfig(){
        return new UserConfig(ReflectHelper.callMethod(baseFragment, Obfuscate.getMethodName("BaseFragment", "getUserConfig")));
    }

    public android.os.Bundle getArguments() {
        if (baseFragment == null) return null;
        try {
            Object args = ReflectHelper.callMethod(baseFragment, "getArguments");
            if (args instanceof android.os.Bundle) return (android.os.Bundle) args;
        } catch (Throwable ignored) {}
        try {
            Class<?> cur = baseFragment.getClass();
            while (cur != null && cur != Object.class) {
                for (Field f : cur.getDeclaredFields()) {
                    if (f.getType() == android.os.Bundle.class) {
                        f.setAccessible(true);
                        Object val = f.get(baseFragment);
                        if (val instanceof android.os.Bundle) return (android.os.Bundle) val;
                    }
                }
                cur = cur.getSuperclass();
            }
        } catch (Throwable ignored) {}
        return null;
    }

    public ViewGroup getActionBar() {
        if (baseFragment == null) return null;
        try {
            Object bar = ReflectHelper.callMethod(baseFragment, Obfuscate.getMethodName("BaseFragment", "getActionBar"));
            if (bar instanceof ViewGroup) {
                return (ViewGroup) bar;
            }
        } catch (Throwable ignored) {}
        try {
            Class<?> actionBarCls = ReflectHelper.findClassIfExists(
                    Obfuscate.getClassName("org.telegram.ui.ActionBar.ActionBar"),
                    baseFragment.getClass().getClassLoader()
            );
            if (actionBarCls != null) {
                // Check BaseFragment superclass first so we get the primary ActionBar, not a secondary ActionBar in ChatActivity
                Class<?> baseFragCls = ReflectHelper.findClassIfExists(
                        Obfuscate.getClassName("org.telegram.ui.ActionBar.BaseFragment"),
                        baseFragment.getClass().getClassLoader()
                );
                if (baseFragCls != null) {
                    ViewGroup primary = findActionBarField(baseFragCls, actionBarCls);
                    if (primary != null) return primary;
                }
                Class<?> cur = baseFragment.getClass().getSuperclass();
                while (cur != null && cur != Object.class) {
                    ViewGroup bar = findActionBarField(cur, actionBarCls);
                    if (bar != null) return bar;
                    cur = cur.getSuperclass();
                }
                ViewGroup own = findActionBarField(baseFragment.getClass(), actionBarCls);
                if (own != null) return own;
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private ViewGroup findActionBarField(Class<?> ownerClass, Class<?> actionBarCls) {
        try {
            for (Field f : ownerClass.getDeclaredFields()) {
                if (actionBarCls.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    Object val = f.get(baseFragment);
                    if (val instanceof ViewGroup) {
                        return (ViewGroup) val;
                    }
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }

}
