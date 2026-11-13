package com.Hospital.api.modules.schedule.dto.response;

import java.time.LocalDate;
import com.Hospital.api.modules.schedule.constant.ScheduleSession;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.schedule.entity.TimeSlot;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public record DoctorScheduleItemResponse(
        UUID doctorScheduleId,
        String roomName,
        String serviceName,
        LocalDate date,
        ScheduleSession scheduleSession,
        List<TimeSlotItem> timeSlots
) {
    public record TimeSlotItem(
            String timeSlotId,
            int timeId,
            int maxSlot,
            int currentSlot
    ) {
        static TimeSlotItem from(TimeSlot timeSlot) {
            return new TimeSlotItem(
                    timeSlot.getTimeSlotId(),
                    timeSlot.getTimeId(),
                    timeSlot.getMaxSlot(),
                    timeSlot.getCurrentSlot()
            );
        }
    }

    public static DoctorScheduleItemResponse from(DoctorSchedule doctorSchedule) {
        return new DoctorScheduleItemResponse(
                doctorSchedule.getDoctorScheduleId(),
                Optional.ofNullable(doctorSchedule.getRoom())
                        .map(room -> room.getRoomName())
                        .orElse(null),
                Optional.ofNullable(doctorSchedule.getMedicalService())
                        .map(service -> service.getServiceName())
                        .orElse(null),
                doctorSchedule.getDate(),
                doctorSchedule.getScheduleSession(),
                doctorSchedule.getTimeSlots().stream()
                        .filter(timeSlot -> !timeSlot.isDeleted())
                        .sorted(Comparator.comparingInt(TimeSlot::getTimeId))
                        .map(TimeSlotItem::from)
                        .toList()
        );
    }
}
