package io.github.fzer0x.televipx.settings.controller;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.app.Activity;
import android.content.Context;
import android.os.Build;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;

import io.github.fzer0x.televipx.Configs.ConfigPreferences;
import io.github.fzer0x.televipx.language.Keys;
import io.github.fzer0x.televipx.language.Translator;
import io.github.fzer0x.televipx.settings.ui.SettingsActivity;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.utils.Utils;
import io.github.fzer0x.televipx.virtuals.ActionBar.AlertDialog;
import io.github.fzer0x.televipx.virtuals.messenger.browser.Browser;
import io.github.fzer0x.televipx.virtuals.ui.LaunchActivity;

public class SettingsController {

    public FrameLayout settingsView;

    public SettingsActivity settingsActivity;

    private Object predictiveBackCallback;
    private Activity predictiveBackHostActivity;
    private volatile boolean isHiding = false;

    public SettingsController() {}

    private void registerPredictiveBack(Activity activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || activity == null) return;
        unregisterPredictiveBack();
        try {
            OnBackInvokedCallback callback = this::hide;
            activity.getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_OVERLAY,
                    callback
            );
            predictiveBackCallback = callback;
            predictiveBackHostActivity = activity;
        } catch (Throwable t) {
            Logger.e(t);
        }
    }

    private void unregisterPredictiveBack() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return;
        Object cb = predictiveBackCallback;
        Activity host = predictiveBackHostActivity;
        predictiveBackCallback = null;
        predictiveBackHostActivity = null;
        if (cb instanceof OnBackInvokedCallback && host != null) {
            try {
                host.getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback((OnBackInvokedCallback) cb);
            } catch (Throwable ignored) {}
        }
    }

    public void openView(){
        try {
            if (settingsView == null) {
                settingsView = new FrameLayout(getContext());
            }

            settingsView.removeAllViews();
            settingsActivity = new SettingsActivity(getContext());
            showJoinTeleVip();

            settingsView.addView(settingsActivity.createView(this));

            show(settingsView);
        } catch (Throwable e) {
            Logger.e(e);
        }
    }

    private void showJoinTeleVip() {
        try {
            if (!ConfigPreferences.getBoolean("JTV")) {
                AlertDialog alertDialog = new AlertDialog(getContext());

                alertDialog.setTitle(Translator.get(Keys.GhostMode));
                alertDialog.setMessage(Translator.get(Keys.JoinTeleVip));

                alertDialog.setPositiveButton(Translator.get(Keys.Join), AlertDialog.click(() -> {
                    Browser.openUrl(getContext(), "https://t.me/+gZj737b2yho4ODdi");
                    hide();
                }));

                alertDialog.setNegativeButton(Translator.get(Keys.Cancel), null);
                alertDialog.setNeutralButton(Translator.get(Keys.DontShowAgain), AlertDialog.click(() -> ConfigPreferences.putBoolean("JTV", true)));
                alertDialog.show();
            }
        } catch (Throwable e) {
            Logger.e(e);
        }
    }

    public void show(View target) {
        isHiding = false;
        Activity currentActivity = Utils.getCurrentActivity();
        LaunchActivity launchActivity = new LaunchActivity(currentActivity);
        registerPredictiveBack(currentActivity);
        if (target.getParent() == null) {
            launchActivity.frameLayout.addView(target);
        }

        target.setVisibility(View.VISIBLE);
        target.bringToFront();

        float startX = target.getResources().getDisplayMetrics().widthPixels * 0.22f;
        target.setAlpha(0f);
        target.setTranslationX(startX);
        target.animate()
                .alpha(1f)
                .translationX(0f)
                .setDuration(240)
                .setInterpolator(new DecelerateInterpolator(1.8f))
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        for (int i = 0; i < launchActivity.frameLayout.getChildCount(); i++) {
                            View child = launchActivity.frameLayout.getChildAt(i);
                            if (child != target) {
                                child.setVisibility(View.GONE);
                            }
                        }
                    }
                })
                .start();
    }

    public void hide() {
        unregisterPredictiveBack();
        if (isHiding) return;
        if (settingsView == null) {
            SettingsActivity.isSettings = false;
            return;
        }
        isHiding = true;
        View target = settingsView;
        LaunchActivity launchActivity = new LaunchActivity(target.getContext());
        for (int i = 0; i < launchActivity.frameLayout.getChildCount(); i++) {
            View child = launchActivity.frameLayout.getChildAt(i);
            if (child != target) {
                child.setVisibility(View.VISIBLE);
            }
        }

        float endX = target.getResources().getDisplayMetrics().widthPixels * 0.22f;
        target.animate()
                .alpha(0f)
                .translationX(endX)
                .setDuration(200)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        target.setVisibility(View.GONE);
                        target.setAlpha(1f);
                        target.setTranslationX(0f);
                        if (target.getParent() != null) {
                            launchActivity.frameLayout.removeView(target);
                        }
                        settingsView = null;
                        SettingsActivity.isSettings = false;
                        isHiding = false;
                    }
                })
                .start();
    }

    public Context getContext() {
        return Utils.getCurrentActivity();
    }

}
