package com.Hospital.api.services;

import com.Hospital.api.dto.request.admin.CreateDepartmentRequest;
import com.Hospital.api.dto.request.admin.UpdateDepartmentRequest;
import com.Hospital.api.dto.response.admin.DepartmentResponse;
import com.Hospital.api.dto.response.admin.FilteredDepartmentsResponse;
import com.Hospital.api.entity.Department;
import com.Hospital.api.entity.Doctor;
import com.Hospital.api.entity.Nurse;

import java.util.List;
import java.util.UUID;

public interface IDepartmentServices {
    Department createDepartment(CreateDepartmentRequest request);

    Department updateDepartment(int departmentId,
                                UpdateDepartmentRequest request);

    boolean deleteDepartment(int departmentId);

    Department restoreDepartment(int departmentId);

    List<Department> getAllDepartments();

    List<Department> getAllActiveDepartments();

    List<Doctor> getActiveDoctorsDepartment(int departmentId);

    List<Nurse> getActiveNursesDepartment(int departmentId);

    FilteredDepartmentsResponse getPaginationFilteredDepartments(
            String search,
            int page,
            int limit
    );

    List<Department> getAllDepartmentsDeleted();

    DepartmentResponse getDepartmentResponseById(int departmentId);

    Department getDepartmentById(int departmentId);

    Doctor addDoctorDepartment(int departmentId,
                               UUID doctorId);

    Nurse addNurseDepartment(int departmentId,
                             UUID nurseId);

    boolean removeDoctorDepartment(int departmentId,
                                   UUID doctorId);

    boolean removeNurseDepartment(int departmentId,
                                  UUID nurseId);

    List<Department> getDepartmentsWithoutServices();
}