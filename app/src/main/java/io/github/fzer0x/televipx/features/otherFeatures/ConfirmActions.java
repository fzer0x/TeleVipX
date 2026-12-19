package io.github.fzer0x.televipx.features.otherFeatures;

import android.content.Context;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Configs.ConfigManager;
import io.github.fzer0x.televipx.base.BaseMethodHook;
import io.github.fzer0x.televipx.base.MethodHookParam;
import io.github.fzer0x.televipx.features.FeatureModule;
import io.github.fzer0x.televipx.hooks.HMethod;
import io.github.fzer0x.televipx.language.Keys;
import io.github.fzer0x.televipx.language.Translator;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.utils.Utils;
import io.github.fzer0x.televipx.virtuals.ActionBar.AlertDialog;
import io.github.fzer0x.televipx.xposed.XposedRuntime;

/**
 * Anti-missclick confirmation dialog before starting accidental Voice/Video calls.
 */
public class ConfirmActions implements FeatureModule {

    public static final String OWNER = "ConfirmActions";
    public static final ConfirmActions INSTANCE = new ConfirmActions();
    public static volatile boolean isEnable = false;

    private static final String VOIP_HELPER_CLASS = "org.telegram.ui.Components.voip.VoIPHelper";
    private static final ThreadLocal<Boolean> bypassCallConfirm = new ThreadLocal<>();

    public static boolean shouldBeActive() {
        return ConfigManager.confirmCalls != null && ConfigManager.confirmCalls.isEnable();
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
        if (!shouldBeActive()) {
            INSTANCE.disable();
            return;
        }
        if (isEnable) return;
        isEnable = true;

        try {
            Class<?> voipHelper = ClassLoad.getClass(VOIP_HELPER_CLASS, Utils.classLoader, false);
            if (voipHelper == null) {
                Logger.w("ConfirmActions: VoIPHelper class not found");
                return;
            }
            int hooked = 0;
            for (Method m : voipHelper.getDeclaredMethods()) {
                if (!Modifier.isStatic(m.getModifiers())) continue;
                if (!"startCall".equals(m.getName())) continue;
                final Method targetMethod = m;
                String hookId = "confirm:VoIPHelper#startCall/" + m.getParameterCount();
                Class<?>[] pTypes = m.getParameterTypes();
                Object[] hookArgs = new Object[pTypes.length + 1];
                System.arraycopy(pTypes, 0, hookArgs, 0, pTypes.length);
                hookArgs[pTypes.length] = new BaseMethodHook(hookId) {
                    @Override
                    protected void beforeMethod(MethodHookParam param) {
                        if (Boolean.TRUE.equals(bypassCallConfirm.get())) {
                            return;
                        }
                        if (ConfigManager.confirmCalls == null || !ConfigManager.confirmCalls.isEnable()) {
                            return;
                        }
                        Context ctx = Utils.getCurrentActivity();
                        if (ctx == null) return;

                        final Object[] savedArgs = param.args != null ? param.args.clone() : new Object[0];
                        param.setResult(null);

                        try {
                            AlertDialog dialog = new AlertDialog(ctx);
                            dialog.setTitle(Translator.get(Keys.ConfirmCallTitle));
                            dialog.setMessage(Translator.get(Keys.ConfirmCallMessage));
                            dialog.setPositiveButton(Translator.get(Keys.Done), AlertDialog.click(() -> {
                                bypassCallConfirm.set(Boolean.TRUE);
                                try {
                                    targetMethod.setAccessible(true);
                                    targetMethod.invoke(null, savedArgs);
                                } catch (Throwable invokeErr) {
                                    Logger.e(invokeErr);
                                } finally {
                                    bypassCallConfirm.remove();
                                }
                            }));
                            dialog.setNegativeButton(Translator.get(Keys.Cancel), null);
                            dialog.show();
                        } catch (Throwable dlgErr) {
                            Logger.e(dlgErr);
                        }
                    }
                };
                HMethod.hookMethod(voipHelper, targetMethod.getName(), hookArgs);
                hooked++;
            }
            if (hooked == 0) {
                Logger.w("ConfirmActions: no startCall methods found on VoIPHelper");
            }
        } catch (Throwable t) {
            Logger.e(t);
        }
    }
}
