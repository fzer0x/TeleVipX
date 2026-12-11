package io.github.fzer0x.televipx.features.otherFeatures;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.widget.Toast;

import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.base.BaseMethodHook;
import io.github.fzer0x.televipx.base.MethodHookParam;
import io.github.fzer0x.televipx.hooks.HMethod;
import io.github.fzer0x.televipx.language.Keys;
import io.github.fzer0x.televipx.language.Translator;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.utils.Utils;
import io.github.fzer0x.televipx.virtuals.ActionBar.SimpleTextView;
import io.github.fzer0x.televipx.virtuals.ui.ProfileActivity;

public class CopyNameHook {

    public static void init() {
        try {
            if (ClassLoad.getClass(ClassNames.PROFILE_ACTIVITY) != null) {

                HMethod.hookMethod(ClassLoad.getClass(ClassNames.PROFILE_ACTIVITY), Obfuscate.getMethodName("ProfileActivity", "createView"), ArgsResolver.merge("createView", new Class[]{Context.class}, new BaseMethodHook("profile:ProfileActivity#createView:copyName") {
                    @Override
                    protected void afterMethod(MethodHookParam param) {
                        final ProfileActivity profileActivity = new ProfileActivity(param.thisObject);

                        Object[] nameTextViewArray = profileActivity.getNameTextView();

                        if (nameTextViewArray != null && nameTextViewArray.length > 0) {
                            Object targetView = nameTextViewArray.length > 1 ? nameTextViewArray[1] : nameTextViewArray[0];
                            if (targetView == null) return;
                            SimpleTextView simpleTextView = new SimpleTextView(targetView);

                            if (simpleTextView.getSimpleTextView() != null) {
                                simpleTextView.getSimpleTextView().setOnClickListener(v -> {
                                    try {
                                        if (simpleTextView.getText() != null) {
                                            String name = Translator.get(Keys.Copied, simpleTextView.getText());
                                            ((ClipboardManager) Utils.getCurrentActivity().getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("clipboard", simpleTextView.getText()));
                                            Toast.makeText(Utils.getCurrentActivity(), name, Toast.LENGTH_LONG).show();
                                        }
                                    } catch (Throwable ignored) {}
                                });
                            }
                        }
                    }
                }));
            }
        } catch (Throwable t) {
            Logger.e(t);
        }
    }
}
