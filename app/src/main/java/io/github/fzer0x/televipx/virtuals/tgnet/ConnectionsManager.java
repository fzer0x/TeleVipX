package io.github.fzer0x.televipx.virtuals.tgnet;

import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.virtuals.messenger.UserConfig;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class ConnectionsManager {
    final Object connectionsManager;

    public ConnectionsManager(Object instance)
    {
        this.connectionsManager = instance;
    }

    public void sendRequest(Object object, Object completionBlock) {
        ReflectHelper.callMethod(connectionsManager, Obfuscate.getMethodName("ConnectionsManager", "sendRequest"), object, completionBlock);
    }

    public int getCurrentTime(){
        return (int)ReflectHelper.callMethod(connectionsManager, Obfuscate.getMethodName("ConnectionsManager", "getCurrentTime"));
    }

    public static ConnectionsManager getInstance(int num){
        return new ConnectionsManager(ReflectHelper.callStaticMethod(ClassLoad.getClass(ClassNames.CONNECTIONS_MANAGER), Obfuscate.getMethodName("ConnectionsManager", "getInstance"), num));
    }

    public static ConnectionsManager getConnectionsManager() {
        return getInstance(UserConfig.getSelectedAccount());
    }

}
