package com.Hospital.api.modules.pharmacy.repository;

import jakarta.persistence.LockModeType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Lock;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Dispensing relies on these two queries taking a row lock; losing the annotation would reopen the race. */
class PharmacyRepositoryLockTest {

    @Test
    @DisplayName("The prescription is read with PESSIMISTIC_WRITE before it is dispensed")
    void prescriptionLock() throws Exception {
        Lock lock = PrescriptionRepository.class.getMethod("findByIdForUpdate", UUID.class).getAnnotation(Lock.class);

        assertThat(lock.value()).isEqualTo(LockModeType.PESSIMISTIC_WRITE);
    }

    @Test
    @DisplayName("The medicine stock is read with PESSIMISTIC_WRITE before it is reduced")
    void medicineLock() throws Exception {
        Lock lock = MedicineRepository.class.getMethod("findByIdForUpdate", int.class).getAnnotation(Lock.class);

        assertThat(lock.value()).isEqualTo(LockModeType.PESSIMISTIC_WRITE);
    }
}
