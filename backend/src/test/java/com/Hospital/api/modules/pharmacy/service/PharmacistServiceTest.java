package com.Hospital.api.modules.pharmacy.service;

import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.examination.constant.MedicalExamState;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.pharmacy.dto.response.PharmacistPrescriptionResponse;
import com.Hospital.api.modules.pharmacy.entity.Medicine;
import com.Hospital.api.modules.pharmacy.entity.Prescription;
import com.Hospital.api.modules.pharmacy.entity.PrescriptionItem;
import com.Hospital.api.modules.pharmacy.repository.MedicineRepository;
import com.Hospital.api.modules.pharmacy.repository.PrescriptionItemRepository;
import com.Hospital.api.modules.pharmacy.repository.PrescriptionRepository;
import com.Hospital.api.modules.pharmacy.service.impl.PharmacistServicesImpl;
import com.Hospital.api.modules.staff.entity.Cashier;
import com.Hospital.api.modules.staff.entity.Pharmacist;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PharmacistServiceTest {

    @Mock
    private PrescriptionRepository prescriptionRepository;
    @Mock
    private PrescriptionItemRepository prescriptionItemRepository;
    @Mock
    private MedicineRepository medicineRepository;
    @Mock
    private IAccountServices accountServices;

    @InjectMocks
    private PharmacistServicesImpl service;

    private Pharmacist pharmacist;
    private Prescription prescription;
    private MedicalExaminationRecord record;
    private Medicine medicine;
    private PrescriptionItem item;

    @BeforeEach
    void setUp() {
        pharmacist = new Pharmacist();
        pharmacist.setStaffId(UUID.randomUUID());
        pharmacist.setFullName("Pharmacist A");

        record = new MedicalExaminationRecord();
        record.setState(MedicalExamState.DONE);

        prescription = new Prescription();
        prescription.setPrescriptionId(UUID.randomUUID());
        prescription.setPrescriptionCode("ABC123");
        prescription.setMedicalExaminationRecord(record);

        medicine = new Medicine();
        medicine.setMedicineId(7);
        medicine.setMedicineName("Paracetamol");
        medicine.setQuantity(10);

        item = new PrescriptionItem();
        item.setPrescriptionItemId(UUID.randomUUID());
        item.setMedicine(medicine);
        item.setQuantity(4);
        item.setTotalCost(BigDecimal.valueOf(4000));
    }

    private void givenPharmacistToken() {
        Account account = new Account();
        account.setStaff(pharmacist);
        when(accountServices.findAccountByToken("Bearer t")).thenReturn(account);
    }

    private void givenPrescription() {
        when(prescriptionRepository.findById(prescription.getPrescriptionId())).thenReturn(Optional.of(prescription));
    }

    // Dispensing reads the prescription and the medicines under a row lock.
    private void givenLockedPrescription() {
        when(prescriptionRepository.findByIdForUpdate(prescription.getPrescriptionId()))
                .thenReturn(Optional.of(prescription));
    }

    private void givenLockedMedicine(Medicine locked) {
        when(medicineRepository.findByIdForUpdate(locked.getMedicineId())).thenReturn(Optional.of(locked));
    }

    @Test
    @DisplayName("getPendingPrescriptions uses 1-based pages, asks only for DONE examinations, and maps items")
    void getPendingPrescriptions_mapsPage() {
        when(prescriptionRepository.findPendingForDispense(eq(MedicalExamState.DONE), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(prescription)));
        when(prescriptionItemRepository.findByPrescriptionAndDeletedIsFalse(prescription)).thenReturn(List.of(item));

        PaginationResponse<PharmacistPrescriptionResponse> response = service.getPendingPrescriptions(0, 0);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(prescriptionRepository).findPendingForDispense(eq(MedicalExamState.DONE), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isZero();
        assertThat(captor.getValue().getPageSize()).isEqualTo(1);
        assertThat(response.page()).isEqualTo(1);
        assertThat(response.items()).hasSize(1);
        PharmacistPrescriptionResponse first = response.items().get(0);
        assertThat(first.prescriptionCode()).isEqualTo("ABC123");
        assertThat(first.dispensed()).isFalse();
        assertThat(first.items().get(0).medicineName()).isEqualTo("Paracetamol");
        assertThat(first.items().get(0).stock()).isEqualTo(10);
    }

    @Test
    @DisplayName("getPrescription throws NotFound for a deleted prescription")
    void getPrescription_deleted_throws() {
        prescription.setDeleted(true);
        givenPrescription();

        assertThatThrownBy(() -> service.getPrescription(prescription.getPrescriptionId()))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("dispensePrescription subtracts stock and records the pharmacist")
    void dispensePrescription_success() {
        givenPharmacistToken();
        givenLockedPrescription();
        givenLockedMedicine(medicine);
        when(prescriptionItemRepository.findByPrescriptionAndDeletedIsFalse(prescription)).thenReturn(List.of(item));

        PharmacistPrescriptionResponse response = service.dispensePrescription("Bearer t", prescription.getPrescriptionId());

        assertThat(medicine.getQuantity()).isEqualTo(6);
        verify(medicineRepository).save(medicine);
        assertThat(prescription.getPharmacist()).isSameAs(pharmacist);
        verify(prescriptionRepository).save(prescription);
        assertThat(response.dispensed()).isTrue();
        assertThat(response.pharmacistName()).isEqualTo("Pharmacist A");
    }

    @Test
    @DisplayName("dispensePrescription rejects a prescription that was already dispensed")
    void dispensePrescription_alreadyDispensed_throws() {
        givenPharmacistToken();
        prescription.setPharmacist(new Pharmacist());
        givenLockedPrescription();

        assertThatThrownBy(() -> service.dispensePrescription("Bearer t", prescription.getPrescriptionId()))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Prescription has been dispensed");
        verify(prescriptionRepository, never()).save(any());
    }

    @Test
    @DisplayName("dispensePrescription rejects an examination that is not completed")
    void dispensePrescription_examNotDone_throws() {
        givenPharmacistToken();
        record.setState(MedicalExamState.PROCESSING);
        givenLockedPrescription();

        assertThatThrownBy(() -> service.dispensePrescription("Bearer t", prescription.getPrescriptionId()))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Medical examination is not completed");
    }

    @Test
    @DisplayName("dispensePrescription rejects an empty prescription")
    void dispensePrescription_noItems_throws() {
        givenPharmacistToken();
        givenLockedPrescription();
        when(prescriptionItemRepository.findByPrescriptionAndDeletedIsFalse(prescription)).thenReturn(List.of());

        assertThatThrownBy(() -> service.dispensePrescription("Bearer t", prescription.getPrescriptionId()))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Prescription has no medicine");
    }

    @Test
    @DisplayName("dispensePrescription changes no stock when one medicine is short")
    void dispensePrescription_notEnoughStock_changesNothing() {
        givenPharmacistToken();
        givenLockedPrescription();
        givenLockedMedicine(medicine);
        Medicine shortMedicine = new Medicine();
        shortMedicine.setMedicineId(8);
        givenLockedMedicine(shortMedicine);
        shortMedicine.setMedicineName("Amoxicillin");
        shortMedicine.setQuantity(1);
        PrescriptionItem shortItem = new PrescriptionItem();
        shortItem.setMedicine(shortMedicine);
        shortItem.setQuantity(2);
        when(prescriptionItemRepository.findByPrescriptionAndDeletedIsFalse(prescription))
                .thenReturn(List.of(item, shortItem));

        assertThatThrownBy(() -> service.dispensePrescription("Bearer t", prescription.getPrescriptionId()))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Not enough stock for Amoxicillin");
        assertThat(medicine.getQuantity()).isEqualTo(10);
        verify(medicineRepository, never()).save(any());
        assertThat(prescription.getPharmacist()).isNull();
    }

    @Test
    @DisplayName("dispensePrescription rejects a staff account that is not a pharmacist")
    void dispensePrescription_notPharmacist_throws() {
        Account account = new Account();
        account.setStaff(new Cashier());
        when(accountServices.findAccountByToken("Bearer t")).thenReturn(account);

        assertThatThrownBy(() -> service.dispensePrescription("Bearer t", prescription.getPrescriptionId()))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Pharmacist not found");
    }

    @Test
    @DisplayName("dispensePrescription totals two lines of one medicine against the locked stock")
    void dispensePrescription_sameMedicineTwice_totalledAgainstStock() {
        givenPharmacistToken();
        givenLockedPrescription();
        givenLockedMedicine(medicine);
        PrescriptionItem second = new PrescriptionItem();
        second.setMedicine(medicine);
        second.setQuantity(7);
        when(prescriptionItemRepository.findByPrescriptionAndDeletedIsFalse(prescription))
                .thenReturn(List.of(item, second));

        // 4 + 7 = 11 is more than the 10 in stock, though each line alone would fit.
        assertThatThrownBy(() -> service.dispensePrescription("Bearer t", prescription.getPrescriptionId()))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Not enough stock for Paracetamol");
        assertThat(medicine.getQuantity()).isEqualTo(10);
        verify(medicineRepository, never()).save(any());
    }

    @Test
    @DisplayName("dispensePrescription locks the medicines in id order, so two dispenses cannot deadlock")
    void dispensePrescription_locksMedicinesInIdOrder() {
        givenPharmacistToken();
        givenLockedPrescription();
        Medicine low = new Medicine();
        low.setMedicineId(3);
        low.setQuantity(5);
        PrescriptionItem lowItem = new PrescriptionItem();
        lowItem.setMedicine(low);
        lowItem.setQuantity(1);
        givenLockedMedicine(medicine);
        givenLockedMedicine(low);
        // The prescription lists the higher id first.
        when(prescriptionItemRepository.findByPrescriptionAndDeletedIsFalse(prescription))
                .thenReturn(List.of(item, lowItem));

        service.dispensePrescription("Bearer t", prescription.getPrescriptionId());

        org.mockito.InOrder order = org.mockito.Mockito.inOrder(medicineRepository);
        order.verify(medicineRepository).findByIdForUpdate(3);
        order.verify(medicineRepository).findByIdForUpdate(7);
        assertThat(medicine.getQuantity()).isEqualTo(6);
        assertThat(low.getQuantity()).isEqualTo(4);
    }

    @Test
    @DisplayName("dispensePrescription never reads the prescription without the lock")
    void dispensePrescription_usesLockedRead() {
        givenPharmacistToken();
        when(prescriptionRepository.findByIdForUpdate(prescription.getPrescriptionId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.dispensePrescription("Bearer t", prescription.getPrescriptionId()))
                .isInstanceOf(NotFoundException.class);
        verify(prescriptionRepository, never()).findById(any());
    }

    @Test
    @DisplayName("An outpatient prescription with a cost is not dispensed before it is paid")
    void dispense_unpaid_rejected() {
        givenPharmacistToken();
        givenLockedPrescription();
        prescription.setTotalCost(4000);

        assertThatThrownBy(() -> service.dispensePrescription("Bearer t", prescription.getPrescriptionId()))
                .isInstanceOf(BadRequestException.class).hasMessageContaining("not been paid");
        verify(medicineRepository, never()).save(any());
        verify(prescriptionRepository, never()).save(any());
    }

    @Test
    @DisplayName("A pending or failed payment does not count as paid")
    void dispense_pendingPayment_rejected() {
        givenPharmacistToken();
        givenLockedPrescription();
        prescription.setTotalCost(4000);
        com.Hospital.api.modules.payment.entity.Transaction pending = new com.Hospital.api.modules.payment.entity.Transaction();
        pending.setStatus(com.Hospital.api.modules.payment.constant.TransactionStatus.PENDING);
        prescription.setTransaction(pending);

        assertThatThrownBy(() -> service.dispensePrescription("Bearer t", prescription.getPrescriptionId()))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("A paid outpatient prescription is dispensed")
    void dispense_paid_ok() {
        givenPharmacistToken();
        givenLockedPrescription();
        givenLockedMedicine(medicine);
        prescription.setTotalCost(4000);
        com.Hospital.api.modules.payment.entity.Transaction paid = new com.Hospital.api.modules.payment.entity.Transaction();
        paid.setStatus(com.Hospital.api.modules.payment.constant.TransactionStatus.SUCCESS);
        prescription.setTransaction(paid);
        when(prescriptionItemRepository.findByPrescriptionAndDeletedIsFalse(prescription)).thenReturn(List.of(item));

        service.dispensePrescription("Bearer t", prescription.getPrescriptionId());

        assertThat(prescription.getPharmacist()).isSameAs(pharmacist);
        assertThat(medicine.getQuantity()).isEqualTo(6);
    }

    @Test
    @DisplayName("A prescription without a medical examination (inpatient) needs no outpatient payment")
    void dispense_inpatientPrescription_noPaymentNeeded() {
        givenPharmacistToken();
        givenLockedPrescription();
        givenLockedMedicine(medicine);
        prescription.setMedicalExaminationRecord(null);
        prescription.setTotalCost(4000);
        when(prescriptionItemRepository.findByPrescriptionAndDeletedIsFalse(prescription)).thenReturn(List.of(item));

        service.dispensePrescription("Bearer t", prescription.getPrescriptionId());

        assertThat(prescription.getPharmacist()).isSameAs(pharmacist);
    }
}
