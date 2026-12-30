package io.github.fzer0x.televipx.Clients;

import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.utils.Utils;

public class ClientManager {

    public enum Client {
        Telegram("org.telegram.messenger"),
        TelegramWeb("org.telegram.messenger.web"),
        TelegramPlus("org.telegram.plus"),
        TGConnect("com.tgconnect.android"),
        Nagram("xyz.nextalone.nagram", io.github.fzer0x.televipx.Clients.Nagram.class),
        Nicegram("app.nicegram", io.github.fzer0x.televipx.Clients.Nicegram.class),
        TelegramBeta("org.telegram.messenger.beta"),
        NagramX("nu.gpu.nagram"),
        XPlus("com.xplus.messenger"),
        iMe("com.iMe.android"),
        iMeWeb("com.iMe.android.web"),
        forkgram("org.forkgram.messenger"),
        forkgramBeta("org.forkclient.messenger.beta"),
        Telegraph("ir.ilmili.telegraph", io.github.fzer0x.televipx.Clients.Telegraph.class),
        Telega("ru.dahl.messenger"),
        Momogram("nekox.messenger.broken", io.github.fzer0x.televipx.Clients.Momogram.class),
        Nekogram("tw.nekomimi.nekogram", true),
        Cherrygram("uz.unnarsx.cherrygram", true),
        ForkgramClassic("org.forkgram.classic"),
        Turrit("org.telegram.group", io.github.fzer0x.televipx.Clients.Turrit.class),
        NagramXF("fork.risin42.nagramx");

        private final boolean tgnetObfuscated;
        private final String pkg;
        private final Class<?> resolverClass;

        Client(String pkg, boolean tgnetObfuscated) {
            this.tgnetObfuscated = tgnetObfuscated;
            this.pkg = pkg;
            resolverClass = null;
        }

        Client(String pkg) {
            this.tgnetObfuscated = false;
            this.pkg = pkg;
            resolverClass = null;
        }

        Client(String pkg, Class<?> resolverClass) {
            this.tgnetObfuscated = false;
            this.pkg = pkg;
            this.resolverClass = resolverClass;
        }

        public boolean isTgnetObfuscated() {
            return tgnetObfuscated;
        }

        public Class<?> getResolverClass() {
            return resolverClass;
        }

        public boolean hasPackage(String pkg) {

            return this.pkg.equals(pkg);
        }
    }

    public static boolean is(Client client) {

        return is(client, Utils.pkgName);

    }

    public static boolean is(Client client, String pkg) {

        return client.hasPackage(pkg);

    }

    public static Client getCurrent() {

        for (Client client : Client.values()) {

            if (client.hasPackage(Utils.pkgName))
                return client;

        }

        return null;
    }

    private static volatile ClassLoader cachedTgnetLoader;
    private static volatile boolean cachedTgnetObfuscated;

    public static boolean isTgnetObfuscated() {
        Client client = getCurrent();
        if (client != null && client.isTgnetObfuscated()) {
            return true;
        }
        ClassLoader cl = Utils.classLoader;
        if (cl == null) {
            return false;
        }
        if (cachedTgnetLoader == cl) {
            return cachedTgnetObfuscated;
        }
        boolean obf = io.github.fzer0x.televipx.xposed.ReflectHelper.findClassIfExists(
                "org.telegram.tgnet.TLRPC$User", cl) == null;
        cachedTgnetObfuscated = obf;
        cachedTgnetLoader = cl;
        return obf;
    }

    public static boolean containsPackage(String pkg, ClassLoader classLoader) {

        for (Client client : Client.values()) {

            if (client.hasPackage(pkg))
                return true;

        }

        return ClassLoad.getClass(ClassNames.CONNECTIONS_MANAGER, classLoader, false) != null && ClassLoad.getClass(ClassNames.MESSAGES_CONTROLLER, classLoader, false) != null && ClassLoad.getClass(ClassNames.MESSAGES_STORAGE, classLoader, false) != null;
    }

}