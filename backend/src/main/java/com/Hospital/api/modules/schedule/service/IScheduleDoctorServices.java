package com.Hospital.api.modules.schedule.service;

import com.Hospital.api.modules.schedule.dto.response.DoctorScheduleItemResponse;
import com.Hospital.api.modules.schedule.dto.response.DoctorScheduleListsResponse;
import com.Hospital.api.modules.schedule.dto.response.InvalidDateResponse;
import com.Hospital.api.modules.examination.constant.MedicalExamState;
import com.Hospital.api.modules.schedule.dto.request.CreateDoctorScheduleRequest;
import com.Hospital.api.modules.schedule.dto.request.UpdateDoctorScheduleRequest;
import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.modules.staff.dto.response.ActiveDoctorResponse;
import com.Hospital.api.modules.schedule.dto.response.DoctorScheduleRoomResponse;
import com.Hospital.api.modules.schedule.dto.response.ScheduleRoomHeadDoctorResponse;
import com.Hospital.api.modules.booking.dto.response.QueueBookingResponse;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.staff.entity.Doctor;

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

    DoctorSchedule doctorGetScheduleById(String authorization, UUID doctorScheduleId);

    /** Same, for a doctor the caller has already loaded from the token. */
    DoctorSchedule doctorGetScheduleById(Doctor doctor, UUID doctorScheduleId);
}