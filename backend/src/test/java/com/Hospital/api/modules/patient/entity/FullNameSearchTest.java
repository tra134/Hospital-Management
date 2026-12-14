package com.Hospital.api.modules.patient.entity;

import com.Hospital.api.modules.staff.entity.Doctor;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FullNameSearchTest {

    @Test
    void patientKeepsSearchColumnInSyncOnCreateAndUpdate() {
        Patient patient = new Patient();
        patient.setFullName("Trần Thị Đào");
        ReflectionTestUtils.invokeMethod(patient, "onCreate");
        assertEquals("tran thi dao", patient.getFullNameSearch());

        patient.setFullName("Lê Văn Ánh");
        ReflectionTestUtils.invokeMethod(patient, "onUpdate");
        assertEquals("le van anh", patient.getFullNameSearch());
    }

    @Test
    void patientProfileKeepsSearchColumnInSyncOnCreateAndUpdate() {
        PatientProfile profile = new PatientProfile();
        profile.setFullName("Phạm Quỳnh");
        ReflectionTestUtils.invokeMethod(profile, "onCreate");
        assertEquals("pham quynh", profile.getFullNameSearch());

        profile.setFullName("Đỗ Hùng");
        ReflectionTestUtils.invokeMethod(profile, "onUpdate");
        assertEquals("do hung", profile.getFullNameSearch());
    }

    @Test
    void staffSubclassKeepsSearchColumnInSync() {
        Doctor doctor = new Doctor();
        doctor.setFullName("Bùi Xuân Huấn");
        ReflectionTestUtils.invokeMethod(doctor, "onCreate");
        assertEquals("bui xuan huan", doctor.getFullNameSearch());
    }
}
