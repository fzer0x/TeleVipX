package io.github.fzer0x.televipx.features.otherFeatures;

import android.content.Context;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;

import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Clients.ClientManager;
import io.github.fzer0x.televipx.base.BaseMethodHook;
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

    private static volatile boolean initialized = false;

    public static void init(String className) {
        if (initialized || ClientManager.is(ClientManager.Client.Nagram) || ClientManager.is(ClientManager.Client.TelegramPlus)) return;

        Class<?> clazz = ClassLoad.getClass(className);
        if (clazz == null) FeatureStateManager.reset();
        try {
            initialized = true;
            HMethod.hookMethod(ClassLoad.getClass(ClassNames.CHAT_ACTIVITY), Obfuscate.getMethodName("ChatActivity", "createView"), ArgsResolver.merge("createView", new Class[]{Context.class}, new BaseMethodHook("chat:ChatActivity#createView") {
                @Override
                protected void afterMethod(MethodHookParam param) {
                    try {
                        ChatActivity chatActivity = new ChatActivity(param.thisObject);

                        ActionBarMenuItem headerItem = chatActivity.getHeaderItem();
                        if (headerItem.getActionBarMenuItem() != null) {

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
                            headerItem.lazilyAddSubItem(PerChatPrivacyDialog.MENU_ID_CHAT_PRIVACY, privacyIcon, "Chat Privacy");

                        }
                        PerChatPrivacyDialog.updateChatToolbarBadge(chatActivity);
                    } catch (Throwable t){
                        Logger.e(t);
                    }

                }
            }));

            HMethod.hookMethod(clazz, Obfuscate.getMethodName("ActionBar$ActionBarMenuOnItemClick", "onItemClick"), int.class, new BaseMethodHook("chat:ActionBarMenuOnItemClick#onItemClick") {
                @Override
                protected void afterMethod(MethodHookParam param) {
                    try {
                        int id = (int) param.args[0];

                        final Object thisClass = ReflectHelper.getObjectField(param.thisObject, Obfuscate.getFieldName("ChatActivity", "this$0"));
                        ChatActivity chat = new ChatActivity(thisClass);

                        if (id == 8353847) {
                            chat.scrollToMessageId(1, 0, true, 0, true, 0);
                        } else if (id == PerChatPrivacyDialog.MENU_ID_CHAT_PRIVACY) {
                            long dialogId = chat.getDialogId();
                            long accountId = PerChatPrivacyManager.getCurrentAccountIdSafe();
                            PerChatPrivacyDialog.show(Utils.getCurrentActivity(), accountId, dialogId,
                                    () -> PerChatPrivacyDialog.updateChatToolbarBadge(chat));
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
            });
        } catch (Throwable t){
            FeatureStateManager.reset();
        }
    }
}