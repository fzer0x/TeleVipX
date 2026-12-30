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
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.tabs.TabLayout;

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
import io.github.fzer0x.televipx.R;
import io.github.fzer0x.televipx.language.Keys;
import io.github.fzer0x.televipx.xposed.XposedServiceManager;
import io.github.libxposed.service.HookedTarget;
import io.github.libxposed.service.HotReloadResult;
import io.github.libxposed.service.XposedService;

/**
 * Material 3 Companion App powered by libxposed API 102 {@link XposedService}:
 * - Status Tab: Framework diagnostics, running hooked targets & live Hot Reload, active scope
 * - Remote Config Tab: Centralized Remote Preferences editor across all scoped Telegram clients
 * - Backup & Tools Tab: Type-safe JSON Config Backup & Restore (SAF) and DexKit cache manager
 */
public class ModuleStatusActivity extends AppCompatActivity implements XposedServiceManager.ServiceStateListener {

    private static final class FeatureSpec {
        final String key;
        @StringRes
        final int labelRes;

        FeatureSpec(String key, @StringRes int labelRes) {
            this.key = key;
            this.labelRes = labelRes;
        }
    }

    private static final FeatureSpec[] REMOTE_FEATURE_SPECS = new FeatureSpec[]{
            new FeatureSpec(Keys.HideSeenPrivateChat, R.string.feat_hide_seen_private),
            new FeatureSpec(Keys.HideSeenChannel, R.string.feat_hide_seen_channel),
            new FeatureSpec(Keys.HideReadMessageContents, R.string.feat_hide_voice_read),
            new FeatureSpec(Keys.MarkReadAfterSend, R.string.feat_mark_read_after_send),
            new FeatureSpec(Keys.HideTyping, R.string.feat_hide_typing),
            new FeatureSpec(Keys.HideStoryView, R.string.feat_hide_story_view),
            new FeatureSpec(Keys.HideOnline, R.string.feat_hide_online),
            new FeatureSpec(Keys.HidePhone, R.string.feat_hide_phone),
            new FeatureSpec(Keys.ShowDeletedMessages, R.string.feat_show_deleted),
            new FeatureSpec(Keys.SaveEditsHistory, R.string.feat_save_edits),
            new FeatureSpec(Keys.ShowMessageID, R.string.feat_show_msg_id),
            new FeatureSpec(Keys.SecretMediaSave, R.string.feat_secret_media_save),
            new FeatureSpec(Keys.PreventMedia, R.string.feat_prevent_media),
            new FeatureSpec(Keys.EnableSavingStories, R.string.feat_save_stories),
            new FeatureSpec(Keys.EnableVoiceMessageSaving, R.string.feat_voice_to_music),
            new FeatureSpec(Keys.DownloadSpeed, R.string.feat_download_speed),
            new FeatureSpec(Keys.RemovesContentSaving, R.string.feat_remove_content_saving),
            new FeatureSpec(Keys.BlockSponsoredMessages, R.string.feat_block_sponsored),
            new FeatureSpec(Keys.TelegramPremium, R.string.feat_local_premium),
            new FeatureSpec(Keys.DisableStories, R.string.feat_disable_stories),
            new FeatureSpec(Keys.HideUpdateApp, R.string.feat_hide_update)
    };

    private TextView healthBadgeView;
    private TextView frameworkInfoView;
    private TextView scopeInfoView;
    private TextView dexKitStatusView;
    private LinearLayout targetsContainer;
    private LinearLayout remoteConfigContainer;
    private View tabStatusContainer;
    private View tabRemoteContainer;
    private View tabToolsContainer;
    private ScrollView contentScrollView;

    private MaterialButton refreshButton;
    private MaterialButton reloadAllButton;
    private MaterialButton copyStatusButton;
    private MaterialButton copyBugReportButton;
    private MaterialButton applyReloadButton;
    private MaterialButton exportConfigButton;
    private MaterialButton importConfigButton;
    private MaterialButton resetDexKitButton;
    private MaterialSwitch remoteSyncSwitch;

    private boolean updatingRemoteUi = false;
    private final Map<String, MaterialSwitch> remoteFeatureSwitches = new LinkedHashMap<>();

    private ActivityResultLauncher<String> exportLauncher;
    private ActivityResultLauncher<String[]> importLauncher;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_module_status);

        exportLauncher = registerForActivityResult(
                new ActivityResultContracts.CreateDocument("application/json"),
                this::handleExportUri
        );
        importLauncher = registerForActivityResult(
                new ActivityResultContracts.OpenDocument(),
                this::handleImportUri
        );

        bindViews();
        applyEdgeToEdgeInsets();
        setupTabs();
        buildRemoteFeatureSwitches();
        setupActions();
    }

    private void bindViews() {
        healthBadgeView = findViewById(R.id.healthBadgeView);
        frameworkInfoView = findViewById(R.id.frameworkInfoView);
        scopeInfoView = findViewById(R.id.scopeInfoView);
        dexKitStatusView = findViewById(R.id.dexKitStatusView);
        targetsContainer = findViewById(R.id.targetsContainer);
        remoteConfigContainer = findViewById(R.id.remoteConfigContainer);
        tabStatusContainer = findViewById(R.id.tabStatusContainer);
        tabRemoteContainer = findViewById(R.id.tabRemoteContainer);
        tabToolsContainer = findViewById(R.id.tabToolsContainer);
        contentScrollView = findViewById(R.id.contentScrollView);

        refreshButton = findViewById(R.id.refreshButton);
        reloadAllButton = findViewById(R.id.reloadAllButton);
        copyStatusButton = findViewById(R.id.copyStatusButton);
        copyBugReportButton = findViewById(R.id.copyBugReportButton);
        applyReloadButton = findViewById(R.id.applyReloadButton);
        exportConfigButton = findViewById(R.id.exportConfigButton);
        importConfigButton = findViewById(R.id.importConfigButton);
        resetDexKitButton = findViewById(R.id.resetDexKitButton);
        remoteSyncSwitch = findViewById(R.id.remoteSyncSwitch);
    }

    private void applyEdgeToEdgeInsets() {
        AppBarLayout appBar = findViewById(R.id.appBarLayout);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.rootContainer), (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            appBar.setPadding(bars.left, bars.top, bars.right, 0);
            contentScrollView.setPadding(bars.left, 0, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    private void setupTabs() {
        TabLayout tabLayout = findViewById(R.id.tabLayout);
        tabLayout.addTab(tabLayout.newTab().setText(R.string.tab_status));
        tabLayout.addTab(tabLayout.newTab().setText(R.string.tab_remote_config));
        tabLayout.addTab(tabLayout.newTab().setText(R.string.tab_tools));
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                int pos = tab.getPosition();
                tabStatusContainer.setVisibility(pos == 0 ? View.VISIBLE : View.GONE);
                tabRemoteContainer.setVisibility(pos == 1 ? View.VISIBLE : View.GONE);
                tabToolsContainer.setVisibility(pos == 2 ? View.VISIBLE : View.GONE);
                contentScrollView.scrollTo(0, 0);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
                contentScrollView.smoothScrollTo(0, 0);
            }
        });
    }

    private void setupActions() {
        refreshButton.setOnClickListener(v -> renderService(XposedServiceManager.getService()));
        reloadAllButton.setOnClickListener(v -> hotReloadAll());
        copyStatusButton.setOnClickListener(v -> copyDashboardStatus());
        copyBugReportButton.setOnClickListener(v -> copyGitHubBugReport());

        remoteSyncSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (updatingRemoteUi) return;
            toggleRemoteSync(isChecked);
        });

        applyReloadButton.setOnClickListener(v -> {
            touchRemoteUpdatedAt();
            hotReloadAll();
        });

        exportConfigButton.setOnClickListener(v -> {
            String ts = new SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(new Date());
            exportLauncher.launch("televipx_backup_" + ts + ".json");
        });
        importConfigButton.setOnClickListener(v ->
                importLauncher.launch(new String[]{"application/json", "text/plain", "*/*"}));

        resetDexKitButton.setOnClickListener(v -> requestDexKitCacheReset());
    }

    private void buildRemoteFeatureSwitches() {
        remoteConfigContainer.removeAllViews();
        remoteFeatureSwitches.clear();
        for (FeatureSpec spec : REMOTE_FEATURE_SPECS) {
            final String key = spec.key;
            MaterialSwitch sw = new MaterialSwitch(this);
            sw.setText(spec.labelRes);
            sw.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            sw.setPadding(0, dp(4), 0, dp(4));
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
            healthBadgeView.setText(R.string.health_disconnected);
            frameworkInfoView.setText(R.string.service_not_connected);
            scopeInfoView.setText(R.string.scope_unavailable);
            dexKitStatusView.setText(R.string.dexkit_connect_hint);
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

            frameworkInfoView.setText(getString(
                    R.string.fw_info_format,
                    service.getFrameworkName(),
                    service.getFrameworkVersion(),
                    service.getFrameworkVersionCode(),
                    api,
                    getString(api >= XposedService.API_102 ? R.string.fw_api_ready : R.string.fw_api_legacy),
                    caps.isEmpty() ? getString(R.string.fw_caps_none) : String.join(", ", caps)
            ));

            List<String> scope = service.getScope();
            scopeInfoView.setText(scope.isEmpty() ? getString(R.string.scope_empty) : String.join("\n", scope));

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
                        : getString(R.string.dexkit_never);
                dexKitStatusView.setText(getString(R.string.dexkit_last_reset, resetText));
            } else {
                dexKitStatusView.setText(R.string.dexkit_remote_unavailable);
            }

            if (api >= XposedService.API_102) {
                List<HookedTarget> targets = service.getRunningTargets();
                boolean hasTargets = !targets.isEmpty();
                healthBadgeView.setText(hasTargets
                        ? getString(R.string.health_ok_targets, targets.size())
                        : getString(R.string.health_connected_idle));
                reloadAllButton.setEnabled(hasTargets);
                applyReloadButton.setEnabled(hasTargets && remote != null);
                if (!hasTargets) {
                    TextView empty = monoTextView();
                    empty.setText(R.string.targets_empty);
                    targetsContainer.addView(empty);
                } else {
                    for (HookedTarget target : targets) {
                        addTargetRow(service, target);
                    }
                }
            } else {
                healthBadgeView.setText(getString(R.string.health_legacy_api, api));
                reloadAllButton.setEnabled(false);
                applyReloadButton.setEnabled(false);
                TextView unsupported = monoTextView();
                unsupported.setText(getString(R.string.targets_api_unsupported, api));
                targetsContainer.addView(unsupported);
            }
        } catch (Throwable t) {
            frameworkInfoView.setText(getString(R.string.service_error, String.valueOf(t.getMessage())));
            reloadAllButton.setEnabled(false);
            applyReloadButton.setEnabled(false);
        }
    }

    private void setRemoteSwitchesEnabled(boolean enabled, @Nullable SharedPreferences remote) {
        updatingRemoteUi = true;
        try {
            remoteSyncSwitch.setEnabled(enabled);
            remoteSyncSwitch.setChecked(enabled && remote != null
                    && remote.getBoolean(ConfigPreferences.KEY_REMOTE_SYNC_ENABLED, false));
            for (Map.Entry<String, MaterialSwitch> entry : remoteFeatureSwitches.entrySet()) {
                MaterialSwitch sw = entry.getValue();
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
            Toast.makeText(this, getString(R.string.toast_save_failed, key, String.valueOf(t.getMessage())),
                    Toast.LENGTH_SHORT).show();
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
            Toast.makeText(this, R.string.toast_dexkit_requested, Toast.LENGTH_SHORT).show();
            renderService(service);
            hotReloadAll();
        } catch (Throwable t) {
            Toast.makeText(this, getString(R.string.toast_dexkit_failed, String.valueOf(t.getMessage())),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void handleExportUri(@Nullable Uri uri) {
        if (uri == null) return;
        XposedService service = XposedServiceManager.getService();
        if (service == null) {
            Toast.makeText(this, R.string.toast_service_not_connected, Toast.LENGTH_SHORT).show();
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
            Toast.makeText(this, R.string.toast_export_success, Toast.LENGTH_SHORT).show();
        } catch (Throwable t) {
            Toast.makeText(this, getString(R.string.toast_export_failed, String.valueOf(t.getMessage())),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void handleImportUri(@Nullable Uri uri) {
        if (uri == null) return;
        XposedService service = XposedServiceManager.getService();
        if (service == null) {
            Toast.makeText(this, R.string.toast_service_not_connected, Toast.LENGTH_SHORT).show();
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
            Toast.makeText(this, getString(R.string.toast_import_success, imported), Toast.LENGTH_LONG).show();
            renderService(service);
        } catch (Throwable t) {
            Toast.makeText(this, getString(R.string.toast_import_failed, String.valueOf(t.getMessage())),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void addTargetRow(XposedService service, HookedTarget target) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(6), 0, dp(6));

        TextView info = monoTextView();
        info.setText(getString(
                R.string.target_info_format,
                target.getProcessName(),
                target.getPid(),
                target.getUid(),
                String.valueOf(target.getState()),
                target.getLoadedVersionCode()
        ));
        LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        row.addView(info, infoLp);

        MaterialButton btn = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btn.setText(R.string.btn_reload);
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
            Toast.makeText(this, enabled ? R.string.toast_remote_sync_on : R.string.toast_remote_sync_off,
                    Toast.LENGTH_SHORT).show();
        } catch (Throwable t) {
            Toast.makeText(this, getString(R.string.toast_remote_unavailable, String.valueOf(t.getMessage())),
                    Toast.LENGTH_LONG).show();
            updatingRemoteUi = true;
            remoteSyncSwitch.setChecked(!enabled);
            updatingRemoteUi = false;
        }
    }

    private void copyGitHubBugReport() {
        StringBuilder sb = new StringBuilder();
        sb.append("### TeleVip X Bug Report\n\n");
        sb.append("**Describe the issue:**\n<!-- What happened and how to reproduce? -->\n\n");
        sb.append("<details>\n<summary>Companion Diagnostics (PII-Sanitized)</summary>\n\n```text\n");
        sb.append("Android: ").append(android.os.Build.VERSION.RELEASE)
                .append(" (SDK ").append(android.os.Build.VERSION.SDK_INT).append(")\n");
        sb.append("Health: ").append(healthBadgeView.getText()).append("\n");
        sb.append(frameworkInfoView.getText()).append("\n\n");
        sb.append("=== Active Scope ===\n");
        sb.append(scopeInfoView.getText()).append("\n```\n</details>\n");
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("TeleVip X Bug Report", sb.toString()));
            Toast.makeText(this, R.string.toast_bugreport_copied, Toast.LENGTH_SHORT).show();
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
            Toast.makeText(this, R.string.toast_status_copied, Toast.LENGTH_SHORT).show();
        }
    }

    private void hotReloadAll() {
        XposedService service = XposedServiceManager.getService();
        if (service == null || service.getApiVersion() < XposedService.API_102) return;
        try {
            List<HookedTarget> targets = service.getRunningTargets();
            for (HookedTarget target : targets) {
                if (!isReloadableTarget(target)) continue;
                triggerHotReload(service, target);
            }
        } catch (Throwable t) {
            Toast.makeText(this, getString(R.string.toast_generic_error, String.valueOf(t.getMessage())),
                    Toast.LENGTH_LONG).show();
        }
    }

    private boolean isReloadableTarget(HookedTarget target) {
        if (target == null) return false;
        String proc = target.getProcessName();
        if ("android".equals(proc) || "system".equals(proc) || "system_server".equals(proc)) {
            return false;
        }
        String state = String.valueOf(target.getState());
        return !"DETACHED".equalsIgnoreCase(state) && !"UNLOADED".equalsIgnoreCase(state);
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
            Toast.makeText(this, getString(R.string.toast_hot_reload_failed, String.valueOf(t.getMessage())),
                    Toast.LENGTH_LONG).show();
        }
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
