package com.Hospital.api.services;

import com.Hospital.api.entity.Account;
import com.Hospital.api.entity.PatientProfile;
import com.Hospital.api.entity.TemporaryUser;

public interface IOTPServices {
    String generateOTP(Account account);
    String generateOTP(TemporaryUser temporaryUser);
    String generateOTP(PatientProfile patientProfile);
    boolean verifyOTP(Account account, String otp);
    boolean verifyOTP(TemporaryUser temporaryUser, String otp);
    boolean verifyOTP(PatientProfile patientProfile, String otp);
}