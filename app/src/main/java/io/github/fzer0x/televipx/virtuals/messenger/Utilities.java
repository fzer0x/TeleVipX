package io.github.fzer0x.televipx.virtuals.messenger;

import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class Utilities {

    public static DispatchQueue getStageQueue(){
        return new DispatchQueue(ReflectHelper.getStaticObjectField(ClassLoad.getClass(ClassNames.UTILITIES), Obfuscate.getFieldName("Utilities", "stageQueue")));
    }
}
