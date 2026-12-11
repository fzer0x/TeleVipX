package io.github.fzer0x.televipx.logging;

import static io.github.fzer0x.televipx.utils.Utils.pkgName;

import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;

import io.github.fzer0x.televipx.application.ApplicationLoaderHook;
import io.github.fzer0x.televipx.obfuscate.struct.ResolverRegistry;

import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Date;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import android.util.Log;

import io.github.fzer0x.televipx.xposed.XposedRuntime;

public class Logger {

    private static final int MAX_RECENT_LOGS = 40;
    private static final int MAX_LOG_ENTRY_LEN = 300;
    private static final Pattern PHONE_PATTERN = Pattern.compile("\\+\\d{7,15}");
    private static final Pattern BOT_TOKEN_PATTERN = Pattern.compile("\\b\\d{8,10}:[A-Za-z0-9_-]{30,50}\\b");
    private static final Pattern USER_PATH_PATTERN = Pattern.compile("/(?:storage/emulated/\\d+|data/user/\\d+|data/data)/[^\\s,)\"']+");
    private static final Pattern SENSITIVE_ID_PATTERN = Pattern.compile("(?i)\\b(user_?id|uid|dialog_?id|chat_?id|phone)\\s*([:=])\\s*-?\\d+");
    private static final Deque<String> recentLogs = new ArrayDeque<>();

    /**
     * Redacts phone numbers, Telegram bot/auth tokens, user data paths, and tagged numeric IDs
     * before writing to either the in-memory ring buffer or Xposed/logcat output.
     */
    public static String sanitizePii(String msg) {
        if (msg == null) return "null";
        String cleaned = PHONE_PATTERN.matcher(msg).replaceAll("+[REDACTED]");
        cleaned = BOT_TOKEN_PATTERN.matcher(cleaned).replaceAll("[TOKEN_REDACTED]");
        cleaned = USER_PATH_PATTERN.matcher(cleaned).replaceAll("[PATH_REDACTED]");
        cleaned = SENSITIVE_ID_PATTERN.matcher(cleaned).replaceAll("$1$2[REDACTED]");
        return cleaned;
    }

    private static String sanitizeForRingBuffer(String msg) {
        String cleaned = sanitizePii(msg);
        if (cleaned.length() > MAX_LOG_ENTRY_LEN) {
            return cleaned.substring(0, MAX_LOG_ENTRY_LEN) + "...";
        }
        return cleaned;
    }

    private static void record(String level, String msg) {
        synchronized (recentLogs) {
            if (recentLogs.size() >= MAX_RECENT_LOGS) {
                recentLogs.removeFirst();
            }
            String ts = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
            recentLogs.addLast("[" + ts + "][" + level + "] " + sanitizeForRingBuffer(msg));
        }
    }

    public static List<String> getRecentLogs() {
        synchronized (recentLogs) {
            return new ArrayList<>(recentLogs);
        }
    }

    public static void clearRecentLogs() {
        synchronized (recentLogs) {
            recentLogs.clear();
        }
    }

    public static void w(String text)
    {
        String safe = sanitizePii(text);
        record("W", safe);
        XposedRuntime.log(Log.WARN, "TeleVip", "[Warning] pkgName: " + pkgName + " " + safe);
    }

    public static void l(String text)
    {
        String safe = sanitizePii(text);
        record("I", safe);
        XposedRuntime.log(Log.INFO, "TeleVip", "pkgName: " + pkgName + " " + safe);
    }

    public static void e(String text)
    {
        String safe = sanitizePii(text);
        record("E", safe);
        XposedRuntime.log(Log.ERROR, "TeleVip", "[Error] " + safe);
    }

    public static void e(Throwable throwable) {
        try {
            String safeThrowable = sanitizePii(String.valueOf(throwable));
            record("E", safeThrowable);
            StringBuilder log = new StringBuilder();

            log.append("[TeleVip] [Error] pkgName: ").append(pkgName).append(" ").append(safeThrowable).append("\n");
            Class<?> resolverClass = ResolverRegistry.getResolverClass();
            log.append("appName = ").append(resolverClass != null ? resolverClass.getSimpleName() : pkgName).append("\n");

            try {
                PackageManager pm = ApplicationLoaderHook.getApplicationContext().getPackageManager();
                PackageInfo info = pm.getPackageInfo(ApplicationLoaderHook.getApplicationContext().getPackageName(), 0);
                String versionName = info.versionName;
                int versionCode = info.versionCode;

                log.append("versionName: ").append(versionName).append("\n");
                log.append("versionCode: ").append(versionCode).append("\n");
            } catch (Throwable e) {
                log.append("versionName/versionCode: error retrieving\n");
            }

            log.append("OS Version: ").append(Build.VERSION.RELEASE).append("\n");
            log.append("SDK: ").append(Build.VERSION.SDK_INT).append("\n");
            log.append("Manufacturer: ").append(Build.MANUFACTURER).append("\n");
            log.append("Model: ").append(Build.MODEL).append("\n");

            for (StackTraceElement element : throwable.getStackTrace()) {
                log.append("[TeleVip] at ").append(element.toString()).append("\n");
            }

            XposedRuntime.log(Log.ERROR, "TeleVip", log.toString(), throwable);
        } catch (Throwable g) {}
    }

}
