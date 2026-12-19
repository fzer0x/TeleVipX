package io.github.fzer0x.televipx.features.privacy;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import io.github.fzer0x.televipx.Configs.ConfigPreferences;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.virtuals.messenger.UserConfig;

/**
 * Manages granular per-chat privacy profiles keyed by (accountId, dialogId).
 * Supports per-chat overrides for Ghost Mode, Anti-Delete, and Secret/TTL Media Auto-Save.
 */
public final class PerChatPrivacyManager {

    public static final String KEY_PER_CHAT_PROFILES = "per_chat_privacy_profiles";

    public enum Policy {
        INHERIT(0),
        FORCE_ON(1),
        FORCE_OFF(2);

        public final int code;

        Policy(int code) {
            this.code = code;
        }

        public static Policy fromCode(int code) {
            if (code == 1) return FORCE_ON;
            if (code == 2) return FORCE_OFF;
            return INHERIT;
        }
    }

    public static final class ChatPrivacyProfile {
        public static final ChatPrivacyProfile DEFAULT = new ChatPrivacyProfile(Policy.INHERIT, Policy.INHERIT, false);

        public final Policy ghostPolicy;
        public final Policy antiDeletePolicy;
        public final boolean autoSaveSecretMedia;

        public ChatPrivacyProfile(Policy ghostPolicy, Policy antiDeletePolicy, boolean autoSaveSecretMedia) {
            this.ghostPolicy = ghostPolicy != null ? ghostPolicy : Policy.INHERIT;
            this.antiDeletePolicy = antiDeletePolicy != null ? antiDeletePolicy : Policy.INHERIT;
            this.autoSaveSecretMedia = autoSaveSecretMedia;
        }

        public boolean isDefault() {
            return ghostPolicy == Policy.INHERIT
                    && antiDeletePolicy == Policy.INHERIT
                    && !autoSaveSecretMedia;
        }
    }

    private static volatile ConcurrentHashMap<String, ChatPrivacyProfile> cache;

    private PerChatPrivacyManager() {}

    public static String buildKey(long accountId, long dialogId) {
        return accountId + ":" + dialogId;
    }

    public static long getCurrentAccountIdSafe() {
        try {
            UserConfig uc = UserConfig.getUserConfig();
            if (uc != null && uc.get_UserConfig() != null) {
                return uc.getClientUserId();
            }
        } catch (Throwable ignored) {}
        return 0L;
    }

    private static ConcurrentHashMap<String, ChatPrivacyProfile> getCache() {
        ConcurrentHashMap<String, ChatPrivacyProfile> c = cache;
        if (c != null) return c;
        synchronized (PerChatPrivacyManager.class) {
            if (cache != null) return cache;
            ConcurrentHashMap<String, ChatPrivacyProfile> loaded = new ConcurrentHashMap<>();
            try {
                String raw = ConfigPreferences.getString(KEY_PER_CHAT_PROFILES);
                loaded.putAll(parseProfiles(raw));
            } catch (Throwable ignored) {}
            cache = loaded;
            return loaded;
        }
    }

    public static void reload() {
        cache = null;
        getCache();
    }

    public static ChatPrivacyProfile getProfile(long accountId, long dialogId) {
        if (dialogId == 0L) return ChatPrivacyProfile.DEFAULT;
        ConcurrentHashMap<String, ChatPrivacyProfile> map = getCache();
        ChatPrivacyProfile profile = map.get(buildKey(accountId, dialogId));
        if (profile != null) return profile;
        if (accountId != 0L) {
            ChatPrivacyProfile legacy = map.get(buildKey(0L, dialogId));
            if (legacy != null) return legacy;
        }
        return ChatPrivacyProfile.DEFAULT;
    }

    public static void saveProfile(long accountId, long dialogId, ChatPrivacyProfile profile) {
        if (dialogId == 0L) return;
        ConcurrentHashMap<String, ChatPrivacyProfile> map = getCache();
        String key = buildKey(accountId, dialogId);
        if (profile == null || profile.isDefault()) {
            map.remove(key);
        } else {
            map.put(key, profile);
        }
        persist(map);
    }

    public static int getCustomProfileCount() {
        return getCache().size();
    }

    public static Map<String, ChatPrivacyProfile> getAllProfiles() {
        return new HashMap<>(getCache());
    }

    public static void clearAllProfiles() {
        ConcurrentHashMap<String, ChatPrivacyProfile> map = getCache();
        map.clear();
        persist(map);
    }

    /**
     * Parses a stored profile key {@code "<accountId>:<dialogId>"} into {@code [accountId, dialogId]},
     * or returns {@code null} if malformed.
     */
    public static long[] parseKey(String key) {
        if (key == null) return null;
        int idx = key.indexOf(':');
        if (idx <= 0 || idx >= key.length() - 1) return null;
        try {
            long accountId = Long.parseLong(key.substring(0, idx));
            long dialogId = Long.parseLong(key.substring(idx + 1));
            return new long[]{accountId, dialogId};
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    public static boolean hasAnyForcedGhost() {
        for (ChatPrivacyProfile p : getCache().values()) {
            if (p.ghostPolicy == Policy.FORCE_ON) return true;
        }
        return false;
    }

    public static boolean hasAnyForcedAntiDelete() {
        for (ChatPrivacyProfile p : getCache().values()) {
            if (p.antiDeletePolicy == Policy.FORCE_ON) return true;
        }
        return false;
    }

    public static boolean hasAnyAutoSaveSecretMedia() {
        for (ChatPrivacyProfile p : getCache().values()) {
            if (p.autoSaveSecretMedia) return true;
        }
        return false;
    }

    public static boolean isGhostEffective(long accountId, long dialogId, boolean globalGhostEnabled, boolean globalExempt) {
        ChatPrivacyProfile profile = getProfile(accountId, dialogId);
        if (profile.ghostPolicy == Policy.FORCE_ON) return true;
        if (profile.ghostPolicy == Policy.FORCE_OFF) return false;
        return globalGhostEnabled && !globalExempt;
    }

    public static boolean isAntiDeleteEffective(long accountId, long dialogId, boolean globalAntiDeleteEnabled) {
        ChatPrivacyProfile profile = getProfile(accountId, dialogId);
        if (profile.antiDeletePolicy == Policy.FORCE_ON) return true;
        if (profile.antiDeletePolicy == Policy.FORCE_OFF) return false;
        return globalAntiDeleteEnabled;
    }

    public static boolean isAutoSaveSecretMedia(long accountId, long dialogId) {
        return getProfile(accountId, dialogId).autoSaveSecretMedia;
    }

    public static Map<String, ChatPrivacyProfile> parseProfiles(String json) {
        if (json == null || json.trim().isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, ChatPrivacyProfile> result = new HashMap<>();
        try {
            JsonElement parsedRoot = JsonParser.parseString(json);
            if (!parsedRoot.isJsonObject()) return result;
            JsonObject root = parsedRoot.getAsJsonObject();
            for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
                if (!entry.getValue().isJsonObject()) continue;
                JsonObject obj = entry.getValue().getAsJsonObject();
                Policy g = Policy.fromCode(obj.has("g") ? obj.get("g").getAsInt() : 0);
                Policy d = Policy.fromCode(obj.has("d") ? obj.get("d").getAsInt() : 0);
                boolean s = obj.has("s") && obj.get("s").getAsBoolean();
                ChatPrivacyProfile profile = new ChatPrivacyProfile(g, d, s);
                if (!profile.isDefault()) {
                    result.put(entry.getKey(), profile);
                }
            }
        } catch (Throwable t) {
            Logger.e(t);
        }
        return result;
    }

    public static String serializeProfiles(Map<String, ChatPrivacyProfile> profiles) {
        JsonObject root = new JsonObject();
        if (profiles != null) {
            for (Map.Entry<String, ChatPrivacyProfile> entry : profiles.entrySet()) {
                ChatPrivacyProfile p = entry.getValue();
                if (p == null || p.isDefault()) continue;
                JsonObject obj = new JsonObject();
                obj.addProperty("g", p.ghostPolicy.code);
                obj.addProperty("d", p.antiDeletePolicy.code);
                obj.addProperty("s", p.autoSaveSecretMedia);
                root.add(entry.getKey(), obj);
            }
        }
        return root.toString();
    }

    private static void persist(Map<String, ChatPrivacyProfile> map) {
        try {
            ConfigPreferences.putString(KEY_PER_CHAT_PROFILES, serializeProfiles(map));
        } catch (Throwable t) {
            Logger.e(t);
        }
    }
}
