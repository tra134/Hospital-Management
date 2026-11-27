package com.Hospital.api.modules.assistant.service;

import com.Hospital.api.modules.assistant.service.impl.KnowledgeRetriever;
import com.Hospital.api.modules.assistant.service.impl.KnowledgeRetriever.Chunk;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KnowledgeRetrieverTest {
    private final KnowledgeRetriever retriever = new KnowledgeRetriever();

    @Test
    @DisplayName("Chunks are loaded from the real knowledge files")
    void loadsChunksFromFiles() {
        List<Chunk> results = retriever.search("ví bệnh viện mã PIN", null, 50);

        assertFalse(results.isEmpty());
        assertTrue(results.stream().anyMatch(chunk -> chunk.source().startsWith("vi-dien-tu#")));
    }

    @Test
    @DisplayName("An accented query and its unaccented form return the same top chunk")
    void accentFolding() {
        List<Chunk> accented = retriever.search("hoàn tiền lịch khám", null, 3);
        List<Chunk> plain = retriever.search("hoan tien lich kham", null, 3);

        assertFalse(accented.isEmpty());
        assertEquals(accented.get(0), plain.get(0));
        assertTrue(accented.get(0).source().startsWith("huy-va-hoan-tien#"));
    }

    @Test
    @DisplayName("Extra chunks are searchable")
    void extraChunksAreSearched() {
        Chunk extra = new Chunk("departments#Khoa", "Khoa zzyzx nằm ở tầng ba");

        List<Chunk> results = retriever.search("zzyzx", List.of(extra), 3);

        assertEquals(List.of(extra), results);
    }

    @Test
    @DisplayName("The limit is respected")
    void limitIsRespected() {
        assertEquals(2, retriever.search("thanh toán", null, 2).size());
    }

    @Test
    @DisplayName("A nonsense query returns nothing")
    void nonsenseReturnsEmpty() {
        assertTrue(retriever.search("qqqxxxwww", null, 5).isEmpty());
    }

    @Test
    @DisplayName("Filler words in a symptom question do not pull in unrelated chunks")
    void fillerWordsAreIgnored() {
        List<Chunk> results = retriever.search(
                "tôi bị đau chân do chơi thể thao, giờ nên đi khám như thế nào", null, 5);

        assertFalse(results.isEmpty());
        assertTrue(results.get(0).source().startsWith("goi-y-khoa#Đau chân"));
        assertTrue(results.stream().noneMatch(chunk -> chunk.source().contains("Nhắc uống thuốc")));
        assertTrue(results.stream().noneMatch(chunk -> chunk.source().contains("Thanh toán thất bại")));
    }

    @Test
    @DisplayName("A query made only of filler words returns nothing")
    void stopwordOnlyQueryReturnsEmpty() {
        assertTrue(retriever.search("tôi bị như thế nào", null, 5).isEmpty());
    }

    @Test
    @DisplayName("Chunks scoring far below the best match are dropped")
    void weakMatchesAreDropped() {
        Chunk strong = new Chunk("departments#Khoa", "Khoa zzyzx nằm ở tầng ba");

        List<Chunk> results = retriever.search("zzyzx khám", List.of(strong), 5);

        assertEquals(List.of(strong), results);
    }
}
