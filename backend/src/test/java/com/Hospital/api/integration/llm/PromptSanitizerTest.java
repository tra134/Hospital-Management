package com.Hospital.api.integration.llm;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PromptSanitizerTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "Gọi 0901234567 nhé | Gọi [SĐT] nhé",
            "Số +84 912 345 678. | Số [SĐT].",
            "Số 090.123.4567 | Số [SĐT]",
            "Số 090-123-4567 | Số [SĐT]",
            "Email phuc.test@example.com. | Email [EMAIL].",
            "CCCD 079123456789 | CCCD [SỐ GIẤY TỜ]",
            "CMND 123456789 | CMND [SỐ GIẤY TỜ]",
            "Mã BNA1B2C3D4 | Mã [MÃ]",
            "Mã đặt lịch 0b1c2d3e4f5a | Mã đặt lịch [MÃ]"
    })
    void masksIdentifiers(String input, String expected) {
        assertEquals(expected, PromptSanitizer.sanitize(input, List.of()));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "Ngày tái khám: 2026-11-24",
            "Giá: 150000 VND",
            "Huyết áp 150/95, nhịp tim 88",
            "Paracetamol 500mg x10 (2 viên/ngày)",
            "Khoa Tim mạch; Dịch vụ Siêu âm tim",
            "Gọi 115 khi cấp cứu",
            "Mã lỗi 12345678"
    })
    void keepsMedicalTextNumbersAndDates(String input) {
        assertEquals(input, PromptSanitizer.sanitize(input, List.of("Nguyễn Văn Phúc")));
    }

    @Test
    void masksKnownFullNamesIgnoringCaseAndSpacing() {
        assertEquals("[TÊN] và [TÊN] đã khám",
                PromptSanitizer.sanitize("nguyễn văn phúc và NGUYỄN  VĂN   PHÚC đã khám", List.of("Nguyễn Văn Phúc")));
    }

    @Test
    void doesNotMaskPartOfAWordOrSingleWordNames() {
        assertEquals("Trần Thị Maiana đến; mai tôi khám",
                PromptSanitizer.sanitize("Trần Thị Maiana đến; mai tôi khám", List.of("Trần Thị Mai", "Mai")));
    }

    @Test
    void masksLongerNameFirst() {
        assertEquals("[TÊN] và [TÊN]",
                PromptSanitizer.sanitize("Lê Văn Hùng Anh và Lê Văn Hùng", List.of("Lê Văn Hùng", "Lê Văn Hùng Anh")));
    }

    @Test
    void handlesNullAndEmpty() {
        assertNull(PromptSanitizer.sanitize(null, null));
        assertEquals("", PromptSanitizer.sanitize("", List.of()));
        assertEquals("abc", PromptSanitizer.sanitize("abc", java.util.Arrays.asList("Nguyễn Văn A", null)));
    }
}
