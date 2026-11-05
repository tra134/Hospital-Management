package com.Hospital.api.modules.schedule.dto.response;

import java.time.LocalDate;
import com.Hospital.api.modules.staff.constant.Degree;
import com.Hospital.api.common.constant.Gender;
import com.Hospital.api.modules.schedule.constant.ScheduleSession;
import com.Hospital.api.modules.schedule.constant.ScheduleType;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.organization.entity.MedicalService;
import com.Hospital.api.modules.organization.entity.Room;

import java.util.Optional;
import java.util.UUID;

public record DoctorScheduleRoomResponse(
        UUID doctorScheduleId,
        ScheduleSession scheduleSession,
        ScheduleType scheduleType,
        int dayOfWeek,
        String doctorName,
        Gender doctorGender,
        Degree doctorDegree,
        double price,
        String departmentName,
        String serviceName,
        String roomName,
        String phoneNumber,
        String identityNumber,
        int queueNumber,
        long numberOfBookings,
        int slot,
        LocalDate date
) {
    public static DoctorScheduleRoomResponse from(DoctorSchedule schedule,
                                                  long numberOfBookings) {
        Doctor doctor = schedule.getDoctor();
        MedicalService service = schedule.getMedicalService();
        Room room = schedule.getRoom();


        return new DoctorScheduleRoomResponse(
                schedule.getDoctorScheduleId(),
                schedule.getScheduleSession(),
                schedule.getScheduleType(),
                schedule.getDayOfWeek(),
                Optional.ofNullable(doctor).map(d -> d.getFullName()).orElse(null),
                Optional.ofNullable(doctor).map(d -> d.getGender()).orElse(null),
                Optional.ofNullable(doctor).map(d -> d.getDegree()).orElse(null),
                service != null ? service.getPrice() : 0,
                resolveDepartmentName(doctor),
                Optional.ofNullable(service).map(s -> s.getServiceName()).orElse(null),
                Optional.ofNullable(room).map(r -> r.getRoomName()).orElse(null),
                Optional.ofNullable(doctor).map(d -> d.getPhoneNumber()).orElse(null),
                Optional.ofNullable(doctor).map(d -> d.getIdentityNumber()).orElse(null),
                schedule.getQueueNumber(),
                numberOfBookings,
                schedule.getSlot(),
                schedule.getDate()
        );
    }

    private static String resolveDepartmentName(Doctor doctor) {
        return Optional.ofNullable(doctor)
                .map(Doctor::getDepartment)
                .map(department -> department.getDepartmentName())
                .orElse(null);
    }
}