package io.github.fzer0x.televipx.Configs;

import android.app.Activity;
import android.content.SharedPreferences;

import io.github.fzer0x.televipx.application.ApplicationLoaderHook;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.xposed.XposedRuntime;

public class ConfigPreferences {

    public static final String REMOTE_PREFS_GROUP = "televip_prefs";
    public static final String KEY_REMOTE_SYNC_ENABLED = "remote_sync_enabled";
    public static final String KEY_REMOTE_UPDATED_AT = "remote_updated_at";
    public static final String KEY_DEXKIT_RESET_REQUESTED = "dexkit_cache_reset_at";
    private static final String LOCAL_OVERRIDE_TS_PREFIX = "__local_ts_";

    private static volatile SharedPreferences sharedPreferences;
    private static volatile SharedPreferences remotePreferences;

    public static void init() {
        sharedPreferences = ApplicationLoaderHook.getApplicationContext().getSharedPreferences("TeleVip", Activity.MODE_PRIVATE);
        try {
            remotePreferences = XposedRuntime.getRemotePreferences(REMOTE_PREFS_GROUP);
        } catch (Throwable ignored) {
            remotePreferences = null;
        }
    }

    public static boolean isRemotePreferencesAvailable() {
        return remotePreferences != null;
    }

    public static boolean isRemoteSyncEnabled() {
        SharedPreferences remote = remotePreferences;
        if (remote == null) return false;
        try {
            return remote.getBoolean(KEY_REMOTE_SYNC_ENABLED, false);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static long getRemoteDexKitResetTimestamp() {
        SharedPreferences remote = remotePreferences;
        if (remote == null) {
            try {
                remote = XposedRuntime.getRemotePreferences(REMOTE_PREFS_GROUP);
            } catch (Throwable ignored) {
                return 0L;
            }
        }
        if (remote == null) return 0L;
        try {
            return remote.getLong(KEY_DEXKIT_RESET_REQUESTED, 0L);
        } catch (Throwable ignored) {
            return 0L;
        }
    }

    /**
     * Last-Write-Wins resolution between read-only libxposed RemotePreferences and local Telegram
     * SharedPreferences: if the user modified a toggle locally in Telegram AFTER the last remote
     * sync update, the local value wins instead of being silently overridden by stale remote prefs.
     */
    private static boolean shouldUseRemoteValue(String key) {
        if (!isRemoteSyncEnabled()) return false;
        SharedPreferences remote = remotePreferences;
        if (remote == null || !remote.contains(key)) return false;

        SharedPreferences local = sharedPreferences;
        if (local == null) return true;

        long localTs = 0L;
        try {
            localTs = local.getLong(LOCAL_OVERRIDE_TS_PREFIX + key, 0L);
        } catch (ClassCastException ignored) {}

        if (localTs <= 0L) return true;

        long remoteTs = 0L;
        try {
            remoteTs = remote.getLong(KEY_REMOTE_UPDATED_AT, 0L);
        } catch (ClassCastException ignored) {}

        return remoteTs >= localTs;
    }

    public static boolean getBoolean(String key) {
        if (shouldUseRemoteValue(key)) {
            SharedPreferences remote = remotePreferences;
            if (remote != null) {
                try {
                    return remote.getBoolean(key, false);
                } catch (ClassCastException ignored) {}
            }
        }
        try {
            return sharedPreferences.getBoolean(key, false);
        } catch (ClassCastException e) {
            sharedPreferences.edit().remove(key).apply();
            return false;
        }
    }

    public static void putBoolean(String key, boolean b) {
        try {
            sharedPreferences.edit()
                    .putBoolean(key, b)
                    .putLong(LOCAL_OVERRIDE_TS_PREFIX + key, System.currentTimeMillis())
                    .apply();
        } catch (ClassCastException e) {
            sharedPreferences.edit().remove(key).apply();
        }
    }

    public static int getInt(String key) {
        if (shouldUseRemoteValue(key)) {
            SharedPreferences remote = remotePreferences;
            if (remote != null) {
                try {
                    return remote.getInt(key, 0);
                } catch (ClassCastException ignored) {}
            }
        }
        try {
            return sharedPreferences.getInt(key, 0);
        } catch (ClassCastException e) {
            sharedPreferences.edit().remove(key).apply();
            return 0;
        }
    }

    public static void putInt(String key, int var) {
        try {
            sharedPreferences.edit()
                    .putInt(key, var)
                    .putLong(LOCAL_OVERRIDE_TS_PREFIX + key, System.currentTimeMillis())
                    .apply();
        } catch (ClassCastException e) {
            sharedPreferences.edit().remove(key).apply();
        }
    }

    public static String getString(String key) {
        if (shouldUseRemoteValue(key)) {
            SharedPreferences remote = remotePreferences;
            if (remote != null) {
                try {
                    return remote.getString(key, null);
                } catch (ClassCastException ignored) {}
            }
        }
        try {
            return sharedPreferences.getString(key, null);
        } catch (ClassCastException e) {
            sharedPreferences.edit().remove(key).apply();
            return null;
        }
    }

    public static void putString(String key, String v) {
        try {
            sharedPreferences.edit()
                    .putString(key, v)
                    .putLong(LOCAL_OVERRIDE_TS_PREFIX + key, System.currentTimeMillis())
                    .apply();
        } catch (ClassCastException e) {
            sharedPreferences.edit().remove(key).apply();
        }
    }

    public static void remove(String key) {
        try {
            if (key == null) return;
            sharedPreferences.edit()
                    .remove(key)
                    .remove(LOCAL_OVERRIDE_TS_PREFIX + key)
                    .apply();
        } catch (Throwable t) {
            Logger.e(t);
        }
    }

}
