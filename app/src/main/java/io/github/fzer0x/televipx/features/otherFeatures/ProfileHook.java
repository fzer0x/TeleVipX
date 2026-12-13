package io.github.fzer0x.televipx.features.otherFeatures;

import java.lang.reflect.Field;

import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Clients.ClientManager;
import io.github.fzer0x.televipx.base.BaseMethodHook;
import io.github.fzer0x.televipx.base.MethodHookParam;
import io.github.fzer0x.televipx.features.privacy.PerChatPrivacyDialog;
import io.github.fzer0x.televipx.features.privacy.PerChatPrivacyManager;
import io.github.fzer0x.televipx.hooks.HMethod;
import io.github.fzer0x.televipx.language.Keys;
import io.github.fzer0x.televipx.language.Translator;
import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.utils.IdDateEstimator;
import io.github.fzer0x.televipx.utils.Utils;
import io.github.fzer0x.televipx.virtuals.ActionBar.ActionBarMenuItem;
import io.github.fzer0x.televipx.virtuals.ActionBar.AlertDialog;
import io.github.fzer0x.televipx.virtuals.ui.ProfileActivity;

import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class ProfileHook {

    private static volatile boolean initialized = false;

    public static void init(String className) {
        if (initialized || className == null) return;

        Class<?> clazz = ClassLoad.getClass(className);
        if (clazz == null) {
            FeatureStateManager.reset();
            return;
        }

        initialized = true;

        HMethod.hookMethod(ClassLoad.getClass(ClassNames.PROFILE_ACTIVITY), Obfuscate.getMethodName("ProfileActivity", "createActionBarMenu"), ArgsResolver.merge("createActionBarMenu", new Class[]{boolean.class}, new BaseMethodHook("profile:ProfileActivity#createActionBarMenu") {
            @Override
            protected void afterMethod(MethodHookParam param) {
                ProfileActivity profileActivity = new ProfileActivity(param.thisObject);
                if (getUserID(profileActivity) > 1) {

                    ActionBarMenuItem otherItem = profileActivity.getOtherItem();

                    if (otherItem.getActionBarMenuItem() != null) {

                        int drawableResource = 0x7f0806d3;

                        if (!ClientManager.is(ClientManager.Client.Nagram) && !ClientManager.is(ClientManager.Client.Momogram)) {
                            int resolved = io.github.fzer0x.televipx.virtuals.SettingsIconResolver.getDrawableId("msg_filled_menu_users");
                            if (resolved != 0) drawableResource = resolved;
                        }

                        otherItem.addSubItem(8353847, drawableResource, Translator.get(Keys.ApproximateCreationDate));
                    }
                }
                long targetDialogId = getDialogID(profileActivity);
                if (targetDialogId != 0L) {
                    ActionBarMenuItem otherItem = profileActivity.getOtherItem();
                    if (otherItem.getActionBarMenuItem() != null) {
                        int privacyIcon = io.github.fzer0x.televipx.virtuals.SettingsIconResolver.getDrawableId("msg_secret");
                        if (privacyIcon == 0) {
                            privacyIcon = io.github.fzer0x.televipx.virtuals.SettingsIconResolver.getIconSettings();
                        }
                        otherItem.addSubItem(PerChatPrivacyDialog.MENU_ID_CHAT_PRIVACY, privacyIcon, "Chat Privacy");
                    }
                }
            }
        }));

        HMethod.hookMethod(clazz, Obfuscate.getMethodName("ActionBar$ActionBarMenuOnItemClick", "onItemClick"), int.class, new BaseMethodHook("profile:ActionBarMenuOnItemClick#onItemClick") {
            @Override
            protected void afterMethod(MethodHookParam param) {

                int id = (int) param.args[0];

                if (id == 8353847) {
                    final Object thisClass = findOuterProfileActivity(param.thisObject);
                    if (thisClass == null) return;
                    ProfileActivity profile = new ProfileActivity(thisClass);

                    AlertDialog alertDialog = new AlertDialog(Utils.getCurrentActivity());
                    alertDialog.setTitle(Translator.get(Keys.TeleVip));
                    alertDialog.setMessage("\n" +
                            Translator.get(Keys.ApproximateCreationDate) + " : " +
                                    IdDateEstimator.getYearAndMethod(getUserID(profile)) + "\n\n" +
                                    Translator.get(Keys.Age) + " : " +
                                    IdDateEstimator.getAge(getUserID(profile)) + "\n\n" +
                                    Translator.get(Keys.ApproximateCreationDateNotice)
                    );
                    alertDialog.setPositiveButton(Translator.get(Keys.Done), null);
                    alertDialog.show();
                } else if (id == PerChatPrivacyDialog.MENU_ID_CHAT_PRIVACY) {
                    final Object thisClass = findOuterProfileActivity(param.thisObject);
                    if (thisClass == null) return;
                    ProfileActivity profile = new ProfileActivity(thisClass);
                    long targetDialogId = getDialogID(profile);
                    if (targetDialogId != 0L) {
                        PerChatPrivacyDialog.show(
                                Utils.getCurrentActivity(),
                                PerChatPrivacyManager.getCurrentAccountIdSafe(),
                                targetDialogId,
                                null
                        );
                    }
                }
            }
        });
    }

    private static long getUserID(ProfileActivity profile) {
        if (profile.getUserId() > 1) {
            return profile.getUserId();
        }
        return 0;
    }

    private static long getDialogID(ProfileActivity profile) {
        long uid = profile.getUserId();
        if (uid > 1L) return uid;
        long cid = profile.getChatId();
        if (cid != 0L) return -Math.abs(cid);
        return 0L;
    }

    private static Object findOuterProfileActivity(Object clickListener) {
        if (clickListener == null) return null;
        Class<?> profileCls = ClassLoad.getClass(ClassNames.PROFILE_ACTIVITY, Utils.classLoader, false);
        try {
            Object outer = ReflectHelper.getObjectField(clickListener, Obfuscate.getFieldName("ProfileActivity", "this$0"));
            if (outer != null && (profileCls == null || profileCls.isInstance(outer))) {
                return outer;
            }
        } catch (Throwable ignored) {}
        if (profileCls != null) {
            try {
                for (Field f : clickListener.getClass().getDeclaredFields()) {
                    if (profileCls.isAssignableFrom(f.getType())) {
                        f.setAccessible(true);
                        Object val = f.get(clickListener);
                        if (val != null) return val;
                    }
                }
            } catch (Throwable ignored) {}
        }
        return null;
    }

}