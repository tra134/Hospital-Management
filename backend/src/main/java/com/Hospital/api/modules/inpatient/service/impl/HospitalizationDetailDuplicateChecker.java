package com.Hospital.api.modules.inpatient.service.impl;

import com.Hospital.api.modules.inpatient.repository.HospitalizationDetailRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Logs a warning at startup when old data already holds two daily details for one admission and
 * day. With {@code ddl-auto: update} such rows stop the unique constraint from being created, so
 * the database would silently not protect against duplicates until they are merged by hand.
 */
@Slf4j
@Component
public class HospitalizationDetailDuplicateChecker {
    private final HospitalizationDetailRepository repository;

    public HospitalizationDetailDuplicateChecker(HospitalizationDetailRepository repository) {
        this.repository = repository;
    }

    @EventListener(ApplicationReadyEvent.class)
    public int checkForDuplicates() {
        try {
            List<Object[]> duplicates = repository.findDuplicateDays();
            for (Object[] row : duplicates) {
                log.warn("Duplicate hospitalization_detail rows: admission={} date={} count={}. "
                        + "Merge them so uk_hospitalization_detail_admission_date can be created.",
                        row[0], row[1], row[2]);
            }
            return duplicates.size();
        } catch (Exception e) {
            log.warn("Could not check hospitalization_detail for duplicate days", e);
            return -1;
        }
    }
}
