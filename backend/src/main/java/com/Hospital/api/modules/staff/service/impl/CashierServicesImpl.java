package com.Hospital.api.modules.staff.service.impl;

import com.Hospital.api.modules.inpatient.service.impl.InpatientServicesImpl;
import com.Hospital.api.modules.payment.constant.Fee;
import com.Hospital.api.modules.inpatient.constant.HospitalAdmissionState;
import com.Hospital.api.modules.payment.constant.PaymentMethod;
import com.Hospital.api.modules.payment.constant.PaymentType;
import com.Hospital.api.modules.payment.constant.TransactionStatus;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.staff.entity.Cashier;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.examination.entity.MedicalTest;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.staff.entity.Staff;
import com.Hospital.api.modules.payment.entity.Transaction;
import com.Hospital.api.modules.payment.dto.request.PayMedicalTestRequest;
import com.Hospital.api.modules.payment.dto.request.CashierPaymentRequest;
import com.Hospital.api.modules.inpatient.dto.request.HospitalAdmissionInvoiceRequest;
import com.Hospital.api.modules.payment.dto.response.PaymentResponse;
import com.Hospital.api.modules.payment.dto.response.BillDetailsResponse;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.modules.inpatient.repository.HospitalAdmissionRepository;
import com.Hospital.api.modules.examination.repository.MedicalTestRepository;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.staff.service.ICashierServices;
import com.Hospital.api.modules.payment.service.IPaymentServices;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;

@Service
public class CashierServicesImpl implements ICashierServices {
    private final MedicalTestRepository medicalTestRepository;
    private final HospitalAdmissionRepository hospitalAdmissionRepository;
    private final IPaymentServices paymentServices;
    private final IAccountServices accountServices;
    private final InpatientServicesImpl inpatientServices;

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    public CashierServicesImpl(
            MedicalTestRepository medicalTestRepository,
            HospitalAdmissionRepository hospitalAdmissionRepository,
            IPaymentServices paymentServices,
            IAccountServices accountServices,
            InpatientServicesImpl inpatientServices
    ) {
        this.medicalTestRepository = medicalTestRepository;
        this.hospitalAdmissionRepository = hospitalAdmissionRepository;
        this.paymentServices = paymentServices;
        this.accountServices = accountServices;
        this.inpatientServices = inpatientServices;
    }

    @Override
    public BillDetailsResponse getPaymentDetails(String paymentCode) {
        PatientProfile patientProfile;
        UUID id;
        BigDecimal amount;
        LocalDate date;
        PaymentType paymentType;
        String note = "";

        if (paymentCode.startsWith("MT")) {
            Optional<MedicalTest> optional = medicalTestRepository
                    .findByMedicalTestCodeAndDeletedIsFalse(paymentCode);
            if (optional.isEmpty())
                throw new NotFoundException("Medical test not found");

            MedicalTest medicalTest = optional.get();
            if (medicalTest.getTransaction() != null && medicalTest.getTransaction().getStatus() == TransactionStatus.SUCCESS) {
                throw new BadRequestException("Medical test has been paid", 10011);
            }

            MedicalExaminationRecord medicalExaminationRecord = medicalTest.getMedicalExaminationRecord();
            if (medicalExaminationRecord == null) {
                patientProfile = medicalTest.getHospitalAdmission().getPatientProfile();
            } else {
                patientProfile = medicalExaminationRecord.getPatientProfile();
            }
            id = medicalTest.getMedicalTestId();
            amount = medicalTest.getPrice();
            date = medicalTest.getDate();
            note = medicalTest.getNote();
            paymentType = PaymentType.MEDICAL_TEST;
        } else if (paymentCode.startsWith("HA")) {
            Optional<HospitalAdmission> optional = hospitalAdmissionRepository
                    .findByHospitalAdmissionCodeAndDeletedIsFalse(paymentCode);
            if (optional.isEmpty()) {
                throw new NotFoundException("Hospital admission not found");
            }

            HospitalAdmission hospitalAdmission = optional.get();
            if (hospitalAdmission.getState() != HospitalAdmissionState.WAITING_FOR_PAYMENT) {
                throw new BadRequestException("Hospital admission has been paid", 10012);
            }

            patientProfile = hospitalAdmission.getPatientProfile();
            id = hospitalAdmission.getHospitalAdmissionId();
            amount = Fee.HOSPITAL_ADMISSION_FEE;
            date = hospitalAdmission.getAdmissionDate();
            paymentType = PaymentType.ADVANCE_FEE;
        } else if (paymentCode.startsWith("DI")) {
            String hospitalAdmissionCode = "HA" + paymentCode.substring(2);
            Optional<HospitalAdmission> optional = hospitalAdmissionRepository
                    .findByHospitalAdmissionCodeAndDeletedIsFalse(hospitalAdmissionCode);
            if (optional.isEmpty()) {
                throw new NotFoundException("Hospital admission not found");
            }

            HospitalAdmission hospitalAdmission = optional.get();
            if (hospitalAdmission.getPaidDischargeFee()
                    || hospitalAdmission.getState() == HospitalAdmissionState.DISCHARGED
            ) {
                throw new BadRequestException("Hospital admission has been paid", 10012);
            }
            patientProfile = hospitalAdmission.getPatientProfile();
            id = hospitalAdmission.getHospitalAdmissionId();

            HospitalAdmissionInvoiceRequest invoice = inpatientServices.getInvoicesOfHospitalAdmission(
                    hospitalAdmission);
            amount = invoice.totalFee();
            date = LocalDate.now(ZONE);
            paymentType = PaymentType.DISCHARGE;
        } else {
            throw new BadRequestException("Unrecognized payment code");
        }

        String phone = patientProfile.getPhoneNumber();
        return BillDetailsResponse.builder()
                .code(paymentCode)
                .id(id)
                .patientName(patientProfile.getFullName())
                .patientDateOfBirth(patientProfile.getDateOfBirth())
                .phoneNumber(phone == null || phone.length() < 8 ? phone : "********" + phone.substring(7))
                .issuedDate(date)
                .amount(amount)
                .paymentType(paymentType)
                .note(note)
                .build();
    }

    @Override
    @Transactional
    public PaymentResponse createPayment(String token,
                                         CashierPaymentRequest request,
                                         String origin) {
        if (request.paymentMethod() == PaymentMethod.WALLET) {
            throw new BadRequestException("Payment method not supported", 10013);
        }

        Cashier cashier = findCashierByToken(token);
        String paymentCode = request.paymentCode();
        PayMedicalTestRequest payMedicalTestRequest = PayMedicalTestRequest
                .builder()
                .referenceCode(paymentCode)
                .paymentMethod(request.paymentMethod())
                .build();

        if (paymentCode.startsWith("MT")) {
            MedicalTest medicalTest = medicalTestRepository
                    .findByMedicalTestCodeAndDeletedIsFalse(paymentCode)
                    .orElseThrow(() -> new NotFoundException("Medical test not found"));

            if (medicalTest.getTransaction() != null
                    && medicalTest.getTransaction().getStatus() == TransactionStatus.SUCCESS) {
                throw new BadRequestException("Medical test has been paid", 10011);
            }

            Transaction transaction = paymentServices.createMedicalTestTransaction(
                    payMedicalTestRequest, origin, cashier);

            return paymentServices.createMedicalTestPaymentUrl(transaction, payMedicalTestRequest);

        } else if (paymentCode.startsWith("HA")) {
            HospitalAdmission hospitalAdmission = hospitalAdmissionRepository
                    .findByHospitalAdmissionCodeAndDeletedIsFalse(paymentCode)
                    .orElseThrow(() -> new NotFoundException("Hospital admission not found"));

            if (hospitalAdmission.getState() != HospitalAdmissionState.WAITING_FOR_PAYMENT) {
                throw new BadRequestException("Hospital admission has been paid", 10012);
            }

            Transaction transaction = paymentServices.createHospitalAdmissionTransaction(
                    payMedicalTestRequest, origin, cashier);

            return paymentServices.createHospitalAdmissionPaymentUrl(transaction, payMedicalTestRequest);

        } else if (paymentCode.startsWith("DI")) {
            String hospitalAdmissionCode = "HA" + paymentCode.substring(2);
            HospitalAdmission hospitalAdmission = hospitalAdmissionRepository
                    .findByHospitalAdmissionCodeAndDeletedIsFalse(hospitalAdmissionCode)
                    .orElseThrow(() -> new NotFoundException("Hospital admission not found"));

            if (hospitalAdmission.getPaidDischargeFee()
                    || hospitalAdmission.getState() == HospitalAdmissionState.DISCHARGED) {
                throw new BadRequestException("Hospital admission has been paid", 10012);
            }

            Transaction transaction = paymentServices.createDischargeTransaction(
                    payMedicalTestRequest, origin, cashier);

            return paymentServices.createDischargePaymentUrl(transaction, payMedicalTestRequest);

        } else {
            throw new BadRequestException("Unrecognized payment code");
        }
    }

    @Override
    public Cashier findCashierByToken(String token) {
        Account account = accountServices.findAccountByToken(token);
        if (account.getStaff() == null)
            throw new NotFoundException("Cashier not found");

        Staff staff = account.getStaff();
        if (!(staff instanceof Cashier))
            throw new NotFoundException("Cashier not found");

        return (Cashier) staff;
    }
}