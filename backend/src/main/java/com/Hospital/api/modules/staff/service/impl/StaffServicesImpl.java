package com.Hospital.api.modules.staff.service.impl;

import com.Hospital.api.common.util.SearchText;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.integration.cloudinary.ICloudinaryServices;
import com.Hospital.api.modules.account.constant.Role;
import com.Hospital.api.modules.account.constant.RoleCommon;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.repository.AccountRepository;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.organization.service.IDepartmentServices;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.schedule.repository.DoctorScheduleRepository;
import com.Hospital.api.modules.staff.dto.request.CreateStaffRequest;
import com.Hospital.api.modules.staff.dto.request.UpdateStaffRequest;
import com.Hospital.api.modules.staff.dto.response.FilteredStaffsResponse;
import com.Hospital.api.modules.staff.dto.response.StaffResponse;
import com.Hospital.api.modules.staff.entity.Cashier;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.staff.entity.LaboratoryTechnician;
import com.Hospital.api.modules.staff.entity.Nurse;
import com.Hospital.api.modules.staff.entity.Pharmacist;
import com.Hospital.api.modules.staff.entity.Staff;
import com.Hospital.api.modules.staff.entity.SupportAgent;
import com.Hospital.api.modules.staff.repository.StaffRepository;
import com.Hospital.api.modules.staff.service.IStaffServices;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.security.SecureRandom;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class StaffServicesImpl implements IStaffServices {
    private static final Logger log = LoggerFactory.getLogger(StaffServicesImpl.class);
    private static final int MAX_LIST_LIMIT = 200;
    private static final String PASSWORD_CHARS =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";

    private final SecureRandom secureRandom = new SecureRandom();
    private final StaffRepository staffRepository;
    private final AccountRepository accountRepository;
    private final DoctorScheduleRepository doctorScheduleRepository;
    private final IDepartmentServices departmentServices;
    private final PasswordEncoder passwordEncoder;
    private final ICloudinaryServices cloudinaryServices;

    public StaffServicesImpl(
            StaffRepository staffRepository,
            AccountRepository accountRepository,
            DoctorScheduleRepository doctorScheduleRepository,
            IDepartmentServices departmentServices,
            PasswordEncoder passwordEncoder,
            ICloudinaryServices cloudinaryServices
    ) {
        this.staffRepository = staffRepository;
        this.accountRepository = accountRepository;
        this.doctorScheduleRepository = doctorScheduleRepository;
        this.departmentServices = departmentServices;
        this.passwordEncoder = passwordEncoder;
        this.cloudinaryServices = cloudinaryServices;
    }

    @Override
    @Transactional
    public Map<String, Object> createStaff(CreateStaffRequest request) {
        Staff staff = switch (request.role()) {
            case DOCTOR -> createDoctor(request);
            case NURSE -> createNurse(request);
            case CASHIER -> new Cashier();
            case PHARMACIST -> new Pharmacist();
            case LABORATORY_TECHNICIAN -> new LaboratoryTechnician();
            case SUPPORT_AGENT -> new SupportAgent();
            default -> new Staff();
        };

        staff.setGender(request.gender());
        staff.setFullName(request.fullName());
        staff.setIdentityNumber(request.identityNumber());
        staff.setPhoneNumber(request.phoneNumber());
        staff.setDateOfBirth(request.dateOfBirth());
        staff.setAvatar(null);

        // A random one-time password; the admin hands it to the new staff member.
        String password = generatePassword();

        Account account = new Account();
        account.setStaff(staff);
        account.setFullName(request.fullName());
        account.setPhoneNumber(request.phoneNumber());
        account.setEmail(request.email());
        account.setWalletLocked(true);
        account.setWalletPinCount(0);
        account.setPassword(passwordEncoder.encode(password));

        staffRepository.save(staff);
        accountRepository.save(account);
        updateAvatar(staff.getStaffId(), request.avatar());

        return Map.of(
                "phoneNumber", request.phoneNumber(),
                "email", request.email(),
                "password", password
        );
    }

    private void updateAvatar(UUID staffId, MultipartFile avatar) {
        if (avatar == null || avatar.isEmpty()) {
            return;
        }
        // A failed upload must not fail staff creation/update; the avatar can be set again later.
        try {
            String url = cloudinaryServices.uploadFile(avatar);
            Staff staff = findStaff(staffId);
            staff.setAvatar(url);
            staffRepository.save(staff);
        } catch (Exception e) {
            log.warn("Could not upload avatar for staff {}", staffId, e);
        }
    }

    @Override
    @Transactional
    public Staff updateStaff(UUID staffId, UpdateStaffRequest request) {
        Staff staff = findStaff(staffId);

        if (staff instanceof Doctor doctor && request.role() == Role.DOCTOR) {
            doctor.setDegree(request.degree());
        } else if (staff instanceof Nurse nurse && request.role() == Role.NURSE) {
            nurse.setNurseType(request.nurseType());
            if (request.nurseType() == null) {
                nurse.setHeadOfDepartment(false);
                nurse.setDepartment(null);
            }
        }

        staff.setGender(request.gender());
        staff.setFullName(request.fullName());
        staff.setIdentityNumber(request.identityNumber());
        staff.setPhoneNumber(request.phoneNumber());
        staff.setDateOfBirth(request.dateOfBirth());

        Account account = staff.getAccount();
        if (account != null) {
            account.setFullName(request.fullName());
            account.setPhoneNumber(request.phoneNumber());
            accountRepository.save(account);
        }

        Staff saved = staffRepository.save(staff);
        updateAvatar(staffId, request.avatar());
        return saved;
    }

    @Override
    public List<StaffResponse> getAllStaffs(int page, int limit) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(limit, 1), MAX_LIST_LIMIT),
                Sort.by("fullNameSearch", "staffId"));
        return staffRepository.findAll(pageable).stream().map(StaffResponse::from).toList();
    }

    @Override
    @Transactional
    public boolean deleteStaff(UUID staffId) {
        Staff staff = staffRepository.findById(staffId)
                .filter(s -> !s.isDeleted())
                .orElseThrow(() -> new NotFoundException("Staff not found"));
        staff.setDeleted(true);

        if (staff instanceof Doctor doctor) {
            doctor.setHeadOfDepartment(false);
            doctor.setDepartment(null);
            for (DoctorSchedule schedule : doctor.getDoctorSchedules()) {
                schedule.setDeleted(true);
                doctorScheduleRepository.save(schedule);
            }
        } else if (staff instanceof Nurse nurse) {
            nurse.setHeadOfDepartment(false);
            nurse.setDepartment(null);
        }

        Account account = staff.getAccount();
        if (account != null) {
            account.setDeleted(true);
            accountRepository.save(account);
        }
        staffRepository.save(staff);
        return true;
    }

    @Override
    @Transactional
    public StaffResponse restoreStaff(UUID staffId) {
        Staff staff = staffRepository.findById(staffId)
                .filter(Staff::isDeleted)
                .orElseThrow(() -> new NotFoundException("Staff not found"));
        staff.setDeleted(false);

        Account account = staff.getAccount();
        if (account != null) {
            account.setDeleted(false);
            accountRepository.save(account);
        }
        return StaffResponse.from(staffRepository.save(staff));
    }

    @Override
    public StaffResponse getStaffById(UUID staffId) {
        return StaffResponse.from(findStaff(staffId));
    }

    @Override
    public FilteredStaffsResponse getPaginationFilteredStaffs(
            String search,
            int page,
            int limit,
            List<Role> staffRole,
            List<Boolean> staffStatus
    ) {
        int safePage = Math.max(page, 0);
        int safeLimit = Math.max(limit, 1);
        Page<Staff> staffs = staffRepository.findStaffPage(
                SearchText.likePattern(search),
                search == null ? "" : search.trim(),
                staffStatus,
                RoleCommon.getClassesByRoles(staffRole),
                PageRequest.of(safePage, safeLimit)
        );
        return new FilteredStaffsResponse(
                staffs.getContent().stream().map(StaffResponse::from).toList(),
                (int) staffs.getTotalElements(),
                safePage,
                safeLimit
        );
    }

    private Staff findStaff(UUID staffId) {
        return staffRepository.findById(staffId)
                .orElseThrow(() -> new NotFoundException("Staff not found"));
    }

    private Doctor createDoctor(CreateStaffRequest request) {
        Department department = departmentServices.getDepartmentById(request.departmentId());
        Doctor doctor = new Doctor();
        doctor.setDegree(request.degree());
        doctor.setDepartment(department);
        return doctor;
    }

    private Nurse createNurse(CreateStaffRequest request) {
        Nurse nurse = new Nurse();
        if (request.departmentId() != null && request.nurseType() != null) {
            nurse.setNurseType(request.nurseType());
            nurse.setDepartment(departmentServices.getDepartmentById(request.departmentId()));
        }
        return nurse;
    }

    private String generatePassword() {
        StringBuilder sb = new StringBuilder(12);
        for (int i = 0; i < 12; i++) {
            sb.append(PASSWORD_CHARS.charAt(secureRandom.nextInt(PASSWORD_CHARS.length())));
        }
        return sb + "@1";
    }
}
