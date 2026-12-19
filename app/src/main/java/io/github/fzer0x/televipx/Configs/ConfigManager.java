package io.github.fzer0x.televipx.Configs;

import io.github.fzer0x.televipx.Clients.ClientManager;
import io.github.fzer0x.televipx.Clients.Telegraph;
import io.github.fzer0x.televipx.features.ui.DisableChannelSwipeBack;
import io.github.fzer0x.televipx.features.ui.DisableNumberRounding;
import io.github.fzer0x.televipx.features.ui.DisableProfileSwipeBack;
import io.github.fzer0x.televipx.features.stories.DisableStories;
import io.github.fzer0x.televipx.features.connections.DownloadSpeed;
import io.github.fzer0x.televipx.features.media.EnableSavingStories;
import io.github.fzer0x.televipx.features.other.FixTLError;
import io.github.fzer0x.televipx.features.ghostMode.GhostMode;
import io.github.fzer0x.televipx.features.ghostMode.HidePhone;
import io.github.fzer0x.televipx.features.ui.HidePinnedMessages;
import io.github.fzer0x.televipx.features.ui.HideProxySponsor;
import io.github.fzer0x.televipx.features.other.HideUpdateApp;
import io.github.fzer0x.televipx.features.ui.HijriDate;
import io.github.fzer0x.televipx.features.media.PreventMedia;
import io.github.fzer0x.televipx.features.other.RemovesContentSaving;
import io.github.fzer0x.televipx.features.messages.SaveEditsHistory;
import io.github.fzer0x.televipx.features.media.SecretMediaSave;
import io.github.fzer0x.televipx.features.other.TelePremium;
import io.github.fzer0x.televipx.features.media.VoiceToMusicHook;
import io.github.fzer0x.televipx.features.messages.MessageTimeModifier;
import io.github.fzer0x.televipx.features.messages.ShowDeletedMessages;
import io.github.fzer0x.televipx.features.otherFeatures.AlwaysSaveMedia;
import io.github.fzer0x.televipx.features.otherFeatures.ConfirmActions;
import io.github.fzer0x.televipx.features.otherFeatures.CopyNameHook;
import io.github.fzer0x.televipx.features.otherFeatures.EditOnlineTextView;
import io.github.fzer0x.televipx.features.otherFeatures.FeatureInitializer;
import io.github.fzer0x.televipx.language.Keys;
import io.github.fzer0x.televipx.logging.Logger;

import java.util.ArrayList;
import java.util.List;


public class ConfigManager {
    

    private static final List<ConfigItem> items = new ArrayList<>();


    // GhostMode
    public static ConfigItem ghostModeSettings;
    public static ConfigItem hideSeenPrivateChat;
    public static ConfigItem hideSeenChannel;
    public static ConfigItem hideSeen;
    public static ConfigItem hideReadMessageContents;
    public static ConfigItem markReadAfterSend;
    public static ConfigItem hideTyping;
    public static ConfigItem hideStoryView;
    public static ConfigItem hidePhone;
    public static ConfigItem hideOnline;
    public static ConfigItem ghostSchedule;
    public static ConfigItem ghostExceptions;
    public static ConfigItem perChatProfiles;
    public static ConfigItem onlineInfo;

    public static ConfigItem shadows;

    // Stories
    public static ConfigItem stories;
    public static ConfigItem disableStories;

    // Messages
    public static ConfigItem messages;
    public static ConfigItem showDeletedMessages;
    public static ConfigItem deletedMarkerStyle;
    public static ConfigItem showMessageId;
    public static ConfigItem saveEditsHistory;
    public static ConfigItem editsHistoryRetention;
    public static ConfigItem clearEditsHistory;
    public static ConfigItem keywordFilter;

    // Connections
    public static ConfigItem connections;
    public static ConfigItem downloadSpeed;
    public static ConfigItem downloadSpeedMode;

    // Media
    public static ConfigItem media;
    public static ConfigItem secretMediaSave;
    public static ConfigItem preventMedia;
    public static ConfigItem enableSavingStories;
    public static ConfigItem enableVoiceMessageSaving;

    //UI
    public static ConfigItem ui;
    public static ConfigItem hidePinnedMessages;
    public static ConfigItem disableChannelSwipeBack;
    public static ConfigItem disableProfileSwipeBack;
    public static ConfigItem hideProxySponsor;
    public static ConfigItem showUserID;
    public static ConfigItem customCalendar;

    // Other Features
    public static ConfigItem otherFeatures;
    public static ConfigItem removesContentSaving;
    public static ConfigItem blockSponsoredMessages;
    public static ConfigItem telegramPremium;
    public static ConfigItem disableNumberRounding;
    public static ConfigItem hideUpdateApp;
    public static ConfigItem fixTLError;
    public static ConfigItem confirmCalls;
    public static ConfigItem configPresets;

    // Button
    public static ConfigItem btnModuleStatus;
    public static ConfigItem btnChannel;
    public static ConfigItem btnRestartApp;

    public static void loadAndRead(){
        ConfigPreferences.init();
        load();
    }

    public static void load() {
        items.clear();

        // GhostMode
        ghostModeSettings = new ConfigItem(ConfigItem.HEADER, Keys.GhostModeSettings);
        items.add(ghostModeSettings);

        List<ConfigItem> childrenHideSeen = new ArrayList<>();

        hideSeenPrivateChat = new ConfigItem(ConfigItem.SWITCH, Keys.HideSeenPrivateChat, ConfigPreferences.getBoolean(Keys.HideSeenPrivateChat), GhostMode::syncState);
        childrenHideSeen.add(hideSeenPrivateChat);

        hideSeenChannel = new ConfigItem(ConfigItem.SWITCH, Keys.HideSeenChannel, ConfigPreferences.getBoolean(Keys.HideSeenChannel), GhostMode::syncState);
        childrenHideSeen.add(hideSeenChannel);

        hideSeen = new ConfigItem(ConfigItem.EXPANDABLE_SWITCH, Keys.HideSeen, childrenHideSeen);
        items.add(hideSeen);

        hideReadMessageContents = new ConfigItem(ConfigItem.SWITCH, Keys.HideReadMessageContents, ConfigPreferences.getBoolean(Keys.HideReadMessageContents), GhostMode::syncState);
        items.add(hideReadMessageContents);

        markReadAfterSend = new ConfigItem(ConfigItem.SWITCH, Keys.MarkReadAfterSend, ConfigPreferences.getBoolean(Keys.MarkReadAfterSend), GhostMode::syncState);
        items.add(markReadAfterSend);

        hideTyping = new ConfigItem(ConfigItem.SWITCH, Keys.HideTyping, ConfigPreferences.getBoolean(Keys.HideTyping), GhostMode::syncState);
        items.add(hideTyping);

        hideStoryView = new ConfigItem(ConfigItem.SWITCH, Keys.HideStoryView, ConfigPreferences.getBoolean(Keys.HideStoryView), GhostMode::syncState);
        items.add(hideStoryView);

        hidePhone = new ConfigItem(ConfigItem.SWITCH, Keys.HidePhone, true, ConfigPreferences.getBoolean(Keys.HidePhone), HidePhone::syncState);
        items.add(hidePhone);

        hideOnline = new ConfigItem(ConfigItem.SWITCH, Keys.HideOnline, true, ConfigPreferences.getBoolean(Keys.HideOnline), () -> {
            GhostMode.syncState();
            EditOnlineTextView.syncState();
        });
        items.add(hideOnline);

        ghostSchedule = new ConfigItem(ConfigItem.TEXT, Keys.GhostSchedule);
        items.add(ghostSchedule);

        ghostExceptions = new ConfigItem(ConfigItem.TEXT, Keys.GhostExceptions);
        items.add(ghostExceptions);

        perChatProfiles = new ConfigItem(ConfigItem.TEXT, Keys.PerChatProfiles);
        items.add(perChatProfiles);

        onlineInfo = new ConfigItem(ConfigItem.INFO, Keys.OfflineVisibilityInfo);
        items.add(onlineInfo);

        shadows = new ConfigItem(ConfigItem.DIVIDER);
        items.add(shadows);

        // Stories
        stories = new ConfigItem(ConfigItem.HEADER, Keys.StoriesSettings);
        items.add(stories);

        disableStories = new ConfigItem(ConfigItem.SWITCH, Keys.DisableStories, true, ConfigPreferences.getBoolean(Keys.DisableStories), DisableStories::syncState);
        items.add(disableStories);

        items.add(shadows);

        // Messages
        messages = new ConfigItem(ConfigItem.HEADER, Keys.MessagesSettings);
        items.add(messages);

        showDeletedMessages = new ConfigItem(ConfigItem.SWITCH, Keys.ShowDeletedMessages, ConfigPreferences.getBoolean(Keys.ShowDeletedMessages), ShowDeletedMessages::syncState);
        items.add(showDeletedMessages);

        deletedMarkerStyle = new ConfigItem(ConfigItem.TEXT, Keys.DeletedMarkerStyle);
        items.add(deletedMarkerStyle);

        if (!ClientManager.is(ClientManager.Client.NagramX)) {
            showMessageId = new ConfigItem(ConfigItem.SWITCH, Keys.ShowMessageID, ConfigPreferences.getBoolean(Keys.ShowMessageID), MessageTimeModifier::syncState);
            items.add(showMessageId);
        }

        saveEditsHistory = new ConfigItem(ConfigItem.SWITCH, Keys.SaveEditsHistory, ConfigPreferences.getBoolean(Keys.SaveEditsHistory), SaveEditsHistory::syncState);
        items.add(saveEditsHistory);

        editsHistoryRetention = new ConfigItem(ConfigItem.TEXT, Keys.EditsHistoryRetention);
        items.add(editsHistoryRetention);

        clearEditsHistory = new ConfigItem(ConfigItem.TEXT, Keys.ClearEditsHistory);
        items.add(clearEditsHistory);

        keywordFilter = new ConfigItem(ConfigItem.TEXT, Keys.KeywordFilter);
        items.add(keywordFilter);

        items.add(shadows);

        // Connections
        connections = new ConfigItem(ConfigItem.HEADER, Keys.ConnectionsSettings);
        items.add(connections);

        downloadSpeed = new ConfigItem(ConfigItem.SWITCH, Keys.DownloadSpeed, ConfigPreferences.getBoolean(Keys.DownloadSpeed), DownloadSpeed::syncState);
        items.add(downloadSpeed);

        downloadSpeedMode = new ConfigItem(ConfigItem.TEXT, Keys.DownloadSpeedMode);
        items.add(downloadSpeedMode);

        items.add(shadows);

        // Media
        media = new ConfigItem(ConfigItem.HEADER, Keys.MediaSettings);
        items.add(media);

        if (!ClientManager.is(ClientManager.Client.Nekogram) && !ClientManager.is(ClientManager.Client.Cherrygram)) {
            secretMediaSave = new ConfigItem(ConfigItem.SWITCH, Keys.SecretMediaSave, ConfigPreferences.getBoolean(Keys.SecretMediaSave), SecretMediaSave::syncState);
            items.add(secretMediaSave);
        }

        preventMedia = new ConfigItem(ConfigItem.SWITCH, Keys.PreventMedia, ConfigPreferences.getBoolean(Keys.PreventMedia), PreventMedia::syncState);
        items.add(preventMedia);

        enableSavingStories = new ConfigItem(ConfigItem.SWITCH, Keys.EnableSavingStories, ConfigPreferences.getBoolean(Keys.EnableSavingStories), EnableSavingStories::syncState);
        items.add(enableSavingStories);

        enableVoiceMessageSaving = new ConfigItem(ConfigItem.SWITCH, Keys.EnableVoiceMessageSaving, ConfigPreferences.getBoolean(Keys.EnableVoiceMessageSaving), VoiceToMusicHook::syncState);
        items.add(enableVoiceMessageSaving);

        items.add(shadows);

        // UI
        ui = new ConfigItem(ConfigItem.HEADER, Keys.UiSettings);
        items.add(ui);

        hidePinnedMessages = new ConfigItem(ConfigItem.SWITCH, Keys.HidePinnedMessages, ConfigPreferences.getBoolean(Keys.HidePinnedMessages), HidePinnedMessages::syncState);
        items.add(hidePinnedMessages);

        disableChannelSwipeBack = new ConfigItem(ConfigItem.SWITCH, Keys.DisableChannelSwipeBack, ConfigPreferences.getBoolean(Keys.DisableChannelSwipeBack), DisableChannelSwipeBack::syncState);
        items.add(disableChannelSwipeBack);

        disableProfileSwipeBack = new ConfigItem(ConfigItem.SWITCH, Keys.DisableProfileSwipeBack, ConfigPreferences.getBoolean(Keys.DisableProfileSwipeBack), DisableProfileSwipeBack::syncState);
        items.add(disableProfileSwipeBack);

        hideProxySponsor = new ConfigItem(ConfigItem.SWITCH, Keys.HideProxySponsor, true, ConfigPreferences.getBoolean(Keys.HideProxySponsor), HideProxySponsor::syncState);
        items.add(hideProxySponsor);

        if (!ClientManager.is(ClientManager.Client.Telegraph) && !ClientManager.is(ClientManager.Client.Nekogram) && !ClientManager.is(ClientManager.Client.Cherrygram)) {
            showUserID = new ConfigItem(ConfigItem.SWITCH, Keys.ShowUserID, ConfigPreferences.getBoolean(Keys.ShowUserID), EditOnlineTextView::syncState);
            items.add(showUserID);
            customCalendar = new ConfigItem(ConfigItem.TEXT, Keys.Calendar, true, HijriDate::syncState);
            items.add(customCalendar);
        }

        items.add(shadows);

        // Other Features
        otherFeatures = new ConfigItem(ConfigItem.HEADER, Keys.OtherFeaturesSettings);
        items.add(otherFeatures);

        removesContentSaving = new ConfigItem(ConfigItem.SWITCH, Keys.RemovesContentSaving, ConfigPreferences.getBoolean(Keys.RemovesContentSaving), RemovesContentSaving::syncState);
        items.add(removesContentSaving);

        blockSponsoredMessages = new ConfigItem(ConfigItem.SWITCH, Keys.BlockSponsoredMessages, ConfigPreferences.getBoolean(Keys.BlockSponsoredMessages), GhostMode::syncState);
        items.add(blockSponsoredMessages);

        telegramPremium = new ConfigItem(ConfigItem.SWITCH, Keys.TelegramPremium, ConfigPreferences.getBoolean(Keys.TelegramPremium), TelePremium::syncState);
        items.add(telegramPremium);

        confirmCalls = new ConfigItem(ConfigItem.SWITCH, Keys.ConfirmCalls, ConfigPreferences.getBoolean(Keys.ConfirmCalls), ConfirmActions::syncState);
        items.add(confirmCalls);

        configPresets = new ConfigItem(ConfigItem.TEXT, Keys.ConfigPresets);
        items.add(configPresets);

        if (!ClientManager.is(ClientManager.Client.Telegraph)) {
            disableNumberRounding = new ConfigItem(ConfigItem.SWITCH, Keys.DisableNumberRounding, "5.3K -> 5300", ConfigPreferences.getBoolean(Keys.DisableNumberRounding), DisableNumberRounding::syncState);
            hideUpdateApp = new ConfigItem(ConfigItem.SWITCH, Keys.HideUpdateApp, true, ConfigPreferences.getBoolean(Keys.HideUpdateApp), HideUpdateApp::syncState);
            fixTLError = new ConfigItem(ConfigItem.SWITCH, Keys.FixTLError, ConfigPreferences.getBoolean(Keys.FixTLError), FixTLError::syncState);
            items.add(disableNumberRounding);
            items.add(hideUpdateApp);
            items.add(fixTLError);
        }

        items.add(shadows);

        btnModuleStatus = new ConfigItem(ConfigItem.TEXT, Keys.ModuleStatus);
        items.add(btnModuleStatus);

        btnChannel = new ConfigItem(ConfigItem.TEXT, Keys.DeveloperChannel);
        items.add(btnChannel);

        items.add(shadows);

        btnRestartApp = new ConfigItem(ConfigItem.TEXT, Keys.RestartApp);
        items.add(btnRestartApp);

        items.add(shadows);

        readFeature();

    }

    public static List<ConfigItem> getItems() {
        return items;
    }

    public static void readFeature() {
        try {
            for (ConfigItem item : items) {
                if (item == null) continue;
                if (item.getType() == ConfigItem.EXPANDABLE_SWITCH) {
                    List<ConfigItem> children = item.getChildren();
                    if (children != null) {
                        for (ConfigItem child : children) {
                            if (child != null && child.isEnable()) {
                                child.run();
                            }
                        }
                    }
                    continue;
                }
                if (item.getType() != ConfigItem.SWITCH && item.getCustomCalendar() == 0) continue;
                if (item.isEnable()) item.run();
            }

            if (!ClientManager.is(ClientManager.Client.Telegraph) && !ClientManager.is(ClientManager.Client.Nekogram) && !ClientManager.is(ClientManager.Client.Cherrygram)) {
                FeatureInitializer.init();
                CopyNameHook.init();
                EditOnlineTextView.syncState();
            }
            AlwaysSaveMedia.init();

            // Activate shared hooks if any Per-Chat Privacy Profile or Ghost Schedule forces them on
            if (io.github.fzer0x.televipx.features.privacy.PerChatPrivacyManager.hasAnyForcedGhost()
                    || io.github.fzer0x.televipx.features.ghostMode.GhostSchedule.isEnabled()) {
                GhostMode.syncState();
            }
            if (io.github.fzer0x.televipx.features.privacy.PerChatPrivacyManager.hasAnyForcedAntiDelete()) {
                ShowDeletedMessages.syncState();
            }
            if (io.github.fzer0x.televipx.features.privacy.PerChatPrivacyManager.hasAnyAutoSaveSecretMedia()) {
                io.github.fzer0x.televipx.virtuals.ui.SecretMediaViewer.syncState();
            }

            if (io.github.fzer0x.televipx.features.messages.KeywordFilter.hasActiveRules()) {
                MessageTimeModifier.syncState();
            }
            if (ClientManager.is(ClientManager.Client.Telegraph)) Telegraph.removeAd();

        } catch (Throwable e) {
            Logger.e(e);
        }
    }

    public static boolean isGhostMode(){
        return hideSeen.isEnable() ||
                (hideReadMessageContents != null && hideReadMessageContents.isEnable()) ||
                hideStoryView.isEnable() ||
                hideTyping.isEnable() ||
                hideOnline.isEnable() ||
                markReadAfterSend.isEnable();
    }

}
