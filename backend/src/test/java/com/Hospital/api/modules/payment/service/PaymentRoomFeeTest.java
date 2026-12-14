package com.Hospital.api.modules.payment.service;

import com.Hospital.api.common.util.DateCommon;
import com.Hospital.api.modules.inpatient.constant.DepartmentTransferState;
import com.Hospital.api.modules.inpatient.dto.request.HospitalAdmissionInvoiceRequest;
import com.Hospital.api.modules.inpatient.dto.request.InvoiceDetailsRequest;
import com.Hospital.api.modules.inpatient.entity.DepartmentTransfer;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.inpatient.service.ITreatmentMedicineServices;
import com.Hospital.api.modules.organization.constant.RoomType;
import com.Hospital.api.modules.organization.entity.Room;
import com.Hospital.api.modules.payment.constant.Fee;
import com.Hospital.api.modules.payment.service.impl.PaymentServicesImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** Bed fee on the inpatient invoice when the patient has moved between departments. */
@ExtendWith(MockitoExtension.class)
class PaymentRoomFeeTest {
    private static final LocalDate TODAY = LocalDate.now(DateCommon.ZONE);

    @Mock
    private ITreatmentMedicineServices treatmentMedicineServices;

    @Mock
    private com.Hospital.api.modules.examination.repository.MedicalTestRepository medicalTestRepository;

    @InjectMocks
    private PaymentServicesImpl service;

    private HospitalAdmission admission;

    @BeforeEach
    void setUp() {
        admission = new HospitalAdmission();
        admission.setHospitalAdmissionId(UUID.randomUUID());
        admission.setHospitalAdmissionCode("HA1234");
        admission.setPaidFee(BigDecimal.ZERO);
        admission.setDepartmentTransfers(new ArrayList<>());
        when(treatmentMedicineServices.getTreatmentMedicineInvoices(any())).thenReturn(List.of());
    }

    private Room room(RoomType type) {
        Room room = new Room();
        room.setRoomType(type);
        return room;
    }

    private DepartmentTransfer accepted(LocalDate previousStart, LocalDate transferDate, BigDecimal previousFee,
                                        RoomType previousType, Instant respondedAt) {
        DepartmentTransfer transfer = new DepartmentTransfer();
        transfer.setState(DepartmentTransferState.ACCEPTED);
        transfer.setPreviousRoomStartDate(previousStart);
        transfer.setTransferDate(transferDate);
        transfer.setPreviousRoomFee(previousFee);
        transfer.setPreviousRoomType(previousType);
        transfer.setRespondedAt(respondedAt);
        return transfer;
    }

    @Test
    @DisplayName("Without a transfer the room is charged from the admission day, as before")
    void noTransfer_oneLine() {
        admission.setRoom(room(RoomType.TREATMENT_ROOM_STANDARD));
        admission.setRoomFee(Fee.STANDARD_ROOM_FEE);
        admission.setAdmissionDate(TODAY.minusDays(2));

        HospitalAdmissionInvoiceRequest invoice = service.getInvoicesOfHospitalAdmission(admission);

        assertThat(invoice.details()).hasSize(1);
        assertThat(invoice.details().get(0).quantity()).isEqualByComparingTo("3");
        assertThat(invoice.details().get(0).unitPrice()).isEqualByComparingTo(Fee.STANDARD_ROOM_FEE);
    }

    @Test
    @DisplayName("After a transfer each room is charged at its own rate for its own days")
    void afterTransfer_perStayLines() {
        // Standard room Mon-Wed (2 days), moved on day 3 into a VIP room, today is day 5 (3 days there).
        LocalDate admitted = TODAY.minusDays(4);
        LocalDate moved = TODAY.minusDays(2);
        admission.setAdmissionDate(admitted);
        admission.setRoom(room(RoomType.TREATMENT_ROOM_VIP));
        admission.setRoomFee(Fee.VIP_ROOM_FEE);
        admission.getDepartmentTransfers().add(accepted(admitted, moved, Fee.STANDARD_ROOM_FEE,
                RoomType.TREATMENT_ROOM_STANDARD, Instant.now()));

        HospitalAdmissionInvoiceRequest invoice = service.getInvoicesOfHospitalAdmission(admission);

        List<InvoiceDetailsRequest> lines = invoice.details();
        assertThat(lines).hasSize(2);
        assertThat(lines.get(0).serviceName()).isEqualTo("Phòng điều trị thường");
        assertThat(lines.get(0).quantity()).isEqualByComparingTo("2");
        assertThat(lines.get(0).total()).isEqualByComparingTo(Fee.STANDARD_ROOM_FEE.multiply(BigDecimal.valueOf(2)));
        assertThat(lines.get(1).serviceName()).isEqualTo("Phòng dịch vụ");
        assertThat(lines.get(1).quantity()).isEqualByComparingTo("3");
        assertThat(lines.get(1).total()).isEqualByComparingTo(Fee.VIP_ROOM_FEE.multiply(BigDecimal.valueOf(3)));
        assertThat(invoice.provisionalFee()).isEqualByComparingTo(
                Fee.STANDARD_ROOM_FEE.multiply(BigDecimal.valueOf(2)).add(Fee.VIP_ROOM_FEE.multiply(BigDecimal.valueOf(3))));
    }

    @Test
    @DisplayName("A day is never billed twice: moved on the day of arrival means no line for the old room")
    void transferOnArrivalDay_noOldRoomLine() {
        admission.setAdmissionDate(TODAY);
        admission.setRoom(room(RoomType.TREATMENT_ROOM_VIP));
        admission.setRoomFee(Fee.VIP_ROOM_FEE);
        admission.getDepartmentTransfers().add(accepted(TODAY, TODAY, Fee.STANDARD_ROOM_FEE,
                RoomType.TREATMENT_ROOM_STANDARD, Instant.now()));

        HospitalAdmissionInvoiceRequest invoice = service.getInvoicesOfHospitalAdmission(admission);

        assertThat(invoice.details()).hasSize(1);
        assertThat(invoice.details().get(0).serviceName()).isEqualTo("Phòng dịch vụ");
        assertThat(invoice.details().get(0).quantity()).isEqualByComparingTo("1");
    }

    @Test
    @DisplayName("Two transfers give three stays, the current one counted from the last transfer")
    void twoTransfers_threeLines() {
        LocalDate admitted = TODAY.minusDays(6);
        LocalDate firstMove = TODAY.minusDays(4);
        LocalDate secondMove = TODAY.minusDays(1);
        admission.setAdmissionDate(admitted);
        admission.setRoom(room(RoomType.TREATMENT_ROOM_STANDARD));
        admission.setRoomFee(Fee.STANDARD_ROOM_FEE);
        // Added out of order on purpose: the bill must follow the time of the answers.
        admission.getDepartmentTransfers().add(accepted(firstMove, secondMove, Fee.VIP_ROOM_FEE,
                RoomType.TREATMENT_ROOM_VIP, Instant.now()));
        admission.getDepartmentTransfers().add(accepted(admitted, firstMove, Fee.STANDARD_ROOM_FEE,
                RoomType.TREATMENT_ROOM_STANDARD, Instant.now().minusSeconds(3600)));
        DepartmentTransfer rejected = new DepartmentTransfer();
        rejected.setState(DepartmentTransferState.REJECTED);
        admission.getDepartmentTransfers().add(rejected);

        HospitalAdmissionInvoiceRequest invoice = service.getInvoicesOfHospitalAdmission(admission);

        assertThat(invoice.details()).extracting(InvoiceDetailsRequest::quantity)
                .usingElementComparator(BigDecimal::compareTo)
                .containsExactly(BigDecimal.valueOf(2), BigDecimal.valueOf(3), BigDecimal.valueOf(2));
        assertThat(invoice.details()).extracting(InvoiceDetailsRequest::unitPrice)
                .usingElementComparator(BigDecimal::compareTo)
                .containsExactly(Fee.STANDARD_ROOM_FEE, Fee.VIP_ROOM_FEE, Fee.STANDARD_ROOM_FEE);
    }
}
