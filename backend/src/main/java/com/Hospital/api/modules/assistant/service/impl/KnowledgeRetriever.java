package com.Hospital.api.modules.assistant.service.impl;

import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * In-memory BM25 search over the Markdown knowledge files, split at "## " headings.
 */
@Component
public class KnowledgeRetriever {
    private static final double K1 = 1.5;
    private static final double B = 0.75;
    private static final double MIN_RELATIVE_SCORE = 0.3;
    // Accent-folded Vietnamese function words. Words that fold onto content words are left out,
    // for example "vi" (ví), "ma" (mã), "da" (da), "tu" (tự, tử), "qua" (quá), "cho" (chờ, chỗ),
    // "chi" (chỉ, chi phí) and "khong" (negation).
    private static final Set<String> STOPWORDS = Set.of(
            "toi", "ban", "bi", "do", "the", "nao", "nhu", "nen", "di", "la", "va", "cac", "co", "khi",
            "thi", "duoc", "cua", "voi", "gi", "sao", "lam", "minh", "em", "anh", "oi", "nhe", "vay",
            "roi", "se", "dang", "nay", "kia", "hay", "hoac", "neu", "de", "den", "trong", "ra", "vao",
            "len", "xuong", "mot", "nhung", "nhieu", "rat", "cung", "con", "lai");

    public record Chunk(String source, String text) {
    }

    private record Scored(Chunk chunk, double score) {
    }

    private final List<Chunk> chunks = new ArrayList<>();

    public KnowledgeRetriever() {
        try {
            for (Resource resource : new PathMatchingResourcePatternResolver()
                    .getResources("classpath*:assistant/knowledge/*.md")) {
                String filename = resource.getFilename();
                String name = filename.substring(0, filename.length() - ".md".length());
                String content = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                splitIntoChunks(name, content);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load assistant knowledge files", e);
        }
    }

    public List<Chunk> search(String query, List<Chunk> extraChunks, int limit) {
        List<Chunk> all = new ArrayList<>(chunks);
        if (extraChunks != null) {
            all.addAll(extraChunks);
        }
        List<String> queryTokens = tokenize(query);
        if (all.isEmpty() || queryTokens.isEmpty() || limit <= 0) {
            return List.of();
        }

        List<Map<String, Integer>> termCounts = new ArrayList<>();
        Map<String, Integer> documentFrequency = new HashMap<>();
        double totalLength = 0;
        List<Integer> lengths = new ArrayList<>();
        for (Chunk chunk : all) {
            List<String> tokens = tokenize(chunk.text());
            Map<String, Integer> counts = new HashMap<>();
            for (String token : tokens) {
                counts.merge(token, 1, Integer::sum);
            }
            counts.keySet().forEach(token -> documentFrequency.merge(token, 1, Integer::sum));
            termCounts.add(counts);
            lengths.add(tokens.size());
            totalLength += tokens.size();
        }
        double averageLength = totalLength / all.size();

        List<Scored> scored = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            double score = 0;
            for (String token : queryTokens.stream().distinct().toList()) {
                int frequency = termCounts.get(i).getOrDefault(token, 0);
                if (frequency == 0) {
                    continue;
                }
                int containing = documentFrequency.get(token);
                double idf = Math.log(1 + (all.size() - containing + 0.5) / (containing + 0.5));
                score += idf * frequency * (K1 + 1)
                        / (frequency + K1 * (1 - B + B * lengths.get(i) / averageLength));
            }
            if (score > 0) {
                scored.add(new Scored(all.get(i), score));
            }
        }

        double topScore = scored.stream().mapToDouble(Scored::score).max().orElse(0);
        return scored.stream()
                .filter(item -> item.score() >= MIN_RELATIVE_SCORE * topScore)
                .sorted(Comparator.comparingDouble(Scored::score).reversed())
                .limit(limit)
                .map(Scored::chunk)
                .toList();
    }

    private void splitIntoChunks(String name, String content) {
        String heading = null;
        StringBuilder body = new StringBuilder();
        for (String line : content.split("\\R")) {
            if (line.startsWith("## ")) {
                addChunk(name, heading, body);
                heading = line.substring(3).trim();
                body = new StringBuilder();
            } else if (heading != null) {
                body.append(line).append('\n');
            }
        }
        addChunk(name, heading, body);
    }

    private void addChunk(String name, String heading, StringBuilder body) {
        if (heading != null) {
            chunks.add(new Chunk(name + "#" + heading, heading + "\n" + body.toString().trim()));
        }
    }

    private static List<String> tokenize(String text) {
        if (text == null) {
            return List.of();
        }
        String folded = Normalizer.normalize(text.toLowerCase(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replace('đ', 'd');
        List<String> tokens = new ArrayList<>();
        for (String token : folded.split("[^a-z0-9]+")) {
            if (token.length() >= 2 && !STOPWORDS.contains(token)) {
                tokens.add(token);
            }
        }
        return tokens;
    }
}
