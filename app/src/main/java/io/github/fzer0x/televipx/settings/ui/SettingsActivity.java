package io.github.fzer0x.televipx.settings.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;

import androidx.recyclerview.widget.LinearLayoutManager;

import io.github.fzer0x.televipx.Audio;
import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Drawable.ArrowDrawable;
import io.github.fzer0x.televipx.application.AndroidUtilities;
import io.github.fzer0x.televipx.base.BaseMethodHook;
import io.github.fzer0x.televipx.base.MethodHookParam;
import io.github.fzer0x.televipx.hooks.HMethod;
import io.github.fzer0x.televipx.language.Keys;
import io.github.fzer0x.televipx.language.Translator;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.settings.adapter.ListAdapter;
import io.github.fzer0x.televipx.settings.controller.SettingsController;
import io.github.fzer0x.televipx.ui.GhostHeaderCard;
import io.github.fzer0x.televipx.ui.ThemeColors;
import io.github.fzer0x.televipx.ui.toolBar.MainToolBar;
import io.github.fzer0x.televipx.virtuals.ui.Components.RecyclerListView;

public class SettingsActivity {

    public static boolean isSettings;

    private final Context context;

    public RecyclerListView listView;
    private MainToolBar toolbar;
    private GhostHeaderCard headerCard;

    public View createView(SettingsController settingsController) {

        LinearLayout layout = new LinearLayout(context);

        try {
            layout.setOrientation(LinearLayout.VERTICAL);
            layout.setBackgroundColor(ThemeColors.getBackgroundGrayColor());

            // 1. Upgraded Telegram-style ActionBar
            toolbar = new MainToolBar(context);
            toolbar.setColorTitle(ThemeColors.getTextToolBarColor());
            toolbar.setRippleColor(ThemeColors.getToolBarRippleColor());
            toolbar.setTextTitle(Translator.get(Keys.GhostMode));
            toolbar.setTextSubtitle("Ghost & Extras");

            ArrowDrawable arrow = new ArrowDrawable();
            toolbar.setImageDrawable(arrow);
            toolbar.getImage().setOnClickListener(v -> settingsController.hide());
            layout.addView(toolbar);

            // 2. Telegram-style Ghost Hero Banner Card
            headerCard = new GhostHeaderCard(context);
            headerCard.setCallbacks(new GhostHeaderCard.Callbacks() {
                @Override
                public void onMasterGhostToggled(boolean enabled) {
                    refreshHeaderStatus();
                    if (listView != null && listView.getAdapter() != null) {
                        listView.getAdapter().notifyDataSetChanged();
                    }
                }

                @Override
                public void onDiagnosticsClicked() {
                    SettingsAdapter.showModuleStatusDialog(context);
                }
            });
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            int marginH = AndroidUtilities.dp(12);
            cardParams.setMargins(marginH, AndroidUtilities.dp(12), marginH, AndroidUtilities.dp(10));
            layout.addView(headerCard, cardParams);

            // 2b. Live Search Bar for quick feature filtering
            SettingsAdapter.setSearchQuery("");
            EditText searchInput = new EditText(context);
            searchInput.setHint(Translator.get(Keys.SearchSettingsHint));
            searchInput.setSingleLine(true);
            searchInput.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            searchInput.setTextColor(ThemeColors.getTextColor());
            searchInput.setHintTextColor(ThemeColors.getTextGrayColor());
            int padH = AndroidUtilities.dp(14);
            int padV = AndroidUtilities.dp(10);
            searchInput.setPadding(padH, padV, padH, padV);
            GradientDrawable searchBg = new GradientDrawable();
            searchBg.setColor(ThemeColors.getCardBackgroundColor());
            searchBg.setCornerRadius(AndroidUtilities.dp(12));
            searchInput.setBackground(searchBg);
            searchInput.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    SettingsAdapter.setSearchQuery(s != null ? s.toString() : "");
                    if (listView != null && listView.getAdapter() != null) {
                        listView.getAdapter().notifyDataSetChanged();
                    }
                }

                @Override
                public void afterTextChanged(Editable s) {}
            });
            LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            searchParams.setMargins(marginH, 0, marginH, AndroidUtilities.dp(10));
            layout.addView(searchInput, searchParams);

            // 3. Grouped Rounded-Card RecyclerListView (unified module RecyclerView — no DEX injection)
            listView = new RecyclerListView(context);
            listView.setAdapter(new ListAdapter(context, settingsController));
            listView.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false));

            View rv = listView.getRecyclerListView();
            rv.setBackgroundColor(ThemeColors.getBackgroundGrayColor());
            rv.setPadding(marginH, 0, marginH, AndroidUtilities.dp(24));
            if (rv instanceof ViewGroup) {
                ((ViewGroup) rv).setClipToPadding(false);
            }
            listView.setVerticalScrollBarEnabled(false);

            LinearLayout.LayoutParams recyclerParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    0,
                    1f
            );
            layout.addView(rv, recyclerParams);

            refreshHeaderStatus();

        } catch (Throwable e) {
            Logger.e(e);
        }

        return layout;
    }

    public void refreshHeaderStatus() {
        try {
            if (headerCard != null) {
                headerCard.refreshState();
            }
        } catch (Throwable ignored) {}
    }

    public SettingsActivity(Context context) {
        this.context = context;
        isSettings = true;
    }

    public static void init(SettingsController settingsController) {
        Audio.init();
        try {
            HMethod.hookMethod(ClassLoad.getClass(ClassNames.LAUNCH_ACTIVITY), "onBackPressed", new BaseMethodHook("settings:LaunchActivity#onBackPressed") {
                @Override
                protected void beforeMethod(MethodHookParam param) {
                    if (isSettings) {
                        settingsController.hide();
                        param.setResult(null);
                    }
                }
            });

            HMethod.hookMethod(ClassLoad.getClass(ClassNames.ANDROID_UTILITIES), Obfuscate.getMethodName("AndroidUtilities", "isTabletInternal"), new BaseMethodHook("settings:AndroidUtilities#isTabletInternal") {
                @Override
                protected void beforeMethod(MethodHookParam param) {
                    if (isSettings) {
                        param.setResult(true);
                    }
                }
            });
        } catch (Throwable e) {
            Logger.e(e);
        }
    }
}
