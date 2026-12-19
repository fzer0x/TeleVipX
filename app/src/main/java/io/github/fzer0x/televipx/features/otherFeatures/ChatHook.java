package io.github.fzer0x.televipx.features.otherFeatures;

import android.content.Context;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Clients.ClientManager;
import io.github.fzer0x.televipx.base.BaseMethodHook;
import io.github.fzer0x.televipx.features.ghostMode.HideSeen;
import io.github.fzer0x.televipx.features.privacy.PerChatPrivacyDialog;
import io.github.fzer0x.televipx.features.privacy.PerChatPrivacyManager;
import io.github.fzer0x.televipx.hooks.HMethod;
import io.github.fzer0x.televipx.language.Keys;
import io.github.fzer0x.televipx.language.Translator;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.utils.Utils;
import io.github.fzer0x.televipx.virtuals.ActionBar.ActionBarMenuItem;
import io.github.fzer0x.televipx.virtuals.ActionBar.AlertDialog;
import io.github.fzer0x.televipx.virtuals.ActionBar.Theme;
import io.github.fzer0x.televipx.virtuals.ui.ChatActivity;

import io.github.fzer0x.televipx.base.MethodHookParam;
import io.github.fzer0x.televipx.xposed.ReflectHelper;

public class ChatHook {

    private static volatile boolean createViewHooked = false;
    private static final Set<String> hookedClickClasses = ConcurrentHashMap.newKeySet();

    public static void init(String className) {
        if (ClientManager.is(ClientManager.Client.Nagram) || ClientManager.is(ClientManager.Client.TelegramPlus)) return;

        Class<?> clazz = className != null ? ClassLoad.getClass(className) : null;
        if (clazz == null) {
            FeatureStateManager.reset();
            return;
        }
        try {
            if (!createViewHooked) {
                createViewHooked = true;
                HMethod.hookMethod(ClassLoad.getClass(ClassNames.CHAT_ACTIVITY), Obfuscate.getMethodName("ChatActivity", "createView"), ArgsResolver.merge("createView", new Class[]{Context.class}, new BaseMethodHook("chat:ChatActivity#createView") {
                    @Override
                    protected void afterMethod(MethodHookParam param) {
                        try {
                            ChatActivity chatActivity = new ChatActivity(param.thisObject);

                            // Ensure the actual ActionBar click listener attached to this ChatActivity is hooked
                            hookActionBarListenerFromChat(chatActivity);

                            ActionBarMenuItem headerItem = chatActivity.getHeaderItem();
                            if (headerItem.getActionBarMenuItem() != null) {
                                hookHeaderItemDelegateIfPresent(headerItem.getActionBarMenuItem());

                                int drawableResource = io.github.fzer0x.televipx.virtuals.SettingsIconResolver.getDrawableId("msg_go_up");

                                if (!ClientManager.is(ClientManager.Client.iMe) && !ClientManager.is(ClientManager.Client.iMeWeb) && !ClientManager.is(ClientManager.Client.TelegramPlus) && !ClientManager.is(ClientManager.Client.XPlus) && !ClientManager.is(ClientManager.Client.forkgram) && !ClientManager.is(ClientManager.Client.forkgramBeta)) {
                                    headerItem.lazilyAddSubItem(8353847, drawableResource, Translator.get(Keys.ToTheBeginning));
                                }
                                drawableResource = io.github.fzer0x.televipx.virtuals.SettingsIconResolver.getDrawableId("player_new_order");

                                headerItem.lazilyAddSubItem(8353848, drawableResource, Translator.get(Keys.ToTheMessage));

                                int privacyIcon = io.github.fzer0x.televipx.virtuals.SettingsIconResolver.getDrawableId("msg_secret");
                                if (privacyIcon == 0) {
                                    privacyIcon = io.github.fzer0x.televipx.virtuals.SettingsIconResolver.getIconSettings();
                                }
                                boolean attachedDirect = false;
                                try {
                                    Object subItem = headerItem.addSubItem(PerChatPrivacyDialog.MENU_ID_CHAT_PRIVACY, privacyIcon, "Chat Privacy");
                                    if (subItem instanceof View) {
                                        ((View) subItem).setOnClickListener(v -> {
                                            headerItem.closeSubMenuSafe();
                                            openChatPrivacy(chatActivity);
                                        });
                                        attachedDirect = true;
                                    }
                                } catch (Throwable t) {
                                    Logger.w("ChatHook: addSubItem fallback to lazilyAddSubItem (" + t.getClass().getSimpleName() + ")");
                                }
                                if (!attachedDirect) {
                                    headerItem.lazilyAddSubItem(PerChatPrivacyDialog.MENU_ID_CHAT_PRIVACY, privacyIcon, "Chat Privacy");
                                }

                                int readIcon = io.github.fzer0x.televipx.virtuals.SettingsIconResolver.getDrawableId("msg_markread");
                                if (readIcon == 0) {
                                    readIcon = io.github.fzer0x.televipx.virtuals.SettingsIconResolver.getDrawableId("msg_seen");
                                }
                                boolean attachedReadDirect = false;
                                try {
                                    Object readSub = headerItem.addSubItem(PerChatPrivacyDialog.MENU_ID_MARK_READ_NOW, readIcon, Translator.get(Keys.MarkReadNow));
                                    if (readSub instanceof View) {
                                        ((View) readSub).setOnClickListener(v -> {
                                            headerItem.closeSubMenuSafe();
                                            markChatReadNow(chatActivity);
                                        });
                                        attachedReadDirect = true;
                                    }
                                } catch (Throwable t) {
                                    Logger.w("ChatHook: markRead addSubItem fallback (" + t.getClass().getSimpleName() + ")");
                                }
                                if (!attachedReadDirect) {
                                    headerItem.lazilyAddSubItem(PerChatPrivacyDialog.MENU_ID_MARK_READ_NOW, readIcon, Translator.get(Keys.MarkReadNow));
                                }

                            }
                            PerChatPrivacyDialog.updateChatToolbarBadge(chatActivity);
                        } catch (Throwable t){
                            Logger.e(t);
                        }

                    }
                }));
            }

            hookOnItemClick(clazz);
        } catch (Throwable t){
            createViewHooked = false;
            Logger.e(t);
            FeatureStateManager.reset();
        }
    }

    private static void hookActionBarListenerFromChat(ChatActivity chatActivity) {
        try {
            ViewGroup actionBar = chatActivity.getBaseFragment().getActionBar();
            if (actionBar == null) {
                Logger.w("ChatHook: actionBar is null in createView");
                return;
            }
            Class<?> listenerBase = ClassLoad.getClass(ClassNames.ACTION_BAR_MENU_ON_ITEM_CLICK, Utils.classLoader, false);
            if (listenerBase == null) {
                Logger.w("ChatHook: listenerBase is null in createView");
                return;
            }
            Class<?> cur = actionBar.getClass();
            while (cur != null && cur != Object.class) {
                for (Field f : cur.getDeclaredFields()) {
                    if (listenerBase.isAssignableFrom(f.getType())) {
                        f.setAccessible(true);
                        Object listener = f.get(actionBar);
                        if (listener != null) {
                            String listenerClassName = listener.getClass().getName();
                            if (!listenerClassName.equals(FeatureStateManager.getChatClass())) {
                                FeatureStateManager.saveChat(listenerClassName);
                            }
                            hookOnItemClick(listener.getClass());
                            return;
                        }
                    }
                }
                cur = cur.getSuperclass();
            }
            Logger.w("ChatHook: no ActionBarMenuOnItemClick found on actionBar=" + actionBar.getClass().getName());
        } catch (Throwable t) {
            Logger.e(t);
        }
    }

    private static void hookHeaderItemDelegateIfPresent(Object headerItemObj) {
        if (headerItemObj == null) return;
        try {
            Class<?> cur = headerItemObj.getClass();
            while (cur != null && cur != Object.class) {
                for (Field f : cur.getDeclaredFields()) {
                    Class<?> ft = f.getType();
                    if (ft.isInterface()) {
                        Method singleIntMethod = findSingleIntVoidMethod(ft);
                        if (singleIntMethod != null) {
                            f.setAccessible(true);
                            Object delegate = f.get(headerItemObj);
                            if (delegate != null) {
                                hookCustomIntClick(delegate.getClass(), singleIntMethod.getName());
                            }
                        }
                    }
                }
                cur = cur.getSuperclass();
            }
        } catch (Throwable ignored) {}
    }

    private static Method findSingleIntVoidMethod(Class<?> iface) {
        Method[] methods = iface.getDeclaredMethods();
        Method found = null;
        for (Method m : methods) {
            if (m.getParameterTypes().length == 1 && m.getParameterTypes()[0] == int.class && m.getReturnType() == void.class) {
                if (found != null) return null;
                found = m;
            }
        }
        return found;
    }

    private static void hookCustomIntClick(Class<?> clazz, String methodName) {
        if (clazz == null || methodName == null) return;
        String key = clazz.getName() + "#" + methodName;
        if (!hookedClickClasses.add(key)) return;
        try {
            String hookId = "chat:HeaderItemDelegate#" + key;
            HMethod.hookMethod(clazz, methodName, int.class, new BaseMethodHook(hookId) {
                @Override
                protected void afterMethod(MethodHookParam param) {
                    handleMenuClick(param.thisObject, (int) param.args[0]);
                }
            });
            Logger.l("ChatHook: hooked headerItem delegate " + key);
        } catch (Throwable t) {
            hookedClickClasses.remove(key);
            Logger.e(t);
        }
    }

    private static void hookOnItemClick(Class<?> clazz) {
        if (clazz == null) return;
        String name = clazz.getName();
        if (!hookedClickClasses.add(name)) return;
        try {
            String methodName = Obfuscate.getMethodName("ActionBar$ActionBarMenuOnItemClick", "onItemClick");
            Method resolved = ReflectHelper.findMethodExact(clazz, methodName, int.class);
            String hookId = "chat:ActionBarMenuOnItemClick#onItemClick:" + name;
            HMethod.hookMethod(clazz, methodName, int.class, new BaseMethodHook(hookId) {
                @Override
                protected void afterMethod(MethodHookParam param) {
                    handleMenuClick(param.thisObject, (int) param.args[0]);
                }
            });
            Logger.l("ChatHook: hooked onItemClick on " + name + " (declaring=" + resolved.getDeclaringClass().getName() + "#" + methodName + ")");
        } catch (Throwable t) {
            hookedClickClasses.remove(name);
            Logger.e(t);
        }
    }

    private static void handleMenuClick(Object listenerObj, int id) {
        try {
            if (id != 8353847 && id != 8353848
                    && id != PerChatPrivacyDialog.MENU_ID_CHAT_PRIVACY
                    && id != PerChatPrivacyDialog.MENU_ID_MARK_READ_NOW) {
                return;
            }

            final Object thisClass = findOuterChatActivity(listenerObj);
            if (thisClass == null) {
                Logger.w("ChatHook: could not resolve outer ChatActivity for onItemClick on " + listenerObj.getClass().getName());
                return;
            }
            ChatActivity chat = new ChatActivity(thisClass);

            if (id == 8353847) {
                chat.scrollToMessageId(1, 0, true, 0, true, 0);
            } else if (id == PerChatPrivacyDialog.MENU_ID_CHAT_PRIVACY) {
                openChatPrivacy(chat);
            } else if (id == PerChatPrivacyDialog.MENU_ID_MARK_READ_NOW) {
                markChatReadNow(chat);
            } else if (id == 8353848) {

                AlertDialog dialog = new AlertDialog(Utils.getCurrentActivity());
                dialog.setTitle(Translator.get(Keys.InputMessageId));

                EditText input = new EditText(Utils.getCurrentActivity());
                input.setInputType(InputType.TYPE_CLASS_NUMBER);
                if (Theme.isLight()) {
                    input.setTextColor(0xFF000000);
                    input.setHintTextColor(0xFF424242);
                } else {
                    input.setTextColor(0xFFFFFFFF);
                    input.setHintTextColor(0xFFBDBDBD);
                }
                input.setTextSize(18);
                input.setPadding(20, 20, 20, 20);

                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );
                params.setMargins(20, 20, 20, 20);
                input.setLayoutParams(params);

                LinearLayout layout = new LinearLayout(Utils.getCurrentActivity());
                layout.setOrientation(LinearLayout.VERTICAL);
                layout.addView(input);

                dialog.setView(layout);

                dialog.setPositiveButton(Translator.get(Keys.Done), AlertDialog.click(() -> {
                    String text = input.getText().toString().trim();
                    if (!text.isEmpty()) {
                        int msgId = Integer.parseInt(text);
                        chat.scrollToMessageId(msgId, 0, true, 0, true, 0);
                    }
                }));

                dialog.show();
            }
        } catch (Throwable t) {
            Logger.e(t);
        }
    }

    private static void markChatReadNow(ChatActivity chat) {
        try {
            long dialogId = chat.getDialogId();
            Context ctx = Utils.getCurrentActivity();
            if (dialogId == 0L) {
                Logger.w("ChatHook: could not resolve dialogId for Mark Read Now");
                return;
            }
            HideSeen.markDialogReadNow(
                    dialogId,
                    () -> {
                        if (ctx != null) {
                            android.widget.Toast.makeText(ctx, Translator.get(Keys.MarkedAsRead), android.widget.Toast.LENGTH_SHORT).show();
                        }
                    },
                    () -> {
                        if (ctx != null) {
                            android.widget.Toast.makeText(ctx, Translator.get(Keys.MarkReadFailed), android.widget.Toast.LENGTH_SHORT).show();
                        }
                    }
            );
        } catch (Throwable t) {
            Logger.e(t);
        }
    }

    private static void openChatPrivacy(ChatActivity chat) {
        try {
            long dialogId = chat.getDialogId();
            Logger.l("ChatHook: openChatPrivacy dialogIdResolved=" + (dialogId != 0L));
            if (dialogId == 0L) {
                Logger.w("ChatHook: could not resolve dialogId for Chat Privacy");
                return;
            }
            long accountId = PerChatPrivacyManager.getCurrentAccountIdSafe();
            PerChatPrivacyDialog.show(Utils.getCurrentActivity(), accountId, dialogId,
                    () -> PerChatPrivacyDialog.updateChatToolbarBadge(chat));
        } catch (Throwable t) {
            Logger.e(t);
        }
    }

    private static Object findOuterChatActivity(Object clickListener) {
        if (clickListener == null) return null;
        Class<?> chatCls = ClassLoad.getClass(ClassNames.CHAT_ACTIVITY, Utils.classLoader, false);
        try {
            Object outer = ReflectHelper.getObjectField(clickListener, Obfuscate.getFieldName("ChatActivity", "this$0"));
            if (outer != null && (chatCls == null || chatCls.isInstance(outer))) {
                return outer;
            }
        } catch (Throwable ignored) {}
        if (chatCls != null) {
            try {
                for (Field f : clickListener.getClass().getDeclaredFields()) {
                    if (chatCls.isAssignableFrom(f.getType())) {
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