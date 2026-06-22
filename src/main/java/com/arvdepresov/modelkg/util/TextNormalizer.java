package com.arvdepresov.modelkg.util;

import java.util.regex.Pattern;

public class TextNormalizer {
    private static final Pattern NON_ALNUM = Pattern.compile("[^a-zA-Z0-9]");
    private static final Pattern STOPWORDS =
            Pattern.compile("\\b(equation|method|algorithm|approach|technique|model)\\b");

    public static String normalize(String text) {
        if (text == null) return "";
        String normalized = text.toLowerCase();
        normalized = NON_ALNUM.matcher(normalized).replaceAll(" ");
        normalized = STOPWORDS.matcher(normalized).replaceAll("");
        normalized = normalized.trim();
        if (normalized.isEmpty()) {
            return text.toLowerCase().trim();
        }
        return normalized;
    }
}