package io.github.fzer0x.televipx.settings.ui;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;

import java.util.List;

import io.github.fzer0x.televipx.Configs.ConfigItem;
import io.github.fzer0x.televipx.Configs.ConfigManager;
import io.github.fzer0x.televipx.Audio;
import io.github.fzer0x.televipx.application.AndroidUtilities;
import io.github.fzer0x.televipx.language.Keys;
import io.github.fzer0x.televipx.language.Translator;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.settings.adapter.ListAdapter;
import io.github.fzer0x.televipx.settings.controller.SettingsController;
import io.github.fzer0x.televipx.ui.TelegramStyle;
import io.github.fzer0x.televipx.ui.ThemeColors;
import io.github.fzer0x.televipx.utils.DialogUtils;
import io.github.fzer0x.televipx.utils.Utils;
import io.github.fzer0x.televipx.virtuals.androidx.ViewHolder;
import io.github.fzer0x.televipx.virtuals.messenger.browser.Browser;
import io.github.fzer0x.televipx.ui.Cells.ExpandableTextCheckCell;
import io.github.fzer0x.televipx.virtuals.ui.Cells.HeaderCell;
import io.github.fzer0x.televipx.virtuals.ui.Cells.TextCheckCell;
import io.github.fzer0x.televipx.ui.Cells.TextInfoCell;
import io.github.fzer0x.televipx.virtuals.ui.Cells.TextSettingsCell;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class SettingsAdapter {

    private static boolean isLongText = false;
    private static String searchQuery = "";
    private static List<ConfigItem> cachedVisibleItems = null;

    public static void setSearchQuery(String query) {
        String normalized = query != null ? query.trim().toLowerCase(java.util.Locale.ROOT) : "";
        if (!normalized.equals(searchQuery)) {
            searchQuery = normalized;
            cachedVisibleItems = null;
        }
    }

    public static List<ConfigItem> getVisibleItems() {
        List<ConfigItem> all = ConfigManager.getItems();
        if (searchQuery.isEmpty()) {
            return all;
        }
        if (cachedVisibleItems != null) {
            return cachedVisibleItems;
        }
        java.util.ArrayList<ConfigItem> filtered = new java.util.ArrayList<>();
        ConfigItem pendingHeader = null;
        for (ConfigItem item : all) {
            if (item == null) continue;
            int type = item.getType();
            if (type == ConfigItem.HEADER) {
                pendingHeader = item;
                continue;
            }
            if (type == ConfigItem.DIVIDER || type == ConfigItem.INFO) {
                continue;
            }
            if (matchesSearch(item, searchQuery)) {
                if (pendingHeader != null) {
                    filtered.add(pendingHeader);
                    pendingHeader = null;
                }
                filtered.add(item);
            }
        }
        cachedVisibleItems = filtered;
        return filtered;
    }

    private static boolean matchesSearch(ConfigItem item, String query) {
        if (item.getKey() != null) {
            String title = Translator.get(item.getKey());
            if (title != null && title.toLowerCase(java.util.Locale.ROOT).contains(query)) {
                return true;
            }
            if (item.getKey().toLowerCase(java.util.Locale.ROOT).contains(query)) {
                return true;
            }
        }
        if (item.getType() == ConfigItem.EXPANDABLE_SWITCH && item.getChildren() != null) {
            for (ConfigItem child : item.getChildren()) {
                if (child != null && matchesSearch(child, query)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static int getRow(int position) { return getVisibleItems().get(position).getType(); }

    public static int getRowCount() {
        return getVisibleItems().size();
    }

    public static void onBindViewHolder(Object holder, SettingsController settingsController, int position, int viewType) {
        try {
            List<ConfigItem> items = getVisibleItems();
            ConfigItem item = items.get(position);
            boolean divider = TelegramStyle.shouldShowDivider(position, items);

            switch (viewType) {
                case ConfigItem.HEADER:
                    HeaderCellHolder headerCell = new HeaderCellHolder(holder);
                    headerCell.cell.setText(Translator.get(item.getKey()));
                    headerCell.cell.getView().setBackground(TelegramStyle.createCardItemBackground(position, items, false));
                    break;

                case ConfigItem.SWITCH:
                    TextCheckCellHolder textCheck = new TextCheckCellHolder(holder);
                    if (item.getValue() != null) {
                        textCheck.cell.setTextAndValueAndCheck(
                                Translator.get(item.getKey()),
                                item.getValue(),
                                item.isEnable(),
                                true,
                                divider
                        );
                    } else if (item.isRestartRequired()) {
                        textCheck.cell.setTextAndValueAndCheck(
                                Translator.get(item.getKey()),
                                Translator.get(Keys.RestartRequired),
                                item.isEnable(),
                                true,
                                divider
                        );
                    } else {
                        textCheck.cell.setTextAndCheck(
                                Translator.get(item.getKey()),
                                item.isEnable(),
                                divider
                        );
                    }
                    textCheck.cell.getTextView().setLines(0);
                    textCheck.cell.getTextView().setMaxLines(0);
                    textCheck.cell.getTextView().setSingleLine(false);
                    textCheck.cell.getTextView().setEllipsize(null);
                    textCheck.cell.getView().setBackground(TelegramStyle.createCardItemBackground(position, items, true));
                    break;
                case ConfigItem.EXPANDABLE_SWITCH:
                    ExpandableTextCheckCellHolder expandableTextCheck = new ExpandableTextCheckCellHolder(holder);
                    expandableTextCheck.cell.setShowDivider(divider);
                    expandableTextCheck.cell.setOnStateChanged(() -> {
                        if (settingsController.settingsActivity != null) {
                            settingsController.settingsActivity.refreshHeaderStatus();
                        }
                    });
                    expandableTextCheck.cell.addChildren(item);
                    expandableTextCheck.cell.setBackground(TelegramStyle.createCardItemBackground(position, items, false));
                    break;
                case ConfigItem.TEXT:
                    TextSettingsCellHolder settingsCell = new TextSettingsCellHolder(holder);
                    settingsCell.cell.getTextView().setTextColor(ThemeColors.getTextColor());
                    if (item.getKey().equals(Keys.Calendar)) {
                        String value = null;
                        switch (item.getCustomCalendar()) {
                            case 0:
                                value = Translator.get(Keys.Gregorian);
                                break;
                            case 1:
                                value = Translator.get(Keys.Hijri);
                                break;
                            case 2:
                                value = Translator.get(Keys.Persian);
                                break;
                        }
                        settingsCell.cell.setTextAndValue(Translator.get(item.getKey()), value, false, divider);
                    } else if (item.getKey().equals(Keys.GhostExceptions)) {
                        String val = Translator.get(Keys.GhostExceptionsCount,
                                io.github.fzer0x.televipx.features.ghostMode.GhostModeExceptions.getCount());
                        settingsCell.cell.setTextAndValue(Translator.get(item.getKey()), val, false, divider);
                    } else if (item.getKey().equals(Keys.PerChatProfiles)) {
                        String val = Translator.get(Keys.GhostExceptionsCount,
                                io.github.fzer0x.televipx.features.privacy.PerChatPrivacyManager.getCustomProfileCount());
                        settingsCell.cell.setTextAndValue(Translator.get(item.getKey()), val, false, divider);
                    } else if (item.getKey().equals(Keys.GhostSchedule)) {
                        String val;
                        if (!io.github.fzer0x.televipx.features.ghostMode.GhostSchedule.isEnabled()) {
                            val = Translator.get(Keys.GhostScheduleOff);
                        } else if (io.github.fzer0x.televipx.features.ghostMode.GhostSchedule.isScheduleActiveNow()) {
                            val = Translator.get(Keys.GhostScheduleActive) + " · "
                                    + io.github.fzer0x.televipx.features.ghostMode.GhostSchedule.formatCurrentRange();
                        } else {
                            val = io.github.fzer0x.televipx.features.ghostMode.GhostSchedule.formatCurrentRange();
                        }
                        settingsCell.cell.setTextAndValue(Translator.get(item.getKey()), val, false, divider);
                    } else if (item.getKey().equals(Keys.DownloadSpeedMode)) {
                        int preset = io.github.fzer0x.televipx.Configs.ConfigPreferences.getInt(Keys.DownloadSpeedMode);
                        String val = preset == 1 ? Translator.get(Keys.SpeedFast)
                                : preset == 2 ? Translator.get(Keys.SpeedUltra)
                                : Translator.get(Keys.SpeedNormal);
                        settingsCell.cell.setTextAndValue(Translator.get(item.getKey()), val, false, divider);
                    } else if (item.getKey().equals(Keys.DeletedMarkerStyle)) {
                        int style = io.github.fzer0x.televipx.Configs.ConfigPreferences.getInt(Keys.DeletedMarkerStyle);
                        String val = style == 1 ? Translator.get(Keys.MarkerTrashIcon)
                                : style == 2 ? Translator.get(Keys.MarkerIconAndText)
                                : Translator.get(Keys.MarkerText);
                        settingsCell.cell.setTextAndValue(Translator.get(item.getKey()), val, false, divider);
                    } else if (item.getKey().equals(Keys.EditsHistoryRetention)) {
                        int mode = io.github.fzer0x.televipx.Configs.ConfigPreferences.getInt(Keys.EditsHistoryRetention);
                        String val = mode == io.github.fzer0x.televipx.Database.MessageDatabase.RETENTION_30_DAYS
                                ? Translator.get(Keys.Retention30Days)
                                : mode == io.github.fzer0x.televipx.Database.MessageDatabase.RETENTION_365_DAYS
                                ? Translator.get(Keys.Retention365Days)
                                : Translator.get(Keys.Retention90Days);
                        settingsCell.cell.setTextAndValue(Translator.get(item.getKey()), val, false, divider);
                    } else if (item.getKey().equals(Keys.ClearEditsHistory)) {
                        String sizeStr = io.github.fzer0x.televipx.Database.MessageDatabase.formatSize(
                                io.github.fzer0x.televipx.Database.MessageDatabase.getDatabaseSizeBytes()
                        );
                        settingsCell.cell.setTextAndValue(Translator.get(item.getKey()), sizeStr, false, divider);
                        settingsCell.cell.getTextView().setTextColor(ThemeColors.getDangerColor());
                    } else if (item.getKey().equals(Keys.KeywordFilter)) {
                        String val = Translator.get(Keys.KeywordFilterCount,
                                io.github.fzer0x.televipx.features.messages.KeywordFilter.getRuleCount());
                        settingsCell.cell.setTextAndValue(Translator.get(item.getKey()), val, false, divider);
                    } else if (item.getKey().equals(Keys.ConfigPresets)) {
                        settingsCell.cell.setText(Translator.get(item.getKey()), divider);
                        settingsCell.cell.getTextView().setTextColor(ThemeColors.getTextBlueColor());
                    } else {
                        settingsCell.cell.setText(Translator.get(item.getKey()), divider);
                        if (item.getKey().equals(Keys.RestartApp)) {
                            settingsCell.cell.getTextView().setTextColor(ThemeColors.getDangerColor());
                        } else {
                            settingsCell.cell.getTextView().setTextColor(ThemeColors.getTextBlueColor());
                        }
                    }
                    settingsCell.cell.getView().setBackground(TelegramStyle.createCardItemBackground(position, items, true));
                    break;
                case ConfigItem.DIVIDER:
                    ShadowSectionCellHolder shadowSectionCell = new ShadowSectionCellHolder(holder);
                    shadowSectionCell.cell.setBackgroundColor(ThemeColors.getBackgroundGrayColor());
                    if (shadowSectionCell.cell.getLayoutParams() != null) {
                        shadowSectionCell.cell.getLayoutParams().height = AndroidUtilities.dp(12);
                    } else {
                        shadowSectionCell.cell.setMinimumHeight(AndroidUtilities.dp(12));
                    }
                    break;
                case ConfigItem.INFO:
                    TextInfoCellHolder textInfoCell = new TextInfoCellHolder(holder);
                    TextView textView = textInfoCell.text.getTextView();
                    if (item.getKey().equals(Keys.OfflineVisibilityInfo)) {
                        textView.setMaxLines(2);
                        textView.setEllipsize(TextUtils.TruncateAt.END);
                        textView.setText(Translator.get(Keys.OfflineVisibilityInfo));
                        if (textView.getMaxLines() == 2) {
                            isLongText = false;
                        }
                        textView.setOnClickListener(v -> {
                            if (!isLongText) {
                                textView.setMaxLines(Integer.MAX_VALUE);
                                textView.setEllipsize(null);
                                isLongText = true;
                            } else {
                                textView.setMaxLines(2);
                                textView.setEllipsize(TextUtils.TruncateAt.END);
                                textView.setText(Translator.get(Keys.OfflineVisibilityInfo));
                                isLongText = false;
                            }
                        });
                    }
                    break;
            }
            ViewHolder viewHolder = new ViewHolder(holder);

            viewHolder.getItemView().setOnLongClickListener(v -> {
                playAudio(settingsController.getContext());
                return true;
            });

            viewHolder.getItemView().setOnClickListener(v -> {

                if (viewType == ConfigItem.SWITCH) {
                    TextCheckCellHolder textCheck = new TextCheckCellHolder(holder);
                    boolean checked = !textCheck.cell.isChecked();
                    textCheck.cell.setChecked(checked);
                    item.setEnable(checked);
                    item.run();
                    if (settingsController.settingsActivity != null) {
                        settingsController.settingsActivity.refreshHeaderStatus();
                    }
                } else if (viewType == ConfigItem.TEXT) {
                    switch (item.getKey()) {
                        case Keys.DeveloperChannel:
                            settingsController.hide();
                            Browser.openUrl(settingsController.getContext(), "https://t.me/+gZj737b2yho4ODdi");
                            break;
                        case Keys.RestartApp:
                            Intent intent = settingsController.getContext()
                                    .getPackageManager()
                                    .getLaunchIntentForPackage(Utils.pkgName);

                            if (intent != null) {
                                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                settingsController.getContext().startActivity(intent);
                            }

                            ((Activity) settingsController.getContext()).finishAffinity();
                            android.os.Process.killProcess(android.os.Process.myPid());
                            break;
                        case Keys.Calendar:
                            Dialog dlg = DialogUtils.createSingleChoiceDialog((Activity) settingsController.getContext(), new String[]{
                                            Translator.get(Keys.Gregorian), Translator.get(Keys.Hijri), Translator.get(Keys.Persian)},
                                    Translator.get(Keys.Calendar), item.getCustomCalendar(), (dialog, which) -> {
                                        item.setCustomCalendar(which);
                                        item.run();
                                        if (settingsController.settingsActivity.listView.getAdapter() != null) {
                                            settingsController.settingsActivity.listView.getAdapter().notifyItemChanged(position);
                                        }
                                    });
                            dlg.show();
                            break;
                        case Keys.DownloadSpeedMode:
                            int curSpeed = io.github.fzer0x.televipx.Configs.ConfigPreferences.getInt(Keys.DownloadSpeedMode);
                            Dialog speedDlg = DialogUtils.createSingleChoiceDialog((Activity) settingsController.getContext(), new String[]{
                                            Translator.get(Keys.SpeedNormal), Translator.get(Keys.SpeedFast), Translator.get(Keys.SpeedUltra)},
                                    Translator.get(Keys.DownloadSpeedMode), curSpeed, (dialog, which) -> {
                                        io.github.fzer0x.televipx.Configs.ConfigPreferences.putInt(Keys.DownloadSpeedMode, which);
                                        if (settingsController.settingsActivity.listView.getAdapter() != null) {
                                            settingsController.settingsActivity.listView.getAdapter().notifyItemChanged(position);
                                        }
                                    });
                            speedDlg.show();
                            break;
                        case Keys.DeletedMarkerStyle:
                            int curStyle = io.github.fzer0x.televipx.Configs.ConfigPreferences.getInt(Keys.DeletedMarkerStyle);
                            Dialog styleDlg = DialogUtils.createSingleChoiceDialog((Activity) settingsController.getContext(), new String[]{
                                            Translator.get(Keys.MarkerText), Translator.get(Keys.MarkerTrashIcon), Translator.get(Keys.MarkerIconAndText)},
                                    Translator.get(Keys.DeletedMarkerStyle), curStyle, (dialog, which) -> {
                                        io.github.fzer0x.televipx.Configs.ConfigPreferences.putInt(Keys.DeletedMarkerStyle, which);
                                        if (settingsController.settingsActivity.listView.getAdapter() != null) {
                                            settingsController.settingsActivity.listView.getAdapter().notifyItemChanged(position);
                                        }
                                    });
                            styleDlg.show();
                            break;
                        case Keys.EditsHistoryRetention:
                            int curRet = io.github.fzer0x.televipx.Configs.ConfigPreferences.getInt(Keys.EditsHistoryRetention);
                            int checkedIdx = curRet == io.github.fzer0x.televipx.Database.MessageDatabase.RETENTION_30_DAYS ? 0
                                    : curRet == io.github.fzer0x.televipx.Database.MessageDatabase.RETENTION_365_DAYS ? 2 : 1;
                            Dialog retDlg = DialogUtils.createSingleChoiceDialog((Activity) settingsController.getContext(), new String[]{
                                            Translator.get(Keys.Retention30Days),
                                            Translator.get(Keys.Retention90Days),
                                            Translator.get(Keys.Retention365Days)},
                                    Translator.get(Keys.EditsHistoryRetention), checkedIdx, (dialog, which) -> {
                                        int mapped = which == 0
                                                ? io.github.fzer0x.televipx.Database.MessageDatabase.RETENTION_30_DAYS
                                                : which == 2
                                                ? io.github.fzer0x.televipx.Database.MessageDatabase.RETENTION_365_DAYS
                                                : io.github.fzer0x.televipx.Database.MessageDatabase.RETENTION_90_DAYS;
                                        io.github.fzer0x.televipx.Configs.ConfigPreferences.putInt(Keys.EditsHistoryRetention, mapped);
                                        io.github.fzer0x.televipx.features.messages.SaveEditsHistory.pruneEditHistory();
                                        if (settingsController.settingsActivity.listView.getAdapter() != null) {
                                            settingsController.settingsActivity.listView.getAdapter().notifyItemChanged(position);
                                        }
                                    });
                            retDlg.show();
                            break;
                        case Keys.ClearEditsHistory:
                            new android.app.AlertDialog.Builder(settingsController.getContext())
                                    .setTitle(Translator.get(Keys.ClearEditsHistory))
                                    .setMessage(Translator.get(Keys.ClearEditsHistoryConfirm))
                                    .setPositiveButton(Translator.get(Keys.Done), (dialog, which) -> {
                                        io.github.fzer0x.televipx.features.messages.SaveEditsHistory.clearEditHistory(() -> {
                                            AndroidUtilities.runOnUIThread(() -> {
                                                android.widget.Toast.makeText(
                                                        settingsController.getContext(),
                                                        Translator.get(Keys.EditsHistoryCleared),
                                                        android.widget.Toast.LENGTH_SHORT
                                                ).show();
                                                if (settingsController.settingsActivity != null
                                                        && settingsController.settingsActivity.listView != null
                                                        && settingsController.settingsActivity.listView.getAdapter() != null) {
                                                    settingsController.settingsActivity.listView.getAdapter().notifyItemChanged(position);
                                                }
                                            });
                                        });
                                    })
                                    .setNegativeButton(Translator.get(Keys.Cancel), null)
                                    .show();
                            break;
                        case Keys.PerChatProfiles:
                            io.github.fzer0x.televipx.features.privacy.PerChatPrivacyDialog.showProfilesManager(
                                    settingsController.getContext(),
                                    () -> {
                                        if (settingsController.settingsActivity != null
                                                && settingsController.settingsActivity.listView != null
                                                && settingsController.settingsActivity.listView.getAdapter() != null) {
                                            settingsController.settingsActivity.listView.getAdapter().notifyItemChanged(position);
                                        }
                                    }
                            );
                            break;
                        case Keys.GhostSchedule:
                            showGhostScheduleDialog(settingsController, position);
                            break;
                        case Keys.KeywordFilter:
                            showKeywordFilterDialog(settingsController, position);
                            break;
                        case Keys.ConfigPresets:
                            showConfigPresetsDialog(settingsController);
                            break;
                        case Keys.GhostExceptions:
                            showGhostExceptionsDialog(settingsController, position);
                            break;
                        case Keys.ModuleStatus:
                            showModuleStatusDialog(settingsController.getContext());
                            break;
                    }
                }
            });

        } catch (Throwable t){
            Logger.e(t);
        }

    }

    public static class HeaderCellHolder {
        HeaderCell cell;

        public HeaderCellHolder(Object obj) {
            Object raw = obj instanceof ListAdapter.HeaderCellHolder
                    ? ((ListAdapter.HeaderCellHolder) obj).headerCell
                    : ReflectHelper.getObjectField(obj, "headerCell");
            cell = new HeaderCell(raw);
        }
    }

    public static class TextCheckCellHolder {
        TextCheckCell cell;

        public TextCheckCellHolder(Object obj) {
            Object raw = obj instanceof ListAdapter.TextCheckCellHolder
                    ? ((ListAdapter.TextCheckCellHolder) obj).textCheckCell
                    : ReflectHelper.getObjectField(obj, "textCheckCell");
            cell = new TextCheckCell(raw);
        }
    }

    public static class ExpandableTextCheckCellHolder {
        ExpandableTextCheckCell cell;

        public ExpandableTextCheckCellHolder(Object obj) {
            cell = obj instanceof ListAdapter.ExpandableTextCheckCellHolder
                    ? ((ListAdapter.ExpandableTextCheckCellHolder) obj).expandableTextCheckCell
                    : (ExpandableTextCheckCell) ReflectHelper.getObjectField(obj, "expandableTextCheckCell");
        }
    }

    public static class TextSettingsCellHolder {
        TextSettingsCell cell;

        public TextSettingsCellHolder(Object obj) {
            Object raw = obj instanceof ListAdapter.TextSettingsCellHolder
                    ? ((ListAdapter.TextSettingsCellHolder) obj).textSettingsCell
                    : ReflectHelper.getObjectField(obj, "textSettingsCell");
            cell = new TextSettingsCell(raw);
        }
    }

    public static class ShadowSectionCellHolder {
        View cell;

        public ShadowSectionCellHolder(Object obj) {
            cell = obj instanceof ListAdapter.ShadowSectionCellHolder
                    ? ((ListAdapter.ShadowSectionCellHolder) obj).view
                    : (View) ReflectHelper.getObjectField(obj, "view");
        }
    }

    public static class TextInfoCellHolder {
        TextInfoCell text;

        public TextInfoCellHolder(Object obj) {
            text = obj instanceof ListAdapter.TextInfoCellHolder
                    ? ((ListAdapter.TextInfoCellHolder) obj).view
                    : (TextInfoCell) ReflectHelper.getObjectField(obj, "view");
        }
    }

    public static void playAudio(Context context) {
        if (Audio.playing) {
            Audio.stop();
        } else {
            Audio.start();
            DialogUtils.showQuranAlert(context);
        }
    }

    private static void showGhostExceptionsDialog(SettingsController settingsController, int position) {
        Context ctx = settingsController.getContext();
        io.github.fzer0x.televipx.virtuals.ActionBar.AlertDialog dialog = new io.github.fzer0x.televipx.virtuals.ActionBar.AlertDialog(ctx);
        dialog.setTitle(Translator.get(Keys.GhostExceptions));

        android.widget.LinearLayout layout = new android.widget.LinearLayout(ctx);
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        layout.setPadding(40, 20, 40, 10);

        TextView hint = new TextView(ctx);
        hint.setText(Translator.get(Keys.GhostExceptionsHint));
        hint.setTextSize(13);
        hint.setTextColor(ThemeColors.getTextColor());
        layout.addView(hint);

        android.widget.EditText input = new android.widget.EditText(ctx);
        input.setText(io.github.fzer0x.televipx.features.ghostMode.GhostModeExceptions.getRaw());
        input.setHint("123456789, -1001234567890");
        input.setTextColor(ThemeColors.getTextColor());
        input.setHintTextColor(0xFF888888);
        layout.addView(input);

        android.widget.CheckBox whitelistCheck = new android.widget.CheckBox(ctx);
        whitelistCheck.setText("Whitelist mode (Ghost Mode only in listed chats)");
        whitelistCheck.setTextSize(13);
        whitelistCheck.setTextColor(ThemeColors.getTextColor());
        whitelistCheck.setChecked(io.github.fzer0x.televipx.features.ghostMode.GhostModeExceptions.isWhitelistMode());
        layout.addView(whitelistCheck);

        dialog.setView(layout);
        dialog.setPositiveButton(Translator.get(Keys.Done), io.github.fzer0x.televipx.virtuals.ActionBar.AlertDialog.click(() -> {
            io.github.fzer0x.televipx.features.ghostMode.GhostModeExceptions.saveRaw(input.getText().toString());
            io.github.fzer0x.televipx.features.ghostMode.GhostModeExceptions.setWhitelistMode(whitelistCheck.isChecked());
            if (settingsController.settingsActivity.listView.getAdapter() != null) {
                settingsController.settingsActivity.listView.getAdapter().notifyItemChanged(position);
            }
        }));
        dialog.setNegativeButton(Translator.get(Keys.Cancel), null);
        dialog.show();
    }

    private static void showGhostScheduleDialog(SettingsController settingsController, int position) {
        Context ctx = settingsController.getContext();
        io.github.fzer0x.televipx.virtuals.ActionBar.AlertDialog dialog =
                new io.github.fzer0x.televipx.virtuals.ActionBar.AlertDialog(ctx);
        dialog.setTitle(Translator.get(Keys.GhostSchedule));

        android.widget.LinearLayout layout = new android.widget.LinearLayout(ctx);
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        layout.setPadding(40, 20, 40, 10);

        android.widget.CheckBox enableCheck = new android.widget.CheckBox(ctx);
        enableCheck.setText(Translator.get(Keys.GhostScheduleEnable));
        enableCheck.setTextSize(14);
        enableCheck.setTextColor(ThemeColors.getTextColor());
        enableCheck.setChecked(io.github.fzer0x.televipx.features.ghostMode.GhostSchedule.isEnabled());
        layout.addView(enableCheck);

        final int[] startMin = {io.github.fzer0x.televipx.features.ghostMode.GhostSchedule.getStartMinutes()};
        final int[] endMin = {io.github.fzer0x.televipx.features.ghostMode.GhostSchedule.getEndMinutes()};

        android.widget.Button startBtn = new android.widget.Button(ctx);
        startBtn.setText(Translator.get(Keys.GhostScheduleStart) + ": "
                + io.github.fzer0x.televipx.features.ghostMode.GhostSchedule.formatTime(startMin[0]));
        startBtn.setOnClickListener(v -> new android.app.TimePickerDialog(
                ctx,
                (view, hourOfDay, minute) -> {
                    startMin[0] = hourOfDay * 60 + minute;
                    startBtn.setText(Translator.get(Keys.GhostScheduleStart) + ": "
                            + io.github.fzer0x.televipx.features.ghostMode.GhostSchedule.formatTime(startMin[0]));
                },
                startMin[0] / 60,
                startMin[0] % 60,
                true
        ).show());
        layout.addView(startBtn);

        android.widget.Button endBtn = new android.widget.Button(ctx);
        endBtn.setText(Translator.get(Keys.GhostScheduleEnd) + ": "
                + io.github.fzer0x.televipx.features.ghostMode.GhostSchedule.formatTime(endMin[0]));
        endBtn.setOnClickListener(v -> new android.app.TimePickerDialog(
                ctx,
                (view, hourOfDay, minute) -> {
                    endMin[0] = hourOfDay * 60 + minute;
                    endBtn.setText(Translator.get(Keys.GhostScheduleEnd) + ": "
                            + io.github.fzer0x.televipx.features.ghostMode.GhostSchedule.formatTime(endMin[0]));
                },
                endMin[0] / 60,
                endMin[0] % 60,
                true
        ).show());
        layout.addView(endBtn);

        dialog.setView(layout);
        dialog.setPositiveButton(Translator.get(Keys.Done), io.github.fzer0x.televipx.virtuals.ActionBar.AlertDialog.click(() -> {
            io.github.fzer0x.televipx.features.ghostMode.GhostSchedule.setSchedule(
                    enableCheck.isChecked(), startMin[0], endMin[0]
            );
            io.github.fzer0x.televipx.features.ghostMode.GhostMode.syncState();
            if (settingsController.settingsActivity != null) {
                settingsController.settingsActivity.refreshHeaderStatus();
                if (settingsController.settingsActivity.listView != null
                        && settingsController.settingsActivity.listView.getAdapter() != null) {
                    settingsController.settingsActivity.listView.getAdapter().notifyItemChanged(position);
                }
            }
        }));
        dialog.setNegativeButton(Translator.get(Keys.Cancel), null);
        dialog.show();
    }

    private static void showKeywordFilterDialog(SettingsController settingsController, int position) {
        Context ctx = settingsController.getContext();
        io.github.fzer0x.televipx.virtuals.ActionBar.AlertDialog dialog =
                new io.github.fzer0x.televipx.virtuals.ActionBar.AlertDialog(ctx);
        dialog.setTitle(Translator.get(Keys.KeywordFilter));

        android.widget.LinearLayout layout = new android.widget.LinearLayout(ctx);
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        layout.setPadding(40, 20, 40, 10);

        TextView hint = new TextView(ctx);
        hint.setText(Translator.get(Keys.KeywordFilterHint));
        hint.setTextSize(13);
        hint.setTextColor(ThemeColors.getTextColor());
        layout.addView(hint);

        android.widget.EditText input = new android.widget.EditText(ctx);
        input.setText(io.github.fzer0x.televipx.features.messages.KeywordFilter.getRawRules());
        input.setHint("crypto, giveaway, /free\\s+ton/i");
        input.setTextColor(ThemeColors.getTextColor());
        input.setHintTextColor(0xFF888888);
        layout.addView(input);

        dialog.setView(layout);
        dialog.setPositiveButton(Translator.get(Keys.Done), io.github.fzer0x.televipx.virtuals.ActionBar.AlertDialog.click(() -> {
            io.github.fzer0x.televipx.features.messages.KeywordFilter.saveRawRules(input.getText().toString());
            io.github.fzer0x.televipx.features.messages.MessageTimeModifier.syncState();
            if (settingsController.settingsActivity != null
                    && settingsController.settingsActivity.listView != null
                    && settingsController.settingsActivity.listView.getAdapter() != null) {
                settingsController.settingsActivity.listView.getAdapter().notifyItemChanged(position);
            }
        }));
        dialog.setNegativeButton(Translator.get(Keys.Cancel), null);
        dialog.show();
    }

    private static void showConfigPresetsDialog(SettingsController settingsController) {
        Activity act = (Activity) settingsController.getContext();
        String[] labels = new String[]{
                Translator.get(Keys.PresetStealthMax),
                Translator.get(Keys.PresetBalanced),
                Translator.get(Keys.PresetMinimal)
        };
        Dialog dlg = DialogUtils.createSingleChoiceDialog(
                act,
                labels,
                Translator.get(Keys.ConfigPresets),
                -1,
                (dialog, which) -> {
                    io.github.fzer0x.televipx.Configs.ConfigPresets.Preset preset =
                            which == 0 ? io.github.fzer0x.televipx.Configs.ConfigPresets.Preset.STEALTH_MAX
                                    : which == 2 ? io.github.fzer0x.televipx.Configs.ConfigPresets.Preset.MINIMAL
                                    : io.github.fzer0x.televipx.Configs.ConfigPresets.Preset.BALANCED;
                    io.github.fzer0x.televipx.Configs.ConfigPresets.apply(preset);
                    if (settingsController.settingsActivity != null) {
                        settingsController.settingsActivity.refreshHeaderStatus();
                        if (settingsController.settingsActivity.listView != null
                                && settingsController.settingsActivity.listView.getAdapter() != null) {
                            settingsController.settingsActivity.listView.getAdapter().notifyDataSetChanged();
                        }
                    }
                    android.widget.Toast.makeText(act, Translator.get(Keys.PresetApplied), android.widget.Toast.LENGTH_SHORT).show();
                }
        );
        dlg.show();
    }

    public static void showModuleStatusDialog(Context ctx) {
        String report = io.github.fzer0x.televipx.logging.DiagnosticsBuilder.buildReport(ctx);
        io.github.fzer0x.televipx.virtuals.ActionBar.AlertDialog dialog = new io.github.fzer0x.televipx.virtuals.ActionBar.AlertDialog(ctx);
        dialog.setTitle(Translator.get(Keys.ModuleStatus));

        TextView tv = new TextView(ctx);
        tv.setText(report);
        tv.setTextSize(12);
        tv.setTypeface(android.graphics.Typeface.MONOSPACE);
        tv.setTextColor(ThemeColors.getTextColor());
        tv.setPadding(36, 24, 36, 24);
        tv.setTextIsSelectable(true);

        android.widget.ScrollView scroll = new android.widget.ScrollView(ctx);
        scroll.addView(tv);
        dialog.setView(scroll);

        dialog.setPositiveButton(Translator.get(Keys.CopyLogs), io.github.fzer0x.televipx.virtuals.ActionBar.AlertDialog.click(() -> {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(android.content.ClipData.newPlainText("TeleVip Diagnostics", report));
                android.widget.Toast.makeText(ctx, Translator.get(Keys.DiagnosticsCopied), android.widget.Toast.LENGTH_SHORT).show();
            }
        }));
        dialog.setNeutralButton(Translator.get(Keys.ClearLogs), io.github.fzer0x.televipx.virtuals.ActionBar.AlertDialog.click(Logger::clearRecentLogs));
        dialog.setNegativeButton(Translator.get(Keys.Done), null);
        dialog.show();
    }

}
