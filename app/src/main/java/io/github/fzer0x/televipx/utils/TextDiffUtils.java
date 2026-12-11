package io.github.fzer0x.televipx.utils;

import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StrikethroughSpan;
import android.text.style.StyleSpan;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lightweight word-level LCS diff utility for visualizing message edit history.
 */
public final class TextDiffUtils {

    private static final int COLOR_REMOVED = 0xFFE53935;
    private static final int COLOR_ADDED = 0xFF43A047;
    private static final int MAX_LCS_TOKENS = 400;
    private static final Pattern TOKEN_PATTERN = Pattern.compile("\\S+|\\s+");

    public enum Op {
        EQUAL,
        REMOVED,
        ADDED
    }

    public static final class DiffSegment {
        public final Op op;
        public final String text;

        public DiffSegment(Op op, String text) {
            this.op = op;
            this.text = text;
        }
    }

    private TextDiffUtils() {}

    public static List<DiffSegment> computeWordDiff(String oldText, String newText) {
        String a = oldText != null ? oldText : "";
        String b = newText != null ? newText : "";
        if (a.equals(b)) {
            return a.isEmpty() ? Collections.emptyList() : Collections.singletonList(new DiffSegment(Op.EQUAL, a));
        }

        List<String> tokensA = tokenize(a);
        List<String> tokensB = tokenize(b);

        if (tokensA.size() > MAX_LCS_TOKENS || tokensB.size() > MAX_LCS_TOKENS) {
            List<DiffSegment> fallback = new ArrayList<>(2);
            if (!a.isEmpty()) fallback.add(new DiffSegment(Op.REMOVED, a));
            if (!b.isEmpty()) fallback.add(new DiffSegment(Op.ADDED, b));
            return fallback;
        }

        int m = tokensA.size();
        int n = tokensB.size();
        int[][] dp = new int[m + 1][n + 1];

        for (int i = m - 1; i >= 0; i--) {
            String ta = tokensA.get(i);
            for (int j = n - 1; j >= 0; j--) {
                if (ta.equals(tokensB.get(j))) {
                    dp[i][j] = dp[i + 1][j + 1] + 1;
                } else {
                    dp[i][j] = Math.max(dp[i + 1][j], dp[i][j + 1]);
                }
            }
        }

        List<DiffSegment> merged = new ArrayList<>();
        int i = 0, j = 0;
        while (i < m && j < n) {
            if (tokensA.get(i).equals(tokensB.get(j))) {
                appendMerged(merged, Op.EQUAL, tokensA.get(i));
                i++;
                j++;
            } else if (dp[i + 1][j] >= dp[i][j + 1]) {
                appendMerged(merged, Op.REMOVED, tokensA.get(i));
                i++;
            } else {
                appendMerged(merged, Op.ADDED, tokensB.get(j));
                j++;
            }
        }
        while (i < m) {
            appendMerged(merged, Op.REMOVED, tokensA.get(i++));
        }
        while (j < n) {
            appendMerged(merged, Op.ADDED, tokensB.get(j++));
        }
        return merged;
    }

    public static SpannableStringBuilder buildDiffSpannable(String oldText, String newText) {
        SpannableStringBuilder ssb = new SpannableStringBuilder();
        for (DiffSegment seg : computeWordDiff(oldText, newText)) {
            int start = ssb.length();
            ssb.append(seg.text);
            int end = ssb.length();
            if (seg.op == Op.REMOVED) {
                ssb.setSpan(new ForegroundColorSpan(COLOR_REMOVED), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                ssb.setSpan(new StrikethroughSpan(), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else if (seg.op == Op.ADDED) {
                ssb.setSpan(new ForegroundColorSpan(COLOR_ADDED), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                ssb.setSpan(new StyleSpan(Typeface.BOLD), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        return ssb;
    }

    private static List<String> tokenize(String text) {
        List<String> tokens = new ArrayList<>();
        Matcher matcher = TOKEN_PATTERN.matcher(text);
        while (matcher.find()) {
            tokens.add(matcher.group());
        }
        return tokens;
    }

    private static void appendMerged(List<DiffSegment> list, Op op, String token) {
        if (!list.isEmpty()) {
            DiffSegment last = list.get(list.size() - 1);
            if (last.op == op) {
                list.set(list.size() - 1, new DiffSegment(op, last.text + token));
                return;
            }
        }
        list.add(new DiffSegment(op, token));
    }
}
