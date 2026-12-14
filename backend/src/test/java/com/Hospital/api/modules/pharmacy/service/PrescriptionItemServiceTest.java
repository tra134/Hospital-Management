package com.Hospital.api.modules.pharmacy.service;

import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.modules.pharmacy.entity.Prescription;
import com.Hospital.api.modules.pharmacy.repository.MedicineRepository;
import com.Hospital.api.modules.pharmacy.repository.PrescriptionItemRepository;
import com.Hospital.api.modules.pharmacy.service.impl.PrescriptionItemServicesImpl;
import com.Hospital.api.modules.staff.entity.Pharmacist;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class PrescriptionItemServiceTest {

    @Mock
    private IPrescriptionServices prescriptionServices;
    @Mock
    private PrescriptionItemRepository prescriptionItemRepository;
    @Mock
    private MedicineRepository medicineRepository;

    @InjectMocks
    private PrescriptionItemServicesImpl service;

    @Test
    @DisplayName("Medicines cannot be added to or removed from a dispensed prescription")
    void dispensed_blocksChanges() {
        Prescription prescription = new Prescription();
        prescription.setPharmacist(new Pharmacist());

        assertThatThrownBy(() -> service.addMedicineToPrescription(prescription, null))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.deleteMedicineFromPrescription(prescription, UUID.randomUUID()))
                .isInstanceOf(BadRequestException.class);
        verifyNoInteractions(medicineRepository, prescriptionItemRepository, prescriptionServices);
    }

    @Test
    @DisplayName("A prescription whose payment succeeded cannot be edited (error code 10075)")
    void paid_blocksChanges() {
        Prescription prescription = new Prescription();
        com.Hospital.api.modules.payment.entity.Transaction paid = new com.Hospital.api.modules.payment.entity.Transaction();
        paid.setStatus(com.Hospital.api.modules.payment.constant.TransactionStatus.SUCCESS);
        prescription.setTransaction(paid);

        assertThatThrownBy(() -> service.addMedicineToPrescription(prescription, null))
                .isInstanceOf(BadRequestException.class)
                .satisfies(e -> org.assertj.core.api.Assertions.assertThat(((BadRequestException) e).getStatusCode())
                        .isEqualTo(10075));
        assertThatThrownBy(() -> service.deleteMedicineFromPrescription(prescription, UUID.randomUUID()))
                .isInstanceOf(BadRequestException.class);
        verifyNoInteractions(medicineRepository, prescriptionItemRepository, prescriptionServices);
    }
}
