package io.github.fzer0x.televipx.virtuals.Adapters;

import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;

import java.util.ArrayList;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class DrawerLayoutAdapter {

    private final Object drawerLayout;

    public DrawerLayoutAdapter(Object obj){
        drawerLayout = obj;
    }

    public ArrayList<?> getItems(){
        return (ArrayList<?>) ReflectHelper.getObjectField(drawerLayout, Obfuscate.getFieldName("DrawerLayoutAdapter", "items"));
    }

}
