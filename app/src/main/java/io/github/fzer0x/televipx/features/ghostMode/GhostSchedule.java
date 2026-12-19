package io.github.fzer0x.televipx.features.ghostMode;

import java.util.Calendar;
import java.util.Locale;

import io.github.fzer0x.televipx.Configs.ConfigPreferences;
import io.github.fzer0x.televipx.language.Keys;

/**
 * Time-based automatic Ghost Mode schedule (e.g., 22:00 – 07:00 overnight or 09:00 – 17:00 work hours).
 * Evaluated dynamically on outgoing requests with zero background alarms or wake-locks.
 */
public final class GhostSchedule {

    public static final String KEY_ENABLED = Keys.GhostSchedule + "_enabled";
    public static final String KEY_START_MINUTES = Keys.GhostSchedule + "_start";
    public static final String KEY_END_MINUTES = Keys.GhostSchedule + "_end";

    public static final int DEFAULT_START_MINUTES = 22 * 60; // 22:00
    public static final int DEFAULT_END_MINUTES = 7 * 60;    // 07:00
    private static final int MINUTES_PER_DAY = 24 * 60;

    private GhostSchedule() {}

    public static boolean isEnabled() {
        return ConfigPreferences.getBoolean(KEY_ENABLED);
    }

    public static void setEnabled(boolean enabled) {
        ConfigPreferences.putBoolean(KEY_ENABLED, enabled);
    }

    public static int getStartMinutes() {
        int val = ConfigPreferences.getInt(KEY_START_MINUTES);
        if (val <= 0 && !ConfigPreferences.getBoolean(KEY_START_MINUTES + "_set")) {
            return DEFAULT_START_MINUTES;
        }
        return normalizeMinutes(val);
    }

    public static int getEndMinutes() {
        int val = ConfigPreferences.getInt(KEY_END_MINUTES);
        if (val <= 0 && !ConfigPreferences.getBoolean(KEY_END_MINUTES + "_set")) {
            return DEFAULT_END_MINUTES;
        }
        return normalizeMinutes(val);
    }

    public static void setSchedule(boolean enabled, int startMinutes, int endMinutes) {
        ConfigPreferences.putBoolean(KEY_ENABLED, enabled);
        ConfigPreferences.putInt(KEY_START_MINUTES, normalizeMinutes(startMinutes));
        ConfigPreferences.putBoolean(KEY_START_MINUTES + "_set", true);
        ConfigPreferences.putInt(KEY_END_MINUTES, normalizeMinutes(endMinutes));
        ConfigPreferences.putBoolean(KEY_END_MINUTES + "_set", true);
    }

    public static boolean isScheduleActiveNow() {
        if (!isEnabled()) return false;
        Calendar cal = Calendar.getInstance();
        int nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);
        return isWithinWindow(nowMinutes, getStartMinutes(), getEndMinutes());
    }

    /**
     * Pure time-window check supporting both same-day (start < end) and overnight (start > end) ranges.
     */
    public static boolean isWithinWindow(int nowMinutes, int startMinutes, int endMinutes) {
        int now = normalizeMinutes(nowMinutes);
        int start = normalizeMinutes(startMinutes);
        int end = normalizeMinutes(endMinutes);
        if (start == end) {
            return true; // 24-hour schedule
        }
        if (start < end) {
            return now >= start && now < end;
        }
        // Overnight window (e.g. 22:00 -> 07:00)
        return now >= start || now < end;
    }

    public static int normalizeMinutes(int minutes) {
        int m = minutes % MINUTES_PER_DAY;
        return m < 0 ? m + MINUTES_PER_DAY : m;
    }

    public static String formatTime(int minutes) {
        int norm = normalizeMinutes(minutes);
        return String.format(Locale.US, "%02d:%02d", norm / 60, norm % 60);
    }

    public static String formatRange(int startMinutes, int endMinutes) {
        return formatTime(startMinutes) + " – " + formatTime(endMinutes);
    }

    public static String formatCurrentRange() {
        return formatRange(getStartMinutes(), getEndMinutes());
    }
}
