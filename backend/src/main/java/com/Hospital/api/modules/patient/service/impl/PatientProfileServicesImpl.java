package com.Hospital.api.modules.patient.service.impl;

import com.Hospital.api.common.util.SearchText;
import com.Hospital.api.common.constant.Gender;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.common.exception.StatusCodeException;
import com.Hospital.api.integration.firebase.IFirebaseServices;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.account.service.IOTPServices;
import com.Hospital.api.modules.address.entity.Nation;
import com.Hospital.api.modules.address.entity.Province;
import com.Hospital.api.modules.address.entity.Ward;
import com.Hospital.api.modules.address.repository.NationRepository;
import com.Hospital.api.modules.address.repository.ProvinceRepository;
import com.Hospital.api.modules.address.repository.WardRepository;
import com.Hospital.api.modules.patient.dto.request.AddPatientProfileRequest;
import com.Hospital.api.modules.patient.dto.request.CreatePatientProfileRequest;
import com.Hospital.api.modules.patient.dto.request.FindPatientCodeRequest;
import com.Hospital.api.modules.patient.dto.request.NurseCreatePatientProfileRequest;
import com.Hospital.api.modules.patient.dto.request.NurseUpdatePatientProfileRequest;
import com.Hospital.api.modules.patient.dto.request.SendOTPPatientProfileRequest;
import com.Hospital.api.modules.patient.dto.response.PatientProfileItemResponse;
import com.Hospital.api.modules.patient.dto.response.PatientProfileResponse;
import com.Hospital.api.modules.patient.entity.Patient;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.patient.repository.PatientProfileRepository;
import com.Hospital.api.modules.patient.service.IPatientProfileServices;
import com.Hospital.api.modules.patient.service.IPatientServices;
import com.google.firebase.messaging.FirebaseMessagingException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PatientProfileServicesImpl implements IPatientProfileServices {
    private static final int MAX_PROFILES_PER_ACCOUNT = 10;

    // The OTP is delivered by pushing it to one fixed device that acts as an SMS gateway.
    @Value("${settings.fcm.token}")
    private String fcmToken;

    private final IAccountServices accountServices;
    private final NationRepository nationRepository;
    private final WardRepository wardRepository;
    private final ProvinceRepository provinceRepository;
    private final PatientProfileRepository patientProfileRepository;
    private final IPatientServices patientServices;
    private final IOTPServices otpServices;
    private final IFirebaseServices firebaseServices;

    public PatientProfileServicesImpl(
            IAccountServices accountServices,
            NationRepository nationRepository,
            WardRepository wardRepository,
            ProvinceRepository provinceRepository,
            PatientProfileRepository patientProfileRepository,
            IPatientServices patientServices,
            IOTPServices otpServices,
            IFirebaseServices firebaseServices
    ) {
        this.accountServices = accountServices;
        this.nationRepository = nationRepository;
        this.wardRepository = wardRepository;
        this.provinceRepository = provinceRepository;
        this.patientProfileRepository = patientProfileRepository;
        this.patientServices = patientServices;
        this.otpServices = otpServices;
        this.firebaseServices = firebaseServices;
    }

    @Override
    @Transactional
    public PatientProfile createPatientProfile(String token, CreatePatientProfileRequest request) {
        Account account = accountServices.findAccountByToken(token);
        int numberOfProfile = account.getNumberOfProfile();
        if (numberOfProfile >= MAX_PROFILES_PER_ACCOUNT) {
            throw new BadRequestException("Number of patient profile is limited", 10028);
        }

        Nation nation = findNation(request.nationId());
        Ward ward = findWard(request.wardId());
        Gender gender = toGender(request.gender());

        account.setNumberOfProfile(numberOfProfile + 1);
        accountServices.saveAccount(account);

        PatientProfile patientProfile = PatientProfile.builder()
                .email(request.email())
                .dateOfBirth(request.dateOfBirth())
                .fullName(request.fullName())
                .account(account)
                .identityNumber(request.identityNumber())
                .phoneNumber(request.phoneNumber())
                .gender(gender)
                .streetName(request.streetName())
                .ward(ward)
                .nation(nation)
                .build();

        return patientProfileRepository.save(patientProfile);
    }

    @Override
    public PatientProfileItemResponse updatePatientProfile(
            String token,
            UUID patientProfileId,
            CreatePatientProfileRequest request
    ) {
        PatientProfile patientProfile = getPatientProfileByTokenAndPatientProfileId(token, patientProfileId);

        patientProfile.setWard(findWard(request.wardId()));
        patientProfile.setStreetName(request.streetName());
        patientProfile.setEmail(request.email());

        String phoneNumber = request.phoneNumber();
        if (phoneNumber.startsWith("*")) {
            // The client sent back the masked number it was given: it must still match the stored one.
            String stored = patientProfile.getPhoneNumber();
            if (phoneNumber.length() < 4 || !stored.endsWith(phoneNumber.substring(phoneNumber.length() - 4))) {
                throw new StatusCodeException("Phone number not valid", 409);
            }
        } else {
            if (phoneNumber.length() != 10 || !phoneNumber.startsWith("0")) {
                throw new StatusCodeException("Phone number not valid", 409);
            }
            patientProfile.setPhoneNumber(phoneNumber);
        }

        // A profile already linked to a patient record keeps its identity data.
        if (patientProfile.getPatient() == null) {
            patientProfile.setNation(findNation(request.nationId()));
            patientProfile.setIdentityNumber(request.identityNumber());
            patientProfile.setFullName(request.fullName());
            patientProfile.setDateOfBirth(request.dateOfBirth());
            patientProfile.setGender(toGender(request.gender()));
        }

        return PatientProfileItemResponse.from(patientProfileRepository.save(patientProfile));
    }

    @Override
    public List<PatientProfileItemResponse> getActivePatientProfile(String token) {
        Account account = accountServices.findAccountByToken(token);
        return patientProfileRepository
                .findPatientProfilesByAccountAndDeletedIsFalse(account)
                .stream()
                .map(PatientProfileItemResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public boolean deletePatientProfile(String token, UUID patientProfileId) {
        PatientProfile patientProfile = getPatientProfileByTokenAndPatientProfileId(token, patientProfileId);
        patientProfile.setDeleted(true);
        patientProfileRepository.save(patientProfile);

        // Free the slot, otherwise an account could never go below its profile limit again.
        Account account = patientProfile.getAccount();
        if (account != null && account.getNumberOfProfile() > 0) {
            account.setNumberOfProfile(account.getNumberOfProfile() - 1);
            accountServices.saveAccount(account);
        }
        return true;
    }

    @Override
    public boolean deletePatientProfileAdmin(UUID patientProfileId) {
        PatientProfile patientProfile = findById(patientProfileId);
        patientProfile.setDeleted(true);
        patientProfileRepository.save(patientProfile);
        return true;
    }

    @Override
    public PatientProfile restorePatientProfileAdmin(UUID patientProfileId) {
        PatientProfile patientProfile = findById(patientProfileId);
        patientProfile.setDeleted(false);
        return patientProfileRepository.save(patientProfile);
    }

    @Override
    public PatientProfile getPatientProfileById(String token, UUID patientProfileId) {
        return getPatientProfileByTokenAndPatientProfileId(token, patientProfileId);
    }

    @Override
    public PatientProfileResponse getPatientProfileByIdAdmin(UUID patientProfileId) {
        return PatientProfileResponse.detailed(findById(patientProfileId));
    }

    @Override
    public List<PatientProfileItemResponse> searchPatientProfiles(String patientName, String identityNumber) {
        return patientProfileRepository
                .findPatientProfiles(SearchText.likePattern(patientName), identityNumber.trim())
                .stream()
                .map(PatientProfileItemResponse::unmasked)
                .toList();
    }

    @Override
    public PatientProfileItemResponse nurseUpdatePatientProfile(NurseUpdatePatientProfileRequest request) {
        PatientProfile patientProfile = findById(request.patientProfileId());
        if (patientProfile.isDeleted()) {
            throw new NotFoundException("Patient profile not found");
        }

        patientProfile.setIdentityNumber(request.identityNumber());
        patientProfileRepository.save(patientProfile);

        Patient patient = patientServices.createPatient(request.identityNumber(), patientProfile);
        patientProfile.setPatient(patient);
        patientProfileRepository.save(patientProfile);

        return PatientProfileItemResponse.unmasked(patientProfile);
    }

    @Override
    public PatientProfileItemResponse nurseCreatePatientProfile(NurseCreatePatientProfileRequest request) {
        Nation nation = findNation(request.nationId());
        Ward ward = findWard(request.wardId());
        if (request.gender() != Gender.MALE && request.gender() != Gender.FEMALE) {
            throw new BadRequestException("Gender not valid");
        }

        PatientProfile patientProfile = PatientProfile.builder()
                .dateOfBirth(request.dateOfBirth())
                .fullName(request.fullName())
                .account(null)
                .identityNumber(request.identityNumber())
                .phoneNumber(request.phoneNumber())
                .gender(request.gender())
                .streetName(request.streetName())
                .ward(ward)
                .nation(nation)
                .build();
        patientProfileRepository.save(patientProfile);

        Patient patient = patientServices.createPatient(request.identityNumber(), patientProfile);
        patientProfile.setPatient(patient);
        patientProfileRepository.save(patientProfile);

        return PatientProfileItemResponse.unmasked(patientProfile);
    }

    @Override
    public List<PatientProfileItemResponse> patientSearchByPatientCode(String patientCode) {
        Patient patient;
        try {
            patient = patientServices.findPatientByPatientCode(patientCode);
        } catch (NotFoundException unknownCode) {
            // Same answer as a patient with no profiles, so codes cannot be probed one by one
            return List.of();
        }
        return patient.getPatientProfiles().stream()
                .filter(patientProfile -> !patientProfile.isDeleted())
                .map(PatientProfileItemResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public PatientProfileItemResponse addPatientProfile(String authorization, AddPatientProfileRequest request) {
        Account account = accountServices.findAccountByToken(authorization);
        int numberOfProfile = account.getNumberOfProfile();
        if (numberOfProfile >= MAX_PROFILES_PER_ACCOUNT) {
            throw new BadRequestException("Number of patient profile is limited", 10028);
        }

        PatientProfile patientProfile = patientProfileRepository.findById(request.patientProfileId())
                .filter(profile -> !profile.isDeleted())
                .orElseThrow(() -> new NotFoundException("Patient Profile not found", 10006));

        if (patientProfile.getAccount() != null
                && patientProfile.getAccount().getUserId().equals(account.getUserId())) {
            throw new BadRequestException("Patient profile already belongs to this account");
        }

        if (!otpServices.verifyOTP(patientProfile, request.otp())) {
            throw new BadRequestException("OTP not valid", 10008);
        }

        account.setNumberOfProfile(numberOfProfile + 1);
        accountServices.saveAccount(account);

        // The previous owner loses this profile, so free its slot
        Account previousAccount = patientProfile.getAccount();
        if (previousAccount != null && previousAccount.getNumberOfProfile() > 0) {
            previousAccount.setNumberOfProfile(previousAccount.getNumberOfProfile() - 1);
            accountServices.saveAccount(previousAccount);
        }

        patientProfile.setAccount(account);
        patientProfileRepository.save(patientProfile);

        return PatientProfileItemResponse.from(patientProfile);
    }

    @Override
    public List<PatientProfileItemResponse> findPatientCode(FindPatientCodeRequest request) {
        Province province = provinceRepository.findById(request.provinceId())
                .orElseThrow(() -> new NotFoundException("Province not found"));

        return patientProfileRepository
                .findPatientProfilesByInfo(
                        SearchText.likePattern(request.fullName()),
                        request.yearOfBirth(),
                        province.getProvinceId(),
                        request.gender()
                )
                .stream()
                .map(profile -> PatientProfileItemResponse.from(profile).withMaskedIdentity())
                .toList();
    }

    @Override
    public boolean sendOTP(SendOTPPatientProfileRequest request) {
        // An unknown profile and a wrong phone number get the same answer, so profile ids cannot be probed
        PatientProfile patientProfile = patientProfileRepository.findById(request.patientProfileId())
                .filter(profile -> !profile.isDeleted())
                .filter(profile -> request.phoneNumber() != null
                        && request.phoneNumber().equals(profile.getPhoneNumber()))
                .orElseThrow(() -> new BadRequestException("Phone number not valid", 10007));

        String otp = otpServices.generateOTP(patientProfile);
        String message = "Mã xác nhận của bạn là: " + otp;
        Map<String, String> data = new HashMap<>();
        data.put("phoneNumber", patientProfile.getPhoneNumber());
        data.put("message", message);
        try {
            firebaseServices.sendNotification(fcmToken, "OTP", message, data);
        } catch (FirebaseMessagingException ignored) {
            // Firebase is not configured in local/test environments; the OTP is still stored.
        }
        return true;
    }

    private PatientProfile findById(UUID patientProfileId) {
        return patientProfileRepository.findById(patientProfileId)
                .orElseThrow(() -> new NotFoundException("Patient profile not found"));
    }

    private Nation findNation(Integer nationId) {
        if (nationId == null) {
            return null;
        }
        return nationRepository.findById(nationId)
                .orElseThrow(() -> new NotFoundException("Nation not found"));
    }

    private Ward findWard(Integer wardId) {
        return wardRepository.findById(wardId)
                .orElseThrow(() -> new NotFoundException("Ward not found"));
    }

    private Gender toGender(Integer gender) {
        if (gender == null || (gender != 0 && gender != 1)) {
            throw new BadRequestException("Gender not valid");
        }
        return Gender.values()[gender];
    }

    private PatientProfile getPatientProfileByTokenAndPatientProfileId(String token, UUID patientProfileId) {
        Account account = accountServices.findAccountByToken(token);
        PatientProfile patientProfile = findById(patientProfileId);

        if (patientProfile.getAccount() == null
                || !patientProfile.getAccount().getUserId().equals(account.getUserId())) {
            throw new BadRequestException("Patient profile not belong to this account");
        }
        if (patientProfile.isDeleted()) {
            throw new NotFoundException("Patient profile not found");
        }
        return patientProfile;
    }
}
