package io.github.fzer0x.televipx.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import io.github.fzer0x.televipx.Configs.ConfigBackupManager;
import io.github.fzer0x.televipx.Configs.ConfigPreferences;
import io.github.fzer0x.televipx.language.Keys;
import io.github.fzer0x.televipx.xposed.XposedServiceManager;
import io.github.libxposed.service.HookedTarget;
import io.github.libxposed.service.HotReloadResult;
import io.github.libxposed.service.XposedService;

/**
 * Full-featured Companion App powered by libxposed API 102 {@link XposedService}:
 * - Framework diagnostics, active scope, running hooked targets & live Hot Reload
 * - Centralized Remote Preferences editor across all scoped Telegram clients
 * - Type-safe JSON Config Backup & Restore via Storage Access Framework (SAF)
 * - Remote DexKit cache invalidation & rebuild trigger
 */
public class ModuleStatusActivity extends AppCompatActivity implements XposedServiceManager.ServiceStateListener {

    private TextView frameworkInfoView;
    private TextView scopeInfoView;
    private TextView dexKitStatusView;
    private LinearLayout targetsContainer;
    private LinearLayout remoteConfigContainer;
    private Button refreshButton;
    private Button reloadAllButton;
    private Button copyStatusButton;
    private Button applyReloadButton;
    private Button exportConfigButton;
    private Button importConfigButton;
    private Button resetDexKitButton;
    private CheckBox remoteSyncCheckBox;
    private boolean updatingRemoteUi = false;

    private final Map<String, Switch> remoteFeatureSwitches = new LinkedHashMap<>();

    private ActivityResultLauncher<String> exportLauncher;
    private ActivityResultLauncher<String[]> importLauncher;

    private static final String[][] REMOTE_FEATURE_SPECS = new String[][]{
            {Keys.HideSeenPrivateChat, "Ghost: Hide Seen (Private Chats)"},
            {Keys.HideSeenChannel, "Ghost: Hide Seen (Channels & Groups)"},
            {Keys.MarkReadAfterSend, "Ghost: Mark Read After Send"},
            {Keys.HideTyping, "Ghost: Hide Typing Indicator"},
            {Keys.HideStoryView, "Ghost: Hide Story View"},
            {Keys.HideOnline, "Ghost: Hide Online Status"},
            {Keys.HidePhone, "Ghost: Hide Phone Number"},
            {Keys.ShowDeletedMessages, "Messages: Show Deleted Messages"},
            {Keys.SaveEditsHistory, "Messages: Save Edits History"},
            {Keys.ShowMessageID, "Messages: Show Message ID"},
            {Keys.SecretMediaSave, "Media: Secret Media Save"},
            {Keys.PreventMedia, "Media: Prevent Secret Media Delete"},
            {Keys.EnableSavingStories, "Media: Enable Saving Stories"},
            {Keys.EnableVoiceMessageSaving, "Media: Voice to Music (Save Voice)"},
            {Keys.DownloadSpeed, "Connections: Boost Download Speed"},
            {Keys.RemovesContentSaving, "Other: Remove Content Saving Restrictions"},
            {Keys.BlockSponsoredMessages, "Other: Block Sponsored Messages"},
            {Keys.TelegramPremium, "Other: Local Telegram Premium"},
            {Keys.DisableStories, "Other: Disable Stories"},
            {Keys.HideUpdateApp, "Other: Hide App Update Prompts"}
    };

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        exportLauncher = registerForActivityResult(
                new ActivityResultContracts.CreateDocument("application/json"),
                this::handleExportUri
        );
        importLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                this::handleImportUri
        );

        int pad = dp(16);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, dp(40), pad, pad);

        TextView title = new TextView(this);
        title.setText("TeleVip X — Companion (API 102)");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Manage all scoped Telegram clients centrally via libxposed-service, trigger live Hot Reload, and back up or restore your configuration.");
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        subtitle.setPadding(0, dp(6), 0, dp(16));
        root.addView(subtitle);

        // 1. Framework info section
        root.addView(sectionHeader("Framework Status"));
        frameworkInfoView = monoTextView();
        root.addView(frameworkInfoView);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(0, dp(12), 0, dp(12));

        refreshButton = new Button(this);
        refreshButton.setText("Refresh");
        refreshButton.setOnClickListener(v -> renderService(XposedServiceManager.getService()));
        actions.addView(refreshButton);

        reloadAllButton = new Button(this);
        reloadAllButton.setText("Hot Reload All");
        reloadAllButton.setOnClickListener(v -> hotReloadAll());
        actions.addView(reloadAllButton, marginStartParams(8));

        copyStatusButton = new Button(this);
        copyStatusButton.setText("Copy Status");
        copyStatusButton.setOnClickListener(v -> copyDashboardStatus());
        actions.addView(copyStatusButton, marginStartParams(8));

        root.addView(actions);

        // 2. Running targets section (API 102)
        root.addView(sectionHeader("Running Hooked Targets (API 102)"));
        targetsContainer = new LinearLayout(this);
        targetsContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(targetsContainer);

        // 3. Centralized Remote Configuration Editor
        root.addView(sectionHeader("Central Remote Config (All Clients)"));
        remoteSyncCheckBox = new CheckBox(this);
        remoteSyncCheckBox.setText("Enable Remote Prefs Sync (televip_prefs)");
        remoteSyncCheckBox.setEnabled(false);
        remoteSyncCheckBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (updatingRemoteUi) return;
            toggleRemoteSync(isChecked);
        });
        root.addView(remoteSyncCheckBox);

        remoteConfigContainer = new LinearLayout(this);
        remoteConfigContainer.setOrientation(LinearLayout.VERTICAL);
        remoteConfigContainer.setPadding(dp(4), dp(6), dp(4), dp(6));
        buildRemoteFeatureSwitches();
        root.addView(remoteConfigContainer);

        applyReloadButton = new Button(this);
        applyReloadButton.setText("Apply Config & Hot Reload All");
        applyReloadButton.setEnabled(false);
        applyReloadButton.setOnClickListener(v -> {
            touchRemoteUpdatedAt();
            hotReloadAll();
        });
        root.addView(applyReloadButton);

        // 4. Backup & Restore (SAF JSON)
        root.addView(sectionHeader("Config Backup & Restore (JSON)"));
        LinearLayout backupRow = new LinearLayout(this);
        backupRow.setOrientation(LinearLayout.HORIZONTAL);
        backupRow.setPadding(0, dp(6), 0, dp(6));

        exportConfigButton = new Button(this);
        exportConfigButton.setText("Export JSON");
        exportConfigButton.setEnabled(false);
        exportConfigButton.setOnClickListener(v -> {
            String ts = new SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(new Date());
            exportLauncher.launch("televipx_backup_" + ts + ".json");
        });
        backupRow.addView(exportConfigButton);

        importConfigButton = new Button(this);
        importConfigButton.setText("Import JSON");
        importConfigButton.setEnabled(false);
        importConfigButton.setOnClickListener(v -> importLauncher.launch(new String[]{"application/json", "text/plain", "*/*"}));
        backupRow.addView(importConfigButton, marginStartParams(8));

        root.addView(backupRow);

        // 5. DexKit Cache Manager
        root.addView(sectionHeader("DexKit Cache Manager (R8 Clients)"));
        dexKitStatusView = monoTextView();
        root.addView(dexKitStatusView);

        resetDexKitButton = new Button(this);
        resetDexKitButton.setText("Reset DexKit Cache & Hot Reload");
        resetDexKitButton.setEnabled(false);
        resetDexKitButton.setOnClickListener(v -> requestDexKitCacheReset());
        LinearLayout.LayoutParams dkLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dkLp.topMargin = dp(6);
        root.addView(resetDexKitButton, dkLp);

        // 6. Scope section
        root.addView(sectionHeader("Active Scope"));
        scopeInfoView = monoTextView();
        root.addView(scopeInfoView);

        // 7. Credits / Fork notice
        root.addView(sectionHeader("Credits & About"));
        TextView creditsView = monoTextView();
        creditsView.setText("TeleVip X is a fork of the discontinued original project:\n"
                + "TeleVip-LSPosed by @mustafa1dev\n"
                + "https://github.com/mustafa1dev/TeleVip-LSPosed\n\n"
                + "Partially based on Re-Telegram (Sakion-Team).");
        creditsView.setPadding(0, 0, 0, dp(16));
        root.addView(creditsView);

        scrollView.addView(root);
        setContentView(scrollView);
    }

    private void buildRemoteFeatureSwitches() {
        remoteConfigContainer.removeAllViews();
        remoteFeatureSwitches.clear();
        for (String[] spec : REMOTE_FEATURE_SPECS) {
            final String key = spec[0];
            final String label = spec[1];
            Switch sw = new Switch(this);
            sw.setText(label);
            sw.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            sw.setPadding(0, dp(6), 0, dp(6));
            sw.setEnabled(false);
            sw.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (updatingRemoteUi) return;
                writeRemoteBoolean(key, isChecked);
            });
            remoteFeatureSwitches.put(key, sw);
            remoteConfigContainer.addView(sw, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        XposedServiceManager.addListener(this);
    }

    @Override
    protected void onStop() {
        super.onStop();
        XposedServiceManager.removeListener(this);
    }

    @Override
    public void onServiceChanged(@Nullable XposedService service) {
        runOnUiThread(() -> renderService(service));
    }

    private void renderService(@Nullable XposedService service) {
        targetsContainer.removeAllViews();

        if (service == null) {
            frameworkInfoView.setText("Service: Not connected\nEnable TeleVip X in a libxposed API 102+ framework (e.g. Vector / LSPosed 102+).");
            scopeInfoView.setText("(unavailable)");
            dexKitStatusView.setText("Connect to XposedService to manage DexKit cache.");
            reloadAllButton.setEnabled(false);
            applyReloadButton.setEnabled(false);
            exportConfigButton.setEnabled(false);
            importConfigButton.setEnabled(false);
            resetDexKitButton.setEnabled(false);
            setRemoteSwitchesEnabled(false, null);
            return;
        }

        try {
            int api = service.getApiVersion();
            long props = service.getFrameworkProperties();
            List<String> caps = new ArrayList<>();
            if ((props & XposedService.PROP_CAP_REMOTE) != 0) caps.add("REMOTE");
            if ((props & XposedService.PROP_CAP_SYSTEM) != 0) caps.add("SYSTEM");
            if ((props & XposedService.PROP_RT_API_PROTECTION) != 0) caps.add("API_PROTECTION");

            StringBuilder fw = new StringBuilder();
            fw.append("Framework: ").append(service.getFrameworkName()).append('\n');
            fw.append("Version:   ").append(service.getFrameworkVersion())
                    .append(" (").append(service.getFrameworkVersionCode()).append(")\n");
            fw.append("API Level: ").append(api).append(api >= XposedService.API_102 ? " (Hot Reload Ready)" : " (Legacy)").append('\n');
            fw.append("Caps:      ").append(caps.isEmpty() ? "NONE" : String.join(", ", caps));
            frameworkInfoView.setText(fw.toString());

            List<String> scope = service.getScope();
            scopeInfoView.setText(scope.isEmpty() ? "(no scoped apps)" : String.join("\n", scope));

            boolean hasRemote = (props & XposedService.PROP_CAP_REMOTE) != 0;
            SharedPreferences remote = null;
            if (hasRemote) {
                try {
                    remote = service.getRemotePreferences(ConfigPreferences.REMOTE_PREFS_GROUP);
                } catch (Throwable ignored) {}
            }

            setRemoteSwitchesEnabled(remote != null, remote);
            exportConfigButton.setEnabled(remote != null);
            importConfigButton.setEnabled(remote != null);
            resetDexKitButton.setEnabled(remote != null);

            if (remote != null) {
                long lastReset = remote.getLong(ConfigPreferences.KEY_DEXKIT_RESET_REQUESTED, 0L);
                String resetText = lastReset > 0L
                        ? new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date(lastReset))
                        : "never";
                dexKitStatusView.setText("Last DexKit cache reset request: " + resetText
                        + "\nTriggering a reset forces R8 Telegram clients to rebuild their DexKit symbol cache.");
            } else {
                dexKitStatusView.setText("Remote preferences unavailable — DexKit cache reset requires PROP_CAP_REMOTE.");
            }

            if (api >= XposedService.API_102) {
                List<HookedTarget> targets = service.getRunningTargets();
                boolean hasTargets = !targets.isEmpty();
                reloadAllButton.setEnabled(hasTargets);
                applyReloadButton.setEnabled(hasTargets && remote != null);
                if (!hasTargets) {
                    TextView empty = monoTextView();
                    empty.setText("No running hooked Telegram processes.");
                    targetsContainer.addView(empty);
                } else {
                    for (HookedTarget target : targets) {
                        addTargetRow(service, target);
                    }
                }
            } else {
                reloadAllButton.setEnabled(false);
                applyReloadButton.setEnabled(false);
                TextView unsupported = monoTextView();
                unsupported.setText("Framework API " + api + " does not support getRunningTargets / hotReloadModule (requires API 102).");
                targetsContainer.addView(unsupported);
            }
        } catch (Throwable t) {
            frameworkInfoView.setText("Service error: " + t.getMessage());
            reloadAllButton.setEnabled(false);
            applyReloadButton.setEnabled(false);
        }
    }

    private void setRemoteSwitchesEnabled(boolean enabled, @Nullable SharedPreferences remote) {
        updatingRemoteUi = true;
        try {
            remoteSyncCheckBox.setEnabled(enabled);
            remoteSyncCheckBox.setChecked(enabled && remote != null
                    && remote.getBoolean(ConfigPreferences.KEY_REMOTE_SYNC_ENABLED, false));
            for (Map.Entry<String, Switch> entry : remoteFeatureSwitches.entrySet()) {
                Switch sw = entry.getValue();
                sw.setEnabled(enabled);
                sw.setChecked(enabled && remote != null && remote.getBoolean(entry.getKey(), false));
            }
        } finally {
            updatingRemoteUi = false;
        }
    }

    private void writeRemoteBoolean(String key, boolean value) {
        XposedService service = XposedServiceManager.getService();
        if (service == null) return;
        try {
            SharedPreferences remote = service.getRemotePreferences(ConfigPreferences.REMOTE_PREFS_GROUP);
            remote.edit()
                    .putBoolean(key, value)
                    .putLong(ConfigPreferences.KEY_REMOTE_UPDATED_AT, System.currentTimeMillis())
                    .apply();
        } catch (Throwable t) {
            Toast.makeText(this, "Failed to save " + key + ": " + t.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void touchRemoteUpdatedAt() {
        XposedService service = XposedServiceManager.getService();
        if (service == null) return;
        try {
            SharedPreferences remote = service.getRemotePreferences(ConfigPreferences.REMOTE_PREFS_GROUP);
            remote.edit().putLong(ConfigPreferences.KEY_REMOTE_UPDATED_AT, System.currentTimeMillis()).apply();
        } catch (Throwable ignored) {}
    }

    private void requestDexKitCacheReset() {
        XposedService service = XposedServiceManager.getService();
        if (service == null) return;
        try {
            SharedPreferences remote = service.getRemotePreferences(ConfigPreferences.REMOTE_PREFS_GROUP);
            remote.edit()
                    .putLong(ConfigPreferences.KEY_DEXKIT_RESET_REQUESTED, System.currentTimeMillis())
                    .apply();
            Toast.makeText(this, "DexKit cache reset requested — reloading targets", Toast.LENGTH_SHORT).show();
            renderService(service);
            hotReloadAll();
        } catch (Throwable t) {
            Toast.makeText(this, "DexKit reset failed: " + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void handleExportUri(@Nullable Uri uri) {
        if (uri == null) return;
        XposedService service = XposedServiceManager.getService();
        if (service == null) {
            Toast.makeText(this, "XposedService not connected", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            SharedPreferences remote = service.getRemotePreferences(ConfigPreferences.REMOTE_PREFS_GROUP);
            String json = ConfigBackupManager.exportToJson(remote.getAll());
            try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                if (os == null) throw new IllegalStateException("Cannot open output stream");
                os.write(json.getBytes(StandardCharsets.UTF_8));
                os.flush();
            }
            Toast.makeText(this, "Config exported successfully", Toast.LENGTH_SHORT).show();
        } catch (Throwable t) {
            Toast.makeText(this, "Export failed: " + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void handleImportUri(@Nullable Uri uri) {
        if (uri == null) return;
        XposedService service = XposedServiceManager.getService();
        if (service == null) {
            Toast.makeText(this, "XposedService not connected", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            String json;
            try (InputStream is = getContentResolver().openInputStream(uri);
                 ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                if (is == null) throw new IllegalStateException("Cannot open input stream");
                byte[] buf = new byte[4096];
                int n;
                while ((n = is.read(buf)) != -1) {
                    baos.write(buf, 0, n);
                }
                json = baos.toString(StandardCharsets.UTF_8.name());
            }
            SharedPreferences remote = service.getRemotePreferences(ConfigPreferences.REMOTE_PREFS_GROUP);
            int imported = ConfigBackupManager.importFromJson(json, remote);
            Toast.makeText(this, "Imported " + imported + " settings", Toast.LENGTH_LONG).show();
            renderService(service);
        } catch (Throwable t) {
            Toast.makeText(this, "Import failed: " + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void addTargetRow(XposedService service, HookedTarget target) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(6), 0, dp(6));

        TextView info = monoTextView();
        info.setText(target.getProcessName()
                + "\npid=" + target.getPid()
                + " uid=" + target.getUid()
                + " state=" + target.getState()
                + " ver=" + target.getLoadedVersionCode());
        LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        row.addView(info, infoLp);

        Button btn = new Button(this);
        btn.setText("Reload");
        btn.setOnClickListener(v -> triggerHotReload(service, target));
        row.addView(btn);

        targetsContainer.addView(row);
    }

    private void toggleRemoteSync(boolean enabled) {
        XposedService service = XposedServiceManager.getService();
        if (service == null) return;
        try {
            SharedPreferences remote = service.getRemotePreferences(ConfigPreferences.REMOTE_PREFS_GROUP);
            remote.edit()
                    .putBoolean(ConfigPreferences.KEY_REMOTE_SYNC_ENABLED, enabled)
                    .putLong(ConfigPreferences.KEY_REMOTE_UPDATED_AT, System.currentTimeMillis())
                    .apply();
            Toast.makeText(this, "Remote Prefs Sync: " + (enabled ? "ON" : "OFF"), Toast.LENGTH_SHORT).show();
        } catch (Throwable t) {
            Toast.makeText(this, "Remote Prefs unavailable: " + t.getMessage(), Toast.LENGTH_LONG).show();
            updatingRemoteUi = true;
            remoteSyncCheckBox.setChecked(!enabled);
            updatingRemoteUi = false;
        }
    }

    private void copyDashboardStatus() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== TeleVip X Companion Status ===\n");
        sb.append(frameworkInfoView.getText()).append("\n\n");
        sb.append("=== Active Scope ===\n");
        sb.append(scopeInfoView.getText()).append("\n");
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("TeleVip X Status", sb.toString()));
            Toast.makeText(this, "Status copied to clipboard", Toast.LENGTH_SHORT).show();
        }
    }

    private void hotReloadAll() {
        XposedService service = XposedServiceManager.getService();
        if (service == null || service.getApiVersion() < XposedService.API_102) return;
        try {
            List<HookedTarget> targets = service.getRunningTargets();
            for (HookedTarget target : targets) {
                triggerHotReload(service, target);
            }
        } catch (Throwable t) {
            Toast.makeText(this, "Error: " + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void triggerHotReload(XposedService service, HookedTarget target) {
        Bundle extras = new Bundle();
        extras.putString("trigger", "ModuleStatusActivity");
        extras.putLong("timestamp", System.currentTimeMillis());

        try {
            service.hotReloadModule(target, extras, (t, result) -> runOnUiThread(() -> {
                String msg = t.getProcessName() + ": " + result.status()
                        + (result.message() != null ? " (" + result.message() + ")" : "");
                Toast.makeText(ModuleStatusActivity.this, msg, Toast.LENGTH_LONG).show();
                if (result.status() == HotReloadResult.Status.SUCCEEDED
                        || result.status() == HotReloadResult.Status.FAILED) {
                    renderService(XposedServiceManager.getService());
                }
            }));
        } catch (Throwable t) {
            Toast.makeText(this, "Hot reload failed: " + t.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private LinearLayout.LayoutParams marginStartParams(int dpVal) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginStart(dp(dpVal));
        return lp;
    }

    private TextView sectionHeader(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(0, dp(14), 0, dp(6));
        return tv;
    }

    private TextView monoTextView() {
        TextView tv = new TextView(this);
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tv.setTextIsSelectable(true);
        return tv;
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics()));
    }
}
