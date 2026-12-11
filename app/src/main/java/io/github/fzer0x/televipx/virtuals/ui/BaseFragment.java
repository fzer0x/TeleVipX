package io.github.fzer0x.televipx.virtuals.ui;

import android.view.ViewGroup;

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

    public ViewGroup getActionBar() {
        try {
            Object bar = ReflectHelper.callMethod(baseFragment, Obfuscate.getMethodName("BaseFragment", "getActionBar"));
            if (bar instanceof ViewGroup) {
                return (ViewGroup) bar;
            }
        } catch (Throwable ignored) {}
        return null;
    }

}
