package com.Hospital.api.modules.inpatient.service;

import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.util.DateCommon;
import com.Hospital.api.modules.examination.service.IMedicalTestServices;
import com.Hospital.api.modules.inpatient.constant.HospitalAdmissionState;
import com.Hospital.api.modules.inpatient.dto.request.CreateTreatmentMedicineRequest;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.inpatient.entity.HospitalizationDetail;
import com.Hospital.api.modules.inpatient.service.impl.InpatientServicesImpl;
import com.Hospital.api.modules.organization.service.IMedicalServiceServices;
import com.Hospital.api.modules.payment.service.IPaymentServices;
import com.Hospital.api.modules.pharmacy.service.IPrescriptionItemServices;
import com.Hospital.api.modules.pharmacy.service.IPrescriptionServices;
import com.Hospital.api.modules.schedule.repository.NurseScheduleRepository;
import com.Hospital.api.modules.staff.entity.Nurse;
import com.Hospital.api.modules.staff.service.IDoctorServices;
import com.Hospital.api.modules.staff.service.INurseServices;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InpatientServiceTest {

    @Mock
    private NurseScheduleRepository nurseScheduleRepository;
    @Mock
    private IHospitalAdmissionServices hospitalAdmissionServices;
    @Mock
    private INurseServices nurseServices;
    @Mock
    private IMedicalTestServices medicalTestServices;
    @Mock
    private IMedicalServiceServices medicalServiceServices;
    @Mock
    private IHospitalizationDetailServices hospitalizationDetailServices;
    @Mock
    private IDoctorServices doctorServices;
    @Mock
    private ITreatmentMedicineServices treatmentMedicineServices;
    @Mock
    private IPaymentServices paymentServices;
    @Mock
    private IDischargeServices dischargeServices;
    @Mock
    private IPrescriptionServices prescriptionServices;
    @Mock
    private IPrescriptionItemServices prescriptionItemServices;

    @InjectMocks
    private InpatientServicesImpl service;

    private final UUID id = UUID.randomUUID();
    private HospitalAdmission admission;

    @BeforeEach
    void setUp() {
        // Discharge fee paid, but the nurse has not confirmed the discharge yet.
        admission = new HospitalAdmission();
        admission.setState(HospitalAdmissionState.BEING_TREATED);
        admission.setPaidDischargeFee(true);
    }

    @Test
    @DisplayName("No test, medicine or discharge medicine can be added or removed after the discharge fee is paid")
    void paidDischarge_blocksCharges() {
        when(hospitalAdmissionServices.checkNursePermissionForHospitalAdmission("t", id)).thenReturn(admission);

        assertThatThrownBy(() -> service.createInpatientMedicalTest("t", id, null))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.deleteInpatientMedicalTest("t", id, UUID.randomUUID()))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.deleteTreatmentMedicine("t", id, UUID.randomUUID(), false))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.addDischargeMedicines("t", id, null))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.deleteDischargeMedicine("t", id, UUID.randomUUID()))
                .isInstanceOf(BadRequestException.class);
        verifyNoInteractions(medicalTestServices, treatmentMedicineServices, dischargeServices,
                prescriptionServices, prescriptionItemServices);
    }

    @Test
    @DisplayName("No treatment medicine can be added after the discharge fee is paid")
    void paidDischarge_blocksTreatmentMedicine() {
        LocalDate today = LocalDate.now(DateCommon.ZONE);
        Nurse nurse = new Nurse();
        HospitalizationDetail detail = new HospitalizationDetail();
        detail.setHospitalAdmission(admission);
        detail.setHospitalizationDate(today);
        when(nurseServices.getNurseByToken("t")).thenReturn(nurse);
        when(hospitalAdmissionServices.checkNursePermissionForHospitalAdmission(nurse, id)).thenReturn(admission);
        when(hospitalizationDetailServices.getDailyHospitalAdmissionDetails(nurse, admission, today)).thenReturn(detail);
        CreateTreatmentMedicineRequest request = mock(CreateTreatmentMedicineRequest.class);
        when(request.quantityPerTime()).thenReturn(BigDecimal.ONE);
        when(request.date()).thenReturn(today);

        assertThatThrownBy(() -> service.createTreatmentMedicine("t", id, request))
                .isInstanceOf(BadRequestException.class);
        verifyNoInteractions(treatmentMedicineServices);
    }
}
