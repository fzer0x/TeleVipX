package io.github.fzer0x.televipx.ui;

import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;

import io.github.fzer0x.televipx.Configs.ConfigItem;
import io.github.fzer0x.televipx.application.AndroidUtilities;

/**
 * Telegram 11/12 style visual helpers: rounded grouped cards, clipped ripples,
 * section dividers, status pills, and crisp vector chevrons.
 */
public final class TelegramStyle {

    private static final float CARD_RADIUS_DP = 16f;

    private TelegramStyle() {}

    public static boolean isCardRow(int type) {
        return type == ConfigItem.HEADER
                || type == ConfigItem.SWITCH
                || type == ConfigItem.EXPANDABLE_SWITCH
                || type == ConfigItem.TEXT;
    }

    /**
     * Builds a Telegram-style rounded card background for an item at {@code position},
     * automatically rounding top corners for the first item in a card group and bottom
     * corners for the last item in a card group, wrapped in a clipped {@link RippleDrawable}.
     */
    @NonNull
    public static Drawable createCardItemBackground(int position, @NonNull List<ConfigItem> items, boolean clickable) {
        boolean roundTop = position == 0 || !isCardRow(items.get(position - 1).getType());
        boolean roundBottom = position == items.size() - 1 || !isCardRow(items.get(position + 1).getType());

        float r = AndroidUtilities.dp(CARD_RADIUS_DP);
        float topR = roundTop ? r : 0f;
        float botR = roundBottom ? r : 0f;
        float[] radii = new float[]{topR, topR, topR, topR, botR, botR, botR, botR};

        GradientDrawable content = new GradientDrawable();
        content.setColor(ThemeColors.getCardBackgroundColor());
        content.setCornerRadii(radii);

        if (!clickable) {
            return content;
        }

        GradientDrawable mask = new GradientDrawable();
        mask.setColor(0xFFFFFFFF);
        mask.setCornerRadii(radii);

        return new RippleDrawable(
                ColorStateList.valueOf(ThemeColors.getCellRippleColor()),
                content,
                mask
        );
    }

    /**
     * Returns true when a Telegram hairline divider should be drawn below the row at {@code position}.
     */
    public static boolean shouldShowDivider(int position, @NonNull List<ConfigItem> items) {
        if (position < 0 || position >= items.size() - 1) return false;
        int cur = items.get(position).getType();
        int next = items.get(position + 1).getType();
        if (cur == ConfigItem.HEADER || cur == ConfigItem.DIVIDER || cur == ConfigItem.INFO) {
            return false;
        }
        return next == ConfigItem.SWITCH || next == ConfigItem.EXPANDABLE_SWITCH || next == ConfigItem.TEXT;
    }

    @NonNull
    public static Drawable createRoundedDrawable(int fillColor, float radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fillColor);
        gd.setCornerRadius(AndroidUtilities.dp(radiusDp));
        return gd;
    }

    @NonNull
    public static Drawable createRoundedRipple(int fillColor, int rippleColor, float radiusDp) {
        GradientDrawable content = new GradientDrawable();
        content.setColor(fillColor);
        content.setCornerRadius(AndroidUtilities.dp(radiusDp));

        GradientDrawable mask = new GradientDrawable();
        mask.setColor(0xFFFFFFFF);
        mask.setCornerRadius(AndroidUtilities.dp(radiusDp));

        return new RippleDrawable(ColorStateList.valueOf(rippleColor), content, mask);
    }

    @NonNull
    public static Drawable createGradientCircle(int startColor, int endColor) {
        GradientDrawable gd = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{startColor, endColor}
        );
        gd.setShape(GradientDrawable.OVAL);
        return gd;
    }

    @NonNull
    public static Drawable createCardContainer(int fillColor, int strokeColor, float radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fillColor);
        gd.setCornerRadius(AndroidUtilities.dp(radiusDp));
        gd.setStroke(Math.max(1, AndroidUtilities.dp(0.5f)), strokeColor);
        return gd;
    }

    /**
     * Crisp Telegram-style downward chevron drawable for expandable rows.
     */
    public static final class ChevronDrawable extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        public ChevronDrawable(int color) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(AndroidUtilities.dp(2));
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setColor(color);
        }

        public void setColor(int color) {
            paint.setColor(color);
            invalidateSelf();
        }

        @Override
        public void draw(@NonNull Canvas canvas) {
            int w = getBounds().width();
            int h = getBounds().height();
            float cx = w / 2f;
            float cy = h / 2f;
            float halfW = w * 0.28f;
            float halfH = h * 0.16f;

            path.reset();
            path.moveTo(cx - halfW, cy - halfH);
            path.lineTo(cx, cy + halfH);
            path.lineTo(cx + halfW, cy - halfH);
            canvas.drawPath(path, paint);
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(@Nullable ColorFilter colorFilter) {
            paint.setColorFilter(colorFilter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
