package com.Hospital.api.modules.organization.service;

import com.Hospital.api.modules.organization.dto.request.CreateDepartmentRequest;
import com.Hospital.api.modules.organization.dto.request.UpdateDepartmentRequest;
import com.Hospital.api.modules.organization.dto.response.DepartmentResponse;
import com.Hospital.api.modules.organization.dto.response.FilteredDepartmentsResponse;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.staff.entity.Nurse;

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