package com.Hospital.api.modules.account.service;

import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.modules.account.dto.request.ForgetPasswordDataRequest;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.repository.AccountRepository;
import com.Hospital.api.modules.account.service.impl.AccountServicesImpl;
import com.Hospital.api.modules.staff.entity.Nurse;
import com.Hospital.api.modules.staff.repository.StaffRepository;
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

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;
    @Mock
    private StaffRepository staffRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private IOTPServices otpServices;

    @InjectMocks
    private AccountServicesImpl service;

    private ForgetPasswordDataRequest forget(String newPassword, String confirm) {
        return new ForgetPasswordDataRequest("123456", "0912345678", newPassword, confirm);
    }

    @Test
    @DisplayName("Deleting a head nurse's account clears the head flag")
    void deleteAccount_clearsHeadNurse() {
        Nurse nurse = new Nurse();
        nurse.setHeadOfDepartment(true);
        Account account = new Account();
        account.setUserId(UUID.randomUUID());
        account.setStaff(nurse);
        when(accountRepository.findById(account.getUserId())).thenReturn(Optional.of(account));

        assertThat(service.deleteAccount(account.getUserId())).isTrue();

        assertThat(nurse.isHeadOfDepartment()).isFalse();
        assertThat(nurse.isDeleted()).isTrue();
        verify(staffRepository, org.mockito.Mockito.times(2)).save(nurse);
    }

    @Test
    @DisplayName("Forget password with an unknown account is rejected")
    void verifyForgetPassword_nullAccount() {
        when(accountRepository.findAccountByPhoneNumberAndDeletedIsFalse("0912345678")).thenReturn(null);

        assertThatThrownBy(() -> service.verifyForgetPassword(forget("password1", "password1")))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("OTP is not valid");
        verify(otpServices, never()).verifyOTP(any(Account.class), anyString());
    }

    @Test
    @DisplayName("Forget password with mismatched passwords never verifies the OTP")
    void verifyForgetPassword_mismatch() {
        when(accountRepository.findAccountByPhoneNumberAndDeletedIsFalse("0912345678")).thenReturn(new Account());

        assertThatThrownBy(() -> service.verifyForgetPassword(forget("password1", "password2")))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Password not matched");
        verify(otpServices, never()).verifyOTP(any(Account.class), anyString());
    }

    @Test
    @DisplayName("Forget password with a null new password is rejected")
    void verifyForgetPassword_nullPassword() {
        when(accountRepository.findAccountByPhoneNumberAndDeletedIsFalse("0912345678")).thenReturn(new Account());

        assertThatThrownBy(() -> service.verifyForgetPassword(forget(null, "password1")))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Password not matched");
        verify(otpServices, never()).verifyOTP(any(Account.class), anyString());
    }

    @Test
    @DisplayName("Account paging clamps page -1 and limit 0 to PageRequest(0, 1)")
    void filteredAccounts_clampsPaging() {
        when(accountRepository.findAccount(any(), any(), any(), any())).thenReturn(new PageImpl<>(List.of()));

        var result = service.getPaginationFilteredAccounts("", -1, 0, null, null);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(accountRepository).findAccount(any(), any(), any(), captor.capture());
        assertThat(captor.getValue()).isEqualTo(PageRequest.of(0, 1));
        assertThat(result.page()).isZero();
        assertThat(result.limit()).isEqualTo(1);
    }
}
