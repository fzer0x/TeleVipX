package io.github.fzer0x.televipx.logging;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;

import io.github.fzer0x.televipx.Configs.ConfigManager;
import io.github.fzer0x.televipx.Configs.ConfigPreferences;
import io.github.fzer0x.televipx.features.connections.DownloadSpeed;
import io.github.fzer0x.televipx.features.ghostMode.GhostMode;
import io.github.fzer0x.televipx.features.ghostMode.GhostModeExceptions;
import io.github.fzer0x.televipx.features.ghostMode.GhostSchedule;
import io.github.fzer0x.televipx.features.ghostMode.HidePhone;
import io.github.fzer0x.televipx.features.media.EnableSavingStories;
import io.github.fzer0x.televipx.features.media.PreventMedia;
import io.github.fzer0x.televipx.features.media.SecretMediaSave;
import io.github.fzer0x.televipx.features.media.VoiceToMusicHook;
import io.github.fzer0x.televipx.features.messages.KeywordFilter;
import io.github.fzer0x.televipx.features.messages.MessageTimeModifier;
import io.github.fzer0x.televipx.features.messages.SaveEditsHistory;
import io.github.fzer0x.televipx.features.messages.ShowDeletedMessages;
import io.github.fzer0x.televipx.features.other.FixTLError;
import io.github.fzer0x.televipx.features.other.HideUpdateApp;
import io.github.fzer0x.televipx.features.other.RemovesContentSaving;
import io.github.fzer0x.televipx.features.other.TelePremium;
import io.github.fzer0x.televipx.features.otherFeatures.ConfirmActions;
import io.github.fzer0x.televipx.features.stories.DisableStories;
import io.github.fzer0x.televipx.features.ui.DisableChannelSwipeBack;
import io.github.fzer0x.televipx.features.ui.DisableNumberRounding;
import io.github.fzer0x.televipx.features.ui.DisableProfileSwipeBack;
import io.github.fzer0x.televipx.features.ui.HidePinnedMessages;
import io.github.fzer0x.televipx.features.ui.HideProxySponsor;
import io.github.fzer0x.televipx.obfuscate.ObfuscationManager;
import io.github.fzer0x.televipx.utils.Utils;
import io.github.fzer0x.televipx.xposed.XposedRuntime;

import java.util.List;

public class DiagnosticsBuilder {

    public static String buildReport(Context context) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== TeleVip X Diagnostics ===\n");
        sb.append("Fork of: https://github.com/mustafa1dev/TeleVip-LSPosed (@mustafa1dev)\n");
        sb.append("Package: ").append(Utils.pkgName).append("\n");

        try {
            if (context != null) {
                PackageManager pm = context.getPackageManager();
                PackageInfo info = pm.getPackageInfo(context.getPackageName(), 0);
                long vCode = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                        ? info.getLongVersionCode()
                        : info.versionCode;
                sb.append("Target Version: ").append(info.versionName).append(" (").append(vCode).append(")\n");
            }
        } catch (Throwable ignored) {}

        sb.append("Android: ").append(Build.VERSION.RELEASE)
                .append(" (SDK ").append(Build.VERSION.SDK_INT).append(")\n");
        sb.append("Obfuscation Mode: ")
                .append(ObfuscationManager.isOfficialObfuscated() ? "R8 + DexKit" : (ObfuscationManager.current() != null ? "Client JSON" : "Unobfuscated"))
                .append("\n");
        sb.append("Ghost Exceptions: ").append(GhostModeExceptions.getCount())
                .append(" chats (")
                .append(GhostModeExceptions.isWhitelistMode() ? "WHITELIST" : "BLACKLIST")
                .append(")\n");
        sb.append("Per-Chat Privacy Profiles: ")
                .append(io.github.fzer0x.televipx.features.privacy.PerChatPrivacyManager.getCustomProfileCount())
                .append(" chats\n");
        sb.append("Ghost Schedule: ")
                .append(GhostSchedule.isEnabled()
                        ? (GhostSchedule.isScheduleActiveNow() ? "ACTIVE (" : "ARMED (") + GhostSchedule.formatCurrentRange() + ")"
                        : "OFF")
                .append("\n");
        sb.append("Keyword Filter Rules: ").append(KeywordFilter.getRuleCount()).append("\n\n");

        sb.append("=== LibXposed API 102 ===\n");
        sb.append("Framework: ").append(XposedRuntime.getFrameworkName())
                .append(" ").append(XposedRuntime.getFrameworkVersion())
                .append(" (").append(XposedRuntime.getFrameworkVersionCode()).append(")\n");
        sb.append("API Version: ").append(XposedRuntime.getApiVersion()).append("\n");
        sb.append("Capabilities: ")
                .append(XposedRuntime.hasRemoteCapability() ? "REMOTE " : "")
                .append(XposedRuntime.hasSystemCapability() ? "SYSTEM " : "")
                .append(XposedRuntime.hasApiProtection() ? "API_PROTECTION" : "")
                .append("\n");
        sb.append("Hot Reload Gen: #").append(XposedRuntime.getGeneration()).append("\n");
        sb.append("Active Hooks: ").append(XposedRuntime.getActiveHookCount())
                .append(" (Failed: ").append(XposedRuntime.getFailedHookCount()).append(")\n");
        sb.append("Remote Prefs: ")
                .append(ConfigPreferences.isRemotePreferencesAvailable()
                        ? (ConfigPreferences.isRemoteSyncEnabled() ? "AVAILABLE (SYNC ON)" : "AVAILABLE (LOCAL)")
                        : "UNAVAILABLE")
                .append("\n\n");

        sb.append("=== Hook Status ===\n");
        appendStatus(sb, "Ghost Mode / Sponsored Block", GhostMode.isEnable, "GhostMode");
        appendStatus(sb, "Hide Phone", HidePhone.isEnable, "HidePhone");
        appendStatus(sb, "Disable Stories", DisableStories.isEnable, "DisableStories");
        appendStatus(sb, "Show Deleted Messages", ShowDeletedMessages.isEnable, "ShowDeletedMessages");
        appendStatus(sb, "Message Time / ID Modifier", MessageTimeModifier.loaded, "MessageTimeModifier");
        appendStatus(sb, "Save Edits History", SaveEditsHistory.isEnable, "SaveEditsHistory");
        appendStatus(sb, "Download Speed Boost", DownloadSpeed.isEnable, "DownloadSpeed");
        appendStatus(sb, "Secret Media Save", SecretMediaSave.isEnable, "SecretMediaSave");
        appendStatus(sb, "Prevent Media Delete", PreventMedia.isEnable, "PreventMedia");
        appendStatus(sb, "Enable Saving Stories", EnableSavingStories.isEnable, "EnableSavingStories");
        appendStatus(sb, "Voice to Music", VoiceToMusicHook.isEnable, "VoiceToMusicHook");
        appendStatus(sb, "Hide Pinned Messages", HidePinnedMessages.isEnable, "HidePinnedMessages");
        appendStatus(sb, "Disable Channel Swipe", DisableChannelSwipeBack.isEnable, "DisableChannelSwipeBack");
        appendStatus(sb, "Disable Profile Swipe", DisableProfileSwipeBack.isEnable, "DisableProfileSwipeBack");
        appendStatus(sb, "Hide Proxy Sponsor", HideProxySponsor.isEnable, "HideProxySponsor");
        appendStatus(sb, "Content-Saving + FLAG_SECURE", RemovesContentSaving.isEnable, "RemovesContentSaving");
        appendStatus(sb, "Local Premium", TelePremium.isEnable, "TelePremium");
        appendStatus(sb, "Disable Number Rounding", DisableNumberRounding.isEnable, "DisableNumberRounding");
        appendStatus(sb, "Hide Update App", HideUpdateApp.isEnable, "HideUpdateApp");
        appendStatus(sb, "Fix TL Error", FixTLError.isEnable, "FixTLError");
        appendStatus(sb, "Confirm Calls", ConfirmActions.isEnable, "ConfirmActions");

        if (ConfigManager.blockSponsoredMessages != null) {
            sb.append("Sponsored Blocker Enabled: ")
                    .append(ConfigManager.blockSponsoredMessages.isEnable() ? "ON" : "OFF")
                    .append("\n");
        }

        sb.append("\n=== Recent Logs ===\n");
        List<String> logs = Logger.getRecentLogs();
        if (logs.isEmpty()) {
            sb.append("(no logs recorded)\n");
        } else {
            for (String line : logs) {
                sb.append(line).append("\n");
            }
        }
        return sb.toString();
    }

    /**
     * Generates a ready-to-paste, PII-sanitized Markdown bug report for GitHub Issues.
     */
    public static String buildGitHubIssueMarkdown(Context context) {
        String report = buildReport(context);
        return "### TeleVip X Bug Report\n\n"
                + "**Describe the issue:**\n"
                + "<!-- Please describe what happened and how to reproduce it -->\n\n"
                + "<details>\n"
                + "<summary>Diagnostics &amp; Hook Health (PII-Sanitized)</summary>\n\n"
                + "```text\n"
                + report
                + "```\n"
                + "</details>\n";
    }

    public static String formatHealthBadge(int succeeded, int failed, boolean initialized) {
        if (succeeded == 0 && failed == 0) {
            return initialized ? "🟢 [ACTIVE]" : "⚪ [IDLE]";
        }
        int total = succeeded + failed;
        if (succeeded > 0 && failed == 0) {
            return "🟢 [ACTIVE | " + succeeded + "/" + total + " hooks]";
        }
        if (succeeded > 0) {
            return "🟡 [PARTIAL | " + succeeded + "/" + total + " hooks]";
        }
        return "🔴 [FAILED | 0/" + total + " hooks]";
    }

    private static void appendStatus(StringBuilder sb, String name, boolean initialized, String ownerKey) {
        XposedRuntime.FeatureHookStats stats = XposedRuntime.getFeatureHookStats(ownerKey);
        if (stats == null) {
            sb.append(formatHealthBadge(0, 0, initialized)).append(" ").append(name).append("\n");
            return;
        }
        sb.append(formatHealthBadge(stats.getSucceeded(), stats.getFailed(), initialized))
                .append(" ").append(name);
        if (stats.getFailed() > 0 && stats.getLastError() != null) {
            sb.append(" — ").append(stats.getLastError());
        }
        sb.append("\n");
    }
}
