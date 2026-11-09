package com.Hospital.api.modules.pharmacy.service;

import com.Hospital.api.modules.pharmacy.dto.request.MedicineReminderRequest;
import com.Hospital.api.modules.pharmacy.dto.response.MedicineReminderHistoryResponse;
import com.Hospital.api.modules.pharmacy.dto.response.MedicineReminderResponse;
import com.Hospital.api.modules.pharmacy.dto.response.PrescriptionDetailForReminderResponse;
import com.Hospital.api.modules.pharmacy.dto.response.PrescriptionResponse;
import com.Hospital.api.modules.pharmacy.entity.MedicineReminder;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface IMedicineReminderServices {
    MedicineReminder patientCreateMedicineReminder(String token, MedicineReminderRequest request);

    MedicineReminder patientUpdateMedicineReminder(String token, UUID reminderId, MedicineReminderRequest request);

    List<MedicineReminderResponse> patientGetMedicineReminders(String token, LocalDate date);

    void checkAndSendMedicineReminder();

    boolean confirmReceivedMedicineReminder(UUID reminderId, UUID confirmId);

    List<PrescriptionResponse> searchPrescription(
            String token,
            UUID patientProfileId,
            LocalDate fromDate,
            LocalDate toDate
    );

    PrescriptionDetailForReminderResponse getReminderPrescription(
            String token,
            UUID prescriptionId,
            UUID patientProfileId
    );

    boolean deleteMedicineReminderDetails(
            String token,
            UUID medicineReminderId,
            UUID medicineReminderDetailId,
            String type
    );

    boolean deleteMedicineReminder(String token, UUID medicineReminderId);

    List<PrescriptionResponse> searchPrescriptionByCode(
            String token,
            UUID patientProfileId,
            String prescriptionCode
    );

    List<MedicineReminderHistoryResponse> getMedicineReminderHistory(String token);
}
