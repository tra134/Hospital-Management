package com.Hospital.api.modules.staff.service;

import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.examination.repository.MedicalTestRepository;
import com.Hospital.api.modules.inpatient.repository.HospitalAdmissionRepository;
import com.Hospital.api.modules.inpatient.service.impl.InpatientServicesImpl;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.payment.constant.PaymentType;
import com.Hospital.api.modules.payment.dto.response.BillDetailsResponse;
import com.Hospital.api.modules.payment.service.IPaymentServices;
import com.Hospital.api.modules.pharmacy.entity.Prescription;
import com.Hospital.api.modules.pharmacy.repository.PrescriptionRepository;
import com.Hospital.api.modules.staff.service.impl.CashierServicesImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CashierServiceTest {

    @Mock
    private MedicalTestRepository medicalTestRepository;
    @Mock
    private HospitalAdmissionRepository hospitalAdmissionRepository;
    @Mock
    private IPaymentServices paymentServices;
    @Mock
    private IAccountServices accountServices;
    @Mock
    private PrescriptionRepository prescriptionRepository;
    @Mock
    private InpatientServicesImpl inpatientServices;

    private CashierServicesImpl service() {
        return new CashierServicesImpl(medicalTestRepository, hospitalAdmissionRepository, paymentServices,
                accountServices, prescriptionRepository, inpatientServices);
    }

    private Prescription prescription(double cost) {
        PatientProfile profile = new PatientProfile();
        profile.setFullName("Nguyen Van A");
        MedicalExaminationRecord record = new MedicalExaminationRecord();
        record.setPatientProfile(profile);
        Prescription prescription = new Prescription();
        prescription.setPrescriptionId(UUID.randomUUID());
        prescription.setMedicalExaminationRecord(record);
        prescription.setTotalCost(cost);
        prescription.setCreatedAt(Instant.now());
        return prescription;
    }

    @Test
    @DisplayName("The cashier looks up a prescription by its RX code and sees the medicine total")
    void rxCode_details() {
        Prescription prescription = prescription(45000);
        when(prescriptionRepository.findByPrescriptionCodeAndDeletedIsFalse("ABC123"))
                .thenReturn(Optional.of(prescription));

        BillDetailsResponse response = service().getPaymentDetails("RXABC123");

        assertThat(response.paymentType()).isEqualTo(PaymentType.PRESCRIPTION);
        assertThat(response.amount()).isEqualByComparingTo("45000");
        assertThat(response.patientName()).isEqualTo("Nguyen Van A");
    }

    @Test
    @DisplayName("An unknown prescription code is not found")
    void rxCode_unknown() {
        when(prescriptionRepository.findByPrescriptionCodeAndDeletedIsFalse("NOPE"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().getPaymentDetails("RXNOPE")).isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("A dispensed prescription cannot be charged")
    void rxCode_dispensed() {
        Prescription prescription = prescription(45000);
        prescription.setPharmacist(new com.Hospital.api.modules.staff.entity.Pharmacist());
        when(prescriptionRepository.findByPrescriptionCodeAndDeletedIsFalse("ABC123"))
                .thenReturn(Optional.of(prescription));

        assertThatThrownBy(() -> service().getPaymentDetails("RXABC123")).isInstanceOf(BadRequestException.class);
    }
}
