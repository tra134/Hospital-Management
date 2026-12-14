package com.Hospital.api.modules.patient.service;

import com.Hospital.api.common.constant.Gender;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.modules.patient.dto.request.SendOTPPatientProfileRequest;
import com.Hospital.api.common.exception.StatusCodeException;
import com.Hospital.api.integration.firebase.IFirebaseServices;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.account.service.IOTPServices;
import com.Hospital.api.modules.address.entity.Ward;
import com.Hospital.api.modules.address.entity.Province;
import com.Hospital.api.modules.address.repository.NationRepository;
import com.Hospital.api.modules.address.repository.ProvinceRepository;
import com.Hospital.api.modules.address.repository.WardRepository;
import com.Hospital.api.modules.patient.dto.request.AddPatientProfileRequest;
import com.Hospital.api.modules.patient.dto.request.CreatePatientProfileRequest;
import com.Hospital.api.modules.patient.dto.request.FindPatientCodeRequest;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.patient.repository.PatientProfileRepository;
import com.Hospital.api.modules.patient.service.impl.PatientProfileServicesImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PatientProfileServiceTest {

    @Mock
    private IAccountServices accountServices;
    @Mock
    private NationRepository nationRepository;
    @Mock
    private WardRepository wardRepository;
    @Mock
    private ProvinceRepository provinceRepository;
    @Mock
    private PatientProfileRepository patientProfileRepository;
    @Mock
    private IPatientServices patientServices;
    @Mock
    private IOTPServices otpServices;
    @Mock
    private IFirebaseServices firebaseServices;

    @InjectMocks
    private PatientProfileServicesImpl service;

    private Account account;
    private PatientProfile profile;

    @BeforeEach
    void setUp() {
        account = new Account();
        account.setUserId(UUID.randomUUID());
        account.setNumberOfProfile(1);
        profile = PatientProfile.builder()
                .patientProfileId(UUID.randomUUID())
                .account(account)
                .phoneNumber("0912345678")
                .fullName("Nguyen An")
                .gender(Gender.MALE)
                .build();
    }

    private CreatePatientProfileRequest request(int gender, String phone) {
        return new CreatePatientProfileRequest("Nguyen An", phone, LocalDate.of(2000, 1, 1), gender,
                1, "1 Le Loi", null, null, null);
    }

    @Test
    @DisplayName("Creating a profile beyond the limit of 10 is rejected")
    void create_limitReached() {
        account.setNumberOfProfile(10);
        when(accountServices.findAccountByToken("t")).thenReturn(account);

        assertThatThrownBy(() -> service.createPatientProfile("t", request(0, "0912345678")))
                .isInstanceOf(BadRequestException.class);
        verify(patientProfileRepository, never()).save(any());
    }

    @Test
    @DisplayName("Creating a profile counts it against the account")
    void create_incrementsCount() {
        when(accountServices.findAccountByToken("t")).thenReturn(account);
        when(wardRepository.findById(1)).thenReturn(Optional.of(new Ward()));
        when(patientProfileRepository.save(any(PatientProfile.class))).thenAnswer(i -> i.getArgument(0));

        service.createPatientProfile("t", request(0, "0912345678"));

        assertThat(account.getNumberOfProfile()).isEqualTo(2);
    }

    @Test
    @DisplayName("Gender other than 0 or 1 is rejected")
    void create_invalidGender() {
        when(accountServices.findAccountByToken("t")).thenReturn(account);
        when(wardRepository.findById(1)).thenReturn(Optional.of(new Ward()));

        assertThatThrownBy(() -> service.createPatientProfile("t", request(2, "0912345678")))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("Deleting a profile frees one slot on the account")
    void delete_freesSlot() {
        when(accountServices.findAccountByToken("t")).thenReturn(account);
        when(patientProfileRepository.findById(profile.getPatientProfileId())).thenReturn(Optional.of(profile));

        assertThat(service.deletePatientProfile("t", profile.getPatientProfileId())).isTrue();

        assertThat(profile.isDeleted()).isTrue();
        assertThat(account.getNumberOfProfile()).isZero();
    }

    @Test
    @DisplayName("A profile owned by another account cannot be changed")
    void delete_notOwner() {
        Account other = new Account();
        other.setUserId(UUID.randomUUID());
        when(accountServices.findAccountByToken("t")).thenReturn(other);
        when(patientProfileRepository.findById(profile.getPatientProfileId())).thenReturn(Optional.of(profile));

        assertThatThrownBy(() -> service.deletePatientProfile("t", profile.getPatientProfileId()))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("Update accepts the masked phone number only when its last digits match")
    void update_maskedPhone() {
        when(accountServices.findAccountByToken("t")).thenReturn(account);
        when(patientProfileRepository.findById(profile.getPatientProfileId())).thenReturn(Optional.of(profile));
        when(wardRepository.findById(1)).thenReturn(Optional.of(new Ward()));

        assertThatThrownBy(() -> service.updatePatientProfile(
                "t", profile.getPatientProfileId(), request(0, "*******9999")))
                .isInstanceOf(StatusCodeException.class);

        when(patientProfileRepository.save(any(PatientProfile.class))).thenAnswer(i -> i.getArgument(0));
        service.updatePatientProfile("t", profile.getPatientProfileId(), request(0, "*******5678"));
        assertThat(profile.getPhoneNumber()).isEqualTo("0912345678");
    }

    @Test
    @DisplayName("Adding a profile with a wrong OTP is rejected and the account is untouched")
    void add_wrongOtp() {
        profile.setAccount(null);
        when(accountServices.findAccountByToken("t")).thenReturn(account);
        when(patientProfileRepository.findById(profile.getPatientProfileId())).thenReturn(Optional.of(profile));
        when(otpServices.verifyOTP(profile, "123456")).thenReturn(false);

        assertThatThrownBy(() -> service.addPatientProfile(
                "t", new AddPatientProfileRequest(profile.getPatientProfileId(), "123456")))
                .isInstanceOf(BadRequestException.class);
        assertThat(account.getNumberOfProfile()).isEqualTo(1);
    }

    @Test
    @DisplayName("Adding a profile the account already owns is rejected before the OTP check")
    void add_alreadyOwned() {
        when(accountServices.findAccountByToken("t")).thenReturn(account);
        when(patientProfileRepository.findById(profile.getPatientProfileId())).thenReturn(Optional.of(profile));

        assertThatThrownBy(() -> service.addPatientProfile(
                "t", new AddPatientProfileRequest(profile.getPatientProfileId(), "123456")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("already belongs");
        verify(otpServices, never()).verifyOTP(any(PatientProfile.class), any());
        assertThat(account.getNumberOfProfile()).isEqualTo(1);
    }

    @Test
    @DisplayName("Moving a profile to another account frees the previous owner's slot")
    void add_fromOtherAccount_freesOldSlot() {
        Account newOwner = new Account();
        newOwner.setUserId(UUID.randomUUID());
        newOwner.setNumberOfProfile(0);
        when(accountServices.findAccountByToken("t")).thenReturn(newOwner);
        when(patientProfileRepository.findById(profile.getPatientProfileId())).thenReturn(Optional.of(profile));
        when(otpServices.verifyOTP(profile, "123456")).thenReturn(true);

        service.addPatientProfile("t", new AddPatientProfileRequest(profile.getPatientProfileId(), "123456"));

        assertThat(newOwner.getNumberOfProfile()).isEqualTo(1);
        assertThat(account.getNumberOfProfile()).isZero();
        assertThat(profile.getAccount()).isSameAs(newOwner);
    }

    @Test
    @DisplayName("Nurse search matches the name without accents and keeps the id filter raw")
    void searchPatientProfiles_normalizesName() {
        when(patientProfileRepository.findPatientProfiles("%nguyen an%", "0912")).thenReturn(List.of(profile));

        var result = service.searchPatientProfiles(" Nguyễn An ", " 0912 ");

        assertThat(result).hasSize(1);
    }

    @Test
    @DisplayName("Find patient code matches the name without accents")
    void findPatientCode_normalizesName() {
        Province province = new Province();
        province.setProvinceId(79);
        when(provinceRepository.findById(79)).thenReturn(Optional.of(province));
        when(patientProfileRepository.findPatientProfilesByInfo("%tran thi hoa%", 1990, 79, Gender.MALE))
                .thenReturn(List.of(profile));

        var result = service.findPatientCode(new FindPatientCodeRequest("Trần Thị Hòa", 1990, 79, Gender.MALE));

        assertThat(result).hasSize(1);
    }

    @Test
    @DisplayName("Find patient code shows only the last 4 digits of the identity number")
    void findPatientCode_masksIdentityNumber() {
        Province province = new Province();
        province.setProvinceId(79);
        profile.setIdentityNumber("079123456789");
        when(provinceRepository.findById(79)).thenReturn(Optional.of(province));
        when(patientProfileRepository.findPatientProfilesByInfo("%tran thi hoa%", 1990, 79, Gender.MALE))
                .thenReturn(List.of(profile));

        var result = service.findPatientCode(new FindPatientCodeRequest("Trần Thị Hòa", 1990, 79, Gender.MALE));

        assertThat(result.get(0).identityNumber()).isEqualTo("********6789");
    }

    @Test
    @DisplayName("Patient profile JSON never contains the OTP fields")
    void patientProfileJson_hidesOtp() throws Exception {
        profile.setOtp("123456");
        profile.setOtpCount(2);
        profile.setOtpExpiredAt(java.time.Instant.now());
        profile.setOtpCreatedAt(java.time.Instant.now());

        String json = new com.fasterxml.jackson.databind.ObjectMapper()
                .registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule())
                .writeValueAsString(profile);

        assertThat(json).doesNotContain("otp", "Otp");
    }

    @Test
    @DisplayName("Send OTP gives the same answer for an unknown profile and a wrong phone number")
    void sendOtp_uniformFailure() {
        UUID unknownId = UUID.randomUUID();
        when(patientProfileRepository.findById(unknownId)).thenReturn(java.util.Optional.empty());
        when(patientProfileRepository.findById(profile.getPatientProfileId())).thenReturn(java.util.Optional.of(profile));

        var unknown = org.assertj.core.api.Assertions.catchThrowableOfType(BadRequestException.class,
                () -> service.sendOTP(new SendOTPPatientProfileRequest(unknownId, "0900000000")));
        var wrongPhone = org.assertj.core.api.Assertions.catchThrowableOfType(BadRequestException.class,
                () -> service.sendOTP(new SendOTPPatientProfileRequest(profile.getPatientProfileId(), "0900000000")));

        assertThat(unknown).isNotNull();
        assertThat(wrongPhone).isNotNull();
        assertThat(unknown.getMessage()).isEqualTo(wrongPhone.getMessage());
        assertThat(unknown.getStatusCode()).isEqualTo(wrongPhone.getStatusCode());
        org.mockito.Mockito.verifyNoInteractions(otpServices);
    }

    @Test
    @DisplayName("Searching an unknown patient code returns an empty list, not a 404")
    void searchByPatientCode_unknownCode() {
        when(patientServices.findPatientByPatientCode("BN0"))
                .thenThrow(new com.Hospital.api.common.exception.NotFoundException("Can't find Patient"));

        assertThat(service.patientSearchByPatientCode("BN0")).isEmpty();
    }
}
