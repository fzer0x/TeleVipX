package io.github.fzer0x.televipx.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import io.github.fzer0x.televipx.Configs.ConfigItem;
import io.github.fzer0x.televipx.Configs.ConfigManager;
import io.github.fzer0x.televipx.Drawable.GhostDrawable;
import io.github.fzer0x.televipx.application.AndroidUtilities;
import io.github.fzer0x.televipx.language.Keys;
import io.github.fzer0x.televipx.language.Translator;
import io.github.fzer0x.televipx.obfuscate.ObfuscationManager;
import io.github.fzer0x.televipx.xposed.XposedRuntime;

/**
 * Telegram-native Hero Banner Card at the top of the Ghost Mode menu.
 * Displays the Ghost emblem, live active-protection count, a one-tap Master Ghost toggle,
 * and compact libxposed API 102 runtime status chips.
 */
public class GhostHeaderCard extends LinearLayout {

    public interface Callbacks {
        void onMasterGhostToggled(boolean enabled);
        void onDiagnosticsClicked();
    }

    private final FrameLayout avatarContainer;
    private final TextView titleView;
    private final TextView subtitleView;
    private final TextView toggleButton;
    private final TextView apiChip;
    private final TextView hooksChip;
    private final TextView modeChip;

    private Callbacks callbacks;

    public GhostHeaderCard(Context context) {
        super(context);
        setOrientation(VERTICAL);
        setPadding(
                AndroidUtilities.dp(16),
                AndroidUtilities.dp(14),
                AndroidUtilities.dp(16),
                AndroidUtilities.dp(14)
        );
        setBackground(TelegramStyle.createCardContainer(
                ThemeColors.getCardBackgroundColor(),
                ThemeColors.getCardStrokeColor(),
                16f
        ));

        // Top row: Ghost emblem + Title/Subtitle + Quick Toggle pill
        LinearLayout topRow = new LinearLayout(context);
        topRow.setOrientation(HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        // Circular Ghost emblem
        avatarContainer = new FrameLayout(context);
        int avatarSize = AndroidUtilities.dp(46);
        LayoutParams avatarLp = new LayoutParams(avatarSize, avatarSize);
        avatarLp.setMarginEnd(AndroidUtilities.dp(14));

        ImageView ghostIcon = new ImageView(context);
        ghostIcon.setImageDrawable(new GhostDrawable());
        int iconSize = AndroidUtilities.dp(26);
        FrameLayout.LayoutParams iconLp = new FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER);
        avatarContainer.addView(ghostIcon, iconLp);
        topRow.addView(avatarContainer, avatarLp);

        // Text column
        LinearLayout textCol = new LinearLayout(context);
        textCol.setOrientation(VERTICAL);
        LayoutParams textColLp = new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        textColLp.setMarginEnd(AndroidUtilities.dp(10));

        titleView = new TextView(context);
        titleView.setText("TeleVip X");
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17);
        titleView.setTypeface(Typeface.DEFAULT_BOLD);
        titleView.setTextColor(ThemeColors.getTextColor());
        titleView.setSingleLine(true);
        titleView.setEllipsize(TextUtils.TruncateAt.END);
        textCol.addView(titleView);

        subtitleView = new TextView(context);
        subtitleView.setVisibility(GONE);
        textCol.addView(subtitleView);

        topRow.addView(textCol, textColLp);

        // Quick Master Ghost Toggle pill button
        toggleButton = new TextView(context);
        toggleButton.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
        toggleButton.setTypeface(Typeface.DEFAULT_BOLD);
        toggleButton.setGravity(Gravity.CENTER);
        toggleButton.setPadding(
                AndroidUtilities.dp(14),
                AndroidUtilities.dp(8),
                AndroidUtilities.dp(14),
                AndroidUtilities.dp(8)
        );
        toggleButton.setOnClickListener(v -> toggleMasterGhost());
        topRow.addView(toggleButton, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        addView(topRow, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Bottom chips row
        LinearLayout chipsRow = new LinearLayout(context);
        chipsRow.setOrientation(HORIZONTAL);
        chipsRow.setGravity(Gravity.CENTER_VERTICAL);
        LayoutParams chipsLp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        chipsLp.topMargin = AndroidUtilities.dp(12);

        apiChip = createChip(context);
        apiChip.setOnClickListener(v -> {
            if (callbacks != null) callbacks.onDiagnosticsClicked();
        });
        chipsRow.addView(apiChip);

        hooksChip = createChip(context);
        LayoutParams hLp = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hLp.setMarginStart(AndroidUtilities.dp(6));
        hooksChip.setOnClickListener(v -> {
            if (callbacks != null) callbacks.onDiagnosticsClicked();
        });
        chipsRow.addView(hooksChip, hLp);

        modeChip = createChip(context);
        LayoutParams mLp = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mLp.setMarginStart(AndroidUtilities.dp(6));
        chipsRow.addView(modeChip, mLp);

        addView(chipsRow, chipsLp);

        refreshState();
    }

    public void setCallbacks(Callbacks callbacks) {
        this.callbacks = callbacks;
    }

    public void refreshState() {
        int activeCount = countActiveGhostFeatures();
        int totalCount = 5;
        boolean ghostActive = activeCount > 0;

        avatarContainer.setBackground(TelegramStyle.createGradientCircle(
                ThemeColors.getGhostGradientStart(ghostActive),
                ThemeColors.getGhostGradientEnd(ghostActive)
        ));

        titleView.setText(Translator.get(Keys.GhostMode));
        if (ghostActive) {
            toggleButton.setText("ON");
            toggleButton.setTextColor(Color.WHITE);
            toggleButton.setBackground(TelegramStyle.createRoundedRipple(
                    ThemeColors.getAccentColor(),
                    0x33FFFFFF,
                    18f
            ));
        } else {
            toggleButton.setText("OFF");
            toggleButton.setTextColor(ThemeColors.getStatusIdleText());
            toggleButton.setBackground(TelegramStyle.createRoundedRipple(
                    ThemeColors.getStatusIdleBg(),
                    ThemeColors.getCellRippleColor(),
                    18f
            ));
        }

        int apiVer = XposedRuntime.getApiVersion();
        int gen = XposedRuntime.getGeneration();
        apiChip.setText("API " + (apiVer > 0 ? apiVer : 102) + (gen > 1 ? " · #" + gen : ""));
        hooksChip.setText(XposedRuntime.getActiveHookCount() + " Hooks");

        String mode = ObfuscationManager.isOfficialObfuscated()
                ? "DexKit"
                : (ObfuscationManager.current() != null ? "JSON" : "Native");
        modeChip.setText(mode);
    }

    private void toggleMasterGhost() {
        boolean targetState = countActiveGhostFeatures() == 0;
        ConfigItem[] coreGhostItems = new ConfigItem[]{
                ConfigManager.hideSeenPrivateChat,
                ConfigManager.hideSeenChannel,
                ConfigManager.hideTyping,
                ConfigManager.hideStoryView,
                ConfigManager.hideOnline
        };
        for (ConfigItem item : coreGhostItems) {
            if (item != null) {
                item.setEnable(targetState);
            }
        }
        if (ConfigManager.hideSeen != null) {
            ConfigManager.hideSeen.setEnable(targetState);
        }
        for (ConfigItem item : coreGhostItems) {
            if (item != null) {
                item.run();
            }
        }

        refreshState();
        if (callbacks != null) {
            callbacks.onMasterGhostToggled(targetState);
        }
    }

    public static int countActiveGhostFeatures() {
        int count = 0;
        if ((ConfigManager.hideSeenPrivateChat != null && ConfigManager.hideSeenPrivateChat.isEnable())
                || (ConfigManager.hideSeenChannel != null && ConfigManager.hideSeenChannel.isEnable())) {
            count++;
        }
        if (ConfigManager.markReadAfterSend != null && ConfigManager.markReadAfterSend.isEnable()) count++;
        if (ConfigManager.hideTyping != null && ConfigManager.hideTyping.isEnable()) count++;
        if (ConfigManager.hideStoryView != null && ConfigManager.hideStoryView.isEnable()) count++;
        if (ConfigManager.hideOnline != null && ConfigManager.hideOnline.isEnable()) count++;
        return count;
    }

    private TextView createChip(Context context) {
        TextView tv = new TextView(context);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(ThemeColors.getTextGrayColor());
        tv.setSingleLine(true);
        tv.setPadding(
                AndroidUtilities.dp(10),
                AndroidUtilities.dp(4),
                AndroidUtilities.dp(10),
                AndroidUtilities.dp(4)
        );
        tv.setBackground(TelegramStyle.createRoundedRipple(
                ThemeColors.getChipBackgroundColor(),
                ThemeColors.getCellRippleColor(),
                12f
        ));
        return tv;
    }
}
