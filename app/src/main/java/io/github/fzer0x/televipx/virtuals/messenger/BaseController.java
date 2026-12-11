package io.github.fzer0x.televipx.virtuals.messenger;

import io.github.fzer0x.televipx.obfuscate.Obfuscate;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class BaseController {

    Object baseController;

    public BaseController(Object obj){baseController = obj;}

    public UserConfig getUserConfig(){
        return new UserConfig(ReflectHelper.callMethod(baseController, Obfuscate.getMethodName("BaseController", "getUserConfig")));
    }

}
