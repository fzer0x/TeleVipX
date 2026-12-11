package io.github.fzer0x.televipx.virtuals.ui.Cells;

import android.content.Context;
import android.view.View;

import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class HeaderCell {

    public Object headerCell;

    public HeaderCell(Context context){
        headerCell = ReflectHelper.newInstance(ClassLoad.getClass(ClassNames.HEADER_CELL), context);
    }

    public HeaderCell(Object obj){
       headerCell = obj;
    }

    public View getView(){
        return (View) headerCell;
    }

    public void setText(CharSequence text){
        ReflectHelper.callMethod(headerCell, Obfuscate.getMethodName("HeaderCell","setText"), text);
    }

}
