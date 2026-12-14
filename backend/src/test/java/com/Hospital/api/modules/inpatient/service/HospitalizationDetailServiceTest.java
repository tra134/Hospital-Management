package com.Hospital.api.modules.inpatient.service;

import com.Hospital.api.common.util.DateCommon;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.inpatient.entity.HospitalizationDetail;
import com.Hospital.api.modules.inpatient.repository.HospitalizationDetailRepository;
import com.Hospital.api.modules.inpatient.service.impl.HospitalizationDetailDuplicateChecker;
import com.Hospital.api.modules.inpatient.service.impl.HospitalizationDetailServicesImpl;
import com.Hospital.api.modules.staff.service.IDoctorServices;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HospitalizationDetailServiceTest {

    @Mock
    private HospitalizationDetailRepository repository;
    @Mock
    private IDoctorServices doctorServices;

    @InjectMocks
    private HospitalizationDetailServicesImpl service;

    private HospitalAdmission admission;
    private final LocalDate today = LocalDate.now(DateCommon.ZONE);

    @BeforeEach
    void setUp() {
        admission = new HospitalAdmission();
        admission.setHospitalAdmissionId(UUID.randomUUID());
        admission.setHospitalAdmissionCode("HA1");
    }

    private void givenLookup(Optional<HospitalizationDetail> first, Optional<HospitalizationDetail>... next) {
        when(repository.findFirstByHospitalAdmissionAndHospitalizationDateOrderByHospitalizationDetailIdAsc(
                admission, today)).thenReturn(first, next);
    }

    @Test
    @DisplayName("The day's entry is created when it does not exist yet")
    @SuppressWarnings("unchecked")
    void createsWhenMissing() {
        givenLookup(Optional.empty());
        when(repository.saveAndFlush(any(HospitalizationDetail.class))).thenAnswer(inv -> inv.getArgument(0));

        HospitalizationDetail created = service.getDailyHospitalAdmissionDetails(null, admission, today);

        assertThat(created.getHospitalAdmission()).isSameAs(admission);
        assertThat(created.getHospitalizationDate()).isEqualTo(today);
        assertThat(created.getTreatmentMedicines()).isEmpty();
    }

    @Test
    @DisplayName("An existing entry is returned and nothing is inserted")
    @SuppressWarnings("unchecked")
    void returnsExisting() {
        HospitalizationDetail existing = new HospitalizationDetail();
        givenLookup(Optional.of(existing));

        assertThat(service.getDailyHospitalAdmissionDetails(null, admission, today)).isSameAs(existing);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("When another request inserts the same day first, the unique constraint error is caught and the winner's row is read")
    @SuppressWarnings("unchecked")
    void losesTheRace_readsWinner() {
        HospitalizationDetail winner = new HospitalizationDetail();
        givenLookup(Optional.empty(), Optional.of(winner));
        when(repository.saveAndFlush(any(HospitalizationDetail.class)))
                .thenThrow(new DataIntegrityViolationException("uk_hospitalization_detail_admission_date"));

        assertThat(service.getDailyHospitalAdmissionDetails(null, admission, today)).isSameAs(winner);
    }

    @Test
    @DisplayName("A constraint error with no row to read afterwards is not hidden")
    @SuppressWarnings("unchecked")
    void constraintErrorWithoutRow_isRethrown() {
        givenLookup(Optional.empty(), Optional.empty());
        when(repository.saveAndFlush(any(HospitalizationDetail.class)))
                .thenThrow(new DataIntegrityViolationException("other constraint"));

        assertThatThrownBy(() -> service.getDailyHospitalAdmissionDetails(null, admission, today))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("Two simultaneous requests for a new day end with the same single row")
    @SuppressWarnings("unchecked")
    void concurrentRequests_oneRow() throws Exception {
        // A tiny fake of the table: the first insert wins, the second hits the unique constraint.
        AtomicReference<HospitalizationDetail> row = new AtomicReference<>();
        CountDownLatch bothLooked = new CountDownLatch(2);
        when(repository.findFirstByHospitalAdmissionAndHospitalizationDateOrderByHospitalizationDetailIdAsc(
                admission, today)).thenAnswer(inv -> {
            Optional<HospitalizationDetail> seen = Optional.ofNullable(row.get());
            if (seen.isEmpty() && bothLooked.getCount() > 0) {
                bothLooked.countDown();
                bothLooked.await();
            }
            return seen.isPresent() ? seen : Optional.ofNullable(row.get());
        });
        when(repository.saveAndFlush(any(HospitalizationDetail.class))).thenAnswer(inv -> {
            HospitalizationDetail candidate = inv.getArgument(0);
            if (!row.compareAndSet(null, candidate)) {
                throw new DataIntegrityViolationException("duplicate day");
            }
            return candidate;
        });

        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<HospitalizationDetail> first = pool.submit(
                    () -> service.getDailyHospitalAdmissionDetails(null, admission, today));
            Future<HospitalizationDetail> second = pool.submit(
                    () -> service.getDailyHospitalAdmissionDetails(null, admission, today));

            assertThat(first.get()).isSameAs(second.get()).isSameAs(row.get());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    @DisplayName("The entity declares the unique constraint on admission and date")
    void entityDeclaresUniqueConstraint() {
        UniqueConstraint[] constraints = HospitalizationDetail.class.getAnnotation(Table.class).uniqueConstraints();

        assertThat(constraints).hasSize(1);
        assertThat(constraints[0].columnNames()).containsExactly("hospital_admission_hospital_admission_id", "hospitalization_date");
    }

    @Test
    @DisplayName("The startup check reports days that already hold more than one row")
    void duplicateChecker_reports() {
        when(repository.findDuplicateDays()).thenReturn(List.<Object[]>of(new Object[]{"HA1", today, 2L}));

        assertThat(new HospitalizationDetailDuplicateChecker(repository).checkForDuplicates()).isEqualTo(1);
    }

    @Test
    @DisplayName("The startup check never stops the application, even when the query fails")
    void duplicateChecker_neverThrows() {
        when(repository.findDuplicateDays()).thenThrow(new RuntimeException("db down"));

        assertThat(new HospitalizationDetailDuplicateChecker(repository).checkForDuplicates()).isEqualTo(-1);
    }

    @Test
    @DisplayName("Without duplicates the startup check finds nothing")
    void duplicateChecker_clean() {
        when(repository.findDuplicateDays()).thenReturn(List.of());

        assertThat(new HospitalizationDetailDuplicateChecker(repository).checkForDuplicates()).isZero();
    }
}
