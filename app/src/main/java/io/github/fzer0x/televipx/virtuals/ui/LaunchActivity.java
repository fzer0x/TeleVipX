package io.github.fzer0x.televipx.virtuals.ui;

import android.app.Activity;
import android.widget.FrameLayout;

import io.github.fzer0x.televipx.obfuscate.Obfuscate;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class LaunchActivity {

    Object launchActivity;
    public FrameLayout frameLayout;

    public LaunchActivity(Object obj){
       launchActivity = obj;
       try {
           frameLayout = (FrameLayout) ReflectHelper.getObjectField(obj, Obfuscate.getFieldName("LaunchActivity","frameLayout"));
       } catch (Throwable ignored) {}
       if (frameLayout == null && obj instanceof Activity) {
           frameLayout = ((Activity) obj).findViewById(android.R.id.content);
       }
    }

}
