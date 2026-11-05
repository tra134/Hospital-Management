package com.Hospital.api.modules.staff.service;

import com.Hospital.api.modules.staff.entity.LaboratoryTechnician;

public interface ILaboratoryTechnicianServices {
    LaboratoryTechnician getLaboratoryTechnicianByToken(String token);
}
