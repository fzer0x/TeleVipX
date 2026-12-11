package io.github.fzer0x.televipx;

import static io.github.fzer0x.televipx.obfuscate.ArgsResolver.resolverRegistry;

import io.github.fzer0x.televipx.Configs.ConfigManager;
import io.github.fzer0x.televipx.application.AndroidUtilities;
import io.github.fzer0x.televipx.language.Translator;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.settings.SettingsManager;
import io.github.fzer0x.televipx.settings.controller.SettingsController;
import io.github.fzer0x.televipx.virtuals.TeleVip.Bridge.Bridge;

public class TeleVip {
    
    public static void startHook() {
        try {
            resolverRegistry.loadParameter();
            Translator.init();
            AndroidUtilities.init();

            SettingsController settingsController = new SettingsController();

            Bridge.init(settingsController);
            ConfigManager.loadAndRead();
            SettingsManager.init(settingsController);

        } catch (Throwable e){
            Logger.e(e);
        }

    }

}
