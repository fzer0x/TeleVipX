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

    public static int getRow(int position) { return ConfigManager.getItems().get(position).getType(); }

    public static int getRowCount() {
        return ConfigManager.getItems().size();
    }

    public static void onBindViewHolder(Object holder, SettingsController settingsController, int position, int viewType) {
        try {
            List<ConfigItem> items = ConfigManager.getItems();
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
