package com.Hospital.api.modules.schedule.dto.response;

import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.organization.entity.Room;
import lombok.Builder;

import java.util.List;

@Builder
public record HeadDoctorRoomsResponse(
        Doctor headDoctor,
        List<Room> rooms
) {
}
