package com.Hospital.api.integration.llm;

import java.util.Collection;
import java.util.Comparator;
import java.util.regex.Pattern;

/**
 * Masks identifying data in text before it is sent to an LLM provider.
 *
 * <p>Masks emails, Vietnamese phone numbers, 9 or 12 digit ID numbers (CMND/CCCD), patient codes, booking codes
 * and the exact full names passed in as known names. It cannot find other names typed as free text, so the
 * result is not fully anonymous.
 */
final class PromptSanitizer {
    private static final String NOT_WORD_BEFORE = "(?<![\\p{L}\\p{N}_])";
    private static final String NOT_WORD_AFTER = "(?![\\p{L}\\p{N}_])";

    private static final Pattern EMAIL = Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    private static final Pattern PHONE = Pattern.compile(
            "(?<![\\p{L}\\p{N}_+])(?:\\+84|0)(?:[ .-]?\\d){9,10}" + NOT_WORD_AFTER);
    private static final Pattern ID_NUMBER = Pattern.compile(NOT_WORD_BEFORE + "(?:\\d{12}|\\d{9})" + NOT_WORD_AFTER);
    private static final Pattern PATIENT_CODE = Pattern.compile(NOT_WORD_BEFORE + "BN[0-9A-Fa-f]{8}" + NOT_WORD_AFTER);
    private static final Pattern BOOKING_CODE = Pattern.compile(
            NOT_WORD_BEFORE + "(?=[0-9A-Fa-f]*\\d)(?=[0-9A-Fa-f]*[A-Fa-f])[0-9A-Fa-f]{12}" + NOT_WORD_AFTER);

    private PromptSanitizer() {
    }

    static String sanitize(String text, Collection<String> knownNames) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        String result = text;
        if (knownNames != null) {
            // Longest first, so a full name is masked before a shorter name inside it.
            for (String name : knownNames.stream().filter(PromptSanitizer::isMaskableName).distinct()
                    .sorted(Comparator.comparingInt(String::length).reversed()).toList()) {
                result = Pattern.compile(NOT_WORD_BEFORE + Pattern.quote(name.trim()).replace(" ", "\\E\\s+\\Q")
                                + NOT_WORD_AFTER, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE)
                        .matcher(result).replaceAll("[TÊN]");
            }
        }
        result = EMAIL.matcher(result).replaceAll("[EMAIL]");
        result = PHONE.matcher(result).replaceAll("[SĐT]");
        result = ID_NUMBER.matcher(result).replaceAll("[SỐ GIẤY TỜ]");
        result = PATIENT_CODE.matcher(result).replaceAll("[MÃ]");
        return BOOKING_CODE.matcher(result).replaceAll("[MÃ]");
    }

    // Single words are skipped: a lone given name such as "Mai" or "Lan" is also an ordinary word.
    private static boolean isMaskableName(String name) {
        return name != null && name.trim().split("\\s+").length >= 2;
    }
}
