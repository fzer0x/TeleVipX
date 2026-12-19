package io.github.fzer0x.televipx.Configs;

import java.util.LinkedHashMap;
import java.util.Map;

import io.github.fzer0x.televipx.language.Keys;

/**
 * 1-Tap Configuration Presets for TeleVip X with live FeatureModule synchronization.
 */
public final class ConfigPresets {

    public enum Preset {
        STEALTH_MAX,
        BALANCED,
        MINIMAL
    }

    private ConfigPresets() {}

    public static Map<String, Boolean> getPresetValues(Preset preset) {
        Map<String, Boolean> map = new LinkedHashMap<>();
        switch (preset) {
            case STEALTH_MAX:
                map.put(Keys.HideSeenPrivateChat, true);
                map.put(Keys.HideSeenChannel, true);
                map.put(Keys.HideReadMessageContents, true);
                map.put(Keys.MarkReadAfterSend, false);
                map.put(Keys.HideTyping, true);
                map.put(Keys.HideStoryView, true);
                map.put(Keys.HideOnline, true);
                map.put(Keys.ShowDeletedMessages, true);
                map.put(Keys.SaveEditsHistory, true);
                map.put(Keys.SecretMediaSave, true);
                map.put(Keys.PreventMedia, true);
                map.put(Keys.EnableSavingStories, true);
                map.put(Keys.RemovesContentSaving, true);
                map.put(Keys.BlockSponsoredMessages, true);
                break;

            case BALANCED:
                map.put(Keys.HideSeenPrivateChat, true);
                map.put(Keys.HideSeenChannel, false);
                map.put(Keys.HideReadMessageContents, true);
                map.put(Keys.MarkReadAfterSend, true);
                map.put(Keys.HideTyping, true);
                map.put(Keys.HideStoryView, true);
                map.put(Keys.HideOnline, false);
                map.put(Keys.ShowDeletedMessages, true);
                map.put(Keys.SaveEditsHistory, true);
                map.put(Keys.SecretMediaSave, true);
                map.put(Keys.PreventMedia, false);
                map.put(Keys.EnableSavingStories, true);
                map.put(Keys.RemovesContentSaving, true);
                map.put(Keys.BlockSponsoredMessages, true);
                break;

            case MINIMAL:
            default:
                map.put(Keys.HideSeenPrivateChat, false);
                map.put(Keys.HideSeenChannel, false);
                map.put(Keys.HideReadMessageContents, false);
                map.put(Keys.MarkReadAfterSend, false);
                map.put(Keys.HideTyping, false);
                map.put(Keys.HideStoryView, false);
                map.put(Keys.HideOnline, false);
                map.put(Keys.ShowDeletedMessages, true);
                map.put(Keys.SaveEditsHistory, true);
                map.put(Keys.SecretMediaSave, false);
                map.put(Keys.PreventMedia, false);
                map.put(Keys.EnableSavingStories, false);
                map.put(Keys.RemovesContentSaving, false);
                map.put(Keys.BlockSponsoredMessages, true);
                break;
        }
        return map;
    }

    public static void apply(Preset preset) {
        Map<String, Boolean> values = getPresetValues(preset);
        applyItem(ConfigManager.hideSeenPrivateChat, values.get(Keys.HideSeenPrivateChat));
        applyItem(ConfigManager.hideSeenChannel, values.get(Keys.HideSeenChannel));
        applyItem(ConfigManager.hideReadMessageContents, values.get(Keys.HideReadMessageContents));
        applyItem(ConfigManager.markReadAfterSend, values.get(Keys.MarkReadAfterSend));
        applyItem(ConfigManager.hideTyping, values.get(Keys.HideTyping));
        applyItem(ConfigManager.hideStoryView, values.get(Keys.HideStoryView));
        applyItem(ConfigManager.hideOnline, values.get(Keys.HideOnline));
        applyItem(ConfigManager.showDeletedMessages, values.get(Keys.ShowDeletedMessages));
        applyItem(ConfigManager.saveEditsHistory, values.get(Keys.SaveEditsHistory));
        applyItem(ConfigManager.secretMediaSave, values.get(Keys.SecretMediaSave));
        applyItem(ConfigManager.preventMedia, values.get(Keys.PreventMedia));
        applyItem(ConfigManager.enableSavingStories, values.get(Keys.EnableSavingStories));
        applyItem(ConfigManager.removesContentSaving, values.get(Keys.RemovesContentSaving));
        applyItem(ConfigManager.blockSponsoredMessages, values.get(Keys.BlockSponsoredMessages));
    }

    private static void applyItem(ConfigItem item, Boolean enabled) {
        if (item == null || enabled == null) return;
        item.setEnable(enabled);
        item.run();
    }
}
