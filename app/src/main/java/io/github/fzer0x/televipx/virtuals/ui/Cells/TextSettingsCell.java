package io.github.fzer0x.televipx.virtuals.ui.Cells;

import android.content.Context;
import android.view.View;
import android.widget.TextView;

import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class TextSettingsCell {

    public Object textSettingsCell;

    public TextSettingsCell(Context context){
        textSettingsCell = ReflectHelper.newInstance(ClassLoad.getClass(ClassNames.TEXT_SETTINGS_CELL), context);
    }

    public TextSettingsCell(Object obj){
        textSettingsCell = obj;
    }

    public View getView(){
        return (View) textSettingsCell;
    }

    public void setText(CharSequence text, boolean divider){
        ReflectHelper.callMethod(textSettingsCell, Obfuscate.getMethodName("TextSettingsCell","setText"), text, divider);
    }

    public void setTextAndValue(CharSequence text, String value, boolean animated, boolean divider){
        ReflectHelper.callMethod(textSettingsCell, Obfuscate.getMethodName("TextSettingsCell","setTextAndValue"), text, value, animated, divider);
    }

    public TextView getTextView(){
        return (TextView) ReflectHelper.getObjectField(textSettingsCell,Obfuscate.getFieldName("TextSettingsCell","textView"));
    }

}
