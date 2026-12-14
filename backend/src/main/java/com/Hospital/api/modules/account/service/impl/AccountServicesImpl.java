package com.Hospital.api.modules.account.service.impl;

import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.staff.entity.Nurse;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.staff.entity.Staff;
import com.Hospital.api.modules.account.entity.TemporaryUser;
import com.Hospital.api.modules.account.repository.AccountRepository;
import com.Hospital.api.modules.staff.repository.DoctorRepository;
import com.Hospital.api.modules.schedule.repository.DoctorScheduleRepository;
import com.Hospital.api.modules.patient.repository.PatientProfileRepository;
import com.Hospital.api.modules.staff.repository.StaffRepository;
import com.Hospital.api.modules.account.repository.TemporaryUserRepository;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.integration.cloudinary.ICloudinaryServices;
import com.Hospital.api.modules.account.service.IDeviceServices;
import com.Hospital.api.integration.firebase.IFirebaseServices;
import com.Hospital.api.integration.msgraph.IMSGraphServices;
import com.Hospital.api.modules.account.service.IOTPServices;
import com.Hospital.api.modules.staff.constant.NurseType;
import com.Hospital.api.modules.account.constant.Role;
import com.Hospital.api.modules.account.constant.RoleCommon;
import com.Hospital.api.modules.account.dto.request.ChangePasswordRequest;
import com.Hospital.api.modules.account.dto.request.ForgetPasswordDataRequest;
import com.Hospital.api.modules.account.dto.request.RegisterRequest;
import com.Hospital.api.modules.account.dto.request.UpdateDeviceInfoRequest;
import com.Hospital.api.modules.account.dto.response.CheckTokenResponse;
import com.Hospital.api.modules.account.dto.response.DeviceResponse;
import com.Hospital.api.modules.account.dto.response.AccountResponse;
import com.Hospital.api.modules.account.dto.response.FilteredAccountsResponse;
import com.Hospital.api.common.exception.AccessDeniedException;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.security.CustomUserDetails;
import com.Hospital.api.security.JwtTokenProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import com.google.firebase.messaging.FirebaseMessagingException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

import static com.Hospital.api.modules.account.constant.Role.PATIENT;

@Service
@RequiredArgsConstructor
public class AccountServicesImpl implements IAccountServices {

    private final AccountRepository accountRepository;
    private final DoctorScheduleRepository doctorScheduleRepository;
    private final PatientProfileRepository patientProfileRepository;
    private final DoctorRepository doctorRepository;
    private final StaffRepository staffRepository;
    private final PasswordEncoder passwordEncoder;
    private final IOTPServices otpServices;
    private final IFirebaseServices firebaseServices;
    private final TemporaryUserRepository temporaryUserRepository;
    private final IMSGraphServices graphServices;
    private final JwtTokenProvider tokenProvider;
    private final IDeviceServices deviceServices;
    private final ICloudinaryServices cloudinaryServices;
    @Value("${settings.fcm.token}")
    private String fcmToken;

    @Override
    public Account findAccount(String emailOrPhone) {
        if (emailOrPhone.contains("@")) {
            return accountRepository.findAccountByEmailAndDeletedIsFalse(emailOrPhone);
        } else {
            return accountRepository.findAccountByPhoneNumberAndDeletedIsFalse(emailOrPhone);
        }
    }

    @Override
    public boolean loginWithPassword(String emailOrPhone,
                                     String password) {
        return authenticateWithPassword(emailOrPhone, password) != null;
    }

    @Override
    public boolean loginWithOtp(String emailOrPhone,
                                String otp) {
        return authenticateWithOtp(emailOrPhone, otp) != null;
    }

    @Override
    public Account authenticateWithPassword(String emailOrPhone,
                                            String password) {
        Account account = findAccount(emailOrPhone);
        if (account == null) {
            return null;
        }
        return passwordEncoder.matches(password, account.getPassword()) ? account : null;
    }

    @Override
    public Account authenticateWithOtp(String emailOrPhone,
                                       String otp) {
        Account account = findAccount(emailOrPhone);
        if (account == null) {
            return null;
        }
        if (otp == null || otp.isBlank()) {
            return null;
        }
        return otpServices.verifyOTP(account, otp) ? account : null;
    }

    @Override
    @Transactional
    public boolean checkAccountExistAndSendOtp(String emailOrPhone) throws FirebaseMessagingException {
        Account account = findAccount(emailOrPhone);
        if (account != null) {
            return false;
        }

        if (emailOrPhone.contains("@")) {
            return true;
        }

        // If temporary user already exists, delete it
        temporaryUserRepository.findTemporaryUserByPhoneNumber(emailOrPhone)
                .ifPresent(temporaryUserRepository::delete);

        TemporaryUser temporaryUser = new TemporaryUser();
        temporaryUser.setPhoneNumber(emailOrPhone);

        String otp = otpServices.generateOTP(temporaryUser);
        Map<String, String> data = new HashMap<>();
        data.put("phoneNumber", emailOrPhone);
        data.put("message", "Mã xác nhận của bạn là: " + otp);

        firebaseServices.sendNotification(
                fcmToken,
                "OTP",
                "Mã xác nhận của bạn là: " + otp,
                data
        );

        return true;
    }

    @Override
    @Transactional
    public Account register(RegisterRequest request) {
        Account account = findAccount(request.phoneNumber());
        if (account != null) {
            throw new BadRequestException("Account already exist");
        }

        TemporaryUser user = temporaryUserRepository.findTemporaryUserByPhoneNumber(request.phoneNumber())
                .orElseThrow(() -> new BadRequestException("Invalid request"));

        String otp = request.otp();
        if (otp == null || otp.isBlank()) {
            throw new BadRequestException("OTP is not valid");
        }

        if (!otpServices.verifyOTP(user, otp)) {
            throw new BadRequestException("OTP is not correct");
        }

        temporaryUserRepository.delete(user);

        account = new Account();
        account.setPhoneNumber(request.phoneNumber());
        account.setPassword(passwordEncoder.encode(request.password()));
        account.setFullName(request.fullName());
        account.setDeleted(false);

        return accountRepository.save(account);
    }

    @Override
    public boolean sendOTP(String emailOrPhone) throws FirebaseMessagingException {
        Account account = findAccount(emailOrPhone);
        if (account == null) {
            return false;
        }

        String otp = otpServices.generateOTP(account);

        if (emailOrPhone.contains("@")) {
            boolean result = graphServices.sendEmail(
                    emailOrPhone,
                    "Mã xác nhận đăng nhập",
                    "Mã xác nhận đăng nhập Hospital Management của bạn là: " + otp
            );
            if (!result) {
                throw new BadRequestException("An error occurred while sending email");
            }
        } else {
            Map<String, String> data = new HashMap<>();
            data.put("phoneNumber", emailOrPhone);
            data.put("message", "Mã xác nhận của bạn là: " + otp);
            firebaseServices.sendNotification(
                    fcmToken,
                    "OTP",
                    "Mã xác nhận của bạn là: " + otp,
                    data
            );
        }
        return true;
    }

    @Override
    public CheckTokenResponse checkToken(Account account) {
        if (account == null) {
            return CheckTokenResponse.builder()
                    .valid(false)
                    .role(null)
                    .fullName(null)
                    .balance(null)
                    .build();
        }

        String role = getRoleFromAccount(account);
        Staff staff = account.getStaff();
        NurseType nurseType = null;
        if (Objects.equals(role, "Nurse") || Objects.equals(role, "HeadNurse")) {
            nurseType = ((Nurse) account.getStaff()).getNurseType();
        }
        return CheckTokenResponse.builder()
                .valid(true)
                .role(role)
                .nurseType(nurseType)
                .fullName(account.getFullName())
                .balance(account.getBalance())
                .phoneNumber(account.getPhoneNumber())
                .createdAt(account.getCreatedAt())
                .numberOfProfile(account.getNumberOfProfile())
                .avatar(staff != null ? staff.getAvatar() : account.getAvatar())
                .build();
    }

    /**
     * The account of the request in progress. The JWT filter already validated the token and loaded
     * the account into the security context, so reuse it and only fall back to the token lookup when
     * there is none (for example outside a web request).
     */
    private Account currentAccount(String token) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails principal) {
            return principal.getAccount();
        }
        return findAccountByToken(token);
    }

    @Override
    public Account findAccountByToken(String token) {
        token = token.substring(7); // Remove "Bearer " prefix
        boolean isValid = false;
        try {
            isValid = tokenProvider.validateToken(token);
        } catch (Exception ignored) {
        }
        if (!isValid) {
            return null;
        }

        String userId = tokenProvider.getUserIdFromJwt(token);
        Account account = accountRepository.findAccountByUserIdAndDeletedIsFalse(UUID.fromString(userId));

        if (account == null) {
            throw new AccessDeniedException("Token is not valid");
        }

        return account;
    }

    @Override
    public Map<String, String> checkInfo(Account account) {
        if (account == null) {
            return null;
        }

        String fullName = account.getFullName();
        String role = getRoleFromAccount(account);
        NurseType nurseType = null;
        if (Objects.equals(role, "Nurse") || Objects.equals(role, "HeadNurse")) {
            nurseType = ((Nurse) account.getStaff()).getNurseType();
        }

        Map<String, String> data = new HashMap<>();
        data.put("fullName", fullName);
        data.put("role", role);
        data.put("nurseType", nurseType == null ? null : nurseType.toString());

        return data;
    }

    @Override
    public String otpTest(String phone) {
        try {
            if (phone.contains("@")) {
                Account account = accountRepository.findAccountByEmailAndDeletedIsFalse(phone);
                return account.getOtp();
            }
            Account account = accountRepository.findUserByPhoneNumber(phone);
            return account.getOtp();
        } catch (Exception e) {
            Optional<TemporaryUser> temporaryUser = temporaryUserRepository.findTemporaryUserByPhoneNumber(phone);
            return temporaryUser
                    .map(TemporaryUser::getOtp)
                    .map(String::valueOf)
                    .orElse("Not Found");
        }
    }

    private String getRoleFromAccount(Account account) {
        String role = "User";
        if (account.getStaff() != null) {
            String[] roleNames = account.getStaff().getClass().getName().split("\\.");
            role = roleNames[roleNames.length - 1];

            if (Objects.equals(role, "Doctor")) {
                if (((Doctor) account.getStaff()).isHeadOfDepartment()) {
                    role = "HeadDoctor";
                }
            } else if (Objects.equals(role, "Nurse")) {
                if (((Nurse) account.getStaff()).isHeadOfDepartment()) {
                    role = "HeadNurse";
                }
            }
        }
        return role;
    }

    @Override
    public FilteredAccountsResponse getPaginationFilteredAccounts(
            String search,
            int page,
            int limit,
            List<Role> accountRole,
            List<Boolean> accountStatus
    ) {
        boolean hasPatientRole = accountRole == null || accountRole.isEmpty() || accountRole.contains(PATIENT);
        int safePage = Math.max(page, 0);
        int safeLimit = Math.max(limit, 1);
        Pageable pageable = PageRequest.of(safePage, safeLimit);
        Page<Account> accounts;

        if (hasPatientRole) {
            List<String> classes = RoleCommon.getStringClassesByRoles(accountRole);
            accounts = accountRepository.findAccount(
                    search,
                    accountStatus,
                    classes,
                    pageable
            );
        } else {
            List<Class<? extends Staff>> classes = RoleCommon.getClassesByRoles(accountRole);
            accounts = accountRepository.findAccountWithoutPatient(
                    search,
                    accountStatus,
                    classes,
                    pageable
            );
        }

        List<AccountResponse> response = accounts.getContent().stream()
                .map(AccountResponse::from)
                .toList();

        return FilteredAccountsResponse.builder()
                .accounts(response)
                .total((int) accounts.getTotalElements())
                .page(safePage)
                .limit(safeLimit)
                .build();
    }

    @Override
    public AccountResponse getAccountById(UUID userId) {
        return accountRepository.findById(userId)
                .map(AccountResponse::from)
                .orElseThrow(() -> new NotFoundException("Account not found"));
    }

    @Override
    @Transactional
    public boolean deleteAccount(UUID userID) {
        Account account = accountRepository.findById(userID)
                .filter(acc -> !acc.isDeleted())
                .orElseThrow(() -> new NotFoundException("Account not found"));

        account.setDeleted(true);

        Staff staff = account.getStaff();
        if (staff != null) {
            staff.setDeleted(true);
            staffRepository.save(staff);

            if (staff instanceof Doctor doctor) {
                if (doctor.isHeadOfDepartment()) {
                    doctor.setHeadOfDepartment(false);
                    doctorRepository.save(doctor);
                }

                List<DoctorSchedule> schedules = doctor.getDoctorSchedules();
                if (schedules != null && !schedules.isEmpty()) {
                    schedules.forEach(schedule -> {
                        schedule.setDeleted(true);
                        doctorScheduleRepository.save(schedule);
                    });
                }
            } else if (staff instanceof Nurse nurse && nurse.isHeadOfDepartment()) {
                nurse.setHeadOfDepartment(false);
                staffRepository.save(nurse);
            }
        }

        List<PatientProfile> patientProfile = account.getPatientProfile();
        if (patientProfile != null && !patientProfile.isEmpty()) {
            patientProfile.forEach(profile -> {
                profile.setDeleted(true);
                patientProfileRepository.save(profile);
            });
        }

        accountRepository.save(account);
        return true;
    }

    @Override
    @Transactional
    public AccountResponse restoreAccount(UUID userId) {
        Account account = accountRepository.findById(userId)
                .filter(Account::isDeleted)
                .orElseThrow(() -> new NotFoundException("Account not found"));

        account.setDeleted(false);

        Staff staff = account.getStaff();
        if (staff != null) {
            staff.setDeleted(false);
            staffRepository.save(staff);
        }

        List<PatientProfile> patientProfile = account.getPatientProfile();
        if (patientProfile != null && !patientProfile.isEmpty()) {
            patientProfile.forEach(profile -> {
                profile.setDeleted(false);
                patientProfileRepository.save(profile);
            });
        }

        return AccountResponse.from(accountRepository.save(account));
    }

    @Override
    public boolean sendOTPForgetPassword(String phoneNumber) throws FirebaseMessagingException {
        Account account = findAccount(phoneNumber);
        if (account == null) {
            throw new NotFoundException("Account not found: " + phoneNumber);
        }

        String otp = otpServices.generateOTP(account);

        Map<String, String> data = new HashMap<>();
        data.put("phoneNumber", phoneNumber);
        data.put("message", "Mã xác nhận của bạn là: " + otp);
        firebaseServices.sendNotification(
                fcmToken,
                "OTP",
                "Mã xác nhận của bạn là: " + otp,
                data
        );

        return true;
    }

    @Override
    public boolean verifyForgetPassword(ForgetPasswordDataRequest request) {
        Account account = findAccount(request.phoneNumber());
        if (account == null) {
            throw new BadRequestException("OTP is not valid");
        }

        if (request.newPassword() == null || !request.newPassword().equals(request.confirmNewPassword())) {
            throw new BadRequestException("Password not matched");
        }

        String otp = request.otp();
        if (otp == null || otp.isBlank()) {
            throw new BadRequestException("OTP is not valid");
        }

        if (!otpServices.verifyOTP(account, otp)) {
            throw new BadRequestException("OTP is not valid");
        }

        account.setPassword(passwordEncoder.encode(request.newPassword()));
        accountRepository.save(account);

        return true;
    }

    @Override
    public boolean changePassword(String token,
                                  ChangePasswordRequest request) {
        Account account = findAccountByToken(token);

        if (!request.newPassword().equals(request.confirmNewPassword())) {
            throw new BadRequestException("Password not matched", 10001);
        }

        if (!passwordEncoder.matches(request.oldPassword(), account.getPassword())) {
            throw new BadRequestException("Current password is not correct", 10002);
        }

        if (passwordEncoder.matches(request.newPassword(), account.getPassword())) {
            throw new BadRequestException("New password is the same as old password", 10003);
        }

        if (!request.newPassword().matches("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,}$")) {
            throw new BadRequestException("Password is not valid", 10004);
        }

        account.setPassword(passwordEncoder.encode(request.newPassword()));
        accountRepository.save(account);

        return true;
    }

    @Override
    public boolean updateDeviceInfo(String token,
                                    UpdateDeviceInfoRequest request) {
        Account account = currentAccount(token);
        return deviceServices.updateDeviceInfo(request, account, tokenProvider.getTokenIdFromJwt(token.substring(7)));
    }

    @Override
    public boolean logout(String token) {
        String tokenId = tokenProvider.getTokenIdFromJwt(token.substring(7));
        return deviceServices.deleteDeviceJwtToken(tokenId);
    }

    @Override
    public List<DeviceResponse> getDevices(String token) {
        Account account = currentAccount(token);
        String tokenId = tokenProvider.getTokenIdFromJwt(token.substring(7));
        return deviceServices.getDevicesByAccount(account, tokenId);
    }

    @Override
    public boolean remoteLogout(String logoutTokenId,
                                String token) {
        Account account = currentAccount(token);
        return deviceServices.remoteLogout(account, logoutTokenId);
    }

    @Override
    public boolean remoteLogoutAll(String token) {
        Account account = currentAccount(token);
        String tokenId = tokenProvider.getTokenIdFromJwt(token.substring(7));
        return deviceServices.remoteLogoutAll(account, tokenId);
    }

    @Override
    public void saveAccount(Account account) {
        accountRepository.save(account);
    }

    @Override
    public CheckTokenResponse updateProfile(String token,
                                            MultipartFile avatar,
                                            String fullName) {
        Account account = findAccountByToken(token);
        account.setFullName(fullName);

        if (avatar != null && !avatar.isEmpty()) {
            String avatarUrl = cloudinaryServices.uploadFile(avatar);
            account.setAvatar(avatarUrl);
        }
        accountRepository.save(account);

        return CheckTokenResponse.builder()
                .valid(true)
                .role(getRoleFromAccount(account))
                .fullName(account.getFullName())
                .balance(account.getBalance())
                .phoneNumber(account.getPhoneNumber())
                .createdAt(account.getCreatedAt())
                .numberOfProfile(account.getNumberOfProfile())
                .avatar(account.getAvatar())
                .build();
    }
}