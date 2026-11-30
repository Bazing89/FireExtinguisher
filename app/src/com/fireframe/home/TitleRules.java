package com.fireframe.home;

/** Some Fire TV apps publish only their brand as media metadata, not a watched title. */
final class TitleRules {
    static boolean usable(String title, String appLabel) {
        if (title == null || title.trim().isEmpty()) return false;
        String key = normalized(title);
        return !key.isEmpty() && !key.equals(normalized(appLabel))
                && !key.equals("primevideo") && !key.equals("amazonprimevideo")
                && !key.equals("netflix") && !key.equals("youtube");
    }
    static String normalized(String value) {
        return value == null ? "" : value.toLowerCase(java.util.Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]", "");
    }
}
