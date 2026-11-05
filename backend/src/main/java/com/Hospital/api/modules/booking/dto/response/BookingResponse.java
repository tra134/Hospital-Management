package com.Hospital.api.modules.booking.dto.response;

import com.Hospital.api.modules.booking.dto.response.BookingInfoResponse;
import com.Hospital.api.modules.schedule.dto.response.DoctorScheduleRoomResponse;
import com.Hospital.api.modules.examination.dto.response.MedicalRecordResponse;
import com.Hospital.api.modules.patient.dto.response.PatientProfileResponse;
import com.Hospital.api.modules.booking.entity.Booking;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;

import java.util.List;

public record BookingResponse(
        BookingInfoResponse booking,
        PatientProfileResponse patientProfile,
        DoctorScheduleRoomResponse doctorSchedule,
        MedicalRecordResponse medicalRecord
) {
    public static BookingResponse from(
            Booking booking,
            PatientProfileResponse patientProfile,
            DoctorScheduleRoomResponse doctorSchedule
    ) {
        MedicalExaminationRecord record = booking.getMedicalExaminationRecord();

        return new BookingResponse(
                BookingInfoResponse.from(booking),
                patientProfile,
                doctorSchedule,
                record != null ? MedicalRecordResponse.from(record, List.of()) : null
        );
    }
}