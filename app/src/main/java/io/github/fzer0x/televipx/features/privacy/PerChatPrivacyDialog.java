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
import io.github.fzer0x.televipx.features.messages.ShowDeletedMessages;
import io.github.fzer0x.televipx.language.Keys;
import io.github.fzer0x.televipx.language.Translator;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.ui.ThemeColors;
import io.github.fzer0x.televipx.utils.Utils;
import io.github.fzer0x.televipx.virtuals.ActionBar.AlertDialog;
import io.github.fzer0x.televipx.virtuals.ui.ChatActivity;
import io.github.fzer0x.televipx.virtuals.ui.SecretMediaViewer;

/**
 * Telegram-native dialog and ChatActionBar Ghost indicator for Per-Chat Privacy Profiles.
 */
public final class PerChatPrivacyDialog {

    public static final int MENU_ID_CHAT_PRIVACY = 8353849;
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
            RadioButton ghostInherit = radio(context, "Inherit global setting", 100);
            RadioButton ghostForceOn = radio(context, "Force Ghost ON for this chat", 101);
            RadioButton ghostExempt = radio(context, "Exempt this chat (Ghost OFF)", 102);
            ghostGroup.addView(ghostInherit);
            ghostGroup.addView(ghostForceOn);
            ghostGroup.addView(ghostExempt);
            ghostGroup.check(current.ghostPolicy == PerChatPrivacyManager.Policy.FORCE_ON ? 101
                    : (current.ghostPolicy == PerChatPrivacyManager.Policy.FORCE_OFF ? 102 : 100));
            root.addView(ghostGroup);

            // Anti-Delete section
            root.addView(sectionLabel(context, "Anti-Delete (Show Deleted Messages)"));
            RadioGroup delGroup = new RadioGroup(context);
            delGroup.setOrientation(LinearLayout.VERTICAL);
            RadioButton delInherit = radio(context, "Inherit global setting", 200);
            RadioButton delForceOn = radio(context, "Always keep deleted messages", 201);
            RadioButton delForceOff = radio(context, "Disable Anti-Delete here", 202);
            delGroup.addView(delInherit);
            delGroup.addView(delForceOn);
            delGroup.addView(delForceOff);
            delGroup.check(current.antiDeletePolicy == PerChatPrivacyManager.Policy.FORCE_ON ? 201
                    : (current.antiDeletePolicy == PerChatPrivacyManager.Policy.FORCE_OFF ? 202 : 200));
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
                PerChatPrivacyManager.Policy gPolicy = ghostGroup.getCheckedRadioButtonId() == 101
                        ? PerChatPrivacyManager.Policy.FORCE_ON
                        : (ghostGroup.getCheckedRadioButtonId() == 102
                        ? PerChatPrivacyManager.Policy.FORCE_OFF
                        : PerChatPrivacyManager.Policy.INHERIT);

                PerChatPrivacyManager.Policy dPolicy = delGroup.getCheckedRadioButtonId() == 201
                        ? PerChatPrivacyManager.Policy.FORCE_ON
                        : (delGroup.getCheckedRadioButtonId() == 202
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
            boolean globalGhost = ConfigManager.isGhostMode();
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
                actionBar.addView(badge, lp);
            }

            badge.setVisibility(ghostEffective ? View.VISIBLE : View.GONE);
        } catch (Throwable ignored) {}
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

    private static RadioButton radio(Context ctx, String text, int id) {
        RadioButton rb = new RadioButton(ctx);
        rb.setId(id);
        rb.setText(text);
        rb.setTextColor(ThemeColors.getTextColor());
        rb.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        return rb;
    }
}
