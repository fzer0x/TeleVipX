package io.github.fzer0x.televipx.virtuals.ui.Cells;

import android.content.Context;
import android.view.View;

import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class ShadowSectionCell {

    Object shadowSectionCell;

    public ShadowSectionCell(Context context){
        Class<?> cls = ClassLoad.getClass(ClassNames.SHADOW_SECTION_CELL, io.github.fzer0x.televipx.utils.Utils.classLoader, false);
        if (cls != null) {
            shadowSectionCell = ReflectHelper.newInstance(cls, context);
        } else {
            View divider = new View(context);
            int height = (int) (12 * context.getResources().getDisplayMetrics().density);
            divider.setMinimumHeight(height);
            shadowSectionCell = divider;
        }
    }

    public View getView(){
        return (View) shadowSectionCell;
    }


}
