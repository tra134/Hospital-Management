package com.Hospital.api.modules.staff.service;

import com.Hospital.api.common.constant.Gender;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.integration.cloudinary.ICloudinaryServices;
import com.Hospital.api.modules.account.constant.Role;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.repository.AccountRepository;
import com.Hospital.api.modules.organization.service.IDepartmentServices;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.schedule.repository.DoctorScheduleRepository;
import com.Hospital.api.modules.staff.dto.request.CreateStaffRequest;
import com.Hospital.api.modules.staff.entity.Cashier;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.staff.entity.Staff;
import com.Hospital.api.modules.staff.repository.StaffRepository;
import com.Hospital.api.modules.staff.service.impl.StaffServicesImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StaffServiceTest {

    @Mock
    private StaffRepository staffRepository;
    @Mock
    private AccountRepository accountRepository;
    @Mock
    private DoctorScheduleRepository doctorScheduleRepository;
    @Mock
    private IDepartmentServices departmentServices;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private ICloudinaryServices cloudinaryServices;

    @InjectMocks
    private StaffServicesImpl staffServices;

    private CreateStaffRequest cashierRequest() {
        return new CreateStaffRequest(Role.CASHIER, "Nguyen An", "0912345678", "012345678",
                LocalDate.of(1995, 5, 5), Gender.values()[0], "an@example.com", null, null, null, null);
    }

    @Test
    @DisplayName("Create staff stores an encoded random password and returns the plain one once")
    void createStaff_encodesGeneratedPassword() {
        when(passwordEncoder.encode(any())).thenReturn("encoded");

        Map<String, Object> result = staffServices.createStaff(cashierRequest());

        String plain = (String) result.get("password");
        assertThat(plain).hasSizeGreaterThanOrEqualTo(12).isNotEqualTo("encoded");
        ArgumentCaptor<Account> captor = ArgumentCaptor.forClass(Account.class);
        verify(accountRepository).save(captor.capture());
        assertThat(captor.getValue().getPassword()).isEqualTo("encoded");
        assertThat(captor.getValue().getEmail()).isEqualTo("an@example.com");
        verify(passwordEncoder).encode(plain);
    }

    @Test
    @DisplayName("Create staff builds the staff subclass matching the role")
    void createStaff_roleSubclass() {
        when(passwordEncoder.encode(any())).thenReturn("encoded");

        staffServices.createStaff(cashierRequest());

        ArgumentCaptor<Staff> captor = ArgumentCaptor.forClass(Staff.class);
        verify(staffRepository).save(captor.capture());
        assertThat(captor.getValue()).isInstanceOf(Cashier.class);
        assertThat(captor.getValue().getDateOfBirth()).isEqualTo(LocalDate.of(1995, 5, 5));
    }

    @Test
    @DisplayName("Deleting a doctor clears head role, department and soft-deletes schedules")
    void deleteStaff_doctor() {
        UUID id = UUID.randomUUID();
        Doctor doctor = new Doctor();
        doctor.setHeadOfDepartment(true);
        DoctorSchedule schedule = new DoctorSchedule();
        doctor.setDoctorSchedules(List.of(schedule));
        Account account = new Account();
        doctor.setAccount(account);
        when(staffRepository.findById(id)).thenReturn(Optional.of(doctor));

        assertThat(staffServices.deleteStaff(id)).isTrue();

        assertThat(doctor.isDeleted()).isTrue();
        assertThat(doctor.isHeadOfDepartment()).isFalse();
        assertThat(doctor.getDepartment()).isNull();
        assertThat(schedule.isDeleted()).isTrue();
        assertThat(account.isDeleted()).isTrue();
    }

    @Test
    @DisplayName("Deleting an already deleted staff member throws NotFound")
    void deleteStaff_alreadyDeleted() {
        UUID id = UUID.randomUUID();
        Staff staff = new Staff();
        staff.setDeleted(true);
        when(staffRepository.findById(id)).thenReturn(Optional.of(staff));

        assertThatThrownBy(() -> staffServices.deleteStaff(id)).isInstanceOf(NotFoundException.class);
        verify(staffRepository, never()).save(any());
    }

    @Test
    @DisplayName("Restoring a staff member that is not deleted throws NotFound")
    void restoreStaff_notDeleted() {
        UUID id = UUID.randomUUID();
        when(staffRepository.findById(id)).thenReturn(Optional.of(new Staff()));

        assertThatThrownBy(() -> staffServices.restoreStaff(id)).isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("Get staff by unknown id throws NotFound")
    void getStaffById_missing() {
        UUID id = UUID.randomUUID();
        when(staffRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> staffServices.getStaffById(id)).isInstanceOf(NotFoundException.class);
    }

    @Test
    @DisplayName("Staff search uses the accent-free name pattern plus the raw text for exact fields")
    void filteredStaffs_usesNormalizedPattern() {
        when(staffRepository.findStaffPage(any(), any(), any(), any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(new Staff()), PageRequest.of(1, 5), 11));

        var result = staffServices.getPaginationFilteredStaffs(" Nguyễn Đức ", 1, 5, null, List.of(false));

        verify(staffRepository).findStaffPage(eq("%nguyen duc%"), eq("Nguyễn Đức"), eq(List.of(false)), any(),
                any(Pageable.class));
        assertThat(result.total()).isEqualTo(11);
        assertThat(result.page()).isEqualTo(1);
    }

    @Test
    @DisplayName("The unfiltered staff list is one capped page, not the whole table")
    void getAllStaffs_isPaged() {
        when(staffRepository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(new Staff())));

        var result = staffServices.getAllStaffs(2, 5000);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(staffRepository).findAll(captor.capture());
        assertThat(captor.getValue().getPageNumber()).isEqualTo(2);
        assertThat(captor.getValue().getPageSize()).isEqualTo(200);
        assertThat(result).hasSize(1);
    }
}
