package com.Hospital.api.services;

import com.Hospital.api.constant.Degree;
import com.Hospital.api.dto.response.PaginationResponse;
import com.Hospital.api.dto.response.doctor.HeadDoctorResponse;
import com.Hospital.api.entity.Department;
import com.Hospital.api.entity.Doctor;

import java.util.List;
import java.util.UUID;

public interface IDoctorServices {
    boolean deleteHeadDoctor(UUID staffId);

    Doctor getDoctorById(UUID staffId);

    List<Doctor> getDoctorNotInDepartment();

    Doctor getDoctorByToken(String token);

    // TODO: uncomment when DTOs are created
    // FilteredActiveDoctorsResponse getPaginationActiveDoctorsDepartment(...);

    PaginationResponse getMedicalExaminationDoctors(
            String fullName,
            Integer departmentId,
            Degree degree,
            int page,
            int limit
    );

    Doctor findHeadDoctor(Department department);

    List<HeadDoctorResponse> getAllHeadDoctors();

    // TODO: uncomment when DTOs are created
    // PatientStatisticsResponse getPatientStatistics(...);
    // RatingStatisticsResponse getReviews(...);

    List<Doctor> getDoctorsByDepartment(Department department);
}
