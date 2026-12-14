package com.Hospital.api.modules.account.service;

import com.Hospital.api.modules.account.constant.DemoRole;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.repository.AccountRepository;
import com.Hospital.api.modules.account.service.impl.DemoAccountSeeder;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.organization.repository.DepartmentRepository;
import com.Hospital.api.modules.staff.entity.Admin;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.staff.entity.Nurse;
import com.Hospital.api.modules.staff.repository.StaffRepository;
import com.Hospital.api.security.CustomUserDetails;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DemoAccountSeederTest {

    @Mock
    private AccountRepository accountRepository;
    @Mock
    private StaffRepository staffRepository;
    @Mock
    private DepartmentRepository departmentRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private DemoAccountSeeder seeder;

    @Test
    @DisplayName("Creates one account per role with hashed random passwords and the right staff type")
    void run_createsAllDemoAccounts() {
        when(passwordEncoder.encode(anyString())).thenReturn("hashed");
        when(departmentRepository.findByDepartmentNameContaining("Khoa Demo")).thenReturn(List.of());
        when(departmentRepository.save(any(Department.class))).thenAnswer(inv -> inv.getArgument(0));

        seeder.run(null);

        ArgumentCaptor<Account> captor = ArgumentCaptor.forClass(Account.class);
        verify(accountRepository, times(DemoRole.values().length)).save(captor.capture());
        Map<String, Account> byEmail = captor.getAllValues().stream()
                .collect(Collectors.toMap(Account::getEmail, Function.identity()));

        // Every account resolves to the role it is named after, as /auth/check-info will report it.
        for (DemoRole role : DemoRole.values()) {
            Account account = byEmail.get("demo." + role.name().toLowerCase() + "@demo.local");
            assertThat(account).as(role.name()).isNotNull();
            assertThat(account.getPassword()).isEqualTo("hashed");
            String authority = new CustomUserDetails(account, "x").getAuthorities().iterator().next().getAuthority();
            assertThat(authority.replace("ROLE_", "").replace("_", ""))
                    .as(role.name()).isEqualToIgnoringCase(role.name());
        }

        assertThat(byEmail.get("demo.user@demo.local").getStaff()).isNull();
        assertThat(byEmail.get("demo.admin@demo.local").getStaff()).isInstanceOf(Admin.class);
        Doctor headDoctor = (Doctor) byEmail.get("demo.headdoctor@demo.local").getStaff();
        Nurse nurse = (Nurse) byEmail.get("demo.nurse@demo.local").getStaff();
        assertThat(headDoctor.getDepartment().getDepartmentName()).isEqualTo("Khoa Demo");
        assertThat(nurse.getDepartment()).isSameAs(headDoctor.getDepartment());
        assertThat(nurse.getNurseType()).isNotNull();

        // The demo department is created once, and no password is ever stored in plain text.
        verify(departmentRepository, times(1)).save(any(Department.class));
        verify(passwordEncoder, times(DemoRole.values().length)).encode(anyString());
        verify(staffRepository, times(DemoRole.values().length - 1)).save(any());
    }

    @Test
    @DisplayName("Is idempotent: existing demo accounts are left alone")
    void run_skipsExistingAccounts() {
        when(accountRepository.findAccountByEmailAndDeletedIsFalse(anyString())).thenReturn(new Account());

        seeder.run(null);

        verify(accountRepository, never()).save(any());
        verify(staffRepository, never()).save(any());
        verify(departmentRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    @DisplayName("Reuses an existing demo department")
    void run_reusesDemoDepartment() {
        Department existing = new Department();
        existing.setDepartmentName("Khoa Demo");
        when(departmentRepository.findByDepartmentNameContaining("Khoa Demo")).thenReturn(List.of(existing));
        when(passwordEncoder.encode(anyString())).thenReturn("hashed");

        seeder.run(null);

        verify(departmentRepository, never()).save(any());
        ArgumentCaptor<Account> captor = ArgumentCaptor.forClass(Account.class);
        verify(accountRepository, times(DemoRole.values().length)).save(captor.capture());
        assertThat(captor.getAllValues().stream()
                .filter(a -> a.getStaff() instanceof Doctor)
                .map(a -> ((Doctor) a.getStaff()).getDepartment()))
                .containsOnly(existing);
    }

    @Test
    @DisplayName("The seeder is not registered unless app.demo.enabled=true")
    void seeder_onlyWhenEnabled() {
        ApplicationContextRunner runner = new ApplicationContextRunner()
                .withBean(AccountRepository.class, () -> mock(AccountRepository.class))
                .withBean(StaffRepository.class, () -> mock(StaffRepository.class))
                .withBean(DepartmentRepository.class, () -> mock(DepartmentRepository.class))
                .withBean(PasswordEncoder.class, () -> mock(PasswordEncoder.class))
                .withUserConfiguration(DemoAccountSeeder.class);

        runner.run(context -> assertThat(context).doesNotHaveBean(DemoAccountSeeder.class));
        runner.withPropertyValues("app.demo.enabled=true")
                .run(context -> assertThat(context).hasSingleBean(DemoAccountSeeder.class));
        runner.withPropertyValues("app.demo.enabled=true", "spring.profiles.active=prod")
                .run(context -> assertThat(context).doesNotHaveBean(DemoAccountSeeder.class));
    }
}
