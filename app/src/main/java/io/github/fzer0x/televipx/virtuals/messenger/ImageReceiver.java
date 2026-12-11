package io.github.fzer0x.televipx.virtuals.messenger;

import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class ImageReceiver {

    public Object imageReceiver;

    public ImageReceiver(Object imageReceiver){
        this.imageReceiver = imageReceiver;
    }

    public ImageLocation getImageLocation() {
        return new ImageLocation(ReflectHelper.callMethod(imageReceiver, Obfuscate.getMethodName("ImageReceiver", "getImageLocation")));
    }

}
