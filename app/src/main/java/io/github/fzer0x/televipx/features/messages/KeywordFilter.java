package io.github.fzer0x.televipx.features.messages;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

import io.github.fzer0x.televipx.Configs.ConfigPreferences;
import io.github.fzer0x.televipx.language.Keys;
import io.github.fzer0x.televipx.logging.Logger;

/**
 * Local Keyword & Regex filter for group/channel spam messages.
 * Supports plain case-insensitive keywords (e.g. "crypto, giveaway") and /regex/ rules
 * (e.g. "/free\\s+ton/i"). Invalid regex patterns are skipped safely without crashing.
 */
public final class KeywordFilter {

    public static final class Rule {
        public final String raw;
        public final Pattern regex;
        public final String lowerKeyword;

        Rule(String raw, Pattern regex, String lowerKeyword) {
            this.raw = raw;
            this.regex = regex;
            this.lowerKeyword = lowerKeyword;
        }

        public boolean matches(String text, String lowerText) {
            if (regex != null) {
                return regex.matcher(text).find();
            }
            return lowerKeyword != null && lowerText.contains(lowerKeyword);
        }
    }

    private static volatile List<Rule> cachedRules = null;

    private KeywordFilter() {}

    public static String getRawRules() {
        String raw = ConfigPreferences.getString(Keys.KeywordFilter);
        return raw != null ? raw : "";
    }

    public static void saveRawRules(String raw) {
        ConfigPreferences.putString(Keys.KeywordFilter, raw != null ? raw.trim() : "");
        reload();
    }

    public static List<Rule> reload() {
        cachedRules = compileRules(getRawRules());
        return cachedRules;
    }

    public static List<Rule> getRules() {
        List<Rule> r = cachedRules;
        return r != null ? r : reload();
    }

    public static int getRuleCount() {
        return getRules().size();
    }

    public static boolean hasActiveRules() {
        return !getRules().isEmpty();
    }

    public static boolean matches(CharSequence text) {
        if (text == null || text.length() == 0) return false;
        return matchesText(text.toString(), getRules());
    }

    public static List<Rule> compileRules(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return Collections.emptyList();
        }
        List<Rule> rules = new ArrayList<>();
        for (String token : raw.split("[,\\n]+")) {
            String trimmed = token.trim();
            if (trimmed.isEmpty()) continue;

            if (trimmed.startsWith("/") && trimmed.length() >= 3) {
                int lastSlash = trimmed.lastIndexOf('/');
                if (lastSlash > 0) {
                    String patternStr = trimmed.substring(1, lastSlash);
                    String flagsStr = trimmed.substring(lastSlash + 1);
                    int flags = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
                    if (flagsStr.contains("s")) {
                        flags |= Pattern.DOTALL;
                    }
                    if (!patternStr.isEmpty()) {
                        try {
                            rules.add(new Rule(trimmed, Pattern.compile(patternStr, flags), null));
                        } catch (PatternSyntaxException e) {
                            try {
                                Logger.w("KeywordFilter: skipping invalid regex " + trimmed);
                            } catch (Throwable ignored) {}
                        }
                        continue;
                    }
                }
            }
            rules.add(new Rule(trimmed, null, trimmed.toLowerCase(Locale.ROOT)));
        }
        return Collections.unmodifiableList(rules);
    }

    public static boolean matchesText(String text, List<Rule> rules) {
        if (text == null || text.isEmpty() || rules == null || rules.isEmpty()) {
            return false;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        for (Rule rule : rules) {
            if (rule.matches(text, lower)) {
                return true;
            }
        }
        return false;
    }
}
