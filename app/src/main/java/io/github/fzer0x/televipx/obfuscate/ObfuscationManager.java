package io.github.fzer0x.televipx.obfuscate;

import io.github.fzer0x.televipx.Clients.ClientManager;
import io.github.fzer0x.televipx.obfuscate.struct.ClientObfuscationData;
import io.github.fzer0x.televipx.utils.JsonAssetReader;
import io.github.fzer0x.televipx.utils.Utils;

import java.util.EnumMap;
import java.util.Map;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class ObfuscationManager {

    private static final Map<ClientManager.Client, ClientObfuscationData> cache =
            new EnumMap<>(ClientManager.Client.class);

    private static volatile ClientObfuscationData currentClientData;
    private static volatile boolean attemptedLoad = false;
    private static volatile boolean prewarmStarted = false;

    /**
     * Triggers R8/DexKit resolution on a background daemon thread during package load
     * so LaunchActivity#onCreate does not stall the UI thread on first launch after an update.
     */
    public static void prewarmAsync() {
        if (attemptedLoad || prewarmStarted) return;
        ClientManager.Client type = ClientManager.getCurrent();
        if (type != ClientManager.Client.Telegram
                && type != ClientManager.Client.TelegramWeb
                && type != ClientManager.Client.TelegramBeta) {
            return;
        }
        if (Utils.classLoader == null
                || ReflectHelper.findClassIfExists("org.telegram.messenger.MessagesController", Utils.classLoader) != null) {
            return;
        }
        prewarmStarted = true;
        Thread t = new Thread(ObfuscationManager::current, "TeleVip-DexKit-Warmup");
        t.setDaemon(true);
        t.setPriority(Thread.NORM_PRIORITY);
        t.start();
    }

    public static boolean isOfficialObfuscated() {
        ClientManager.Client type = ClientManager.getCurrent();
        if (type == null) return false;
        if (type != ClientManager.Client.Telegram
                && type != ClientManager.Client.TelegramWeb
                && type != ClientManager.Client.TelegramBeta) {
            return false;
        }
        return current() != null;
    }

    public static ClientObfuscationData current() {
        if (currentClientData != null) return currentClientData;
        if (attemptedLoad) return null;

        synchronized (ObfuscationManager.class) {
            if (currentClientData != null) return currentClientData;
            if (attemptedLoad) return null;

            try {
                ClientManager.Client type = ClientManager.getCurrent();
                if (type == null) return null;

                currentClientData = load(type);
                return currentClientData;
            } finally {
                attemptedLoad = true;
            }
        }
    }

    private static ClientObfuscationData load(ClientManager.Client type) {
        if (cache.containsKey(type)) return cache.get(type);

        // For official Telegram clients, only load obfuscation mappings if R8 obfuscation is detected
        String assetName = type.name();
        if (type == ClientManager.Client.Telegram
                || type == ClientManager.Client.TelegramWeb
                || type == ClientManager.Client.TelegramBeta) {
            if (Utils.classLoader != null && ReflectHelper.findClassIfExists("org.telegram.messenger.MessagesController", Utils.classLoader) != null) {
                return null;
            }
            ClientObfuscationData resolved = TelegramDexKitResolver.resolve(Utils.classLoader, "TelegramWeb");
            if (resolved != null) {
                cache.put(type, resolved);
                return resolved;
            }
            assetName = "TelegramWeb";
        }

        ClientObfuscationData data = null;
        String clientPath = "assets/clients/" + assetName + ".json";
        String clientJson = JsonAssetReader.readRaw(clientPath, false);

        String clientAliasPath = "assets/clients/Alias/" + assetName + ".json";
        String clientAliasJson = JsonAssetReader.readRaw(clientAliasPath, false);

        if (clientJson != null && clientAliasJson != null)
            data = ClientObfuscationData.parse(clientJson, clientAliasJson);

        if (data != null)
            cache.put(type, data);
        return data;
    }

}