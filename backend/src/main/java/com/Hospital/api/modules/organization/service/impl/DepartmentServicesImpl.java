package com.Hospital.api.modules.organization.service.impl;

import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.organization.entity.MedicalService;
import com.Hospital.api.modules.staff.entity.Nurse;
import com.Hospital.api.modules.organization.entity.Room;
import com.Hospital.api.modules.organization.repository.DepartmentRepository;
import com.Hospital.api.modules.staff.repository.DoctorRepository;
import com.Hospital.api.modules.organization.repository.MedicalServiceRepository;
import com.Hospital.api.modules.staff.repository.NurseRepository;
import com.Hospital.api.modules.organization.repository.RoomRepository;
import com.Hospital.api.modules.organization.dto.request.CreateDepartmentRequest;
import com.Hospital.api.modules.organization.dto.request.UpdateDepartmentRequest;
import com.Hospital.api.modules.organization.dto.response.DepartmentResponse;
import com.Hospital.api.modules.organization.dto.response.FilteredDepartmentsResponse;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.modules.organization.service.IDepartmentServices;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class DepartmentServicesImpl implements IDepartmentServices {
    private final DepartmentRepository departmentRepository;
    private final DoctorRepository doctorRepository;
    private final NurseRepository nurseRepository;
    private final MedicalServiceRepository medicalServiceRepository;
    private final RoomRepository roomRepository;

    public DepartmentServicesImpl(DepartmentRepository departmentRepository,
                                  DoctorRepository doctorRepository,
                                  NurseRepository nurseRepository,
                                  MedicalServiceRepository medicalServiceRepository,
                                  RoomRepository roomRepository
    ) {
        this.departmentRepository = departmentRepository;
        this.doctorRepository = doctorRepository;
        this.nurseRepository = nurseRepository;
        this.medicalServiceRepository = medicalServiceRepository;
        this.roomRepository = roomRepository;
    }

    @Override
    public Department createDepartment(CreateDepartmentRequest request) {
        Department department = new Department();
        department.setDepartmentName(request.departmentName());
        department.setDescription(request.description());

        return departmentRepository.save(department);
    }

    @Override
    public Department updateDepartment(int departmentId,
                                       UpdateDepartmentRequest request) {
        Department department = getDepartmentById(departmentId);

        if (request.departmentName() != null) {
            department.setDepartmentName(request.departmentName());
        }
        if (request.description() != null) {
            department.setDescription(request.description());
        }

        if (request.headDoctorId() != null) {
            Doctor newHeadDoctor = doctorRepository.findById(request.headDoctorId())
                    .filter(doctor -> !doctor.isDeleted())
                    .orElseThrow(() -> new NotFoundException("Doctor not found"));
            Doctor currentHeadDoctor = getHeadDoctor(department);
            if (currentHeadDoctor == null
                    || !currentHeadDoctor.getStaffId().equals(newHeadDoctor.getStaffId())) {
                if (currentHeadDoctor != null) {
                    currentHeadDoctor.setHeadOfDepartment(false);
                    doctorRepository.save(currentHeadDoctor);
                }
                newHeadDoctor.setHeadOfDepartment(true);
                doctorRepository.save(newHeadDoctor);
            }
        }

        if (request.headNurseId() != null) {
            Nurse newHeadNurse = nurseRepository.findById(request.headNurseId())
                    .filter(nurse -> !nurse.isDeleted())
                    .orElseThrow(() -> new NotFoundException("Nurse not found"));
            Nurse currentHeadNurse = getHeadNurse(department);
            if (currentHeadNurse == null
                    || !currentHeadNurse.getStaffId().equals(newHeadNurse.getStaffId())) {
                if (currentHeadNurse != null) {
                    currentHeadNurse.setHeadOfDepartment(false);
                    nurseRepository.save(currentHeadNurse);
                }
                newHeadNurse.setHeadOfDepartment(true);
                nurseRepository.save(newHeadNurse);
            }
        }

        return departmentRepository.save(department);
    }

    @Override
    public boolean deleteDepartment(int departmentId) {
        Department department = getDepartmentById(departmentId);
        department.setDeleted(true);

        List<MedicalService> medicalServices = department.getMedicalServices();
        if (!medicalServices.isEmpty()) {
            medicalServices.forEach(service -> {
                service.setDeleted(true);
                medicalServiceRepository.save(service);
            });
        }

        List<Doctor> doctors = department.getDoctors();
        if (!doctors.isEmpty()) {
            doctors.forEach(doctor -> {
                doctor.setDepartment(null);
                if (doctor.isHeadOfDepartment()) doctor.setHeadOfDepartment(false);
                doctorRepository.save(doctor);
            });
        }

        List<Nurse> nurses = department.getNurses();
        if (!nurses.isEmpty()) {
            nurses.forEach(nurse -> {
                nurse.setDepartment(null);
                if (nurse.isHeadOfDepartment()) nurse.setHeadOfDepartment(false);
                nurseRepository.save(nurse);
            });
        }

        List<Room> rooms = department.getRooms();
        if (!rooms.isEmpty()) {
            rooms.forEach(room -> {
                room.setDepartment(null);
                roomRepository.save(room);
            });
        }

        departmentRepository.save(department);
        return true;
    }

    @Override
    public Department restoreDepartment(int departmentId) {
        Department department = getDepartmentById(departmentId);
        department.setDeleted(false);

        List<MedicalService> medicalServices = department.getMedicalServices();
        if (!medicalServices.isEmpty()) {
            medicalServices.forEach(service -> {
                service.setDeleted(false);
                medicalServiceRepository.save(service);
            });
        }

        return departmentRepository.save(department);
    }

    @Override
    public List<Department> getAllDepartments() {

        return departmentRepository.findAll();
    }

    @Override
    public List<Doctor> getActiveDoctorsDepartment(int departmentId) {
        Department department = getDepartmentById(departmentId);

        List<Doctor> doctors = department.getDoctors();
        doctors.removeIf(Doctor::isDeleted);

        return doctors;
    }

    @Override
    public List<Nurse> getActiveNursesDepartment(int departmentId) {
        Department department = getDepartmentById(departmentId);

        List<Nurse> nurses = department.getNurses();
        nurses.removeIf(Nurse::isDeleted);

        return nurses;
    }

    @Override
    public FilteredDepartmentsResponse getPaginationFilteredDepartments(String search,
                                                                        int page,
                                                                        int limit) {
        List<Department> departments = departmentRepository.findByDepartmentNameContaining(search);

        Pageable pageable = PageRequest.of(page, limit);
        int start = (int) pageable.getOffset();
        int end = Math.min((start + pageable.getPageSize()), departments.size());
        List<Department> pageContent = start <= end ? departments.subList(start, end) : List.of();

        List<DepartmentResponse> response = new ArrayList<>();
        for (Department department : pageContent) {
            long totalDoctors = doctorRepository.countByDeletedFalseAndDepartment(department);
            response.add(DepartmentResponse.from(department, getHeadDoctor(department), getHeadNurse(department),
                    totalDoctors));
        }

        return new FilteredDepartmentsResponse(response, departments.size(), page, limit);
    }

    @Override
    public List<Department> getAllDepartmentsDeleted() {
        return departmentRepository.findAllByOrderByDepartmentNameDesc();
    }

    @Override
    public List<Department> getAllActiveDepartments() {
        return departmentRepository.findAllByDeletedIsFalseOrderByDepartmentNameAsc();
    }

    public Doctor getHeadDoctor(Department department) {
        Optional<Doctor> doctorOptional = doctorRepository.findByDepartmentAndHeadOfDepartmentIsTrue(department);
        return doctorOptional.orElse(null);
    }

    public Nurse getHeadNurse(Department department) {
        Optional<Nurse> nurseOptional = nurseRepository.findByDepartmentAndHeadOfDepartmentIsTrue(department);
        return nurseOptional.orElse(null);
    }

    @Override
    public DepartmentResponse getDepartmentResponseById(int departmentId) {
        Department department = getDepartmentById(departmentId);
        Doctor headDoctor = getHeadDoctor(department);
        Nurse headNurse = getHeadNurse(department);
        long totalDoctors = doctorRepository.countByDeletedFalseAndDepartment(department);

        return DepartmentResponse.from(department, headDoctor, headNurse, totalDoctors);
    }

    @Override
    public Department getDepartmentById(int departmentId) {
        Optional<Department> optional = departmentRepository.findById(departmentId);
        if (optional.isEmpty()) {
            throw new NotFoundException("Department not found");
        }

        return optional.get();
    }

    @Override
    public Doctor addDoctorDepartment(int departmentId,
                                      UUID doctorId) {
        Department department = getDepartmentById(departmentId);

        Doctor doctor = doctorRepository.findById(doctorId)
                .filter(d -> !d.isDeleted())
                .orElseThrow(() -> new NotFoundException("Doctor not found"));
        if (doctor.getDepartment() != null) {
            throw new BadRequestException("Doctor already belongs to another department");
        }

        doctor.setDepartment(department);

        return doctorRepository.save(doctor);
    }

    @Override
    public Nurse addNurseDepartment(int departmentId,
                                    UUID nurseId) {
        Department department = getDepartmentById(departmentId);

        Nurse nurse = nurseRepository.findById(nurseId)
                .filter(n -> !n.isDeleted())
                .orElseThrow(() -> new NotFoundException("Nurse not found"));
        if (nurse.getDepartment() != null) {
            throw new BadRequestException("Nurse already belongs to another department");
        }

        nurse.setDepartment(department);

        return nurseRepository.save(nurse);
    }

    @Override
    public boolean removeDoctorDepartment(int departmentId,
                                          UUID doctorId) {
        Department department = getDepartmentById(departmentId);

        Optional<Doctor> optionalDoctor = doctorRepository.findByStaffIdAndDepartment(doctorId, department);
        if (optionalDoctor.isEmpty()) {
            throw new NotFoundException("Doctor not found");
        }

        Doctor doctor = optionalDoctor.get();

        if (doctor.isHeadOfDepartment()) {
            doctor.setHeadOfDepartment(false);
        }

        doctor.setDepartment(null);

        doctorRepository.save(doctor);

        return true;
    }

    @Override
    public boolean removeNurseDepartment(int departmentId,
                                         UUID nurseId) {
        Department department = getDepartmentById(departmentId);

        Optional<Nurse> optionalNurse = nurseRepository.findByStaffIdAndDepartment(nurseId, department);
        if (optionalNurse.isEmpty()) {
            throw new NotFoundException("Nurse not found");
        }

        Nurse nurse = optionalNurse.get();

        if (nurse.isHeadOfDepartment()) {
            nurse.setHeadOfDepartment(false);
        }

        nurse.setDepartment(null);

        nurseRepository.save(nurse);

        return true;
    }

    @Override
    public List<Department> getDepartmentsWithoutServices() {
        return departmentRepository.findDepartmentByMedicalServicesEmpty();
    }
}