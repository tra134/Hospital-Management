package com.Hospital.api.modules.organization.service;

import com.Hospital.api.modules.organization.constant.ServiceType;
import com.Hospital.api.modules.organization.dto.request.CreateServicesRequest;
import com.Hospital.api.modules.organization.dto.request.UpdateServiceRequest;
import com.Hospital.api.modules.organization.dto.response.MedicalServiceResponse;
import com.Hospital.api.modules.organization.dto.response.FilteredMedicalServicesResponse;
import com.Hospital.api.modules.organization.entity.MedicalService;

import java.util.List;


public interface IMedicalServiceServices {

    MedicalServiceResponse createService(CreateServicesRequest request);

    boolean deleteService(int serviceId);

    MedicalServiceResponse restoreService(int serviceId);

    MedicalServiceResponse getMedicalServiceById(int serviceId);

    MedicalService findMedicalServiceById(int id);

    FilteredMedicalServicesResponse getPaginationFilteredServices(
            String search,
            int page,
            int limit,
            List<ServiceType> serviceTypes
    );

    List<MedicalServiceResponse> getAllActiveTests();

    MedicalServiceResponse updateMedicalService(int serviceId,
                                                UpdateServiceRequest request);

    List<MedicalServiceResponse> doctorGetAllMedicalTests();

    List<MedicalServiceResponse> doctorGetAllMedicalTests(int page, int limit);

    MedicalServiceResponse getMedicalServiceByIdAndServiceType(int serviceId,
                                                               ServiceType serviceType);
}