package io.github.fzer0x.televipx.features.messages;

import android.graphics.Color;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.style.ForegroundColorSpan;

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
import io.github.fzer0x.televipx.virtuals.ActionBar.Theme;
import io.github.fzer0x.televipx.virtuals.messenger.MessageObject;
import io.github.fzer0x.televipx.virtuals.tgnet.TLRPC;
import io.github.fzer0x.televipx.virtuals.ui.Cells.ChatMessageCell;
import io.github.fzer0x.televipx.xposed.XposedRuntime;

public class MessageTimeModifier implements FeatureModule {

    public static final String OWNER = "MessageTimeModifier";
    public static final MessageTimeModifier INSTANCE = new MessageTimeModifier();
    public static volatile boolean loaded;

    public static boolean shouldBeActive() {
        return (ConfigManager.showMessageId != null && ConfigManager.showMessageId.isEnable())
                || (ConfigManager.showDeletedMessages != null && ConfigManager.showDeletedMessages.isEnable())
                || KeywordFilter.hasActiveRules();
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
        return loaded;
    }

    @Override
    public void enable() {
        init();
    }

    @Override
    public void disable() {
        if (loaded) {
            XposedRuntime.unhookByOwner(OWNER);
            loaded = false;
        }
    }

    public static void init() {

        if (loaded)
            return;

        loaded = true;

        try {
            HMethod.hookMethod(
                    ClassLoad.getClass(ClassNames.CHAT_MESSAGE_CELL),
                    Obfuscate.getMethodName("ChatMessageCell", "measureTime"),
                    ArgsResolver.merge("measureTime", new Class[]{ClassLoad.getClass(ClassNames.MESSAGE_OBJECT)},
                            new BaseMethodHook("messages:ChatMessageCell#measureTime") {
                                @Override
                                protected void afterMethod(MethodHookParam param) {

                                    try {
                                        apply(param.thisObject, param.args[0]);
                                    } catch (Throwable e) {
                                        Logger.e(e);
                                    }

                                }
                            }));
        } catch (Throwable e) {
            Logger.e(e);
        }

    }

    private static void apply(Object cellObject, Object messageObject)
    {
        boolean id =
                ConfigManager.showMessageId != null &&
                        ConfigManager.showMessageId.isEnable();

        boolean deleted =
                ConfigManager.showDeletedMessages != null &&
                        ConfigManager.showDeletedMessages.isEnable();

        boolean keywordActive = KeywordFilter.hasActiveRules();

        if (!id && !deleted && !keywordActive)
            return;

        try {
            MessageObject msg = new MessageObject(messageObject);

            TLRPC.Message message = msg.getMessageOwner();

            if (message.get_Message() == null)
                return;

            String prefix = null;
            int badgeColor = 0;

            if (id && message.getId() != 0) {
                prefix = "ID " + message.getId();
            }

            if (keywordActive) {
                long dialogId = 0L;
                try {
                    dialogId = msg.getDialogId();
                } catch (Throwable ignored) {}
                if (dialogId < 0L) {
                    String body = message.getMessage();
                    if (KeywordFilter.matches(body)) {
                        prefix = "[" + Translator.get(Keys.KeywordFilteredBadge) + "]";
                        badgeColor = Color.rgb(230, 145, 0);
                    }
                }
            }

            if (deleted && (message.getFlags() & ShowDeletedMessages.FLAG_DELETED) != 0) {
                int style = io.github.fzer0x.televipx.Configs.ConfigPreferences.getInt(Keys.DeletedMarkerStyle);
                switch (style) {
                    case 1:
                        prefix = "\uD83D\uDDD1";
                        break;
                    case 2:
                        prefix = "\uD83D\uDDD1 " + Translator.get(Keys.Deleted);
                        break;
                    case 0:
                    default:
                        prefix = Translator.get(Keys.Deleted);
                        break;
                }
                long dialogId = 0L;
                try {
                    dialogId = msg.getDialogId();
                } catch (Throwable ignored) {}
                long delTs = ShowDeletedMessages.getDeletedTimestamp(dialogId, message.getId());
                String delTime = ShowDeletedMessages.formatDeletedTime(delTs);
                if (delTime != null) {
                    prefix = prefix + " " + delTime;
                }
                badgeColor = Color.rgb(255, 0, 0);
            }

            if (prefix != null)
                prependTime(cellObject, prefix, badgeColor);

        } catch (Throwable e) {
            Logger.e(e);
        }

    }

    public static SpannableStringBuilder convertToStringBuilder(CharSequence charSequence) {
        if (charSequence != null)
            return charSequence instanceof SpannableStringBuilder ? (SpannableStringBuilder) charSequence : new SpannableStringBuilder(charSequence);
        else
            return null;
    }

    private static void prependTime(Object object, String value, int color) {
        ChatMessageCell cell = new ChatMessageCell(object);
        SpannableStringBuilder time = convertToStringBuilder(cell.getCurrentTimeString());

        if (time == null)
            return;

        SpannableStringBuilder spannableStringBuilder = new SpannableStringBuilder(value);

        if (color != 0)
            spannableStringBuilder.setSpan(new ForegroundColorSpan(color), 0, spannableStringBuilder.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        spannableStringBuilder.append(" ");

        time.insert(0, spannableStringBuilder);

        cell.setCurrentTimeString(time);
        TextPaint paint = Theme.getTextPaint();

        if (paint != null) {
            int ceil = (int) Math.ceil(paint.measureText(spannableStringBuilder, 0, spannableStringBuilder.length()));
            cell.setTimeTextWidth(ceil + cell.getTimeTextWidth());
            cell.setTimeWidth(ceil + cell.getTimeWidth());
        }

    }

}