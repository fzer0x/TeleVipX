package io.github.fzer0x.televipx.ui.Cells;

import android.animation.ValueAnimator;
import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;

import java.util.ArrayList;
import java.util.List;

import io.github.fzer0x.televipx.Configs.ConfigItem;
import io.github.fzer0x.televipx.application.AndroidUtilities;
import io.github.fzer0x.televipx.language.Translator;
import io.github.fzer0x.televipx.settings.ui.SettingsAdapter;
import io.github.fzer0x.televipx.ui.TelegramStyle;
import io.github.fzer0x.televipx.ui.ThemeColors;
import io.github.fzer0x.televipx.virtuals.TeleVip.Bridge.Bridge;
import io.github.fzer0x.televipx.virtuals.ui.Cells.TextCheckCell;

public class ExpandableTextCheckCell extends LinearLayout {

    private final TextCheckCell textCheckCell;
    private final ImageView chevronView;
    private final LinearLayout childContainer;
    private final List<ChildRow> children = new ArrayList<>();

    private boolean expanded = false;
    private boolean syncing = false;
    private boolean showDivider = true;
    private Runnable onStateChanged;

    private int resIdRow;

    public ExpandableTextCheckCell(Context context) {
        super(context);
        setOrientation(VERTICAL);

        FrameLayout headerWrapper = new FrameLayout(context);
        textCheckCell = Bridge.createTextCheckCell(context);
        textCheckCell.getView().setBackground(null);

        headerWrapper.addView(
                textCheckCell.getView(),
                new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        );

        // Rotating Telegram chevron indicator positioned cleanly to the left of the switch
        chevronView = new ImageView(context);
        chevronView.setImageDrawable(new TelegramStyle.ChevronDrawable(ThemeColors.getTextGrayColor()));
        chevronView.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        int chevronSize = AndroidUtilities.dp(18);
        FrameLayout.LayoutParams chevronLp = new FrameLayout.LayoutParams(chevronSize, chevronSize, Gravity.END | Gravity.CENTER_VERTICAL);
        chevronLp.setMarginEnd(AndroidUtilities.dp(68));
        headerWrapper.addView(chevronView, chevronLp);

        addView(headerWrapper, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        childContainer = new LinearLayout(context);
        childContainer.setOrientation(VERTICAL);
        childContainer.setVisibility(GONE);

        textCheckCell.getView().setOnLongClickListener(v -> {
            SettingsAdapter.playAudio(context);
            return true;
        });
        addView(childContainer, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        textCheckCell.getView().setOnClickListener(v -> setExpanded(!expanded, true));
    }

    public void setShowDivider(boolean divider) {
        this.showDivider = divider;
    }

    public void setOnStateChanged(Runnable onStateChanged) {
        this.onStateChanged = onStateChanged;
    }

    public void addChildren(ConfigItem item) {
        Context context = getContext();
        this.children.clear();
        childContainer.removeAllViews();
        List<ConfigItem> childItems = item.getChildren();
        int total = childItems.size();

        for (int idx = 0; idx < total; idx++) {
            ConfigItem child = childItems.get(idx);
            if (child == null || child.getType() != ConfigItem.SWITCH) continue;

            boolean childDivider = (idx < total - 1) || showDivider;
            TextCheckCell childCheckCell = new TextCheckCell(context);
            childCheckCell.setTextAndCheck(Translator.get(child.getKey()), child.isEnable(), childDivider);

            LinearLayout row = new LinearLayout(context);
            row.setOrientation(HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(TelegramStyle.createRoundedRipple(
                    0x00000000,
                    ThemeColors.getCellRippleColor(),
                    0f
            ));
            row.setPadding(AndroidUtilities.dp(20), 0, 0, 0);
            row.setOnLongClickListener(v -> {
                SettingsAdapter.playAudio(context);
                return true;
            });

            // Subtle Telegram accent indicator bar for nested options
            View accentBar = new View(context);
            accentBar.setBackground(TelegramStyle.createRoundedDrawable(
                    child.isEnable() ? ThemeColors.getAccentColor() : ThemeColors.getToolBarDividerColor(),
                    2f
            ));
            LayoutParams barLp = new LayoutParams(AndroidUtilities.dp(2.5f), AndroidUtilities.dp(22));
            barLp.setMarginEnd(AndroidUtilities.dp(6));
            row.addView(accentBar, barLp);

            row.addView(childCheckCell.getView(),
                    new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            childContainer.addView(row,
                    new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            ChildRow childRow = new ChildRow(row, childCheckCell, accentBar);
            this.children.add(childRow);

            row.setOnClickListener(v -> {
                boolean newChecked = !childCheckCell.isChecked();
                childCheckCell.setChecked(newChecked);
                accentBar.setBackground(TelegramStyle.createRoundedDrawable(
                        newChecked ? ThemeColors.getAccentColor() : ThemeColors.getToolBarDividerColor(),
                        2f
                ));
                child.setEnable(newChecked);
                updateMainStateFromChildren(item);
                child.run();
                if (onStateChanged != null) onStateChanged.run();
            });
        }

        updateMainStateFromChildren(item);
    }

    public void setExpanded(boolean value, boolean animate) {
        if (expanded == value) return;
        expanded = value;

        if (animate) {
            chevronView.animate()
                    .rotation(expanded ? 180f : 0f)
                    .setDuration(220)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        } else {
            chevronView.setRotation(expanded ? 180f : 0f);
            childContainer.setVisibility(expanded ? VISIBLE : GONE);
            return;
        }

        if (expanded) {
            childContainer.setVisibility(VISIBLE);
            childContainer.measure(
                    View.MeasureSpec.makeMeasureSpec(getWidth(), View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
            int targetHeight = childContainer.getMeasuredHeight();
            animateHeight(0, targetHeight);
        } else {
            int startHeight = childContainer.getHeight();
            animateHeight(startHeight, 0);
        }
    }

    public void setBChildResource(int resid) {
        resIdRow = resid;
    }

    private void updateMainStateFromChildren(ConfigItem item) {
        if (syncing) return;
        int activeCount = 0;
        for (ChildRow c : children) {
            if (c.textCheckCell.isChecked()) activeCount++;
        }
        boolean any = activeCount > 0;
        syncing = true;
        textCheckCell.setChecked(any);
        item.setEnable(any);
        syncing = false;
        textCheckCell.setTextAndCheck(
                Translator.get(item.getKey()) + "  (" + activeCount + "/" + children.size() + ")",
                item.isEnable(),
                showDivider
        );
    }

    private void animateHeight(int from, int to) {
        ValueAnimator animator = ValueAnimator.ofInt(from, to);
        animator.setDuration(220);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(animation -> {
            int value = (int) animation.getAnimatedValue();
            ViewGroup.LayoutParams params = childContainer.getLayoutParams();
            params.height = value == 0 && to == 0 ? 0 : value;
            childContainer.setLayoutParams(params);
            if (value == 0 && to == 0) {
                childContainer.setVisibility(GONE);
                childContainer.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
            }
        });
        animator.start();
    }

    public static class ChildRow {
        public final LinearLayout rootView;
        public final TextCheckCell textCheckCell;
        public final View accentBar;

        ChildRow(LinearLayout rootView, TextCheckCell textCheckCell, View accentBar) {
            this.rootView = rootView;
            this.textCheckCell = textCheckCell;
            this.accentBar = accentBar;
        }
    }
}
