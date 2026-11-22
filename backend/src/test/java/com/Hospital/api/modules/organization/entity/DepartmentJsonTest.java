package com.Hospital.api.modules.organization.entity;

import com.Hospital.api.modules.staff.entity.Doctor;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DepartmentJsonTest {

    private final ObjectMapper objectMapper = JsonMapper.builder().findAndAddModules().build();

    @Test
    @DisplayName("A department with doctors serializes without looping back through them")
    void serializesDepartmentWithDoctors() throws Exception {
        Department department = new Department();
        department.setDepartmentId(1);
        department.setDepartmentName("Nội tổng quát");
        Doctor doctor = new Doctor();
        doctor.setDepartment(department);
        department.setDoctors(List.of(doctor));
        department.setHeadDoctor(doctor);

        String json = objectMapper.writeValueAsString(department);

        assertThat(json).contains("\"departmentId\":1", "\"departmentName\":\"Nội tổng quát\"");
        assertThat(json).doesNotContain("\"headDoctor\"", "\"doctors\"", "\"nurses\"", "\"rooms\"",
                "\"medicalServices\"", "\"hospitalAdmissions\"");
    }
}
