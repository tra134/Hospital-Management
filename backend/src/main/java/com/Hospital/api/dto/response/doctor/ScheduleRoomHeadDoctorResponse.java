package com.Hospital.api.dto.response.doctor;

import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.organization.entity.Room;
import lombok.Builder;

import java.util.List;

@Builder
public record ScheduleRoomHeadDoctorResponse(
        Doctor headDoctor,
        List<Room> rooms
) {
}
