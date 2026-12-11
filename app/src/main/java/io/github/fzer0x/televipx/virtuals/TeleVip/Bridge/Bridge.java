package io.github.fzer0x.televipx.virtuals.TeleVip.Bridge;

import android.content.Context;
import android.util.TypedValue;

import io.github.fzer0x.televipx.settings.controller.SettingsController;
import io.github.fzer0x.televipx.ui.ThemeColors;
import io.github.fzer0x.televipx.ui.Cells.ExpandableTextCheckCell;
import io.github.fzer0x.televipx.virtuals.ui.Cells.HeaderCell;
import io.github.fzer0x.televipx.virtuals.ui.Cells.TextCheckCell;
import io.github.fzer0x.televipx.ui.Cells.TextInfoCell;
import io.github.fzer0x.televipx.virtuals.ui.Cells.TextSettingsCell;

public class Bridge {

    public static final TypedValue outValue = new TypedValue();

    public static void init(SettingsController settingsController) {
        try {
            Context ctx = settingsController != null ? settingsController.getContext() : null;
            if (ctx != null) {
                ctx.getTheme().resolveAttribute(
                        android.R.attr.selectableItemBackground,
                        outValue,
                        true
                );
            }
        } catch (Throwable ignored) {}
    }

    public static TextCheckCell createTextCheckCell(Context context) {
        TextCheckCell textCheckCell = new TextCheckCell(context);
        textCheckCell.getView().setBackgroundColor(ThemeColors.getBackgroundWhiteOrBlueColor());
        if (outValue.resourceId != 0) {
            textCheckCell.getView().setBackgroundResource(outValue.resourceId);
        }
        textCheckCell.getView().setClickable(true);
        textCheckCell.getView().setFocusable(true);
        return textCheckCell;
    }

    public static ExpandableTextCheckCell createExpandableTextCheckCell(Context context) {
        ExpandableTextCheckCell expandableTextCheckCell = new ExpandableTextCheckCell(context);
        expandableTextCheckCell.setBackgroundColor(ThemeColors.getBackgroundWhiteOrBlueColor());
        if (outValue.resourceId != 0) {
            expandableTextCheckCell.setBackgroundResource(outValue.resourceId);
            expandableTextCheckCell.setBChildResource(outValue.resourceId);
        }
        expandableTextCheckCell.setClickable(true);
        expandableTextCheckCell.setFocusable(true);
        return expandableTextCheckCell;
    }

    public static TextSettingsCell createTextSettingsCell(Context context) {
        TextSettingsCell textSettingsCell = new TextSettingsCell(context);
        textSettingsCell.getView().setBackgroundColor(ThemeColors.getBackgroundWhiteOrBlueColor());
        if (outValue.resourceId != 0) {
            textSettingsCell.getView().setBackgroundResource(outValue.resourceId);
        }
        textSettingsCell.getView().setClickable(true);
        textSettingsCell.getView().setFocusable(true);
        return textSettingsCell;
    }

    public static HeaderCell createHeaderCell(Context context) {
        HeaderCell header = new HeaderCell(context);
        header.getView().setBackgroundColor(ThemeColors.getBackgroundWhiteOrBlueColor());
        return header;
    }

    public static TextInfoCell createTextInfoCell(Context context) {
        TextInfoCell textInfoCell = new TextInfoCell(context);
        textInfoCell.setBackgroundColor(ThemeColors.getBackgroundGrayColor());
        return textInfoCell;
    }

}
