package io.github.fzer0x.televipx.features.messages;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.method.ScrollingMovementMethod;
import android.text.style.StyleSpan;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import io.github.fzer0x.televipx.Class.ClassLoad;
import io.github.fzer0x.televipx.Class.ClassNames;
import io.github.fzer0x.televipx.Clients.ClientManager;
import io.github.fzer0x.televipx.Configs.ConfigManager;
import io.github.fzer0x.televipx.Database.MessageDatabase;
import io.github.fzer0x.televipx.application.AndroidUtilities;
import io.github.fzer0x.televipx.base.BaseMethodHook;
import io.github.fzer0x.televipx.base.MethodHookParam;
import io.github.fzer0x.televipx.calendar.ConverterCalendar;
import io.github.fzer0x.televipx.features.FeatureModule;
import io.github.fzer0x.televipx.hooks.HMethod;
import io.github.fzer0x.televipx.language.Keys;
import io.github.fzer0x.televipx.language.Translator;
import io.github.fzer0x.televipx.logging.Logger;
import io.github.fzer0x.televipx.messages.MessageStorage;
import io.github.fzer0x.televipx.obfuscate.ArgsResolver;
import io.github.fzer0x.televipx.obfuscate.Obfuscate;
import io.github.fzer0x.televipx.ui.ThemeColors;
import io.github.fzer0x.televipx.utils.TextDiffUtils;
import io.github.fzer0x.televipx.utils.Utils;
import io.github.fzer0x.televipx.virtuals.ActionBar.AlertDialog;
import io.github.fzer0x.televipx.virtuals.SQLite.SQLiteCursor;
import io.github.fzer0x.televipx.virtuals.SQLite.SQLiteDatabase;
import io.github.fzer0x.televipx.virtuals.SettingsIconResolver;
import io.github.fzer0x.televipx.virtuals.messenger.BaseController;
import io.github.fzer0x.televipx.virtuals.messenger.MessageObject;
import io.github.fzer0x.televipx.virtuals.messenger.MessagesStorage;
import io.github.fzer0x.televipx.virtuals.messenger.UserConfig;
import io.github.fzer0x.televipx.virtuals.tgnet.NativeByteBuffer;
import io.github.fzer0x.televipx.virtuals.tgnet.TLRPC;
import io.github.fzer0x.televipx.virtuals.ui.ChatActivity;
import io.github.fzer0x.televipx.xposed.XposedRuntime;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SaveEditsHistory implements FeatureModule {

    public static final String OWNER = "SaveEditsHistory";
    public static final SaveEditsHistory INSTANCE = new SaveEditsHistory();

    private static volatile MessageDatabase messageDatabase;

    public static volatile boolean isEnable = false;

    public static void pruneEditHistory() {
        MessageDatabase db = messageDatabase;
        if (db != null) {
            db.pruneNow();
        }
    }

    public static void clearEditHistory(Runnable onComplete) {
        MessageDatabase db = messageDatabase;
        if (db != null) {
            db.clearHistory(onComplete);
            return;
        }
        MessageStorage.getStorage().post(() -> {
            try {
                String basePath = MessageDatabase.getDataBasePath();
                String[] suffixes = new String[]{"", "-wal", "-shm", "-journal"};
                for (String s : suffixes) {
                    java.io.File f = new java.io.File(basePath + s);
                    if (f.exists()) {
                        //noinspection ResultOfMethodCallIgnored
                        f.delete();
                    }
                }
            } catch (Throwable t) {
                Logger.e(t);
            } finally {
                if (onComplete != null) {
                    onComplete.run();
                }
            }
        });
    }

    public static void syncState() {
        INSTANCE.syncState(ConfigManager.saveEditsHistory != null && ConfigManager.saveEditsHistory.isEnable());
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
                if (messageDatabase == null) {
                    messageDatabase = new MessageDatabase(io.github.fzer0x.televipx.application.ApplicationLoaderHook.getApplicationContext());
                }

                if (ClassLoad.getClass(ClassNames.CHAT_ACTIVITY) != null) {

                    HMethod.hookMethod(
                            ClassLoad.getClass(ClassNames.CHAT_ACTIVITY), Obfuscate.getMethodName("ChatActivity", "fillMessageMenu"), ArgsResolver.merge("fillMessageMenu", new Class[]{ClassLoad.getClass(ClassNames.MESSAGE_OBJECT), ArrayList.class, ArrayList.class, ArrayList.class}, new BaseMethodHook("edits:ChatActivity#fillMessageMenu") {
                                @Override
                                protected void afterMethod(MethodHookParam param) {
                                    if (ConfigManager.saveEditsHistory.isEnable()) {
                                        ChatActivity chatActivity = new ChatActivity(param.thisObject);

                                        if (chatActivity.getSelectedObject() != null) {
                                            MessageObject messageObject = chatActivity.getSelectedObject();

                                            if (messageObject.getMessageOwner() != null) {

                                                TLRPC.Message message = messageObject.getMessageOwner();
                                                if (message != null && message.getFrom_id() != null && message.getId() > 0) {

                                                    long user_id = message.getFrom_id().getUser_id();
                                                    long chat_id = message.getFrom_id().getChat_id();
                                                    long channel_id = message.getFrom_id().getChannel_id();
                                                    long dialogId = 0;

                                                    if (user_id != 0) {
                                                        dialogId = user_id;
                                                    } else if (chat_id != 0) {
                                                        dialogId = chat_id;
                                                    } else if (channel_id != 0) {
                                                        dialogId = channel_id;
                                                    }

                                                    long accountId = getCurrentAccountIdSafe();
                                                    if (dialogId != 0 && messageDatabase.hasEditHistoryFast(accountId, dialogId, message.getId())) {

                                                        ArrayList<Integer> icons;
                                                        ArrayList<CharSequence> items;
                                                        ArrayList<Integer> options;

                                                        if (ClientManager.is(ClientManager.Client.Telegraph)) {
                                                            icons = (ArrayList<Integer>) param.args[2];
                                                            items = (ArrayList<CharSequence>) param.args[3];
                                                            options = (ArrayList<Integer>) param.args[4];
                                                        } else {
                                                            icons = (ArrayList<Integer>) param.args[1];
                                                            items = (ArrayList<CharSequence>) param.args[2];
                                                            options = (ArrayList<Integer>) param.args[3];
                                                        }

                                                        items.add(Translator.get(Keys.EditsHistory));
                                                        options.add(8353847);
                                                        if (!ClientManager.is(ClientManager.Client.Nagram))
                                                            icons.add(SettingsIconResolver.getIconSettings());
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }));

                    HMethod.hookMethod(
                            ClassLoad.getClass(ClassNames.CHAT_ACTIVITY), Obfuscate.getMethodName("ChatActivity", "processSelectedOption"), ArgsResolver.merge("processSelectedOption", new Class[]{int.class}, new BaseMethodHook("edits:ChatActivity#processSelectedOption") {
                                @Override
                                protected void beforeMethod(MethodHookParam param) {
                                    if (ConfigManager.saveEditsHistory.isEnable()) {
                                        int option = (int) param.args[0];
                                        ChatActivity chatActivity = new ChatActivity(param.thisObject);

                                        if (option == 8353847) {

                                            if (chatActivity.getSelectedObject() != null) {
                                                MessageObject messageObject = chatActivity.getSelectedObject();

                                                if (messageObject.getMessageOwner() != null) {

                                                    TLRPC.Message message = messageObject.getMessageOwner();
                                                    if (message.get_Message() != null && message.getFrom_id() != null && message.getId() > 0 && message.getMessage() != null) {
                                                        final long accountId = getCurrentAccountIdSafe();
                                                        final long dialogId = getDialogId(message.getFrom_id());
                                                        final int msgId = message.getId();
                                                        final String currentText = message.getMessage();
                                                        if (dialogId != 0 && messageDatabase.hasEditHistoryFast(accountId, dialogId, msgId)) {
                                                            param.setResult(null);
                                                            MessageStorage.getStorage().post(() -> {
                                                                try {
                                                                    List<MessageDatabase.EditEntry> history = messageDatabase.getEditHistory(accountId, dialogId, msgId);
                                                                    if (history.isEmpty()) return;

                                                                    SpannableStringBuilder styled = new SpannableStringBuilder();
                                                                    StringBuilder plainCopy = new StringBuilder();
                                                                    String previousText = null;

                                                                    for (MessageDatabase.EditEntry entry : history) {
                                                                        String date = entry.date != 0 ? ConverterCalendar.formatDate(entry.date) : "";
                                                                        String header = Translator.get(Keys.Message) + " " + entry.count
                                                                                + (date.isEmpty() ? "" : " · " + date) + "\n";
                                                                        int hStart = styled.length();
                                                                        styled.append(header);
                                                                        styled.setSpan(new StyleSpan(Typeface.BOLD), hStart, styled.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

                                                                        if (previousText == null) {
                                                                            styled.append(entry.message);
                                                                        } else {
                                                                            styled.append(TextDiffUtils.buildDiffSpannable(previousText, entry.message));
                                                                        }
                                                                        styled.append("\n\n");

                                                                        plainCopy.append(header).append(entry.message).append("\n\n");
                                                                        previousText = entry.message;
                                                                    }

                                                                    if (previousText != null && !currentText.equals(previousText)) {
                                                                        String curHeader = "Current\n";
                                                                        int hStart = styled.length();
                                                                        styled.append(curHeader);
                                                                        styled.setSpan(new StyleSpan(Typeface.BOLD), hStart, styled.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                                                                        styled.append(TextDiffUtils.buildDiffSpannable(previousText, currentText));
                                                                        plainCopy.append(curHeader).append(currentText);
                                                                    }

                                                                    final String copyText = plainCopy.toString().trim();
                                                                    AndroidUtilities.runOnUIThread(() -> {
                                                                        try {
                                                                            Context act = Utils.getCurrentActivity();
                                                                            if (act == null) return;

                                                                            AlertDialog alertDialog = new AlertDialog(act);
                                                                            alertDialog.setTitle(Translator.get(Keys.EditsHistory));

                                                                            TextView textView = new TextView(act);
                                                                            textView.setText(styled);
                                                                            textView.setPadding(32, 32, 32, 32);
                                                                            textView.setTextSize(15);
                                                                            textView.setTextColor(ThemeColors.getTextColor());
                                                                            textView.setMovementMethod(new ScrollingMovementMethod());
                                                                            textView.setTextIsSelectable(true);

                                                                            ScrollView scrollView = new ScrollView(act);
                                                                            scrollView.addView(textView);
                                                                            alertDialog.setView(scrollView);
                                                                            alertDialog.setPositiveButton(Translator.get(Keys.Done), null);
                                                                            alertDialog.setNeutralButton("Copy", AlertDialog.click(() -> {
                                                                                Context copyCtx = Utils.getCurrentActivity();
                                                                                if (copyCtx != null) {
                                                                                    ClipboardManager cm = (ClipboardManager) copyCtx.getSystemService(Context.CLIPBOARD_SERVICE);
                                                                                    if (cm != null) {
                                                                                        cm.setPrimaryClip(ClipData.newPlainText("TeleVip Edit History", copyText));
                                                                                        Toast.makeText(copyCtx, "Copied", Toast.LENGTH_SHORT).show();
                                                                                    }
                                                                                }
                                                                            }));
                                                                            alertDialog.show();
                                                                        } catch (Throwable uiErr) {
                                                                            Logger.e(uiErr);
                                                                        }
                                                                    });
                                                                } catch (Throwable bgErr) {
                                                                    Logger.e(bgErr);
                                                                }
                                                            });
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }));
                }

                if (ClassLoad.getClass(ClassNames.MESSAGES_STORAGE) != null) {
                    boolean officialObf = io.github.fzer0x.televipx.obfuscate.ObfuscationManager.isOfficialObfuscated();
                    BaseMethodHook putMessagesHook = new BaseMethodHook("edits:MessagesStorage#putMessages") {
                        @Override
                        protected void beforeMethod(MethodHookParam param) {
                            if (ConfigManager.saveEditsHistory.isEnable()) {
                                int load_type;
                                Object messagesObject;
                                if (ClientManager.is(ClientManager.Client.Nagram) || officialObf) {
                                    load_type = (int) param.args[0];
                                    messagesObject = param.args[5];
                                } else {
                                    load_type = (int) param.args[2];
                                    messagesObject = param.args[0];
                                }

                                if (load_type == -2) {
                                    Object messagesStorageObject = param.thisObject;

                                    if (messagesObject != null) {
                                        MessagesStorage messagesStorage = new MessagesStorage(messagesStorageObject);

                                        TLRPC.messages_Messages messages = new TLRPC.messages_Messages(messagesObject);

                                        int count = messages.getMessages().size();

                                        BaseController baseController = new BaseController(messagesStorageObject);
                                        UserConfig userConfig = baseController.getUserConfig();
                                        SQLiteDatabase sqLiteDatabase = messagesStorage.getDatabase();
                                        for (int a = 0; a < count; a++) {

                                            TLRPC.Message message = new TLRPC.Message(messages.getMessages().get(a));

                                            int id = message.getId();
                                            SQLiteCursor cursor = null;
                                            try {
                                                cursor = sqLiteDatabase.queryFinalized(String.format(Locale.US, "SELECT data FROM messages_v2 WHERE mid = %d AND uid = %d", id, MessageObject.getDialogId(message)), new Object[]{});

                                                if (cursor != null && cursor.next()) {
                                                    NativeByteBuffer data = cursor.byteBufferValue(0);

                                                    if (data != null && data.nativeByteBuffer != null) {
                                                        try {
                                                            TLRPC.Message oldMessage = TLRPC.Message.TLdeserialize(data, data.readInt32(false), false);

                                                            if (oldMessage != null) {
                                                                oldMessage.readAttachPath(data, userConfig.getClientUserId());
                                                                if (oldMessage.getMessage() != null && message.getMessage() != null) {
                                                                    if (oldMessage.getFrom_id() != null && (!oldMessage.getMessage().equals(message.getMessage()))) {
                                                                        if (getDialogId(message.getFrom_id()) != 0) {
                                                                            messageDatabase.addMessage(userConfig.getClientUserId(), getDialogId(message.getFrom_id()), oldMessage.getId(), oldMessage.getMessage());
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        } finally {
                                                            data.reuse();
                                                        }
                                                    }
                                                }
                                            } finally {
                                                if (cursor != null) {
                                                    try {
                                                        cursor.dispose();
                                                    } catch (Throwable ignored) {}
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    };
                    if (officialObf) {
                        HMethod.hookMethod(
                                ClassLoad.getClass(ClassNames.MESSAGES_STORAGE),
                                Obfuscate.getMethodName("MessagesStorage", "putMessages"),
                                int.class, int.class, int.class, long.class, long.class, ClassLoad.getClass(ClassNames.TL_MESSAGES_MESSAGES), boolean.class,
                                putMessagesHook);
                    } else {
                        HMethod.hookMethod(
                                ClassLoad.getClass(ClassNames.MESSAGES_STORAGE), Obfuscate.getMethodName("MessagesStorage", "putMessages"), ArgsResolver.merge("putMessages", new Class[]{ClassLoad.getClass(ClassNames.TL_MESSAGES_MESSAGES), long.class, int.class, int.class, boolean.class, int.class, long.class}, putMessagesHook));
                    }
                }
            }
        } catch (Throwable t) {
            Logger.e(t);
        }
    }

    private static long getCurrentAccountIdSafe() {
        try {
            UserConfig uc = UserConfig.getUserConfig();
            if (uc != null && uc.get_UserConfig() != null) {
                return uc.getClientUserId();
            }
        } catch (Throwable ignored) {}
        return 0L;
    }

    private static long getDialogId(TLRPC.Peer peer) {
        long user_id = peer.getUser_id();
        long chat_id = peer.getChat_id();
        long channel_id = peer.getChannel_id();
        long dialogId = 0;

        if (user_id != 0) {
            dialogId = user_id;
        } else if (chat_id != 0) {
            dialogId = chat_id;
        } else if (channel_id != 0) {
            dialogId = channel_id;
        }
        return dialogId;
    }

}
