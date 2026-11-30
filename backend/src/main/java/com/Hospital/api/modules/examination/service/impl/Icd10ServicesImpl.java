package com.Hospital.api.modules.examination.service.impl;

import com.Hospital.api.modules.examination.dto.response.Icd10Response;
import com.Hospital.api.modules.examination.repository.Icd10CodeRepository;
import com.Hospital.api.modules.examination.service.IIcd10Services;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

@Service
public class Icd10ServicesImpl implements IIcd10Services {
    private static final int MAX_LIMIT = 20;

    private final Icd10CodeRepository icd10CodeRepository;

    public Icd10ServicesImpl(Icd10CodeRepository icd10CodeRepository) {
        this.icd10CodeRepository = icd10CodeRepository;
    }

    /** Lower-case, accent-free and single-spaced, the same as name_search in the generated SQL. */
    public static String fold(String text) {
        String folded = Normalizer.normalize(
                text.toLowerCase(Locale.ROOT).replace('đ', 'd'), Normalizer.Form.NFD);
        return folded.replaceAll("\\p{M}", "").trim().replaceAll("\\s+", " ");
    }

    @Override
    public List<Icd10Response> search(String q, int limit) {
        if (q == null || q.isBlank()) {
            return List.of();
        }
        int size = Math.min(Math.max(limit, 1), MAX_LIMIT);
        String codePrefix = escapeLike(q.trim().toUpperCase(Locale.ROOT));
        return icd10CodeRepository.search(codePrefix, escapeLike(fold(q)), PageRequest.of(0, size))
                .stream()
                .map(Icd10Response::from)
                .toList();
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
