package com.Hospital.api.services;

import com.Hospital.api.dto.response.doctor.DoctorScheduleItemResponse;
import com.Hospital.api.dto.response.doctor.DoctorScheduleListsResponse;
import com.Hospital.api.dto.response.doctor.InvalidDateResponse;
import com.Hospital.api.constant.MedicalExamState;
import com.Hospital.api.dto.request.headdoctor.CreateDoctorScheduleRequest;
import com.Hospital.api.dto.request.headdoctor.UpdateDoctorScheduleRequest;
import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.modules.staff.dto.response.ActiveDoctorResponse;
import com.Hospital.api.dto.response.admin.DoctorScheduleRoomResponse;
import com.Hospital.api.dto.response.ScheduleRoomHeadDoctorResponse;
import com.Hospital.api.dto.response.nurse.QueueBookingResponse;
import com.Hospital.api.entity.DoctorSchedule;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface IScheduleDoctorServices {
    List<DoctorSchedule> createDoctorSchedule(
            String authorization,
            CreateDoctorScheduleRequest doctorSchedule
    );

    DoctorSchedule getDoctorScheduleByIdForBooking(UUID doctorScheduleId);

    DoctorSchedule getDoctorScheduleByTimeSlotId(String timeSlotId);

    List<DoctorScheduleRoomResponse> getDoctorSchedulesByRoomAndDateAdmin(int roomId,
                                                                          LocalDate date);

    List<DoctorScheduleRoomResponse> getDoctorSchedulesByDoctorAndDateAdmin(UUID staffId,
                                                                            LocalDate date);

    QueueBookingResponse increaseQueueNumber(UUID doctorScheduleId);

    QueueBookingResponse getQueueNumber(UUID doctorScheduleId);

    ScheduleRoomHeadDoctorResponse getScheduleHeadDoctor(
            String authorization,
            int roomId,
            LocalDate date
    );

    InvalidDateResponse getInvalidExaminationDateSchedule(
            String authorization,
            int roomId,
            UUID doctorId
    );

    InvalidDateResponse getInvalidTreatmentDateSchedule(
            String authorization,
            int roomId,
            UUID doctorId
    );

    List<DoctorScheduleRoomResponse> getDoctorSchedulesByDepartmentId(Integer departmentId);

    List<DoctorScheduleItemResponse> getTodayDoctorSchedules(String authorization);

    PaginationResponse searchMedicalExaminationRecord(
            String authorization,
            UUID doctorScheduleId,
            String patientName,
            MedicalExamState state,
            int page,
            int size
    );

    Map<String, String> countMedicalExaminationRecord(String authorization,
                                                      UUID doctorScheduleId);

    DoctorScheduleListsResponse getDoctorTimeTable(String authorization);

    boolean deleteDoctorSchedule(
            String authorization,
            UUID doctorScheduleId
    );

    List<LocalDate> getDateHasSchedule(
            String authorization,
            int roomId
    );

    List<LocalDate> getDateHasDoctorSchedule(UUID staffId);

    List<LocalDate> getDateHasDoctorScheduleRoom(int roomId);

    List<ActiveDoctorResponse> getActiveDoctorsInDepartment(String authorization);

    List<ActiveDoctorResponse> getDoctorsInDepartmentHasNoScheduleOnDate(
            String authorization,
            UUID scheduleId,
            UUID staffId,
            boolean isExamination
    );

    DoctorSchedule updateDoctorSchedule(
            String authorization,
            UUID doctorScheduleId,
            UpdateDoctorScheduleRequest request
    );

    DoctorSchedule getDoctorScheduleById(UUID doctorScheduleId);

    DoctorSchedule getDoctorScheduleByIdForAccept(UUID doctorScheduleId);
}