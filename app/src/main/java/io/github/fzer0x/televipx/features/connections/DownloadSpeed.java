package io.github.fzer0x.televipx.features.connections;

import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Configs.ConfigManager;
import io.github.fzer0x.televipx.base.BaseMethodHook;
import io.github.fzer0x.televipx.base.MethodHookParam;
import io.github.fzer0x.televipx.features.FeatureModule;
import io.github.fzer0x.televipx.hooks.HMethod;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.virtuals.messenger.FileLoadOperation;
import io.github.fzer0x.televipx.xposed.XposedRuntime;

public class DownloadSpeed implements FeatureModule {

    public static final String OWNER = "DownloadSpeed";
    public static final DownloadSpeed INSTANCE = new DownloadSpeed();
    public static volatile boolean isEnable = false;

    public static void syncState() {
        INSTANCE.syncState(ConfigManager.downloadSpeed != null && ConfigManager.downloadSpeed.isEnable());
    }

    @Override
    public String getOwnerKey() {
        return OWNER;
    }

    @Override
    public boolean isEnabled() {
        return isEnable;
    }

    @Override
    public void enable() {
        init();
    }

    @Override
    public void disable() {
        if (isEnable) {
            XposedRuntime.unhookByOwner(OWNER);
            isEnable = false;
        }
    }

    public static void init(){
        try {
            if (!isEnable) {
                isEnable = true;

                if (ClassLoad.getClass(ClassNames.FILE_LOAD_OPERATION) != null) {
                    HMethod.hookMethod(ClassLoad.getClass(ClassNames.FILE_LOAD_OPERATION), Obfuscate.getMethodName("FileLoadOperation", "updateParams"), new BaseMethodHook("conn:FileLoadOperation#updateParams") {
                        @Override
                        protected void afterMethod(MethodHookParam param) {
                            if (ConfigManager.downloadSpeed.isEnable()) {
                                FileLoadOperation fileLoadOperation = new FileLoadOperation(param.thisObject);

                                int preset = io.github.fzer0x.televipx.Configs.ConfigPreferences.getInt(io.github.fzer0x.televipx.language.Keys.DownloadSpeedMode);
                                int downloadChunkSizeBig;
                                int maxDownloadRequests;
                                switch (preset) {
                                    case 1: // Fast (balanced)
                                        downloadChunkSizeBig = 1024 * 512;
                                        maxDownloadRequests = 8;
                                        break;
                                    case 2: // Ultra (capped at 512KB x 12 to avoid Telegram FLOOD_WAIT / account flags)
                                        downloadChunkSizeBig = 1024 * 512;
                                        maxDownloadRequests = 12;
                                        break;
                                    case 0: // Normal Boost (default)
                                    default:
                                        downloadChunkSizeBig = 1024 * 256;
                                        maxDownloadRequests = 6;
                                        break;
                                }

                                long defaultMaxFileSize = 1024L * 1024L * 2000L;

                                int maxCdnParts = (int) (defaultMaxFileSize / downloadChunkSizeBig);

                                fileLoadOperation.setDownloadChunkSizeBig(downloadChunkSizeBig);
                                fileLoadOperation.setMaxDownloadRequests(maxDownloadRequests);
                                fileLoadOperation.setMaxDownloadRequestsBig(maxDownloadRequests);
                                fileLoadOperation.setMaxCdnParts(maxCdnParts);
                                param.setResult(null);
                            }

                        }
                    });
                }
            }
        } catch (Throwable t){
            Logger.e(t);
        }
    }

}
