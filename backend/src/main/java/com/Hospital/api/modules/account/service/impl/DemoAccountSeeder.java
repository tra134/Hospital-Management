package com.Hospital.api.modules.account.service.impl;

import com.Hospital.api.common.constant.Gender;
import com.Hospital.api.modules.account.constant.DemoRole;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.repository.AccountRepository;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.organization.repository.DepartmentRepository;
import com.Hospital.api.modules.staff.constant.Degree;
import com.Hospital.api.modules.staff.constant.NurseType;
import com.Hospital.api.modules.staff.entity.Admin;
import com.Hospital.api.modules.staff.entity.Cashier;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.staff.entity.LaboratoryTechnician;
import com.Hospital.api.modules.staff.entity.Nurse;
import com.Hospital.api.modules.staff.entity.Pharmacist;
import com.Hospital.api.modules.staff.entity.Staff;
import com.Hospital.api.modules.staff.entity.SupportAgent;
import com.Hospital.api.modules.staff.repository.StaffRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.Base64;

/**
 * Creates one demo account per DemoRole (demo.<role>@demo.local) when app.demo.enabled=true.
 * Idempotent: an account whose email already exists is left alone. Passwords are random and only
 * stored hashed, so demo accounts can only be entered through /api/auth/demo-login.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.demo.enabled", havingValue = "true")
// Never in production, even if APP_DEMO_ENABLED is set there by mistake
@Profile("!prod")
public class DemoAccountSeeder implements ApplicationRunner {

    static final String DEMO_DEPARTMENT = "Khoa Demo";

    private final SecureRandom secureRandom = new SecureRandom();
    private final AccountRepository accountRepository;
    private final StaffRepository staffRepository;
    private final DepartmentRepository departmentRepository;
    private final PasswordEncoder passwordEncoder;

    public DemoAccountSeeder(
            AccountRepository accountRepository,
            StaffRepository staffRepository,
            DepartmentRepository departmentRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.accountRepository = accountRepository;
        this.staffRepository = staffRepository;
        this.departmentRepository = departmentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Department department = null;
        int created = 0;
        for (DemoRole role : DemoRole.values()) {
            if (accountRepository.findAccountByEmailAndDeletedIsFalse(role.email()) != null) {
                continue;
            }
            Staff staff = switch (role) {
                case User -> null;
                case Admin -> new Admin();
                case Cashier -> new Cashier();
                case Pharmacist -> new Pharmacist();
                case SupportAgent -> new SupportAgent();
                case LaboratoryTechnician -> new LaboratoryTechnician();
                case Doctor, HeadDoctor -> {
                    department = department != null ? department : demoDepartment();
                    Doctor doctor = new Doctor();
                    doctor.setDegree(Degree.BS);
                    doctor.setDepartment(department);
                    doctor.setHeadOfDepartment(role == DemoRole.HeadDoctor);
                    yield doctor;
                }
                case Nurse, HeadNurse -> {
                    department = department != null ? department : demoDepartment();
                    Nurse nurse = new Nurse();
                    nurse.setNurseType(NurseType.CLINICAL_NURSE);
                    nurse.setDepartment(department);
                    nurse.setHeadOfDepartment(role == DemoRole.HeadNurse);
                    yield nurse;
                }
            };

            Account account = new Account();
            account.setFullName(role.fullName());
            account.setEmail(role.email());
            account.setDeleted(false);
            account.setPassword(passwordEncoder.encode(randomPassword()));
            if (staff != null) {
                staff.setFullName(role.fullName());
                staff.setGender(Gender.OTHER);
                staff.setDateOfBirth(LocalDate.of(1990, 1, 1));
                staffRepository.save(staff);
                account.setStaff(staff);
            }
            accountRepository.save(account);
            created++;
        }
        log.info("Demo accounts ready ({} created)", created);
    }

    /** The demo department, created if missing so demo doctors and nurses never join a real one. */
    private Department demoDepartment() {
        return departmentRepository.findByDepartmentNameContaining(DEMO_DEPARTMENT).stream()
                .filter(d -> !d.isDeleted() && DEMO_DEPARTMENT.equals(d.getDepartmentName()))
                .findFirst()
                .orElseGet(() -> {
                    Department department = new Department();
                    department.setDepartmentName(DEMO_DEPARTMENT);
                    department.setDescription("Khoa dùng cho tài khoản demo");
                    return departmentRepository.save(department);
                });
    }

    private String randomPassword() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }
}
