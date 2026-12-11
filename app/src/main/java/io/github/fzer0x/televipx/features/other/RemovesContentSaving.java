package io.github.fzer0x.televipx.features.other;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;

import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Clients.ClientManager;
import io.github.fzer0x.televipx.Configs.ConfigManager;
import io.github.fzer0x.televipx.features.FeatureModule;
import io.github.fzer0x.televipx.features.ghostMode.GhostMode;
import io.github.fzer0x.televipx.base.BaseMethodHook;
import io.github.fzer0x.televipx.base.MethodHookParam;
import io.github.fzer0x.televipx.hooks.HMethod;
import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.xposed.ReflectHelper;
import io.github.fzer0x.televipx.xposed.XposedRuntime;

public class RemovesContentSaving implements FeatureModule {

    public static final String OWNER = "RemovesContentSaving";
    public static final RemovesContentSaving INSTANCE = new RemovesContentSaving();
    public static volatile boolean isEnable = false;

    public static void syncState() {
        INSTANCE.syncState(ConfigManager.removesContentSaving != null && ConfigManager.removesContentSaving.isEnable());
        GhostMode.syncState();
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

                if (ClassLoad.getClass(ClassNames.MESSAGES_CONTROLLER) != null) {
                    HMethod.hookMethodAndDeoptimize(ClassLoad.getClass(ClassNames.MESSAGES_CONTROLLER), Obfuscate.getMethodName("MessagesController", "isChatNoForwards"), ArgsResolver.merge("isChatNoForwards", new Class[]{ClassLoad.getClass(ClassNames.TLRPC_CHAT)}, new BaseMethodHook("content:MessagesController#isChatNoForwards") {
                        @Override
                        protected void beforeMethod(MethodHookParam param) {
                            if (ConfigManager.removesContentSaving.isEnable())
                                param.setResult(false);
                        }
                    }));
                    if (io.github.fzer0x.televipx.obfuscate.ObfuscationManager.isOfficialObfuscated()) {
                        Class<?> userFullClass = ClassLoad.getClass("org.telegram.tgnet.TLRPC$UserFull", io.github.fzer0x.televipx.utils.Utils.classLoader, false);
                        if (userFullClass != null) {
                            HMethod.hookMethodAndDeoptimize(ClassLoad.getClass(ClassNames.MESSAGES_CONTROLLER), Obfuscate.getMethodName("MessagesController", "isUserNoForwards"), userFullClass, new BaseMethodHook("content:MessagesController#isUserNoForwards") {
                                @Override
                                protected void beforeMethod(MethodHookParam param) {
                                    if (ConfigManager.removesContentSaving.isEnable())
                                        param.setResult(false);
                                }
                            });
                        }
                    }
                }

                if (ClassLoad.getClass(ClassNames.CHAT_ACTIVITY) != null && !ClientManager.is(ClientManager.Client.NagramXF)) {
                    HMethod.hookMethodAndDeoptimize(ClassLoad.getClass(ClassNames.CHAT_ACTIVITY), Obfuscate.getMethodName("ChatActivity", "hasSelectedNoforwardsMessage"), new BaseMethodHook("content:ChatActivity#hasSelectedNoforwardsMessage") {
                        @Override
                        protected void beforeMethod(MethodHookParam param) {
                            if (ConfigManager.removesContentSaving.isEnable())
                                param.setResult(false);
                        }
                    });
                }

                if (ClassLoad.getClass(ClassNames.MESSAGE_OBJECT) != null) {
                    HMethod.hookMethodAndDeoptimize(ClassLoad.getClass(ClassNames.MESSAGE_OBJECT), Obfuscate.getMethodName("MessageObject", "canForwardMessage"), new BaseMethodHook("content:MessageObject#canForwardMessage") {
                        @Override
                        protected void beforeMethod(MethodHookParam param) {
                            if (ConfigManager.removesContentSaving.isEnable())
                                param.setResult(true);
                        }
                    });
                }

                // Strip FLAG_SECURE only on non-sensitive screens (never strip on Passcode, 2FA, Login, or Wallet)
                HMethod.hookMethod(Window.class, "setFlags", int.class, int.class, new BaseMethodHook("content:Window#setFlags") {
                    @Override
                    protected void beforeMethod(MethodHookParam param) {
                        if (shouldStripSecureFlag() && param.thisObject instanceof Window) {
                            int flags = (int) param.args[0];
                            if ((flags & WindowManager.LayoutParams.FLAG_SECURE) != 0
                                    && !isSensitiveScreenActive((Window) param.thisObject)) {
                                param.args[0] = flags & ~WindowManager.LayoutParams.FLAG_SECURE;
                            }
                        }
                    }
                });
                HMethod.hookMethod(Window.class, "addFlags", int.class, new BaseMethodHook("content:Window#addFlags") {
                    @Override
                    protected void beforeMethod(MethodHookParam param) {
                        if (shouldStripSecureFlag() && param.thisObject instanceof Window) {
                            int flags = (int) param.args[0];
                            if ((flags & WindowManager.LayoutParams.FLAG_SECURE) != 0
                                    && !isSensitiveScreenActive((Window) param.thisObject)) {
                                param.args[0] = flags & ~WindowManager.LayoutParams.FLAG_SECURE;
                            }
                        }
                    }
                });

                // Block Secret Chat screenshot notifications (SecretChatHelper#sendScreenshotMessage)
                Class<?> secretChatHelper = ClassLoad.getClass(ClassNames.SECRET_CHAT_HELPER);
                if (secretChatHelper != null) {
                    String sendShotMethod = Obfuscate.getMethodName("SecretChatHelper", "sendScreenshotMessage");
                    int overloadIdx = 0;
                    for (java.lang.reflect.Method m : secretChatHelper.getDeclaredMethods()) {
                        if (m.getName().equals(sendShotMethod)) {
                            HMethod.hookMethod(m, new BaseMethodHook("content:SecretChatHelper#sendScreenshotMessage:" + (overloadIdx++)) {
                                @Override
                                protected void beforeMethod(MethodHookParam param) {
                                    if (shouldStripSecureFlag()) {
                                        param.setResult(null);
                                    }
                                }
                            });
                        }
                    }
                }

                // Ensure ConnectionsManager#sendRequestInternal hook is active for TL_messages_sendScreenshotNotification
                GhostMode.init();
            }
        } catch (Throwable t) {
            Logger.e(t);
        }
    }

    public static boolean shouldStripSecureFlag() {
        return (ConfigManager.removesContentSaving != null && ConfigManager.removesContentSaving.isEnable())
                || (ConfigManager.enableSavingStories != null && ConfigManager.enableSavingStories.isEnable())
                || (ConfigManager.secretMediaSave != null && ConfigManager.secretMediaSave.isEnable());
    }

    /**
     * Protects sensitive security/auth screens (Passcode lock, 2FA password, Login, Wallet/WebView)
     * from having FLAG_SECURE stripped.
     */
    public static boolean isSensitiveClassName(String className) {
        if (className == null || className.isEmpty()) return false;
        String lower = className.toLowerCase(java.util.Locale.US);
        return lower.contains("passcode")
                || lower.contains("twostepverification")
                || lower.contains("password")
                || lower.contains("loginactivity")
                || lower.contains("authactivity")
                || lower.contains("wallet")
                || lower.contains("sessionsactivity")
                || lower.contains("botwebview");
    }

    private static boolean isSensitiveScreenActive(Window window) {
        try {
            Activity activity = unwrapActivity(window.getContext());
            if (activity != null) {
                if (isSensitiveClassName(activity.getClass().getName())) {
                    return true;
                }
                // Check LaunchActivity's passcodeView overlay if present & visible
                try {
                    Object passcodeView = ReflectHelper.getObjectField(activity, "passcodeView");
                    if (passcodeView instanceof View && ((View) passcodeView).getVisibility() == View.VISIBLE) {
                        return true;
                    }
                } catch (Throwable ignored) {}

                // Check active top fragment in LaunchActivity (if unobfuscated/accessible)
                try {
                    Object lastFragment = ReflectHelper.callMethod(activity, "getLastFragment");
                    if (lastFragment != null && isSensitiveClassName(lastFragment.getClass().getName())) {
                        return true;
                    }
                } catch (Throwable ignored) {}
            }

            View decor = window.peekDecorView();
            if (decor != null && hasVisibleSensitiveView(decor, 0)) {
                return true;
            }
        } catch (Throwable ignored) {}
        return false;
    }

    private static boolean hasVisibleSensitiveView(View view, int depth) {
        if (view == null || view.getVisibility() != View.VISIBLE || depth > 5) return false;
        if (isSensitiveClassName(view.getClass().getName())) {
            return true;
        }
        if (view instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) view;
            int count = vg.getChildCount();
            for (int i = 0; i < count; i++) {
                if (hasVisibleSensitiveView(vg.getChildAt(i), depth + 1)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static Activity unwrapActivity(Context ctx) {
        while (ctx instanceof ContextWrapper) {
            if (ctx instanceof Activity) return (Activity) ctx;
            ctx = ((ContextWrapper) ctx).getBaseContext();
        }
        return null;
    }

}
