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
import com.Hospital.api.modules.pharmacy.entity.Prescription;
import com.Hospital.api.modules.pharmacy.repository.PrescriptionRepository;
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
import java.util.Optional;
import java.util.UUID;
import static com.Hospital.api.common.util.DateCommon.ZONE;

@Service
public class CashierServicesImpl implements ICashierServices {
    private final MedicalTestRepository medicalTestRepository;
    private final HospitalAdmissionRepository hospitalAdmissionRepository;
    private final IPaymentServices paymentServices;
    private final IAccountServices accountServices;
    private final PrescriptionRepository prescriptionRepository;
    private final InpatientServicesImpl inpatientServices;

    public CashierServicesImpl(
            MedicalTestRepository medicalTestRepository,
            HospitalAdmissionRepository hospitalAdmissionRepository,
            IPaymentServices paymentServices,
            IAccountServices accountServices,
            PrescriptionRepository prescriptionRepository,
            InpatientServicesImpl inpatientServices
    ) {
        this.prescriptionRepository = prescriptionRepository;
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
            // An inpatient test already charged on the discharge bill is paid too
            if (medicalTest.getHospitalAdmission() != null
                    && Boolean.TRUE.equals(medicalTest.getHospitalAdmission().getPaidDischargeFee())) {
                throw new BadRequestException("Medical test has been paid", 10011);
            }
            id = medicalTest.getMedicalTestId();
            amount = medicalTest.getPrice();
            date = medicalTest.getDate();
            note = medicalTest.getNote();
            paymentType = PaymentType.MEDICAL_TEST;
        } else if (paymentCode.startsWith("RX")) {
            Prescription prescription = prescriptionRepository
                    .findByPrescriptionCodeAndDeletedIsFalse(paymentCode.substring(2))
                    .orElseThrow(() -> new NotFoundException("Prescription not found"));
            if (prescription.getMedicalExaminationRecord() == null || prescription.getTotalCost() <= 0) {
                throw new BadRequestException("This prescription does not need a payment", 10012);
            }
            if (prescription.getPharmacist() != null || (prescription.getTransaction() != null
                    && prescription.getTransaction().getStatus() == TransactionStatus.SUCCESS)) {
                throw new BadRequestException("Prescription has been paid", 10011);
            }
            patientProfile = prescription.getMedicalExaminationRecord().getPatientProfile();
            id = prescription.getPrescriptionId();
            amount = BigDecimal.valueOf(prescription.getTotalCost());
            date = LocalDate.ofInstant(prescription.getCreatedAt(), ZONE);
            paymentType = PaymentType.PRESCRIPTION;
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

        } else if (paymentCode.startsWith("RX")) {
            Transaction transaction = paymentServices.createPrescriptionTransaction(
                    payMedicalTestRequest, origin, cashier);

            return paymentServices.createPrescriptionPaymentUrl(transaction, payMedicalTestRequest);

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

    private Cashier findCashierByToken(String token) {
        Account account = accountServices.findAccountByToken(token);
        if (account.getStaff() == null)
            throw new NotFoundException("Cashier not found");

        Staff staff = account.getStaff();
        if (!(staff instanceof Cashier))
            throw new NotFoundException("Cashier not found");

        return (Cashier) staff;
    }
}