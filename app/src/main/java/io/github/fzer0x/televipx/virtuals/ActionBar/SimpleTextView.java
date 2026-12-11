package io.github.fzer0x.televipx.virtuals.ActionBar;

import android.text.Layout;
import android.view.View;

import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class SimpleTextView {

    Object simpleTextView;

    public SimpleTextView(Object textview){
        simpleTextView = textview;
    }

    public CharSequence getText(){
        return (CharSequence) ReflectHelper.callMethod(simpleTextView, Obfuscate.getMethodName("SimpleTextView", "getText"));
    }

    public void setText(CharSequence text){
        ReflectHelper.callMethod(simpleTextView, Obfuscate.getMethodName("SimpleTextView", "setText"), text);
    }

    public void setText(CharSequence text, boolean force){
        String mapped = Obfuscate.getMethodName("SimpleTextView", "setText2");
        if (!mapped.equals("setText2")) {
            ReflectHelper.callMethod(simpleTextView, mapped, text, force);
        } else {
            ReflectHelper.callMethod(simpleTextView, Obfuscate.getMethodName("SimpleTextView", "setText"), text, force);
        }
    }

    public void setAlignment(Layout.Alignment alignment){
        ReflectHelper.callMethod(simpleTextView, Obfuscate.getMethodName("SimpleTextView", "setAlignment"), alignment);
    }

    public void setMaxLines(int value){
        ReflectHelper.callMethod(simpleTextView, Obfuscate.getMethodName("SimpleTextView", "setMaxLines"), value);
    }

    public View getSimpleTextView(){
        return (View) simpleTextView;
    }

}
