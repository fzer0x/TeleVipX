package io.github.fzer0x.televipx.virtuals.ActionBar;

import android.widget.PopupWindow;

import java.lang.reflect.Field;

import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class ActionBarMenuItem {

    Object actionBarMenuItem;

    public ActionBarMenuItem(Object obj){
        actionBarMenuItem = obj;
    }

    public Object lazilyAddSubItem(int id, int resId, String name){
        return ReflectHelper.callMethod(actionBarMenuItem, Obfuscate.getMethodName("ActionBarMenuItem", "lazilyAddSubItem"), id, resId, name);
    }

    public Object addSubItem(int id, int resId, String name){
        return ReflectHelper.callMethod(actionBarMenuItem, Obfuscate.getMethodName("ActionBarMenuItem", "addSubItem"), id, resId, name);
    }

    public void closeSubMenuSafe() {
        if (actionBarMenuItem == null) return;
        try {
            Class<?> cur = actionBarMenuItem.getClass();
            while (cur != null && cur != Object.class) {
                for (Field f : cur.getDeclaredFields()) {
                    if (PopupWindow.class.isAssignableFrom(f.getType())) {
                        f.setAccessible(true);
                        Object val = f.get(actionBarMenuItem);
                        if (val instanceof PopupWindow) {
                            PopupWindow pw = (PopupWindow) val;
                            if (pw.isShowing()) {
                                pw.dismiss();
                            }
                            return;
                        }
                    }
                }
                cur = cur.getSuperclass();
            }
        } catch (Throwable ignored) {}
    }

    public Object getActionBarMenuItem(){
        return actionBarMenuItem;
    }
}
