package io.github.fzer0x.televipx.features.ghostMode;

import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Configs.ConfigPreferences;
import io.github.fzer0x.televipx.language.Keys;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.virtuals.tgnet.TLRPC;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

/**
 * Manages per-chat (dialogId / userId / channelId) exceptions for Ghost Mode.
 * Users can specify comma-separated IDs (both raw IDs like 123456 and -100... channel IDs).
 */
public class GhostModeExceptions {

    private static final String KEY_WHITELIST_MODE = Keys.GhostExceptions + "_whitelist";

    private static volatile Set<Long> cachedIds = null;
    private static volatile Boolean cachedWhitelistMode = null;

    private static final Field NO_FIELD;
    static {
        try {
            NO_FIELD = GhostModeExceptions.class.getDeclaredField("cachedIds");
        } catch (NoSuchFieldException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private static final ConcurrentHashMap<Class<?>, Field> peerFieldCache = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Class<?>, Field> channelFieldCache = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Class<?>, Field> channelIdFieldCache = new ConcurrentHashMap<>();

    public static Set<Long> getExemptIds() {
        if (cachedIds != null) return cachedIds;
        return reload();
    }

    public static Set<Long> reload() {
        String raw = ConfigPreferences.getString(Keys.GhostExceptions);
        cachedIds = parseIds(raw);
        return cachedIds;
    }

    /**
     * Parses comma/whitespace-separated dialog IDs while preserving sign semantics:
     * - Positive IDs (+userId) match private user chats only.
     * - Negative IDs (-chatId / -channelId) match groups/channels only.
     * - Bot API channel format (-100<channelId>) normalizes to negative -<channelId> (plus raw -100...).
     */
    public static Set<Long> parseIds(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return Collections.emptySet();
        }
        Set<Long> parsed = new HashSet<>();
        for (String part : raw.split("[,;\\s]+")) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) continue;
            try {
                long id = Long.parseLong(trimmed);
                if (id == 0L) continue;
                parsed.add(id);
                // Support -100<channelId> Bot API format -> normalize to negative Telegram channel dialogId only
                if (trimmed.startsWith("-100") && trimmed.length() > 4) {
                    long stripped = Long.parseLong(trimmed.substring(4));
                    if (stripped > 0L) {
                        parsed.add(-stripped);
                    }
                }
            } catch (NumberFormatException ignored) {}
        }
        return Collections.unmodifiableSet(parsed);
    }

    public static void saveRaw(String raw) {
        ConfigPreferences.putString(Keys.GhostExceptions, raw != null ? raw.trim() : "");
        reload();
    }

    public static String getRaw() {
        String raw = ConfigPreferences.getString(Keys.GhostExceptions);
        return raw != null ? raw : "";
    }

    public static int getCount() {
        String raw = getRaw().trim();
        if (raw.isEmpty()) return 0;
        int count = 0;
        for (String part : raw.split("[,;\\s]+")) {
            if (!part.trim().isEmpty()) {
                try {
                    Long.parseLong(part.trim());
                    count++;
                } catch (NumberFormatException ignored) {}
            }
        }
        return count;
    }

    public static boolean isWhitelistMode() {
        Boolean cached = cachedWhitelistMode;
        if (cached != null) return cached;
        boolean val = ConfigPreferences.getBoolean(KEY_WHITELIST_MODE);
        cachedWhitelistMode = val;
        return val;
    }

    public static void setWhitelistMode(boolean enabled) {
        cachedWhitelistMode = enabled;
        ConfigPreferences.putBoolean(KEY_WHITELIST_MODE, enabled);
    }

    public static boolean isExemptDialogId(long dialogId) {
        if (dialogId == 0) return false;
        Set<Long> ids = getExemptIds();
        if (ids.isEmpty()) return false;
        boolean listed = ids.contains(dialogId);
        return isWhitelistMode() ? !listed : listed;
    }

    public static long extractDialogIdFromRequest(Object tlRequest) {
        if (tlRequest == null) return 0L;
        try {
            Object peerObj = extractFieldByTypeOrName(
                    tlRequest,
                    peerFieldCache,
                    ClassLoad.getClass(ClassNames.TL_INPUT_PEER),
                    "peer"
            );
            if (peerObj != null) {
                TLRPC.InputPeer peer = new TLRPC.InputPeer(peerObj);
                long uid = peer.getUser_id();
                long cid = peer.getChat_id();
                long chid = peer.getChannel_id();
                if (uid != 0L) return Math.abs(uid);
                if (cid != 0L) return -Math.abs(cid);
                if (chid != 0L) return -Math.abs(chid);
            }

            Object channelObj = extractFieldByTypeOrName(
                    tlRequest,
                    channelFieldCache,
                    ClassLoad.getClass(ClassNames.TL_INPUT_CHANNEL),
                    "channel"
            );
            if (channelObj != null) {
                long channelId = extractChannelId(channelObj);
                if (channelId != 0L) {
                    return -Math.abs(channelId);
                }
            }
        } catch (Throwable ignored) {}
        return 0L;
    }

    public static boolean isExemptRequest(Object tlRequest) {
        if (tlRequest == null) return false;
        long dialogId = extractDialogIdFromRequest(tlRequest);
        if (dialogId != 0L) {
            long accountId = io.github.fzer0x.televipx.features.privacy.PerChatPrivacyManager.getCurrentAccountIdSafe();
            io.github.fzer0x.televipx.features.privacy.PerChatPrivacyManager.Policy policy =
                    io.github.fzer0x.televipx.features.privacy.PerChatPrivacyManager.getProfile(accountId, dialogId).ghostPolicy;
            if (policy == io.github.fzer0x.televipx.features.privacy.PerChatPrivacyManager.Policy.FORCE_ON) {
                return false;
            }
            if (policy == io.github.fzer0x.televipx.features.privacy.PerChatPrivacyManager.Policy.FORCE_OFF) {
                return true;
            }
            return isExemptDialogId(dialogId);
        }
        return false;
    }

    private static Object extractFieldByTypeOrName(
            Object instance,
            ConcurrentHashMap<Class<?>, Field> cache,
            Class<?> targetType,
            String fallbackName
    ) {
        Class<?> cls = instance.getClass();
        Field cached = cache.get(cls);
        if (cached != null) {
            if (cached == NO_FIELD) return null;
            try {
                return cached.get(instance);
            } catch (Throwable ignored) {
                return null;
            }
        }

        Field resolved = null;
        // 1. Try direct/unobfuscated field name first
        try {
            resolved = ReflectHelper.findField(cls, fallbackName);
        } catch (Throwable ignored) {}

        // 2. Fallback: scan declared fields up the hierarchy for matching InputPeer/InputChannel type (handles R8/tgnet obfuscation)
        if (resolved == null && targetType != null) {
            Class<?> current = cls;
            while (current != null && current != Object.class && resolved == null) {
                for (Field f : current.getDeclaredFields()) {
                    if (Modifier.isStatic(f.getModifiers())) continue;
                    Class<?> fType = f.getType();
                    if (targetType.isAssignableFrom(fType) || fType.isAssignableFrom(targetType)) {
                        f.setAccessible(true);
                        resolved = f;
                        break;
                    }
                }
                current = current.getSuperclass();
            }
        }

        cache.put(cls, resolved != null ? resolved : NO_FIELD);
        if (resolved == null) return null;
        try {
            return resolved.get(instance);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static long extractChannelId(Object channelObj) {
        Class<?> cls = channelObj.getClass();
        Field cached = channelIdFieldCache.get(cls);
        if (cached != null) {
            if (cached == NO_FIELD) return 0L;
            try {
                return cached.getLong(channelObj);
            } catch (Throwable ignored) {
                return 0L;
            }
        }

        Field resolved = null;
        String mappedName = Obfuscate.getFieldName("TLRPC$InputChannel", "channel_id");
        try {
            resolved = ReflectHelper.findField(cls, mappedName);
        } catch (Throwable ignored) {}

        if (resolved == null && !"channel_id".equals(mappedName)) {
            try {
                resolved = ReflectHelper.findField(cls, "channel_id");
            } catch (Throwable ignored) {}
        }

        // Structural fallback for obfuscated InputChannel: channel_id is the first non-static long field
        if (resolved == null) {
            Class<?> current = cls;
            while (current != null && current != Object.class && resolved == null) {
                for (Field f : current.getDeclaredFields()) {
                    if (!Modifier.isStatic(f.getModifiers()) && f.getType() == long.class) {
                        f.setAccessible(true);
                        resolved = f;
                        break;
                    }
                }
                current = current.getSuperclass();
            }
        }

        channelIdFieldCache.put(cls, resolved != null ? resolved : NO_FIELD);
        if (resolved == null) return 0L;
        try {
            return resolved.getLong(channelObj);
        } catch (Throwable ignored) {
            return 0L;
        }
    }
}
