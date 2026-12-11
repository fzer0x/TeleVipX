package io.github.fzer0x.televipx.virtuals.ui.Components;

import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.utils.Utils;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class UItem {

    Object uItem;

    public UItem(Object uItem){
        this.uItem = uItem;
    }

    public int getID(){
        return ReflectHelper.getIntField(uItem, Obfuscate.getFieldName("UItem", "id"));
    }

    public String getText(){
        return Utils.getFieldAsString(ReflectHelper.getObjectField(uItem, Obfuscate.getFieldName("UItem", "text")));
    }

    public String getSubtext(){
        return Utils.getFieldAsString(ReflectHelper.getObjectField(uItem, Obfuscate.getFieldName("UItem", "subtext")));
    }

    public Object getUItem(){
        return uItem;
    }
}
