package com.courseqa.common;

import java.util.Locale;

public final class LikeUtils {

    public static final char ESCAPE_CHAR = '!';

    private LikeUtils() {
    }

    public static String escape(String value) {
        String lower = value.toLowerCase(Locale.ROOT);
        return lower.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }

    public static String containsPattern(String keyword) {
        return "%" + escape(keyword) + "%";
    }
}
