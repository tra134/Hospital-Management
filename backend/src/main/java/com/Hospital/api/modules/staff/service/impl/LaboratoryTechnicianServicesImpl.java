package com.Hospital.api.modules.staff.service.impl;

import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.staff.entity.LaboratoryTechnician;
import com.Hospital.api.modules.staff.repository.LaboratoryTechnicianRepository;
import com.Hospital.api.modules.staff.service.ILaboratoryTechnicianServices;
import org.springframework.stereotype.Service;

@Service
public class LaboratoryTechnicianServicesImpl implements ILaboratoryTechnicianServices {
    private final IAccountServices accountServices;
    private final LaboratoryTechnicianRepository laboratoryTechnicianRepository;

    public LaboratoryTechnicianServicesImpl(
            IAccountServices accountServices,
            LaboratoryTechnicianRepository laboratoryTechnicianRepository
    ) {
        this.accountServices = accountServices;
        this.laboratoryTechnicianRepository = laboratoryTechnicianRepository;
    }

    @Override
    public LaboratoryTechnician getLaboratoryTechnicianByToken(String token) {
        Account account = accountServices.findAccountByToken(token);
        if (account.getStaff() == null) {
            throw new NotFoundException("Laboratory Technician not found");
        }

        LaboratoryTechnician technician = laboratoryTechnicianRepository
                .findById(account.getStaff().getStaffId())
                .orElseThrow(() -> new NotFoundException("Laboratory Technician not found"));
        if (technician.isDeleted()) {
            throw new NotFoundException("Laboratory Technician not found");
        }
        return technician;
    }
}
