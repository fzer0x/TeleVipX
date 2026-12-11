package io.github.fzer0x.televipx.virtuals.ui.Cells;

import android.content.Context;
import android.view.View;
import android.widget.TextView;

import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class TextCheckCell {

    public Object textCell;

    public TextCheckCell(Context context){
        textCell = ReflectHelper.newInstance(ClassLoad.getClass(ClassNames.TEXT_CHECK_CELL), context);
    }

    public TextCheckCell(Object obj){
        textCell = obj;
    }

    public void setTextAndValueAndCheck(CharSequence text, String value, boolean checked, boolean multiline, boolean divider){
        String method = Obfuscate.getMethodName("TextCheckCell","setTextAndValueAndCheck");
        try {
            ReflectHelper.callMethod(textCell, method, text, value, checked, multiline, divider);
        } catch (Throwable ignored) {
            ReflectHelper.callMethod(textCell, method, text != null ? text.toString() : null, value, checked, multiline, divider);
        }
    }

    public void setTextAndCheck(CharSequence text, boolean checked, boolean divider){
        ReflectHelper.callMethod(textCell, Obfuscate.getMethodName("TextCheckCell","setTextAndCheck"), text, checked,  divider);
    }

    public void setChecked(boolean checked){
        ReflectHelper.callMethod(textCell, Obfuscate.getMethodName("TextCheckCell","setChecked"), checked);
    }

    public boolean isChecked(){
        try {
            return (boolean) ReflectHelper.callMethod(textCell, Obfuscate.getMethodName("TextCheckCell","isChecked"));
        } catch (Throwable ignored) {
            Object sw = ReflectHelper.getObjectField(textCell, "e");
            if (sw == null) return false;
            try {
                return ReflectHelper.getBooleanField(sw, "h");
            } catch (Throwable ignored2) {
                return (boolean) ReflectHelper.callMethod(sw, "isChecked");
            }
        }
    }

    public TextView getTextView(){
        return (TextView) ReflectHelper.getObjectField(textCell, Obfuscate.getFieldName("TextCheckCell","textView"));
    }

    public View getView(){
        return (View) textCell;
    }

}
