package io.github.fzer0x.televipx.ui;

import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

import androidx.annotation.Nullable;

import java.util.List;

import io.github.fzer0x.televipx.Configs.ConfigPreferences;
import io.github.fzer0x.televipx.R;
import io.github.fzer0x.televipx.language.Keys;
import io.github.fzer0x.televipx.xposed.XposedServiceManager;
import io.github.libxposed.service.HookedTarget;
import io.github.libxposed.service.XposedService;

/**
 * Android Quick Settings Tile to toggle TeleVip X Master Ghost Mode directly from the status bar
 * via libxposed API 102 {@link XposedService} RemotePreferences + live Hot Reload.
 */
public class GhostModeTileService extends TileService implements XposedServiceManager.ServiceStateListener {

    private static final String[] GHOST_KEYS = new String[]{
            Keys.HideSeenPrivateChat,
            Keys.HideSeenChannel,
            Keys.HideReadMessageContents,
            Keys.HideTyping,
            Keys.HideStoryView,
            Keys.HideOnline
    };

    @Override
    public void onStartListening() {
        super.onStartListening();
        XposedServiceManager.addListener(this);
        updateTile(XposedServiceManager.getService());
    }

    @Override
    public void onStopListening() {
        super.onStopListening();
        XposedServiceManager.removeListener(this);
    }

    @Override
    public void onServiceChanged(@Nullable XposedService service) {
        updateTile(service);
    }

    @Override
    public void onClick() {
        super.onClick();
        XposedService service = XposedServiceManager.getService();
        if (service == null) {
            updateTile(null);
            return;
        }
        try {
            if ((service.getFrameworkProperties() & XposedService.PROP_CAP_REMOTE) == 0) {
                updateTile(service);
                return;
            }
            SharedPreferences remote = service.getRemotePreferences(ConfigPreferences.REMOTE_PREFS_GROUP);
            boolean currentlyActive = isGhostActive(remote);
            boolean nextState = !currentlyActive;

            SharedPreferences.Editor editor = remote.edit();
            editor.putBoolean(ConfigPreferences.KEY_REMOTE_SYNC_ENABLED, true);
            for (String key : GHOST_KEYS) {
                editor.putBoolean(key, nextState);
            }
            editor.putLong(ConfigPreferences.KEY_REMOTE_UPDATED_AT, System.currentTimeMillis());
            editor.apply();

            if (service.getApiVersion() >= XposedService.API_102) {
                try {
                    List<HookedTarget> targets = service.getRunningTargets();
                    Bundle extras = new Bundle();
                    extras.putString("trigger", "GhostModeTileService");
                    extras.putLong("timestamp", System.currentTimeMillis());
                    for (HookedTarget target : targets) {
                        service.hotReloadModule(target, extras, (t, result) -> {});
                    }
                } catch (Throwable ignored) {}
            }
            updateTile(service);
        } catch (Throwable ignored) {
            updateTile(service);
        }
    }

    private static boolean isGhostActive(SharedPreferences remote) {
        if (remote == null) return false;
        for (String key : GHOST_KEYS) {
            if (remote.getBoolean(key, false)) return true;
        }
        return false;
    }

    private void updateTile(@Nullable XposedService service) {
        Tile tile = getQsTile();
        if (tile == null) return;
        tile.setLabel(getString(R.string.qs_tile_ghost_label));

        if (service == null || (service.getFrameworkProperties() & XposedService.PROP_CAP_REMOTE) == 0) {
            tile.setState(Tile.STATE_UNAVAILABLE);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.setSubtitle(getString(R.string.qs_tile_ghost_unavailable));
            }
            tile.updateTile();
            return;
        }

        try {
            SharedPreferences remote = service.getRemotePreferences(ConfigPreferences.REMOTE_PREFS_GROUP);
            boolean active = isGhostActive(remote);
            tile.setState(active ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.setSubtitle(getString(active ? R.string.qs_tile_ghost_on : R.string.qs_tile_ghost_off));
            }
        } catch (Throwable ignored) {
            tile.setState(Tile.STATE_UNAVAILABLE);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.setSubtitle(getString(R.string.qs_tile_ghost_unavailable));
            }
        }
        tile.updateTile();
    }
}
