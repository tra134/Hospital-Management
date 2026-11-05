package com.Hospital.api.modules.account.service.impl;

import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.account.entity.TemporaryUser;
import com.Hospital.api.modules.account.repository.AccountRepository;
import com.Hospital.api.modules.patient.repository.PatientProfileRepository;
import com.Hospital.api.modules.account.repository.TemporaryUserRepository;
import com.Hospital.api.modules.account.service.IOTPServices;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Date;
import java.util.Objects;

@Service
public class OTPServicesImpl implements IOTPServices {

    private static final long OTP_VALIDITY_MS = 5 * 60 * 1000L; //~5 minutes
    private static final int MAX_OTP_ATTEMPTS = 5;

    private final SecureRandom secureRandom = new SecureRandom();

    private final AccountRepository accountRepository;
    private final TemporaryUserRepository temporaryUserRepository;
    private final PatientProfileRepository patientProfileRepository;

    public OTPServicesImpl(AccountRepository accountRepository,
                           TemporaryUserRepository temporaryUserRepository,
                           PatientProfileRepository patientProfileRepository) {
        this.accountRepository = accountRepository;
        this.temporaryUserRepository = temporaryUserRepository;
        this.patientProfileRepository = patientProfileRepository;
    }

    @Override
    public String generateOTP(Account account) {
        if (account == null) {
            throw new IllegalArgumentException("Account is null");
        }

        // Reuse existing OTP if it was created less than 5 minutes ago
        if (account.getOtpCreatedAt() != null
                && account.getOtpCreatedAt().after(new Date(System.currentTimeMillis() - OTP_VALIDITY_MS))) {
            return account.getOtp();
        }

        String otp = generateSixDigitOtp();
        account.setOtp(otp);
        account.setOtpCount(0);
        account.setOtpCreatedAt(new Date());
        account.setOtpExpiredAt(new Date(System.currentTimeMillis() + OTP_VALIDITY_MS));

        accountRepository.save(account);
        return otp;
    }

    @Override
    public String generateOTP(TemporaryUser temporaryUser) {
        if (temporaryUser == null) {
            throw new IllegalArgumentException("Temporary user is null");
        }

        String otp = generateSixDigitOtp();
        temporaryUser.setOtp(otp);
        temporaryUser.setOtpCount(0);
        temporaryUser.setOtpCreatedAt(new Date());
        temporaryUser.setOtpExpiredAt(new Date(System.currentTimeMillis() + OTP_VALIDITY_MS));

        temporaryUserRepository.save(temporaryUser);
        return otp;
    }

    @Override
    public String generateOTP(PatientProfile patientProfile) {
        if (patientProfile == null) {
            throw new IllegalArgumentException("Patient profile is null");
        }

        String otp = generateSixDigitOtp();
        patientProfile.setOtp(otp);
        patientProfile.setOtpCount(0);
        patientProfile.setOtpCreatedAt(new Date());
        patientProfile.setOtpExpiredAt(new Date(System.currentTimeMillis() + OTP_VALIDITY_MS));

        patientProfileRepository.save(patientProfile);
        return otp;
    }

    @Override
    public boolean verifyOTP(Account account,
                             String otp) {
        if (account == null) {
            throw new IllegalArgumentException("Account is null");
        }
        if (!isOtpWindowValid(account.getOtpCreatedAt(), account.getOtpExpiredAt())) {
            return false;
        }
        if (nullSafeCount(account.getOtpCount()) >= MAX_OTP_ATTEMPTS) {
            return false;
        }

        if (!Objects.equals(account.getOtp(), otp)) {
            account.setOtpCount(nullSafeCount(account.getOtpCount()) + 1);
            accountRepository.save(account);
            return false;
        }

        clearOtp(account);
        accountRepository.save(account);
        return true;
    }

    @Override
    public boolean verifyOTP(TemporaryUser temporaryUser,
                             String otp) {
        if (temporaryUser == null) {
            throw new IllegalArgumentException("Temporary user is null");
        }
        if (!isOtpWindowValid(temporaryUser.getOtpCreatedAt(), temporaryUser.getOtpExpiredAt())) {
            return false;
        }
        if (nullSafeCount(temporaryUser.getOtpCount()) >= MAX_OTP_ATTEMPTS) {
            return false;
        }

        if (!Objects.equals(temporaryUser.getOtp(), otp)) {
            temporaryUser.setOtpCount(nullSafeCount(temporaryUser.getOtpCount()) + 1);
            temporaryUserRepository.save(temporaryUser);
            return false;
        }

        clearOtp(temporaryUser);
        temporaryUserRepository.save(temporaryUser);
        return true;
    }

    @Override
    public boolean verifyOTP(PatientProfile patientProfile,
                             String otp) {
        if (patientProfile == null) {
            throw new IllegalArgumentException("Patient profile is null");
        }
        if (!isOtpWindowValid(patientProfile.getOtpCreatedAt(), patientProfile.getOtpExpiredAt())) {
            return false;
        }
        if (nullSafeCount(patientProfile.getOtpCount()) >= MAX_OTP_ATTEMPTS) {
            return false;
        }

        if (!Objects.equals(patientProfile.getOtp(), otp)) {
            patientProfile.setOtpCount(nullSafeCount(patientProfile.getOtpCount()) + 1);
            patientProfileRepository.save(patientProfile);
            return false;
        }

        clearOtp(patientProfile);
        patientProfileRepository.save(patientProfile);
        return true;
    }

    private String generateSixDigitOtp() {
        int otp = secureRandom.nextInt(1_000_000); // 0–999999
        return String.format("%06d", otp);
    }

    private boolean isOtpWindowValid(Date createdAt,
                                     Date expiredAt) {
        if (createdAt == null) {
            return false;
        }
        return expiredAt != null && expiredAt.after(new Date());
    }


    private int nullSafeCount(Integer count) {
        return count == null ? 0 : count;
    }


    private void clearOtp(Account account) {
        account.setOtp(null);
        account.setOtpCount(0);
        account.setOtpCreatedAt(null);
        account.setOtpExpiredAt(null);
    }

    private void clearOtp(TemporaryUser temporaryUser) {
        temporaryUser.setOtp(null);
        temporaryUser.setOtpCount(0);
        temporaryUser.setOtpCreatedAt(null);
        temporaryUser.setOtpExpiredAt(null);
    }

    private void clearOtp(PatientProfile patientProfile) {
        patientProfile.setOtp(null);
        patientProfile.setOtpCount(0);
        patientProfile.setOtpCreatedAt(null);
        patientProfile.setOtpExpiredAt(null);
    }
}