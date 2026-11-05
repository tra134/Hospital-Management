package com.Hospital.api.modules.examination.dto.response;

import com.Hospital.api.modules.examination.entity.MedicalTest;
import com.Hospital.api.modules.organization.entity.Room;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record DoctorMedicalTestResponse(
        String serviceName,
        String note,
        LocalDate date,
        Instant createdDate,
        BigDecimal price,
        String resultUrl,
        String testResult,
        int queueNumber,
        UUID medicalTestId,
        String medicalTestCode,
        Integer roomId,
        String roomName,
        String roomDescription
) {
    public static DoctorMedicalTestResponse from(MedicalTest medicalTest) {
        Room room = medicalTest.getRoom();

        return new DoctorMedicalTestResponse(
                medicalTest.getMedicalService().getServiceName(),
                medicalTest.getNote(),
                medicalTest.getDate(),
                medicalTest.getCreatedDate(),
                medicalTest.getPrice(),
                medicalTest.getResultFileUrl(),
                medicalTest.getTestResult(),
                medicalTest.getQueueNumber(),
                medicalTest.getMedicalTestId(),
                medicalTest.getMedicalTestCode(),
                room != null ? room.getRoomId() : null,
                room != null ? room.getRoomName() : null,
                room != null ? room.getDescription() : null
        );
    }
}