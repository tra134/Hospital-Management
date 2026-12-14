package com.Hospital.api.modules.organization.service.impl;

import com.Hospital.api.modules.organization.constant.ServiceType;
import com.Hospital.api.modules.organization.dto.request.CreateServicesRequest;
import com.Hospital.api.modules.organization.dto.request.UpdateServiceRequest;
import com.Hospital.api.modules.organization.dto.response.MedicalServiceResponse;
import com.Hospital.api.modules.organization.dto.response.FilteredMedicalServicesResponse;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.organization.entity.MedicalService;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.common.exception.StatusCodeException;
import com.Hospital.api.modules.organization.repository.DepartmentRepository;
import com.Hospital.api.modules.organization.repository.MedicalServiceRepository;
import com.Hospital.api.modules.organization.service.IDepartmentServices;
import com.Hospital.api.modules.organization.service.IMedicalServiceServices;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MedicalServiceServicesImpl implements IMedicalServiceServices {

    static final int MAX_LIST_LIMIT = 200;

    private final IDepartmentServices departmentServices;
    private final MedicalServiceRepository medicalServiceRepository;
    private final DepartmentRepository departmentRepository;

    public MedicalServiceServicesImpl(
            IDepartmentServices departmentServices,
            MedicalServiceRepository medicalServiceRepository,
            DepartmentRepository departmentRepository
    ) {
        this.departmentServices = departmentServices;
        this.medicalServiceRepository = medicalServiceRepository;
        this.departmentRepository = departmentRepository;
    }

    @Override
    public MedicalServiceResponse createService(CreateServicesRequest request) {
        Department department = new Department();
        if (request.serviceType() == ServiceType.MedicalExamination) {
            department = departmentServices.getDepartmentById(request.departmentId());
            List<MedicalService> existing = medicalServiceRepository
                    .findByDepartmentAndServiceType(department, ServiceType.MedicalExamination);
            if (!existing.isEmpty()) {
                throw new StatusCodeException("Department already has a medical examination service", 409);
            }
        }

        MedicalService medicalService = buildMedicalService(request, department);
        MedicalService saved = medicalServiceRepository.save(medicalService);

        return MedicalServiceResponse.from(saved);
    }

    @Override
    public boolean deleteService(int serviceId) {
        MedicalService service = findEntityById(serviceId);
        service.setDeleted(true);
        medicalServiceRepository.save(service);
        return true;
    }

    @Override
    public MedicalServiceResponse restoreService(int serviceId) {
        MedicalService service = medicalServiceRepository.findById(serviceId)
                .orElseThrow(() -> new StatusCodeException("Medical service not found", 404));
        service.setDeleted(false);
        return MedicalServiceResponse.from(medicalServiceRepository.save(service));
    }

    @Override
    public MedicalServiceResponse getMedicalServiceById(int serviceId) {
        return MedicalServiceResponse.from(findEntityById(serviceId));
    }

    @Override
    public MedicalService findMedicalServiceById(int id) {
        return medicalServiceRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Medical service not found"));
    }

    ;

    @Override
    public FilteredMedicalServicesResponse getPaginationFilteredServices(
            String search,
            int page,
            int limit,
            List<ServiceType> serviceTypes
    ) {
        List<Department> departments = departmentRepository.findByDepartmentNameContaining(search);

        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.max(limit, 1),
                Sort.by("serviceName", "serviceId"));
        Page<MedicalService> services = medicalServiceRepository.findByServiceNameAndServiceTypeOrDepartment(
                search,
                serviceTypes,
                departments,
                pageable
        );

        List<MedicalServiceResponse> response = services.getContent().stream()
                .map(MedicalServiceResponse::from)
                .toList();

        return new FilteredMedicalServicesResponse(response, (int) services.getTotalElements(), page, limit);
    }

    @Override
    public List<MedicalServiceResponse> getAllActiveTests() {
        return medicalServiceRepository.findByServiceTypeAndDeletedIsFalseOrderByServiceName(ServiceType.MedicalTest)
                .stream()
                .map(MedicalServiceResponse::from)
                .toList();
    }

    private static MedicalService buildMedicalService(CreateServicesRequest request,
                                                      Department department) {
        MedicalService medicalService = new MedicalService();
        medicalService.setPrice(request.price());
        if (request.serviceType() == ServiceType.MedicalExamination) {
            medicalService.setDepartment(department);
            medicalService.setDescription(department.getDescription());
        }
        medicalService.setServiceType(request.serviceType());

        String serviceName = request.serviceName().trim();
        if (request.serviceType() == ServiceType.MedicalExamination && serviceName.isEmpty()) {
            serviceName = "Khám " + department.getDepartmentName().replace("Khoa", "").trim();
        }
        medicalService.setServiceName(serviceName);
        return medicalService;
    }

    @Override
    public MedicalServiceResponse updateMedicalService(int serviceId,
                                                       UpdateServiceRequest request) {
        MedicalService service = findEntityById(serviceId);
        service.setPrice(request.price());
        return MedicalServiceResponse.from(medicalServiceRepository.save(service));
    }

    @Override
    public List<MedicalServiceResponse> doctorGetAllMedicalTests(int page, int limit) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(limit, 1), MAX_LIST_LIMIT),
                Sort.by("serviceName", "serviceId"));
        return medicalServiceRepository.findByServiceTypeAndDeletedIsFalse(ServiceType.MedicalTest, pageable)
                .stream()
                .map(MedicalServiceResponse::from)
                .toList();
    }

    @Override
    public List<MedicalServiceResponse> doctorGetAllMedicalTests() {
        return medicalServiceRepository.getByServiceTypeAndDeletedIsFalse(ServiceType.MedicalTest)
                .stream()
                .map(MedicalServiceResponse::from)
                .toList();
    }

    @Override
    public MedicalServiceResponse getMedicalServiceByIdAndServiceType(int serviceId,
                                                                      ServiceType serviceType) {
        MedicalService medicalService = findEntityById(serviceId);

        if (medicalService.getServiceType() != serviceType) {
            throw new NotFoundException("Medical service not found");
        }

        return MedicalServiceResponse.from(medicalService);
    }

    private MedicalService findEntityById(int serviceId) {
        return medicalServiceRepository.findById(serviceId)
                .filter(service -> !service.isDeleted())
                .orElseThrow(() -> new StatusCodeException("Medical service not found", 404));
    }
}