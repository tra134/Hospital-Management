package com.Hospital.api.modules.schedule.dto.response;

import com.Hospital.api.modules.schedule.constant.ScheduleSession;
import com.Hospital.api.modules.schedule.constant.ScheduleType;
import com.Hospital.api.modules.schedule.entity.NurseSchedule;

import java.util.Optional;
import java.util.UUID;

public record ExaminationNurseScheduleResponse(
        UUID nurseScheduleId,
        UUID nurseId,
        String nurseName,
        int dayOfWeek,
        Integer roomId,
        String roomName,
        ScheduleSession scheduleSession,
        ScheduleType scheduleType
) {
    public static ExaminationNurseScheduleResponse from(NurseSchedule nurseSchedule) {
        return new ExaminationNurseScheduleResponse(
                nurseSchedule.getNurseScheduleId(),
                Optional.ofNullable(nurseSchedule.getNurse())
                        .map(nurse -> nurse.getStaffId())
                        .orElse(null),
                nurseSchedule.getNurseName(),
                nurseSchedule.getDayOfWeek(),
                Optional.ofNullable(nurseSchedule.getRoom())
                        .map(room -> room.getRoomId())
                        .orElse(null),
                nurseSchedule.getRoomName(),
                nurseSchedule.getScheduleSession(),
                nurseSchedule.getScheduleType()
        );
    }
}