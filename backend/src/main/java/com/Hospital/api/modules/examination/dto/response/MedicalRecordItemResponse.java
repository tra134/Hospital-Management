package com.Hospital.api.modules.examination.dto.response;

import com.Hospital.api.modules.rating.dto.response.RatingResponse;
import java.time.LocalDate;
import com.Hospital.api.modules.staff.constant.Degree;
import com.Hospital.api.common.constant.Gender;
import com.Hospital.api.modules.schedule.constant.ScheduleSession;
import com.Hospital.api.modules.booking.entity.Booking;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.organization.entity.MedicalService;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.organization.entity.Room;
import com.Hospital.api.modules.schedule.entity.TimeSlot;
import com.Hospital.api.modules.address.entity.Ward;

import java.util.Optional;
import java.util.UUID;

public record MedicalRecordItemResponse(
        UUID bookingId,
        String bookingCode,
        UUID medicalRecordId,
        boolean status,
        int queueNumber,
        String roomArea,
        String roomName,
        String departmentName,
        Degree doctorDegree,
        String doctorName,
        String doctorAvatar,
        LocalDate date,
        ScheduleSession scheduleSession,
        double price,
        String patientName,
        Gender patientGender,
        LocalDate patientDateOfBirth,
        String patientProvince,
        String patientCode,
        int timeId,
        boolean cancelled,
        boolean refunded,
        RatingResponse rating
) {
    public static MedicalRecordItemResponse from(Booking booking) {
        TimeSlot timeSlot = booking.getTimeSlot();
        DoctorSchedule schedule = timeSlot != null ? timeSlot.getDoctorSchedule() : null;
        Doctor doctor = schedule != null ? schedule.getDoctor() : null;
        Room room = schedule != null ? schedule.getRoom() : null;
        MedicalService medicalService = schedule != null ? schedule.getMedicalService() : null;
        PatientProfile patientProfile = booking.getPatientProfile();

        return new MedicalRecordItemResponse(
                booking.getBookingId(),
                booking.getBookingCode(),
                booking.getMedicalExaminationRecord() != null
                        ? booking.getMedicalExaminationRecord().getMedicalExaminationRecordId()
                        : null,
                booking.getMedicalExaminationRecord() != null,
                booking.getQueueNumber(),
                room != null ? room.getDescription() : null,
                room != null ? room.getRoomName() : null,
                resolveDepartmentName(doctor),
                doctor != null ? doctor.getDegree() : null,
                doctor != null ? doctor.getFullName() : null,
                doctor != null ? doctor.getAvatar() : null,
                timeSlot != null ? timeSlot.getDate() : null,
                schedule != null ? schedule.getScheduleSession() : null,
                medicalService != null ? medicalService.getPrice() : 0,
                patientProfile != null ? patientProfile.getFullName() : null,
                patientProfile != null ? patientProfile.getGender() : null,
                patientProfile != null ? patientProfile.getDateOfBirth() : null,
                resolveProvinceName(patientProfile),
                (patientProfile != null && patientProfile.getPatient() != null)
                        ? patientProfile.getPatient().getPatientCode()
                        : null,
                timeSlot != null ? timeSlot.getTimeId() : 0,
                booking.isCancelled(),
                booking.getRefundedTransactionId() != null,
                RatingResponse.from(booking) // adjust if RatingResponse still uses a constructor
        );
    }

    private static String resolveDepartmentName(Doctor doctor) {
        return Optional.ofNullable(doctor)
                .map(d -> d.getDepartment())
                .map(department -> department.getDepartmentName())
                .orElse(null);
    }

    private static String resolveProvinceName(PatientProfile patientProfile) {
        return Optional.ofNullable(patientProfile)
                .map(p -> p.getWard())
                .map(Ward::getDistrict)
                .map(district -> district.getProvince())
                .map(province -> province.getProvinceName())
                .orElse(null);
    }
}