package com.Hospital.api.modules.examination.dto.response;

import com.Hospital.api.common.constant.Gender;
import com.Hospital.api.modules.examination.constant.MedicalTestState;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.examination.entity.MedicalTest;
import com.Hospital.api.modules.organization.constant.RoomType;
import com.Hospital.api.modules.patient.entity.Patient;
import com.Hospital.api.modules.payment.constant.TransactionStatus;

import java.time.LocalDate;
import java.util.UUID;

/** One row of a laboratory room's work list. */
public record SearchMedicalTestResponse(
        UUID medicalTestId,
        String patientName,
        Gender patientGender,
        LocalDate patientDateOfBirth,
        String patientCode,
        String note,
        String serviceName,
        int queueNumber,
        MedicalTestState state,
        boolean paid
) {
    public static SearchMedicalTestResponse from(MedicalTest medicalTest) {
        // Outpatient tests hang off the examination record, inpatient ones off the admission.
        MedicalExaminationRecord record = medicalTest.getRoom().getRoomType() == RoomType.LABORATORY_ROOM_NORMAL
                ? medicalTest.getMedicalExaminationRecord()
                : medicalTest.getHospitalAdmission().getMedicalExaminationRecord();
        Patient patient = record.getPatient();

        return new SearchMedicalTestResponse(
                medicalTest.getMedicalTestId(),
                patient.getFullName(),
                patient.getGender(),
                patient.getDateOfBirth(),
                patient.getPatientCode(),
                medicalTest.getNote(),
                medicalTest.getMedicalService().getServiceName(),
                medicalTest.getQueueNumber(),
                medicalTest.getState(),
                medicalTest.getTransaction() != null
                        && medicalTest.getTransaction().getStatus() == TransactionStatus.SUCCESS
        );
    }
}
