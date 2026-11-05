package com.Hospital.api.modules.staff.service;

import com.Hospital.api.modules.staff.constant.NurseType;
import com.Hospital.api.modules.organization.constant.RoomType;
import com.Hospital.api.modules.schedule.constant.ScheduleSession;
import com.Hospital.api.modules.schedule.dto.request.CreateExamNurseScheduleRequest;
import com.Hospital.api.modules.schedule.dto.request.CreateInpatientNurseScheduleRequest;
import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.modules.organization.dto.response.RoomResponse;
import com.Hospital.api.modules.staff.dto.response.ActiveNurseResponse;
import com.Hospital.api.modules.schedule.dto.response.DateHasInpatientScheduleResponse;
import com.Hospital.api.modules.schedule.dto.response.ExaminationNurseScheduleResponse;
import com.Hospital.api.modules.schedule.dto.response.NurseDoctorScheduleItemResponse;
import com.Hospital.api.modules.schedule.dto.response.NurseScheduleItemResponse;
import com.Hospital.api.modules.staff.entity.Nurse;

import java.util.List;
import java.util.UUID;

public interface INurseServices {

    List<ActiveNurseResponse> getNursesNotInDepartment();

    boolean deleteHeadNurse(UUID staffId);

    Nurse getNurseById(UUID staffId);

    PaginationResponse<ActiveNurseResponse> getPaginationActiveNursesDepartment(
            String authorization,
            String search,
            NurseType nurseType,
            int page,
            int limit
    );

    List<RoomResponse> getRoomsDepartment(String authorization,
                                          RoomType roomType);

    List<NurseScheduleItemResponse> getNurseSchedules(String authorization,
                                                      Integer month,
                                                      Integer year);

    List<ExaminationNurseScheduleResponse> getExaminationRoomSchedules(String authorization,
                                                                       int roomId);

    boolean createExaminationRoomSchedules(String authorization,
                                           int roomId,
                                           CreateExamNurseScheduleRequest request);

    boolean createInpatientRoomSchedules(String authorization,
                                         int roomId,
                                         CreateInpatientNurseScheduleRequest request);


    DateHasInpatientScheduleResponse getInpatientRoomSchedules(
            String authorization,
            UUID nurseId,
            int roomId,
            int month,
            int year
    );

    List<NurseScheduleItemResponse> getInpatientRoomSchedulesByWeek(
            String authorization,
            int roomId,
            Integer week,
            Integer year,
            String name,
            List<ScheduleSession> scheduleSessions
    );


    List<NurseDoctorScheduleItemResponse> getTodayExaminationSchedules(String authorization);

    boolean deleteExaminationRoomSchedule(String authorization,
                                          UUID scheduleId);

    Nurse getNurseByToken(String token);

    boolean deleteAllNurseSchedule(String authorization,
                                   List<UUID> scheduleIds);
}