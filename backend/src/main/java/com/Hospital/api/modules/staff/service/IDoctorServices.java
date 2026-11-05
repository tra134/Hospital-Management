package com.Hospital.api.modules.staff.service;

import com.Hospital.api.modules.staff.constant.Degree;
import com.Hospital.api.modules.staff.dto.response.DoctorItemResponse;
import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.modules.statistics.dto.response.BookingStatisticsResponse;
import com.Hospital.api.modules.staff.dto.response.FilteredActiveDoctorsResponse;
import com.Hospital.api.modules.statistics.dto.response.PatientStatisticsResponse;
import com.Hospital.api.modules.statistics.dto.response.RatingStatisticsResponse;
import com.Hospital.api.modules.staff.dto.response.HeadDoctorResponse;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.staff.entity.Doctor;

import javax.print.Doc;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface IDoctorServices {

    boolean deleteHeadDoctor(UUID staffId);

    Doctor getDoctorById(UUID staffId);

    List<Doctor> getDoctorNotInDepartment();

    Doctor getDoctorByToken(String token);

    FilteredActiveDoctorsResponse getPaginationActiveDoctorsDepartment(
            String authorization,
            String search,
            int page,
            int limit
    );

    PaginationResponse<DoctorItemResponse> getMedicalExaminationDoctors(
            String fullName,
            Integer departmentId,
            Degree degree,
            int page,
            int limit
    );

    Doctor findHeadDoctor(Department department);

    List<HeadDoctorResponse> getAllHeadDoctors();

    PatientStatisticsResponse getPatientStatistics(LocalDate startDate,
                                                   LocalDate endDate,
                                                   UUID staffId);

    RatingStatisticsResponse getReviews(UUID staffId);

    List<Doctor> getDoctorsByDepartment(Department department);
}