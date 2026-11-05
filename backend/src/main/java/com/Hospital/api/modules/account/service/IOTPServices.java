package com.Hospital.api.modules.account.service;

import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.account.entity.TemporaryUser;

public interface IOTPServices {
    String generateOTP(Account account);
    String generateOTP(TemporaryUser temporaryUser);
    String generateOTP(PatientProfile patientProfile);
    boolean verifyOTP(Account account, String otp);
    boolean verifyOTP(TemporaryUser temporaryUser, String otp);
    boolean verifyOTP(PatientProfile patientProfile, String otp);
}