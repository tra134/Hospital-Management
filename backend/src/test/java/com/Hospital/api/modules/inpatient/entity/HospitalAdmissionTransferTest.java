package com.Hospital.api.modules.inpatient.entity;

import com.Hospital.api.modules.inpatient.constant.DepartmentTransferState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;

import static org.assertj.core.api.Assertions.assertThat;

class HospitalAdmissionTransferTest {

    private static DepartmentTransfer transfer(DepartmentTransferState state, LocalDate date, Instant answeredAt) {
        DepartmentTransfer transfer = new DepartmentTransfer();
        transfer.setState(state);
        transfer.setTransferDate(date);
        transfer.setRespondedAt(answeredAt);
        return transfer;
    }

    @Test
    @DisplayName("Without a transfer the current room started on the admission day")
    void noTransfer() {
        HospitalAdmission admission = new HospitalAdmission();
        admission.setAdmissionDate(LocalDate.of(2026, 12, 1));
        admission.setDepartmentTransfers(new ArrayList<>());

        assertThat(admission.getCurrentRoomStartDate()).isEqualTo(LocalDate.of(2026, 12, 1));
        assertThat(admission.getAcceptedTransfers()).isEmpty();
    }

    @Test
    @DisplayName("The current room started on the day of the last accepted transfer; other transfers are ignored")
    void lastAcceptedTransferWins() {
        HospitalAdmission admission = new HospitalAdmission();
        admission.setAdmissionDate(LocalDate.of(2026, 12, 1));
        admission.setDepartmentTransfers(new ArrayList<>());
        Instant base = Instant.parse("2026-12-05T00:00:00Z");
        admission.getDepartmentTransfers().add(transfer(DepartmentTransferState.ACCEPTED, LocalDate.of(2026, 12, 8), base.plusSeconds(100)));
        admission.getDepartmentTransfers().add(transfer(DepartmentTransferState.ACCEPTED, LocalDate.of(2026, 12, 4), base));
        admission.getDepartmentTransfers().add(transfer(DepartmentTransferState.REQUESTED, null, null));
        admission.getDepartmentTransfers().add(transfer(DepartmentTransferState.REJECTED, LocalDate.of(2026, 12, 10), base));

        assertThat(admission.getAcceptedTransfers()).extracting(DepartmentTransfer::getTransferDate)
                .containsExactly(LocalDate.of(2026, 12, 4), LocalDate.of(2026, 12, 8));
        assertThat(admission.getCurrentRoomStartDate()).isEqualTo(LocalDate.of(2026, 12, 8));
    }
}
