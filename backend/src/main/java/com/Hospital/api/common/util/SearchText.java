package com.Hospital.api.common.util;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Accent-insensitive search text. Entities store {@code normalize(fullName)} in a
 * {@code full_name_search} column and queries match it with LIKE on the normalized input.
 */
public final class SearchText {

    private SearchText() {
    }

    public static String normalize(String text) {
        if (text == null) {
            return null;
        }
        String decomposed = Normalizer.normalize(text.trim(), Normalizer.Form.NFD);
        return decomposed
                .replaceAll("\\p{M}+", "")
                .replace('đ', 'd')
                .replace('Đ', 'D')
                .toLowerCase(Locale.ROOT);
    }

    /** Escapes LIKE wildcards so user input is matched literally (use with ESCAPE '\'). */
    public static String likePattern(String text) {
        String normalized = normalize(text);
        if (normalized == null) {
            return "%%";
        }
        String escaped = normalized
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
