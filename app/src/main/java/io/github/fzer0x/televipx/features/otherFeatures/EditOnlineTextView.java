package io.github.fzer0x.televipx.features.otherFeatures;


import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.widget.Toast;

import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Configs.ConfigManager;
import io.github.fzer0x.televipx.base.BaseMethodHook;
import io.github.fzer0x.televipx.base.MethodHookParam;
import io.github.fzer0x.televipx.features.FeatureModule;
import io.github.fzer0x.televipx.hooks.HMethod;
import io.github.fzer0x.televipx.language.Keys;
import io.github.fzer0x.televipx.language.Translator;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.ui.ThemeColors;
import io.github.fzer0x.televipx.utils.Utils;
import io.github.fzer0x.televipx.virtuals.ActionBar.SimpleTextView;
import io.github.fzer0x.televipx.virtuals.ui.ProfileActivity;
import io.github.fzer0x.televipx.xposed.XposedRuntime;

public class EditOnlineTextView implements FeatureModule {
    public static final String OWNER = "EditOnlineTextView";
    public static final EditOnlineTextView INSTANCE = new EditOnlineTextView();
    public static volatile boolean isEnable = false;

    public static boolean shouldBeActive() {
        return (ConfigManager.showUserID != null && ConfigManager.showUserID.isEnable())
                || (ConfigManager.hideOnline != null && ConfigManager.hideOnline.isEnable());
    }

    public static void syncState() {
        INSTANCE.syncState(shouldBeActive());
    }

    @Override
    public String getOwnerKey() {
        return OWNER;
    }

    @Override
    public boolean isEnabled() {
        return isEnable;
    }

    @Override
    public void enable() {
        init();
    }

    @Override
    public void disable() {
        if (isEnable) {
            XposedRuntime.unhookByOwner(OWNER);
            isEnable = false;
        }
    }

    public static void init() {
        try {
            if (!isEnable) {
                isEnable = true;
                HMethod.hookMethod(ClassLoad.getClass(ClassNames.PROFILE_ACTIVITY),
                        Obfuscate.getMethodName("ProfileActivity", "updateProfileData"),
                        ArgsResolver.merge("updateProfileData", new Class[]{boolean.class},
                                new BaseMethodHook("profile:ProfileActivity#updateProfileData") {
                                    @Override
                                    protected void afterMethod(MethodHookParam param) {
                                        final ProfileActivity profileActivity = new ProfileActivity(param.thisObject);

                                        Object[] onlineTextViewArray = profileActivity.getOnlineTextView();

                                        if (onlineTextViewArray != null && onlineTextViewArray.length > 0) {
                                            Object offlineTarget = onlineTextViewArray.length > 1 ? onlineTextViewArray[1] : onlineTextViewArray[0];
                                            if (offlineTarget != null && ConfigManager.hideOnline != null && ConfigManager.hideOnline.isEnable()) {
                                                SimpleTextView simpleTextView = new SimpleTextView(offlineTarget);

                                                if (simpleTextView.getSimpleTextView() != null) {
                                                    if ((profileActivity.getUserId() != 0 && profileActivity.getUserId() == profileActivity.getBaseFragment().getUserConfig().getClientUserId())) {
                                                        try {
                                                            simpleTextView.setText(Translator.get(Keys.UserOffline));
                                                        } catch (Throwable ignored) {}
                                                    }
                                                }
                                            }

                                            Object idTarget = onlineTextViewArray.length > 3 ? onlineTextViewArray[3] : onlineTextViewArray[0];
                                            if (idTarget != null && ConfigManager.showUserID != null && ConfigManager.showUserID.isEnable()) {
                                                SimpleTextView simpleTextView2 = new SimpleTextView(idTarget);
                                                if (simpleTextView2.getSimpleTextView() != null) {
                                                    try {
                                                        long rawId = getID(profileActivity);
                                                        if (rawId == 0) return;
                                                        String id = String.valueOf(rawId);
                                                        CharSequence oldText = simpleTextView2.getText();
                                                        if (oldText != null && oldText.toString().contains("ID: " + id)) {
                                                            return;
                                                        }

                                                        SpannableStringBuilder sb = new SpannableStringBuilder();
                                                        sb.append("\u200E");

                                                        sb.append("\u200F");
                                                        if (oldText != null) sb.append(oldText);
                                                        sb.append("\n");

                                                        int start = sb.length();
                                                        sb.append("ID: ").append(id);

                                                        sb.setSpan(new RelativeSizeSpan(1.0f), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                                                        sb.setSpan(new ForegroundColorSpan(ThemeColors.getTextColor()), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

                                                        simpleTextView2.setMaxLines(2);
                                                        simpleTextView2.setText(sb, true);
                                                        simpleTextView2.getSimpleTextView().setOnClickListener(v -> {
                                                            try {
                                                                if (simpleTextView2.getText() != null) {
                                                                    String name = Translator.get(Keys.Copied, id);
                                                                    ((ClipboardManager) Utils.getCurrentActivity().getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("clipboard", id));
                                                                    Toast.makeText(Utils.getCurrentActivity(), name, Toast.LENGTH_LONG).show();
                                                                }
                                                            } catch (Throwable ignored) {}
                                                        });
                                                    } catch (Throwable ignored) {}
                                                }
                                            }
                                        }
                                    }
                                })
                );
            }
        } catch (Throwable t) {
            Logger.e(t);
        }
    }

    private static long getID(ProfileActivity profile) {
        if (profile.getUserId() > 1) {
            return profile.getUserId();
        } else {
            return profile.getChatId();
        }
    }

}
