package com.Hospital.api.modules.schedule.dto.response;

import com.Hospital.api.modules.schedule.constant.ScheduleSession;
import com.Hospital.api.modules.schedule.constant.ScheduleType;
import com.Hospital.api.modules.schedule.entity.NurseSchedule;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public record NurseScheduleItemResponse(
        UUID nurseScheduleId,
        UUID nurseId,
        String nurseName,
        Integer roomId,
        String roomName,
        LocalDate date,
        int dayOfWeek,
        ScheduleSession scheduleSession,
        ScheduleType scheduleType
) {
    public static NurseScheduleItemResponse from(NurseSchedule nurseSchedule) {
        return new NurseScheduleItemResponse(
                nurseSchedule.getNurseScheduleId(),
                Optional.ofNullable(nurseSchedule.getNurse())
                        .map(nurse -> nurse.getStaffId())
                        .orElse(null),
                nurseSchedule.getNurseName(),
                Optional.ofNullable(nurseSchedule.getRoom())
                        .map(room -> room.getRoomId())
                        .orElse(null),
                nurseSchedule.getRoomName(),
                nurseSchedule.getDate(),
                nurseSchedule.getDayOfWeek(),
                nurseSchedule.getScheduleSession(),
                nurseSchedule.getScheduleType()
        );
    }
}