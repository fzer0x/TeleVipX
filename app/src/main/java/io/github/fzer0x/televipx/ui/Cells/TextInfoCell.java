package io.github.fzer0x.televipx.ui.Cells;

import android.content.Context;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.TextView;

import io.github.fzer0x.televipx.application.AndroidUtilities;
import io.github.fzer0x.televipx.ui.ThemeColors;
import io.github.fzer0x.televipx.virtuals.ui.Components.LayoutHelper;

public class TextInfoCell extends FrameLayout {

    private final TextView textView;

    public TextInfoCell(Context context) {
        super(context);
        setBackgroundColor(ThemeColors.getBackgroundGrayColor());

        textView = new TextView(context);
        textView.setTextColor(ThemeColors.getTextGrayColor());
        textView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        textView.setLineSpacing(AndroidUtilities.dp(2), 1.0f);
        textView.setGravity(Gravity.START);
        textView.setPadding(
                AndroidUtilities.dp(4),
                AndroidUtilities.dp(10),
                AndroidUtilities.dp(4),
                AndroidUtilities.dp(14)
        );
        addView(textView, LayoutHelper.createFrame(
                LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT,
                Gravity.START,
                12, 0, 12, 0
        ));
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(
                MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        );
    }

    public TextView getTextView() {
        return textView;
    }
}
