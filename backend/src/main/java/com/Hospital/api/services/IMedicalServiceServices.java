package com.Hospital.api.services;

import com.Hospital.api.constant.ServiceType;
import com.Hospital.api.dto.request.admin.CreateServicesRequest;
import com.Hospital.api.dto.request.admin.UpdateServiceRequest;
import com.Hospital.api.dto.response.MedicalServiceResponse;
import com.Hospital.api.dto.response.admin.FilteredMedicalServicesResponse;
import com.Hospital.api.entity.MedicalService;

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

    MedicalServiceResponse getMedicalServiceByIdAndServiceType(int serviceId,
                                                               ServiceType serviceType);
}