package io.github.fzer0x.televipx.features.privacy;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import io.github.fzer0x.televipx.Configs.ConfigManager;
import io.github.fzer0x.televipx.Drawable.GhostDrawable;
import io.github.fzer0x.televipx.application.AndroidUtilities;
import io.github.fzer0x.televipx.features.ghostMode.GhostMode;
import io.github.fzer0x.televipx.features.ghostMode.GhostModeExceptions;
import io.github.fzer0x.televipx.features.ghostMode.GhostSchedule;
import io.github.fzer0x.televipx.features.ghostMode.HideSeen;
import io.github.fzer0x.televipx.features.messages.ShowDeletedMessages;
import io.github.fzer0x.televipx.language.Keys;
import io.github.fzer0x.televipx.language.Translator;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.ui.ThemeColors;
import io.github.fzer0x.televipx.utils.Utils;
import io.github.fzer0x.televipx.virtuals.ActionBar.AlertDialog;
import io.github.fzer0x.televipx.virtuals.messenger.MessagesController;
import io.github.fzer0x.televipx.virtuals.ui.ChatActivity;
import io.github.fzer0x.televipx.virtuals.ui.SecretMediaViewer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Telegram-native dialog and ChatActionBar Ghost indicator for Per-Chat Privacy Profiles.
 */
public final class PerChatPrivacyDialog {

    public static final int MENU_ID_CHAT_PRIVACY = 8353849;
    public static final int MENU_ID_MARK_READ_NOW = 8353850;
    private static final String TAG_GHOST_BADGE = "televip_ghost_badge";

    private PerChatPrivacyDialog() {}

    public static void show(Context context, long accountId, long dialogId, Runnable onSaved) {
        if (context == null || dialogId == 0L) return;
        try {
            PerChatPrivacyManager.ChatPrivacyProfile current =
                    PerChatPrivacyManager.getProfile(accountId, dialogId);

            AlertDialog dialog = new AlertDialog(context);
            dialog.setTitle("Chat Privacy Profile");

            LinearLayout root = new LinearLayout(context);
            root.setOrientation(LinearLayout.VERTICAL);
            int padH = AndroidUtilities.dp(20);
            int padV = AndroidUtilities.dp(12);
            root.setPadding(padH, padV, padH, padV);

            TextView idLabel = new TextView(context);
            idLabel.setText("Dialog ID: " + dialogId);
            idLabel.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
            idLabel.setTextColor(ThemeColors.getTextGrayColor());
            root.addView(idLabel);

            // Ghost Mode section
            root.addView(sectionLabel(context, "Ghost Mode (Seen / Typing)"));
            RadioGroup ghostGroup = new RadioGroup(context);
            ghostGroup.setOrientation(LinearLayout.VERTICAL);
            RadioButton ghostInherit = radio(context, "Inherit global setting");
            RadioButton ghostForceOn = radio(context, "Force Ghost ON for this chat");
            RadioButton ghostExempt = radio(context, "Exempt this chat (Ghost OFF)");
            ghostGroup.addView(ghostInherit);
            ghostGroup.addView(ghostForceOn);
            ghostGroup.addView(ghostExempt);
            ghostGroup.check(current.ghostPolicy == PerChatPrivacyManager.Policy.FORCE_ON ? ghostForceOn.getId()
                    : (current.ghostPolicy == PerChatPrivacyManager.Policy.FORCE_OFF ? ghostExempt.getId() : ghostInherit.getId()));
            root.addView(ghostGroup);

            // Anti-Delete section
            root.addView(sectionLabel(context, "Anti-Delete (Show Deleted Messages)"));
            RadioGroup delGroup = new RadioGroup(context);
            delGroup.setOrientation(LinearLayout.VERTICAL);
            RadioButton delInherit = radio(context, "Inherit global setting");
            RadioButton delForceOn = radio(context, "Always keep deleted messages");
            RadioButton delForceOff = radio(context, "Disable Anti-Delete here");
            delGroup.addView(delInherit);
            delGroup.addView(delForceOn);
            delGroup.addView(delForceOff);
            delGroup.check(current.antiDeletePolicy == PerChatPrivacyManager.Policy.FORCE_ON ? delForceOn.getId()
                    : (current.antiDeletePolicy == PerChatPrivacyManager.Policy.FORCE_OFF ? delForceOff.getId() : delInherit.getId()));
            root.addView(delGroup);

            // Secret / TTL Media Auto-Save
            root.addView(sectionLabel(context, "Secret / TTL Media"));
            CheckBox secretSaveBox = new CheckBox(context);
            secretSaveBox.setText("Auto-Save incoming Secret/TTL media");
            secretSaveBox.setTextColor(ThemeColors.getTextColor());
            secretSaveBox.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            secretSaveBox.setChecked(current.autoSaveSecretMedia);
            root.addView(secretSaveBox);

            ScrollView scroll = new ScrollView(context);
            scroll.addView(root);
            dialog.setView(scroll);

            dialog.setPositiveButton(Translator.get(Keys.Done), AlertDialog.click(() -> {
                PerChatPrivacyManager.Policy gPolicy = ghostForceOn.isChecked()
                        ? PerChatPrivacyManager.Policy.FORCE_ON
                        : (ghostExempt.isChecked()
                        ? PerChatPrivacyManager.Policy.FORCE_OFF
                        : PerChatPrivacyManager.Policy.INHERIT);

                PerChatPrivacyManager.Policy dPolicy = delForceOn.isChecked()
                        ? PerChatPrivacyManager.Policy.FORCE_ON
                        : (delForceOff.isChecked()
                        ? PerChatPrivacyManager.Policy.FORCE_OFF
                        : PerChatPrivacyManager.Policy.INHERIT);

                PerChatPrivacyManager.ChatPrivacyProfile updated =
                        new PerChatPrivacyManager.ChatPrivacyProfile(gPolicy, dPolicy, secretSaveBox.isChecked());
                PerChatPrivacyManager.saveProfile(accountId, dialogId, updated);
                syncAffectedFeatures();
                if (onSaved != null) onSaved.run();
                Toast.makeText(context, "Chat privacy profile saved", Toast.LENGTH_SHORT).show();
            }));

            dialog.setNeutralButton("Reset", AlertDialog.click(() -> {
                PerChatPrivacyManager.saveProfile(accountId, dialogId, PerChatPrivacyManager.ChatPrivacyProfile.DEFAULT);
                syncAffectedFeatures();
                if (onSaved != null) onSaved.run();
                Toast.makeText(context, "Chat privacy profile reset", Toast.LENGTH_SHORT).show();
            }));

            dialog.setNegativeButton(Translator.get(Keys.Cancel), null);
            dialog.show();
        } catch (Throwable t) {
            Logger.e(t);
        }
    }

    /**
     * Attaches or refreshes a compact Ghost indicator icon in the ChatActivity ActionBar
     * so the user immediately sees whether Ghost Mode is active for the current chat.
     */
    public static void updateChatToolbarBadge(ChatActivity chatActivity) {
        if (chatActivity == null) return;
        try {
            ViewGroup actionBar = chatActivity.getBaseFragment().getActionBar();
            long dialogId = chatActivity.getDialogId();
            if (actionBar == null || dialogId == 0L) return;

            long accountId = PerChatPrivacyManager.getCurrentAccountIdSafe();
            boolean globalGhost = ConfigManager.isGhostMode() || GhostSchedule.isScheduleActiveNow();
            boolean globalExempt = GhostModeExceptions.isExemptDialogId(dialogId);
            boolean ghostEffective = PerChatPrivacyManager.isGhostEffective(accountId, dialogId, globalGhost, globalExempt);

            ImageView badge = actionBar.findViewWithTag(TAG_GHOST_BADGE);
            if (badge == null) {
                badge = new ImageView(actionBar.getContext());
                badge.setTag(TAG_GHOST_BADGE);
                GhostDrawable drawable = new GhostDrawable();
                drawable.setColorFilter(ThemeColors.getAccentColor(), PorterDuff.Mode.SRC_IN);
                badge.setImageDrawable(drawable);
                badge.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                int pad = AndroidUtilities.dp(4);
                badge.setPadding(pad, pad, pad, pad);
                badge.setContentDescription("TeleVip Ghost Mode Active");

                int size = AndroidUtilities.dp(28);
                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                        size, size, Gravity.END | Gravity.CENTER_VERTICAL
                );
                lp.setMarginEnd(AndroidUtilities.dp(50));
                badge.setOnClickListener(v -> {
                    Context ctx = Utils.getCurrentActivity();
                    if (ctx != null) {
                        show(ctx, PerChatPrivacyManager.getCurrentAccountIdSafe(), chatActivity.getDialogId(),
                                () -> updateChatToolbarBadge(chatActivity));
                    }
                });
                badge.setOnLongClickListener(v -> {
                    Context ctx = Utils.getCurrentActivity();
                    long did = chatActivity.getDialogId();
                    HideSeen.markDialogReadNow(
                            did,
                            () -> {
                                if (ctx != null) {
                                    Toast.makeText(ctx, Translator.get(Keys.MarkedAsRead), Toast.LENGTH_SHORT).show();
                                }
                            },
                            () -> {
                                if (ctx != null) {
                                    Toast.makeText(ctx, Translator.get(Keys.MarkReadFailed), Toast.LENGTH_SHORT).show();
                                }
                            }
                    );
                    return true;
                });
                actionBar.addView(badge, lp);
            }

            badge.setVisibility(ghostEffective ? View.VISIBLE : View.GONE);
        } catch (Throwable ignored) {}
    }

    /**
     * Central manager dialog listing all customized Per-Chat Privacy Profiles across chats.
     * Users can tap any entry to edit/reset it, or clear all profiles at once.
     */
    public static void showProfilesManager(Context context, Runnable onChanged) {
        if (context == null) return;
        try {
            Map<String, PerChatPrivacyManager.ChatPrivacyProfile> all = PerChatPrivacyManager.getAllProfiles();
            AlertDialog dialog = new AlertDialog(context);
            dialog.setTitle(Translator.get(Keys.PerChatProfiles));

            LinearLayout root = new LinearLayout(context);
            root.setOrientation(LinearLayout.VERTICAL);
            int padH = AndroidUtilities.dp(20);
            int padV = AndroidUtilities.dp(12);
            root.setPadding(padH, padV, padH, padV);

            if (all.isEmpty()) {
                TextView empty = new TextView(context);
                empty.setText(Translator.get(Keys.PerChatProfilesEmpty));
                empty.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
                empty.setTextColor(ThemeColors.getTextGrayColor());
                root.addView(empty);
            } else {
                MessagesController mc = null;
                try {
                    mc = MessagesController.getMessagesController();
                } catch (Throwable ignored) {}

                List<Map.Entry<String, PerChatPrivacyManager.ChatPrivacyProfile>> entries = new ArrayList<>(all.entrySet());
                for (Map.Entry<String, PerChatPrivacyManager.ChatPrivacyProfile> entry : entries) {
                    long[] parsed = PerChatPrivacyManager.parseKey(entry.getKey());
                    if (parsed == null) continue;
                    final long accId = parsed[0];
                    final long dlgId = parsed[1];
                    PerChatPrivacyManager.ChatPrivacyProfile profile = entry.getValue();

                    String resolvedName = mc != null ? mc.getDialogDisplayName(dlgId) : null;
                    String titleStr = (resolvedName != null && !resolvedName.isEmpty())
                            ? resolvedName + " (" + dlgId + ")"
                            : "Dialog " + dlgId;

                    LinearLayout row = new LinearLayout(context);
                    row.setOrientation(LinearLayout.VERTICAL);
                    int rPad = AndroidUtilities.dp(10);
                    row.setPadding(0, rPad, 0, rPad);

                    TextView titleView = new TextView(context);
                    titleView.setText(titleStr);
                    titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
                    titleView.setTypeface(Typeface.DEFAULT_BOLD);
                    titleView.setTextColor(ThemeColors.getTextColor());
                    row.addView(titleView);

                    TextView summaryView = new TextView(context);
                    summaryView.setText(formatProfileSummary(profile));
                    summaryView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
                    summaryView.setTextColor(ThemeColors.getTextGrayColor());
                    row.addView(summaryView);

                    row.setOnClickListener(v -> show(context, accId, dlgId, () -> {
                        if (onChanged != null) onChanged.run();
                    }));

                    root.addView(row);

                    View divider = new View(context);
                    divider.setBackgroundColor(0x22888888);
                    root.addView(divider, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1));
                }

                dialog.setNeutralButton(Translator.get(Keys.ResetAll), AlertDialog.click(() -> {
                    PerChatPrivacyManager.clearAllProfiles();
                    syncAffectedFeatures();
                    if (onChanged != null) onChanged.run();
                    Toast.makeText(context, Translator.get(Keys.PerChatProfilesCleared), Toast.LENGTH_SHORT).show();
                }));
            }

            ScrollView scroll = new ScrollView(context);
            scroll.addView(root);
            dialog.setView(scroll);
            dialog.setPositiveButton(Translator.get(Keys.Done), null);
            dialog.show();
        } catch (Throwable t) {
            Logger.e(t);
        }
    }

    public static String formatProfileSummary(PerChatPrivacyManager.ChatPrivacyProfile profile) {
        if (profile == null) return "";
        List<String> parts = new ArrayList<>();
        if (profile.ghostPolicy == PerChatPrivacyManager.Policy.FORCE_ON) {
            parts.add("Ghost: ON");
        } else if (profile.ghostPolicy == PerChatPrivacyManager.Policy.FORCE_OFF) {
            parts.add("Ghost: OFF");
        }
        if (profile.antiDeletePolicy == PerChatPrivacyManager.Policy.FORCE_ON) {
            parts.add("Anti-Delete: ON");
        } else if (profile.antiDeletePolicy == PerChatPrivacyManager.Policy.FORCE_OFF) {
            parts.add("Anti-Delete: OFF");
        }
        if (profile.autoSaveSecretMedia) {
            parts.add("Auto-Save TTL");
        }
        return parts.isEmpty() ? "Default" : String.join(" · ", parts);
    }

    private static void syncAffectedFeatures() {
        GhostMode.syncState();
        ShowDeletedMessages.syncState();
        SecretMediaViewer.syncState();
    }

    private static TextView sectionLabel(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(ThemeColors.getAccentColor());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = AndroidUtilities.dp(12);
        lp.bottomMargin = AndroidUtilities.dp(4);
        tv.setLayoutParams(lp);
        return tv;
    }

    private static RadioButton radio(Context ctx, String text) {
        RadioButton rb = new RadioButton(ctx);
        rb.setId(View.generateViewId());
        rb.setText(text);
        rb.setTextColor(ThemeColors.getTextColor());
        rb.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        return rb;
    }
}
