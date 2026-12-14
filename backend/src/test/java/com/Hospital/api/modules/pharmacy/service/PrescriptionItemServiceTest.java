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
}
