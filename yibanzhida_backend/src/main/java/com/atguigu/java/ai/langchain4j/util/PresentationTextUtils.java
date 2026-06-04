package com.atguigu.java.ai.langchain4j.util;

import org.springframework.util.StringUtils;

public final class PresentationTextUtils {

    private PresentationTextUtils() {
    }

    public static String cleanName(String value) {
        return cleanWithoutQuestionMarks(value);
    }

    public static String cleanLabel(String value) {
        return cleanWithoutQuestionMarks(value);
    }

    public static String firstCleanName(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            String cleaned = cleanName(value);
            if (cleaned != null) {
                return cleaned;
            }
        }
        return null;
    }

    private static String cleanWithoutQuestionMarks(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String trimmed = value.trim();
        return containsQuestionMark(trimmed) ? null : trimmed;
    }

    private static boolean containsQuestionMark(String value) {
        for (int i = 0; i < value.length(); i++) {
            char current = value.charAt(i);
            if (current == '?' || current == '？') {
                return true;
            }
        }
        return false;
    }
}
