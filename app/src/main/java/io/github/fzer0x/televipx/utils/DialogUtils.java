package io.github.fzer0x.televipx.utils;

import static io.github.fzer0x.televipx.application.AndroidUtilities.dp;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.widget.LinearLayout;

import io.github.fzer0x.televipx.language.Keys;
import io.github.fzer0x.televipx.language.Translator;
import io.github.fzer0x.televipx.ui.ThemeColors;
import io.github.fzer0x.televipx.virtuals.ActionBar.AlertDialog;
import io.github.fzer0x.televipx.ui.Cells.RadioColorCell;

public class DialogUtils {

    public static Dialog createSingleChoiceDialog(Activity parentActivity, final String[] options, final String title, final int selected, final DialogInterface.OnClickListener listener) {
        final LinearLayout linearLayout = new LinearLayout(parentActivity);
        linearLayout.setOrientation(LinearLayout.VERTICAL);
        AlertDialog builder = new AlertDialog(parentActivity);
        for (int a = 0; a < options.length; a++) {
            RadioColorCell cell = new RadioColorCell(parentActivity);
            cell.setPadding(dp(4), 0, dp(4), 0);
            cell.setTag(a);
            cell.setCheckColor(ThemeColors.getTextColor(), ThemeColors.getTextBlueColor());
            cell.setTextAndValue(options[a], selected == a);
            linearLayout.addView(cell);
            cell.setOnClickListener(v -> {
                int sel = (Integer) v.getTag();
                builder.getDismissRunnable().run();
                listener.onClick(null, sel);
            });
        }

        builder.setTitle(title);
        builder.setView(linearLayout);
        builder.setPositiveButton(Translator.get(Keys.Cancel), null);
        return builder.create();
    }

    public static void showQuranAlert(Context context){
        AlertDialog alertDialog = new AlertDialog(context);
        alertDialog.setTitle("TeleVip");
        alertDialog.setMessage(Translator.get(Keys.QuranNotification));
        alertDialog.setPositiveButton(Translator.get(Keys.Done), null);
        alertDialog.show();
    }
}
