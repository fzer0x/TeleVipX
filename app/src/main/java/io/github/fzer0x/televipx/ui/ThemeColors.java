package io.github.fzer0x.televipx.ui;

import static io.github.fzer0x.televipx.virtuals.ActionBar.Theme.isLight;

import android.graphics.Color;

public class ThemeColors {

    public static int getBackgroundGrayColor() {
        return isLight() ? Color.rgb(240, 242, 245) : Color.rgb(21, 30, 39);
    }

    public static int getBackgroundWhiteOrBlueColor() {
        return isLight() ? Color.WHITE : Color.rgb(29, 39, 51);
    }

    public static int getCardBackgroundColor() {
        return getBackgroundWhiteOrBlueColor();
    }

    public static int getCardStrokeColor() {
        return isLight() ? 0x10000000 : 0x16FFFFFF;
    }

    public static int getToolBarColor() {
        return isLight() ? Color.WHITE : Color.rgb(33, 45, 59);
    }

    public static int getToolBarDividerColor() {
        return isLight() ? 0x14000000 : 0x1CFFFFFF;
    }

    public static int getToolBarRippleColor() {
        return isLight() ? 0x1A000000 : 0x22FFFFFF;
    }

    public static int getCellRippleColor() {
        return isLight() ? 0x12000000 : 0x18FFFFFF;
    }

    public static int getTextToolBarColor() {
        return isLight() ? Color.rgb(26, 30, 36) : Color.WHITE;
    }

    public static int getTextColor() {
        return isLight() ? Color.rgb(26, 30, 36) : Color.rgb(242, 245, 248);
    }

    public static int getTextBlueColor() {
        return isLight() ? Color.rgb(36, 129, 204) : Color.rgb(100, 181, 246);
    }

    public static int getAccentColor() {
        return isLight() ? Color.rgb(42, 171, 238) : Color.rgb(94, 181, 247);
    }

    public static int getTextGrayColor() {
        return isLight() ? Color.rgb(112, 117, 121) : Color.rgb(125, 139, 153);
    }

    public static int getArrowDrawableColor() {
        return isLight() ? Color.rgb(34, 34, 34) : Color.WHITE;
    }

    public static int getGhostGradientStart(boolean active) {
        if (active) {
            return isLight() ? Color.rgb(42, 171, 238) : Color.rgb(52, 152, 219);
        }
        return isLight() ? Color.rgb(142, 158, 171) : Color.rgb(58, 74, 92);
    }

    public static int getGhostGradientEnd(boolean active) {
        if (active) {
            return isLight() ? Color.rgb(108, 92, 231) : Color.rgb(116, 96, 238);
        }
        return isLight() ? Color.rgb(108, 122, 137) : Color.rgb(42, 56, 71);
    }

    public static int getStatusActiveBg() {
        return isLight() ? 0x1F2AABEE : 0x2E5EB5F7;
    }

    public static int getStatusActiveText() {
        return isLight() ? Color.rgb(24, 134, 204) : Color.rgb(116, 198, 255);
    }

    public static int getStatusIdleBg() {
        return isLight() ? 0x14000000 : 0x1AFFFFFF;
    }

    public static int getStatusIdleText() {
        return getTextGrayColor();
    }

    public static int getChipBackgroundColor() {
        return isLight() ? Color.rgb(242, 245, 248) : Color.rgb(38, 51, 66);
    }

    public static int getDangerColor() {
        return isLight() ? Color.rgb(229, 57, 53) : Color.rgb(239, 83, 80);
    }
}
