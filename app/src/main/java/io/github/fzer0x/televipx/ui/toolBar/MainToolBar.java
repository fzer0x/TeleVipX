package io.github.fzer0x.televipx.ui.toolBar;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import io.github.fzer0x.televipx.application.AndroidUtilities;
import io.github.fzer0x.televipx.ui.TelegramStyle;
import io.github.fzer0x.televipx.ui.ThemeColors;

public class MainToolBar extends LinearLayout {

    private final Context context;
    private TextView title;
    private TextView subtitle;
    private ImageView image;
    private TextView statusBadge;

    public MainToolBar(Context context) {
        super(context);
        this.context = context;
        createToolbar();
    }

    private int getStatusBarHeight(Context context) {
        int result = 0;
        @SuppressLint({"InternalInsetResource", "DiscouragedApi"})
        int resourceId = context.getResources()
                .getIdentifier("status_bar_height", "dimen", "android");
        if (resourceId > 0) {
            result = context.getResources().getDimensionPixelSize(resourceId);
        }
        return result;
    }

    public void createToolbar() {
        int statusBar = getStatusBarHeight(context);

        this.setOrientation(LinearLayout.VERTICAL);
        this.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));
        this.setBackgroundColor(ThemeColors.getToolBarColor());
        this.setFitsSystemWindows(false);

        // Main ActionBar row
        LinearLayout contentRow = new LinearLayout(context);
        contentRow.setOrientation(LinearLayout.HORIZONTAL);
        contentRow.setGravity(Gravity.CENTER_VERTICAL);
        contentRow.setPadding(
                AndroidUtilities.dp(8),
                statusBar,
                AndroidUtilities.dp(14),
                0
        );

        image = new ImageView(context);
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(
                AndroidUtilities.dp(42),
                AndroidUtilities.dp(42)
        );
        iconParams.gravity = Gravity.CENTER_VERTICAL;
        image.setLayoutParams(iconParams);
        image.setPadding(
                AndroidUtilities.dp(9),
                AndroidUtilities.dp(9),
                AndroidUtilities.dp(9),
                AndroidUtilities.dp(9)
        );
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);

        // Title + optional subtitle column
        LinearLayout titleColumn = new LinearLayout(context);
        titleColumn.setOrientation(LinearLayout.VERTICAL);
        titleColumn.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams titleColParams = new LinearLayout.LayoutParams(
                0,
                LayoutParams.WRAP_CONTENT,
                1f
        );
        titleColParams.setMarginStart(AndroidUtilities.dp(10));
        titleColParams.setMarginEnd(AndroidUtilities.dp(8));

        title = new TextView(context);
        title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 19);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        titleColumn.addView(title);

        subtitle = new TextView(context);
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
        subtitle.setTextColor(ThemeColors.getTextGrayColor());
        subtitle.setSingleLine(true);
        subtitle.setEllipsize(TextUtils.TruncateAt.END);
        subtitle.setVisibility(GONE);
        titleColumn.addView(subtitle);

        // Right-side live status pill
        statusBadge = new TextView(context);
        statusBadge.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);
        statusBadge.setTypeface(Typeface.DEFAULT_BOLD);
        statusBadge.setPadding(
                AndroidUtilities.dp(10),
                AndroidUtilities.dp(5),
                AndroidUtilities.dp(10),
                AndroidUtilities.dp(5)
        );
        statusBadge.setVisibility(GONE);

        contentRow.addView(image);
        contentRow.addView(titleColumn, titleColParams);
        contentRow.addView(statusBadge, new LinearLayout.LayoutParams(
                LayoutParams.WRAP_CONTENT,
                LayoutParams.WRAP_CONTENT
        ));

        this.addView(contentRow, new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT,
                AndroidUtilities.dp(56) + statusBar
        ));

        // Crisp 1px Telegram hairline divider
        View divider = new View(context);
        divider.setBackgroundColor(ThemeColors.getToolBarDividerColor());
        this.addView(divider, new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT,
                Math.max(1, AndroidUtilities.dp(0.6f))
        ));
    }

    public void setTextTitle(CharSequence title) {
        this.title.setText(title);
    }

    public void setTextSubtitle(CharSequence text) {
        if (text == null || text.length() == 0) {
            this.subtitle.setVisibility(GONE);
        } else {
            this.subtitle.setText(text);
            this.subtitle.setVisibility(VISIBLE);
        }
    }

    public void setColorTitle(int colorTitle) {
        this.title.setTextColor(colorTitle);
    }

    public void setImageDrawable(Drawable drawable) {
        this.image.setImageDrawable(drawable);
    }

    public void setRippleColor(int color) {
        Drawable rippleDrawable = new RippleDrawable(
                ColorStateList.valueOf(color),
                null,
                null
        );
        image.setBackground(rippleDrawable);
    }

    public void updateGhostBadge(boolean active, int activeCount, View.OnClickListener onClick) {
        statusBadge.setVisibility(VISIBLE);
        if (active) {
            statusBadge.setText("● GHOST " + activeCount);
            statusBadge.setTextColor(ThemeColors.getStatusActiveText());
            statusBadge.setBackground(TelegramStyle.createRoundedRipple(
                    ThemeColors.getStatusActiveBg(),
                    ThemeColors.getCellRippleColor(),
                    14f
            ));
        } else {
            statusBadge.setText("○ GHOST OFF");
            statusBadge.setTextColor(ThemeColors.getStatusIdleText());
            statusBadge.setBackground(TelegramStyle.createRoundedRipple(
                    ThemeColors.getStatusIdleBg(),
                    ThemeColors.getCellRippleColor(),
                    14f
            ));
        }
        statusBadge.setOnClickListener(onClick);
    }

    public ImageView getImage() {
        return this.image;
    }
}
