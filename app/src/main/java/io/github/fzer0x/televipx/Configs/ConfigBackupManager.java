package io.github.fzer0x.televipx.Configs;

import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Type-safe JSON backup & restore utility for TeleVip X preferences (RemotePreferences / SharedPreferences).
 */
public final class ConfigBackupManager {

    public static final int BACKUP_SCHEMA_VERSION = 1;
    private static final Gson PRETTY_GSON = new GsonBuilder().setPrettyPrinting().create();

    private ConfigBackupManager() {}

    public static String exportToJson(Map<String, ?> prefs) {
        JsonObject root = new JsonObject();
        root.addProperty("schemaVersion", BACKUP_SCHEMA_VERSION);
        root.addProperty("app", "TeleVip X");
        root.addProperty("exportedAt", System.currentTimeMillis());

        JsonObject entries = new JsonObject();
        if (prefs != null) {
            for (Map.Entry<String, ?> entry : prefs.entrySet()) {
                String key = entry.getKey();
                Object val = entry.getValue();
                if (key == null || val == null || key.startsWith("__local_ts_")) continue;

                JsonObject typed = new JsonObject();
                if (val instanceof Boolean) {
                    typed.addProperty("t", "b");
                    typed.addProperty("v", (Boolean) val);
                } else if (val instanceof Integer) {
                    typed.addProperty("t", "i");
                    typed.addProperty("v", (Integer) val);
                } else if (val instanceof Long) {
                    typed.addProperty("t", "l");
                    typed.addProperty("v", (Long) val);
                } else if (val instanceof String) {
                    typed.addProperty("t", "s");
                    typed.addProperty("v", (String) val);
                } else {
                    continue;
                }
                entries.add(key, typed);
            }
        }
        root.add("prefs", entries);
        return PRETTY_GSON.toJson(root);
    }

    public static Map<String, Object> parseBackupJson(String json) {
        if (json == null || json.trim().isEmpty()) {
            throw new IllegalArgumentException("Empty backup payload");
        }
        JsonElement parsedRoot = JsonParser.parseString(json);
        if (!parsedRoot.isJsonObject()) {
            throw new IllegalArgumentException("Invalid JSON root");
        }
        JsonObject root = parsedRoot.getAsJsonObject();
        int schema = root.has("schemaVersion") ? root.get("schemaVersion").getAsInt() : -1;
        if (schema != BACKUP_SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported backup schemaVersion: " + schema);
        }
        if (!root.has("prefs") || !root.get("prefs").isJsonObject()) {
            throw new IllegalArgumentException("Missing 'prefs' object in backup");
        }
        JsonObject entries = root.getAsJsonObject("prefs");

        Map<String, Object> parsed = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : entries.entrySet()) {
            String key = entry.getKey();
            if (key == null || key.startsWith("__local_ts_") || !entry.getValue().isJsonObject()) continue;
            JsonObject typed = entry.getValue().getAsJsonObject();
            if (!typed.has("t") || !typed.has("v")) continue;
            String type = typed.get("t").getAsString();
            switch (type) {
                case "b":
                    parsed.put(key, typed.get("v").getAsBoolean());
                    break;
                case "i":
                    parsed.put(key, typed.get("v").getAsInt());
                    break;
                case "l":
                    parsed.put(key, typed.get("v").getAsLong());
                    break;
                case "s":
                    parsed.put(key, typed.get("v").getAsString());
                    break;
                default:
                    break;
            }
        }
        return parsed;
    }

    public static int importFromJson(String json, SharedPreferences target) {
        Map<String, Object> parsed = parseBackupJson(json);
        SharedPreferences.Editor editor = target.edit();
        int count = 0;
        for (Map.Entry<String, Object> entry : parsed.entrySet()) {
            String key = entry.getKey();
            Object val = entry.getValue();
            if (val instanceof Boolean) {
                editor.putBoolean(key, (Boolean) val);
                count++;
            } else if (val instanceof Integer) {
                editor.putInt(key, (Integer) val);
                count++;
            } else if (val instanceof Long) {
                editor.putLong(key, (Long) val);
                count++;
            } else if (val instanceof String) {
                editor.putString(key, (String) val);
                count++;
            }
        }
        editor.putLong(ConfigPreferences.KEY_REMOTE_UPDATED_AT, System.currentTimeMillis());
        editor.apply();
        return count;
    }
}
