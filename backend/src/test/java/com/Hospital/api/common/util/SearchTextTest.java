package com.Hospital.api.common.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SearchTextTest {

    @Test
    void normalizeRemovesVietnameseAccentsAndLowercases() {
        assertEquals("nguyen van duc", SearchText.normalize("Nguyễn Văn Đức"));
        assertEquals("dang thi ha", SearchText.normalize("  ĐẶNG Thị Hà "));
    }

    @Test
    void normalizeKeepsNull() {
        assertNull(SearchText.normalize(null));
    }

    @Test
    void likePatternWrapsAndEscapesWildcards() {
        assertEquals("%tran%", SearchText.likePattern("Trần"));
        assertEquals("%100\\%\\_x%", SearchText.likePattern("100%_x"));
    }

    @Test
    void likePatternOfNullMatchesEverything() {
        assertEquals("%%", SearchText.likePattern(null));
        assertEquals("%%", SearchText.likePattern(""));
    }
}
