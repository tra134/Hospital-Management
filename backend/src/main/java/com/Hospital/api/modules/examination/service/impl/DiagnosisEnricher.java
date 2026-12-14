package com.Hospital.api.modules.examination.service.impl;

import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.modules.examination.entity.Icd10Code;
import com.Hospital.api.modules.examination.repository.Icd10CodeRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

/**
 * Finds the ICD-10 code for a diagnosis. A given code must exist. Without one, a code is set only
 * when the accent-free diagnosis matches exactly one name.
 */
@Component
public class DiagnosisEnricher {
    private final Icd10CodeRepository icd10CodeRepository;

    public DiagnosisEnricher(Icd10CodeRepository icd10CodeRepository) {
        this.icd10CodeRepository = icd10CodeRepository;
    }

    public Icd10Code enrich(String icd10Code, String diagnosis) {
        if (icd10Code != null && !icd10Code.isBlank()) {
            String code = icd10Code.trim().toUpperCase(Locale.ROOT);
            return icd10CodeRepository.findById(code)
                    .orElseThrow(() -> new NotFoundException("ICD-10 code not found: " + code));
        }
        if (diagnosis == null || diagnosis.isBlank()) {
            return null;
        }
        List<Icd10Code> matches = icd10CodeRepository.findTop2ByNameSearch(Icd10ServicesImpl.fold(diagnosis));
        return matches.size() == 1 ? matches.get(0) : null;
    }
}
